# 🌾 AGROVISION — Master Application Implementation Plan (plan.md)
### Complete Engineering Blueprint for Cross-Platform Mobile & Web Agritech App
*Version 3.0 | Future Agritech — AGROVISION Initiative*  
*Project Lead: Adhayan Dam & Team | SIH PS 26180 | VIVO Ignite Top 100*

---

## 1. System Architecture & Tech Stack Matrix

```mermaid
flowchart TD
    subgraph CLIENT ["1. CLIENT LAYER (Mobile App & Web)"]
        M1["React Native (Expo Go / SDK 51)"]
        M2["Tailwind CSS / NativeWind Styling"]
        M3["Leaflet.js / React-Native-Maps (1080p GIS)"]
        M4["Audio Recorder & Native Voice Player"]
    end

    subgraph API_GATEWAY ["2. API & APPLICATION GATEWAY (FastAPI)"]
        G1["FastAPI Async REST Engine (Python 3.11)"]
        G2["SQLAlchemy Async ORM (SQLite / PostgreSQL)"]
        G3["Uvicorn High-Concurrency Worker Pool"]
    end

    subgraph AI_PIPELINE ["3. MULTIMODAL AI & PHYSICS CORE"]
        A1["MobileNetV2 Vision Classifier (69.6k Images, 12 Classes)"]
        A2["SAHI (Slicing Aided Hyper Inference) Optical Patch Engine"]
        A3["OpenCV Pre-Inference Botanical & Biometric Guards"]
        A4["Virtual LWD Thermodynamic Dew-Point Condensation Engine"]
        A5["Scikit-Learn Tabular Soil-NPK Feasibility Engine"]
    end

    subgraph HARDWARE_IOT ["4. EDGE IOT SENSING (AGRIVANTA S1)"]
        H1["Industrial 7-in-1 Soil Probe (NPK, pH, EC, Moisture, Temp)"]
        H2["Sub-Canopy SHT40 Aspirated Temp/RH Sensor"]
        H3["Edge Controller (STM32 / Raspberry Pi)"]
        H4["4G Cat-4 LTE Modem + LoRa Fallback + SQLite Buffer"]
    end

    subgraph DELIVERY ["5. MULTILINGUAL VERNACULAR DISPATCH"]
        D1["WhatsApp Cloud API / Direct Voice Dispatch"]
        D2["Automated SMS Gateway (Low-Bandwidth Formatted Alerts)"]
        D3["Native Audio TTS Stream (7+ Indian Languages)"]
    end

    CLIENT <-->|HTTPS / JSON REST API| API_GATEWAY
    API_GATEWAY <--> AI_PIPELINE
    HARDWARE_IOT -->|Modbus RTU -> JSON Telemetry Uplink| API_GATEWAY
    API_GATEWAY --> DELIVERY
    DELIVERY -.->|Voice Notes & SMS| CLIENT
```

### Complete Technology Matrix

| Sub-System | Primary Technology | Purpose & Responsibility |
| :--- | :--- | :--- |
| **Mobile App Client** | **React Native + Expo SDK** | Cross-platform iOS & Android mobile application with instant camera access, offline caching, and responsive UI. |
| **Styling & UI Kit** | **NativeWind / Tailwind CSS** | Clean, accessible mobile design system with high-contrast buttons, tactile cards, and vernacular typography. |
| **GIS Mapping** | **Leaflet.js / WebView / RN-Maps** | 1080p high-DPI sub-meter orthophoto imagery (`scale=2`, 512px physical tiles), cadastral plot boundaries, and sensor nodes. |
| **Backend Engine** | **FastAPI (Python 3.11)** | High-throughput asynchronous REST API for diagnosis, telemetry streams, GIS queries, and audio delivery. |
| **Database** | **SQLite (Edge) / PostgreSQL (Cloud)** | Relational storage for farm profiles, diagnostic reports, in-situ sensor logs, and user feedback. |
| **Vision AI Model** | **TensorFlow / MobileNetV2** | Lightweight deep CNN trained on 69,600 verified agricultural images across 12 distinct crop pathology classes. |
| **Vision Slicing** | **SAHI (Slicing Aided Hyper Inference)** | Slices high-res photos into overlapping 224x224 patches to catch microscopic fungal spores without downscale blur. |
| **Computer Vision Guard**| **OpenCV (`cv2`)** | Haar cascade biometric filters (face/torso rejection) + HSV chlorophyll thresholds to prevent non-crop false alarms. |
| **Thermodynamic Model** | **Virtual LWD Algorithm** | Magnus-Tetens dew point depression physics predicting spore germination 48–72 hours before visible symptoms. |
| **Voice & Vernacular** | **gTTS / Fast2SMS / WhatsApp API** | Pushes 30-second localized voice advisories and SMS messages in Bengali, Hindi, Tamil, Telugu, Punjabi, Marathi, English. |
| **Edge Hardware Node** | **AGRIVANTA S1 (STM32 / RPi)** | Sub-canopy sensor sentry node running RS-485 Modbus RTU, 1D Kalman drift filter, and cellular/LoRa fallback. |

