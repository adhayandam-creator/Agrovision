import os
import asyncio
import logging
from contextlib import asynccontextmanager, suppress
from pathlib import Path

from fastapi import FastAPI, Request
from fastapi.staticfiles import StaticFiles
from fastapi.responses import FileResponse, JSONResponse
from fastapi.middleware.cors import CORSMiddleware

from app.config import UPLOADS_DIR, APP_DIR
from app.database import init_db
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
    scheduler_task = asyncio.create_task(daily_prediction_scheduler_loop())
    logger.info("Autonomous Daily Prediction Scheduler started.")
    try:
        yield
    finally:
        scheduler_task.cancel()
        with suppress(asyncio.CancelledError):
            await scheduler_task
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

# Mount Static Files & Uploads
STATIC_DIR = APP_DIR / "static"
app.mount("/static", StaticFiles(directory=str(STATIC_DIR)), name="static")
app.mount("/uploads", StaticFiles(directory=str(UPLOADS_DIR)), name="uploads")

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
