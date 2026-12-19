# 🌾 AGROVISION (Future Agritech Initiative) — Comprehensive Project Report
### End-to-End Multimodal Agricultural Intelligence, Edge Pathology Diagnostics, Geospatial Contagion Surveillance, and Multilingual Rural Advisory Platform

---

**Project Title**: AGROVISION — Future Agritech  
**Document Type**: Complete Technical & Architectural Project Report  
**Target Domain**: Precision Agriculture, Computer Vision, Edge Telemetry, Agro-Informatics & Rural Accessibility  
**Ecosystem Scope**: Minimalist Web Application Prototype, Production FastAPI Server, Edge/Fog CLI Engine, Agronomist Analytics Dashboard & Mobile WebView Bridge  
**Target Stakeholders**: Indian Smallholder Farmers, Village Extension Workers, Agronomists, Farmer Producer Organizations (FPOs), and Krishi Vigyan Kendras (KVKs)  

---

## 1. Executive Summary

Smallholder farmers form the backbone of Indian agriculture, yet they face persistent yield instability caused by foliar fungal outbreaks, bacterial blights, viral vectors, and destructive caterpillar or sap-sucking pests. Because qualified agricultural extension personnel are scarce relative to the rural farming population, tissue diagnostics frequently arrive days or weeks after initial infection. Without accurate identification at the field boundary, growers often resort to blind, broad-spectrum chemical spraying—driving up input debt, accelerating pathogen resistance, contaminating local aquifers, and damaging beneficial pollinator and predator populations.

**AGROVISION (Future Agritech)** addresses these interconnected challenges through a cohesive cyber-physical intelligence platform built specifically for rural Indian operational conditions. Rather than acting as a single isolated tool, the project unifies deep-learning optical inspection, tabular soil and crop suitability intelligence, environmental threshold monitoring, open-source geospatial surveillance, market price benchmarking, and accessible multilingual guidance into a single platform.

### Core Platform Pillars
1. **Multimodal Vision Pathology Lab**: Powered by a compact neural network trained on **69,600 foliar images across 12 distinct classes**, augmented with **Slicing Aided Hyper Inference (SAHI)** to catch early lesions and tiny insects across multi-angle leaf captures, paired with non-crop rejection safeguards.
2. **Pre-Symptomatic Environmental & Risk Intelligence**: Evaluates microclimate conditions—ambient temperature, relative humidity, rainfall, and moisture retention—against crop-specific thresholds to flag blight and pest conditions before widespread foliar damage manifests, with full uncertainty transparency separating observed telemetry from modeled estimates.
3. **104-Crop Agronomic Knowledge Graph**: Consolidates soil nutrient stoichiometry (Nitrogen, Phosphorus, Potassium, pH), moisture limits, critical thermal stress bounds, micronutrient deficiency symptoms, fertilizer schedules, biodiversity interactions, and agrochemical safety intervals (**Pre-Harvest Interval / PHI**) across **104 agricultural crops**.
4. **Zero-API-Cost Open Geospatial Surveillance**: Renders multi-layer interactive Leaflet field maps (OpenStreetMap, OpenTopoMap, Satellite Orthophoto, and high-contrast clean layers) covering **441 surveyed blocks and parcels across West Bengal and Punjab**, complete with 5 km epidemiological contagion rings, cadastral survey availability status, and regional basin jump presets.
5. **Vernacular Voice, SMS & Trilingual Interface Accessibility**: Features instantaneous zero-reload UI localization across **English, Hindi (हिन्दी), and Punjabi (ਪੰਜਾਬੀ)**, native browser voice recognition and audio briefings, server-side MP3 speech synthesis across **7 Indian languages**, and structured SMS advisories designed for low-bandwidth 2G belts.
6. **Hybrid Cloud & Offline-Resilient Execution**: Operates seamlessly both when connected to the live Python FastAPI backend (`agrovision.db` persistence, live Open-Meteo weather integration, Keras inference) and in standalone client or edge-fog modes when cellular or server connectivity is unavailable.

---

## 2. Problem Statement & Design Objectives

### 2.1 Ground Challenges in Indian Smallholder Agriculture
- **Diagnostic Latency**: Sending physical plant specimens to district agricultural laboratories takes several days, during which windborne fungal spores and migrating larvae can spread across adjacent smallholder plots.
- **Unregulated Chemical Misuse**: Treating a sap-sucking insect infestation with an incompatible fungicide—or ignoring static waiting intervals before harvest—wastes scarce seasonal capital and leaves hazardous chemical residues on marketed produce.
- **Fragmented Agronomic Context**: Farmers rarely have simultaneous visibility into how their local block's soil texture, water-table depth, seasonal climate norms, fertilizer schedule, and current Mandi spot price interact with an immediate disease observation.
- **Digital & Linguistic Exclusion**: Many technical agritech dashboards rely strictly on English terminology, assume continuous high-speed internet, require expensive proprietary mapping licenses, or suffer poor readability under direct midday field sunlight.
- **Camera Misuse & False Positives**: Naive leaf scanners attempt to classify indoor walls, bare soil, or human faces/torsos as crop diseases if no non-agricultural scene filtering is enforced.

