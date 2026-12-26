import asyncio
import base64
import hashlib
import hmac
import json
import logging
import os
import secrets
import struct
import time
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

import httpx
from fastapi import Header, HTTPException, Request, status
from sqlalchemy.ext.asyncio import AsyncSession

from app.config import DEFAULT_RECIPIENT_PHONE, FIREBASE_WEB_API_KEY, PREDICTIONS_DIR
from app.models.farmer import AdminAuditLog

logger = logging.getLogger("agrovision.admin_security")

_ADMIN_SECRET_PATH = PREDICTIONS_DIR / ".admin_secret"
_ADMIN_VAULT_PATH = PREDICTIONS_DIR / ".admin_vault.json"
_VAULT_ITERATIONS = 310_000
_STAGE_TOKEN_TTL_SECONDS = 300
_ADMIN_SESSION_TTL_SECONDS = 7200  # 2 hours
_MAX_FAILED_ATTEMPTS = 5
_LOCKOUT_SECONDS = 900  # 15 minutes
_ADMIN_TOKEN_AUDIENCE = "agrovision-admin-vault"


def _get_admin_hmac_secret() -> bytes:
    """Separate HMAC key solely for admin vault stage & session tokens."""
    env_secret = os.getenv("AGROVISION_ADMIN_SECRET", "").strip()
    if env_secret:
        return env_secret.encode("utf-8")
    if _ADMIN_SECRET_PATH.exists():
        raw = _ADMIN_SECRET_PATH.read_text(encoding="utf-8").strip()
        if raw:
            return raw.encode("utf-8")
    generated = secrets.token_hex(48)
    try:
        _ADMIN_SECRET_PATH.write_text(generated, encoding="utf-8")
    except Exception as exc:
        logger.warning(f"Could not persist admin secret file: {exc}")
    return generated.encode("utf-8")


def _b64u_encode(raw: bytes) -> str:
    return base64.urlsafe_b64encode(raw).rstrip(b"=").decode("ascii")


def _b64u_decode(val: str) -> bytes:
    pad = "=" * (-len(val) % 4)
    return base64.urlsafe_b64decode(val + pad)


def hash_vault_secret(secret_text: str) -> str:
    clean = (secret_text or "").strip()
    if len(clean) < 8:
        raise ValueError("Vault secrets/passphrases must be at least 8 characters.")
    salt = secrets.token_hex(16)
    dk = hashlib.pbkdf2_hmac("sha256", clean.encode("utf-8"), bytes.fromhex(salt), _VAULT_ITERATIONS)
    return f"pbkdf2_sha256${_VAULT_ITERATIONS}${salt}${dk.hex()}"


def verify_vault_secret(secret_text: str, stored_hash: Optional[str]) -> bool:
    if not stored_hash or "$" not in stored_hash:
        return False
    parts = stored_hash.split("$")
    if len(parts) != 4 or parts[0] != "pbkdf2_sha256":
        return False
    try:
        iterations = int(parts[1])
        salt = bytes.fromhex(parts[2])
        expected = parts[3]
        dk = hashlib.pbkdf2_hmac("sha256", (secret_text or "").strip().encode("utf-8"), salt, iterations)
        return hmac.compare_digest(dk.hex(), expected)
    except Exception:
        return False


def generate_totp_secret(num_bytes: int = 20) -> str:
    return base64.b32encode(secrets.token_bytes(num_bytes)).decode("ascii").rstrip("=")


def compute_totp(secret_b32: str, counter: int, digits: int = 6) -> str:
    pad_len = (-len(secret_b32)) % 8
    key = base64.b32decode(secret_b32.upper() + ("=" * pad_len), casefold=True)
    msg = struct.pack(">Q", counter)
    digest = hmac.new(key, msg, hashlib.sha1).digest()
    offset = digest[-1] & 0x0F
    code_int = struct.unpack(">I", digest[offset : offset + 4])[0] & 0x7FFFFFFF
    return str(code_int % (10 ** digits)).zfill(digits)


