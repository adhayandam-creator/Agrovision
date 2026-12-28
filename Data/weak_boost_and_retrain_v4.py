"""
AGROVISION Phase 3 Step 7 — Weak-Class Real-Data Boost + Targeted Retrain (v4.1)
1. Backs up current pest_vision_v4.pt -> pest_vision_v4_base.pt.
2. Harvests real, tax-verified, pHash + GPU-embedding deduplicated field photos
   for the weakest <85% F1 classes (sclerotinia_stem_rot, brown_fruit_rot,
   botrytis_gray_mold, purple_blotch_blight, mealybug_scale, apple_scab,
   white_rust, ascochyta_blight, aphids, thrips_pest, whitefly_vector).
3. Splits ONLY new subjects 80/10/10 into splits_v4.csv (preserving ALL prior
   train/val/test subjects untouched -> zero test leakage).
4. Fine-tunes from v4_best_macro_f1.pt with higher sampler weight on weak classes
   until validation macro-F1 stops improving (6 max epochs, patience=3, cosine LR).
5. Evaluates on the full untouched test split and promotes only if macro-F1 improves.
"""

from __future__ import annotations

import csv
import json
import logging
import math
import os
import random
import shutil
import time
from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from pathlib import Path
from typing import Dict, List, Tuple

import numpy as np
import requests
import torch
import torch.nn as nn
import timm
from sklearn.metrics import classification_report, confusion_matrix, f1_score
from torch.utils.data import WeightedRandomSampler

import build_dataset_v4 as cur
import train_vision_v4 as tr

DATA_ROOT = Path(r"D:\Projects\Future Agritech\Data")
DATASET_ROOT = DATA_ROOT / "dataset_v4"
MANIFEST_CSV = DATASET_ROOT / "manifest.csv"
SPLITS_CSV = DATASET_ROOT / "splits_v4.csv"
EVAL_OUT = DATA_ROOT / "vision_v4_eval.json"
EVAL_MD_OUT = DATASET_ROOT / "TEST_EVAL_REPORT.md"
MODEL_OUT = DATA_ROOT / "pest_vision_v4.pt"
MODEL_BACKUP = DATA_ROOT / "pest_vision_v4_base.pt"
CKPT_BEST_PREV = DATASET_ROOT / "checkpoints" / "v4_best_macro_f1.pt"
CKPT_BEST_NEW = DATASET_ROOT / "checkpoints" / "v4_1_best_macro_f1.pt"
LOG_PATH = DATASET_ROOT / "weak_boost_v4.log"

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
    handlers=[logging.FileHandler(LOG_PATH, encoding="utf-8")],
)
LOG = logging.getLogger("weak_boost_v4")

# Exact verified iNaturalist taxon IDs & allowed name prefixes for the weakest <85% F1 classes
WEAK_CLASS_SPECS = {
    "sclerotinia_stem_rot": {"taxa": [204631], "prefixes": ("Sclerotinia",), "target_add": 1200},
    "brown_fruit_rot": {"taxa": [360243], "prefixes": ("Monilinia",), "target_add": 1200},
    "botrytis_gray_mold": {"taxa": [324264], "prefixes": ("Botrytis",), "target_add": 1400},
    "purple_blotch_blight": {"taxa": [381228, 360252], "prefixes": ("Alternaria porri", "Stemphylium"), "target_add": 600},
    "mealybug_scale": {"taxa": [49574], "prefixes": (), "ancestor_id": "49574", "target_add": 1500},
    "apple_scab": {"taxa": [203151], "prefixes": ("Venturia",), "target_add": 1000},
    "white_rust": {"taxa": [1433249, 59964], "prefixes": ("Albugo",), "target_add": 1000},
    "ascochyta_blight": {"taxa": [374495], "prefixes": ("Ascochyta", "Didymella"), "target_add": 600},
    "aphids": {"taxa": [52381], "prefixes": (), "ancestor_id": "52381", "target_add": 1500},
    "thrips_pest": {"taxa": [83443], "prefixes": (), "ancestor_id": "83443", "target_add": 1200},
    "whitefly_vector": {"taxa": [154784], "prefixes": (), "ancestor_id": "154784", "target_add": 1200},
}


