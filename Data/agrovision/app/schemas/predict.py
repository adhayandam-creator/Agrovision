from pydantic import BaseModel, Field, field_serializer
from typing import Optional, List, Dict, Any
from datetime import datetime
from app.services.data_management import to_utc_iso

class PredictionOut(BaseModel):
    primary_condition: str
    condition_display_name: str
    confidence_percent: float
    severity: str
    is_low_confidence: bool
    all_probabilities: Dict[str, float]
    quality_warnings: List[str] = Field(default_factory=list)
    is_ood_suspect: bool = False
    leaf_lesion_pct: Optional[float] = None
    top_candidates: List[Dict[str, Any]] = Field(default_factory=list)
    needs_differential: bool = False

class TelemetryItem(BaseModel):
    parameter: str
    parameter_key: str
    current_value: float
    recommended_value: float
    unit: str
    status: str
    status_level: str  # "good", "warning", "danger"
    advice: str

class RiskAssessmentOut(BaseModel):
    risk_score: int
    risk_level: str
    temperature: Optional[float] = None
    humidity: Optional[float] = None
    rainfall: Optional[float] = None
    soil_n: Optional[float] = None
    soil_p: Optional[float] = None
    soil_k: Optional[float] = None
    soil_ph: Optional[float] = None
    soil_moisture: Optional[float] = None
    recommended_n: Optional[float] = None
    recommended_p: Optional[float] = None
    recommended_k: Optional[float] = None
    recommended_ph: Optional[float] = None
    recommended_moisture: Optional[float] = None
    contributing_factors: List[str] = []
    telemetry_comparison: List[TelemetryItem] = []


class AdvisoryOut(BaseModel):
    immediate_action: str
    organic_treatment: Optional[str] = None
    chemical_treatment: Optional[str] = None
    dosage_and_application: Optional[str] = None
    ipm_recommendations: Optional[str] = None
    spray_timing_window: Optional[str] = None
    harvest_safety_interval_days: int = 7
    monitoring_guide: Optional[str] = None
    audio_readout_text: Optional[str] = None
    audio_readout_by_lang: Dict[str, str] = Field(default_factory=dict)

class ImageScanOut(BaseModel):
    id: str
    image_url: str
    original_filename: Optional[str] = None
    file_sha256: Optional[str] = None

class DiagnosisReportOut(BaseModel):
    report_id: str
    status: str
    crop_type: str
    crop_stage: str
    latitude: Optional[float] = None
    longitude: Optional[float] = None
    farmer_symptoms: Optional[str] = None
    audio_transcript: Optional[str] = None
    images: List[ImageScanOut] = []
    prediction: PredictionOut
    risk_assessment: RiskAssessmentOut
    advisory: AdvisoryOut
    sms_dispatched: bool = True
    sms_text: Optional[str] = None
    version: int = 1
    created_at: datetime
    updated_at: Optional[datetime] = None
    deleted_at: Optional[datetime] = None
    duplicate_warnings: List[str] = Field(default_factory=list)

    @field_serializer("created_at", "updated_at", "deleted_at")
    def serialize_dt(self, dt: Optional[datetime]) -> Optional[str]:
        return to_utc_iso(dt)
