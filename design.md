# 🎨 AGROVISION — Mobile & Web Design Specification (design.md)
### Complete UI/UX Design System, Component Library & Screen Wireframes
*Version 3.0 | Future Agritech — AGROVISION Initiative*  
*Target Platforms: React Native (iOS & Android via Expo) and Responsive Web*

---

## 1. Design Philosophy & Brand Identity

AGROVISION is built for **rural Indian smallholder farmers, field agronomists, and agricultural extension workers**. The interface balances **enterprise-grade precision agriculture** with **zero-friction accessibility** for users with varying levels of literacy and tech experience.

```
       CORE DESIGN PRINCIPLES
┌───────────────────────────────────────────────┐
│ 1. TACTILE & PHYSICAL AFFORDANCE             │
│    Buttons and cards look interactive.        │
│    Minimum 48px touch targets for field use. │
├───────────────────────────────────────────────┤
│ 2. PREVENTATIVE & NOT ALARMIST               │
│    Color-coded threat states with calm,       │
│    actionable guidance—never panic red alone. │
├───────────────────────────────────────────────┤
│ 3. VOICE & VISUAL-FIRST (LOW LITERACY)       │
│    Every text block has a 1-tap voice audio   │
│    readout. Recognizable icons on all labels. │
├───────────────────────────────────────────────┤
│ 4. OUTDOOR SUNLIGHT LEGIBILITY               │
│    WCAG AAA high contrast (7:1+) against glare│
│    on low-cost budget smartphone screens.     │
└───────────────────────────────────────────────┘
```

---

## 2. Design Tokens & Visual Language

### 2.1 Color Palette

```
PRIMARY PALETTE (Deep Agricultural Greens)
[ #064E3B ]  Emerald 950 — Primary Brand, Headings, App Bar
[ #059669 ]  Emerald 600 — Primary Action Buttons, Active Toggles
[ #10B981 ]  Emerald 500 — Positive Health Status, Healthy Foliage
[ #ECFDF5 ]  Emerald 50  — Selected Cards, Subtle Tint Backgrounds

EARTH & CANOPY SECONDARY (Bio-Rational & Soil Tones)
[ #78350F ]  Amber 900   — Soil & Nutrient Headings, PHI Warnings
[ #D97706 ]  Amber 600   — Moderate Risk, Pending Tasks, Evening Solar
[ #FEF3C7 ]  Amber 100   — Warning Callout Backgrounds, Soil Moisture

SEMANTIC STATUS BADGES
[ #DC2626 ]  Red 600     — Critical Outbreak, Stop Action, High Risk
[ #2563EB ]  Blue 600    — Soil Moisture, GPS Nodes, Water Saturation
[ #6B7280 ]  Gray 500    — Sub-titles, Secondary Metrics, Dividers

NEUTRALS & BACKGROUNDS
[ #FCFBF9 ]  Warm Paper  — App Scaffold Background (prevents glare)
[ #FFFFFF ]  Pure White  — Elevated Cards, Modal Dialogs, Input Fields
[ #1C1917 ]  Stone 900   — Body Typography (High Contrast, No Eye Fatigue)
[ #E2E8F0 ]  Slate 200   — Crisp 1px Card Borders, Field Grid Dividers
```

### 2.2 Color Token Mapping (Tailwind & React Native)