### 2.2 Engineering Objectives
To solve these real-world constraints, AGROVISION was engineered around six core objectives:
1. Deliver rapid leaf and pest triage at the farm edge while explicitly rejecting non-agricultural scenes and escalating low-confidence cases to KVK experts.
2. Prioritize ecological and bio-rational pest management (Bio-IPM) ahead of targeted synthetic agrochemicals, always paired with safe spray-window validation and statutory Pre-Harvest Interval guidance.
3. Bridge visual diagnosis directly with plot-level NPK balance, pH, micronutrient remediation, and regional groundwater status across 104 crops.
4. Guarantee accessibility across literacy and language barriers through structured short-step guidance, icons, voice narration, voice input, and formatted rural SMS alerts.
5. Eliminate recurring commercial SaaS dependencies on mapping and weather layers through open-source cartography and local telemetry fallbacks.
6. Maintain a high-contrast, glare-friendly minimalist interface usable on both laptops and mobile devices.

---

## 3. System Architecture & Ecosystem Editions

The repository is organized as a modular, multi-interface platform where shared AI models, CSV/Excel agronomic datasets, and diagnostic rules power four complementary interfaces depending on the user's connectivity and hardware setup.

```mermaid
flowchart TB
    subgraph DATA ["1. CORE DATA & MODEL ASSETS (Data/)"]
        D1["69,600-Image Dataset (12 Classes)"]
        D2["MobileNetV2 Model (pest_vision_model.keras)"]
        D3["441-Block GIS, Soil & Water Tables"]
        D4["104 Crops CSV & 6 Reference Workbooks (.xlsx)"]
    end

    subgraph ENGINE ["2. PYTHON BACKEND & EDGE SERVICES"]
        S1["FastAPI ASGI Server (Data/agrovision/app/)"]
        S2["Vision & SAHI Service + Risk & Advisory Services"]
        S3["104-Crops Registry, Weather & Sporulation Sim"]
        S4["Chat NLP, gTTS Voice Stream & SMS Gateway"]
        S5["Async SQLite Persistence (agrovision.db)"]
        S6["Edge Fog CLI Sentry (Future_Agritech_Fog_Final.py)"]
    end

    subgraph CLIENTS ["3. USER INTERFACES & CHANNELS"]
        U1["React 18 Minimalist Web App (prototype/ & static/)"]
        U2["Streamlit Agronomist Dashboard (dashboard_2.py)"]
        U3["Expo Mobile WebView Companion (Archived Mobile Bridge)"]
        U4["Cellular SMS & Spoken MP3 Audio Channels"]
    end

    DATA --> ENGINE
    S1 <-->|"REST JSON / Multipart Upload"| U1
    S1 <-->|"LAN Wi-Fi Host Bridge"| U3
    S4 --> U4
    DATA --> S6
    DATA --> U2
```

### 3.1 Inventory of Project Deliverables in the Workspace
| Edition / Component | Primary Location | Runtime Technology | Primary Purpose & Operational Role |
| :--- | :--- | :--- | :--- |
| **Web Command Platform** | `prototype/` and mirrored under `Data/agrovision/app/static/prototype/` | React 18, Tailwind CSS, Babel, Leaflet.js | Primary responsive web application featuring authentication gate, multi-parcel dashboard, diagnosis lab, open GIS map, climate sandbox, 104 crops directory, and trilingual voice/chat UI. |
| **Production REST Backend** | `Data/agrovision/` (`run_agrovision.py`, `app/main.py`) | Python, FastAPI, Uvicorn, SQLAlchemy (`aiosqlite`), TensorFlow/Keras, OpenCV, gTTS | High-concurrency ASGI backend exposing 11 functional API routers, performing SAHI vision inference, resolving weather/soil context, persisting farmer records in SQLite, and streaming vernacular audio. |
| **Edge / Fog CLI System** | `Data/Future_Agritech_Fog_Final.py` | Python, Scikit-Learn (`SVC`, `LinearRegression`), OpenCV, TensorFlow | Standalone terminal and automated batch grid tool for regional setup (State → District → Block), hardware sensor simulation, scenario-based crop feasibility, and local SAHI inference with JSON export. |
| **Agronomist Dashboard** | `Data/dashboard_2.py` | Streamlit, Scikit-Learn, Pandas, PIL | Multi-section internal analytics interface for agronomists to review agrochemical prescriptions, biodiversity tables, soil profiles, and local pest diagnostics. |
| **Mobile Bridge & Launchers** | `launch_live.py`, `START_AGROVISION_LIVE.bat`, `RUN_ON_LAPTOP.bat`, `archive/mobile_app/` | Windows Batch, Python Launcher, Expo / React Native WebView | One-click laptop launchers and an archived React Native Expo WebView wrapper (`App.js`) with automated LAN IP synchronization and QR provisioning (`expo_go_qr.png`). |

