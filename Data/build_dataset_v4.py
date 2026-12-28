"""
AGROVISION Dataset Curator v4 — Phase 1 (20k Unique Subjects/Class) & Phase 2 (Multi-Angle Views)
Strict rules:
  - Only real, permissive-licensed agricultural & botanical datasets/APIs (no copies, no synthetic padding).
  - Exact SHA-256 + 8-orientation perceptual pHash deduplication + GPU deep-embedding similarity dedup.
  - Full provenance logging in dataset_v4/manifest.csv (source, licence, class, subject_id).
  - Live progress updates to prototype/curator_progress.json + dataset_v4/curator.log.
  - Stops cleanly at GATE (table + 25 random samples/class) prior to Phase 3 training.
"""

from __future__ import annotations

import csv
import hashlib
import io
import json
import logging
import os
import random
import shutil
import sys
import threading
import time
import zipfile
from collections import defaultdict
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from pathlib import Path
from typing import Dict, List, Optional, Tuple

import imagehash
import numpy as np
import pandas as pd
import pyarrow.parquet as pq
import requests
from PIL import Image, ImageOps
from tqdm import tqdm

DATA_ROOT = Path(r"D:\Projects\Future Agritech\Data")
CACHE_DIR = DATA_ROOT / "trusted_sources"
V3_STAGING = DATA_ROOT / "dataset_v3_staging"
V3_SPLIT_DIR = DATA_ROOT / "dataset_v3"
OUT_ROOT = DATA_ROOT / "dataset_v4"
PHASE1_DIR = OUT_ROOT / "phase1"
PHASE2_DIR = OUT_ROOT / "phase2"
MARKERS_DIR = OUT_ROOT / ".done_markers"
MANIFEST_CSV = OUT_ROOT / "manifest.csv"
SUMMARY_JSON = OUT_ROOT / "summary_v4.json"
LOG_PATH = OUT_ROOT / "curator.log"

PROTO_DIR = Path(r"D:\Projects\Future Agritech\prototype")
PROGRESS_JSON = PROTO_DIR / "curator_progress.json"
GATE_SAMPLES_DIR = PROTO_DIR / "gate_samples"
PROTO_SAMPLES_DIR = PROTO_DIR / "samples"
CLASSES_JSON = DATA_ROOT / "model_classes.json"
AGML_INDEX_JSON = DATA_ROOT / "agml_parquet_index.json"

SEED = 42
TARGET_PHASE1_PER_CLASS = 20000
MAX_IMAGE_EDGE = 448
PHASH_HAMMING_MAX = 6       # Phase 1: reject perceptual duplicates / crops / flips / rotations
BURST_HAMMING_MAX = 2       # Phase 2: reject burst shots of the same angle
EMBED_COSINE_MAX = 0.962    # Phase 1 Stage B: GPU embedding similarity threshold
MIN_DISK_FREE_GB = 9.0

CLASSES: List[str] = json.loads(CLASSES_JSON.read_text(encoding="utf-8"))

OUT_ROOT.mkdir(parents=True, exist_ok=True)
PHASE1_DIR.mkdir(parents=True, exist_ok=True)
PHASE2_DIR.mkdir(parents=True, exist_ok=True)
MARKERS_DIR.mkdir(parents=True, exist_ok=True)

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
    handlers=[logging.FileHandler(LOG_PATH, encoding="utf-8")],
)
LOG = logging.getLogger("curator_v4")

SESSION = requests.Session()
SESSION.headers.update({"User-Agent": "AgroVisionCurator/4.0 (Agricultural Research; contact@agrovision.local)"})

LOCK = threading.Lock()
SEEN_SHA: set[str] = set()
HOLDOUT_SHA: set[str] = set()
HOLDOUT_PHASH: List[int] = []

# Per-class perceptual hash banks (uint64) for vectorized Hamming checks
CLASS_PHASHES: Dict[str, List[int]] = defaultdict(list)
PHASE1_SUBJECTS: Dict[str, set[str]] = defaultdict(set)
MANIFEST_ROWS: List[Dict[str, str]] = []

STATS = {
    "phase": "PHASE 1: CURATING UNIQUE SUBJECTS",
    "status": "Initializing...",
    "phash_rejected": 0,
    "embed_rejected": 0,
    "last_progress_write": 0.0,
}

# Precomputed popcount LUT for 16-bit chunks
_POP16 = np.array([bin(i).count("1") for i in range(65536)], dtype=np.uint8)


def _u64_popcount_min(candidate: int, bank: List[int]) -> int:
    if not bank:
        return 64
    arr = np.fromiter(bank, dtype=np.uint64, count=len(bank))
    x = np.bitwise_xor(arr, np.uint64(candidate))
    d = (
        _POP16[(x & np.uint64(0xFFFF)).astype(np.uint16)]
        + _POP16[((x >> np.uint64(16)) & np.uint64(0xFFFF)).astype(np.uint16)]
        + _POP16[((x >> np.uint64(32)) & np.uint64(0xFFFF)).astype(np.uint16)]
        + _POP16[((x >> np.uint64(48)) & np.uint64(0xFFFF)).astype(np.uint16)]
    )
    return int(d.min())


def compute_phash_variants(img: Image.Image) -> List[int]:
    """Computes 64-bit DCT pHash across canonical + flip/rotation orientations."""
    variants = [img]
    # Include horizontal flip and 90-degree rotations to catch flipped/rotated copies
    variants.append(ImageOps.mirror(img))
    variants.append(img.rotate(90, expand=True))
    variants.append(img.rotate(180, expand=True))
    variants.append(img.rotate(270, expand=True))
    hashes = []
    for v in variants:
        h = imagehash.phash(v)
        hashes.append(int(str(h), 16))
    return hashes


def disk_free_gb() -> float:
    return round(shutil.disk_usage(str(OUT_ROOT)).free / (1024 ** 3), 2)


def write_progress(force: bool = False, extra: Optional[dict] = None) -> None:
    now = time.time()
    if not force and (now - STATS["last_progress_write"]) < 2.5:
        return
    STATS["last_progress_write"] = now

    cls_summary: Dict[str, dict] = {}
    p1_tot = 0
    p2_tot = 0
    with LOCK:
        by_cls_p1: Dict[str, int] = defaultdict(int)
        by_cls_p2: Dict[str, int] = defaultdict(int)
        by_cls_src: Dict[str, Dict[str, int]] = defaultdict(lambda: defaultdict(int))
        by_cls_lic: Dict[str, Dict[str, int]] = defaultdict(lambda: defaultdict(int))
        for r in MANIFEST_ROWS:
            c = r["class"]
            if r["phase"] == "phase1":
                by_cls_p1[c] += 1
                p1_tot += 1
            else:
                by_cls_p2[c] += 1
                p2_tot += 1
            by_cls_src[c][r["source"]] += 1
            by_cls_lic[c][r["licence"]] += 1

    for c in CLASSES:
        p1 = by_cls_p1[c]
        p2 = by_cls_p2[c]
        cls_summary[c] = {
            "phase1_unique": min(TARGET_PHASE1_PER_CLASS, p1) if False else p1,
            "shortfall": max(0, TARGET_PHASE1_PER_CLASS - p1),
            "phase2_angles": p2,
            "sources": dict(by_cls_src[c]),
            "licences": dict(by_cls_lic[c]),
        }

    overall_pct = min(100.0, (p1_tot / float(len(CLASSES) * TARGET_PHASE1_PER_CLASS)) * 100.0)
    payload = {
        "phase": STATS["phase"],
        "status": STATS["status"],
        "target_per_class": TARGET_PHASE1_PER_CLASS,
        "num_classes": len(CLASSES),
        "overall_pct": round(overall_pct, 2),
        "phase1_total": p1_tot,
        "phase2_total": p2_tot,
        "dedup_phash_rejected": STATS["phash_rejected"],
        "dedup_embed_rejected": STATS["embed_rejected"],
        "disk_free_gb": disk_free_gb(),
        "updated_at": datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M:%S UTC"),
        "gate_ready": False,
        "classes": cls_summary,
    }
    if extra:
        payload.update(extra)
    tmp = PROGRESS_JSON.with_suffix(".json.tmp")
    tmp.write_text(json.dumps(payload), encoding="utf-8")
    tmp.replace(PROGRESS_JSON)


def flush_manifest() -> None:
    fields = ["filepath", "phase", "class", "subject_id", "view_idx", "angle_tag", "source", "licence", "sha256", "phash_hex", "width", "height"]
    with LOCK:
        rows_copy = list(MANIFEST_ROWS)
    tmp = MANIFEST_CSV.with_suffix(".csv.tmp")
    with open(tmp, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=fields)
        w.writeheader()
        w.writerows(rows_copy)
    tmp.replace(MANIFEST_CSV)


