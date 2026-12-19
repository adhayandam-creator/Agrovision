"""
AGROVISION Multi-Class Pathology & Pest Vision Trainer (v3 - 54 Classes)
========================================================================
Trains a two-phase fine-tuned EfficientNetV2B0 Vision AI classifier on
D:/Projects/Future Agritech/Data/dataset_v3/{train,val,test} covering the full
expanded 104-Crop Pathology & Pest Index from trusted agricultural datasets:
  - Native EfficientNetV2 preprocessing [0..255] inside the saved model (100%
    compatible with vision_service.py float32 inputs)
  - Color-preserving geometric augmentation (preserves chlorosis/rust/mildew hues)
  - Square-root balanced per-class sample weights + label smoothing (0.05)
  - Phase 1: Frozen backbone warm-up of regularized Swish head
  - Phase 2: Cosine-decay fine-tuning of upper convolutional blocks (BN frozen)
  - Full held-out dataset_v3/test benchmark + prototype/samples TTA/SAHI eval
"""

from __future__ import annotations

import json
import math
import shutil
import time
from pathlib import Path
from typing import Dict, List, Tuple

import numpy as np
import tensorflow as tf
from PIL import Image
from sklearn.metrics import classification_report, confusion_matrix

DATA_ROOT = Path(r"D:\Projects\Future Agritech\Data")
DATASET_DIR = DATA_ROOT / "dataset_v3"
MODEL_OUT = DATA_ROOT / "pest_vision_model.keras"
CLASSES_OUT = DATA_ROOT / "model_classes.json"
BEST_TMP = DATA_ROOT / "pest_vision_v3_best.keras"
BACKUP_DIR = DATA_ROOT / "archive_old_model"
EVAL_OUT = DATA_ROOT / "vision_v3_eval.json"
PROTO_SAMPLES_DIR = Path(r"D:\Projects\Future Agritech\prototype\samples")

IMG_SIZE = (224, 224)
BATCH_SIZE = 32
SEED = 42


def compute_class_weights_table(train_dir: Path, class_names: List[str]) -> np.ndarray:
    counts = np.array([len(list((train_dir / c).glob("*.jpg"))) for c in class_names], dtype=np.float32)
    counts = np.maximum(counts, 1.0)
    median = float(np.median(counts))
    weights = np.clip(np.sqrt(median / counts), 0.75, 1.50)
    print(f"[Train-v3] {len(class_names)} classes | total train={int(counts.sum())} | median={int(median)}:")
    for c, cnt, w in zip(class_names, counts.astype(int), weights):
        print(f"  {c:26s}: n={cnt:4d} weight={w:.3f}")
    return weights


def make_dataset(
    split_dir: Path,
    class_names: List[str],
    shuffle: bool,
    weight_table: np.ndarray | None = None,
):
    ds = tf.keras.utils.image_dataset_from_directory(
        str(split_dir),
        class_names=class_names,
        label_mode="int",
        image_size=IMG_SIZE,
        batch_size=BATCH_SIZE,
        shuffle=shuffle,
        seed=SEED,
    )
    num_classes = len(class_names)
    if weight_table is not None:
        w_tensor = tf.constant(weight_table, dtype=tf.float32)

        def _map_weighted(x, y):
            return x, tf.one_hot(y, depth=num_classes), tf.gather(w_tensor, y)

        ds = ds.map(_map_weighted, num_parallel_calls=tf.data.AUTOTUNE)
    else:

        def _map_plain(x, y):
            return x, tf.one_hot(y, depth=num_classes)

        ds = ds.map(_map_plain, num_parallel_calls=tf.data.AUTOTUNE)

    return ds.prefetch(tf.data.AUTOTUNE)


def build_model(num_classes: int) -> Tuple[tf.keras.Model, tf.keras.Model]:
    inputs = tf.keras.Input(shape=(224, 224, 3), dtype="float32", name="rgb_0_255")

    aug = tf.keras.Sequential(
        [
            tf.keras.layers.RandomFlip("horizontal_and_vertical"),
            tf.keras.layers.RandomRotation(0.16),
            tf.keras.layers.RandomZoom((-0.12, 0.08)),
            tf.keras.layers.RandomContrast(0.08),
        ],
        name="field_augmentation",
    )(inputs)

    base_model = tf.keras.applications.EfficientNetV2B0(
        input_shape=(224, 224, 3),
        include_top=False,
        weights="imagenet",
        include_preprocessing=True,
    )
    base_model.trainable = False

    feat = base_model(aug, training=False)
    feat = tf.keras.layers.GlobalAveragePooling2D()(feat)
    feat = tf.keras.layers.Dropout(0.30)(feat)
    feat = tf.keras.layers.Dense(320, activation="swish")(feat)
    feat = tf.keras.layers.BatchNormalization()(feat)
    feat = tf.keras.layers.Dropout(0.20)(feat)
    outputs = tf.keras.layers.Dense(num_classes, activation="softmax", dtype="float32", name="pathology_probs")(feat)

    model = tf.keras.Model(inputs=inputs, outputs=outputs, name="agrovision_efficientnetv2b0_v3")
    return model, base_model