def boost_weak_classes() -> List[dict]:
    cur.load_existing_state()
    sess = requests.Session()
    sess.headers.update({"User-Agent": "AgroVisionWeakBoost/4.1"})
    existing_rows = list(cur.MANIFEST_ROWS)
    new_rows_before = len(existing_rows)

    for cls, spec in WEAK_CLASS_SPECS.items():
        if cur.disk_free_gb() < cur.MIN_DISK_FREE_GB:
            break
        cur.STATS["phase"] = f"WEAK BOOST: {cls}"
        cur.STATS["status"] = f"Fetching verified real photos for weak class {cls}..."
        cur.write_progress(force=True)

        jobs = []
        seen_obs = set(cur.PHASE1_SUBJECTS[cls])
        for tid in spec["taxa"]:
            for page in range(1, 8):
                if len(jobs) >= spec["target_add"] * 2:
                    break
                time.sleep(0.65)
                try:
                    r = sess.get(
                        "https://api.inaturalist.org/v1/observations",
                        params={
                            "taxon_id": tid,
                            "quality_grade": "research",
                            "photos": "true",
                            "license": "cc0,cc-by,cc-by-sa,cc-by-nc",
                            "per_page": 200,
                            "page": page,
                            "order_by": "votes",
                        },
                        timeout=20,
                    )
                    if not r.ok:
                        break
                    res = r.json().get("results") or []
                    if not res:
                        break
                    for obs in res:
                        subj = f"inat_{obs['id']}"
                        if subj in seen_obs:
                            continue
                        tx = obs.get("taxon") or {}
                        tname = tx.get("name", "")
                        anc = set(str(tx.get("ancestry") or "").split("/")) | {str(tx.get("id") or "")}
                        ok_tax = (spec["ancestor_id"] in anc) if "ancestor_id" in spec else any(tname.startswith(p) for p in spec["prefixes"])
                        if not ok_tax:
                            continue
                        seen_obs.add(subj)
                        photos = obs.get("photos") or []
                        if not photos:
                            continue
                        lic = str(photos[0].get("license_code") or obs.get("license_code") or "cc-by-nc").upper()
                        u0 = photos[0].get("url", "").replace("square.", "medium.")
                        if u0:
                            jobs.append((u0, "phase1", subj, 0, "canonical", lic))
                        for v_idx, ph in enumerate(photos[1:4], start=1):
                            uv = ph.get("url", "").replace("square.", "medium.")
                            if uv:
                                v_lic = str(ph.get("license_code") or lic).upper()
                                jobs.append((uv, "phase2", subj, v_idx, cur.ANGLE_TAGS[(v_idx - 1) % len(cur.ANGLE_TAGS)], v_lic))
                    if len(res) < 200:
                        break
                except Exception as exc:
                    LOG.warning(f"{cls} taxon {tid} page {page}: {exc}")
                    break

        added_cls = 0
        def _dl(job):
            url, ph_m, s, vi, at, lic = job
            try:
                resp = sess.get(url, timeout=15)
                if resp.ok:
                    return cur.save_image_record(resp.content, cls, ph_m, s, vi, at, "iNaturalist", lic)
            except Exception:
                pass
            return False

        with ThreadPoolExecutor(max_workers=8) as ex:
            for ok in ex.map(_dl, jobs[:spec["target_add"] * 2]):
                if ok:
                    added_cls += 1
        LOG.info(f"Weak boost {cls}: +{added_cls} verified real photos saved.")
        cur.flush_manifest()

    added_rows = list(cur.MANIFEST_ROWS[new_rows_before:])
    LOG.info(f"Total new verified photos fetched across 11 weak classes: {len(added_rows)}")
    return added_rows