---

## 2. Database Schema & Data Models

### 2.1 Entity Relationship Diagram

```
+-------------------+       +---------------------+       +----------------------+
|       Farms       | 1   * |   RiskAssessments   | 1   1 |     CropReports      |
+-------------------+ <---- +---------------------+ <---> +----------------------+
| farm_id (PK)      |       | assessment_id (PK)  |       | report_id (PK)       |
| farmer_name       |       | farm_id (FK)        |       | assessment_id (FK)   |
| phone_number      |       | timestamp           |       | condition_detected   |
| latitude          |       | canopy_temp         |       | confidence_score     |
| longitude         |       | relative_humidity   |       | severity_level       |
| current_crop      |       | dew_point_depress   |       | chemical_remedy      |
| crop_stage        |       | soil_n, p, k, ph    |       | bio_rational_remedy  |
| boundary_geojson  |       | soil_moisture       |       | phi_safety_days      |
+-------------------+       | virtual_lwd_hours   |       | spray_window_hours   |
                            | risk_score (0-100)  |       +----------------------+
                            +---------------------+                  | 1
                                                                     |
                                                                     v *
                                                          +----------------------+
                                                          |   SMSNotifications   |
                                                          +----------------------+
                                                          | sms_id (PK)          |
                                                          | report_id (FK)       |
                                                          | recipient_phone      |
                                                          | language_code        |
                                                          | status (Sent/Failed) |
                                                          +----------------------+
```

### 2.2 Core Database Tables (SQLAlchemy Specification)

1. **`farms`**: Stores cadastral parcel info, GPS coordinates, farmer contact, active crop species, and cultivation cycle dates.
2. **`risk_assessments`**: Ingests periodic telemetry from AGRIVANTA S1 (NPK, pH, EC, canopy temperature, humidity, calculated dew point depression, and leaf wetness hours).
3. **`crop_reports`**: Stores vision inference results, diagnosis confidence, severity classifications, recommended bio-rational and chemical treatments, and Pre-Harvest Interval (PHI) safety windows.
4. **`sms_notifications`**: Logs outgoing vernacular SMS and WhatsApp dispatches, delivery statuses, and farmer feedback.

---

## 3. Backend Architecture & API Specifications (FastAPI)

### 3.1 Directory Structure
```
agrovision/
├── app/
│   ├── config.py              # Environment variables, model file paths, thresholds
│   ├── database.py            # Async SQLAlchemy engine & session factory
│   ├── main.py                # FastAPI app initialization, middleware, routes mounting
│   ├── models/                # SQLAlchemy database models
│   │   ├── farm.py
│   │   ├── telemetry.py
│   │   └── report.py
│   ├── routers/               # Modular API endpoint routers
│   │   ├── diagnosis.py       # POST /api/predict (Multi-shot SAHI vision inference)
│   │   ├── chat.py            # POST /api/chat (Vernacular AI farming assistant)
│   │   ├── geospatial.py      # GET /api/geospatial/* (1080p GIS farms, boundaries, layers)
│   │   ├── voice.py           # GET /api/voice/tts, GET /api/voice/advisory-speech
│   │   ├── farms.py           # GET/POST /api/farms, GET /api/reports
│   │   └── feedback.py        # POST /api/feedback (Farmer treatment validation)
│   ├── services/              # Core business & algorithmic logic
│   │   ├── vision_service.py  # MobileNetV2 + SAHI patch extraction + OpenCV guards
│   │   ├── physics_service.py # Virtual LWD, Dew Point Depression, Degree-Hours
│   │   ├── voice_service.py   # Multi-language TTS streaming (MP3 generator)
│   │   └── sms_service.py     # Vernacular SMS/WhatsApp formatted dispatch
│   └── static/                # Web application assets (HTML5, Tailwind, Leaflet)
├── pest_vision_model.keras    # Trained MobileNetV2 neural network weights
├── model_classes.json         # 12-class target label registry
└── run_agrovision.py          # Standalone Uvicorn launcher with auto-browser trigger
```

