import hashlib
import hmac
import json
import logging
import os
import secrets
import time
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import List, Optional

from fastapi import APIRouter, Depends, HTTPException, Query, Request, status
from fastapi.responses import FileResponse
from pydantic import BaseModel, Field
from sqlalchemy import func, select
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.orm import selectinload

from app.config import DEFAULT_RECIPIENT_PHONE, PREDICTIONS_DIR
from app.database import get_db
from app.models.farmer import AdminAuditLog, AdminMfaChallenge, DataAuditLog, Farmer, FarmerUnblockRequest, Farm
from app.models.notification import NotificationLog
from app.models.report import DiseaseReport
from app.routers.auth import APPEALS_DIR, permanently_delete_farmer
from app.services.data_management import (
    clamp_page_limit,
    create_encrypted_backup,
    decode_cursor,
    encode_cursor,
    get_retention_policy,
    list_backups,
    parse_cursor_datetime,
    restore_encrypted_backup,
    run_retention_purge,
    to_utc_iso,
)
from app.services.admin_security import (
    _ADMIN_SESSION_TTL_SECONDS,
    _STAGE_TOKEN_TTL_SECONDS,
    build_fallback_reason_i18n,
    issue_admin_token,
    log_admin_event,
    record_failed_attempt_and_maybe_alert,
    require_admin_session,
    require_vault_gate,
    save_vault_config,
    translate_lock_reason_multilingual,
    verify_admin_google_token,
    verify_admin_token,
    verify_vault_secret,
)
from app.services.db_catalog import (
    ALLOWED_DOMAINS,
    ALLOWED_SENSITIVITY_TIERS,
    build_database_catalog,
    update_database_classification,
)
from app.services.messaging_service import messaging_service
from app.services.vision_service import vision_ai_service

logger = logging.getLogger("agrovision.admin")

# Stealth prefix + include_in_schema=False so normal users never see admin routes in /docs or /openapi.json
router = APIRouter(prefix="/api/_vault_9k4m", include_in_schema=False)


def _hash_admin_otp(challenge_id: str, otp: str) -> str:
    return hashlib.sha256(f"admin_mfa:{challenge_id}:{(otp or '').strip()}".encode("utf-8")).hexdigest()


def _as_utc(dt: Optional[datetime]) -> Optional[datetime]:
    if dt is None:
        return None
    return dt.replace(tzinfo=timezone.utc) if dt.tzinfo is None else dt.astimezone(timezone.utc)


def _consume_stage_jti(cfg: dict, jti: str) -> bool:
    used = list(cfg.get("used_stage_jtis") or [])
    if jti in used:
        return False
    used.append(jti)
    cfg["used_stage_jtis"] = used[-100:]
    return True


def _register_admin_session(cfg: dict, jti: str, exp: int) -> None:
    now_ts = int(time.time())
    existing = [s for s in (cfg.get("active_session_jtis") or []) if int(s.get("exp", 0)) > now_ts]
    existing.append({"jti": jti, "exp": exp})
    cfg["active_session_jtis"] = existing[-10:]
    cfg["failed_attempts"] = 0
    cfg["locked_until_ts"] = 0
    save_vault_config(cfg)


class Stage1Request(BaseModel):
    admin_id: str = Field(..., min_length=2, max_length=80)
    passphrase: str = Field(..., min_length=4, max_length=128)


class Stage2SendOtpRequest(BaseModel):
    stage1_token: Optional[str] = Field(None, min_length=16)
    stage_token: Optional[str] = Field(None, min_length=16)


class Stage2VerifyOtpRequest(BaseModel):
    stage1_token: Optional[str] = Field(None, min_length=16)
    stage_token: Optional[str] = Field(None, min_length=16)
    challenge_id: str = Field(..., min_length=8)
    otp: str = Field(..., min_length=4, max_length=8)


class Stage2GoogleRequest(BaseModel):
    stage1_token: Optional[str] = Field(None, min_length=16)
    stage_token: Optional[str] = Field(None, min_length=16)
    id_token: str = Field(..., min_length=20)


