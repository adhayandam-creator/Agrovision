import uuid
from datetime import datetime, timezone
from sqlalchemy import Column, String, Float, Integer, Boolean, Text, DateTime, ForeignKey
from sqlalchemy.orm import relationship
from app.database import Base

def generate_uuid():
    return str(uuid.uuid4())

class DiseaseReport(Base):
    __tablename__ = "disease_reports"

    id = Column(String, primary_key=True, default=generate_uuid)
    farm_id = Column(String, ForeignKey("farms.id"), nullable=True)
    farmer_id = Column(String, ForeignKey("farmers.id"), nullable=True)
    status = Column(String(50), default="ANALYZED")  # CREATED, ANALYZED, CONFIRMED, RESOLVED
    crop_type = Column(String(50), default="Crop")
    crop_stage = Column(String(50), default="Vegetative")
    latitude = Column(Float, nullable=True)
    longitude = Column(Float, nullable=True)
    farmer_symptoms = Column(Text, nullable=True)
    audio_transcript = Column(Text, nullable=True)
    version = Column(Integer, nullable=False, default=1)
    updated_at = Column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc))
    deleted_at = Column(DateTime(timezone=True), nullable=True, index=True)
    created_at = Column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc), index=True)

    farm = relationship("Farm", back_populates="reports")
    farmer = relationship("Farmer", back_populates="reports")
    images = relationship("ImageScan", back_populates="report", cascade="all, delete-orphan")
    prediction = relationship("Prediction", uselist=False, back_populates="report", cascade="all, delete-orphan")
    risk_assessment = relationship("RiskAssessment", uselist=False, back_populates="report", cascade="all, delete-orphan")
    advisory = relationship("Advisory", uselist=False, back_populates="report", cascade="all, delete-orphan")
    feedback = relationship("FarmerFeedback", uselist=False, back_populates="report", cascade="all, delete-orphan")

class ImageScan(Base):
    __tablename__ = "image_scans"

    id = Column(String, primary_key=True, default=generate_uuid)
    report_id = Column(String, ForeignKey("disease_reports.id"), nullable=False)
    image_path = Column(String(255), nullable=False)
    original_filename = Column(String(255), nullable=True)
    file_sha256 = Column(String(64), nullable=True, index=True)
    created_at = Column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc))

    report = relationship("DiseaseReport", back_populates="images")

class Prediction(Base):
    __tablename__ = "predictions"

    id = Column(String, primary_key=True, default=generate_uuid)
    report_id = Column(String, ForeignKey("disease_reports.id"), nullable=False)
    primary_condition = Column(String(100), nullable=False)
    confidence_percent = Column(Float, nullable=False)
    severity = Column(String(50), default="Moderate")  # Low, Moderate, High, Critical
    is_low_confidence = Column(Boolean, default=False)
    all_probabilities = Column(Text, default="{}")  # JSON string

    report = relationship("DiseaseReport", back_populates="prediction")

class RiskAssessment(Base):
    __tablename__ = "risk_assessments"

    id = Column(String, primary_key=True, default=generate_uuid)
    report_id = Column(String, ForeignKey("disease_reports.id"), nullable=False)
    risk_score = Column(Integer, default=50)  # 0 to 100
    risk_level = Column(String(50), default="Moderate")  # Very Low, Low, Moderate, High, Very High
    temperature = Column(Float, nullable=True)
    humidity = Column(Float, nullable=True)
    rainfall = Column(Float, nullable=True)
    soil_n = Column(Float, nullable=True)
    soil_p = Column(Float, nullable=True)
    soil_k = Column(Float, nullable=True)
    soil_ph = Column(Float, nullable=True)
    soil_moisture = Column(Float, nullable=True)
    contributing_factors = Column(Text, default="[]")  # JSON list string

    report = relationship("DiseaseReport", back_populates="risk_assessment")

class Advisory(Base):
    __tablename__ = "advisories"

    id = Column(String, primary_key=True, default=generate_uuid)
    report_id = Column(String, ForeignKey("disease_reports.id"), nullable=False)
    immediate_action = Column(Text, nullable=False)
    organic_treatment = Column(Text, nullable=True)
    chemical_treatment = Column(Text, nullable=True)
    dosage_and_application = Column(Text, nullable=True)
    ipm_recommendations = Column(Text, nullable=True)
    spray_timing_window = Column(String(255), nullable=True)
    harvest_safety_interval_days = Column(Integer, default=7)
    monitoring_guide = Column(Text, nullable=True)

    report = relationship("DiseaseReport", back_populates="advisory")

class SMSNotification(Base):
    __tablename__ = "sms_notifications"

    id = Column(String, primary_key=True, default=generate_uuid)
    report_id = Column(String, ForeignKey("disease_reports.id"), nullable=True)
    farmer_id = Column(String, ForeignKey("farmers.id"), nullable=True)
    phone_number = Column(String(20), nullable=False)
    message_text = Column(Text, nullable=False)
    status = Column(String(50), default="SENT")  # SENT, DELIVERED, SIMULATED
    sent_at = Column(DateTime, default=lambda: datetime.now(timezone.utc))

    report = relationship("DiseaseReport")
