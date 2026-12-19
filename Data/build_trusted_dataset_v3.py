"""
AGROVISION Expanded Multi-Source Trusted Pathology & Pest Dataset Curator (v3)
==============================================================================
Expands Vision AI coverage across the full 104-Crop Disease Index (50+ classes)
using strictly verified, non-synthetic, SHA-256 + perceptual dHash deduplicated
sources while holding out prototype/samples/* from all train/val/test splits:

  1. Existing verified dataset_v2_staging (~9.8k deduplicated raw images from
     PlantVillage, PlantDoc, Rice India, DigiGreen, RatnambarBaghel, BeejX,
     INRIA Wheat, Maize N-Def, Dhan-Shomadhan, SWIN-SHARP, Bindiya22, Imagenette)
  2. Peer-reviewed Project-AgML HuggingFace Parquets (RAW / non-augmented):
     - banana_leaf_disease_classification (Black Sigatoka, Banana Bacterial Wilt)
     - COLD_chili_leaf_disease_classification (Cercospora, Nutritional, Thrips, Powdery)
     - COLD_onion_leaf_disease_classification (Purple Blotch / Stemphylium, Iris Virus)
     - grape_leaf_disease_classification (Downy Mildew, Powdery Mildew, Bacterial Spot)
     - cotton_leaf_disease_classification [raw] (Alternaria Leaf, Fusarium/Verticillium Wilt, BLB)
     - lentil_disease_classification (Ascochyta Blight, Lentil Rust, Powdery Mildew)
     - mango_leaf_disease_classification (Sooty Mold, Anthracnose, Die Back, Powdery Mildew, Cutting Weevil)
     - corn_maize_leaf_disease (Common Rust, Leaf Blight, Gray Leaf Spot)
     - rice_leaf_disease_classification (Sheath Blight, Leaf Blast, Brown Spot, Leaf Scald, BLB)
     - sugarcane_leaf_disease_classification (Sugarcane Smut, Sett/Red Rot, Pokkah Boeng, BrownRust, Yellow Leaf)
     - teaLeafBD_disease_classification (Tea Brown/Gray Blight, Helopeltis/Mirid, Red Spider)
     - lemon_leaf_disease_classification [raw] (Citrus Canker, Curl Virus, Sooty Mould, Deficiency, Anthracnose)
     - IDDMSLD_spinach_leaf_disease_classification (Spinach Downy Mildew, Anthracnose, Bacterial Spot)
     - eggplant_leaf_disease_classification [raw] (Phytophthora Blight, Leaf Wilt, Cercospora, Aphids, Flea Beetles)
     - cotton_leaf_disease_classification_bangladesh_2 [raw] (Curl Virus, Jassids Leafhopper, BLB)
     - jute_disease_classification (Jute Stem Soft Rot, Dieback, Mosaic)
     - plant_leaf_disease_classification (Downy Mildew, Fusarium Wilt, Tomato Leaf Curl, Black Rot)
     - radish_leaf_disease_classification (Alternaria Black Spot, Downy Mildew, Flea Beetle, Mosaic)
     - arabica_coffee_leaf_disease_classification (Coffee Leaf Rust Hemileia, Coffee Leaf Miner)
  3. Research-Grade Botanical & Pest Photography (iNaturalist API v1 + Wikimedia Commons):
     - peach_leaf_curl (Taphrina deformans)
     - white_rust (Albugo candida)
     - botrytis_gray_mold (Botrytis cinerea)
     - brown_fruit_rot (Monilinia fructicola/laxa + pomegranate fruit rot)
     - sclerotinia_stem_rot (Sclerotinia sclerotiorum)
     - smut_bunt (Ustilago / Claviceps ergot + Sugarcane Smut)
     - clubroot_crown_gall (Plasmodiophora / Agrobacterium crown gall)
     - mealybug_scale (Pseudococcidae / Coccoidea)
     - bollworm_pod_borer (Helicoverpa armigera / Noctuidae larvae)
     - stem_borer (Pyralid / Crambid stem borers: Scirpophaga, Chilo, Ostrinia, Diatraea)
     - whitefly_vector (Bemisia tabaci / Trialeurodes / Aleurocanthus)
     - thrips_pest (Thysanoptera / Frankliniella / Scirtothrips)
     - planthopper_leafhopper (Cicadellidae / Delphacidae / Helopeltis)
     - leaf_miner_pest (Agromyzidae / Phyllocnistis / Leucoptera)

Outputs:
  D:/Projects/Future Agritech/Data/dataset_v3_staging/{class_name}/*.jpg
  D:/Projects/Future Agritech/Data/dataset_v3/{train,val,test}/{class_name}/*.jpg
  D:/Projects/Future Agritech/Data/dataset_v3_manifest.json
"""

from __future__ import annotations

import hashlib
import io
import json
import random
import shutil
import threading
import time
import zipfile
from collections import defaultdict
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from typing import Dict, List, Optional, Tuple

import numpy as np
import pandas as pd
import pyarrow.parquet as pq
import requests
from PIL import Image, ImageOps

DATA_ROOT = Path(r"D:\Projects\Future Agritech\Data")
CACHE_DIR = DATA_ROOT / "trusted_sources"
V2_STAGING_DIR = DATA_ROOT / "dataset_v2_staging"
STAGING_DIR = DATA_ROOT / "dataset_v3_staging"
OUT_DIR = DATA_ROOT / "dataset_v3"
MANIFEST_PATH = DATA_ROOT / "dataset_v3_manifest.json"
PROTO_SAMPLES_DIR = Path(r"D:\Projects\Future Agritech\prototype\samples")

