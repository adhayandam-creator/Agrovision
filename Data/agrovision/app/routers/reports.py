import json
from typing import List, Optional
from fastapi import APIRouter, Depends, HTTPException, Query, status
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select
from sqlalchemy.orm import selectinload

from app.database import get_db
from app.models.farmer import Farmer
from app.models.report import DiseaseReport, ImageScan, Prediction, RiskAssessment, Advisory
from app.schemas.predict import (
    DiagnosisReportOut,
    PredictionOut,
    RiskAssessmentOut,
    AdvisoryOut,
    ImageScanOut,
)
from app.services.farmer_auth import (
    assert_same_farmer,
    build_signed_upload_url,
    get_owned_farm,
    get_owned_report,
    require_current_farmer,
)

router = APIRouter(prefix="/api/reports", tags=["Disease Reports & History"])

@router.get("", response_model=List[DiagnosisReportOut])
async def list_recent_reports(
    limit: int = 15,
    farmer_id: Optional[str] = Query(None, description="Optional farmer_id (must match authenticated session)"),
    farm_id: Optional[str] = Query(None, description="Filter diagnostic reports by owned farm_id"),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """Fetches recent crop diagnosis reports strictly scoped to the authenticated farmer."""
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
        .where(DiseaseReport.farmer_id == current_farmer.id)
    )
    if farm_id:
        query = query.where(DiseaseReport.farm_id == farm_id)
    query = query.order_by(DiseaseReport.created_at.desc()).limit(limit)
    result = await db.execute(query)
    reports = result.scalars().all()

    output = []
    for r in reports:
        if not r.prediction or not r.risk_assessment or not r.advisory:
            continue

        images = [
            ImageScanOut(
                id=img.id,
                image_url=build_signed_upload_url(current_farmer.id, img.image_path),
                original_filename=img.original_filename,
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

        output.append(
            DiagnosisReportOut(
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
                created_at=r.created_at,
            )
        )

    return output

@router.get("/{report_id}", response_model=DiagnosisReportOut)
async def get_report_detail(
    report_id: str,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    r = await get_owned_report(db, report_id, current_farmer, load_relations=True)

    images = [
        ImageScanOut(
            id=img.id,
            image_url=build_signed_upload_url(current_farmer.id, img.image_path),
            original_filename=img.original_filename,
        )
        for img in r.images
    ]

    probs = json.loads(r.prediction.all_probabilities) if r.prediction.all_probabilities else {}
    factors = json.loads(r.risk_assessment.contributing_factors) if r.risk_assessment.contributing_factors else []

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
        created_at=r.created_at,
    )
