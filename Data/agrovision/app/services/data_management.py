import asyncio
import base64
import hashlib
import json
import logging
import math
import os
import secrets
import shutil
import sqlite3
import tempfile
import zlib
from datetime import date, datetime, timedelta, timezone
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from fastapi import HTTPException, status
from sqlalchemy import and_, delete, or_, select, text
from sqlalchemy.ext.asyncio import AsyncSession

from app import config as app_config
from app.models.farmer import (
    AdminMfaChallenge,
    DataAuditLog,
    Farm,
    Farmer,
    FarmerUnblockRequest,
    PhoneOtpChallenge,
)
from app.models.notification import NotificationChannelConfig, NotificationLog
from app.models.report import DiseaseReport, ImageScan, SMSNotification

logger = logging.getLogger("agrovision.data_management")

# ==============================================================================
# 1. TIME & DATE UTILITIES (UTC STORAGE, ISO 8601 APIS, DATE-ONLY SAFETY)
# ==============================================================================

def utc_now() -> datetime:
    """Return current timezone-aware UTC datetime."""
    return datetime.now(timezone.utc)


def ensure_utc(dt: Optional[datetime]) -> Optional[datetime]:
    """Coerce naive datetimes (e.g. from SQLite) to UTC or convert aware datetimes to UTC."""
    if dt is None:
        return None
    if dt.tzinfo is None:
        return dt.replace(tzinfo=timezone.utc)
    return dt.astimezone(timezone.utc)


def to_utc_iso(dt: Optional[datetime]) -> Optional[str]:
    """Format a datetime strictly as ISO 8601 UTC string ending with Z."""
    u = ensure_utc(dt)
    if u is None:
        return None
    return u.isoformat().replace("+00:00", "Z")


def parse_utc_iso(raw: Optional[str]) -> Optional[datetime]:
    """Parse an ISO 8601 timestamp string into a timezone-aware UTC datetime."""
    if not raw or not str(raw).strip():
        return None
    s = str(raw).strip()
    if s.endswith("Z"):
        s = s[:-1] + "+00:00"
    dt = datetime.fromisoformat(s)
    return ensure_utc(dt)


def parse_date_only(value: Optional[str]) -> Optional[str]:
    """
    Validate a calendar date-only string strictly as YYYY-MM-DD with no time-zone shift.
    Rejects full timestamps or out-of-range calendar dates.
    """
    if value is None:
        return None
    clean = str(value).strip()
    if not clean:
        return None
    if len(clean) != 10 or clean[4] != "-" or clean[7] != "-":
        raise ValueError("Date must be in YYYY-MM-DD calendar format without time or timezone.")
    parsed = date.fromisoformat(clean)
    return parsed.isoformat()


# ==============================================================================
# 2. PREFERENCES & NOTIFICATION CHANNEL MATRIX
# ==============================================================================

ALLOWED_THEMES = {"light", "dark", "system"}
ALLOWED_LANGUAGES = {"en", "hi", "bn", "pa", "mr", "ta", "te"}
ALLOWED_LAYOUTS = {"comfortable", "compact"}
NOTIFICATION_TYPES = ("diagnosis", "weather_spray", "system_updates", "security_alerts")
NOTIFICATION_CHANNELS = ("in_app", "push", "email")

DEFAULT_PREFERENCES: Dict[str, Any] = {
    "theme": "system",
    "language": "en",
    "layout": "comfortable",
    "filters": {},
    "tutorial_completed": False,
}

DEFAULT_NOTIFICATION_MATRIX: Dict[str, Dict[str, bool]] = {
    "diagnosis": {"in_app": True, "push": True, "email": False},
    "weather_spray": {"in_app": True, "push": True, "email": False},
    "system_updates": {"in_app": True, "push": False, "email": False},
    "security_alerts": {"in_app": True, "push": True, "email": True},
}


def normalize_preferences(raw: Any) -> Dict[str, Any]:
    """Normalize farmer UX preferences safely from JSON string or dict."""
    if isinstance(raw, str):
        try:
            raw = json.loads(raw)
        except Exception:
            raw = {}
    if not isinstance(raw, dict):
        raw = {}

    theme = str(raw.get("theme", DEFAULT_PREFERENCES["theme"])).lower().strip()
    if theme not in ALLOWED_THEMES:
        theme = "system"

    language = str(raw.get("language", DEFAULT_PREFERENCES["language"])).lower().strip()
    if language not in ALLOWED_LANGUAGES:
        language = "en"

    layout = str(raw.get("layout", DEFAULT_PREFERENCES["layout"])).lower().strip()
    if layout not in ALLOWED_LAYOUTS:
        layout = "comfortable"

    raw_filters = raw.get("filters")
    filters = dict(raw_filters) if isinstance(raw_filters, dict) else {}
    # Limit filter dict size defensively
    safe_filters = {
        str(k)[:48]: v
        for k, v in list(filters.items())[:20]
        if isinstance(v, (str, int, float, bool)) or v is None
    }

    tutorial_completed = bool(raw.get("tutorial_completed", False))
    return {
        "theme": theme,
        "language": language,
        "layout": layout,
        "filters": safe_filters,
        "tutorial_completed": tutorial_completed,
    }


