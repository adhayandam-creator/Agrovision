import uuid
from datetime import datetime, timezone
from sqlalchemy import Column, String, Float, DateTime, ForeignKey, Boolean, Integer, Text
from sqlalchemy.orm import relationship
from app.database import Base

def generate_uuid():
    return str(uuid.uuid4())

class Farmer(Base):
    __tablename__ = "farmers"

    id = Column(String, primary_key=True, default=generate_uuid)
    name = Column(String(100), nullable=False, default="Farmer")
    phone = Column(String(20), nullable=True, index=True)
    email = Column(String(255), nullable=True, index=True)
    firebase_uid = Column(String(128), nullable=True, unique=True, index=True)
    photo_url = Column(String(512), nullable=True)
    auth_provider = Column(String(32), default="phone")
    pin_hash = Column(String(256), nullable=True)
    failed_login_attempts = Column(Integer, default=0)
    locked_until = Column(DateTime, nullable=True)
    admin_locked = Column(Boolean, default=False)
    admin_lock_reason = Column(String(256), nullable=True)
    admin_lock_reason_i18n = Column(String, nullable=True)
    preferred_language = Column(String(20), default="en")
    onboarded = Column(Boolean, default=False)
    role = Column(String(32), nullable=False, default="farmer")
    preferences_json = Column(Text, nullable=True)
    version = Column(Integer, nullable=False, default=1)
    updated_at = Column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc))
    deleted_at = Column(DateTime(timezone=True), nullable=True, index=True)
    created_at = Column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc))

    farms = relationship("Farm", back_populates="farmer", cascade="all, delete-orphan")
    reports = relationship("DiseaseReport", back_populates="farmer")


class PhoneOtpChallenge(Base):
    __tablename__ = "phone_otp_challenges"

    id = Column(String, primary_key=True, default=generate_uuid)
    phone = Column(String(20), nullable=False, index=True)
    purpose = Column(String(24), nullable=False, default="login")
    otp_hash = Column(String(128), nullable=False)
    attempts = Column(Integer, default=0)
    verified = Column(Boolean, default=False)
    expires_at = Column(DateTime, nullable=False)
    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc))

class Farm(Base):
    __tablename__ = "farms"

    id = Column(String, primary_key=True, default=generate_uuid)
    farmer_id = Column(String, ForeignKey("farmers.id"), nullable=False)
    farm_name = Column(String(120), default="Primary Plot")
    latitude = Column(Float, nullable=True)
    longitude = Column(Float, nullable=True)
    region = Column(String(100), default="North Plains")
    state = Column(String(80), nullable=True)
    district = Column(String(80), nullable=True)
    acreage = Column(Float, default=2.0)
    current_crop = Column(String(50), default="Wheat")
    crop_stage = Column(String(50), default="Vegetative")
    soil_type = Column(String(50), default="Alluvial")
    sowing_date = Column(String(32), nullable=True)
    version = Column(Integer, nullable=False, default=1)
    updated_at = Column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc))
    deleted_at = Column(DateTime(timezone=True), nullable=True, index=True)
    created_at = Column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc), index=True)

    farmer = relationship("Farmer", back_populates="farms")
    reports = relationship("DiseaseReport", back_populates="farm")


class AdminMfaChallenge(Base):
    __tablename__ = "admin_mfa_challenges"

    id = Column(String, primary_key=True, default=generate_uuid)
    admin_id = Column(String(80), nullable=False, index=True)
    stage_token_jti = Column(String(64), nullable=False, index=True)
    otp_hash = Column(String(128), nullable=False)
    attempts = Column(Integer, default=0)
    used = Column(Boolean, default=False)
    expires_at = Column(DateTime, nullable=False)
    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc))


class AdminAuditLog(Base):
    __tablename__ = "admin_audit_logs"

    id = Column(String, primary_key=True, default=generate_uuid)
    event_type = Column(String(64), nullable=False, index=True)
    actor_label = Column(String(128), nullable=False)
    ip_address = Column(String(64), nullable=True)
    success = Column(Boolean, default=False)
    detail = Column(String(512), nullable=True)
    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc), index=True)


class FarmerUnblockRequest(Base):
    __tablename__ = "farmer_unblock_requests"

    id = Column(String, primary_key=True, default=generate_uuid)
    farmer_id = Column(String, ForeignKey("farmers.id"), nullable=False, index=True)
    farmer_name = Column(String(100), nullable=False, default="Farmer")
    phone = Column(String(20), nullable=True, index=True)
    language = Column(String(20), default="en")
    note = Column(String(500), nullable=True)
    audio_filename = Column(String(255), nullable=False)
    audio_mime = Column(String(64), default="audio/webm")
    duration_sec = Column(Integer, nullable=True)
    status = Column(String(24), default="PENDING", index=True)
    admin_note = Column(String(256), nullable=True)
    created_at = Column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc), index=True)
    reviewed_at = Column(DateTime(timezone=True), nullable=True)


class DataAuditLog(Base):
    """Append-only, admin-only, secret-free entity mutation audit log."""
    __tablename__ = "data_audit_logs"

    id = Column(String, primary_key=True, default=generate_uuid)
    actor_id = Column(String(128), nullable=False, index=True)
    actor_role = Column(String(32), nullable=False, default="farmer")
    actor_label = Column(String(128), nullable=False)
    entity_type = Column(String(64), nullable=False, index=True)
    entity_id = Column(String(128), nullable=False, index=True)
    action = Column(String(32), nullable=False, index=True)
    old_values_json = Column(Text, nullable=True)
    new_values_json = Column(Text, nullable=True)
    ip_address = Column(String(64), nullable=True)
    created_at = Column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc), index=True)