def verify_totp_with_replay_guard(
    secret_b32: str,
    code: str,
    last_used_step: int = -1,
    window: int = 1,
) -> Tuple[bool, int]:
    clean_code = "".join(ch for ch in (code or "") if ch.isdigit())
    if len(clean_code) != 6 or not secret_b32:
        return False, last_used_step
    now_step = int(time.time() // 30)
    for offset in range(-window, window + 1):
        step = now_step + offset
        if step <= last_used_step:
            continue
        expected = compute_totp(secret_b32, step)
        if hmac.compare_digest(clean_code, expected):
            return True, step
    return False, last_used_step


def build_otpauth_uri(admin_id: str, secret_b32: str, issuer: str = "AGROVISION Vault") -> str:
    from urllib.parse import quote
    label = quote(f"{issuer}:{admin_id}")
    return f"otpauth://totp/{label}?secret={secret_b32}&issuer={quote(issuer)}&algorithm=SHA1&digits=6&period=30"


def load_vault_config() -> Optional[Dict[str, Any]]:
    """
    Loads local `.admin_vault.json` (plus optional environment overrides).
    Returns None if admin setup has not been initialized yet (fail-closed -> 404).
    """
    cfg: Dict[str, Any] = {}
    if _ADMIN_VAULT_PATH.exists():
        try:
            cfg = json.loads(_ADMIN_VAULT_PATH.read_text(encoding="utf-8"))
        except Exception as exc:
            logger.error(f"Failed reading admin vault config: {exc}")
            return None

    # Allow cloud env override if configured
    if os.getenv("AGROVISION_ADMIN_GATE_HASH"):
        cfg["gate_key_hash"] = os.getenv("AGROVISION_ADMIN_GATE_HASH", "").strip()
    if os.getenv("AGROVISION_ADMIN_PASS_HASH"):
        cfg["passphrase_hash"] = os.getenv("AGROVISION_ADMIN_PASS_HASH", "").strip()
    if os.getenv("AGROVISION_ADMIN_TOTP_SECRET"):
        cfg["totp_secret"] = os.getenv("AGROVISION_ADMIN_TOTP_SECRET", "").strip()
    if os.getenv("AGROVISION_ADMIN_ID"):
        cfg["admin_id"] = os.getenv("AGROVISION_ADMIN_ID", "").strip()
    if os.getenv("AGROVISION_ADMIN_PHONE"):
        cfg["admin_phone"] = os.getenv("AGROVISION_ADMIN_PHONE", "").strip()
    if os.getenv("AGROVISION_ADMIN_EMAILS"):
        cfg["allowed_emails"] = [
            e.strip().lower()
            for e in os.getenv("AGROVISION_ADMIN_EMAILS", "").split(",")
            if e.strip()
        ]

    if not cfg.get("gate_key_hash") or not cfg.get("passphrase_hash"):
        return None
    cfg.setdefault("admin_id", "admin_adhayan")
    cfg.setdefault("admin_phone", DEFAULT_RECIPIENT_PHONE)
    cfg.setdefault("allowed_emails", [])
    cfg.setdefault("failed_attempts", 0)
    cfg.setdefault("locked_until_ts", 0)
    cfg.setdefault("active_session_jtis", [])
    cfg.setdefault("used_stage_jtis", [])
    return cfg


def save_vault_config(cfg: Dict[str, Any]) -> None:
    _ADMIN_VAULT_PATH.parent.mkdir(parents=True, exist_ok=True)
    _ADMIN_VAULT_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")


def issue_admin_token(
    *,
    admin_id: str,
    scope: str,
    ttl_seconds: int,
    extra: Optional[Dict[str, Any]] = None,
) -> Tuple[str, str, int]:
    jti = secrets.token_hex(16)
    exp = int(time.time()) + ttl_seconds
    payload: Dict[str, Any] = {
        "aud": _ADMIN_TOKEN_AUDIENCE,
        "sub": admin_id,
        "scope": scope,
        "jti": jti,
        "exp": exp,
    }
    if extra:
        payload.update(extra)
    raw_json = json.dumps(payload, separators=(",", ":")).encode("utf-8")
    payload_b64 = _b64u_encode(raw_json)
    sig = hmac.new(_get_admin_hmac_secret(), payload_b64.encode("ascii"), hashlib.sha256).digest()
    return f"{payload_b64}.{_b64u_encode(sig)}", jti, exp


def verify_admin_token(token: Optional[str], required_scope: str) -> Dict[str, Any]:
    """Cryptographically verifies admin tokens using the dedicated admin secret and audience."""
    if not token or "." not in token:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Not Found")
    payload_b64, sig_b64 = token.strip().split(".", 1)
    expected_sig = _b64u_encode(
        hmac.new(_get_admin_hmac_secret(), payload_b64.encode("ascii"), hashlib.sha256).digest()
    )
    if not hmac.compare_digest(sig_b64, expected_sig):
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Not Found")
    try:
        data = json.loads(_b64u_decode(payload_b64).decode("utf-8"))
    except Exception:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Not Found")
    if data.get("aud") != _ADMIN_TOKEN_AUDIENCE or data.get("scope") != required_scope:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Not Found")
    if int(data.get("exp", 0)) < int(time.time()):
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Not Found")
    return data


async def log_admin_event(
    db: AsyncSession,
    *,
    event_type: str,
    actor_label: str,
    success: bool,
    detail: str,
    ip_address: Optional[str] = None,
) -> None:
    try:
        row = AdminAuditLog(
            event_type=event_type,
            actor_label=(actor_label or "unknown")[:128],
            ip_address=(ip_address or "")[:64] or None,
            success=bool(success),
            detail=(detail or "")[:512],
        )
        db.add(row)
        await db.commit()
    except Exception as exc:
        logger.warning(f"Admin audit log insert warning: {exc}")


async def record_failed_attempt_and_maybe_alert(
    db: AsyncSession,
    cfg: Dict[str, Any],
    *,
    stage: str,
    actor: str,
    ip_address: Optional[str],
) -> None:
    failures = int(cfg.get("failed_attempts", 0)) + 1
    cfg["failed_attempts"] = failures
    now_ts = int(time.time())
    if failures >= _MAX_FAILED_ATTEMPTS:
        cfg["locked_until_ts"] = now_ts + _LOCKOUT_SECONDS
        save_vault_config(cfg)
        await log_admin_event(
            db,
            event_type=f"lockout_{stage}",
            actor_label=actor,
            success=False,
            detail=f"Vault locked for {_LOCKOUT_SECONDS // 60}m after {failures} failed attempts.",
            ip_address=ip_address,
        )
        # Send immediate WhatsApp security alert to allowlisted admin phone
        if os.getenv("AGROVISION_DRY_RUN_NOTIFS") != "1":
            try:
                from app.services.messaging_service import messaging_service
                phone = cfg.get("admin_phone") or DEFAULT_RECIPIENT_PHONE
                mcfg = await messaging_service.get_or_create_config(db, "admin_security")
                await messaging_service.dispatch_whatsapp(
                    db=db,
                    phone_number=phone,
                    message_text=(
                        f"AGROVISION SECURITY ALERT: Admin Vault temporarily locked for 15 minutes "
                        f"after {failures} failed {stage} attempts (IP: {ip_address or 'unknown'})."
                    ),
                    config=mcfg,
                    farmer_id="admin_security",
                    live=True,
                )
            except Exception as exc:
                logger.warning(f"Admin security alert dispatch warning: {exc}")
    else:
        save_vault_config(cfg)
        await log_admin_event(
            db,
            event_type=f"auth_fail_{stage}",
            actor_label=actor,
            success=False,
            detail=f"Failed {stage} attempt ({failures}/{_MAX_FAILED_ATTEMPTS}).",
            ip_address=ip_address,
        )


def assert_vault_gate(x_vault_gate: Optional[str]) -> Dict[str, Any]:
    """
    Stealth fail-closed gate: returns 404 Not Found unless the request carries
    the valid secret Gate Key in `X-Vault-Gate`. Normal users probing the path
    only see 404 Not Found.
    """
    cfg = load_vault_config()
    if not cfg or not x_vault_gate:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Not Found")
    if not verify_vault_secret(x_vault_gate, cfg.get("gate_key_hash")):
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Not Found")
    now_ts = int(time.time())
    if int(cfg.get("locked_until_ts", 0)) > now_ts:
        raise HTTPException(
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            detail="Admin Vault temporarily locked due to repeated invalid credentials.",
        )
    return cfg


def require_vault_gate(x_vault_gate: Optional[str] = Header(None, alias="X-Vault-Gate")) -> Dict[str, Any]:
    return assert_vault_gate(x_vault_gate)


def require_admin_session(
    request: Request,
    authorization: Optional[str] = Header(None),
    x_vault_gate: Optional[str] = Header(None, alias="X-Vault-Gate"),
) -> Dict[str, Any]:
    """
    Double-lock dependency for every operational admin endpoint:
    1. Valid `X-Vault-Gate` secret header (else 404)
    2. Valid `Authorization: Bearer <admin_token>` with `scope == "admin"` and active JTI (else 404)
    A normal farmer Bearer token fails with 404 Not Found.
    """
    cfg = assert_vault_gate(x_vault_gate)
    if not authorization or not authorization.lower().startswith("bearer "):
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Not Found")
    raw_token = authorization.split(" ", 1)[1].strip()
    claims = verify_admin_token(raw_token, required_scope="admin")
    jti = claims.get("jti")
    active_map: List[Dict[str, Any]] = cfg.get("active_session_jtis") or []
    now_ts = int(time.time())
    valid_jtis = {item.get("jti") for item in active_map if int(item.get("exp", 0)) > now_ts}
    if not jti or jti not in valid_jtis:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Not Found")
    return {"claims": claims, "config": cfg, "ip": request.client.host if request.client else None}


async def verify_admin_google_token(id_token: str, cfg: Dict[str, Any]) -> Dict[str, Any]:
    allowed_emails = [e.strip().lower() for e in (cfg.get("allowed_emails") or []) if e.strip()]
    if not allowed_emails:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="No Google email is allowlisted for Admin Vault access. Run admin_setup.py --email <your-email>.",
        )
    if not FIREBASE_WEB_API_KEY:
        raise HTTPException(status_code=status.HTTP_500_INTERNAL_SERVER_ERROR, detail="Firebase API key missing.")

    url = f"https://identitytoolkit.googleapis.com/v1/accounts:lookup?key={FIREBASE_WEB_API_KEY}"
    try:
        async with httpx.AsyncClient(timeout=8.0) as client:
            resp = await client.post(url, json={"idToken": id_token})
    except Exception:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail="Unable to verify Google token.")

    if resp.status_code != 200:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid or expired Google token.")

    users = resp.json().get("users") or []
    if not users:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid Google account token.")

    u = users[0]
    email = (u.get("email") or "").strip().lower()
    email_verified = bool(u.get("emailVerified", False))
    if not email or not email_verified or not any(hmac.compare_digest(email, a) for a in allowed_emails):
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="This Google account is not authorized for AGROVISION Admin access.",
        )
    return {"email": email, "uid": u.get("localId"), "name": u.get("displayName") or email}


