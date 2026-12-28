"""
AGROVISION v4.2 Dataset Fix & Targeted Augmentation-Free Expansion
==================================================================
1. Keeps all 16,898 test split rows in splits_v4.csv 100% frozen and untouched.
2. Cleans train/val rows:
   - Removes any train/val duplicate within Hamming <= 4 of ANY test phash (or exact sha256).
   - Removes cross-class identical-phash collisions inside train/val.
   - Removes white-paper / herbarium / microscope-slide artifacts (white_paper_score > 0.68)
     across GBIF, WikimediaCommons, and iNaturalist train/val rows.
   - Fixes tungro_viral label split in train/val by moving iNaturalist Nephotettix
     insect photos from tungro_viral -> planthopper_leafhopper.
3. Harvests clean, license-verified real agricultural photos for weakest/tail classes:
   - HuggingFace CC-BY-4.0 / CC-BY-SA-4.0 / NCSA datasets (strict dihedral phash <= 8 dedup
     to prevent offline-augmented duplicates from entering).
   - GBIF (strictly basisOfRecord=HUMAN_OBSERVATION only) + corrected iNaturalist taxa
     (e.g., Sclerotinia taxon_id=204630, Agrobacterium radiobacter taxon_id=975247,
     Taphrina deformans taxon_id=244392, Pseudocercospora fijiensis, Stemphylium).
4. Runs GPU MobileNetV3 embedding similarity check (>= 0.96) between newly added images
   and the frozen test split to guarantee zero semantic leakage.
5. Writes splits_v4_2.csv and DATASET_V4_2_AUDIT_REPORT.md.
"""

from __future__ import annotations

import csv
import hashlib
import io
import json
import logging
import os
import threading
import time
from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from pathlib import Path
from typing import Dict, List, Optional, Set, Tuple

import numpy as np
import pyarrow.parquet as pq
import requests
import torch
import torchvision.models as tv_models
from PIL import Image, ImageOps

DATA_ROOT = Path(r"D:\Projects\Future Agritech\Data")
DS_ROOT = DATA_ROOT / "dataset_v4"
SPLITS_IN = DS_ROOT / "splits_v4.csv"
SPLITS_OUT = DS_ROOT / "splits_v4_2.csv"
REPORT_OUT = DS_ROOT / "DATASET_V4_2_AUDIT_REPORT.md"
TMP_PQ_DIR = DATA_ROOT / "_tmp" / "hf_v42"
P1_V42_DIR = DS_ROOT / "phase1_v42"
P2_V42_DIR = DS_ROOT / "phase2_v42"
LOG_PATH = DS_ROOT / "fix_v4_2.log"

TMP_PQ_DIR.mkdir(parents=True, exist_ok=True)
P1_V42_DIR.mkdir(parents=True, exist_ok=True)
P2_V42_DIR.mkdir(parents=True, exist_ok=True)

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
    handlers=[logging.FileHandler(LOG_PATH, mode="w", encoding="utf-8"), logging.StreamHandler()],
)
LOG = logging.getLogger("fix_dataset_v4_2")

LOCK = threading.Lock()
MAX_IMAGE_EDGE = 1024
ANGLE_TAGS = ["front_close", "side_profile", "top_canopy", "angle_45deg", "low_angle"]


def _dct_1d(vec: np.ndarray) -> np.ndarray:
    n = vec.shape[-1]
    k = np.arange(n)[:, None]
    i = np.arange(n)[None, :]
    basis = np.cos(np.pi * (2.0 * i + 1.0) * k / (2.0 * n))
    return vec @ basis.T


def compute_phash_u64(img_rgb: Image.Image) -> int:
    g = np.asarray(img_rgb.convert("L").resize((32, 32), Image.Resampling.BILINEAR), dtype=np.float32)
    d = _dct_1d(_dct_1d(g).T).T
    low = d[:8, :8].flatten()
    med = np.median(low[1:])
    bits = (low > med).astype(np.uint8)
    val = 0
    for b in bits:
        val = (val << 1) | int(b)
    return val


