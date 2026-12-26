import uuid
from datetime import datetime, timezone
from sqlalchemy import Column, String, Boolean, Text, DateTime, Integer
from app.database import Base


def _notif_uuid():
    return str(uuid.uuid4())


class NotificationChannelConfig(Base):
    __tablename__ = "notification_configs"

    id = Column(String, primary_key=True, default=_notif_uuid)
    farmer_id = Column(String, unique=True, index=True, nullable=False)
    sender_phone = Column(String(20), default="9046249846")
    test_phone = Column(String(20), default="9382657200")

    # WhatsApp Free Gateways (Local QR Linked-Device / CallMeBot / Meta Cloud / Instant wa.me)
    whatsapp_enabled = Column(Boolean, default=True)
    whatsapp_provider = Column(String(32), default="local_qr")
    callmebot_apikey = Column(String(128), nullable=True)
    meta_phone_number_id = Column(String(128), nullable=True)
    meta_access_token = Column(String(512), nullable=True)
    meta_verify_token = Column(String(128), default="agrovision-verify-2026")

    # SMS Free Gateways (Android HTTP SIM Gateway / Textbelt 1-Free-Per-Day / Fast2SMS / Device sms:)
    sms_enabled = Column(Boolean, default=True)
    sms_provider = Column(String(32), default="android_gateway")
    android_gateway_url = Column(String(512), nullable=True)
    android_gateway_key = Column(String(256), nullable=True)
    fast2sms_apikey = Column(String(256), nullable=True)

    # Behavior flags
    auto_reply_enabled = Column(Boolean, default=True)
    notify_on_diagnosis = Column(Boolean, default=True)
    notify_on_weather_alert = Column(Boolean, default=True)
    channel_preferences_json = Column(Text, nullable=True)
    version = Column(Integer, nullable=False, default=1)
    updated_at = Column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc))


class NotificationLog(Base):
    __tablename__ = "notification_logs"

    id = Column(String, primary_key=True, default=_notif_uuid)
    farmer_id = Column(String, index=True, nullable=True)
    report_id = Column(String, nullable=True)
    channel = Column(String(24), nullable=False)  # whatsapp | sms | in_app
    direction = Column(String(16), default="outbound")  # outbound | inbound
    provider = Column(String(32), default="sandbox")
    phone_number = Column(String(24), nullable=False)
    message_text = Column(Text, nullable=False)
    status = Column(String(32), default="SANDBOX_READY")
    provider_detail = Column(Text, nullable=True)  # JSON string with API response / deep link
    read = Column(Boolean, default=False)
    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc))