@router.post("/auth/stage1")
async def admin_stage1_passphrase(
    req: Stage1Request,
    request: Request,
    cfg: dict = Depends(require_vault_gate),
    db: AsyncSession = Depends(get_db),
):
    """Factor 1: Verifies X-Vault-Gate + Admin ID + PBKDF2 Master Passphrase, advancing directly to Out-of-Band proof."""
    ip = request.client.host if request.client else None
    expected_id = (cfg.get("admin_id") or "").strip()
    id_ok = hmac.compare_digest(req.admin_id.strip(), expected_id)
    pass_ok = verify_vault_secret(req.passphrase, cfg.get("passphrase_hash"))

    if not id_ok or not pass_ok:
        await record_failed_attempt_and_maybe_alert(db, cfg, stage="stage1_passphrase", actor=req.admin_id, ip_address=ip)
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid Admin ID or Master Passphrase.")

    stage1_token, _, exp = issue_admin_token(
        admin_id=expected_id,
        scope="admin_stage1",
        ttl_seconds=_STAGE_TOKEN_TTL_SECONDS,
    )
    await log_admin_event(
        db,
        event_type="stage1_ok",
        actor_label=expected_id,
        success=True,
        detail="Vault Gate + Master Passphrase verified.",
        ip_address=ip,
    )
    masked_phone = str(cfg.get("admin_phone") or DEFAULT_RECIPIENT_PHONE)
    masked_phone = f"******{masked_phone[-4:]}" if len(masked_phone) >= 4 else "******"
    return {
        "stage": 1,
        "next": "out_of_band",
        "stage_token": stage1_token,
        "stage1_token": stage1_token,
        "expires_at": exp,
        "whatsapp_hint": masked_phone,
        "google_enabled": bool(cfg.get("allowed_emails")),
    }


@router.post("/auth/stage3/whatsapp-send")
async def admin_stage3_send_whatsapp_otp(
    req: Stage2SendOtpRequest,
    request: Request,
    cfg: dict = Depends(require_vault_gate),
    db: AsyncSession = Depends(get_db),
):
    """Factor 2A (step 1): Dispatches a 6-digit MFA code exclusively to the allowlisted Admin WhatsApp."""
    token_str = req.stage_token or req.stage1_token
    claims = verify_admin_token(token_str, required_scope="admin_stage1")
    jti = claims.get("jti", "")
    if jti in (cfg.get("used_stage_jtis") or []):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Stage 1 token already consumed.")

    admin_phone = str(cfg.get("admin_phone") or DEFAULT_RECIPIENT_PHONE)
    otp = f"{secrets.randbelow(900000) + 100000}"
    challenge_id = secrets.token_hex(12)
    expires_at = datetime.now(timezone.utc) + timedelta(minutes=5)

    ch = AdminMfaChallenge(
        id=challenge_id,
        admin_id=claims["sub"],
        stage_token_jti=jti,
        otp_hash=_hash_admin_otp(challenge_id, otp),
        attempts=0,
        used=False,
        expires_at=expires_at,
    )
    db.add(ch)
    await db.commit()

    live = os.getenv("AGROVISION_DRY_RUN_NOTIFS") != "1"
    mcfg = await messaging_service.get_or_create_config(db, "admin_security")
    log = await messaging_service.dispatch_whatsapp(
        db=db,
        phone_number=admin_phone,
        message_text=f"AGROVISION ADMIN VAULT: Your Security Code is {otp}. Valid for 5 minutes. Never share this code.",
        config=mcfg,
        farmer_id="admin_security",
        live=live,
    )

    if live and log.status == "FAILED":
        raise HTTPException(
            status_code=status.HTTP_502_BAD_GATEWAY,
            detail="Unable to send WhatsApp Security Code. Ensure WhatsApp Bridge (port 8005) is connected, or verify via Google Account.",
        )

    await log_admin_event(
        db,
        event_type="stage2_otp_sent",
        actor_label=claims["sub"],
        success=True,
        detail=f"Admin MFA OTP dispatched ({log.status}).",
        ip_address=request.client.host if request.client else None,
    )
    return {
        "challenge_id": challenge_id,
        "expires_in_seconds": 300,
        "masked_phone": f"******{admin_phone[-4:]}" if len(admin_phone) >= 4 else "******",
        "delivery_status": log.status,
    }