---

## 4. Data Ecosystem, Dataset Engineering & Knowledge Bases

A defining strength of AGROVISION is its deep integration of structured, multi-source agricultural data rather than hardcoding static mock tips.

### 4.1 Multi-Class Foliar Vision Dataset (69,600 Images)
Located in `Data/dataset/`, the vision dataset contains **69,600 balanced images** evenly distributed at **5,800 images per class** across **12 balanced categories** defined in `Data/model_classes.json`:

| Class Key | Common Crop / Condition Scope | Clinical Category |
| :--- | :--- | :--- |
| `aphids` | Wheat, Mustard, Barley, Cotton, Vegetables | Sap-Sucking Insect Pest |
| `armyworm` | Maize, Sorghum, Sugarcane, Cotton, Paddy | Lepidopteran Defoliator Larva |
| `bacterial_blight` | Paddy, Pomegranate, Cotton, Citrus | Bacterial Foliar / Vascular Disease |
| `healthy_leaf` | Healthy Foliar Canopy Control Baseline | Healthy Control |
| `late_blight` | Potato, Tomato, Solanaceous Crops | Oomycete Blight |
| `leaf_rust` | Wheat, Barley, Oats | Cereal Fungal Rust |
| `leaf_spot` | Groundnut, Pulses, Cotton | Fungal Necrotic Spot |
| `non_crop` | Indoor walls, rooms, random objects, non-leaf scenes | Out-of-Distribution / Scene Guard |
| `powdery_mildew` | Wheat, Grapes, Mango, Gourds, Peas | Superficial Spore Mildew |
| `sheath_blight` | Paddy, Maize, Barley | Soilborne Fungal Sheath Disease |
| `stem_borer` | Paddy, Sugarcane, Maize, Sorghum | Vascular Tiller Borer Larva |
| `yellow_mosaic` | Mungbean, Blackgram, Soybean, Okra | Whitefly-Transmitted Viral Disease |

#### Dataset Construction Pipeline (`archive/dataset_tooling/`)
Evolutionary dataset preparation scripts (`build_22k_dataset.py` → `build_33k_dataset.py` → `build_70k_dataset.py`, alongside seed harvesters `harvest_internet_seeds.py` and `harvest_non_crop_seeds.py`) trace how field captures and internet specimen seeds were systematically augmented via random orientation flips, rotations, multi-scale crops, brightness/contrast/color variations, and selective blur to handle real-world lighting and camera variations. Dedicated inclusion of real indoor room and torso captures inside `non_crop` seeds strengthens resilience against accidental camera activations.

### 4.2 Tabular Geospatial, Soil, Aquifer & Weather Datasets (`Data/`)
- **`gis_telemetry_2.csv` (441 Records)**: Covers 441 surveyed agricultural blocks and farm telemetry stations across **17 districts in West Bengal** (e.g., Bardhaman, Birbhum, Bankura, Hooghly, Nadia, Murshidabad, Darjeeling, Cooch Behar) and **23 districts in Punjab** (e.g., Ludhiana, Amritsar, Bathinda, Jalandhar, Patiala, Sangrur, Tarn Taran). Each row tracks GPS coordinates, Soil N-P-K, Soil pH, live soil moisture, temperature, relative humidity, rainfall, and baseline visual scout diagnosis.
- **`soil profile.csv` (441 Records)**: Maps block-level predominant soil textures (Alluvial, Clay Loam, Sandy Loam, etc.), water-holding capacity percentage, electrical conductivity (`dS/m`), and soil salinity status.
- **`water table.csv` (441 Records)**: Monitors block-level groundwater table depth (in meters) and aquifer depletion classification.
- **Climate Archives (`temp.csv`, `hu.csv`, `rain.csv`, `ph.csv`)**: State-level monthly records spanning 2018–2026 used by trend analytics and historical weather modeling.