SEED = 42
MAX_PER_CLASS = 340
MIN_CLASS_COUNT = 80
TRAIN_FRAC = 0.76
VAL_FRAC = 0.12
MAX_IMAGE_EDGE = 448

SESSION = requests.Session()
SESSION.headers.update({"User-Agent": "AgroVisionTrustedCurator/3.0 (Agricultural Research)"})

# Complete 52-Class Expanded Pathology, Pest, Nutrient & Rejection Taxonomy
CLASSES = [
    "alternaria_blight",
    "anthracnose",
    "aphids",
    "apple_scab",
    "armyworm",
    "ascochyta_blight",
    "bacterial_blight",
    "black_rot",
    "black_sigatoka",
    "blister_gray_blight",
    "bollworm_pod_borer",
    "botrytis_gray_mold",
    "brown_fruit_rot",
    "citrus_canker",
    "citrus_greening",
    "clubroot_crown_gall",
    "coffee_leaf_rust",
    "downy_mildew",
    "early_blight",
    "esca_black_measles",
    "fusarium_wilt",
    "grasshopper_locust",
    "healthy_leaf",
    "late_blight",
    "leaf_beetle",
    "leaf_curl_virus",
    "leaf_miner_pest",
    "leaf_mold",
    "leaf_rust",
    "leaf_scorch",
    "leaf_spot",
    "mealybug_scale",
    "mosaic_virus",
    "nitrogen_deficiency",
    "non_crop",
    "peach_leaf_curl",
    "phytophthora_blight_rot",
    "planthopper_leafhopper",
    "powdery_mildew",
    "purple_blotch_blight",
    "red_rot_stalk_rot",
    "rice_blast",
    "sclerotinia_stem_rot",
    "sheath_blight",
    "slug_snail_pest",
    "smut_bunt",
    "sooty_mold",
    "spider_mites",
    "stem_borer",
    "thrips_pest",
    "tungro_viral",
    "white_rust",
    "whitefly_vector",
    "yellow_mosaic",
]

LOCK = threading.Lock()
SEEN_HASHES: set[str] = set()
SEEN_DHASHES: set[int] = set()
HOLDOUT_HASHES: set[str] = set()
HOLDOUT_DHASHES: set[int] = set()
PROVENANCE: Dict[str, Dict[str, int]] = defaultdict(lambda: defaultdict(int))


def compute_dhash(img: Image.Image) -> int:
    g = img.convert("L").resize((9, 8), Image.Resampling.BILINEAR)
    px = list(g.get_flattened_data()) if hasattr(g, "get_flattened_data") else list(g.getdata())
    bits = 0
    for row in range(8):
        base = row * 9
        for col in range(8):
            if px[base + col] > px[base + col + 1]:
                bits |= 1 << (row * 8 + col)
    return bits


def load_holdouts_and_existing() -> None:
    if PROTO_SAMPLES_DIR.exists():
        for p in PROTO_SAMPLES_DIR.glob("*"):
            if p.is_file():
                b = p.read_bytes()
                HOLDOUT_HASHES.add(hashlib.sha256(b).hexdigest())
                try:
                    with Image.open(io.BytesIO(b)) as im:
                        HOLDOUT_DHASHES.add(compute_dhash(ImageOps.exif_transpose(im)))
                except Exception:
                    pass

    STAGING_DIR.mkdir(parents=True, exist_ok=True)
    for cls_dir in STAGING_DIR.iterdir():
        if not cls_dir.is_dir():
            continue
        for p in cls_dir.glob("*.jpg"):
            tag = p.name.split("__")[0]
            PROVENANCE[cls_dir.name][tag] += 1
            try:
                b = p.read_bytes()
                SEEN_HASHES.add(hashlib.sha256(b).hexdigest())
                with Image.open(io.BytesIO(b)) as im:
                    SEEN_DHASHES.add(compute_dhash(im))
            except Exception:
                pass
    tot = sum(sum(v.values()) for v in PROVENANCE.values())
    print(f"[Init] Holdouts={len(HOLDOUT_HASHES)} prototypes | Existing v3 staged={tot} across {len(PROVENANCE)} dirs")


def count_staged(cls_name: str, source_tag: Optional[str] = None) -> int:
    d = STAGING_DIR / cls_name
    if not d.exists():
        return 0
    if source_tag is None:
        return sum(1 for _ in d.glob("*.jpg"))
    pref = f"{source_tag}__"
    return sum(1 for p in d.glob("*.jpg") if p.name.startswith(pref))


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


def download_resumable(url: str, dest: Path, label: str) -> Path:
    done = dest.with_suffix(dest.suffix + ".done")
    if dest.exists() and done.exists() and dest.stat().st_size > 1024:
        print(f"[Cache] Using {label}: {dest.name} ({dest.stat().st_size / 1048576:.1f} MB)")
        return dest

    dest.parent.mkdir(parents=True, exist_ok=True)
    tmp = dest.with_suffix(dest.suffix + ".part")
    print(f"[Download] {label} -> {dest.name}...")
    t0 = time.time()
    last_err = None
    for att in range(5):
        try:
            existing = tmp.stat().st_size if tmp.exists() else 0
            headers = {"Range": f"bytes={existing}-"} if existing > 0 else {}
            with SESSION.get(url, headers=headers, stream=True, timeout=60) as resp:
                if resp.status_code == 416:
                    last_err = None
                    break
                resp.raise_for_status()
                mode = "ab" if (resp.status_code == 206 and existing > 0) else "wb"
                if mode == "wb":
                    existing = 0
                with open(tmp, mode) as f:
                    for chunk in resp.iter_content(chunk_size=512 * 1024):
                        if chunk:
                            f.write(chunk)
                            existing += len(chunk)
            last_err = None
            break
        except Exception as exc:
            last_err = exc
            print(f"  retry {att + 1}/5 for {label}: {exc}")
            time.sleep(2.5)
    if last_err is not None or not tmp.exists() or tmp.stat().st_size < 1024:
        raise RuntimeError(f"Download failed for {label}: {last_err}")
    if dest.exists():
        dest.unlink()
    tmp.rename(dest)
    done.write_text("ok", encoding="utf-8")
    print(f"[Download] Done {label}: {dest.stat().st_size / 1048576:.1f} MB in {time.time() - t0:.1f}s")
    return dest