# =========================================================================
# MULTILINGUAL ADMIN BLOCK REASON TRANSLATOR (EN / HI / PA)
# =========================================================================

_LOCK_REASON_PRESETS: Dict[str, Dict[str, str]] = {
    "locked by system administrator": {
        "en": "Locked by system administrator",
        "hi": "सिस्टम प्रशासक द्वारा खाता लॉक किया गया",
        "pa": "ਸਿਸਟਮ ਪ੍ਰਸ਼ਾਸਕ ਵੱਲੋਂ ਖਾਤਾ ਲੌਕ ਕੀਤਾ ਗਿਆ",
    },
    "administrative security review": {
        "en": "Administrative security review",
        "hi": "प्रशासनिक सुरक्षा समीक्षा के कारण निलंबित",
        "pa": "ਪ੍ਰਸ਼ਾਸਕੀ ਸੁਰੱਖਿਆ ਸਮੀਖਿਆ ਕਾਰਨ ਰੋਕਿਆ ਗਿਆ",
    },
    "suspicious activity detected": {
        "en": "Suspicious activity detected",
        "hi": "खाते में संदिग्ध गतिविधि का पता चला",
        "pa": "ਖਾਤੇ ਵਿੱਚ ਸ਼ੱਕੀ ਗਤੀਵਿਧੀ ਦਾ ਪਤਾ ਲੱਗਿਆ",
    },
    "suspicious activity detected by admin review": {
        "en": "Suspicious activity detected by admin review",
        "hi": "प्रशासनिक समीक्षा में संदिग्ध गतिविधि पाई गई",
        "pa": "ਪ੍ਰਸ਼ਾਸਕੀ ਸਮੀਖਿਆ ਵਿੱਚ ਸ਼ੱਕੀ ਗਤੀਵਿਧੀ ਪਾਈ ਗਈ",
    },
    "suspected credential sharing": {
        "en": "Suspected credential sharing",
        "hi": "लॉगिन विवरण साझा करने का संदेह",
        "pa": "ਲੌਗਇਨ ਵੇਰਵੇ ਸਾਂਝੇ ਕਰਨ ਦਾ ਸ਼ੱਕ",
    },
    "repeated invalid login attempts": {
        "en": "Repeated invalid login attempts",
        "hi": "बार-बार गलत लॉगिन प्रयास",
        "pa": "ਵਾਰ-ਵਾਰ ਗਲਤ ਲੌਗਇਨ ਕੋਸ਼ਿਸ਼ਾਂ",
    },
    "unverified mobile number": {
        "en": "Unverified mobile number",
        "hi": "असत्यापित मोबाइल नंबर",
        "pa": "ਅਣ-ਪ੍ਰਮਾਣਿਤ ਮੋਬਾਈਲ ਨੰਬਰ",
    },
    "document verification required": {
        "en": "Document verification required",
        "hi": "दस्तावेज़ सत्यापन आवश्यक है",
        "pa": "ਦਸਤਾਵੇਜ਼ ਤਸਦੀਕ ਲੋੜੀਂਦੀ ਹੈ",
    },
    "temporary account hold": {
        "en": "Temporary account hold",
        "hi": "खाता अस्थायी रूप से रोका गया है",
        "pa": "ਖਾਤਾ ਅਸਥਾਈ ਤੌਰ 'ਤੇ ਰੋਕਿਆ ਗਿਆ ਹੈ",
    },
}

