# AGROVISION — AI Agricultural Intelligence Platform

AGROVISION is a full-stack, multilingual crop health, microclimate forecasting, and agronomic decision-support platform built with **FastAPI**, **TensorFlow (`EfficientNetV2B0`)**, **React 18 + Tailwind CSS**, **SQLite (SQLAlchemy Async)**, **Firebase Authentication**, and a local **Baileys WhatsApp Multi-Device Bridge**.

---

## Core Capabilities

- **54-Class Vision AI Crop Diagnosis Lab**:
  - Backed by `EfficientNetV2B0` (`Data/pest_vision_model.keras`) trained across **54 classes** (fungal, bacterial, viral pathologies, insect pests, nutrient deficiencies, and non-crop rejection), achieving **84.66% Top-1 accuracy** and **92.95% Top-3 accuracy** on `2,112` held-out test specimens (`17,527` total dataset images).
  - Supports multi-image upload, SAHI-based inference, NPK & soil pH deviation scoring, organic vs. chemical treatment protocols, spray timing windows, harvest safety intervals (PHI), and farmer outcome feedback.
- **104-Crop Agronomic Directory**:
  - Structured database (`Data/crop.csv`, `Fertiliser.xlsx`, `Micronutrients.xlsx`, `Crop disease.xlsx`, `agrochemicals.xlsx`) covering **104 crops** with ideal N-P-K ratios, soil pH targets, optimal temperature/humidity/rainfall bands, and preventive advisories.
- **Farmer Authentication & Account Isolation**:
  - **Google Sign-In** verified server-side via Firebase Authentication (`agrovision-agritech-26180`).
  - **Phone Authentication (`+91`)** protected by `PBKDF2-HMAC-SHA256` Security PINs (with 5-attempt lockout), 6-digit **WhatsApp OTP verification** (`phone_otp_challenges`), HMAC-signed Bearer session tokens (`auth_token`), 3-step first-login farm onboarding, and full permanent account deletion.
- **Real-Time Microclimate & Epidemiology Engine**:
  - Live **Open-Meteo** weather telemetry, 7-day spray-window recommendations, diurnal transpiration curve, Magnus-Tetens dew-point & Fungal Spore Germination Index (**SGI**) simulation, and a background daily prediction tracker (`Data/agrovision/data/daily_predictions.json`).
- **GIS Farm Surveillance & Live Market Intelligence**:
  - Interactive Leaflet parcel map with cadastral boundary overlays, regional soil/water-table indicators, and real-time Mandi spot prices benchmarked against Government MSP (`GET /api/analytics/market-prices/live`).
- **Multilingual UX & Voice Assistance**:
  - Full interface localization across **English (`en`)**, **Hindi (`हिन्दी`)**, and **Punjabi (`ਪੰਜਾਬੀ`)**, alongside the **Kisan AI** chat assistant (`/api/chat`) and on-the-fly MP3 voice streaming (`/api/voice/tts`, `/api/voice/advisory-speech`).
- **Zero-Cost WhatsApp & SSE Alerting**:
  - Local WhatsApp Multi-Device bridge (`whatsapp_bridge/server.js`) and Server-Sent Events (`/api/notifications/stream`) for real-time diagnosis/weather alerts and OTP delivery.

---

## Repository Structure

```text
Future Agritech/
├── START_ALL.bat                     # 1-click launcher for all 3 services (8005, 8000, 3000)
├── firebase.json / .firebaserc       # Firebase project configuration
├── prototype/                        # React 18 + Tailwind web frontend (port 3000)
│   ├── index.html
│   ├── build.js                      # Compiles js/app.jsx -> js/app.js
│   ├── css/style.css
│   └── js/
│       ├── app.jsx / app.js
│       ├── api_client.js
│       ├── firebase_auth.js
│       ├── crops_data.js
│       ├── pathology_dataset.js
│       └── translations.js
├── Data/
│   ├── agrovision/                   # FastAPI backend & SQLite database (port 8000)
│   │   ├── app/
│   │   │   ├── main.py               # App entry point, routers, lifespan scheduler
│   │   │   ├── config.py             # Paths, thresholds, model & Firebase config
│   │   │   ├── database.py           # Async SQLAlchemy + schema migrations
│   │   │   ├── models/               # Farmer, Farm, PhoneOtpChallenge, Reports, Notifications
│   │   │   ├── routers/              # auth, crops, farms, predict, reports, analytics, etc.
│   │   │   ├── schemas/
│   │   │   └── services/             # Vision AI, Risk, Weather, Market, Messaging, Voice
│   │   └── tests/                    # Automated API, Vision AI, Risk, and Auth tests
│   ├── pest_vision_model.keras       # Active 54-class EfficientNetV2B0 model
│   ├── model_classes.json            # Canonical 54-class label index
│   ├── vision_v3_eval.json           # Held-out evaluation metrics & confusion data
│   └── *.csv / *.xlsx                # 104-crop agronomic, climate, soil & mandi datasets
├── whatsapp_bridge/                  # Baileys WhatsApp Node.js bridge (port 8005)
│   ├── server.js
│   └── package.json
├── AGROVISION_Project_Report.*       # Project documentation (MD, HTML, PDF)
└── Presentation/                     # Pitch deck & demo video assets
```

---

## Quick Start (Windows)

### Prerequisites
- **Python 3.10+** (with project virtualenv at `Data\venv`)
- **Node.js 18+** (for `whatsapp_bridge` and `prototype\build.js`)

### Option 1: 1-Click Full Stack Launcher
Double-click **`START_ALL.bat`** in the repository root. It starts any stopped services across ports `8005`, `8000`, and `3000`, then opens `http://localhost:3000` in your browser.

### Option 2: Start Services Manually

1. **WhatsApp Bridge (`port 8005`)**:
   ```powershell
   cd whatsapp_bridge
   npm install   # first run only
   node server.js
   ```

2. **FastAPI Backend (`port 8000`)**:
   ```powershell
   cd Data\agrovision
   ..\venv\Scripts\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8000
   ```
   Swagger API docs are available at `http://localhost:8000/docs`.

3. **Web Frontend (`port 3000`)**:
   ```powershell
   cd prototype
   ..\Data\venv\Scripts\python.exe -m http.server 3000
   ```
   Open **`http://localhost:3000`** *(use `localhost:3000` for Firebase Google Sign-In)*.

### Rebuilding Frontend JSX
Whenever `prototype/js/app.jsx` is modified:
```powershell
cd prototype
node build.js
```

---

## Environment Configuration

Create `Data/agrovision/.env` (git-ignored) if you want to customize bridge or token settings:

```ini
FIXED_SENDER_PHONE=9046249846
DEFAULT_TEST_PHONE=9382657200
WA_BRIDGE_URL=http://127.0.0.1:8005
META_WA_VERIFY_TOKEN=your-verify-token
# Optional overrides:
# AGROVISION_AUTH_SECRET=your-random-hex-secret
# FIREBASE_PROJECT_ID=agrovision-agritech-26180
# FIREBASE_WEB_API_KEY=your-firebase-web-api-key
```

---

## Running Tests

From `Data\agrovision`:

```powershell
# Phone PIN + WhatsApp OTP security & token isolation suite
..\venv\Scripts\python.exe tests\test_phone_auth.py

# Core API & Phase 2/3 integration suites
..\venv\Scripts\python.exe tests\test_api.py
..\venv\Scripts\python.exe tests\test_phase2.py
..\venv\Scripts\python.exe tests\test_phase3.py
```