def predict_tta_sahi(model: tf.keras.Model, img_path: Path) -> Tuple[np.ndarray, int]:
    """Multi-scale TTA + smart center-focused SAHI matching upgraded vision_service.py."""
    with Image.open(img_path) as im:
        im = im.convert("RGB")
        w, h = im.size
        views: List[Tuple[np.ndarray, float]] = []

        # View 0: full frame (0.45 weight)
        full_arr = np.asarray(im.resize(IMG_SIZE, Image.Resampling.BILINEAR), dtype=np.float32)
        views.append((full_arr, 0.45))

        # View 1: horizontal flip of full frame (0.15 weight)
        views.append((np.ascontiguousarray(full_arr[:, ::-1, :]), 0.15))

        # View 2: center 75% optical zoom crop (0.25 weight)
        cw, ch = max(48, int(w * 0.75)), max(48, int(h * 0.75))
        cx0, cy0 = (w - cw) // 2, (h - ch) // 2
        center_im = im.crop((cx0, cy0, cx0 + cw, cy0 + ch)).resize(IMG_SIZE, Image.Resampling.BILINEAR)
        views.append((np.asarray(center_im, dtype=np.float32), 0.25))

        # Views 3+: high-res quadrant crops when image is large enough (>= 320px)
        tile_views: List[np.ndarray] = []
        if min(w, h) >= 320:
            tw, th = min(w, max(224, int(w * 0.6))), min(h, max(224, int(h * 0.6)))
            for y0 in (0, h - th):
                for x0 in (0, w - tw):
                    crop = im.crop((x0, y0, x0 + tw, y0 + th)).resize(IMG_SIZE, Image.Resampling.BILINEAR)
                    tile_views.append(np.asarray(crop, dtype=np.float32))
            base_weights = [v[1] for v in views]
            per_tile_w = 0.15 / len(tile_views)
            batch = np.array([v[0] for v in views] + tile_views, dtype=np.float32)
            weights = np.array(base_weights + [per_tile_w] * len(tile_views), dtype=np.float32)
        else:
            batch = np.array([v[0] for v in views], dtype=np.float32)
            weights = np.array([v[1] for v in views], dtype=np.float32)
            weights = weights / weights.sum()

        preds = model.predict(batch, verbose=0)
        agg = np.sum(preds * weights[:, None], axis=0)
        return agg, len(batch)