### 4.3 Comprehensive 104-Crop Registry & Reference Workbooks
To move beyond generic 8-crop prototypes, AGROVISION merges seven distinct datasets into an authoritative **104-Crop Knowledge Graph** (`crops_service.py` on backend; `crops_104.json` / `crops_data.js` in the frontend):
1. **`crop.csv` (10,400 Rows)**: Balanced multi-feature dataset providing agronomic averages for Nitrogen, Phosphorus, Potassium, temperature, humidity, pH, rainfall, and specific recommended crop varieties across all 104 crops.
2. **`environmental_thresholds_3.csv` (104 Crops)**: Encodes irrigation trigger moisture levels, waterlogging danger ceilings, heat-stress and chilling injury temperatures, flood-risk rainfall limits, disease and pest outbreak climate bands, and custom heat/flood advisories.
3. **`Fertiliser.xlsx` (104 Crops)**: Standard crop-wise fertilizer formulations and application schedules.
4. **`Micronutrients.xlsx` (104 Crops)**: Critical trace nutrients (such as Zinc and Boron), visual deficiency symptoms, and foliar correction guidance.
5. **`Crop disease.xlsx` (104 Crops)**: Primary endemic disease threats and preventive agronomic practices for every listed crop.
6. **`agrochemicals.xlsx` (112 Entries)**: Verified registry linking target pests/diseases/weeds to active chemical ingredients, bio-rational/cultural alternatives, recommended hectare dosages, statutory **Pre-Harvest Interval (PHI)** waiting periods, and primary target crops.
7. **`Crop priority.xlsx` & `Flora Fauna.xlsx` (104 Crops Each)**: Tracks cropping season types, sowing and harvesting windows, multi-dimensional crop importance rankings (Economic, Nutritional, Agricultural, Cultural), and ecological companion species (beneficial fauna/flora vs. harmful pests/weeds).

---

## 5. Core Intelligence Modules & Methodologies *(Conceptual Architecture)*

*(Note: In accordance with reporting requirements, this section describes functional logic, architectural pipelines, and domain behavior conceptually without presenting mathematical working formulas.)*

### 5.1 Deep Learning Vision Pathology Pipeline (`vision_service.py` & `train_vision.py`)
- **Compact Convolutional Backbone**: Built on transfer learning with **MobileNetV2** (ImageNet pre-trained feature extractor) extended with in-graph data augmentation layers (random flips, rotations, zooms), global average pooling, dropout regularization, and a 12-class softmax output layer. The exported artifact (`pest_vision_model.keras`, ~9.8 MB) is lightweight enough to run locally on standard laptops or edge nodes without cloud GPUs.
- **Slicing Aided Hyper Inference (SAHI)**: Smartphone photos of an entire plant hide tiny aphids or early fungal pustules when shrunken directly to low model input dimensions. AGROVISION resolves this by evaluating both a global resized view of the uploaded leaf and a grid of overlapping local native-resolution optical patches. Predictions across all patches are aggregated using confidence-weighted pooling so faint early-stage infections in one leaf quadrant can still be identified accurately.
- **Multi-Angle Consensus**: The API supports uploading between **1 and 5 field photos** per diagnostic session (allowing top-leaf, underside, and stem views), averaging normalized class probabilities across all shots for higher field reliability.
- **Severity & Uncertainty Triage**: Based on identified pathogen aggressiveness (for example, rapid defoliators like Fall Armyworm vs. slower leaf spots) and detection confidence, cases are tagged with severity bands (`None`, `Low`, `Moderate`, `High`, `Critical`). Any confidence score falling below the safety cutoff triggers an explicit advisory caution instructing the farmer to verify with a local Krishi Vigyan Kendra officer prior to large-scale spraying.
- **Edge Fog Noise Suppression**: In the standalone `Future_Agritech_Fog_Final.py` pipeline, isolated single-patch anomalies on large multi-patch images are filtered out as background noise, requiring multi-patch corroboration before raising a critical pest alert.

### 5.2 Tabular Crop Suitability & Climate Stress Scenario Engine
Inside the Edge/Fog engine (`Future_Agritech_Fog_Final.py`) and Agronomist Dashboard (`dashboard_2.py`), a **Linear Support Vector Classifier (`SVC`)** trained on the 10,400-sample `crop.csv` repository evaluates a farm block's measured soil chemistry (N-P-K, pH) alongside projected seasonal weather (temperature, humidity, rainfall). Rather than outputting a single rigid crop choice, the engine evaluates three forward scenarios:
1. **Baseline Optimal Crop**: Best agronomic match for the block's expected conditions, paired with a suitable regional cultivar variety.
2. **Warmer / Drier Climate-Stress Adaptation**: Alternative drought- and heat-tolerant option should monsoon delays or temperature spikes occur.
3. **Cooler / Higher-Moisture Adaptation**: Wet-tolerant fallback should excessive rainfall occur.

Regional monthly weather baselines are simultaneously estimated using historical state records (`temp.csv`, `hu.csv`, `rain.csv`) via linear regression models calibrated per state.