def normalize_notification_matrix(raw: Any) -> Dict[str, Dict[str, bool]]:
    """
    Normalize type x channel notification preferences.
    security_alerts ALWAYS remain forced True across all channels.
    """
    if isinstance(raw, str):
        try:
            raw = json.loads(raw)
        except Exception:
            raw = {}
    if not isinstance(raw, dict):
        raw = {}

    normalized: Dict[str, Dict[str, bool]] = {}
    for ntype in NOTIFICATION_TYPES:
        defaults = DEFAULT_NOTIFICATION_MATRIX[ntype]
        incoming = raw.get(ntype) if isinstance(raw.get(ntype), dict) else {}
        if ntype == "security_alerts":
            normalized[ntype] = {ch: True for ch in NOTIFICATION_CHANNELS}
        else:
            normalized[ntype] = {
                ch: bool(incoming.get(ch, defaults[ch]))
                for ch in NOTIFICATION_CHANNELS
            }
    return normalized


# ==============================================================================
# 3. SECRET-FREE APPEND-ONLY AUDIT LOGGING
# ==============================================================================

_SENSITIVE_KEY_MARKERS = (
    "password",
    "pin",
    "otp",
    "token",
    "secret",
    "passphrase",
    "hash",
    "salt",
    "credential",
    "authorization",
    "api_key",
    "apikey",
    "private_key",
)


def _is_sensitive_key(key: str) -> bool:
    low = key.lower().strip()
    return any(marker in low for marker in _SENSITIVE_KEY_MARKERS)


def scrub_secrets(value: Any, _depth: int = 0) -> Any:
    """Recursively redact passwords, PINs, OTPs, secrets, and tokens from audit payloads."""
    if _depth > 8:
        return "[TRUNCATED]"
    if isinstance(value, dict):
        out: Dict[str, Any] = {}
        for k, v in value.items():
            ks = str(k)
            if _is_sensitive_key(ks):
                out[ks] = "[REDACTED]"
            else:
                out[ks] = scrub_secrets(v, _depth + 1)
        return out
    if isinstance(value, (list, tuple)):
        return [scrub_secrets(item, _depth + 1) for item in value[:50]]
    if isinstance(value, datetime):
        return to_utc_iso(value)
    if isinstance(value, date):
        return value.isoformat()
    if isinstance(value, str) and len(value) > 512:
        return value[:512] + "...[TRUNCATED]"
    return value


def extract_field_diff(
    old_data: Optional[Dict[str, Any]],
    new_data: Optional[Dict[str, Any]],
) -> Tuple[Optional[Dict[str, Any]], Optional[Dict[str, Any]]]:
    """Compute minimal scrubbed before/after dicts containing changed fields."""
    if old_data is None and new_data is None:
        return None, None
    old_clean = scrub_secrets(old_data) if isinstance(old_data, dict) else old_data
    new_clean = scrub_secrets(new_data) if isinstance(new_data, dict) else new_data
    if not isinstance(old_clean, dict) or not isinstance(new_clean, dict):
        return old_clean, new_clean
    changed_old: Dict[str, Any] = {}
    changed_new: Dict[str, Any] = {}
    for k in sorted(set(old_clean.keys()) | set(new_clean.keys())):
        if old_clean.get(k) != new_clean.get(k):
            changed_old[k] = old_clean.get(k)
            changed_new[k] = new_clean.get(k)
    return (changed_old or None), (changed_new or None)


async def record_data_audit(
    db: AsyncSession,
    *,
    actor_id: Optional[str],
    actor_role: str,
    action: str,
    entity_type: str,
    entity_id: Optional[str] = None,
    old_values: Optional[Dict[str, Any]] = None,
    new_values: Optional[Dict[str, Any]] = None,
    target_farmer_id: Optional[str] = None,
    summary: Optional[str] = None,
    ip_address: Optional[str] = None,
) -> DataAuditLog:
    """Append an immutable secret-free audit log row."""
    if old_values is not None and new_values is not None:
        old_payload, new_payload = extract_field_diff(old_values, new_values)
    else:
        old_payload = scrub_secrets(old_values) if old_values is not None else None
        new_payload = scrub_secrets(new_values) if new_values is not None else None

    label_text = (summary or "").strip()
    if not label_text:
        label_text = f"{(actor_role or 'farmer').strip()}:{actor_id or 'system'}"
    if target_farmer_id and f"farmer={target_farmer_id[:8]}" not in label_text:
        label_text = f"{label_text} [farmer={target_farmer_id[:8]}]"

    entry = DataAuditLog(
        actor_id=(actor_id or "system")[:128],
        actor_role=(actor_role or "farmer").strip().lower()[:32],
        actor_label=label_text[:128],
        action=action.strip().lower()[:32],
        entity_type=entity_type.strip().lower()[:64],
        entity_id=(entity_id or actor_id or "system")[:128],
        old_values_json=json.dumps(old_payload, ensure_ascii=False) if old_payload is not None else None,
        new_values_json=json.dumps(new_payload, ensure_ascii=False) if new_payload is not None else None,
        ip_address=ip_address[:64] if ip_address else None,
        created_at=utc_now().replace(tzinfo=None),
    )
    db.add(entry)
    return entry


# ==============================================================================
# 4. CURSOR PAGINATION & ALLOWLISTED SEARCH / SORT
# ==============================================================================

def clamp_page_limit(limit: Optional[int]) -> int:
    default_size = int(getattr(app_config, "DEFAULT_PAGE_SIZE", 25) or 25)
    max_size = int(getattr(app_config, "MAX_PAGE_SIZE", 100) or 100)
    if limit is None:
        return min(default_size, max_size)
    return max(1, min(int(limit), max_size))


def encode_cursor(sort_value: Any, row_id: str) -> str:
    if isinstance(sort_value, datetime):
        sv = to_utc_iso(sort_value)
    else:
        sv = str(sort_value) if sort_value is not None else ""
    payload = json.dumps({"v": sv, "id": str(row_id)}, separators=(",", ":")).encode("utf-8")
    return base64.urlsafe_b64encode(payload).rstrip(b"=").decode("ascii")


