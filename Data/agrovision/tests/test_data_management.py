import asyncio
import json
import os
import secrets
import shutil
import sqlite3
import sys
import tempfile
from datetime import datetime, timedelta, timezone
from pathlib import Path
from zoneinfo import ZoneInfo

import pytest
from fastapi.testclient import TestClient
from sqlalchemy import text

os.environ["AGROVISION_DRY_RUN_NOTIFS"] = "1"

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from app.config import DB_PATH, DATA_ROOT
from app.database import AsyncSessionLocal, SyncSessionLocal
from app.main import app
from app.models.farmer import DataAuditLog, Farm, Farmer, PhoneOtpChallenge
from app.models.notification import NotificationLog
from app.models.report import DiseaseReport
from app.routers.auth import _hash_otp, permanently_delete_farmer
from app.services.data_management import (
    create_encrypted_backup,
    parse_date_only,
    record_deletion_tombstone,
    restore_encrypted_backup,
    run_retention_purge,
    scrub_secrets,
    to_utc_iso,
)
from app.services.messaging_service import broadcaster


def _signup_farmer(client: TestClient, name: str) -> tuple[str, str, str, str]:
    phone = f"92{secrets.randbelow(89999999) + 10000000}"
    otp_res = client.post("/api/auth/phone/send-otp", json={"phone": phone, "purpose": "signup"})
    assert otp_res.status_code == 200, otp_res.text
    cid = otp_res.json()["challenge_id"]
    with SyncSessionLocal() as db:
        ch = db.query(PhoneOtpChallenge).filter(PhoneOtpChallenge.id == cid).first()
        ch.otp_hash = _hash_otp(cid, phone, "445566")
        db.commit()
    res = client.post(
        "/api/auth/signup",
        json={
            "phone": phone,
            "name": name,
            "pin": "5678",
            "otp": "445566",
            "challenge_id": cid,
            "state": "West Bengal",
            "district": "Bardhaman",
            "farm_name": f"{name} Main",
        },
    )
    assert res.status_code == 200, res.text
    body = res.json()
    return body["farmer_id"], body["auth_token"], body["farm_id"], phone


def _cleanup_farmer_sync(farmer_id: str):
    async def _run():
        async with AsyncSessionLocal() as db:
            row = (await db.execute(text("SELECT id FROM farmers WHERE id = :id"), {"id": farmer_id})).first()
            if row:
                await permanently_delete_farmer(db, farmer_id, deleted_by="pytest_cleanup")

    asyncio.run(_run())


