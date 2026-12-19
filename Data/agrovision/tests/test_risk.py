import sys
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from app.services.risk_service import predictive_risk_engine

def test_risk_scoring():
    # Scenario 1: Healthy crop in optimal weather
    optimal_weather = {
        "temperature": 24.0,
        "humidity": 55.0,
        "rainfall": 0.0,
        "soil_moisture": 45.0,
    }
    res_healthy = predictive_risk_engine.calculate_risk(
        crop_name="Wheat",
        crop_stage="Vegetative",
        vision_condition="healthy_leaf",
        vision_confidence=95.0,
        weather=optimal_weather,
    )
    print(f"Healthy crop risk score: {res_healthy['risk_score']} ({res_healthy['risk_level']})")
    assert 0 <= res_healthy["risk_score"] <= 100
    assert res_healthy["risk_level"] in ["Very Low", "Low", "Moderate"]

    # Scenario 2: Active armyworm under high humidity & temperature stress during flowering
    stress_weather = {
        "temperature": 36.5,
        "humidity": 88.0,
        "rainfall": 45.0,
        "soil_moisture": 68.0,
    }
    res_pest = predictive_risk_engine.calculate_risk(
        crop_name="Maize",
        crop_stage="Flowering",
        vision_condition="armyworm",
        vision_confidence=92.0,
        weather=stress_weather,
        farmer_symptoms="holes in leaves caterpillars noticed",
    )
    print(f"Pest outbreak risk score: {res_pest['risk_score']} ({res_pest['risk_level']})")
    assert res_pest["risk_score"] > res_healthy["risk_score"]
    assert res_pest["risk_level"] in ["High", "Very High"]
    assert len(res_pest["contributing_factors"]) > 0

    print("[PASS] test_risk_scoring passed.")

if __name__ == "__main__":
    test_risk_scoring()
    print("All risk tests passed!")