def save_clean_image(raw_bytes: bytes, target_cls: str, source_tag: str, hint: str) -> bool:
    if target_cls not in CLASSES or not raw_bytes or len(raw_bytes) < 1024:
        return False
    raw_sha = hashlib.sha256(raw_bytes).hexdigest()
    with LOCK:
        if raw_sha in HOLDOUT_HASHES or raw_sha in SEEN_HASHES:
            return False
    try:
        with Image.open(io.BytesIO(raw_bytes)) as img:
            img = ImageOps.exif_transpose(img).convert("RGB")
            w, h = img.size
            if min(w, h) < 48 or max(w, h) > 12000:
                return False
            extrema = img.getextrema()
            if all(lo == hi for (lo, hi) in extrema):
                return False
            dh = compute_dhash(img)
            if dh in HOLDOUT_DHASHES or any((dh ^ hd).bit_count() <= 2 for hd in HOLDOUT_DHASHES):
                return False
            if max(w, h) > MAX_IMAGE_EDGE:
                scale = MAX_IMAGE_EDGE / float(max(w, h))
                img = img.resize((max(48, int(w * scale)), max(48, int(h * scale))), Image.Resampling.LANCZOS)
            buf = io.BytesIO()
            img.save(buf, format="JPEG", quality=90, optimize=True)
            clean_bytes = buf.getvalue()
    except Exception:
        return False

    with LOCK:
        if raw_sha in SEEN_HASHES or dh in SEEN_DHASHES:
            return False
        SEEN_HASHES.add(raw_sha)
        SEEN_DHASHES.add(dh)
        d = STAGING_DIR / target_cls
        d.mkdir(parents=True, exist_ok=True)
        safe_hint = "".join(ch if ch.isalnum() or ch in ("_", "-") else "_" for ch in str(hint))[:32]
        (d / f"{source_tag}__{safe_hint}__{raw_sha[:10]}.jpg").write_bytes(clean_bytes)
        PROVENANCE[target_cls][source_tag] += 1
    return True


def is_clean_legacy_file(cls_name: str, path: Path) -> bool:
    # Filter microscope slide powdery mildew images lacking foliage hues
    if cls_name == "powdery_mildew" and path.name.startswith("legacy_clean__powdery_mildew_inat_"):
        try:
            arr = np.asarray(Image.open(path).convert("RGB").resize((64, 64)))
            g_ratio = float((arr[:, :, 1] > arr[:, :, 0]).mean())
            if g_ratio < 0.45:
                return False
        except Exception:
            return False
    return True


# ---------------------------------------------------------------------------
# STAGE 1: Import already-curated v2 staging safely into v3 staging
# ---------------------------------------------------------------------------
def stage_from_v2() -> None:
    if not V2_STAGING_DIR.exists():
        return
    remap = {
        "thrips": "thrips_pest",
        "whitefly": "whitefly_vector",
    }
    imported = 0
    for cls_dir in sorted(V2_STAGING_DIR.iterdir()):
        if not cls_dir.is_dir():
            continue
        target_cls = remap.get(cls_dir.name, cls_dir.name)
        if target_cls not in CLASSES:
            continue
        for fp in sorted(cls_dir.glob("*.jpg")):
            if not is_clean_legacy_file(target_cls, fp):
                continue
            tag = fp.name.split("__")[0]
            hint = fp.stem.replace(f"{tag}__", "")
            if save_clean_image(fp.read_bytes(), target_cls, tag, hint):
                imported += 1
    print(f"[Stage 1] Imported {imported} curated images from dataset_v2_staging.")


# ---------------------------------------------------------------------------
# STAGE 2: Extra DigiGreen Real Indian Smallholder Field Images
# ---------------------------------------------------------------------------
def stage_digigreen_expanded() -> None:
    csv_cache = CACHE_DIR / "digigreen_annotations.csv"
    if not csv_cache.exists():
        return
    df = pd.read_csv(csv_cache)
    diag_map = {
        "Downy Mildew": "downy_mildew",
        "Wilt": "fusarium_wilt",
        "Sigatoka Leaf Spot": "black_sigatoka",
        "Rust": "leaf_rust",
        "Potassium Deficiency": "nitrogen_deficiency",
        "Phosphorus Deficiency": "nitrogen_deficiency",
        "Boron Deficiency": "nitrogen_deficiency",
        "Leaf Miner": "leaf_miner_pest",
        "Mealybugs": "mealybug_scale",
        "Papaya Mealybug": "mealybug_scale",
        "Scale Insects": "mealybug_scale",
        "Mango Hopper": "planthopper_leafhopper",
        "Citrus Psyllid": "planthopper_leafhopper",
        "Whiteflies": "whitefly_vector",
        "Cutworms": "bollworm_pod_borer",
        "Common Scab": "apple_scab",
        "Phomopsis Blight": "phytophthora_blight_rot",
        "Collar Rot": "phytophthora_blight_rot",
        "Blast": "rice_blast",
        "Stem Borer": "stem_borer",
        "Leaf Curl Virus": "leaf_curl_virus",
        "Turcicum Leaf Blight": "leaf_spot",
        "Papaya Ring Spot Virus": "mosaic_virus",
    }
    caps = defaultdict(lambda: 65)
    jobs = []
    rng = random.Random(SEED + 301)
    idxs = list(range(len(df)))
    rng.shuffle(idxs)
    got = defaultdict(int)
    for i in idxs:
        row = df.iloc[i]
        diag = str(row.get("diagnosis", "")).strip()
        target = diag_map.get(diag)
        img_file = str(row.get("image_file", "")).strip()
        if not target or not img_file:
            continue
        if got[target] >= caps[target] or count_staged(target, "digigreen_v3") >= caps[target]:
            continue
        got[target] += 1
        jobs.append((f"https://huggingface.co/datasets/DigiGreen/Crop_Disease_Images/resolve/main/{img_file}", target, i))

    print(f"[Stage 2] Downloading {len(jobs)} expanded DigiGreen Indian field photos...")
    def _dl(job):
        url, cls, idx = job
        r = get_retry(url, timeout=20)
        return save_clean_image(r.content, cls, "digigreen_v3", str(idx)) if (r and r.ok) else False

    saved = 0
    with ThreadPoolExecutor(max_workers=5) as ex:
        for ok in ex.map(_dl, jobs):
            if ok:
                saved += 1
    print(f"[Stage 2] DigiGreen expanded saved {saved} field photos.")


