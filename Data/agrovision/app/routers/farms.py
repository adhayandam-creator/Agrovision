from datetime import timedelta
from typing import List, Optional

from fastapi import APIRouter, Depends, HTTPException, Query, Request, status
from sqlalchemy import and_, asc, desc, or_, select
from sqlalchemy.ext.asyncio import AsyncSession

from app.config import SOFT_DELETE_RECOVERY_DAYS
from app.database import get_db
from app.models.farmer import Farm, Farmer
from app.schemas.farmer import FarmCreate, FarmOut, FarmUpdate
from app.services.data_management import (
    check_farm_duplicates,
    clamp_page_limit,
    decode_cursor,
    encode_cursor,
    parse_cursor_datetime,
    publish_farmer_sync,
    record_data_audit,
    to_utc_iso,
    utc_now,
)
from app.services.farmer_auth import assert_same_farmer, get_owned_farm, require_current_farmer

router = APIRouter(prefix="/api/farms", tags=["Farms & Farmer Profile"])

_FARM_SORT_ALLOWLIST = {
    "created_at": Farm.created_at,
    "updated_at": Farm.updated_at,
    "farm_name": Farm.farm_name,
    "acreage": Farm.acreage,
    "current_crop": Farm.current_crop,
}


def _farm_snapshot(farm: Farm) -> dict:
    return {
        "farm_name": farm.farm_name,
        "latitude": farm.latitude,
        "longitude": farm.longitude,
        "region": farm.region,
        "state": farm.state,
        "district": farm.district,
        "acreage": farm.acreage,
        "current_crop": farm.current_crop,
        "crop_stage": farm.crop_stage,
        "soil_type": farm.soil_type,
        "sowing_date": farm.sowing_date,
        "version": int(farm.version or 1),
    }


def _serialize_farm_out(farm: Farm, duplicate_warnings: Optional[List[str]] = None) -> FarmOut:
    return FarmOut(
        id=farm.id,
        farmer_id=farm.farmer_id,
        farm_name=farm.farm_name,
        latitude=farm.latitude,
        longitude=farm.longitude,
        region=farm.region,
        state=farm.state,
        district=farm.district,
        acreage=farm.acreage,
        current_crop=farm.current_crop,
        crop_stage=farm.crop_stage,
        soil_type=farm.soil_type,
        sowing_date=farm.sowing_date,
        created_at=farm.created_at,
        updated_at=farm.updated_at,
        deleted_at=farm.deleted_at,
        version=int(farm.version or 1),
        duplicate_warnings=duplicate_warnings or [],
    )


@router.post("", response_model=FarmOut)
async def create_or_register_farm(
    farm_in: FarmCreate,
    request: Request,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    assert_same_farmer(
        current_farmer,
        farm_in.farmer_id,
        "Forbidden: cannot register a parcel under another farmer's account.",
    )
    farmer = current_farmer

    warnings = await check_farm_duplicates(
        db,
        farmer_id=farmer.id,
        farm_name=farm_in.farm_name,
        crop=farm_in.current_crop,
        latitude=farm_in.latitude,
        longitude=farm_in.longitude,
    )

    region_val = farm_in.region
    if (not region_val or region_val == "North Plains") and (farm_in.district or farm_in.state):
        region_val = ", ".join([p for p in [farm_in.district, farm_in.state] if p])

    now = utc_now().replace(tzinfo=None)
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
        version=1,
        created_at=now,
        updated_at=now,
    )
    if not farmer.onboarded:
        farmer.onboarded = True
    db.add(farm)
    await db.flush()
    await record_data_audit(
        db,
        actor_id=farmer.id,
        actor_role=getattr(farmer, "role", "farmer") or "farmer",
        action="create",
        entity_type="farm",
        entity_id=farm.id,
        target_farmer_id=farmer.id,
        new_values=_farm_snapshot(farm),
        summary=f"Created parcel '{farm.farm_name}'",
        ip_address=request.client.host if request.client else None,
    )
    await db.commit()
    await db.refresh(farm)
    await publish_farmer_sync(
        farmer.id,
        entity="farm",
        action="create",
        entity_id=farm.id,
        version=int(farm.version or 1),
    )
    return _serialize_farm_out(farm, duplicate_warnings=warnings)


