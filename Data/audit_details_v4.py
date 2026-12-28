import csv
import io
import json
from collections import Counter
from pathlib import Path
from PIL import Image
import numpy as np
import requests

root = Path(r"D:\Projects\Future Agritech\Data")
ds_root = root / "dataset_v4"
rows = list(csv.DictReader(open(ds_root / "splits_v4.csv", encoding="utf-8")))

# 1. Check tungro_viral sources & sample widths/sources
tungro_rows = [r for r in rows if r["class"] == "tungro_viral"]
print("TUNGRO total:", len(tungro_rows))
for sp in ("train", "val", "test"):
    sub = [r for r in tungro_rows if r["split"] == sp]
    print(f"  tungro {sp}:", Counter(r["source"] for r in sub))

# 2. Check white-paper / herbarium-like candidates among GBIF & WikimediaCommons across ALL weak classes
def white_paper_score(fp: Path) -> float:
    try:
        with Image.open(fp) as im:
            im = im.convert("RGB").resize((64, 64))
            arr = np.asarray(im, dtype=np.uint8)
            near_white = (arr[:, :, 0] > 215) & (arr[:, :, 1] > 215) & (arr[:, :, 2] > 215)
            low_sat = (np.max(arr, axis=2) - np.min(arr, axis=2)) < 25
            return float(np.mean(near_white & low_sat))
    except Exception:
        return -1.0

print("\nChecking white-paper ratio (>0.65) in train/val for GBIF/WikimediaCommons/iNaturalist:")
suspicious = []
for r in rows:
    if r["split"] == "test":
        continue
    if r["source"] in ("GBIF", "WikimediaCommons", "iNaturalist"):
        if r["class"] in (
            "sclerotinia_stem_rot", "purple_blotch_blight", "botrytis_gray_mold",
            "ascochyta_blight", "clubroot_crown_gall", "smut_bunt", "white_rust"
        ):
            sc = white_paper_score(ds_root / r["filepath"])
            if sc > 0.65:
                suspicious.append((sc, r["class"], r["split"], r["source"], r["filepath"]))
print(f"SUSPICIOUS_WHITE_PAPER_COUNT (weak classes, train/val): {len(suspicious)}")
for item in sorted(suspicious, reverse=True)[:12]:
    print(" ", f"{item[0]:.2f}", item[1], item[2], item[3], item[4])

# 3. Quick peek at HF datasets-server /rows (first 5) for candidate new datasets
s = requests.Session()
for repo, cfg, sp in [
    ("Project-AgML/Dhan-Shomadhan_rice_leaf_disease_classification", "default", "train"),
    ("Project-AgML/citrus_fruit_leaf_disease_classification", "default", "train"),
    ("appdevop666/onion-leaf-disease", "default", "train"),
    ("jeromex1/Lyra_Botrytis", "default", "train"),
]:
    try:
        r = s.get(
            f"https://datasets-server.huggingface.co/rows",
            params={"dataset": repo, "config": cfg, "split": sp, "offset": 0, "length": 5},
            timeout=15,
        ).json()
        print(f"\nPEEK {repo}: keys={list(r.keys())}")
        for row in (r.get("rows") or [])[:3]:
            rd = row.get("row", {})
            info = {k: (v if k != "image" else f"img:{v.get('width')}x{v.get('height')}") for k, v in rd.items()}
            print(" ", info)
    except Exception as e:
        print(f"\nPEEK {repo} ERR:", e)