### 3.2 Primary REST Endpoints

| Method | Endpoint | Description | Input / Parameters | Response Structure |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Service and Model readiness check | None | `{"status": "healthy", "vision_ai_ready": true, "classes": [...]}` |
| `POST` | `/api/predict` | Multi-image SAHI leaf diagnosis | Multipart Form: `files` (1-5), `crop_type`, `crop_stage`, `language` | `{"report_id": "...", "condition": "late_blight", "confidence": 98.4, "remedies": {...}}` |
| `POST` | `/api/chat` | Multilingual AI Kisan advisory | JSON: `message`, `crop_type`, `crop_stage`, `language` | `{"reply": "...", "audio_readout_text": "...", "audio_url": "..."}` |
| `GET` | `/api/voice/tts` | Real-time native MP3 audio stream | Query: `text`, `lang` (`hi`, `bn`, `ta`, `te`, `pa`, `mr`, `en`) | `audio/mpeg` stream (30-second localized voice note) |
| `GET` | `/api/geospatial/farms` | Vector GeoJSON farm feature collection | Query: `crop`, `risk`, `limit` | GeoJSON FeatureCollection with coordinates & sensor telemetry |
| `GET` | `/api/geospatial/layers`| Map basemap and overlay availability | None | Active base layers (Clean 1080p Sat, Hybrid, Retina Street) |
| `POST`| `/api/feedback`| Records treatment outcome from farmer | JSON: `report_id`, `outcome` ("Yes"/"No"), `comments` | `{"status": "recorded", "outcome": "Yes"}` |

---

## 4. Mobile Application Blueprint (React Native / Expo)

### 4.1 Screen Architecture & User Navigation Flow

```
+---------------------------------------------------------------------------------+
|                                 APP ROOT                                        |
|                       (Tabs / Stack Navigation)                                 |
+---------------------------------------------------------------------------------+
          |                    |                     |                     |
          v                    v                     v                     v
   [ 1. DASHBOARD ]     [ 2. SCAN LEAF ]      [ 3. GIS MAP ]       [ 4. ASSISTANT ]
   - Weather Pill       - Camera capture      - 1080p Satellite    - Voice Mic
   - Active Alerts      - Multi-shot gallery  - Plot boundaries    - Native Language
   - Farm Tasks         - SAHI diagnosis      - Risk Hotspots      - Quick Action
   - In-Situ Probes     - Bio-IPM Advisory    - GPS Locator        - Step-by-Step
```

### 4.2 Screen-by-Screen Specification

#### Screen 1: Executive Dashboard & Live Farm Triage
* **Visual Components**:
  * Top navigation bar with active farm selector, language selector (`En | हिं | বাং | த | తె`), and syncing indicator.
  * *Microclimate Barometer Pill*: Displays ambient temperature, relative humidity, and canopy condensation status.
  * *High-Risk Alert Banner*: Fires when Virtual LWD detects spore-germination conditions.
  * *Sensor Telemetry Matrix*: Visual gauges for NPK (mg/kg), soil pH, moisture percentage, and EC.
  * *Action Checklist*: Prioritized daily tasks with checkable completion toggles.

#### Screen 2: Multi-Shot AI Vision Leaf Scanner
* **Visual Components**:
  * Full-screen viewfinder with camera capture button, flash toggle, and gallery selector.
  * *Multi-Shot Tray*: Allows farmers to shoot 1 to 5 sequential leaf photos (top, underside, stem) to form a diagnostic batch.
  * *Pre-Inference Guard*: Instant visual feedback if OpenCV detects human skin or low green chroma ("Please aim at crop foliage").
  * *Result Modal*:
    * Identified condition name with bilingual local translation.
    * Confidence gauge (e.g., `98.4% Confidence`).
    * Severity badge (`CRITICAL HAZARD` / `MODERATE RISK` / `OPTIMAL HEALTH`).
    * 3-Tier Staged Action Plan: Tier 1 Bio-rational vs. Tier 3 Chemical with exact dosage per 15L backpack pump.
    * Safety countdown badge: Pre-Harvest Interval (PHI) in days.
    * "Send WhatsApp Alert" and "Read Aloud" voice buttons.

