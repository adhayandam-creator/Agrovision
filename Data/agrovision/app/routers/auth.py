import base64
import hashlib
import hmac
import json
import os
import re
import secrets
import time
import logging
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import Any, Dict, List, Optional
import httpx
from fastapi import APIRouter, Depends, File, Form, Header, HTTPException, Query, Request, UploadFile, status
from pydantic import BaseModel, Field, field_validator
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, delete, update

from app.config import FIREBASE_WEB_API_KEY, PREDICTIONS_DIR, UPLOADS_DIR
from app.database import get_db
from app.models.farmer import Farmer, FarmerUnblockRequest, Farm, PhoneOtpChallenge
from app.models.report import DiseaseReport, SMSNotification
from app.schemas.farmer import FarmerOut, FarmerPreferencesOut, FarmerPreferencesUpdate
from app.services.admin_security import build_fallback_reason_i18n
from app.services.data_management import (
    check_farmer_duplicates,
    normalize_preferences,
    parse_date_only,
    publish_farmer_sync,
    record_data_audit,
    record_deletion_tombstone,
    utc_now,
)
from app.services.farmer_auth import (
    assert_same_farmer,
    issue_auth_token as _issue_auth_token,
    raise_if_admin_locked as _raise_if_admin_locked,
    require_current_farmer,
    verify_auth_token as _verify_auth_token,
)
from app.services.messaging_service import messaging_service

APPEALS_DIR = PREDICTIONS_DIR / "private_appeals"
APPEALS_DIR.mkdir(parents=True, exist_ok=True)

logger = logging.getLogger("agrovision.auth")
router = APIRouter(prefix="/api/auth", tags=["Farmer Authentication & Profile"])

_PIN_ITERATIONS = 200_000
_OTP_TTL_SECONDS = 300
_OTP_MAX_ATTEMPTS = 5
_PIN_MAX_FAILURES = 5
_PIN_LOCK_MINUTES = 5


def _hash_pin(pin: str) -> str:
    clean = (pin or "").strip()
    if len(clean) < 4:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Security PIN must be at least 4 characters.")
    salt = secrets.token_hex(16)
    dk = hashlib.pbkdf2_hmac("sha256", clean.encode("utf-8"), bytes.fromhex(salt), _PIN_ITERATIONS)
    return f"pbkdf2_sha256${salt}${dk.hex()}"


def _verify_pin(pin: str, stored_hash: Optional[str]) -> bool:
    if not stored_hash or "$" not in stored_hash:
        return False
    parts = stored_hash.split("$")
    if len(parts) != 3 or parts[0] != "pbkdf2_sha256":
        return False
    _, salt_hex, expected_hex = parts
    try:
        dk = hashlib.pbkdf2_hmac("sha256", (pin or "").strip().encode("utf-8"), bytes.fromhex(salt_hex), _PIN_ITERATIONS)
        return hmac.compare_digest(dk.hex(), expected_hex)
    except Exception:
        return False


def _hash_otp(challenge_id: str, phone: str, otp: str) -> str:
    return hashlib.sha256(f"{challenge_id}:{phone}:{(otp or '').strip()}".encode("utf-8")).hexdigest()


def _as_utc(dt: Optional[datetime]) -> Optional[datetime]:
    if dt is None:
        return None
    return dt.replace(tzinfo=timezone.utc) if dt.tzinfo is None else dt.astimezone(timezone.utc)


class PhoneOtpSendRequest(BaseModel):
    phone: str = Field(..., description="10-digit mobile number")
    purpose: str = Field("login", description="OTP purpose: login, signup, or reset_pin")


class SignUpRequest(BaseModel):
    phone: str = Field(..., description="10-digit mobile number")
    name: str = Field(..., min_length=1, max_length=100, description="Farmer full name")
    pin: str = Field(..., min_length=4, max_length=64, description="4-12 character Security PIN / Password")
    otp: str = Field(..., min_length=4, max_length=8, description="6-digit WhatsApp verification OTP")
    challenge_id: str = Field(..., min_length=8, description="OTP challenge ID from /phone/send-otp")
    state: Optional[str] = "West Bengal"
    district: Optional[str] = "Bardhaman"
    farm_name: Optional[str] = "My Main Farm"
    preferred_language: Optional[str] = "en"


class LoginRequest(BaseModel):
    phone: str = Field(..., description="10-digit mobile number")
    pin: Optional[str] = Field(None, description="Farmer Security PIN / Password")
    otp: Optional[str] = Field(None, description="6-digit WhatsApp OTP")
    challenge_id: Optional[str] = Field(None, description="OTP challenge ID")
    new_pin: Optional[str] = Field(None, description="Optional new PIN set during OTP verification")
    demo_login: bool = Field(False, description="Explicit 1-Click Demo shortcut (9382657200 only)")


class GoogleAuthRequest(BaseModel):
    id_token: str = Field(..., min_length=20, description="Firebase Auth ID Token (JWT)")
    preferred_language: Optional[str] = "en"


