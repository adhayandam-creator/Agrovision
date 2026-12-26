from datetime import datetime
from typing import Any, Dict, List, Optional
from pydantic import BaseModel, Field, field_serializer, field_validator

from app.services.data_management import (
    ALLOWED_LANGUAGES,
    ALLOWED_LAYOUTS,
    ALLOWED_THEMES,
    parse_date_only,
    to_utc_iso,
)


def _validate_farm_name(val: Optional[str]) -> Optional[str]:
    if val is None:
        return None
    clean = val.strip()
    if len(clean) < 1 or len(clean) > 120:
        raise ValueError("Farm name must be between 1 and 120 characters.")
    return clean


def _validate_coord(val: Optional[float], low: float, high: float, label: str) -> Optional[float]:
    if val is None:
        return None
    if val < low or val > high:
        raise ValueError(f"{label} must be between {low} and {high}.")
    return float(val)


def _validate_acreage(val: Optional[float]) -> Optional[float]:
    if val is None:
        return None
    if val <= 0 or val > 100_000:
        raise ValueError("Acreage must be greater than 0 and at most 100,000 acres.")
    return float(val)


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

    @field_validator("farm_name")
    @classmethod
    def check_farm_name(cls, v: str) -> str:
        res = _validate_farm_name(v)
        assert res is not None
        return res

    @field_validator("current_crop")
    @classmethod
    def check_crop(cls, v: str) -> str:
        clean = (v or "").strip()
        if not clean or len(clean) > 80:
            raise ValueError("Current crop must be 1 to 80 characters.")
        return clean

    @field_validator("latitude")
    @classmethod
    def check_lat(cls, v: Optional[float]) -> Optional[float]:
        return _validate_coord(v, -90.0, 90.0, "Latitude")

    @field_validator("longitude")
    @classmethod
    def check_lng(cls, v: Optional[float]) -> Optional[float]:
        return _validate_coord(v, -180.0, 180.0, "Longitude")

    @field_validator("acreage")
    @classmethod
    def check_acreage(cls, v: Optional[float]) -> Optional[float]:
        return _validate_acreage(v)

    @field_validator("sowing_date")
    @classmethod
    def check_sowing_date(cls, v: Optional[str]) -> Optional[str]:
        return parse_date_only(v)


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
    version: Optional[int] = Field(default=None, ge=1)

    @field_validator("farm_name")
    @classmethod
    def check_farm_name(cls, v: Optional[str]) -> Optional[str]:
        return _validate_farm_name(v)

    @field_validator("latitude")
    @classmethod
    def check_lat(cls, v: Optional[float]) -> Optional[float]:
        return _validate_coord(v, -90.0, 90.0, "Latitude")

    @field_validator("longitude")
    @classmethod
    def check_lng(cls, v: Optional[float]) -> Optional[float]:
        return _validate_coord(v, -180.0, 180.0, "Longitude")

    @field_validator("acreage")
    @classmethod
    def check_acreage(cls, v: Optional[float]) -> Optional[float]:
        return _validate_acreage(v)

    @field_validator("sowing_date")
    @classmethod
    def check_sowing_date(cls, v: Optional[str]) -> Optional[str]:
        return parse_date_only(v)


class FarmOut(FarmBase):
    id: str
    farmer_id: str
    created_at: datetime
    updated_at: Optional[datetime] = None
    deleted_at: Optional[datetime] = None
    version: int = 1
    duplicate_warnings: List[str] = Field(default_factory=list)

    @field_serializer("created_at", "updated_at", "deleted_at")
    def serialize_dt(self, dt: Optional[datetime]) -> Optional[str]:
        return to_utc_iso(dt)

    class Config:
        from_attributes = True


class FarmerPreferencesOut(BaseModel):
    theme: str = "system"
    language: str = "en"
    layout: str = "comfortable"
    filters: Dict[str, Any] = Field(default_factory=dict)
    tutorial_completed: bool = False
    version: int = 1


class FarmerPreferencesUpdate(BaseModel):
    theme: Optional[str] = None
    language: Optional[str] = None
    layout: Optional[str] = None
    filters: Optional[Dict[str, Any]] = None
    tutorial_completed: Optional[bool] = None
    version: Optional[int] = Field(default=None, ge=1)

    @field_validator("theme")
    @classmethod
    def check_theme(cls, v: Optional[str]) -> Optional[str]:
        if v is None:
            return None
        c = v.strip().lower()
        if c not in ALLOWED_THEMES:
            raise ValueError(f"Theme must be one of: {', '.join(sorted(ALLOWED_THEMES))}")
        return c

    @field_validator("language")
    @classmethod
    def check_lang(cls, v: Optional[str]) -> Optional[str]:
        if v is None:
            return None
        c = v.strip().lower()
        if c not in ALLOWED_LANGUAGES:
            raise ValueError(f"Unsupported language code: {c}")
        return c

    @field_validator("layout")
    @classmethod
    def check_layout(cls, v: Optional[str]) -> Optional[str]:
        if v is None:
            return None
        c = v.strip().lower()
        if c not in ALLOWED_LAYOUTS:
            raise ValueError(f"Layout must be one of: {', '.join(sorted(ALLOWED_LAYOUTS))}")
        return c


class FarmerBase(BaseModel):
    name: str = "Farmer"
    phone: Optional[str] = None
    email: Optional[str] = None
    firebase_uid: Optional[str] = None
    photo_url: Optional[str] = None
    auth_provider: Optional[str] = "phone"
    preferred_language: str = "en"
    onboarded: Optional[bool] = False
    role: str = "farmer"


class FarmerCreate(FarmerBase):
    pass


class FarmerOut(FarmerBase):
    id: str
    created_at: datetime
    updated_at: Optional[datetime] = None
    version: int = 1
    preferences: FarmerPreferencesOut = Field(default_factory=FarmerPreferencesOut)
    farms: List[FarmOut] = []

    @field_serializer("created_at", "updated_at")
    def serialize_dt(self, dt: Optional[datetime]) -> Optional[str]:
        return to_utc_iso(dt)

    class Config:
        from_attributes = True