#### Screen 3: Pre-Symptomatic Crop Health & Bio-IPM Advisory
* **Visual Components**:
  * Crop selector dropdown (Rice, Wheat, Potato, Tomato, Maize, Cotton) with growth stage chips (Seedling, Vegetative, Flowering, Fruiting).
  * *Dosage Calculator*: Farmer enters their plot size in acres; app computes exact grams/liters of bio-fungicide required.
  * *Spray Window Gauge*: Compares live wind velocity and rainfall forecasts to confirm whether today is safe for foliar spraying.

#### Screen 4: 1080p High-DPI GIS Farm Grid
* **Visual Components**:
  * Leaflet / Mapbox map container loaded with Google 1080p Double-Density Satellite tiles (`lyrs=s&scale=2`, 512px).
  * Toggleable base layers: `🛰️ 1080p Sat`, `🏷️ 1080p Hybrid`, `🗺️ 1080p Street`.
  * Interactive vector overlays:
    * Farm node circles color-coded by threat level (Green = Safe, Orange = Moderate, Red = Outbreak).
    * Surveyed cadastral field boundary polygons.
    * 20-meter pesticide containment buffer circles around infected plots.
  * Floating inspector sheet displaying live probe telemetry upon tapping any field node.
  * "Locate My GPS" floating action button.

#### Screen 5: Predictive Analytics & Risk Curves
* **Visual Components**:
  * Interactive Chart.js graphs displaying 7-day disease risk progression.
  * Dual-axis historical rainfall vs. temperature curve.
  * Root-zone soil moisture trendline against the 35% crop wilting threshold.
  * Data provenance labels distinguishing verified in-situ observations from predictive algorithms.

#### Screen 6: Vernacular Voice Kisan Assistant
* **Visual Components**:
  * Prominent microphone button with pulsing audio recording animation.
  * Quick-action shortcut chips: `🌾 Diagnose Crop`, `🌦️ Check Weather`, `🧪 Fertilizer Advice`, `🛡️ Safety Rules`.
  * Conversational chat bubble list with automatic audio playback button on every bot reply.
  * Clarifying question prompts when crop type or growth stage is missing from the query.

---

## 5. IoT Edge Sentry Blueprint (AGRIVANTA S1)

```
+----------------------------------------------------------------------------+
|                        AGRIVANTA S1 EDGE SENTRY                            |
|                                                                            |
|  [ 20W Monocrystalline Solar Panel ]                                      |
|                  |                                                         |
|  [ MPPT Solar Charge Controller ] -----> [ 12V 7Ah LiFePO4 Battery ]       |
|                  |                                                         |
|  [ Step-Down Buck Converters: 5V 3A / 3.3V ]                               |
|                  |                                                         |
|  +----------------------------------------------------------------------+  |
|  | Microcontroller: STM32F4 / Raspberry Pi (Hardened Linux)             |  |
|  | - 1D Kalman Drift Filter for Sensor Calibration                      |  |
|  | - Virtual LWD Dew Point Depression Engine                             |  |
|  | - SQLite Local Circular Buffer (Offline Storage)                    |  |
|  +----------------------------------------------------------------------+  |
|            |                                              |                |
|  [ RS-485 MAX485 Transceiver ]               [ 4G LTE HAT + GNSS ]         |
|            |                                              |                |
|  +---------------------------+              +---------------------------+  |
|  | 7-in-1 Soil Sensor        |              | Waveshare A7670C / LoRa   |  |
|  | NPK, pH, EC, Temp, Moist  |              | High-Gain Omni Antenna    |  |
|  +---------------------------+              +---------------------------+  |
|                                                                            |
|  [ IP67 Weatherproof Enclosure with Aspirated Radiation Chamber ]          |
+----------------------------------------------------------------------------+
```

### Edge Firmware Execution Loop (Pseudocode)
```python
# Every 10 Minutes:
1. Wake MCU from deep sleep.
2. Read SHT40 canopy temperature (T) and relative humidity (RH).
3. Read RS-485 Modbus registers: N, P, K, pH, EC, Soil Moisture.
4. Apply 1D Kalman filter to smooth electrical noise and probe drift.
5. Compute Dew Point Depression: DPD = T - (T - ((100 - RH) / 5)).
6. If DPD <= 2.0 or RH >= 88.0:
       Increment local leaf_wetness_minutes by 10.
   Else:
       Reset wetness duration if dry for > 60 minutes.
7. Compute Sporulation Degree-Hours for target crop pathogens.
8. Store payload in local SQLite FIFO database.
9. Check 4G network connection:
       If Connected: Flush all pending SQLite records to FastAPI /api/telemetry.
       If Dead Zone: Keep safely buffered until signal restores.
10. Return to ultra-low-power sleep mode.
```