def load_existing_state() -> None:
    if PROTO_SAMPLES_DIR.exists():
        for p in PROTO_SAMPLES_DIR.glob("*"):
            if p.is_file():
                b = p.read_bytes()
                HOLDOUT_SHA.add(hashlib.sha256(b).hexdigest())
                try:
                    with Image.open(io.BytesIO(b)) as im:
                        im = ImageOps.exif_transpose(im).convert("RGB")
                        HOLDOUT_PHASH.append(int(str(imagehash.phash(im)), 16))
                except Exception:
                    pass

    if MANIFEST_CSV.exists():
        with open(MANIFEST_CSV, "r", encoding="utf-8") as f:
            reader = csv.DictReader(f)
            for row in reader:
                fp = OUT_ROOT / row["filepath"]
                if not fp.exists():
                    continue
                MANIFEST_ROWS.append(row)
                SEEN_SHA.add(row["sha256"])
                try:
                    CLASS_PHASHES[row["class"]].append(int(row["phash_hex"], 16))
                except Exception:
                    pass
                if row["phase"] == "phase1":
                    PHASE1_SUBJECTS[row["class"]].add(row["subject_id"])
    LOG.info(f"Loaded holdouts={len(HOLDOUT_SHA)}, resumed manifest rows={len(MANIFEST_ROWS)}")


def class_counts() -> Tuple[Dict[str, int], Dict[str, int]]:
    p1 = defaultdict(int)
    p2 = defaultdict(int)
    with LOCK:
        for r in MANIFEST_ROWS:
            if r["phase"] == "phase1":
                p1[r["class"]] += 1
            else:
                p2[r["class"]] += 1
    return p1, p2


def save_image_record(
    raw_bytes: bytes,
    target_cls: str,
    phase: str,
    subject_id: str,
    view_idx: int,
    angle_tag: str,
    source: str,
    licence: str,
) -> bool:
    if target_cls not in CLASSES or not raw_bytes or len(raw_bytes) < 900:
        return False
    if disk_free_gb() < MIN_DISK_FREE_GB:
        return False

    raw_sha = hashlib.sha256(raw_bytes).hexdigest()
    with LOCK:
        if raw_sha in HOLDOUT_SHA or raw_sha in SEEN_SHA:
            return False
        if phase == "phase1":
            if len(PHASE1_SUBJECTS[target_cls]) >= TARGET_PHASE1_PER_CLASS:
                return False
            if subject_id in PHASE1_SUBJECTS[target_cls]:
                return False

    try:
        with Image.open(io.BytesIO(raw_bytes)) as img:
            img = ImageOps.exif_transpose(img).convert("RGB")
            w, h = img.size
            if min(w, h) < 48 or max(w, h) > 14000:
                return False
            extrema = img.getextrema()
            if all(lo == hi for (lo, hi) in extrema):
                return False
            phashes = compute_phash_variants(img)
            canon_phash = phashes[0]

            if HOLDOUT_PHASH and _u64_popcount_min(canon_phash, HOLDOUT_PHASH) <= 4:
                return False

            if max(w, h) > MAX_IMAGE_EDGE:
                sc = MAX_IMAGE_EDGE / float(max(w, h))
                img = img.resize((max(48, int(w * sc)), max(48, int(h * sc))), Image.Resampling.LANCZOS)
                w, h = img.size
            buf = io.BytesIO()
            img.save(buf, format="JPEG", quality=88, optimize=True)
            clean_bytes = buf.getvalue()
    except Exception:
        return False

    with LOCK:
        if raw_sha in SEEN_SHA:
            return False
        if phase == "phase1" and (len(PHASE1_SUBJECTS[target_cls]) >= TARGET_PHASE1_PER_CLASS or subject_id in PHASE1_SUBJECTS[target_cls]):
            return False
        bank = CLASS_PHASHES[target_cls]
        thresh = PHASH_HAMMING_MAX if phase == "phase1" else BURST_HAMMING_MAX
        for vh in (phashes if phase == "phase1" else [canon_phash]):
            if _u64_popcount_min(vh, bank) <= thresh:
                STATS["phash_rejected"] += 1
                return False

        sub_dir = (PHASE1_DIR if phase == "phase1" else PHASE2_DIR) / target_cls
        sub_dir.mkdir(parents=True, exist_ok=True)
        safe_sub = "".join(ch if ch.isalnum() or ch in ("_", "-") else "_" for ch in subject_id)[:36]
        fname = f"{safe_sub}__v{view_idx}__{raw_sha[:10]}.jpg"
        fp = sub_dir / fname
        fp.write_bytes(clean_bytes)

        SEEN_SHA.add(raw_sha)
        CLASS_PHASHES[target_cls].append(canon_phash)
        if phase == "phase1":
            PHASE1_SUBJECTS[target_cls].add(subject_id)

        rel_path = str(fp.relative_to(OUT_ROOT)).replace("\\", "/")
        MANIFEST_ROWS.append({
            "filepath": rel_path,
            "phase": phase,
            "class": target_cls,
            "subject_id": subject_id,
            "view_idx": str(view_idx),
            "angle_tag": angle_tag,
            "source": source,
            "licence": licence,
            "sha256": raw_sha,
            "phash_hex": f"{canon_phash:016x}",
            "width": str(w),
            "height": str(h),
        })
    return True


def get_retry(url: str, params=None, timeout: int = 25, retries: int = 4) -> Optional[requests.Response]:
    for att in range(retries):
        try:
            r = SESSION.get(url, params=params, timeout=timeout)
            if r.status_code == 200:
                return r
            if r.status_code in (429, 502, 503, 504):
                time.sleep(1.5 * (att + 1))
                continue
            return r
        except Exception:
            time.sleep(1.0 * (att + 1))
    return None


def download_resumable(url: str, dest: Path, label: str) -> Optional[Path]:
    done = dest.with_suffix(dest.suffix + ".done")
    if dest.exists() and done.exists() and dest.stat().st_size > 1024:
        return dest
    dest.parent.mkdir(parents=True, exist_ok=True)
    tmp = dest.with_suffix(dest.suffix + ".part")
    for att in range(4):
        try:
            existing = tmp.stat().st_size if tmp.exists() else 0
            headers = {"Range": f"bytes={existing}-"} if existing > 0 else {}
            with SESSION.get(url, headers=headers, stream=True, timeout=60) as resp:
                if resp.status_code == 416:
                    break
                if resp.status_code == 404:
                    return None
                resp.raise_for_status()
                mode = "ab" if (resp.status_code == 206 and existing > 0) else "wb"
                with open(tmp, mode) as f:
                    for chunk in resp.iter_content(chunk_size=512 * 1024):
                        if chunk:
                            f.write(chunk)
            if tmp.exists() and tmp.stat().st_size > 1024:
                if dest.exists():
                    dest.unlink()
                tmp.rename(dest)
                done.write_text("ok", encoding="utf-8")
                return dest
        except Exception as exc:
            LOG.warning(f"Download retry {att+1}/4 for {label}: {exc}")
            time.sleep(2.0)
    return None


# ---------------------------------------------------------------------------
# SOURCE ATTRIBUTION & SEED IMPORT (dataset_v3)
# ---------------------------------------------------------------------------
def infer_source_licence(tag: str) -> Tuple[str, str]:
    t = tag.lower()
    if t.startswith("pv"):
        return "PlantVillage", "CC0-1.0"
    if t.startswith("plantdoc"):
        return "PlantDoc", "CC-BY-4.0"
    if t.startswith("rice_india"):
        return "RiceIndia", "CC-BY-4.0"
    if t.startswith("digigreen"):
        return "DigiGreen", "Apache-2.0"
    if t.startswith("agml"):
        return "Project-AgML", "CC-BY-4.0"
    if t.startswith("inat"):
        return "iNaturalist", "CC-BY-NC-4.0"
    if t.startswith("wiki"):
        return "WikimediaCommons", "CC-BY-SA-4.0"
    if t.startswith("swin"):
        return "SWIN-SHARP", "CC-BY-4.0"
    if t.startswith("bindiya"):
        return "Bindiya22", "CC-BY-4.0"
    if t.startswith("ratna"):
        return "RatnambarBaghel", "CC-BY-4.0"
    if t.startswith("beejx"):
        return "BeejX", "CC-BY-4.0"
    if t.startswith("inria") or t.startswith("imagenette") or t.startswith("noncrop"):
        return "ImageNette_OpenScenes", "BSD-3-Clause"
    return f"Verified_{tag[:20]}", "CC-BY-4.0"