def decode_cursor(cursor: Optional[str]) -> Optional[Tuple[str, str]]:
    if not cursor or not cursor.strip():
        return None
    try:
        raw = cursor.strip()
        pad = "=" * (-len(raw) % 4)
        data = json.loads(base64.urlsafe_b64decode(raw + pad).decode("utf-8"))
        return str(data.get("v", "")), str(data.get("id", ""))
    except Exception:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Invalid pagination cursor.",
        )


def parse_cursor_datetime(val: str) -> datetime:
    dt = parse_utc_iso(val)
    if dt is None:
        return datetime.min
    return dt.replace(tzinfo=None)


# ==============================================================================
# 5. DUPLICATE DETECTION (EXACT CONSTRAINTS + LIKELY WARNINGS)
# ==============================================================================

def compute_sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def _haversine_meters(lat1: float, lon1: float, lat2: float, lon2: float) -> float:
    r = 6_371_000.0
    p1 = math.radians(lat1)
    p2 = math.radians(lat2)
    dp = math.radians(lat2 - lat1)
    dl = math.radians(lon2 - lon1)
    a = math.sin(dp / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2) ** 2
    return 2 * r * math.atan2(math.sqrt(a), math.sqrt(1 - a))


async def check_farmer_duplicates(
    db: AsyncSession,
    *,
    phone: Optional[str] = None,
    email: Optional[str] = None,
    firebase_uid: Optional[str] = None,
    name: Optional[str] = None,
    district: Optional[str] = None,
    state: Optional[str] = None,
    exclude_farmer_id: Optional[str] = None,
) -> List[str]:
    """
    Enforce exact uniqueness on active farmers (phone, lowercase email, firebase_uid).
    Return non-blocking likely-duplicate warnings if same name + district + state exists.
    """
    warnings: List[str] = []

    if phone:
        q = select(Farmer).where(Farmer.deleted_at.is_(None), Farmer.phone == phone)
        if exclude_farmer_id:
            q = q.where(Farmer.id != exclude_farmer_id)
        if (await db.execute(q.limit(1))).scalar_one_or_none():
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="An active farmer account with this phone number already exists.",
            )

    if email:
        norm_email = email.strip().lower()
        q = select(Farmer).where(Farmer.deleted_at.is_(None), Farmer.email.is_not(None))
        if exclude_farmer_id:
            q = q.where(Farmer.id != exclude_farmer_id)
        rows = (await db.execute(q)).scalars().all()
        if any((r.email or "").strip().lower() == norm_email for r in rows):
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="An active farmer account with this email address already exists.",
            )

    if firebase_uid:
        q = select(Farmer).where(Farmer.deleted_at.is_(None), Farmer.firebase_uid == firebase_uid)
        if exclude_farmer_id:
            q = q.where(Farmer.id != exclude_farmer_id)
        if (await db.execute(q.limit(1))).scalar_one_or_none():
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="This Google account is already linked to another active AGROVISION farmer.",
            )

    if name and district and state:
        q = (
            select(Farmer.name, Farm.district, Farm.state)
            .join(Farm, Farm.farmer_id == Farmer.id)
            .where(Farmer.deleted_at.is_(None), Farm.deleted_at.is_(None))
        )
        if exclude_farmer_id:
            q = q.where(Farmer.id != exclude_farmer_id)
        candidates = (await db.execute(q)).all()
        target_tuple = (name.strip().lower(), district.strip().lower(), state.strip().lower())
        for cname, cdistrict, cstate in candidates:
            cand_tuple = (
                (cname or "").strip().lower(),
                (cdistrict or "").strip().lower(),
                (cstate or "").strip().lower(),
            )
            if cand_tuple == target_tuple:
                warnings.append(
                    f"Likely duplicate profile: another active account named '{cname}' exists in {cdistrict}, {cstate}."
                )
                break

    return warnings


async def check_farm_duplicates(
    db: AsyncSession,
    *,
    farmer_id: str,
    farm_name: str,
    crop: Optional[str] = None,
    latitude: Optional[float] = None,
    longitude: Optional[float] = None,
    exclude_farm_id: Optional[str] = None,
) -> List[str]:
    """
    Enforce exact uniqueness per farmer on normalized farm_name (deleted_at IS NULL).
    Emit likely-duplicate warnings for same crop within ~111 meters (0.001 deg) — never auto-merge.
    """
    warnings: List[str] = []
    q = select(Farm).where(Farm.farmer_id == farmer_id, Farm.deleted_at.is_(None))
    if exclude_farm_id:
        q = q.where(Farm.id != exclude_farm_id)
    existing = (await db.execute(q)).scalars().all()

    target_name = farm_name.strip().lower()
    target_crop = (crop or "").strip().lower()

    for f in existing:
        if (f.farm_name or "").strip().lower() == target_name:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail=f"You already have an active parcel named '{f.farm_name}'. Choose a unique parcel name.",
            )
        if (
            target_crop
            and (f.current_crop or "").strip().lower() == target_crop
            and latitude is not None
            and longitude is not None
            and f.latitude is not None
            and f.longitude is not None
        ):
            dist_m = _haversine_meters(latitude, longitude, f.latitude, f.longitude)
            if dist_m <= 120.0:
                warnings.append(
                    f"Likely duplicate parcel: '{f.farm_name}' grows {f.current_crop} only {dist_m:.0f}m away. Both parcels were kept separate (no auto-merge)."
                )
                break

    return warnings


