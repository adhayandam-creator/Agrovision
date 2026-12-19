from typing import List, Dict, Any, Optional
from fastapi import APIRouter, HTTPException, status
from pydantic import BaseModel

from app.services.crops_service import crops_registry_service

router = APIRouter(prefix="/api/crops", tags=["104 Crops & Agronomic Requirements"])

class CropSummaryOut(BaseModel):
    crop_name: str
    display_name: str
    ideal_n: float
    ideal_p: float
    ideal_k: float
    optimal_ph: float
    optimal_temp_c: float
    optimal_humidity_pct: float
    optimal_rainfall_mm: float
    fertilisers: Optional[str] = None
    common_disease: Optional[str] = None
    preventive_measure: Optional[str] = None
    critical_micronutrients: Optional[str] = None
    deficiency_symptoms: Optional[str] = None
    micronutrient_advisory: Optional[str] = None
    heat_stress_threshold_c: Optional[float] = None
    flood_risk_rainfall_mm: Optional[float] = None

@router.get("", response_model=List[CropSummaryOut])
async def list_all_crops():
    """
    Returns all 104 agricultural crops with their ideal NPK ratios,
    soil pH ranges, and environmental thresholds.
    """
    crops = crops_registry_service.list_all_crops()
    return crops

@router.get("/{crop_name}", response_model=CropSummaryOut)
async def get_crop_details(crop_name: str):
    """
    Retrieves complete agronomic requirements for a specific crop.
    """
    crop = crops_registry_service.get_crop(crop_name)
    if not crop:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Crop '{crop_name}' not found in agronomic registry.",
        )
    return crop
