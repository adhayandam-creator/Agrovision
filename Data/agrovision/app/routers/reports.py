import json
from datetime import timedelta
from typing import List, Optional

from fastapi import APIRouter, Depends, HTTPException, Query, Request, status
from sqlalchemy import and_, asc, desc, or_, select
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.orm import selectinload

from app.config import SOFT_DELETE_RECOVERY_DAYS
from app.database import get_db
from app.models.farmer import Farmer
from app.models.report import DiseaseReport
from app.schemas.predict import (
    AdvisoryOut,
    DiagnosisReportOut,
    ImageScanOut,
    PredictionOut,
    RiskAssessmentOut,
)
from app.services.data_management import (
    clamp_page_limit,
    decode_cursor,
    encode_cursor,
    parse_cursor_datetime,
    publish_farmer_sync,
    record_data_audit,
    to_utc_iso,
    utc_now,
)
from app.services.farmer_auth import (
    assert_same_farmer,
    build_signed_upload_url,
    get_owned_farm,
    get_owned_report,
    require_current_farmer,
)

router = APIRouter(prefix="/api/reports", tags=["Disease Reports & History"])

_REPORT_SORT_ALLOWLIST = {
    "created_at": DiseaseReport.created_at,
    "updated_at": DiseaseReport.updated_at,
    "crop_type": DiseaseReport.crop_type,
    "status": DiseaseReport.status,
}


def _serialize_report(r: DiseaseReport, farmer_id: str) -> Optional[DiagnosisReportOut]:
    if not r.prediction or not r.risk_assessment or not r.advisory:
        return None
    images = [
        ImageScanOut(
            id=img.id,
            image_url=build_signed_upload_url(farmer_id, img.image_path),
            original_filename=img.original_filename,
            file_sha256=getattr(img, "file_sha256", None),
        )
        for img in r.images
    ]
    probs = {}
    try:
        probs = json.loads(r.prediction.all_probabilities)
    except Exception:
        pass
    factors = []
    try:
        factors = json.loads(r.risk_assessment.contributing_factors)
    except Exception:
        pass
    return DiagnosisReportOut(
        report_id=r.id,
        status=r.status,
        crop_type=r.crop_type,
        crop_stage=r.crop_stage,
        latitude=r.latitude,
        longitude=r.longitude,
        farmer_symptoms=r.farmer_symptoms,
        audio_transcript=r.audio_transcript,
        images=images,
        prediction=PredictionOut(
            primary_condition=r.prediction.primary_condition,
            condition_display_name=r.prediction.primary_condition.replace("_", " ").title(),
            confidence_percent=r.prediction.confidence_percent,
            severity=r.prediction.severity,
            is_low_confidence=r.prediction.is_low_confidence,
            all_probabilities=probs,
        ),
        risk_assessment=RiskAssessmentOut(
            risk_score=r.risk_assessment.risk_score,
            risk_level=r.risk_assessment.risk_level,
            temperature=r.risk_assessment.temperature,
            humidity=r.risk_assessment.humidity,
            rainfall=r.risk_assessment.rainfall,
            soil_n=r.risk_assessment.soil_n,
            soil_p=r.risk_assessment.soil_p,
            soil_k=r.risk_assessment.soil_k,
            soil_ph=r.risk_assessment.soil_ph,
            soil_moisture=r.risk_assessment.soil_moisture,
            contributing_factors=factors,
        ),
        advisory=AdvisoryOut(
            immediate_action=r.advisory.immediate_action,
            organic_treatment=r.advisory.organic_treatment,
            chemical_treatment=r.advisory.chemical_treatment,
            dosage_and_application=r.advisory.dosage_and_application,
            ipm_recommendations=r.advisory.ipm_recommendations,
            spray_timing_window=r.advisory.spray_timing_window,
            harvest_safety_interval_days=r.advisory.harvest_safety_interval_days,
            monitoring_guide=r.advisory.monitoring_guide,
        ),
        version=int(getattr(r, "version", 1) or 1),
        created_at=r.created_at,
        updated_at=getattr(r, "updated_at", None),
        deleted_at=getattr(r, "deleted_at", None),
    )