| Token Name | Hex Code | Purpose / UI Element | Contrast Ratio |
| :--- | :---: | :--- | :---: |
| `color-brand-primary` | `#064E3B` | App headers, active tab icons, modal titles | 11.2:1 (AAA) |
| `color-brand-action` | `#059669` | Primary CTAs ("Scan Leaf", "Locate My GPS") | 4.8:1 (AA) |
| `color-risk-critical` | `#DC2626` | Disease hazard pills, 20m chemical buffer circle | 5.1:1 (AA) |
| `color-risk-moderate` | `#D97706` | Virtual LWD early warning badge, trace lesions | 4.6:1 (AA) |
| `color-risk-optimal` | `#059669` | Healthy crop status, optimal soil moisture | 4.8:1 (AA) |
| `color-surface-bg` | `#FCFBF9` | Primary application canvas (softer than #FFF) | Base |
| `color-surface-card` | `#FFFFFF` | Elevated tactile cards with 1px border | Base |
| `color-text-main` | `#1C1917` | All titles, labels, primary readings | 15.4:1 (AAA) |
| `color-text-subtle` | `#4B5563` | Unit indicators, timestamps, micro-copy | 6.8:1 (AAA) |

---

### 2.3 Typography Scale

AGROVISION uses system sans-serif fonts (`-apple-system`, `Roboto`, `Noto Sans`) with native fallback fonts tailored for Indian scripts (Devanagari, Bengali, Tamil, Telugu, Gurmukhi).

| Text Style | Size | Weight | Line Height | Tracking | Recommended Use |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Display 1** | 28px | 900 (Black) | 34px | -0.5px | Hero metrics, Weather temperatures |
| **Heading 1** | 22px | 900 (Black) | 28px | -0.3px | Screen titles, Diagnosis modal headers |
| **Heading 2** | 18px | 800 (ExtraBold) | 24px | -0.2px | Section titles, Card headers |
| **Heading 3** | 15px | 700 (Bold) | 20px | 0px | Task titles, Metric labels |
| **Body Regular** | 14px | 500 (Medium) | 20px | 0px | Treatment advice, Chat responses |
| **Body Bold** | 14px | 700 (Bold) | 20px | 0px | Chemical dosages, Spray timings |
| **Caption / Badge** | 11px | 800 (ExtraBold) | 14px | +0.5px | Status badges, PHI countdowns, Units |
| **Data Mono** | 13px | 700 (Bold) | 18px | 0px | GPS Lat/Lon, Modbus registers, Farm IDs |

---

### 2.4 Elevation & Tactile Affordances

* **Border Radius**:
  * Action Buttons & Chips: `12px` (`rounded-xl`)
  * Telemetry & Task Cards: `16px` (`rounded-2xl`)
  * Full-Screen Modals & Bottom Sheets: `24px` top corners (`rounded-t-3xl`)
* **Card Elevation & Borders**:
  * All cards feature a crisp `1px solid #E2E8F0` border combined with a soft ambient shadow (`0 2px 8px rgba(0,0,0,0.04)`) to ensure separation against bright sunlight.
* **Interactive Press States**:
  * Mobile buttons scale down to `scale(0.97)` with a tactile spring curve (`cubic-bezier(0.4, 0, 0.2, 1)`) on active touch.

---

## 3. Core Component Library

```
+-----------------------------------------------------------------------------------+
|                            AGROVISION UI KIT                                      |
+-----------------------------------------------------------------------------------+

 1. PRIMARY BUTTON                      2. MICRO-ACTION CHIPS
 +-------------------------------+      +--------------+  +---------------+
 |  📷  Scan Leaf with AI Vision  |      | 🌾 Rice (PB) |  | 🥔 Potato S-2 |
 +-------------------------------+      +--------------+  +---------------+

 3. TELEMETRY PROBE CARD                4. RISK SEVERITY BADGE
 +-------------------------------+      +---------------------------------+
 | NITROGEN (N)        82 mg/kg  |      | 🔴 CRITICAL HAZARD (98.4% Conf) |
 | [████████████░░░░] Optimal    |      +---------------------------------+
 +-------------------------------+

 5. VOICE READOUT STRIP                 6. PHI SAFETY COUNTDOWN
 +-------------------------------+      +---------------------------------+
 | 🔊 Playing: Hindi (30s) [|||] |      | ⏳ 14 Days Pre-Harvest Interval |
 +-------------------------------+      +---------------------------------+
```

### 3.1 Buttons & Touch Controls
* **Primary CTA Button**: Height: `52px`, Background: `#059669`, Text: `#FFFFFF`, Font: 15px ExtraBold. Includes a prominent leading emoji/icon (`📷`, `📍`, `🔊`).
* **Secondary Ghost Button**: Height: `44px`, Background: `#FFFFFF`, Border: `1.5px solid #CBD5E1`, Text: `#1E293B`, Font: 13px Bold.
* **Micro-Action Chips**: Height: `36px`, Rounded pill shape (`rounded-full`), Used for quick-filter toggles (`Rice`, `Wheat`, `Potato`) and voice shortcuts (`🌾 Diagnose`, `🌦️ Weather`).

### 3.2 Telemetry Gauges & Status Indicators
* **Soil Metric Pill**: Displays the parameter name (`Soil N`, `pH`, `Moisture`), physical value (`48.2%`), and horizontal progress track with colored threshold ranges:
  * Low Deficit: Amber `#D97706`
  * Optimal Zone: Emerald `#059669`
  * Excessive Overdose: Red `#DC2626`

### 3.3 Audio Player Bar
* Displays an animated 3-bar audio visualizer (`[|||]`), native language tag (`हिंदी`), playback duration (`0:28`), and standard play/pause icon.

---

## 4. Screen-by-Screen UI/UX Specifications

### 4.1 Screen 1: Executive Dashboard & Live Farm Triage

```
+-------------------------------------------------------------------+
| [=] AGROVISION                        [En | हिं | বাং]  (📶 Live) |
+-------------------------------------------------------------------+
| 🌾 GREENFIELD PLOT A-4 • BARDHAMAN                                |
| Last Synced: 2 mins ago via AGRIVANTA S1 Sentry Node              |
+-------------------------------------------------------------------+
| ⛅ 28.4°C  |  💧 88.2% RH  |  🌬️ 4.2 km/h  |  🌿 Condensation Wet  |
+-------------------------------------------------------------------+
|                                                                   |
| ⚠️ ACTIVE PREVENTATIVE ADVISORY (VIRTUAL LWD ALERT)                |
| Fungal Late Blight spores active in Sector 3 canopy.             |
| Prophylactic Bio-spray required before 18:00 IST today.           |
| [ 🔊 Listen Audio Note ]               [ View 3-Tier IPM Plan → ] |
|                                                                   |
+-------------------------------------------------------------------+
| IN-SITU SOIL PROBE TELEMETRY (ROOT ZONE 15cm)                     |
| +-------------------------+     +-------------------------+       |
| | Nitrogen (N): 84 mg/kg  |     | Phosphorus (P): 42 mg/kg|       |
| | Status: Optimal         |     | Status: High Accumulat. |       |
| +-------------------------+     +-------------------------+       |
| | Moisture: 48.2% (Wet)   |     | pH: 6.4 (Neutral Loam)  |       |
| | Irrigation: Hold Valve  |     | Salinity (EC): 0.4 mS/cm|       |
| +-------------------------+     +-------------------------+       |
+-------------------------------------------------------------------+
| TODAY'S FIELD TASK CHECKLIST                                      |
| [X] Morning Spore Flush Inspection (Completed 07:30)              |
| [ ] Apply 2.5 kg/ha Trichoderma Viride Bio-Fungicide (16:30)      |
| [ ] Verify Furrow Drainage Sluice at Canal Inflow (Pending)       |
+-------------------------------------------------------------------+
|  [ 🏠 Home ]     [ 📷 Scan ]     [ 🗺️ GIS Map ]     [ 🤖 Kisan ]  |
+-------------------------------------------------------------------+
```

#### Key UX Interactions:
1. **Weather Barometer Tap**: Opens an hourly microclimate breakdown comparing open-air conditions with the sub-canopy boundary layer.
2. **Audio Readout Button**: Tapping `[ 🔊 Listen Audio Note ]` streams a 30-second localized voice note explaining today's field alert in the selected language.
3. **One-Touch Task Toggle**: Checking tasks marks them with an immediate visual checkmark and syncs completion status with village cooperative records.

---

### 4.2 Screen 2: Multi-Shot AI Vision Leaf Scanner

```
+-------------------------------------------------------------------+
| [← Back]                   LEAF SCANNER                  [⚡ Flash] |
+-------------------------------------------------------------------+
|                                                                   |
|                 +-------------------------------+                 |
|                 |                               |                 |
|                 |    ALIGN LEAF IN CENTER       |                 |
|                 |                               |                 |
|                 |         [   +   ]             |                 |
|                 |                               |                 |
|                 |    Keep steady (15-25cm away) |                 |
|                 |                               |                 |
|                 +-------------------------------+                 |
|                                                                   |
| 🌿 Multi-Shot Gallery (Shoot 1-5 angles for ensemble consensus):  |
| [ Leaf Top ✓ ]  [ Underside ✓ ]  [ Stem Node + ]  [ + Add Photo ] |
|                                                                   |
+-------------------------------------------------------------------+
|  [ 🖼️ Upload Gallery ]       ( 🔘 SNAP SHOT )       [ 🔄 Flip ]   |
+-------------------------------------------------------------------+
```

#### Diagnostic Results Modal (After Capture):
```
+-------------------------------------------------------------------+
| 🔬 AI PATHOLOGY DOSSIER                                   [ ✕ ]   |
+-------------------------------------------------------------------+
| POTATO LATE BLIGHT (आलू का झुलसा रोग)                             |
| Confidence: 98.4% (Consensus across 4 optical SAHI patches)      |
| Severity: CRITICAL HAZARD • Active Mycelial Spread                |
+-------------------------------------------------------------------+
| 3-TIER BIO-RATIONAL ACTION PROTOCOL                               |
|                                                                   |
| [ TIER 1: BIO-RATIONAL (Recommended First) ]                      |
| • Spray Trichoderma Viride @ 2.5g/L water in early evening.       |
| • Cost: ₹180 / acre • Zero toxic residue • Pollinator safe        |
|                                                                   |
| [ TIER 3: EMERGENCY CHEMICAL KNOCKDOWN ]                          |
| • Metalaxyl 8% + Mancozeb 64% WP @ 2.0g/L in 20m buffer zone only.|
| • Pre-Harvest Interval (PHI): ⏳ 14 DAYS SAFETY HOLD              |
+-------------------------------------------------------------------+
| [ 🔊 Listen Audio Guide ]             [ 📲 Send Alert to WhatsApp ]|
+-------------------------------------------------------------------+
```

#### Key UX Interactions:
1. **Biometric & Non-Crop Shield**: If the user photographs a person or room, an amber toast appears: *"⚠️ Non-Agricultural Scene Detected: Please focus on leaf or crop foliage to diagnose."*
2. **Confidence-Weighted Accordion**: Shows how both organic bio-controls and chemical treatments work side-by-side, preventing blind over-spraying.
3. **Instant WhatsApp Forwarding**: Sends a pre-formatted bilingual diagnostic card with exact dosages to the farmer's personal WhatsApp with one tap.

---

### 4.3 Screen 3: 1080p Precision GIS Farm Grid

```
+-------------------------------------------------------------------+
| [ Search Farm / Village... ]               [ 📍 Locate My GPS ]   |
+-------------------------------------------------------------------+
| BASE: [ 🛰️ 1080p Sat ]  [ 🏷️ 1080p Hybrid ]  [ 🗺️ Retina Street ]  |
| OVERLAYS: [✓] In-situ Nodes  [✓] Plot Boundaries  [✓] 20m Risk Halo|
+-------------------------------------------------------------------+
|                                                                   |
|       ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~                  |
|       ~  1080p Double-Density Satellite Ortho  ~                  |
|       ~                                        ~                  |
|       ~         (🔴 FARM-WB-004)               ~                  |
|       ~          /==== Cadastral Polygon ===\  ~                  |
|       ~         |  Rice - Sheath Blight      | ~                  |
|       ~         |  Risk Score: 88/100 (HIGH) | ~                  |
|       ~          \==========================/  ~                  |
|       ~                  (🟢 FARM-WB-005)      ~                  |
|       ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~                  |
|                                                                   |
| Zoom: 20.5x [1080p Sub-Meter HD Precision]                        |
+-------------------------------------------------------------------+
| FLOATING FIELD INSPECTOR (Tapped: FARM-WB-004)                    |
| District: Bardhaman East | Crop: Rice (Tillering Stage)           |
| Root-Zone Telemetry: Moisture: 54% | NPK: 78-36-52 | pH: 6.2     |
| [ Zoom to Field (21x HD) ]         [ View Full Risk History → ]   |
+-------------------------------------------------------------------+
```

#### Key UX Interactions:
1. **True 1080p Retina Tiles**: Configured with `scale=2` (512x512 physical pixels packed into 256 CSS points) for razor-sharp crop row clarity without pixelated digital blurring.
2. **Infection Halo**: Tapping a high-risk farm displays a translucent red 20-meter perimeter circle representing the mandated chemical quarantine buffer.
3. **Smooth Bottom Inspector**: Pulling up the floating inspector reveals historical moisture logs and agronomist notes for that parcel.

---

### 4.4 Screen 4: Predictive Analytics & Risk Curves

```
+-------------------------------------------------------------------+
| PREDICTIVE RISK ANALYTICS                 [ Period: Past 7 Days ] |
+-------------------------------------------------------------------+
| 7-DAY INFECTION PROBABILITY TREND (%)                             |
| 100 |                                                             |
|  80 |                             *---* (Late Blight Spike: 88%)  |
|  60 |                       *----*                                |
|  40 |                 *----*                                      |
|  20 |     *-----*----* (Safe Threshold: 30%)                      |
|   0 +---------------------------------------------------          |
|       Mon   Tue   Wed   Thu   Fri   Sat   Sun                     |
+-------------------------------------------------------------------+
| MICROCLIMATE DRIVERS (OBSERVED IN-SITU DATA)                      |
| • Consecutive Dew Wetness: 9.4 Hours (Threshold: >6.0 hrs)       |
| • Canopy Mean Temperature: 21.8°C (Ideal Fungal Band: 18-24°C)   |
| • Soil Nitrogen Level: 92 mg/kg (High tissue succulence risk)     |
+-------------------------------------------------------------------+
| DATA PROVENANCE & UNCERTAINTY NOTICE                              |
| ℹ️ Telemetry observed from in-situ AGRIVANTA probe S-04.          |
| Outbreak probability modeled via Spore Degree-Hour Accumulator.   |
+-------------------------------------------------------------------+
```

---

### 4.5 Screen 5: Vernacular Voice Kisan Assistant

```
+-------------------------------------------------------------------+
| [← Back]             KISAN AI FARMING ASSISTANT          [हिन्दी ▼] |
+-------------------------------------------------------------------+
| 🤖 Namaste! I am your AGROVISION voice assistant. Ask me anything |
|    about your crops, weather, or fertilizer in your language.     |
+-------------------------------------------------------------------+
| QUICK TOPICS:                                                     |
| [ 🌾 Diagnose Crop ]  [ 🌦️ Rain Forecast ]  [ 🧪 Urea Dosage ]     |
+-------------------------------------------------------------------+
|                                                                   |
|               🧑🌾 Farmer: "Kya aaj aalu par dawai daal sakte hain?"|
|                                                                   |
| 🤖 Kisan AI:                                                      |
| 1. Action: Do not spray liquid fungicide before 16:00 today.      |
| 2. Reason: Wind speed is 18 km/h; foliar spray will drift away.   |
| 3. Best Window: Tomorrow 07:00 - 09:30 AM under calm skies.       |
| [ 🔊 Listen Audio (Hindi 18s) ]                                   |
|                                                                   |
+-------------------------------------------------------------------+
| [ ⌨️ Type message in your language... ]              ( 🎙️ HOLD MIC )|
+-------------------------------------------------------------------+
```

#### Key UX Interactions:
1. **Hold-to-Talk Mic Interaction**: Pressing and holding the large green microphone triggers an animated haptic pulse and records the farmer's spoken voice.
2. **Numbered Action Formatting**: Answers are structured strictly into 3 short numbered steps with dosage units and timing—no long academic paragraphs.
3. **Clarifying Questions**: If the farmer says *"My leaves have holes"*, the assistant immediately asks: *"Which crop are you cultivating? (1. Potato, 2. Rice, 3. Tomato)"* with 1-tap buttons.

---

## 5. Accessibility, Low-Literacy & Rural Design Patterns

### 5.1 The "Tri-Mode" Accessibility Architecture
1. **Visual Mode**: High-contrast icons, color-coded badges, and intuitive illustrations.
2. **Audio Mode**: Every screen features a top-level or inline `🔊 Listen` button streaming native speech in the user's dialect.
3. **Assisted / SMS Mode**: For areas with 2G cellular connections, reports degrade automatically into clear, numbered text messages.

### 5.2 Sunlight Readability Mode
* Default contrast ratio across all actionable text is **greater than 7:1** (exceeding WCAG AAA).
* Shadows are sharp and dark; backgrounds use warm off-white (`#FCFBF9`) to prevent retina fatigue under harsh midday sun.

### 5.3 Offline Resilience & Optimistic UI
* If mobile connectivity drops while capturing a leaf or inspecting a farm:
  1. The app stores photos and actions into local non-volatile storage (`AsyncStorage` / SQLite).
  2. A persistent amber top-bar indicates: `📡 Working Offline (3 diagnoses queued for cloud sync)`.
  3. When a 4G/Wi-Fi connection is detected, uploads sync quietly in the background without blocking the user.

---

## 6. Implementation Code Tokens (Ready for Tailwind / React Native)

### 6.1 Tailwind CSS Theme Configuration (`tailwind.config.js`)
```javascript
module.exports = {
  theme: {
    extend: {
      colors: {
        agro: {
          950: '#064E3B', // Brand Deep Emerald
          800: '#065F46', // Dark Primary
          600: '#059669', // Action Primary
          500: '#10B981', // Optimal / Green
          100: '#D1FAE5', // Light Chip Background
          50:  '#ECFDF5', // Card Tint
        },
        earth: {
          900: '#78350F', // Nutrient Amber
          600: '#D97706', // Warning Amber
          100: '#FEF3C7', // Alert Background
        },
        hazard: '#DC2626', // Critical Red
        canvas: '#FCFBF9', // Anti-Glare Paper Canvas
      },
      borderRadius: {
        'xl': '12px',
        '2xl': '16px',
        '3xl': '24px',
      },
    },
  },
};
```

---

## 7. Design Verification Checklist

Before shipping any screen or UI component, verify that:
- [ ] **Touch Target Size**: Every button, chip, and toggle is $\ge 48\text{px} \times 48\text{px}$.
- [ ] **Contrast Ratio**: Main body and badge typography passes WCAG AA minimum ($4.5:1+$) against its immediate background.
- [ ] **Audio Affordance**: Every automated recommendation includes a functional `[ 🔊 Listen ]` voice trigger.
- [ ] **Bilingual Labels**: English labels are accompanied by the active Indian regional language script.
- [ ] **Color Blindness Safety**: Critical hazard alerts use both color (Red) and an explicit symbol (`🔴` / `⚠️`) plus text (`CRITICAL HAZARD`), so color alone is never the only indicator.
- [ ] **Zero Pixelation**: GIS satellite tiles maintain double-density sharpness at level 20x zoom with smooth anti-aliased CSS interpolation.