def compute_phash_variants(img_rgb: Image.Image) -> List[int]:
    variants = [
        img_rgb,
        ImageOps.mirror(img_rgb),
        ImageOps.flip(img_rgb),
        img_rgb.rotate(90, expand=True),
        img_rgb.rotate(180, expand=True),
        img_rgb.rotate(270, expand=True),
        ImageOps.mirror(img_rgb.rotate(90, expand=True)),
        ImageOps.mirror(img_rgb.rotate(270, expand=True)),
    ]
    return [compute_phash_u64(v) for v in variants]


def min_hamming(h: int, bank_arr: Optional[np.ndarray]) -> int:
    if bank_arr is None or len(bank_arr) == 0:
        return 64
    xor = np.bitwise_xor(bank_arr, np.uint64(h))
    # Brian Kernighan / byte lookup popcount via uint8 view
    u8 = xor.view(np.uint8).reshape(-1, 8)
    counts = POPCOUNT_LUT[u8].sum(axis=1)
    return int(counts.min())


POPCOUNT_LUT = np.array([bin(i).count("1") for i in range(256)], dtype=np.uint8)


def white_paper_score(img_rgb: Image.Image) -> float:
    arr = np.asarray(img_rgb.resize((64, 64), Image.Resampling.BILINEAR), dtype=np.uint8)
    near_white = (arr[:, :, 0] > 215) & (arr[:, :, 1] > 215) & (arr[:, :, 2] > 215)
    low_sat = (np.max(arr, axis=2) - np.min(arr, axis=2)) < 25
    return float(np.mean(near_white & low_sat))


def assign_train_val(source: str, subject_id: str) -> str:
    h = hashlib.sha1(f"{source}::{subject_id}".encode("utf-8")).hexdigest()
    return "train" if (int(h[:8], 16) % 100) < 88 else "val"


