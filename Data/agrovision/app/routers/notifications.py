import asyncio
import json
import logging
from datetime import datetime, timezone
from typing import Any, Dict, List, Optional

from fastapi import APIRouter, Depends, Header, HTTPException, Query, Request
from fastapi.responses import PlainTextResponse, StreamingResponse
from pydantic import BaseModel, Field
from sqlalchemy import delete, select, update
from sqlalchemy.ext.asyncio import AsyncSession

from app.database import get_db
from app.models.farmer import Farm, Farmer
from app.models.notification import NotificationChannelConfig, NotificationLog
from app.config import FIXED_SENDER_PHONE, DEFAULT_RECIPIENT_PHONE
from app.services.farmer_auth import (
    assert_same_farmer,
    get_owned_notification_log,
    get_owned_report,
    load_verified_farmer,
    require_current_farmer,
    verify_auth_token,
    verify_raw_token,
)
from app.services.messaging_service import (
    broadcaster,
    messaging_service,
    normalize_indian_phone,
)
from app.services.data_management import (
    normalize_notification_matrix,
    publish_farmer_sync,
    record_data_audit,
)
from app.services.weather_service import weather_service

logger = logging.getLogger("agrovision.notifications")
router = APIRouter(prefix="/api/notifications", tags=["WhatsApp & SMS Gateways"])


class ChannelConfigUpdate(BaseModel):
    farmer_id: Optional[str] = "global"
    test_phone: Optional[str] = "9382657200"
    whatsapp_enabled: Optional[bool] = True
    whatsapp_provider: Optional[str] = "local_qr"
    callmebot_apikey: Optional[str] = None
    meta_phone_number_id: Optional[str] = None
    meta_access_token: Optional[str] = None
    meta_verify_token: Optional[str] = "agrovision-verify-2026"
    sms_enabled: Optional[bool] = True
    sms_provider: Optional[str] = "android_gateway"
    android_gateway_url: Optional[str] = None
    android_gateway_key: Optional[str] = None
    fast2sms_apikey: Optional[str] = None
    auto_reply_enabled: Optional[bool] = True
    notify_on_diagnosis: Optional[bool] = True
    notify_on_weather_alert: Optional[bool] = True
    channel_preferences: Optional[Dict[str, Dict[str, bool]]] = None
    version: Optional[int] = Field(default=None, ge=1)


class SendNotificationRequest(BaseModel):
    farmer_id: Optional[str] = None
    phone_number: str = Field("9382657200", description="Target WhatsApp/SMS phone number")
    channel: str = Field("both", description="'whatsapp', 'sms', or 'both'")
    message_text: Optional[str] = None
    report_id: Optional[str] = None
    live: bool = True


class SimulateInboundRequest(BaseModel):
    farmer_id: Optional[str] = None
    phone_number: str = "9382657200"
    channel: str = "whatsapp"
    message_text: str = Field(..., min_length=1, max_length=1000)
    live_reply: bool = False


class MarkReadRequest(BaseModel):
    farmer_id: Optional[str] = None
    log_id: Optional[str] = None


def _serialize_config(
    cfg: NotificationChannelConfig,
    bridge_status: Optional[Dict[str, Any]] = None,
    lan_ip: Optional[str] = None,
) -> Dict[str, Any]:
    br = bridge_status or {"status": "offline"}
    ip = lan_ip or messaging_service.get_local_lan_ip()
    return {
        "id": cfg.id,
        "farmer_id": cfg.farmer_id,
        "sender_phone": FIXED_SENDER_PHONE,
        "test_phone": cfg.test_phone or DEFAULT_RECIPIENT_PHONE,
        "whatsapp_enabled": bool(cfg.whatsapp_enabled),
        "whatsapp_provider": cfg.whatsapp_provider or "local_qr",
        "callmebot_apikey": cfg.callmebot_apikey or "",
        "meta_phone_number_id": cfg.meta_phone_number_id or "",
        "meta_access_token": cfg.meta_access_token or "",
        "meta_verify_token": cfg.meta_verify_token or "agrovision-verify-2026",
        "sms_enabled": bool(cfg.sms_enabled),
        "sms_provider": cfg.sms_provider or "android_gateway",
        "android_gateway_url": cfg.android_gateway_url or "",
        "android_gateway_key": cfg.android_gateway_key or "",
        "fast2sms_apikey": cfg.fast2sms_apikey or "",
        "auto_reply_enabled": bool(cfg.auto_reply_enabled),
        "notify_on_diagnosis": bool(cfg.notify_on_diagnosis),
        "notify_on_weather_alert": bool(cfg.notify_on_weather_alert),
        "channel_preferences": normalize_notification_matrix(getattr(cfg, "channel_preferences_json", None)),
        "version": int(getattr(cfg, "version", 1) or 1),
        "bridge_status": br,
        "lan_sms_webhook_url": f"http://{ip}:8000/api/notifications/whatsapp/webhook",
        "whatsapp_live_ready": bool(
            (cfg.whatsapp_provider == "local_qr" and br.get("status") == "connected")
            or (cfg.whatsapp_provider == "callmebot" and cfg.callmebot_apikey)
            or (cfg.whatsapp_provider == "meta_cloud" and cfg.meta_phone_number_id and cfg.meta_access_token)
        ),
        "sms_live_ready": bool(
            (cfg.sms_provider == "android_gateway" and cfg.android_gateway_url)
            or (cfg.sms_provider == "textbelt_free")
            or (cfg.sms_provider == "fast2sms" and cfg.fast2sms_apikey)
        ),
    }