def test_optimistic_locking_duplicates_soft_delete_pagination_search_preferences_notifs():
    with TestClient(app) as client:
        farmer_id, token, primary_farm_id, phone = _signup_farmer(client, "DataMgmt Farmer")
        hdr = {"Authorization": f"Bearer {token}"}

        try:
            # 1. Server validation rejects invalid coordinates / acreage / date-only format
            bad_farm = client.post(
                "/api/farms",
                headers=hdr,
                json={
                    "farm_name": "Invalid Field",
                    "latitude": 140.0,
                    "longitude": 87.5,
                    "acreage": -3.0,
                    "current_crop": "Wheat",
                    "sowing_date": "2026-10-15T12:00:00Z",
                },
            )
            assert bad_farm.status_code == 422

            # 2. Create 28 parcels cleanly to verify cursor pagination (25 default, 100 max), sorting, search
            created_ids = []
            for idx in range(28):
                r = client.post(
                    "/api/farms",
                    headers=hdr,
                    json={
                        "farm_name": f"Parcel_{idx:02d}",
                        "latitude": 23.10 + (idx * 0.01),
                        "longitude": 87.50 + (idx * 0.01),
                        "acreage": 2.5 + idx * 0.1,
                        "current_crop": "Wheat" if idx % 2 == 0 else "Rice",
                        "crop_stage": "Vegetative",
                        "sowing_date": "2026-10-12",
                    },
                )
                assert r.status_code == 200, r.text
                body = r.json()
                assert body["version"] == 1
                assert body["sowing_date"] == "2026-10-12"
                assert body["created_at"].endswith("Z")
                created_ids.append(body["id"])

            # Exact duplicate farm_name -> 409 Conflict
            exact_dup = client.post(
                "/api/farms",
                headers=hdr,
                json={
                    "farm_name": "  parcel_00 ",
                    "latitude": 23.10,
                    "longitude": 87.50,
                    "acreage": 2.0,
                    "current_crop": "Wheat",
                },
            )
            assert exact_dup.status_code == 409

            # Likely duplicate: different name, same crop within ~50m -> non-blocking warning, no auto-merge
            likely_dup = client.post(
                "/api/farms",
                headers=hdr,
                json={
                    "farm_name": "Parcel_00_East_Annex",
                    "latitude": 23.1002,
                    "longitude": 87.5002,
                    "acreage": 1.8,
                    "current_crop": "Wheat",
                },
            )
            assert likely_dup.status_code == 200, likely_dup.text
            assert len(likely_dup.json()["duplicate_warnings"]) >= 1

            # 3. Optimistic locking: update succeeds with current version, fails 409 with stale version
            target_id = created_ids[0]
            upd1 = client.put(
                f"/api/farms/{target_id}",
                headers=hdr,
                json={"acreage": 4.2, "version": 1},
            )
            assert upd1.status_code == 200, upd1.text
            assert upd1.json()["version"] == 2

            stale_upd = client.put(
                f"/api/farms/{target_id}",
                headers=hdr,
                json={"acreage": 9.9, "version": 1},
            )
            assert stale_upd.status_code == 409
            assert stale_upd.json()["detail"]["code"] == "VERSION_CONFLICT"

            # 4. Cursor pagination: default limit=25, page 2 collects remaining without overlap/skip
            p1 = client.get("/api/farms/paged", headers=hdr)
            assert p1.status_code == 200
            j1 = p1.json()
            assert j1["limit"] == 25
            assert len(j1["items"]) == 25
            assert j1["has_more"] is True and j1["next_cursor"]

            p2 = client.get(f"/api/farms/paged?cursor={j1['next_cursor']}", headers=hdr)
            assert p2.status_code == 200
            j2 = p2.json()
            assert len(j2["items"]) == 5  # 1 primary + 28 + 1 annex = 30 total
            ids_p1 = {x["id"] for x in j1["items"]}
            ids_p2 = {x["id"] for x in j2["items"]}
            assert ids_p1.isdisjoint(ids_p2)

            # Allowlist sort check
            bad_sort = client.get("/api/farms/paged?sort_by=farmer_id;DROP%20TABLE", headers=hdr)
            assert bad_sort.status_code == 400

            # Search & crop filter across full dataset
            filt = client.get("/api/farms/paged?crop=Rice&limit=100", headers=hdr)
            assert filt.status_code == 200
            assert all(x["current_crop"] == "Rice" for x in filt.json()["items"])
            assert len(filt.json()["items"]) == 14

            # 5. Soft delete hides record & frees unique parcel name, trash shows it, restore recovers it
            del_r = client.delete(f"/api/farms/{target_id}", headers=hdr)
            assert del_r.status_code == 200
            assert del_r.json()["soft_deleted"] is True

            active_names = {x["farm_name"] for x in client.get("/api/farms", headers=hdr).json()}
            assert "Parcel_00" not in active_names

            trash_ids = {x["id"] for x in client.get("/api/farms/trash", headers=hdr).json()}
            assert target_id in trash_ids

            restored = client.post(f"/api/farms/{target_id}/restore", headers=hdr)
            assert restored.status_code == 200
            assert restored.json()["deleted_at"] is None

            # 6. Global search scoped to authenticated user + crops
            gs = client.get("/api/search?q=Annex", headers=hdr)
            assert gs.status_code == 200
            assert len(gs.json()["groups"]["parcels"]) >= 1

            # 7. Notification matrix forces security_alerts ON across all channels
            notif_up = client.put(
                "/api/notifications/config",
                headers=hdr,
                json={
                    "channel_preferences": {
                        "diagnosis": {"in_app": True, "push": False, "email": True},
                        "weather_spray": {"in_app": False, "push": False, "email": False},
                        "system_updates": {"in_app": True, "push": False, "email": False},
                        "security_alerts": {"in_app": False, "push": False, "email": False},
                    }
                },
            )
            assert notif_up.status_code == 200, notif_up.text
            mat = notif_up.json()["channel_preferences"]
            assert mat["security_alerts"] == {"in_app": True, "push": True, "email": True}
            assert mat["diagnosis"]["email"] is True
            assert mat["weather_spray"]["in_app"] is False

            # 8. Preferences sync + version conflict
            pref1 = client.put(
                "/api/auth/preferences",
                headers=hdr,
                json={"theme": "dark", "language": "hi", "layout": "compact", "tutorial_completed": True, "version": 1},
            )
            assert pref1.status_code == 200, pref1.text
            assert pref1.json()["theme"] == "dark"
            assert pref1.json()["version"] == 2
            pref_stale = client.put(
                "/api/auth/preferences",
                headers=hdr,
                json={"theme": "light", "version": 1},
            )
            assert pref_stale.status_code == 409

            # 9. Secret-free append-only DataAuditLog verification
            with SyncSessionLocal() as db:
                audits = db.query(DataAuditLog).filter(DataAuditLog.actor_id == farmer_id).all()
                assert len(audits) >= 3
                for a in audits:
                    combined = f"{a.old_values_json or ''}{a.new_values_json or ''}{a.actor_label or ''}"
                    assert "5678" not in combined
                    assert "445566" not in combined

                # Verify SQLite append-only triggers forbid direct UPDATE or DELETE
                with pytest.raises(Exception):
                    db.execute(text("UPDATE data_audit_logs SET actor_label = 'tampered'"))
                    db.commit()
                db.rollback()
                with pytest.raises(Exception):
                    db.execute(text("DELETE FROM data_audit_logs WHERE actor_id = :fid"), {"fid": farmer_id})
                    db.commit()
                db.rollback()
        finally:
            _cleanup_farmer_sync(farmer_id)