@router.get("", response_model=List[FarmOut])
async def list_farms(
    farmer_id: Optional[str] = Query(None, description="Optional farmer UUID filter (must match session user)"),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    assert_same_farmer(current_farmer, farmer_id)
    query = (
        select(Farm)
        .where(Farm.farmer_id == current_farmer.id, Farm.deleted_at.is_(None))
        .order_by(Farm.created_at.desc(), Farm.id.desc())
    )
    result = await db.execute(query)
    return [_serialize_farm_out(f) for f in result.scalars().all()]


@router.get("/paged")
async def list_farms_paged(
    cursor: Optional[str] = Query(None),
    limit: Optional[int] = Query(None, ge=1, le=100),
    q: Optional[str] = Query(None, max_length=100),
    crop: Optional[str] = Query(None, max_length=80),
    crop_stage: Optional[str] = Query(None, max_length=80),
    sort_by: str = Query("created_at"),
    sort_dir: str = Query("desc"),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """Server-side cursor-paginated, allowlisted-sort & filtered list of active parcels."""
    if sort_by not in _FARM_SORT_ALLOWLIST:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"Invalid sort_by field. Allowed: {', '.join(sorted(_FARM_SORT_ALLOWLIST))}",
        )
    direction = sort_dir.strip().lower()
    if direction not in {"asc", "desc"}:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="sort_dir must be 'asc' or 'desc'.")

    page_limit = clamp_page_limit(limit)
    sort_col = _FARM_SORT_ALLOWLIST[sort_by]
    query = select(Farm).where(Farm.farmer_id == current_farmer.id, Farm.deleted_at.is_(None))

    if q and q.strip():
        like = f"%{q.strip()}%"
        query = query.where(
            or_(
                Farm.farm_name.ilike(like),
                Farm.current_crop.ilike(like),
                Farm.region.ilike(like),
                Farm.district.ilike(like),
                Farm.state.ilike(like),
            )
        )
    if crop and crop.strip():
        query = query.where(Farm.current_crop.ilike(crop.strip()))
    if crop_stage and crop_stage.strip():
        query = query.where(Farm.crop_stage.ilike(crop_stage.strip()))

    parsed = decode_cursor(cursor)
    if parsed:
        raw_val, last_id = parsed
        if sort_by in {"created_at", "updated_at"}:
            cmp_val = parse_cursor_datetime(raw_val)
        elif sort_by == "acreage":
            try:
                cmp_val = float(raw_val)
            except ValueError:
                cmp_val = 0.0
        else:
            cmp_val = raw_val

        if direction == "desc":
            query = query.where(
                or_(
                    sort_col < cmp_val,
                    and_(sort_col == cmp_val, Farm.id < last_id),
                )
            )
        else:
            query = query.where(
                or_(
                    sort_col > cmp_val,
                    and_(sort_col == cmp_val, Farm.id > last_id),
                )
            )

    order_fn = desc if direction == "desc" else asc
    query = query.order_by(order_fn(sort_col), order_fn(Farm.id)).limit(page_limit + 1)
    rows = (await db.execute(query)).scalars().all()

    has_more = len(rows) > page_limit
    items = rows[:page_limit]
    next_cursor = None
    if has_more and items:
        last = items[-1]
        next_cursor = encode_cursor(getattr(last, sort_by), last.id)

    return {
        "items": [_serialize_farm_out(f).model_dump() for f in items],
        "next_cursor": next_cursor,
        "has_more": has_more,
        "limit": page_limit,
    }