@router.get("/config")
async def get_notification_config(
    farmer_id: Optional[str] = Query(None),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    assert_same_farmer(current_farmer, farmer_id)
    cfg = await messaging_service.get_or_create_config(db, current_farmer.id)
    br = await messaging_service.get_wa_bridge_status()
    return _serialize_config(cfg, bridge_status=br)


@router.put("/config")
async def update_notification_config(
    req: ChannelConfigUpdate,
    request: Request,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    if req.farmer_id and req.farmer_id.strip() != "global":
        assert_same_farmer(current_farmer, req.farmer_id)
    cfg = await messaging_service.get_or_create_config(db, current_farmer.id)
    cur_ver = int(getattr(cfg, "version", 1) or 1)
    if req.version is not None and req.version != cur_ver:
        raise HTTPException(
            status_code=409,
            detail={
                "code": "VERSION_CONFLICT",
                "message": "Notification preferences changed elsewhere. Refresh before saving.",
                "server_version": cur_ver,
            },
        )
    old_matrix = normalize_notification_matrix(getattr(cfg, "channel_preferences_json", None))
    for field, val in req.model_dump(exclude={"farmer_id", "version", "channel_preferences"}, exclude_unset=True).items():
        if field == "test_phone" and val:
            val = normalize_indian_phone(val)[0]
        setattr(cfg, field, val)
    if req.channel_preferences is not None:
        normalized_matrix = normalize_notification_matrix(req.channel_preferences)
        cfg.channel_preferences_json = json.dumps(normalized_matrix)
        cfg.notify_on_diagnosis = bool(
            normalized_matrix["diagnosis"]["in_app"] or normalized_matrix["diagnosis"]["push"]
        )
        cfg.notify_on_weather_alert = bool(
            normalized_matrix["weather_spray"]["in_app"] or normalized_matrix["weather_spray"]["push"]
        )
    cfg.version = cur_ver + 1
    cfg.updated_at = datetime.now(timezone.utc).replace(tzinfo=None)
    await record_data_audit(
        db,
        actor_id=current_farmer.id,
        actor_role=getattr(current_farmer, "role", "farmer") or "farmer",
        action="update",
        entity_type="notification_preferences",
        entity_id=cfg.id,
        target_farmer_id=current_farmer.id,
        old_values={"channel_preferences": old_matrix, "version": cur_ver},
        new_values={
            "channel_preferences": normalize_notification_matrix(getattr(cfg, "channel_preferences_json", None)),
            "version": cfg.version,
        },
        summary="Updated notification channel matrix (security alerts locked ON)",
        ip_address=request.client.host if request.client else None,
    )
    await db.commit()
    await db.refresh(cfg)
    await publish_farmer_sync(
        current_farmer.id,
        entity="preferences",
        action="update",
        entity_id=cfg.id,
        version=int(cfg.version or 1),
    )
    br = await messaging_service.get_wa_bridge_status()
    return _serialize_config(cfg, bridge_status=br)


@router.get("/whatsapp/bridge/status")
async def wa_bridge_status(current_farmer: Farmer = Depends(require_current_farmer)):
    return await messaging_service.get_wa_bridge_status()


@router.post("/whatsapp/bridge/connect")
async def wa_bridge_connect(current_farmer: Farmer = Depends(require_current_farmer)):
    return await messaging_service.connect_wa_bridge()


@router.post("/whatsapp/bridge/logout")
async def wa_bridge_logout(current_farmer: Farmer = Depends(require_current_farmer)):
    return await messaging_service.logout_wa_bridge()


@router.post("/whatsapp/bridge/pairing-code")
async def wa_bridge_pairing_code(current_farmer: Farmer = Depends(require_current_farmer)):
    return await messaging_service.request_wa_pairing_code(FIXED_SENDER_PHONE)


@router.post("/send")
async def send_multi_channel_notification(
    req: SendNotificationRequest,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """
    Sends a live or sandbox WhatsApp and/or SMS alert strictly scoped to the authenticated farmer.
    """
    assert_same_farmer(current_farmer, req.farmer_id)
    if req.report_id:
        await get_owned_report(db, req.report_id, current_farmer)

    cfg = await messaging_service.get_or_create_config(db, current_farmer.id)
    digits10, _, _ = normalize_indian_phone(req.phone_number or cfg.test_phone)

    msg_text = (req.message_text or "").strip()
    if not msg_text:
        # Compose live parcel telemetry alert
        crop = "Crop"
        location = "Your Farm"
        lat, lon = 23.2324, 87.8615
        fm = (
            await db.execute(
                select(Farm).where(Farm.farmer_id == current_farmer.id).order_by(Farm.created_at.desc()).limit(1)
            )
        ).scalar_one_or_none()
        if fm:
            crop = fm.current_crop or crop
            location = fm.region or fm.farm_name or location
            if fm.latitude is not None:
                lat = fm.latitude
            if fm.longitude is not None:
                lon = fm.longitude
        fc = weather_service.get_live_forecast_and_diurnal(lat=lat, lon=lon, region=location)
        msg_text = (
            f"🌾 [AGROVISION Alert - {location}]\n"
            f"From: +91 {FIXED_SENDER_PHONE} → To: +91 {digits10}\n"
            f"Crop: {crop} | Weather: {fc['temperature']}°C, RH {fc['humidity']}%, Wind {fc['wind_speed_kmh']} km/h, SGI {fc['sgi']}\n"
            f"Spray Verdict: {fc['spray_window']}\n"
            f"Reply WEATHER or your crop question anytime!"
        )

    results = []
    ch = req.channel.lower().strip()
    if ch in ("whatsapp", "both"):
        wa_log = await messaging_service.dispatch_whatsapp(
            db=db,
            phone_number=digits10,
            message_text=msg_text,
            config=cfg,
            farmer_id=current_farmer.id,
            report_id=req.report_id,
            live=req.live,
        )
        results.append(messaging_service._serialize_log(wa_log))

    if ch in ("sms", "both"):
        sms_log = await messaging_service.dispatch_sms(
            db=db,
            phone_number=digits10,
            message_text=msg_text,
            config=cfg,
            farmer_id=current_farmer.id,
            report_id=req.report_id,
            live=req.live,
        )
        results.append(messaging_service._serialize_log(sms_log))

    if not results:
        raise HTTPException(status_code=400, detail="channel must be 'whatsapp', 'sms', or 'both'.")

    return {"sent": results, "phone_number": digits10, "message_text": msg_text}


@router.get("/logs")
async def list_notification_logs(
    farmer_id: Optional[str] = Query(None),
    channel: Optional[str] = Query(None),
    limit: int = Query(40, ge=1, le=200),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    assert_same_farmer(current_farmer, farmer_id)
    query = select(NotificationLog).where(NotificationLog.farmer_id == current_farmer.id)
    if channel and channel != "all":
        query = query.where(NotificationLog.channel == channel.lower())
    query = query.order_by(NotificationLog.created_at.desc()).limit(limit)

    rows = (await db.execute(query)).scalars().all()
    return [messaging_service._serialize_log(r) for r in rows]


@router.post("/mark-read")
async def mark_notifications_read(
    req: MarkReadRequest,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    assert_same_farmer(current_farmer, req.farmer_id)
    stmt = update(NotificationLog).where(NotificationLog.farmer_id == current_farmer.id).values(read=True)
    if req.log_id:
        await get_owned_notification_log(db, req.log_id, current_farmer)
        stmt = stmt.where(NotificationLog.id == req.log_id)
    await db.execute(stmt)
    await db.commit()
    return {"ok": True}


@router.delete("/logs")
async def clear_notification_logs(
    farmer_id: Optional[str] = Query(None),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    assert_same_farmer(current_farmer, farmer_id)
    stmt = delete(NotificationLog).where(NotificationLog.farmer_id == current_farmer.id)
    await db.execute(stmt)
    await db.commit()
    return {"cleared": True}


@router.get("/whatsapp/webhook")
async def verify_meta_whatsapp_webhook(
    hub_mode: Optional[str] = Query(None, alias="hub.mode"),
    hub_verify_token: Optional[str] = Query(None, alias="hub.verify_token"),
    hub_challenge: Optional[str] = Query(None, alias="hub.challenge"),
    db: AsyncSession = Depends(get_db),
):
    """Official Meta WhatsApp Cloud API Webhook verification handshake."""
    cfg = await messaging_service.get_or_create_config(db, "global")
    expected_token = cfg.meta_verify_token or "agrovision-verify-2026"
    if hub_mode == "subscribe" and hub_verify_token == expected_token and hub_challenge:
        return PlainTextResponse(content=hub_challenge, status_code=200)
    raise HTTPException(status_code=403, detail="Invalid Meta webhook verification token.")


@router.post("/whatsapp/webhook")
async def receive_whatsapp_or_sms_webhook(request: Request, db: AsyncSession = Depends(get_db)):
    """
    Receives real inbound webhooks from Meta WhatsApp Cloud API OR generic Android SMS Gateways
    (e.g., TextBee / HTTP SMS Gateway / Traccar).
    """
    try:
        payload = await request.json()
    except Exception:
        raise HTTPException(status_code=400, detail="Invalid JSON webhook payload.")

    processed = []

    # 1. Meta WhatsApp Cloud API Webhook schema
    if isinstance(payload, dict) and payload.get("object") == "whatsapp_business_account":
        for entry in payload.get("entry", []):
            for change in entry.get("changes", []):
                val = change.get("value", {})
                for msg in val.get("messages", []):
                    sender = msg.get("from", "9382657200")
                    body = (msg.get("text") or {}).get("body") or msg.get("button", {}).get("text") or ""
                    if body:
                        res = await messaging_service.process_inbound_message(
                            db=db, channel="whatsapp", from_phone=sender, message_text=body, live_reply=True
                        )
                        processed.append(res)
        return {"status": "ok", "processed": len(processed), "events": processed}

    # 2. Generic JSON webhook ({from / sender / phone, message / text / body, channel})
    sender = payload.get("from") or payload.get("sender") or payload.get("phone") or "9382657200"
    body = payload.get("message") or payload.get("text") or payload.get("body") or ""
    ch = payload.get("channel") or ("sms" if payload.get("event") == "MESSAGE_RECEIVED" else "whatsapp")
    if not body:
        return {"status": "ignored", "reason": "No text body found"}

    res = await messaging_service.process_inbound_message(
        db=db,
        channel=ch,
        from_phone=str(sender),
        message_text=str(body),
        farmer_id=None,
        live_reply=True,
    )
    return {"status": "ok", "processed": 1, "event": res}


@router.post("/inbound/simulate")
async def simulate_inbound_notification(
    req: SimulateInboundRequest,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """Simulates receiving an incoming farmer reply strictly scoped to the authenticated farmer."""
    assert_same_farmer(current_farmer, req.farmer_id)
    res = await messaging_service.process_inbound_message(
        db=db,
        channel=req.channel,
        from_phone=req.phone_number,
        message_text=req.message_text,
        farmer_id=current_farmer.id,
        live_reply=req.live_reply,
    )
    return res


@router.get("/stream")
async def notifications_sse_stream(
    farmer_id: Optional[str] = Query(None),
    token: Optional[str] = Query(None),
    authorization: Optional[str] = Header(None),
    db: AsyncSession = Depends(get_db),
):
    """Authenticated Server-Sent Events stream strictly scoped to the token owner's farmer_id."""
    verified_fid = verify_auth_token(authorization) if authorization else verify_raw_token(token)
    current_farmer = await load_verified_farmer(db, verified_fid)
    assert_same_farmer(current_farmer, farmer_id)
    queue = broadcaster.subscribe(current_farmer.id)

    async def event_generator():
        try:
            yield f"data: {json.dumps({'type': 'connected', 'farmer_id': current_farmer.id})}\n\n"
            while True:
                try:
                    event = await asyncio.wait_for(queue.get(), timeout=20.0)
                    yield f"data: {json.dumps(event)}\n\n"
                except asyncio.TimeoutError:
                    yield ": keepalive\n\n"
        except asyncio.CancelledError:
            pass
        finally:
            broadcaster.unsubscribe(queue)

    return StreamingResponse(event_generator(), media_type="text/event-stream")


@router.get("/hourly-digest/status")
async def get_hourly_digest_status(
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """Returns status of the automated hourly WhatsApp field briefing."""
    cfg = await messaging_service.get_or_create_config(db, current_farmer.id)
    st = messaging_service.get_hourly_digest_status()
    st["enabled"] = bool(cfg.notify_on_weather_alert)
    return st


@router.post("/hourly-digest/run")
async def trigger_hourly_digest(
    force: bool = Query(False),
    current_farmer: Farmer = Depends(require_current_farmer),
):
    """Runs this hour's WhatsApp briefing immediately (idempotent unless force=true)."""
    return await messaging_service.run_hourly_automated_notifications(force=force)


@router.get("/daily-digest/status")
async def get_daily_digest_status(
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """Alias returning hourly automated notification status for backward compatibility."""
    return await get_hourly_digest_status(current_farmer=current_farmer, db=db)


@router.post("/daily-digest/run")
async def trigger_daily_digest(
    force: bool = Query(False),
    current_farmer: Farmer = Depends(require_current_farmer),
):
    """Alias running hourly automated notification dispatch for backward compatibility."""
    return await messaging_service.run_hourly_automated_notifications(force=force)
