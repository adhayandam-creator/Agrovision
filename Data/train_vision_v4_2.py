"""
AGROVISION Vision AI v4.2 Trainer (320x320 Progressive FT + LogitAdj + EMA + Calibration)
======================================================================================
- Reads cleaned, leak-free splits_v4_2.csv (test N=16,898 remains 100% frozen).
- Progressive fine-tuning from pest_vision_v4.pt (256 -> 320x320) on RTX 3050 6GB.
- Batch=24, GradAccum=2 (eff bs=48, measured ~3.85 GB VRAM < 6 GB ceiling).
- Sqrt balanced sampler + mild LogitAdjustedCrossEntropy(tau=0.25, ls=0.04).
- Color-safe GPU transforms.v2 (hue=0.0) + clean cooldown epochs + Model EMA (0.9995).
- Post-training validation TemperatureScaler (15-bin ECE & NLL) before single-shot test eval.
"""

from __future__ import annotations

import os
from pathlib import Path

os.environ.setdefault("HF_HUB_DISABLE_SYMLINKS_WARNING", "1")
_hf_cache = Path.home() / ".cache" / "huggingface" / "hub" / "models--timm--tf_efficientnetv2_s.in21k_ft_in1k"
if _hf_cache.exists() and not os.getenv("HF_TOKEN"):
    os.environ.setdefault("HF_HUB_OFFLINE", "1")

import argparse
import copy
import csv
import json
import logging
import math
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
import torch.nn.functional as F
from sklearn.metrics import classification_report, confusion_matrix, f1_score
from torch.utils.data import Dataset, WeightedRandomSampler
from torchvision.io import ImageReadMode, read_image
import torchvision.transforms.v2 as T2

DATA_ROOT = Path(r"D:\Projects\Future Agritech\Data")
DATASET_ROOT = DATA_ROOT / "dataset_v4"
SPLITS_CSV = DATASET_ROOT / "splits_v4_2.csv"
CKPT_DIR = DATASET_ROOT / "checkpoints"
CLASSES_OUT = DATA_ROOT / "model_classes.json"
MODEL_V41 = DATA_ROOT / "pest_vision_v4.pt"
MODEL_V41_BACKUP = DATA_ROOT / "pest_vision_v4_1_backup.pt"
EVAL_V41_JSON = DATA_ROOT / "vision_v4_eval.json"
EVAL_OUT = DATA_ROOT / "vision_v4_2_eval.json"
EVAL_MD_OUT = DATASET_ROOT / "TEST_EVAL_REPORT_v4_2.md"
CM_CSV_OUT = DATASET_ROOT / "confusion_matrix_54x54_v4_2.csv"
LOG_PATH = DATASET_ROOT / "train_v4_2.log"
PROGRESS_JSON = Path(r"D:\Projects\Future Agritech\prototype\curator_progress.json")

SEED = 42
BACKBONE = "tf_efficientnetv2_s.in21k_ft_in1k"
IMG_SIZE = 320
PRE_RESIZE = 352
BATCH_SIZE = 24
GRAD_ACCUM = 2

CKPT_DIR.mkdir(parents=True, exist_ok=True)
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
    handlers=[logging.FileHandler(LOG_PATH, mode="a", encoding="utf-8"), logging.StreamHandler()],
)
LOG = logging.getLogger("train_v4_2")


def update_train_progress(status: str, pct: float, extra: dict | None = None) -> None:
    try:
        base = json.loads(PROGRESS_JSON.read_text(encoding="utf-8")) if PROGRESS_JSON.exists() else {}
        base["phase"] = "PHASE 3: TRAINING AGROVISION v4.2 (320px)"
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