class AuthResponse(BaseModel):
    farmer_id: str
    phone: Optional[str] = None
    name: str
    email: Optional[str] = None
    photo_url: Optional[str] = None
    firebase_uid: Optional[str] = None
    auth_provider: Optional[str] = "phone"
    has_pin: bool = False
    auth_token: Optional[str] = None
    preferred_language: str
    onboarded: bool = False
    farm_id: Optional[str] = None
    farm_name: Optional[str] = None
    state: Optional[str] = None
    district: Optional[str] = None
    role: str = "farmer"
    version: int = 1
    preferences: Dict[str, Any] = Field(default_factory=dict)
    duplicate_warnings: List[str] = Field(default_factory=list)
    message: str


class OnboardingRequest(BaseModel):
    farmer_id: str
    name: str = Field(..., min_length=1, max_length=100)
    phone: Optional[str] = None
    preferred_language: Optional[str] = "en"
    farm_name: str = Field(..., min_length=1, max_length=120)
    state: str = "West Bengal"
    district: str = "Bardhaman"
    latitude: Optional[float] = None
    longitude: Optional[float] = None
    acreage: Optional[float] = 2.5
    current_crop: str = "Wheat"
    crop_stage: str = "Vegetative"
    soil_type: Optional[str] = "Alluvial Loam"
    sowing_date: Optional[str] = None

    @field_validator("sowing_date")
    @classmethod
    def validate_sowing_date(cls, v: Optional[str]) -> Optional[str]:
        return parse_date_only(v)

    @field_validator("latitude")
    @classmethod
    def validate_lat(cls, v: Optional[float]) -> Optional[float]:
        if v is not None and (v < -90 or v > 90):
            raise ValueError("Latitude must be between -90 and 90.")
        return v

    @field_validator("longitude")
    @classmethod
    def validate_lng(cls, v: Optional[float]) -> Optional[float]:
        if v is not None and (v < -180 or v > 180):
            raise ValueError("Longitude must be between -180 and 180.")
        return v

    @field_validator("acreage")
    @classmethod
    def validate_acreage(cls, v: Optional[float]) -> Optional[float]:
        if v is not None and (v <= 0 or v > 100_000):
            raise ValueError("Acreage must be greater than 0 and at most 100,000 acres.")
        return v

def clean_phone_number(phone: str) -> str:
    cleaned = re.sub(r"[^\d]", "", phone)
    if len(cleaned) < 10:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Phone number must contain at least 10 digits.",
        )
    return cleaned[-10:]  # Take last 10 digits for Indian standard

async def _consume_otp_challenge(
    db: AsyncSession, phone: str, purposes: tuple, challenge_id: str, otp: str
) -> PhoneOtpChallenge:
    res = await db.execute(
        select(PhoneOtpChallenge).where(
            PhoneOtpChallenge.id == challenge_id,
            PhoneOtpChallenge.phone == phone,
            PhoneOtpChallenge.purpose.in_(purposes),
        )
    )
    challenge = res.scalar_one_or_none()
    if not challenge:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Verification session not found. Please request a fresh WhatsApp OTP.",
        )
    if challenge.verified:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="This OTP has already been used. Please request a new OTP.",
        )
    now = datetime.now(timezone.utc)
    expires_at = _as_utc(challenge.expires_at)
    if expires_at is None or expires_at < now:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="This OTP has expired. Please request a new 6-digit OTP.",
        )
    if (challenge.attempts or 0) >= _OTP_MAX_ATTEMPTS:
        raise HTTPException(
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            detail="Maximum OTP verification attempts exceeded. Please request a new OTP.",
        )

    expected_hash = _hash_otp(challenge.id, phone, otp)
    if not hmac.compare_digest(expected_hash, challenge.otp_hash):
        challenge.attempts = (challenge.attempts or 0) + 1
        await db.commit()
        remaining = max(0, _OTP_MAX_ATTEMPTS - challenge.attempts)
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail=f"Incorrect OTP code. {remaining} attempt(s) remaining.",
        )

    challenge.verified = True
    return challenge


def _build_auth_response(
    farmer: Farmer,
    farm_obj: Optional[Farm],
    message: str,
    fallback_state: Optional[str] = None,
    fallback_district: Optional[str] = None,
    duplicate_warnings: Optional[List[str]] = None,
) -> AuthResponse:
    district_val = farm_obj.district if farm_obj else None
    state_val = farm_obj.state if farm_obj else None
    if farm_obj and (not district_val or not state_val) and farm_obj.region and "," in farm_obj.region:
        parts = [p.strip() for p in farm_obj.region.split(",")]
        district_val = district_val or (parts[0] if len(parts) >= 1 else None)
        state_val = state_val or (parts[1] if len(parts) >= 2 else None)
    prefs = normalize_preferences(getattr(farmer, "preferences_json", None))
    prefs["language"] = farmer.preferred_language or prefs.get("language", "en")
    return AuthResponse(
        farmer_id=farmer.id,
        phone=farmer.phone,
        name=farmer.name,
        email=farmer.email,
        photo_url=farmer.photo_url,
        firebase_uid=farmer.firebase_uid,
        auth_provider=farmer.auth_provider or "phone",
        has_pin=bool(farmer.pin_hash),
        auth_token=_issue_auth_token(farmer.id),
        preferred_language=farmer.preferred_language or "en",
        onboarded=bool(farmer.onboarded),
        farm_id=farm_obj.id if farm_obj else None,
        farm_name=farm_obj.farm_name if farm_obj else None,
        state=state_val or fallback_state,
        district=district_val or fallback_district,
        role=getattr(farmer, "role", "farmer") or "farmer",
        version=int(getattr(farmer, "version", 1) or 1),
        preferences=prefs,
        duplicate_warnings=duplicate_warnings or [],
        message=message,
    )


