import sys
from pathlib import Path
from fastapi.testclient import TestClient

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from app.main import app
from app.config import DATA_ROOT

def test_voice_tts_streaming():
    with TestClient(app) as client:
        # Test Hindi streaming
        hi_res = client.get("/api/voice/tts", params={"text": "शुभ समाचार आपकी फसल पूरी तरह स्वस्थ है", "lang": "hi"})
        assert hi_res.status_code == 200
        assert "audio/mpeg" in hi_res.headers["content-type"]
        assert len(hi_res.content) > 1000
        print(f"[PASS] Hindi gTTS stream: {len(hi_res.content)} bytes of MP3 audio")

        # Test Tamil streaming
        ta_res = client.get("/api/voice/tts", params={"text": "உங்கள் பயிர் ஆரோக்கியமாக உள்ளது", "lang": "ta"})
        assert ta_res.status_code == 200
        assert "audio/mpeg" in ta_res.headers["content-type"]
        assert len(ta_res.content) > 1000
        print(f"[PASS] Tamil gTTS stream: {len(ta_res.content)} bytes of MP3 audio")

        # Test Telugu streaming
        te_res = client.get("/api/voice/tts", params={"text": "మీ పంట ఆరోగ్యంగా ఉంది", "lang": "te"})
        assert te_res.status_code == 200
        assert "audio/mpeg" in te_res.headers["content-type"]
        assert len(te_res.content) > 1000
        print(f"[PASS] Telugu gTTS stream: {len(te_res.content)} bytes of MP3 audio")

        # Test English streaming
        en_res = client.get("/api/voice/tts", params={"text": "Your wheat crop is healthy", "lang": "en"})
        assert en_res.status_code == 200
        assert "audio/mpeg" in en_res.headers["content-type"]
        assert len(en_res.content) > 1000
        print(f"[PASS] English gTTS stream: {len(en_res.content)} bytes of MP3 audio")

def test_telemetry_comparison_and_sms():
    with TestClient(app) as client:
        login_res = client.post("/api/auth/login", json={"phone": "9382657200", "demo_login": True})
        assert login_res.status_code == 200, login_res.text
        hdrs = {"Authorization": f"Bearer {login_res.json()['auth_token']}"}
        dataset_dir = DATA_ROOT / "dataset"
        sample_img = next(dataset_dir.glob("*/*.jpg"), None)
        assert sample_img is not None

        with open(sample_img, "rb") as f:
            file_bytes = f.read()

        files = [("files", (sample_img.name, file_bytes, "image/jpeg"))]
        form_data = {
            "crop_type": "Wheat",
            "crop_stage": "Vegetative",
            "latitude": 28.6139,
            "longitude": 77.2090,
            "current_n": 72.5,
            "current_p": 38.0,
            "current_k": 44.0,
            "current_ph": 6.8,
            "current_moisture": 46.0,
            "language": "hi",
        }

        res = client.post("/api/predict", files=files, data=form_data, headers=hdrs)
        assert res.status_code == 200, f"Error: {res.text}"
        data = res.json()

        # Check telemetry comparison
        risk = data["risk_assessment"]
        assert "telemetry_comparison" in risk
        telemetry = risk["telemetry_comparison"]
        assert len(telemetry) == 8, f"Expected 8 telemetry parameters, got {len(telemetry)}"

        params = {item["parameter_key"]: item for item in telemetry}
        assert "n" in params
        assert "p" in params
        assert "k" in params
        assert "ph" in params
        assert "moisture" in params
        assert "temp" in params
        assert "humidity" in params
        assert "rainfall" in params

        # Verify Nitrogen values
        n_item = params["n"]
        assert n_item["current_value"] == 72.5
        assert n_item["recommended_value"] > 0
        assert n_item["status"] in ["Optimal", "Deficient", "Slightly Low", "Excessive"]
        assert n_item["status_level"] in ["good", "warning", "danger"]
        assert len(n_item["advice"]) > 5
        print(f"[PASS] Nitrogen Telemetry: Current={n_item['current_value']}, Rec={n_item['recommended_value']}, Status={n_item['status']}")

        # Verify SMS text includes Current vs Recommended
        sms_text = data["sms_text"]
        assert "CURRENT vs REC" in sms_text
        assert "72.5 kg/ha" in sms_text
        assert "Rec:" in sms_text
        assert "MAUSAM REPORT" in sms_text
        print(f"[PASS] SMS Telemetry Alert contains Current vs Recommended values correctly!")

if __name__ == "__main__":
    test_voice_tts_streaming()
    test_telemetry_comparison_and_sms()
    print("\nAll Phase 3 tests completed successfully!")