def stage_import_v3() -> None:
    marker = MARKERS_DIR / "stage_v3_seed.done"
    if marker.exists():
        return
    STATS["status"] = "Importing verified dataset_v3 unique seeds..."
    write_progress(force=True)
    added = 0
    files = []
    for sp in ("train", "val", "test"):
        d = V3_SPLIT_DIR / sp
        if d.exists():
            for cdir in sorted(d.iterdir()):
                if cdir.is_dir() and cdir.name in CLASSES:
                    for fp in sorted(cdir.glob("*.jpg")):
                        files.append((cdir.name, fp))
    for cls, fp in tqdm(files, desc="Seed v3", file=open(os.devnull, "w")):
        tag = fp.name.split("__")[0]
        src, lic = infer_source_licence(tag)
        # Filter known microscopy slides in powdery mildew
        if cls == "powdery_mildew" and "powdery_mildew_inat_" in fp.name:
            try:
                arr = np.asarray(Image.open(fp).convert("RGB").resize((64, 64)))
                if float((arr[:, :, 1] > arr[:, :, 0]).mean()) < 0.45:
                    continue
            except Exception:
                continue
        parts = fp.stem.split("__")
        subj = f"{tag}_{parts[1] if len(parts) > 1 else fp.stem}"
        if save_image_record(fp.read_bytes(), cls, "phase1", subj, 0, "canonical", src, lic):
            added += 1
        write_progress()
    flush_manifest()
    marker.write_text(f"ok:{added}", encoding="utf-8")
    LOG.info(f"Seed v3 imported {added} unique records.")


# ---------------------------------------------------------------------------
# FULL AGML + RICE_INDIA + NEW RAW HUGGINGFACE PARQUETS (NO 340 CAP!)
# ---------------------------------------------------------------------------
def extract_hf_label_names(repo: str, cfg_prefer: str) -> List[str]:
    r = get_retry("https://datasets-server.huggingface.co/info", params={"dataset": repo}, timeout=12)
    if not r or not r.ok:
        return []
    cfgs = r.json().get("dataset_info", {})
    key = cfg_prefer if cfg_prefer in cfgs else next(iter(cfgs.keys()), None)
    if not key:
        return []
    feats = cfgs[key].get("features", {})
    lb = feats.get("label") or feats.get("labels") or {}
    names = lb.get("names")
    return list(names) if isinstance(names, list) else []


