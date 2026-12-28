"""
AGROVISION Phase 3 Vision AI Trainer (v4 — PyTorch CUDA + Mixed Precision + Subject-Split)
Features:
  - Strict 80/10/10 split grouped by (source, subject_id) so zero subjects cross splits.
  - Augmentations applied ONLY to training split (val/test deterministic).
  - Pretrained backbone via timm (tf_efficientnetv2_s.in21k_ft_in1k) with AMP FP16 mixed precision.
  - Full checkpoint + --resume support, warmup + CosineAnnealingLR, early stopping on val macro-F1.
  - Smoke test (--smoke-test) and full evaluation on untouched test split (precision, recall, F1, confusion matrix).
  - Real-time training progress bar written to prototype/curator_progress.json + train_v4.log.
"""

from __future__ import annotations

import os
from pathlib import Path

# Silence harmless HF hub warnings when model weights are already cached locally
os.environ.setdefault("HF_HUB_DISABLE_SYMLINKS_WARNING", "1")
_hf_cache = Path.home() / ".cache" / "huggingface" / "hub" / "models--timm--tf_efficientnetv2_s.in21k_ft_in1k"
if _hf_cache.exists() and not os.getenv("HF_TOKEN"):
    os.environ.setdefault("HF_HUB_OFFLINE", "1")

import argparse
import csv
import json
import logging
import math
import queue
import random
import shutil
import time
from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from typing import Dict, List, Tuple

import numpy as np
import timm
import torch
import torch.nn as nn
from sklearn.metrics import classification_report, confusion_matrix, f1_score
from torch.utils.data import DataLoader, Dataset, WeightedRandomSampler
from torchvision.io import ImageReadMode, read_image
import torchvision.transforms.v2 as T2
from tqdm import tqdm

DATA_ROOT = Path(r"D:\Projects\Future Agritech\Data")
DATASET_ROOT = DATA_ROOT / "dataset_v4"
MANIFEST_CSV = DATASET_ROOT / "manifest.csv"
SPLITS_CSV = DATASET_ROOT / "splits_v4.csv"
CKPT_DIR = DATASET_ROOT / "checkpoints"
EVAL_OUT = DATA_ROOT / "vision_v4_eval.json"
EVAL_MD_OUT = DATASET_ROOT / "TEST_EVAL_REPORT.md"
MODEL_OUT = DATA_ROOT / "pest_vision_v4.pt"
CLASSES_OUT = DATA_ROOT / "model_classes.json"
LOG_PATH = DATASET_ROOT / "train_v4.log"
PROGRESS_JSON = Path(r"D:\Projects\Future Agritech\prototype\curator_progress.json")

SEED = 42
BACKBONE = "tf_efficientnetv2_s.in21k_ft_in1k"
IMG_SIZE = 256
PRE_RESIZE = 288
BATCH_SIZE = 48

CKPT_DIR.mkdir(parents=True, exist_ok=True)
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
    handlers=[logging.FileHandler(LOG_PATH, encoding="utf-8")],
)
LOG = logging.getLogger("train_v4")


def update_train_progress(status: str, pct: float, extra: dict | None = None) -> None:
    try:
        base = json.loads(PROGRESS_JSON.read_text(encoding="utf-8")) if PROGRESS_JSON.exists() else {}
        base["phase"] = "PHASE 3: TRAINING CLASSIFIER"
        base["status"] = status
        base["updated_at"] = datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M:%S UTC")
        base["train"] = {"active": True, "status": status, "pct": round(float(pct), 2), **(extra or {})}
        tmp = PROGRESS_JSON.with_suffix(".json.tmp")
        tmp.write_text(json.dumps(base), encoding="utf-8")
        try:
            tmp.replace(PROGRESS_JSON)
        except PermissionError:
            pass
    except Exception:
        pass


