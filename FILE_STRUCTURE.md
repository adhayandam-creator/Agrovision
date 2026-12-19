# 📁 Future Agritech / AGROVISION — Planned File Structure Guide

This document defines the official, clean, and modular file organization for the **Future Agritech (AGROVISION)** ecosystem. Follow this structure to keep the codebase maintainable, scalable, and production-ready.

---

## 1. High-Level Project Architecture

```
D:\Projects\Future Agritech\
├── 💾 Data/                       # AI Models, Knowledge Bases & FastAPI Backend
│   ├── agrovision/                # Production FastAPI Backend & Enterprise Web UI
│   ├── dataset/                   # 69,600 Verified Multi-Class Crop Images
│   ├── legacy_and_scratch/        # Archived experimental scripts & test captures
│   └── venv/                      # Shared Python 3.11 Virtual Environment
├── 📦 archive/                    # Archived Historical Tooling & Milestone Scripts
│   ├── mobile_app/                # Archived React Native (Expo Go) Mobile App & QR Assets
│   ├── dataset_tooling/           # Milestone dataset builders (22k, 33k, 70k) & scrapers
│   ├── diagram_generators/        # Asset generation scripts & download HTML
│   └── superseded_launchers/      # Early QR codes and standalone HTML launchers
├── 📽️ Presentation/               # Pitch Decks (.pptx) & 1080p Video Demos (.mp4)
├── 📄 AGROVISION_Design_System.pdf # Downloadable Visual UI/UX Design System Specification
├── 📄 AGROVISION_Master_Plan.pdf  # Downloadable End-to-End Application Implementation Plan
├── 📘 design.md                   # Full Markdown UI/UX Design Specification & Tokens
├── 📘 plan.md                     # Full Markdown Master Implementation Blueprint
├── 📘 research_and_references.md  # Scientific, Academic & Agronomic Literature Citations
├── 🚀 launch_live.py              # Unified Platform Launcher (FastAPI Backend)
├── ⚡ START_AGROVISION_LIVE.bat    # 1-Click Windows Batch Launcher for Live Platform
└── ⚡ RUN_ON_LAPTOP.bat           # 1-Click Windows Batch Launcher for Localhost
```

---

## 2. Directory Breakdown & Responsibilities

### 📱 `agrovision-mobile/` — Mobile Application (React Native / Expo Go)
Houses the cross-platform smartphone client designed for farmers and field agronomists.

```
agrovision-mobile/
├── assets/                    # App icons, splash screens, sample field images
├── components/                # Reusable UI widgets (Telemetry cards, Audio bars, Badges)
├── screens/                   # Core application views
│   ├── DashboardScreen.js     # Screen 1: Executive farm overview & microclimate barometer
│   ├── ScannerScreen.js       # Screen 2: Multi-shot AI camera & 3-tier bio-IPM modal
│   ├── MapScreen.js           # Screen 3: 1080p Leaflet/RN GIS farm grid & inspector
│   ├── AnalyticsScreen.js     # Screen 4: Predictive risk curves & historical weather
│   └── AssistantScreen.js     # Screen 5: Vernacular voice Kisan assistant
├── App.js                     # Root navigation & DEFAULT_HOST_URL network sync
├── app.json                   # Expo SDK configuration & permissions (Camera, Mic)
└── package.json               # JavaScript dependencies (NativeWind, Expo Camera, AV)
```

---

### 💾 `Data/agrovision/` — FastAPI Cloud & Edge Backend
Houses the asynchronous Python REST engine, neural vision inference pipeline, and Leaflet web client.

