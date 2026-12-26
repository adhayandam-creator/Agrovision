from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select

from app.database import get_db
from app.models.farmer import Farmer
from app.models.report import DiseaseReport
from app.models.feedback import FarmerFeedback
from app.schemas.feedback import FeedbackCreate, FeedbackOut
from app.services.farmer_auth import get_owned_report, require_current_farmer

router = APIRouter(prefix="/api/feedback", tags=["Farmer Feedback & Confirmation Loop"])

@router.post("", response_model=FeedbackOut)
async def submit_feedback(
    fb_in: FeedbackCreate,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """
    Farmer confirmation loop: Did the recommended agricultural solution work?
    Strictly verifies the authenticated farmer owns the report.
    """
    report = await get_owned_report(db, fb_in.report_id, current_farmer)

    # Check if feedback already exists for this report
    fb_res = await db.execute(select(FarmerFeedback).where(FarmerFeedback.report_id == fb_in.report_id))
    existing_fb = fb_res.scalar_one_or_none()

    if existing_fb:
        existing_fb.outcome = fb_in.outcome
        existing_fb.comments = fb_in.comments
        feedback_obj = existing_fb
    else:
        feedback_obj = FarmerFeedback(
            report_id=fb_in.report_id,
            outcome=fb_in.outcome,
            comments=fb_in.comments,
        )
        db.add(feedback_obj)

    # Update report status
    if fb_in.outcome in ["Yes", "Partially"]:
        report.status = "CONFIRMED"
    else:
        report.status = "UNRESOLVED"

    await db.commit()
    await db.refresh(feedback_obj)
    return feedback_obj