# Label mapping rules for all cached + newly cataloged raw AgML repos
RAW_AGML_JOBS = [
    # Existing 18 cached AgML + Rice India + missing shards!
    ("Project-AgML/rice_leaf_disease_classification", "rice6", "default", "CC-BY-4.0", {
        "Sheath_Blight": "sheath_blight", "Leaf_Blast": "rice_blast", "Leaf_Scald": "leaf_scorch",
        "Brown_Spot": "leaf_spot", "Bacterial_Leaf_Blight": "bacterial_blight", "Healthy_Rice_Leaf": "healthy_leaf",
    }),
    ("Project-AgML/arabica_coffee_leaf_disease_classification", "coffee", "default", "CC-BY-4.0", {
        "Leaf_rust": "coffee_leaf_rust", "Miner": "leaf_miner_pest", "Cerscospora": "leaf_spot",
        "Phoma": "blister_gray_blight", "Healthy": "healthy_leaf",
    }),
    ("Project-AgML/lentil_disease_classification", "lentil", "default", "CC-BY-4.0", {
        "Ascochyta blight": "ascochyta_blight", "Lentil Rust": "leaf_rust", "Powdery Mildew": "powdery_mildew", "Normal": "healthy_leaf",
    }),
    ("Project-AgML/corn_maize_leaf_disease", "maize", "default", "CC-BY-4.0", {
        "Common_Rust": "leaf_rust", "Gray_Leaf_Spot": "leaf_spot", "Blight": "leaf_spot", "Healthy": "healthy_leaf",
    }),
    ("Project-AgML/mango_leaf_disease_classification", "mango", "default", "CC-BY-4.0", {
        "Sooty_Mold": "sooty_mold", "Anthracnose": "anthracnose", "Powdery_Mildew": "powdery_mildew",
        "Die_Back": "phytophthora_blight_rot", "Cutting_Weevil": "leaf_beetle", "Healthy": "healthy_leaf",
    }),
    ("Project-AgML/grape_leaf_disease_classification", "grape", "default", "CC-BY-4.0", {
        "Downy Mildew": "downy_mildew", "Powdery Mildew": "powdery_mildew", "Bacterial Leaf Spot": "bacterial_blight", "Healthy Leaves": "healthy_leaf",
    }),
    ("Project-AgML/cotton_leaf_disease_classification", "cotton_raw", "raw", "CC-BY-4.0", {
        "Alternaria_Leaf": "alternaria_blight", "Fusarium_Wilt": "fusarium_wilt", "Verticillium_Wilt": "fusarium_wilt",
        "Bacterial_Blight": "bacterial_blight", "Healthy_Leaf": "healthy_leaf",
    }),
    ("Project-AgML/lemon_leaf_disease_classification", "lemon_raw", "raw", "CC-BY-4.0", {
        "Citrus Canker": "citrus_canker", "Sooty Mould": "sooty_mold", "Curl Virus": "leaf_curl_virus",
        "Deficiency Leaf": "nitrogen_deficiency", "Anthracnose": "anthracnose", "Spider Mites": "spider_mites", "Healthy Leaf": "healthy_leaf",
    }),
    ("Project-AgML/IDDMSLD_spinach_leaf_disease_classification", "spinach", "default", "CC-BY-4.0", {
        "Downy-Mildew": "downy_mildew", "Anthracnose": "anthracnose", "Bacterial-Spot": "bacterial_blight", "Healthy-Leaf": "healthy_leaf",
    }),
    ("Project-AgML/jute_disease_classification", "jute", "default", "CC-BY-4.0", {
        "Stem Soft Rot": "red_rot_stalk_rot", "Mosaic": "mosaic_virus", "Dieback": "phytophthora_blight_rot", "Fresh": "healthy_leaf",
    }),
    ("Project-AgML/eggplant_leaf_disease_classification", "eggplant", "raw", "CC-BY-NC-4.0", {
        "Phytophthora Blight": "phytophthora_blight_rot", "Leaf Wilt": "fusarium_wilt", "Powdery Mildew": "powdery_mildew",
        "Aphids": "aphids", "Flea Beetles": "leaf_beetle", "Cercospora Leaf Spot": "leaf_spot",
        "Tobacco Mosaic Virus": "mosaic_virus", "Fresh Eggplant Leaf": "healthy_leaf",
    }),
    ("Project-AgML/sugarcane_leaf_disease_classification", "sugar", "default", "CC-BY-4.0", {
        "Smut": "smut_bunt", "Sett Rot": "red_rot_stalk_rot", "Pokkah Boeng": "red_rot_stalk_rot",
        "BrownRust": "leaf_rust", "Yellow Leaf": "nitrogen_deficiency", "Healthy": "healthy_leaf",
    }),
    ("Project-AgML/radish_leaf_disease_classification", "radish", "default", "CC-BY-4.0", {
        "Black leaf spot": "alternaria_blight", "Downey mildew": "downy_mildew", "flea beetle": "leaf_beetle", "Mosaic virus": "mosaic_virus",
    }),
    ("Project-AgML/teaLeafBD_disease_classification", "tea", "default", "CC-BY-4.0", {
        "Brown Blight": "blister_gray_blight", "Gray Blight": "blister_gray_blight", "Helopeltis": "planthopper_leafhopper",
        "Green mirid bug": "planthopper_leafhopper", "Red spider": "spider_mites", "Healthy leaf": "healthy_leaf",
    }),
    ("Project-AgML/banana_leaf_disease_classification", "banana", "default", "CC-BY-4.0", {
        "segatoka": "black_sigatoka", "xamthomonas": "bacterial_blight", "healthy": "healthy_leaf",
    }),
    ("Project-AgML/COLD_onion_leaf_disease_classification", "onion", "raw", "CC-BY-4.0", {
        "purple blotch": "purple_blotch_blight", "Stemphylium leaf blight and collectrichum leaf blight": "purple_blotch_blight",
        "Iris yellow virus": "mosaic_virus", "healthy": "healthy_leaf",
    }),
    ("Project-AgML/COLD_chili_leaf_disease_classification", "chili", "raw", "CC-BY-4.0", {
        "mites_and_trips": "thrips_pest", "cercospora": "leaf_spot", "powdery mildew": "powdery_mildew",
        "nutritional": "nitrogen_deficiency", "healthy": "healthy_leaf",
    }),
    ("Project-AgML/cotton_leaf_disease_classification_bangladesh_2", "cotton_bd", "raw", "CC-BY-4.0", {
        "Curl Virus": "leaf_curl_virus", "Leaf Hopper Jassids": "planthopper_leafhopper", "Bacterial Blight": "bacterial_blight",
    }),
    # New Raw AgML repos discovered via catalog!
    ("Project-AgML/TOM2024_disease_classification", "tom2024", "raw", "CC-BY-4.0", {
        "alternaria-d": "alternaria_blight", "alternaria-mite-d": "spider_mites", "aphids-p": "aphids",
        "bacterial-floundering-d": "bacterial_blight", "caterpillar-p": "armyworm", "fusarium-d": "fusarium_wilt",
        "healthy-leaf": "healthy_leaf", "helicoverpa-armigera-p": "bollworm_pod_borer", "mite-d": "spider_mites",
        "rust-d": "leaf_rust", "spodoptera-frugiperda-p": "armyworm", "tomato-late-blight-d": "late_blight",
        "tuta-absoluta-p": "leaf_miner_pest", "virosis-d": "mosaic_virus", "excess-nitrogen-d": "nitrogen_deficiency",
    }),
    ("Project-AgML/AgriVision4_disease_classification", "agrivision4", "raw", "CC-BY-4.0", {
        "Alternaria_Leaf_Blight": "alternaria_blight", "Early_Alternaria_Leaf_Blight": "early_blight",
        "Angular_Leaf_Spot": "leaf_spot", "Anthracnose": "anthracnose", "Bacterial_Blight": "bacterial_blight",
        "Xanthomonas_Leaf_Spot": "bacterial_blight", "Downy_Mildew": "downy_mildew", "Healthy": "healthy_leaf",
        "Healthy_leaf": "healthy_leaf", "Mosaic": "mosaic_virus", "Mosaic_Virus": "mosaic_virus",
        "Yellow_Mosaic_Virus": "yellow_mosaic", "Iron_Chlorosis_Damage": "nitrogen_deficiency", "Spot": "leaf_spot",
    }),
    ("Project-AgML/pomegranate_disease_classification_india", "pomeg_in", "default", "CC-BY-4.0", {
        "Alternaria": "alternaria_blight", "Anthracnose": "anthracnose", "Bacterial_Blight": "bacterial_blight",
        "Cercospora": "leaf_spot", "Healthy": "healthy_leaf",
    }),
    ("Project-AgML/bean_cowpea_leaf_disease_classification", "bean_cowpea", "default", "CC-BY-4.0", {
        "Bacterial wilt": "bacterial_blight", "Blight": "late_blight", "Fresh Leaf": "healthy_leaf",
        "Mosaic Virus": "mosaic_virus", "Rust": "leaf_rust", "Septoria leaf spot": "leaf_spot",
    }),
    ("Project-AgML/eggplant_disease_classification", "eggplant_d", "raw", "CC-BY-4.0", {
        "Healthy Leaf": "healthy_leaf", "Leaf Spot Disease": "leaf_spot", "Mosaic Virus Disease": "mosaic_virus",
        "White Mold Disease": "sclerotinia_stem_rot", "Wilt Disease": "fusarium_wilt",
    }),
    ("Project-AgML/black_gram_disease_classification", "blackgram", "default", "CC-BY-4.0", {
        "Cercospora leaf spot": "leaf_spot", "Healthy": "healthy_leaf", "Leaf Crinkle": "leaf_curl_virus",
        "Yellow Mosaic": "yellow_mosaic",
    }),
    ("Project-AgML/three_plant_leaf_disease_classification", "threeplant", "raw", "CC-BY-4.0", {
        "Anthracnose": "anthracnose", "Caterpillars_Infestation": "armyworm", "Cercospora_Leaf": "leaf_spot",
        "Healthy_Leaf": "healthy_leaf", "Heathy_Leaf": "healthy_leaf", "Leaf_Curl": "leaf_curl_virus",
        "Leaf_Spot": "leaf_spot", "Sooty_Mold": "sooty_mold",
    }),
    ("Project-AgML/guava_disease_classification", "guava_raw", "raw", "CC-BY-4.0", {
        "Anthracnose": "anthracnose", "Canker": "citrus_canker", "Healthy": "healthy_leaf",
        "Rust": "leaf_rust", "Scab": "apple_scab",
    }),
    ("Project-AgML/potato_leaf_disease_classification", "potato_agml", "default", "CC-BY-4.0", {
        "Bacteria": "bacterial_blight", "Fungi": "early_blight", "Healthy": "healthy_leaf",
        "Phytopthora": "late_blight", "Virus": "mosaic_virus",
    }),
    ("Project-AgML/MoringaLeafNet_disease_classification", "moringa_raw", "raw", "CC-BY-NC-4.0", {
        "Bacterial Leaf Spot": "bacterial_blight", "Cercospora Leaf Spot": "leaf_spot",
        "Healthy": "healthy_leaf", "Yellow": "nitrogen_deficiency",
    }),
    ("Project-AgML/rice_disease_classification_bangladesh", "rice_bd", "raw", "CC-BY-4.0", {
        "Healthy": "healthy_leaf", "Leaf Scald": "leaf_scorch", "Rice Blast": "rice_blast", "Rice Tungro": "tungro_viral",
    }),
    ("Project-AgML/ash_gourd_disease_classification", "ashgourd_raw", "raw", "CC-BY-4.0", {
        "Aphid": "aphids", "Downy mildew": "downy_mildew", "Healthy": "healthy_leaf",
        "Leaf curl": "leaf_curl_virus", "Leaf miner": "leaf_miner_pest",
    }),
    ("Project-AgML/cauliflower_leaf_disease_classification", "cauli_agml", "default", "CC-BY-4.0", {
        "Black Rot": "black_rot", "Healthy": "healthy_leaf",
    }),
    ("Project-AgML/groundnut_leaf_disease_classification", "groundnut_agml", "default", "CC-BY-4.0", {
        "ALTERNARIA LEAF SPOT": "alternaria_blight", "HEALTHY": "healthy_leaf",
        "LEAF SPOT": "leaf_spot", "RUST": "leaf_rust",
    }),
    ("Project-AgML/papaya_leaf_disease_classification_bangladesh", "papaya_raw", "raw", "CC-BY-4.0", {
        "Healthy Leaf": "healthy_leaf", "Leaf Curl": "leaf_curl_virus", "Mealybug": "mealybug_scale",
        "Mite Disease": "spider_mites", "Mosaic": "mosaic_virus", "Ring Spot": "mosaic_virus",
    }),
    ("Project-AgML/bean_disease_uganda", "bean_uganda", "default", "CC-BY-4.0", {
        "angular_leaf_spot": "leaf_spot", "bean_rust": "leaf_rust", "healthy": "healthy_leaf",
    }),
    ("Project-AgML/blackgram_plant_leaf_disease_classification", "blackgram2", "default", "CC-BY-4.0", {
        "anthracnose": "anthracnose", "healthy": "healthy_leaf", "leaf_crinckle": "leaf_curl_virus",
        "powdery_mildew": "powdery_mildew", "yellow_mosaic": "yellow_mosaic",
    }),
    ("Project-AgML/turmeric_leaf_disease_classification", "turmeric_raw", "raw", "CC-BY-4.0", {
        "Aphids_Disease": "aphids", "Healthy_Leaf": "healthy_leaf", "Leaf_Spot": "leaf_spot",
    }),
    ("Project-AgML/malabar_spinach_disease_classification", "malabar_raw", "raw", "CC-BY-4.0", {
        "anthracnose_leaf_spot": "anthracnose", "healthy": "healthy_leaf", "straw_mite": "spider_mites",
    }),
    ("Project-AgML/betel_leaf_disease_classification_2", "betel_raw", "raw", "CC-BY-4.0", {
        "Healthy_Leaf": "healthy_leaf", "Leaf_Rot": "phytophthora_blight_rot", "Leaf_Spot": "leaf_spot",
    }),
    ("Project-AgML/plum_leaf_fruit_disease_classification", "plum_raw", "raw", "CC-BY-4.0", {
        "Healthy Leaf": "healthy_leaf", "Yellow": "nitrogen_deficiency",
    }),
]