async def check_report_scan_duplicates(
    db: AsyncSession,
    *,
    farmer_id: str,
    farm_id: Optional[str] = None,
    crop: Optional[str] = None,
    file_sha256: Optional[str] = None,
) -> List[str]:
    """
    Detect likely duplicate diagnostic scans within the last 24 hours (same image SHA-256 or same farm+crop).
    Returns warnings; never merges reports.
    """
    warnings: List[str] = []
    cutoff = (utc_now() - timedelta(hours=24)).replace(tzinfo=None)

    if file_sha256:
        dup_img = (
            await db.execute(
                select(ImageScan, DiseaseReport)
                .join(DiseaseReport, ImageScan.report_id == DiseaseReport.id)
                .where(
                    DiseaseReport.farmer_id == farmer_id,
                    DiseaseReport.deleted_at.is_(None),
                    DiseaseReport.created_at >= cutoff,
                    ImageScan.file_sha256 == file_sha256,
                )
                .limit(1)
            )
        ).first()
        if dup_img:
            _, prev_rep = dup_img
            warnings.append(
                f"Likely duplicate specimen image: an identical photo was already analyzed within 24h in report {prev_rep.id[:8]}."
            )
            return warnings

    if farm_id and crop:
        same_parcel = (
            await db.execute(
                select(DiseaseReport)
                .where(
                    DiseaseReport.farmer_id == farmer_id,
                    DiseaseReport.farm_id == farm_id,
                    DiseaseReport.crop_type == crop,
                    DiseaseReport.deleted_at.is_(None),
                    DiseaseReport.created_at >= cutoff,
                )
                .limit(1)
            )
        ).scalar_one_or_none()
        if same_parcel:
            warnings.append(
                f"Likely repeat scan: another {crop} scan for this parcel was logged within the past 24 hours (report {same_parcel.id[:8]})."
            )

    return warnings


# ==============================================================================
# 6. DELETION TOMBSTONES & ACCOUNT ERASURE ENFORCEMENT POST-RESTORE
# ==============================================================================

def _tombstone_file(tombstone_dir: Optional[Path] = None) -> Path:
    base = tombstone_dir or getattr(app_config, "TOMBSTONE_DIR")
    base.mkdir(parents=True, exist_ok=True)
    return base / "deleted_accounts.json"


def _hash_identifier(prefix: str, value: Optional[str]) -> Optional[str]:
    if not value or not str(value).strip():
        return None
    norm = str(value).strip().lower() if prefix == "email" else str(value).strip()
    return hashlib.sha256(f"agrovision:tombstone:{prefix}:{norm}".encode("utf-8")).hexdigest()


def _load_tombstones(tombstone_dir: Optional[Path] = None) -> List[Dict[str, Any]]:
    path = _tombstone_file(tombstone_dir)
    if not path.exists():
        return []
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
        return data if isinstance(data, list) else []
    except Exception:
        return []


def record_deletion_tombstone(
    *,
    farmer_id: str,
    phone: Optional[str] = None,
    email: Optional[str] = None,
    firebase_uid: Optional[str] = None,
    deleted_by: str = "self",
    tombstone_dir: Optional[Path] = None,
) -> Dict[str, Any]:
    """
    Record an irreversible hashed deletion tombstone outside the main SQLite database so
    backup restores automatically re-purge deleted accounts.
    """
    entries = _load_tombstones(tombstone_dir)
    record = {
        "farmer_id_hash": _hash_identifier("fid", farmer_id),
        "farmer_id": farmer_id,  # UUID v4 only (non-PII surrogate key for direct WHERE id = ...)
        "phone_hash": _hash_identifier("phone", phone),
        "email_hash": _hash_identifier("email", email),
        "firebase_uid_hash": _hash_identifier("fuid", firebase_uid),
        "deleted_by": deleted_by,
        "deleted_at": to_utc_iso(utc_now()),
    }
    # Avoid duplicating identical farmer_id tombstone
    entries = [e for e in entries if e.get("farmer_id") != farmer_id]
    entries.append(record)
    path = _tombstone_file(tombstone_dir)
    tmp = path.with_suffix(".tmp")
    tmp.write_text(json.dumps(entries, indent=2), encoding="utf-8")
    os.replace(tmp, path)
    return record


def _farmer_matches_tombstone(
    *,
    farmer_id: str,
    phone: Optional[str],
    email: Optional[str],
    firebase_uid: Optional[str],
    tombstones: List[Dict[str, Any]],
) -> bool:
    fid_h = _hash_identifier("fid", farmer_id)
    ph_h = _hash_identifier("phone", phone)
    em_h = _hash_identifier("email", email)
    fu_h = _hash_identifier("fuid", firebase_uid)
    for t in tombstones:
        if t.get("farmer_id") == farmer_id or (fid_h and t.get("farmer_id_hash") == fid_h):
            return True
        if ph_h and t.get("phone_hash") == ph_h:
            return True
        if em_h and t.get("email_hash") == em_h:
            return True
        if fu_h and t.get("firebase_uid_hash") == fu_h:
            return True
    return False