# ---------------------------------------------------------------------------
# STAGE 3: Peer-Reviewed Project-AgML Parquets (Strictly RAW Non-Augmented!)
# ---------------------------------------------------------------------------
def extract_hf_label_names(repo: str, cfg_prefer: str = "raw") -> List[str]:
    r = get_retry("https://datasets-server.huggingface.co/info", params={"dataset": repo}, timeout=15)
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


def ingest_agml_parquet_job(
    repo: str,
    rel_parquets: List[str],
    cache_prefix: str,
    label_map: Dict[str, Tuple[str, int]],
    cfg_prefer: str = "raw",
    label_col: str = "label",
) -> None:
    label_names = extract_hf_label_names(repo, cfg_prefer=cfg_prefer)
    rng = random.Random(SEED + abs(hash(repo)) % 10000)

    got_per_raw = defaultdict(int)
    for shard_idx, rel in enumerate(rel_parquets):
        local_pq = CACHE_DIR / f"{cache_prefix}_{shard_idx}.parquet"
        url = f"https://huggingface.co/datasets/{repo}/resolve/main/{rel}"
        download_resumable(url, local_pq, f"{repo} ({rel})")

        pf = pq.ParquetFile(local_pq)
        df = pf.read().to_pandas()
        idxs = list(range(len(df)))
        rng.shuffle(idxs)

        for i in idxs:
            row = df.iloc[i]
            raw_lb = row.get(label_col)
            if isinstance(raw_lb, (int, np.integer)):
                if not label_names or int(raw_lb) < 0 or int(raw_lb) >= len(label_names):
                    continue
                lb_str = label_names[int(raw_lb)]
            else:
                lb_str = str(raw_lb).strip()

            if lb_str not in label_map:
                continue
            target_cls, cap = label_map[lb_str]
            if got_per_raw[lb_str] >= cap:
                continue
            src_tag = f"{cache_prefix}_{lb_str[:10].replace(' ', '_')}"
            if count_staged(target_cls, src_tag) >= cap:
                got_per_raw[lb_str] = cap
                continue
            if count_staged(target_cls) >= MAX_PER_CLASS + 80:
                continue

            img_obj = row.get("image")
            raw_b = img_obj.get("bytes") if isinstance(img_obj, dict) else (img_obj if isinstance(img_obj, bytes) else None)
            if raw_b and save_clean_image(raw_b, target_cls, src_tag, f"{shard_idx}_{i}"):
                got_per_raw[lb_str] += 1

    print(f"[AgML] {repo}: {dict(got_per_raw)}")