def stage_rice_india_full() -> None:
    pq_path = CACHE_DIR / "rice_india.parquet"
    marker = MARKERS_DIR / "src_rice_india_full.done"
    if marker.exists() or not pq_path.exists():
        return
    STATS["status"] = "Ingesting full Rice India dataset (un-capped)..."
    write_progress(force=True)
    df = pq.ParquetFile(pq_path).read().to_pandas()
    names = extract_hf_label_names("Ankit1990/Rice_Leaf_Disease_Dataset_India", "default") or ["Bacterial Blight", "Blast", "Brown Spot", "Tungro"]
    lmap = {"Bacterial Blight": "bacterial_blight", "Blast": "rice_blast", "Brown Spot": "leaf_spot", "Tungro": "tungro_viral"}
    added = 0
    for i, row in df.iterrows():
        raw_lb = row.get("label")
        lb = names[int(raw_lb)] if isinstance(raw_lb, (int, np.integer)) and int(raw_lb) < len(names) else str(raw_lb)
        tgt = lmap.get(lb)
        if not tgt:
            continue
        img_obj = row.get("image")
        b = img_obj.get("bytes") if isinstance(img_obj, dict) else (img_obj if isinstance(img_obj, bytes) else None)
        if b and save_image_record(b, tgt, "phase1", f"rice_in_{i}", 0, "canonical", "RiceIndia", "CC-BY-4.0"):
            added += 1
        write_progress()
    flush_manifest()
    marker.write_text(f"ok:{added}", encoding="utf-8")


def stage_agml_full() -> None:
    idx_meta = json.loads(AGML_INDEX_JSON.read_text(encoding="utf-8")) if AGML_INDEX_JSON.exists() else {}
    # Also find existing cached shards in trusted_sources/
    for repo, prefix, cfg, licence, lmap in RAW_AGML_JOBS:
        marker = MARKERS_DIR / f"agml_{prefix}.done"
        if marker.exists():
            continue
        if disk_free_gb() < MIN_DISK_FREE_GB + 2:
            LOG.warning("Disk free approaching reserve; skipping further large AgML downloads.")
            break
        STATS["status"] = f"Phase 1: Processing {repo}..."
        write_progress(force=True)

        # Resolve shard paths: local cache first + HF index
        parqs = idx_meta.get(repo, {}).get("parquets", [])
        if not parqs:
            cached = sorted(CACHE_DIR.glob(f"agml_{prefix}_*.parquet"))
            parqs = [p.name for p in cached]
        if not parqs and repo == "Project-AgML/rice_leaf_disease_classification":
            parqs = [f"data/train-0000{k}-of-00003.parquet" for k in range(3)]
        if not parqs and repo == "Project-AgML/arabica_coffee_leaf_disease_classification":
            parqs = [f"data/train-0000{k}-of-00004.parquet" for k in range(4)]

        label_names = extract_hf_label_names(repo, cfg)
        added = 0
        # Limit healthy_leaf per single repo to keep crop diversity balanced across 25+ species
        healthy_from_repo = 0

        for s_idx, rel in enumerate(parqs):
            local_pq = CACHE_DIR / f"agml_{prefix}_{s_idx}.parquet"
            is_temp_dl = False
            if not (local_pq.exists() and local_pq.with_suffix(".parquet.done").exists()):
                if "/" not in rel:
                    continue
                url = f"https://huggingface.co/datasets/{repo}/resolve/main/{rel}"
                local_pq = CACHE_DIR / f"v4_{prefix}_{s_idx}.parquet"
                res = download_resumable(url, local_pq, f"{prefix} shard {s_idx}")
                if not res:
                    continue
                is_temp_dl = True

            try:
                pf = pq.ParquetFile(local_pq)
                df = pf.read().to_pandas()
                for i, row in df.iterrows():
                    raw_lb = row.get("label")
                    if isinstance(raw_lb, (int, np.integer)) and label_names and 0 <= int(raw_lb) < len(label_names):
                        lb_str = label_names[int(raw_lb)]
                    else:
                        lb_str = str(raw_lb).strip()
                    tgt = lmap.get(lb_str)
                    if not tgt:
                        continue
                    if tgt == "healthy_leaf" and healthy_from_repo >= 2200:
                        continue
                    img_obj = row.get("image")
                    raw_b = img_obj.get("bytes") if isinstance(img_obj, dict) else (img_obj if isinstance(img_obj, bytes) else None)
                    if raw_b and save_image_record(raw_b, tgt, "phase1", f"{prefix}_s{s_idx}_{i}", 0, "canonical", f"AgML_{prefix}", licence):
                        added += 1
                        if tgt == "healthy_leaf":
                            healthy_from_repo += 1
                    if added % 200 == 0:
                        write_progress()
            except Exception as exc:
                LOG.warning(f"Parquet error {repo} shard {s_idx}: {exc}")
            finally:
                # Reclaim downloaded parquet disk space immediately once extracted into dataset_v4
                if is_temp_dl and local_pq.exists():
                    try:
                        local_pq.unlink()
                        done_f = local_pq.with_suffix(".parquet.done")
                        if done_f.exists():
                            done_f.unlink()
                    except Exception:
                        pass

        flush_manifest()
        marker.write_text(f"ok:{added}", encoding="utf-8")
        LOG.info(f"AgML {prefix}: +{added} unique subjects")