def apply_deletion_tombstones_sync(
    db_path: Path,
    tombstone_dir: Optional[Path] = None,
) -> int:
    """
    Synchronously enforce deletion tombstones directly on a SQLite DB file (e.g., immediately
    after restoring a historical backup).
    """
    tombstones = _load_tombstones(tombstone_dir)
    if not tombstones or not db_path.exists():
        return 0

    removed = 0
    conn = sqlite3.connect(str(db_path), timeout=30.0)
    try:
        conn.execute("PRAGMA foreign_keys=ON;")
        rows = conn.execute(
            "SELECT id, phone, email, firebase_uid FROM farmers"
        ).fetchall()
        matched_ids: List[str] = []
        for fid, phone, email, fuid in rows:
            if _farmer_matches_tombstone(
                farmer_id=fid,
                phone=phone,
                email=email,
                firebase_uid=fuid,
                tombstones=tombstones,
            ):
                matched_ids.append(fid)

        for fid in matched_ids:
            rep_ids = [r[0] for r in conn.execute("SELECT id FROM disease_reports WHERE farmer_id = ?", (fid,)).fetchall()]
            for rid in rep_ids:
                conn.execute("DELETE FROM image_scans WHERE report_id = ?", (rid,))
                conn.execute("DELETE FROM predictions WHERE report_id = ?", (rid,))
                conn.execute("DELETE FROM risk_assessments WHERE report_id = ?", (rid,))
                conn.execute("DELETE FROM advisories WHERE report_id = ?", (rid,))
                conn.execute("DELETE FROM farmer_feedback WHERE report_id = ?", (rid,))
                conn.execute("DELETE FROM sms_notifications WHERE report_id = ?", (rid,))
            conn.execute("DELETE FROM sms_notifications WHERE farmer_id = ?", (fid,))
            conn.execute("DELETE FROM disease_reports WHERE farmer_id = ?", (fid,))
            conn.execute("DELETE FROM farmer_unblock_requests WHERE farmer_id = ?", (fid,))
            conn.execute("DELETE FROM notification_logs WHERE farmer_id = ?", (fid,))
            conn.execute("DELETE FROM notification_configs WHERE farmer_id = ?", (fid,))
            conn.execute("DELETE FROM farms WHERE farmer_id = ?", (fid,))
            conn.execute("DELETE FROM farmers WHERE id = ?", (fid,))
            removed += 1

        if removed:
            conn.commit()
            logger.warning(f"Deletion tombstone enforcement removed {removed} deleted farmer account(s) from {db_path.name}.")
    finally:
        conn.close()
    return removed


async def apply_deletion_tombstones(
    db: AsyncSession,
    tombstone_dir: Optional[Path] = None,
) -> int:
    """Async startup/runtime check guaranteeing tombstoned accounts stay purged."""
    tombstones = _load_tombstones(tombstone_dir)
    if not tombstones:
        return 0
    rows = (await db.execute(select(Farmer))).scalars().all()
    removed = 0
    for f in rows:
        if _farmer_matches_tombstone(
            farmer_id=f.id,
            phone=f.phone,
            email=f.email,
            firebase_uid=f.firebase_uid,
            tombstones=tombstones,
        ):
            rep_rows = (await db.execute(select(DiseaseReport).where(DiseaseReport.farmer_id == f.id))).scalars().all()
            for r in rep_rows:
                await db.delete(r)
            await db.execute(delete(SMSNotification).where(SMSNotification.farmer_id == f.id))
            await db.execute(delete(FarmerUnblockRequest).where(FarmerUnblockRequest.farmer_id == f.id))
            await db.execute(delete(NotificationLog).where(NotificationLog.farmer_id == f.id))
            await db.execute(delete(NotificationChannelConfig).where(NotificationChannelConfig.farmer_id == f.id))
            await db.execute(delete(Farm).where(Farm.farmer_id == f.id))
            await db.delete(f)
            removed += 1
    if removed:
        await db.commit()
    return removed


# ==============================================================================
# 7. AES-256-GCM ENCRYPTED HOT SQLITE BACKUPS & PITR + VERIFIED RESTORE
# ==============================================================================

_BACKUP_MAGIC = b"AGROBK01"


def _get_backup_master_key() -> bytes:
    env_key = os.getenv("AGROVISION_BACKUP_KEY", "").strip()
    if env_key:
        try:
            raw = base64.urlsafe_b64decode(env_key) if len(env_key) > 40 else hashlib.sha256(env_key.encode("utf-8")).digest()
            if len(raw) == 32:
                return raw
        except Exception:
            pass
        return hashlib.sha256(env_key.encode("utf-8")).digest()

    key_file = getattr(app_config, "PREDICTIONS_DIR") / ".backup_master_key"
    key_file.parent.mkdir(parents=True, exist_ok=True)
    if key_file.exists():
        raw_hex = key_file.read_text(encoding="utf-8").strip()
        if raw_hex:
            try:
                raw = bytes.fromhex(raw_hex)
                if len(raw) == 32:
                    return raw
            except Exception:
                pass
    key = AESGCM.generate_key(bit_length=256)
    key_file.write_text(key.hex(), encoding="utf-8")
    return key


