import os
import secrets
import sys
import tempfile
import time
from pathlib import Path

os.environ["AGROVISION_DRY_RUN_NOTIFS"] = "1"

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from fastapi.testclient import TestClient

from app.database import SyncSessionLocal
from app.main import app
from app.models.farmer import AdminMfaChallenge, Farmer, PhoneOtpChallenge
from app.routers.admin import _hash_admin_otp
from app.routers.auth import _hash_otp, _issue_auth_token
from app.services import admin_security


def test_admin_vault_stealth_and_mfa_isolation():
    orig_vault_path = admin_security._ADMIN_VAULT_PATH
    with tempfile.TemporaryDirectory() as tmpdir:
        tmp_vault = Path(tmpdir) / ".admin_vault.json"
        admin_security._ADMIN_VAULT_PATH = tmp_vault

        try:
            gate_key = "AGV-GATE-TestKey9988"
            passphrase = "UltraSecretAdminPass!2026"
            admin_id = "admin_test"
            totp_secret = admin_security.generate_totp_secret()

            cfg = {
                "admin_id": admin_id,
                "admin_phone": "9382657200",
                "allowed_emails": ["owner@example.com"],
                "gate_key_hash": admin_security.hash_vault_secret(gate_key),
                "passphrase_hash": admin_security.hash_vault_secret(passphrase),
                "totp_secret": totp_secret,
                "failed_attempts": 0,
                "locked_until_ts": 0,
                "last_totp_step": -1,
                "active_session_jtis": [],
                "used_stage_jtis": [],
            }
            admin_security.save_vault_config(cfg)

            with TestClient(app) as client:
                # 1. OpenAPI schema MUST hide admin routes
                schema = client.get("/openapi.json").json()
                paths_str = " ".join(schema.get("paths", {}).keys())
                assert "_vault_9k4m" not in paths_str
                assert "/api/admin" not in paths_str

                # 2. Normal unauthenticated probes & /api/admin MUST return 404 Not Found
                assert client.get("/api/admin/overview").status_code == 404
                assert client.get("/api/_vault_9k4m/overview").status_code == 404
                assert client.get("/api/_vault_9k4m/farmers").status_code == 404
                assert client.post("/api/_vault_9k4m/auth/stage1", json={"admin_id": admin_id, "passphrase": passphrase}).status_code == 404

                # 3. Normal farmer Bearer token CANNOT access admin routes even with valid format (404)
                farmer_token = _issue_auth_token("farmer_regular_user")
                assert (
                    client.get(
                        "/api/_vault_9k4m/overview",
                        headers={"Authorization": f"Bearer {farmer_token}"},
                    ).status_code
                    == 404
                )
                assert (
                    client.get(
                        "/api/_vault_9k4m/overview",
                        headers={"X-Vault-Gate": "wrong-gate-key", "Authorization": f"Bearer {farmer_token}"},
                    ).status_code
                    == 404
                )
                assert (
                    client.get(
                        "/api/_vault_9k4m/overview",
                        headers={"X-Vault-Gate": gate_key, "Authorization": f"Bearer {farmer_token}"},
                    ).status_code
                    == 404
                )

                # 4. Stage 1 wrong passphrase fails (401); valid passes
                bad_s1 = client.post(
                    "/api/_vault_9k4m/auth/stage1",
                    headers={"X-Vault-Gate": gate_key},
                    json={"admin_id": admin_id, "passphrase": "wrong-password-123"},
                )
                assert bad_s1.status_code == 401

                s1 = client.post(
                    "/api/_vault_9k4m/auth/stage1",
                    headers={"X-Vault-Gate": gate_key},
                    json={"admin_id": admin_id, "passphrase": passphrase},
                )
                assert s1.status_code == 200, s1.text
                s1_token = s1.json()["stage1_token"]

                # Farmer cannot skip Stage 2/3 using stage1_token
                assert (
                    client.get(
                        "/api/_vault_9k4m/overview",
                        headers={"X-Vault-Gate": gate_key, "Authorization": f"Bearer {s1_token}"},
                    ).status_code
                    == 404
                )

                # Verify legacy TOTP /stage2 endpoint is removed (404)
                assert (
                    client.post(
                        "/api/_vault_9k4m/auth/stage2",
                        headers={"X-Vault-Gate": gate_key},
                        json={"stage1_token": s1_token, "totp_code": "123456"},
                    ).status_code
                    == 404
                )

                # 5. Stage 2 WhatsApp OTP verification (OTP never leaked in HTTP response)
                otp_send = client.post(
                    "/api/_vault_9k4m/auth/stage3/whatsapp-send",
                    headers={"X-Vault-Gate": gate_key},
                    json={"stage_token": s1_token},
                )
                assert otp_send.status_code == 200, otp_send.text
                send_body = otp_send.json()
                assert "otp" not in send_body
                cid = send_body["challenge_id"]

                # Inject known OTP hash into DB for isolated test verification
                with SyncSessionLocal() as db:
                    ch = db.query(AdminMfaChallenge).filter(AdminMfaChallenge.id == cid).first()
                    assert ch is not None
                    ch.otp_hash = _hash_admin_otp(cid, "928374")
                    db.commit()

                bad_s2 = client.post(
                    "/api/_vault_9k4m/auth/stage3/whatsapp-verify",
                    headers={"X-Vault-Gate": gate_key},
                    json={"stage_token": s1_token, "challenge_id": cid, "otp": "123456"},
                )
                assert bad_s2.status_code == 401

                s2 = client.post(
                    "/api/_vault_9k4m/auth/stage3/whatsapp-verify",
                    headers={"X-Vault-Gate": gate_key},
                    json={"stage_token": s1_token, "challenge_id": cid, "otp": "928374"},
                )
                assert s2.status_code == 200, s2.text
                admin_token = s2.json()["admin_token"]
                assert s2.json()["unlocked"] is True

                # Reusing consumed stage1 token MUST fail
                assert (
                    client.post(
                        "/api/_vault_9k4m/auth/stage3/whatsapp-send",
                        headers={"X-Vault-Gate": gate_key},
                        json={"stage_token": s1_token},
                    ).status_code
                    == 401
                )

                # 7. Access Admin Control Center endpoints with valid Gate + Admin Token
                hdrs = {"X-Vault-Gate": gate_key, "Authorization": f"Bearer {admin_token}"}
                ov = client.get("/api/_vault_9k4m/overview", headers=hdrs)
                assert ov.status_code == 200, ov.text
                assert "counts" in ov.json()

                fm = client.get("/api/_vault_9k4m/farmers", headers=hdrs)
                assert fm.status_code == 200
                au = client.get("/api/_vault_9k4m/audit-logs", headers=hdrs)
                assert au.status_code == 200 and len(au.json()["audit_logs"]) >= 4

                # Even with valid admin_token, omitting X-Vault-Gate MUST fail closed with 404
                assert (
                    client.get("/api/_vault_9k4m/overview", headers={"Authorization": f"Bearer {admin_token}"}).status_code
                    == 404
                )

                # 7b. Admin Lock / Unlock Farmer Account & verify HTTP 423 ACCOUNT_LOCKED enforcement
                temp_phone = f"93{secrets.randbelow(89999999) + 10000000}"
                otp_r = client.post("/api/auth/phone/send-otp", json={"phone": temp_phone, "purpose": "signup"})
                assert otp_r.status_code == 200
                cid_f = otp_r.json()["challenge_id"]
                with SyncSessionLocal() as db:
                    fch = db.query(PhoneOtpChallenge).filter(PhoneOtpChallenge.id == cid_f).first()
                    fch.otp_hash = _hash_otp(cid_f, temp_phone, "445566")
                    db.commit()
                sup = client.post(
                    "/api/auth/signup",
                    json={"phone": temp_phone, "name": "Lock Test Farmer", "pin": "9876", "otp": "445566", "challenge_id": cid_f},
                )
                assert sup.status_code == 200
                test_fid = sup.json()["farmer_id"]
                test_ftoken = sup.json()["auth_token"]

                lock_res = client.post(
                    f"/api/_vault_9k4m/farmers/{test_fid}/lock",
                    headers=hdrs,
                    json={"reason": "Suspected credential sharing"},
                )
                assert lock_res.status_code == 200 and lock_res.json()["locked"] is True

                fm_after = client.get("/api/_vault_9k4m/farmers", headers=hdrs).json()["farmers"]
                locked_row = next(x for x in fm_after if x["id"] == test_fid)
                assert locked_row["admin_locked"] is True
                assert locked_row["admin_lock_reason"] == "Suspected credential sharing"

                # Farmer login, OTP, and /me MUST all fail with 423 ACCOUNT_LOCKED
                locked_login = client.post("/api/auth/login", json={"phone": temp_phone, "pin": "9876"})
                assert locked_login.status_code == 423
                assert locked_login.json()["detail"]["code"] == "ACCOUNT_LOCKED"
                assert locked_login.json()["detail"]["reason"] == "Suspected credential sharing"

                locked_otp = client.post("/api/auth/phone/send-otp", json={"phone": temp_phone, "purpose": "login"})
                assert locked_otp.status_code == 423

                locked_me = client.get("/api/auth/me", headers={"Authorization": f"Bearer {test_ftoken}"})
                assert locked_me.status_code == 423

                # Admin unlocks farmer -> login & /me work again, then delete test farmer via admin
                unlk_res = client.post(f"/api/_vault_9k4m/farmers/{test_fid}/unlock", headers=hdrs)
                assert unlk_res.status_code == 200 and unlk_res.json()["unlocked"] is True
                assert client.post("/api/auth/login", json={"phone": temp_phone, "pin": "9876"}).status_code == 200
                assert client.delete(f"/api/_vault_9k4m/farmers/{test_fid}", headers=hdrs).status_code == 200

                # 8. Logout revokes session JTI immediately
                out = client.post("/api/_vault_9k4m/auth/logout", headers=hdrs)
                assert out.status_code == 200
                assert client.get("/api/_vault_9k4m/overview", headers=hdrs).status_code == 404

                # 9. Lockout after repeated bad attempts
                for _ in range(5):
                    client.post(
                        "/api/_vault_9k4m/auth/stage1",
                        headers={"X-Vault-Gate": gate_key},
                        json={"admin_id": admin_id, "passphrase": "wrong-attempt"},
                    )
                locked_res = client.post(
                    "/api/_vault_9k4m/auth/stage1",
                    headers={"X-Vault-Gate": gate_key},
                    json={"admin_id": admin_id, "passphrase": passphrase},
                )
                assert locked_res.status_code == 429

            print("[PASS] test_admin_vault_stealth_and_mfa_isolation passed all security assertions.")
        finally:
            admin_security._ADMIN_VAULT_PATH = orig_vault_path


if __name__ == "__main__":
    test_admin_vault_stealth_and_mfa_isolation()
