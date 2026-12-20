import asyncio
import json
import logging
import os
import re
import socket
from datetime import datetime, timedelta, timezone
from typing import Any, Dict, List, Optional, Tuple
from urllib.parse import quote

import httpx
from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from app.config import PREDICTIONS_DIR, WA_BRIDGE_URL, FIXED_SENDER_PHONE, DEFAULT_RECIPIENT_PHONE
from app.models.farmer import Farm, Farmer
from app.models.notification import NotificationChannelConfig, NotificationLog
from app.services.voice_chat_service import voice_chat_service
from app.services.weather_service import weather_service

logger = logging.getLogger("agrovision.messaging")


def normalize_indian_phone(phone: Optional[str]) -> Tuple[str, str, str]:
    """
    Normalizes any Indian mobile input (e.g. '9382657200', '+91 93826 57200')
    into (digits10, e164_plus91, wa_91digits).
    """
    cleaned = re.sub(r"[^\d]", "", str(phone or ""))
    if len(cleaned) >= 10:
        digits10 = cleaned[-10:]
    elif cleaned:
        digits10 = cleaned
    else:
        digits10 = "9382657200"
    return digits10, f"+91{digits10}", f"91{digits10}"


class NotificationBroadcaster:
    """In-memory Server-Sent Events pub/sub for real-time incoming & outgoing notifications."""

    def __init__(self):
        self._subscribers: List[Tuple[Optional[str], asyncio.Queue]] = []

    def subscribe(self, farmer_id: Optional[str] = None) -> asyncio.Queue:
        q: asyncio.Queue = asyncio.Queue(maxsize=50)
        self._subscribers.append((farmer_id, q))
        return q

    def unsubscribe(self, q: asyncio.Queue):
        self._subscribers = [(fid, sub) for fid, sub in self._subscribers if sub is not q]

    async def publish(self, event: Dict[str, Any]):
        target_farmer = event.get("farmer_id")
        stale = []
        for fid, q in self._subscribers:
            if fid and target_farmer and fid != target_farmer:
                continue
            try:
                q.put_nowait(event)
            except asyncio.QueueFull:
                stale.append(q)
            except Exception:
                stale.append(q)
        for q in stale:
            self.unsubscribe(q)


broadcaster = NotificationBroadcaster()