@router.post("/auth/stage3/whatsapp-verify")
async def admin_stage3_verify_whatsapp_otp(
    req: Stage2VerifyOtpRequest,
    request: Request,
    cfg: dict = Depends(require_vault_gate),
    db: AsyncSession = Depends(get_db),
):
    """Factor 2A (step 2): Verifies WhatsApp Security Code and unlocks full Admin Session."""
    ip = request.client.host if request.client else None
    token_str = req.stage_token or req.stage1_token
    claims = verify_admin_token(token_str, required_scope="admin_stage1")
    jti = claims.get("jti", "")
    if jti in (cfg.get("used_stage_jtis") or []):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Stage 1 token already consumed.")

    ch = (
        await db.execute(
            select(AdminMfaChallenge).where(
                AdminMfaChallenge.id == req.challenge_id,
                AdminMfaChallenge.stage_token_jti == jti,
                AdminMfaChallenge.admin_id == claims["sub"],
            )
        )
    ).scalar_one_or_none()
    if not ch or ch.used:
        await record_failed_attempt_and_maybe_alert(db, cfg, stage="whatsapp_otp", actor=claims["sub"], ip_address=ip)
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid or expired verification challenge.")

    now = datetime.now(timezone.utc)
    if _as_utc(ch.expires_at) < now:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="WhatsApp security code expired.")

    if ch.attempts >= 5:
        raise HTTPException(status_code=status.HTTP_429_TOO_MANY_REQUESTS, detail="Too many incorrect code attempts.")

    if not hmac.compare_digest(_hash_admin_otp(ch.id, req.otp), ch.otp_hash):
        ch.attempts += 1
        await db.commit()
        await record_failed_attempt_and_maybe_alert(db, cfg, stage="whatsapp_otp", actor=claims["sub"], ip_address=ip)
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Incorrect WhatsApp security code.")

    ch.used = True
    await db.commit()
    _consume_stage_jti(cfg, jti)
    admin_token, admin_jti, exp = issue_admin_token(
        admin_id=claims["sub"],
        scope="admin",
        ttl_seconds=_ADMIN_SESSION_TTL_SECONDS,
        extra={"mfa": ["vault_gate", "passphrase", "whatsapp_otp"]},
    )
    _register_admin_session(cfg, admin_jti, exp)
    await log_admin_event(
        db,
        event_type="admin_session_unlocked",
        actor_label=claims["sub"],
        success=True,
        detail="Full 2-factor unlock completed via WhatsApp OTP.",
        ip_address=ip,
    )
    return {
        "unlocked": True,
        "admin_id": claims["sub"],
        "admin_token": admin_token,
        "expires_at": exp,
        "auth_chain": ["vault_gate", "passphrase", "whatsapp_otp"],
    }


@router.post("/auth/stage3/google-verify")
async def admin_stage3_verify_google(
    req: Stage2GoogleRequest,
    request: Request,
    cfg: dict = Depends(require_vault_gate),
    db: AsyncSession = Depends(get_db),
):
    """Factor 2B: Verifies Firebase Google ID Token strictly against allowlisted admin emails."""
    ip = request.client.host if request.client else None
    token_str = req.stage_token or req.stage1_token
    claims = verify_admin_token(token_str, required_scope="admin_stage1")
    jti = claims.get("jti", "")
    if jti in (cfg.get("used_stage_jtis") or []):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Stage 1 token already consumed.")

    try:
        ginfo = await verify_admin_google_token(req.id_token, cfg)
    except HTTPException:
        await record_failed_attempt_and_maybe_alert(db, cfg, stage="google_oauth", actor=claims["sub"], ip_address=ip)
        raise

    _consume_stage_jti(cfg, jti)
    admin_token, admin_jti, exp = issue_admin_token(
        admin_id=claims["sub"],
        scope="admin",
        ttl_seconds=_ADMIN_SESSION_TTL_SECONDS,
        extra={"mfa": ["vault_gate", "passphrase", "google_oauth"], "email": ginfo["email"]},
    )
    _register_admin_session(cfg, admin_jti, exp)
    await log_admin_event(
        db,
        event_type="admin_session_unlocked",
        actor_label=f"{claims['sub']} ({ginfo['email']})",
        success=True,
        detail="Full 2-factor unlock completed via Google Verified identity.",
        ip_address=ip,
    )
    return {
        "unlocked": True,
        "admin_id": claims["sub"],
        "email": ginfo["email"],
        "admin_token": admin_token,
        "expires_at": exp,
        "auth_chain": ["vault_gate", "passphrase", "google_oauth"],
    }