@router.post("/phone/send-otp")
async def send_phone_otp(req: PhoneOtpSendRequest, db: AsyncSession = Depends(get_db)):
    """Sends a 6-digit one-time verification code to the farmer's WhatsApp (+91) to prove phone ownership."""
    phone = clean_phone_number(req.phone)
    purpose = (req.purpose or "login").strip().lower()
    if purpose not in {"login", "signup", "reset_pin"}:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Invalid OTP purpose.")

    existing = (await db.execute(select(Farmer).where(Farmer.phone == phone, Farmer.deleted_at.is_(None)))).scalar_one_or_none()
    if purpose == "signup" and existing:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="An account with this mobile number already exists. Switch to Sign In and verify your PIN or OTP.",
        )
    if purpose in {"login", "reset_pin"} and not existing:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="No account is registered with this mobile number. Switch to Register Farm first.",
        )
    _raise_if_admin_locked(existing)

    now = datetime.now(timezone.utc)
    recent = (
        await db.execute(
            select(PhoneOtpChallenge)
            .where(
                PhoneOtpChallenge.phone == phone,
                PhoneOtpChallenge.purpose == purpose,
                PhoneOtpChallenge.verified == False,  # noqa: E712
            )
            .order_by(PhoneOtpChallenge.created_at.desc())
            .limit(1)
        )
    ).scalar_one_or_none()
    if recent:
        created_utc = _as_utc(recent.created_at)
        if created_utc and (now - created_utc).total_seconds() < 30:
            wait_sec = max(1, int(30 - (now - created_utc).total_seconds()))
            raise HTTPException(
                status_code=status.HTTP_429_TOO_MANY_REQUESTS,
                detail=f"OTP already sent recently. Wait {wait_sec}s before requesting another.",
            )

    await db.execute(
        update(PhoneOtpChallenge)
        .where(
            PhoneOtpChallenge.phone == phone,
            PhoneOtpChallenge.purpose == purpose,
            PhoneOtpChallenge.verified == False,  # noqa: E712
        )
        .values(expires_at=now - timedelta(seconds=1))
    )

    otp_code = f"{secrets.randbelow(900000) + 100000}"
    challenge = PhoneOtpChallenge(
        phone=phone,
        purpose=purpose,
        otp_hash="",
        attempts=0,
        verified=False,
        expires_at=now + timedelta(seconds=_OTP_TTL_SECONDS),
    )
    db.add(challenge)
    await db.flush()
    challenge.otp_hash = _hash_otp(challenge.id, phone, otp_code)
    await db.commit()

    purpose_label = "registration" if purpose == "signup" else "sign-in verification"
    wa_message = (
        f"AGROVISION Security OTP: {otp_code}\n"
        f"Use this 6-digit code for {purpose_label} on +91 {phone}.\n"
        f"Expires in 5 minutes. Never share this code with anyone."
    )
    log = await messaging_service.dispatch_whatsapp(
        db=db,
        phone_number=phone,
        message_text=wa_message,
        farmer_id=existing.id if existing else "global",
        live=True,
    )

    dry_run = os.getenv("AGROVISION_DRY_RUN_NOTIFS") == "1"
    if not dry_run and log.status != "DELIVERED":
        await db.delete(challenge)
        await db.commit()
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Unable to send WhatsApp verification OTP right now. Ensure WhatsApp is connected or sign in with your PIN / Google.",
        )

    return {
        "sent": True,
        "challenge_id": challenge.id,
        "channel": "whatsapp",
        "masked_phone": f"+91 ******{phone[-4:]}",
        "expires_in_seconds": _OTP_TTL_SECONDS,
        "message": f"6-digit verification OTP sent via WhatsApp to +91 ******{phone[-4:]}.",
    }