class AgroDataset(Dataset):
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
    # Hue=0.0 protects purple_blotch_blight & mosaic chlorosis pigments
    train_main = T2.Compose([
        T2.RandomResizedCrop(IMG_SIZE, scale=(0.55, 1.0), ratio=(0.85, 1.15), antialias=True),
        T2.RandomHorizontalFlip(p=0.5),
        T2.RandomVerticalFlip(p=0.25),
        T2.RandomRotation(degrees=20),
        T2.ColorJitter(brightness=0.14, contrast=0.14, saturation=0.10, hue=0.0),
        T2.ToDtype(torch.float32, scale=True),
        T2.Normalize(mean, std),
        T2.RandomErasing(p=0.12, scale=(0.02, 0.08)),
    ])
    train_cooldown = T2.Compose([
        T2.RandomResizedCrop(IMG_SIZE, scale=(0.75, 1.0), ratio=(0.90, 1.10), antialias=True),
        T2.RandomHorizontalFlip(p=0.5),
        T2.RandomVerticalFlip(p=0.20),
        T2.ColorJitter(brightness=0.08, contrast=0.08, saturation=0.05, hue=0.0),
        T2.ToDtype(torch.float32, scale=True),
        T2.Normalize(mean, std),
    ])
    eval_tf = T2.Compose([
        T2.CenterCrop(IMG_SIZE),
        T2.ToDtype(torch.float32, scale=True),
        T2.Normalize(mean, std),
    ])
    return train_main, train_cooldown, eval_tf


class ThreadedBatchLoader:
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
        batches = [indices[i : i + self.batch_size] for i in range(0, len(indices), self.batch_size)]
        with ThreadPoolExecutor(max_workers=self.workers) as ex:
            pending = []
            for b in batches:
                pending.append(ex.submit(self._load_batch, b))
                if len(pending) >= self.workers * 2:
                    yield pending.pop(0).result()
            for fut in pending:
                yield fut.result()


class LogitAdjustedCrossEntropy(nn.Module):
    def __init__(self, class_counts: np.ndarray, tau: float = 0.25, label_smoothing: float = 0.04):
        super().__init__()
        priors = torch.tensor(class_counts, dtype=torch.float32)
        priors = priors / priors.sum()
        self.register_buffer("log_priors", torch.log(priors.clamp(min=1e-12)))
        self.tau = tau
        self.label_smoothing = label_smoothing

    def forward(self, logits: torch.Tensor, targets: torch.Tensor) -> torch.Tensor:
        return F.cross_entropy(logits + self.tau * self.log_priors.unsqueeze(0), targets, label_smoothing=self.label_smoothing)


class ModelEMA:
    def __init__(self, model: nn.Module, decay: float = 0.9995):
        self.ema = copy.deepcopy(model).eval()
        self.decay = decay
        for p in self.ema.parameters():
            p.requires_grad_(False)

    @torch.no_grad()
    def update(self, model: nn.Module) -> None:
        msd = model.state_dict()
        for k, v in self.ema.state_dict().items():
            if v.dtype.is_floating_point:
                v.mul_(self.decay).add_(msd[k], alpha=1.0 - self.decay)
            else:
                v.copy_(msd[k])


class TemperatureScaler(nn.Module):
    def __init__(self, init_temp: float = 1.0):
        super().__init__()
        self.log_temp = nn.Parameter(torch.tensor(math.log(init_temp), dtype=torch.float32))

    @property
    def temperature(self) -> float:
        return float(torch.exp(self.log_temp).clamp(min=0.2, max=5.0).item())

    def forward(self, logits: torch.Tensor) -> torch.Tensor:
        return logits / torch.exp(self.log_temp).clamp(min=0.2, max=5.0)

    def fit(self, val_logits: torch.Tensor, val_targets: torch.Tensor) -> float:
        crit = nn.CrossEntropyLoss()
        opt = torch.optim.LBFGS([self.log_temp], lr=0.05, max_iter=60)

        def closure():
            opt.zero_grad()
            loss = crit(self.forward(val_logits), val_targets)
            loss.backward()
            return loss

        opt.step(closure)
        return self.temperature


