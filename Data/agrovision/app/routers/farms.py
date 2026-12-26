from fastapi import APIRouter, Depends, HTTPException, Query, status
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, update
from typing import List, Optional

from app.database import get_db
from app.models.farmer import Farmer, Farm
from app.models.report import DiseaseReport
from app.schemas.farmer import FarmCreate, FarmUpdate, FarmOut
from app.services.farmer_auth import assert_same_farmer, get_owned_farm, require_current_farmer

router = APIRouter(prefix="/api/farms", tags=["Farms & Farmer Profile"])

@router.post("", response_model=FarmOut)
async def create_or_register_farm(
    farm_in: FarmCreate,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    assert_same_farmer(
        current_farmer,
        farm_in.farmer_id,
        "Forbidden: cannot register a parcel under another farmer's account.",
    )
    farmer = current_farmer

    region_val = farm_in.region
    if (not region_val or region_val == "North Plains") and (farm_in.district or farm_in.state):
        region_val = ", ".join([p for p in [farm_in.district, farm_in.state] if p])

    farm = Farm(
        farmer_id=farmer.id,
        farm_name=farm_in.farm_name,
        latitude=farm_in.latitude,
        longitude=farm_in.longitude,
        region=region_val,
        state=farm_in.state,
        district=farm_in.district,
        acreage=farm_in.acreage if farm_in.acreage is not None else 2.0,
        current_crop=farm_in.current_crop,
        crop_stage=farm_in.crop_stage,
        soil_type=farm_in.soil_type,
        sowing_date=farm_in.sowing_date,
    )
    if not farmer.onboarded:
        farmer.onboarded = True
    db.add(farm)
    await db.commit()
    await db.refresh(farm)
    return farm

@router.get("", response_model=List[FarmOut])
async def list_farms(
    farmer_id: Optional[str] = Query(None, description="Optional farmer UUID filter (must match session user)"),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    assert_same_farmer(current_farmer, farmer_id)
    query = select(Farm).where(Farm.farmer_id == current_farmer.id).order_by(Farm.created_at.desc())
    result = await db.execute(query)
    return result.scalars().all()

@router.put("/{farm_id}", response_model=FarmOut)
async def update_farm(
    farm_id: str,
    farm_up: FarmUpdate,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    farm = await get_owned_farm(db, farm_id, current_farmer)
    for field, value in farm_up.model_dump(exclude_unset=True).items():
        setattr(farm, field, value)
    if (farm_up.district or farm_up.state) and not farm_up.region:
        farm.region = ", ".join([p for p in [farm.district, farm.state] if p])
    await db.commit()
    await db.refresh(farm)
    return farm

@router.delete("/{farm_id}")
async def delete_farm(
    farm_id: str,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    farm = await get_owned_farm(db, farm_id, current_farmer)
    await db.execute(
        update(DiseaseReport).where(DiseaseReport.farm_id == farm_id, DiseaseReport.farmer_id == current_farmer.id).values(farm_id=None)
    )
    await db.delete(farm)
    await db.commit()
    return {"deleted": True, "farm_id": farm_id}