@router.post("/signup", response_model=AuthResponse)
async def signup(req: SignUpRequest, request: Request, db: AsyncSession = Depends(get_db)):
    phone = clean_phone_number(req.phone)

    dup_warnings = await check_farmer_duplicates(
        db,
        phone=phone,
        name=req.name,
        district=req.district,
        state=req.state,
    )

    await _consume_otp_challenge(db, phone, ("signup",), req.challenge_id, req.otp)

    has_custom_farm = bool(req.farm_name and req.farm_name != "My Main Farm")
    now_naive = utc_now().replace(tzinfo=None)
    init_prefs = normalize_preferences({"language": req.preferred_language or "en"})
    farmer = Farmer(
        name=req.name.strip(),
        phone=phone,
        auth_provider="phone",
        pin_hash=_hash_pin(req.pin),
        preferred_language=req.preferred_language or "en",
        preferences_json=json.dumps(init_prefs),
        version=1,
        onboarded=bool(has_custom_farm or (req.name.strip() and req.name.strip() != "Farmer")),
        created_at=now_naive,
        updated_at=now_naive,
    )
    db.add(farmer)
    await db.flush()

    farm = Farm(
        farmer_id=farmer.id,
        farm_name=(req.farm_name or f"{req.name.strip()}'s Farm").strip(),
        region=f"{req.district}, {req.state}" if req.district and req.state else (req.state or "India"),
        state=req.state,
        district=req.district,
        current_crop="Wheat",
        crop_stage="Vegetative",
        version=1,
        created_at=now_naive,
        updated_at=now_naive,
    )
    db.add(farm)
    await record_data_audit(
        db,
        actor_id=farmer.id,
        actor_role="farmer",
        action="signup",
        entity_type="farmer",
        entity_id=farmer.id,
        target_farmer_id=farmer.id,
        new_values={"name": farmer.name, "phone": farmer.phone, "preferred_language": farmer.preferred_language},
        summary="Registered new farmer account via WhatsApp OTP",
        ip_address=request.client.host if request.client else None,
    )
    await db.commit()
    await db.refresh(farmer)
    await db.refresh(farm)

    try:
        from app.services.messaging_service import messaging_service
        await messaging_service.send_account_created_notification(db, farmer, farm)
    except Exception as exc:
        logger.warning(f"Account creation WhatsApp notification skipped for {farmer.id}: {exc}")

    return _build_auth_response(
        farmer=farmer,
        farm_obj=farm,
        message="Phone verified & registration complete! Welcome to AGROVISION.",
        fallback_state=req.state,
        fallback_district=req.district,
        duplicate_warnings=dup_warnings,
    )


@router.post("/login", response_model=AuthResponse)
async def login(req: LoginRequest, db: AsyncSession = Depends(get_db)):
    phone = clean_phone_number(req.phone)

    # Explicit 1-Click Demo Credentials shortcut (strictly restricted to demo number 9382657200 - Adhayan Dam)
    if req.demo_login:
        if phone != "9382657200":
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Instant demo login is restricted exclusively to the demo account (9382657200).",
            )
        farmer = (await db.execute(select(Farmer).where(Farmer.phone == "9382657200", Farmer.deleted_at.is_(None)))).scalar_one_or_none()
        if not farmer:
            farmer = Farmer(
                name="Adhayan Dam",
                phone="9382657200",
                auth_provider="phone",
                pin_hash=_hash_pin("1234"),
                preferred_language="en",
                onboarded=True,
            )
            db.add(farmer)
            await db.flush()
            db.add(
                Farm(
                    farmer_id=farmer.id,
                    farm_name="Bardhaman North Farm",
                    region="Bardhaman, West Bengal",
                    state="West Bengal",
                    district="Bardhaman",
                    latitude=23.2324,
                    longitude=87.8615,
                    acreage=4.5,
                    current_crop="Wheat",
                    crop_stage="Vegetative",
                    soil_type="Alluvial Clay Loam",
                )
            )
            await db.commit()
            await db.refresh(farmer)
        else:
            changed = False
            if not farmer.name or farmer.name in {"Farmer", "Kisan Mitra", "Ramesh Patel (Demo)", "AGROVISION Farmer"}:
                farmer.name = "Adhayan Dam"
                changed = True
            if not farmer.pin_hash:
                farmer.pin_hash = _hash_pin("1234")
                changed = True
            if not farmer.onboarded:
                farmer.onboarded = True
                changed = True
            existing_farm = (await db.execute(select(Farm).where(Farm.farmer_id == farmer.id, Farm.deleted_at.is_(None)).limit(1))).scalar_one_or_none()
            if not existing_farm:
                db.add(
                    Farm(
                        farmer_id=farmer.id,
                        farm_name="Bardhaman North Farm",
                        region="Bardhaman, West Bengal",
                        state="West Bengal",
                        district="Bardhaman",
                        latitude=23.2324,
                        longitude=87.8615,
                        acreage=4.5,
                        current_crop="Wheat",
                        crop_stage="Vegetative",
                        soil_type="Alluvial Clay Loam",
                    )
                )
                changed = True
            if changed:
                await db.commit()
                await db.refresh(farmer)
        _raise_if_admin_locked(farmer)
        farm_obj = (await db.execute(select(Farm).where(Farm.farmer_id == farmer.id, Farm.deleted_at.is_(None)).limit(1))).scalar_one_or_none()
        return _build_auth_response(farmer, farm_obj, "Demo session ready (Adhayan Dam).")

    farmer = (await db.execute(select(Farmer).where(Farmer.phone == phone, Farmer.deleted_at.is_(None)))).scalar_one_or_none()
    if not farmer:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="No account found for this mobile number. Switch to 'Register Farm' to create an account.",
        )
    _raise_if_admin_locked(farmer)

    using_otp = bool((req.otp or "").strip() and (req.challenge_id or "").strip())
    using_pin = bool((req.pin or "").strip())
    if not using_otp and not using_pin:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Authentication required: enter your Security PIN or verify with a WhatsApp OTP.",
        )

    now = datetime.now(timezone.utc)
    if using_otp:
        await _consume_otp_challenge(db, phone, ("login", "reset_pin"), req.challenge_id, req.otp)
        farmer.failed_login_attempts = 0
        farmer.locked_until = None
        if req.new_pin and req.new_pin.strip():
            farmer.pin_hash = _hash_pin(req.new_pin.strip())
        msg = "Phone verified via WhatsApp OTP! Welcome back."
    else:
        locked_until = _as_utc(farmer.locked_until)
        if locked_until and locked_until > now:
            wait_mins = max(1, int((locked_until - now).total_seconds() // 60) + 1)
            raise HTTPException(
                status_code=status.HTTP_429_TOO_MANY_REQUESTS,
                detail=f"Too many incorrect PIN attempts. Try again in {wait_mins} minute(s) or sign in using WhatsApp OTP.",
            )
        if not farmer.pin_hash:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="This phone number does not have a Security PIN set yet. Switch to WhatsApp OTP verification to sign in and protect your account.",
            )
        if not _verify_pin(req.pin, farmer.pin_hash):
            failures = (farmer.failed_login_attempts or 0) + 1
            farmer.failed_login_attempts = failures
            if failures >= _PIN_MAX_FAILURES:
                farmer.locked_until = now + timedelta(minutes=_PIN_LOCK_MINUTES)
                await db.commit()
                raise HTTPException(
                    status_code=status.HTTP_429_TOO_MANY_REQUESTS,
                    detail=f"Account temporarily locked for {_PIN_LOCK_MINUTES} minutes after {_PIN_MAX_FAILURES} incorrect PIN attempts. Use WhatsApp OTP instead.",
                )
            await db.commit()
            remaining = _PIN_MAX_FAILURES - failures
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail=f"Incorrect Security PIN. {remaining} attempt(s) remaining before temporary lockout.",
            )
        farmer.failed_login_attempts = 0
        farmer.locked_until = None
        msg = "Security PIN verified! Welcome back."

    await db.commit()
    await db.refresh(farmer)
    farm_obj = (await db.execute(select(Farm).where(Farm.farmer_id == farmer.id, Farm.deleted_at.is_(None)).limit(1))).scalar_one_or_none()
    return _build_auth_response(farmer, farm_obj, msg)