def compute_ece(probs: np.ndarray, targets: np.ndarray, n_bins: int = 15) -> float:
    confs = probs.max(axis=1)
    preds = probs.argmax(axis=1)
    accs = (preds == targets).astype(np.float32)
    bins = np.linspace(0.0, 1.0, n_bins + 1)
    ece = 0.0
    n = len(targets)
    for i in range(n_bins):
        mask = (confs > bins[i]) & (confs <= bins[i + 1]) if i > 0 else (confs >= bins[i]) & (confs <= bins[i + 1])
        cnt = int(mask.sum())
        if cnt > 0:
            ece += (cnt / n) * abs(float(accs[mask].mean()) - float(confs[mask].mean()))
    return float(ece)


def evaluate_logits(model: nn.Module, loader, eval_tf, device: torch.device) -> Tuple[np.ndarray, torch.Tensor]:
    model.eval()
    ys, logits_list = [], []
    with torch.no_grad():
        for x, y in loader:
            x = eval_tf(x.to(device, non_blocking=True))
            with torch.amp.autocast("cuda", enabled=(device.type == "cuda")):
                logits = model(x)
            logits_list.append(logits.float().cpu())
            ys.append(y.numpy())
    return np.concatenate(ys), torch.cat(logits_list, dim=0)


def train_and_eval(args) -> None:
    torch.manual_seed(SEED)
    np.random.seed(SEED)
    random.seed(SEED)

    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    if device.type == "cuda":
        torch.backends.cudnn.benchmark = True

    classes = json.loads(CLASSES_OUT.read_text(encoding="utf-8"))
    cls_to_idx = {c: i for i, c in enumerate(classes)}
    rows = list(csv.DictReader(open(SPLITS_CSV, encoding="utf-8")))
    tr_rows = [r for r in rows if r["split"] == "train" and (DATASET_ROOT / r["filepath"]).exists()]
    va_rows = [r for r in rows if r["split"] == "val" and (DATASET_ROOT / r["filepath"]).exists()]
    te_rows = [r for r in rows if r["split"] == "test" and (DATASET_ROOT / r["filepath"]).exists()]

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
        tr_rows, va_rows, te_rows = _cap(tr_rows, 20), _cap(va_rows, 8), _cap(te_rows, 8)

    LOG.info(f"Starting v4.2 training | device={device} | img={IMG_SIZE} | bs={BATCH_SIZE}x{GRAD_ACCUM} | split={len(tr_rows)}/{len(va_rows)}/{len(te_rows)} | smoke={args.smoke_test}")

    train_main_tf, train_cool_tf, eval_tf = get_gpu_transforms()
    tr_ds = AgroDataset(tr_rows, cls_to_idx)
    va_ds = AgroDataset(va_rows, cls_to_idx)
    te_ds = AgroDataset(te_rows, cls_to_idx)

    c_counts = Counter(r["class"] for r in tr_rows)
    counts_arr = np.array([max(1, c_counts[c]) for c in classes], dtype=np.float32)
    max_c = max(c_counts.values())
    sample_weights = [min(6.0, math.sqrt(max_c / max(1, c_counts[r["class"]]))) for r in tr_rows]
    sampler = WeightedRandomSampler(sample_weights, num_samples=len(tr_rows), replacement=True)

    tr_loader = ThreadedBatchLoader(tr_ds, batch_size=BATCH_SIZE, sampler=sampler, workers=8)
    va_loader = ThreadedBatchLoader(va_ds, batch_size=BATCH_SIZE * 2, shuffle=False, workers=8)
    te_loader = ThreadedBatchLoader(te_ds, batch_size=BATCH_SIZE * 2, shuffle=False, workers=8)

    model = timm.create_model(BACKBONE, pretrained=False, num_classes=len(classes), drop_rate=0.25, drop_path_rate=0.15).to(device)
    base_src = MODEL_V41_BACKUP if MODEL_V41_BACKUP.exists() else MODEL_V41
    ckpt_init = torch.load(base_src, map_location=device, weights_only=False)
    model.load_state_dict(ckpt_init["model"])
    LOG.info(f"Warm-started from {base_src.name} (prev img_size={ckpt_init.get('img_size', 256)})")

    ema = ModelEMA(model, decay=0.999)
    criterion = LogitAdjustedCrossEntropy(counts_arr, tau=0.25, label_smoothing=0.04).to(device)

    # Discriminative parameter groups: head/conv_head 2x LR vs stem/early blocks
    head_params, body_params = [], []
    for name, p in model.named_parameters():
        if not p.requires_grad:
            continue
        if any(k in name for k in ("classifier", "conv_head", "bn2")):
            head_params.append(p)
        else:
            body_params.append(p)

    epochs = 2 if args.smoke_test else args.epochs
    optimizer = torch.optim.AdamW(
        [{"params": body_params, "lr": args.lr * 0.5}, {"params": head_params, "lr": args.lr}],
        weight_decay=1e-2,
    )
    opt_steps_per_ep = math.ceil(len(tr_loader) / GRAD_ACCUM)
    total_opt_steps = max(1, epochs * opt_steps_per_ep)
    warmup_steps = min(opt_steps_per_ep, max(8, int(0.08 * total_opt_steps)))

    def lr_lambda(step: int) -> float:
        if step < warmup_steps:
            return float(step + 1) / float(warmup_steps)
        prog = float(step - warmup_steps) / float(max(1, total_opt_steps - warmup_steps))
        return max(0.03, 0.5 * (1.0 + math.cos(math.pi * prog)))

    scheduler = torch.optim.lr_scheduler.LambdaLR(optimizer, lr_lambda)
    scaler = torch.amp.GradScaler("cuda", enabled=(device.type == "cuda"))

    ckpt_last = CKPT_DIR / ("v4_2_smoke_last.pt" if args.smoke_test else "v4_2_last.pt")
    ckpt_best = CKPT_DIR / ("v4_2_smoke_best.pt" if args.smoke_test else "v4_2_best_macro_f1.pt")

    start_epoch = 0
    best_val_f1 = -1.0
    no_improve = 0
    history = []

    if args.resume and ckpt_last.exists():
        st = torch.load(ckpt_last, map_location=device, weights_only=False)
        model.load_state_dict(st["model"])
        ema.ema.load_state_dict(st["ema"])
        optimizer.load_state_dict(st["optimizer"])
        scheduler.load_state_dict(st["scheduler"])
        scaler.load_state_dict(st["scaler"])
        start_epoch = st["epoch"] + 1
        best_val_f1 = st["best_val_f1"]
        no_improve = st["no_improve"]
        history = st.get("history", [])
        LOG.info(f"Resumed v4.2 from epoch {start_epoch} (best_val_f1={best_val_f1:.4f})")
    else:
        # Epoch 0 reference evaluation on refreshed val set
        y_v0, l_v0 = evaluate_logits(model, va_loader, eval_tf, device)
        p_v0 = l_v0.argmax(dim=1).numpy()
        v0_acc = float((y_v0 == p_v0).mean())
        v0_f1 = float(f1_score(y_v0, p_v0, average="macro", zero_division=0))
        LOG.info(f"Baseline v4.1 zero-shot @ {IMG_SIZE} on refreshed val: acc={v0_acc:.4f} | macro_f1={v0_f1:.4f}")
        best_val_f1 = v0_f1
        torch.save({"model": model.state_dict(), "classes": classes, "backbone": BACKBONE, "img_size": IMG_SIZE, "val_macro_f1": best_val_f1}, ckpt_best)

    patience = 3
    for ep in range(start_epoch, epochs):
        t0 = time.time()
        model.train()
        is_cooldown = (not args.smoke_test) and (ep >= max(1, epochs - 2))
        cur_tf = train_cool_tf if is_cooldown else train_main_tf
        running_loss = 0.0
        n_seen = 0
        optimizer.zero_grad(set_to_none=True)

        for b_idx, (x, y) in enumerate(tr_loader):
            x = cur_tf(x.to(device, non_blocking=True))
            y = y.to(device, non_blocking=True)
            with torch.amp.autocast("cuda", enabled=(device.type == "cuda")):
                logits = model(x)
                loss = criterion(logits, y) / GRAD_ACCUM
            scaler.scale(loss).backward()

            if (b_idx + 1) % GRAD_ACCUM == 0 or (b_idx + 1) == len(tr_loader):
                scaler.unscale_(optimizer)
                torch.nn.utils.clip_grad_norm_(model.parameters(), 2.0)
                scaler.step(optimizer)
                scaler.update()
                optimizer.zero_grad(set_to_none=True)
                scheduler.step()
                ema.update(model)

            bs_cur = x.size(0)
            running_loss += float(loss.item()) * GRAD_ACCUM * bs_cur
            n_seen += bs_cur

            if b_idx % 80 == 0 or b_idx == len(tr_loader) - 1:
                pct = ((ep + (b_idx + 1) / len(tr_loader)) / epochs) * 100.0
                update_train_progress(
                    f"v4.2 {'Cooldown ' if is_cooldown else ''}Epoch {ep+1}/{epochs} ({b_idx+1}/{len(tr_loader)}) | loss={running_loss/max(1,n_seen):.4f} | best_val_macroF1={best_val_f1*100:.2f}%",
                    pct,
                )

        y_val, l_raw = evaluate_logits(model, va_loader, eval_tf, device)
        _, l_ema = evaluate_logits(ema.ema, va_loader, eval_tf, device)
        if device.type == "cuda":
            torch.cuda.empty_cache()

        raw_acc = float((y_val == l_raw.argmax(dim=1).numpy()).mean())
        raw_f1 = float(f1_score(y_val, l_raw.argmax(dim=1).numpy(), average="macro", zero_division=0))
        ema_acc = float((y_val == l_ema.argmax(dim=1).numpy()).mean())
        ema_f1 = float(f1_score(y_val, l_ema.argmax(dim=1).numpy(), average="macro", zero_division=0))

        use_ema = ema_f1 >= raw_f1
        val_acc = ema_acc if use_ema else raw_acc
        val_f1 = ema_f1 if use_ema else raw_f1
        win_state = ema.ema.state_dict() if use_ema else model.state_dict()

        tr_loss = running_loss / max(1, n_seen)
        dt = time.time() - t0
        LOG.info(
            f"Epoch {ep+1}/{epochs} ({dt:.1f}s) {'[COOLDOWN]' if is_cooldown else ''}: "
            f"loss={tr_loss:.4f} | raw_f1={raw_f1:.4f} | ema_f1={ema_f1:.4f} | winner={'EMA' if use_ema else 'RAW'} val_acc={val_acc:.4f}"
        )
        history.append({
            "epoch": ep + 1, "cooldown": is_cooldown, "train_loss": round(tr_loss, 4),
            "raw_val_f1": round(raw_f1, 4), "ema_val_f1": round(ema_f1, 4),
            "val_acc": round(val_acc, 4), "sec": round(dt, 1),
        })

        if val_f1 > best_val_f1 + 1e-4:
            best_val_f1 = val_f1
            no_improve = 0
            torch.save({"model": win_state, "classes": classes, "backbone": BACKBONE, "img_size": IMG_SIZE, "val_macro_f1": best_val_f1}, ckpt_best)
        else:
            no_improve += 1

        torch.save({
            "epoch": ep,
            "model": model.state_dict(),
            "ema": ema.ema.state_dict(),
            "optimizer": optimizer.state_dict(),
            "scheduler": scheduler.state_dict(),
            "scaler": scaler.state_dict(),
            "best_val_f1": best_val_f1,
            "no_improve": no_improve,
            "history": history,
        }, ckpt_last)

        if not args.smoke_test and no_improve >= patience:
            LOG.info(f"Early stopping at epoch {ep+1}")
            break

    # Temperature calibration strictly on full validation logits
    best_st = torch.load(ckpt_best, map_location=device, weights_only=False)
    model.load_state_dict(best_st["model"])
    y_val, l_val = evaluate_logits(model, va_loader, eval_tf, device)
    probs_before = F.softmax(l_val, dim=-1).numpy()
    ece_before = compute_ece(probs_before, y_val)
    nll_before = float(F.cross_entropy(l_val, torch.from_numpy(y_val).long()).item())

    ts = TemperatureScaler(1.0)
    temp = ts.fit(l_val, torch.from_numpy(y_val).long())
    with torch.no_grad():
        l_val_cal = ts(l_val)
    probs_after = F.softmax(l_val_cal, dim=-1).numpy()
    ece_after = compute_ece(probs_after, y_val)
    nll_after = float(F.cross_entropy(l_val_cal, torch.from_numpy(y_val).long()).item())
    LOG.info(f"Val Calibration: T={temp:.4f} | ECE {ece_before:.4f}->{ece_after:.4f} | NLL {nll_before:.4f}->{nll_after:.4f}")

    # Single-shot evaluation on frozen N=16,898 test set
    y_test, l_test = evaluate_logits(model, te_loader, eval_tf, device)
    probs_test = F.softmax(l_test / temp, dim=-1).numpy()
    p_test = probs_test.argmax(axis=1)
    test_ece = compute_ece(probs_test, y_test)
    rep = classification_report(y_test, p_test, target_names=classes, output_dict=True, zero_division=0)
    cm = confusion_matrix(y_test, p_test)

    test_acc = float(rep["accuracy"])
    test_macro_f1 = float(rep["macro avg"]["f1-score"])
    test_macro_p = float(rep["macro avg"]["precision"])
    test_macro_r = float(rep["macro avg"]["recall"])
    test_weighted_f1 = float(rep["weighted avg"]["f1-score"])

    # Also compute rice-leaf-only recall for tungro_viral (excluding 46 frozen iNat insect photos in test)
    tungro_idx = cls_to_idx["tungro_viral"]
    tungro_leaf_mask = np.array([r["class"] == "tungro_viral" and r["source"] != "iNaturalist" for r in te_rows])
    tungro_leaf_recall = float((p_test[tungro_leaf_mask] == tungro_idx).mean()) if tungro_leaf_mask.any() else 0.0

    weak_classes = sorted(
        [{"class": c, "precision": rep[c]["precision"], "recall": rep[c]["recall"], "f1": rep[c]["f1-score"], "support": int(rep[c]["support"])}
         for c in classes if rep[c]["f1-score"] < 0.85],
        key=lambda d: d["f1"],
    )

    prev_eval = json.loads(EVAL_V41_JSON.read_text(encoding="utf-8")) if EVAL_V41_JSON.exists() else {}
    prev_f1 = float(prev_eval.get("test_macro_f1", 0.0))
    prev_acc = float(prev_eval.get("test_accuracy", 0.0))
    promoted = (not args.smoke_test) and (test_macro_f1 >= prev_f1) and (test_acc >= prev_acc - 0.002)

    if not args.smoke_test:
        final_payload = {
            "model": best_st["model"],
            "classes": classes,
            "backbone": BACKBONE,
            "img_size": IMG_SIZE,
            "temperature": round(temp, 4),
            "val_macro_f1": round(best_val_f1, 4),
        }
        torch.save(final_payload, ckpt_best)
        if promoted:
            if MODEL_V41.exists() and not MODEL_V41_BACKUP.exists():
                shutil.copy2(MODEL_V41, MODEL_V41_BACKUP)
            torch.save(final_payload, MODEL_V41)

        with open(CM_CSV_OUT, "w", newline="", encoding="utf-8") as f:
            w = csv.writer(f)
            w.writerow(["true\\pred"] + classes)
            for idx, c in enumerate(classes):
                w.writerow([c] + cm[idx].tolist())

        eval_payload = {
            "version": "v4.2",
            "promoted_to_prod": promoted,
            "backbone": BACKBONE,
            "img_size": IMG_SIZE,
            "temperature": round(temp, 4),
            "val_calibration": {
                "ece_before": round(ece_before, 4), "ece_after": round(ece_after, 4),
                "nll_before": round(nll_before, 4), "nll_after": round(nll_after, 4),
            },
            "split_counts": {"train": len(tr_rows), "val": len(va_rows), "test": len(te_rows)},
            "best_val_macro_f1": round(best_val_f1, 4),
            "test_accuracy": round(test_acc, 4),
            "test_macro_precision": round(test_macro_p, 4),
            "test_macro_recall": round(test_macro_r, 4),
            "test_macro_f1": round(test_macro_f1, 4),
            "test_weighted_f1": round(test_weighted_f1, 4),
            "test_ece_15bin": round(test_ece, 4),
            "tungro_leaf_only_recall": round(tungro_leaf_recall, 4),
            "history": history,
            "weak_classes_below_85_f1": weak_classes,
            "per_class_report": rep,
            "confusion_matrix": cm.tolist(),
        }
        EVAL_OUT.write_text(json.dumps(eval_payload, indent=2), encoding="utf-8")

        md_lines = [
            "# AGROVISION Vision v4.2 — Untouched Test Set Evaluation",
            f"- **Backbone:** `{BACKBONE}` (`{IMG_SIZE}x{IMG_SIZE}` AMP FP16, `T={temp:.4f}`)",
            f"- **Split (`splits_v4_2.csv`):** Train=`{len(tr_rows):,}` | Val=`{len(va_rows):,}` | Frozen Test=`{len(te_rows):,}`",
            f"- **Test Accuracy:** **{test_acc*100:.2f}%** *(v4.1: {prev_acc*100:.2f}%)*",
            f"- **Macro F1:** **{test_macro_f1*100:.2f}%** *(v4.1: {prev_f1*100:.2f}%)* | **Weighted F1:** **{test_weighted_f1*100:.2f}%**",
            f"- **Macro Precision:** **{test_macro_p*100:.2f}%** | **Macro Recall:** **{test_macro_r*100:.2f}%** | **Test ECE:** `{test_ece:.4f}`",
            f"- **Tungro Rice-Leaf-Only Test Recall (`N={int(tungro_leaf_mask.sum())}`):** **{tungro_leaf_recall*100:.1f}%**",
            f"- **Promoted to `pest_vision_v4.pt`:** `{promoted}`",
            "",
            "| # | Class | Precision | Recall | F1-Score | Test Support |",
            "|---:|---|---:|---:|---:|---:|",
        ]
        for idx, c in enumerate(classes, start=1):
            d = rep[c]
            md_lines.append(f"| {idx} | `{c}` | {d['precision']*100:.1f}% | {d['recall']*100:.1f}% | {d['f1-score']*100:.1f}% | {int(d['support'])} |")
        EVAL_MD_OUT.write_text("\n".join(md_lines) + "\n", encoding="utf-8")

    update_train_progress(
        f"v4.2 {'Smoke' if args.smoke_test else 'Complete'} | Acc={test_acc*100:.2f}% | Macro F1={test_macro_f1*100:.2f}%",
        100.0,
        {"test_acc": round(test_acc, 4), "test_macro_f1": round(test_macro_f1, 4)},
    )
    print(json.dumps({
        "smoke_test": args.smoke_test,
        "promoted": promoted,
        "temperature": round(temp, 4),
        "val_ece_after": round(ece_after, 4),
        "test_accuracy": round(test_acc, 4),
        "test_macro_f1": round(test_macro_f1, 4),
        "test_weighted_f1": round(test_weighted_f1, 4),
        "test_ece": round(test_ece, 4),
        "tungro_leaf_only_recall": round(tungro_leaf_recall, 4),
        "weak_classes_below_85": len(weak_classes),
    }, indent=2))


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--smoke-test", action="store_true")
    ap.add_argument("--resume", action="store_true")
    ap.add_argument("--epochs", type=int, default=6)
    ap.add_argument("--lr", type=float, default=1.2e-4)
    train_and_eval(ap.parse_args())