class MessagingService:
    async def get_or_create_config(
        self, db: AsyncSession, farmer_id: Optional[str] = None
    ) -> NotificationChannelConfig:
        key = farmer_id or "global"
        res = await db.execute(
            select(NotificationChannelConfig).where(NotificationChannelConfig.farmer_id == key)
        )
        cfg = res.scalar_one_or_none()
        if cfg:
            return cfg

        # Fixed generator number is 9046249846; default recipient is 9382657200
        sender_phone = normalize_indian_phone(FIXED_SENDER_PHONE)[0]
        default_phone = normalize_indian_phone(DEFAULT_RECIPIENT_PHONE)[0]

        cfg = NotificationChannelConfig(
            farmer_id=key,
            sender_phone=sender_phone,
            test_phone=default_phone,
            whatsapp_provider=os.getenv("WHATSAPP_PROVIDER", "local_qr"),
            callmebot_apikey=os.getenv("CALLMEBOT_APIKEY") or None,
            meta_phone_number_id=os.getenv("META_WA_PHONE_NUMBER_ID") or None,
            meta_access_token=os.getenv("META_WA_ACCESS_TOKEN") or None,
            meta_verify_token=os.getenv("META_WA_VERIFY_TOKEN") or "agrovision-verify-2026",
            android_gateway_url=os.getenv("ANDROID_SMS_GATEWAY_URL") or None,
            android_gateway_key=os.getenv("ANDROID_SMS_GATEWAY_KEY") or None,
            fast2sms_apikey=os.getenv("FAST2SMS_API_KEY") or None,
        )
        db.add(cfg)
        await db.commit()
        await db.refresh(cfg)
        return cfg

    def _serialize_log(self, log: NotificationLog) -> Dict[str, Any]:
        detail = {}
        if log.provider_detail:
            try:
                detail = json.loads(log.provider_detail)
            except Exception:
                detail = {"raw": log.provider_detail}
        return {
            "id": log.id,
            "farmer_id": log.farmer_id,
            "report_id": log.report_id,
            "channel": log.channel,
            "direction": log.direction,
            "provider": log.provider,
            "phone_number": log.phone_number,
            "message_text": log.message_text,
            "status": log.status,
            "detail": detail,
            "read": bool(log.read),
            "created_at": (log.created_at or datetime.now(timezone.utc)).isoformat(),
        }

    def get_local_lan_ip(self) -> str:
        try:
            s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            s.connect(("8.8.8.8", 80))
            ip = s.getsockname()[0]
            s.close()
            return ip
        except Exception:
            return "127.0.0.1"

    async def get_wa_bridge_status(self) -> Dict[str, Any]:
        try:
            async with httpx.AsyncClient(timeout=2.5, trust_env=False) as client:
                resp = await client.get(f"{WA_BRIDGE_URL}/status")
            if resp.status_code == 200:
                return resp.json()
        except Exception as exc:
            return {"status": "offline", "error": str(exc)}
        return {"status": "offline"}

    async def connect_wa_bridge(self) -> Dict[str, Any]:
        try:
            async with httpx.AsyncClient(timeout=4.0, trust_env=False) as client:
                resp = await client.post(f"{WA_BRIDGE_URL}/connect")
            if resp.status_code == 200:
                return resp.json()
        except Exception as exc:
            return {"status": "offline", "error": str(exc)}
        return {"status": "offline"}

    async def logout_wa_bridge(self) -> Dict[str, Any]:
        try:
            async with httpx.AsyncClient(timeout=4.0, trust_env=False) as client:
                resp = await client.post(f"{WA_BRIDGE_URL}/logout")
            if resp.status_code == 200:
                return resp.json()
        except Exception as exc:
            return {"ok": False, "error": str(exc)}
        return {"ok": False}

    async def request_wa_pairing_code(self, phone_number: Optional[str] = None) -> Dict[str, Any]:
        sender10 = normalize_indian_phone(phone_number or FIXED_SENDER_PHONE)[0]
        try:
            async with httpx.AsyncClient(timeout=8.0, trust_env=False) as client:
                resp = await client.post(
                    f"{WA_BRIDGE_URL}/pairing-code",
                    json={"phone": f"91{sender10}"},
                )
            if resp.status_code == 200:
                return resp.json()
            return resp.json() if resp.headers.get("content-type", "").startswith("application/json") else {"ok": False, "error": resp.text}
        except Exception as exc:
            return {"ok": False, "error": str(exc)}

    def _format_outgoing_message(self, message_text: str, cfg: NotificationChannelConfig) -> Tuple[str, str]:
        sender_num = normalize_indian_phone(cfg.sender_phone or FIXED_SENDER_PHONE)[0]
        formatted_msg = message_text.strip()
        if sender_num not in formatted_msg:
            formatted_msg = f"{formatted_msg}\n— Sent from AGROVISION (+91 {sender_num})"
        return sender_num, formatted_msg

    async def dispatch_whatsapp(
        self,
        db: AsyncSession,
        phone_number: str,
        message_text: str,
        config: Optional[NotificationChannelConfig] = None,
        farmer_id: Optional[str] = None,
        report_id: Optional[str] = None,
        live: bool = True,
    ) -> NotificationLog:
        if os.getenv("AGROVISION_DRY_RUN_NOTIFS") == "1":
            live = False
        digits10, e164, wa_num = normalize_indian_phone(phone_number)
        cfg = config or await self.get_or_create_config(db, farmer_id)
        sender_num, formatted_msg = self._format_outgoing_message(message_text, cfg)
        wa_url = f"https://wa.me/{wa_num}?text={quote(formatted_msg)}"

        provider_used = cfg.whatsapp_provider or "local_qr"
        status = "SANDBOX_READY"
        detail: Dict[str, Any] = {
            "wa_url": wa_url,
            "sender_phone": sender_num,
            "e164": e164,
            "note": f"Generator +91 {sender_num} -> Recipient +91 {digits10}. Open Notification Bell to scan QR/pairing code for automatic delivery.",
        }

        if live and provider_used == "local_qr":
            try:
                async with httpx.AsyncClient(timeout=8.0, trust_env=False) as client:
                    resp = await client.post(
                        f"{WA_BRIDGE_URL}/send",
                        json={"phone": wa_num, "message": formatted_msg[:4096]},
                    )
                if resp.status_code == 200:
                    status = "DELIVERED"
                    detail = {"wa_url": wa_url, "sender_phone": sender_num, "gateway": f"WhatsApp Bridge (+91 {sender_num})", "response": resp.json()}
                else:
                    body = resp.json() if resp.headers.get("content-type", "").startswith("application/json") else {"error": resp.text}
                    status = "SANDBOX_READY"
                    detail = {
                        "wa_url": wa_url,
                        "sender_phone": sender_num,
                        "gateway": f"WhatsApp Bridge (+91 {sender_num})",
                        "bridge_status": body.get("status", "unpaired"),
                        "error": body.get("error", f"Link +91 {sender_num} via QR/Pairing Code in Notification Bell."),
                    }
            except Exception as exc:
                status = "SANDBOX_READY"
                detail = {"wa_url": wa_url, "sender_phone": sender_num, "gateway": f"WhatsApp Bridge (+91 {sender_num})", "error": f"Bridge offline ({exc}). Click wa.me link."}

        elif live and provider_used == "callmebot" and cfg.callmebot_apikey:
            url = (
                f"https://api.callmebot.com/whatsapp.php?"
                f"phone={quote(e164)}&text={quote(message_text[:1000])}&apikey={quote(cfg.callmebot_apikey.strip())}"
            )
            try:
                async with httpx.AsyncClient(timeout=8.0) as client:
                    resp = await client.get(url)
                body_preview = resp.text[:300]
                if resp.status_code == 200 and "error" not in body_preview.lower():
                    status = "DELIVERED"
                    detail = {"wa_url": wa_url, "gateway": "CallMeBot Free WhatsApp API", "response": body_preview}
                else:
                    status = "FAILED"
                    detail = {"wa_url": wa_url, "gateway": "CallMeBot Free WhatsApp API", "http_status": resp.status_code, "error": body_preview}
            except Exception as exc:
                status = "FAILED"
                detail = {"wa_url": wa_url, "gateway": "CallMeBot", "error": str(exc)}

        elif live and provider_used == "meta_cloud" and cfg.meta_phone_number_id and cfg.meta_access_token:
            graph_url = f"https://graph.facebook.com/v20.0/{cfg.meta_phone_number_id.strip()}/messages"
            headers = {
                "Authorization": f"Bearer {cfg.meta_access_token.strip()}",
                "Content-Type": "application/json",
            }
            payload = {
                "messaging_product": "whatsapp",
                "to": wa_num,
                "type": "text",
                "text": {"preview_url": False, "body": message_text[:4096]},
            }
            try:
                async with httpx.AsyncClient(timeout=8.0) as client:
                    resp = await client.post(graph_url, json=payload, headers=headers)
                if 200 <= resp.status_code < 300:
                    status = "DELIVERED"
                    detail = {"wa_url": wa_url, "gateway": "Meta WhatsApp Cloud API (Free Tier)", "response": resp.json()}
                else:
                    status = "FAILED"
                    detail = {"wa_url": wa_url, "gateway": "Meta WhatsApp Cloud API", "http_status": resp.status_code, "error": resp.text[:400]}
            except Exception as exc:
                status = "FAILED"
                detail = {"wa_url": wa_url, "gateway": "Meta WhatsApp Cloud API", "error": str(exc)}

        elif provider_used == "wa_link":
            status = "LINK_READY"
            detail = {"wa_url": wa_url, "gateway": "Instant WhatsApp Deep Link (Zero Setup)"}

        log = NotificationLog(
            farmer_id=farmer_id,
            report_id=report_id,
            channel="whatsapp",
            direction="outbound",
            provider=provider_used,
            phone_number=digits10,
            message_text=formatted_msg,
            status=status,
            provider_detail=json.dumps(detail),
            read=True,
            created_at=datetime.now(timezone.utc),
        )
        db.add(log)
        await db.flush()
        await db.commit()
        await db.refresh(log)
        await broadcaster.publish({"type": "notification", **self._serialize_log(log)})
        return log

    async def dispatch_sms(
        self,
        db: AsyncSession,
        phone_number: str,
        message_text: str,
        config: Optional[NotificationChannelConfig] = None,
        farmer_id: Optional[str] = None,
        report_id: Optional[str] = None,
        live: bool = True,
    ) -> NotificationLog:
        if os.getenv("AGROVISION_DRY_RUN_NOTIFS") == "1":
            live = False
        digits10, e164, _ = normalize_indian_phone(phone_number)
        cfg = config or await self.get_or_create_config(db, farmer_id)
        sender_num, formatted_msg = self._format_outgoing_message(message_text, cfg)
        sms_url = f"sms:{e164}?body={quote(formatted_msg[:160])}"
        provider_used = cfg.sms_provider or "android_gateway"
        status = "SANDBOX_READY"
        detail: Dict[str, Any] = {
            "sms_url": sms_url,
            "sender_phone": sender_num,
            "e164": e164,
            "note": f"Generator +91 {sender_num} -> Recipient +91 {digits10}. Connect Android HTTP SIM Gateway or SMS link inside Notification Bell.",
        }

        if live and provider_used == "android_gateway" and cfg.android_gateway_url:
            gw_url = cfg.android_gateway_url.strip()
            headers = {"Content-Type": "application/json"}
            if cfg.android_gateway_key:
                k = cfg.android_gateway_key.strip()
                headers["x-api-key"] = k
                headers["Authorization"] = f"Bearer {k}" if not k.lower().startswith("bearer ") else k
            # Payload fields compatible with TextBee, HTTP SMS Gateway & Traccar SMS Gateway
            payload = {
                "recipients": [e164],
                "to": e164,
                "phone": e164,
                "message": formatted_msg[:480],
                "text": formatted_msg[:480],
            }
            try:
                async with httpx.AsyncClient(timeout=8.0) as client:
                    resp = await client.post(gw_url, json=payload, headers=headers)
                if 200 <= resp.status_code < 300:
                    status = "DELIVERED"
                    detail = {"sms_url": sms_url, "sender_phone": sender_num, "gateway": "Android SIM HTTP Gateway", "response": resp.text[:300]}
                else:
                    status = "FAILED"
                    detail = {"sms_url": sms_url, "sender_phone": sender_num, "gateway": "Android SIM HTTP Gateway", "http_status": resp.status_code, "error": resp.text[:300]}
            except Exception as exc:
                status = "FAILED"
                detail = {"sms_url": sms_url, "sender_phone": sender_num, "gateway": "Android SIM HTTP Gateway", "error": str(exc)}

        elif live and provider_used == "textbelt_free":
            try:
                async with httpx.AsyncClient(timeout=8.0) as client:
                    resp = await client.post(
                        "https://textbelt.com/text",
                        data={"phone": e164, "message": formatted_msg[:320], "key": "textbelt"},
                    )
                res_json = resp.json() if resp.headers.get("content-type", "").startswith("application/json") else {"raw": resp.text}
                if resp.status_code == 200 and res_json.get("success") is True:
                    status = "DELIVERED"
                    detail = {"sms_url": sms_url, "sender_phone": sender_num, "gateway": "Textbelt Free Tier", "response": res_json}
                else:
                    status = "FAILED"
                    detail = {"sms_url": sms_url, "sender_phone": sender_num, "gateway": "Textbelt Free Tier", "response": res_json, "error": res_json.get("error", "Quota/Carrier limit")}
            except Exception as exc:
                status = "FAILED"
                detail = {"sms_url": sms_url, "sender_phone": sender_num, "gateway": "Textbelt Free Tier", "error": str(exc)}

        elif live and provider_used == "fast2sms" and (cfg.fast2sms_apikey or os.getenv("FAST2SMS_API_KEY")):
            fkey = (cfg.fast2sms_apikey or os.getenv("FAST2SMS_API_KEY") or "").strip()
            try:
                async with httpx.AsyncClient(timeout=8.0) as client:
                    resp = await client.post(
                        "https://www.fast2sms.com/dev/bulkV2",
                        json={"route": "q", "message": formatted_msg[:160], "language": "english", "flash": 0, "numbers": digits10},
                        headers={"authorization": fkey, "Content-Type": "application/json"},
                    )
                if resp.status_code == 200:
                    status = "DELIVERED"
                    detail = {"sms_url": sms_url, "sender_phone": sender_num, "gateway": "Fast2SMS", "response": resp.text[:300]}
                else:
                    status = "FAILED"
                    detail = {"sms_url": sms_url, "sender_phone": sender_num, "gateway": "Fast2SMS", "error": resp.text[:300]}
            except Exception as exc:
                status = "FAILED"
                detail = {"sms_url": sms_url, "sender_phone": sender_num, "gateway": "Fast2SMS", "error": str(exc)}

        elif provider_used == "sms_link":
            status = "LINK_READY"
            detail = {"sms_url": sms_url, "sender_phone": sender_num, "gateway": "Device SMS Composer URI (Zero Fee)"}

        log = NotificationLog(
            farmer_id=farmer_id,
            report_id=report_id,
            channel="sms",
            direction="outbound",
            provider=provider_used,
            phone_number=digits10,
            message_text=formatted_msg,
            status=status,
            provider_detail=json.dumps(detail),
            read=True,
            created_at=datetime.now(timezone.utc),
        )
        db.add(log)
        await db.flush()
        await db.commit()
        await db.refresh(log)
        await broadcaster.publish({"type": "notification", **self._serialize_log(log)})
        return log

    async def process_inbound_message(
        self,
        db: AsyncSession,
        channel: str,
        from_phone: str,
        message_text: str,
        farmer_id: Optional[str] = None,
        live_reply: bool = True,
    ) -> Dict[str, Any]:
        digits10, _, _ = normalize_indian_phone(from_phone)

        # Resolve matching farmer and primary farm context for tailored reply
        farmer_obj = None
        if farmer_id:
            f_res = await db.execute(select(Farmer).where(Farmer.id == farmer_id))
            farmer_obj = f_res.scalar_one_or_none()
        if not farmer_obj:
            f_res = await db.execute(select(Farmer).where(Farmer.phone == digits10).limit(1))
            farmer_obj = f_res.scalar_one_or_none()

        resolved_farmer_id = farmer_obj.id if farmer_obj else farmer_id
        lang = (farmer_obj.preferred_language if farmer_obj and farmer_obj.preferred_language else "en")

        farm_obj = None
        if resolved_farmer_id:
            fm_res = await db.execute(
                select(Farm).where(Farm.farmer_id == resolved_farmer_id).order_by(Farm.created_at.desc()).limit(1)
            )
            farm_obj = fm_res.scalar_one_or_none()

        cfg = await self.get_or_create_config(db, resolved_farmer_id)

        inbound_log = NotificationLog(
            farmer_id=resolved_farmer_id,
            channel=channel.lower(),
            direction="inbound",
            provider="webhook",
            phone_number=digits10,
            message_text=message_text.strip(),
            status="RECEIVED",
            provider_detail=json.dumps({"received_at": datetime.now(timezone.utc).isoformat()}),
            read=False,
            created_at=datetime.now(timezone.utc),
        )
        db.add(inbound_log)
        await db.flush()
        await db.commit()
        await db.refresh(inbound_log)
        await broadcaster.publish({"type": "inbound_alert", **self._serialize_log(inbound_log)})

        # Build personalized agronomic auto-reply (weather/spray/Kisan AI)
        reply_log = None
        if cfg.auto_reply_enabled:
            crop = farm_obj.current_crop if farm_obj else "Wheat"
            stage = farm_obj.crop_stage if farm_obj else "Vegetative"
            location = farm_obj.region if farm_obj and farm_obj.region else "India"
            lower_msg = message_text.lower()

            if any(k in lower_msg for k in ["weather", "mausam", "rain", "wind", "spray", "forecast", "sgi", "मौसम", "ਮੌਸਮ"]):
                lat = farm_obj.latitude if farm_obj and farm_obj.latitude is not None else 23.2324
                lon = farm_obj.longitude if farm_obj and farm_obj.longitude is not None else 87.8615
                fc = weather_service.get_live_forecast_and_diurnal(lat=lat, lon=lon, region=location)
                reply_text = (
                    f"[AGROVISION Live Alert - {crop} @ {location}]\n"
                    f"Temp: {fc['temperature']}°C | RH: {fc['humidity']}% | Wind: {fc['wind_speed_kmh']} km/h | SGI: {fc['sgi']}\n"
                    f"Spray Verdict: {fc['spray_window']}\n"
                    f"Source: {fc['source']}"
                )
            else:
                ai_res = voice_chat_service.generate_chat_reply(
                    message=message_text,
                    crop_type=crop,
                    crop_stage=stage,
                    location=location,
                    language=lang,
                )
                reply_text = f"[AGROVISION Kisan AI - {crop}]\n{ai_res['reply']}"

            # Only auto-fire live external Textbelt calls if explicitly intended & never waste 1/day quota automatically
            if channel.lower() == "whatsapp":
                reply_log = await self.dispatch_whatsapp(
                    db=db,
                    phone_number=digits10,
                    message_text=reply_text,
                    config=cfg,
                    farmer_id=resolved_farmer_id,
                    live=live_reply,
                )
            else:
                safe_sms_live = live_reply and cfg.sms_provider != "textbelt_free"
                reply_log = await self.dispatch_sms(
                    db=db,
                    phone_number=digits10,
                    message_text=reply_text,
                    config=cfg,
                    farmer_id=resolved_farmer_id,
                    live=safe_sms_live,
                )

        return {
            "inbound": self._serialize_log(inbound_log),
            "reply": self._serialize_log(reply_log) if reply_log else None,
        }

    def _daily_state_path(self):
        return PREDICTIONS_DIR / "daily_notifications_state.json"

    def _today_ist(self) -> Tuple[str, datetime]:
        now_utc = datetime.now(timezone.utc)
        now_ist = now_utc + timedelta(hours=5, minutes=30)
        today_ist_str = now_ist.date().isoformat()
        ist_midnight = datetime(now_ist.year, now_ist.month, now_ist.day, 0, 0, 0)
        ist_midnight_utc = (ist_midnight - timedelta(hours=5, minutes=30)).replace(tzinfo=timezone.utc)
        return today_ist_str, ist_midnight_utc

    def _current_ist_hour(self) -> Tuple[str, datetime]:
        now_utc = datetime.now(timezone.utc)
        now_ist = now_utc + timedelta(hours=5, minutes=30)
        hour_slot = now_ist.strftime("%Y-%m-%dT%H")
        ist_hour_start = datetime(now_ist.year, now_ist.month, now_ist.day, now_ist.hour, 0, 0)
        ist_hour_start_utc = (ist_hour_start - timedelta(hours=5, minutes=30)).replace(tzinfo=timezone.utc)
        return hour_slot, ist_hour_start_utc

    def get_hourly_digest_status(self) -> Dict[str, Any]:
        today_ist, _ = self._today_ist()
        hour_slot, _ = self._current_ist_hour()
        state_path = self._daily_state_path()
        state: Dict[str, Any] = {}
        if state_path.exists():
            try:
                state = json.loads(state_path.read_text(encoding="utf-8"))
            except Exception:
                state = {}
        sent_this_hour = state.get("last_sent_hour") == hour_slot
        return {
            "current_hour_ist": hour_slot,
            "last_sent_hour": state.get("last_sent_hour"),
            "sent_this_hour": sent_this_hour,
            "today_ist": today_ist,
            "last_sent_date": state.get("last_sent_date"),
            "sent_today": state.get("last_sent_date") == today_ist,
            "last_sent_at": state.get("last_sent_at"),
            "recipients_count": state.get("recipients_count", 0),
            "delivered_count": state.get("delivered_count", 0),
            "schedule": "Hourly (1x/hour, auto-synced with Open-Meteo & SGI models)",
        }

    def get_daily_digest_status(self) -> Dict[str, Any]:
        return self.get_hourly_digest_status()

    async def send_account_created_notification(
        self,
        db: AsyncSession,
        farmer: Farmer,
        farm_obj: Optional[Farm] = None,
    ) -> Optional[NotificationLog]:
        """Immediately sends an automated WhatsApp confirmation when a farmer creates/links an account."""
        raw_phone = str(getattr(farmer, "phone", "") or "").strip()
        digits = re.sub(r"[^\d]", "", raw_phone)
        if len(digits) < 10:
            return None
        phone10 = digits[-10:]

        cfg = await self.get_or_create_config(db, farmer.id)
        crop = farm_obj.current_crop if farm_obj and farm_obj.current_crop else "Wheat"
        parcel_name = farm_obj.farm_name if farm_obj and farm_obj.farm_name else "Primary Farm Parcel"
        region = farm_obj.region if farm_obj and farm_obj.region else "India"
        farmer_name = (farmer.name or "Farmer").strip()

        welcome_msg = (
            f"Welcome to AGROVISION, {farmer_name}!\n"
            f"Your farmer account (+91 {phone10}) is now active for {parcel_name} ({crop}, {region}).\n"
            f"Automated hourly WhatsApp field briefings (live weather, spray windows & SGI sporulation risk) are enabled for your number."
        )
        live = os.getenv("AGROVISION_DRY_RUN_NOTIFS") != "1"
        log = await self.dispatch_whatsapp(
            db=db,
            phone_number=phone10,
            message_text=welcome_msg,
            config=cfg,
            farmer_id=farmer.id,
            live=live,
        )
        try:
            detail_obj = json.loads(log.provider_detail or "{}")
        except Exception:
            detail_obj = {}
        detail_obj["event_type"] = "account_created"
        detail_obj["phone"] = phone10
        log.provider_detail = json.dumps(detail_obj)
        await db.commit()
        await db.refresh(log)
        return log

    async def run_hourly_automated_notifications(self, force: bool = False) -> Dict[str, Any]:
        """
        Automatically sends an hourly agronomic alert briefing via WhatsApp
        to active farmers with weather/hourly alerts enabled (never repeats same IST hour).
        """
        if os.getenv("AGROVISION_DRY_RUN_NOTIFS") == "1" and not force:
            return {"ran": False, "reason": "dry_run"}

        today_ist, _ = self._today_ist()
        hour_slot, hour_start_utc = self._current_ist_hour()
        state_path = self._daily_state_path()
        state: Dict[str, Any] = {}
        if state_path.exists():
            try:
                state = json.loads(state_path.read_text(encoding="utf-8"))
            except Exception:
                state = {}

        if not force and state.get("last_sent_hour") == hour_slot:
            return {"ran": False, "reason": "already_sent_this_hour", "hour": hour_slot, "date": today_ist}

        from app.database import AsyncSessionLocal
        from app.services.prediction_engine import prediction_engine

        async with AsyncSessionLocal() as db:
            global_cfg = await self.get_or_create_config(db, "global")
            if not force and not bool(global_cfg.notify_on_weather_alert):
                return {"ran": False, "reason": "paused_by_config", "hour": hour_slot, "date": today_ist}

            # Cross-check DB logs so cloud Postgres containers never double-send within the same IST hour
            if not force:
                recent_logs = (
                    await db.execute(
                        select(NotificationLog)
                        .where(
                            NotificationLog.direction == "outbound",
                            NotificationLog.created_at >= hour_start_utc,
                        )
                        .limit(50)
                    )
                ).scalars().all()
                for lg in recent_logs:
                    if lg.provider_detail and (
                        "hourly_automated_digest" in lg.provider_detail
                        or "daily_automated_digest" in lg.provider_detail
                    ):
                        return {"ran": False, "reason": "already_logged_this_hour", "hour": hour_slot, "date": today_ist}

            # Collect active recipients (farmer accounts + default demo recipient 9382657200)
            farmers = (await db.execute(select(Farmer))).scalars().all()
            targets_by_phone: Dict[str, Dict[str, Any]] = {}
            for fm in farmers:
                digits = re.sub(r"[^\d]", "", str(fm.phone or ""))
                if len(digits) < 10:
                    continue
                phone10 = digits[-10:]
                if phone10 in targets_by_phone:
                    continue
                fcfg = await self.get_or_create_config(db, fm.id)
                if not force and not bool(fcfg.notify_on_weather_alert):
                    continue
                farm_obj = (
                    await db.execute(
                        select(Farm).where(Farm.farmer_id == fm.id).order_by(Farm.created_at.desc()).limit(1)
                    )
                ).scalar_one_or_none()
                targets_by_phone[phone10] = {
                    "farmer_id": fm.id,
                    "farmer_name": fm.name or "Farmer",
                    "phone10": phone10,
                    "cfg": fcfg,
                    "farm": farm_obj,
                }

            fallback_phone = normalize_indian_phone(global_cfg.test_phone or DEFAULT_RECIPIENT_PHONE)[0]
            if fallback_phone not in targets_by_phone:
                targets_by_phone[fallback_phone] = {
                    "farmer_id": "global",
                    "farmer_name": "Adhayan Dam",
                    "phone10": fallback_phone,
                    "cfg": global_cfg,
                    "farm": None,
                }

            delivered = 0
            sent_logs: List[Dict[str, Any]] = []
            hour_label = hour_slot.replace("T", " ") + ":00 IST"
            for phone10, target in targets_by_phone.items():
                farm_obj = target["farm"]
                crop = farm_obj.current_crop if farm_obj and farm_obj.current_crop else "Wheat"
                parcel_name = farm_obj.farm_name if farm_obj and farm_obj.farm_name else "Bardhaman North Farm"
                location = farm_obj.region if farm_obj and farm_obj.region else "Bardhaman, West Bengal"
                lat = farm_obj.latitude if farm_obj and farm_obj.latitude is not None else 23.2324
                lon = farm_obj.longitude if farm_obj and farm_obj.longitude is not None else 87.8615
                fid_for_pred = farm_obj.id if farm_obj else "farm_wb_01"

                pred = await asyncio.to_thread(
                    prediction_engine.compute_or_update_parcel,
                    fid_for_pred,
                    lat,
                    lon,
                    crop,
                    farm_obj.sowing_date if farm_obj else None,
                    farm_obj.state if farm_obj else None,
                    farm_obj.district if farm_obj else None,
                    False,
                )
                cur = pred.get("current_prediction", {})
                phen = pred.get("phenology", {})
                fc = weather_service.get_live_forecast_and_diurnal(lat=lat, lon=lon, region=location)
                temp_c = cur.get("ambient_temp_c", fc.get("temperature", 24.5))
                rh_pct = cur.get("relative_humidity_pct", fc.get("humidity", 72))
                sgi_val = cur.get("sporulation_index", fc.get("sgi", 2.0))
                spray_win = cur.get("spray_window", fc.get("spray_window", "Favorable"))
                day_num = phen.get("days_elapsed", 42)
                stage_lbl = phen.get("stage_display", "Vegetative")

                digest_msg = (
                    f"AGROVISION Hourly Field Update ({hour_label})\n"
                    f"Farmer: {target['farmer_name']} | Parcel: {parcel_name} ({crop})\n"
                    f"Stage: {stage_lbl} (Day {day_num}) | Temp: {temp_c}°C | RH: {rh_pct}%\n"
                    f"Sporulation Risk: {sgi_val} SGI | Spray Window: {spray_win}\n"
                    f"Directive: Automated hourly microclimate check active."
                )

                log = await self.dispatch_whatsapp(
                    db=db,
                    phone_number=phone10,
                    message_text=digest_msg,
                    config=target["cfg"],
                    farmer_id=target["farmer_id"],
                    live=True,
                )
                try:
                    detail_obj = json.loads(log.provider_detail or "{}")
                except Exception:
                    detail_obj = {}
                detail_obj["event_type"] = "hourly_automated_digest"
                detail_obj["digest_date"] = today_ist
                detail_obj["digest_hour"] = hour_slot
                log.provider_detail = json.dumps(detail_obj)
                await db.commit()
                if log.status == "DELIVERED":
                    delivered += 1
                sent_logs.append(self._serialize_log(log))

        new_state = {
            "last_sent_hour": hour_slot,
            "last_sent_date": today_ist,
            "last_sent_at": datetime.now(timezone.utc).isoformat(),
            "recipients_count": len(targets_by_phone),
            "delivered_count": delivered,
        }
        try:
            state_path.write_text(json.dumps(new_state, indent=2), encoding="utf-8")
        except Exception as exc:
            logger.warning(f"Failed saving hourly notifications state: {exc}")

        logger.info(f"Hourly automated notifications completed for {hour_slot}: {delivered}/{len(targets_by_phone)} delivered.")
        return {"ran": True, "hour": hour_slot, "date": today_ist, "recipients": len(targets_by_phone), "delivered": delivered, "logs": sent_logs}

    async def run_daily_automated_notifications(self, force: bool = False) -> Dict[str, Any]:
        return await self.run_hourly_automated_notifications(force=force)


messaging_service = MessagingService()