@router.get("/trash", response_model=List[FarmOut])
async def list_deleted_farms(
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """List soft-deleted parcels eligible for 30-day recovery."""
    cutoff = (utc_now() - timedelta(days=SOFT_DELETE_RECOVERY_DAYS)).replace(tzinfo=None)
    query = (
        select(Farm)
        .where(
            Farm.farmer_id == current_farmer.id,
            Farm.deleted_at.is_not(None),
            Farm.deleted_at >= cutoff,
        )
        .order_by(Farm.deleted_at.desc())
    )
    rows = (await db.execute(query)).scalars().all()
    return [_serialize_farm_out(f) for f in rows]


@router.post("/{farm_id}/restore", response_model=FarmOut)
async def restore_farm(
    farm_id: str,
    request: Request,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """Restore a soft-deleted parcel within its 30-day recovery window."""
    farm = await get_owned_farm(db, farm_id, current_farmer, include_deleted=True)
    if farm.deleted_at is None:
        return _serialize_farm_out(farm)
    cutoff = (utc_now() - timedelta(days=SOFT_DELETE_RECOVERY_DAYS)).replace(tzinfo=None)
    if farm.deleted_at < cutoff:
        raise HTTPException(
            status_code=status.HTTP_410_GONE,
            detail="Recovery window expired; parcel can no longer be restored.",
        )

    warnings = await check_farm_duplicates(
        db,
        farmer_id=current_farmer.id,
        farm_name=farm.farm_name,
        crop=farm.current_crop,
        latitude=farm.latitude,
        longitude=farm.longitude,
        exclude_farm_id=farm.id,
    )
    old_snap = {"deleted_at": to_utc_iso(farm.deleted_at), "version": int(farm.version or 1)}
    farm.deleted_at = None
    farm.version = int(farm.version or 1) + 1
    farm.updated_at = utc_now().replace(tzinfo=None)
    await record_data_audit(
        db,
        actor_id=current_farmer.id,
        actor_role=getattr(current_farmer, "role", "farmer") or "farmer",
        action="restore",
        entity_type="farm",
        entity_id=farm.id,
        target_farmer_id=current_farmer.id,
        old_values=old_snap,
        new_values={"deleted_at": None, "version": farm.version},
        summary=f"Restored parcel '{farm.farm_name}'",
        ip_address=request.client.host if request.client else None,
    )
    await db.commit()
    await db.refresh(farm)
    await publish_farmer_sync(
        current_farmer.id,
        entity="farm",
        action="restore",
        entity_id=farm.id,
        version=int(farm.version or 1),
    )
    return _serialize_farm_out(farm, duplicate_warnings=warnings)


@router.put("/{farm_id}", response_model=FarmOut)
async def update_farm(
    farm_id: str,
    farm_up: FarmUpdate,
    request: Request,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    farm = await get_owned_farm(db, farm_id, current_farmer)
    current_ver = int(farm.version or 1)
    if farm_up.version is not None and farm_up.version != current_ver:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail={
                "code": "VERSION_CONFLICT",
                "message": "This parcel was modified elsewhere. Refresh to load the latest changes before saving.",
                "server_version": current_ver,
                "client_version": farm_up.version,
                "server_record": _farm_snapshot(farm),
            },
        )

    old_snap = _farm_snapshot(farm)
    updates = farm_up.model_dump(exclude={"version"}, exclude_unset=True)
    next_name = updates.get("farm_name", farm.farm_name)
    next_crop = updates.get("current_crop", farm.current_crop)
    next_lat = updates.get("latitude", farm.latitude)
    next_lng = updates.get("longitude", farm.longitude)

    warnings = await check_farm_duplicates(
        db,
        farmer_id=current_farmer.id,
        farm_name=next_name,
        crop=next_crop,
        latitude=next_lat,
        longitude=next_lng,
        exclude_farm_id=farm.id,
    )

    for field, value in updates.items():
        setattr(farm, field, value)
    if (farm_up.district or farm_up.state) and not farm_up.region:
        farm.region = ", ".join([p for p in [farm.district, farm.state] if p])

    farm.version = current_ver + 1
    farm.updated_at = utc_now().replace(tzinfo=None)

    await record_data_audit(
        db,
        actor_id=current_farmer.id,
        actor_role=getattr(current_farmer, "role", "farmer") or "farmer",
        action="update",
        entity_type="farm",
        entity_id=farm.id,
        target_farmer_id=current_farmer.id,
        old_values=old_snap,
        new_values=_farm_snapshot(farm),
        summary=f"Updated parcel '{farm.farm_name}'",
        ip_address=request.client.host if request.client else None,
    )
    await db.commit()
    await db.refresh(farm)
    await publish_farmer_sync(
        current_farmer.id,
        entity="farm",
        action="update",
        entity_id=farm.id,
        version=int(farm.version or 1),
    )
    return _serialize_farm_out(farm, duplicate_warnings=warnings)


@router.delete("/{farm_id}")
async def delete_farm(
    farm_id: str,
    request: Request,
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
):
    """Soft-delete a farm parcel (recoverable for 30 days)."""
    farm = await get_owned_farm(db, farm_id, current_farmer)
    now = utc_now().replace(tzinfo=None)
    old_snap = _farm_snapshot(farm)
    farm.deleted_at = now
    farm.version = int(farm.version or 1) + 1
    farm.updated_at = now

    await record_data_audit(
        db,
        actor_id=current_farmer.id,
        actor_role=getattr(current_farmer, "role", "farmer") or "farmer",
        action="soft_delete",
        entity_type="farm",
        entity_id=farm.id,
        target_farmer_id=current_farmer.id,
        old_values=old_snap,
        new_values={"deleted_at": to_utc_iso(now), "version": farm.version},
        summary=f"Soft-deleted parcel '{farm.farm_name}' (30-day recovery window)",
        ip_address=request.client.host if request.client else None,
    )
    await db.commit()
    await publish_farmer_sync(
        current_farmer.id,
        entity="farm",
        action="delete",
        entity_id=farm.id,
        version=int(farm.version or 1),
    )
    return {
        "deleted": True,
        "soft_deleted": True,
        "recoverable_days": SOFT_DELETE_RECOVERY_DAYS,
        "farm_id": farm_id,
    }
