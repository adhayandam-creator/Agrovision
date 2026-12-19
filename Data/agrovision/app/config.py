import os
from pathlib import Path

# Base Paths
AGROVISION_DIR = Path(__file__).resolve().parent.parent
APP_DIR = AGROVISION_DIR / "app"
DATA_ROOT = Path(r"D:\Projects\Future Agritech\Data")

# Load local .env if present (zero dependency, never overrides explicit shell env)
_ENV_FILE = AGROVISION_DIR / ".env"
if _ENV_FILE.exists():
    for _raw_line in _ENV_FILE.read_text(encoding="utf-8").splitlines():
        _line = _raw_line.strip()
        if not _line or _line.startswith("#") or "=" not in _line:
            continue
        _k, _v = _line.split("=", 1)
        os.environ.setdefault(_k.strip(), _v.strip().strip('"').strip("'"))

# Local Self-Hosted WhatsApp Bridge & Fixed Sender/Recipient Numbers
WA_BRIDGE_URL = os.getenv("WA_BRIDGE_URL", "http://127.0.0.1:8005")
FIXED_SENDER_PHONE = os.getenv("FIXED_SENDER_PHONE", "9046249846")
DEFAULT_RECIPIENT_PHONE = os.getenv("DEFAULT_TEST_PHONE", "9382657200")

# AI & Data Asset Paths
MODEL_PATH = DATA_ROOT / "pest_vision_model.keras"
MODEL_CLASSES_PATH = DATA_ROOT / "model_classes.json"
GIS_TELEMETRY_PATH = DATA_ROOT / "gis_telemetry_2.csv"
THRESHOLDS_PATH = DATA_ROOT / "environmental_thresholds_3.csv"
AGROCHEMICALS_PATH = DATA_ROOT / "agrochemicals.xlsx"
FERTILISER_PATH = DATA_ROOT / "Fertiliser.xlsx"
MICRONUTRIENTS_PATH = DATA_ROOT / "Micronutrients.xlsx"
CROP_DISEASE_PATH = DATA_ROOT / "Crop disease.xlsx"
CROP_PRIORITY_PATH = DATA_ROOT / "Crop priority.xlsx"
SOIL_PROFILE_PATH = DATA_ROOT / "soil profile.csv"
WATER_TABLE_PATH = DATA_ROOT / "water table.csv"
MARKET_TRENDS_PATH = DATA_ROOT / "market trends.csv"

# Storage
UPLOADS_DIR = APP_DIR / "uploads"
UPLOADS_DIR.mkdir(parents=True, exist_ok=True)

# Persistent Daily Prediction & Model Tracking Store
PREDICTIONS_DIR = AGROVISION_DIR / "data"
PREDICTIONS_DIR.mkdir(parents=True, exist_ok=True)
DAILY_PREDICTIONS_PATH = PREDICTIONS_DIR / "daily_predictions.json"
LIVE_MARKET_PATH = PREDICTIONS_DIR / "live_market_prices.json"

# Database
DB_PATH = AGROVISION_DIR / "agrovision.db"
DATABASE_URL = f"sqlite+aiosqlite:///{DB_PATH.as_posix()}"
SYNC_DATABASE_URL = f"sqlite:///{DB_PATH.as_posix()}"

# Firebase Auth Configuration
FIREBASE_PROJECT_ID = os.getenv("FIREBASE_PROJECT_ID", "agrovision-agritech-26180")
FIREBASE_WEB_API_KEY = os.getenv("FIREBASE_WEB_API_KEY", "AIzaSyB_tRhIU_a86_KcmMu-rV8WRotsvEWAvb0")

# Model & SAHI Settings
IMAGE_SIZE = (224, 224)
CONFIDENCE_THRESHOLD = 0.65
LOW_CONFIDENCE_THRESHOLD = 0.60
SAHI_SLICE_SIZE = 224
SAHI_STRIDE = 112

# Class Names fallback (54 Expanded Pathology, Pest, Deficiency & Rejection Classes)
DEFAULT_CLASS_NAMES = [
    "alternaria_blight",
    "anthracnose",
    "aphids",
    "apple_scab",
    "armyworm",
    "ascochyta_blight",
    "bacterial_blight",
    "black_rot",
    "black_sigatoka",
    "blister_gray_blight",
    "bollworm_pod_borer",
    "botrytis_gray_mold",
    "brown_fruit_rot",
    "citrus_canker",
    "citrus_greening",
    "clubroot_crown_gall",
    "coffee_leaf_rust",
    "downy_mildew",
    "early_blight",
    "esca_black_measles",
    "fusarium_wilt",
    "grasshopper_locust",
    "healthy_leaf",
    "late_blight",
    "leaf_beetle",
    "leaf_curl_virus",
    "leaf_miner_pest",
    "leaf_mold",
    "leaf_rust",
    "leaf_scorch",
    "leaf_spot",
    "mealybug_scale",
    "mosaic_virus",
    "nitrogen_deficiency",
    "non_crop",
    "peach_leaf_curl",
    "phytophthora_blight_rot",
    "planthopper_leafhopper",
    "powdery_mildew",
    "purple_blotch_blight",
    "red_rot_stalk_rot",
    "rice_blast",
    "sclerotinia_stem_rot",
    "sheath_blight",
    "slug_snail_pest",
    "smut_bunt",
    "sooty_mold",
    "spider_mites",
    "stem_borer",
    "thrips_pest",
    "tungro_viral",
    "white_rust",
    "whitefly_vector",
    "yellow_mosaic",
]