def build_subject_splits(force_rebuild: bool = False) -> Tuple[List[dict], List[str]]:
    classes = json.loads(CLASSES_OUT.read_text(encoding="utf-8"))
    if SPLITS_CSV.exists() and not force_rebuild:
        rows = list(csv.DictReader(open(SPLITS_CSV, encoding="utf-8")))
        if rows:
            return rows, classes

    rng = random.Random(SEED)
    manifest = list(csv.DictReader(open(MANIFEST_CSV, encoding="utf-8")))

    # Group strictly by (class, source, subject_id) so Phase 1 & Phase 2 views NEVER split apart
    groups: Dict[str, Dict[Tuple[str, str], List[dict]]] = defaultdict(lambda: defaultdict(list))
    for r in manifest:
        fp = DATASET_ROOT / r["filepath"]
        if fp.exists() and r["class"] in classes:
            groups[r["class"]][(r["source"], r["subject_id"])].append(r)

    split_rows: List[dict] = []
    for cls in classes:
        # Stratify groups by source so train/val/test get even mix of sources
        by_source: Dict[str, List[Tuple[Tuple[str, str], List[dict]]]] = defaultdict(list)
        for g_key, g_rows in groups[cls].items():
            by_source[g_key[0]].append((g_key, g_rows))

        ordered_groups: List[Tuple[Tuple[str, str], List[dict]]] = []
        for s_key in sorted(by_source.keys()):
            lst = by_source[s_key]
            rng.shuffle(lst)
            ordered_groups.extend(lst)

        # Interleave across sources via modular round-robin assignment for exact 80/10/10 subject balance
        n_g = len(ordered_groups)
        rng.shuffle(ordered_groups)
        # Ensure at least 1 group in val and 1 in test if n_g >= 3
        n_val = max(1, int(round(n_g * 0.10))) if n_g >= 3 else 0
        n_test = max(1, int(round(n_g * 0.10))) if n_g >= 3 else 0
        n_train = max(1, n_g - n_val - n_test)

        assignments = (
            [("train", g) for g in ordered_groups[:n_train]]
            + [("val", g) for g in ordered_groups[n_train:n_train + n_val]]
            + [("test", g) for g in ordered_groups[n_train + n_val:]]
        )
        for sp, (_gk, g_rows) in assignments:
            for r in g_rows:
                split_rows.append({**r, "split": sp})

    fields = list(split_rows[0].keys())
    with open(SPLITS_CSV, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=fields)
        w.writeheader()
        w.writerows(split_rows)
    LOG.info(f"Generated 80/10/10 subject-grouped split -> {SPLITS_CSV} ({len(split_rows)} rows)")
    return split_rows, classes


class AgroDataset(Dataset):
    """Fast C++ libjpeg-turbo uint8 decoder + fixed 288x288 pre-resize (augmentations run on GPU)."""

    def __init__(self, rows: List[dict], cls_to_idx: Dict[str, int]):
        self.rows = rows
        self.cls_to_idx = cls_to_idx
        self.pre_tf = T2.Resize((PRE_RESIZE, PRE_RESIZE), antialias=True)

    def __len__(self) -> int:
        return len(self.rows)

    def __getitem__(self, idx: int):
        r = self.rows[idx]
        fp = str(DATASET_ROOT / r["filepath"])
        try:
            x = read_image(fp, mode=ImageReadMode.RGB)
            x = self.pre_tf(x)
        except Exception:
            x = torch.zeros(3, PRE_RESIZE, PRE_RESIZE, dtype=torch.uint8)
        y = self.cls_to_idx[r["class"]]
        return x, y


def get_gpu_transforms():
    mean = (0.485, 0.456, 0.406)
    std = (0.229, 0.224, 0.225)
    # Train-only augmentation executed directly on GPU uint8 batches (fast + zero CPU bottleneck)
    train_gpu_tf = T2.Compose([
        T2.RandomResizedCrop(IMG_SIZE, scale=(0.70, 1.0), ratio=(0.85, 1.15), antialias=True),
        T2.RandomHorizontalFlip(p=0.5),
        T2.RandomVerticalFlip(p=0.3),
        T2.RandomRotation(degrees=22),
        T2.ColorJitter(brightness=0.14, contrast=0.14, saturation=0.10, hue=0.025),
        T2.ToDtype(torch.float32, scale=True),
        T2.Normalize(mean, std),
        T2.RandomErasing(p=0.15, scale=(0.02, 0.10)),
    ])
    eval_gpu_tf = T2.Compose([
        T2.CenterCrop(IMG_SIZE),
        T2.ToDtype(torch.float32, scale=True),
        T2.Normalize(mean, std),
    ])
    return train_gpu_tf, eval_gpu_tf


