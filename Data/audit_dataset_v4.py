import csv
import json
from collections import Counter, defaultdict
from pathlib import Path

root = Path(r"D:\Projects\Future Agritech\Data")
rows = list(csv.DictReader(open(root / "dataset_v4" / "splits_v4.csv", encoding="utf-8")))
print("TOTAL_ROWS:", len(rows))

by_cls_split = defaultdict(Counter)
by_cls_src = defaultdict(Counter)
by_sha = defaultdict(set)
by_phash = defaultdict(list)

for r in rows:
    by_cls_split[r["class"]][r["split"]] += 1
    by_cls_src[(r["class"], r["split"])][r["source"]] += 1
    by_sha[r["sha256"]].add((r["split"], r["class"], r["subject_id"]))
    if r.get("phash_hex"):
        by_phash[r["phash_hex"]].append((r["split"], r["class"], r["subject_id"]))

cross_sha = {k: v for k, v in by_sha.items() if len({x[0] for x in v}) > 1}
cross_phash = {k: v for k, v in by_phash.items() if len({x[0] for x in v}) > 1}
print("CROSS_SPLIT_EXACT_SHA256_COUNT:", len(cross_sha))
print("CROSS_SPLIT_EXACT_PHASH_COUNT:", len(cross_phash))

print("\n--- SMALLEST 18 CLASSES (train / val / test / total) ---")
sorted_cls = sorted(by_cls_split.items(), key=lambda kv: sum(kv[1].values()))
for c, sp in sorted_cls[:18]:
    tot = sum(sp.values())
    print(f"{c:24s} | tr={sp['train']:5d} | va={sp['val']:4d} | te={sp['test']:4d} | tot={tot:5d}")

print("\n--- TARGET AUDIT CLASSES BY SPLIT & SOURCE ---")
for c in [
    "purple_blotch_blight",
    "sclerotinia_stem_rot",
    "clubroot_crown_gall",
    "tungro_viral",
    "botrytis_gray_mold",
    "ascochyta_blight",
    "smut_bunt",
    "healthy_leaf",
    "mosaic_virus",
]:
    print(f"[{c}]")
    for sp in ("train", "val", "test"):
        print(f"  {sp:5s}:", dict(by_cls_src[(c, sp)].most_common(8)))

if (root / "agml_catalog.json").exists():
    cat = json.loads((root / "agml_catalog.json").read_text(encoding="utf-8"))
    print("\nAGML_CATALOG_COUNT:", len(cat))
    hits = [
        x for x in cat
        if any(
            k in str(x).lower()
            for k in [
                "onion", "purple", "sclerotinia", "mold", "botrytis",
                "tungro", "rice", "clubroot", "gall", "garlic", "soybean", "lentil", "apple"
            ]
        )
    ]
    print("RELEVANT_AGML_CATALOG_REPOS:")
    for h in hits[:40]:
        print(" ", h.get("id", h) if isinstance(h, dict) else h)
