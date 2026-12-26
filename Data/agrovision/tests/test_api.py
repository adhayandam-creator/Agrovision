import sys
import os
from pathlib import Path
from fastapi.testclient import TestClient

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from app.main import app
from app.config import DATA_ROOT

client = TestClient(app)

def test_api_health():
    resp = client.get("/api/health")
    assert resp.status_code == 200
    data = resp.json()
    assert data["status"] == "healthy"
    assert data["vision_ai_ready"] is True
    print("[PASS] test_api_health passed.")

def test_api_chat():
    resp = client.post(
        "/api/chat",
        json={
            "message": "Can I spray pesticide today?",
            "crop_type": "Wheat",
            "crop_stage": "Vegetative",
            "current_condition": "aphids",
            "language": "en",
        },
    )
    assert resp.status_code == 200
    data = resp.json()
    assert "reply" in data
    assert len(data["reply"]) > 0
    assert "audio_readout_text" in data
    print(f"Chat reply: {data['reply'][:60]}...")
    print("[PASS] test_api_chat passed.")

def _demo_headers():
    r = client.post("/api/auth/login", json={"phone": "9382657200", "demo_login": True})
    assert r.status_code == 200, r.text
    return {"Authorization": f"Bearer {r.json()['auth_token']}"}

def test_api_farms():
    hdrs = _demo_headers()
    resp = client.post(
        "/api/farms",
        headers=hdrs,
        json={
            "farm_name": "Test Greenfield Farm",
            "latitude": 28.6139,
            "longitude": 77.2090,
            "region": "Delhi Plains",
            "current_crop": "Wheat",
            "crop_stage": "Vegetative",
            "soil_type": "Alluvial",
        },
    )
    assert resp.status_code == 200
    farm_data = resp.json()
    assert "id" in farm_data
    farm_id = farm_data["id"]

    get_resp = client.get("/api/farms", headers=hdrs)
    assert get_resp.status_code == 200
    farms = get_resp.json()
    assert any(f["id"] == farm_id for f in farms)
    client.delete(f"/api/farms/{farm_id}", headers=hdrs)
    print(f"Registered farm ID: {farm_id}")
    print("[PASS] test_api_farms passed.")

def test_api_predict_flow():
    hdrs = _demo_headers()
    # Find a real image in dataset
    dataset_dir = DATA_ROOT / "dataset"
    sample_img = next(dataset_dir.glob("*/*.jpg"), None)
    assert sample_img is not None, "Need at least one test image in dataset."

    with open(sample_img, "rb") as f:
        file_bytes = f.read()

    files = [("files", (sample_img.name, file_bytes, "image/jpeg"))]
    form_data = {
        "crop_type": "Wheat",
        "crop_stage": "Flowering",
        "latitude": 28.6139,
        "longitude": 77.2090,
        "farmer_symptoms": "Yellow spots on leaf blade",
        "language": "en",
    }

    resp = client.post("/api/predict", files=files, data=form_data, headers=hdrs)
    assert resp.status_code == 200, f"Error: {resp.text}"
    report = resp.json()
    assert "report_id" in report
    assert "prediction" in report
    assert "risk_assessment" in report
    assert "advisory" in report

    report_id = report["report_id"]
    print(f"Generated Diagnosis Report: {report_id}")
    print(f"  Condition: {report['prediction']['primary_condition']} ({report['prediction']['confidence_percent']}%)")
    print(f"  Severity: {report['prediction']['severity']}")
    print(f"  Risk Score: {report['risk_assessment']['risk_score']} ({report['risk_assessment']['risk_level']})")
    print(f"  Immediate Action: {report['advisory']['immediate_action'][:70]}...")

    # Test feedback on this report
    fb_resp = client.post(
        "/api/feedback",
        headers=hdrs,
        json={
            "report_id": report_id,
            "outcome": "Yes",
            "comments": "The recommended Neem spray controlled the infestation completely.",
        },
    )
    assert fb_resp.status_code == 200
    fb_data = fb_resp.json()
    assert fb_data["outcome"] == "Yes"
    print("Feedback submitted successfully.")

    # Test reports history retrieval
    rep_resp = client.get("/api/reports", headers=hdrs)
    assert rep_resp.status_code == 200
    reports = rep_resp.json()
    assert len(reports) > 0
    assert any(r["report_id"] == report_id for r in reports)

    print("[PASS] test_api_predict_flow passed.")

if __name__ == "__main__":
    with TestClient(app) as client:
        test_api_health()
        test_api_chat()
        test_api_farms()
        test_api_predict_flow()
    print("All end-to-end API tests passed successfully!")
