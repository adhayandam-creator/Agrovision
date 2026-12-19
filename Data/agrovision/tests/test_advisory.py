import sys
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from app.services.advisory_service import ai_advisory_engine

def test_advisory_generation():
    mock_weather = {
        "temperature": 27.0,
        "humidity": 65.0,
        "can_spray": True,
        "spray_window": "Optimal morning spray window (7-10 AM)",
    }

    # 1. Healthy Leaf advisory
    adv_healthy = ai_advisory_engine.generate_advisory(
        condition="healthy_leaf",
        crop_name="Wheat",
        crop_stage="Vegetative",
        risk_level="Low",
        weather=mock_weather,
    )
    assert "healthy" in adv_healthy["immediate_action"].lower()
    assert adv_healthy["harvest_safety_interval_days"] == 0
    print("Healthy leaf advisory verified.")

    # 2. Aphids advisory
    adv_aphids = ai_advisory_engine.generate_advisory(
        condition="aphids",
        crop_name="Wheat",
        crop_stage="Vegetative",
        risk_level="High",
        weather=mock_weather,
    )
    assert adv_aphids["chemical_treatment"] is not None
    assert adv_aphids["organic_treatment"] is not None
    assert adv_aphids["harvest_safety_interval_days"] > 0
    print(f"Aphids advisory: {adv_aphids['chemical_treatment']} (PHI: {adv_aphids['harvest_safety_interval_days']} days)")

    # 3. Armyworm advisory
    adv_army = ai_advisory_engine.generate_advisory(
        condition="armyworm",
        crop_name="Maize",
        crop_stage="Flowering",
        risk_level="Critical",
        weather=mock_weather,
    )
    assert "armyworm" in adv_army["immediate_action"].lower()
    assert "dilute" in adv_army["dosage_and_application"].lower() or "ml" in adv_army["dosage_and_application"].lower()
    print("Armyworm advisory verified.")

    print("[PASS] test_advisory_generation passed.")

if __name__ == "__main__":
    test_advisory_generation()
    print("All advisory tests passed!")