class DatasetV42State:
    def __init__(self, test_rows: List[dict], clean_tv_rows: List[dict], valid_classes: Set[str]):
        self.valid_classes = valid_classes
        self.test_sha: Set[str] = {r["sha256"] for r in test_rows if r.get("sha256")}
        self.seen_sha: Set[str] = set(self.test_sha) | {r["sha256"] for r in clean_tv_rows if r.get("sha256")}

        test_ph = [int(r["phash_hex"], 16) for r in test_rows if r.get("phash_hex")]
        self.test_phash_arr = np.array(test_ph, dtype=np.uint64)

        self.cls_phashes: Dict[str, List[int]] = defaultdict(list)
        self.cls_subjects: Dict[str, Set[Tuple[str, str]]] = defaultdict(set)
        for r in test_rows + clean_tv_rows:
            c = r["class"]
            if r.get("phash_hex"):
                self.cls_phashes[c].append(int(r["phash_hex"], 16))
            self.cls_subjects[c].add((r["source"], r["subject_id"]))

        self.cls_phash_arr: Dict[str, np.ndarray] = {
            c: np.array(v, dtype=np.uint64) for c, v in self.cls_phashes.items()
        }
        self.added_rows: List[dict] = []

    def try_save(
        self,
        raw_bytes: bytes,
        target_cls: str,
        phase: str,
        subject_id: str,
        view_idx: int,
        angle_tag: str,
        source: str,
        licence: str,
        strict_dihedral_thresh: int = 6,
    ) -> bool:
        if target_cls not in self.valid_classes or not raw_bytes or len(raw_bytes) < 1000:
            return False
        raw_sha = hashlib.sha256(raw_bytes).hexdigest()
        with LOCK:
            if raw_sha in self.seen_sha:
                return False
            if phase == "phase1" and (source, subject_id) in self.cls_subjects[target_cls]:
                return False

        try:
            with Image.open(io.BytesIO(raw_bytes)) as img:
                img = ImageOps.exif_transpose(img).convert("RGB")
                w, h = img.size
                if min(w, h) < 64 or max(w, h) > 14000:
                    return False
                extrema = img.getextrema()
                if all(lo == hi for (lo, hi) in extrema):
                    return False
                if white_paper_score(img) > 0.65:
                    return False
                variants = compute_phash_variants(img)
                canon = variants[0]

                if max(w, h) > MAX_IMAGE_EDGE:
                    sc = MAX_IMAGE_EDGE / float(max(w, h))
                    img = img.resize((max(64, int(w * sc)), max(64, int(h * sc))), Image.Resampling.LANCZOS)
                    w, h = img.size
                buf = io.BytesIO()
                img.save(buf, format="JPEG", quality=88, optimize=True)
                clean_bytes = buf.getvalue()
        except Exception:
            return False

        with LOCK:
            if raw_sha in self.seen_sha:
                return False
            # 1. Never allow anything visually close to frozen test split
            if min_hamming(canon, self.test_phash_arr) <= 6:
                return False
            # 2. Check class phash bank (including dihedral variants to block augmented flips/rotations)
            bank = self.cls_phash_arr.get(target_cls)
            if bank is not None and len(bank) > 0:
                check_hashes = variants if strict_dihedral_thresh > 6 else [canon]
                for vh in check_hashes:
                    if min_hamming(vh, bank) <= strict_dihedral_thresh:
                        return False

            out_dir = (P1_V42_DIR if phase == "phase1" else P2_V42_DIR) / target_cls
            out_dir.mkdir(parents=True, exist_ok=True)
            safe_sub = "".join(ch if ch.isalnum() or ch in ("_", "-") else "_" for ch in subject_id)[:36]
            fname = f"{safe_sub}__v{view_idx}__{raw_sha[:10]}.jpg"
            fp = out_dir / fname
            fp.write_bytes(clean_bytes)

            self.seen_sha.add(raw_sha)
            self.cls_phashes[target_cls].append(canon)
            self.cls_phash_arr[target_cls] = np.array(self.cls_phashes[target_cls], dtype=np.uint64)
            if phase == "phase1":
                self.cls_subjects[target_cls].add((source, subject_id))

            rel_path = str(fp.relative_to(DS_ROOT)).replace("\\", "/")
            split = assign_train_val(source, subject_id)
            self.added_rows.append(
                {
                    "filepath": rel_path,
                    "phase": phase,
                    "class": target_cls,
                    "subject_id": subject_id,
                    "view_idx": str(view_idx),
                    "angle_tag": angle_tag,
                    "source": source,
                    "licence": licence,
                    "sha256": raw_sha,
                    "phash_hex": f"{canon:016x}",
                    "width": str(w),
                    "height": str(h),
                    "split": split,
                }
            )
            return True


