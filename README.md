# AGROVISION — Full-Stack AI Agricultural Intelligence Platform

AGROVISION is an end-to-end agricultural intelligence platform combining a **54-class Vision AI pathology engine (`EfficientNetV2B0`)**, a **104-crop agronomic knowledge base**, **live Open-Meteo & fungal sporulation forecasting**, a **React 18 web platform**, a **native Kotlin + Jetpack Compose Android app (`android-app/`)**, and a **zero-cost Baileys WhatsApp bridge** backed by **FastAPI** and **SQLite**.

---

## Key Capabilities

- **54-Class Vision AI Crop Diagnosis (`EfficientNetV2B0`)**:
  - Active model (`Data/pest_vision_model.keras`) evaluated on `2,112` held-out test images across **54 pathology, pest, nutrient-deficiency, and non-crop classes** (`84.66% Top-1` accuracy, `92.95% Top-3` accuracy in `Data/vision_v3_eval.json`).
  - Supports multi-image upload / CameraX capture, NPK & soil pH comparison, organic vs. chemical treatment protocols, spray timing windows, harvest safety intervals (PHI), audio readouts, and farmer outcome feedback.
- **104-Crop Agronomic Directory**:
  - Structured database (`Data/crop.csv`, `Fertiliser.xlsx`, `Micronutrients.xlsx`, `Crop disease.xlsx`, `agrochemicals.xlsx`) with ideal N-P-K ratios, soil pH targets, temperature/humidity/rainfall bands, and preventive guidance across **104 Indian crops**.
- **Cross-Platform Auth & Account Isolation**:
  - **Firebase Google Sign-In** (`agrovision-agritech-26180`) verified server-side via Google Identity Toolkit (`POST /api/auth/google`).
  - **Protected `+91` Phone Authentication**: `PBKDF2-HMAC-SHA256` Security PINs (with 5-attempt / 5-minute lockout), 6-digit **WhatsApp OTP verification** (`phone_otp_challenges`), HMAC-SHA256 signed Bearer session tokens, 3-step first-login parcel onboarding, and full permanent account deletion (`DELETE /api/auth/account`).
- **Real-Time Microclimate, Epidemiology & Market Intelligence**:
  - Zero-key **Open-Meteo** 7-day spray forecasts, diurnal canopy transpiration curves, Magnus-Tetens dew-point & Fungal Spore Germination Index (**SGI**) simulation, autonomous daily prediction tracking (`Data/agrovision/data/daily_predictions.json`), GIS cadastral map surveillance, and live Mandi spot prices vs. Government MSP.
- **Multilingual UI, Voice Assistant & Live Alerts**:
  - Localized across **English (`en`)**, **Hindi (`हिन्दी`)**, and **Punjabi (`ਪੰਜਾਬੀ`)** with Kisan AI conversational Q&A (`/api/chat`), on-demand MP3 voice streaming (`/api/voice/tts`, `/api/voice/advisory-speech`), Server-Sent Events (`/api/notifications/stream`), and WhatsApp alert/OTP delivery (`+91 9046249846` bridge).

---

## Repository Structure

```text
Future Agritech/
├── START_ALL.bat                     # 1-click Windows launcher for ports 8005, 8000, and 3000
├── firebase.json / .firebaserc       # Firebase project configuration (agrovision-agritech-26180)
├── prototype/                        # React 18 + Tailwind + Leaflet web app (port 3000)
│   ├── index.html
│   ├── build.js                      # Compiles js/app.jsx -> js/app.js & syncs static copy
│   ├── css/style.css
│   └── js/                           # app.jsx, api_client.js, firebase_auth.js, crops_data.js, etc.
├── android-app/                      # Native Kotlin + Jetpack Compose Android Studio project
│   ├── build.gradle.kts              # AGP 9.5.3, Kotlin 2.2.10, Hilt, Compose BOM 2026.02.01
│   ├── gradle/libs.versions.toml     # Version catalog (CameraX, Media3, OSMDroid, Retrofit, Firebase)
│   └── app/src/main/
│       ├── AndroidManifest.xml       # Camera, Location, Audio, Notifications, Local Network perms
│       ├── res/values{,-hi,-pa}/     # English, Hindi, and Punjabi string resources
│       └── java/com/agrovision/agro/
│           ├── core/                 # Network (BaseUrlProvider, SSE), Auth, Audio, i18n, Theme
│           ├── data/                 # Kotlinx Serialization models & Hilt repositories
│           └── ui/                   # Auth, Onboarding, Dashboard, Diagnosis (CameraX), Report,
│                                     # Geospatial (OSMDroid), Analytics, Advisory, Assistant, Alerts, Profile
├── Data/
│   ├── agrovision/                   # FastAPI backend (port 8000)
│   │   ├── app/
│   │   │   ├── main.py               # FastAPI app, static mounts, daily prediction scheduler
│   │   │   ├── config.py             # Paths, model/SAHI thresholds, Firebase & bridge config
│   │   │   ├── database.py           # Async SQLAlchemy + SQLite schema migrations
│   │   │   ├── models/               # Farmer, Farm, PhoneOtpChallenge, Reports, Notifications
│   │   │   ├── routers/              # auth, crops, farms, predict, reports, analytics,
│   │   │   │                         # geospatial, chat, voice, sms, feedback, notifications
│   │   │   ├── schemas/              # Pydantic request/response contracts
│   │   │   └── services/             # Vision AI, Risk, Weather, Market, Messaging, Voice
│   │   └── tests/                    # test_api, test_phase2, test_phase3, test_phone_auth,
│   │                                 # test_risk, test_advisory, test_vision
│   ├── pest_vision_model.keras       # Trained 54-class EfficientNetV2B0 model
│   ├── model_classes.json            # Canonical 54-class label mapping
│   ├── vision_v3_eval.json           # Held-out test metrics & per-class evaluation report
│   └── *.csv / *.xlsx                # 104-crop agronomic, climate, soil, water-table & mandi data
├── whatsapp_bridge/                  # Baileys WhatsApp Multi-Device Node.js bridge (port 8005)
│   ├── server.js
│   └── package.json
├── prototype_hardware/               # Interactive 3D hardware lab HTML prototypes
├── Presentation/                     # Pitch deck (.pptx) & demo video (.mp4)
└── AGROVISION_Project_Report.*       # Project documentation, design system & architecture diagrams
```