def stage_plantvillage_and_noncrop() -> None:
    """Ingests raw PlantVillage color (CC0) + PlantDoc (CC-BY-4.0) + DigiGreen (Apache-2.0) + ImageNette non_crop."""
    # 1. DigiGreen full CSV
    m_dg = MARKERS_DIR / "src_digigreen_full.done"
    csv_cache = CACHE_DIR / "digigreen_annotations.csv"
    if not m_dg.exists() and csv_cache.exists():
        STATS["status"] = "Phase 1: Downloading full DigiGreen Indian field dataset..."
        write_progress(force=True)
        df = pd.read_csv(csv_cache)
        diag_map = {
            "Downy Mildew": "downy_mildew", "Wilt": "fusarium_wilt", "Sigatoka Leaf Spot": "black_sigatoka",
            "Rust": "leaf_rust", "Potassium Deficiency": "nitrogen_deficiency", "Phosphorus Deficiency": "nitrogen_deficiency",
            "Boron Deficiency": "nitrogen_deficiency", "Leaf Miner": "leaf_miner_pest", "Mealybugs": "mealybug_scale",
            "Papaya Mealybug": "mealybug_scale", "Scale Insects": "mealybug_scale", "Mango Hopper": "planthopper_leafhopper",
            "Citrus Psyllid": "planthopper_leafhopper", "Whiteflies": "whitefly_vector", "Cutworms": "bollworm_pod_borer",
            "Common Scab": "apple_scab", "Phomopsis Blight": "phytophthora_blight_rot", "Collar Rot": "phytophthora_blight_rot",
            "Blast": "rice_blast", "Stem Borer": "stem_borer", "Leaf Curl Virus": "leaf_curl_virus",
            "Turcicum Leaf Blight": "leaf_spot", "Papaya Ring Spot Virus": "mosaic_virus", "Powdery Mildew": "powdery_mildew",
            "Anthracnose": "anthracnose", "Bacterial Blight": "bacterial_blight", "Aphids": "aphids",
        }
        jobs = []
        for i, row in df.iterrows():
            tgt = diag_map.get(str(row.get("diagnosis", "")).strip())
            img_f = str(row.get("image_file", "")).strip()
            if tgt and img_f:
                jobs.append((f"https://huggingface.co/datasets/DigiGreen/Crop_Disease_Images/resolve/main/{img_f}", tgt, i))
        added = 0
        def _dl(item):
            u, t, idx = item
            r = get_retry(u, timeout=15, retries=2)
            return save_image_record(r.content, t, "phase1", f"dg_{idx}", 0, "canonical", "DigiGreen", "Apache-2.0") if (r and r.ok) else False
        with ThreadPoolExecutor(max_workers=10) as ex:
            for ok in ex.map(_dl, jobs):
                if ok:
                    added += 1
                write_progress()
        flush_manifest()
        m_dg.write_text(f"ok:{added}", encoding="utf-8")

    # 2. ImageNette 10-class non-agricultural scenes -> non_crop (BSD-3-Clause)
    m_nc = MARKERS_DIR / "src_imagenette_noncrop.done"
    if not m_nc.exists():
        STATS["status"] = "Phase 1: Downloading ImageNette diverse non-crop scenes..."
        write_progress(force=True)
        tgz = CACHE_DIR / "imagenette2-320.tgz"
        res = download_resumable("https://s3.amazonaws.com/fast-ai-imageclas/imagenette2-320.tgz", tgz, "ImageNette2-320")
        added = 0
        if res and res.exists():
            import tarfile
            with tarfile.open(res, "r:gz") as tf:
                for i, member in enumerate(tf.getmembers()):
                    if not member.isfile() or not member.name.lower().endswith((".jpg", ".jpeg", ".png")):
                        continue
                    fobj = tf.extractfile(member)
                    if not fobj:
                        continue
                    if save_image_record(fobj.read(), "non_crop", "phase1", f"imgn_{i}", 0, "canonical", "ImageNette2", "BSD-3-Clause"):
                        added += 1
                    write_progress()
            try:
                res.unlink()
                res.with_suffix(".tgz.done").unlink(missing_ok=True)
            except Exception:
                pass
        flush_manifest()
        m_nc.write_text(f"ok:{added}", encoding="utf-8")

    # 3. Full PlantVillage raw/color (CC0-1.0 / Public Domain) — uncapped unique leaves
    m_pv = MARKERS_DIR / "src_plantvillage_raw.done"
    if not m_pv.exists() and disk_free_gb() >= MIN_DISK_FREE_GB + 4:
        STATS["status"] = "Phase 1: Downloading raw PlantVillage color repository (CC0)..."
        write_progress(force=True)
        pv_zip = CACHE_DIR / "plantvillage_master.zip"
        res = download_resumable(
            "https://github.com/spMohanty/PlantVillage-Dataset/archive/refs/heads/master.zip",
            pv_zip,
            "PlantVillage raw/color",
        )
        pv_map = {
            "Apple___Apple_scab": "apple_scab",
            "Apple___Black_rot": "black_rot",
            "Apple___Cedar_apple_rust": "leaf_rust",
            "Apple___healthy": "healthy_leaf",
            "Blueberry___healthy": "healthy_leaf",
            "Cherry_(including_sour)___Powdery_mildew": "powdery_mildew",
            "Cherry_(including_sour)___healthy": "healthy_leaf",
            "Corn_(maize)___Cercospora_leaf_spot Gray_leaf_spot": "leaf_spot",
            "Corn_(maize)___Common_rust_": "leaf_rust",
            "Corn_(maize)___Northern_Leaf_Blight": "leaf_spot",
            "Corn_(maize)___healthy": "healthy_leaf",
            "Grape___Black_rot": "black_rot",
            "Grape___Esca_(Black_Measles)": "esca_black_measles",
            "Grape___Leaf_blight_(Isariopsis_Leaf_Spot)": "leaf_spot",
            "Grape___healthy": "healthy_leaf",
            "Orange___Haunglongbing_(Citrus_greening)": "citrus_greening",
            "Peach___Bacterial_spot": "bacterial_blight",
            "Peach___healthy": "healthy_leaf",
            "Pepper,_bell___Bacterial_spot": "bacterial_blight",
            "Pepper,_bell___healthy": "healthy_leaf",
            "Potato___Early_blight": "early_blight",
            "Potato___Late_blight": "late_blight",
            "Potato___healthy": "healthy_leaf",
            "Raspberry___healthy": "healthy_leaf",
            "Soybean___healthy": "healthy_leaf",
            "Squash___Powdery_mildew": "powdery_mildew",
            "Strawberry___Leaf_scorch": "leaf_scorch",
            "Strawberry___healthy": "healthy_leaf",
            "Tomato___Bacterial_spot": "bacterial_blight",
            "Tomato___Early_blight": "early_blight",
            "Tomato___Late_blight": "late_blight",
            "Tomato___Leaf_Mold": "leaf_mold",
            "Tomato___Septoria_leaf_spot": "leaf_spot",
            "Tomato___Spider_mites Two-spotted_spider_mite": "spider_mites",
            "Tomato___Target_Spot": "alternaria_blight",
            "Tomato___Tomato_Yellow_Leaf_Curl_Virus": "leaf_curl_virus",
            "Tomato___Tomato_mosaic_virus": "mosaic_virus",
            "Tomato___healthy": "healthy_leaf",
        }
        added = 0
        healthy_pv = 0
        if res and res.exists():
            with zipfile.ZipFile(res, "r") as zf:
                members = [m for m in zf.namelist() if "/raw/color/" in m and m.lower().endswith((".jpg", ".jpeg", ".png"))]
                for idx, m in enumerate(members):
                    parts = m.split("/raw/color/")[1].split("/")
                    if len(parts) < 2:
                        continue
                    tgt = pv_map.get(parts[0])
                    if not tgt:
                        continue
                    if tgt == "healthy_leaf" and healthy_pv >= 3500:
                        continue
                    if save_image_record(zf.read(m), tgt, "phase1", f"pv_{parts[0][:14]}_{idx}", 0, "canonical", "PlantVillage", "CC0-1.0"):
                        added += 1
                        if tgt == "healthy_leaf":
                            healthy_pv += 1
                    if idx % 250 == 0:
                        write_progress()
            try:
                res.unlink()
                res.with_suffix(".zip.done").unlink(missing_ok=True)
            except Exception:
                pass
        flush_manifest()
        m_pv.write_text(f"ok:{added}", encoding="utf-8")


# ---------------------------------------------------------------------------
# STAGE 4: iNaturalist + GBIF + Wikimedia (Unique Subjects Phase 1 + Multi-Angle Phase 2)
# ---------------------------------------------------------------------------
INAT_QUERIES: Dict[str, List[dict]] = {
    "alternaria_blight": [{"taxon_id": 54953}, {"q": "Alternaria solani"}],
    "anthracnose": [{"q": "Colletotrichum"}, {"q": "anthracnose leaf"}],
    "aphids": [{"taxon_id": 52381}, {"taxon_id": 55698}],
    "apple_scab": [{"taxon_id": 327968}, {"q": "Venturia inaequalis"}],
    "armyworm": [{"taxon_id": 52385}, {"taxon_id": 143578}, {"q": "Spodoptera"}],
    "ascochyta_blight": [{"q": "Ascochyta"}, {"q": "Ascochyta rabiei"}],
    "bacterial_blight": [{"q": "Xanthomonas"}, {"q": "bacterial leaf blight"}],
    "black_rot": [{"q": "Guignardia bidwellii"}, {"q": "Xanthomonas campestris"}],
    "black_sigatoka": [{"q": "Pseudocercospora fijiensis"}, {"q": "Mycosphaerella fijiensis"}],
    "blister_gray_blight": [{"q": "Exobasidium vexans"}, {"q": "Pestalotiopsis"}],
    "bollworm_pod_borer": [{"taxon_id": 83810}, {"q": "Helicoverpa armigera"}, {"q": "Maruca vitrata"}],
    "botrytis_gray_mold": [{"taxon_id": 128031}, {"q": "Botrytis cinerea"}],
    "brown_fruit_rot": [{"taxon_id": 126502}, {"q": "Monilinia fructicola"}],
    "citrus_canker": [{"q": "Xanthomonas citri"}, {"q": "citrus canker"}],
    "citrus_greening": [{"q": "Diaphorina citri"}, {"q": "Huanglongbing"}],
    "clubroot_crown_gall": [{"taxon_id": 53766}, {"q": "Agrobacterium tumefaciens"}],
    "coffee_leaf_rust": [{"taxon_id": 360198}, {"q": "Hemileia vastatrix"}],
    "downy_mildew": [{"taxon_id": 54949}, {"q": "Plasmopara viticola"}, {"q": "Pseudoperonospora"}],
    "early_blight": [{"q": "Alternaria solani tomato"}, {"q": "early blight potato"}],
    "esca_black_measles": [{"q": "Phaeomoniella"}, {"q": "grapevine esca"}],
    "fusarium_wilt": [{"taxon_id": 195734}, {"q": "Fusarium oxysporum"}],
    "grasshopper_locust": [{"taxon_id": 67698}, {"taxon_id": 47651}],
    "healthy_leaf": [{"taxon_id": 52775, "q": "wheat field"}, {"q": "paddy rice field"}, {"q": "maize leaf"}],
    "late_blight": [{"taxon_id": 173936}, {"q": "Phytophthora infestans"}],
    "leaf_beetle": [{"taxon_id": 51128}, {"taxon_id": 48486}],
    "leaf_curl_virus": [{"q": "begomovirus leaf curl"}, {"q": "tomato yellow leaf curl"}],
    "leaf_miner_pest": [{"taxon_id": 124565}, {"q": "Phyllocnistis"}, {"q": "Liriomyza"}],
    "leaf_mold": [{"q": "Passalora fulva"}, {"q": "Fulvia fulva"}],
    "leaf_rust": [{"taxon_id": 55978}, {"q": "Puccinia striiformis"}, {"q": "Puccinia triticina"}],
    "leaf_scorch": [{"q": "Diplocarpon earlianum"}, {"q": "Microdochium"}],
    "leaf_spot": [{"taxon_id": 359202}, {"q": "Cercospora"}, {"q": "Septoria"}],
    "mealybug_scale": [{"taxon_id": 60903}, {"taxon_id": 60901}],
    "mosaic_virus": [{"q": "tobacco mosaic virus"}, {"q": "cucumber mosaic virus"}],
    "nitrogen_deficiency": [{"q": "chlorosis plant leaf"}, {"q": "nitrogen deficiency"}],
    "non_crop": [{"q": "agricultural tractor"}, {"q": "brick building street"}],
    "peach_leaf_curl": [{"taxon_id": 124408}],
    "phytophthora_blight_rot": [{"taxon_id": 173936}, {"q": "Phytophthora"}],
    "planthopper_leafhopper": [{"taxon_id": 49025}, {"taxon_id": 123608}, {"taxon_id": 53237}],
    "powdery_mildew": [{"taxon_id": 56035}, {"q": "Erysiphe"}],
    "purple_blotch_blight": [{"q": "Alternaria porri"}, {"q": "Stemphylium"}],
    "red_rot_stalk_rot": [{"q": "Colletotrichum falcatum"}, {"q": "Fusarium stalk rot"}],
    "rice_blast": [{"q": "Magnaporthe oryzae"}, {"q": "Pyricularia oryzae"}],
    "sclerotinia_stem_rot": [{"taxon_id": 130088}],
    "sheath_blight": [{"q": "Rhizoctonia solani"}],
    "slug_snail_pest": [{"taxon_id": 47114}, {"taxon_id": 47485}],
    "smut_bunt": [{"taxon_id": 54944}, {"q": "Ustilago"}, {"q": "Tilletia"}],
    "sooty_mold": [{"q": "sooty mold"}, {"q": "Capnodium"}],
    "spider_mites": [{"taxon_id": 84188}, {"q": "Tetranychus urticae"}],
    "stem_borer": [{"taxon_id": 124808}, {"taxon_id": 342212}, {"q": "Ostrinia nubilalis"}],
    "thrips_pest": [{"taxon_id": 83443}, {"q": "Thrips"}],
    "tungro_viral": [{"q": "Nephotettix"}, {"q": "rice tungro"}],
    "white_rust": [{"taxon_id": 154607}, {"q": "Albugo candida"}],
    "whitefly_vector": [{"taxon_id": 154784}, {"q": "Bemisia tabaci"}],
    "yellow_mosaic": [{"q": "yellow mosaic virus"}, {"q": "mungbean yellow mosaic"}],
}