_REASON_TRANSLATION_CACHE: Dict[str, Dict[str, str]] = {}


def _detect_reason_lang(text: str) -> str:
    if any("\u0900" <= ch <= "\u097F" for ch in text):
        return "hi"
    if any("\u0A00" <= ch <= "\u0A7F" for ch in text):
        return "pa"
    return "en"


def build_fallback_reason_i18n(reason_text: str) -> Dict[str, str]:
    clean = (reason_text or "").strip() or "Locked by system administrator"
    key = clean.lower().rstrip(".")
    if key in _LOCK_REASON_PRESETS:
        return dict(_LOCK_REASON_PRESETS[key])
    src = _detect_reason_lang(clean)
    return {
        "en": clean if src == "en" else f"{clean} (Locked by Administrator)",
        "hi": clean if src == "hi" else f"प्रशासक द्वारा ब्लॉक कारण: {clean}",
        "pa": clean if src == "pa" else f"ਪ੍ਰਸ਼ਾਸਕ ਵੱਲੋਂ ਬਲੌਕ ਕਾਰਨ: {clean}",
    }


async def _mymemory_translate(client: httpx.AsyncClient, text: str, src: str, dst: str) -> Optional[str]:
    if src == dst:
        return text
    try:
        resp = await client.get(
            "https://api.mymemory.translated.net/get",
            params={"q": text, "langpair": f"{src}|{dst}"},
        )
        if resp.status_code == 200:
            tr = (resp.json().get("responseData") or {}).get("translatedText")
            if tr and isinstance(tr, str) and not tr.upper().startswith("MYMEMORY WARNING"):
                return tr.strip()
    except Exception as exc:
        logger.debug(f"Lock reason translation ({src}->{dst}) skipped: {exc}")
    return None