### 5.3 Pre-Symptomatic Microclimate & Composite Risk Engine
- **Thermodynamic Leaf Wetness & Sporulation Analysis (`/api/analytics/sporulation-sim`)**: Physical wetness circuit boards deployed in crop canopies fail frequently due to soil splash, agrochemical oxidation, and mineral fouling. AGROVISION models foliar wetness virtually by evaluating proximity between ambient air temperature and condensation dew point alongside sustained elevated relative humidity and canopy wet duration hours. When conditions sustain pathogen incubation windows, the engine issues pre-symptomatic warnings 48 to 72 hours prior to necrotic lesion emergence.
- **Multi-Factor Risk Synthesis (`risk_service.py` & `/api/analytics/risk-synthesis`)**: Computes an actionable 0–100 field risk rating and categorical band (`Very Low` to `Very High`) by combining:
  - Optical vision classification and model confidence;
  - Crop-specific physiological thresholds (heat stress, chilling stress, flood rainfall, disease humidity/temperature overlap, dry pest outbreak bands);
  - Crop growth-stage sensitivity (heightened susceptibility during Flowering, Seedling, and Grain Filling stages);
  - Farmer-submitted visual symptom keywords (e.g., curling, holes, yellowing, worms in English or Hindi);
  - Soil salinity (`EC`), water-holding capacity, and aquifer depletion pressure.
- **Transparent Provenance & Uncertainty Auditing**: Every synthesized risk report explicitly separates:
  - *Verified Ground Truth* (in-situ soil NPK/pH/moisture probes, AWS temp/humidity stations, IMD archives, CGWB groundwater tables);
  - *Modeled Extrapolations* (condensation tracking, pathogen thermal suitability curves, stage vulnerability scaling);
  - *Known Variance & Unobserved Gaps* (monsoon cloud occlusion blocking optical NDVI satellites, absence of sub-meter LiDAR micro-topography, surface-only organic carbon scope).

### 5.4 Dual-Protocol Bio-IPM Advisory & Spray Window Verification
- **Bio-Rational Priority**: Matches identified pests and diseases against `agrochemicals.xlsx` and curated ICAR/PAU protocols to always surface ecological interventions first (cold-pressed Neem Oil 1500 ppm, NSKE 5%, *Trichoderma viride*, *Pseudomonas fluorescens*, *Bacillus thuringiensis*, yellow sticky traps, pheromone lures, ladybird beetle conservation, and bird perches).
- **Chemical Precision & Safety Guards**: When chemical intervention is warranted, provides specific active ingredients, clear dilution instructions, recommended sprayer nozzles, and statutory **Pre-Harvest Interval (PHI)** harvest wait periods.
- **Weather-Validated Spray Windows (`weather_service.py`)**: Queries the live **Open-Meteo API** for real-time farm coordinates—falling back smoothly to the nearest station in `gis_telemetry_2.csv` if offline—to block spraying during high wind speeds (preventing toxic drift) or imminent rain (preventing chemical wash-off).

---

## 6. Backend Engineering & REST API Architecture (`Data/agrovision/`)

### 6.1 Server Initialization & Storage Layer
- **Application Lifecycle (`app/main.py`)**: Initializes SQLite tables asynchronously via `database.py` (`sqlite+aiosqlite` in `agrovision.db`) and warms up the singleton `vision_ai_service` on startup, exposing static frontend builds and uploaded diagnostic specimens under `/static` and `/uploads`.
- **Normalized Relational Models (`app/models/`)**:
  - `Farmer` & `Farm`: UUID-keyed farmer accounts (name, indexed 10-digit phone, preferred language) linked one-to-many with cadastral plots (`farm_name`, coordinates, region, active crop, growth stage, soil type).
  - `DiseaseReport` & `ImageScan`: Master audit record storing workflow status (`CREATED`, `ANALYZED`, `CONFIRMED`, `UNRESOLVED`), symptoms, voice transcripts, and attached multi-shot image paths.
  - `Prediction`, `RiskAssessment`, & `Advisory`: Stores primary diagnosis, serialized class probability distributions, environmental/soil sensor snapshots (N, P, K, pH, moisture, temp, humidity, rain), contributing risk factors, bio-organic/chemical remedies, PHI days, and spray window advice.
  - `SMSNotification` & `FarmerFeedback`: Tracks cellular SMS advisory payloads, delivery status, and farmer field validation outcomes (`Yes`, `Partially`, `No`, `Not sure`) to close the human-in-the-loop audit cycle.

