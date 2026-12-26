import base64
import hashlib
import hmac
import json
import logging
import os
import secrets
import time
from pathlib import Path
from typing import Optional

from fastapi import Depends, Header, HTTPException, status
from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.orm import selectinload

from app.config import PREDICTIONS_DIR
from app.database import get_db
from app.models.farmer import Farmer, Farm
from app.models.notification import NotificationLog
from app.models.report import DiseaseReport
from app.services.admin_security import build_fallback_reason_i18n

logger = logging.getLogger("agrovision.farmer_auth")

_AUTH_SECRET_PATH = PREDICTIONS_DIR / ".auth_secret"


def get_auth_secret() -> bytes:
    env_secret = os.getenv("AGROVISION_AUTH_SECRET", "").strip()
    if env_secret:
        return env_secret.encode("utf-8")
    if _AUTH_SECRET_PATH.exists():
        raw = _AUTH_SECRET_PATH.read_text(encoding="utf-8").strip()
        if raw:
            return raw.encode("utf-8")
    generated = secrets.token_hex(32)
    try:
        _AUTH_SECRET_PATH.write_text(generated, encoding="utf-8")
    except Exception as exc:
        logger.warning(f"Could not persist auth secret file: {exc}")
    return generated.encode("utf-8")


def _b64u_encode(raw: bytes) -> str:
    return base64.urlsafe_b64encode(raw).rstrip(b"=").decode("ascii")


def _b64u_decode(val: str) -> bytes:
    pad = "=" * (-len(val) % 4)
    return base64.urlsafe_b64decode(val + pad)


def issue_auth_token(farmer_id: str, ttl_seconds: int = 86400 * 7) -> str:
    payload = json.dumps(
        {"fid": farmer_id, "exp": int(time.time()) + ttl_seconds},
        separators=(",", ":"),
    ).encode("utf-8")
    payload_b64 = _b64u_encode(payload)
    sig = hmac.new(get_auth_secret(), payload_b64.encode("ascii"), hashlib.sha256).digest()
    return f"{payload_b64}.{_b64u_encode(sig)}"


def verify_raw_token(token: Optional[str]) -> str:
    if not token or "." not in token:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid session token format.")
    payload_b64, sig_b64 = token.strip().split(".", 1)
    expected_sig = _b64u_encode(
        hmac.new(get_auth_secret(), payload_b64.encode("ascii"), hashlib.sha256).digest()
    )
    if not hmac.compare_digest(sig_b64, expected_sig):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid or tampered session token.")
    try:
        data = json.loads(_b64u_decode(payload_b64).decode("utf-8"))
    except Exception:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Corrupted session token.")
    if data.get("scope") == "file":
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid session token scope.")
    if int(data.get("exp", 0)) < int(time.time()):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Session expired. Please sign in again.")
    fid = data.get("fid")
    if not fid:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid session subject.")
    return str(fid)


def verify_auth_token(authorization: Optional[str]) -> str:
    if not authorization or not authorization.lower().startswith("bearer "):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Authentication session token required.")
    token = authorization.split(" ", 1)[1].strip()
    return verify_raw_token(token)


def issue_signed_file_token(farmer_id: str, filename: str, ttl_seconds: int = 86400 * 7) -> str:
    safe_name = Path(filename).name
    payload = json.dumps(
        {
            "scope": "file",
            "fid": farmer_id,
            "fn": safe_name,
            "exp": int(time.time()) + ttl_seconds,
        },
        separators=(",", ":"),
    ).encode("utf-8")
    payload_b64 = _b64u_encode(payload)
    sig = hmac.new(get_auth_secret(), b"file:" + payload_b64.encode("ascii"), hashlib.sha256).digest()
    return f"{payload_b64}.{_b64u_encode(sig)}"


def verify_signed_file_token(token: Optional[str], filename: str) -> str:
    if not token or "." not in token:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Valid file access signature required.")
    payload_b64, sig_b64 = token.strip().split(".", 1)
    expected_sig = _b64u_encode(
        hmac.new(get_auth_secret(), b"file:" + payload_b64.encode("ascii"), hashlib.sha256).digest()
    )
    if not hmac.compare_digest(sig_b64, expected_sig):
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Invalid file access signature.")
    try:
        data = json.loads(_b64u_decode(payload_b64).decode("utf-8"))
    except Exception:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Corrupted file access token.")
    if data.get("scope") != "file":
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Invalid file token scope.")
    if int(data.get("exp", 0)) < int(time.time()):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="File access signature expired.")
    safe_name = Path(filename).name
    if data.get("fn") != safe_name:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="File signature does not match requested file.")
    fid = data.get("fid")
    if not fid:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Invalid file token subject.")
    return str(fid)


