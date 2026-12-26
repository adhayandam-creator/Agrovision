import os
import sys
import json
import secrets
from pathlib import Path

os.environ["AGROVISION_DRY_RUN_NOTIFS"] = "1"
from fastapi.testclient import TestClient

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from app.main import app
from app.config import DATA_ROOT
from app.services.crops_service import crops_registry_service
from app.services.advisory_service import ai_advisory_engine

def test_104_crops_registry():
    crops = crops_registry_service.list_all_crops()
    assert len(crops) == 104, f"Expected exactly 104 crops, got {len(crops)}"
    print(f"[PASS] 104 crops verified. Total count: {len(crops)}")

    # Check specific crop attributes
    rice = crops_registry_service.get_crop("Rice")
    assert rice is not None
    assert rice["ideal_n"] > 0
    assert rice["ideal_p"] > 0
    assert rice["ideal_k"] > 0
    assert rice["optimal_ph"] > 0
    assert "fertiliser" in rice or "fertilisers" in rice
    print(f"[PASS] Rice requirements: N={rice['ideal_n']}, P={rice['ideal_p']}, K={rice['ideal_k']}, pH={rice['optimal_ph']}")

    tomato = crops_registry_service.get_crop("Tomato")
    assert tomato is not None
    print(f"[PASS] Tomato requirements: N={tomato['ideal_n']}, P={tomato['ideal_p']}, K={tomato['ideal_k']}, pH={tomato['optimal_ph']}")

def test_multilingual_advisory_speech():
    mock_weather = {
        "temperature": 29.0,
        "humidity": 78.0,
        "rainfall": 5.0,
        "can_spray": True,
        "spray_window": "Favorable morning window",
    }
    
    languages = ["en", "hi", "ta", "te", "kn", "mr"]
    for lang in languages:
        adv = ai_advisory_engine.generate_advisory(
            condition="armyworm",
            crop_name="Wheat",
            crop_stage="Vegetative",
            risk_level="High",
            weather=mock_weather,
            language=lang,
        )
        assert "audio_readout_text" in adv
        assert len(adv["audio_readout_text"]) > 10
        print(f"[PASS] Localized speech ({lang}) generated: {len(adv['audio_readout_text'])} characters")

def test_auth_and_sms_flow():
    from app.database import SyncSessionLocal
    from app.models.farmer import PhoneOtpChallenge
    from app.routers.auth import _hash_otp

    with TestClient(app) as client:
        # 1. Sign up farmer with Security PIN + verified OTP
        phone = f"98765{secrets.randbelow(89999) + 10000}"
        otp_resp = client.post("/api/auth/phone/send-otp", json={"phone": phone, "purpose": "signup"})
        assert otp_resp.status_code == 200, f"OTP Error: {otp_resp.text}"
        cid = otp_resp.json()["challenge_id"]
        with SyncSessionLocal() as db:
            ch = db.query(PhoneOtpChallenge).filter(PhoneOtpChallenge.id == cid).first()
            ch.otp_hash = _hash_otp(cid, phone, "123456")
            db.commit()

        signup_res = client.post(
            "/api/auth/signup",
            json={
                "phone": phone,
                "name": "Suresh Patel",
                "pin": "4321",
                "otp": "123456",
                "challenge_id": cid,
                "state": "Gujarat",
                "district": "Anand",
                "farm_name": "Green Valley Farm",
                "preferred_language": "hi",
            },
        )
        assert signup_res.status_code == 200, f"Error: {signup_res.text}"
        farmer_data = signup_res.json()
        assert farmer_data["name"] == "Suresh Patel"
        farmer_id = farmer_data["farmer_id"]
        token = farmer_data["auth_token"]
        print(f"[PASS] Farmer signup verified: {farmer_data['name']} (ID: {farmer_id})")

        # 2. Login farmer with Security PIN
        login_res = client.post("/api/auth/login", json={"phone": phone, "pin": "4321"})
        assert login_res.status_code == 200
        assert login_res.json()["farmer_id"] == farmer_id
        print(f"[PASS] Farmer phone + PIN login verified for {phone}")

        # 3. Crops endpoint
        crops_res = client.get("/api/crops")
        assert crops_res.status_code == 200
        assert len(crops_res.json()) == 104
        print("[PASS] GET /api/crops returned all 104 crops")

        # 4. Predict endpoint with SMS dispatch & soil telemetry
        dataset_dir = DATA_ROOT / "dataset"
        sample_img = next(dataset_dir.glob("*/*.jpg"), None)
        assert sample_img is not None

        with open(sample_img, "rb") as f:
            file_bytes = f.read()

        files = [("files", (sample_img.name, file_bytes, "image/jpeg"))]
        form_data = {
            "crop_type": "Tomato",
            "crop_stage": "Flowering",
            "latitude": 22.5645,
            "longitude": 72.9289,
            "farmer_id": farmer_id,
            "language": "hi",
        }

        pred_res = client.post(
            "/api/predict",
            files=files,
            data=form_data,
            headers={"Authorization": f"Bearer {token}"},
        )
        assert pred_res.status_code == 200, f"Error: {pred_res.text}"
        report = pred_res.json()

        assert "risk_assessment" in report
        assert report["risk_assessment"]["soil_n"] is not None
        assert report["risk_assessment"]["soil_p"] is not None
        assert report["risk_assessment"]["soil_k"] is not None
        assert report["risk_assessment"]["soil_ph"] is not None
        assert report["sms_dispatched"] is True
        assert "AGROVISION" in report["sms_text"]
        assert "MITTI" in report["sms_text"]
        assert "CURRENT vs REC" in report["sms_text"]
        print(f"[PASS] Diagnosis generated with Soil NPK ({report['risk_assessment']['soil_n']} / {report['risk_assessment']['soil_p']} / {report['risk_assessment']['soil_k']})")
        print(f"[PASS] SMS dispatch verified. SMS Length: {len(report['sms_text'])} characters")

        # 5. List SMS dispatches
        sms_res = client.get("/api/sms", headers={"Authorization": f"Bearer {token}"})
        assert sms_res.status_code == 200
        sms_list = sms_res.json()
        assert len(sms_list) > 0
        assert any(s["phone_number"] == phone for s in sms_list)
        assert client.delete(
            f"/api/auth/account?farmer_id={farmer_id}",
            headers={"Authorization": f"Bearer {token}"},
        ).status_code == 200
        print("[PASS] GET /api/sms listed recent telemetry SMS successfully")

if __name__ == "__main__":
    test_104_crops_registry()
    test_multilingual_advisory_speech()
    test_auth_and_sms_flow()
    print("All Phase 2 tests passed successfully!")
