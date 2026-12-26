from app.routers.predict import router as predict_router
from app.routers.farms import router as farms_router
from app.routers.reports import router as reports_router
from app.routers.feedback import router as feedback_router
from app.routers.chat import router as chat_router
from app.routers.auth import router as auth_router
from app.routers.crops import router as crops_router
from app.routers.sms import router as sms_router
from app.routers.voice import router as voice_router
from app.routers.geospatial import router as geospatial_router
from app.routers.analytics import router as analytics_router
from app.routers.notifications import router as notifications_router
from app.routers.admin import router as admin_router
from app.routers.search import router as search_router

__all__ = [
    "predict_router",
    "farms_router",
    "reports_router",
    "feedback_router",
    "chat_router",
    "auth_router",
    "crops_router",
    "sms_router",
    "voice_router",
    "geospatial_router",
    "analytics_router",
    "notifications_router",
    "admin_router",
    "search_router",
]