@router.get("", response_model=List[DiagnosisReportOut])
async def list_recent_reports(
    limit: int = Query(15, ge=1, le=100),
    farmer_id: Optional[str] = Query(None, description="Optional farmer_id (must match authenticated session)"),
    farm_id: Optional[str] = Query(None, description="Filter diagnostic reports by owned farm_id"),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """Fetches recent active crop diagnosis reports strictly scoped to the authenticated farmer."""
    assert_same_farmer(current_farmer, farmer_id)
    if farm_id:
        await get_owned_farm(db, farm_id, current_farmer)

    query = (
        select(DiseaseReport)
        .options(
            selectinload(DiseaseReport.images),
            selectinload(DiseaseReport.prediction),
            selectinload(DiseaseReport.risk_assessment),
            selectinload(DiseaseReport.advisory),
        )
        .where(DiseaseReport.farmer_id == current_farmer.id, DiseaseReport.deleted_at.is_(None))
    )
    if farm_id:
        query = query.where(DiseaseReport.farm_id == farm_id)
    query = query.order_by(DiseaseReport.created_at.desc(), DiseaseReport.id.desc()).limit(clamp_page_limit(limit))
    result = await db.execute(query)
    reports = result.scalars().all()

    output: List[DiagnosisReportOut] = []
    for r in reports:
        serialized = _serialize_report(r, current_farmer.id)
        if serialized:
            output.append(serialized)
    return output


@router.get("/paged")
async def list_reports_paged(
    cursor: Optional[str] = Query(None),
    limit: Optional[int] = Query(None, ge=1, le=100),
    q: Optional[str] = Query(None, max_length=100),
    crop: Optional[str] = Query(None, max_length=80),
    status_filter: Optional[str] = Query(None, alias="status", max_length=40),
    farm_id: Optional[str] = Query(None),
    sort_by: str = Query("created_at"),
    sort_dir: str = Query("desc"),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """Cursor-paginated, full-dataset searchable & sortable diagnostic history for authenticated farmer."""
    if sort_by not in _REPORT_SORT_ALLOWLIST:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"Invalid sort_by field. Allowed: {', '.join(sorted(_REPORT_SORT_ALLOWLIST))}",
        )
    direction = sort_dir.strip().lower()
    if direction not in {"asc", "desc"}:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="sort_dir must be 'asc' or 'desc'.")

    if farm_id:
        await get_owned_farm(db, farm_id, current_farmer)

    page_limit = clamp_page_limit(limit)
    sort_col = _REPORT_SORT_ALLOWLIST[sort_by]

    query = (
        select(DiseaseReport)
        .options(
            selectinload(DiseaseReport.images),
            selectinload(DiseaseReport.prediction),
            selectinload(DiseaseReport.risk_assessment),
            selectinload(DiseaseReport.advisory),
        )
        .where(DiseaseReport.farmer_id == current_farmer.id, DiseaseReport.deleted_at.is_(None))
    )
    if farm_id:
        query = query.where(DiseaseReport.farm_id == farm_id)
    if crop and crop.strip():
        query = query.where(DiseaseReport.crop_type.ilike(crop.strip()))
    if status_filter and status_filter.strip():
        query = query.where(DiseaseReport.status == status_filter.strip().upper())
    if q and q.strip():
        like = f"%{q.strip()}%"
        query = query.where(
            or_(
                DiseaseReport.crop_type.ilike(like),
                DiseaseReport.farmer_symptoms.ilike(like),
                DiseaseReport.status.ilike(like),
                DiseaseReport.id.ilike(like),
            )
        )

    parsed = decode_cursor(cursor)
    if parsed:
        raw_val, last_id = parsed
        cmp_val = parse_cursor_datetime(raw_val) if sort_by in {"created_at", "updated_at"} else raw_val
        if direction == "desc":
            query = query.where(or_(sort_col < cmp_val, and_(sort_col == cmp_val, DiseaseReport.id < last_id)))
        else:
            query = query.where(or_(sort_col > cmp_val, and_(sort_col == cmp_val, DiseaseReport.id > last_id)))

    order_fn = desc if direction == "desc" else asc
    query = query.order_by(order_fn(sort_col), order_fn(DiseaseReport.id)).limit(page_limit + 1)
    rows = (await db.execute(query)).scalars().all()

    has_more = len(rows) > page_limit
    page_rows = rows[:page_limit]
    items = []
    for r in page_rows:
        s = _serialize_report(r, current_farmer.id)
        if s:
            items.append(s.model_dump())

    next_cursor = None
    if has_more and page_rows:
        last = page_rows[-1]
        next_cursor = encode_cursor(getattr(last, sort_by), last.id)

    return {
        "items": items,
        "next_cursor": next_cursor,
        "has_more": has_more,
        "limit": page_limit,
    }