```
Data/agrovision/
├── app/
│   ├── config.py              # Central environment settings, model paths & constants
│   ├── database.py            # Async SQLAlchemy engine (aiosqlite & PostgreSQL ready)
│   ├── main.py                # FastAPI app initialization, CORS & route mounts
│   ├── models/                # SQLAlchemy database entities
│   │   ├── farm.py            # Farm cadastral parcels & GPS coordinates
│   │   ├── telemetry.py       # In-situ probe logs & microclimate readings
│   │   └── report.py          # AI diagnosis reports & SMS dispatches
│   ├── routers/               # Modular REST API endpoints
│   │   ├── diagnosis.py       # POST /api/predict (Multi-shot SAHI vision inference)
│   │   ├── chat.py            # POST /api/chat (Multilingual Kisan AI assistant)
│   │   ├── geospatial.py      # GET /api/geospatial/* (1080p GIS farms & boundaries)
│   │   ├── voice.py           # GET /api/voice/tts (Real-time Indian language speech)
│   │   └── farms.py           # GET/POST /api/farms & GET /api/reports
│   ├── services/              # Core algorithmic & physical engines
│   │   ├── vision_service.py  # MobileNetV2 + SAHI patch inference + OpenCV guards
│   │   ├── physics_service.py # Virtual LWD, Dew Point Depression & Spore hours
│   │   ├── voice_service.py   # Multi-language speech synthesizer (MP3 stream)
│   │   └── sms_service.py     # Vernacular SMS & WhatsApp formatted dispatch
│   └── static/                # Web frontend assets
│       ├── css/style.css      # Custom agricultural design system & high-contrast tokens
│       ├── js/app.js          # Client state, Leaflet 1080p layer manager, Chart.js
│       └── index.html         # Responsive web application interface
├── tests/
│   └── test_api.py            # Automated end-to-end regression test suite
└── run_agrovision.py          # Uvicorn production server runner
```

---

### 🧠 `Data/` — AI Assets, Datasets & Knowledge Base
The central data repository supporting the AI models, soil tables, and IoT simulators.

```
Data/
├── pest_vision_model.keras    # Active MobileNetV2 neural network (12 classes)
├── model_classes.json         # Class index mapping for vision inference
├── agrochemicals.xlsx         # Certified chemical dosages & Pre-Harvest Intervals (PHI)
├── environmental_thresholds_3.csv # Pathogen germination microclimate thresholds
├── gis_telemetry_2.csv        # 441 in-situ IoT telemetry nodes & surveyed boundaries
├── soil profile.csv           # Regional soil NPK and pH benchmark profiles
├── crop.csv                   # Historical crop yield and weather baselines
├── dashboard_2.py             # Streamlit field agronomist dashboard (Port 8501)
├── Future_Agritech_Fog_Final.py # Edge IoT fog sentry & Modbus telemetry simulator
├── dataset/                   # 69,600 verified agricultural training images
└── legacy_and_scratch/        # Archived scratch scripts and test images
```

---

### 📽️ `Presentation/` — Media & Pitch Deliverables
Keeps heavy media files organized and separated from application source code.

```
Presentation/
├── Future Agritech.pptx       # Official pitch deck (SIH, VIVO Ignite, JKLU)
└── AgroVision_Clean_1080p.mp4 # Full HD 1080p application & GIS walkthrough video
```

---

## 3. Clean Code & File Placement Rules

1. **Where do new API endpoints go?**
   - Add new route handlers in `Data/agrovision/app/routers/`.
   - Business or machine learning logic belongs in `Data/agrovision/app/services/`.
   - Never put database queries or raw SQL directly inside HTML or JS files.

2. **Where do new mobile components go?**
   - Individual screen views go into `agrovision-mobile/screens/`.
   - Reusable buttons, cards, and headers go into `agrovision-mobile/components/`.

3. **Where do new models or datasets go?**
   - New neural network weights (`.keras` or `.tflite`) belong in `Data/`.
   - Update `app/config.py` if new dataset filenames or paths are added.

4. **Never save temporary files in root:**
   - Temporary testing scripts belong in `Data/legacy_and_scratch/`.
   - VSCode scratch files (`tempCodeRunnerFile.py`) and `.pyc` caches are ignored by `.gitignore`.

---

## 4. Standardized `.gitignore` Configuration

Place this `.gitignore` in `D:\Projects\Future Agritech\.gitignore`:

```gitignore
# Python & Caches
__pycache__/
*.py[cod]
*$py.class
*.cpython-*.pyc
tempCodeRunnerFile.py
*.log

# Virtual Environment
Data/venv/
venv/
ENV/

# Node & Mobile Dependencies
node_modules/
.expo/
.expo-shared/
dist/
npm-debug.log*
yarn-debug.log*

# Database & Uploads
*.db
*.sqlite3
Data/agrovision/app/uploads/*
!Data/agrovision/app/uploads/.gitkeep

# OS Artifacts
.DS_Store
Thumbs.db
```