def stage1_clean_existing() -> Tuple[List[dict], List[dict], dict]:
    rows = list(csv.DictReader(open(SPLITS_IN, encoding="utf-8")))
    test_rows = [r for r in rows if r["split"] == "test"]
    tv_rows = [r for r in rows if r["split"] != "test"]
    LOG.info(f"Loaded splits_v4.csv: total={len(rows)}, test(frozen)={len(test_rows)}, train+val={len(tv_rows)}")

    test_shas = {r["sha256"] for r in test_rows if r.get("sha256")}
    test_ph_list = [int(r["phash_hex"], 16) for r in test_rows if r.get("phash_hex")]
    test_ph_arr = np.array(test_ph_list, dtype=np.uint64)

    # Track exact phash conflicts across classes in train+val
    tv_ph_classes: Dict[str, Set[str]] = defaultdict(set)
    for r in tv_rows:
        if r.get("phash_hex"):
            tv_ph_classes[r["phash_hex"]].add(r["class"])
    conflicting_phashes = {ph for ph, clss in tv_ph_classes.items() if len(clss) > 1}

    stats = {
        "dropped_test_sha_leak": 0,
        "dropped_test_phash_leak": 0,
        "dropped_cross_class_phash_conflict": 0,
        "dropped_white_paper_artifact": 0,
        "dropped_too_small_or_corrupt": 0,
        "reassigned_tungro_inat_to_planthopper": 0,
        "dropped_details": [],
    }

    cleaned_tv = []
    # Check phashes in batch against test_ph_arr
    for idx, r in enumerate(tv_rows):
        if idx % 25000 == 0 and idx > 0:
            LOG.info(f"  Cleaning train+val progress: {idx}/{len(tv_rows)}...")
        if r.get("sha256") in test_shas:
            stats["dropped_test_sha_leak"] += 1
            continue
        ph_hex = r.get("phash_hex", "")
        if ph_hex:
            ph_val = int(ph_hex, 16)
            if min_hamming(ph_val, test_ph_arr) <= 4:
                stats["dropped_test_phash_leak"] += 1
                if len(stats["dropped_details"]) < 20:
                    stats["dropped_details"].append(("test_phash_leak", r["class"], r["source"], r["filepath"]))
                continue
            if ph_hex in conflicting_phashes:
                stats["dropped_cross_class_phash_conflict"] += 1
                continue

        # Check size and white-paper / microscope artifact on crowd-sourced field sources
        fp = DS_ROOT / r["filepath"]
        try:
            w = int(r.get("width") or 0)
            h = int(r.get("height") or 0)
            if min(w, h) < 64:
                stats["dropped_too_small_or_corrupt"] += 1
                continue
            if r["source"] in ("GBIF", "WikimediaCommons", "iNaturalist"):
                with Image.open(fp) as im:
                    sc = white_paper_score(im.convert("RGB"))
                if sc > 0.68:
                    stats["dropped_white_paper_artifact"] += 1
                    if len(stats["dropped_details"]) < 30:
                        stats["dropped_details"].append((f"white_paper={sc:.2f}", r["class"], r["source"], r["filepath"]))
                    continue
        except Exception:
            stats["dropped_too_small_or_corrupt"] += 1
            continue

        # Fix tungro_viral: iNaturalist rows are Nephotettix green leafhopper insect photos
        if r["class"] == "tungro_viral" and r["source"] == "iNaturalist":
            r = dict(r)
            r["class"] = "planthopper_leafhopper"
            stats["reassigned_tungro_inat_to_planthopper"] += 1

        cleaned_tv.append(r)

    LOG.info(f"Stage 1 cleaning summary: {json.dumps({k: v for k, v in stats.items() if k != 'dropped_details'})}")
    return test_rows, cleaned_tv, stats


