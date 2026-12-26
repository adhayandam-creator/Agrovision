import os
import sys
import secrets
from pathlib import Path

os.environ["AGROVISION_DRY_RUN_NOTIFS"] = "1"

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from fastapi.testclient import TestClient
from app.main import app
from app.database import SyncSessionLocal
from app.models.farmer import PhoneOtpChallenge
from app.routers.auth import _hash_otp


def _set_known_otp_for_challenge(challenge_id: str, phone: str, known_otp: str = "654321"):
    with SyncSessionLocal() as db:
        ch = db.query(PhoneOtpChallenge).filter(PhoneOtpChallenge.id == challenge_id).first()
        assert ch is not None
        ch.otp_hash = _hash_otp(challenge_id, phone, known_otp)
        db.commit()


def test_phone_auth_isolation_and_verification():
    test_phone = f"91{secrets.randbelow(89999999) + 10000000}"
    other_phone = f"92{secrets.randbelow(89999999) + 10000000}"
    pin_secret = "8426"

    with TestClient(app) as client:
        # 1. Request signup OTP for brand-new phone
        otp_res = client.post("/api/auth/phone/send-otp", json={"phone": test_phone, "purpose": "signup"})
        assert otp_res.status_code == 200, otp_res.text
        otp_data = otp_res.json()
        assert "otp" not in otp_data, "OTP must NEVER be leaked in HTTP response"
        challenge_id = otp_data["challenge_id"]

        # Inject known OTP hash into DB to simulate farmer reading WhatsApp message
        _set_known_otp_for_challenge(challenge_id, test_phone, "654321")

        # 2. Wrong OTP must fail signup
        bad_signup = client.post(
            "/api/auth/signup",
            json={
                "phone": test_phone,
                "name": "Attacker",
                "pin": "1111",
                "otp": "000000",
                "challenge_id": challenge_id,
            },
        )
        assert bad_signup.status_code == 401

        # 3. Valid OTP + PIN creates account cleanly
        good_signup = client.post(
            "/api/auth/signup",
            json={
                "phone": test_phone,
                "name": "Harpreet Singh",
                "pin": pin_secret,
                "otp": "654321",
                "challenge_id": challenge_id,
                "state": "Punjab",
                "district": "Ludhiana",
                "farm_name": "Sutlej Canal Plot",
            },
        )
        assert good_signup.status_code == 200, good_signup.text
        user_a = good_signup.json()
        farmer_id = user_a["farmer_id"]
        token_a = user_a["auth_token"]
        assert token_a and user_a["has_pin"] is True

        # 3b. Account creation must immediately log/dispatch an automated WhatsApp notification to test_phone
        notif_logs_res = client.get(
            f"/api/notifications/logs?farmer_id={farmer_id}&channel=whatsapp&limit=10",
            headers={"Authorization": f"Bearer {token_a}"},
        )
        assert notif_logs_res.status_code == 200, notif_logs_res.text
        notif_logs = notif_logs_res.json()
        assert any(
            lg.get("phone_number") == test_phone
            and lg.get("direction") == "outbound"
            and "Welcome to AGROVISION" in (lg.get("message_text") or "")
            and (lg.get("detail") or {}).get("event_type") == "account_created"
            for lg in notif_logs
        ), f"Expected account_created WhatsApp log for {test_phone}, got {notif_logs}"

        # 3c. Hourly automation schedule endpoint returns Hourly status
        hourly_res = client.get(
            "/api/notifications/hourly-digest/status",
            headers={"Authorization": f"Bearer {token_a}"},
        )
        assert hourly_res.status_code == 200, hourly_res.text
        hourly_json = hourly_res.json()
        assert "hourly" in (hourly_json.get("schedule") or "").lower()
        assert "sent_this_hour" in hourly_json

        # 4. Duplicate signup with same phone MUST fail (409) - cannot hijack account
        dup_otp = client.post("/api/auth/phone/send-otp", json={"phone": test_phone, "purpose": "signup"})
        assert dup_otp.status_code == 409

        # 5. Phone login WITHOUT pin/otp MUST fail (400)
        no_auth_login = client.post("/api/auth/login", json={"phone": test_phone})
        assert no_auth_login.status_code == 400

        # 6. Demo login shortcut on ANY non-9876543210 phone MUST fail (403)
        spoof_demo = client.post("/api/auth/login", json={"phone": test_phone, "demo_login": True})
        assert spoof_demo.status_code == 403

        # 7. Wrong PIN fails (401)
        wrong_pin = client.post("/api/auth/login", json={"phone": test_phone, "pin": "0000"})
        assert wrong_pin.status_code == 401

        # 8. Correct PIN succeeds
        ok_pin = client.post("/api/auth/login", json={"phone": test_phone, "pin": pin_secret})
        assert ok_pin.status_code == 200
        assert ok_pin.json()["farmer_id"] == farmer_id

        # 9. /api/auth/me without token fails (401); with token returns authenticated user ONLY
        me_no_token = client.get(f"/api/auth/me?phone={test_phone}")
        assert me_no_token.status_code == 401
        me_ok = client.get("/api/auth/me", headers={"Authorization": f"Bearer {token_a}"})
        assert me_ok.status_code == 200
        assert me_ok.json()["farmer_id"] == farmer_id

        # 10. 5 wrong PIN attempts trigger lockout (429)
        for _ in range(4):
            client.post("/api/auth/login", json={"phone": test_phone, "pin": "9999"})
        locked = client.post("/api/auth/login", json={"phone": test_phone, "pin": "9999"})
        assert locked.status_code == 429

        # 11. WhatsApp OTP login still allows real phone owner to recover & reset PIN
        login_otp_res = client.post("/api/auth/phone/send-otp", json={"phone": test_phone, "purpose": "login"})
        assert login_otp_res.status_code == 200, login_otp_res.text
        login_cid = login_otp_res.json()["challenge_id"]
        _set_known_otp_for_challenge(login_cid, test_phone, "778899")
        otp_login = client.post(
            "/api/auth/login",
            json={"phone": test_phone, "otp": "778899", "challenge_id": login_cid, "new_pin": "2468"},
        )
        assert otp_login.status_code == 200, otp_login.text
        assert otp_login.json()["farmer_id"] == farmer_id

        # 12. Create second user & confirm User B token CANNOT delete User A's account (403)
        otp_b_res = client.post("/api/auth/phone/send-otp", json={"phone": other_phone, "purpose": "signup"})
        assert otp_b_res.status_code == 200
        cid_b = otp_b_res.json()["challenge_id"]
        _set_known_otp_for_challenge(cid_b, other_phone, "112233")
        signup_b = client.post(
            "/api/auth/signup",
            json={"phone": other_phone, "name": "User B", "pin": "5555", "otp": "112233", "challenge_id": cid_b},
        )
        assert signup_b.status_code == 200
        token_b = signup_b.json()["auth_token"]
        farmer_b_id = signup_b.json()["farmer_id"]

        cross_del = client.delete(
            f"/api/auth/account?farmer_id={farmer_id}",
            headers={"Authorization": f"Bearer {token_b}"},
        )
        assert cross_del.status_code == 403

        # Cleanup both test users using their own valid tokens
        assert client.delete(f"/api/auth/account?farmer_id={farmer_id}", headers={"Authorization": f"Bearer {token_a}"}).status_code == 200
        assert client.delete(f"/api/auth/account?farmer_id={farmer_b_id}", headers={"Authorization": f"Bearer {token_b}"}).status_code == 200

    print("[PASS] test_phone_auth_isolation_and_verification passed all 14 assertions.")


if __name__ == "__main__":
    test_phone_auth_isolation_and_verification()
