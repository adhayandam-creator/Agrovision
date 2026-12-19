from pydantic import BaseModel, Field
from typing import Optional, List
from datetime import datetime

class FarmBase(BaseModel):
    farm_name: str = "My Farm"
    latitude: Optional[float] = None
    longitude: Optional[float] = None
    region: Optional[str] = "North Plains"
    state: Optional[str] = None
    district: Optional[str] = None
    acreage: Optional[float] = 2.0
    current_crop: str = "Wheat"
    crop_stage: str = "Vegetative"
    soil_type: Optional[str] = "Alluvial"
    sowing_date: Optional[str] = None

class FarmCreate(FarmBase):
    farmer_id: Optional[str] = None

class FarmUpdate(BaseModel):
    farm_name: Optional[str] = None
    latitude: Optional[float] = None
    longitude: Optional[float] = None
    region: Optional[str] = None
    state: Optional[str] = None
    district: Optional[str] = None
    acreage: Optional[float] = None
    current_crop: Optional[str] = None
    crop_stage: Optional[str] = None
    soil_type: Optional[str] = None
    sowing_date: Optional[str] = None

class FarmOut(FarmBase):
    id: str
    farmer_id: str
    created_at: datetime

    class Config:
        from_attributes = True

class FarmerBase(BaseModel):
    name: str = "Farmer"
    phone: Optional[str] = None
    email: Optional[str] = None
    firebase_uid: Optional[str] = None
    photo_url: Optional[str] = None
    auth_provider: Optional[str] = "phone"
    preferred_language: str = "en"
    onboarded: Optional[bool] = False

class FarmerCreate(FarmerBase):
    pass

class FarmerOut(FarmerBase):
    id: str
    created_at: datetime
    farms: List[FarmOut] = []

    class Config:
        from_attributes = True
