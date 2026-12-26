from fastapi import APIRouter, Depends, Request
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select

from app.database import get_db
from app.models.farmer import Farmer
from app.models.feedback import FarmerFeedback
from app.schemas.feedback import FeedbackCreate, FeedbackOut
from app.services.data_management import publish_farmer_sync, record_data_audit, utc_now
from app.services.farmer_auth import get_owned_report, require_current_farmer

router = APIRouter(prefix="/api/feedback", tags=["Farmer Feedback & Confirmation Loop"])

@router.post("", response_model=FeedbackOut)
async def submit_feedback(
    fb_in: FeedbackCreate,
    request: Request,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """
    Farmer confirmation loop: Did the recommended agricultural solution work?
    Strictly verifies the authenticated farmer owns the report.
    """
    report = await get_owned_report(db, fb_in.report_id, current_farmer)
    old_status = report.status

    fb_res = await db.execute(select(FarmerFeedback).where(FarmerFeedback.report_id == fb_in.report_id))
    existing_fb = fb_res.scalar_one_or_none()
    old_outcome = existing_fb.outcome if existing_fb else None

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

    if fb_in.outcome in ["Yes", "Partially"]:
        report.status = "CONFIRMED"
    else:
        report.status = "UNRESOLVED"

    report.version = int(getattr(report, "version", 1) or 1) + 1
    report.updated_at = utc_now().replace(tzinfo=None)

    await record_data_audit(
        db,
        actor_id=current_farmer.id,
        actor_role=getattr(current_farmer, "role", "farmer") or "farmer",
        action="feedback",
        entity_type="disease_report",
        entity_id=report.id,
        target_farmer_id=current_farmer.id,
        old_values={"status": old_status, "outcome": old_outcome},
        new_values={"status": report.status, "outcome": fb_in.outcome, "version": report.version},
        summary=f"Farmer confirmation '{fb_in.outcome}' on report {report.id[:8]}",
        ip_address=request.client.host if request.client else None,
    )
    await db.commit()
    await db.refresh(feedback_obj)
    await publish_farmer_sync(
        current_farmer.id,
        entity="report",
        action="update",
        entity_id=report.id,
        version=int(report.version or 1),
    )
    return feedback_obj