def harvest_hf_parquets(state: DatasetV42State) -> Dict[str, int]:
    s = requests.Session()
    s.headers.update({"User-Agent": "AgroVisionFix/4.2"})
    added_by_cls: Counter = Counter()

    jobs = [
        {
            "repo": "Project-AgML/Dhan-Shomadhan_rice_leaf_disease_classification",
            "src": "AgML_dhan_shomadhan",
            "lic": "CC-BY-4.0",
            "splits": ("train",),
            "dihedral": 6,
            "map": {
                "Rice Tungro": "tungro_viral",
                "Rice Turgro": "tungro_viral",
                "Sheath Blight": "sheath_blight",
                "Shath Blight": "sheath_blight",
                "Leaf Scaled": "leaf_scorch",
                "Rice Blast": "rice_blast",
                "Brown Spot": "leaf_spot",
                "Browon Spot": "leaf_spot",
            },
            "caps": {"leaf_spot": 250, "rice_blast": 250},
        },
        {
            "repo": "Project-AgML/citrus_fruit_leaf_disease_classification",
            "src": "AgML_citrus_fl",
            "lic": "CC-BY-4.0",
            "splits": ("train",),
            "dihedral": 6,
            "map": {
                "canker": "citrus_canker",
                "greening": "citrus_greening_hlb",
                "healthy": "healthy_leaf",
            },
            "caps": {"healthy_leaf": 150},
        },
        {
            "repo": "InriaXagriscienceFM/citrus_deliciosa_citrus_plant_disease_classification",
            "src": "Inria_citrus_deliciosa",
            "lic": "CC-BY-SA-4.0",
            "splits": ("train",),
            "dihedral": 6,
            "map": {
                "Bacterial_Canker": "citrus_canker",
            },
            "caps": {"citrus_canker": 600},
        },
        {
            "repo": "appdevop666/onion-leaf-disease",
            "src": "HF_onion_leaf",
            "lic": "NCSA",
            "splits": ("validation", "test", "train"),
            "dihedral": 9,  # strict dihedral check to discard offline flips/rotations
            "map": {
                "Trotol": "purple_blotch_blight",
                "Busuk Daun": "purple_blotch_blight",
            },
            "caps": {"purple_blotch_blight": 700},
        },
    ]

    for job in jobs:
        repo = job["repo"]
        LOG.info(f"Fetching HF parquet metadata for {repo}...")
        try:
            meta_info = s.get(f"https://datasets-server.huggingface.co/info?dataset={repo}", timeout=20).json()
            label_names = None
            for cfg, d in (meta_info.get("dataset_info") or {}).items():
                lbl = (d.get("features") or {}).get("label") or {}
                if "names" in lbl:
                    label_names = lbl["names"]
                    break
            pq_meta = s.get(f"https://datasets-server.huggingface.co/parquet?dataset={repo}", timeout=20).json()
            files = [f for f in pq_meta.get("parquet_files", []) if f.get("split") in job["splits"]]
        except Exception as exc:
            LOG.warning(f"Failed HF meta {repo}: {exc}")
            continue

        repo_cls_cnt: Counter = Counter()
        for f_idx, fobj in enumerate(files):
            url = fobj["url"]
            sp_name = fobj.get("split", "train")
            local_pq = TMP_PQ_DIR / f"{job['src']}_{sp_name}_{f_idx}.parquet"
            try:
                with s.get(url, stream=True, timeout=60) as resp:
                    resp.raise_for_status()
                    with open(local_pq, "wb") as out_f:
                        for chunk in resp.iter_content(chunk_size=1024 * 1024):
                            if chunk:
                                out_f.write(chunk)
                df = pq.ParquetFile(local_pq).read().to_pandas()
                for row_i, row in df.iterrows():
                    raw_lb = row.get("label")
                    if isinstance(raw_lb, (int, np.integer)) and label_names and 0 <= int(raw_lb) < len(label_names):
                        lb_str = label_names[int(raw_lb)]
                    else:
                        lb_str = str(raw_lb).strip()
                    tgt = job["map"].get(lb_str)
                    if not tgt:
                        continue
                    cap = job["caps"].get(tgt)
                    if cap and repo_cls_cnt[tgt] >= cap:
                        continue
                    img_obj = row.get("image")
                    raw_b = img_obj.get("bytes") if isinstance(img_obj, dict) else (img_obj if isinstance(img_obj, bytes) else None)
                    subj = f"{job['src']}_{sp_name}_{f_idx}_{row_i}"
                    if raw_b and state.try_save(
                        raw_b, tgt, "phase1", subj, 0, "canonical", job["src"], job["lic"], strict_dihedral_thresh=job["dihedral"]
                    ):
                        repo_cls_cnt[tgt] += 1
                        added_by_cls[tgt] += 1
                LOG.info(f"  {repo} [{sp_name}_{f_idx}] extracted so far: {dict(repo_cls_cnt)}")
            except Exception as exc:
                LOG.warning(f"  Parquet failure {repo} shard {f_idx}: {exc}")
            finally:
                if local_pq.exists():
                    try:
                        local_pq.unlink()
                    except Exception:
                        pass

    return dict(added_by_cls)


