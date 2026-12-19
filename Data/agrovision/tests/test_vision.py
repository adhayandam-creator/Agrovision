import json
import sys
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from app.services.vision_service import vision_ai_service, DISPLAY_NAMES
from app.services.advisory_service import ai_advisory_engine
from app.config import DATA_ROOT, MODEL_CLASSES_PATH, DEFAULT_CLASS_NAMES


def test_vision_readiness():
    assert vision_ai_service.is_ready, "Vision AI model must be loaded and ready."
    if MODEL_CLASSES_PATH.exists():
        disk_classes = json.loads(MODEL_CLASSES_PATH.read_text(encoding="utf-8"))
        assert len(disk_classes) >= 50, f"Expected expanded >=50 classes, found {len(disk_classes)}"
        assert set(vision_ai_service.class_names) == set(disk_classes)
        missing_display = [c for c in disk_classes if c not in DISPLAY_NAMES]
        assert not missing_display, f"Missing DISPLAY_NAMES entries: {missing_display}"
    else:
        assert set(vision_ai_service.class_names) == set(DEFAULT_CLASS_NAMES)
    print(f"[PASS] test_vision_readiness passed ({len(vision_ai_service.class_names)} classes).")


def test_advisory_and_multilingual_coverage():
    weather = {"can_spray": True, "spray_window": "Morning 07:00 - 09:30 AM"}
    for cls in vision_ai_service.class_names:
        for lang in ("en", "hi", "pa"):
            adv = ai_advisory_engine.generate_advisory(
                condition=cls,
                crop_name="Wheat",
                crop_stage="Vegetative",
                risk_level="High",
                weather=weather,
                language=lang,
            )
            assert adv["immediate_action"], f"Empty immediate_action for {cls}/{lang}"
            assert adv["organic_treatment"], f"Empty organic_treatment for {cls}/{lang}"
            assert adv["chemical_treatment"], f"Empty chemical_treatment for {cls}/{lang}"
            assert adv["audio_readout_text"], f"Empty audio_readout_text for {cls}/{lang}"
    print(f"[PASS] test_advisory_and_multilingual_coverage passed across {len(vision_ai_service.class_names)} classes (en/hi/pa).")


def test_heldout_testset_across_all_classes():
    test_root = DATA_ROOT / "dataset_v3" / "test"
    if not test_root.exists():
        test_root = DATA_ROOT / "dataset_v2" / "test"
    assert test_root.exists(), f"Test split missing: {test_root}"

    total = 0
    top1_hits = 0
    top3_hits = 0
    failed_classes = []

    for cls in vision_ai_service.class_names:
        cls_dir = test_root / cls
        samples = sorted(cls_dir.glob("*.jpg"))[:3] if cls_dir.exists() else []
        if not samples:
            continue
        cls_hit = 0
        for sp in samples:
            res = vision_ai_service.predict_single_image(str(sp))
            probs = res["probabilities"]
            top3 = sorted(probs.items(), key=lambda x: -x[1])[:3]
            total += 1
            if res["primary_condition"] == cls:
                top1_hits += 1
                cls_hit += 1
            if any(c == cls for c, _ in top3):
                top3_hits += 1
        if cls_hit == 0:
            failed_classes.append(cls)

    top1_acc = (top1_hits / total) if total else 0.0
    top3_acc = (top3_hits / total) if total else 0.0
    print(
        f"[Held-Out Multi-Class Eval] Tested {total} unseen test images across {len(vision_ai_service.class_names)} classes -> "
        f"Top-1: {top1_hits}/{total} ({top1_acc*100:.1f}%) | Top-3: {top3_hits}/{total} ({top3_acc*100:.1f}%)"
    )
    if failed_classes:
        print(f"  [Info] Zero-hit sample triplets (small sample variance): {failed_classes}")
    assert top1_acc >= 0.72, f"Held-out multi-class Top-1 accuracy too low: {top1_acc:.3f}"
    assert top3_acc >= 0.88, f"Held-out multi-class Top-3 accuracy too low: {top3_acc:.3f}"
    print("[PASS] test_heldout_testset_across_all_classes passed.")


def test_prototype_sample_specimens():
    proto_dir = Path(r"D:\Projects\Future Agritech\prototype\samples")
    assert proto_dir.exists(), "prototype/samples directory missing"
    results = {}
    for sp in sorted(proto_dir.glob("*.jpg")):
        res = vision_ai_service.predict_single_image(str(sp))
        probs = res["probabilities"]
        top3 = sorted(probs.items(), key=lambda x: -x[1])[:3]
        results[sp.name] = (res["primary_condition"], res["confidence_percent"], top3)
        print(f"  [Sample] {sp.name:24s} -> {res['primary_condition']} ({res['confidence_percent']}%) | top3={top3}")
    assert len(results) >= 8
    print("[PASS] test_prototype_sample_specimens completed cleanly.")


if __name__ == "__main__":
    test_vision_readiness()
    test_advisory_and_multilingual_coverage()
    test_heldout_testset_across_all_classes()
    test_prototype_sample_specimens()
    print("All expanded Vision AI tests passed!")