---

## Running the Backend, Web App & WhatsApp Bridge (Windows)

### Prerequisites
- **Python 3.10+** (`Data\venv`)
- **Node.js 18+** (`whatsapp_bridge` and `prototype\build.js`)

### Option 1: 1-Click Full Stack Launcher
Double-click **`START_ALL.bat`** in the root folder. It checks ports `8005`, `8000`, and `3000`, starts any stopped service in its own console window, and opens `http://localhost:3000`.

### Option 2: Manual Startup

1. **WhatsApp Bridge (`http://127.0.0.1:8005`)**:
   ```powershell
   cd whatsapp_bridge
   npm install   # first time only
   node server.js
   ```

2. **FastAPI Backend (`http://localhost:8000`)**:
   ```powershell
   cd Data\agrovision
   ..\venv\Scripts\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8000
   ```
   Interactive API documentation: `http://localhost:8000/docs`.

3. **Web Frontend (`http://localhost:3000`)**:
   ```powershell
   cd prototype
   ..\Data\venv\Scripts\python.exe -m http.server 3000
   ```
   Open **`http://localhost:3000`** *(Firebase Google Sign-In expects `localhost:3000` or `localhost:8000`)*.

### Rebuilding Web Frontend JSX
After editing `prototype/js/app.jsx`:
```powershell
cd prototype
node build.js
```

---

## Running the Native Android App (`android-app/`)

1. Start the **FastAPI Backend** (`port 8000`) and **WhatsApp Bridge** (`port 8005`) on your machine.
2. Open **`android-app/`** in **Android Studio** (uses Kotlin `2.2.10`, AGP `9.5.3`, Compose BOM `2026.02.01`, `minSdk 26`, `targetSdk 37`).
3. **Backend Connectivity**:
   - **Emulator**: automatically targets `http://10.0.2.2:8000/`.
   - **Physical Device (USB)**: run `adb reverse tcp:8000 tcp:8000` to use `http://127.0.0.1:8000/`, or connect over Wi-Fi/Hotspot (`BaseUrlProvider` auto-probes compile-time `LAN_BASE_URLS` and local subnet peers, and `ServerConnectionCard` lets you test/override the URL in-app).
4. **Optional Firebase Google Sign-In Setup**:
   - The project builds without `google-services.json` (`app/build.gradle.kts` conditionally applies `com.google.gms.google-services`).
   - To enable Google Sign-In on Android, register `com.agrovision.app` with your debug SHA-1 (`./gradlew signingReport`) in Firebase Console (`agrovision-agritech-26180`) and place the downloaded file at `android-app/app/google-services.json`.

---

## Cloud Hosting for 24/7 Mobile Access (\$0 Free Tier)

If you want both the **web app** and **Android app** to work on mobile data even when your laptop is powered off—with persistent database storage:

1. **Permanent Postgres Database (Neon Free Tier)**:
   - Create a free project at [neon.tech](https://neon.tech) and copy the connection string (`postgresql://...?sslmode=require`).
   - `Data/agrovision/app/config.py` automatically converts it for `asyncpg` (`postgresql+asyncpg://`) and skips SQLite `PRAGMA` migrations on Postgres.
2. **Backend + WhatsApp Bridge (Hugging Face Spaces — Docker, 16 GB RAM Free)**:
   - Create a **Docker (Blank)** Space on [huggingface.co/spaces](https://huggingface.co/spaces) (`port 7860`, root `Dockerfile` + `docker-start.sh`).
   - Add Space **Secrets** / **Variables**: `DATABASE_URL` (Neon URL), `AGROVISION_AUTH_SECRET` (random hex string), `FIXED_SENDER_PHONE=9046249846`, `DEFAULT_TEST_PHONE=9382657200`.
3. **Web Frontend (Vercel Free Tier)**:
   - `prototype/vercel.json` proxies `/api/*` and `/uploads/*` to `https://laptop-idq4639e.tail356370.ts.net` (Tailscale Funnel to local port `8000`) or your cloud backend URL.
   - In Vercel, import `adhayandam-creator/Agrovision` with **Root Directory** = `prototype`, **Framework Preset** = `Other`, **Build Command** = None.
   - Add your `<project>.vercel.app` domain in **Firebase Console (`agrovision-agritech-26180`) → Authentication → Settings → Authorized domains**.
4. **Native Android App (`android-app/`)**:
   - `BaseUrlProvider` automatically tries local USB/LAN URLs first and falls back to `https://laptop-idq4639e.tail356370.ts.net/` on mobile data (or enter a custom URL in **Server Connection**).

---

## Environment Variables (`Data/agrovision/.env`)

Create `Data/agrovision/.env` (git-ignored) to configure optional overrides:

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
..\venv\Scripts\python.exe tests\test_phone_auth.py
..\venv\Scripts\python.exe tests\test_api.py
..\venv\Scripts\python.exe tests\test_phase2.py
..\venv\Scripts\python.exe tests\test_phase3.py
..\venv\Scripts\python.exe tests\test_risk.py
..\venv\Scripts\python.exe tests\test_advisory.py
```

And for Android unit tests from `android-app`:

```powershell
.\gradlew testDebugUnitTest
```