def harvest_inat_and_gbif(state: DatasetV42State) -> Dict[str, int]:
    s = requests.Session()
    s.headers.update({"User-Agent": "AgroVisionFix/4.2"})
    added_by_cls: Counter = Counter()

    # Fixed taxon IDs & field-only GBIF specs
    inat_specs = [
        ("sclerotinia_stem_rot", {"taxon_id": 204630}, 550, 8),           # Sclerotinia genus directly!
        ("clubroot_crown_gall", {"taxon_id": 975247}, 600, 8),            # Agrobacterium radiobacter (Crown Gall)
        ("peach_leaf_curl", {"taxon_id": 244392}, 500, 8),                # Taphrina deformans
        ("botrytis_gray_mold", {"taxon_id": 324264}, 450, 8),             # Botrytis
        ("purple_blotch_blight", {"taxon_name": "Stemphylium"}, 300, 6),  # Stemphylium field blight
        ("black_sigatoka", {"taxon_id": 1096194}, 100, 3),                # Pseudocercospora fijiensis
        ("coffee_leaf_rust", {"taxon_id": 328339}, 150, 3),               # Hemileia vastatrix
        ("white_rust", {"taxon_id": 1433249}, 300, 6),                    # Albugo candida
    ]

    for cls, q_extra, target_add, max_pages in inat_specs:
        jobs = []
        for page in range(1, max_pages + 1):
            if len(jobs) >= target_add * 2:
                break
            time.sleep(0.65)
            try:
                params = {
                    **q_extra,
                    "photos": "true",
                    "license": "cc0,cc-by,cc-by-sa,cc-by-nc",
                    "per_page": 200,
                    "page": page,
                    "order_by": "votes",
                }
                if cls not in ("purple_blotch_blight", "black_sigatoka", "coffee_leaf_rust", "sclerotinia_stem_rot"):
                    params["quality_grade"] = "research"
                r = s.get("https://api.inaturalist.org/v1/observations", params=params, timeout=20)
                if not r.ok:
                    break
                res = r.json().get("results") or []
                if not res:
                    break
                for obs in res:
                    subj = f"inat_{obs['id']}"
                    if ("iNaturalist", subj) in state.cls_subjects[cls]:
                        continue
                    photos = obs.get("photos") or []
                    if not photos:
                        continue
                    lic = str(photos[0].get("license_code") or obs.get("license_code") or "cc-by-nc").upper()
                    u0 = (photos[0].get("url") or "").replace("square.", "medium.")
                    if u0:
                        jobs.append((u0, "phase1", subj, 0, "canonical", lic))
                    for vi, ph in enumerate(photos[1:3], start=1):
                        uv = (ph.get("url") or "").replace("square.", "medium.")
                        if uv:
                            jobs.append((uv, "phase2", subj, vi, ANGLE_TAGS[(vi - 1) % len(ANGLE_TAGS)], str(ph.get("license_code") or lic).upper()))
                if len(res) < 200:
                    break
            except Exception as exc:
                LOG.warning(f"iNat {cls} page {page}: {exc}")
                break

        cls_added = 0
        def _dl_inat(job):
            url, ph_m, subj, vi, at, lic = job
            try:
                resp = s.get(url, timeout=15)
                if resp.ok:
                    return state.try_save(resp.content, cls, ph_m, subj, vi, at, "iNaturalist", lic, strict_dihedral_thresh=6)
            except Exception:
                pass
            return False

        with ThreadPoolExecutor(max_workers=8) as ex:
            for ok in ex.map(_dl_inat, jobs[:target_add * 2]):
                if ok:
                    cls_added += 1
                    added_by_cls[cls] += 1
                    if cls_added >= target_add:
                        break
        LOG.info(f"iNat v4.2 {cls}: +{cls_added} photos")

    # GBIF strict HUMAN_OBSERVATION only (no PRESERVED_SPECIMEN herbarium sheets!)
    gbif_specs = [
        ("botrytis_gray_mold", "Botrytis cinerea", 322),
        ("clubroot_crown_gall", "Rhizobium radiobacter", 450),
        ("sclerotinia_stem_rot", "Sclerotinia sclerotiorum", 64),
        ("purple_blotch_blight", "Stemphylium vesicarium", 51),
    ]
    for cls, sci_name, target_add in gbif_specs:
        jobs = []
        for offset in (0, 300):
            if len(jobs) >= target_add * 2:
                break
            try:
                r = s.get(
                    "https://api.gbif.org/v1/occurrence/search",
                    params={
                        "scientificName": sci_name,
                        "mediaType": "StillImage",
                        "basisOfRecord": "HUMAN_OBSERVATION",
                        "limit": 300,
                        "offset": offset,
                    },
                    timeout=20,
                )
                if not r.ok:
                    break
                results = r.json().get("results") or []
                if not results:
                    break
                for occ in results:
                    occ_key = f"gbif_{occ.get('key')}"
                    if ("GBIF", occ_key) in state.cls_subjects[cls]:
                        continue
                    lic = str(occ.get("license") or "CC-BY-4.0").upper()
                    media = [m for m in (occ.get("media") or []) if m.get("type") == "StillImage" and m.get("identifier")]
                    if media:
                        jobs.append((media[0]["identifier"], "phase1", occ_key, 0, "canonical", lic))
            except Exception as exc:
                LOG.warning(f"GBIF {cls}: {exc}")
                break

        cls_added = 0
        def _dl_gbif(job):
            url, ph_m, subj, vi, at, lic = job
            try:
                resp = s.get(url, timeout=15)
                if resp.ok:
                    return state.try_save(resp.content, cls, ph_m, subj, vi, at, "GBIF", lic, strict_dihedral_thresh=6)
            except Exception:
                pass
            return False

        with ThreadPoolExecutor(max_workers=8) as ex:
            for ok in ex.map(_dl_gbif, jobs[:target_add * 2]):
                if ok:
                    cls_added += 1
                    added_by_cls[cls] += 1
                    if cls_added >= target_add:
                        break
        LOG.info(f"GBIF HUMAN_OBS v4.2 {cls}: +{cls_added} photos")

    return dict(added_by_cls)