def main() -> None:
    tf.keras.utils.set_random_seed(SEED)
    train_dir = DATASET_DIR / "train"
    val_dir = DATASET_DIR / "val"
    test_dir = DATASET_DIR / "test"

    class_names = sorted([d.name for d in train_dir.iterdir() if d.is_dir() and len(list(d.glob("*.jpg"))) > 0])
    num_classes = len(class_names)
    print(f"[Init] Training EfficientNetV2B0 across {num_classes} classes...")

    weight_table = compute_class_weights_table(train_dir, class_names)
    train_ds = make_dataset(train_dir, class_names, shuffle=True, weight_table=weight_table)
    val_ds = make_dataset(val_dir, class_names, shuffle=False, weight_table=None)
    test_ds = make_dataset(test_dir, class_names, shuffle=False, weight_table=None)

    train_batches = sum(len(list((train_dir / c).glob("*.jpg"))) for c in class_names)
    steps_per_epoch = max(1, math.ceil(train_batches / BATCH_SIZE))

    model, base_model = build_model(num_classes)
    loss_fn = tf.keras.losses.CategoricalCrossentropy(label_smoothing=0.05)

    print("\n=== PHASE 1: Warm-Up Regularized Swish Head (Backbone Frozen, 4 epochs) ===")
    t0 = time.time()
    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=1.4e-3),
        loss=loss_fn,
        metrics=["accuracy", tf.keras.metrics.TopKCategoricalAccuracy(k=3, name="top3_acc")],
    )
    h1 = model.fit(
        train_ds,
        validation_data=val_ds,
        epochs=4,
        callbacks=[
            tf.keras.callbacks.EarlyStopping(monitor="val_accuracy", patience=2, restore_best_weights=True, verbose=1),
        ],
        verbose=2,
    )
    print(f"[Phase 1] Finished in {time.time() - t0:.1f}s | best_val_acc={max(h1.history['val_accuracy']):.4f}")

    print("\n=== PHASE 2: Fine-Tuning Upper EfficientNetV2B0 Blocks (Cosine Decay, 8 epochs) ===")
    t1 = time.time()
    base_model.trainable = True
    freeze_until = max(0, len(base_model.layers) - 95)
    for idx, layer in enumerate(base_model.layers):
        if idx < freeze_until or isinstance(layer, tf.keras.layers.BatchNormalization):
            layer.trainable = False
        else:
            layer.trainable = True

    trainable_count = sum(1 for l in model.layers if l.trainable)
    lr_sched = tf.keras.optimizers.schedules.CosineDecay(
        initial_learning_rate=1.3e-4,
        decay_steps=steps_per_epoch * 8,
        alpha=0.04,
    )
    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=lr_sched),
        loss=loss_fn,
        metrics=["accuracy", tf.keras.metrics.TopKCategoricalAccuracy(k=3, name="top3_acc")],
    )
    if BEST_TMP.exists():
        BEST_TMP.unlink()

    h2 = model.fit(
        train_ds,
        validation_data=val_ds,
        epochs=8,
        callbacks=[
            tf.keras.callbacks.ModelCheckpoint(str(BEST_TMP), monitor="val_accuracy", save_best_only=True, verbose=1),
            tf.keras.callbacks.EarlyStopping(monitor="val_accuracy", patience=3, restore_best_weights=True, verbose=1),
        ],
        verbose=2,
    )
    print(f"[Phase 2] Finished in {time.time() - t1:.1f}s | trainable={trainable_count} | best_val_acc={max(h2.history['val_accuracy']):.4f}")

    best_model = tf.keras.models.load_model(str(BEST_TMP)) if BEST_TMP.exists() else model

    print("\n=== HELD-OUT TEST BENCHMARK (Unseen dataset_v3/test) ===")
    eval_metrics = best_model.evaluate(test_ds, verbose=1, return_dict=True)
    y_true: List[int] = []
    y_probs_list: List[np.ndarray] = []
    for bx, by in test_ds:
        preds = best_model.predict(bx, verbose=0)
        y_probs_list.append(preds)
        y_true.extend(np.argmax(by.numpy(), axis=1).tolist())
    y_probs = np.concatenate(y_probs_list, axis=0)
    y_pred = np.argmax(y_probs, axis=1)

    report_dict = classification_report(y_true, y_pred, target_names=class_names, output_dict=True, zero_division=0)
    print(classification_report(y_true, y_pred, target_names=class_names, digits=3, zero_division=0))

    cm = confusion_matrix(y_true, y_pred)
    confusions: Dict[str, List[Dict]] = {}
    for i, cname in enumerate(class_names):
        row = cm[i].copy()
        row[i] = 0
        top_c = []
        for j in np.argsort(row)[::-1][:2]:
            if row[j] > 0:
                top_c.append({"class": class_names[j], "count": int(row[j])})
        if top_c:
            confusions[cname] = top_c

    print("\n=== PROTOTYPE SAMPLES BENCHMARK (Never in Train/Val/Test) ===")
    proto_eval = {}
    if PROTO_SAMPLES_DIR.exists():
        for sp in sorted(PROTO_SAMPLES_DIR.glob("*.jpg")):
            probs, nviews = predict_tta_sahi(best_model, sp)
            top3 = sorted([(class_names[i], float(probs[i])) for i in range(num_classes)], key=lambda x: -x[1])[:3]
            proto_eval[sp.name] = {
                "views": nviews,
                "top3": [{"class": c, "prob": round(p, 4)} for c, p in top3],
            }
            print(f"  {sp.name:22s} ({nviews} views) -> {top3[0][0]} ({top3[0][1]*100:.1f}%) | alt={top3[1][0]} ({top3[1][1]*100:.1f}%)")

    # Backup previous v2 model cleanly before promoting v3
    BACKUP_DIR.mkdir(parents=True, exist_ok=True)
    if MODEL_OUT.exists():
        shutil.copy2(MODEL_OUT, BACKUP_DIR / "pest_vision_model_v2_prev.keras")
    if CLASSES_OUT.exists():
        shutil.copy2(CLASSES_OUT, BACKUP_DIR / "model_classes_v2_prev.json")

    best_model.save(str(MODEL_OUT))
    CLASSES_OUT.write_text(json.dumps(class_names, indent=2), encoding="utf-8")

    eval_payload = {
        "backbone": "EfficientNetV2B0",
        "num_classes": num_classes,
        "class_names": class_names,
        "test_metrics": {k: float(v) for k, v in eval_metrics.items()},
        "per_class_report": report_dict,
        "top_confusions": confusions,
        "prototype_samples_eval": proto_eval,
        "phase1_best_val_acc": float(max(h1.history["val_accuracy"])),
        "phase2_best_val_acc": float(max(h2.history["val_accuracy"])),
    }
    EVAL_OUT.write_text(json.dumps(eval_payload, indent=2), encoding="utf-8")
    print(f"\n[DONE] Promoted v3 model -> {MODEL_OUT}, classes -> {CLASSES_OUT}, eval -> {EVAL_OUT}")


if __name__ == "__main__":
    main()