### 6.2 API Endpoint Matrix (11 Specialized Routers)
| Router Prefix | Purpose | Core Capabilities & Flows |
| :--- | :--- | :--- |
| `/api/health` | System Readiness | Reports backend health, Keras model readiness state, and active class labels. |
| `/api/auth` | Farmer Access | Phone-based signup, seamless login (auto-initializes unrecorded farmer profiles), and `/me` session resolution. |
| `/api/predict` | Core Diagnostic Orchestrator | Accepts 1–5 crop photos + farm telemetry; executes SAHI ensemble, weather lookup, 8-parameter NPK/pH/weather comparison (`Optimal`/`Deficient`/`Excessive`), composite risk scoring, multilingual advisory/audio creation, SQLite logging, and automatic SMS composition/dispatch. |
| `/api/farms` & `/api/reports` | Farm & History Ledger | Registers farm parcels and fetches chronological diagnostic audit dossiers with linked images and prescriptions. |
| `/api/crops` | 104-Crop API | Lists and retrieves complete NPK, pH, threshold, micronutrient, and disease profiles for all 104 crops. |
| `/api/geospatial` | GIS Intelligence | Serves filtered farm nodes (`state`, `district`, `risk_filter`, `crop`, `has_boundary`), risk scores, generated pilot cadastral boundaries (approx. 20% surveyed simulation), and explicit data-provenance arrays. |
| `/api/analytics` | Climate & Market Hub | Serves 2018–2026 IMD historical weather envelopes, multi-factor risk synthesis, soil & water-table indicators, APMC Mandi vs. MSP trends, and live Sporulation Simulator queries. |
| `/api/chat` | Conversational Kisan AI | Extracts crop, growth stage, and district entities across multilingual keywords; responds with 4-part actionable advice (Action & Dosage, Timing, Safety/PHI, ICAR/PAU Source). |
| `/api/voice` | Native Speech Streaming | Streams cached MP3 speech synthesis via `gTTS` (`/tts` and `/advisory-speech`) with script-isolation safeguards ensuring English requests never mix Devanagari output. |
| `/api/sms` | Telemetry Dispatch | Lists SMS logs and dispatches structured field comparison alerts (including optional Fast2SMS cellular gateway integration). |
| `/api/feedback` | Field Validation Loop | Records whether prescribed treatments succeeded on the farm and updates diagnostic report resolution status. |

---

## 7. Frontend Platform, Design System & Interactive Modules (`prototype/`)

### 7.1 Minimalist Design Philosophy & Brand Identity
The web platform adopts an anti-glare, high-contrast agricultural design grammar built for extended field and extension-office legibility:
- **Color Palette**: Cream paper scaffold (`#FEFAE0`), elevated white cards with clean earth-toned borders (`#E8E4CE`), primary olive-sage interactions (`#A6B37D`), clay ochre alerts (`#B99470`), terracotta outbreak warnings (`#96473A`), and deep forest ink typography (`#282D1D`).
- **Typography & Brand Identity**: Pairs `Plus Jakarta Sans` UI clarity with `JetBrains Mono` numeric precision for coordinates and dosages, featuring the official leaf-and-furrowed-soil brand emblem (`images/agrovision_logo.jpg`) cleanly integrated into the authentication portal and top navigation header.
- **Standalone Dual-Mode Client (`api_client.js`)**: Automatically communicates with the live FastAPI backend at `127.0.0.1:8000` when active, and transparently engages an embedded client-side 12-class pathology catalog, filename/symptom/crop inference engine, 104-crop JSON database (`crops_104.json` / `crops_data.js`), and thermodynamic simulator if the backend is offline—ensuring uninterrupted field demonstrations.

### 7.2 Screen-by-Screen Functional Walkthrough

1. **Dedicated Authentication Portal (`AuthView`)**:
   - Application initialization lands securely on the clean standalone Authentication screen with the top navigation bar hidden until sign-in completes (removing redundant auth links from the main authenticated navbar).
   - Supports **Sign In** and **Register Farm** tabs, mobile number validation, 1-click Demo Agronomist login (*Ramesh Kumar Patel / Bardhaman North*), and a prominent header language switcher (`English` | `हिन्दी` | `ਪੰਜਾਬੀ`) prior to login.

2. **Command Dashboard (`DashboardView`)**:
   - **Multi-Parcel Command Switcher**: Instant toggle across 4 representative regional farm parcels (*Bardhaman North Wheat*, *Kalna Delta Paddy*, *Malwa Valley Soybean*, *Ludhiana Canal Cotton*).
   - **Circular KPI Telemetry Cards**: Live indicators for Soil Moisture (%), Canopy Health (0–100), Sporulation SGI risk, and current Spray Window conditions.
   - **Agronomist Hero Card, Soil Chemistry & Transpiration Curve**: 7-day Soil Nutrient Uptake bar chart alongside ideal NPK/pH reference values, diurnal Canopy Transpiration curve across solar phases, agronomic Rabi calendar with Spray Day highlights, Field Scouting Directives, and an In-Situ Microclimate Station monitor.
   - **1-Tap Daily Voice Briefing**: Uses browser `SpeechSynthesis` to narrate live parcel moisture, temperature, sporulation risk, and spraying advice. *(Note: An experimental Three.js 3D canopy viewer was intentionally removed per product refinement to keep the dashboard fast, clean, and distraction-free).*

