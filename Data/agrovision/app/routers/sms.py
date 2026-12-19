from typing import List, Optional
from datetime import datetime
from fastapi import APIRouter, Depends, HTTPException, status
from pydantic import BaseModel
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select
from sqlalchemy.orm import selectinload

from app.database import get_db
from app.models.report import SMSNotification, DiseaseReport
from app.services.sms_service import sms_service
from app.services.messaging_service import messaging_service

router = APIRouter(prefix="/api/sms", tags=["SMS Telemetry & Notifications"])

class SMSOut(BaseModel):
    id: str
    report_id: Optional[str] = None
    phone_number: str
    message_text: str
    status: str
    sent_at: datetime

    class Config:
        from_attributes = True

class ResendSMSRequest(BaseModel):
    report_id: str
    phone_number: str

@router.get("", response_model=List[SMSOut])
async def list_recent_sms(limit: int = 10, db: AsyncSession = Depends(get_db)):
    """
    Retrieves recent SMS dispatches showing NPK, pH, and disease telemetry.
    """
    query = (
        select(SMSNotification)
        .order_by(SMSNotification.sent_at.desc())
        .limit(limit)
    )
    result = await db.execute(query)
    records = result.scalars().all()
    return records

@router.post("/send", response_model=SMSOut)
async def resend_sms(req: ResendSMSRequest, db: AsyncSession = Depends(get_db)):
    """
    Manually triggers or resends diagnosis SMS to a farmer's mobile number.
    """
    # Fetch report with relationships
    query = (
        select(DiseaseReport)
        .options(
            selectinload(DiseaseReport.prediction),
            selectinload(DiseaseReport.risk_assessment),
            selectinload(DiseaseReport.advisory),
        )
        .where(DiseaseReport.id == req.report_id)
    )
    result = await db.execute(query)
    report = result.scalar_one_or_none()

    if not report or not report.prediction or not report.risk_assessment or not report.advisory:
        raise HTTPException(status_code=404, detail="Diagnosis report not found or incomplete.")

    sms_text = sms_service.compose_diagnosis_sms(
        farmer_name="Kisan Mitra",
        phone_number=req.phone_number,
        crop_type=report.crop_type,
        crop_stage=report.crop_stage,
        condition_display_name=report.prediction.primary_condition.replace("_", " ").title(),
        confidence_percent=report.prediction.confidence_percent,
        severity=report.prediction.severity,
        chemical_treatment=report.advisory.chemical_treatment,
        dosage=report.advisory.dosage_and_application,
        organic_treatment=report.advisory.organic_treatment,
        soil_n=report.risk_assessment.soil_n or 80.0,
        soil_p=report.risk_assessment.soil_p or 45.0,
        soil_k=report.risk_assessment.soil_k or 40.0,
        soil_ph=report.risk_assessment.soil_ph or 6.5,
        moisture=report.risk_assessment.soil_moisture or 50.0,
        temperature=report.risk_assessment.temperature or 28.0,
        humidity=report.risk_assessment.humidity or 70.0,
        rainfall=report.risk_assessment.rainfall or 0.0,
        spray_window=report.advisory.spray_timing_window or "Morning spray window",
        phi_days=report.advisory.harvest_safety_interval_days or 14,
    )

    notification = await sms_service.dispatch_sms(
        db=db,
        report_id=report.id,
        farmer_id=report.farmer_id,
        phone_number=req.phone_number,
        message_text=sms_text,
    )
    await db.commit()
    await db.refresh(notification)

    # Also route through configured free SMS/WhatsApp gateway log (preserves non-charging fallback)
    try:
        cfg = await messaging_service.get_or_create_config(db, report.farmer_id)
        safe_live = cfg.sms_provider != "textbelt_free"
        await messaging_service.dispatch_sms(
            db=db,
            phone_number=req.phone_number,
            message_text=sms_text[:480],
            config=cfg,
            farmer_id=report.farmer_id,
            report_id=report.id,
            live=safe_live,
        )
    except Exception:
        pass

    return notification