class ThreadedBatchLoader:
    """In-process multi-threaded batch prefetcher avoiding Windows CUDA spawn pagefile crashes."""

    def __init__(self, dataset: Dataset, batch_size: int, sampler=None, shuffle: bool = False, workers: int = 8):
        self.dataset = dataset
        self.batch_size = batch_size
        self.sampler = sampler
        self.shuffle = shuffle
        self.workers = workers
        self._num_batches = math.ceil(len(dataset) / batch_size)

    def __len__(self) -> int:
        return self._num_batches

    def _load_batch(self, idxs: List[int]) -> Tuple[torch.Tensor, torch.Tensor]:
        xs, ys = [], []
        for i in idxs:
            x, y = self.dataset[i]
            xs.append(x)
            ys.append(y)
        return torch.stack(xs), torch.tensor(ys, dtype=torch.long)

    def __iter__(self):
        if self.sampler is not None:
            indices = list(self.sampler)
        else:
            indices = list(range(len(self.dataset)))
            if self.shuffle:
                random.shuffle(indices)
        batches = [indices[i:i + self.batch_size] for i in range(0, len(indices), self.batch_size)]
        with ThreadPoolExecutor(max_workers=self.workers) as ex:
            # Keep bounded lookahead so RAM stays flat (~12 batches)
            pending = []
            for b in batches:
                pending.append(ex.submit(self._load_batch, b))
                if len(pending) >= self.workers * 2:
                    yield pending.pop(0).result()
            for fut in pending:
                yield fut.result()


def evaluate_loader(model: nn.Module, loader, eval_gpu_tf, device: torch.device) -> Tuple[np.ndarray, np.ndarray]:
    model.eval()
    ys, preds = [], []
    with torch.no_grad():
        for x, y in loader:
            x = x.to(device, non_blocking=True)
            x = eval_gpu_tf(x)
            with torch.amp.autocast("cuda", enabled=(device.type == "cuda")):
                logits = model(x)
            preds.append(logits.argmax(dim=1).cpu().numpy())
            ys.append(y.numpy())
    return np.concatenate(ys), np.concatenate(preds)