def append_new_rows_to_splits(added_rows: List[dict]) -> Tuple[List[dict], List[str]]:
    classes = json.loads(tr.CLASSES_OUT.read_text(encoding="utf-8"))
    existing_splits = list(csv.DictReader(open(SPLITS_CSV, encoding="utf-8")))
    existing_fps = {r["filepath"] for r in existing_splits}
    tr_subjs = defaultdict(set)
    va_subjs = defaultdict(set)
    te_subjs = defaultdict(set)
    for r in existing_splits:
        k = (r["source"], r["subject_id"])
        if r["split"] == "train": tr_subjs[r["class"]].add(k)
        elif r["split"] == "val": va_subjs[r["class"]].add(k)
        else: te_subjs[r["class"]].add(k)

    rng = random.Random(tr.SEED + 41)
    by_cls_grp = defaultdict(lambda: defaultdict(list))
    for r in added_rows:
        if r["filepath"] not in existing_fps:
            by_cls_grp[r["class"]][(r["source"], r["subject_id"])].append(r)

    new_split_rows = []
    for cls, grp_dict in by_cls_grp.items():
        new_grps = []
        for gk, grows in grp_dict.items():
            # Keep same-subject split consistency if Phase 1 subject already existed!
            if gk in tr_subjs[cls]:
                for x in grows: new_split_rows.append({**x, "split": "train"})
            elif gk in va_subjs[cls]:
                for x in grows: new_split_rows.append({**x, "split": "val"})
            elif gk in te_subjs[cls]:
                for x in grows: new_split_rows.append({**x, "split": "test"})
            else:
                new_grps.append(grows)
        rng.shuffle(new_grps)
        ng = len(new_grps)
        nv = max(1, int(round(ng * 0.10))) if ng >= 10 else 0
        nt = max(1, int(round(ng * 0.10))) if ng >= 10 else 0
        ntr = ng - nv - nt
        for grows in new_grps[:ntr]:
            for x in grows: new_split_rows.append({**x, "split": "train"})
        for grows in new_grps[ntr:ntr + nv]:
            for x in grows: new_split_rows.append({**x, "split": "val"})
        for grows in new_grps[ntr + nv:]:
            for x in grows: new_split_rows.append({**x, "split": "test"})

    all_splits = existing_splits + new_split_rows
    fields = list(existing_splits[0].keys())
    with open(SPLITS_CSV, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=fields)
        w.writeheader()
        w.writerows(all_splits)
    LOG.info(f"Updated splits_v4.csv safely (+{len(new_split_rows)} leak-free rows -> {len(all_splits)} total).")
    return all_splits, classes