@router.post("/auth/logout")
async def admin_logout(
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    cfg = session["config"]
    jti = session["claims"].get("jti")
    cfg["active_session_jtis"] = [s for s in (cfg.get("active_session_jtis") or []) if s.get("jti") != jti]
    save_vault_config(cfg)
    await log_admin_event(
        db,
        event_type="admin_logout",
        actor_label=session["claims"].get("sub", "admin"),
        success=True,
        detail="Admin Vault session locked & revoked.",
        ip_address=session.get("ip"),
    )
    return {"locked": True}


# =========================================================================
# PROTECTED ADMIN OPERATIONS (ALL REQUIRE X-Vault-Gate + Admin Session Bearer)
# =========================================================================

@router.get("/overview")
async def admin_overview(
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    farmers_cnt = (await db.execute(select(func.count(Farmer.id)))).scalar_one()
    farms_cnt = (await db.execute(select(func.count(Farm.id)))).scalar_one()
    reports_cnt = (await db.execute(select(func.count(DiseaseReport.id)))).scalar_one()
    notif_cnt = (await db.execute(select(func.count(NotificationLog.id)))).scalar_one()
    audit_cnt = (await db.execute(select(func.count(AdminAuditLog.id)))).scalar_one()
    now_utc = datetime.now(timezone.utc)
    locked_farmers = (
        await db.execute(
            select(func.count(Farmer.id)).where(
                (Farmer.admin_locked == True) | ((Farmer.locked_until != None) & (Farmer.locked_until > now_utc))  # noqa: E712
            )
        )
    ).scalar_one()
    pending_appeals = (
        await db.execute(select(func.count(FarmerUnblockRequest.id)).where(FarmerUnblockRequest.status == "PENDING"))
    ).scalar_one()

    hourly_status = messaging_service.get_hourly_digest_status()
    bridge_status = await messaging_service.get_wa_bridge_status()
    return {
        "counts": {
            "farmers": farmers_cnt,
            "farms": farms_cnt,
            "reports": reports_cnt,
            "notification_logs": notif_cnt,
            "locked_farmers": locked_farmers,
            "pending_unblock_requests": pending_appeals,
            "audit_events": audit_cnt,
        },
        "ai_model": {
            "ready": bool(vision_ai_service.is_ready),
            "classes_count": len(vision_ai_service.class_names or []),
        },
        "hourly_automation": hourly_status,
        "whatsapp_bridge": bridge_status,
        "session": {
            "admin_id": session["claims"].get("sub"),
            "expires_at": session["claims"].get("exp"),
            "mfa": session["claims"].get("mfa", []),
        },
    }


@router.get("/farmers")
async def admin_list_farmers(
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    farmers = (
        await db.execute(select(Farmer).options(selectinload(Farmer.farms)).order_by(Farmer.created_at.desc()))
    ).scalars().all()
    rep_rows = (
        await db.execute(select(DiseaseReport.farmer_id, func.count(DiseaseReport.id)).group_by(DiseaseReport.farmer_id))
    ).all()
    rep_map = {fid: cnt for fid, cnt in rep_rows}
    now_utc = datetime.now(timezone.utc)

    items = []
    for f in farmers:
        locked_until = _as_utc(f.locked_until)
        pin_locked = bool(locked_until and locked_until > now_utc)
        admin_locked = bool(getattr(f, "admin_locked", False))
        is_locked = bool(admin_locked or pin_locked)
        reason_i18n = None
        if getattr(f, "admin_lock_reason_i18n", None):
            try:
                reason_i18n = json.loads(f.admin_lock_reason_i18n)
            except Exception:
                reason_i18n = None
        if admin_locked and not reason_i18n and getattr(f, "admin_lock_reason", None):
            reason_i18n = build_fallback_reason_i18n(f.admin_lock_reason)
        items.append({
            "id": f.id,
            "name": f.name,
            "phone": f.phone,
            "email": f.email,
            "auth_provider": f.auth_provider,
            "has_pin": bool(f.pin_hash),
            "onboarded": bool(f.onboarded),
            "failed_login_attempts": int(f.failed_login_attempts or 0),
            "admin_locked": admin_locked,
            "pin_locked": pin_locked,
            "admin_lock_reason": getattr(f, "admin_lock_reason", None),
            "admin_lock_reason_i18n": reason_i18n,
            "is_locked": is_locked,
            "farms_count": len(f.farms or []),
            "farms_preview": [
                {"id": fm.id, "name": fm.farm_name, "crop": fm.current_crop, "region": fm.region, "acreage": fm.acreage}
                for fm in (f.farms or [])
            ],
            "reports_count": int(rep_map.get(f.id, 0)),
            "created_at": f.created_at.isoformat() if f.created_at else None,
        })
    return {"farmers": items, "total": len(items)}


class LockFarmerRequest(BaseModel):
    reason: Optional[str] = Field("Locked by system administrator", max_length=256)


@router.post("/farmers/{farmer_id}/lock")
async def admin_lock_farmer(
    farmer_id: str,
    req: Optional[LockFarmerRequest] = None,
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    farmer = (await db.execute(select(Farmer).where(Farmer.id == farmer_id))).scalar_one_or_none()
    if not farmer:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Farmer not found.")
    reason = ((req.reason if req else None) or "Locked by system administrator").strip()[:256]
    reason_i18n = await translate_lock_reason_multilingual(reason)
    farmer.admin_locked = True
    farmer.admin_lock_reason = reason
    farmer.admin_lock_reason_i18n = json.dumps(reason_i18n, ensure_ascii=False)
    await db.commit()
    await log_admin_event(
        db,
        event_type="farmer_locked",
        actor_label=session["claims"].get("sub", "admin"),
        success=True,
        detail=f"Locked farmer {farmer.name} ({farmer.id}): {reason}",
        ip_address=session.get("ip"),
    )
    return {"locked": True, "farmer_id": farmer_id, "reason": reason, "reason_i18n": reason_i18n}


@router.post("/farmers/{farmer_id}/unlock")
async def admin_unlock_farmer(
    farmer_id: str,
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    farmer = (await db.execute(select(Farmer).where(Farmer.id == farmer_id))).scalar_one_or_none()
    if not farmer:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Farmer not found.")
    farmer.admin_locked = False
    farmer.admin_lock_reason = None
    farmer.admin_lock_reason_i18n = None
    farmer.failed_login_attempts = 0
    farmer.locked_until = None
    pending_rows = (
        await db.execute(
            select(FarmerUnblockRequest).where(
                FarmerUnblockRequest.farmer_id == farmer_id,
                FarmerUnblockRequest.status == "PENDING",
            )
        )
    ).scalars().all()
    now_utc = datetime.now(timezone.utc)
    for pr in pending_rows:
        pr.status = "APPROVED"
        pr.reviewed_at = now_utc
    await db.commit()
    await log_admin_event(
        db,
        event_type="farmer_unlocked",
        actor_label=session["claims"].get("sub", "admin"),
        success=True,
        detail=f"Unlocked farmer {farmer.name} ({farmer.id}).",
        ip_address=session.get("ip"),
    )
    return {"unlocked": True, "farmer_id": farmer_id}


@router.delete("/farmers/{farmer_id}")
async def admin_delete_farmer(
    farmer_id: str,
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    result = await permanently_delete_farmer(db, farmer_id)
    await log_admin_event(
        db,
        event_type="farmer_deleted",
        actor_label=session["claims"].get("sub", "admin"),
        success=True,
        detail=f"Deleted farmer {farmer_id} ({result.get('farms_removed')} farms, {result.get('reports_removed')} reports).",
        ip_address=session.get("ip"),
    )
    return result


@router.get("/reports")
async def admin_recent_reports(
    limit: int = Query(30, ge=1, le=100),
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    reps = (
        await db.execute(
            select(DiseaseReport)
            .options(selectinload(DiseaseReport.prediction), selectinload(DiseaseReport.risk_assessment), selectinload(DiseaseReport.farmer))
            .order_by(DiseaseReport.created_at.desc())
            .limit(limit)
        )
    ).scalars().all()
    return {
        "reports": [
            {
                "id": r.id,
                "farmer_name": r.farmer.name if r.farmer else "Guest/Deleted",
                "crop": r.crop_type,
                "condition": r.prediction.primary_condition if r.prediction else "Pending",
                "confidence_percent": r.prediction.confidence_percent if r.prediction else None,
                "severity": r.prediction.severity if r.prediction else None,
                "risk_score": r.risk_assessment.risk_score if r.risk_assessment else None,
                "created_at": r.created_at.isoformat() if r.created_at else None,
            }
            for r in reps
        ]
    }


@router.get("/notifications")
async def admin_notifications_overview(
    limit: int = Query(40, ge=1, le=120),
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    logs = (
        await db.execute(select(NotificationLog).order_by(NotificationLog.created_at.desc()).limit(limit))
    ).scalars().all()
    return {
        "hourly_status": messaging_service.get_hourly_digest_status(),
        "logs": [messaging_service._serialize_log(l) for l in logs],
    }


@router.post("/notifications/trigger-hourly")
async def admin_trigger_hourly_digest(
    force: bool = Query(True),
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    res = await messaging_service.run_hourly_automated_notifications(force=force)
    await log_admin_event(
        db,
        event_type="hourly_digest_manual_trigger",
        actor_label=session["claims"].get("sub", "admin"),
        success=True,
        detail=f"Triggered hourly digest (ran={res.get('ran')}, delivered={res.get('delivered', 0)}).",
        ip_address=session.get("ip"),
    )
    return res


@router.get("/audit-logs")
async def admin_audit_logs(
    limit: int = Query(50, ge=1, le=150),
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    rows = (
        await db.execute(select(AdminAuditLog).order_by(AdminAuditLog.created_at.desc()).limit(limit))
    ).scalars().all()
    return {
        "audit_logs": [
            {
                "id": r.id,
                "event_type": r.event_type,
                "actor_label": r.actor_label,
                "ip_address": r.ip_address,
                "success": bool(r.success),
                "detail": r.detail,
                "created_at": r.created_at.isoformat() if r.created_at else None,
            }
            for r in rows
        ]
    }


class ResolveAppealRequest(BaseModel):
    action: str = Field(..., description="approve | dismiss")
    admin_note: Optional[str] = Field(None, max_length=256)


@router.get("/unblock-requests")
async def admin_list_unblock_requests(
    limit: int = Query(50, ge=1, le=150),
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    rows = (
        await db.execute(select(FarmerUnblockRequest).order_by(FarmerUnblockRequest.created_at.desc()).limit(limit))
    ).scalars().all()
    return {
        "requests": [
            {
                "id": r.id,
                "farmer_id": r.farmer_id,
                "farmer_name": r.farmer_name,
                "phone": r.phone,
                "language": r.language,
                "note": r.note,
                "duration_sec": r.duration_sec,
                "status": r.status,
                "admin_note": r.admin_note,
                "has_audio": bool(r.audio_filename and (APPEALS_DIR / Path(r.audio_filename).name).exists()),
                "created_at": r.created_at.isoformat() if r.created_at else None,
                "reviewed_at": r.reviewed_at.isoformat() if r.reviewed_at else None,
            }
            for r in rows
        ]
    }


@router.get("/unblock-requests/{req_id}/audio")
async def admin_stream_unblock_audio(
    req_id: str,
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    row = (await db.execute(select(FarmerUnblockRequest).where(FarmerUnblockRequest.id == req_id))).scalar_one_or_none()
    if not row or not row.audio_filename:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Audio appeal not found.")
    audio_path = APPEALS_DIR / Path(row.audio_filename).name
    if not audio_path.exists():
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Audio file missing.")
    return FileResponse(str(audio_path), media_type=row.audio_mime or "audio/webm", filename=audio_path.name)


@router.post("/unblock-requests/{req_id}/resolve")
async def admin_resolve_unblock_request(
    req_id: str,
    body: ResolveAppealRequest,
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    row = (await db.execute(select(FarmerUnblockRequest).where(FarmerUnblockRequest.id == req_id))).scalar_one_or_none()
    if not row:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Appeal not found.")

    action = (body.action or "").strip().lower()
    if action not in {"approve", "dismiss"}:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Action must be 'approve' or 'dismiss'.")

    row.status = "APPROVED" if action == "approve" else "DISMISSED"
    row.admin_note = (body.admin_note or "").strip()[:256] or None
    row.reviewed_at = datetime.now(timezone.utc)

    if action == "approve":
        farmer = (await db.execute(select(Farmer).where(Farmer.id == row.farmer_id))).scalar_one_or_none()
        if farmer:
            farmer.admin_locked = False
            farmer.admin_lock_reason = None
            farmer.admin_lock_reason_i18n = None
            farmer.failed_login_attempts = 0
            farmer.locked_until = None
            if os.getenv("AGROVISION_DRY_RUN_NOTIFS") != "1" and farmer.phone:
                try:
                    mcfg = await messaging_service.get_or_create_config(db, farmer.id)
                    await messaging_service.dispatch_whatsapp(
                        db=db,
                        phone_number=farmer.phone,
                        message_text=(
                            f"AGROVISION: Good news {farmer.name}! Your voice appeal was approved and your account is now unlocked. You can sign in again."
                        ),
                        config=mcfg,
                        farmer_id=farmer.id,
                        live=True,
                    )
                except Exception:
                    pass

    await db.commit()
    await log_admin_event(
        db,
        event_type=f"unblock_request_{action}",
        actor_label=session["claims"].get("sub", "admin"),
        success=True,
        detail=f"{action.upper()} unblock request {req_id} for farmer {row.farmer_name} ({row.phone}).",
        ip_address=session.get("ip"),
    )
    return {"resolved": True, "request_id": req_id, "status": row.status}


class DatabaseClassifyRequest(BaseModel):
    item_id: str = Field(..., min_length=2, max_length=160)
    label: Optional[str] = Field(None, max_length=120)
    domain: Optional[str] = Field(None, max_length=60)
    sensitivity: Optional[str] = Field(None, max_length=60)
    description: Optional[str] = Field(None, max_length=300)
    tags: Optional[List[str]] = None
    reset: bool = False


@router.get("/databases")
async def admin_list_databases(
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    """Returns live inventory and classification of all SQL tables, agronomic files, runtime JSON stores, secrets, and ML corpora."""
    return await build_database_catalog(db)


@router.post("/databases/classify")
async def admin_classify_database(
    body: DatabaseClassifyRequest,
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    """Updates custom label, domain, sensitivity tier, tags, or notes for any cataloged database/store."""
    if not body.reset:
        if body.domain is not None and body.domain.strip() and body.domain.strip() not in ALLOWED_DOMAINS:
            raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Invalid classification domain.")
        if body.sensitivity is not None and body.sensitivity.strip() and body.sensitivity.strip() not in ALLOWED_SENSITIVITY_TIERS:
            raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Invalid sensitivity tier.")

    actor = session["claims"].get("sub", "admin")
    result = update_database_classification(
        body.item_id.strip(),
        actor_label=actor,
        label=body.label,
        domain=body.domain,
        sensitivity=body.sensitivity,
        description=body.description,
        tags=body.tags,
        reset=body.reset,
    )
    await log_admin_event(
        db,
        event_type="db_classification_updated",
        actor_label=actor,
        success=True,
        detail=(
            f"Reset classification for {body.item_id}"
            if body.reset
            else f"Updated label/classification for {body.item_id} (domain={body.domain}, sensitivity={body.sensitivity})"
        ),
        ip_address=session.get("ip"),
    )
    catalog = await build_database_catalog(db)
    return {"updated": True, **result, "catalog": catalog}


@router.get("/data-audit-logs")
async def admin_list_data_audit_logs(
    cursor: Optional[str] = Query(None),
    limit: Optional[int] = Query(None, ge=1, le=100),
    entity_type: Optional[str] = Query(None, max_length=60),
    action: Optional[str] = Query(None, max_length=60),
    actor_id: Optional[str] = Query(None, max_length=80),
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    """Admin-only cursor-paginated viewer for append-only secret-free DataAuditLog records."""
    from sqlalchemy import and_, or_

    page_limit = clamp_page_limit(limit)
    q = select(DataAuditLog)
    if entity_type and entity_type.strip():
        q = q.where(DataAuditLog.entity_type == entity_type.strip().lower())
    if action and action.strip():
        q = q.where(DataAuditLog.action == action.strip().lower())
    if actor_id and actor_id.strip():
        q = q.where(DataAuditLog.actor_id == actor_id.strip())

    parsed = decode_cursor(cursor)
    if parsed:
        raw_ts, last_id = parsed
        cmp_ts = parse_cursor_datetime(raw_ts)
        q = q.where(
            or_(
                DataAuditLog.created_at < cmp_ts,
                and_(DataAuditLog.created_at == cmp_ts, DataAuditLog.id < last_id),
            )
        )

    q = q.order_by(DataAuditLog.created_at.desc(), DataAuditLog.id.desc()).limit(page_limit + 1)
    rows = (await db.execute(q)).scalars().all()
    has_more = len(rows) > page_limit
    items = rows[:page_limit]
    next_cursor = encode_cursor(items[-1].created_at, items[-1].id) if (has_more and items) else None

    return {
        "items": [
            {
                "id": r.id,
                "actor_id": r.actor_id,
                "actor_role": r.actor_role,
                "actor_label": r.actor_label,
                "action": r.action,
                "entity_type": r.entity_type,
                "entity_id": r.entity_id,
                "old_values": json.loads(r.old_values_json) if r.old_values_json else None,
                "new_values": json.loads(r.new_values_json) if r.new_values_json else None,
                "ip_address": r.ip_address,
                "created_at": to_utc_iso(r.created_at),
            }
            for r in items
        ],
        "next_cursor": next_cursor,
        "has_more": has_more,
        "limit": page_limit,
    }


@router.get("/backups")
async def admin_list_backups(
    session: dict = Depends(require_admin_session),
):
    """List encrypted daily and PITR snapshots stored separately from the main database."""
    return {"backups": list_backups(), "policy": get_retention_policy()}


@router.post("/backups")
async def admin_create_backup(
    kind: str = Query("daily", description="daily | pitr"),
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    import asyncio
    meta = await asyncio.to_thread(create_encrypted_backup, kind, "manual_admin")
    await log_admin_event(
        db,
        event_type="encrypted_backup_created",
        actor_label=session["claims"].get("sub", "admin"),
        success=True,
        detail=f"Created {meta['kind']} encrypted backup {meta['backup_id']}",
        ip_address=session.get("ip"),
    )
    return {"created": True, "backup": meta}


@router.post("/backups/{backup_id}/restore-verify")
async def admin_verify_or_restore_backup(
    backup_id: str,
    apply_live: bool = Query(False, description="False tests restore into a staging file; True restores live DB"),
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    import asyncio
    import tempfile

    if apply_live:
        result = await asyncio.to_thread(restore_encrypted_backup, backup_id)
    else:
        with tempfile.TemporaryDirectory() as tmpdir:
            staging_db = Path(tmpdir) / "staging_restore_check.db"
            result = await asyncio.to_thread(restore_encrypted_backup, backup_id, target_db_path=staging_db)
            result["staging_verified"] = True

    await log_admin_event(
        db,
        event_type="backup_restore_check",
        actor_label=session["claims"].get("sub", "admin"),
        success=True,
        detail=f"Verified/restored backup {backup_id} (apply_live={apply_live}, tombstones={result.get('tombstones_reapplied', 0)})",
        ip_address=session.get("ip"),
    )
    return result


@router.get("/retention")
async def admin_get_retention_policy(
    session: dict = Depends(require_admin_session),
):
    return {"policy": get_retention_policy()}


@router.post("/retention/purge")
async def admin_run_retention_purge(
    session: dict = Depends(require_admin_session),
    db: AsyncSession = Depends(get_db),
):
    counts = await run_retention_purge(db)
    await log_admin_event(
        db,
        event_type="retention_purge_manual",
        actor_label=session["claims"].get("sub", "admin"),
        success=True,
        detail=f"Ran manual retention purge: {json.dumps(counts)}",
        ip_address=session.get("ip"),
    )
    return {"purged": True, "counts": counts}
