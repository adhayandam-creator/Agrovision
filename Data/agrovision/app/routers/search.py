from typing import Any, Dict, List
from fastapi import APIRouter, Depends, Query
from sqlalchemy import or_, select
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.orm import selectinload

from app.database import get_db
from app.models.farmer import Farm, Farmer
from app.models.report import DiseaseReport
from app.services.crops_service import crops_registry_service
from app.services.data_management import to_utc_iso
from app.services.farmer_auth import require_current_farmer

router = APIRouter(prefix="/api/search", tags=["Global Search"])


@router.get("")
async def global_search(
    q: str = Query(..., min_length=1, max_length=100, description="Search query across owned parcels, reports, and crop guide"),
    limit: int = Query(6, ge=1, le=20),
    current_farmer: Farmer = Depends(require_current_farmer),
    db: AsyncSession = Depends(get_db),
) -> Dict[str, Any]:
    """
    Auth-scoped global search across:
      1) Owned active farm parcels
      2) Owned active diagnostic reports
      3) 104 registered agronomic crop protocols
    """
    term = q.strip()
    like = f"%{term}%"

    # 1. Owned active parcels
    farm_rows = (
        await db.execute(
            select(Farm)
            .where(
                Farm.farmer_id == current_farmer.id,
                Farm.deleted_at.is_(None),
                or_(
                    Farm.farm_name.ilike(like),
                    Farm.current_crop.ilike(like),
                    Farm.region.ilike(like),
                    Farm.district.ilike(like),
                    Farm.state.ilike(like),
                ),
            )
            .order_by(Farm.created_at.desc())
            .limit(limit)
        )
    ).scalars().all()
    parcels = [
        {
            "id": f.id,
            "title": f.farm_name,
            "subtitle": f"{f.current_crop} · {f.district or f.region or 'India'}",
            "crop": f.current_crop,
            "stage": f.crop_stage,
            "acreage": f.acreage,
            "type": "parcel",
        }
        for f in farm_rows
    ]

    # 2. Owned active diagnostic reports
    rep_rows = (
        await db.execute(
            select(DiseaseReport)
            .options(selectinload(DiseaseReport.prediction), selectinload(DiseaseReport.risk_assessment))
            .where(
                DiseaseReport.farmer_id == current_farmer.id,
                DiseaseReport.deleted_at.is_(None),
                or_(
                    DiseaseReport.crop_type.ilike(like),
                    DiseaseReport.farmer_symptoms.ilike(like),
                    DiseaseReport.status.ilike(like),
                    DiseaseReport.id.ilike(like),
                ),
            )
            .order_by(DiseaseReport.created_at.desc())
            .limit(limit)
        )
    ).scalars().all()

    reports = []
    for r in rep_rows:
        cond = r.prediction.primary_condition.replace("_", " ").title() if r.prediction else "Diagnostic Scan"
        risk_lv = r.risk_assessment.risk_level if r.risk_assessment else r.status
        reports.append(
            {
                "id": r.id,
                "title": f"{cond} ({r.crop_type})",
                "subtitle": f"Report #{r.id[:8]} · {risk_lv} · {r.crop_stage}",
                "crop": r.crop_type,
                "status": r.status,
                "created_at": to_utc_iso(r.created_at),
                "type": "report",
            }
        )

    planted_rows = (
        await db.execute(
            select(Farm.current_crop).where(
                Farm.farmer_id == current_farmer.id,
                Farm.deleted_at.is_(None),
            )
        )
    ).scalars().all()
    planted_lower = {str(f).strip().lower() for f in planted_rows if f and str(f).strip()}

    # 3. Planted-crop agronomic protocols scoped to this farmer's parcels
    lowered = term.lower()
    crop_matches: List[Dict[str, Any]] = []
    for item in crops_registry_service.list_all_crops():
        cname = str(item.get("crop_name", ""))
        cat = str(item.get("category", ""))
        key = str(item.get("key", ""))
        clower = cname.lower()
        klower = key.lower()
        is_planted = any(
            p == clower or p == klower or p in clower or clower in p
            for p in planted_lower
        )
        if not is_planted:
            continue
        if lowered in clower or lowered in cat.lower() or lowered in klower:
            crop_matches.append(
                {
                    "id": key or cname.lower(),
                    "title": cname,
                    "subtitle": f"{cat} · Ideal pH {item.get('ph_opt', '6.5')}",
                    "category": cat,
                    "key": key,
                    "type": "crop",
                }
            )
            if len(crop_matches) >= limit:
                break

    return {
        "query": term,
        "groups": {
            "parcels": parcels,
            "reports": reports,
            "crops": crop_matches,
        },
        "total": len(parcels) + len(reports) + len(crop_matches),
    }
