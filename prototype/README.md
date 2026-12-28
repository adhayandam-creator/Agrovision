# 🌾 Future Agritech — React & Three.js Laptop Web App Prototype

This prototype is a modern, enterprise-grade AI agricultural intelligence platform inspired by the **TeamHub** minimalist SaaS dashboard design and strictly adhering to the **Color Hunt** natural palette:

- **Primary Sage**: `#C0C78C`
- **Secondary Olive**: `#A6B37D`
- **Background Cream**: `#FEFAE0`
- **Earth Brown**: `#B99470`

---

## 🚀 How to Run

### Option 1: 1-Click Full-Stack Launcher (Recommended for Windows)
Double-click `START_ALL.bat` in the project root folder (`..\START_ALL.bat`). It starts the WhatsApp Bridge (`8005`), FastAPI AI backend (`8000`), and web frontend (`3000`), and launches your browser at `http://localhost:3000`.

### Option 2: Direct Browser Launch
Open `index.html` directly in your web browser (Chrome, Edge, Firefox, or Brave).

### Option 3: Local HTTP Server
Run with npm or python:
```bash
# Using Node / NPX:
npx serve . -p 3000

# OR using Python:
python -m http.server 3000
```
Then visit `http://localhost:3000`.

### Backend Connection
The prototype communicates with the live FastAPI backend at `http://127.0.0.1:8000`:
- `/api/predict` — Vision AI inference
- `/api/chat` — Kisan AI agronomist assistant
- `/api/farms` — Farm parcels & boundaries
- `/api/reports` — Clinical diagnostic audits

---

## 🛠️ Architecture & Tech Stack
- **React 18**: Dynamic state management, modular components, and real-time reactive filtering.
- **Three.js**: Interactive 3D Digital Twin parcel canopy simulation with procedural crop rows, wind breeze animation, and pulsing telemetry sensor probes.
- **Tailwind CSS**: Utility styling extended with the exact Color Hunt palette.
- **Plus Jakarta Sans & JetBrains Mono**: Modern typographic hierarchy.