def build_signed_upload_url(farmer_id: Optional[str], filename: str) -> str:
    safe_name = Path(filename).name
    if not farmer_id:
        return f"/uploads/{safe_name}"
    st = issue_signed_file_token(farmer_id, safe_name)
    return f"/uploads/{safe_name}?st={st}"


def raise_if_admin_locked(farmer: Optional[Farmer]) -> None:
    if farmer and bool(getattr(farmer, "admin_locked", False)):
        raw_reason = getattr(farmer, "admin_lock_reason", None) or "Administrative security review"
        reason_i18n = None
        raw_i18n = getattr(farmer, "admin_lock_reason_i18n", None)
        if raw_i18n:
            try:
                parsed = json.loads(raw_i18n)
                if isinstance(parsed, dict) and parsed:
                    reason_i18n = parsed
            except Exception:
                reason_i18n = None
        if not reason_i18n:
            reason_i18n = build_fallback_reason_i18n(raw_reason)
        raise HTTPException(
            status_code=423,
            detail={
                "code": "ACCOUNT_LOCKED",
                "message": "Your AGROVISION account has been locked by an administrator.",
                "reason": raw_reason,
                "reason_i18n": reason_i18n,
                "farmer_id": farmer.id,
                "farmer_name": farmer.name,
                "phone": farmer.phone,
            },
        )


async def load_verified_farmer(db: AsyncSession, farmer_id: str) -> Farmer:
    farmer = (
        await db.execute(select(Farmer).where(Farmer.id == farmer_id, Farmer.deleted_at.is_(None)))
    ).scalar_one_or_none()
    if not farmer:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Authenticated farmer account not found.")
    raise_if_admin_locked(farmer)
    return farmer


async def require_current_farmer(
    authorization: Optional[str] = Header(None),
    db: AsyncSession = Depends(get_db),
) -> Farmer:
    farmer_id = verify_auth_token(authorization)
    return await load_verified_farmer(db, farmer_id)


def assert_same_farmer(
    current_farmer: Farmer,
    requested_farmer_id: Optional[str],
    detail: str = "Forbidden: you cannot access or modify another farmer's data.",
) -> None:
    if requested_farmer_id is not None and requested_farmer_id.strip() and requested_farmer_id.strip() != current_farmer.id:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=detail)


async def get_owned_farm(
    db: AsyncSession,
    farm_id: str,
    current_farmer: Farmer,
    *,
    include_deleted: bool = False,
) -> Farm:
    query = select(Farm).where(Farm.id == farm_id)
    if not include_deleted:
        query = query.where(Farm.deleted_at.is_(None))
    res = await db.execute(query)
    farm = res.scalar_one_or_none()
    if not farm:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Farm parcel not found.")
    if farm.farmer_id != current_farmer.id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Forbidden: this farm parcel belongs to another farmer.",
        )
    return farm


async def get_owned_report(
    db: AsyncSession,
    report_id: str,
    current_farmer: Farmer,
    *,
    load_relations: bool = False,
    include_deleted: bool = False,
) -> DiseaseReport:
    query = select(DiseaseReport).where(DiseaseReport.id == report_id)
    if not include_deleted:
        query = query.where(DiseaseReport.deleted_at.is_(None))
    if load_relations:
        query = query.options(
            selectinload(DiseaseReport.images),
            selectinload(DiseaseReport.prediction),
            selectinload(DiseaseReport.risk_assessment),
            selectinload(DiseaseReport.advisory),
        )
    res = await db.execute(query)
    report = res.scalar_one_or_none()
    if not report:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Diagnostic report not found.")
    if report.farmer_id != current_farmer.id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Forbidden: this diagnostic report belongs to another farmer.",
        )
    return report


async def get_owned_notification_log(
    db: AsyncSession,
    log_id: str,
    current_farmer: Farmer,
) -> NotificationLog:
    res = await db.execute(select(NotificationLog).where(NotificationLog.id == log_id))
    row = res.scalar_one_or_none()
    if not row:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Notification log not found.")
    if row.farmer_id != current_farmer.id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Forbidden: this notification belongs to another farmer.",
        )
    return row