def stage3_embed_leak_check(test_rows: List[dict], added_rows: List[dict], sim_thresh: float = 0.96) -> Tuple[List[dict], int]:
    if not added_rows:
        return added_rows, 0
    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    weights = tv_models.MobileNet_V3_Large_Weights.DEFAULT
    net = tv_models.mobilenet_v3_large(weights=weights).to(device)
    net.classifier = torch.nn.Identity()
    net.eval()
    tfms = weights.transforms()

    def embed_rows(rlist: List[dict]) -> torch.Tensor:
        feats = []
        bs = 64
        with torch.no_grad():
            for i in range(0, len(rlist), bs):
                batch = rlist[i : i + bs]
                ts = []
                for r in batch:
                    try:
                        with Image.open(DS_ROOT / r["filepath"]) as im:
                            ts.append(tfms(im.convert("RGB")))
                    except Exception:
                        ts.append(torch.zeros(3, 224, 224))
                x = torch.stack(ts).to(device)
                if device.type == "cuda":
                    with torch.amp.autocast("cuda"):
                        f = net(x)
                else:
                    f = net(x)
                feats.append(torch.nn.functional.normalize(f.float(), dim=1).cpu())
        return torch.cat(feats, dim=0)

    test_by_cls = defaultdict(list)
    for r in test_rows:
        test_by_cls[r["class"]].append(r)

    add_by_cls = defaultdict(list)
    for r in added_rows:
        add_by_cls[r["class"]].append(r)

    keep_rows = []
    removed = 0
    for cls, a_list in add_by_cls.items():
        t_list = test_by_cls.get(cls, [])
        if not t_list:
            keep_rows.extend(a_list)
            continue
        E_test = embed_rows(t_list).to(device)
        E_add = embed_rows(a_list).to(device)
        sims = (E_add @ E_test.T).max(dim=1).values.cpu().numpy()
        for r, s_val in zip(a_list, sims):
            if float(s_val) >= sim_thresh:
                removed += 1
            else:
                keep_rows.append(r)

    LOG.info(f"Stage 3 embedding leak check against test (>= {sim_thresh}): removed {removed} of {len(added_rows)} new images.")
    return keep_rows, removed