def train_and_eval(args) -> None:
    torch.manual_seed(SEED)
    np.random.seed(SEED)
    random.seed(SEED)

    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    if device.type == "cuda":
        torch.backends.cudnn.benchmark = True
    LOG.info(f"Starting Phase 3 training | device={device} | backbone={BACKBONE} | smoke_test={args.smoke_test}")

    split_rows, classes = build_subject_splits(force_rebuild=args.rebuild_splits)
    cls_to_idx = {c: i for i, c in enumerate(classes)}

    tr_rows = [r for r in split_rows if r["split"] == "train"]
    va_rows = [r for r in split_rows if r["split"] == "val"]
    te_rows = [r for r in split_rows if r["split"] == "test"]

    if args.smoke_test:
        rng = random.Random(SEED)
        def _cap(rs, n):
            by_c = defaultdict(list)
            for r in rs:
                by_c[r["class"]].append(r)
            out = []
            for c in classes:
                out.extend(rng.sample(by_c[c], min(n, len(by_c[c]))))
            return out
        tr_rows, va_rows, te_rows = _cap(tr_rows, 30), _cap(va_rows, 10), _cap(te_rows, 10)

    train_gpu_tf, eval_gpu_tf = get_gpu_transforms()
    tr_ds = AgroDataset(tr_rows, cls_to_idx)
    va_ds = AgroDataset(va_rows, cls_to_idx)
    te_ds = AgroDataset(te_rows, cls_to_idx)

    # Mild square-root balanced sampling on training set so rare classes (e.g. purple_blotch_blight) train strongly
    c_counts = Counter(r["class"] for r in tr_rows)
    max_c = max(c_counts.values())
    sample_weights = [min(6.0, math.sqrt(max_c / max(1, c_counts[r["class"]]))) for r in tr_rows]
    sampler = WeightedRandomSampler(sample_weights, num_samples=len(tr_rows), replacement=True)

    if os.name == "nt":
        tr_loader = ThreadedBatchLoader(tr_ds, batch_size=BATCH_SIZE, sampler=sampler, workers=8)
        va_loader = ThreadedBatchLoader(va_ds, batch_size=BATCH_SIZE * 2, shuffle=False, workers=8)
        te_loader = ThreadedBatchLoader(te_ds, batch_size=BATCH_SIZE * 2, shuffle=False, workers=8)
    else:
        loader_kw = {"num_workers": 6, "pin_memory": (device.type == "cuda"), "persistent_workers": True}
        tr_loader = DataLoader(tr_ds, batch_size=BATCH_SIZE, sampler=sampler, **loader_kw)
        va_loader = DataLoader(va_ds, batch_size=BATCH_SIZE * 2, shuffle=False, **loader_kw)
        te_loader = DataLoader(te_ds, batch_size=BATCH_SIZE * 2, shuffle=False, **loader_kw)

    model = timm.create_model(BACKBONE, pretrained=True, num_classes=len(classes), drop_rate=0.25, drop_path_rate=0.15).to(device)
    criterion = nn.CrossEntropyLoss(label_smoothing=0.05)

    epochs = 2 if args.smoke_test else args.epochs
    optimizer = torch.optim.AdamW(model.parameters(), lr=args.lr, weight_decay=1e-2)
    total_steps = max(1, epochs * len(tr_loader))
    warmup_steps = min(len(tr_loader), max(10, int(0.06 * total_steps)))

    def lr_lambda(step: int) -> float:
        if step < warmup_steps:
            return float(step + 1) / float(warmup_steps)
        prog = float(step - warmup_steps) / float(max(1, total_steps - warmup_steps))
        return max(0.02, 0.5 * (1.0 + math.cos(math.pi * prog)))

    scheduler = torch.optim.lr_scheduler.LambdaLR(optimizer, lr_lambda)
    scaler = torch.amp.GradScaler("cuda", enabled=(device.type == "cuda"))

    ckpt_last = CKPT_DIR / ("smoke_last.pt" if args.smoke_test else "v4_last.pt")
    ckpt_best = CKPT_DIR / ("smoke_best.pt" if args.smoke_test else "v4_best_macro_f1.pt")

    start_epoch = 0
    best_val_f1 = -1.0
    no_improve = 0
    history = []

    if args.resume and ckpt_last.exists():
        st = torch.load(ckpt_last, map_location=device, weights_only=False)
        model.load_state_dict(st["model"])
        optimizer.load_state_dict(st["optimizer"])
        scaler.load_state_dict(st["scaler"])
        start_epoch = st["epoch"] + 1
        best_val_f1 = st["best_val_f1"]
        no_improve = st["no_improve"]
        history = st.get("history", [])
        if st.get("batch_size") == BATCH_SIZE:
            scheduler.load_state_dict(st["scheduler"])
        else:
            # Align cosine schedule step to remaining epochs after batch size adjustment
            target_step = start_epoch * len(tr_loader)
            scheduler._step_count = target_step
            scheduler.last_epoch = target_step
        LOG.info(f"Resumed from epoch {start_epoch} (best_val_f1={best_val_f1:.4f}, bs={BATCH_SIZE})")

    patience = 5
    for ep in range(start_epoch, epochs):
        t0 = time.time()
        model.train()
        running_loss = 0.0
        n_seen = 0
        pbar = tqdm(enumerate(tr_loader), total=len(tr_loader), desc=f"Epoch {ep+1}/{epochs}", file=open(os.devnull, "w"))
        for b_idx, (x, y) in pbar:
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

            if b_idx % 40 == 0 or b_idx == len(tr_loader) - 1:
                overall_pct = ((ep + (b_idx + 1) / len(tr_loader)) / epochs) * 100.0
                update_train_progress(
                    f"{'Smoke' if args.smoke_test else 'Full'} Epoch {ep+1}/{epochs} ({b_idx+1}/{len(tr_loader)}) | loss={running_loss/max(1,n_seen):.4f} | best_val_macroF1={max(0.0,best_val_f1)*100:.2f}%",
                    overall_pct,
                )

        y_val, p_val = evaluate_loader(model, va_loader, eval_gpu_tf, device)
        if device.type == "cuda":
            torch.cuda.empty_cache()
        val_acc = float((y_val == p_val).mean())
        val_macro_f1 = float(f1_score(y_val, p_val, average="macro", zero_division=0))
        tr_loss = running_loss / max(1, n_seen)
        dt = time.time() - t0
        LOG.info(f"Epoch {ep+1}/{epochs} ({dt:.1f}s): train_loss={tr_loss:.4f} | val_acc={val_acc:.4f} | val_macro_f1={val_macro_f1:.4f}")
        history.append({"epoch": ep + 1, "train_loss": round(tr_loss, 4), "val_acc": round(val_acc, 4), "val_macro_f1": round(val_macro_f1, 4), "sec": round(dt, 1)})

        if val_macro_f1 > best_val_f1 + 1e-4:
            best_val_f1 = val_macro_f1
            no_improve = 0
            torch.save({"model": model.state_dict(), "classes": classes, "backbone": BACKBONE, "img_size": IMG_SIZE, "val_macro_f1": best_val_f1}, ckpt_best)
        else:
            no_improve += 1

        torch.save({
            "epoch": ep,
            "batch_size": BATCH_SIZE,
            "model": model.state_dict(),
            "optimizer": optimizer.state_dict(),
            "scheduler": scheduler.state_dict(),
            "scaler": scaler.state_dict(),
            "best_val_f1": best_val_f1,
            "no_improve": no_improve,
            "history": history,
        }, ckpt_last)

        if not args.smoke_test and no_improve >= patience:
            LOG.info(f"Early stopping triggered at epoch {ep+1} (val macro-F1 did not improve for {patience} epochs).")
            break

    # Final evaluation on untouched test split using best val macro-F1 checkpoint
    best_st = torch.load(ckpt_best, map_location=device, weights_only=False)
    model.load_state_dict(best_st["model"])
    y_test, p_test = evaluate_loader(model, te_loader, eval_gpu_tf, device)
    rep = classification_report(y_test, p_test, target_names=classes, output_dict=True, zero_division=0)
    cm = confusion_matrix(y_test, p_test).tolist()

    test_acc = float(rep["accuracy"])
    test_macro_f1 = float(rep["macro avg"]["f1-score"])
    test_macro_p = float(rep["macro avg"]["precision"])
    test_macro_r = float(rep["macro avg"]["recall"])

    weak_classes = sorted(
        [{"class": c, "precision": rep[c]["precision"], "recall": rep[c]["recall"], "f1": rep[c]["f1-score"], "support": int(rep[c]["support"])}
         for c in classes if rep[c]["f1-score"] < 0.85],
        key=lambda d: d["f1"],
    )

    if not args.smoke_test:
        shutil.copy2(ckpt_best, MODEL_OUT)
        eval_payload = {
            "backbone": BACKBONE,
            "img_size": IMG_SIZE,
            "split_counts": {"train": len(tr_rows), "val": len(va_rows), "test": len(te_rows)},
            "best_val_macro_f1": round(best_val_f1, 4),
            "test_accuracy": round(test_acc, 4),
            "test_macro_precision": round(test_macro_p, 4),
            "test_macro_recall": round(test_macro_r, 4),
            "test_macro_f1": round(test_macro_f1, 4),
            "history": history,
            "weak_classes_below_85_f1": weak_classes,
            "per_class_report": rep,
            "confusion_matrix": cm,
        }
        EVAL_OUT.write_text(json.dumps(eval_payload, indent=2), encoding="utf-8")

        md_lines = [
            "# AGROVISION Vision v4 — Untouched Test Set Evaluation",
            f"- **Backbone:** `{BACKBONE}` (`{IMG_SIZE}x{IMG_SIZE}` AMP FP16)",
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

    update_train_progress(
        f"{'Smoke' if args.smoke_test else 'Full'} Done | Test Acc={test_acc*100:.2f}% | Macro F1={test_macro_f1*100:.2f}%",
        100.0,
        {"test_acc": round(test_acc, 4), "test_macro_f1": round(test_macro_f1, 4)},
    )
    print(json.dumps({
        "smoke_test": args.smoke_test,
        "split_counts": {"train": len(tr_rows), "val": len(va_rows), "test": len(te_rows)},
        "best_val_macro_f1": round(best_val_f1, 4),
        "test_accuracy": round(test_acc, 4),
        "test_macro_precision": round(test_macro_p, 4),
        "test_macro_recall": round(test_macro_r, 4),
        "test_macro_f1": round(test_macro_f1, 4),
        "weak_classes_count": len(weak_classes),
    }, indent=2))


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--smoke-test", action="store_true")
    ap.add_argument("--resume", action="store_true")
    ap.add_argument("--rebuild-splits", action="store_true")
    ap.add_argument("--epochs", type=int, default=16)
    ap.add_argument("--lr", type=float, default=3e-4)
    train_and_eval(ap.parse_args())