async def translate_lock_reason_multilingual(reason_text: str) -> Dict[str, str]:
    """Converts any admin lock reason into English, Hindi, and Punjabi."""
    clean = (reason_text or "").strip()[:256] or "Locked by system administrator"
    norm_key = clean.lower().rstrip(".")
    if norm_key in _LOCK_REASON_PRESETS:
        return dict(_LOCK_REASON_PRESETS[norm_key])
    if clean in _REASON_TRANSLATION_CACHE:
        return dict(_REASON_TRANSLATION_CACHE[clean])

    fallback = build_fallback_reason_i18n(clean)
    if os.getenv("AGROVISION_DRY_RUN_NOTIFS") == "1":
        return fallback

    src = _detect_reason_lang(clean)
    out = dict(fallback)
    out[src] = clean
    targets = [lng for lng in ("en", "hi", "pa") if lng != src]
    try:
        async with httpx.AsyncClient(timeout=4.5) as client:
            results = await asyncio.gather(
                *[_mymemory_translate(client, clean, src, dst) for dst in targets],
                return_exceptions=True,
            )
        for dst, res in zip(targets, results):
            if isinstance(res, str) and res:
                out[dst] = res
    except Exception as exc:
        logger.debug(f"Multilingual translation fallback used: {exc}")

    if len(_REASON_TRANSLATION_CACHE) > 200:
        _REASON_TRANSLATION_CACHE.clear()
    _REASON_TRANSLATION_CACHE[clean] = dict(out)
    return out