def create_encrypted_backup(
    kind: str = "daily",
    reason: str = "scheduled",
    *,
    backup_dir: Optional[Path] = None,
    db_path: Optional[Path] = None,
    retention_days: Optional[int] = None,
) -> Dict[str, Any]:
    """
    Take a consistent online SQLite snapshot via sqlite3.backup(), verify PRAGMA quick_check,
    compress with zlib, encrypt with AES-256-GCM, and store separately from the main database.
    """
    clean_kind = "pitr" if str(kind).lower() == "pitr" else "daily"
    target_dir = (backup_dir or getattr(app_config, "BACKUP_DIR")) / clean_kind
    target_dir.mkdir(parents=True, exist_ok=True)
    source_db = db_path or getattr(app_config, "DB_PATH")
    if not source_db.exists():
        raise FileNotFoundError(f"Source database does not exist: {source_db}")

    now = utc_now()
    stamp = now.strftime("%Y%m%dT%H%M%SZ")
    short_rand = secrets.token_hex(3)
    backup_id = f"{clean_kind}_{stamp}_{short_rand}"

    with tempfile.TemporaryDirectory() as tmpdir:
        snap_path = Path(tmpdir) / "snapshot.db"
        src_conn = sqlite3.connect(str(source_db), timeout=30.0)
        dst_conn = sqlite3.connect(str(snap_path), timeout=30.0)
        try:
            src_conn.backup(dst_conn)
            qc = dst_conn.execute("PRAGMA quick_check;").fetchone()
            if not qc or qc[0] != "ok":
                raise RuntimeError(f"Snapshot quick_check failed: {qc}")
            farmers_cnt = dst_conn.execute("SELECT COUNT(*) FROM farmers").fetchone()[0]
            farms_cnt = dst_conn.execute("SELECT COUNT(*) FROM farms").fetchone()[0]
            reports_cnt = dst_conn.execute("SELECT COUNT(*) FROM disease_reports").fetchone()[0]
        finally:
            dst_conn.close()
            src_conn.close()

        raw_bytes = snap_path.read_bytes()

    plaintext_sha256 = hashlib.sha256(raw_bytes).hexdigest()
    compressed = zlib.compress(raw_bytes, level=6)
    nonce = secrets.token_bytes(12)
    aes = AESGCM(_get_backup_master_key())
    aad = backup_id.encode("utf-8")
    ciphertext = aes.encrypt(nonce, compressed, aad)

    enc_path = target_dir / f"{backup_id}.db.enc"
    enc_path.write_bytes(_BACKUP_MAGIC + nonce + ciphertext)

    meta = {
        "backup_id": backup_id,
        "kind": clean_kind,
        "reason": reason,
        "created_at": to_utc_iso(now),
        "plaintext_sha256": plaintext_sha256,
        "raw_bytes": len(raw_bytes),
        "encrypted_bytes": enc_path.stat().st_size,
        "row_counts": {
            "farmers": int(farmers_cnt),
            "farms": int(farms_cnt),
            "disease_reports": int(reports_cnt),
        },
        "file": str(enc_path.name),
    }
    meta_path = target_dir / f"{backup_id}.meta.json"
    meta_path.write_text(json.dumps(meta, indent=2), encoding="utf-8")

    days = int(retention_days if retention_days is not None else getattr(app_config, "BACKUP_RETENTION_DAYS", 30))
    prune_expired_backups(backup_dir=backup_dir, retention_days=days)
    return meta


def list_backups(backup_dir: Optional[Path] = None) -> List[Dict[str, Any]]:
    root = backup_dir or getattr(app_config, "BACKUP_DIR")
    if not root.exists():
        return []
    out: List[Dict[str, Any]] = []
    for kind in ("daily", "pitr"):
        sub = root / kind
        if not sub.exists():
            continue
        for mp in sub.glob("*.meta.json"):
            try:
                out.append(json.loads(mp.read_text(encoding="utf-8")))
            except Exception:
                continue
    out.sort(key=lambda x: x.get("created_at", ""), reverse=True)
    return out


def prune_expired_backups(
    *,
    backup_dir: Optional[Path] = None,
    retention_days: Optional[int] = None,
) -> int:
    root = backup_dir or getattr(app_config, "BACKUP_DIR")
    days = int(retention_days if retention_days is not None else getattr(app_config, "BACKUP_RETENTION_DAYS", 30))
    cutoff = utc_now() - timedelta(days=days)
    removed = 0
    for item in list_backups(backup_dir=root):
        try:
            created = parse_utc_iso(item.get("created_at"))
            if created and created < cutoff:
                kind_dir = root / item.get("kind", "daily")
                enc_p = kind_dir / str(item.get("file", ""))
                meta_p = kind_dir / f"{item.get('backup_id')}.meta.json"
                if enc_p.exists():
                    enc_p.unlink()
                if meta_p.exists():
                    meta_p.unlink()
                removed += 1
        except Exception:
            continue
    return removed


def restore_encrypted_backup(
    backup_id: str,
    *,
    target_db_path: Optional[Path] = None,
    backup_dir: Optional[Path] = None,
    tombstone_dir: Optional[Path] = None,
) -> Dict[str, Any]:
    """
    Decrypt and verify an AES-256-GCM backup, validate SQLite integrity, write atomically to target_db_path,
    and re-enforce deletion tombstones so deleted farmer accounts never return after recovery.
    """
    root = backup_dir or getattr(app_config, "BACKUP_DIR")
    meta: Optional[Dict[str, Any]] = None
    enc_path: Optional[Path] = None
    for item in list_backups(backup_dir=root):
        if item.get("backup_id") == backup_id:
            meta = item
            enc_path = root / item.get("kind", "daily") / str(item.get("file", ""))
            break

    if not meta or not enc_path or not enc_path.exists():
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail=f"Backup '{backup_id}' not found.")

    blob = enc_path.read_bytes()
    if len(blob) < len(_BACKUP_MAGIC) + 12 + 16 or not blob.startswith(_BACKUP_MAGIC):
        raise ValueError("Corrupted or invalid encrypted backup header.")

    nonce = blob[len(_BACKUP_MAGIC) : len(_BACKUP_MAGIC) + 12]
    ciphertext = blob[len(_BACKUP_MAGIC) + 12 :]
    aes = AESGCM(_get_backup_master_key())
    compressed = aes.decrypt(nonce, ciphertext, backup_id.encode("utf-8"))
    raw_bytes = zlib.decompress(compressed)

    actual_sha = hashlib.sha256(raw_bytes).hexdigest()
    expected_sha = meta.get("plaintext_sha256")
    if expected_sha and actual_sha != expected_sha:
        raise ValueError("Restored backup checksum mismatch.")

    dest = target_db_path or getattr(app_config, "DB_PATH")
    dest.parent.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory() as tmpdir:
        cand = Path(tmpdir) / "restored.db"
        cand.write_bytes(raw_bytes)
        conn = sqlite3.connect(str(cand), timeout=30.0)
        try:
            ic = conn.execute("PRAGMA integrity_check;").fetchone()
            if not ic or ic[0] != "ok":
                raise RuntimeError(f"Backup integrity_check failed: {ic}")
        finally:
            conn.close()

        # Take pre-restore safety snapshot of current DB if restoring to existing file
        if dest.exists() and dest.stat().st_size > 0:
            try:
                create_encrypted_backup(
                    kind="pitr",
                    reason=f"pre_restore_{backup_id}",
                    backup_dir=root,
                    db_path=dest,
                )
            except Exception as exc:
                logger.warning(f"Pre-restore safety snapshot failed cleanly: {exc}")

        shutil.copy2(cand, dest)

    # Remove stale WAL/SHM sidecar files if restoring a full file snapshot
    for suffix in ("-wal", "-shm"):
        sidecar = Path(str(dest) + suffix)
        if sidecar.exists():
            try:
                sidecar.unlink()
            except Exception:
                pass

    tombstones_removed = apply_deletion_tombstones_sync(dest, tombstone_dir=tombstone_dir)
    return {
        "restored_backup_id": backup_id,
        "target_db": str(dest),
        "plaintext_sha256": actual_sha,
        "integrity_check": "ok",
        "tombstones_reapplied": tombstones_removed,
        "restored_at": to_utc_iso(utc_now()),
    }