@router.get("/me", response_model=AuthResponse)
async def get_current_user(
    farmer_id: Optional[str] = Query(None),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """Returns the currently authenticated farmer session strictly verified via Bearer token."""
    assert_same_farmer(current_farmer, farmer_id, "Session token does not match requested farmer account.")
    farm_obj = (await db.execute(select(Farm).where(Farm.farmer_id == current_farmer.id, Farm.deleted_at.is_(None)).limit(1))).scalar_one_or_none()
    return _build_auth_response(current_farmer, farm_obj, "Current session verified.")


@router.get("/preferences", response_model=FarmerPreferencesOut)
async def get_farmer_preferences(
    current_farmer: Farmer = Depends(require_current_farmer),
):
    prefs = normalize_preferences(getattr(current_farmer, "preferences_json", None))
    prefs["language"] = current_farmer.preferred_language or prefs.get("language", "en")
    prefs["version"] = int(getattr(current_farmer, "version", 1) or 1)
    return FarmerPreferencesOut(**prefs)


@router.put("/preferences", response_model=FarmerPreferencesOut)
async def update_farmer_preferences(
    req: FarmerPreferencesUpdate,
    request: Request,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    cur_ver = int(getattr(current_farmer, "version", 1) or 1)
    if req.version is not None and req.version != cur_ver:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "VERSION_CONFLICT",
                "message": "Account preferences were modified on another device. Refresh before saving.",
                "server_version": cur_ver,
            },
        )
    old_prefs = normalize_preferences(getattr(current_farmer, "preferences_json", None))
    old_prefs["language"] = current_farmer.preferred_language or old_prefs.get("language", "en")
    merged = dict(old_prefs)
    for k, v in req.model_dump(exclude={"version"}, exclude_unset=True, exclude_none=True).items():
        merged[k] = v
    normalized = normalize_preferences(merged)
    current_farmer.preferences_json = json.dumps(normalized)
    current_farmer.preferred_language = normalized["language"]
    current_farmer.version = cur_ver + 1
    current_farmer.updated_at = utc_now().replace(tzinfo=None)

    await record_data_audit(
        db,
        actor_id=current_farmer.id,
        actor_role=getattr(current_farmer, "role", "farmer") or "farmer",
        action="preferences_update",
        entity_type="farmer",
        entity_id=current_farmer.id,
        target_farmer_id=current_farmer.id,
        old_values=old_prefs,
        new_values=normalized,
        summary="Synced user preferences",
        ip_address=request.client.host if request.client else None,
    )
    await db.commit()
    await db.refresh(current_farmer)
    await publish_farmer_sync(
        current_farmer.id,
        entity="preferences",
        action="update",
        entity_id=current_farmer.id,
        version=int(current_farmer.version or 1),
    )
    return FarmerPreferencesOut(**normalized, version=int(current_farmer.version or 1))


