import os
import uuid
import json
import logging
from typing import List, Optional
from pathlib import Path

from fastapi import APIRouter, Depends, UploadFile, File, Form, HTTPException, Request, status
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select

from app.database import get_db
from app.config import UPLOADS_DIR
from app.models.farmer import Farmer
from app.models.report import DiseaseReport, ImageScan, Prediction, RiskAssessment, Advisory, SMSNotification
from app.schemas.predict import (
    DiagnosisReportOut,
    PredictionOut,
    RiskAssessmentOut,
    AdvisoryOut,
    ImageScanOut,
    TelemetryItem,
)
from app.services.vision_service import vision_ai_service
from app.services.weather_service import weather_service
from app.services.risk_service import predictive_risk_engine
from app.services.advisory_service import ai_advisory_engine
from app.services.voice_chat_service import voice_chat_service
from app.services.crops_service import crops_registry_service
from app.services.farmer_auth import (
    assert_same_farmer,
    build_signed_upload_url,
    get_owned_farm,
    require_current_farmer,
)
from app.services.sms_service import sms_service
from app.services.data_management import (
    check_report_scan_duplicates,
    compute_sha256_bytes,
    publish_farmer_sync,
    record_data_audit,
    utc_now,
)

logger = logging.getLogger("agrovision.routers.predict")
router = APIRouter(prefix="/api/predict", tags=["Diagnosis & Vision AI"])

ALLOWED_EXTENSIONS = {".jpg", ".jpeg", ".png", ".webp"}