def test_secret_scrubber_and_dst_date_time_safety():
    scrubbed = scrub_secrets({
        "pin": "9876",
        "password": "secret-pass",
        "otp_code": "123456",
        "nested": {"auth_token": "tok_abc", "crop_name": "Wheat"},
    })
    assert scrubbed["pin"] == "[REDACTED]"
    assert scrubbed["password"] == "[REDACTED]"
    assert scrubbed["otp_code"] == "[REDACTED]"
    assert scrubbed["nested"]["auth_token"] == "[REDACTED]"
    assert scrubbed["nested"]["crop_name"] == "Wheat"

    # DST Spring Forward (America/New_York 2026-03-08) and Fall Back (2026-11-01)
    spring_utc = datetime(2026, 3, 8, 7, 30, tzinfo=timezone.utc)
    fall_utc = datetime(2026, 11, 1, 6, 30, tzinfo=timezone.utc)
    assert to_utc_iso(spring_utc) == "2026-03-08T07:30:00Z"
    assert to_utc_iso(fall_utc) == "2026-11-01T06:30:00Z"

    ny = ZoneInfo("America/New_York")
    ist = ZoneInfo("Asia/Kolkata")
    assert spring_utc.astimezone(ny).strftime("%z") == "-0400"
    assert (spring_utc - timedelta(hours=1)).astimezone(ny).strftime("%z") == "-0500"
    assert fall_utc.astimezone(ist).strftime("%Y-%m-%d") == "2026-11-01"

    # Date-only sowing_date never shifts across timezones and rejects timestamps
    assert parse_date_only("2026-11-01") == "2026-11-01"
    with pytest.raises(ValueError):
        parse_date_only("2026-11-01T00:00:00Z")


