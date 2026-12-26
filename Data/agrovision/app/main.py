import os
import asyncio
import logging
from contextlib import asynccontextmanager, suppress
from pathlib import Path

from typing import Optional
from fastapi import Depends, FastAPI, Header, HTTPException, Query, status
from fastapi.staticfiles import StaticFiles
from fastapi.responses import FileResponse
from fastapi.middleware.cors import CORSMiddleware
from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from app.config import UPLOADS_DIR, APP_DIR
from app.database import get_db, init_db
from app.models.report import DiseaseReport, ImageScan
from app.services.admin_security import load_vault_config, verify_admin_token, verify_vault_secret
from app.services.farmer_auth import load_verified_farmer, verify_auth_token, verify_signed_file_token
from app.routers import (
    predict_router,
    farms_router,
    reports_router,
    feedback_router,
    chat_router,
    auth_router,
    crops_router,
    sms_router,
    voice_router,
    geospatial_router,
    analytics_router,
    notifications_router,
    admin_router,
    search_router,
)
from app.services.vision_service import vision_ai_service

# Logging Setup
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s: %(message)s",
)
logger = logging.getLogger("agrovision")

@asynccontextmanager
async def lifespan(app: FastAPI):
    # Startup: initialize database and warm up AI model
    logger.info("Initializing AGROVISION Database...")
    await init_db()
    logger.info("Verifying Vision AI Model Readiness...")
    if vision_ai_service.is_ready:
        logger.info(f"Vision AI ready with classes: {vision_ai_service.class_names}")
    else:
        logger.warning("Vision AI model could not be initialized!")

    from app.services.prediction_engine import daily_prediction_scheduler_loop
    from app.services.data_management import apply_deletion_tombstones, data_protection_scheduler_loop
    from app.database import AsyncSessionLocal

    async with AsyncSessionLocal() as db:
        await apply_deletion_tombstones(db)

    scheduler_task = asyncio.create_task(daily_prediction_scheduler_loop())
    protection_task = asyncio.create_task(data_protection_scheduler_loop())
    logger.info("Autonomous Daily Prediction & Data Protection Schedulers started.")
    try:
        yield
    finally:
        scheduler_task.cancel()
        protection_task.cancel()
        with suppress(asyncio.CancelledError):
            await scheduler_task
        with suppress(asyncio.CancelledError):
            await protection_task
        logger.info("AGROVISION Platform shutting down.")

app = FastAPI(
    title="AGROVISION — AI-Powered Crop Health Intelligence Platform",
    description="Multilingual Vision AI, Predictive Risk Engine, and Agronomic Advisory for Farmers.",
    version="1.0.0",
    lifespan=lifespan,
)

# CORS Middleware
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Mount Static Files (public web UI assets only; /uploads is strictly ownership-protected below)
STATIC_DIR = APP_DIR / "static"
app.mount("/static", StaticFiles(directory=str(STATIC_DIR)), name="static")


@app.get("/uploads/{filename}")
async def download_owned_upload(
    filename: str,
    st: Optional[str] = Query(None, description="HMAC-signed file access token bound to (farmer_id, filename)"),
    authorization: Optional[str] = Header(None),
    x_vault_gate: Optional[str] = Header(None),
    db: AsyncSession = Depends(get_db),
):
    """
    Strictly verifies authentication and DB record ownership before serving any uploaded specimen image.
    Prevents IDOR / arbitrary filename enumeration across farmers.
    """
    if not filename or Path(filename).name != filename or ".." in filename or "/" in filename or "\\" in filename:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Invalid filename.")

    uploads_root = UPLOADS_DIR.resolve()
    target_path = (UPLOADS_DIR / filename).resolve()
    if target_path.parent != uploads_root:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Access denied.")

    # Optional Stealth Admin Vault inspection (requires valid Vault Gate + Admin session token)
    is_admin = False
    if x_vault_gate and authorization:
        vcfg = load_vault_config()
        if vcfg and verify_vault_secret(x_vault_gate, vcfg.get("gate_key_hash")):
            try:
                verify_admin_token(authorization.split(" ", 1)[1].strip(), required_scope="admin")
                is_admin = True
            except HTTPException:
                is_admin = False

    if not is_admin:
        if st:
            token_fid = verify_signed_file_token(st, filename)
        elif authorization:
            token_fid = verify_auth_token(authorization)
        else:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Authentication or valid file signature required to access uploaded specimen.",
            )

        farmer = await load_verified_farmer(db, token_fid)

        row = (
            await db.execute(
                select(ImageScan, DiseaseReport.farmer_id)
                .join(DiseaseReport, ImageScan.report_id == DiseaseReport.id)
                .where(ImageScan.image_path == filename, DiseaseReport.deleted_at.is_(None))
                .limit(1)
            )
        ).first()
        if not row:
            raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Uploaded specimen not found.")
        _, owner_farmer_id = row
        if owner_farmer_id != farmer.id:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Forbidden: you are not authorized to download another farmer's uploaded file.",
            )

    if not target_path.exists() or not target_path.is_file():
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="File not found on disk.")

    return FileResponse(str(target_path))

# Include Routers
app.include_router(auth_router)
app.include_router(crops_router)
app.include_router(sms_router)
app.include_router(predict_router)
app.include_router(farms_router)
app.include_router(reports_router)
app.include_router(feedback_router)
app.include_router(chat_router)
app.include_router(voice_router)
app.include_router(geospatial_router)
app.include_router(analytics_router)
app.include_router(notifications_router)
app.include_router(admin_router)
app.include_router(search_router)

@app.get("/", response_class=FileResponse)
async def serve_index():
    index_file = STATIC_DIR / "index.html"
    return FileResponse(str(index_file))

@app.get("/api/health")
async def health_check():
    return {
        "status": "healthy",
        "platform": "AGROVISION",
        "vision_ai_ready": vision_ai_service.is_ready,
        "classes": vision_ai_service.class_names,
    }