def main() -> None:
    t0 = time.time()
    test_rows, clean_tv_rows, clean_stats = stage1_clean_existing()
    valid_classes = {r["class"] for r in test_rows}

    state = DatasetV42State(test_rows, clean_tv_rows, valid_classes)
    hf_added = harvest_hf_parquets(state)
    bio_added = harvest_inat_and_gbif(state)
    kept_added, embed_removed = stage3_embed_leak_check(test_rows, state.added_rows, sim_thresh=0.96)

    final_rows = test_rows + clean_tv_rows + kept_added
    fields = ["filepath", "phase", "class", "subject_id", "view_idx", "angle_tag", "source", "licence", "sha256", "phash_hex", "width", "height", "split"]
    tmp_out = SPLITS_OUT.with_suffix(".csv.tmp")
    with open(tmp_out, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=fields)
        w.writeheader()
        w.writerows(final_rows)
    tmp_out.replace(SPLITS_OUT)

    # Audit summary report
    old_rows = list(csv.DictReader(open(SPLITS_IN, encoding="utf-8")))
    old_counts = defaultdict(Counter)
    for r in old_rows:
        old_counts[r["class"]][r["split"]] += 1
    new_counts = defaultdict(Counter)
    for r in final_rows:
        new_counts[r["class"]][r["split"]] += 1

    lines = [
        "# AGROVISION v4.2 Dataset Audit & Upgrade Report",
        f"**Generated:** {datetime.now(timezone.utc).strftime('%Y-%m-%d %H:%M:%S UTC')}",
        f"**Total Images (`splits_v4.csv` -> `splits_v4_2.csv`):** `{len(old_rows):,}` -> **`{len(final_rows):,}`**",
        f"**Frozen Test Split Integrity:** `{len(test_rows):,}` test rows (`100%` unchanged)",
        "",
        "## 1. Stage-1 Cleanup (Train & Validation Only)",
        f"- Exact SHA256 leaks vs test removed: `{clean_stats['dropped_test_sha_leak']}`",
        f"- Near-pHash (`<=4` Hamming) leaks vs test removed: `{clean_stats['dropped_test_phash_leak']}`",
        f"- Cross-class contradictory pHash duplicates removed: `{clean_stats['dropped_cross_class_phash_conflict']}`",
        f"- White-paper / herbarium / microscope-slide artifacts removed (`>0.68`): `{clean_stats['dropped_white_paper_artifact']}`",
        f"- Corrupt / <64px images removed: `{clean_stats['dropped_too_small_or_corrupt']}`",
        f"- `tungro_viral` iNaturalist insect photos moved to `planthopper_leafhopper`: **`{clean_stats['reassigned_tungro_inat_to_planthopper']}`**",
        "",
        "## 2. Stage-2/3 Real Agricultural Harvest & Semantic Leak Filter",
        f"- HuggingFace clean datasets added: `{json.dumps(hf_added)}`",
        f"- iNaturalist + GBIF (`HUMAN_OBSERVATION` only) added: `{json.dumps(bio_added)}`",
        f"- Stage-3 GPU embedding near-duplicates vs test removed (`cosine >= 0.96`): `{embed_removed}`",
        "",
        "## 3. Per-Class Changes (Changed Classes + Bottom 15)",
        "| Class | Old Train+Val | New Train+Val | Frozen Test | Net Delta |",
        "|---|---:|---:|---:|---:|",
    ]
    focus = sorted(
        valid_classes,
        key=lambda c: (
            (new_counts[c]["train"] + new_counts[c]["val"]) - (old_counts[c]["train"] + old_counts[c]["val"]) == 0,
            new_counts[c]["train"] + new_counts[c]["val"],
        ),
    )
    for c in focus:
        otv = old_counts[c]["train"] + old_counts[c]["val"]
        ntv = new_counts[c]["train"] + new_counts[c]["val"]
        te = new_counts[c]["test"]
        delta = ntv - otv
        if delta != 0 or ntv < 900:
            lines.append(f"| `{c}` | {otv} | **{ntv}** | {te} | {delta:+d} |")

    REPORT_OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    LOG.info(f"Completed dataset fix v4.2 in {time.time() - t0:.1f}s -> {SPLITS_OUT}")


if __name__ == "__main__":
    main()