def stage_agml_parquets() -> None:
    specs = [
        # 1. Banana Leaf Disease (6.6 MB) -> black_sigatoka, bacterial_blight, healthy_leaf
        (
            "Project-AgML/banana_leaf_disease_classification",
            ["data/train-00000-of-00001.parquet"],
            "agml_banana",
            {"segatoka": ("black_sigatoka", 360), "xamthomonas": ("bacterial_blight", 80), "healthy": ("healthy_leaf", 35)},
            "default",
        ),
        # 2. COLD Onion Leaf Disease (15.6 MB) -> purple_blotch_blight, mosaic_virus, healthy_leaf
        (
            "Project-AgML/COLD_onion_leaf_disease_classification",
            ["raw/train-00000-of-00001.parquet"],
            "agml_onion",
            {
                "purple blotch": ("purple_blotch_blight", 260),
                "Stemphylium leaf blight and collectrichum leaf blight": ("purple_blotch_blight", 140),
                "Iris yellow virus": ("mosaic_virus", 60),
                "healthy": ("healthy_leaf", 25),
            },
            "raw",
        ),
        # 3. COLD Chili Leaf Disease (12.9 MB) -> thrips_pest, leaf_spot, powdery_mildew, nitrogen_deficiency
        (
            "Project-AgML/COLD_chili_leaf_disease_classification",
            ["raw/train-00000-of-00001.parquet"],
            "agml_chili",
            {
                "mites_and_trips": ("thrips_pest", 120),
                "cercospora": ("leaf_spot", 60),
                "powdery mildew": ("powdery_mildew", 90),
                "nutritional": ("nitrogen_deficiency", 90),
                "healthy": ("healthy_leaf", 25),
            },
            "raw",
        ),
        # 4. Grape Leaf Disease (24.8 MB) -> downy_mildew, powdery_mildew, bacterial_blight
        (
            "Project-AgML/grape_leaf_disease_classification",
            ["data/train-00000-of-00001.parquet"],
            "agml_grape",
            {
                "Downy Mildew": ("downy_mildew", 240),
                "Powdery Mildew": ("powdery_mildew", 140),
                "Bacterial Leaf Spot": ("bacterial_blight", 60),
                "Healthy Leaves": ("healthy_leaf", 25),
            },
            "default",
        ),
        # 5. Cotton RAW Leaf Disease (58.4 MB) -> alternaria_blight, fusarium_wilt, bacterial_blight
        (
            "Project-AgML/cotton_leaf_disease_classification",
            ["raw/train-00000-of-00001.parquet"],
            "agml_cotton_raw",
            {
                "Alternaria_Leaf": ("alternaria_blight", 260),
                "Fusarium_Wilt": ("fusarium_wilt", 220),
                "Verticillium_Wilt": ("fusarium_wilt", 120),
                "Bacterial_Blight": ("bacterial_blight", 70),
                "Healthy_Leaf": ("healthy_leaf", 25),
            },
            "raw",
        ),
        # 6. Lentil Disease (70.4 MB) -> ascochyta_blight, leaf_rust, powdery_mildew
        (
            "Project-AgML/lentil_disease_classification",
            ["data/train-00000-of-00001.parquet"],
            "agml_lentil",
            {
                "Ascochyta blight": ("ascochyta_blight", 360),
                "Lentil Rust": ("leaf_rust", 140),
                "Powdery Mildew": ("powdery_mildew", 110),
                "Normal": ("healthy_leaf", 25),
            },
            "default",
        ),
        # 7. Mango Leaf Disease (134.3 MB) -> sooty_mold, anthracnose, powdery_mildew, phytophthora_blight_rot, leaf_beetle
        (
            "Project-AgML/mango_leaf_disease_classification",
            ["data/train-00000-of-00001.parquet"],
            "agml_mango",
            {
                "Sooty_Mold": ("sooty_mold", 280),
                "Anthracnose": ("anthracnose", 220),
                "Powdery_Mildew": ("powdery_mildew", 140),
                "Die_Back": ("phytophthora_blight_rot", 150),
                "Cutting_Weevil": ("leaf_beetle", 90),
                "Healthy": ("healthy_leaf", 30),
            },
            "default",
        ),
        # 8. Corn Maize Leaf Disease (163.4 MB) -> leaf_rust, leaf_spot
        (
            "Project-AgML/corn_maize_leaf_disease",
            ["data/train-00000-of-00001.parquet"],
            "agml_maize",
            {
                "Common_Rust": ("leaf_rust", 140),
                "Gray_Leaf_Spot": ("leaf_spot", 60),
                "Blight": ("leaf_spot", 60),
                "Healthy": ("healthy_leaf", 25),
            },
            "default",
        ),
        # 9. Spinach IDDMSLD (321 MB) -> downy_mildew, anthracnose, bacterial_blight
        (
            "Project-AgML/IDDMSLD_spinach_leaf_disease_classification",
            ["data/train-00000-of-00001.parquet"],
            "agml_spinach",
            {
                "Downy-Mildew": ("downy_mildew", 180),
                "Anthracnose": ("anthracnose", 110),
                "Bacterial-Spot": ("bacterial_blight", 70),
                "Healthy-Leaf": ("healthy_leaf", 25),
            },
            "default",
        ),
        # 10. Lemon RAW Leaf Disease (340.1 MB) -> citrus_canker, sooty_mold, leaf_curl_virus, nitrogen_deficiency
        (
            "Project-AgML/lemon_leaf_disease_classification",
            ["raw/train-00000-of-00001.parquet"],
            "agml_lemon_raw",
            {
                "Citrus Canker": ("citrus_canker", 320),
                "Sooty Mould": ("sooty_mold", 120),
                "Curl Virus": ("leaf_curl_virus", 140),
                "Deficiency Leaf": ("nitrogen_deficiency", 140),
                "Anthracnose": ("anthracnose", 70),
                "Spider Mites": ("spider_mites", 70),
                "Healthy Leaf": ("healthy_leaf", 25),
            },
            "raw",
        ),
        # 11. Jute Disease (373.2 MB) -> red_rot_stalk_rot, mosaic_virus
        (
            "Project-AgML/jute_disease_classification",
            ["data/train-00000-of-00001.parquet"],
            "agml_jute",
            {
                "Stem Soft Rot": ("red_rot_stalk_rot", 180),
                "Mosaic": ("mosaic_virus", 80),
                "Dieback": ("phytophthora_blight_rot", 80),
                "Fresh": ("healthy_leaf", 25),
            },
            "default",
        ),
        # 12. Rice Leaf Disease (shard 0 = 410 MB) -> sheath_blight, rice_blast, leaf_scorch
        (
            "Project-AgML/rice_leaf_disease_classification",
            ["data/train-00000-of-00003.parquet"],
            "agml_rice6",
            {
                "Sheath_Blight": ("sheath_blight", 360),
                "Leaf_Blast": ("rice_blast", 100),
                "Leaf_Scald": ("leaf_scorch", 70),
                "Brown_Spot": ("leaf_spot", 60),
                "Healthy_Rice_Leaf": ("healthy_leaf", 30),
            },
            "default",
        ),
        # 13. Eggplant RAW Leaf Disease (shard 0 = 242 MB) -> phytophthora_blight_rot, fusarium_wilt, powdery_mildew
        (
            "Project-AgML/eggplant_leaf_disease_classification",
            ["raw/train-00000-of-00002.parquet"],
            "agml_eggplant",
            {
                "Phytophthora Blight": ("phytophthora_blight_rot", 180),
                "Leaf Wilt": ("fusarium_wilt", 120),
                "Powdery Mildew": ("powdery_mildew", 80),
                "Aphids": ("aphids", 80),
                "Flea Beetles": ("leaf_beetle", 80),
                "Cercospora Leaf Spot": ("leaf_spot", 70),
            },
            "raw",
        ),
        # 14. Sugarcane Leaf Disease (both shards -> Smut, Sett Rot, Pokkah Boeng, BrownRust, Yellow Leaf)
        (
            "Project-AgML/sugarcane_leaf_disease_classification",
            ["data/train-00000-of-00002.parquet", "data/train-00001-of-00002.parquet"],
            "agml_sugar",
            {
                "Smut": ("smut_bunt", 260),
                "Sett Rot": ("red_rot_stalk_rot", 150),
                "Pokkah Boeng": ("red_rot_stalk_rot", 140),
                "BrownRust": ("leaf_rust", 90),
                "Yellow Leaf": ("nitrogen_deficiency", 90),
                "Healthy": ("healthy_leaf", 30),
            },
            "default",
        ),
        # 15. Radish Leaf Disease (450 MB) -> alternaria_blight, downy_mildew, leaf_beetle
        (
            "Project-AgML/radish_leaf_disease_classification",
            ["data/train-00000-of-00001.parquet"],
            "agml_radish",
            {
                "Black leaf spot": ("alternaria_blight", 160),
                "Downey mildew": ("downy_mildew", 120),
                "flea beetle": ("leaf_beetle", 80),
                "Mosaic virus": ("mosaic_virus", 60),
            },
            "default",
        ),
        # 16. TeaLeafBD (shard 0 = 452 MB) -> blister_gray_blight, planthopper_leafhopper (Helopeltis/Mirid)
        (
            "Project-AgML/teaLeafBD_disease_classification",
            ["data/train-00000-of-00003.parquet"],
            "agml_tea",
            {
                "Brown Blight": ("blister_gray_blight", 200),
                "Gray Blight": ("blister_gray_blight", 180),
                "Helopeltis": ("planthopper_leafhopper", 140),
                "Green mirid bug": ("planthopper_leafhopper", 120),
                "Red spider": ("spider_mites", 80),
                "Healthy leaf": ("healthy_leaf", 25),
            },
            "default",
        ),
        # 17. Arabica Coffee Leaf Disease (shard 2 = 272.9 MB) -> coffee_leaf_rust, leaf_miner_pest
        (
            "Project-AgML/arabica_coffee_leaf_disease_classification",
            ["data/train-00002-of-00004.parquet"],
            "agml_coffee",
            {
                "Leaf_rust": ("coffee_leaf_rust", 360),
                "Miner": ("leaf_miner_pest", 240),
                "Cerscospora": ("leaf_spot", 60),
                "Healthy": ("healthy_leaf", 30),
            },
            "default",
        ),
        # 18. Cotton Bangladesh 2 RAW -> leaf_curl_virus, planthopper_leafhopper
        (
            "Project-AgML/cotton_leaf_disease_classification_bangladesh_2",
            ["raw/train-00000-of-00001.parquet"],
            "agml_cotton_bd",
            {
                "Curl Virus": ("leaf_curl_virus", 220),
                "Leaf Hopper Jassids": ("planthopper_leafhopper", 140),
                "Bacterial Blight": ("bacterial_blight", 60),
            },
            "raw",
        ),
    ]

    for repo, parqs, pref, lmap, cfg in specs:
        marker = CACHE_DIR / f"v3_{pref}.done"
        if marker.exists():
            print(f"[Skip] {pref} already completed.")
            continue
        try:
            ingest_agml_parquet_job(repo, parqs, pref, lmap, cfg_prefer=cfg)
            marker.write_text("ok", encoding="utf-8")
        except Exception as exc:
            print(f"[Warning] {pref} encountered error: {exc}")