---

## 6. Implementation Roadmap: 5 Actionable Phases

### Phase 1: Foundation & Backend Services (Days 1–5)
- [ ] Set up Python virtual environment and install dependencies (`fastapi`, `uvicorn`, `sqlalchemy`, `aiosqlite`, `pydantic`, `tensorflow`, `opencv-python`).
- [ ] Create database models (`farms`, `risk_assessments`, `crop_reports`, `sms_notifications`).
- [ ] Build and verify baseline FastAPI endpoints (`/api/health`, `/api/farms`, `/api/reports`).
- [ ] Connect SQLite database with asynchronous SQLAlchemy session handling.

### Phase 2: AI Pipeline & Physical Modeling Integration (Days 6–10)
- [ ] Integrate `pest_vision_model.keras` into `app/services/vision_service.py`.
- [ ] Implement SAHI patch-slicing logic (overlapping 224x224 crops with confidence weighting).
- [ ] Add OpenCV Haar cascade face/torso detector and HSV foliar chlorophyll checks.
- [ ] Implement the Virtual LWD dew-point condensation engine and 3-Tier Bio-IPM treatment tables.
- [ ] Run automated regression test suite (`test_api.py`) to confirm 200 OK across all pipelines.

### Phase 3: Mobile App Scaffolding & Navigation (Days 11–15)
- [ ] Initialize React Native project using Expo: `npx create-expo-app agrovision-mobile`.
- [ ] Install dependencies: `nativewind`, `tailwindcss`, `expo-camera`, `expo-image-picker`, `expo-av`, `react-native-svg`, `@react-navigation/native`.
- [ ] Configure `DEFAULT_HOST_URL` pointing to backend local LAN IP (`http://<LAN_IP>:8000`).
- [ ] Build 4-tab bottom navigation (`Dashboard`, `Scan Leaf`, `GIS Map`, `Assistant`).

### Phase 4: Screen Development & Native Integrations (Days 16–22)
- [ ] **Build Screen 1 (Dashboard)**: Metric cards, weather barometer, active alert toasts.
- [ ] **Build Screen 2 (Leaf Scanner)**: Camera integration, multi-shot thumbnail tray, diagnosis modal with PHI safety badges.
- [ ] **Build Screen 3 (1080p GIS Map)**: High-DPI Leaflet layer integration, farm pins, boundary polygons.
- [ ] **Build Screen 4 (Predictive Charts)**: Historical risk trends and microclimate curves.
- [ ] **Build Screen 5 (Voice Assistant)**: Audio recording via microphone, language selector, and streaming MP3 audio playback.

### Phase 5: Hardening, Telemetry Sync & Deployment (Days 23–30)
- [ ] Implement offline caching: store diagnosis reports and farm data in React Native AsyncStorage.
- [ ] Test real-time SMS dispatch and WhatsApp click-to-chat deep links.
- [ ] Validate end-to-end flow on physical Android and iOS devices using Expo Go.
- [ ] Deploy FastAPI backend to cloud container (Docker / AWS / Render / GCP) with PostgreSQL backend.
- [ ] Generate production mobile APK/bundle using Expo EAS Build (`eas build -p android`).

---

## 7. Verification & Definition of Done

The application is deemed **complete and production-ready** when:
1. **Vision Inference SLA**: An uploaded photo produces an accurate diagnosis with severity score in **<2.5 seconds**.
2. **Biometric Guard**: Pointing the camera at a human face or room returns an immediate rejection notice and refuses to run false disease diagnosis.
3. **Pre-Symptomatic Early Warning**: Simulating high humidity ($RH \ge 88\%$) triggers a Virtual LWD spore alert **before** any foliar damage is recorded.
4. **Voice Playback in Native Dialects**: Every bot recommendation plays back clean, natural-sounding audio in Hindi, Bengali, Tamil, Telugu, and English.
5. **1080p GIS Map Sharpness**: The map renders sub-meter satellite tiles without pixelation or watermark errors up to zoom level 21x.
6. **Zero Data Loss**: Disconnecting the network during data entry buffers actions locally and synchronizes cleanly upon reconnection.