@router.get("/trash", response_model=List[DiagnosisReportOut])
async def list_deleted_reports(
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """List soft-deleted diagnostic reports eligible for 30-day recovery."""
    cutoff = (utc_now() - timedelta(days=SOFT_DELETE_RECOVERY_DAYS)).replace(tzinfo=None)
    query = (
        select(DiseaseReport)
        .options(
            selectinload(DiseaseReport.images),
            selectinload(DiseaseReport.prediction),
            selectinload(DiseaseReport.risk_assessment),
            selectinload(DiseaseReport.advisory),
        )
        .where(
            DiseaseReport.farmer_id == current_farmer.id,
            DiseaseReport.deleted_at.is_not(None),
            DiseaseReport.deleted_at >= cutoff,
        )
        .order_by(DiseaseReport.deleted_at.desc())
    )
    rows = (await db.execute(query)).scalars().all()
    out: List[DiagnosisReportOut] = []
    for r in rows:
        s = _serialize_report(r, current_farmer.id)
        if s:
            out.append(s)
    return out


@router.post("/{report_id}/restore", response_model=DiagnosisReportOut)
async def restore_report(
    report_id: str,
    request: Request,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    r = await get_owned_report(db, report_id, current_farmer, load_relations=True, include_deleted=True)
    if r.deleted_at is not None:
        cutoff = (utc_now() - timedelta(days=SOFT_DELETE_RECOVERY_DAYS)).replace(tzinfo=None)
        if r.deleted_at < cutoff:
            raise HTTPException(status_code=status.HTTP_410_GONE, detail="Recovery window expired.")
        old_del = to_utc_iso(r.deleted_at)
        r.deleted_at = None
        r.version = int(getattr(r, "version", 1) or 1) + 1
        r.updated_at = utc_now().replace(tzinfo=None)
        await record_data_audit(
            db,
            actor_id=current_farmer.id,
            actor_role=getattr(current_farmer, "role", "farmer") or "farmer",
            action="restore",
            entity_type="disease_report",
            entity_id=r.id,
            target_farmer_id=current_farmer.id,
            old_values={"deleted_at": old_del},
            new_values={"deleted_at": None, "version": r.version},
            summary=f"Restored diagnostic report {r.id[:8]}",
            ip_address=request.client.host if request.client else None,
        )
        await db.commit()
        await db.refresh(r)
        await publish_farmer_sync(
            current_farmer.id,
            entity="report",
            action="restore",
            entity_id=r.id,
            version=int(r.version or 1),
        )
    s = _serialize_report(r, current_farmer.id)
    if not s:
        raise HTTPException(status_code=404, detail="Diagnostic report payload incomplete.")
    return s


@router.get("/{report_id}", response_model=DiagnosisReportOut)
async def get_report_detail(
    report_id: str,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    r = await get_owned_report(db, report_id, current_farmer, load_relations=True)
    s = _serialize_report(r, current_farmer.id)
    if not s:
        raise HTTPException(status_code=404, detail="Diagnostic report payload incomplete.")
    return s


@router.delete("/{report_id}")
async def soft_delete_report(
    report_id: str,
    request: Request,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    r = await get_owned_report(db, report_id, current_farmer)
    now = utc_now().replace(tzinfo=None)
    r.deleted_at = now
    r.version = int(getattr(r, "version", 1) or 1) + 1
    r.updated_at = now
    await record_data_audit(
        db,
        actor_id=current_farmer.id,
        actor_role=getattr(current_farmer, "role", "farmer") or "farmer",
        action="soft_delete",
        entity_type="disease_report",
        entity_id=r.id,
        target_farmer_id=current_farmer.id,
        old_values={"deleted_at": None},
        new_values={"deleted_at": to_utc_iso(now), "version": r.version},
        summary=f"Soft-deleted diagnostic report {r.id[:8]}",
        ip_address=request.client.host if request.client else None,
    )
    await db.commit()
    await publish_farmer_sync(
        current_farmer.id,
        entity="report",
        action="delete",
        entity_id=r.id,
        version=int(r.version or 1),
    )
    return {
        "deleted": True,
        "soft_deleted": True,
        "recoverable_days": SOFT_DELETE_RECOVERY_DAYS,
        "report_id": report_id,
    }