# ---------------------------------------------------------------------------
# STAGE 4: SWIN-SHARP Wheat Rust Top-Up (ensure Wheat narrow blades are strong)
# ---------------------------------------------------------------------------
def stage_swin_wheat_topup() -> None:
    swin_zip = CACHE_DIR / "swin_sharp.zip"
    if not swin_zip.exists():
        return
    marker = CACHE_DIR / "v3_swin_topup.done"
    if marker.exists():
        return
    saved = 0
    with zipfile.ZipFile(swin_zip) as zf:
        for i, name in enumerate(zf.namelist()):
            if not name.lower().endswith((".jpg", ".jpeg", ".png")):
                continue
            low = name.lower()
            if "brown_rust" in low or "yellow_rust" in low:
                if save_clean_image(zf.read(name), "leaf_rust", "swin_wheat_v3", str(i)):
                    saved += 1
            elif "powdery_mildew" in low:
                if save_clean_image(zf.read(name), "powdery_mildew", "swin_wheat_v3", str(i)):
                    saved += 1
    print(f"[Stage 4] SWIN Wheat v3 topup saved {saved}")
    marker.write_text("ok", encoding="utf-8")


# ---------------------------------------------------------------------------
# STAGE 5: iNaturalist Research-Grade + Wikimedia Commons Specialized Fungi/Pests
# ---------------------------------------------------------------------------
def stage_inat_and_wikimedia_v3() -> None:
    marker = CACHE_DIR / "v3_inat_wiki.done"
    if marker.exists():
        print("[Skip] v3_inat_wiki already completed.")
        return

    inat_specs = [
        ("peach_leaf_curl", "inat_taphrina", [{"taxon_id": 124408}], 360),
        ("white_rust", "inat_albugo", [{"taxon_id": 154607}, {"q": "Albugo candida"}], 260),
        ("botrytis_gray_mold", "inat_botrytis", [{"taxon_id": 128031}], 340),
        ("sclerotinia_stem_rot", "inat_sclerotinia", [{"taxon_id": 130088}], 340),
        ("brown_fruit_rot", "inat_monilinia", [{"taxon_id": 126502}, {"q": "Monilinia"}], 280),
        ("smut_bunt", "inat_ustilago", [{"q": "Ustilago"}, {"q": "Claviceps"}], 220),
        ("clubroot_crown_gall", "inat_crowngall", [{"taxon_id": 53766}, {"q": "crown gall"}], 300),
        ("mealybug_scale", "inat_mealyscale", [{"taxon_id": 60903}, {"taxon_id": 60901}], 340),
        ("downy_mildew", "inat_downymildew", [{"q": "Plasmopara viticola"}, {"q": "downy mildew"}], 180),
        ("sooty_mold", "inat_sootymold", [{"q": "sooty mold"}], 160),
        ("stem_borer", "inat_borers_v3", [{"taxon_id": 124808}, {"taxon_id": 342212}, {"taxon_id": 173911}, {"q": "Chilo suppressalis"}, {"q": "Ostrinia nubilalis"}], 280),
        ("whitefly_vector", "inat_whitefly_v3", [{"taxon_id": 154784}, {"q": "Bemisia tabaci"}], 260),
        ("thrips_pest", "inat_thrips_v3", [{"taxon_id": 83443}, {"q": "Thrips tabaci"}], 240),
        ("bollworm_pod_borer", "inat_bollworm_v3", [{"taxon_id": 83810}, {"q": "Helicoverpa armigera"}], 220),
        ("planthopper_leafhopper", "inat_hoppers_v3", [{"taxon_id": 123608}, {"taxon_id": 53237}], 240),
        ("leaf_miner_pest", "inat_leafminer_v3", [{"q": "leaf miner larva mine"}, {"q": "Phyllocnistis"}], 200),
        ("leaf_rust", "inat_cereal_rust_v3", [{"q": "Puccinia striiformis"}, {"q": "Puccinia triticina"}, {"q": "Puccinia graminis"}], 140),
    ]

    for cls, tag, queries, target_n in inat_specs:
        already = count_staged(cls, tag)
        if already >= target_n or count_staged(cls) >= MAX_PER_CLASS + 40:
            continue
        need = target_n - already
        img_urls: List[Tuple[str, str]] = []
        per_q = max(40, need // len(queries) + 30)
        for q in queries:
            got_q = 0
            for page in range(1, 3):
                if got_q >= per_q:
                    break
                params = {
                    "quality_grade": "research",
                    "photos": "true",
                    "per_page": min(200, per_q - got_q),
                    "page": page,
                    "order_by": "votes",
                    **q,
                }
                time.sleep(0.75)
                r = get_retry("https://api.inaturalist.org/v1/observations", params=params, timeout=20)
                if not r or not r.ok:
                    break
                res = r.json().get("results", [])
                if not res:
                    break
                for obs in res:
                    photos = obs.get("photos") or []
                    if not photos:
                        continue
                    u = photos[0].get("url", "").replace("square.", "medium.")
                    if u:
                        img_urls.append((u, str(obs["id"])))
                        got_q += 1
                        if got_q >= per_q:
                            break

        random.Random(SEED + hash(tag) % 999).shuffle(img_urls)
        img_urls = img_urls[:need]
        print(f"[iNat-v3] {cls:24s}: downloading {len(img_urls)} photos...")
        def _dl(item):
            u, oid = item
            resp = get_retry(u, timeout=20)
            return save_clean_image(resp.content, cls, tag, oid) if (resp and resp.ok) else False
        saved = 0
        with ThreadPoolExecutor(max_workers=5) as ex:
            for ok in ex.map(_dl, img_urls):
                if ok:
                    saved += 1
        print(f"  -> {cls}: +{saved} (total={count_staged(cls)})")

    # Wikimedia Commons supplement for smut_bunt, clubroot_crown_gall, white_rust, citrus_canker, brown_fruit_rot, peach_leaf_curl
    bad_words = (
        "illustration", "drawing", "atlas", "diagram", "plate", "map", "stamp", ".pdf", ".tif", ".svg",
        "herbarium", "nhm", "page_", "page ", "bhl", "text-book", "catalog", "emblem", "logo", "chart", "poster",
    )
    wiki_cats = {
        "smut_bunt": ["Category:Ustilaginomycetes", "Category:Ustilago", "Category:Claviceps_purpurea"],
        "clubroot_crown_gall": ["Category:Agrobacterium_tumefaciens", "Category:Plasmodiophora_brassicae", "Category:Crown_gall"],
        "white_rust": ["Category:Albugo", "Category:Albugo_candida"],
        "citrus_canker": ["Category:Xanthomonas_citri", "Category:Citrus_canker"],
        "brown_fruit_rot": ["Category:Monilinia", "Category:Monilinia_fructicola", "Category:Monilinia_laxa"],
        "botrytis_gray_mold": ["Category:Botrytis_cinerea"],
        "sclerotinia_stem_rot": ["Category:Sclerotinia_sclerotiorum"],
        "mealybug_scale": ["Category:Pseudococcidae", "Category:Coccoidea"],
        "powdery_mildew": ["Category:Powdery_mildew", "Category:Erysiphe"],
    }
    for cls, cats in wiki_cats.items():
        if count_staged(cls) >= MAX_PER_CLASS + 40:
            continue
        titles, seen_t = [], set()
        for cat in cats:
            time.sleep(0.25)
            r = get_retry("https://commons.wikimedia.org/w/api.php", params={
                "action": "query", "list": "categorymembers", "cmtitle": cat,
                "cmtype": "file", "cmlimit": 100, "format": "json"
            }, timeout=15)
            if not r or not r.ok:
                continue
            for m in r.json().get("query", {}).get("categorymembers", []):
                t = m["title"]
                tl = t.lower()
                if t not in seen_t and tl.endswith((".jpg", ".jpeg", ".png")) and not any(b in tl for b in bad_words):
                    seen_t.add(t)
                    titles.append(t)
        img_urls = []
        for i in range(0, len(titles), 25):
            batch = titles[i:i+25]
            time.sleep(0.25)
            r = get_retry("https://commons.wikimedia.org/w/api.php", params={
                "action": "query", "titles": "|".join(batch),
                "prop": "imageinfo", "iiprop": "url|mime", "iiurlwidth": 448, "format": "json"
            }, timeout=20)
            if not r or not r.ok:
                continue
            for pid, pg in r.json().get("query", {}).get("pages", {}).items():
                ii = (pg.get("imageinfo") or [{}])[0]
                u = ii.get("thumburl") or ii.get("url")
                mime = ii.get("mime", "")
                if u and ("jpeg" in mime or "png" in mime):
                    img_urls.append((u, pid))
        saved = 0
        def _dlw(item):
            u, pid = item
            if count_staged(cls) >= MAX_PER_CLASS + 40:
                return False
            resp = get_retry(u, timeout=20)
            return save_clean_image(resp.content, cls, "wiki_v3", str(pid)) if (resp and resp.ok) else False
        with ThreadPoolExecutor(max_workers=4) as ex:
            for ok in ex.map(_dlw, img_urls[:140]):
                if ok:
                    saved += 1
        print(f"[Wiki-v3] {cls:24s}: +{saved} (total={count_staged(cls)})")

    marker.write_text("ok", encoding="utf-8")


# ---------------------------------------------------------------------------
# FINAL STEP: Balanced Multi-Source Stratified Split -> dataset_v3
# ---------------------------------------------------------------------------
def build_final_splits() -> None:
    if OUT_DIR.exists():
        shutil.rmtree(OUT_DIR)
    for sp in ("train", "val", "test"):
        (OUT_DIR / sp).mkdir(parents=True, exist_ok=True)

    rng = random.Random(SEED)
    summary = {"classes": {}, "skipped_classes": {}, "total_images": 0, "splits": {"train": 0, "val": 0, "test": 0}}

    print("\n=== FINAL STRATIFIED DATASET v3 SUMMARY ===")
    for cls in sorted(CLASSES):
        src_dir = STAGING_DIR / cls
        files = sorted(src_dir.glob("*.jpg")) if src_dir.exists() else []
        if len(files) < MIN_CLASS_COUNT:
            summary["skipped_classes"][cls] = len(files)
            print(f"  SKIP {cls:26s}: only {len(files)} < {MIN_CLASS_COUNT}")
            continue

        # Round-robin across dataset families so every crop/source mixes evenly in train/val/test
        by_src: Dict[str, List[Path]] = defaultdict(list)
        for p in files:
            tag = p.name.split("__")[0]
            family = "_".join(tag.split("_")[:2])
            by_src[family].append(p)
        for sl in by_src.values():
            rng.shuffle(sl)

        selected: List[Path] = []
        fams = sorted(by_src.keys())
        pos = 0
        while len(selected) < MAX_PER_CLASS:
            any_added = False
            for f in fams:
                if pos < len(by_src[f]):
                    selected.append(by_src[f][pos])
                    any_added = True
                    if len(selected) >= MAX_PER_CLASS:
                        break
            if not any_added:
                break
            pos += 1

        rng.shuffle(selected)
        n = len(selected)
        n_train = max(1, int(round(n * TRAIN_FRAC)))
        n_val = max(1, int(round(n * VAL_FRAC)))
        if n_train + n_val >= n:
            n_train = max(1, n - 2)
            n_val = 1

        tr, va, te = selected[:n_train], selected[n_train:n_train+n_val], selected[n_train+n_val:]
        for sp, lst in (("train", tr), ("val", va), ("test", te)):
            dst = OUT_DIR / sp / cls
            dst.mkdir(parents=True, exist_ok=True)
            for fp in lst:
                shutil.copy2(fp, dst / fp.name)

        summary["classes"][cls] = {
            "staged_unique": len(files),
            "selected": n,
            "train": len(tr),
            "val": len(va),
            "test": len(te),
            "sources": dict(PROVENANCE[cls]),
        }
        summary["total_images"] += n
        summary["splits"]["train"] += len(tr)
        summary["splits"]["val"] += len(va)
        summary["splits"]["test"] += len(te)
        print(f"  KEEP {cls:26s}: n={n:3d} (tr={len(tr):3d}, va={len(va):2d}, te={len(te):2d})")

    MANIFEST_PATH.write_text(json.dumps(summary, indent=2), encoding="utf-8")
    print(f"\n[DONE] Built dataset_v3: {len(summary['classes'])} classes, {summary['total_images']} verified unique raw images -> {MANIFEST_PATH}")


def main() -> None:
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    STAGING_DIR.mkdir(parents=True, exist_ok=True)
    load_holdouts_and_existing()
    stage_from_v2()
    stage_digigreen_expanded()
    stage_swin_wheat_topup()
    stage_agml_parquets()
    stage_inat_and_wikimedia_v3()
    build_final_splits()


if __name__ == "__main__":
    main()