async def _verify_firebase_id_token(id_token: str) -> dict:
    """Verifies a Firebase ID token using Google Identity Toolkit accounts:lookup."""
    if not FIREBASE_WEB_API_KEY:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Firebase Web API key is not configured on backend.",
        )

    url = f"https://identitytoolkit.googleapis.com/v1/accounts:lookup?key={FIREBASE_WEB_API_KEY}"
    try:
        async with httpx.AsyncClient(timeout=8.0) as client:
            resp = await client.post(url, json={"idToken": id_token})
    except Exception as exc:
        logger.error(f"Firebase token verification network error: {exc}")
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Unable to reach Firebase verification service.",
        )

    if resp.status_code != 200:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or expired Google Firebase authentication token.",
        )

    payload = resp.json()
    users = payload.get("users") or []
    if not users:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="No Firebase user associated with this token.",
        )
    return users[0]


@router.post("/google", response_model=AuthResponse)
async def google_login(req: GoogleAuthRequest, db: AsyncSession = Depends(get_db)):
    """Verifies Firebase Google Sign-In ID token and syncs farmer profile with SQLite."""
    fb_user = await _verify_firebase_id_token(req.id_token)
    uid = fb_user.get("localId")
    email = fb_user.get("email")
    display_name = fb_user.get("displayName") or (email.split("@")[0] if email else "AGROVISION Farmer")
    photo_url = fb_user.get("photoUrl")

    farmer = None
    if uid:
        res = await db.execute(select(Farmer).where(Farmer.firebase_uid == uid, Farmer.deleted_at.is_(None)))
        farmer = res.scalar_one_or_none()
    if not farmer and email:
        res = await db.execute(select(Farmer).where(Farmer.email == email, Farmer.deleted_at.is_(None)))
        farmer = res.scalar_one_or_none()

    if farmer:
        _raise_if_admin_locked(farmer)
        farmer.firebase_uid = uid or farmer.firebase_uid
        farmer.email = email or farmer.email
        farmer.name = display_name or farmer.name
        farmer.photo_url = photo_url or farmer.photo_url
        farmer.auth_provider = "google"
        if req.preferred_language:
            farmer.preferred_language = req.preferred_language
        msg = "Signed in with Google successfully! Welcome back."
    else:
        now_naive = utc_now().replace(tzinfo=None)
        init_prefs = normalize_preferences({"language": req.preferred_language or "en"})
        farmer = Farmer(
            name=display_name,
            email=email,
            firebase_uid=uid,
            photo_url=photo_url,
            auth_provider="google",
            preferred_language=req.preferred_language or "en",
            preferences_json=json.dumps(init_prefs),
            version=1,
            onboarded=False,
            created_at=now_naive,
            updated_at=now_naive,
        )
        db.add(farmer)
        await db.flush()
        msg = "Google account registered! Complete your farm profile to tailor AGROVISION."

    await db.commit()
    await db.refresh(farmer)

    farm_res = await db.execute(select(Farm).where(Farm.farmer_id == farmer.id, Farm.deleted_at.is_(None)).limit(1))
    farm_obj = farm_res.scalar_one_or_none()

    district_val = None
    state_val = None
    if farm_obj:
        district_val = farm_obj.district
        state_val = farm_obj.state
        if (not district_val or not state_val) and farm_obj.region and "," in farm_obj.region:
            parts = [p.strip() for p in farm_obj.region.split(",")]
            district_val = district_val or (parts[0] if len(parts) >= 1 else None)
            state_val = state_val or (parts[1] if len(parts) >= 2 else None)

    return _build_auth_response(farmer, farm_obj, msg)