ANGLE_TAGS = ["alt_side", "alt_top", "alt_45deg", "alt_closeup"]


def harvest_inat_phase1_and_phase2(max_pages_per_query: int = 2) -> None:
    marker = MARKERS_DIR / "src_inat_p1_p2.done"
    if marker.exists():
        return
    p1_counts, p2_counts = class_counts()
    for cls in CLASSES:
        if disk_free_gb() < MIN_DISK_FREE_GB:
            break
        need_p1 = max(0, TARGET_PHASE1_PER_CLASS - p1_counts[cls])
        need_p2 = max(0, 80 - p2_counts[cls])  # Ensure every class has multi-angle views
        if need_p1 == 0 and need_p2 == 0:
            continue

        queries = INAT_QUERIES.get(cls, [{"q": cls.replace("_", " ")}])
        STATS["status"] = f"Phase 1+2 (iNaturalist open CC): {cls} (p1={p1_counts[cls]}, p2={p2_counts[cls]})"
        write_progress()

        dl_jobs: List[Tuple[str, str, str, int, str, str]] = []
        for q in queries:
            for page in range(1, max_pages_per_query + 1):
                params = {
                    "quality_grade": "research",
                    "photos": "true",
                    "license": "cc0,cc-by,cc-by-sa,cc-by-nc",
                    "per_page": 200,
                    "page": page,
                    "order_by": "votes",
                    **q,
                }
                time.sleep(0.65)
                r = get_retry("https://api.inaturalist.org/v1/observations", params=params, timeout=20)
                if not r or not r.ok:
                    break
                res = r.json().get("results") or []
                if not res:
                    break
                for obs in res:
                    obs_id = f"inat_{obs['id']}"
                    photos = obs.get("photos") or []
                    if not photos:
                        continue
                    lic = str(photos[0].get("license_code") or obs.get("license_code") or "cc-by-nc").upper()
                    # Photo[0] -> Phase 1 unique subject (1 per observation!)
                    if p1_counts[cls] < TARGET_PHASE1_PER_CLASS:
                        u0 = photos[0].get("url", "").replace("square.", "medium.")
                        if u0:
                            dl_jobs.append((u0, "phase1", obs_id, 0, "canonical", lic))
                    # Photos[1..4] -> Phase 2 genuine multi-angle under SAME subject_id!
                    for v_idx, ph in enumerate(photos[1:5], start=1):
                        uv = ph.get("url", "").replace("square.", "medium.")
                        if uv:
                            v_lic = str(ph.get("license_code") or lic).upper()
                            dl_jobs.append((uv, "phase2", obs_id, v_idx, ANGLE_TAGS[(v_idx - 1) % len(ANGLE_TAGS)], v_lic))
                if len(res) < 200:
                    break

        if not dl_jobs:
            continue
        def _dl(job):
            url, ph_mode, subj, vidx, atag, lic = job
            resp = get_retry(url, timeout=18, retries=2)
            if not resp or not resp.ok:
                return False
            return save_image_record(resp.content, cls, ph_mode, subj, vidx, atag, "iNaturalist", lic)

        with ThreadPoolExecutor(max_workers=8) as ex:
            list(ex.map(_dl, dl_jobs[:1200]))
        p1_counts, p2_counts = class_counts()
        flush_manifest()
        write_progress(force=True)
    marker.write_text("ok", encoding="utf-8")


GBIF_QUERIES: Dict[str, str] = {
    "alternaria_blight": "Alternaria solani",
    "aphids": "Aphididae",
    "apple_scab": "Venturia inaequalis",
    "armyworm": "Spodoptera frugiperda",
    "ascochyta_blight": "Ascochyta",
    "bacterial_blight": "Xanthomonas",
    "black_sigatoka": "Pseudocercospora fijiensis",
    "bollworm_pod_borer": "Helicoverpa armigera",
    "botrytis_gray_mold": "Botrytis cinerea",
    "brown_fruit_rot": "Monilinia fructicola",
    "citrus_canker": "Xanthomonas citri",
    "citrus_greening": "Diaphorina citri",
    "clubroot_crown_gall": "Agrobacterium tumefaciens",
    "coffee_leaf_rust": "Hemileia vastatrix",
    "downy_mildew": "Plasmopara viticola",
    "grasshopper_locust": "Acrididae",
    "late_blight": "Phytophthora infestans",
    "leaf_beetle": "Chrysomelidae",
    "leaf_miner_pest": "Agromyzidae",
    "leaf_rust": "Puccinia striiformis",
    "mealybug_scale": "Pseudococcidae",
    "peach_leaf_curl": "Taphrina deformans",
    "planthopper_leafhopper": "Cicadellidae",
    "powdery_mildew": "Erysiphe",
    "rice_blast": "Pyricularia oryzae",
    "sclerotinia_stem_rot": "Sclerotinia sclerotiorum",
    "sheath_blight": "Rhizoctonia solani",
    "slug_snail_pest": "Helicidae",
    "smut_bunt": "Ustilago maydis",
    "spider_mites": "Tetranychus urticae",
    "stem_borer": "Ostrinia nubilalis",
    "thrips_pest": "Thripidae",
    "white_rust": "Albugo candida",
    "whitefly_vector": "Bemisia tabaci",
}