@router.post("", response_model=DiagnosisReportOut)
async def analyze_crop(
    request: Request,
    files: List[UploadFile] = File(..., description="1 to 5 crop/leaf images"),
    crop_type: str = Form("Wheat"),
    crop_stage: str = Form("Vegetative"),
    latitude: Optional[float] = Form(None),
    longitude: Optional[float] = Form(None),
    farmer_symptoms: Optional[str] = Form(None),
    audio_transcript: Optional[str] = Form(None),
    current_n: Optional[float] = Form(None),
    current_p: Optional[float] = Form(None),
    current_k: Optional[float] = Form(None),
    current_ph: Optional[float] = Form(None),
    current_moisture: Optional[float] = Form(None),
    farmer_id: Optional[str] = Form(None),
    farm_id: Optional[str] = Form(None),
    language: str = Form("en"),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """
    Core AGROVISION Agricultural Intelligence endpoint:
    Combines Vision AI (SAHI) + Live/GIS Weather + Predictive Risk Engine + AI Advisory.
    Strictly scoped to the authenticated farmer and their owned parcel.
    """
    # 0. Authorization & Ownership Checks
    assert_same_farmer(
        current_farmer,
        farmer_id,
        "Forbidden: cannot create a diagnostic report under another farmer's account.",
    )
    if farm_id and farm_id.strip():
        await get_owned_farm(db, farm_id.strip(), current_farmer)
        farm_id = farm_id.strip()
    else:
        farm_id = None
    farmer_id = current_farmer.id

    # 1. Validation
    if not files:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="At least 1 crop image must be provided.",
        )
    if len(files) > 5:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Maximum 5 crop images allowed per submission.",
        )

    # 2. Save uploaded files
    saved_file_paths = []
    image_records = []
    seen_hashes = set()

    for upload in files:
        ext = Path(upload.filename).suffix.lower()
        if ext not in ALLOWED_EXTENSIONS:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail=f"Unsupported file extension '{ext}'. Allowed: JPEG, PNG, WebP.",
            )

        unique_name = f"{uuid.uuid4()}{ext}"
        target_path = UPLOADS_DIR / unique_name

        try:
            contents = await upload.read()
            if len(contents) < 512:
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST,
                    detail=f"Uploaded file '{upload.filename}' is empty or corrupt.",
                )
            file_sha = compute_sha256_bytes(contents)
            if file_sha in seen_hashes:
                continue
            seen_hashes.add(file_sha)
            with open(target_path, "wb") as f:
                f.write(contents)
            saved_file_paths.append(str(target_path))
            image_records.append((unique_name, upload.filename, file_sha))
        except HTTPException:
            raise
        except Exception as e:
            logger.error(f"Failed to save upload {upload.filename}: {e}")
            raise HTTPException(status_code=500, detail="Failed to save image file.")

    if not image_records:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="At least 1 valid crop image must be provided.",
        )

    dup_warnings = await check_report_scan_duplicates(
        db,
        farmer_id=farmer_id,
        farm_id=farm_id,
        crop=crop_type,
        file_sha256=image_records[0][2],
    )

    # 3. Vision AI Inference (SAHI Multi-slice & Multi-image Consensus)
    try:
        vision_result = vision_ai_service.predict_multi_images(saved_file_paths)
    except Exception as e:
        logger.error(f"Vision inference error: {e}", exc_info=True)
        raise HTTPException(
            status_code=500,
            detail=f"Vision AI inference failed: {str(e)}",
        )

    # 4. Extract symptoms from voice/text if provided
    combined_symptoms = farmer_symptoms or ""
    if audio_transcript:
        combined_symptoms = f"{combined_symptoms} {audio_transcript}".strip()

    # 5. Weather & Environmental Telemetry
    weather_info = weather_service.get_weather_for_location(
        lat=latitude, lon=longitude
    )

    # Ingest Crop Agronomic Telemetry from 104 Crops Registry
    crop_data = crops_registry_service.get_crop(crop_type) or {}
    rec_n = float(crop_data.get("ideal_n", 80.0))
    rec_p = float(crop_data.get("ideal_p", 45.0))
    rec_k = float(crop_data.get("ideal_k", 40.0))
    rec_ph = float(crop_data.get("optimal_ph", 6.5))
    rec_moisture = float(crop_data.get("irrigation_min_moisture", 50.0))
    optimal_temp = float(crop_data.get("optimal_temp_c", 26.0))
    optimal_humidity = float(crop_data.get("optimal_humidity_pct", 65.0))
    optimal_rainfall = float(crop_data.get("optimal_rainfall_mm", 100.0))

    # Current measured telemetry (from field sensor/farmer entry or realistic regional baseline)
    soil_n = float(current_n) if current_n is not None and current_n > 0 else round(rec_n * 0.88, 1)
    soil_p = float(current_p) if current_p is not None and current_p > 0 else round(rec_p * 0.84, 1)
    soil_k = float(current_k) if current_k is not None and current_k > 0 else round(rec_k * 1.05, 1)
    soil_ph = float(current_ph) if current_ph is not None and current_ph > 0 else float(weather_info.get("soil_ph", 6.7))
    soil_moisture = float(current_moisture) if current_moisture is not None and current_moisture > 0 else float(weather_info.get("soil_moisture", 48.0))

    live_temp = float(weather_info.get("temperature", 28.0))
    live_humidity = float(weather_info.get("humidity", 65.0))
    live_rainfall = float(weather_info.get("rainfall", 0.0))

    # Build Side-by-Side Telemetry Comparison Items
    telemetry_items: List[TelemetryItem] = []

    # 1. Nitrogen
    if soil_n < rec_n * 0.82:
        n_stat, n_lvl, n_adv = "Deficient", "danger", "Incorporate Urea or compost to support vegetative vigor."
    elif soil_n < rec_n * 0.95:
        n_stat, n_lvl, n_adv = "Slightly Low", "warning", "Top-dress with light nitrogen dose."
    elif soil_n > rec_n * 1.25:
        n_stat, n_lvl, n_adv = "Excessive", "warning", "Halt nitrogen; prevents leaf succulence that attracts pests."
    else:
        n_stat, n_lvl, n_adv = "Optimal", "good", "Nitrogen levels well-balanced for current crop stage."
    telemetry_items.append(TelemetryItem(parameter="Soil Nitrogen (N)", parameter_key="n", current_value=soil_n, recommended_value=rec_n, unit="kg/ha", status=n_stat, status_level=n_lvl, advice=n_adv))

    # 2. Phosphorus
    if soil_p < rec_p * 0.82:
        p_stat, p_lvl, p_adv = "Low", "warning", "Apply DAP or Single Super Phosphate (SSP) at root zone."
    elif soil_p > rec_p * 1.25:
        p_stat, p_lvl, p_adv = "High", "good", "Strong root development reserves available."
    else:
        p_stat, p_lvl, p_adv = "Optimal", "good", "Ideal phosphorus level for root and tiller establishment."
    telemetry_items.append(TelemetryItem(parameter="Soil Phosphorus (P)", parameter_key="p", current_value=soil_p, recommended_value=rec_p, unit="kg/ha", status=p_stat, status_level=p_lvl, advice=p_adv))

    # 3. Potassium
    if soil_k < rec_k * 0.82:
        k_stat, k_lvl, k_adv = "Deficient", "danger", "Apply MOP (Muriate of Potash) to boost disease tolerance."
    elif soil_k > rec_k * 1.25:
        k_stat, k_lvl, k_adv = "Abundant", "good", "Good stem strength and drought hardiness."
    else:
        k_stat, k_lvl, k_adv = "Optimal", "good", "Balanced potassium for cell wall turgidity."
    telemetry_items.append(TelemetryItem(parameter="Soil Potassium (K)", parameter_key="k", current_value=soil_k, recommended_value=rec_k, unit="kg/ha", status=k_stat, status_level=k_lvl, advice=k_adv))

    # 4. Soil pH
    if soil_ph < 6.0:
        ph_stat, ph_lvl, ph_adv = "Acidic", "warning", "Broadcast agricultural lime (CaCO3) to normalize root zone pH."
    elif soil_ph > 7.6:
        ph_stat, ph_lvl, ph_adv = "Alkaline", "warning", "Apply agricultural gypsum or acidifying organic amendments."
    else:
        ph_stat, ph_lvl, ph_adv = "Optimal", "good", "Optimal nutrient bioavailability range."
    telemetry_items.append(TelemetryItem(parameter="Soil pH", parameter_key="ph", current_value=soil_ph, recommended_value=rec_ph, unit="pH", status=ph_stat, status_level=ph_lvl, advice=ph_adv))

    # 5. Moisture
    if soil_moisture < 35.0:
        m_stat, m_lvl, m_adv = "Dry / Drought", "danger", "Schedule immediate irrigation; prevent wilting stress."
    elif soil_moisture > 75.0:
        m_stat, m_lvl, m_adv = "Waterlogged", "danger", "Improve trench drainage; prevents root hypoxia and rot."
    else:
        m_stat, m_lvl, m_adv = "Optimal", "good", "Field moisture is at healthy available water capacity."
    telemetry_items.append(TelemetryItem(parameter="Soil Moisture", parameter_key="moisture", current_value=soil_moisture, recommended_value=rec_moisture, unit="%", status=m_stat, status_level=m_lvl, advice=m_adv))

    # 6. Temperature
    if live_temp > 35.0:
        t_stat, t_lvl, t_adv = "Heat Stress", "danger", "Avoid mid-day spraying; irrigate in early mornings."
    elif live_temp < 12.0:
        t_stat, t_lvl, t_adv = "Cold Stress", "warning", "Slow chemical uptake; spray during sunlit hours."
    else:
        t_stat, t_lvl, t_adv = "Favorable", "good", "Normal growth and spray absorption temperature."
    telemetry_items.append(TelemetryItem(parameter="Temperature", parameter_key="temp", current_value=live_temp, recommended_value=optimal_temp, unit="°C", status=t_stat, status_level=t_lvl, advice=t_adv))

    # 7. Humidity
    if live_humidity > 80.0:
        h_stat, h_lvl, h_adv = "High (Pathogen Risk)", "warning", "High relative humidity accelerates fungal sporulation."
    elif live_humidity < 35.0:
        h_stat, h_lvl, h_adv = "Low (Evaporation)", "warning", "Fine spray droplets may evaporate before leaf contact."
    else:
        h_stat, h_lvl, h_adv = "Optimal", "good", "Favorable humidity for droplet retention and systemic uptake."
    telemetry_items.append(TelemetryItem(parameter="Relative Humidity", parameter_key="humidity", current_value=live_humidity, recommended_value=optimal_humidity, unit="%", status=h_stat, status_level=h_lvl, advice=h_adv))

    # 8. Rainfall
    if live_rainfall > 5.0:
        r_stat, r_lvl, r_adv = "Precipitation Alert", "warning", "Rain will wash off sprays. Delay chemical applications."
    else:
        r_stat, r_lvl, r_adv = "Clear / Dry", "good", "Dry foliage; excellent spray retention window."
    telemetry_items.append(TelemetryItem(parameter="Rainfall", parameter_key="rainfall", current_value=live_rainfall, recommended_value=optimal_rainfall, unit="mm", status=r_stat, status_level=r_lvl, advice=r_adv))


    # 6. Predictive Risk Engine
    risk_info = predictive_risk_engine.calculate_risk(
        crop_name=crop_type,
        crop_stage=crop_stage,
        vision_condition=vision_result["primary_condition"],
        vision_confidence=vision_result["confidence_percent"],
        weather=weather_info,
        farmer_symptoms=combined_symptoms,
    )

    # 7. AI Advisory Engine (Multilingual Audio Generation)
    advisory_info = ai_advisory_engine.generate_advisory(
        condition=vision_result["primary_condition"],
        crop_name=crop_type,
        crop_stage=crop_stage,
        risk_level=risk_info["risk_level"],
        weather=weather_info,
        is_low_confidence=vision_result["is_low_confidence"],
        language=language,
    )

    # 8. Bind report & SMS strictly to authenticated farmer
    farmer_obj = current_farmer
    farmer_name = farmer_obj.name or "Kisan Mitra"
    farmer_phone = farmer_obj.phone or "9382657200"

    # 9. Persist to SQLite Database
    now_naive = utc_now().replace(tzinfo=None)
    report = DiseaseReport(
        farm_id=farm_id,
        farmer_id=farmer_id,
        status="ANALYZED",
        crop_type=crop_type,
        crop_stage=crop_stage,
        latitude=latitude,
        longitude=longitude,
        farmer_symptoms=farmer_symptoms,
        audio_transcript=audio_transcript,
        version=1,
        created_at=now_naive,
        updated_at=now_naive,
    )
    db.add(report)
    await db.flush()  # Populates report.id

    # Add ImageScan records
    scan_outs = []
    for unique_name, orig_name, file_sha in image_records:
        scan = ImageScan(
            report_id=report.id,
            image_path=unique_name,
            original_filename=orig_name,
            file_sha256=file_sha,
        )
        db.add(scan)
        await db.flush()
        scan_outs.append(
            ImageScanOut(
                id=scan.id,
                image_url=build_signed_upload_url(current_farmer.id, unique_name),
                original_filename=orig_name,
                file_sha256=file_sha,
            )
        )

    # Add Prediction record
    pred = Prediction(
        report_id=report.id,
        primary_condition=vision_result["primary_condition"],
        confidence_percent=vision_result["confidence_percent"],
        severity=vision_result["severity"],
        is_low_confidence=vision_result["is_low_confidence"],
        all_probabilities=json.dumps(vision_result["all_probabilities"]),
    )
    db.add(pred)

    # Add RiskAssessment record with Soil NPK, pH & Moisture
    risk_record = RiskAssessment(
        report_id=report.id,
        risk_score=risk_info["risk_score"],
        risk_level=risk_info["risk_level"],
        temperature=risk_info.get("temperature"),
        humidity=risk_info.get("humidity"),
        rainfall=risk_info.get("rainfall"),
        soil_n=soil_n,
        soil_p=soil_p,
        soil_k=soil_k,
        soil_ph=soil_ph,
        soil_moisture=soil_moisture,
        contributing_factors=json.dumps(risk_info["contributing_factors"]),
    )
    db.add(risk_record)

    # Add Advisory record
    adv_record = Advisory(
        report_id=report.id,
        immediate_action=advisory_info["immediate_action"],
        organic_treatment=advisory_info.get("organic_treatment"),
        chemical_treatment=advisory_info.get("chemical_treatment"),
        dosage_and_application=advisory_info.get("dosage_and_application"),
        ipm_recommendations=advisory_info.get("ipm_recommendations"),
        spray_timing_window=advisory_info.get("spray_timing_window"),
        harvest_safety_interval_days=advisory_info.get("harvest_safety_interval_days", 7),
        monitoring_guide=advisory_info.get("monitoring_guide"),
    )
    db.add(adv_record)

    # 10. Generate & Dispatch SMS Notification
    sms_text = sms_service.compose_diagnosis_sms(
        farmer_name=farmer_name,
        phone_number=farmer_phone,
        crop_type=crop_type,
        crop_stage=crop_stage,
        condition_display_name=vision_result["condition_display_name"],
        confidence_percent=vision_result["confidence_percent"],
        severity=vision_result["severity"],
        chemical_treatment=advisory_info.get("chemical_treatment"),
        dosage=advisory_info.get("dosage_and_application"),
        organic_treatment=advisory_info.get("organic_treatment"),
        soil_n=soil_n,
        soil_p=soil_p,
        soil_k=soil_k,
        soil_ph=soil_ph,
        moisture=soil_moisture,
        rec_n=rec_n,
        rec_p=rec_p,
        rec_k=rec_k,
        rec_ph=rec_ph,
        rec_moisture=rec_moisture,
        temperature=live_temp,
        humidity=live_humidity,
        rainfall=live_rainfall,
        optimal_temp=optimal_temp,
        optimal_humidity=optimal_humidity,
        spray_window=advisory_info.get("spray_timing_window", "Normal morning window"),
        phi_days=advisory_info.get("harvest_safety_interval_days", 14),
    )
    await sms_service.dispatch_sms(
        db=db,
        report_id=report.id,
        farmer_id=farmer_id,
        phone_number=farmer_phone,
        message_text=sms_text,
    )

    await record_data_audit(
        db,
        actor_id=farmer_id,
        actor_role=getattr(current_farmer, "role", "farmer") or "farmer",
        action="create",
        entity_type="disease_report",
        entity_id=report.id,
        target_farmer_id=farmer_id,
        new_values={
            "crop_type": crop_type,
            "condition": vision_result["primary_condition"],
            "risk_score": risk_info["risk_score"],
            "farm_id": farm_id,
        },
        summary=f"Created Vision AI diagnosis {report.id[:8]} ({crop_type})",
        ip_address=request.client.host if request.client else None,
    )
    await db.commit()
    await db.refresh(report)
    await publish_farmer_sync(
        farmer_id,
        entity="report",
        action="create",
        entity_id=report.id,
        version=int(getattr(report, "version", 1) or 1),
    )

    # Trigger notification log & auto-dispatch to configured zero-cost gateways
    try:
        from app.services.messaging_service import messaging_service
        cfg = await messaging_service.get_or_create_config(db, farmer_id)
        target_phone = farmer_obj.phone if (farmer_obj and farmer_obj.phone) else (cfg.test_phone or farmer_phone)
        if cfg.notify_on_diagnosis and target_phone:
            short_alert = (
                f"🌾 AGROVISION Scan Report #{report.id[:8]}\n"
                f"Crop: {crop_type} ({crop_stage})\n"
                f"Diagnosis: {vision_result['condition_display_name']} ({vision_result['confidence_percent']:.1f}%)\n"
                f"Risk: {risk_info['risk_score']}/100 ({risk_info['risk_level']})\n"
                f"Action: {advisory_info['immediate_action']}"
            )
            if cfg.whatsapp_enabled:
                await messaging_service.dispatch_whatsapp(
                    db=db,
                    phone_number=target_phone,
                    message_text=short_alert,
                    config=cfg,
                    farmer_id=farmer_id,
                    report_id=report.id,
                    live=True,
                )
            if cfg.sms_enabled:
                safe_sms_live = cfg.sms_provider != "textbelt_free"
                await messaging_service.dispatch_sms(
                    db=db,
                    phone_number=target_phone,
                    message_text=short_alert[:320],
                    config=cfg,
                    farmer_id=farmer_id,
                    report_id=report.id,
                    live=safe_sms_live,
                )
    except Exception as exc:
        logger.warning(f"Post-diagnosis notification hook warning: {exc}")

    # 11. Format response payload
    return DiagnosisReportOut(
        report_id=report.id,
        status=report.status,
        crop_type=crop_type,
        crop_stage=crop_stage,
        latitude=latitude,
        longitude=longitude,
        farmer_symptoms=farmer_symptoms,
        audio_transcript=audio_transcript,
        images=scan_outs,
        prediction=PredictionOut(
            primary_condition=vision_result["primary_condition"],
            condition_display_name=vision_result["condition_display_name"],
            confidence_percent=vision_result["confidence_percent"],
            severity=vision_result["severity"],
            is_low_confidence=vision_result["is_low_confidence"],
            all_probabilities=vision_result["all_probabilities"],
            quality_warnings=vision_result.get("quality_warnings", []),
            is_ood_suspect=bool(vision_result.get("is_ood_suspect", False)),
            leaf_lesion_pct=vision_result.get("leaf_lesion_pct"),
            top_candidates=vision_result.get("top_candidates", []),
            needs_differential=bool(vision_result.get("needs_differential", False)),
        ),
        risk_assessment=RiskAssessmentOut(
            risk_score=risk_info["risk_score"],
            risk_level=risk_info["risk_level"],
            temperature=risk_info.get("temperature"),
            humidity=risk_info.get("humidity"),
            rainfall=risk_info.get("rainfall"),
            soil_n=soil_n,
            soil_p=soil_p,
            soil_k=soil_k,
            soil_ph=soil_ph,
            soil_moisture=soil_moisture,
            recommended_n=rec_n,
            recommended_p=rec_p,
            recommended_k=rec_k,
            recommended_ph=rec_ph,
            recommended_moisture=rec_moisture,
            contributing_factors=risk_info["contributing_factors"],
            telemetry_comparison=telemetry_items,
        ),
        advisory=AdvisoryOut(
            immediate_action=advisory_info["immediate_action"],
            organic_treatment=advisory_info.get("organic_treatment"),
            chemical_treatment=advisory_info.get("chemical_treatment"),
            dosage_and_application=advisory_info.get("dosage_and_application"),
            ipm_recommendations=advisory_info.get("ipm_recommendations"),
            spray_timing_window=advisory_info.get("spray_timing_window"),
            harvest_safety_interval_days=advisory_info.get("harvest_safety_interval_days", 7),
            monitoring_guide=advisory_info.get("monitoring_guide"),
            audio_readout_text=advisory_info.get("audio_readout_text"),
            audio_readout_by_lang=advisory_info.get("audio_readout_by_lang", {}),
        ),
        sms_dispatched=True,
        sms_text=sms_text,
        version=int(getattr(report, "version", 1) or 1),
        created_at=report.created_at,
        updated_at=getattr(report, "updated_at", None),
        duplicate_warnings=dup_warnings,
    )