@router.post("/onboarding", response_model=AuthResponse)
async def complete_onboarding(
    req: OnboardingRequest,
    request: Request,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """Saves personalized farmer & primary farm setup after first login."""
    assert_same_farmer(current_farmer, req.farmer_id, "Session token does not match farmer account.")
    farmer = current_farmer

    prev_phone = farmer.phone
    farmer.name = req.name.strip() or farmer.name
    dup_warnings: List[str] = []
    if req.phone and req.phone.strip():
        cleaned_phone = clean_phone_number(req.phone.strip())
        dup_warnings = await check_farmer_duplicates(
            db,
            phone=cleaned_phone,
            name=farmer.name,
            district=req.district,
            state=req.state,
            exclude_farmer_id=farmer.id,
        )
        farmer.phone = cleaned_phone
    if req.preferred_language:
        farmer.preferred_language = req.preferred_language
    farmer.onboarded = True
    farmer.version = int(getattr(farmer, "version", 1) or 1) + 1
    farmer.updated_at = utc_now().replace(tzinfo=None)

    farm_res = await db.execute(
        select(Farm).where(Farm.farmer_id == farmer.id, Farm.deleted_at.is_(None)).order_by(Farm.created_at.asc()).limit(1)
    )
    farm_obj = farm_res.scalar_one_or_none()
    region_str = f"{req.district}, {req.state}" if req.district and req.state else (req.state or req.district or "India")
    now_naive = utc_now().replace(tzinfo=None)

    if farm_obj:
        farm_obj.farm_name = req.farm_name.strip()
        farm_obj.state = req.state
        farm_obj.district = req.district
        farm_obj.region = region_str
        farm_obj.latitude = req.latitude
        farm_obj.longitude = req.longitude
        farm_obj.acreage = req.acreage or 2.5
        farm_obj.current_crop = req.current_crop
        farm_obj.crop_stage = req.crop_stage
        farm_obj.soil_type = req.soil_type or "Alluvial Loam"
        farm_obj.sowing_date = req.sowing_date
        farm_obj.version = int(getattr(farm_obj, "version", 1) or 1) + 1
        farm_obj.updated_at = now_naive
    else:
        farm_obj = Farm(
            farmer_id=farmer.id,
            farm_name=req.farm_name.strip(),
            state=req.state,
            district=req.district,
            region=region_str,
            latitude=req.latitude,
            longitude=req.longitude,
            acreage=req.acreage or 2.5,
            current_crop=req.current_crop,
            crop_stage=req.crop_stage,
            soil_type=req.soil_type or "Alluvial Loam",
            sowing_date=req.sowing_date,
            version=1,
            created_at=now_naive,
            updated_at=now_naive,
        )
        db.add(farm_obj)

    await record_data_audit(
        db,
        actor_id=farmer.id,
        actor_role=getattr(farmer, "role", "farmer") or "farmer",
        action="onboarding",
        entity_type="farmer",
        entity_id=farmer.id,
        target_farmer_id=farmer.id,
        new_values={"name": farmer.name, "farm_name": farm_obj.farm_name, "crop": farm_obj.current_crop},
        summary="Completed farmer & primary parcel onboarding",
        ip_address=request.client.host if request.client else None,
    )
    await db.commit()
    await db.refresh(farmer)
    await db.refresh(farm_obj)
    await publish_farmer_sync(
        farmer.id,
        entity="farm",
        action="update",
        entity_id=farm_obj.id,
        version=int(getattr(farm_obj, "version", 1) or 1),
    )

    if farmer.phone and farmer.phone != prev_phone:
        try:
            from app.services.messaging_service import messaging_service
            await messaging_service.send_account_created_notification(db, farmer, farm_obj)
        except Exception as exc:
            logger.warning(f"Onboarding WhatsApp notification skipped for {farmer.id}: {exc}")

    return _build_auth_response(
        farmer=farmer,
        farm_obj=farm_obj,
        message="Farm onboarding saved! Your dashboard is now tailored to your parcel.",
        duplicate_warnings=dup_warnings,
    )


async def permanently_delete_farmer(
    db: AsyncSession,
    farmer_id: str,
    deleted_by: str = "self",
) -> dict:
    """Shared permanent farmer cascade deletion helper with post-restore tombstone guarantee."""
    res = await db.execute(select(Farmer).where(Farmer.id == farmer_id))
    farmer = res.scalar_one_or_none()
    if not farmer:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Account not found.")

    snap_phone = farmer.phone
    snap_email = farmer.email
    snap_fuid = farmer.firebase_uid

    farm_res = await db.execute(select(Farm.id).where(Farm.farmer_id == farmer_id))
    farm_ids = [row[0] for row in farm_res.all()]

    rep_query = select(DiseaseReport)
    if farm_ids:
        rep_query = rep_query.where((DiseaseReport.farmer_id == farmer_id) | (DiseaseReport.farm_id.in_(farm_ids)))
    else:
        rep_query = rep_query.where(DiseaseReport.farmer_id == farmer_id)

    from sqlalchemy.orm import selectinload
    rep_res = await db.execute(rep_query.options(selectinload(DiseaseReport.images)))
    reports = rep_res.scalars().all()
    report_ids = [r.id for r in reports]

    for r in reports:
        for img in r.images:
            if img.image_path:
                img_file = Path(UPLOADS_DIR) / img.image_path
                try:
                    if img_file.exists():
                        os.remove(img_file)
                except Exception as exc:
                    logger.warning(f"Failed deleting scan image {img_file}: {exc}")

    if report_ids:
        await db.execute(
            delete(SMSNotification).where(
                (SMSNotification.farmer_id == farmer_id) | (SMSNotification.report_id.in_(report_ids))
            )
        )
    else:
        await db.execute(delete(SMSNotification).where(SMSNotification.farmer_id == farmer_id))

    for r in reports:
        await db.delete(r)

    from app.models.notification import NotificationChannelConfig, NotificationLog
    await db.execute(delete(NotificationLog).where(NotificationLog.farmer_id == farmer_id))
    await db.execute(delete(NotificationChannelConfig).where(NotificationChannelConfig.farmer_id == farmer_id))

    appeal_rows = (
        await db.execute(select(FarmerUnblockRequest).where(FarmerUnblockRequest.farmer_id == farmer_id))
    ).scalars().all()
    for ap in appeal_rows:
        if ap.audio_filename:
            ap_file = APPEALS_DIR / Path(ap.audio_filename).name
            try:
                if ap_file.exists():
                    os.remove(ap_file)
            except Exception:
                pass
    await db.execute(delete(FarmerUnblockRequest).where(FarmerUnblockRequest.farmer_id == farmer_id))

    record_deletion_tombstone(
        farmer_id=farmer_id,
        phone=snap_phone,
        email=snap_email,
        firebase_uid=snap_fuid,
        deleted_by=deleted_by,
    )
    await record_data_audit(
        db,
        actor_id=farmer_id if deleted_by == "self" else deleted_by,
        actor_role="farmer" if deleted_by == "self" else "admin",
        action="permanent_delete",
        entity_type="farmer",
        entity_id=farmer_id,
        target_farmer_id=farmer_id,
        old_values={"reports_removed": len(report_ids), "farms_removed": len(farm_ids)},
        summary="Permanent farmer account erasure & tombstone recorded",
    )
    await db.delete(farmer)
    await db.commit()

    return {
        "deleted": True,
        "farmer_id": farmer_id,
        "reports_removed": len(report_ids),
        "farms_removed": len(farm_ids),
        "message": "Your AGROVISION account and all associated farm and diagnostic data have been permanently deleted.",
    }


@router.delete("/account")
async def delete_farmer_account(
    farmer_id: str = Query(..., description="Farmer UUID to permanently delete"),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """Permanently deletes the farmer profile, farms, reports, SMS logs, and uploaded scan images."""
    assert_same_farmer(
        current_farmer,
        farmer_id,
        "You are not authorized to delete another farmer's account.",
    )
    return await permanently_delete_farmer(db, current_farmer.id)


@router.post("/unlock-request")
async def submit_unlock_voice_request(
    voice_note: UploadFile = File(...),
    phone: Optional[str] = Form(None),
    farmer_id: Optional[str] = Form(None),
    language: str = Form("en"),
    note: Optional[str] = Form(None),
    duration_sec: Optional[int] = Form(None),
    db: AsyncSession = Depends(get_db),
):
    """Allows a locked farmer to send a voice-note appeal requesting an admin account unlock."""
    farmer = None
    if farmer_id and farmer_id.strip():
        farmer = (await db.execute(select(Farmer).where(Farmer.id == farmer_id.strip()))).scalar_one_or_none()
    if not farmer and phone and phone.strip():
        cleaned = clean_phone_number(phone.strip())
        farmer = (await db.execute(select(Farmer).where(Farmer.phone == cleaned))).scalar_one_or_none()

    if not farmer:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Locked farmer account not found.")

    now_utc = datetime.now(timezone.utc)
    locked_until = _as_utc(farmer.locked_until)
    is_locked = bool(getattr(farmer, "admin_locked", False) or (locked_until and locked_until > now_utc))
    if not is_locked:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="This account is not currently locked.")

    raw_bytes = await voice_note.read()
    if not raw_bytes:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Voice note audio file is empty.")
    if len(raw_bytes) > 5 * 1024 * 1024:
        raise HTTPException(status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE, detail="Voice note must be 5 MB or smaller.")

    orig_ext = Path(voice_note.filename or "appeal.webm").suffix.lower()
    allowed_exts = {".webm", ".ogg", ".mp3", ".wav", ".m4a", ".mp4", ".aac"}
    ext = orig_ext if orig_ext in allowed_exts else ".webm"
    mime = (voice_note.content_type or "audio/webm").split(";")[0].strip().lower()
    if not (mime.startswith("audio/") or mime == "video/webm" or mime == "application/octet-stream"):
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Unsupported audio format.")

    req_id = secrets.token_hex(12)
    safe_filename = f"appeal_{req_id}{ext}"
    (APPEALS_DIR / safe_filename).write_bytes(raw_bytes)

    appeal = FarmerUnblockRequest(
        id=req_id,
        farmer_id=farmer.id,
        farmer_name=farmer.name or "Farmer",
        phone=farmer.phone,
        language=(language or "en")[:12],
        note=(note or "").strip()[:500] or None,
        audio_filename=safe_filename,
        audio_mime=mime if mime.startswith("audio/") or mime == "video/webm" else "audio/webm",
        duration_sec=max(1, min(300, int(duration_sec))) if duration_sec else None,
        status="PENDING",
    )
    db.add(appeal)
    await db.commit()
    await db.refresh(appeal)

    if os.getenv("AGROVISION_DRY_RUN_NOTIFS") != "1":
        try:
            from app.services.admin_security import load_vault_config
            vcfg = load_vault_config() or {}
            admin_phone = vcfg.get("admin_phone")
            if admin_phone:
                mcfg = await messaging_service.get_or_create_config(db, "admin_security")
                await messaging_service.dispatch_whatsapp(
                    db=db,
                    phone_number=admin_phone,
                    message_text=(
                        f"AGROVISION Unblock Appeal: {farmer.name} (+91 {farmer.phone or 'N/A'}) "
                        f"submitted a voice note requesting unlock. Review inside Admin Vault."
                    ),
                    config=mcfg,
                    farmer_id="admin_security",
                    live=True,
                )
        except Exception as exc:
            logger.warning(f"Admin unblock appeal WhatsApp notice skipped: {exc}")

    return {
        "submitted": True,
        "request_id": req_id,
        "status": "PENDING",
        "message": "Your voice note unblock request has been sent to the administrator.",
    }
