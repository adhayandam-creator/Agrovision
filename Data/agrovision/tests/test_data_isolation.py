import os
import secrets
import sys
from pathlib import Path
from urllib.parse import parse_qs, urlparse

os.environ["AGROVISION_DRY_RUN_NOTIFS"] = "1"

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from fastapi.testclient import TestClient

from app.config import DATA_ROOT
from app.database import SyncSessionLocal
from app.main import app
from app.models.farmer import PhoneOtpChallenge
from app.routers.auth import _hash_otp


def _signup_farmer(client: TestClient, name: str) -> tuple[str, str, str, str]:
    phone = f"91{secrets.randbelow(89999999) + 10000000}"
    otp_res = client.post("/api/auth/phone/send-otp", json={"phone": phone, "purpose": "signup"})
    assert otp_res.status_code == 200, otp_res.text
    cid = otp_res.json()["challenge_id"]
    with SyncSessionLocal() as db:
        ch = db.query(PhoneOtpChallenge).filter(PhoneOtpChallenge.id == cid).first()
        ch.otp_hash = _hash_otp(cid, phone, "112233")
        db.commit()
    res = client.post(
        "/api/auth/signup",
        json={
            "phone": phone,
            "name": name,
            "pin": "5678",
            "otp": "112233",
            "challenge_id": cid,
            "state": "Punjab",
            "district": "Ludhiana",
            "farm_name": f"{name} Plot",
        },
    )
    assert res.status_code == 200, res.text
    body = res.json()
    return body["farmer_id"], body["auth_token"], body["farm_id"], phone