3. **Vision AI Crop Diagnosis Lab (`DiagnosisView`)**:
   - **One-Click Specimen Validation Strip**: Five field sample thumbnails (*Leaf Rust*, *Aphid Colony*, *Powdery Mildew*, *Sheath Blight*, *Stem Borer*) pre-linked directly to their true clinical pathology profiles to eliminate mislabeled fallback results.
   - **Dropzone & Complete 104-Crop Selector**: Drag-and-drop image staging paired with a categorized selector dropdown spanning **all 104 registered crops** grouped across 7 botanical categories (*Cereals & Millets*, *Pulses & Legumes*, *Vegetables*, *Fruits & Nuts*, *Oilseeds*, *Cash & Commercial*, *Spices & Plantation*), plus symptom description box.
   - **Inference Verification & Action Dossier**: Displays verified diagnosis, confidence percentage, severity risk gauge, Eco-Safe organic vs. Targeted chemical remedies, dilution dosage, spray window, statutory PHI days, feedback confirmation buttons, and an instant SMS Dispatch module.

4. **GIS Farm Map & Geospatial Surveillance (`GeospatialView`)**:
   - **100% Free Open-Source Cartography**: Powered by Leaflet.js without commercial API keys or paywalls, featuring instant layer switching across **OpenStreetMap**, **OpenTopoMap**, **Open Satellite (Esri World Imagery)**, and **OSM Agro-Clean**.
   - **Contagion Surveillance & Basin Presets**: Toggleable **5 km epidemiological contagion buffer halos** surrounding monitored plots, one-click regional zoom presets (*All India*, *Gangetic Delta*, *Punjab Canal*, *Malwa Narmada*, *Deccan Cotton*), coordinate/zoom status indicator, outbreak-filtering parcel list, and interactive farm marker popups that dynamically update when switching languages.

5. **Climate & Market Analytics (`AnalyticsView`)**:
   - **What-If Fungal Sporulation Sandbox**: Interactive sliders for Temperature (10–42°C), Relative Humidity (30–100%), and Leaf Wetness Duration (0–18 hrs) providing real-time pathogen status, urgency classification, and prophylactic spraying windows.
   - **7-Day Forecast & APMC Mandi Ticker**: Daily weather matrix indicating safe spraying days alongside a live comparison table of Government MSP vs. Mandi Spot Rates, price trends, and demand outlook.

6. **104 Crops Agronomic Guide (`AdvisoryView`)**:
   - Full searchable, paginated directory of **all 104 Indian crops** filterable by 7 categories, displaying category color tags, ideal N-P-K and pH profiles, key endemic disease threats, micronutrient advisories, and preventive measures.

7. **Kisan AI Conversational Agronomist (`AssistantView`) & Secondary Views**:
   - Interactive chat window supporting browser Web Speech API microphone dictation (tuned automatically to `en-IN`, `hi-IN`, or `pa-IN`), speech playback per bot response, and language-specific quick suggestion chips.
   - Complemented by **OverviewView**, **ProfileView** (verified farm audit & historical scan counters), global top-bar search, and interactive **Notifications Center** (Alerts, Advisory, Telemetry filters).

---

## 8. Multilingual Localization & Rural Accessibility Architecture

AGROVISION implements localization across both the client interface and backend speech/advisory pipelines:

- **Instant Reactive Web Localization (`prototype/js/translations.js` via `build_translations.py`)**:
  - Maintains **234 synchronized translation keys** across **English (`en`)**, **हिन्दी (`hi`)**, and **ਪੰਜਾਬੀ (`pa`)**.
  - A persistent top-bar toggle (`🌐 English | हिन्दी | ਪੰਜਾਬੀ`) updates React application state and local storage simultaneously, propagating the `lang` prop across every mounted view—including Navigation Tabs, Auth Portal, Dashboard KPIs, Diagnosis Lab controls, GIS headers/basemap labels/basins/popups, Climate Sandbox sliders/table headers, 104 Crops filters, Kisan AI prompt chips/microphone locales, and Farm Profile cards—for instantaneous zero-reload language transitions.
- **Extended Backend Vernacular Audio & Chat Support**:
  - Backend advisory, chat, and `gTTS` streaming services extend audio and diagnostic guidance across **7 Indian languages**: English (`en`), Hindi (`hi`), Punjabi (`pa`), Tamil (`ta`), Telugu (`te`), Kannada (`kn`), and Marathi (`mr`), citing verified regional agricultural university recommendations (such as PAU Ludhiana, TNAU, MPKV, ANGRAU, and UAS Bengaluru).

---

## 9. Testing, Verification & Quality Assurance

Verification across the project encompasses both automated Python backend integration tests and client-side build/localization audits:

| Verification Suite / Tool | Scope Covered | Validated Assertions & Coverage |
| :--- | :--- | :--- |
| `tests/test_api.py` | Core FastAPI Lifecycle | Validates `/api/health`, `/api/chat`, farm registration (`/api/farms`), multi-image `/api/predict` inference on real dataset images, `/api/feedback` closure, and `/api/reports` retrieval. |
| `tests/test_vision.py` | Neural Vision Service | Confirms model initialization, exact match with all 12 classes in `model_classes.json`, single-image inference, and multi-image SAHI ensemble scoring. |
| `tests/test_phase2.py` | 104 Crops, Auth & SMS | Verifies exact count of 104 crops in `crops_registry_service`, NPK/pH field presence, 6-language audio readout generation, signup/login persistence, and automated SMS telemetry logging. |
| `tests/test_phase3.py` | Voice MP3 & Telemetry Diff | Validates live `audio/mpeg` gTTS generation across Hindi, Tamil, Telugu, and English, plus 8-parameter NPK/pH/weather comparison telemetry inside `/api/predict` and SMS text. |
| `tests/test_risk.py` & `tests/test_advisory.py` | Domain Safety Logic | Validates risk elevation under stress conditions and confirms bio-rational, chemical, dilution dosage, and PHI intervals for pests and healthy leaves. |
| `archive/dataset_tooling/test_all_classes.py` | Model Benchmark | Evaluates `pest_vision_model.keras` directly across field captures and sample images from all 12 pathology dataset directories. |
| Frontend Build & Localization Audits | `prototype/build.js` & `translations.js` | Compiles JSX (`app.jsx` → `app.js`), syncs static mirrors (`Data/agrovision/app/static/prototype/`), checks JavaScript syntax (`node -c`), and verifies complete key parity across `en`, `hi`, and `pa`. |

---

## 10. Projected Impact, Deployment & Future Roadmap

### 10.1 Environmental & Socio-Economic Value
- **Targeted Agrochemical Reduction**: Prioritizing Bio-IPM remedies first, filtering out non-agricultural false alarms, and enforcing safe wind/rain spray timing reduces unnecessary broad-spectrum pesticide sprays, lowering input expenses for smallholders while curbing soil and groundwater runoff.
- **Pre-Symptomatic Crop Protection**: Shifting intervention from late curative spraying to early microclimate and 5 km neighborhood contagion warnings limits epidemic blight spread across village corridors.
- **Zero-Barrier Rural Deployment**: Flexible deployment options—1-click batch launchers (`RUN_ON_LAPTOP.bat`, `START_AGROVISION_LIVE.bat`), offline-capable browser prototype (`start_prototype.bat`), LAN QR mobile WebView bridge (`launch_live.py`), and 2G SMS dispatch—allow immediate adoption across KVKs, agri-clinics, and rural panchayats without expensive cloud subscriptions.

### 10.2 Planned Future Enhancements
- **Physical IoT Field Node Deployment (AGRIVANTA S1 Blueprint)**: Bridging live RS-485 Modbus soil NPK probes and sub-canopy temperature/humidity hardware sensors directly into the existing FastAPI telemetry endpoints.
- **Remote Sensing & Aerial Integration**: Connecting Sentinel-2 cloud-free NDVI passes and drone orthomosaic uploads to address the satellite optical cloud-occlusion gap currently highlighted in the platform's Uncertainty Audit.
- **Two-Way WhatsApp Bot & Cloud PostgreSQL Scaling**: Expanding SMS alerts into bidirectional WhatsApp leaf-photo diagnostics and migrating local SQLite stores to managed cloud PostgreSQL/PostGIS instances for state-wide agricultural departments.

---

## 11. Domain & Research Foundations

AGROVISION draws upon established scientific research and Indian institutional standards documented in `research_and_references.md` and embedded domain databases:
- **Microclimate & Foliar Wetness Physics**: Rowlandson et al. (2015, *Agricultural and Forest Meteorology*), Sentelhas et al. (2008, *International Journal of Biometeorology*), and Monteith & Unsworth (2013, *Principles of Environmental Physics*).
- **Epidemiological & Crop Pathology Thresholds**: Wallin (1962), Krause et al. (1975, *BLITECAST*), Savary et al. (2019, *Nature Ecology & Evolution*), and Hughes & Salathé (2015, *PlantVillage*).
- **Lightweight Edge Computer Vision & Guards**: Sandler et al. (2018, *MobileNetV2*, CVPR), Akyon et al. (2022, *SAHI*, IEEE ICIP), and Viola & Jones (2001).
- **Edge IoT & Human-in-the-Loop Agritech Systems**: Kalman (1960), Ray (2017), Vasisht et al. (2017, *FarmBeats*, NSDI), Amershi et al. (2014), and FAO International Code of Conduct on Pesticide Management / Bio-IPM Guidelines (2020).
- **Indian Institutional Agronomic Sources**: Indian Council of Agricultural Research (ICAR, ICAR-NRRI Cuttack, ICAR-IIWBR Karnal, ICAR-CPRI Shimla), Punjab Agricultural University (PAU Ludhiana), TNAU, ANGRAU, MPKV, UAS Bengaluru, India Meteorological Department (IMD), Central Ground Water Board (CGWB), Central Insecticides Board & Registration Committee (CIBRC), National Centre for Organic & Natural Farming (NCONF), and Kisan Call Center (1800-180-1551).