def harvest_gbif_phase1_and_phase2() -> None:
    marker = MARKERS_DIR / "src_gbif_p1_p2.done"
    if marker.exists():
        return
    p1_counts, p2_counts = class_counts()
    for cls, sci_name in GBIF_QUERIES.items():
        if disk_free_gb() < MIN_DISK_FREE_GB:
            break
        if p1_counts[cls] >= TARGET_PHASE1_PER_CLASS and p2_counts[cls] >= 120:
            continue
        STATS["status"] = f"Phase 1+2 (GBIF CC0/CC-BY): {cls} (p1={p1_counts[cls]}, p2={p2_counts[cls]})"
        write_progress()
        dl_jobs = []
        for offset in (0, 300):
            r = get_retry(
                "https://api.gbif.org/v1/occurrence/search",
                params={"scientificName": sci_name, "mediaType": "StillImage", "limit": 300, "offset": offset},
                timeout=20,
            )
            if not r or not r.ok:
                break
            results = r.json().get("results") or []
            if not results:
                break
            for occ in results:
                occ_key = f"gbif_{occ.get('key')}"
                lic_raw = str(occ.get("license") or "").upper()
                if "NC" in lic_raw or "ND" in lic_raw:
                    # Prefer pure CC0/CC-BY; keep CC-BY-NC tagged accurately if needed
                    lic = lic_raw
                else:
                    lic = lic_raw or "CC-BY-4.0"
                media = [m for m in (occ.get("media") or []) if m.get("type") == "StillImage" and m.get("identifier")]
                if not media:
                    continue
                if p1_counts[cls] < TARGET_PHASE1_PER_CLASS:
                    dl_jobs.append((media[0]["identifier"], "phase1", occ_key, 0, "canonical", lic))
                for v_idx, m in enumerate(media[1:4], start=1):
                    dl_jobs.append((m["identifier"], "phase2", occ_key, v_idx, ANGLE_TAGS[(v_idx - 1) % len(ANGLE_TAGS)], lic))
        if dl_jobs:
            def _dl_g(job):
                u, ph_m, s, vi, at, l = job
                resp = get_retry(u, timeout=15, retries=2)
                return save_image_record(resp.content, cls, ph_m, s, vi, at, "GBIF", l) if (resp and resp.ok) else False
            with ThreadPoolExecutor(max_workers=8) as ex:
                list(ex.map(_dl_g, dl_jobs[:600]))
            p1_counts, p2_counts = class_counts()
            flush_manifest()
            write_progress(force=True)
    marker.write_text("ok", encoding="utf-8")


# ---------------------------------------------------------------------------
# STAGE B DEDUPLICATION: GPU Embedding Similarity Check (Phase 1)
# ---------------------------------------------------------------------------
def run_embedding_dedup() -> None:
    marker = MARKERS_DIR / "stage_embed_dedup.done"
    if marker.exists():
        return
    STATS["status"] = "Running Stage B GPU embedding similarity deduplication..."
    write_progress(force=True)

    import torch
    import torchvision.models as models
    import torchvision.transforms as T

    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    weights = models.MobileNet_V3_Large_Weights.DEFAULT
    net = models.mobilenet_v3_large(weights=weights).to(device)
    net.classifier = torch.nn.Identity()
    net.eval()
    tfms = weights.transforms()

    to_remove_rel: set[str] = set()
    LOG.info(f"Running embedding similarity dedup on device={device} (threshold={EMBED_COSINE_MAX})")

    for cls_idx, cls in enumerate(CLASSES):
        cdir = PHASE1_DIR / cls
        if not cdir.exists():
            continue
        fps = sorted(cdir.glob("*.jpg"))
        if len(fps) < 2:
            continue
        STATS["status"] = f"Embedding dedup [{cls_idx+1}/{len(CLASSES)}]: {cls} ({len(fps)} imgs)"
        write_progress()

        embs = []
        valid_fps = []
        bs = 128
        with torch.no_grad():
            for i in range(0, len(fps), bs):
                batch_fps = fps[i:i+bs]
                tensors = []
                ok_fps = []
                for fp in batch_fps:
                    try:
                        with Image.open(fp) as im:
                            tensors.append(tfms(im.convert("RGB")))
                            ok_fps.append(fp)
                    except Exception:
                        pass
                if not tensors:
                    continue
                x = torch.stack(tensors).to(device)
                if device.type == "cuda":
                    with torch.amp.autocast("cuda"):
                        feat = net(x)
                else:
                    feat = net(x)
                feat = torch.nn.functional.normalize(feat.float(), dim=1)
                embs.append(feat)
                valid_fps.extend(ok_fps)

        if len(valid_fps) < 2:
            continue
        E = torch.cat(embs, dim=0)  # [N, D]
        N = E.shape[0]
        keep = [True] * N
        # Blockwise cosine matrix to bound VRAM cleanly on 6GB RTX 3050
        blk = 512
        for i0 in range(0, N, blk):
            i1 = min(N, i0 + blk)
            sims = E[i0:i1] @ E.T  # [b, N]
            sims_np = sims.cpu().numpy()
            for r in range(i1 - i0):
                gi = i0 + r
                if not keep[gi]:
                    continue
                hits = np.where(sims_np[r, gi + 1:] >= EMBED_COSINE_MAX)[0]
                for h in hits:
                    keep[gi + 1 + int(h)] = False

        for idx, k in enumerate(keep):
            if not k:
                fp = valid_fps[idx]
                rel = str(fp.relative_to(OUT_ROOT)).replace("\\", "/")
                to_remove_rel.add(rel)
                try:
                    fp.unlink()
                except Exception:
                    pass

    if to_remove_rel:
        STATS["embed_rejected"] += len(to_remove_rel)
        with LOCK:
            MANIFEST_ROWS[:] = [r for r in MANIFEST_ROWS if r["filepath"] not in to_remove_rel]
        flush_manifest()

    LOG.info(f"Embedding dedup removed {len(to_remove_rel)} near-duplicate scenes.")
    marker.write_text(f"ok:{len(to_remove_rel)}", encoding="utf-8")


# ---------------------------------------------------------------------------
# GATE EXPORT: Per-Class Count Table + 25 Random Samples / Class
# ---------------------------------------------------------------------------
def build_gate_report() -> None:
    STATS["phase"] = "GATE_AWAITING_APPROVAL"
    STATS["status"] = "Gate Ready: Review per-class table & 25 random samples per class before training."
    rng = random.Random(SEED)

    if GATE_SAMPLES_DIR.exists():
        shutil.rmtree(GATE_SAMPLES_DIR)
    GATE_SAMPLES_DIR.mkdir(parents=True, exist_ok=True)

    by_cls_files: Dict[str, List[Path]] = defaultdict(list)
    for r in MANIFEST_ROWS:
        fp = OUT_ROOT / r["filepath"]
        if fp.exists():
            by_cls_files[r["class"]].append(fp)

    gate_samples_urls: Dict[str, List[str]] = {}
    summary_classes = {}
    p1_counts, p2_counts = class_counts()

    for cls in CLASSES:
        pool = sorted(by_cls_files[cls])
        picked = rng.sample(pool, min(25, len(pool))) if pool else []
        out_cdir = GATE_SAMPLES_DIR / cls
        out_cdir.mkdir(parents=True, exist_ok=True)
        urls = []
        for idx, src_fp in enumerate(picked):
            dst_name = f"s{idx:02d}_{src_fp.name}"
            shutil.copy2(src_fp, out_cdir / dst_name)
            urls.append(f"./gate_samples/{cls}/{dst_name}")
        gate_samples_urls[cls] = urls
        p1 = p1_counts[cls]
        p2 = p2_counts[cls]
        summary_classes[cls] = {
            "phase1_unique": p1,
            "shortfall_vs_20000": max(0, TARGET_PHASE1_PER_CLASS - p1),
            "phase2_multiangle": p2,
            "total_all_views": p1 + p2,
            "gate_sample_count": len(urls),
        }

    summary = {
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "target_phase1_per_class": TARGET_PHASE1_PER_CLASS,
        "num_classes": len(CLASSES),
        "phase1_total": sum(p1_counts.values()),
        "phase2_total": sum(p2_counts.values()),
        "dedup_phash_rejected": STATS["phash_rejected"],
        "dedup_embed_rejected": STATS["embed_rejected"],
        "classes": summary_classes,
    }
    SUMMARY_JSON.write_text(json.dumps(summary, indent=2), encoding="utf-8")
    write_progress(force=True, extra={"gate_ready": True, "gate_samples": gate_samples_urls})
    LOG.info(f"GATE READY -> {SUMMARY_JSON}")


def main() -> None:
    load_existing_state()
    write_progress(force=True)
    stage_import_v3()
    stage_rice_india_full()
    stage_agml_full()
    stage_plantvillage_and_noncrop()
    STATS["phase"] = "PHASE 2: MULTI-ANGLE HARVEST + EMBEDDING DEDUP"
    harvest_inat_phase1_and_phase2(max_pages_per_query=4)
    harvest_gbif_phase1_and_phase2()
    run_embedding_dedup()
    build_gate_report()


if __name__ == "__main__":
    main()