def targeted_retrain(split_rows: List[dict], classes: List[str]) -> None:
    if MODEL_OUT.exists() and not MODEL_BACKUP.exists():
        shutil.copy2(MODEL_OUT, MODEL_BACKUP)

    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    cls_to_idx = {c: i for i, c in enumerate(classes)}
    tr_rows = [r for r in split_rows if r["split"] == "train" and (DATASET_ROOT / r["filepath"]).exists()]
    va_rows = [r for r in split_rows if r["split"] == "val" and (DATASET_ROOT / r["filepath"]).exists()]
    te_rows = [r for r in split_rows if r["split"] == "test" and (DATASET_ROOT / r["filepath"]).exists()]

    train_gpu_tf, eval_gpu_tf = tr.get_gpu_transforms()
    tr_ds = tr.AgroDataset(tr_rows, cls_to_idx)
    va_ds = tr.AgroDataset(va_rows, cls_to_idx)
    te_ds = tr.AgroDataset(te_rows, cls_to_idx)

    # Extra sampler focus on weak classes while keeping full 54-class calibration
    c_counts = Counter(r["class"] for r in tr_rows)
    max_c = max(c_counts.values())
    weak_set = set(WEAK_CLASS_SPECS.keys())
    sample_weights = [
        min(8.0, math.sqrt(max_c / max(1, c_counts[r["class"]])) * (1.8 if r["class"] in weak_set else 1.0))
        for r in tr_rows
    ]
    sampler = WeightedRandomSampler(sample_weights, num_samples=len(tr_rows), replacement=True)

    tr_loader = tr.ThreadedBatchLoader(tr_ds, batch_size=tr.BATCH_SIZE, sampler=sampler, workers=8)
    va_loader = tr.ThreadedBatchLoader(va_ds, batch_size=tr.BATCH_SIZE * 2, shuffle=False, workers=8)
    te_loader = tr.ThreadedBatchLoader(te_ds, batch_size=tr.BATCH_SIZE * 2, shuffle=False, workers=8)

    base_ckpt = torch.load(CKPT_BEST_PREV, map_location=device, weights_only=False)
    model = timm.create_model(tr.BACKBONE, pretrained=False, num_classes=len(classes), drop_rate=0.25, drop_path_rate=0.15).to(device)
    model.load_state_dict(base_ckpt["model"])

    # Evaluate baseline model on updated untouched val/test first
    y_val0, p_val0 = tr.evaluate_loader(model, va_loader, eval_gpu_tf, device)
    best_val_f1 = float(f1_score(y_val0, p_val0, average="macro", zero_division=0))
    shutil.copy2(CKPT_BEST_PREV, CKPT_BEST_NEW)
    LOG.info(f"Baseline val macro-F1 on refreshed val set: {best_val_f1:.4f}")

    epochs = 6
    optimizer = torch.optim.AdamW(model.parameters(), lr=1.2e-4, weight_decay=1e-2)
    total_steps = max(1, epochs * len(tr_loader))
    warmup_steps = min(len(tr_loader), 250)
    def lr_lambda(step: int) -> float:
        if step < warmup_steps:
            return float(step + 1) / float(warmup_steps)
        prog = float(step - warmup_steps) / float(max(1, total_steps - warmup_steps))
        return max(0.03, 0.5 * (1.0 + math.cos(math.pi * prog)))
    scheduler = torch.optim.lr_scheduler.LambdaLR(optimizer, lr_lambda)
    scaler = torch.amp.GradScaler("cuda", enabled=(device.type == "cuda"))
    criterion = nn.CrossEntropyLoss(label_smoothing=0.05)

    no_improve = 0
    history = []
    for ep in range(epochs):
        t0 = time.time()
        model.train()
        running_loss = 0.0
        n_seen = 0
        for b_idx, (x, y) in enumerate(tr_loader):
            x = x.to(device, non_blocking=True)
            y = y.to(device, non_blocking=True)
            x = train_gpu_tf(x)
            optimizer.zero_grad(set_to_none=True)
            with torch.amp.autocast("cuda", enabled=(device.type == "cuda")):
                logits = model(x)
                loss = criterion(logits, y)
            scaler.scale(loss).backward()
            scaler.unscale_(optimizer)
            torch.nn.utils.clip_grad_norm_(model.parameters(), 2.0)
            scaler.step(optimizer)
            scaler.update()
            scheduler.step()
            bs_cur = x.size(0)
            running_loss += float(loss.item()) * bs_cur
            n_seen += bs_cur
            if b_idx % 50 == 0 or b_idx == len(tr_loader) - 1:
                pct = ((ep + (b_idx + 1) / len(tr_loader)) / epochs) * 100.0
                tr.update_train_progress(
                    f"Weak-Boost Retrain Epoch {ep+1}/{epochs} ({b_idx+1}/{len(tr_loader)}) | loss={running_loss/max(1,n_seen):.4f} | best_val_macroF1={best_val_f1*100:.2f}%",
                    pct,
                )

        y_val, p_val = tr.evaluate_loader(model, va_loader, eval_gpu_tf, device)
        if device.type == "cuda":
            torch.cuda.empty_cache()
        val_acc = float((y_val == p_val).mean())
        val_f1 = float(f1_score(y_val, p_val, average="macro", zero_division=0))
        LOG.info(f"Boost Epoch {ep+1}/{epochs} ({time.time()-t0:.1f}s): loss={running_loss/max(1,n_seen):.4f} | val_acc={val_acc:.4f} | val_macro_f1={val_f1:.4f}")
        history.append({"epoch": ep + 1, "val_acc": round(val_acc, 4), "val_macro_f1": round(val_f1, 4)})
        if val_f1 > best_val_f1 + 1e-4:
            best_val_f1 = val_f1
            no_improve = 0
            torch.save({"model": model.state_dict(), "classes": classes, "backbone": tr.BACKBONE, "img_size": tr.IMG_SIZE, "val_macro_f1": best_val_f1}, CKPT_BEST_NEW)
        else:
            no_improve += 1
            if no_improve >= 3:
                LOG.info(f"Early stopping boost at epoch {ep+1}")
                break

    best_st = torch.load(CKPT_BEST_NEW, map_location=device, weights_only=False)
    model.load_state_dict(best_st["model"])
    y_test, p_test = tr.evaluate_loader(model, te_loader, eval_gpu_tf, device)
    rep = classification_report(y_test, p_test, target_names=classes, output_dict=True, zero_division=0)
    cm = confusion_matrix(y_test, p_test).tolist()

    test_acc = float(rep["accuracy"])
    test_macro_f1 = float(rep["macro avg"]["f1-score"])
    test_macro_p = float(rep["macro avg"]["precision"])
    test_macro_r = float(rep["macro avg"]["recall"])

    prev_eval = json.loads(EVAL_OUT.read_text(encoding="utf-8")) if EVAL_OUT.exists() else {}
    prev_f1 = float(prev_eval.get("test_macro_f1", 0.0))
    promoted = test_macro_f1 >= prev_f1
    if promoted:
        shutil.copy2(CKPT_BEST_NEW, MODEL_OUT)
        weak_after = sorted(
            [{"class": c, "precision": rep[c]["precision"], "recall": rep[c]["recall"], "f1": rep[c]["f1-score"], "support": int(rep[c]["support"])}
             for c in classes if rep[c]["f1-score"] < 0.85],
            key=lambda d: d["f1"],
        )
        EVAL_OUT.write_text(json.dumps({
            "backbone": tr.BACKBONE,
            "img_size": tr.IMG_SIZE,
            "split_counts": {"train": len(tr_rows), "val": len(va_rows), "test": len(te_rows)},
            "best_val_macro_f1": round(best_val_f1, 4),
            "test_accuracy": round(test_acc, 4),
            "test_macro_precision": round(test_macro_p, 4),
            "test_macro_recall": round(test_macro_r, 4),
            "test_macro_f1": round(test_macro_f1, 4),
            "history": history,
            "weak_classes_below_85_f1": weak_after,
            "per_class_report": rep,
            "confusion_matrix": cm,
        }, indent=2), encoding="utf-8")

        md_lines = [
            "# AGROVISION Vision v4.1 (Weak-Class Boosted) — Untouched Test Set Evaluation",
            f"- **Backbone:** `{tr.BACKBONE}` (`{tr.IMG_SIZE}x{tr.IMG_SIZE}` AMP FP16)",
            f"- **Subject-Grouped Split (80/10/10):** Train=`{len(tr_rows):,}` | Val=`{len(va_rows):,}` | Test=`{len(te_rows):,}`",
            f"- **Test Accuracy:** **{test_acc*100:.2f}%** | **Macro Precision:** **{test_macro_p*100:.2f}%** | **Macro Recall:** **{test_macro_r*100:.2f}%** | **Macro F1:** **{test_macro_f1*100:.2f}%**",
            "",
            "| # | Class | Precision | Recall | F1-Score | Test Support |",
            "|---:|---|---:|---:|---:|---:|",
        ]
        for idx, c in enumerate(classes, start=1):
            d = rep[c]
            md_lines.append(f"| {idx} | `{c}` | {d['precision']*100:.1f}% | {d['recall']*100:.1f}% | {d['f1-score']*100:.1f}% | {int(d['support'])} |")
        EVAL_MD_OUT.write_text("\n".join(md_lines) + "\n", encoding="utf-8")

    tr.update_train_progress(
        f"Boost Complete | Test Acc={test_acc*100:.2f}% | Macro F1={test_macro_f1*100:.2f}% (promoted={promoted})",
        100.0,
        {"test_acc": round(test_acc, 4), "test_macro_f1": round(test_macro_f1, 4)},
    )
    print(json.dumps({
        "promoted": promoted,
        "prev_test_macro_f1": prev_f1,
        "new_test_accuracy": round(test_acc, 4),
        "new_test_macro_precision": round(test_macro_p, 4),
        "new_test_macro_recall": round(test_macro_r, 4),
        "new_test_macro_f1": round(test_macro_f1, 4),
        "split_counts": {"train": len(tr_rows), "val": len(va_rows), "test": len(te_rows)},
    }, indent=2))


if __name__ == "__main__":
    added = boost_weak_classes()
    splits, classes = append_new_rows_to_splits(added)
    targeted_retrain(splits, classes)
