from fastapi import APIRouter, Depends, HTTPException, Query, status
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, update
from typing import List, Optional

from app.database import get_db
from app.models.farmer import Farmer, Farm
from app.models.report import DiseaseReport
from app.schemas.farmer import FarmCreate, FarmUpdate, FarmOut, FarmerCreate, FarmerOut

router = APIRouter(prefix="/api/farms", tags=["Farms & Farmer Profile"])

@router.post("", response_model=FarmOut)
async def create_or_register_farm(farm_in: FarmCreate, db: AsyncSession = Depends(get_db)):
    farmer = None
    if farm_in.farmer_id:
        result = await db.execute(select(Farmer).where(Farmer.id == farm_in.farmer_id))
        farmer = result.scalar_one_or_none()
        if not farmer:
            raise HTTPException(status_code=404, detail="Farmer not found.")
    if not farmer:
        result = await db.execute(select(Farmer).limit(1))
        farmer = result.scalar_one_or_none()
    if not farmer:
        farmer = Farmer(name="Primary Farmer", phone="9876543210", preferred_language="en", onboarded=True)
        db.add(farmer)
        await db.flush()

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
    farmer_id: Optional[str] = Query(None, description="Optional farmer UUID filter"),
    db: AsyncSession = Depends(get_db),
):
    query = select(Farm)
    if farmer_id:
        query = query.where(Farm.farmer_id == farmer_id)
    query = query.order_by(Farm.created_at.desc())
    result = await db.execute(query)
    farms = result.scalars().all()
    return farms

@router.put("/{farm_id}", response_model=FarmOut)
async def update_farm(farm_id: str, farm_up: FarmUpdate, db: AsyncSession = Depends(get_db)):
    res = await db.execute(select(Farm).where(Farm.id == farm_id))
    farm = res.scalar_one_or_none()
    if not farm:
        raise HTTPException(status_code=404, detail="Farm parcel not found.")
    for field, value in farm_up.model_dump(exclude_unset=True).items():
        setattr(farm, field, value)
    if (farm_up.district or farm_up.state) and not farm_up.region:
        farm.region = ", ".join([p for p in [farm.district, farm.state] if p])
    await db.commit()
    await db.refresh(farm)
    return farm

@router.delete("/{farm_id}")
async def delete_farm(farm_id: str, db: AsyncSession = Depends(get_db)):
    res = await db.execute(select(Farm).where(Farm.id == farm_id))
    farm = res.scalar_one_or_none()
    if not farm:
        raise HTTPException(status_code=404, detail="Farm parcel not found.")
    await db.execute(
        update(DiseaseReport).where(DiseaseReport.farm_id == farm_id).values(farm_id=None)
    )
    await db.delete(farm)
    await db.commit()
    return {"deleted": True, "farm_id": farm_id}