# ==============================================================================
# 8. AUTOMATED RETENTION PURGE ENGINE
# ==============================================================================

def get_retention_policy() -> Dict[str, Any]:
    return {
        "backups_days": int(getattr(app_config, "BACKUP_RETENTION_DAYS", 30)),
        "soft_delete_recovery_days": int(getattr(app_config, "SOFT_DELETE_RECOVERY_DAYS", 30)),
        "reports_days": int(getattr(app_config, "REPORT_RETENTION_DAYS", 365)),
        "notification_logs_days": int(getattr(app_config, "NOTIFICATION_LOG_RETENTION_DAYS", 90)),
        "resolved_appeals_days": int(getattr(app_config, "APPEAL_RETENTION_DAYS", 90)),
        "expired_otp_challenges_days": int(getattr(app_config, "OTP_CHALLENGE_RETENTION_DAYS", 7)),
        "audit_logs_days": int(getattr(app_config, "AUDIT_LOG_RETENTION_DAYS", 365)),
        "explicit_account_deletion": "immediate_with_tombstone_reapplication",
    }


async def run_retention_purge(
    db: AsyncSession,
    *,
    backup_dir: Optional[Path] = None,
    tombstone_dir: Optional[Path] = None,
) -> Dict[str, int]:
    """
    Enforce approved data retention schedule:
      - Re-apply deletion tombstones
      - Permanently delete soft-deleted farmers/farms/reports past recovery window
      - Purge active historical reports/notifications/resolved appeals/OTP challenges past retention
      - Purge audit logs past retention inside controlled _agro_purge_window table
      - Prune expired encrypted backups
    """
    now = utc_now().replace(tzinfo=None)
    policy = get_retention_policy()
    counts: Dict[str, int] = {
        "tombstones_purged": 0,
        "soft_deleted_reports_purged": 0,
        "soft_deleted_farms_purged": 0,
        "soft_deleted_farmers_purged": 0,
        "expired_reports_purged": 0,
        "expired_notifications_purged": 0,
        "expired_sms_logs_purged": 0,
        "expired_appeals_purged": 0,
        "expired_otp_challenges_purged": 0,
        "expired_audit_logs_purged": 0,
        "expired_backups_purged": 0,
    }

    counts["tombstones_purged"] = await apply_deletion_tombstones(db, tombstone_dir=tombstone_dir)

    soft_cutoff = now - timedelta(days=policy["soft_delete_recovery_days"])

    # Hard-delete expired soft-deleted reports
    exp_soft_reps = (
        await db.execute(
            select(DiseaseReport).where(
                DiseaseReport.deleted_at.is_not(None),
                DiseaseReport.deleted_at < soft_cutoff,
            )
        )
    ).scalars().all()
    for rep in exp_soft_reps:
        await db.delete(rep)
        counts["soft_deleted_reports_purged"] += 1

    # Hard-delete expired soft-deleted farms (detach report FK first to preserve active reports if needed)
    exp_soft_farms = (
        await db.execute(
            select(Farm).where(
                Farm.deleted_at.is_not(None),
                Farm.deleted_at < soft_cutoff,
            )
        )
    ).scalars().all()
    for fm in exp_soft_farms:
        reps = (await db.execute(select(DiseaseReport).where(DiseaseReport.farm_id == fm.id))).scalars().all()
        for r in reps:
            r.farm_id = None
        await db.delete(fm)
        counts["soft_deleted_farms_purged"] += 1

    # Hard-delete expired soft-deleted farmers
    exp_soft_farmers = (
        await db.execute(
            select(Farmer).where(
                Farmer.deleted_at.is_not(None),
                Farmer.deleted_at < soft_cutoff,
            )
        )
    ).scalars().all()
    for f in exp_soft_farmers:
        record_deletion_tombstone(
            farmer_id=f.id,
            phone=f.phone,
            email=f.email,
            firebase_uid=f.firebase_uid,
            deleted_by="retention_soft_delete_expiry",
            tombstone_dir=tombstone_dir,
        )
        await db.execute(delete(FarmerUnblockRequest).where(FarmerUnblockRequest.farmer_id == f.id))
        await db.execute(delete(NotificationLog).where(NotificationLog.farmer_id == f.id))
        await db.execute(delete(NotificationChannelConfig).where(NotificationChannelConfig.farmer_id == f.id))
        await db.execute(delete(Farm).where(Farm.farmer_id == f.id))
        await db.delete(f)
        counts["soft_deleted_farmers_purged"] += 1

    # Active historical reports past retention
    rep_cutoff = now - timedelta(days=policy["reports_days"])
    old_reps = (
        await db.execute(select(DiseaseReport).where(DiseaseReport.created_at < rep_cutoff))
    ).scalars().all()
    for r in old_reps:
        await db.delete(r)
        counts["expired_reports_purged"] += 1

    # Notifications & SMS logs
    notif_cutoff = now - timedelta(days=policy["notification_logs_days"])
    r_nl = await db.execute(delete(NotificationLog).where(NotificationLog.created_at < notif_cutoff))
    counts["expired_notifications_purged"] = int(r_nl.rowcount or 0)
    r_sms = await db.execute(delete(SMSNotification).where(SMSNotification.sent_at < notif_cutoff))
    counts["expired_sms_logs_purged"] = int(r_sms.rowcount or 0)

    # Resolved/rejected unblock appeals
    appeal_cutoff = now - timedelta(days=policy["resolved_appeals_days"])
    r_app = await db.execute(
        delete(FarmerUnblockRequest).where(
            FarmerUnblockRequest.status.in_(["approved", "rejected"]),
            FarmerUnblockRequest.created_at < appeal_cutoff,
        )
    )
    counts["expired_appeals_purged"] = int(r_app.rowcount or 0)

    # Expired OTP & MFA challenges
    otp_cutoff = now - timedelta(days=policy["expired_otp_challenges_days"])
    r_otp = await db.execute(delete(AdminMfaChallenge).where(AdminMfaChallenge.expires_at < otp_cutoff))
    r_potp = await db.execute(delete(PhoneOtpChallenge).where(PhoneOtpChallenge.expires_at < otp_cutoff))
    counts["expired_otp_challenges_purged"] = int((r_otp.rowcount or 0) + (r_potp.rowcount or 0))

    # Append-only audit logs past retention using explicit _agro_purge_window control table
    audit_cutoff = now - timedelta(days=policy["audit_logs_days"])
    await db.execute(text("CREATE TABLE IF NOT EXISTS _agro_purge_window (active INTEGER PRIMARY KEY);"))
    try:
        r_aud = await db.execute(
            delete(DataAuditLog).where(DataAuditLog.created_at < audit_cutoff)
        )
        counts["expired_audit_logs_purged"] = int(r_aud.rowcount or 0)
    finally:
        await db.execute(text("DROP TABLE IF EXISTS _agro_purge_window;"))

    if sum(counts.values()) > 0:
        await record_data_audit(
            db,
            actor_id="system",
            actor_role="system",
            action="retention_purge",
            entity_type="database",
            new_values=counts,
            summary="Automated retention policy purge completed.",
        )

    await db.commit()
    counts["expired_backups_purged"] = prune_expired_backups(
        backup_dir=backup_dir,
        retention_days=policy["backups_days"],
    )
    return counts


