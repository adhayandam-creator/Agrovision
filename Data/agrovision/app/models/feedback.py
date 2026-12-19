import uuid
from datetime import datetime, timezone
from sqlalchemy import Column, String, Text, DateTime, ForeignKey
from sqlalchemy.orm import relationship
from app.database import Base

def generate_uuid():
    return str(uuid.uuid4())

class FarmerFeedback(Base):
    __tablename__ = "farmer_feedback"

    id = Column(String, primary_key=True, default=generate_uuid)
    report_id = Column(String, ForeignKey("disease_reports.id"), nullable=False)
    outcome = Column(String(50), nullable=False)  # Yes, Partially, No, Not sure
    comments = Column(Text, nullable=True)
    follow_up_image_path = Column(String(255), nullable=True)
    created_at = Column(DateTime, default=lambda: datetime.now(timezone.utc))

    report = relationship("DiseaseReport", back_populates="feedback")