def test_encrypted_backup_restore_and_tombstone_enforcement():
    with tempfile.TemporaryDirectory() as tmpdir:
        tmp = Path(tmpdir)
        backup_dir = tmp / "backups"
        tomb_dir = tmp / "tombstones"
        test_db = tmp / "agro_test.db"

        # Snapshot current initialized schema cleanly via SQLite online backup (WAL-safe)
        src_c = sqlite3.connect(str(DB_PATH), timeout=30.0)
        dst_c = sqlite3.connect(str(test_db), timeout=30.0)
        try:
            src_c.backup(dst_c)
        finally:
            dst_c.close()
            src_c.close()

        # Insert isolated synthetic farmer into test DB, back it up BEFORE deletion
        victim_id = f"victim-{secrets.token_hex(6)}"
        victim_phone = f"99{secrets.randbelow(89999999) + 10000000}"
        now_str = datetime.now(timezone.utc).replace(tzinfo=None).strftime("%Y-%m-%d %H:%M:%S")

        conn = sqlite3.connect(str(test_db))
        try:
            conn.execute(
                "INSERT INTO farmers (id, name, phone, auth_provider, preferred_language, role, version, created_at, updated_at) "
                "VALUES (?, ?, ?, 'phone', 'en', 'farmer', 1, ?, ?)",
                (victim_id, "Restored Tombstone Check", victim_phone, now_str, now_str),
            )
            conn.execute(
                "INSERT INTO farms (id, farmer_id, farm_name, acreage, current_crop, crop_stage, version, created_at, updated_at) "
                "VALUES (?, ?, 'PreDeletion Plot', 3.0, 'Wheat', 'Vegetative', 1, ?, ?)",
                (f"farm-{secrets.token_hex(4)}", victim_id, now_str, now_str),
            )
            conn.commit()
        finally:
            conn.close()

        meta = create_encrypted_backup(
            kind="daily",
            reason="pytest_verify",
            backup_dir=backup_dir,
            db_path=test_db,
        )
        enc_file = backup_dir / "daily" / meta["file"]
        assert enc_file.exists()
        raw_enc = enc_file.read_bytes()
        assert b"Restored Tombstone Check" not in raw_enc  # Confirmed AES-256-GCM encrypted

        # Now farmer explicitly requests account deletion -> record tombstone & wipe DB
        record_deletion_tombstone(
            farmer_id=victim_id,
            phone=victim_phone,
            deleted_by="self",
            tombstone_dir=tomb_dir,
        )
        restored_db = tmp / "restored_target.db"
        res = restore_encrypted_backup(
            meta["backup_id"],
            target_db_path=restored_db,
            backup_dir=backup_dir,
            tombstone_dir=tomb_dir,
        )
        assert res["integrity_check"] == "ok"
        assert res["tombstones_reapplied"] == 1

        # Verify deleted farmer does NOT resurrect in the restored DB!
        rconn = sqlite3.connect(str(restored_db))
        cnt = rconn.execute("SELECT COUNT(*) FROM farmers WHERE id = ?", (victim_id,)).fetchone()[0]
        fcnt = rconn.execute("SELECT COUNT(*) FROM farms WHERE farmer_id = ?", (victim_id,)).fetchone()[0]
        rconn.close()
        assert cnt == 0
        assert fcnt == 0


def test_user_scoped_sse_broadcaster_isolation():
    async def _check():
        q_a = broadcaster.subscribe("farmer-a")
        q_b = broadcaster.subscribe("farmer-b")
        try:
            await broadcaster.publish({"type": "farmer_sync", "farmer_id": "farmer-a", "entity": "farm"})
            ev_a = await asyncio.wait_for(q_a.get(), timeout=1.0)
            assert ev_a["farmer_id"] == "farmer-a"
            assert q_b.empty()
        finally:
            broadcaster.unsubscribe(q_a)
            broadcaster.unsubscribe(q_b)

    asyncio.run(_check())


def test_retention_purge_schedule_and_audit_purge_window():
    async def _run():
        expired_ts = (datetime.now(timezone.utc) - timedelta(days=400)).replace(tzinfo=None)
        old_soft_ts = (datetime.now(timezone.utc) - timedelta(days=45)).replace(tzinfo=None)
        synthetic_fid = f"ret-farmer-{secrets.token_hex(4)}"
        synthetic_aud = f"ret-aud-{secrets.token_hex(4)}"

        async with AsyncSessionLocal() as db:
            db.add(
                Farmer(
                    id=synthetic_fid,
                    name="Expired SoftDelete",
                    phone=f"98{secrets.randbelow(89999999) + 10000000}",
                    auth_provider="phone",
                    preferred_language="en",
                    deleted_at=old_soft_ts,
                    created_at=old_soft_ts,
                    updated_at=old_soft_ts,
                )
            )
            db.add(
                DataAuditLog(
                    id=synthetic_aud,
                    actor_id=synthetic_fid,
                    actor_role="farmer",
                    actor_label="Retention test",
                    entity_type="farmer",
                    entity_id=synthetic_fid,
                    action="update",
                    created_at=expired_ts,
                )
            )
            await db.commit()

            with tempfile.TemporaryDirectory() as tmpdir:
                counts = await run_retention_purge(db, backup_dir=Path(tmpdir) / "b", tombstone_dir=Path(tmpdir) / "t")
                assert counts["soft_deleted_farmers_purged"] >= 1
                assert counts["expired_audit_logs_purged"] >= 1

            left_farmer = (await db.execute(text("SELECT id FROM farmers WHERE id = :id"), {"id": synthetic_fid})).first()
            left_aud = (await db.execute(text("SELECT id FROM data_audit_logs WHERE id = :id"), {"id": synthetic_aud})).first()
            assert left_farmer is None
            assert left_aud is None

    asyncio.run(_run())