# ==============================================================================
# 9. REAL-TIME USER-SCOPED SSE SYNC HELPER
# ==============================================================================

async def publish_farmer_sync(
    farmer_id: Optional[str],
    *,
    entity: str,
    action: str,
    entity_id: Optional[str] = None,
    version: Optional[int] = None,
    extra: Optional[Dict[str, Any]] = None,
) -> None:
    if not farmer_id:
        return
    try:
        from app.services.messaging_service import broadcaster

        payload: Dict[str, Any] = {
            "type": "farmer_sync",
            "farmer_id": farmer_id,
            "entity": entity,
            "action": action,
            "entity_id": entity_id,
            "version": version,
            "ts": to_utc_iso(utc_now()),
        }
        if extra:
            payload.update(extra)
        await broadcaster.publish(payload)
    except Exception as exc:
        logger.debug(f"publish_farmer_sync skipped: {exc}")


# ==============================================================================
# 10. BACKGROUND BACKUP / PITR / RETENTION SCHEDULER
# ==============================================================================

async def data_protection_scheduler_loop() -> None:
    """
    Runs PITR encrypted snapshots every PITR_INTERVAL_MINUTES, daily encrypted backups
    once per 24h, and automated retention purging once per 24h.
    """
    from app.database import AsyncSessionLocal

    await asyncio.sleep(20)
    last_daily_date: Optional[str] = None
    pitr_interval = max(15, int(getattr(app_config, "PITR_INTERVAL_MINUTES", 60))) * 60

    while True:
        try:
            today_str = utc_now().strftime("%Y-%m-%d")
            # Enforce retention + tombstones once daily in UTC
            if last_daily_date != today_str:
                try:
                    await asyncio.to_thread(
                        create_encrypted_backup,
                        "daily",
                        "scheduled_daily",
                    )
                except Exception as exc:
                    logger.warning(f"Daily encrypted backup skipped: {exc}")
                async with AsyncSessionLocal() as db:
                    try:
                        await run_retention_purge(db)
                    except Exception as exc:
                        logger.warning(f"Daily retention purge error: {exc}")
                last_daily_date = today_str
            else:
                try:
                    await asyncio.to_thread(
                        create_encrypted_backup,
                        "pitr",
                        "scheduled_pitr",
                    )
                except Exception as exc:
                    logger.warning(f"PITR snapshot error: {exc}")
        except asyncio.CancelledError:
            raise
        except Exception as exc:
            logger.error(f"Data protection loop error: {exc}")

        await asyncio.sleep(pitr_interval)