def test_cross_user_data_isolation():
    with TestClient(app) as client:
        farmer_a, token_a, farm_a, phone_a = _signup_farmer(client, "Isolation Farmer A")
        farmer_b, token_b, farm_b, phone_b = _signup_farmer(client, "Isolation Farmer B")
        hdr_a = {"Authorization": f"Bearer {token_a}"}
        hdr_b = {"Authorization": f"Bearer {token_b}"}

        try:
            # Find one real specimen image to upload through /api/predict
            sample_img = next((DATA_ROOT / "dataset").glob("*/*.jpg"), None)
            assert sample_img is not None, "Need a sample image in Data/dataset"
            img_bytes = sample_img.read_bytes()

            pred_a = client.post(
                "/api/predict",
                headers=hdr_a,
                files=[("files", ("leaf_a.jpg", img_bytes, "image/jpeg"))],
                data={"crop_type": "Wheat", "farm_id": farm_a, "farmer_id": farmer_a},
            )
            assert pred_a.status_code == 200, pred_a.text
            rep_a_json = pred_a.json()
            report_a = rep_a_json["report_id"]
            img_url_a = rep_a_json["images"][0]["image_url"]
            parsed_a = urlparse(img_url_a)
            filename_a = Path(parsed_a.path).name
            st_a = parse_qs(parsed_a.query).get("st", [""])[0]
            assert st_a

            pred_b = client.post(
                "/api/predict",
                headers=hdr_b,
                files=[("files", ("leaf_b.jpg", img_bytes, "image/jpeg"))],
                data={"crop_type": "Rice", "farm_id": farm_b, "farmer_id": farmer_b},
            )
            assert pred_b.status_code == 200, pred_b.text
            rep_b_json = pred_b.json()
            report_b = rep_b_json["report_id"]
            img_url_b = rep_b_json["images"][0]["image_url"]
            st_b = parse_qs(urlparse(img_url_b).query).get("st", [""])[0]
            assert st_b

            # Save secret gateway config & send notification for Farmer A
            cfg_a = client.put(
                "/api/notifications/config",
                headers=hdr_a,
                json={"farmer_id": farmer_a, "callmebot_apikey": "SECRET-KEY-FARMER-A", "test_phone": phone_a},
            )
            assert cfg_a.status_code == 200
            notif_a = client.post(
                "/api/notifications/send",
                headers=hdr_a,
                json={"farmer_id": farmer_a, "phone_number": phone_a, "channel": "whatsapp", "message_text": "Secret Alert A", "live": False},
            )
            assert notif_a.status_code == 200
            log_a = notif_a.json()["sent"][0]["id"]

            # 1. Unauthenticated requests MUST fail with 401
            unauth_gets = [
                "/api/farms",
                "/api/reports",
                f"/api/reports/{report_a}",
                "/api/sms",
                "/api/notifications/config",
                "/api/notifications/logs",
                "/api/notifications/stream",
                f"/uploads/{filename_a}",
            ]
            for url in unauth_gets:
                assert client.get(url).status_code == 401, f"Expected 401 on GET {url}"

            assert client.put(f"/api/farms/{farm_a}", json={"farm_name": "Hijacked"}).status_code == 401
            assert client.delete(f"/api/farms/{farm_a}").status_code == 401
            assert client.post("/api/feedback", json={"report_id": report_a, "outcome": "Yes"}).status_code == 401
            assert client.post("/api/sms/send", json={"report_id": report_a, "phone_number": phone_b}).status_code == 401
            assert client.post("/api/notifications/mark-read", json={"log_id": log_a}).status_code == 401
            assert client.delete("/api/notifications/logs").status_code == 401
            assert client.post("/api/auth/onboarding", json={
                "farmer_id": farmer_a, "name": "Hacked", "state": "Bihar", "district": "Patna",
                "farm_name": "Hacked", "current_crop": "Wheat", "crop_stage": "Vegetative"
            }).status_code == 401

            # 2. Cross-User IDOR Checks (Farmer B attempting to touch Farmer A's URLs/IDs -> 403)
            assert client.get(f"/api/farms?farmer_id={farmer_a}", headers=hdr_b).status_code == 403
            farms_b = client.get("/api/farms", headers=hdr_b).json()
            assert all(f["farmer_id"] == farmer_b for f in farms_b) and not any(f["id"] == farm_a for f in farms_b)

            assert client.post("/api/farms", headers=hdr_b, json={"farmer_id": farmer_a, "farm_name": "Inject"}).status_code == 403
            assert client.put(f"/api/farms/{farm_a}", headers=hdr_b, json={"farm_name": "Stolen"}).status_code == 403
            assert client.delete(f"/api/farms/{farm_a}", headers=hdr_b).status_code == 403

            assert client.post(
                "/api/predict",
                headers=hdr_b,
                files=[("files", ("leaf.jpg", img_bytes, "image/jpeg"))],
                data={"crop_type": "Wheat", "farm_id": farm_a},
            ).status_code == 403
            assert client.post(
                "/api/predict",
                headers=hdr_b,
                files=[("files", ("leaf.jpg", img_bytes, "image/jpeg"))],
                data={"crop_type": "Wheat", "farmer_id": farmer_a},
            ).status_code == 403

            assert client.get(f"/api/reports?farmer_id={farmer_a}", headers=hdr_b).status_code == 403
            assert client.get(f"/api/reports?farm_id={farm_a}", headers=hdr_b).status_code == 403
            assert client.get(f"/api/reports/{report_a}", headers=hdr_b).status_code == 403
            reps_b = client.get("/api/reports", headers=hdr_b).json()
            assert all(r["report_id"] != report_a for r in reps_b)

            assert client.post("/api/feedback", headers=hdr_b, json={"report_id": report_a, "outcome": "No"}).status_code == 403
            assert client.post("/api/sms/send", headers=hdr_b, json={"report_id": report_a, "phone_number": phone_b}).status_code == 403
            sms_b = client.get("/api/sms", headers=hdr_b).json()
            assert not any(s["report_id"] == report_a for s in sms_b)

            assert client.get(f"/api/notifications/config?farmer_id={farmer_a}", headers=hdr_b).status_code == 403
            cfg_b = client.get("/api/notifications/config", headers=hdr_b).json()
            assert cfg_b["callmebot_apikey"] != "SECRET-KEY-FARMER-A"
            assert client.put("/api/notifications/config", headers=hdr_b, json={"farmer_id": farmer_a, "test_phone": phone_b}).status_code == 403

            assert client.get(f"/api/notifications/logs?farmer_id={farmer_a}", headers=hdr_b).status_code == 403
            logs_b = client.get("/api/notifications/logs", headers=hdr_b).json()
            assert not any(lg["id"] == log_a or "Secret Alert A" in lg["message_text"] for lg in logs_b)

            assert client.post("/api/notifications/mark-read", headers=hdr_b, json={"log_id": log_a}).status_code == 403
            assert client.post("/api/notifications/mark-read", headers=hdr_b, json={"farmer_id": farmer_a}).status_code == 403
            assert client.delete(f"/api/notifications/logs?farmer_id={farmer_a}", headers=hdr_b).status_code == 403
            # Clearing Farmer B's own logs MUST NOT affect Farmer A's logs
            assert client.delete("/api/notifications/logs", headers=hdr_b).status_code == 200
            logs_a_after = client.get("/api/notifications/logs", headers=hdr_a).json()
            assert any(lg["id"] == log_a for lg in logs_a_after)

            # SSE stream cross-user probe MUST fail (403)
            assert client.get(f"/api/notifications/stream?farmer_id={farmer_a}&token={token_b}").status_code == 403

            # Auth endpoints cross-user probe MUST fail (403)
            assert client.get(f"/api/auth/me?farmer_id={farmer_a}", headers=hdr_b).status_code == 403
            assert client.post("/api/auth/onboarding", headers=hdr_b, json={
                "farmer_id": farmer_a, "name": "Hacked", "state": "Bihar", "district": "Patna",
                "farm_name": "Hacked", "current_crop": "Wheat", "crop_stage": "Vegetative"
            }).status_code == 403
            assert client.delete(f"/api/auth/account?farmer_id={farmer_a}", headers=hdr_b).status_code == 403

            # 3. File download isolation & signed URL checks
            assert client.get(img_url_a).status_code == 200
            assert client.get(f"/uploads/{filename_a}", headers=hdr_a).status_code == 200
            assert client.get(f"/uploads/{filename_a}", headers=hdr_b).status_code == 403
            # Swapping filename while keeping Farmer B's signature MUST fail (403)
            assert client.get(f"/uploads/{filename_a}?st={st_b}").status_code == 403
            # Swapping signature with Farmer A's token on Farmer B's file via Bearer B works ONLY for B's file
            assert client.get(f"/uploads/{filename_a}?st=tampered.token").status_code == 403
            # Path traversal attempt MUST fail
            assert client.get("/uploads/..%2Fagrovision.db", headers=hdr_a).status_code in (400, 404)

            # Verify Farmer A's data is completely intact
            assert client.get(f"/api/reports/{report_a}", headers=hdr_a).status_code == 200
            assert any(f["id"] == farm_a for f in client.get("/api/farms", headers=hdr_a).json())

            print("[PASS] test_cross_user_data_isolation passed all 401/403 IDOR & file download isolation checks.")
        finally:
            client.delete(f"/api/auth/account?farmer_id={farmer_a}", headers=hdr_a)
            client.delete(f"/api/auth/account?farmer_id={farmer_b}", headers=hdr_b)


if __name__ == "__main__":
    test_cross_user_data_isolation()
