const { useState, useEffect, useRef, useCallback, useId, useLayoutEffect, useMemo, Children, isValidElement } = React;

// 1. DEFAULT PARCELS DATASET (Multi-Parcel Command Centre Registry)
const DEFAULT_PARCELS = [
  {
    id: "farm_wb_01",
    name: "Bardhaman North Farm",
    shortName: "Bardhaman North",
    block: "Bardhaman North (Parcel 1)",
    crop: "Wheat",
    cropHindi: "गेहूं (Triticum aestivum)",
    stage: "Vegetative (Day 42/120)",
    acreage: "4.5 ac",
    soil: "Alluvial Clay Loam",
    lat: 23.2324,
    lon: 87.8615,
    temp: "24.5°C",
    tempNum: 24.5,
    humidity: "78%",
    humidityNum: 78,
    wind: "4.2 km/h",
    soil_moisture: 48.2,
    healthIndex: 88,
    sgi: "4.2 SGI",
    n: 74.2, idealN: 80,
    p: 38.4, idealP: 40,
    k: 38.0, idealK: 50,
    ph: 6.7,
    sprayWindow: "Favorable (06:30 - 09:30 AM)",
    pathogenAlert: "Low Pre-Symptomatic Risk",
    sowingDate: "10 Oct 2026",
    statusBadge: "Optimal Holding",
  },
  {
    id: "farm_wb_02",
    name: "Kalna Delta Farm",
    shortName: "Kalna Delta",
    block: "Kalna South (Parcel 2)",
    crop: "Paddy",
    cropHindi: "धान / चावल (Oryza sativa)",
    stage: "Tillering / Active Vegetative",
    acreage: "3.2 ac",
    soil: "Heavy Delta Clay",
    lat: 23.2189,
    lon: 88.3648,
    temp: "26.1°C",
    tempNum: 26.1,
    humidity: "82%",
    humidityNum: 82,
    wind: "6.5 km/h",
    soil_moisture: 62.0,
    healthIndex: 82,
    sgi: "7.8 SGI",
    n: 82.0, idealN: 90,
    p: 35.0, idealP: 40,
    k: 42.0, idealK: 45,
    ph: 6.4,
    sprayWindow: "Caution: High Humidity / Evening Rain",
    pathogenAlert: "Moderate Sheath Blight Risk",
    sowingDate: "05 Nov 2026",
    statusBadge: "Standing Water Normal",
  },
  {
    id: "farm_mp_01",
    name: "Malwa Black Soil Parcel",
    shortName: "Malwa Valley",
    block: "Hoshangabad (Parcel 3)",
    crop: "Soybean",
    cropHindi: "सोयाबीन (Glycine max)",
    stage: "Pod Development Stage",
    acreage: "5.0 ac",
    soil: "Deep Vertisol Black Cotton Soil",
    lat: 22.7196,
    lon: 75.8577,
    temp: "29.0°C",
    tempNum: 29.0,
    humidity: "64%",
    humidityNum: 64,
    wind: "5.0 km/h",
    soil_moisture: 41.5,
    healthIndex: 91,
    sgi: "2.1 SGI",
    n: 68.0, idealN: 70,
    p: 44.0, idealP: 45,
    k: 40.0, idealK: 45,
    ph: 7.1,
    sprayWindow: "Favorable (07:00 - 09:30 AM)",
    pathogenAlert: "Negligible Outbreak Risk",
    sowingDate: "15 Sep 2026",
    statusBadge: "Field Capacity Optimal",
  },
  {
    id: "farm_pb_01",
    name: "Ludhiana Canal Belt",
    shortName: "Ludhiana Canal",
    block: "Ludhiana West (Parcel 4)",
    crop: "Cotton",
    cropHindi: "कपास (Gossypium hirsutum)",
    stage: "Square Formation / Early Boll",
    acreage: "6.0 ac",
    soil: "Sandy Loam Calcareous",
    lat: 30.9010,
    lon: 75.8573,
    temp: "27.8°C",
    tempNum: 27.8,
    humidity: "70%",
    humidityNum: 70,
    wind: "7.2 km/h",
    soil_moisture: 44.0,
    healthIndex: 85,
    sgi: "3.4 SGI",
    n: 90.0, idealN: 100,
    p: 32.0, idealP: 35,
    k: 46.0, idealK: 50,
    ph: 7.4,
    sprayWindow: "Favorable Morning Window",
    pathogenAlert: "Low Fungal Risk • Whitefly Watch",
    sowingDate: "20 Aug 2026",
    statusBadge: "Irrigation Due Tomorrow",
  }
];

// 2. SAMPLE SPECIMENS DATASET (For 1-Click Field Validation across Expanded 26-Class Model)
const SAMPLE_SPECIMENS = [
  {
    id: "leaf_rust",
    title: "Leaf Rust (Puccinia)",
    crop: "Wheat",
    img: "samples/leaf_rust.jpg?v=54",
    symptom: "Orange-brown uredinial rust pustules erupting along elongated cereal blades.",
    category: "Fungal Foliar",
  },
  {
    id: "aphids",
    title: "Aphid Colony",
    crop: "Wheat",
    img: "samples/aphids.jpg?v=54",
    symptom: "Dense clusters of tiny sucking aphids under tender shoot tips with sticky honeydew.",
    category: "Sucking Pest",
  },
  {
    id: "powdery_mildew",
    title: "Powdery Mildew",
    crop: "Squash",
    img: "samples/powdery_mildew.jpg?v=54",
    symptom: "Superficial white powdery talcum-like fungal patches expanding across leaf surfaces.",
    category: "Fungal Spore",
  },
  {
    id: "stem_borer",
    title: "Stem Borer",
    crop: "Rice",
    img: "samples/stem_borer.jpg?v=54",
    symptom: "Pyralid stem borer adult moth & dead-heart tiller boring risk in paddy/maize.",
    category: "Borer Pest",
  },
  {
    id: "rice_blast",
    title: "Rice Blast (Magnaporthe)",
    crop: "Rice",
    img: "samples/rice_blast.jpg?v=54",
    symptom: "Diamond-shaped gray-centered foliar blast lesions with dark brown borders on paddy blade.",
    category: "Critical Fungal",
  },
  {
    id: "early_blight",
    title: "Early Blight (Alternaria)",
    crop: "Potato",
    img: "samples/early_blight.jpg?v=54",
    symptom: "Dark concentric bullseye necrotic spots ringed by chlorotic yellowing on potato leaf.",
    category: "Fungal Blight",
  },
  {
    id: "bacterial_blight",
    title: "Bacterial Blight / Spot",
    crop: "Peach",
    img: "samples/bacterial_blight.jpg?v=54",
    symptom: "Angular water-soaked bacterial lesions coalescing along leaf margins and veins.",
    category: "Bacterial Spot",
  },
  {
    id: "citrus_greening",
    title: "Citrus Greening (HLB)",
    crop: "Orange",
    img: "samples/citrus_greening.jpg?v=54",
    symptom: "Asymmetric blotchy yellow mottling along citrus leaf midribs transmitted by psyllids.",
    category: "Vector Disease",
  },
  {
    id: "black_sigatoka",
    title: "Black Sigatoka",
    crop: "Banana",
    img: "samples/black_sigatoka.jpg?v=54",
    symptom: "Reddish-brown necrotic streaks coalescing along leaf margins in banana plantations.",
    category: "Fungal Streak",
  },
  {
    id: "coffee_leaf_rust",
    title: "Coffee Leaf Rust",
    crop: "Coffee",
    img: "samples/coffee_leaf_rust.jpg?v=54",
    symptom: "Powdery orange-yellow uredinial pustules developing on undersides of coffee leaves.",
    category: "Fungal Rust",
  },
  {
    id: "citrus_canker",
    title: "Citrus Canker",
    crop: "Lemon",
    img: "samples/citrus_canker.jpg?v=54",
    symptom: "Raised corky scab lesions surrounded by water-soaked yellow halos on citrus foliage.",
    category: "Bacterial Canker",
  },
  {
    id: "downy_mildew",
    title: "Downy Mildew",
    crop: "Grapes",
    img: "samples/downy_mildew.jpg?v=54",
    symptom: "Yellowish oil-spot patches on upper leaf surface with white sporangiophores beneath.",
    category: "Oomycete Mildew",
  },
  {
    id: "fusarium_wilt",
    title: "Fusarium Wilt",
    crop: "Cotton",
    img: "samples/fusarium_wilt.jpg?v=54",
    symptom: "Marginal yellowing, vascular browning, and progressive wilting across cotton canopy.",
    category: "Vascular Wilt",
  },
  {
    id: "sheath_blight",
    title: "Sheath Blight (Rhizoctonia)",
    crop: "Rice (Paddy)",
    img: "samples/sheath_blight.jpg?v=54",
    symptom: "Greenish-grey oval lesions with brown margins advancing up rice leaf sheaths.",
    category: "Fungal Sheath",
  },
  {
    id: "smut_bunt",
    title: "Whip Smut / Bunt",
    crop: "Sugarcane",
    img: "samples/smut_bunt.jpg?v=54",
    symptom: "Blackened whip-like fungal sori erupting from apical shoots and tillers.",
    category: "Fungal Smut",
  },
  {
    id: "white_rust",
    title: "White Rust (Albugo)",
    crop: "Mustard",
    img: "samples/white_rust.jpg?v=54",
    symptom: "Raised creamy-white blister pustules scattered across crucifer foliage.",
    category: "Oomycete Rust",
  }
];

// =========================================================================
// AGRONOMIC HELPERS & FREE API ADAPTERS
// =========================================================================
const INDIA_STATES_LIST = [
  "Andhra Pradesh", "Assam", "Bihar", "Chhattisgarh", "Gujarat", "Haryana",
  "Himachal Pradesh", "Jharkhand", "Karnataka", "Kerala", "Madhya Pradesh",
  "Maharashtra", "Odisha", "Punjab", "Rajasthan", "Tamil Nadu", "Telangana",
  "Uttar Pradesh", "Uttarakhand", "West Bengal"
];

const SOIL_TEXTURES_LIST = [
  "Alluvial Loam", "Alluvial Clay Loam", "Heavy Delta Clay",
  "Deep Vertisol Black Cotton Soil", "Red Sandy Loam", "Lateritic Loam",
  "Silty Clay Loam", "Arid Sandy Loam"
];

const GROWTH_STAGES_LIST = [
  "Germination", "Seedling", "Vegetative", "Tillering",
  "Flowering", "Pod / Grain Filling", "Maturity"
];

function getSeasonForMonth(monthIndex0) {
  if (monthIndex0 >= 9 || monthIndex0 <= 2) return "Rabi Season";
  if (monthIndex0 >= 3 && monthIndex0 <= 5) return "Zaid Season";
  return "Kharif Season";
}

function findCropMeta(cropName) {
  const list = (typeof window !== "undefined" && Array.isArray(window.CROPS_104_DATA)) ? window.CROPS_104_DATA : [];
  const raw = String(cropName || "Wheat").trim().toLowerCase();
  const q = raw === "paddy" ? "rice" : raw;
  const hit = list.find((c) => {
    const cn = (c.crop_name || "").toLowerCase();
    const dn = (c.display_name || "").toLowerCase();
    return cn === q || dn === q || cn.includes(q) || (q.length > 3 && dn.includes(q));
  });
  let idealN = 80, idealP = 40, idealK = 45;
  if (hit && hit.fertilisers) {
    const m = String(hit.fertilisers).match(/(\d+)\s*[-/:]\s*(\d+)\s*[-/:]\s*(\d+)/);
    if (m) {
      idealN = parseInt(m[1], 10);
      idealP = parseInt(m[2], 10);
      idealK = parseInt(m[3], 10);
    }
  }
  const ph = hit && hit.soil_ph ? parseFloat(String(hit.soil_ph).split("-")[0]) || 6.6 : 6.7;
  return {
    idealN,
    idealP,
    idealK,
    ph,
    commonDisease: hit?.common_disease || "Foliar Blight & Rust",
    preventiveMeasure: hit?.preventive_measure || "Scout abaxial foliage every 4 days and spray bio-control in calm morning windows.",
    scientificName: hit?.scientific_name || "",
    tempRange: hit?.temp_c || "20 - 30",
    rhRange: hit?.humidity_pct || "60 - 80",
  };
}

function _parseLocalCalendarDate(raw) {
  if (!raw || !String(raw).trim()) return null;
  const s = String(raw).trim();
  const isoMatch = s.match(/^(\d{4})-(\d{1,2})-(\d{1,2})/);
  if (isoMatch) {
    return new Date(parseInt(isoMatch[1], 10), parseInt(isoMatch[2], 10) - 1, parseInt(isoMatch[3], 10));
  }
  const dmyMatch = s.match(/^(\d{1,2})\s+([A-Za-z]{3,})\s+(\d{4})/);
  if (dmyMatch) {
    const months = { jan: 0, feb: 1, mar: 2, apr: 3, may: 4, jun: 5, jul: 6, aug: 7, sep: 8, oct: 9, nov: 10, dec: 11 };
    const mIdx = months[dmyMatch[2].slice(0, 3).toLowerCase()];
    if (mIdx != null) {
      return new Date(parseInt(dmyMatch[3], 10), mIdx, parseInt(dmyMatch[1], 10));
    }
  }
  const parsed = new Date(s);
  return isNaN(parsed.getTime()) ? null : new Date(parsed.getFullYear(), parsed.getMonth(), parsed.getDate());
}

function getCropCycleDays(cropName = "Wheat") {
  const c = String(cropName || "").toLowerCase();
  if (c.includes("sugarcane")) return 300;
  if (c.includes("cotton")) return 150;
  if (c.includes("paddy") || c.includes("rice")) return 125;
  if (c.includes("soybean") || c.includes("gram") || c.includes("mustard")) return 105;
  if (c.includes("potato") || c.includes("tomato")) return 95;
  return 120;
}

function getStageLabelForPct(pct, cropName = "Wheat") {
  const c = String(cropName || "").toLowerCase();
  if (pct < 12) return "Germination & Emergence";
  if (pct < 26) return "Early Seedling";
  if (pct < 52) return (c.includes("wheat") || c.includes("paddy") || c.includes("rice")) ? "Tillering / Vegetative" : "Active Vegetative Growth";
  if (pct < 74) return (c.includes("wheat") || c.includes("paddy") || c.includes("rice")) ? "Flowering / Panicle Heading" : "Flowering / Pod & Boll Initiation";
  if (pct < 92) return "Grain Filling / Ripening";
  return "Physiological Maturity / Harvest";
}

function calcPhenologyProgress(sowingDateStr, cropName = "Wheat") {
  const totalDays = getCropCycleDays(cropName);
  const now = new Date();
  const todayMid = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  let sowMid = _parseLocalCalendarDate(sowingDateStr);
  if (!sowMid) {
    sowMid = new Date(todayMid.getTime() - 40 * 86400000);
  }
  const diffDays = Math.max(1, Math.min(totalDays, Math.round((todayMid.getTime() - sowMid.getTime()) / 86400000)));
  const pct = Math.max(4, Math.min(100, Math.round((diffDays / totalDays) * 100)));
  const stageLabel = getStageLabelForPct(pct, cropName);
  const harv = new Date(sowMid.getTime() + totalDays * 86400000);
  return {
    sowingLabel: sowMid.toLocaleDateString("en-IN", { day: "2-digit", month: "short", year: "numeric" }),
    rawSowingIso: `${sowMid.getFullYear()}-${String(sowMid.getMonth() + 1).padStart(2, "0")}-${String(sowMid.getDate()).padStart(2, "0")}`,
    daysElapsed: diffDays,
    totalDays,
    pct,
    stageLabel,
    stageDisplay: `${stageLabel} (Day ${diffDays}/${totalDays})`,
    harvestLabel: harv.toLocaleDateString("en-IN", { day: "2-digit", month: "short", year: "numeric" }),
  };
}

function enrichParcelDaily(p) {
  const phen = calcPhenologyProgress(p.rawSowingDate || p.sowingDate, p.crop);
  const meta = findCropMeta(p.crop || "Wheat");
  return {
    ...p,
    stage: phen.stageDisplay,
    rawStage: phen.stageLabel,
    sowingDate: window.AgroTime ? window.AgroTime.formatDateOnly(phen.rawSowingIso) : phen.sowingLabel,
    rawSowingDate: phen.rawSowingIso,
    version: p.version || 1,
    phenologyPct: phen.pct,
    daysElapsed: phen.daysElapsed,
    totalDays: phen.totalDays,
    harvestEstimate: phen.harvestLabel,
    commonDisease: p.commonDisease || meta.commonDisease,
    preventiveMeasure: p.preventiveMeasure || meta.preventiveMeasure,
  };
}

function buildParcelFromRemote(f) {
  const meta = findCropMeta(f.current_crop || "Wheat");
  const cropName = f.current_crop || "Wheat";
  const sowing = f.sowing_date || "";
  const phen = calcPhenologyProgress(sowing, cropName);
  const acreageVal = f.acreage != null ? f.acreage : 2.5;
  const distState = f.region || [f.district, f.state].filter(Boolean).join(", ") || "India";
  return {
    id: f.id,
    farmer_id: f.farmer_id,
    name: f.farm_name || "My Farm Plot",
    shortName: (f.farm_name || "My Plot").slice(0, 18),
    block: distState,
    state: f.state || (distState.includes(",") ? distState.split(",")[1].trim() : "West Bengal"),
    district: f.district || (distState.includes(",") ? distState.split(",")[0].trim() : distState),
    crop: cropName,
    stage: phen.stageDisplay,
    rawStage: phen.stageLabel,
    acreage: `${acreageVal} ac`,
    acreageNum: acreageVal,
    soil: f.soil_type || "Alluvial Loam",
    lat: f.latitude != null ? f.latitude : 23.2324,
    lon: f.longitude != null ? f.longitude : 87.8615,
    temp: "--",
    tempNum: 25.0,
    humidity: "--",
    humidityNum: 72,
    wind: "--",
    soil_moisture: 48.0,
    healthIndex: 88,
    sgi: "3.8 SGI",
    n: Math.round(meta.idealN * 0.9 * 10) / 10,
    idealN: meta.idealN,
    p: Math.round(meta.idealP * 0.92 * 10) / 10,
    idealP: meta.idealP,
    k: Math.round(meta.idealK * 0.88 * 10) / 10,
    idealK: meta.idealK,
    ph: meta.ph,
    commonDisease: meta.commonDisease,
    preventiveMeasure: meta.preventiveMeasure,
    sprayWindow: "Checking live Open-Meteo telemetry...",
    pathogenAlert: "Monitoring Pre-Symptomatic Risk",
    sowingDate: window.AgroTime ? window.AgroTime.formatDateOnly(phen.rawSowingIso) : phen.sowingLabel,
    rawSowingDate: phen.rawSowingIso,
    version: f.version || 1,
    phenologyPct: phen.pct,
    daysElapsed: phen.daysElapsed,
    totalDays: phen.totalDays,
    harvestEstimate: phen.harvestLabel,
    statusBadge: "Root-Zone Monitored",
  };
}

function agroTr(lang, en, hi, pa) {
  if (lang === "hi") return hi;
  if (lang === "pa") return pa;
  return en;
}

function useResolvedTheme(explicitTheme = "auto") {
  const readDom = () => {
    if (explicitTheme === "dark" || explicitTheme === "light") return explicitTheme;
    if (typeof document !== "undefined" && document.documentElement?.dataset?.theme) {
      return document.documentElement.dataset.theme === "dark" ? "dark" : "light";
    }
    return "light";
  };
  const [resolved, setResolved] = useState(readDom);
  useEffect(() => {
    setResolved(readDom());
    if (explicitTheme === "dark" || explicitTheme === "light" || typeof document === "undefined" || typeof MutationObserver === "undefined") {
      return undefined;
    }
    const obs = new MutationObserver(() => setResolved(readDom()));
    obs.observe(document.documentElement, { attributes: true, attributeFilter: ["data-theme"] });
    return () => obs.disconnect();
  }, [explicitTheme]);
  return resolved;
}

function speakAgroText(text, lang = "en", onFinish = null) {
  if (!text) return;
  try {
    if (window.__agroAudio) {
      window.__agroAudio.pause();
      window.__agroAudio.removeAttribute("src");
      window.__agroAudio.load();
      window.__agroAudio = null;
    }
    if (window.speechSynthesis) window.speechSynthesis.cancel();
  } catch (e) {}

  const fallbackSpeech = () => {
    if (window.speechSynthesis) {
      const utt = new SpeechSynthesisUtterance(text);
      utt.lang = lang === "pa" ? "pa-IN" : lang === "hi" ? "hi-IN" : "en-IN";
      utt.rate = 0.95;
      if (onFinish) {
        utt.onend = onFinish;
        utt.onerror = onFinish;
      }
      window.speechSynthesis.speak(utt);
    } else if (onFinish) {
      onFinish();
    }
  };

  if (window.AgriAPI && typeof window.AgriAPI.getVoiceTTSUrl === "function") {
    try {
      const audio = new Audio(window.AgriAPI.getVoiceTTSUrl(text, lang));
      window.__agroAudio = audio;
      audio.onended = () => { if (onFinish) onFinish(); };
      audio.onerror = () => fallbackSpeech();
      audio.play().catch(() => fallbackSpeech());
      return;
    } catch (e) {
      fallbackSpeech();
      return;
    }
  }
  fallbackSpeech();
}

// Crisp monochrome Lucide-style stroke icons (eliminates OS/emoji inconsistency)
const AGRO_ICON_PATHS = {
  dashboard: <><rect x="3" y="3" width="7" height="7" rx="1.5" /><rect x="14" y="3" width="7" height="5" rx="1.5" /><rect x="14" y="12" width="7" height="9" rx="1.5" /><rect x="3" y="14" width="7" height="7" rx="1.5" /></>,
  user: <><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" /><circle cx="12" cy="7" r="4" /></>,
  lock: <><rect x="3" y="11" width="18" height="11" rx="2" /><path d="M7 11V7a5 5 0 0 1 10 0v4" /></>,
  logout: <><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" /><polyline points="16 17 21 12 16 7" /><line x1="21" y1="12" x2="9" y2="12" /></>,
  trash: <><polyline points="3 6 5 6 21 6" /><path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6" /><path d="M10 11v6" /><path d="M14 11v6" /><path d="M9 6V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2" /></>,
  alert: <><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z" /><line x1="12" y1="9" x2="12" y2="13" /><line x1="12" y1="17" x2="12.01" y2="17" /></>,
  info: <><circle cx="12" cy="12" r="10" /><line x1="12" y1="16" x2="12" y2="12" /><line x1="12" y1="8" x2="12.01" y2="8" /></>,
  check: <><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14" /><polyline points="22 4 12 14.01 9 11.01" /></>,
  volume: <><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5" /><path d="M15.54 8.46a5 5 0 0 1 0 7.07" /><path d="M19.07 4.93a10 10 0 0 1 0 14.14" /></>,
  edit: <><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7" /><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z" /></>,
  microscope: <><path d="M6 18h8" /><path d="M3 22h18" /><path d="M14 22a7 7 0 1 0 0-14h-1" /><path d="M9 14h2" /><path d="M9 12a2 2 0 0 1-2-2V6h6v4a2 2 0 0 1-2 2Z" /><path d="M12 6V3a1 1 0 0 0-1-1H9a1 1 0 0 0-1 1v3" /></>,
  zap: <polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2" />,
  leaf: <><path d="M11 20A7 7 0 0 1 9.8 6.1C15.5 5 17 4.48 19 2c1 2 2 4.18 2 8 0 5.5-4.78 10-10 10Z" /><path d="M2 21c0-3 1.85-5.36 5.08-6C9.5 14.52 12 13 13 12" /></>,
  flask: <><path d="M9 3h6" /><path d="M10 3v6l-4.5 7.5A2 2 0 0 0 7.2 19.5h9.6a2 2 0 0 0 1.7-3L14 9V3" /></>,
  thumbsUp: <><path d="M7 10v12" /><path d="M15 5.88 14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2h0a3.13 3.13 0 0 1 3 3.88Z" /></>,
  thumbsDown: <><path d="M17 14V2" /><path d="M9 18.12 10 14H4.17a2 2 0 0 1-1.92-2.56l2.33-8A2 2 0 0 1 6.5 2H20a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-2.76a2 2 0 0 0-1.79 1.11L12 22h0a3.13 3.13 0 0 1-3-3.88Z" /></>,
  mail: <><rect width="20" height="16" x="2" y="4" rx="2" /><path d="m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7" /></>,
  message: <path d="M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5z" />,
  map: <><polygon points="3 6 9 3 15 6 21 3 21 18 15 21 9 18 3 21" /><line x1="9" y1="3" x2="9" y2="18" /><line x1="15" y1="6" x2="15" y2="21" /></>,
  mountain: <path d="m8 3 4 8 5-5 5 15H2L8 3z" />,
  satellite: <><path d="M13 7 9 3 5 7l4 4" /><path d="m17 11 4 4-4 4-4-4" /><path d="m8 12 4 4 6-6-4-4Z" /><path d="m16 8 3-3" /><path d="M9 21a6 6 0 0 0-6-6" /></>,
  globe: <><circle cx="12" cy="12" r="10" /><line x1="2" y1="12" x2="22" y2="12" /><path d="M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z" /></>,
  tractor: <><path d="M3 4h9l1 7" /><path d="M4 11V4" /><path d="M8 10V4" /><path d="M18 5c-.6 0-1 .4-1 1v5.6" /><path d="m10 11 11 .9c.6 0 .9.5.8 1.1l-.8 5h-1" /><circle cx="7" cy="15" r="4" /><circle cx="18" cy="18" r="2" /></>,
  pin: <><path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z" /><circle cx="12" cy="10" r="3" /></>,
  search: <><circle cx="11" cy="11" r="8" /><line x1="21" y1="21" x2="16.65" y2="16.65" /></>,
  mic: <><path d="M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3Z" /><path d="M19 10v2a7 7 0 0 1-14 0v-2" /><line x1="12" y1="19" x2="12" y2="22" /></>,
  stop: <rect x="6" y="6" width="12" height="12" rx="2" />,
  bell: <><path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9" /><path d="M10.3 21a1.94 1.94 0 0 0 3.4 0" /></>,
  chart: <><line x1="18" y1="20" x2="18" y2="10" /><line x1="12" y1="20" x2="12" y2="4" /><line x1="6" y1="20" x2="6" y2="14" /></>,
  arrowLeft: <><line x1="19" y1="12" x2="5" y2="12" /><polyline points="12 19 5 12 12 5" /></>,
  arrowRight: <><line x1="5" y1="12" x2="19" y2="12" /><polyline points="12 5 19 12 12 19" /></>,
  file: <><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" /><polyline points="14 2 14 8 20 8" /></>,
  image: <><rect x="3" y="3" width="18" height="18" rx="2" /><circle cx="8.5" cy="8.5" r="1.5" /><polyline points="21 15 16 10 5 21" /></>,
  chevronUp: <polyline points="18 15 12 9 6 15" />,
  chevronDown: <polyline points="6 9 12 15 18 9" />,
};

function AgroIcon({ name, className = "w-3.5 h-3.5 shrink-0" }) {
  const paths = AGRO_ICON_PATHS[name] || AGRO_ICON_PATHS.info;
  return (
    <svg className={className} fill="none" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" strokeLinejoin="round" viewBox="0 0 24 24" aria-hidden="true">
      {paths}
    </svg>
  );
}

// =========================================================================
// REACT BITS COMPONENTS: CountUp, AnimatedList, SpotlightCard, GlareHover, Stepper
// Zero-bundler UMD React 18 ports adapted to AGROVISION botanical palette.
// =========================================================================
const useIsomorphicLayoutEffect = typeof window === "undefined" ? useEffect : useLayoutEffect;
const rbClamp = (value, min, max) => Math.min(max, Math.max(min, value));
const rbClamp01 = (value) => Math.min(1, Math.max(0, value));
const rbSmootherstep = (t) => t * t * t * (t * (t * 6 - 15) + 10);
const rbMod10 = (value) => ((value % 10) + 10) % 10;
const rbSize = (value) => (typeof value === "number" ? `${value}px` : value);
const RB_SPRING =
  "linear(0, 0.0603, 0.2033, 0.3821, 0.5633, 0.7258, 0.8584, 0.9574, 1.0242, 1.0634, 1.0809, 1.0828, 1.0747, 1.0613, 1.046, 1.0313, 1.0186, 1.0085, 1.0012, 0.9965, 0.994, 0.9931, 0.9933, 0.9941, 0.9953, 0.9966, 0.9978, 0.9988, 1)";

// Browser-native motion primitives replacing motion/react (cubicBezier, useInView, animate)
function rbCubicBezier(x1, y1, x2, y2) {
  const sampleX = (t) => ((1 - 3 * x2 + 3 * x1) * t + (3 * x2 - 6 * x1)) * t * t + 3 * x1 * t;
  const sampleY = (t) => ((1 - 3 * y2 + 3 * y1) * t + (3 * y2 - 6 * y1)) * t * t + 3 * y1 * t;
  return (x) => {
    if (x <= 0) return 0;
    if (x >= 1) return 1;
    let lo = 0;
    let hi = 1;
    for (let i = 0; i < 14; i++) {
      const mid = (lo + hi) * 0.5;
      if (sampleX(mid) < x) lo = mid;
      else hi = mid;
    }
    return sampleY((lo + hi) * 0.5);
  };
}

function rbUseInView(ref, options = {}) {
  const { once = true, margin = "0px" } = options;
  const [inView, setInView] = useState(
    () => typeof window === "undefined" || typeof IntersectionObserver === "undefined"
  );
  useEffect(() => {
    const node = ref.current;
    if (!node || typeof IntersectionObserver === "undefined") {
      setInView(true);
      return undefined;
    }
    let stopped = false;
    const obs = new IntersectionObserver(
      (entries) => {
        if (stopped) return;
        const hit = entries.some((entry) => entry.isIntersecting);
        if (hit) {
          setInView(true);
          if (once) {
            stopped = true;
            obs.disconnect();
          }
        } else if (!once) {
          setInView(false);
        }
      },
      { rootMargin: margin }
    );
    obs.observe(node);
    return () => {
      stopped = true;
      obs.disconnect();
    };
  }, [ref, once, margin]);
  return inView;
}

function rbAnimate(from, to, { duration = 1, delay = 0, ease = (t) => t, onUpdate, onComplete } = {}) {
  const durationMs = Math.max(0, duration * 1000);
  const delayMs = Math.max(0, delay * 1000);
  const easeFn = typeof ease === "function" ? ease : (t) => t;
  let rafId = 0;
  let timerId = 0;
  let stopped = false;

  const startLoop = () => {
    if (stopped) return;
    if (durationMs === 0) {
      if (onUpdate) onUpdate(to);
      if (onComplete) onComplete();
      return;
    }
    const startTs = performance.now();
    const tick = (now) => {
      if (stopped) return;
      const rawT = Math.min(1, Math.max(0, (now - startTs) / durationMs));
      const easedT = easeFn(rawT);
      if (onUpdate) onUpdate(from + (to - from) * easedT);
      if (rawT < 1) {
        rafId = requestAnimationFrame(tick);
      } else if (onComplete) {
        onComplete();
      }
    };
    rafId = requestAnimationFrame(tick);
  };

  if (delayMs > 0) timerId = window.setTimeout(startLoop, delayMs);
  else startLoop();

  return {
    stop() {
      stopped = true;
      if (timerId) window.clearTimeout(timerId);
      if (rafId) cancelAnimationFrame(rafId);
    },
  };
}

// --- 1. React Bits: <CountUp /> ---
const RB_CU_CELL = 1.2;
const RB_CU_STAGGER = 0.07;
const RB_CU_UNITS = [
  [1e12, "T"],
  [1e9, "B"],
  [1e6, "M"],
  [1e3, "K"],
];
const RB_CU_SLOT_STYLE = { display: "inline-block", height: `${RB_CU_CELL}em`, lineHeight: `${RB_CU_CELL}em` };
const RB_CU_SR_ONLY = {
  position: "absolute",
  width: 1,
  height: 1,
  padding: 0,
  margin: -1,
  overflow: "hidden",
  clip: "rect(0, 0, 0, 0)",
  whiteSpace: "nowrap",
  border: 0,
};
const rbSmoothEdge = (edge0, edge1, value) => rbSmootherstep(rbClamp01((value - edge0) / (edge1 - edge0)));
const rbMakeSpring = (overshoot) => {
  const log = Math.log(Math.min(0.5, Math.max(0.001, overshoot)));
  const zeta = -log / Math.sqrt(Math.PI * Math.PI + log * log);
  const damped = Math.PI / 0.52;
  const natural = damped / Math.sqrt(1 - zeta * zeta);
  const raw = (t) =>
    1 - Math.exp(-zeta * natural * t) * (Math.cos(damped * t) + ((zeta * natural) / damped) * Math.sin(damped * t));
  const residual = 1 - raw(1);
  return (t) => (t >= 1 ? 1 : raw(t) + residual * t * t * t);
};
const RB_CU_EASINGS = {
  linear: (t) => t,
  easeOut: rbCubicBezier(0.33, 1, 0.68, 1),
  expo: (t) => (t >= 1 ? 1 : (1 - Math.pow(2, -10 * t)) / (1 - Math.pow(2, -10))),
  spring: rbMakeSpring(0.06),
};
const rbCuDecimalPlaces = (num) => {
  const str = Number(num || 0).toString();
  if (str.includes(".")) {
    const decimals = str.split(".")[1];
    if (parseInt(decimals, 10) !== 0) return decimals.length;
  }
  return 0;
};
const rbCuUnitFor = (value) => RB_CU_UNITS.find(([size]) => Math.abs(value) >= size * 0.9995) || [1, ""];
const rbCuScaleFor = (value, compact, decimals, places) => {
  if (!compact) return { size: 1, label: "", digits: places };
  const [size, label] = rbCuUnitFor(value);
  const digits = decimals ?? (label ? (Math.abs(value) / size < 100 ? 1 : 0) : places);
  return { size, label, digits };
};
const rbCuSplitNumber = (value, digits, size) => {
  const fixed = (Math.abs(value) / size).toFixed(digits);
  const [int, frac = ""] = fixed.split(".");
  return { negative: value < 0 && Number(fixed) !== 0, int, frac };
};
const rbCuGroup = (int, separator) => (separator ? int.replace(/\B(?=(\d{3})+(?!\d))/g, separator) : int);
const rbCuBuildRoll = (a, b, spin, { compact, decimals, places, separator }) => {
  const { size, label, digits } = rbCuScaleFor(b, compact, decimals, places);
  const pa = rbCuSplitNumber(a, digits, size);
  const pb = rbCuSplitNumber(b, digits, size);
  const length = Math.max(pa.int.length, pb.int.length);
  const slots = [];
  const columns = [];
  if (pa.negative || pb.negative) slots.push({ char: "-", enter: !pa.negative, leave: !pb.negative });
  const digitAt = (parts, place) => {
    if (place < 0) return Number(parts.frac[-place - 1]);
    const index = parts.int.length - 1 - place;
    return index >= 0 ? Number(parts.int[index]) : null;
  };
  for (let place = length - 1; place >= -digits; place--) {
    if (place === -1) slots.push({ char: "." });
    const start = digitAt(pa, place);
    const end = digitAt(pb, place);
    const column = {
      slot: slots.length,
      index: columns.length,
      place,
      from: start ?? 0,
      to: end ?? 0,
      enter: start === null,
      leave: end === null,
    };
    slots.push(column);
    columns.push(column);
    if (separator && place > 0 && place % 3 === 0) slots.push({ char: separator, follow: column.index });
  }
  const up = spin || b >= a;
  columns.forEach((column, index) => {
    const rank = columns.length - 1 - index;
    const base = up ? rbMod10(column.to - column.from) : -rbMod10(column.from - column.to);
    const turns = spin
      ? Math.max(1, 3 - rank)
      : Math.min(Math.floor(Math.abs(b - a) / (size * Math.pow(10, column.place + 1))), Math.max(0, 3 - rank));
    column.delta = base + (up ? 10 : -10) * turns;
  });
  return { slots, columns, label };
};

function CountUp({
  to,
  from = 0,
  direction = "up",
  delay = 0,
  duration = 2,
  className = "",
  style,
  startWhen = true,
  separator = "",
  prefix = "",
  suffix = "",
  mode = "count",
  easing = "easeOut",
  decimals,
  format = "standard",
  trigger = "view",
  replayOnHover = false,
  onStart,
  onEnd,
}) {
  const ref = useRef(null);
  const textRef = useRef(null);
  const slotRefs = useRef([]);
  const filterRefs = useRef([]);
  const fallbackIdRef = useRef("cu-" + Math.random().toString(36).slice(2, 8));
  const rawUid = typeof useId === "function" ? useId() : fallbackIdRef.current;
  const uid = rawUid.replace(/[^\w-]/g, "");
  const startValue = direction === "down" ? to : from;
  const endValue = direction === "down" ? from : to;
  const valueRef = useRef(startValue);
  const startedRef = useRef(false);
  const runningRef = useRef(false);
  const [play, setPlay] = useState(null);
  const isInView = rbUseInView(ref, { once: true, margin: "0px" });
  const active = trigger === "load" || isInView;
  const compact = format === "compact";
  const places = decimals ?? Math.max(rbCuDecimalPlaces(from), rbCuDecimalPlaces(to));

  const formatValue = useCallback(
    (latest) => {
      const { size, label, digits } = rbCuScaleFor(latest, compact, decimals, places);
      const parts = rbCuSplitNumber(latest, digits, size);
      const body = `${parts.negative ? "-" : ""}${rbCuGroup(parts.int, separator)}${parts.frac ? `.${parts.frac}` : ""}`;
      return `${prefix}${body}${label}${suffix}`;
    },
    [compact, decimals, places, separator, prefix, suffix]
  );

  const model = useMemo(() => {
    if (mode !== "roll") return null;
    const a = play ? play.from : startValue;
    const b = play ? play.to : endValue;
    return rbCuBuildRoll(a, b, !!play?.spin, { compact, decimals, places, separator });
  }, [mode, play, startValue, endValue, compact, decimals, places, separator]);

  const [initialText] = useState(() => formatValue(startValue));
  const latestRef = useRef(null);

  useIsomorphicLayoutEffect(() => {
    latestRef.current = {
      formatValue,
      onStart,
      onEnd,
      model,
      mode,
      easing,
      duration: Math.max(0, duration),
      delay,
    };
  });

  useIsomorphicLayoutEffect(() => {
    if (!startedRef.current) valueRef.current = startValue;
    if (mode === "count" && !runningRef.current && textRef.current) {
      textRef.current.textContent = formatValue(valueRef.current);
    }
  }, [mode, startValue, formatValue]);

  useEffect(() => {
    if (!active || !startWhen) return;
    startedRef.current = true;
    setPlay((previous) => ({
      id: (previous?.id || 0) + 1,
      from: valueRef.current,
      to: endValue,
      spin: false,
      wait: true,
    }));
  }, [active, startWhen, endValue]);

  useEffect(() => {
    if (!play) return undefined;
    const live = latestRef.current;
    const easeFn = RB_CU_EASINGS[live.easing] || RB_CU_EASINGS.easeOut;
    const total = live.duration;
    const progress = (t) => (total > 0 ? rbClamp01(t / total) : 1);
    let render;

    if (live.mode === "roll" && live.model && ref.current) {
      const { columns: layout, slots } = live.model;
      const fontSize = parseFloat(getComputedStyle(ref.current).fontSize) || 16;
      const cell = RB_CU_CELL * fontSize;
      const stagger = layout.length > 1 ? Math.min(RB_CU_STAGGER, (total * 0.4) / (layout.length - 1)) : 0;
      const span = Math.max(0.001, total - stagger * (layout.length - 1));
      const columns = layout.map((column) => {
        const box = slotRefs.current[column.slot];
        const strip = box?.firstChild;
        return {
          ...column,
          box,
          strip,
          blur: filterRefs.current[column.index],
          cells: strip ? Array.from(strip.childNodes, (node) => node.firstChild) : [],
          width: box ? box.scrollWidth : 0,
          ease:
            live.easing === "spring"
              ? rbMakeSpring(Math.min(0.12, Math.max(0.01, 0.35 / Math.max(1, Math.abs(column.delta)))))
              : easeFn,
          base: Math.floor(column.from),
          sigma: 0,
          presence: column.enter ? 0 : 1,
        };
      });
      const marks = slots
        .map((slot, index) => ({ ...slot, node: slotRefs.current[index] }))
        .filter((slot) => slot.char !== undefined && slot.node && (slot.enter || slot.leave || slot.follow !== undefined))
        .map((slot) => ({ ...slot, width: slot.node.scrollWidth }));

      const fade = (node, width, presence, settled) => {
        if (!node) return;
        node.style.width = settled ? "" : `${(presence * width).toFixed(2)}px`;
        node.style.opacity = settled ? "" : presence.toFixed(3);
      };

      render = (t) => {
        columns.forEach((column, index) => {
          if (!column.strip) return;
          const u = rbClamp01((t - index * stagger) / span);
          const pos = column.from + column.delta * column.ease(u);
          const base = Math.floor(pos);
          if (base !== column.base) {
            column.base = base;
            column.cells.forEach((node, offset) => {
              if (node) node.nodeValue = String(rbMod10(base + offset - 1));
            });
          }
          column.strip.style.transform = `translateY(${(-(1 + pos - base) * RB_CU_CELL).toFixed(4)}em)`;

          const u0 = Math.max(0, u - 0.004);
          const u1 = Math.min(1, u + 0.004);
          const speed =
            u1 > u0 ? (Math.abs(column.delta) * Math.abs(column.ease(u1) - column.ease(u0))) / (u1 - u0) / span : 0;
          const sigma = u > 0 && u < 1 ? Math.min(cell * 0.05, (speed * cell) / 600) : 0;
          if (Math.abs(sigma - column.sigma) > 0.05 || (sigma === 0 && column.sigma !== 0)) {
            column.sigma = sigma;
            if (sigma > 0.2 && column.blur) {
              column.blur.setAttribute("stdDeviation", `0 ${sigma.toFixed(2)}`);
              column.strip.style.filter = `url(#${uid}-${index})`;
            } else {
              column.strip.style.filter = "";
            }
          }

          if (column.enter || column.leave) {
            column.presence = column.enter ? rbSmoothEdge(0, 0.45, u) : 1 - rbSmoothEdge(0.55, 1, u);
            fade(column.box, column.width, column.presence, column.enter && u >= 1);
          }
        });

        const overall = progress(t);
        marks.forEach((mark) => {
          if (mark.follow !== undefined) {
            const column = columns[mark.follow];
            if (column && (column.enter || column.leave))
              fade(mark.node, mark.width, column.presence, column.enter && column.presence >= 1);
          } else {
            const presence = mark.enter ? rbSmoothEdge(0, 0.3, overall) : 1 - rbSmoothEdge(0.7, 1, overall);
            fade(mark.node, mark.width, presence, !!mark.enter && overall >= 1);
          }
        });

        valueRef.current = play.from + (play.to - play.from) * easeFn(overall);
      };
    } else {
      render = (t) => {
        const value = play.from + (play.to - play.from) * easeFn(progress(t));
        valueRef.current = value;
        if (textRef.current) textRef.current.textContent = latestRef.current.formatValue(value);
      };
    }

    runningRef.current = true;
    if (typeof live.onStart === "function") live.onStart();

    const finish = () => {
      render(Infinity);
      valueRef.current = play.to;
      runningRef.current = false;
      if (typeof latestRef.current.onEnd === "function") latestRef.current.onEnd();
    };

    if (window.matchMedia?.("(prefers-reduced-motion: reduce)").matches) {
      finish();
      return undefined;
    }

    const controls = rbAnimate(0, total, {
      duration: total,
      delay: play.wait ? live.delay : 0,
      ease: "linear",
      onUpdate: render,
      onComplete: finish,
    });

    return () => {
      controls.stop();
      runningRef.current = false;
    };
  }, [play, uid]);

  const replay = () => {
    if (!replayOnHover || runningRef.current || !startedRef.current) return;
    setPlay((previous) =>
      mode === "roll"
        ? { id: (previous?.id || 0) + 1, from: valueRef.current, to: valueRef.current, spin: true }
        : { id: (previous?.id || 0) + 1, from: startValue, to: endValue, spin: false }
    );
  };

  const finalText = formatValue(play ? play.to : endValue);

  return (
    <span
      className={className}
      ref={ref}
      style={{ fontVariantNumeric: "tabular-nums", ...style }}
      onPointerEnter={replayOnHover ? replay : undefined}
    >
      {model ? (
        <>
          <span
            key={`roll-${play?.id || 0}`}
            aria-hidden="true"
            style={{ display: "inline-flex", whiteSpace: "pre", userSelect: "none" }}
          >
            {prefix && <span style={RB_CU_SLOT_STYLE}>{prefix}</span>}
            {model.slots.map((slot, index) => {
              const hidden =
                slot.char !== undefined
                  ? slot.enter || (slot.follow !== undefined && model.columns[slot.follow].enter)
                  : slot.enter;
              const collapsed = hidden ? { width: 0, opacity: 0 } : null;
              if (slot.char !== undefined) {
                return (
                  <span
                    key={index}
                    ref={(node) => {
                      slotRefs.current[index] = node;
                    }}
                    style={{ ...RB_CU_SLOT_STYLE, overflow: "hidden", ...collapsed }}
                  >
                    {slot.char}
                  </span>
                );
              }
              return (
                <span
                  key={index}
                  ref={(node) => {
                    slotRefs.current[index] = node;
                  }}
                  style={{ ...RB_CU_SLOT_STYLE, position: "relative", overflow: "hidden", ...collapsed }}
                >
                  <span
                    style={{
                      display: "flex",
                      flexDirection: "column",
                      transform: `translateY(${-RB_CU_CELL}em)`,
                    }}
                  >
                    {[-1, 0, 1, 2].map((offset) => (
                      <span key={offset} style={{ height: `${RB_CU_CELL}em` }}>
                        {rbMod10(slot.from + offset)}
                      </span>
                    ))}
                  </span>
                </span>
              );
            })}
            {model.label && <span style={RB_CU_SLOT_STYLE}>{model.label}</span>}
            {suffix && <span style={RB_CU_SLOT_STYLE}>{suffix}</span>}
          </span>
          <span style={RB_CU_SR_ONLY}>{finalText}</span>
          <svg aria-hidden="true" width="0" height="0" style={{ position: "absolute" }}>
            <defs>
              {model.columns.map((column) => (
                <filter
                  key={column.index}
                  id={`${uid}-${column.index}`}
                  x="-20%"
                  y="-50%"
                  width="140%"
                  height="200%"
                  colorInterpolationFilters="sRGB"
                >
                  <feGaussianBlur
                    ref={(node) => {
                      filterRefs.current[column.index] = node;
                    }}
                    stdDeviation="0 0"
                  />
                </filter>
              ))}
            </defs>
          </svg>
        </>
      ) : (
        <span key="count" ref={textRef}>
          {initialText}
        </span>
      )}
    </span>
  );
}

// --- 2. React Bits: <AnimatedList /> ---
const RB_AL_THEMES = {
  dark: {
    "--al-frame": "rgba(18, 25, 20, 0.88)",
    "--al-frame-edge": "#2E3D31",
    "--al-frame-highlight": "rgba(156, 194, 123, 0.08)",
    "--al-frame-shadow": "0 20px 40px -20px rgba(0, 0, 0, 0.78), 0 6px 16px -8px rgba(0, 0, 0, 0.55)",
    "--al-tile": "linear-gradient(180deg, #1B251E 0%, #151D17 100%)",
    "--al-tile-edge": "#2B3A2E",
    "--al-tile-highlight": "rgba(156, 194, 123, 0.06)",
    "--al-tile-shadow": "0 4px 10px -4px rgba(0, 0, 0, 0.65)",
    "--al-well": "#243328",
    "--al-ink": "#EDF2E8",
    "--al-muted": "#9FB59B",
    "--al-thumb": "rgba(136, 167, 110, 0.35)",
    "--al-ring": "#88A76E",
    "--al-ring-fill": "rgba(136, 167, 110, 0.14)",
    "--al-hover": "brightness(1.06)",
    "--al-press": "brightness(0.95)",
    "--al-active": "brightness(1.08)",
  },
  light: {
    "--al-frame": "rgba(243, 245, 240, 0.88)",
    "--al-frame-edge": "rgba(62, 79, 71, 0.12)",
    "--al-frame-highlight": "rgba(255, 255, 255, 0.95)",
    "--al-frame-shadow": "0 18px 36px -22px rgba(37, 37, 37, 0.18), 0 4px 12px -8px rgba(37, 37, 37, 0.12)",
    "--al-tile": "linear-gradient(180deg, #ffffff 0%, #f5f6e0 100%)",
    "--al-tile-edge": "#DCE2D5",
    "--al-tile-highlight": "rgba(255, 255, 255, 1)",
    "--al-tile-shadow": "0 2px 6px -3px rgba(37, 37, 37, 0.08)",
    "--al-well": "#EBF2E4",
    "--al-ink": "#252525",
    "--al-muted": "#646E62",
    "--al-thumb": "rgba(94, 127, 71, 0.25)",
    "--al-ring": "#5E7F47",
    "--al-ring-fill": "rgba(94, 127, 71, 0.06)",
    "--al-hover": "brightness(0.985)",
    "--al-press": "brightness(0.95)",
    "--al-active": "none",
  },
};
const RB_AL_HIDDEN = {
  pop: { above: "translate3d(0, -12px, 0) scale(0.8)", below: "translate3d(0, 12px, 0) scale(0.8)" },
  slide: { above: "translate3d(0, -28px, 0) scale(0.98)", below: "translate3d(0, 28px, 0) scale(0.98)" },
  fade: { above: "translate3d(0, -4px, 0)", below: "translate3d(0, 4px, 0)" },
};
const RB_AL_FADE_MASK = (() => {
  const steps = [0, 0.15, 0.3, 0.45, 0.6, 0.75, 0.9, 1];
  const top = steps.map((t) => `rgba(0, 0, 0, ${rbSmootherstep(t).toFixed(3)}) calc(var(--al-fade-top) * ${t})`);
  const bottom = [...steps]
    .reverse()
    .map((t) => `rgba(0, 0, 0, ${rbSmootherstep(t).toFixed(3)}) calc(100% - var(--al-fade-bottom) * ${t})`);
  return `linear-gradient(to bottom, ${[...top, ...bottom].join(", ")})`;
})();

function AnimatedList({
  items = [],
  onItemSelect,
  renderItem,
  initialSelectedIndex = -1,
  selectedIndex,
  selectOnHover = true,
  enableArrowNavigation = true,
  loop = false,
  animation = "pop",
  animateOnce = false,
  stagger = 0.05,
  showGradients = true,
  fadeSize = 56,
  displayScrollbar = true,
  frame = true,
  theme = "auto",
  accentColor,
  radius = 12,
  gap = 8,
  width = 420,
  maxHeight = 440,
  className = "",
  itemClassName = "",
  ariaLabel = "Selectable list",
  style,
}) {
  const effectiveTheme = useResolvedTheme(theme === "auto" ? "auto" : (theme === "light" ? "auto" : theme));
  const rootRef = useRef(null);
  const viewportRef = useRef(null);
  const trackRef = useRef(null);
  const indicatorRef = useRef(null);
  const ringRef = useRef(null);
  const itemRefs = useRef([]);
  const engineRef = useRef(null);
  const keyboardRef = useRef(false);
  const navigatingRef = useRef(false);
  const [internalSelected, setInternalSelected] = useState(initialSelectedIndex);
  const isControlled = typeof selectedIndex === "number";
  const selected = isControlled ? selectedIndex : internalSelected;
  const fallbackIdRef = useRef("al-" + Math.random().toString(36).slice(2, 8));
  const baseId = typeof useId === "function" ? useId() : fallbackIdRef.current;

  const setSelectedSafe = (next) => {
    if (!isControlled) setInternalSelected(next);
  };

  const settings = {
    items,
    onItemSelect,
    selected,
    selectOnHover,
    enableArrowNavigation,
    loop,
    animation,
    animateOnce,
    stagger,
    showGradients,
    fadeSize,
  };
  const settingsRef = useRef(settings);
  settingsRef.current = settings;

  useIsomorphicLayoutEffect(() => {
    const root = rootRef.current;
    const viewport = viewportRef.current;
    const track = trackRef.current;
    const indicator = indicatorRef.current;
    const ring = ringRef.current;
    if (!root || !viewport || !track || !indicator || !ring) return;

    const reduced = window.matchMedia?.("(prefers-reduced-motion: reduce)").matches ?? false;
    const springEase = CSS.supports?.("transition-timing-function", "linear(0, 1)")
      ? RB_SPRING
      : "cubic-bezier(0.34, 1.4, 0.64, 1)";
    const transition = `transform 620ms ${springEase}, opacity 300ms cubic-bezier(0.22, 1, 0.36, 1), filter 200ms ease`;
    const motion = { y: 0, h: 0, vy: 0, vh: 0, ty: 0, th: 0, ready: false };
    const fades = { top: "", bottom: "" };
    let boxes = [];
    let current = null;
    let entered = false;
    let engaged = false;
    let pointer = [0, 0];
    let raf = 0;
    let last = 0;

    const mode = () => {
      const chosen = settingsRef.current.animation;
      if (chosen === "none" || !RB_AL_HIDDEN[chosen]) return "none";
      return reduced ? "fade" : chosen;
    };

    const apply = (element, state) => {
      element.dataset.state = state;
      const pose = current && current !== "none" && state !== "in" ? RB_AL_HIDDEN[current][state] : "";
      element.style.transform = pose;
      element.style.opacity = pose ? "0" : "";
    };

    const syncRing = () => {
      const item = itemRefs.current[settingsRef.current.selected];
      if (!item) return;
      const state = item.dataset.state || "in";
      if (state === ring.dataset.state) return;
      ring.style.transitionDelay = item.style.transitionDelay;
      apply(ring, state);
    };

    const write = () => {
      indicator.style.transform = `translate3d(0, ${motion.y.toFixed(2)}px, 0)`;
      indicator.style.height = `${motion.h.toFixed(2)}px`;
    };

    const tickFrame = (now) => {
      raf = 0;
      const dt = Math.min(0.05, (now - last) / 1000 || 0);
      last = now;
      const omega = 30;
      const zeta = 0.78;
      const steps = Math.max(1, Math.ceil(dt / (1 / 240)));
      const h = dt / steps;
      for (let i = 0; i < steps; i++) {
        motion.vy += (omega * omega * (motion.ty - motion.y) - 2 * zeta * omega * motion.vy) * h;
        motion.vh += (omega * omega * (motion.th - motion.h) - 2 * zeta * omega * motion.vh) * h;
        motion.y += motion.vy * h;
        motion.h += motion.vh * h;
      }
      const moving =
        Math.abs(motion.ty - motion.y) > 0.05 ||
        Math.abs(motion.th - motion.h) > 0.05 ||
        Math.abs(motion.vy) + Math.abs(motion.vh) > 0.5;
      if (!moving) {
        motion.y = motion.ty;
        motion.h = motion.th;
        motion.vy = motion.vh = 0;
      }
      write();
      if (moving) raf = requestAnimationFrame(tickFrame);
    };

    const place = (snap) => {
      const item = itemRefs.current[settingsRef.current.selected];
      if (!item) {
        indicator.style.opacity = "0";
        motion.ready = false;
        return;
      }
      indicator.style.opacity = "1";
      motion.ty = item.offsetTop;
      motion.th = item.offsetHeight;
      if (snap || reduced || !motion.ready) {
        motion.y = motion.ty;
        motion.h = motion.th;
        motion.vy = motion.vh = 0;
        motion.ready = true;
        write();
        return;
      }
      if (!raf) {
        last = performance.now();
        raf = requestAnimationFrame(tickFrame);
      }
    };

    const updateFades = () => {
      const s = settingsRef.current;
      const span = Math.max(1, s.fadeSize);
      const { scrollTop, scrollHeight, clientHeight } = viewport;
      const top = s.showGradients ? Math.min(span, Math.max(0, scrollTop)) : 0;
      const bottom = s.showGradients ? Math.min(span, Math.max(0, scrollHeight - clientHeight - scrollTop)) : 0;
      const nextTop = `${top.toFixed(1)}px`;
      const nextBottom = `${bottom.toFixed(1)}px`;
      if (nextTop !== fades.top) {
        fades.top = nextTop;
        viewport.style.setProperty("--al-fade-top", nextTop);
      }
      if (nextBottom !== fades.bottom) {
        fades.bottom = nextBottom;
        viewport.style.setProperty("--al-fade-bottom", nextBottom);
      }
    };

    const measure = () => {
      const offset = track.offsetTop;
      boxes = itemRefs.current.map((item) => (item ? [offset + item.offsetTop, item.offsetHeight] : null));
    };

    const reveal = (entrance) => {
      if (!entered) return;
      const s = settingsRef.current;
      const top = viewport.scrollTop;
      const view = viewport.clientHeight;
      let order = 0;
      itemRefs.current.forEach((item, index) => {
        const box = boxes[index];
        if (!item || !box) return;
        const start = box[0] - top;
        const overlap = Math.min(view, start + box[1]) - Math.max(0, start);
        const hidden =
          current !== "none" && overlap < Math.min(box[1], view) * 0.5 && !(s.animateOnce && item.dataset.seen);
        const state = hidden ? (start + box[1] / 2 < view / 2 ? "above" : "below") : "in";
        if (state === item.dataset.state) return;
        const delayVal = entrance && !hidden ? (order++ * Math.max(0, s.stagger)).toFixed(3) : 0;
        item.style.transitionDelay = delayVal ? `${delayVal}s, ${delayVal}s, 0s` : "";
        if (!hidden) item.dataset.seen = "true";
        apply(item, state);
      });
      syncRing();
    };

    const sync = () => {
      const s = settingsRef.current;
      itemRefs.current.length = s.items.length;
      const itemsList = itemRefs.current.filter(Boolean);
      const next = mode();
      const changed = next !== current;
      const restyle = changed ? itemsList : itemsList.filter((item) => !item.dataset.state);
      current = next;
      if (current === "none") entered = true;
      if (restyle.length) {
        const elements = changed ? [...restyle, ring] : restyle;
        for (const element of elements) element.style.transition = "none";
        for (const item of restyle) apply(item, current === "none" ? "in" : item.dataset.state || "below");
        if (changed) apply(ring, itemRefs.current[s.selected]?.dataset.state || "in");
        void root.offsetHeight;
        for (const element of elements) element.style.transition = transition;
      }
      measure();
      reveal(restyle.length > 0);
      place(true);
    };

    sync();

    const gate =
      typeof IntersectionObserver === "undefined"
        ? null
        : new IntersectionObserver(
            (entries, observer) => {
              if (!entries.some((entry) => entry.isIntersecting)) return;
              observer.disconnect();
              if (entered) return;
              entered = true;
              measure();
              reveal(true);
            },
            { rootMargin: "0px 0px -5% 0px" }
          );
    if (!entered) {
      if (gate) gate.observe(root);
      else {
        entered = true;
        reveal(true);
      }
    }

    const resizeObserver = new ResizeObserver(() => {
      place(true);
      updateFades();
      measure();
      reveal(false);
    });
    resizeObserver.observe(viewport);
    resizeObserver.observe(track);

    const onScroll = () => {
      updateFades();
      reveal(false);
    };

    const onKey = (event) => {
      const s = settingsRef.current;
      if (!s.enableArrowNavigation || event.defaultPrevented) return;
      if (event.altKey || event.ctrlKey || event.metaKey) return;
      const activeEl = document.activeElement;
      const focused = activeEl === viewport;
      const idle = !activeEl || activeEl === document.body || activeEl === document.documentElement;
      if (!focused && !(engaged && idle)) return;
      const count = s.items.length;
      if (!count) return;
      const index = s.selected;
      let next = null;
      if (event.key === "ArrowDown") next = index < 0 ? 0 : index + 1;
      else if (event.key === "ArrowUp") next = index < 0 ? count - 1 : index - 1;
      else if (event.key === "Home") next = 0;
      else if (event.key === "End") next = count - 1;
      else if ((event.key === "Enter" || (focused && event.key === " ")) && index >= 0 && index < count) {
        event.preventDefault();
        s.onItemSelect?.(s.items[index], index);
        return;
      }
      if (next === null) return;
      event.preventDefault();
      next = s.loop ? (next + count) % count : Math.min(count - 1, Math.max(0, next));
      keyboardRef.current = true;
      navigatingRef.current = true;
      setSelectedSafe(next);
      s.onItemSelect?.(s.items[next], next);
    };

    const onPointerMove = (event) => {
      const moved = event.clientX !== pointer[0] || event.clientY !== pointer[1];
      pointer = [event.clientX, event.clientY];
      if (!navigatingRef.current || !moved) return;
      navigatingRef.current = false;
      const item = event.target instanceof Element ? event.target.closest("[data-index]") : null;
      if (item && root.contains(item) && settingsRef.current.selectOnHover) setSelectedSafe(Number(item.dataset.index));
    };

    const onEnter = () => { engaged = true; };
    const onLeave = () => { engaged = false; };

    viewport.addEventListener("scroll", onScroll, { passive: true });
    window.addEventListener("keydown", onKey);
    root.addEventListener("pointerenter", onEnter);
    root.addEventListener("pointerleave", onLeave);
    root.addEventListener("pointermove", onPointerMove);

    updateFades();
    place(true);
    syncRing();

    engineRef.current = { place, syncRing, updateFades, sync };

    return () => {
      cancelAnimationFrame(raf);
      gate?.disconnect();
      resizeObserver.disconnect();
      viewport.removeEventListener("scroll", onScroll);
      window.removeEventListener("keydown", onKey);
      root.removeEventListener("pointerenter", onEnter);
      root.removeEventListener("pointerleave", onLeave);
      root.removeEventListener("pointermove", onPointerMove);
      engineRef.current = null;
    };
  }, []);

  useIsomorphicLayoutEffect(() => {
    engineRef.current?.sync();
  }, [items, animation]);

  useEffect(() => {
    const engine = engineRef.current;
    if (!engine) return;
    engine.place(false);
    engine.syncRing();
    if (!keyboardRef.current) return;
    keyboardRef.current = false;
    const viewport = viewportRef.current;
    const track = trackRef.current;
    const item = itemRefs.current[selected];
    if (!viewport || !track || !item) return;
    const top = track.offsetTop + item.offsetTop;
    const bottom = top + item.offsetHeight;
    const room = Math.max(0, (viewport.clientHeight - item.offsetHeight) / 2);
    const margin = Math.min(showGradients ? Math.max(12, fadeSize) : 12, room);
    if (top < viewport.scrollTop + margin) {
      viewport.scrollTo({ top: Math.max(0, top - margin), behavior: "smooth" });
    } else if (bottom > viewport.scrollTop + viewport.clientHeight - margin) {
      viewport.scrollTo({ top: bottom - viewport.clientHeight + margin, behavior: "smooth" });
    }
  }, [selected, fadeSize, showGradients]);

  useEffect(() => {
    engineRef.current?.updateFades();
  }, [showGradients, fadeSize, maxHeight, gap]);

  const hover = (index) => {
    if (!navigatingRef.current) setSelectedSafe(index);
  };

  const choose = (item, index) => {
    setSelectedSafe(index);
    onItemSelect?.(item, index);
  };

  return (
    <div
      ref={rootRef}
      className={`animated-list${frame ? " animated-list--framed" : " animated-list--unframed"} ${className}`.trim()}
      data-animated={animation !== "none" ? "" : undefined}
      style={{
        ...(RB_AL_THEMES[effectiveTheme] ?? RB_AL_THEMES.light),
        "--al-radius": `${Math.max(0, radius)}px`,
        "--al-gap": `${Math.max(0, gap)}px`,
        "--al-width": rbSize(width),
        "--al-accent": accentColor || "var(--al-ink)",
        ...(accentColor
          ? { "--al-ring": accentColor, "--al-ring-fill": `color-mix(in srgb, ${accentColor} 8%, transparent)` }
          : {}),
        ...style,
      }}
    >
      <div
        ref={viewportRef}
        className={`animated-list__viewport${displayScrollbar ? "" : " animated-list__viewport--bare"}`}
        role="listbox"
        aria-label={ariaLabel}
        tabIndex={0}
        aria-activedescendant={selected >= 0 && selected < items.length ? `${baseId}-${selected}` : undefined}
        style={{
          maxHeight: rbSize(maxHeight),
          maskImage: showGradients ? RB_AL_FADE_MASK : undefined,
          WebkitMaskImage: showGradients ? RB_AL_FADE_MASK : undefined,
        }}
      >
        <div ref={trackRef} className="animated-list__track">
          {items.map((item, index) => {
            const entry = item !== null && typeof item === "object" ? item : { title: item };
            const isSelected = index === selected;
            return (
              <div
                key={entry.farm_id ?? entry.id ?? entry.crop_name ?? index}
                ref={(element) => {
                  itemRefs.current[index] = element;
                }}
                id={`${baseId}-${index}`}
                className={`animated-list__item ${itemClassName}`.trim()}
                role="option"
                aria-selected={isSelected}
                data-index={index}
                data-selected={isSelected ? "" : undefined}
                onPointerEnter={selectOnHover ? () => hover(index) : undefined}
                onClick={() => choose(item, index)}
              >
                {renderItem ? (
                  renderItem(item, index, isSelected)
                ) : (
                  <>
                    {(entry.image || entry.icon) && (
                      <span className="animated-list__lead">
                        {entry.image ? <img src={entry.image} alt="" draggable={false} /> : entry.icon}
                      </span>
                    )}
                    <span className="animated-list__text">
                      <span className="animated-list__title">{entry.title}</span>
                      {entry.description && <span className="animated-list__description">{entry.description}</span>}
                    </span>
                    {entry.meta && <span className="animated-list__meta">{entry.meta}</span>}
                  </>
                )}
                <span className="animated-list__rim" aria-hidden="true" />
              </div>
            );
          })}
          <span ref={indicatorRef} className="animated-list__indicator" aria-hidden="true">
            <span ref={ringRef} className="animated-list__ring" />
          </span>
        </div>
      </div>
      {frame && <span className="animated-list__frame-rim" aria-hidden="true" />}
    </div>
  );
}

// --- 3. React Bits: <SpotlightCard /> ---
const RB_SC_THEMES = {
  dark: {
    surface: "#151D17",
    border: "#2E3D31",
    shadow: "0 18px 38px -22px rgba(0, 0, 0, 0.72)",
    light: "#88A76E",
    fill: 0.72,
    edge: 0.9,
  },
  light: {
    surface: "#ffffff",
    border: "#DCE2D5",
    shadow: "0 1px 2px rgba(24, 24, 27, 0.04), 0 8px 24px -16px rgba(62, 79, 71, 0.14)",
    light: "#5E7F47",
    fill: 0.28,
    edge: 0.7,
  },
};
const RB_SC_SHAPES = ["circle", "beam"];
const RB_SC_NOISE =
  "url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='160' height='160'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='2' stitchTiles='stitch'/%3E%3CfeColorMatrix type='saturate' values='0'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)'/%3E%3C/svg%3E\")";
const rbScFalloff = (color, softness) => {
  const soft = rbClamp(softness, 0, 1);
  const core = Math.pow(1 - soft, 1.5) * 0.85;
  const stop = (alpha, at) =>
    `color-mix(in srgb, ${color} ${(alpha * 100).toFixed(2)}%, transparent) ${(at * 100).toFixed(2)}%`;
  const list = [stop(1, 0)];
  for (let i = 0; i <= 14; i++) {
    const t = core + ((1 - core) * i) / 14;
    const g = (t - core) / (1 - core);
    const smooth = 1 - g * g * (3 - 2 * g);
    const glow = Math.exp(-4.6 * g * g) * (1 - Math.pow(g, 6));
    list.push(stop(smooth + (glow - smooth) * soft, t));
  }
  return list.join(", ");
};

function SpotlightCard({
  children,
  className = "",
  style,
  spotlightColor,
  intensity = 0.15,
  spotlightSize = 240,
  softness = 0.7,
  shape = "circle",
  borderGlow = 0.6,
  proximity = 80,
  smoothing = 0.3,
  ambient = false,
  flare = true,
  grain = 0,
  theme = "auto",
  ...rest
}) {
  const effectiveTheme = useResolvedTheme(theme === "light" ? "auto" : theme);
  const rootRef = useRef(null);
  const lightRef = useRef(null);
  const grainRef = useRef(null);
  const edgeRef = useRef(null);
  const wakeRef = useRef(null);
  const palette = RB_SC_THEMES[effectiveTheme] ?? RB_SC_THEMES.light;
  const color = spotlightColor ?? palette.light;
  const form = RB_SC_SHAPES.includes(shape) ? shape : "circle";
  const settings = {
    shape: form,
    fill: rbScFalloff(color, softness),
    edge: rbScFalloff(color, 1),
    size: Math.max(20, spotlightSize),
    intensity: rbClamp(intensity, 0, 1) * palette.fill,
    borderGlow: rbClamp(borderGlow, 0, 1) * palette.edge,
    proximity: Math.max(0, proximity),
    smoothing: rbClamp(smoothing, 0, 1),
    ambient,
    flare,
    grain: rbClamp(grain, 0, 1),
  };
  const settingsRef = useRef(settings);
  settingsRef.current = settings;

  useEffect(() => {
    wakeRef.current?.();
  });

  useEffect(() => {
    const root = rootRef.current;
    const light = lightRef.current;
    const noise = grainRef.current;
    const edge = edgeRef.current;
    if (!root || !light || !noise || !edge) return undefined;

    const reduce = window.matchMedia?.("(prefers-reduced-motion: reduce)").matches ?? false;
    const state = { x: 0, y: 0, presence: 0, flare: 0, time: Math.random() * 60, pressed: false, visible: true };
    const pointer = { x: 0, y: 0, active: false };
    const drawn = { light: "", edge: "", noise: "" };
    let focus = null;
    let raf = 0;
    let last = 0;
    let alive = true;

    const gradient = (s, size, x, y, stops) => {
      if (s.shape === "beam") {
        const reach = Math.max(size * 0.6, y + size * 0.55);
        return `radial-gradient(${(size * 0.55).toFixed(1)}px ${reach.toFixed(1)}px at ${x.toFixed(1)}px 0px, ${stops})`;
      }
      return `radial-gradient(circle ${size.toFixed(1)}px at ${x.toFixed(1)}px ${y.toFixed(1)}px, ${stops})`;
    };

    const paint = (s) => {
      const size = s.size * (1 + 0.2 * state.flare);
      const boost = 1 + 0.7 * state.flare;
      const fill = gradient(s, size, state.x, state.y, s.fill);
      const rim = gradient(s, size * 0.6, state.x, s.shape === "beam" ? 0 : state.y, s.edge);
      if (fill !== drawn.light) {
        drawn.light = fill;
        light.style.background = fill;
      }
      if (rim !== drawn.edge) {
        drawn.edge = rim;
        edge.style.background = rim;
      }
      light.style.opacity = String(Math.min(1, state.presence * s.intensity * boost));
      edge.style.opacity = String(Math.min(1, state.presence * s.borderGlow * boost));
      const grainy = s.grain > 0 ? gradient(s, size, state.x, state.y, "#000 0%, transparent 100%") : "none";
      if (grainy !== drawn.noise) {
        drawn.noise = grainy;
        noise.style.webkitMaskImage = grainy;
        noise.style.maskImage = grainy;
      }
      noise.style.opacity = String(state.presence * s.grain);
    };

    const tick = (now) => {
      raf = 0;
      if (!alive) return;
      const s = settingsRef.current;
      const dt = Math.min(0.05, Math.max(0.001, (now - last) / 1000));
      last = now;
      const rect = root.getBoundingClientRect();
      let tx = state.x;
      let ty = state.y;
      let target = 0;
      if (focus && root.contains(focus)) {
        const box = focus.getBoundingClientRect();
        tx = box.left + box.width / 2 - rect.left;
        ty = box.top + box.height / 2 - rect.top;
        target = 1;
      } else if (pointer.active) {
        tx = pointer.x - rect.left;
        ty = pointer.y - rect.top;
        const gapVal = Math.hypot(Math.max(0, -tx, tx - rect.width), Math.max(0, -ty, ty - rect.height));
        if (gapVal === 0) target = 1;
        else if (s.proximity > 0) target = Math.pow(Math.max(0, 1 - gapVal / s.proximity), 2);
      }
      if (target < 0.6 && s.ambient && state.visible) {
        if (!reduce) state.time += dt;
        const drift = 0.6 - target;
        tx += (rect.width * (0.5 + 0.34 * Math.sin(state.time * 0.43)) - tx) * (drift / 0.6);
        ty += (rect.height * (0.5 + 0.3 * Math.sin(state.time * 0.61 + 1.3)) - ty) * (drift / 0.6);
        target = 0.6;
      }
      if (state.presence < 0.02 && target > 0 && !s.ambient) {
        state.x = tx;
        state.y = ty;
      }
      const follow = reduce || s.smoothing === 0 ? 1 : 1 - Math.exp(-dt / (0.015 + s.smoothing * 0.22));
      state.x += (tx - state.x) * follow;
      state.y += (ty - state.y) * follow;
      const fade = reduce ? 1 : 1 - Math.exp(-dt / (target > state.presence ? 0.1 : 0.32));
      state.presence += (target - state.presence) * fade;
      if (Math.abs(target - state.presence) < 0.002) state.presence = target;
      const press = state.pressed && s.flare && !reduce ? 1 : 0;
      state.flare += (press - state.flare) * (1 - Math.exp(-dt / (press ? 0.05 : 0.28)));
      if (Math.abs(press - state.flare) < 0.002) state.flare = press;
      paint(s);
      const moving = Math.abs(tx - state.x) > 0.1 || Math.abs(ty - state.y) > 0.1;
      const settled = !moving && state.presence === target && state.flare === press;
      if (!settled || (s.ambient && state.visible && !reduce)) raf = requestAnimationFrame(tick);
    };

    const wake = () => {
      if (raf || !alive) return;
      last = performance.now();
      raf = requestAnimationFrame(tick);
    };
    wakeRef.current = wake;

    const onMove = (event) => {
      pointer.x = event.clientX;
      pointer.y = event.clientY;
      pointer.active = true;
      if (state.presence > 0 || settingsRef.current.proximity > 0 || root.contains(event.target)) wake();
    };
    const onOut = (event) => {
      if (event.relatedTarget) return;
      pointer.active = false;
      wake();
    };
    const onDown = (event) => {
      pointer.x = event.clientX;
      pointer.y = event.clientY;
      pointer.active = true;
      state.pressed = true;
      wake();
    };
    const onUp = (event) => {
      if (event.pointerType !== "mouse") pointer.active = false;
      if (!state.pressed && event.pointerType === "mouse") return;
      state.pressed = false;
      wake();
    };
    const onFocusIn = (event) => {
      if (!(event.target instanceof Element) || !event.target.matches(":focus-visible")) return;
      focus = event.target;
      wake();
    };
    const onFocusOut = (event) => {
      if (root.contains(event.relatedTarget)) return;
      focus = null;
      wake();
    };
    const onScroll = () => {
      if (pointer.active || state.presence > 0) wake();
    };

    const observer = new IntersectionObserver((entries) => {
      state.visible = entries.some((entry) => entry.isIntersecting);
      if (state.visible) wake();
    });
    observer.observe(root);
    window.addEventListener("pointermove", onMove);
    window.addEventListener("pointerup", onUp);
    window.addEventListener("pointercancel", onUp);
    window.addEventListener("scroll", onScroll, { capture: true, passive: true });
    document.addEventListener("pointerout", onOut);
    root.addEventListener("pointerdown", onDown);
    root.addEventListener("focusin", onFocusIn);
    root.addEventListener("focusout", onFocusOut);
    wake();

    return () => {
      alive = false;
      cancelAnimationFrame(raf);
      observer.disconnect();
      window.removeEventListener("pointermove", onMove);
      window.removeEventListener("pointerup", onUp);
      window.removeEventListener("pointercancel", onUp);
      window.removeEventListener("scroll", onScroll, { capture: true });
      document.removeEventListener("pointerout", onOut);
      root.removeEventListener("pointerdown", onDown);
      root.removeEventListener("focusin", onFocusIn);
      root.removeEventListener("focusout", onFocusOut);
      wakeRef.current = null;
    };
  }, []);

  return (
    <div
      ref={rootRef}
      className={`spotlight-card${className ? ` ${className}` : ""}`}
      style={{
        "--spotlight-card-surface": palette.surface,
        "--spotlight-card-border": palette.border,
        "--spotlight-card-shadow": palette.shadow,
        ...style,
      }}
      {...rest}
    >
      <span ref={lightRef} className="spotlight-card__light" aria-hidden="true" />
      <span ref={grainRef} className="spotlight-card__grain" style={{ backgroundImage: RB_SC_NOISE }} aria-hidden="true" />
      {children}
      <span className="spotlight-card__border" aria-hidden="true" />
      <span ref={edgeRef} className="spotlight-card__edge" aria-hidden="true" />
    </div>
  );
}

// --- 4. React Bits: <GlareHover /> ---
const rbGhBump = (t, center, half) => {
  const distance = Math.abs(t - center);
  return distance >= half ? 0 : rbSmootherstep(1 - distance / half);
};
const RB_GH_PROFILES = {
  streak: (t, softness) => rbGhBump(t, 0.5, 0.06 + 0.16 * softness) + 0.32 * rbGhBump(t, 0.5, 0.5),
  twin: (t, softness) =>
    rbGhBump(t, 0.36, 0.08 + 0.18 * softness) + 0.85 * rbGhBump(t, 0.7, 0.03 + 0.06 * softness) + 0.26 * rbGhBump(t, 0.5, 0.5),
  sheen: (t, softness) => 0.55 * rbGhBump(t, 0.5, 0.25 + 0.25 * softness) + 0.3 * rbGhBump(t, 0.5, 0.5),
};
const rbGhGradient = (color, opacity, variant, softness) => {
  const profile = RB_GH_PROFILES[variant] ?? RB_GH_PROFILES.streak;
  const stops = Array.from({ length: 33 }, (_, index) => {
    const t = index / 32;
    const alpha = Math.round(Math.min(1, profile(t, softness) * opacity) * 1000) / 10;
    return `color-mix(in srgb, ${color} ${alpha}%, transparent) ${(t * 100).toFixed(1)}%`;
  });
  return `linear-gradient(90deg, ${stops.join(", ")})`;
};
const rbGhEase = (t) => (1 - Math.cos(Math.PI * t)) / 2;

function GlareHover({
  width = "auto",
  height = "auto",
  background = "transparent",
  borderRadius = "10px",
  borderColor = "transparent",
  children,
  glareColor = "#ffffff",
  glareOpacity = 0.5,
  glareAngle = -45,
  glareSize = 30,
  softness = 0.6,
  variant = "streak",
  blendMode = "screen",
  rimGlint = true,
  mode = "hover",
  transitionDuration = 650,
  interval = 3,
  playOnce = false,
  intro = false,
  className = "",
  style = {},
}) {
  const rootRef = useRef(null);
  const glareRef = useRef(null);
  const bandRef = useRef(null);
  const rimRef = useRef(null);
  const engineRef = useRef(null);
  const introRef = useRef(false);
  const settings = { glareAngle, glareSize, transitionDuration, interval, playOnce, intro };
  const settingsRef = useRef(settings);
  settingsRef.current = settings;

  useEffect(() => {
    const root = rootRef.current;
    const glare = glareRef.current;
    if (!root || !glare) return;

    const reduced = window.matchMedia?.("(prefers-reduced-motion: reduce)").matches ?? false;
    const geometry = { band: 0, reach: 0, ux: 0, uy: -1, angle: 0 };
    const state = { pos: 0, velocity: 0, target: 0, presence: 0, presenceTarget: 0, sweep: null, visible: true };
    let raf = 0;
    let last = 0;
    let timer = 0;

    const bands = () => [bandRef.current, rimRef.current].filter(Boolean);

    const write = () => {
      const transform = `translate(-50%, -50%) rotate(${geometry.angle - 90}deg) translateX(${state.pos.toFixed(2)}px)`;
      for (const band of bands()) band.style.transform = transform;
      glare.style.opacity = state.presence.toFixed(3);
    };

    const measure = () => {
      const { glareAngle: angle, glareSize: size } = settingsRef.current;
      const w = root.clientWidth;
      const h = root.clientHeight;
      const radians = (angle * Math.PI) / 180;
      const ux = Math.sin(radians);
      const uy = -Math.cos(radians);
      const diagonal = Math.hypot(w, h);
      const band = Math.max(8, (diagonal * size) / 100);
      const reach = (Math.abs(w * ux) + Math.abs(h * uy)) / 2 + band / 2 + 2;
      const resting = !state.sweep && mode !== "follow";
      Object.assign(geometry, { band, reach, ux, uy, angle });
      for (const element of bands()) {
        element.style.width = `${band}px`;
        element.style.height = `${diagonal + band}px`;
      }
      if (resting) state.pos = state.pos > 0 ? reach : -reach;
      write();
    };

    const frame = (now) => {
      const dt = Math.min(0.05, (now - last) / 1000 || 0);
      last = now;
      let moving = false;
      if (state.sweep) {
        const s = state.sweep;
        const t = Math.min(1, (now - s.start) / s.duration);
        state.pos = s.from + (s.to - s.from) * rbGhEase(t);
        if (t < 1) moving = true;
        else state.sweep = null;
      } else if (mode === "follow") {
        const steps = Math.max(1, Math.ceil(dt / (1 / 120)));
        const h = dt / steps;
        for (let i = 0; i < steps; i++) {
          state.velocity += (170 * (state.target - state.pos) - 24 * state.velocity) * h;
          state.pos += state.velocity * h;
        }
        const tau = state.presenceTarget > state.presence ? 0.18 : 0.4;
        state.presence += (state.presenceTarget - state.presence) * (1 - Math.exp(-dt / tau));
        moving =
          Math.abs(state.target - state.pos) > 0.05 ||
          Math.abs(state.velocity) > 0.05 ||
          Math.abs(state.presenceTarget - state.presence) > 0.002;
        if (!moving) state.presence = state.presenceTarget;
      }
      write();
      raf = moving ? requestAnimationFrame(frame) : 0;
    };

    const wake = () => {
      if (raf) return;
      last = performance.now();
      raf = requestAnimationFrame(frame);
    };

    const sweep = (sign) => {
      if (reduced || !geometry.reach) return;
      const end = sign * geometry.reach;
      const from = state.sweep || Math.abs(state.pos) < geometry.reach ? state.pos : -end;
      if (from === end) return;
      const share = Math.abs(end - from) / (2 * geometry.reach);
      state.sweep = {
        from,
        to: end,
        start: performance.now(),
        duration: Math.max(120, settingsRef.current.transitionDuration * share),
      };
      wake();
    };

    const along = (event) => {
      const rect = root.getBoundingClientRect();
      const dx = event.clientX - (rect.left + rect.width / 2);
      const dy = event.clientY - (rect.top + rect.height / 2);
      return dx * geometry.ux + dy * geometry.uy;
    };

    const follow = (event) => {
      state.target = Math.max(-geometry.reach, Math.min(geometry.reach, along(event)));
      wake();
    };

    const onEnter = (event) => {
      if (mode === "hover") sweep(along(event) > 0 ? -1 : 1);
      if (mode === "follow") {
        if (state.presence < 0.02) {
          state.pos = Math.max(-geometry.reach, Math.min(geometry.reach, along(event)));
          state.velocity = 0;
        }
        state.presenceTarget = reduced ? 0 : 1;
        follow(event);
      }
    };

    const onMove = (event) => {
      if (mode === "follow") follow(event);
    };

    const onLeave = (event) => {
      if (mode === "hover" && !settingsRef.current.playOnce) sweep(along(event) > 0 ? 1 : -1);
      if (mode === "follow") {
        state.presenceTarget = 0;
        wake();
      }
    };

    const onDown = (event) => {
      if (mode === "click") sweep(along(event) > 0 ? -1 : 1);
    };

    const onFocus = (event) => {
      if (mode !== "follow" && event.target.matches?.(":focus-visible")) sweep(1);
    };

    const schedule = () => {
      window.clearTimeout(timer);
      if (mode !== "loop" || reduced) return;
      timer = window.setTimeout(
        () => {
          if (state.visible && !document.hidden) sweep(1);
          schedule();
        },
        Math.max(0.5, settingsRef.current.interval) * 1000
      );
    };

    root.addEventListener("pointerenter", onEnter);
    root.addEventListener("pointermove", onMove);
    root.addEventListener("pointerleave", onLeave);
    root.addEventListener("pointerdown", onDown);
    root.addEventListener("focusin", onFocus);

    const resizeObserver = new ResizeObserver(measure);
    resizeObserver.observe(root);

    const visibilityObserver = new IntersectionObserver(
      ([entry]) => {
        state.visible = entry.isIntersecting;
        if (entry.isIntersecting && settingsRef.current.intro && !introRef.current) {
          introRef.current = true;
          sweep(1);
        }
      },
      { threshold: 0.4 }
    );
    visibilityObserver.observe(root);

    state.presence = mode === "follow" ? 0 : 1;
    state.presenceTarget = state.presence;
    state.pos = -1e4;
    measure();
    schedule();
    engineRef.current = { measure };

    return () => {
      cancelAnimationFrame(raf);
      window.clearTimeout(timer);
      resizeObserver.disconnect();
      visibilityObserver.disconnect();
      root.removeEventListener("pointerenter", onEnter);
      root.removeEventListener("pointermove", onMove);
      root.removeEventListener("pointerleave", onLeave);
      root.removeEventListener("pointerdown", onDown);
      root.removeEventListener("focusin", onFocus);
      engineRef.current = null;
    };
  }, [mode]);

  useEffect(() => {
    engineRef.current?.measure();
  }, [glareAngle, glareSize, rimGlint]);

  const glare = rbGhGradient(glareColor, glareOpacity, variant, softness);
  const rim = rbGhGradient(glareColor, Math.min(1, glareOpacity * 1.8), variant, softness);

  return (
    <div
      ref={rootRef}
      className={`glare-hover${width === "100%" ? " glare-hover--fill" : ""} ${className}`.trim()}
      style={{
        "--gh-width": width,
        "--gh-height": height,
        "--gh-bg": background,
        "--gh-br": borderRadius,
        "--gh-border": borderColor,
        "--gh-glare": glare,
        "--gh-rim": rim,
        "--gh-blend": blendMode,
        ...style,
      }}
    >
      {children}
      <span ref={glareRef} className="glare-hover__glare" aria-hidden="true">
        <span ref={bandRef} className="glare-hover__band" />
        {rimGlint && (
          <span className="glare-hover__rim">
            <span ref={rimRef} className="glare-hover__band glare-hover__band--rim" />
          </span>
        )}
      </span>
    </div>
  );
}

// --- 5. React Bits: <Stepper /> & <Step /> ---
const RB_ST_THEMES = {
  dark: {
    "--stepper-frame": "rgba(38, 35, 46, 0.66)",
    "--stepper-frame-edge": "rgba(255, 255, 255, 0.08)",
    "--stepper-frame-highlight": "rgba(255, 255, 255, 0.07)",
    "--stepper-frame-shadow": "0 22px 44px -20px rgba(0, 0, 0, 0.8), 0 6px 16px -8px rgba(0, 0, 0, 0.5)",
    "--stepper-tile": "linear-gradient(180deg, #3a3644 0%, #27242f 100%)",
    "--stepper-tile-edge": "rgba(255, 255, 255, 0.07)",
    "--stepper-tile-highlight": "rgba(255, 255, 255, 0.12)",
    "--stepper-tile-shadow": "0 4px 10px -4px rgba(0, 0, 0, 0.7)",
    "--stepper-well": "rgba(255, 255, 255, 0.07)",
    "--stepper-track": "rgba(255, 255, 255, 0.1)",
    "--stepper-ink": "#f4f4f5",
    "--stepper-muted": "rgba(244, 244, 245, 0.55)",
    "--stepper-faint": "rgba(255, 255, 255, 0.22)",
    "--stepper-ring": "rgba(244, 244, 245, 0.3)",
    "--stepper-solid": "#f4f4f5",
    "--stepper-solid-ink": "#18181b",
    "--stepper-hover": "brightness(1.12)",
    "--stepper-hover-fill": "rgba(255, 255, 255, 0.04)",
    "--stepper-solid-hover": "brightness(0.9)",
    "--stepper-press": "brightness(0.85)",
  },
  light: {
    "--stepper-frame": "rgba(243, 245, 240, 0.85)",
    "--stepper-frame-edge": "#DCE2D5",
    "--stepper-frame-highlight": "rgba(255, 255, 255, 0.95)",
    "--stepper-frame-shadow": "0 22px 44px -22px rgba(24, 24, 27, 0.22), 0 6px 16px -10px rgba(24, 24, 27, 0.12)",
    "--stepper-tile": "linear-gradient(180deg, #ffffff 0%, #f5f6e0 100%)",
    "--stepper-tile-edge": "#DCE2D5",
    "--stepper-tile-highlight": "rgba(255, 255, 255, 1)",
    "--stepper-tile-shadow": "0 2px 6px -2px rgba(37, 37, 37, 0.14)",
    "--stepper-well": "#F3F5F0",
    "--stepper-track": "#DCE2D5",
    "--stepper-ink": "#252525",
    "--stepper-muted": "#646E62",
    "--stepper-faint": "#B8CFA6",
    "--stepper-ring": "#5E7F47",
    "--stepper-solid": "#5E7F47",
    "--stepper-solid-ink": "#ffffff",
    "--stepper-hover": "brightness(0.97)",
    "--stepper-hover-fill": "rgba(94, 127, 71, 0.06)",
    "--stepper-solid-hover": "brightness(0.94)",
    "--stepper-press": "brightness(0.92)",
  },
};
const RB_ST_SETTLE = "cubic-bezier(0.22, 1, 0.36, 1)";
const rbStReadableOn = (color) => {
  let hex = String(color || "").trim().replace("#", "");
  if (hex.length === 3) hex = hex.replace(/./g, (c) => c + c);
  if (!/^[0-9a-f]{6}$/i.test(hex)) return "#ffffff";
  const [r, g, b] = [0, 2, 4].map((index) => {
    const c = parseInt(hex.slice(index, index + 2), 16) / 255;
    return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
  });
  return 0.2126 * r + 0.7152 * g + 0.0722 * b > 0.4 ? "#18181b" : "#ffffff";
};
const rbStEase = () =>
  typeof CSS !== "undefined" && CSS.supports?.("transition-timing-function", "linear(0, 1)")
    ? RB_SPRING
    : "cubic-bezier(0.34, 1.4, 0.64, 1)";

function StepperCheck() {
  const ref = useRef(null);
  useIsomorphicLayoutEffect(() => {
    const path = ref.current?.querySelector("path");
    if (!path || typeof path.animate !== "function") return;
    if (window.matchMedia?.("(prefers-reduced-motion: reduce)").matches) return;
    path.style.strokeDasharray = "24";
    path.animate([{ strokeDashoffset: 24 }, { strokeDashoffset: 0 }], {
      duration: 360,
      easing: RB_ST_SETTLE,
    });
  }, []);
  return (
    <span ref={ref} className="stepper__check">
      <svg className="w-3.5 h-3.5" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round" viewBox="0 0 24 24" aria-hidden="true">
        <path d="M5 13l4 4L19 7" />
      </svg>
    </span>
  );
}

function Step({ children }) {
  return <div className="stepper__step">{children}</div>;
}

function Stepper({
  children,
  step,
  initialStep = 1,
  onStepChange = () => {},
  onFinalStepCompleted = () => {},
  indicator = "numbers",
  orientation = "horizontal",
  transition = "slide",
  linear = false,
  disableStepIndicators = false,
  renderStepIndicator,
  showFooter = true,
  backButtonText = "Back",
  nextButtonText = "Continue",
  completeButtonText = "Complete",
  backButtonProps = {},
  nextButtonProps = {},
  completedContent,
  theme = "light",
  accentColor,
  frame = true,
  radius = 24,
  width = 440,
  className = "",
  stepCircleContainerClassName = "",
  stepContainerClassName = "",
  contentClassName = "",
  footerClassName = "",
  style,
  ...rest
}) {
  const steps = Children.toArray(children).filter(isValidElement);
  const total = steps.length;
  const controlled = typeof step === "number";
  const [internal, setInternal] = useState(initialStep);
  const current = rbClamp(Math.round(controlled ? step : internal), 1, total + 1);
  const completed = current > total;
  const vertical = orientation === "vertical";
  const kind = vertical ? "numbers" : indicator;
  const labelled = steps.some((entry) => entry.props.title);

  const [compact, setCompact] = useState(false);
  const [tight, setTight] = useState(false);
  const rail = vertical && !compact;
  const [reached, setReached] = useState(current);
  if (current > reached) setReached(current);

  const [view, setView] = useState({ step: current, previous: null, direction: 1, id: 0 });
  if (view.step !== current) {
    setView({ step: current, previous: view.step, direction: current > view.step ? 1 : -1, id: view.id + 1 });
  }

  const rootRef = useRef(null);
  const trackRef = useRef(null);
  const gliderRef = useRef(null);
  const markerRefs = useRef([]);
  const titleRefs = useRef([]);
  const viewportRef = useRef(null);
  const paneRef = useRef(null);
  const leavingRef = useRef(null);
  const heightRef = useRef(0);
  const labelWidths = useRef([]);
  const tightRef = useRef(false);
  tightRef.current = tight;
  const placedRef = useRef(false);

  const go = (target) => {
    const next = rbClamp(target, 1, total + 1);
    if (next === current) return;
    if (!controlled) setInternal(next);
    if (next > total) onFinalStepCompleted();
    else onStepChange(next);
  };

  const reachable = (number) =>
    !disableStepIndicators && number !== current && (!linear || number <= Math.min(reached, total));

  useIsomorphicLayoutEffect(() => {
    const root = rootRef.current;
    if (!root) return;
    const measure = () => {
      const folded = vertical && root.clientWidth < 520;
      setCompact(folded);
      const track = trackRef.current;
      if (!track || !labelled || (vertical && !folded)) {
        setTight(false);
        return;
      }
      const segments = markerRefs.current.slice(0, total);
      if (!tightRef.current) {
        segments.forEach((segment, index) => {
          const title = titleRefs.current[index];
          labelWidths.current[index] = title && segment?.contains(title) ? title.scrollWidth + 8 : 0;
        });
      }
      const badges = segments.reduce(
        (sum, segment) => sum + (segment?.firstElementChild?.getBoundingClientRect().width ?? 22) + 20,
        0
      );
      const labels = labelWidths.current.slice(0, total).reduce((sum, value) => sum + (value || 0), 0);
      const room = track.clientWidth - 8 - 4 * Math.max(0, total - 1);
      setTight(badges + labels > room + 0.5);
    };
    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(root);
    return () => observer.disconnect();
  }, [vertical, labelled, frame, total, kind]);

  useIsomorphicLayoutEffect(() => {
    const viewport = viewportRef.current;
    if (!viewport) return;
    heightRef.current = viewport.offsetHeight;
    const observer = new ResizeObserver(() => {
      heightRef.current = viewport.offsetHeight;
    });
    observer.observe(viewport);
    return () => observer.disconnect();
  }, []);

  useIsomorphicLayoutEffect(() => {
    if (view.id === 0) return;
    const viewport = viewportRef.current;
    const pane = paneRef.current;
    const leaving = leavingRef.current;
    const id = view.id;
    const reduced = window.matchMedia?.("(prefers-reduced-motion: reduce)").matches ?? false;
    const mode = transition === "none" ? "none" : reduced ? "fade" : transition;
    const finish = () => setView((state) => (state.id === id ? { ...state, previous: null } : state));
    if (leaving && pane && leaving.contains(document.activeElement)) pane.focus({ preventScroll: true });
    if (!viewport || typeof viewport.animate !== "function" || mode === "none") {
      finish();
      return;
    }
    for (const element of [viewport, pane, leaving]) element?.getAnimations?.().forEach((animation) => animation.cancel());
    const from = heightRef.current;
    const to = viewport.offsetHeight;
    const spring = rbStEase();
    if (Math.abs(from - to) > 0.5) {
      viewport.animate([{ height: `${from}px` }, { height: `${to}px` }], {
        duration: reduced ? 200 : 560,
        easing: reduced ? RB_ST_SETTLE : spring,
      });
    }
    const axis = vertical ? "Y" : "X";
    const shift = mode === "slide" ? 36 : 0;
    if (pane) {
      if (shift) {
        pane.animate([{ transform: `translate${axis}(${view.direction * shift}px)` }, { transform: "none" }], {
          duration: 560,
          easing: spring,
        });
      }
      pane.animate([{ opacity: 0 }, { opacity: 0, offset: 0.25 }, { opacity: 1 }], {
        duration: 420,
        easing: "ease-out",
      });
    }
    if (leaving) {
      leaving.animate([{ opacity: 1 }, { opacity: 0 }], {
        duration: 140,
        easing: "cubic-bezier(0.2, 0, 0.4, 1)",
        fill: "forwards",
      });
      const exit = leaving.animate(
        [{ transform: "none" }, { transform: `translate${axis}(${-view.direction * shift}px)` }],
        { duration: 200, easing: "cubic-bezier(0.4, 0, 1, 1)", fill: "forwards" }
      );
      exit.onfinish = finish;
    } else finish();
  }, [view.id]);

  useIsomorphicLayoutEffect(() => {
    const track = trackRef.current;
    const glider = gliderRef.current;
    if (!track || !glider) return;
    const place = (shouldAnimate) => {
      const segment = markerRefs.current[Math.min(current, total) - 1];
      if (!segment) return;
      const spring = rbStEase();
      glider.style.transition = shouldAnimate
        ? `transform 560ms ${spring}, width 560ms ${spring}, height 560ms ${spring}, opacity 200ms ease`
        : "opacity 200ms ease";
      glider.style.transform = `translate3d(${segment.offsetLeft}px, ${segment.offsetTop}px, 0)`;
      glider.style.width = `${segment.offsetWidth}px`;
      glider.style.height = `${segment.offsetHeight}px`;
      glider.style.opacity = completed ? "0" : "1";
    };
    place(placedRef.current && !(window.matchMedia?.("(prefers-reduced-motion: reduce)").matches ?? false));
    placedRef.current = true;
    const observer = new ResizeObserver(() => place(false));
    observer.observe(track);
    return () => observer.disconnect();
  }, [current, total, completed, kind, labelled, vertical, compact, tight]);

  const paneContent = (number) => (number > total ? (completedContent ?? null) : steps[number - 1]);
  const accentVars = accentColor
    ? { "--stepper-solid": accentColor, "--stepper-solid-ink": rbStReadableOn(accentColor) }
    : {};

  const badge = (entry, number, status) => (
    <span className="stepper__badge" data-status={status}>
      {status === "complete" ? (
        <StepperCheck />
      ) : entry.props.icon ? (
        <span className="stepper__glyph">{entry.props.icon}</span>
      ) : (
        number
      )}
    </span>
  );

  const header = () => {
    if (kind === "dots") {
      return (
        <div className="stepper__dots">
          {steps.map((entry, index) => {
            const number = index + 1;
            const status = completed || number < current ? "complete" : number === current ? "active" : "upcoming";
            return (
              <button
                key={number}
                type="button"
                className="stepper__dot"
                data-status={status}
                aria-label={entry.props.title ? `Step ${number}: ${entry.props.title}` : `Step ${number}`}
                aria-current={number === current ? "step" : undefined}
                disabled={!reachable(number)}
                onClick={() => go(number)}
              >
                <span className="stepper__dot-mark" data-status={status} />
              </button>
            );
          })}
        </div>
      );
    }
    if (kind === "bars") {
      return (
        <div className="stepper__bars">
          {steps.map((entry, index) => {
            const number = index + 1;
            const filled = completed || number <= current;
            return (
              <button
                key={number}
                type="button"
                className="stepper__bar"
                data-status={completed || number < current ? "complete" : number === current ? "active" : "upcoming"}
                aria-label={entry.props.title ? `Step ${number}: ${entry.props.title}` : `Step ${number}`}
                aria-current={number === current ? "step" : undefined}
                disabled={!reachable(number)}
                onClick={() => go(number)}
              >
                <span className="stepper__bar-track">
                  <span className="stepper__bar-fill" data-filled={filled ? "" : undefined} />
                </span>
              </button>
            );
          })}
        </div>
      );
    }
    return (
      <div ref={trackRef} className="stepper__track" data-layout={rail ? "rail" : "row"}>
        <span ref={gliderRef} className="stepper__glider" aria-hidden="true" />
        {steps.map((entry, index) => {
          const number = index + 1;
          const status = completed || number < current ? "complete" : number === current ? "active" : "upcoming";
          const title = entry.props.title;
          const text = title && !(tight && !rail) && (
            <span className="stepper__text">
              <span
                ref={(element) => {
                  titleRefs.current[index] = element;
                }}
                className="stepper__title"
                data-status={status}
              >
                {title}
              </span>
              {rail && entry.props.description && (
                <span className="stepper__description">{entry.props.description}</span>
              )}
            </span>
          );
          const refCb = (element) => {
            markerRefs.current[index] = element;
          };
          if (renderStepIndicator) {
            return (
              <div key={number} ref={refCb} className="stepper__segment" data-status={status}>
                {renderStepIndicator({ step: number, currentStep: current, onStepClick: (clicked) => go(clicked) })}
                {text}
              </div>
            );
          }
          return (
            <button
              key={number}
              ref={refCb}
              type="button"
              className="stepper__segment"
              data-status={status}
              aria-label={typeof title === "string" ? `Step ${number}: ${title}` : `Step ${number}`}
              aria-current={number === current ? "step" : undefined}
              disabled={!reachable(number)}
              onClick={() => go(number)}
            >
              {badge(entry, number, status)}
              {text}
            </button>
          );
        })}
      </div>
    );
  };

  const isLast = current === total;
  const nextLabel = isLast ? completeButtonText : nextButtonText;
  const { className: backClass = "", onClick: onBackClick, ...backRest } = backButtonProps;
  const { className: nextClass = "", onClick: onNextClick, ...nextRest } = nextButtonProps;

  return (
    <div
      {...rest}
      ref={rootRef}
      className={`stepper stepper--${rail ? "vertical" : "horizontal"}${frame ? " stepper--framed" : ""} ${stepCircleContainerClassName} ${className}`
        .replace(/\s+/g, " ")
        .trim()}
      data-completed={completed ? "" : undefined}
      style={{
        ...(RB_ST_THEMES[theme] ?? RB_ST_THEMES.light),
        "--stepper-radius": `${Math.max(0, radius)}px`,
        "--stepper-spring": RB_SPRING,
        "--stepper-width": rbSize(width),
        ...accentVars,
        ...style,
      }}
    >
      <div className={`stepper__header stepper__header--${kind} ${stepContainerClassName}`.trim()}>{header()}</div>
      <div className="stepper__body">
        <div ref={viewportRef} className={`stepper__viewport ${contentClassName}`.trim()} aria-live="polite">
          {view.previous !== null && (
            <div key={view.id - 1} ref={leavingRef} className="stepper__pane stepper__pane--leaving" aria-hidden="true">
              {paneContent(view.previous)}
            </div>
          )}
          <div key={view.id} ref={paneRef} className="stepper__pane" tabIndex={-1}>
            {paneContent(view.step)}
          </div>
        </div>
        {showFooter && (
          <div
            className="stepper__footer-wrap"
            data-hidden={completed ? "" : undefined}
            aria-hidden={completed ? true : undefined}
          >
            <div className="stepper__footer-clip">
              <div className={`stepper__footer ${footerClassName}`.trim()}>
                <button
                  type="button"
                  {...backRest}
                  className={`stepper__button stepper__button--back ${backClass}`.trim()}
                  data-hidden={current <= 1 ? "" : undefined}
                  tabIndex={completed ? -1 : backRest.tabIndex}
                  onClick={(event) => {
                    onBackClick?.(event);
                    if (!event.defaultPrevented) go(current - 1);
                  }}
                >
                  <AgroIcon name="arrowLeft" className="w-4 h-4" />
                  <span>{backButtonText}</span>
                </button>
                <button
                  type="button"
                  {...nextRest}
                  className={`stepper__button stepper__button--next ${nextClass}`.trim()}
                  tabIndex={completed ? -1 : nextRest.tabIndex}
                  onClick={(event) => {
                    onNextClick?.(event);
                    if (!event.defaultPrevented) go(current + 1);
                  }}
                >
                  <span>{nextLabel}</span>
                  {isLast ? (
                    <AgroIcon name="check" className="w-4 h-4" />
                  ) : (
                    <AgroIcon name="arrowRight" className="w-4 h-4" />
                  )}
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
      {frame && <span className="stepper__rim" aria-hidden="true" />}
    </div>
  );
}

function rbPrefersReducedMotion() {
  return typeof window !== "undefined" && Boolean(window.matchMedia?.("(prefers-reduced-motion: reduce)").matches);
}

// =========================================================================
// 6. <BlurText /> — Staggered word reveal tuned for multilingual headlines
// =========================================================================
function BlurText({
  text = "",
  delay = 40,
  duration = 380,
  trigger = "load",
  className = "",
  style,
}) {
  const ref = useRef(null);
  const inView = rbUseInView(ref, { once: true, margin: "0px" });
  const [mountedReady, setMountedReady] = useState(() => rbPrefersReducedMotion());
  const words = useMemo(() => String(text || "").trim().split(/\s+/).filter(Boolean), [text]);

  useEffect(() => {
    if (trigger !== "load") return undefined;
    if (rbPrefersReducedMotion()) {
      setMountedReady(true);
      return undefined;
    }
    setMountedReady(false);
    const id = requestAnimationFrame(() => setMountedReady(true));
    return () => cancelAnimationFrame(id);
  }, [text, trigger]);

  const visible = rbPrefersReducedMotion() || (trigger === "load" ? mountedReady : inView);

  return (
    <span
      ref={ref}
      className={`rb-blur-text ${className}`.trim()}
      data-visible={visible ? "true" : "false"}
      style={{
        "--rb-blur-ms": `${Math.max(120, duration)}ms`,
        ...style,
      }}
    >
      {words.map((word, idx) => (
        <span
          key={`${word}-${idx}`}
          className="rb-blur-word"
          style={{
            "--rb-blur-delay": `${idx * Math.max(0, delay)}ms`,
            marginRight: idx < words.length - 1 ? "0.26em" : 0,
          }}
        >
          {word}
        </span>
      ))}
    </span>
  );
}

// =========================================================================
// 7. <FadeContent /> — Soft entrance reveal for cards and diagnosis output
// =========================================================================
function FadeContent({
  children,
  blur = false,
  duration = 380,
  delay = 0,
  yOffset = 10,
  initialOpacity = 0,
  trigger = "view",
  className = "",
  style,
}) {
  const ref = useRef(null);
  const inView = rbUseInView(ref, { once: true, margin: "-24px" });
  const [loaded, setLoaded] = useState(() => rbPrefersReducedMotion());

  useEffect(() => {
    if (trigger !== "load") return undefined;
    if (rbPrefersReducedMotion()) {
      setLoaded(true);
      return undefined;
    }
    const id = requestAnimationFrame(() => setLoaded(true));
    return () => cancelAnimationFrame(id);
  }, [trigger]);

  const visible = rbPrefersReducedMotion() || (trigger === "load" ? loaded : inView);

  return (
    <div
      ref={ref}
      className={`rb-fade-content ${className}`.trim()}
      data-visible={visible ? "true" : "false"}
      style={{
        "--rb-fade-ms": `${Math.max(120, duration)}ms`,
        "--rb-fade-delay": `${Math.max(0, delay)}ms`,
        "--rb-fade-y": `${yOffset}px`,
        "--rb-fade-blur": blur ? "6px" : "0px",
        "--rb-fade-init": String(initialOpacity),
        ...style,
      }}
    >
      {children}
    </div>
  );
}

// =========================================================================
// 8. <ShinyText /> — Restrained olive/amber shimmer badge accent
// =========================================================================
function ShinyText({
  text,
  children,
  variant = "olive",
  speed = 4.5,
  disabled = false,
  className = "",
}) {
  const content = children !== undefined ? children : text;
  const paused = disabled || rbPrefersReducedMotion();
  return (
    <span
      className={`rb-shiny-text ${variant === "amber" ? "rb-shiny-text--amber" : ""} ${paused ? "rb-shiny-text--paused" : ""} ${className}`.trim()}
      style={{ "--rb-shine-speed": `${Math.max(1.5, speed)}s` }}
    >
      {content}
    </span>
  );
}

// =========================================================================
// 9. <Magnet /> — Tactile magnetic pull on primary buttons (mouse only)
// =========================================================================
function Magnet({
  children,
  padding = 32,
  disabled = false,
  magnetStrength = 7,
  block = false,
  activeTransition = "transform 0.25s cubic-bezier(0.22, 1, 0.36, 1)",
  inactiveTransition = "transform 0.45s cubic-bezier(0.22, 1, 0.36, 1)",
  className = "",
  innerClassName = "",
  style,
}) {
  const magnetRef = useRef(null);
  const [isActive, setIsActive] = useState(false);
  const [position, setPosition] = useState({ x: 0, y: 0 });

  useEffect(() => {
    const coarse = typeof window !== "undefined" && window.matchMedia?.("(pointer: coarse)").matches;
    if (disabled || coarse || rbPrefersReducedMotion()) {
      setPosition({ x: 0, y: 0 });
      setIsActive(false);
      return undefined;
    }

    const onMove = (e) => {
      const node = magnetRef.current;
      if (!node) return;
      const rect = node.getBoundingClientRect();
      const cx = rect.left + rect.width / 2;
      const cy = rect.top + rect.height / 2;
      const distX = Math.abs(cx - e.clientX);
      const distY = Math.abs(cy - e.clientY);
      if (distX < rect.width / 2 + padding && distY < rect.height / 2 + padding) {
        setIsActive(true);
        const stepX = (e.clientX - cx) / Math.max(1, magnetStrength);
        const stepY = (e.clientY - cy) / Math.max(1, magnetStrength);
        setPosition({ x: stepX, y: stepY });
      } else {
        setIsActive(false);
        setPosition({ x: 0, y: 0 });
      }
    };

    window.addEventListener("mousemove", onMove, { passive: true });
    return () => window.removeEventListener("mousemove", onMove);
  }, [padding, disabled, magnetStrength]);

  return (
    <div
      ref={magnetRef}
      className={`rb-magnet ${block ? "rb-magnet--block" : ""} ${className}`.trim()}
      style={style}
    >
      <div
        className={`rb-magnet__inner ${innerClassName}`.trim()}
        style={{
          transform: `translate3d(${position.x.toFixed(2)}px, ${position.y.toFixed(2)}px, 0)`,
          transition: isActive ? activeTransition : inactiveTransition,
        }}
      >
        {children}
      </div>
    </div>
  );
}

// =========================================================================
// 10. <ClickSpark /> — Subtle botanical spark feedback on interactive taps
// =========================================================================
function ClickSpark({
  children,
  sparkColor = "#5E7F47",
  sparkSize = 8,
  sparkRadius = 15,
  sparkCount = 7,
  duration = 320,
  block = false,
  className = "",
  style,
}) {
  const wrapRef = useRef(null);
  const canvasRef = useRef(null);
  const sparksRef = useRef([]);
  const rafRef = useRef(0);

  useEffect(() => {
    const wrap = wrapRef.current;
    const canvas = canvasRef.current;
    if (!wrap || !canvas) return undefined;

    const resize = () => {
      const rect = wrap.getBoundingClientRect();
      const dpr = Math.min(2, window.devicePixelRatio || 1);
      const w = Math.max(1, Math.round(rect.width));
      const h = Math.max(1, Math.round(rect.height));
      if (canvas.width !== Math.round(w * dpr) || canvas.height !== Math.round(h * dpr)) {
        canvas.width = Math.round(w * dpr);
        canvas.height = Math.round(h * dpr);
        canvas.style.width = `${w}px`;
        canvas.style.height = `${h}px`;
      }
    };

    resize();
    let frameId = 0;
    const ro =
      typeof ResizeObserver !== "undefined"
        ? new ResizeObserver(() => {
            if (frameId) cancelAnimationFrame(frameId);
            frameId = requestAnimationFrame(resize);
          })
        : null;
    ro?.observe(wrap);
    return () => {
      if (frameId) cancelAnimationFrame(frameId);
      ro?.disconnect();
      if (rafRef.current) cancelAnimationFrame(rafRef.current);
    };
  }, []);

  const startLoop = useCallback(() => {
    if (rafRef.current) return;
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    const tick = (now) => {
      const dpr = Math.min(2, window.devicePixelRatio || 1);
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      ctx.clearRect(0, 0, canvas.width, canvas.height);

      sparksRef.current = sparksRef.current.filter((spark) => {
        const elapsed = now - spark.startTime;
        if (elapsed >= duration) return false;
        const progress = elapsed / duration;
        const eased = progress * (2 - progress);
        const dist = eased * sparkRadius;
        const len = sparkSize * (1 - eased);
        const cos = Math.cos(spark.angle);
        const sin = Math.sin(spark.angle);

        ctx.save();
        ctx.globalAlpha = Math.max(0, 1 - progress * 0.9);
        ctx.strokeStyle = sparkColor;
        ctx.lineWidth = 1.8;
        ctx.lineCap = "round";
        ctx.beginPath();
        ctx.moveTo(spark.x + dist * cos, spark.y + dist * sin);
        ctx.lineTo(spark.x + (dist + len) * cos, spark.y + (dist + len) * sin);
        ctx.stroke();
        ctx.restore();
        return true;
      });

      if (sparksRef.current.length > 0) {
        rafRef.current = requestAnimationFrame(tick);
      } else {
        rafRef.current = 0;
      }
    };

    rafRef.current = requestAnimationFrame(tick);
  }, [duration, sparkColor, sparkRadius, sparkSize]);

  const handleTrigger = (e) => {
    if (rbPrefersReducedMotion()) return;
    const canvas = canvasRef.current;
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    const x = e.clientX - rect.left;
    const y = e.clientY - rect.top;
    const now = performance.now();
    for (let i = 0; i < sparkCount; i += 1) {
      sparksRef.current.push({
        x,
        y,
        angle: (2 * Math.PI * i) / sparkCount + (Math.random() - 0.5) * 0.2,
        startTime: now,
      });
    }
    startLoop();
  };

  return (
    <div
      ref={wrapRef}
      onPointerDownCapture={handleTrigger}
      className={`relative ${block ? "block w-full" : "inline-block"} ${className}`.trim()}
      style={style}
    >
      <canvas
        ref={canvasRef}
        aria-hidden="true"
        className="pointer-events-none absolute inset-0 z-20"
      />
      {children}
    </div>
  );
}

// =========================================================================
// 11. <TiltedCard /> — Gentle perspective depth tilt for specimen thumbnails
// =========================================================================
function TiltedCard({
  children,
  rotateAmplitude = 5,
  scaleOnHover = 1.015,
  glare = true,
  className = "",
  style,
}) {
  const cardRef = useRef(null);
  const glareRef = useRef(null);

  const handleMove = (e) => {
    if (rbPrefersReducedMotion() || !cardRef.current) return;
    const rect = cardRef.current.getBoundingClientRect();
    const nx = rbClamp((e.clientX - rect.left) / Math.max(1, rect.width) - 0.5, -0.5, 0.5);
    const ny = rbClamp((e.clientY - rect.top) / Math.max(1, rect.height) - 0.5, -0.5, 0.5);
    const rx = (-ny * rotateAmplitude * 2).toFixed(2);
    const ry = (nx * rotateAmplitude * 2).toFixed(2);
    cardRef.current.style.transform = `perspective(700px) rotateX(${rx}deg) rotateY(${ry}deg) scale3d(${scaleOnHover}, ${scaleOnHover}, 1)`;
    if (glareRef.current) {
      glareRef.current.style.setProperty("--rb-tilt-gx", `${((nx + 0.5) * 100).toFixed(1)}%`);
      glareRef.current.style.setProperty("--rb-tilt-gy", `${((ny + 0.5) * 100).toFixed(1)}%`);
      glareRef.current.style.opacity = "1";
    }
  };

  const handleLeave = () => {
    if (cardRef.current) {
      cardRef.current.style.transform = "perspective(700px) rotateX(0deg) rotateY(0deg) scale3d(1, 1, 1)";
    }
    if (glareRef.current) glareRef.current.style.opacity = "0";
  };

  return (
    <div
      ref={cardRef}
      onPointerMove={handleMove}
      onPointerLeave={handleLeave}
      className={`rb-tilted-card ${className}`.trim()}
      style={style}
    >
      {children}
      {glare && <span ref={glareRef} className="rb-tilted-glare" aria-hidden="true" />}
    </div>
  );
}

// =========================================================================
// 12. <AnimatedNavTabs /> — Spring sliding active indicator for desktop nav
// =========================================================================
function AnimatedNavTabs({ items, activeId, onSelect }) {
  const navRef = useRef(null);
  const pillRef = useRef(null);
  const btnRefs = useRef({});
  const labelsKey = useMemo(() => (items || []).map((i) => `${i.id}:${i.label}`).join("|"), [items]);

  const positionPill = useCallback(() => {
    const nav = navRef.current;
    const pill = pillRef.current;
    const activeBtn = btnRefs.current[activeId];
    if (!nav || !pill || !activeBtn) return;
    pill.style.width = `${activeBtn.offsetWidth}px`;
    pill.style.transform = `translate3d(${activeBtn.offsetLeft}px, 0, 0)`;
    pill.dataset.ready = "true";
  }, [activeId]);

  useIsomorphicLayoutEffect(() => {
    positionPill();
  }, [positionPill, labelsKey]);

  useEffect(() => {
    const nav = navRef.current;
    if (!nav || typeof ResizeObserver === "undefined") return undefined;
    let frameId = 0;
    const ro = new ResizeObserver(() => {
      if (frameId) cancelAnimationFrame(frameId);
      frameId = requestAnimationFrame(() => positionPill());
    });
    ro.observe(nav);
    return () => {
      if (frameId) cancelAnimationFrame(frameId);
      ro.disconnect();
    };
  }, [positionPill]);

  return (
    <nav ref={navRef} aria-label="Primary navigation" className="rb-nav-track hidden xl:flex items-center gap-0.5 2xl:gap-1 min-w-0 overflow-x-auto no-scrollbar">
      <span ref={pillRef} className="rb-nav-pill" aria-hidden="true" />
      {(items || []).map((item) => {
        const active = activeId === item.id;
        return (
          <button
            key={item.id}
            ref={(el) => { btnRefs.current[item.id] = el; }}
            type="button"
            aria-current={active ? "page" : undefined}
            onClick={() => onSelect(item.id)}
            className={`rb-nav-btn px-2 2xl:px-2.5 py-1.5 2xl:py-2 rounded-xl text-[11px] 2xl:text-xs font-bold transition-colors flex items-center gap-1 2xl:gap-1.5 whitespace-nowrap shrink-0 ${
              active
                ? "text-[#3E4F47]"
                : "text-[#646E62] hover:text-[#252525] hover:bg-[#F3F5F0]/60"
            }`}
          >
            <svg className="w-3.5 h-3.5 shrink-0" aria-hidden="true" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d={item.icon} />
            </svg>
            <span className="xl:inline 2xl:hidden">{item.shortLabel || item.label}</span>
            <span className="hidden 2xl:inline">{item.label}</span>
          </button>
        );
      })}
    </nav>
  );
}

// Restrained KPI transition powered by React Bits <CountUp />
function MetricValue({ value, decimals = 0, duration = 650, suffix = "", mode = "count", replayOnHover = true }) {
  const target = Number(value) || 0;
  return (
    <CountUp
      to={target}
      decimals={decimals}
      duration={Math.max(0.25, duration / 1000)}
      suffix={suffix}
      mode={mode}
      easing="easeOut"
      trigger="load"
      replayOnHover={replayOnHover}
      className="tabular-nums"
    />
  );
}

// =========================================================================
// CROSS-PLATFORM UX SYSTEM COMPONENTS (Themes, Password, Tooltip, Search, Tour, Autosave)
// =========================================================================
function applyThemeAndLayoutToDom(themePref = "system", layoutPref = "comfortable") {
  if (typeof document === "undefined") return "light";
  const pref = ["light", "dark", "system"].includes(themePref) ? themePref : "system";
  const sysDark = typeof window !== "undefined" && window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
  const resolved = pref === "system" ? (sysDark ? "dark" : "light") : pref;
  const root = document.documentElement;
  root.dataset.themePref = pref;
  root.dataset.theme = resolved;
  root.classList.toggle("dark", resolved === "dark");
  root.style.colorScheme = resolved;
  root.dataset.layout = layoutPref === "compact" ? "compact" : "comfortable";
  try {
    localStorage.setItem("agrovision_theme", pref);
    localStorage.setItem("agrovision_layout", root.dataset.layout);
  } catch (e) {}
  return resolved;
}

function ThemeToggleButton({ themePref = "system", lang = "en", onChangeTheme }) {
  const sysDark = typeof window !== "undefined" && window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
  const resolved = themePref === "system" ? (sysDark ? "dark" : "light") : themePref;
  const nextTheme = resolved === "dark" ? "light" : "dark";
  const label = resolved === "dark"
    ? agroTr(lang, "Dark", "डार्क", "ਡਾਰਕ")
    : agroTr(lang, "Light", "लाइट", "ਲਾਈਟ");
  const prefix = agroTr(lang, "Theme", "थीम", "ਥੀਮ");
  const switchHint = nextTheme === "dark"
    ? agroTr(lang, "switch to Dark mode", "डार्क मोड चालू करें", "ਡਾਰਕ ਮੋਡ ਚਾਲੂ ਕਰੋ")
    : agroTr(lang, "switch to Light mode", "लाइट मोड चालू करें", "ਲਾਈਟ ਮੋਡ ਚਾਲੂ ਕਰੋ");
  return (
    <button
      type="button"
      onClick={() => onChangeTheme && onChangeTheme(nextTheme)}
      title={`${prefix}: ${label} — ${switchHint}`}
      aria-label={`Theme: ${label} — ${switchHint}`}
      className="w-9 sm:w-11 h-11 2xl:w-auto 2xl:px-2.5 rounded-xl bg-[#F3F5F0] border border-[#DCE2D5] text-[#3E4F47] hover:bg-[#DCE2D5]/50 transition inline-flex items-center justify-center gap-1.5 text-[11px] font-bold"
    >
      <svg className="w-4 h-4 shrink-0" aria-hidden="true" fill="none" stroke="currentColor" viewBox="0 0 24 24">
        {resolved === "dark" ? (
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M20.354 15.354A9 9 0 018.646 3.646 9.003 9.003 0 0012 21a9.003 9.003 0 008.354-5.646z" />
        ) : (
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" />
        )}
      </svg>
      <span className="sr-only 2xl:not-sr-only">{prefix}: {label}</span>
    </button>
  );
}

function PasswordField({
  id,
  label,
  value,
  onChange,
  placeholder = "",
  autoComplete = "current-password",
  maxLength = 64,
  error = "",
  inputRef = null,
  required = false,
  className = "",
}) {
  const [visible, setVisible] = useState(false);
  const activeLang = (() => { try { return localStorage.getItem("agro_lang") || "en"; } catch (e) { return "en"; } })();
  const autoId = useMemo(() => id || `pwd-${Math.random().toString(36).slice(2, 8)}`, [id]);
  const errorId = error ? `${autoId}-error` : undefined;
  return (
    <div className="w-full">
      {label && (
        <label htmlFor={autoId} className="block text-xs font-bold text-[#3E4F47] mb-1">
          {label}
        </label>
      )}
      <div className="relative flex items-center">
        <input
          id={autoId}
          ref={inputRef}
          type={visible ? "text" : "password"}
          autoComplete={autoComplete}
          maxLength={maxLength}
          value={value}
          onChange={onChange}
          placeholder={placeholder}
          required={required}
          aria-invalid={error ? "true" : "false"}
          aria-describedby={errorId}
          className={`w-full pr-16 pl-3.5 py-2.5 min-h-[44px] bg-[#EBF2E4] border rounded-xl text-xs font-mono font-bold text-[#252525] focus:ring-2 focus:ring-[#88A76E] focus:outline-none ${
            error ? "border-[#B43C2E]" : "border-[#DCE2D5]"
          } ${className}`}
        />
        <button
          type="button"
          onClick={() => setVisible((v) => !v)}
          aria-pressed={visible}
          aria-label={visible
            ? agroTr(activeLang, "Hide password or PIN", "पासवर्ड या PIN छिपाएं", "ਪਾਸਵਰਡ ਜਾਂ PIN ਲੁਕਾਓ")
            : agroTr(activeLang, "Show password or PIN", "पासवर्ड या PIN दिखाएं", "ਪਾਸਵਰਡ ਜਾਂ PIN ਦਿਖਾਓ")}
          className="agro-inline-micro absolute right-1.5 min-h-[36px] px-2.5 rounded-lg text-[11px] font-extrabold text-[#3E4F47] hover:bg-white/60"
        >
          {visible ? agroTr(activeLang, "Hide", "छिपाएं", "ਲੁਕਾਓ") : agroTr(activeLang, "Show", "दिखाएं", "ਦਿਖਾਓ")}
        </button>
      </div>
      {error && (
        <p id={errorId} role="alert" className="mt-1 text-[11px] font-bold text-[#B43C2E]">
          {error}
        </p>
      )}
    </div>
  );
}

function AgroTooltip({ term, description, tourId = null }) {
  const [open, setOpen] = useState(false);
  const [coords, setCoords] = useState(null);
  const btnRef = useRef(null);
  const tipId = useMemo(() => `tip-${Math.random().toString(36).slice(2, 8)}`, []);

  const updatePos = useCallback(() => {
    if (!btnRef.current) return;
    const r = btnRef.current.getBoundingClientRect();
    const width = Math.min(260, window.innerWidth - 24);
    const left = Math.max(12, Math.min(window.innerWidth - width - 12, r.left + r.width / 2 - width / 2));
    const placeBelow = r.top < 140;
    const top = placeBelow ? r.bottom + 8 : Math.max(12, r.top - 8);
    setCoords({ left, top, width, placeBelow });
  }, []);

  useEffect(() => {
    if (!open) return undefined;
    updatePos();
    const onScrollOrResize = () => updatePos();
    const onDocDown = (e) => {
      if (btnRef.current && !btnRef.current.contains(e.target)) {
        setOpen(false);
      }
    };
    window.addEventListener("resize", onScrollOrResize);
    window.addEventListener("scroll", onScrollOrResize, true);
    document.addEventListener("mousedown", onDocDown);
    document.addEventListener("touchstart", onDocDown, { passive: true });
    return () => {
      window.removeEventListener("resize", onScrollOrResize);
      window.removeEventListener("scroll", onScrollOrResize, true);
      document.removeEventListener("mousedown", onDocDown);
      document.removeEventListener("touchstart", onDocDown);
    };
  }, [open, updatePos]);

  const tipNode = (open && coords && typeof document !== "undefined" && typeof ReactDOM !== "undefined" && ReactDOM.createPortal)
    ? ReactDOM.createPortal(
        <span
          id={tipId}
          role="tooltip"
          style={{
            position: "fixed",
            left: `${coords.left}px`,
            top: `${coords.top}px`,
            width: `${coords.width}px`,
            transform: coords.placeBelow ? "none" : "translateY(-100%)",
            zIndex: 90,
          }}
          className="p-3 rounded-xl bg-[#14281F] text-[#EDF2E8] text-[11px] leading-relaxed font-medium shadow-2xl border border-[#88A76E]/55 text-left pointer-events-none"
        >
          <strong className="block font-extrabold text-[#B8CFA6] mb-0.5">{term}</strong>
          {description}
        </span>,
        document.body
      )
    : null;

  return (
    <span
      className="relative inline-flex items-center align-middle ml-1"
      onMouseEnter={() => setOpen(true)}
      onMouseLeave={() => setOpen(false)}
    >
      <button
        ref={btnRef}
        type="button"
        data-tour={tourId || undefined}
        onClick={(e) => {
          e.stopPropagation();
          setOpen((v) => !v);
        }}
        onFocus={() => setOpen(true)}
        onBlur={() => setOpen(false)}
        onKeyDown={(e) => { if (e.key === "Escape") setOpen(false); }}
        aria-label={`Explain ${term}`}
        aria-expanded={open}
        aria-describedby={open ? tipId : undefined}
        className="agro-inline-micro inline-flex items-center justify-center w-5 h-5 rounded-full bg-[#EFF1DC] border border-[#C6CEBA] text-[10px] font-black text-[#3E4F47] hover:bg-[#5E7F47] hover:text-white transition"
      >
        ?
      </button>
      {tipNode}
    </span>
  );
}

function AgroBreadcrumbs({ items = [], onNavigate }) {
  if (!items || items.length <= 1) return null;
  const last = items[items.length - 1];
  const first = items[0];
  return (
    <nav aria-label="Breadcrumb" className="flex items-center gap-1.5 text-xs text-[#646E62] flex-wrap">
      <button
        type="button"
        onClick={() => first.tab && onNavigate && onNavigate(first.tab)}
        className="agro-inline-micro px-2 py-1 rounded-lg hover:bg-[#EFF1DC] font-bold text-[#3E4F47] min-h-[36px] inline-flex items-center"
      >
        {first.label}
      </button>
      {items.length > 2 && (
        <>
          <span aria-hidden="true" className="text-[#889485]">/</span>
          <span className="sm:hidden text-[#889485] px-1">…</span>
          {items.slice(1, -1).map((mid, i) => (
            <React.Fragment key={i}>
              <button
                type="button"
                onClick={() => mid.tab && onNavigate && onNavigate(mid.tab)}
                className="agro-inline-micro hidden sm:inline-flex items-center px-2 py-1 rounded-lg hover:bg-[#EFF1DC] font-semibold text-[#3E4F47] min-h-[36px]"
              >
                {mid.label}
              </button>
              <span aria-hidden="true" className="hidden sm:inline text-[#889485]">/</span>
            </React.Fragment>
          ))}
        </>
      )}
      <span aria-hidden="true" className="text-[#889485]">/</span>
      <span aria-current="page" className="px-2 py-1 font-extrabold text-[#252525] truncate max-w-[200px] sm:max-w-none">
        {last.label}
      </span>
    </nav>
  );
}

function useDebouncedDraftAutosave(storageKey, data, { enabled = true, excludeKeys = ["pin", "password", "otp", "token"] } = {}) {
  const [status, setStatus] = useState("idle"); // idle | saving | saved | failed
  const [lastSavedAt, setLastSavedAt] = useState(null);

  const sanitize = useCallback((obj) => {
    const clean = {};
    Object.entries(obj || {}).forEach(([k, v]) => {
      const low = k.toLowerCase();
      if (excludeKeys.some((ex) => low.includes(ex))) return;
      clean[k] = v;
    });
    return clean;
  }, [excludeKeys]);

  const persistNow = useCallback(() => {
    if (!enabled || !storageKey) return;
    try {
      const payload = { data: sanitize(data), updatedAt: new Date().toISOString() };
      localStorage.setItem(storageKey, JSON.stringify(payload));
      setStatus("saved");
      setLastSavedAt(payload.updatedAt);
    } catch (e) {
      setStatus("failed");
    }
  }, [enabled, storageKey, data, sanitize]);

  useEffect(() => {
    if (!enabled || !storageKey) return undefined;
    setStatus("saving");
    const timer = window.setTimeout(persistNow, 650);
    return () => window.clearTimeout(timer);
  }, [enabled, storageKey, JSON.stringify(data)]);

  const clearDraft = useCallback(() => {
    if (!storageKey) return;
    try { localStorage.removeItem(storageKey); } catch (e) {}
    setStatus("idle");
  }, [storageKey]);

  return { status, lastSavedAt, retrySave: persistNow, clearDraft };
}

function DraftStatusBadge({ status, onRetry, lang = (typeof window !== "undefined" && window.currentAgroLang) || "en" }) {
  if (!status || status === "idle") return null;
  if (status === "saving") {
    return <span className="text-[11px] font-bold text-[#646E62]">{agroTr(lang, "Saving draft…", "ड्राफ़्ट सहेजा जा रहा है…", "ਡਰਾਫਟ ਸੰਭਾਲਿਆ ਜਾ ਰਿਹਾ ਹੈ…")}</span>;
  }
  if (status === "saved") {
    return <span className="text-[11px] font-bold text-[#4D6B39]">{agroTr(lang, "Draft saved locally", "ड्राफ़्ट स्थानीय रूप से सहेजा गया", "ਡਰਾਫਟ ਸਥਾਨਕ ਤੌਰ 'ਤੇ ਸੰਭਾਲਿਆ ਗਿਆ")}</span>;
  }
  return (
    <span className="inline-flex items-center gap-1.5 text-[11px] font-bold text-[#B43C2E]">
      <span>{agroTr(lang, "Autosave failed", "ऑटो-सेव विफल", "ਆਟੋ-ਸੇਵ ਅਸਫਲ")}</span>
      {onRetry && (
        <button type="button" onClick={onRetry} className="agro-inline-micro underline font-extrabold">
          {agroTr(lang, "Retry", "पुनः प्रयास", "ਦੁਬਾਰਾ ਕੋਸ਼ਿਸ਼")}
        </button>
      )}
    </span>
  );
}

function GlobalSearchModal({ open, lang = "en", plantedCrops = [], onClose, onNavigate, onSelectParcel, onToast }) {
  const [query, setQuery] = useState("");
  const [results, setResults] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const inputRef = useRef(null);

  useEffect(() => {
    if (!open) return undefined;
    const timer = window.setTimeout(() => inputRef.current?.focus(), 40);
    const onKey = (e) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKey);
    return () => {
      window.clearTimeout(timer);
      window.removeEventListener("keydown", onKey);
    };
  }, [open, onClose]);

  const executeSearch = useCallback(async (q) => {
    const trimmed = q.trim();
    if (!trimmed) {
      setResults(null);
      setError("");
      return;
    }
    setLoading(true);
    setError("");
    try {
      const data = await window.AgriAPI.globalSearch(trimmed, 6);
      setResults(data);
    } catch (err) {
      setError(err.message || agroTr(lang, "Search failed", "खोज विफल", "ਖੋਜ ਅਸਫਲ"));
    } finally {
      setLoading(false);
    }
  }, [lang]);

  useEffect(() => {
    if (!open) return undefined;
    const id = window.setTimeout(() => executeSearch(query), 250);
    return () => window.clearTimeout(id);
  }, [open, query, executeSearch]);

  if (!open) return null;
  const groups = results?.groups || {};
  const parcels = groups.parcels || [];
  const reports = groups.reports || [];
  const plantedSet = new Set((plantedCrops || []).map((c) => String(c || "").trim().toLowerCase()).filter(Boolean));
  const crops = (groups.crops || []).filter((c) => {
    if (plantedSet.size === 0) return false;
    const label = String(c.title || c.id || "").toLowerCase();
    return Array.from(plantedSet).some((pc) => label.includes(pc) || pc.includes(label));
  });
  const totalHits = parcels.length + reports.length + crops.length;

  return (
    <div
      className="fixed inset-0 z-[62] bg-black/55 backdrop-blur-xs flex items-start justify-center p-3 sm:p-6 pt-14 sm:pt-20"
      role="dialog"
      aria-modal="true"
      aria-label={agroTr(lang, "Global search", "वैश्विक खोज", "ਗਲੋਬਲ ਖੋਜ")}
      onClick={onClose}
    >
      <SpotlightCard
        theme="auto"
        spotlightColor="#88A76E"
        intensity={0.1}
        className="max-w-xl w-full shadow-2xl overflow-hidden"
        style={{ borderRadius: "1rem", padding: 0 }}
        onClick={(e) => e.stopPropagation()}
      >
        <div data-tour="global-search-input" className="p-3 border-b border-[#DCE2D5] flex items-center gap-2">
          <AgroIcon name="search" className="w-4 h-4 text-[#646E62] shrink-0" />
          <input
            ref={inputRef}
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder={agroTr(lang, "Search your parcels, diagnostic scans, or planted crop…", "अपने खेत, जांच रिपोर्ट या रोपी गई फसल खोजें…", "ਆਪਣੇ ਖੇਤ, ਜਾਂਚ ਰਿਪੋਰਟਾਂ ਜਾਂ ਬੀਜੀ ਫ਼ਸਲ ਖੋਜੋ…")}
            aria-label={agroTr(lang, "Search parcels, reports, and planted crop", "खेत, रिपोर्ट और रोपी गई फसल खोजें", "ਖੇਤ, ਰਿਪੋਰਟਾਂ ਅਤੇ ਬੀਜੀ ਫ਼ਸਲ ਖੋਜੋ")}
            className="flex-1 min-h-[44px] px-2 bg-transparent text-sm text-[#252525] focus:outline-none"
          />
          {results && totalHits > 0 && (
            <span className="px-2 py-0.5 rounded-full bg-[#EBF2E4] border border-[#B8CFA6] text-[10px] font-extrabold text-[#425C31] tabular-nums">
              <CountUp to={totalHits} duration={0.35} trigger="load" /> {agroTr(lang, "hits", "परिणाम", "ਨਤੀਜੇ")}
            </span>
          )}
          <button
            type="button"
            onClick={onClose}
            aria-label={agroTr(lang, "Close global search", "खोज बंद करें", "ਖੋਜ ਬੰਦ ਕਰੋ")}
            className="px-3 rounded-xl bg-[#F3F5F0] hover:bg-[#EBF2E4] text-xs font-bold text-[#3E4F47]"
          >
            {agroTr(lang, "Esc", "बंद", "ਬੰਦ")}
          </button>
        </div>
        <div className="max-h-[65vh] overflow-y-auto p-3 space-y-4 text-xs">
          {!query.trim() && (
            <p className="text-center text-[#646E62] py-6">
              {agroTr(lang, "Type a crop name, farm parcel, symptom, or report ID.", "फसल का नाम, खेत, लक्षण या रिपोर्ट ID लिखें।", "ਫ਼ਸਲ ਦਾ ਨਾਮ, ਖੇਤ, ਲੱਛਣ ਜਾਂ ਰਿਪੋਰਟ ID ਲਿਖੋ।")}{" "}
              <kbd className="px-1.5 py-0.5 rounded bg-[#EFF1DC] border border-[#D5D8B3] font-mono">Ctrl+K</kbd>
            </p>
          )}
          {loading && <p className="text-center text-[#646E62] py-6 font-bold">{agroTr(lang, "Searching your workspace…", "आपके डेटा में खोज हो रही है…", "ਤੁਹਾਡੇ ਡੇਟਾ ਵਿੱਚ ਖੋਜ ਹੋ ਰਹੀ ਹੈ…")}</p>}
          {error && (
            <div className="p-3 rounded-xl bg-[#FAF0ED] border border-[#E8C4BE] text-[#96473A] flex items-center justify-between">
              <span className="font-bold">{error}</span>
              <button type="button" onClick={() => executeSearch(query)} className="px-3 py-1 rounded-lg bg-white border border-[#E8C4BE] font-extrabold">
                {agroTr(lang, "Retry", "पुनः प्रयास", "ਦੁਬਾਰਾ ਕੋਸ਼ਿਸ਼")}
              </button>
            </div>
          )}
          {!loading && !error && results && totalHits === 0 && (
            <p className="text-center text-[#646E62] py-6">
              {agroTr(lang, `No matching parcels, scans, or planted crop protocol found for “${query}”.`, `“${query}” के लिए कोई खेत, रिपोर्ट या रोपी गई फसल नहीं मिली।`, `“${query}” ਲਈ ਕੋਈ ਖੇਤ, ਰਿਪੋਰਟ ਜਾਂ ਬੀਜੀ ਫ਼ਸਲ ਨਹੀਂ ਮਿਲੀ।`)}
            </p>
          )}
          {parcels.length > 0 && (
            <FadeContent yOffset={4} duration={220}>
              <div className="space-y-1.5">
                <div className="text-[11px] font-extrabold uppercase tracking-wider text-[#646E62]">
                  {agroTr(lang, "My Farm Parcels", "मेरे खेत", "ਮੇਰੇ ਖੇਤ")}
                </div>
                {parcels.map((p) => (
                  <GlareHover key={p.id} block borderRadius="0.75rem" glareColor="#88A76E" glareOpacity={0.14} glareSize={160}>
                    <button
                      type="button"
                      onClick={() => {
                        if (onSelectParcel) onSelectParcel(p.id);
                        if (onNavigate) onNavigate("dashboard");
                        if (onToast) onToast(agroTr(lang, "Parcel Switched", "खेत बदला गया", "ਖੇਤ ਬਦਲਿਆ ਗਿਆ"), p.title);
                        onClose();
                      }}
                      className="w-full text-left p-2.5 rounded-xl bg-[#FAFBEE] hover:bg-[#EBF2E4] border border-[#DCE2D5] flex items-center justify-between gap-2 transition"
                    >
                      <div>
                        <div className="font-extrabold text-[#252525]">{p.title}</div>
                        <div className="text-[11px] text-[#646E62]">{p.subtitle}</div>
                      </div>
                      <span className="text-[11px] font-bold text-[#4D6B39]">{agroTr(lang, "Open →", "खोलें →", "ਖੋਲ੍ਹੋ →")}</span>
                    </button>
                  </GlareHover>
                ))}
              </div>
            </FadeContent>
          )}
          {reports.length > 0 && (
            <FadeContent yOffset={4} duration={260}>
              <div className="space-y-1.5">
                <div className="text-[11px] font-extrabold uppercase tracking-wider text-[#646E62]">
                  {agroTr(lang, "Diagnostic Scans", "रोग जांच रिपोर्ट", "ਜਾਂਚ ਰਿਪੋਰਟਾਂ")}
                </div>
                {reports.map((r) => (
                  <GlareHover key={r.id} block borderRadius="0.75rem" glareColor="#88A76E" glareOpacity={0.14} glareSize={160}>
                    <button
                      type="button"
                      onClick={() => { if (onNavigate) onNavigate("dashboard"); onClose(); }}
                      className="w-full text-left p-2.5 rounded-xl bg-[#FAFBEE] hover:bg-[#EBF2E4] border border-[#DCE2D5] flex items-center justify-between gap-2 transition"
                    >
                      <div>
                        <div className="font-extrabold text-[#252525]">{r.title}</div>
                        <div className="text-[11px] text-[#646E62]">{r.subtitle}</div>
                      </div>
                      <span className="text-[11px] font-bold text-[#4D6B39]">{agroTr(lang, "View →", "देखें →", "ਵੇਖੋ →")}</span>
                    </button>
                  </GlareHover>
                ))}
              </div>
            </FadeContent>
          )}
          {crops.length > 0 && (
            <FadeContent yOffset={4} duration={300}>
              <div className="space-y-1.5">
                <div className="text-[11px] font-extrabold uppercase tracking-wider text-[#646E62]">
                  {agroTr(lang, "My Planted Crop Protocol", "मेरी रोपी गई फसल प्रोटोकॉल", "ਮੇਰੀ ਬੀਜੀ ਫ਼ਸਲ ਪ੍ਰੋਟੋਕੋਲ")}
                </div>
                {crops.map((c) => (
                  <GlareHover key={c.id} block borderRadius="0.75rem" glareColor="#88A76E" glareOpacity={0.14} glareSize={160}>
                    <button
                      type="button"
                      onClick={() => { if (onNavigate) onNavigate("advisory"); onClose(); }}
                      className="w-full text-left p-2.5 rounded-xl bg-[#FAFBEE] hover:bg-[#EBF2E4] border border-[#DCE2D5] flex items-center justify-between gap-2 transition"
                    >
                      <div>
                        <div className="font-extrabold text-[#252525]">{c.title}</div>
                        <div className="text-[11px] text-[#646E62]">{c.subtitle}</div>
                      </div>
                      <span className="text-[11px] font-bold text-[#4D6B39]">{agroTr(lang, "Protocol →", "प्रोटोकॉल →", "ਵੇਰਵਾ →")}</span>
                    </button>
                  </GlareHover>
                ))}
              </div>
            </FadeContent>
          )}
        </div>
      </SpotlightCard>
    </div>
  );
}

function OnboardingTourModal({ open, lang = "en", activeTab = "dashboard", searchOpen = false, onCloseSearch, onNavigate, onSetLang, onTriggerTourDemo, onSkip, onComplete }) {
  const [idx, setIdx] = useState(0);
  const [voiceOn, setVoiceOn] = useState(true);
  const [autoAdvance, setAutoAdvance] = useState(true);
  const [isSpeaking, setIsSpeaking] = useState(false);
  const [rects, setRects] = useState({ spot: null, tap: null });
  const autoTimerRef = useRef(null);
  const rafMeasureRef = useRef(null);
  const tourLang = ["en", "hi", "pa"].includes(lang) ? lang : "en";

  const stopTourSpeech = useCallback(() => {
    if (autoTimerRef.current) {
      clearTimeout(autoTimerRef.current);
      autoTimerRef.current = null;
    }
    try {
      if (window.__agroAudio) {
        window.__agroAudio.pause();
        window.__agroAudio.removeAttribute("src");
        window.__agroAudio.load();
        window.__agroAudio = null;
      }
      if (window.speechSynthesis) window.speechSynthesis.cancel();
    } catch (e) {}
    setIsSpeaking(false);
  }, []);

  const steps = useMemo(() => ([
    {
      tab: "dashboard",
      target: "header-controls",
      tapTarget: "header-search",
      pageLabel: { en: "Top Bar", hi: "शीर्ष बार", pa: "ਉੱਪਰੀ ਪੱਟੀ" },
      title: {
        en: "1. Top Bar: Search, Theme, Language & Alerts",
        hi: "1. शीर्ष नेविगेशन: खोज, थीम, भाषा और अलर्ट",
        pa: "1. ਉੱਪਰੀ ਪੱਟੀ: ਖੋਜ, ਥੀਮ, ਭਾਸ਼ਾ ਅਤੇ ਅਲਰਟ",
      },
      body: {
        en: "Use the top bar anywhere to press Search (Ctrl+K), switch Dark/Light theme, pick English/Hindi/Punjabi, check WhatsApp & SMS alerts on the bell, or open your farm profile.",
        hi: "कहीं से भी खोज (Ctrl+K) दबाने, डार्क/लाइट थीम बदलने, अंग्रेज़ी/हिन्दी/पंजाबी चुनने, घंटी पर WhatsApp/SMS अलर्ट देखने या अपनी प्रोफ़ाइल खोलने के लिए इस शीर्ष पट्टी का उपयोग करें।",
        pa: "ਕਿਸੇ ਵੀ ਥਾਂ ਤੋਂ ਖੋਜ (Ctrl+K) ਕਰਨ, ਡਾਰਕ/ਲਾਈਟ ਥੀਮ ਬਦਲਣ, ਅੰਗਰੇਜ਼ੀ/ਹਿੰਦੀ/ਪੰਜਾਬੀ ਚੁਣਨ, ਘੰਟੀ ਵਿੱਚ WhatsApp/SMS ਅਲਰਟ ਵੇਖਣ ਜਾਂ ਪ੍ਰੋਫਾਈਲ ਖੋਲ੍ਹਣ ਲਈ ਇਹ ਪੱਟੀ ਵਰਤੋ।",
      },
      tapHint: {
        en: "Tap icons at top right to Search, change Theme or Language",
        hi: "खोज, थीम या भाषा बदलने के लिए ऊपर दाईं ओर टैप करें",
        pa: "ਖੋਜ, ਥੀਮ ਜਾਂ ਭਾਸ਼ਾ ਬਦਲਣ ਲਈ ਉੱਪਰ ਸੱਜੇ ਪਾਸੇ ਟੈਪ ਕਰੋ",
      },
      demoAction: { id: "open_search", en: "Try Global Search", hi: "खोज खोलकर देखें", pa: "ਖੋਜ ਖੋਲ੍ਹ ਕੇ ਵੇਖੋ" },
      voice: {
        en: "Welcome to your AGROVISION guided tour. At the top bar, tap Search or press Control K to jump anywhere, switch Light or Dark mode, choose your language, or open WhatsApp alerts.",
        hi: "एग्रोविज़न गाइडेड टूर में आपका स्वागत है। ऊपर की पट्टी में खोज, डार्क या लाइट थीम, भाषा विकल्प और घंटी से WhatsApp अलर्ट तुरंत खोले जा सकते हैं।",
        pa: "ਐਗਰੋਵਿਜ਼ਨ ਗਾਈਡਡ ਟੂਰ ਵਿੱਚ ਤੁਹਾਡਾ ਸਵਾਗਤ ਹੈ। ਉੱਪਰ ਵਾਲੀ ਪੱਟੀ ਤੋਂ ਤੁਸੀਂ ਖੋਜ, ਡਾਰਕ ਜਾਂ ਲਾਈਟ ਥੀਮ, ਭਾਸ਼ਾ ਅਤੇ ਘੰਟੀ ਰਾਹੀਂ WhatsApp ਅਲਰਟ ਤੁਰੰਤ ਖੋਲ੍ਹ ਸਕਦੇ ਹੋ।",
      },
    },
    {
      tab: "dashboard",
      target: "dash-parcel-bar",
      tapTarget: "dash-voice-btn",
      pageLabel: { en: "Dashboard", hi: "डैशबोर्ड", pa: "ਡੈਸ਼ਬੋਰਡ" },
      title: {
        en: "2. Active Parcel & Daily Voice Briefing",
        hi: "2. सक्रिय खेत और दैनिक वॉयस ब्रीफिंग",
        pa: "2. ਸਰਗਰਮ ਖੇਤ ਅਤੇ ਰੋਜ਼ਾਨਾ ਆਵਾਜ਼ ਬ੍ਰੀਫਿੰਗ",
      },
      body: {
        en: "This banner confirms which farm parcel and crop you are viewing. Tap Daily Voice Briefing to hear live weather & spray guidance read aloud, or Scan Specimen to jump to leaf diagnosis.",
        hi: "यह पट्टी बताती है कि अभी किस खेत और फसल का डेटा दिख रहा है। आज का मौसम और छिड़काव सलाह सुनने के लिए 'दैनिक वॉयस ब्रीफिंग' पर टैप करें या पत्ती जांचने के लिए 'स्कैन' दबाएं।",
        pa: "ਇਹ ਪੱਟੀ ਦੱਸਦੀ ਹੈ ਕਿ ਤੁਸੀਂ ਕਿਸ ਖੇਤ ਅਤੇ ਫ਼ਸਲ ਨੂੰ ਵੇਖ ਰਹੇ ਹੋ। ਮੌਸਮ ਅਤੇ ਸਪਰੇਅ ਸਲਾਹ ਸੁਣਨ ਲਈ 'ਰੋਜ਼ਾਨਾ ਵਾਇਸ ਬ੍ਰੀਫਿੰਗ' ਉੱਤੇ ਟੈਪ ਕਰੋ ਜਾਂ ਪੱਤਾ ਜਾਂਚਣ ਲਈ 'ਸਕੈਨ' ਦਬਾਓ।",
      },
      tapHint: {
        en: "Tap Daily Voice Briefing to hear live parcel summary",
        hi: "लाइव सलाह सुनने के लिए वॉयस ब्रीफिंग पर टैप करें",
        pa: "ਲਾਈਵ ਸਲਾਹ ਸੁਣਨ ਲਈ ਵਾਇਸ ਬ੍ਰੀਫਿੰਗ ਉੱਤੇ ਟੈਪ ਕਰੋ",
      },
      demoAction: { id: "play_briefing", en: "Play Voice Briefing", hi: "ब्रीफिंग सुनें", pa: "ਬ੍ਰੀਫਿੰਗ ਸੁਣੋ" },
      voice: {
        en: "This bar shows your active farm parcel and crop. Tap Daily Voice Briefing anytime to hear today's moisture and spray verdict aloud, or tap Scan Specimen for disease checking.",
        hi: "यहाँ आपका सक्रिय खेत और फसल दिखाई देती है। आज का मौसम और स्प्रे सलाह सुनने के लिए वॉयस ब्रीफिंग दबाएं, या रोग जांच के लिए स्कैन स्पेसिमेन पर टैप करें।",
        pa: "ਇੱਥੇ ਤੁਹਾਡਾ ਸਰਗਰਮ ਖੇਤ ਅਤੇ ਫ਼ਸਲ ਦਿਖਾਈ ਦਿੰਦੀ ਹੈ। ਅੱਜ ਦੀ ਨਮੀ ਅਤੇ ਸਪਰੇਅ ਸਲਾਹ ਸੁਣਨ ਲਈ ਵਾਇਸ ਬ੍ਰੀਫਿੰਗ ਦਬਾਓ, ਜਾਂ ਬਿਮਾਰੀ ਜਾਂਚ ਲਈ ਸਕੈਨ ਬਟਨ ਦਬਾਓ।",
      },
    },
    {
      tab: "dashboard",
      target: "dash-kpis",
      tapTarget: "dash-sgi-btn",
      pageLabel: { en: "Dashboard · Metrics", hi: "डैशबोर्ड · संकेतक", pa: "ਡੈਸ਼ਬੋਰਡ · ਸੰਕੇਤ" },
      title: {
        en: "3. Soil Moisture, Canopy Health & SGI Risk",
        hi: "3. मिट्टी नमी, फसल स्वास्थ्य और SGI जोखिम",
        pa: "3. ਮਿੱਟੀ ਨਮੀ, ਫ਼ਸਲ ਸਿਹਤ ਅਤੇ SGI ਜੋਖ਼ਮ",
      },
      body: {
        en: "Green badges mean healthy holding; Amber means monitor closely; Red warns high infection risk. SGI (0 to 10) predicts fungal spore growth from temperature, humidity & dew — tap the '?' icon on SGI to learn more.",
        hi: "हरा रंग सुरक्षित स्थिति, पीला सतर्कता और लाल उच्च फफूंद जोखिम दर्शाता है। SGI (0 से 10) तापमान, नमी और ओस से रोग फैलने का अनुमान बताता है — विवरण देखने के लिए '?' आइकन दबाएं।",
        pa: "ਹਰਾ ਰੰਗ ਸੁਰੱਖਿਅਤ, ਪੀਲਾ ਧਿਆਨ ਦੇਣ ਯੋਗ ਅਤੇ ਲਾਲ ਵੱਧ ਉੱਲੀ ਜੋਖ਼ਮ ਦਰਸਾਉਂਦਾ ਹੈ। SGI (0 ਤੋਂ 10) ਤਾਪਮਾਨ, ਨਮੀ ਅਤੇ ਤ੍ਰੇਲ ਤੋਂ ਬਿਮਾਰੀ ਫੈਲਣ ਦਾ ਅੰਦਾਜ਼ਾ ਦਿੰਦਾ ਹੈ — ਜਾਣਨ ਲਈ '?' ਦਬਾਓ।",
      },
      tapHint: {
        en: "Tap the '?' icon beside SGI to read what the score signifies",
        hi: "SGI स्कोर का अर्थ पढ़ने के लिए '?' आइकन पर टैप करें",
        pa: "SGI ਸਕੋਰ ਦਾ ਮਤਲਬ ਪੜ੍ਹਨ ਲਈ '?' ਆਈਕਨ ਉੱਤੇ ਟੈप ਕਰੋ",
      },
      demoAction: { id: "focus_sgi", en: "Open SGI Info", hi: "SGI विवरण खोलें", pa: "SGI ਵੇਰਵਾ ਖੋਲ੍ਹੋ" },
      voice: {
        en: "These four live cards track Soil Moisture, Canopy Health out of 100, Sporulation Risk SGI from 0 to 10, and Spray Window status. Tap the question mark icon beside SGI anytime to see how spore risk is scored.",
        hi: "ये चार कार्ड मिट्टी की नमी, फसल स्वास्थ्य, SGI फफूंद सूचकांक और छिड़काव विंडो दिखाते हैं। SGI के पास दिए प्रश्नचिह्न '?' आइकन पर टैप करके आप स्कोर का पूरा अर्थ देख सकते हैं।",
        pa: "ਇਹ ਚਾਰ ਕਾਰਡ ਮਿੱਟੀ ਦੀ ਨਮੀ, ਫ਼ਸਲ ਸਿਹਤ, SGI ਉੱਲੀ ਸੂਚਕ ਅੰਕ ਅਤੇ ਸਪਰੇਅ ਵਿੰਡੋ ਦੱਸਦੇ ਹਨ। SGI ਦੇ ਨਾਲ ਲੱਗੇ '?' ਆਈਕਨ 'ਤੇ ਟੈਪ ਕਰਕੇ ਤੁਸੀਂ ਇਸ ਦਾ ਅਰਥ ਵੇਖ ਸਕਦੇ ਹੋ।",
      },
    },
    {
      tab: "dashboard",
      target: "dash-charts",
      tapTarget: "dash-curve-toggle",
      pageLabel: { en: "Dashboard · Curves", hi: "डैशबोर्ड · ग्राफ", pa: "ਡੈਸ਼ਬੋਰਡ · ਗ੍ਰਾਫ" },
      title: {
        en: "4. Growth Stage Bar, Directives & 24h Curve",
        hi: "4. फसल चरण प्रगति, खेत निर्देश और 24 घंटे का वक्र",
        pa: "4. ਫ਼ਸਲ ਪੜਾਅ, ਖੇਤ ਹਦਾਇਤਾਂ ਅਤੇ 24 ਘੰਟੇ ਦਾ ਗ੍ਰਾਫ",
      },
      body: {
        en: "The Phenology bar advances automatically every day from your sowing date to harvest. Read Field Scouting Directives for priority actions and switch between Today and 7-Day Trend on the canopy curve.",
        hi: "फसल चरण बार बुवाई की तारीख से रोज़ अपने-आप आगे बढ़ता है। प्राथमिकता वाले कार्य पढ़ें और कैनोपी वक्र पर आज व 7-दिन ट्रेंड देखें।",
        pa: "ਫ਼ਸਲ ਪੜਾਅ ਬਾਰ ਬਿਜਾਈ ਦੀ ਤਰੀਕ ਤੋਂ ਹਰ ਰੋਜ਼ ਆਪਣੇ-ਆਪ ਅੱਗੇ ਵਧਦਾ ਹੈ। ਮੁੱਖ ਹਦਾਇਤਾਂ ਪੜ੍ਹੋ ਅਤੇ ਗ੍ਰਾਫ ਉੱਤੇ ਅੱਜ ਅਤੇ 7-ਦਿਨ ਰੁਝਾਨ ਵੇਖੋ।",
      },
      tapHint: {
        en: "Switch between Today and 7-Day Trend on the transpiration curve",
        hi: "ग्राफ पर आज और 7-दिन ट्रेंड के बीच बदलें",
        pa: "ਗ੍ਰਾਫ ਉੱਤੇ ਅੱਜ ਅਤੇ 7-ਦਿਨ ਰੁਝਾਨ ਬਦਲੋ",
      },
      demoAction: { id: "toggle_curve", en: "Try 7-Day Trajectory", hi: "7-दिन वक्र देखें", pa: "7-ਦਿਨ ਗ੍ਰਾਫ ਵੇਖੋ" },
      voice: {
        en: "Below the cards, your Phenology stage bar updates automatically each day. You also get nutrient uptake balance, agronomist scouting directives, and a 24-hour curve showing peak photosynthesis and safe dawn spray hours.",
        hi: "नीचे फसल वृद्धि बार हर दिन स्वतः अपडेट होता है। साथ ही पोषक तत्वों का स्तर, खेत निर्देश और 24 घंटे का प्रकाश-संश्लेषण वक्र दिखता है।",
        pa: "ਹੇਠਾਂ ਫ਼ਸਲ ਵਾਧੇ ਦਾ ਬਾਰ ਹਰ ਰੋਜ਼ ਆਪਣੇ-ਆਪ ਅੱਪਡੇਟ ਹੁੰਦਾ ਹੈ। ਇਸ ਦੇ ਨਾਲ ਖਾਦ ਸੰਤੁਲਨ, ਖੇਤ ਹਦਾਇਤਾਂ ਅਤੇ 24 ਘੰਟੇ ਦਾ ਗ੍ਰਾਫ ਮਿਲਦਾ ਹੈ।",
      },
    },
    {
      tab: "diagnosis",
      target: "diag-upload",
      tapTarget: "diag-sample-first",
      pageLabel: { en: "Diagnosis Lab", hi: "निदान लैब", pa: "ਜਾਂਚ ਲੈਬ" },
      title: {
        en: "5. Vision AI Crop Diagnosis Lab",
        hi: "5. विज़न AI फसल रोग पहचान लैब",
        pa: "5. ਵਿਜ਼ਨ AI ਫ਼ਸਲ ਬਿਮਾਰੀ ਜਾਂਚ ਲੈਬ",
      },
      body: {
        en: "Start your first leaf check here in Diagnosis Lab. Tap a field specimen sample or upload a leaf photo from your camera to get neural pathogen confidence %, urgency badge, treatment dosage, and WhatsApp report saving.",
        hi: "अपनी पहली पत्ती की जांच यहाँ निदान लैब में शुरू करें। रोग पहचान, जोखिम स्तर, उपचार मात्रा और रिपोर्ट सेव करने के लिए नमूना पत्ती पर टैप करें या फ़ोटो अपलोड करें।",
        pa: "ਆਪਣੇ ਪਹਿਲੇ ਪੱਤੇ ਦੀ ਜਾਂਚ ਇੱਥੇ ਜਾਂਚ ਲੈਬ ਵਿੱਚ ਸ਼ੁਰੂ ਕਰੋ। ਬਿਮਾਰੀ ਦੀ ਪਛਾਣ, ਜੋਖ਼ਮ ਅਤੇ ਇਲਾਜ ਰਿਪੋਰਟ ਬਣਾਉਣ ਲਈ ਨਮੂਨੇ 'ਤੇ ਟੈਪ ਕਰੋ ਜਾਂ ਫੋਟੋ ਅਪਲੋਡ ਕਰੋ।",
      },
      tapHint: {
        en: "Tap a sample leaf card or upload your own photo to create your first report",
        hi: "अपनी पहली रिपोर्ट बनाने के लिए नमूना पत्ती पर टैप करें",
        pa: "ਆਪਣੀ ਪਹਿਲੀ ਰਿਪੋਰਟ ਬਣਾਉਣ ਲਈ ਨਮੂਨੇ ਦੇ ਪੱਤੇ 'ਤੇ ਟੈਪ ਕਰੋ",
      },
      demoAction: { id: "diag_sample", en: "Load Leaf Sample Now", hi: "पत्ती नमूना लोड करें", pa: "ਪੱਤੇ ਦਾ ਨਮੂਨਾ ਲੋਡ ਕਰੋ" },
      voice: {
        en: "First, run a leaf check inside the Vision AI Diagnosis Lab. Tap any sample leaf or upload a clear photo from your field to receive disease confidence, severity, treatment advice, and save your first scan report.",
        hi: "सबसे पहले विज़न AI निदान लैब में पत्ती की जांच करें। किसी सैंपल पत्ती पर टैप करें या अपने खेत की पत्ती की साफ़ फ़ोटो अपलोड करें, जिससे आपकी पहली रिपोर्ट बन जाएगी।",
        pa: "ਸਭ ਤੋਂ ਪਹਿਲਾਂ ਵਿਜ਼ਨ AI ਜਾਂਚ ਲੈਬ ਵਿੱਚ ਪੱਤੇ ਦੀ ਜਾਂਚ ਕਰੋ। ਕਿਸੇ ਨਮੂਨੇ ਦੇ ਪੱਤੇ 'ਤੇ ਟੈਪ ਕਰੋ ਜਾਂ ਫੋਟੋ ਅਪਲੋਡ ਕਰੋ, ਜਿਸ ਨਾਲ ਤੁਹਾਡੀ ਪਹਿਲੀ ਰਿਪੋਰਟ ਬਣ ਜਾਵੇਗੀ।",
      },
    },
    {
      tab: "dashboard",
      target: "dash-reports",
      tapTarget: "dash-view-report",
      pageLabel: { en: "Dashboard · Scans", hi: "डैशबोर्ड · रिपोर्ट्स", pa: "ਡੈਸ਼ਬੋਰਡ · ਰਿਪੋਰਟਾਂ" },
      title: {
        en: "6. Recent Specimen Diagnostic Scans",
        hi: "6. हालिया फसल रोग जांच रिपोर्ट",
        pa: "6. ਹਾਲੀਆ ਫ਼ਸਲ ਬਿਮਾਰੀ ਜਾਂਚ ਰਿਪੋਰਟਾਂ",
      },
      body: {
        en: "Every scan created in Diagnosis Lab appears right here with confidence %, severity badge, and recommended action. Tap View Report on any entry to open the full clinical certificate and dispatch it via WhatsApp.",
        hi: "निदान लैब से बनी हर रिपोर्ट यहाँ सटीकता %, जोखिम स्तर और उपचार के साथ दिखती है। पूरा प्रमाणपत्र खोलने और WhatsApp पर भेजने के लिए 'View Report →' पर टैप करें।",
        pa: "ਜਾਂਚ ਲੈਬ ਤੋਂ ਬਣੀ ਹਰ ਰਿਪੋਰਟ ਇੱਥੇ ਭਰੋਸਾ %, ਜੋਖ਼ਮ ਅਤੇ ਇਲਾਜ ਸਮੇਤ ਦਿਸਦੀ ਹੈ। ਪੂਰਾ ਸਰਟੀਫਿਕੇਟ ਖੋਲ੍ਹਣ ਅਤੇ WhatsApp ਭੇਜਣ ਲਈ 'View Report →' ਉੱਤੇ ਟੈਪ ਕਰੋ।",
      },
      tapHint: {
        en: "Tap View Report → to open the complete clinical report card",
        hi: "पूरी रिपोर्ट खोलने के लिए View Report → पर टैप करें",
        pa: "ਪੂਰੀ ਰਿਪੋਰਟ ਖੋਲ੍ਹਣ ਲਈ View Report → ਉੱਤੇ ਟੈਪ ਕਰੋ",
      },
      demoAction: { id: "open_first_report", en: "Preview View Report", hi: "रिपोर्ट प्रीव्यू देखें", pa: "ਰਿਪੋਰਟ ਪ੍ਰੀਵਿਊ ਵੇਖੋ" },
      voice: {
        en: "Once you run a scan in the Diagnosis Lab, it appears back on your Dashboard under Recent Specimen Diagnostic Scans. Tap View Report on any row to inspect dosage instructions and share over WhatsApp.",
        hi: "लैब में जांच करने के बाद आपकी रिपोर्ट डैशबोर्ड पर हालिया जांच सूची में दिखती है। पूरा उपचार और WhatsApp शेयर खोलने के लिए View Report पर टैप करें।",
        pa: "ਲੈਬ ਵਿੱਚ ਜਾਂਚ ਕਰਨ ਤੋਂ ਬਾਅਦ ਤੁਹਾਡੀ ਰਿਪੋਰਟ ਡੈਸ਼ਬੋਰਡ ਦੀ ਹਾਲੀਆ ਸੂਚੀ ਵਿੱਚ ਦਿਸਦੀ ਹੈ। ਪੂਰਾ ਇਲਾਜ ਵੇਖਣ ਲਈ View Report ਉੱਤੇ ਟੈਪ ਕਰੋ।",
      },
    },
    {
      tab: "geospatial",
      target: "geo-map",
      tapTarget: "geo-satellite-btn",
      pageLabel: { en: "GIS Farm Map", hi: "GIS नक्शा", pa: "GIS ਖੇਤ ਨਕਸ਼ਾ" },
      title: {
        en: "7. Satellite GIS Map & Your Active Parcel",
        hi: "7. सैटेलाइट GIS नक्शा और आपका सक्रिय खेत",
        pa: "7. ਸੈਟੇਲਾਈਟ GIS ਨਕਸ਼ਾ ਅਤੇ ਤੁਹਾਡਾ ਖੇਤ",
      },
      body: {
        en: "GIS opens directly in high-resolution Satellite imagery centered on your own registered parcel alongside verified regional farmland surveillance nodes and 5 km contagion rings. Tap Open Satellite or any pin to inspect live telemetry.",
        hi: "GIS सीधे आपके अपने खेत पर केंद्रित सैटेलाइट मानचित्र में खुलता है, साथ में आस-पास के वास्तविक खेत और 5 किमी संक्रमण क्षेत्र दिखते हैं।",
        pa: "GIS ਸਿੱਧਾ ਤੁਹਾਡੇ ਆਪਣੇ ਖੇਤ ਉੱਤੇ ਕੇਂਦ੍ਰਿਤ ਸੈਟੇਲਾਈਟ ਨਕਸ਼ੇ ਵਿੱਚ ਖੁੱਲ੍ਹਦਾ ਹੈ, ਜਿਸ ਨਾਲ ਨੇੜਲੇ ਅਸਲ ਖੇਤ ਅਤੇ 5 ਕਿਮੀ ਘੇਰੇ ਦਿਸਦੇ ਹਨ।",
      },
      tapHint: {
        en: "Tap Open Satellite layer to inspect true aerial field imagery of your parcel",
        hi: "अपने खेत का सैटेलाइट दृश्य देखने के लिए Open Satellite पर टैप करें",
        pa: "ਆਪਣੇ ਖੇਤ ਦਾ ਸੈਟੇਲਾਈਟ ਦ੍ਰਿਸ਼ ਵੇਖਣ ਲਈ Open Satellite 'ਤੇ ਟੈਪ ਕਰੋ",
      },
      demoAction: { id: "geo_satellite", en: "Preview Satellite Map", hi: "सैटेलाइट नक्शा देखें", pa: "ਸੈਟੇਲਾਈਟ ਨਕਸ਼ਾ ਵੇਖੋ" },
      voice: {
        en: "On the GIS Farm Map, Satellite view centers directly on your own farm parcel along with neighboring farmland monitoring nodes and five-kilometer contagion rings.",
        hi: "GIS मानचित्र पर सैटेलाइट दृश्य सीधे आपके अपने खेत पर केंद्रित रहता है, साथ ही आस-पास के खेत निगरानी बिंदु और पांच किलोमीटर के संक्रमण घेरे दिखते हैं।",
        pa: "GIS ਨਕਸ਼ੇ ਉੱਤੇ ਸੈਟੇਲਾਈਟ ਵਿਊ ਸਿੱਧਾ ਤੁਹਾਡੇ ਆਪਣੇ ਖੇਤ 'ਤੇ ਕੇਂਦ੍ਰਿਤ ਰਹਿੰਦਾ ਹੈ, ਨਾਲ ਹੀ ਨੇੜਲੇ ਖੇਤ ਨਿਗਰਾਨੀ ਬਿੰਦੂ ਅਤੇ ਪੰਜ ਕਿਲੋਮੀਟਰ ਦੇ ਘੇਰੇ ਦਿਸਦੇ ਹਨ।",
      },
    },
    {
      tab: "analytics",
      target: "analytics-main",
      tapTarget: "analytics-sync-btn",
      pageLabel: { en: "Climate Forecast", hi: "मौसम पूर्वानुमान", pa: "ਮੌਸਮ ਭਵਿੱਖਬਾਣੀ" },
      title: {
        en: "8. Daily Disease Prediction & 7-Day Spray Windows",
        hi: "8. दैनिक रोग पूर्वानुमान और 7-दिन स्प्रे विंडो",
        pa: "8. ਰੋਜ਼ਾਨਾ ਬਿਮਾਰੀ ਭਵਿੱਖਬਾਣੀ ਅਤੇ 7-ਦਿਨ ਸਪਰੇਅ",
      },
      body: {
        en: "Live Open-Meteo telemetry computes dew point, leaf wetness, and daily fungal probability alongside 7-day Spray OK vs Hold Spray cards. Tap Sync Now anytime for a fresh calculation.",
        hi: "लाइव मौसम डेटा से ओस बिंदु, पत्ती गीलापन और रोग की संभावना स्वतः गणना होती है, साथ ही 7-दिन के छिड़काव कार्ड दिखते हैं। ताज़ा डेटा के लिए Sync Now दबाएं।",
        pa: "ਲਾਈਵ ਮੌਸਮ ਡਾਟਾ ਤ੍ਰੇਲ, ਪੱਤੇ ਦੀ ਨਮੀ ਅਤੇ ਉੱਲੀ ਦੇ ਖ਼ਤਰੇ ਦਾ ਹਿਸਾਬ ਲਾਉਂਦਾ ਹੈ ਅਤੇ 7-ਦਿਨ ਦੇ ਸਪਰੇਅ ਕਾਰਡ ਦਿਖਾਉਂਦਾ ਹੈ। ਤਾਜ਼ਾ ਡਾਟਾ ਲਈ Sync Now ਦਬਾਓ।",
      },
      tapHint: {
        en: "Tap Sync Now to fetch fresh meteorological & disease calculations",
        hi: "ताज़ा मौसम और रोग गणना के लिए Sync Now पर टैप करें",
        pa: "ਤਾਜ਼ਾ ਮੌਸਮ ਅਤੇ ਬਿਮਾਰੀ ਗਣਨਾ ਲਈ Sync Now ਉੱਤੇ ਟੈਪ ਕਰੋ",
      },
      demoAction: { id: "analytics_sync", en: "Run Sync Now", hi: "अभी Sync करें", pa: "ਹੁਣੇ Sync ਕਰੋ" },
      voice: {
        en: "Climate Analytics tracks ambient temperature, dew point, and leaf wetness from Open-Meteo to predict fungal outbreaks daily alongside seven-day spray cards. Tap Sync Now anytime to refresh live conditions.",
        hi: "जलवायु विश्लेषण पेज तापमान, ओस और पत्ती के गीलेपन से रोग पूर्वानुमान लगाता है और सात दिन की स्प्रे विंडो दिखाता है। ताज़ा आंकड़ों के लिए Sync Now पर टैप करें।",
        pa: "ਮੌਸਮ ਵਿਸ਼ਲੇਸ਼ਣ ਪੰਨਾ ਤਾਪਮਾਨ, ਤ੍ਰੇਲ ਅਤੇ ਪੱਤੇ ਦੀ ਨਮੀ ਤੋਂ ਬਿਮਾਰੀ ਦਾ ਅੰਦਾਜ਼ਾ ਲਾਉਂਦਾ ਹੈ। ਤਾਜ਼ਾ ਹਾਲਾਤ ਲਈ Sync Now ਉੱਤੇ ਟੈਪ ਕਰੋ।",
      },
    },
    {
      tab: "analytics",
      target: "analytics-mandi",
      tapTarget: "mandi-refresh-btn",
      pageLabel: { en: "Mandi Market", hi: "मंडी भाव", pa: "ਮੰਡੀ ਭਾਅ" },
      title: {
        en: "9. Live Mandi Commodity Rates vs Govt MSP",
        hi: "9. लाइव मंडी भाव बनाम सरकारी MSP",
        pa: "9. ਲਾਈਵ ਮੰਡੀ ਭਾਅ ਅਤੇ ਸਰਕਾਰੀ MSP",
      },
      body: {
        en: "Compare live spot rates per quintal against Government MSP, track Upward / Stable / Downward market trends, and tap Refresh to pull the latest spot market feeds.",
        hi: "प्रति क्विंटल लाइव मंडी भाव की तुलना सरकारी MSP से करें, बाज़ार रुझान देखें और ताज़ा रेट पाने के लिए Refresh पर टैप करें।",
        pa: "ਪ੍ਰਤੀ ਕੁਇੰਟਲ ਲਾਈਵ ਮੰਡੀ ਭਾਅ ਦੀ ਤੁਲਨਾ ਸਰਕਾਰੀ MSP ਨਾਲ ਕਰੋ, ਬਾਜ਼ਾਰ ਰੁਝਾਨ ਵੇਖੋ ਅਤੇ ਤਾਜ਼ਾ ਭਾਅ ਲਈ Refresh ਉੱਤੇ ਟੈਪ ਕਰੋ।",
      },
      tapHint: {
        en: "Tap Refresh on Live Mandi to fetch latest market spot rates",
        hi: "ताज़ा मंडी भाव लाने के लिए Refresh बटन पर टैप करें",
        pa: "ਤਾਜ਼ਾ ਮੰਡੀ ਭਾਅ ਲਿਆਉਣ ਲਈ Refresh ਬਟਨ 'ਤੇ ਟੈਪ ਕਰੋ",
      },
      demoAction: { id: "mandi_refresh", en: "Refresh Mandi Rates", hi: "मंडी भाव ताज़ा करें", pa: "ਮੰਡੀ ਭਾਅ ਤਾਜ਼ਾ ਕਰੋ" },
      voice: {
        en: "Further down on Climate Analytics, compare real-time Mandi commodity prices with Government Minimum Support Price and tap Refresh for the latest market spot feed.",
        hi: "जलवायु विश्लेषण के नीचे लाइव मंडी भाव तालिका में आप सरकारी MSP से ताज़ा मंडी दाम देख सकते हैं और Refresh दबाकर तुरंत अपडेट ले सकते हैं।",
        pa: "ਮੌਸਮ ਵਿਸ਼ਲੇਸ਼ਣ ਦੇ ਹੇਠਾਂ ਲਾਈਵ ਮੰਡੀ ਭਾਅ ਵਿੱਚ ਤੁਸੀਂ ਸਰਕਾਰੀ MSP ਨਾਲ ਮੰਡੀ ਰੇਟ ਵੇਖ ਸਕਦੇ ਹੋ ਅਤੇ Refresh ਦਬਾ ਕੇ ਤਾਜ਼ਾ ਭਾਅ ਲੈ ਸਕਦੇ ਹੋ।",
      },
    },
    {
      tab: "advisory",
      target: "advisory-main",
      tapTarget: "advisory-mycrop",
      pageLabel: { en: "My Crop Guide", hi: "मेरी फसल गाइड", pa: "ਮੇਰੀ ਫ਼ਸਲ ਗਾਈਡ" },
      title: {
        en: "10. Your Planted Crop Agronomy Protocol",
        hi: "10. आपकी रोपी गई फसल का कृषि प्रोटोकॉल",
        pa: "10. ਤੁਹਾਡੀ ਬੀਜੀ ਫ਼ਸਲ ਦਾ ਖੇਤੀ ਪ੍ਰੋਟੋਕੋਲ",
      },
      body: {
        en: "This guide focuses strictly on the crop currently planted on your parcels — showing ideal N-P-K fertilizer targets, soil pH scale, microclimate thresholds, micronutrients, and disease prevention steps.",
        hi: "यह गाइड केवल आपके खेतों में रोपी गई फसल पर केंद्रित है — इसमें आपकी फसल के आदर्श N-P-K अनुपात, मिट्टी pH, सूक्ष्म पोषक तत्व और रोग रोकथाम के उपाय दिखते हैं।",
        pa: "ਇਹ ਗਾਈਡ ਸਿਰਫ਼ ਤੁਹਾਡੇ ਖੇਤਾਂ ਵਿੱਚ ਬੀਜੀ ਹੋਈ ਫ਼ਸਲ ਉੱਤੇ ਕੇਂਦ੍ਰਿਤ ਹੈ — ਇਸ ਵਿੱਚ ਤੁਹਾਡੀ ਫ਼ਸਲ ਦੇ ਸਹੀ N-P-K ਤੱਤ, ਮਿੱਟੀ pH, ਖਾਦ ਸ਼ਡਿਊਲ ਅਤੇ ਬਿਮਾਰੀ ਰੋਕਥਾਮ ਉਪਾਅ ਮਿਲਦੇ ਹਨ।",
      },
      tapHint: {
        en: "Switch between your planted parcel crops or tap Scan Leaf for your crop",
        hi: "अपनी रोपी गई फसल चुनें या पत्ती जांच बटन पर टैप करें",
        pa: "ਆਪਣੀ ਬੀਜੀ ਫ਼ਸਲ ਚੁਣੋ ਜਾਂ ਪੱਤਾ ਜਾਂਚ ਬਟਨ 'ਤੇ ਟੈਪ ਕਰੋ",
      },
      demoAction: { id: "advisory_crop", en: "Focus Planted Crop", hi: "मेरी फसल पर जाएं", pa: "ਮੇਰੀ ਫ਼ਸਲ ਵੇਖੋ" },
      voice: {
        en: "Your Crop Guide is tailored strictly to the crops planted in your registered farm parcels, giving you exact Nitrogen Phosphorus Potassium ratios, soil pH targets, fertilizer schedules, and pathology protection.",
        hi: "आपकी फसल गाइड केवल आपके पंजीकृत खेतों में बोई गई फसल का पूरा N-P-K अनुपात, मिट्टी का pH, खाद तालिका और रोग सुरक्षा बताती है।",
        pa: "ਤੁਹਾਡੀ ਫ਼ਸਲ ਗਾਈਡ ਸਿਰਫ਼ ਤੁਹਾਡੇ ਦਰਜ ਖੇਤਾਂ ਵਿੱਚ ਬੀਜੀ ਫ਼ਸਲ ਦੇ N-P-K ਤੱਤ, ਮਿੱਟੀ ਦਾ pH, ਖਾਦ ਸ਼ਡਿਊਲ ਅਤੇ ਬਿਮਾਰੀ ਸੁਰੱਖਿਆ ਦੱਸਦੀ ਹੈ।",
      },
    },
    {
      tab: "assistant",
      target: "assistant-main",
      tapTarget: "assistant-starter-first",
      pageLabel: { en: "Kisan AI Chat", hi: "किसान AI", pa: "ਕਿਸਾਨ AI" },
      title: {
        en: "11. Kisan AI Multilingual Voice & Chat",
        hi: "11. किसान AI बहुभाषी चैट और वॉयस सहायक",
        pa: "11. ਕਿਸਾਨ AI ਬਹੁ-ਭਾਸ਼ਾਈ ਚੈਟ ਅਤੇ ਆਵਾਜ਼ ਸਹਾਇਕ",
      },
      body: {
        en: "Tap one of the starter question prompts right away, type in your language, or tap the microphone. Press Listen on any reply to hear it read aloud.",
        hi: "तुरंत किसी शुरुआती प्रश्न कार्ड पर टैप करें, अपनी भाषा में लिखें या माइक दबाकर पूछें। किसी भी उत्तर को सुनने के लिए Listen दबाएं।",
        pa: "ਤੁਰੰਤ ਕਿਸੇ ਸ਼ੁਰੂਆਤੀ ਸਵਾਲ ਵਾਲੇ ਕਾਰਡ 'ਤੇ ਟੈਪ ਕਰੋ, ਆਪਣੀ ਭਾਸ਼ਾ ਵਿੱਚ ਲਿਖੋ ਜਾਂ ਮਾਈਕ ਦਬਾ ਕੇ ਪੁੱਛੋ। ਜਵਾਬ ਸੁਣਨ ਲਈ Listen ਦਬਾਓ।",
      },
      tapHint: {
        en: "Tap one of the starter prompts above to ask Kisan AI immediately",
        hi: "किसान AI से तुरंत पूछने के लिए किसी शुरुआती प्रश्न पर टैप करें",
        pa: "ਕਿਸਾਨ AI ਨੂੰ ਤੁਰੰਤ ਪੁੱਛਣ ਲਈ ਕਿਸੇ ਸ਼ੁਰੂਆਤੀ ਸਵਾਲ 'ਤੇ ਟੈਪ ਕਰੋ",
      },
      demoAction: { id: "assistant_starter", en: "Ask Starter Question", hi: "पहला प्रश्न पूछें", pa: "ਪਹਿਲਾ ਸਵਾਲ ਪੁੱਛੋ" },
      voice: {
        en: "Kisan AI is aware of your active parcel and weather. Tap one of the starter prompt cards to get instant agronomic advice, or use the microphone and speaker buttons anytime.",
        hi: "किसान AI आपके सक्रिय खेत और मौसम से जुड़ा है। तुरंत सलाह पाने के लिए किसी भी शुरुआती प्रश्न कार्ड पर टैप करें या माइक बटन का उपयोग करें।",
        pa: "ਕਿਸਾਨ AI ਤੁਹਾਡੇ ਸਰਗਰਮ ਖੇਤ ਅਤੇ ਮੌਸਮ ਨਾਲ ਜੁੜਿਆ ਹੋਇਆ ਹੈ। ਤੁਰੰਤ ਸਲਾਹ ਲਈ ਕਿਸੇ ਵੀ ਸ਼ੁਰੂਆਤੀ ਸਵਾਲ ਕਾਰਡ ਉੱਤੇ ਟੈਪ ਕਰੋ ਜਾਂ ਮਾਈਕ ਵਰਤੋ।",
      },
    },
    {
      tab: "profile",
      target: "profile-parcels",
      tapTarget: "profile-add-btn",
      pageLabel: { en: "Parcel Switcher", hi: "खेत प्रबंधन", pa: "ਖੇਤ ਪ੍ਰਬੰਧਨ" },
      title: {
        en: "12. Manage Parcels & Add Another Farm",
        hi: "12. खेत प्रबंधित करें और नया खेत जोड़ें",
        pa: "12. ਖੇਤ ਸੰਭਾਲੋ ਅਤੇ ਨਵਾਂ ਖੇਤ ਜੋੜੋ",
      },
      body: {
        en: "Tap any farm tile here to switch your active farm, tap Manage Parcels below to edit crop details or remove a plot, or tap + Add Parcel to register another farm.",
        hi: "सक्रिय खेत बदलने के लिए किसी टाइल पर टैप करें, विवरण बदलने या हटाने के लिए 'Manage Parcels' चुनें, या दूसरा खेत जोड़ने के लिए '+ Add Parcel' पर टैप करें।",
        pa: "ਸਰਗਰਮ ਖੇਤ ਬਦਲਣ ਲਈ ਕਿਸੇ ਟਾਈਲ 'ਤੇ ਟੈਪ ਕਰੋ, ਵੇਰਵਾ ਬਦਲਣ ਜਾਂ ਹਟਾਉਣ ਲਈ 'Manage Parcels' ਚੁਣੋ, ਜਾਂ ਦੂਜਾ ਖੇਤ ਜੋੜਨ ਲਈ '+ Add Parcel' ਦਬਾਓ।",
      },
      tapHint: {
        en: "Tap + Add Parcel to add another farm or Manage Parcels to edit existing ones",
        hi: "नया खेत जोड़ने के लिए + Add Parcel या बदलने के लिए Manage Parcels दबाएं",
        pa: "ਨਵਾਂ ਖੇਤ ਜੋੜਨ ਲਈ + Add Parcel ਜਾਂ ਸੋਧਣ ਲਈ Manage Parcels ਦਬਾਓ",
      },
      demoAction: { id: "profile_manage", en: "Toggle Manage Parcels", hi: "खेत प्रबंधन दिखाएं", pa: "ਖੇਤ ਪ੍ਰਬੰਧਨ ਵਿਖਾਓ" },
      voice: {
        en: "Finally, in your Parcel Switcher, tap any farm card to switch parcels, press Manage Parcels to edit or remove existing plots, or tap Add Parcel to register another farm.",
        hi: "अंत में, पार्सल स्विचर में किसी भी खेत कार्ड पर टैप करके खेत बदलें, Manage Parcels से मौजूदा खेत संपादित करें, या Add Parcel पर टैप करके एक नया खेत जोड़ें।",
        pa: "ਅੰਤ ਵਿੱਚ, ਪਾਰਸਲ ਸਵਿੱਚਰ ਵਿੱਚ ਕਿਸੇ ਵੀ ਖੇਤ ਕਾਰਡ 'ਤੇ ਟੈਪ ਕਰਕੇ ਖੇਤ ਬਦਲੋ, Manage Parcels ਨਾਲ ਮੌਜੂਦਾ ਖੇਤ ਸੋਧੋ, ਜਾਂ Add Parcel ਦਬਾ ਕੇ ਨਵਾਂ ਖੇਤ ਜੋੜੋ।",
      },
    },
  ]), []);

  const cur = steps[idx] || steps[0];

  useEffect(() => {
    if (!open) {
      stopTourSpeech();
      setIdx(0);
      setRects({ spot: null, tap: null });
      return undefined;
    }
    return () => stopTourSpeech();
  }, [open, stopTourSpeech]);

  // Switch page in background whenever step changes (and close search modal if advancing off step 1)
  useEffect(() => {
    if (!open || !cur) return;
    if (idx !== 0 && searchOpen && onCloseSearch) {
      onCloseSearch();
    }
    if (onNavigate && activeTab !== cur.tab) {
      onNavigate(cur.tab);
    }
  }, [open, idx, cur?.tab]);

  const effectiveTarget = (idx === 0 && searchOpen) ? "global-search-input" : cur?.target;
  const effectiveTapTarget = (idx === 0 && searchOpen) ? "global-search-input" : (cur?.tapTarget || cur?.target);

  const findVisibleTourEl = useCallback((tourKey) => {
    if (!tourKey) return null;
    const list = Array.from(document.querySelectorAll(`[data-tour="${tourKey}"]`));
    return list.find((el) => {
      const st = window.getComputedStyle(el);
      if (st.display === "none" || st.visibility === "hidden" || parseFloat(st.opacity) === 0) return false;
      const r = el.getBoundingClientRect();
      return r.width > 4 && r.height > 4;
    }) || list[0] || null;
  }, []);

  // Measure target element & animated tap marker reliably across resize & layout reflows
  const measureTargets = useCallback(() => {
    if (!open || !cur) return;
    const mainEl = findVisibleTourEl(effectiveTarget);
    const tapEl = findVisibleTourEl(effectiveTapTarget) || mainEl;
    const spotRect = mainEl ? mainEl.getBoundingClientRect() : null;
    const tapRect = tapEl ? tapEl.getBoundingClientRect() : null;
    const vw = window.innerWidth;
    const vh = window.innerHeight;
    setRects({
      spot: spotRect && spotRect.width > 0 ? {
        top: Math.max(8, spotRect.top - 6),
        left: Math.max(6, spotRect.left - 6),
        width: Math.min(vw - 12, spotRect.width + 12),
        height: Math.min(vh - 16, spotRect.height + 12),
        rawTop: spotRect.top,
        rawBottom: spotRect.bottom,
      } : null,
      tap: tapRect && tapRect.width > 0 ? (() => {
        const isSmallIcon = tapRect.width <= 76 && tapRect.height <= 56;
        const rawTop = isSmallIcon
          ? tapRect.top + tapRect.height * 0.5 - 16
          : tapRect.top + Math.min(34, tapRect.height * 0.28);
        const rawLeft = isSmallIcon
          ? tapRect.left + tapRect.width * 0.5 - 14
          : tapRect.left + Math.min(tapRect.width - 34, Math.max(12, tapRect.width * 0.65));
        const minTop = tapEl && tapEl.closest("header") ? 14 : 70;
        return {
          top: Math.min(vh - 54, Math.max(minTop, rawTop)),
          left: Math.min(vw - 116, Math.max(12, rawLeft)),
          rawTop: tapRect.top,
          rawBottom: tapRect.bottom,
        };
      })() : null,
    });
  }, [open, cur, effectiveTarget, effectiveTapTarget, findVisibleTourEl]);

  useEffect(() => {
    if (!open || !cur) return undefined;
    const reduced = typeof window !== "undefined" && window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const scheduleMeasure = () => {
      if (rafMeasureRef.current) cancelAnimationFrame(rafMeasureRef.current);
      rafMeasureRef.current = requestAnimationFrame(measureTargets);
    };
    const scrollAndMeasure = () => {
      const el = findVisibleTourEl(effectiveTarget);
      const tapEl = findVisibleTourEl(effectiveTapTarget);
      const anchorEl = tapEl || el;
      if (anchorEl && !anchorEl.closest("header")) {
        const r = anchorEl.getBoundingClientRect();
        const vh = window.innerHeight;
        const safeTop = 88;
        const safeBottom = Math.max(190, vh - 260);
        if (r.top < safeTop || r.bottom > safeBottom) {
          const desiredTop = Math.max(96, Math.min(180, vh * 0.24));
          const targetY = window.scrollY + r.top - desiredTop;
          try {
            window.scrollTo({ top: Math.max(0, targetY), behavior: reduced ? "auto" : "smooth" });
          } catch (e) {}
        }
      }
      measureTargets();
    };
    const t1 = setTimeout(scrollAndMeasure, 140);
    const t2 = setTimeout(measureTargets, 420);
    const t3 = setTimeout(measureTargets, 780);

    let ro = null;
    if (typeof ResizeObserver !== "undefined") {
      ro = new ResizeObserver(scheduleMeasure);
      ro.observe(document.body);
      const tEl = findVisibleTourEl(effectiveTarget);
      const pEl = findVisibleTourEl(effectiveTapTarget);
      if (tEl) ro.observe(tEl);
      if (pEl && pEl !== tEl) ro.observe(pEl);
    }

    const onResizeKeepCentered = () => {
      scheduleMeasure();
      setTimeout(measureTargets, 220);
    };
    window.addEventListener("resize", onResizeKeepCentered);
    window.visualViewport?.addEventListener("resize", onResizeKeepCentered);
    window.addEventListener("scroll", scheduleMeasure, true);
    return () => {
      clearTimeout(t1);
      clearTimeout(t2);
      clearTimeout(t3);
      if (rafMeasureRef.current) cancelAnimationFrame(rafMeasureRef.current);
      if (ro) ro.disconnect();
      window.removeEventListener("resize", onResizeKeepCentered);
      window.visualViewport?.removeEventListener("resize", onResizeKeepCentered);
      window.removeEventListener("scroll", scheduleMeasure, true);
    };
  }, [open, idx, activeTab, searchOpen, cur, effectiveTarget, effectiveTapTarget, findVisibleTourEl, measureTargets]);

  const speakCurrentStep = useCallback((forceSpeak = false) => {
    if (!open || !cur) return;
    stopTourSpeech();
    if (!voiceOn && !forceSpeak) return;
    const script = cur.voice[tourLang] || cur.voice.en;
    setIsSpeaking(true);
    speakAgroText(script, tourLang, () => {
      setIsSpeaking(false);
      if (autoAdvance && idx < steps.length - 1) {
        autoTimerRef.current = setTimeout(() => {
          setIdx((n) => Math.min(steps.length - 1, n + 1));
        }, 1100);
      }
    });
  }, [open, cur, voiceOn, tourLang, autoAdvance, idx, steps.length, stopTourSpeech]);

  useEffect(() => {
    if (!open) return undefined;
    const timer = setTimeout(() => {
      if (voiceOn) speakCurrentStep(false);
    }, 450);
    return () => {
      clearTimeout(timer);
      stopTourSpeech();
    };
  }, [open, idx, tourLang, voiceOn]);

  if (!open) return null;

  const dockTop = Boolean(
    (rects.tap && rects.tap.rawTop > window.innerHeight * 0.56) ||
    (rects.spot && rects.spot.rawTop > window.innerHeight * 0.48 && rects.spot.rawBottom > window.innerHeight * 0.72)
  );
  const tapText = tourLang === "hi" ? "टैप करें" : tourLang === "pa" ? "ਟੈਪ ਕਰੋ" : "Tap here";

  return (
    <>
      {/* Interactive Spotlight Backdrop framing the active page segment */}
      {rects.spot ? (
        <div
          className="agro-tour-spotlight"
          aria-hidden="true"
          style={{
            top: `${rects.spot.top}px`,
            left: `${rects.spot.left}px`,
            width: `${rects.spot.width}px`,
            height: `${rects.spot.height}px`,
          }}
        />
      ) : (
        <div className="fixed inset-0 z-[65] bg-black/50 pointer-events-none" aria-hidden="true" />
      )}

      {/* Animated Tap Hand & Ripple Pointer on active interactive target */}
      {rects.tap && (
        <div
          className="agro-tour-tap-ring"
          aria-hidden="true"
          style={{ top: `${rects.tap.top}px`, left: `${rects.tap.left}px` }}
        >
          <div className="relative flex items-center justify-center w-10 h-10">
            <span className="agro-tap-ripple absolute inset-0 rounded-full border-2 border-[#9CC27B] bg-[#88A76E]/25" />
            <span className="agro-tap-hand relative z-10 w-8 h-8 rounded-full bg-[#14281F] border-2 border-[#9CC27B] text-white flex items-center justify-center shadow-lg">
              <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24" aria-hidden="true">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 11V5.5a1.5 1.5 0 013 0V11m0-1.5a1.5 1.5 0 013 0V13m0-1a1.5 1.5 0 013 0v3.5a5 5 0 01-5 5h-1.2a4.5 4.5 0 01-3.6-1.8L6.6 15a1.4 1.4 0 012-1.9L10 14.3V5.5a1.5 1.5 0 013 0" />
              </svg>
            </span>
          </div>
          <span className="px-2 py-1 rounded-lg bg-[#14281F] text-[#EDF2E8] border border-[#9CC27B]/70 text-[10px] font-extrabold shadow-md whitespace-nowrap">
            {tapText}
          </span>
        </div>
      )}

      {/* Docked Guided Visual + Voice Coach Card */}
      <div
        className={`fixed left-1/2 -translate-x-1/2 z-[70] w-[calc(100vw-0.75rem)] max-w-xl px-1 ${
          dockTop ? "top-[68px] sm:top-20" : "bottom-[68px] md:bottom-5"
        }`}
        role="dialog"
        aria-modal="true"
        aria-label="Platform guided visual and voice tour"
      >
        <div className="bg-white border-2 border-[#5E7F47] rounded-2xl sm:rounded-3xl p-3 sm:p-5 shadow-2xl flex flex-col gap-2 sm:gap-2.5 max-h-[44dvh] sm:max-h-[54vh] overflow-hidden">
          <div className="shrink-0 flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2 flex-wrap">
              <span className="px-2.5 py-0.5 rounded-full bg-[#EBF2E4] border border-[#B8CFA6] text-[10px] font-extrabold uppercase tracking-wider text-[#425C31]">
                {cur.pageLabel[tourLang] || cur.pageLabel.en} · {idx + 1} / {steps.length}
              </span>
              {onSetLang && (
                <div className="inline-flex items-center bg-[#F3F5F0] rounded-lg p-0.5 border border-[#DCE2D5]">
                  {[
                    { id: "en", label: "EN" },
                    { id: "hi", label: "हिं" },
                    { id: "pa", label: "ਪੰ" },
                  ].map((l) => (
                    <button
                      key={l.id}
                      type="button"
                      onClick={() => onSetLang(l.id)}
                      className={`agro-inline-micro min-h-[28px] px-2 py-0.5 rounded-md text-[10px] font-extrabold transition ${
                        tourLang === l.id ? "bg-[#5E7F47] text-white" : "text-[#3E4F47] hover:bg-white"
                      }`}
                    >
                      {l.label}
                    </button>
                  ))}
                </div>
              )}
            </div>
            <button
              type="button"
              onClick={() => { stopTourSpeech(); onSkip(); }}
              className="agro-inline-micro min-h-[32px] text-xs font-bold text-[#646E62] hover:text-[#252525] px-2 rounded-lg"
            >
              {tourLang === "hi" ? "छोड़ें" : tourLang === "pa" ? "ਛੱਡੋ" : "Skip tour"}
            </button>
          </div>

          <div className="flex-1 min-h-0 overflow-y-auto space-y-2 pr-0.5">
            <h3 className="text-sm sm:text-lg font-extrabold text-[#252525]">
              <BlurText key={`${idx}-${tourLang}`} text={cur.title[tourLang] || cur.title.en} delay={18} duration={220} />
            </h3>
            <p className="text-xs sm:text-[13px] text-[#3E4F47] leading-relaxed">
              {cur.body[tourLang] || cur.body.en}
            </p>
            <div className="flex flex-wrap items-center gap-2 pt-0.5">
              <div className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-xl bg-[#FDF4E7] border border-[#E8CCA4] text-[11px] font-bold text-[#8A5218]">
                <svg className="w-3.5 h-3.5 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24" aria-hidden="true">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 11V5.5a1.5 1.5 0 013 0V11m0-1.5a1.5 1.5 0 013 0V13m0-1a1.5 1.5 0 013 0v3.5a5 5 0 01-5 5h-1.2a4.5 4.5 0 01-3.6-1.8L6.6 15a1.4 1.4 0 012-1.9L10 14.3V5.5a1.5 1.5 0 013 0" />
                </svg>
                <span>{cur.tapHint[tourLang] || cur.tapHint.en}</span>
              </div>
              {onTriggerTourDemo && cur.demoAction && (
                <ClickSpark sparkColor="#5E7F47" sparkRadius={14} sparkSize={6}>
                  <Magnet padding={12} magnetStrength={5}>
                    <button
                      type="button"
                      onClick={() => onTriggerTourDemo(cur.demoAction.id)}
                      className="agro-inline-micro min-h-[32px] px-3 py-1 rounded-xl bg-[#EBF2E4] hover:bg-[#DCE2D5] border border-[#B8CFA6] text-[11px] font-extrabold text-[#425C31] transition"
                    >
                      ⚡ {cur.demoAction[tourLang] || cur.demoAction.en}
                    </button>
                  </Magnet>
                </ClickSpark>
              )}
            </div>

          {/* Synchronized Multilingual Voice Tour Controls */}
          <div className="flex flex-wrap items-center justify-between gap-2 bg-[#F3F5F0] border border-[#DCE2D5] rounded-2xl px-3 py-1.5 sm:py-2">
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => {
                  const next = !voiceOn;
                  setVoiceOn(next);
                  if (!next) stopTourSpeech();
                }}
                className={`agro-inline-micro min-h-[34px] px-2.5 py-1 rounded-xl text-[11px] font-extrabold inline-flex items-center gap-1.5 border transition ${
                  voiceOn
                    ? "bg-[#5E7F47] text-white border-[#5E7F47]"
                    : "bg-white text-[#3E4F47] border-[#DCE2D5]"
                }`}
              >
                <AgroIcon name="volume" className="w-3.5 h-3.5" />
                <span>
                  {voiceOn
                    ? (tourLang === "hi" ? "आवाज़ चालू" : tourLang === "pa" ? "ਆਵਾਜ਼ ਚਾਲੂ" : "Voice ON")
                    : (tourLang === "hi" ? "म्यूट" : tourLang === "pa" ? "ਮਿਊਟ" : "Muted")}
                </span>
              </button>

              <button
                type="button"
                onClick={() => {
                  setVoiceOn(true);
                  speakCurrentStep(true);
                }}
                className="agro-inline-micro min-h-[34px] px-2.5 py-1 rounded-xl bg-white border border-[#DCE2D5] text-[11px] font-bold text-[#3E4F47] hover:bg-[#EBF2E4]"
              >
                {tourLang === "hi" ? "फिर सुनें" : tourLang === "pa" ? "ਦੁਬਾਰਾ ਸੁਣੋ" : "Replay Audio"}
              </button>

              {isSpeaking && (
                <span className="inline-flex items-end gap-0.5 h-3.5 px-1" aria-label="Voice playing">
                  <span className="agro-eq-bar w-1 h-3 bg-[#5E7F47] rounded-full" style={{ animationDelay: "0ms" }} />
                  <span className="agro-eq-bar w-1 h-3.5 bg-[#5E7F47] rounded-full" style={{ animationDelay: "180ms" }} />
                  <span className="agro-eq-bar w-1 h-2.5 bg-[#5E7F47] rounded-full" style={{ animationDelay: "320ms" }} />
                </span>
              )}
            </div>

            <label className="inline-flex items-center gap-1.5 text-[11px] font-bold text-[#3E4F47] cursor-pointer">
              <input
                type="checkbox"
                checked={autoAdvance}
                onChange={(e) => setAutoAdvance(e.target.checked)}
                className="w-3.5 h-3.5 rounded accent-[#5E7F47]"
              />
              <span>{tourLang === "hi" ? "स्वतः अगला" : tourLang === "pa" ? "ਆਟੋ ਅਗਲਾ" : "Auto-advance"}</span>
            </label>
          </div>
          </div>

          {/* Clickable Step Dots & Always-Visible Footer */}
          <div className="shrink-0 space-y-2 pt-0.5">
          <div className="flex items-center gap-1">
            {steps.map((s, i) => (
              <button
                key={s.target + i}
                type="button"
                aria-label={`Step ${i + 1}: ${s.title.en}`}
                onClick={() => setIdx(i)}
                className={`agro-inline-micro min-h-[12px] h-1.5 sm:h-2 flex-1 rounded-full transition ${
                  i === idx ? "bg-[#5E7F47]" : i < idx ? "bg-[#88A76E]" : "bg-[#DCE2D5] hover:bg-[#B8CFA6]"
                }`}
              />
            ))}
          </div>

          <div className="flex items-center justify-between gap-2">
            <button
              type="button"
              disabled={idx === 0}
              onClick={() => setIdx((n) => Math.max(0, n - 1))}
              className="px-4 py-2 rounded-xl bg-[#F3F5F0] text-xs font-bold text-[#3E4F47] disabled:opacity-40"
            >
              {tourLang === "hi" ? "← पिछला" : tourLang === "pa" ? "← ਪਿਛਲਾ" : "← Back"}
            </button>
            {idx < steps.length - 1 ? (
              <button
                type="button"
                onClick={() => setIdx((n) => n + 1)}
                className="th-btn-primary px-5 py-2 rounded-xl text-xs font-extrabold"
              >
                {tourLang === "hi" ? "अगला →" : tourLang === "pa" ? "ਅਗਲਾ →" : "Next →"}
              </button>
            ) : (
              <button
                type="button"
                onClick={() => { stopTourSpeech(); onComplete(); }}
                className="th-btn-primary px-5 py-2 rounded-xl text-xs font-extrabold"
              >
                {tourLang === "hi" ? "टूर पूरा करें ✓" : tourLang === "pa" ? "ਟੂਰ ਪੂਰਾ ਕਰੋ ✓" : "Finish Tour ✓"}
              </button>
            )}
          </div>
          </div>
        </div>
      </div>
    </>
  );
}

function NotificationPreferencesMatrix({ farmerId, lang = "en", onToast }) {
  const [matrix, setMatrix] = useState(null);
  const [version, setVersion] = useState(1);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    let active = true;
    window.AgriAPI.getNotificationConfig(farmerId).then((cfg) => {
      if (!active || !cfg) return;
      if (cfg.channel_preferences) setMatrix(cfg.channel_preferences);
      if (cfg.version) setVersion(cfg.version);
    });
    return () => { active = false; };
  }, [farmerId]);

  if (!matrix) return null;

  const rows = [
    { key: "diagnosis", label: agroTr(lang, "Crop Diagnosis Reports", "फसल रोग जांच रिपोर्ट", "ਫ਼ਸਲ ਜਾਂਚ ਰਿਪੋਰਟਾਂ"), locked: false },
    { key: "weather_spray", label: agroTr(lang, "Weather & Spray Windows", "मौसम और छिड़काव विंडो", "ਮੌਸਮ ਅਤੇ ਸਪਰੇਅ ਸਮਾਂ"), locked: false },
    { key: "system_updates", label: agroTr(lang, "Agronomic & Feature Updates", "कृषि और फ़ीचर अपडेट", "ਖੇਤੀਬਾੜੀ ਅਤੇ ਐਪ ਅੱਪਡੇਟ"), locked: false },
    { key: "security_alerts", label: agroTr(lang, "Account & Security Alerts", "खाता और सुरक्षा अलर्ट", "ਖਾਤਾ ਅਤੇ ਸੁਰੱਖਿਆ ਅਲਰਟ"), locked: true },
  ];
  const channels = [
    { key: "in_app", label: agroTr(lang, "In-App", "इन-ऐप", "ਐਪ-ਵਿੱਚ") },
    { key: "push", label: agroTr(lang, "Push / WA", "पुश / WA", "ਪੁਸ਼ / WA") },
    { key: "email", label: agroTr(lang, "Email", "ईमेल", "ਈਮੇਲ") },
  ];
  const activeCount = rows.reduce((sum, r) => (
    sum + channels.filter((c) => (r.locked ? true : Boolean(matrix[r.key]?.[c.key]))).length
  ), 0);

  const handleToggle = async (typeKey, chKey) => {
    if (typeKey === "security_alerts") return;
    const prev = matrix;
    const next = {
      ...matrix,
      [typeKey]: { ...matrix[typeKey], [chKey]: !matrix[typeKey]?.[chKey] },
      security_alerts: { in_app: true, push: true, email: true },
    };
    setMatrix(next);
    setSaving(true);
    try {
      const updated = await window.AgriAPI.saveNotificationConfig({
        farmer_id: farmerId,
        channel_preferences: next,
        version,
      });
      if (updated?.channel_preferences) setMatrix(updated.channel_preferences);
      if (updated?.version) setVersion(updated.version);
      if (onToast) onToast(agroTr(lang, "Notification Preferences Saved", "अलर्ट प्राथमिकता सहेजी गई", "ਅਲਰਟ ਤਰਜੀਹਾਂ ਸੰਭਾਲੀਆਂ ਗਈਆਂ"), agroTr(lang, "Synced across channels.", "सभी चैनलों पर सिंक हो गया।", "ਸਾਰੇ ਚੈਨਲਾਂ 'ਤੇ ਸਿੰਕ ਹੋ ਗਿਆ।"));
    } catch (err) {
      setMatrix(prev);
      if (onToast) onToast(agroTr(lang, "Update Failed", "अपडेट विफल", "ਅੱਪਡੇਟ ਅਸਫਲ"), err.message || "Could not update preferences", "error");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-3">
      <div className="flex items-center justify-between gap-2 flex-wrap">
        <div>
          <h4 className="text-sm font-extrabold text-[#252525] flex items-center gap-2">
            <span>{agroTr(lang, "Notification Channels by Alert Type", "अलर्ट प्रकार के अनुसार सूचना चैनल", "ਅਲਰਟ ਕਿਸਮ ਅਨੁਸਾਰ ਸੂਚਨਾ ਚੈਨਲ")}</span>
            <span className="px-2 py-0.5 rounded-full bg-[#EBF2E4] border border-[#B8CFA6] text-[10px] font-extrabold text-[#425C31] tabular-nums">
              <CountUp to={activeCount} duration={0.4} trigger="view" /> / {rows.length * channels.length}
            </span>
          </h4>
          <p className="text-xs text-[#646E62]">
            {agroTr(lang, "Choose how each alert reaches you. Security alerts stay active to protect your account.", "चुनें कि प्रत्येक अलर्ट आप तक कैसे पहुंचे। खाते की सुरक्षा के लिए सुरक्षा अलर्ट हमेशा चालू रहते हैं।", "ਚੁਣੋ ਕਿ ਹਰੇਕ ਅਲਰਟ ਤੁਹਾਡੇ ਤੱਕ ਕਿਵੇਂ ਪਹੁੰਚੇ। ਖਾਤੇ ਦੀ ਸੁਰੱਖਿਆ ਲਈ ਸੁਰੱਖਿਆ ਅਲਰਟ ਹਮੇਸ਼ਾ ਚਾਲੂ ਰਹਿੰਦੇ ਹਨ।")}
          </p>
        </div>
        {saving && <span className="text-[11px] font-bold text-[#5E7F47]">{agroTr(lang, "Syncing…", "सिंक हो रहा है…", "ਸਿੰਕ ਹੋ ਰਿਹਾ ਹੈ…")}</span>}
      </div>
      <div className="overflow-x-auto border border-[#DCE2D5] rounded-2xl">
        <table className="w-full text-xs text-left border-collapse">
          <thead className="bg-[#F3F5F0] text-[#3E4F47]">
            <tr>
              <th className="p-3 font-extrabold">{agroTr(lang, "Alert Type", "अलर्ट प्रकार", "ਅਲਰਟ ਕਿਸਮ")}</th>
              {channels.map((c) => <th key={c.key} className="p-3 font-extrabold text-center">{c.label}</th>)}
            </tr>
          </thead>
          <tbody className="divide-y divide-[#DCE2D5]">
            {rows.map((r) => (
              <tr key={r.key} className="bg-white">
                <td className="p-3 font-bold text-[#252525]">
                  <span>{r.label}</span>
                  {r.locked && (
                    <span className="ml-2 px-2 py-0.5 rounded-full bg-[#EBF2E4] text-[#425C31] text-[10px] font-extrabold">
                      {agroTr(lang, "Always On", "हमेशा चालू", "ਹਮੇਸ਼ਾ ਚਾਲੂ")}
                    </span>
                  )}
                </td>
                {channels.map((c) => {
                  const checked = r.locked ? true : Boolean(matrix[r.key]?.[c.key]);
                  return (
                    <td key={c.key} className="p-2 text-center">
                      <ClickSpark sparkColor="#5E7F47" sparkRadius={12} sparkSize={5}>
                        <button
                          type="button"
                          role="switch"
                          aria-checked={checked}
                          disabled={r.locked || saving}
                          aria-label={`${r.label} via ${c.label}`}
                          onClick={() => handleToggle(r.key, c.key)}
                          className={`agro-inline-micro min-w-[44px] min-h-[36px] px-3 rounded-lg font-extrabold text-[11px] border transition ${
                            checked
                              ? "bg-[#5E7F47] text-white border-[#4D6B39]"
                              : "bg-[#F3F5F0] text-[#646E62] border-[#DCE2D5]"
                          } ${r.locked ? "opacity-80 cursor-not-allowed" : "hover:opacity-90"}`}
                        >
                          {checked ? agroTr(lang, "ON", "चालू", "ਚਾਲੂ") : agroTr(lang, "OFF", "बंद", "ਬੰਦ")}
                        </button>
                      </ClickSpark>
                    </td>
                  );
                })}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

// =========================================================================
// MAIN APP COMPONENT
// =========================================================================
function App() {
  const [activeTab, setActiveTab] = useState("auth");
  const [parcels, setParcels] = useState([]);
  const [currentParcelId, setCurrentParcelId] = useState(null);
  const [lang, setLang] = useState(() => {
    return localStorage.getItem("agro_lang") || "en";
  });

  const t = (key, fallback) => {
    if (typeof window !== "undefined" && window.t) {
      return window.t(key, fallback);
    }
    return fallback || key;
  };

  const handleSetLang = (newLang) => {
    setLang(newLang);
    if (typeof window !== "undefined") {
      window.currentAgroLang = newLang;
      localStorage.setItem("agro_lang", newLang);
    }
  };
  const [reports, setReports] = useState([]);
  const [searchQuery, setSearchQuery] = useState("");
  const [toast, setToast] = useState(null);

  // Notifications State
  const [notifications, setNotifications] = useState([
    {
      id: "notif-1",
      title: "Sporulation Risk Alert",
      desc: "Microclimate conditions in Bardhaman North (RH 88%, 24.5°C) are approaching the sporulation threshold for Foliar Rust.",
      time: "10m ago",
      type: "alert",
      read: false,
      tab: "diagnosis",
    },
    {
      id: "notif-2",
      title: "Optimal Spray Window Open",
      desc: "Atmospheric inversion & low wind speed (3.2 km/h) forecasted for tomorrow morning 06:30 - 09:30 AM.",
      time: "45m ago",
      type: "advisory",
      read: false,
      tab: "analytics",
    },
    {
      id: "notif-3",
      title: "Sub-Surface Soil Moisture",
      desc: "Root probe #1 telemetry reports 48.2% moisture content (Target holding capacity 40-65%).",
      time: "2h ago",
      type: "telemetry",
      read: false,
      tab: "dashboard",
    },
    {
      id: "notif-4",
      title: "Clinical Report Generated",
      desc: "Vision AI model verified healthy leaf regions across Kalna Delta parcel with 98.4% confidence.",
      time: "Yesterday",
      type: "system",
      read: true,
      tab: "profile",
    },
  ]);
  const [showNotifications, setShowNotifications] = useState(false);
  const [notifFilter, setNotifFilter] = useState("all");

  // Authenticated User State & Modals
  const [currentUser, setCurrentUser] = useState(() => {
    return null;
  });
  const [lockedAccountInfo, setLockedAccountInfo] = useState(null);
  const [showProfileMenu, setShowProfileMenu] = useState(false);
  const [liveForecast, setLiveForecast] = useState(null);
  const [dailyPrediction, setDailyPrediction] = useState(null);
  const [telemetryTick, setTelemetryTick] = useState(0);
  const [todayDateKey, setTodayDateKey] = useState(() => new Date().toISOString().slice(0, 10));
  const [selectedReport, setSelectedReport] = useState(null);
  const [showDeleteModal, setShowDeleteModal] = useState(false);
  const [deletingAccount, setDeletingAccount] = useState(false);
  const [parcelModal, setParcelModal] = useState(null);
  const [deletingParcelId, setDeletingParcelId] = useState(null);
  const [themePref, setThemePref] = useState(() => {
    try { return localStorage.getItem("agrovision_theme") || "system"; } catch (e) { return "system"; }
  });
  const [layoutPref, setLayoutPref] = useState(() => {
    try { return localStorage.getItem("agrovision_layout") || "comfortable"; } catch (e) { return "comfortable"; }
  });
  const [prefVersion, setPrefVersion] = useState(1);
  const [showSearchModal, setShowSearchModal] = useState(false);
  const [showTourModal, setShowTourModal] = useState(false);
  const parcelModalOpenRef = useRef(false);
  parcelModalOpenRef.current = Boolean(parcelModal);
  const [notifTargetPhone, setNotifTargetPhone] = useState(() => {
    try {
      const saved = localStorage.getItem("agro_notif_target");
      const digits = String(saved || "").replace(/\D/g, "").slice(-10);
      if (digits.length >= 10) return digits;
    } catch (e) {}
    return "9382657200";
  });

  const updateNotifTargetPhone = (val) => {
    const raw = String(val || "").replace(/\D/g, "").slice(0, 10);
    setNotifTargetPhone(raw);
    try {
      localStorage.setItem("agro_notif_target", raw || "9382657200");
    } catch (e) {}
  };

  const notifRef = useRef(null);
  const profileRef = useRef(null);

  const showToast = (title, message = "", type = "success") => {
    setToast({ title, message, type });
    setTimeout(() => setToast(null), 4000);
  };

  useEffect(() => {
    applyThemeAndLayoutToDom(themePref, layoutPref);
    if (themePref !== "system" || typeof window === "undefined" || !window.matchMedia) return undefined;
    const mq = window.matchMedia("(prefers-color-scheme: dark)");
    const listener = () => applyThemeAndLayoutToDom("system", layoutPref);
    if (mq.addEventListener) mq.addEventListener("change", listener);
    return () => { if (mq.removeEventListener) mq.removeEventListener("change", listener); };
  }, [themePref, layoutPref]);

  useEffect(() => {
    const onKeyDown = (e) => {
      if (!currentUser || !currentUser.onboarded) return;
      const tag = (e.target && e.target.tagName) ? e.target.tagName.toLowerCase() : "";
      const isInput = tag === "input" || tag === "textarea" || tag === "select" || e.target?.isContentEditable;
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        setShowSearchModal(true);
      } else if (e.key === "/" && !isInput) {
        e.preventDefault();
        setShowSearchModal(true);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [currentUser?.onboarded]);

  const updateSyncedPreferences = async (patch) => {
    const nextTheme = patch.theme || themePref;
    const nextLayout = patch.layout || layoutPref;
    if (patch.theme) setThemePref(nextTheme);
    if (patch.layout) setLayoutPref(nextLayout);
    if (patch.language) handleSetLang(patch.language);
    if (!currentUser || !currentUser.auth_token) return;
    try {
      const saved = await window.AgriAPI.savePreferences({
        ...patch,
        version: prefVersion,
      });
      if (saved?.version) setPrefVersion(saved.version);
    } catch (err) {
      if (err?.code === "VERSION_CONFLICT") {
        const latest = await window.AgriAPI.getPreferences();
        if (latest) {
          setPrefVersion(latest.version || 1);
          if (latest.theme) setThemePref(latest.theme);
          if (latest.layout) setLayoutPref(latest.layout);
        }
      }
    }
  };

  useEffect(() => {
    if (!currentUser || !currentUser.auth_token) return undefined;
    let active = true;
    window.AgriAPI.getPreferences().then((prefs) => {
      if (!active || !prefs) return;
      if (prefs.theme) setThemePref(prefs.theme);
      if (prefs.layout) setLayoutPref(prefs.layout);
      if (prefs.language) handleSetLang(prefs.language);
      if (prefs.version) setPrefVersion(prefs.version);
      if (currentUser.onboarded && prefs.tutorial_completed === false) {
        const seenLocal = localStorage.getItem(`agro_tour_seen_${currentUser.farmer_id}`);
        if (!seenLocal) setShowTourModal(true);
      }
    });
    return () => { active = false; };
  }, [currentUser?.farmer_id, currentUser?.onboarded]);

  // Close popovers on click outside
  useEffect(() => {
    function handleClickOutside(event) {
      if (notifRef.current && !notifRef.current.contains(event.target)) {
        setShowNotifications(false);
      }
      if (profileRef.current && !profileRef.current.contains(event.target)) {
        setShowProfileMenu(false);
      }
    }
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

  // Load user-specific farms and diagnostic reports whenever currentUser changes
  const refreshUserWorkspaceData = async (userObj) => {
    if (!userObj || !userObj.farmer_id) {
      setParcels([]);
      setReports([]);
      return;
    }
    const remoteFarms = await window.AgriAPI.getFarms(userObj.farmer_id);
    if (Array.isArray(remoteFarms) && remoteFarms.length > 0) {
      const mapped = remoteFarms.map(buildParcelFromRemote);
      setParcels(mapped);
      setCurrentParcelId((prev) => (mapped.some((p) => p.id === prev) ? prev : mapped[0].id));
    } else if (userObj.phone === "9382657200") {
      let hidden = [];
      try {
        hidden = JSON.parse(localStorage.getItem(`agro_hidden_defaults_${userObj.farmer_id}`) || "[]");
      } catch (e) {}
      const visibleDefaults = DEFAULT_PARCELS.filter((dp) => !hidden.includes(dp.id)).map(enrichParcelDaily);
      setParcels(visibleDefaults);
      setCurrentParcelId((prev) => (visibleDefaults.some((p) => p.id === prev) ? prev : (visibleDefaults[0]?.id || null)));
    } else {
      setParcels([]);
      setCurrentParcelId(null);
    }
    const reps = await window.AgriAPI.getReports(userObj.farmer_id);
    setReports(Array.isArray(reps) ? reps : []);
  };

  useEffect(() => {
    if (currentUser && currentUser.farmer_id && currentUser.onboarded) {
      refreshUserWorkspaceData(currentUser);
    } else if (!currentUser) {
      setParcels([]);
      setReports([]);
      setLiveForecast(null);
      setDailyPrediction(null);
    }
  }, [currentUser?.farmer_id, currentUser?.onboarded, todayDateKey]);

  const currentParcel = enrichParcelDaily(parcels.find((p) => p.id === currentParcelId) || parcels[0] || DEFAULT_PARCELS[0]);

  // Automatic daily rollover detection & periodic background sync (every 5 minutes + tab focus)
  useEffect(() => {
    if (!currentUser || !currentUser.onboarded) return undefined;
    const checkRollover = () => {
      const nowKey = new Date().toISOString().slice(0, 10);
      if (nowKey !== todayDateKey) {
        setTodayDateKey(nowKey);
      }
      if (!parcelModalOpenRef.current) {
        refreshUserWorkspaceData(currentUser);
        setTelemetryTick((n) => n + 1);
      }
    };
    const dateTimer = window.setInterval(() => {
      const nowKey = new Date().toISOString().slice(0, 10);
      if (nowKey !== todayDateKey) {
        setTodayDateKey(nowKey);
        setTelemetryTick((n) => n + 1);
      }
    }, 60000);
    const refreshTimer = window.setInterval(() => {
      if (!parcelModalOpenRef.current) setTelemetryTick((n) => n + 1);
    }, 300000);
    const onVisibility = () => {
      if (document.visibilityState === "visible") checkRollover();
    };
    const onFocusOrOnline = () => {
      if (!parcelModalOpenRef.current) {
        refreshUserWorkspaceData(currentUser);
        setTelemetryTick((n) => n + 1);
      }
    };
    document.addEventListener("visibilitychange", onVisibility);
    window.addEventListener("focus", onFocusOrOnline);
    window.addEventListener("online", onFocusOrOnline);
    return () => {
      window.clearInterval(dateTimer);
      window.clearInterval(refreshTimer);
      document.removeEventListener("visibilitychange", onVisibility);
      window.removeEventListener("focus", onFocusOrOnline);
      window.removeEventListener("online", onFocusOrOnline);
    };
  }, [currentUser?.farmer_id, currentUser?.onboarded, todayDateKey]);

  // Fetch free Open-Meteo live telemetry & persistent daily prediction model whenever active parcel or day changes
  useEffect(() => {
    if (!currentUser || !currentUser.onboarded) return undefined;
    let active = true;
    if (!parcels.length || !currentParcel) {
      setDailyPrediction(null);
      window.AgriAPI.getLiveForecast(
        DEFAULT_PARCELS[0].lat,
        DEFAULT_PARCELS[0].lon,
        currentUser.district || currentUser.state || "Regional",
        ""
      ).then((data) => {
        if (!active) return;
        if (data) setLiveForecast(data);
      });
      return () => { active = false; };
    }
    Promise.all([
      window.AgriAPI.getLiveForecast(currentParcel.lat, currentParcel.lon, currentParcel.block, currentParcel.id),
      window.AgriAPI.getDailyPredictions({
        farm_id: currentParcel.id,
        lat: currentParcel.lat,
        lon: currentParcel.lon,
        crop: currentParcel.crop,
        sowing_date: currentParcel.rawSowingDate || currentParcel.sowingDate,
        state: currentParcel.state || "",
        district: currentParcel.district || "",
      }),
    ]).then(([data, predData]) => {
      if (!active) return;
      if (predData) setDailyPrediction(predData);
      if (data) {
        setLiveForecast(data);
        const effSgi = predData?.current_prediction?.sporulation_index ?? data.sgi;
        setNotifications((prev) => {
          const rest = prev.filter((n) => !String(n.id).startsWith("live-"));
          return [
            {
              id: "live-weather",
              title: data.can_spray ? "Optimal Spray Window Open" : "Spray Precaution Active",
              desc: `${currentParcel.shortName}: ${data.temperature}°C, RH ${data.humidity}%, Wind ${data.wind_speed_kmh} km/h (${data.spray_window})`,
              time: `Live (${todayDateKey})`,
              type: data.can_spray ? "advisory" : "alert",
              read: false,
              tab: "analytics",
            },
            {
              id: "live-crop",
              title: `${currentParcel.crop} Pathology Watch`,
              desc: `Monitoring ${currentParcel.commonDisease} • SGI ${effSgi}. ${currentParcel.preventiveMeasure}`,
              time: "Auto Daily",
              type: "telemetry",
              read: false,
              tab: "dashboard",
            },
            ...rest.slice(0, 2),
          ];
        });
      }
    });
    return () => { active = false; };
  }, [currentUser?.onboarded, parcels.length, currentParcel?.id, currentParcel?.lat, currentParcel?.lon, currentParcel?.crop, currentParcel?.rawSowingDate, telemetryTick, todayDateKey]);

  const unreadCount = notifications.filter((n) => !n.read).length;
  const markAllRead = () => {
    setNotifications(notifications.map((n) => ({ ...n, read: true })));
  };
  const markOneRead = (id) => {
    setNotifications(notifications.map((n) => (n.id === id ? { ...n, read: true } : n)));
  };
  const deleteNotification = (id, e) => {
    e.stopPropagation();
    setNotifications(notifications.filter((n) => n.id !== id));
  };
  const handleLogout = () => {
    setCurrentUser(null);
    setParcels([]);
    setReports([]);
    setSelectedReport(null);
    setLiveForecast(null);
    if (window.AgroFirebaseAuth && typeof window.AgroFirebaseAuth.signOutGoogle === "function") {
      window.AgroFirebaseAuth.signOutGoogle();
    }
    try {
      localStorage.removeItem("agrovision_user");
      localStorage.setItem("agrovision_signed_out", "true");
    } catch (e) {}
    setShowProfileMenu(false);
    setActiveTab("auth");
    showToast(
      lang === "hi" ? "लॉग आउट" : lang === "pa" ? "ਲਾਗ ਆਉਟ" : "Logged Out",
      lang === "hi" ? "आप सफलतापूर्वक साइन आउट हो गए हैं।" : lang === "pa" ? "ਤੁਸੀਂ ਸਫਲਤਾਪੂਰਵਕ ਸਾਈਨ ਆਉਟ ਹੋ ਗਏ ਹੋ।" : "You have been signed out.",
      "info"
    );
  };

  const handleAccountLocked = (info) => {
    setCurrentUser(null);
    setParcels([]);
    setReports([]);
    setSelectedReport(null);
    setLiveForecast(null);
    setShowProfileMenu(false);
    setShowNotifications(false);
    try {
      localStorage.removeItem("agrovision_user");
    } catch (e) {}
    setLockedAccountInfo(
      info || {
        message: "Your AGROVISION account has been locked by an administrator.",
        reason: "Administrative security review",
      }
    );
  };

  useEffect(() => {
    if (!currentUser?.auth_token || !window.AgriAPI?.checkSession) return;
    let cancelled = false;
    const verifyActiveSession = () => {
      window.AgriAPI.checkSession().catch((err) => {
        if (!cancelled && err?.code === "ACCOUNT_LOCKED") {
          handleAccountLocked(err.lockInfo);
        }
      });
    };
    verifyActiveSession();
    const timer = setInterval(verifyActiveSession, 25000);
    window.addEventListener("focus", verifyActiveSession);
    return () => {
      cancelled = true;
      clearInterval(timer);
      window.removeEventListener("focus", verifyActiveSession);
    };
  }, [currentUser?.auth_token]);

  const handleDeleteAccount = async () => {
    if (!currentUser) return;
    setDeletingAccount(true);
    try {
      if (currentUser.farmer_id) {
        await window.AgriAPI.deleteAccount(currentUser.farmer_id);
      }
      if (currentUser.auth_provider === "google" && window.AgroFirebaseAuth?.deleteCurrentGoogleUser) {
        try {
          await window.AgroFirebaseAuth.deleteCurrentGoogleUser();
        } catch (fbErr) {
          console.warn("Firebase account removal warning:", fbErr);
        }
      }
      try {
        localStorage.removeItem("agrovision_user");
        localStorage.setItem("agrovision_signed_out", "true");
      } catch (e) {}
      setShowDeleteModal(false);
      setShowProfileMenu(false);
      setCurrentUser(null);
      setParcels([]);
      setReports([]);
      setSelectedReport(null);
      setLiveForecast(null);
      setActiveTab("auth");
      showToast(t("del_acc_done", "Account permanently deleted."), "", "info");
    } catch (err) {
      showToast("Account Deletion Failed", err.message || "Unable to complete deletion.", "error");
    } finally {
      setDeletingAccount(false);
    }
  };

  const handleDeleteParcel = async (parcelObj) => {
    if (!parcelObj || !parcelObj.id) return;
    const pid = parcelObj.id;
    setDeletingParcelId(pid);
    try {
      const isFallbackDefault = String(pid).startsWith("farm_");
      if (!isFallbackDefault) {
        await window.AgriAPI.deleteFarm(pid);
      } else if (currentUser?.farmer_id) {
        try {
          const key = `agro_hidden_defaults_${currentUser.farmer_id}`;
          const curHidden = JSON.parse(localStorage.getItem(key) || "[]");
          if (!curHidden.includes(pid)) {
            localStorage.setItem(key, JSON.stringify([...curHidden, pid]));
          }
        } catch (e) {}
      }
      setParcels((prev) => {
        const next = prev.filter((p) => p.id !== pid);
        if (currentParcelId === pid) {
          setCurrentParcelId(next.length > 0 ? next[0].id : null);
        }
        return next;
      });
      if (!isFallbackDefault && currentUser) {
        await refreshUserWorkspaceData(currentUser);
      }
      showToast(
        t("parcel_deleted_title", "Parcel Removed"),
        `${parcelObj.name || parcelObj.shortName || "Field"} deleted.`,
        "info"
      );
    } catch (err) {
      showToast("Delete Failed", err.message || "Could not delete parcel.", "error");
    } finally {
      setDeletingParcelId(null);
    }
  };

  const isAuthScreen = activeTab === "auth" || !currentUser || Boolean(lockedAccountInfo);
  const needsOnboarding = Boolean(currentUser && !currentUser.onboarded && !lockedAccountInfo);

  useEffect(() => {
    if (!currentUser && activeTab !== "auth") {
      setActiveTab("auth");
    }
  }, [currentUser, activeTab]);

  const effectiveRole = String(currentUser?.role || "farmer").toLowerCase();
  const allNavItems = [
    { id: "dashboard", label: t("nav_dashboard", "Dashboard"), shortLabel: lang === "hi" ? "होम" : lang === "pa" ? "ਘਰ" : "Home", roles: ["farmer", "agronomist", "admin", "farm owner", "lead agronomist", "farm owner & operator", "google verified farmer"], icon: "M4 5a1 1 0 011-1h4a1 1 0 011 1v5a1 1 0 01-1 1H5a1 1 0 01-1-1V5zM14 5a1 1 0 011-1h4a1 1 0 011 1v2a1 1 0 01-1 1h-4a1 1 0 01-1-1V5zM4 15a1 1 0 011-1h4a1 1 0 011 1v4a1 1 0 01-1 1H5a1 1 0 01-1-1v-4zM14 12a1 1 0 011-1h4a1 1 0 011 1v7a1 1 0 01-1 1h-4a1 1 0 01-1-1v-7z" },
    { id: "diagnosis", label: t("nav_diagnosis", "Diagnosis Lab"), shortLabel: lang === "hi" ? "जांच" : lang === "pa" ? "ਜਾਂਚ" : "Scan", icon: "M19.428 15.428a2 2 0 00-1.022-.547l-2.387-.477a6 6 0 00-3.86.517l-.318.158a6 6 0 01-3.86.517L6.05 15.21a2 2 0 00-1.806.547M8 4h8l-1 1v5.172a2 2 0 00.586 1.414l5 5c1.26 1.26.367 3.414-1.415 3.414H4.828c-1.782 0-2.674-2.154-1.414-3.414l5-5A2 2 0 009 10.172V5L8 4z" },
    { id: "geospatial", label: t("nav_geospatial", "GIS Farm Map"), shortLabel: lang === "hi" ? "मानचित्र" : lang === "pa" ? "ਨਕਸ਼ਾ" : "Map", icon: "M9 20l-5.447-2.724A1 1 0 013 16.382V5.618a1 1 0 011.447-.894L9 7m0 13l6-3m-6 3V7m6 10l4.553 2.276A1 1 0 0021 18.382V7.618a1 1 0 00-.553-.894L15 4m0 13V4m0 0L9 7" },
    { id: "analytics", label: t("nav_climate", "Climate Analytics"), shortLabel: lang === "hi" ? "मौसम" : lang === "pa" ? "ਮੌਸਮ" : "Climate", icon: "M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z" },
    { id: "advisory", label: t("nav_my_crop", agroTr(lang, "My Crop Guide", "मेरी फसल गाइड", "ਮੇਰੀ ਫ਼ਸਲ ਗਾਈਡ")), shortLabel: lang === "hi" ? "मेरी फसल" : lang === "pa" ? "ਮੇਰੀ ਫ਼ਸਲ" : "My Crop", icon: "M12 6.253v13m0-13C10.832 5.477 9.246 5 7.5 5S4.168 5.477 3 6.253v13C4.168 18.477 5.754 18 7.5 18s3.332.477 4.5 1.253m0-13C13.168 5.477 14.754 5 16.5 5c1.747 0 3.332.477 4.5 1.253v13C19.832 18.477 18.247 18 16.5 18c-1.746 0-3.332.477-4.5 1.253" },
    { id: "assistant", label: t("nav_chat", "Kisan AI Assistant"), shortLabel: lang === "hi" ? "किसान AI" : lang === "pa" ? "ਕਿਸਾਨ AI" : "Kisan AI", icon: "M8 10h.01M12 10h.01M16 10h.01M9 16H5a2 2 0 01-2-2V6a2 2 0 012-2h14a2 2 0 012 2v8a2 2 0 01-2 2h-5l-5 5v-5z" },
  ];
  const navItems = allNavItems.filter((item) => !item.roles || item.roles.some((r) => effectiveRole.includes(r) || r === "farmer"));

  // Real-time Server-Sent Events (SSE) subscription for WhatsApp & SMS inbound/outbound alerts
  useEffect(() => {
    if (!currentUser || !currentUser.farmer_id) return;
    let cancelled = false;
    window.AgriAPI.getNotificationLogs(currentUser.farmer_id, "all", 15).then((logs) => {
      if (cancelled || !Array.isArray(logs) || logs.length === 0) return;
      const mapped = logs.map((l) => ({
        id: `log-${l.id}`,
        title: `${l.channel === "whatsapp" ? "WhatsApp" : "SMS"} (${l.direction === "inbound" ? "Received" : "Sent"}) · +91 ${l.phone_number}`,
        desc: l.message_text,
        time: l.direction === "inbound" ? "Inbound" : (l.status || "Sent"),
        type: l.direction === "inbound" ? "alert" : "advisory",
        read: Boolean(l.read),
        channel: l.channel,
        waUrl: l.detail?.wa_url,
        smsUrl: l.detail?.sms_url,
        tab: null,
      }));
      setNotifications((prev) => {
        const liveWeatherOnly = prev.filter((n) => String(n.id).startsWith("live-"));
        return [...mapped.slice(0, 8), ...liveWeatherOnly];
      });
    });

    let es = null;
    let pollTimer = null;
    const startPollingFallback = () => {
      if (pollTimer) return;
      pollTimer = window.setInterval(() => {
        if (!cancelled && !parcelModalOpenRef.current) {
          refreshUserWorkspaceData(currentUser);
        }
      }, 30000);
    };
    try {
      es = new EventSource(window.AgriAPI.getNotificationsStreamUrl(currentUser.farmer_id));
      es.onerror = () => {
        if (!cancelled) startPollingFallback();
      };
      es.onmessage = (evt) => {
        try {
          const data = JSON.parse(evt.data);
          if (!data || data.type === "connected") return;
          if (data.type === "farmer_sync") {
            if (parcelModalOpenRef.current) {
              showToast("Updates Available", "Finish saving your parcel draft to sync remote updates.", "info");
            } else {
              refreshUserWorkspaceData(currentUser);
            }
            return;
          }
          if (!data.id) return;
          const isInbound = data.direction === "inbound";
          const chLabel = data.channel === "whatsapp" ? "WhatsApp" : "SMS";
          const newNotif = {
            id: `log-${data.id}`,
            title: `${chLabel} ${isInbound ? "Received from" : "Sent to"} +91 ${data.phone_number}`,
            desc: data.message_text,
            time: "Just now",
            type: isInbound ? "alert" : "advisory",
            channel: data.channel,
            waUrl: data.detail?.wa_url,
            smsUrl: data.detail?.sms_url,
            read: !isInbound,
            tab: null,
          };
          setNotifications((prev) => [newNotif, ...prev.filter((n) => n.id !== newNotif.id).slice(0, 14)]);
          if (isInbound) {
            showToast(`New ${chLabel} from +91 ${data.phone_number}`, data.message_text.slice(0, 80), "info");
            if (typeof Notification !== "undefined" && Notification.permission === "granted") {
              try {
                new Notification(`AGROVISION ${chLabel} Alert`, { body: `+91 ${data.phone_number}: ${data.message_text.slice(0, 120)}` });
              } catch (ne) {}
            }
          }
        } catch (e) {}
      };
    } catch (e) {}

    return () => {
      cancelled = true;
      if (pollTimer) window.clearInterval(pollTimer);
      if (es) try { es.close(); } catch (e) {}
    };
  }, [currentUser?.farmer_id]);

  const filteredNotifications = notifications.filter((n) => {
    if (notifFilter === "all") return true;
    if (notifFilter === "alerts") return n.type === "alert";
    if (notifFilter === "advisory") return n.type === "advisory" || n.type === "telemetry";
    return true;
  });

  return (
    <div className="min-h-screen bg-[#F5F6E0] text-[#252525] flex flex-col font-sans">
      {/* 1. HORIZONTAL TOP NAVIGATION — INVISIBLE ON AUTHENTICATION OR ONBOARDING */}
      {!isAuthScreen && !needsOnboarding && (
      <header className="sticky top-0 z-40 bg-white/95 backdrop-blur-md border-b border-[#DCE2D5] shadow-xs select-none">
        <div className="w-full px-2 sm:px-4 xl:px-5 min-h-14 sm:min-h-16 py-1 flex items-center justify-between gap-1 sm:gap-2 2xl:gap-4">
          
          {/* LEFT: BRAND TITLE WITH OFFICIAL LOGO */}
          <div className="flex items-center gap-1.5 sm:gap-2.5 shrink-0 min-w-0">
            <div className="w-7 h-7 sm:w-9 sm:h-9 2xl:w-10 2xl:h-10 rounded-xl bg-[#14281F] flex items-center justify-center overflow-hidden shadow-xs border border-[#28402D] p-1 shrink-0">
              <img
                src="images/agrovision_logo.jpg"
                alt="AGROVISION Logo"
                className="w-full h-full object-contain"
              />
            </div>
            <div className="flex items-baseline gap-1 min-w-0">
              <span className="text-xs sm:text-lg 2xl:text-xl font-extrabold tracking-tight text-[#252525] font-sans truncate">
                AGROVISION
              </span>
            </div>
          </div>

          {/* CENTER: SEARCH INPUT */}
          <div className="hidden 2xl:flex items-center flex-1 max-w-xs mx-2">
            <div className="relative w-full">
              <svg className="w-4 h-4 text-[#646E62] absolute left-3 top-2.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
              </svg>
              <input
                type="text"
                placeholder={t("search_parcels", "Search parcels, pathogens, nutrients...")}
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="w-full bg-[#EBF2E4] border border-[#DCE2D5] rounded-xl pl-9 pr-3 py-1.5 text-xs text-[#252525] placeholder-[#646E62] focus:outline-none focus:ring-2 focus:ring-[#88A76E]"
              />
            </div>
          </div>

          {/* HORIZONTAL NAV TABS WITH SLIDING SPRING INDICATOR */}
          <AnimatedNavTabs items={navItems} activeId={activeTab} onSelect={setActiveTab} />

          {/* RIGHT: GLOBAL SEARCH, THEME, HELP, NOTIFICATIONS & PROFILE */}
          <div data-tour="header-controls" className="flex items-center gap-1 sm:gap-1.5 shrink-0">
            <button
              type="button"
              data-tour="header-search"
              onClick={() => setShowSearchModal(true)}
              title={agroTr(lang, "Search parcels, scans & crops (Ctrl+K)", "खेत, रिपोर्ट और फसलें खोजें (Ctrl+K)", "ਖੇਤ, ਰਿਪੋਰਟਾਂ ਅਤੇ ਫ਼ਸਲਾਂ ਖੋਜੋ (Ctrl+K)")}
              className="w-9 sm:w-11 h-11 2xl:w-auto 2xl:px-2.5 rounded-xl bg-[#F3F5F0] border border-[#DCE2D5] text-[#3E4F47] hover:bg-[#DCE2D5]/50 transition inline-flex items-center justify-center gap-1.5 text-[11px] font-bold"
            >
              <AgroIcon name="search" className="w-4 h-4" />
              <span className="sr-only 2xl:not-sr-only">{agroTr(lang, "Search", "खोज", "ਖੋਜ")}</span>
            </button>
            <ThemeToggleButton
              themePref={themePref}
              lang={lang}
              onChangeTheme={(next) => updateSyncedPreferences({ theme: next })}
            />
            <button
              type="button"
              onClick={() => setShowTourModal(true)}
              title={agroTr(lang, "Replay Platform Tour", "प्लेटफ़ॉर्म गाइडेड टूर देखें", "ਪਲੇਟਫਾਰਮ ਗਾਈਡਡ ਟੂਰ ਵੇਖੋ")}
              className="hidden sm:inline-flex w-11 h-11 rounded-xl bg-[#F3F5F0] border border-[#DCE2D5] text-[#3E4F47] hover:bg-[#DCE2D5]/50 transition items-center justify-center text-xs font-extrabold"
            >
              <span aria-hidden="true">?</span>
              <span className="sr-only">{agroTr(lang, "Open onboarding tour & help", "गाइडेड टूर और सहायता खोलें", "ਗਾਈਡਡ ਟੂਰ ਅਤੇ ਮਦਦ ਖੋਲ੍ਹੋ")}</span>
            </button>
            
            {/* PROMINENT MULTILINGUAL LANGUAGE BAR [ENGLISH | हिन्दी | ਪੰਜਾਬੀ] */}
            <div className="flex items-center bg-[#EBF2E4] p-0.5 sm:p-1 rounded-xl border border-[#B8CFA6]/80 shadow-xs">
              <span className="px-1.5 text-[#5E7F47] hidden 2xl:inline-flex items-center">
                <AgroIcon name="globe" className="w-3.5 h-3.5" />
              </span>
              <button
                onClick={() => updateSyncedPreferences({ language: "en" })}
                className={`min-w-[26px] px-1.5 sm:px-2 2xl:px-3 py-1 2xl:py-1.5 rounded-lg text-[10px] sm:text-[11px] 2xl:text-xs font-bold transition ${
                  lang === "en"
                    ? "bg-[#5E7F47] text-white shadow-xs font-extrabold"
                    : "text-[#3E4F47] hover:text-[#252525] hover:bg-white/70"
                }`}
                title="Switch interface to English"
              >
                <span className="sm:hidden">EN</span>
                <span className="hidden sm:inline">English</span>
              </button>
              <button
                onClick={() => updateSyncedPreferences({ language: "hi" })}
                className={`min-w-[26px] px-1.5 sm:px-2 2xl:px-3 py-1 2xl:py-1.5 rounded-lg text-[10px] sm:text-[11px] 2xl:text-xs font-bold transition ${
                  lang === "hi"
                    ? "bg-[#5E7F47] text-white shadow-xs font-extrabold"
                    : "text-[#3E4F47] hover:text-[#252525] hover:bg-white/70"
                }`}
                title="हिन्दी में बदलें (Hindi)"
              >
                <span className="sm:hidden">हिं</span>
                <span className="hidden sm:inline">हिन्दी</span>
              </button>
              <button
                onClick={() => updateSyncedPreferences({ language: "pa" })}
                className={`min-w-[26px] px-1.5 sm:px-2 2xl:px-3 py-1 2xl:py-1.5 rounded-lg text-[10px] sm:text-[11px] 2xl:text-xs font-bold transition ${
                  lang === "pa"
                    ? "bg-[#5E7F47] text-white shadow-xs font-extrabold"
                    : "text-[#3E4F47] hover:text-[#252525] hover:bg-white/70"
                }`}
                title="ਪੰਜਾਬੀ ਵਿੱਚ ਬਦਲੋ (Punjabi)"
              >
                <span className="sm:hidden">ਪੰ</span>
                <span className="hidden sm:inline">ਪੰਜਾਬੀ</span>
              </button>
            </div>

            {/* NOTIFICATION BUTTON WITH POPUP */}
            <div className="relative" ref={notifRef}>
              <button
                onClick={() => setShowNotifications(!showNotifications)}
                className="w-9 sm:w-11 h-11 rounded-xl bg-[#F3F5F0] border border-[#DCE2D5] text-[#3E4F47] flex items-center justify-center hover:bg-[#DCE2D5]/50 transition relative"
              >
                <span className="sr-only">Notifications</span>
                <svg className="w-4 h-4" aria-hidden="true" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6.002 6.002 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9" />
                </svg>
                {unreadCount > 0 && (
                  <span className="absolute -top-1 -right-1 bg-[#C98842] text-white text-[9px] font-extrabold w-4 h-4 rounded-full flex items-center justify-center shadow-xs">
                    {unreadCount}<span className="sr-only"> unread</span>
                  </span>
                )}
              </button>

              {/* Notification Popover Dropdown (Includes WhatsApp + SMS Dispatch & Setup) */}
              {showNotifications && (
                <NotificationBellPopover
                  lang={lang}
                  currentUser={currentUser}
                  parcel={currentParcel}
                  notifications={notifications}
                  filteredNotifications={filteredNotifications}
                  unreadCount={unreadCount}
                  notifFilter={notifFilter}
                  setNotifFilter={setNotifFilter}
                  markAllRead={markAllRead}
                  markOneRead={markOneRead}
                  deleteNotification={deleteNotification}
                  onNavigate={(tab) => { if (tab) setActiveTab(tab); setShowNotifications(false); }}
                  onToast={showToast}
                  onNotificationsUpdated={(updater) => setNotifications(updater)}
                  defaultTargetPhone={notifTargetPhone}
                  onChangeTargetPhone={updateNotifTargetPhone}
                />
              )}
            </div>

            {/* PROFILE MENU DROPDOWN */}
            <div className="relative" ref={profileRef}>
              <button
                onClick={() => setShowProfileMenu(!showProfileMenu)}
                aria-expanded={showProfileMenu}
                className="flex items-center gap-2 p-1 sm:pl-2 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl hover:bg-[#DCE2D5]/50 transition"
              >
                <span className="sr-only">Account menu</span>
                <div className="text-left hidden sm:block">
                  <div className="text-[11px] font-bold text-[#252525] leading-tight">
                    {currentUser?.name || "Adhayan Dam"}
                  </div>
                  <div className="text-[9px] font-semibold text-[#646E62]">
                    {parcels.length > 0 ? currentParcel.shortName : t("no_parcel_added", "No Parcel Added")}
                  </div>
                </div>
                <div className="w-7 h-7 rounded-lg bg-[#5E7F47] text-white flex items-center justify-center text-xs font-extrabold shadow-xs overflow-hidden">
                  {currentUser?.photo_url ? (
                    <img src={currentUser.photo_url} alt={currentUser.name || "User"} referrerPolicy="no-referrer" className="w-full h-full object-cover" />
                  ) : (
                    currentUser?.name ? currentUser.name.split(" ").map(w => w[0]).join("").slice(0, 2) : "RP"
                  )}
                </div>
              </button>

              {/* Profile Dropdown */}
              {showProfileMenu && (
                <div className="fixed right-3 top-16 sm:top-auto sm:right-0 sm:absolute sm:mt-2 w-64 max-w-[calc(100vw-24px)] bg-white border border-[#DCE2D5] rounded-2xl shadow-xl z-50 p-2 overflow-hidden animate-in fade-in duration-150 text-xs">
                  <div className="p-2.5 border-b border-[#DCE2D5] bg-[#F3F5F0] rounded-xl mb-1">
                    <div className="font-extrabold text-[#252525]">{currentUser?.name || "Adhayan Dam"}</div>
                    <div className="text-[10px] text-[#646E62] truncate">
                      {currentUser?.email ? currentUser.email : (currentUser?.phone ? `+91 ${currentUser.phone}` : "+91 9382657200")}
                    </div>
                    <span className="inline-block mt-1 text-[9px] font-bold bg-[#5E7F47] text-white px-2 py-0.5 rounded-full">
                      {currentUser?.auth_provider === "google" ? t("auth_google_verified", "Google Verified") : (currentUser?.role || "Lead Agronomist")}
                    </span>
                  </div>

                  <div className="py-1 space-y-0.5">
                    <button
                      onClick={() => { setActiveTab("dashboard"); setShowProfileMenu(false); }}
                      className="w-full text-left px-2.5 py-1.5 rounded-lg hover:bg-[#EBF2E4] text-[#425C31] font-semibold flex items-center gap-2"
                    >
                      <AgroIcon name="dashboard" /> {t("command_dashboard", "Command Dashboard")}
                    </button>
                    <button
                      onClick={() => { setActiveTab("profile"); setShowProfileMenu(false); }}
                      className="w-full text-left px-2.5 py-1.5 rounded-lg hover:bg-[#EBF2E4] text-[#425C31] font-semibold flex items-center gap-2"
                    >
                      <AgroIcon name="user" /> {t("farm_profile", "Farm Profile & Telemetry")}
                    </button>
                    <button
                      onClick={() => { setActiveTab("auth"); setShowProfileMenu(false); }}
                      className="w-full text-left px-2.5 py-1.5 rounded-lg hover:bg-[#EBF2E4] text-[#425C31] font-semibold flex items-center gap-2"
                    >
                      <AgroIcon name="lock" /> {t("switch_account", "Switch Account / Register")}
                    </button>
                  </div>

                  <div className="pt-1 mt-1 border-t border-[#DCE2D5] space-y-0.5">
                    <button
                      onClick={handleLogout}
                      className="w-full text-left px-2.5 py-1.5 rounded-lg hover:bg-[#FDF4E7] text-[#9A6121] font-bold flex items-center gap-2"
                    >
                      <AgroIcon name="logout" /> {t("sign_out", "Sign Out")}
                    </button>
                    <button
                      onClick={() => { setShowProfileMenu(false); setShowDeleteModal(true); }}
                      className="w-full text-left px-2.5 py-1.5 rounded-lg hover:bg-[#FAF0ED] text-[#96473A] font-bold flex items-center gap-2"
                    >
                      <AgroIcon name="trash" /> {t("del_acc_btn", "Delete Account Permanently")}
                    </button>
                  </div>
                </div>
              )}
            </div>

          </div>
        </div>

        {/* TABLET / COMPACT HORIZONTAL NAV ROW (md .. lg; mobile < md uses fixed bottom bar) */}
        <div className="hidden md:flex xl:hidden px-4 py-2 bg-[#F3F5F0] border-t border-[#DCE2D5] items-center gap-2 overflow-x-auto no-scrollbar">
          {navItems.map((item) => {
            const active = activeTab === item.id;
            return (
              <button
                key={item.id}
                onClick={() => setActiveTab(item.id)}
                className={`px-2.5 py-1.5 rounded-lg text-xs font-bold shrink-0 transition flex items-center gap-1 ${
                  active
                    ? "bg-[#5E7F47] text-white shadow-xs"
                    : "text-[#646E62] hover:bg-white/60"
                }`}
              >
                <span>{item.label}</span>
              </button>
            );
          })}
        </div>
      </header>
      )}

      {/* TOAST NOTIFICATION CONTAINER */}
      {toast && (
        <div className="fixed bottom-20 md:bottom-6 left-3 right-3 sm:left-auto sm:right-6 sm:max-w-sm z-50 animate-in slide-in-from-bottom duration-200">
          <div className={`p-3.5 sm:p-4 rounded-2xl shadow-xl border flex items-center gap-3 text-xs font-semibold ${
            toast.type === "error"
              ? "bg-[#FAF0ED] text-[#96473A] border-[#E8C4BE]"
              : toast.type === "info"
              ? "bg-[#FDF4E7] text-[#9A6121] border-[#E8CCA4]"
              : "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6]"
          }`}>
            <span className="shrink-0">
              <AgroIcon name={toast.type === "error" ? "alert" : toast.type === "info" ? "info" : "check"} className="w-4 h-4" />
            </span>
            <div className="min-w-0 flex-1">
              <div className="font-extrabold text-[#252525] truncate">{toast.title}</div>
              {toast.message && <div className="text-[11px] text-[#3E4F47] break-words">{toast.message}</div>}
            </div>
            <button
              onClick={() => setToast(null)}
              className="ml-2 text-[#646E62] hover:text-[#252525] text-sm font-bold shrink-0"
            >
              ×
            </button>
          </div>
        </div>
      )}

      {/* 2. MAIN VIEWPORT AREA — FULL WIDTH, EXPANSIVE WHITESPACE */}
      <main id="main-content" tabIndex={-1} className={(isAuthScreen || needsOnboarding) ? "flex-1 flex flex-col w-full" : "flex-1 px-3 py-4 pb-24 sm:p-6 md:pb-8 space-y-4 sm:space-y-6 max-w-[1600px] w-full mx-auto focus:outline-none"}>
        {!isAuthScreen && needsOnboarding && (
          <OnboardingView
            lang={lang}
            onSetLang={handleSetLang}
            currentUser={currentUser}
            onToast={showToast}
            onLogout={handleLogout}
            onDeleteRequest={() => setShowDeleteModal(true)}
            onComplete={async (updatedUser) => {
              setCurrentUser(updatedUser);
              try { localStorage.setItem("agrovision_user", JSON.stringify(updatedUser)); } catch (e) {}
              await refreshUserWorkspaceData(updatedUser);
              setActiveTab("dashboard");
            }}
          />
        )}
        {!isAuthScreen && !needsOnboarding && activeTab === "dashboard" && (
          <DashboardView
            lang={lang}
            parcel={currentParcel}
            parcels={parcels}
            currentParcelId={currentParcelId}
            onSelectParcel={(id) => setCurrentParcelId(id)}
            onOpenParcelModal={(mode, parcelObj = null) => setParcelModal({ mode, parcel: parcelObj })}
            onDeleteParcel={handleDeleteParcel}
            deletingParcelId={deletingParcelId}
            reports={reports}
            onOpenReport={(rep) => setSelectedReport(rep)}
            onNavigate={(tab) => setActiveTab(tab)}
            currentUser={currentUser}
            liveForecast={liveForecast}
            dailyPrediction={dailyPrediction}
            onRefreshDaily={() => setTelemetryTick((n) => n + 1)}
            onToast={showToast}
            tourActive={showTourModal}
          />
        )}
        {!isAuthScreen && !needsOnboarding && activeTab === "diagnosis" && (
          <DiagnosisView
            lang={lang}
            parcel={currentParcel}
            currentUser={currentUser}
            onNavigate={(tab) => setActiveTab(tab)}
            onToast={showToast}
            onNewReport={(rep) => setReports(prev => [rep, ...prev])}
            notifTargetPhone={notifTargetPhone}
            onChangeNotifTargetPhone={updateNotifTargetPhone}
          />
        )}
        {!isAuthScreen && !needsOnboarding && activeTab === "geospatial" && (
          <GeospatialView
            lang={lang}
            parcel={currentParcel}
            parcels={parcels}
            onNavigate={(tab) => setActiveTab(tab)}
          />
        )}
        {!isAuthScreen && !needsOnboarding && activeTab === "analytics" && (
          <AnalyticsView
            lang={lang}
            parcel={currentParcel}
            liveForecast={liveForecast}
            dailyPrediction={dailyPrediction}
            onDailyPredictionUpdated={(p) => setDailyPrediction(p)}
            onNavigate={(tab) => setActiveTab(tab)}
          />
        )}
        {!isAuthScreen && !needsOnboarding && activeTab === "advisory" && (
          <AdvisoryView
            lang={lang}
            parcel={currentParcel}
            parcels={parcels}
            onSelectParcel={(id) => setCurrentParcelId(id)}
            onOpenParcelModal={(mode, parcelObj = null) => setParcelModal({ mode, parcel: parcelObj })}
            onNavigate={(tab) => setActiveTab(tab)}
          />
        )}
        {!isAuthScreen && !needsOnboarding && activeTab === "assistant" && (
          <AssistantView
            lang={lang}
            parcel={currentParcel}
            currentUser={currentUser}
          />
        )}
        {!isAuthScreen && !needsOnboarding && activeTab === "overview" && (
          <OverviewView
            lang={lang}
            onNavigate={(tab) => setActiveTab(tab)}
          />
        )}
        {!isAuthScreen && !needsOnboarding && activeTab === "profile" && (
          <ProfileView
            lang={lang}
            parcel={currentParcel}
            parcels={parcels}
            currentParcelId={currentParcelId}
            onSelectParcel={(id) => {
              setCurrentParcelId(id);
              const picked = parcels.find((p) => p.id === id);
              if (picked) {
                showToast(
                  t("parcel_switched", "Active Parcel Switched"),
                  `${picked.name} (${picked.crop})`
                );
              }
            }}
            reports={reports}
            currentUser={currentUser}
            onOpenParcelModal={(mode, parcelObj = null) => setParcelModal({ mode, parcel: parcelObj })}
            onDeleteParcel={handleDeleteParcel}
            deletingParcelId={deletingParcelId}
            onDeleteAccountRequest={() => setShowDeleteModal(true)}
            onTelemetryUpdated={() => setTelemetryTick((n) => n + 1)}
            onToast={showToast}
            onNavigate={(tab) => setActiveTab(tab)}
            themePref={themePref}
            layoutPref={layoutPref}
            onUpdatePreferences={updateSyncedPreferences}
            onReplayTour={() => setShowTourModal(true)}
            onRefreshWorkspace={() => refreshUserWorkspaceData(currentUser)}
          />
        )}
        {Boolean(lockedAccountInfo) && (
          <LockedAccountView
            lockInfo={lockedAccountInfo}
            lang={lang}
            onSetLang={handleSetLang}
            onBackToLogin={() => {
              setLockedAccountInfo(null);
              setCurrentUser(null);
              setActiveTab("auth");
            }}
          />
        )}
        {!lockedAccountInfo && isAuthScreen && (
          <AuthView
            lang={lang}
            onSetLang={handleSetLang}
            currentUser={currentUser}
            onAccountLocked={handleAccountLocked}
            onLogin={(user) => {
              setLockedAccountInfo(null);
              setCurrentUser(user);
              try {
                localStorage.setItem("agrovision_user", JSON.stringify(user));
                localStorage.removeItem("agrovision_signed_out");
              } catch (e) {}
              showToast(
                lang === "hi" ? "एग्रोविज़न में स्वागत है" : lang === "pa" ? "ਐਗਰੋਵਿਜ਼ਨ ਵਿੱਚ ਜੀ ਆਇਆਂ ਨੂੰ" : "Welcome to AGROVISION",
                `${user.name || "Farmer"}`,
                "success"
              );
              setActiveTab("dashboard");
            }}
            onLogout={handleLogout}
            onNavigate={(tab) => setActiveTab(tab)}
          />
        )}
      </main>

      {/* MOBILE BOTTOM NAVIGATION BAR (< md screens) */}
      {!isAuthScreen && !needsOnboarding && (
        <nav
          aria-label="Mobile navigation"
          className="md:hidden fixed bottom-0 inset-x-0 z-40 bg-[#FFFDF4]/95 backdrop-blur-md border-t border-[#D5D8B3] px-1.5 py-1.5 shadow-[0_-4px_18px_rgba(37,37,37,0.07)]"
        >
          <div className="grid grid-cols-6 gap-0.5 max-w-md mx-auto">
            {navItems.map((item) => {
              const active = activeTab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  aria-current={active ? "page" : undefined}
                  onClick={() => setActiveTab(item.id)}
                  className={`flex flex-col items-center justify-center py-1 px-0.5 rounded-xl transition ${
                    active
                      ? "text-[#425C31]"
                      : "text-[#646E62] hover:text-[#252525]"
                  }`}
                >
                  <span
                    className={`w-9 h-7 rounded-full flex items-center justify-center transition ${
                      active ? "bg-[#EBF0D9] shadow-xs border border-[#B8CFA6]/60" : ""
                    }`}
                  >
                    <svg className="w-4 h-4 shrink-0" aria-hidden="true" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={active ? "2.2" : "1.8"} d={item.icon} />
                    </svg>
                  </span>
                  <span className={`text-[9.5px] leading-tight mt-0.5 truncate max-w-full ${active ? "font-extrabold" : "font-semibold"}`}>
                    {item.shortLabel || item.label}
                  </span>
                </button>
              );
            })}
          </div>
        </nav>
      )}

      {selectedReport && (
        <ReportDetailModal
          report={selectedReport}
          parcel={currentParcel}
          currentUser={currentUser}
          lang={lang}
          onClose={() => setSelectedReport(null)}
          onNewScan={() => { setSelectedReport(null); setActiveTab("diagnosis"); }}
          onToast={showToast}
          notifTargetPhone={notifTargetPhone}
          onChangeNotifTargetPhone={updateNotifTargetPhone}
        />
      )}

      {parcelModal && currentUser && (
        <ParcelFormModal
          mode={parcelModal.mode}
          initialParcel={parcelModal.parcel}
          currentUser={currentUser}
          lang={lang}
          onClose={() => setParcelModal(null)}
          onSaved={async () => {
            setParcelModal(null);
            await refreshUserWorkspaceData(currentUser);
          }}
          onDelete={handleDeleteParcel}
          onToast={showToast}
        />
      )}

      {showDeleteModal && (
        <DeleteAccountModal
          currentUser={currentUser}
          deleting={deletingAccount}
          lang={lang}
          onCancel={() => setShowDeleteModal(false)}
          onConfirmDelete={handleDeleteAccount}
        />
      )}

      <GlobalSearchModal
        open={showSearchModal}
        lang={lang}
        plantedCrops={parcels.map((p) => p.crop).filter(Boolean)}
        onClose={() => setShowSearchModal(false)}
        onNavigate={(tab) => setActiveTab(tab)}
        onSelectParcel={(id) => setCurrentParcelId(id)}
        onToast={showToast}
      />

      <OnboardingTourModal
        open={showTourModal}
        lang={lang}
        activeTab={activeTab}
        searchOpen={showSearchModal}
        onCloseSearch={() => setShowSearchModal(false)}
        onNavigate={(tab) => setActiveTab(tab)}
        onSetLang={(nextLang) => updateSyncedPreferences({ language: nextLang })}
        onTriggerTourDemo={(actionId) => {
          if (actionId === "open_search") setShowSearchModal(true);
          else if (actionId === "play_briefing") document.querySelector('[data-tour="dash-voice-btn"]')?.click();
          else if (actionId === "focus_sgi") document.querySelector('[data-tour="dash-sgi-btn"]')?.click();
          else if (actionId === "toggle_curve") document.querySelector('[data-tour="dash-curve-toggle"]')?.click();
          else if (actionId === "diag_sample") document.querySelector('[data-tour="diag-sample-first"]')?.click();
          else if (actionId === "open_first_report") document.querySelector('[data-tour="dash-view-report"]')?.click();
          else if (actionId === "geo_satellite") document.querySelector('[data-tour="geo-satellite-btn"]')?.click();
          else if (actionId === "analytics_sync") document.querySelector('[data-tour="analytics-sync-btn"]')?.click();
          else if (actionId === "mandi_refresh") document.querySelector('[data-tour="mandi-refresh-btn"]')?.click();
          else if (actionId === "advisory_crop") document.querySelector('[data-tour="advisory-mycrop"]')?.click();
          else if (actionId === "assistant_starter") document.querySelector('[data-tour="assistant-starter-first"]')?.click();
          else if (actionId === "profile_manage") document.querySelector('[data-tour="profile-manage-btn"]')?.click();
        }}
        onSkip={() => {
          setShowTourModal(false);
          if (currentUser?.farmer_id) {
            try { localStorage.setItem(`agro_tour_seen_${currentUser.farmer_id}`, "1"); } catch (e) {}
          }
          updateSyncedPreferences({ tutorial_completed: true });
        }}
        onComplete={() => {
          setShowTourModal(false);
          if (currentUser?.farmer_id) {
            try { localStorage.setItem(`agro_tour_seen_${currentUser.farmer_id}`, "1"); } catch (e) {}
          }
          updateSyncedPreferences({ tutorial_completed: true });
          showToast(
            agroTr(lang, "Tour Complete", "टूर पूरा हुआ", "ਟੂਰ ਪੂਰਾ ਹੋਇਆ"),
            agroTr(lang, "You can replay this guide anytime from '?' or Profile.", "आप ऊपर '?' या प्रोफ़ाइल से इसे कभी भी दोबारा देख सकते हैं।", "ਤੁਸੀਂ '?' ਜਾਂ ਪ੍ਰੋਫਾਈਲ ਤੋਂ ਇਹ ਗਾਈਡ ਕਦੇ ਵੀ ਦੁਬਾਰਾ ਵੇਖ ਸਕਦੇ ਹੋ।")
          );
        }}
      />
    </div>
  );
}

// =========================================================================
// 3. MASTER DASHBOARD VIEW (TeamHub Reference Structure)
// =========================================================================
function DashboardView({ parcel, parcels, currentParcelId, onSelectParcel, onOpenParcelModal, onDeleteParcel, deletingParcelId, reports, onOpenReport, onNavigate, currentUser, liveForecast, dailyPrediction, onRefreshDaily, onToast, lang, tourActive = false }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));
  const [curveMode, setCurveMode] = useState("diurnal");
  const [hoveredCurveIdx, setHoveredCurveIdx] = useState(null);
  const [clockTick, setClockTick] = useState(() => Date.now());

  useEffect(() => {
    const id = setInterval(() => setClockTick(Date.now()), 30000);
    return () => clearInterval(id);
  }, []);

  useEffect(() => {
    setHoveredCurveIdx(null);
  }, [curveMode, currentParcelId]);

  const now = new Date(clockTick);
  const nowClockStr = `${String(now.getHours()).padStart(2, "0")}:${String(now.getMinutes()).padStart(2, "0")}`;
  const todayIso = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}-${String(now.getDate()).padStart(2, "0")}`;
  const livePhen = dailyPrediction?.phenology || calcPhenologyProgress(parcel.rawSowingDate || parcel.sowingDate, parcel.crop);
  const effectiveStage = livePhen?.stage_display || livePhen?.stageDisplay || parcel.stage;
  const effectivePhenPct = livePhen?.season_pct ?? livePhen?.pct ?? parcel.phenologyPct ?? 35;
  const effectiveSowing = livePhen?.sowing_label || livePhen?.sowingLabel || parcel.sowingDate;
  const effectiveHarvest = livePhen?.harvest_estimate || livePhen?.harvestLabel || parcel.harvestEstimate;

  const predCur = dailyPrediction?.current_prediction;
  const tempStr = predCur?.ambient_temp_c != null ? `${predCur.ambient_temp_c}°C` : (liveForecast?.temperature != null ? `${liveForecast.temperature}°C` : parcel.temp);
  const humStr = predCur?.relative_humidity_pct != null ? `${predCur.relative_humidity_pct}%` : (liveForecast?.humidity != null ? `${liveForecast.humidity}%` : parcel.humidity);
  const windStr = predCur?.wind_speed_kmh != null ? `${predCur.wind_speed_kmh} km/h` : (liveForecast?.wind_speed_kmh != null ? `${liveForecast.wind_speed_kmh} km/h` : parcel.wind);
  const rainStr = predCur?.rainfall_mm != null ? `${predCur.rainfall_mm} mm` : (liveForecast?.rainfall != null ? `${liveForecast.rainfall} mm` : "0.0 mm");
  const moistureVal = predCur?.soil_moisture_pct != null ? predCur.soil_moisture_pct : (liveForecast?.soil_moisture_est != null ? liveForecast.soil_moisture_est : parcel.soil_moisture);
  const healthIndex = predCur?.canopy_health != null ? predCur.canopy_health : (parcel.healthIndex || 88);
  const sgiNum = predCur?.sporulation_index != null ? predCur.sporulation_index : (liveForecast?.sgi != null ? liveForecast.sgi : (parseFloat(parcel.sgi) || 4.2));
  const sgiStr = `${sgiNum} SGI`;
  const sprayVerdict = predCur?.spray_window || liveForecast?.spray_window || parcel.sprayWindow;
  const canSpray = predCur ? Boolean(predCur.can_spray) : (liveForecast ? Boolean(liveForecast.can_spray) : true);
  const riskLabelSgi = sgiNum >= 7 ? "Elevated Sporulation Risk" : sgiNum >= 4.2 ? "Moderate Incubation Risk" : "Low Pre-Symptomatic Risk";
  const hasHardwareProbe = Boolean(liveForecast?.sensor_node);
  const weatherSourceBadge = hasHardwareProbe
    ? `Probe ${liveForecast.sensor_node.device_code}`
    : (dailyPrediction?.live || liveForecast?.live ? `Live • ${dailyPrediction?.as_of_date || todayIso}` : `Daily Sync • ${dailyPrediction?.as_of_date || todayIso}`);

  const baseRawDiurnal = (dailyPrediction?.diurnal_curve && dailyPrediction.diurnal_curve.length >= 5)
    ? dailyPrediction.diurnal_curve
    : (liveForecast?.diurnal_curve && liveForecast.diurnal_curve.length >= 5)
    ? liveForecast.diurnal_curve
    : [
        { hour: 0, label: "00:00 (Midnight)", transpiration_pct: Math.round(64 + ((now.getDate() % 4) - 1)), temp_c: (parcel.tempNum || 24) - 3.8 },
        { hour: 4, label: "04:00 (Dew)", transpiration_pct: Math.round(60 + ((now.getDate() % 5) - 2)), temp_c: (parcel.tempNum || 24) - 4 },
        { hour: 8, label: "08:00 (Spray)", transpiration_pct: Math.round(83 + ((now.getDate() % 4) - 1)), temp_c: (parcel.tempNum || 24) - 1 },
        { hour: 12, label: "12:00 (Peak)", transpiration_pct: Math.round(88 + ((now.getDate() % 5) - 2)), temp_c: (parcel.tempNum || 24) + 3 },
        { hour: 16, label: "16:00 (Assimil.)", transpiration_pct: Math.round(80 + ((now.getDate() % 4) - 1)), temp_c: (parcel.tempNum || 24) + 1 },
        { hour: 20, label: "20:00 (Rest)", transpiration_pct: Math.round(69 + ((now.getDate() % 4) - 1)), temp_c: (parcel.tempNum || 24) - 2 },
      ];
  const hasMidnightSlot = baseRawDiurnal.some((pt) => Number(pt?.hour) === 0 || String(pt?.label || "").startsWith("00:"));
  const rawDiurnal = hasMidnightSlot
    ? baseRawDiurnal
    : (() => {
        const first04 = baseRawDiurnal[0];
        const last20 = baseRawDiurnal[baseRawDiurnal.length - 1];
        const nightTemp = (first04?.temp_c != null && last20?.temp_c != null)
          ? Number(((Number(first04.temp_c) + Number(last20.temp_c)) / 2).toFixed(1))
          : Number(((parcel.tempNum || 24) - 3.5).toFixed(1));
        const nightRh = (first04?.humidity_pct != null && last20?.humidity_pct != null)
          ? Number(((Number(first04.humidity_pct) + Number(last20.humidity_pct)) / 2).toFixed(1))
          : Number(Math.min(94, (parseFloat(humStr) || 72) + 8).toFixed(1));
        const nightTransp = (first04?.transpiration_pct != null && last20?.transpiration_pct != null)
          ? Number(((Number(first04.transpiration_pct) + Number(last20.transpiration_pct)) / 2).toFixed(1))
          : Math.round(64 + ((now.getDate() % 4) - 1));
        return [
          {
            hour: 0,
            label: "00:00 (Midnight)",
            transpiration_pct: nightTransp,
            temp_c: nightTemp,
            humidity_pct: nightRh,
          },
          ...baseRawDiurnal,
        ];
      })();
  const trackedHistoryPts = (Array.isArray(dailyPrediction?.history_series) && dailyPrediction.history_series.length >= 3)
    ? dailyPrediction.history_series.slice(-7).map((h) => ({
        label: h.short_day === "Today" ? "Today" : (h.day_label || h.date).slice(0, 6),
        transpiration_pct: Number(h.canopy_health || 85),
        temp_c: Number(h.temp_c || 24),
        sgi: Number(h.sgi || 0),
        isToday: h.short_day === "Today",
      }))
    : rawDiurnal;
  const diurnalPoints = curveMode === "7day" ? trackedHistoryPts : rawDiurnal;
  const numericVals = diurnalPoints.map((pt) => Number(pt.transpiration_pct || 75));
  const rawMaxVal = Math.max(...numericVals, 85);
  const rawMinVal = Math.min(...numericVals, 65);
  const axisMax = Math.min(100, Math.ceil(rawMaxVal + 2));
  const axisMin = Math.max(30, Math.floor(rawMinVal - 4));
  const axisMid = Math.round((axisMax + axisMin) / 2);
  const axisSpan = Math.max(8, axisMax - axisMin);
  const peakIdx = numericVals.indexOf(Math.max(...numericVals));

  // Pin primary blob strictly to the current local time (in diurnal mode) or Today (in 7-day mode)
  const pinnedIdx = (() => {
    if (!diurnalPoints.length) return 0;
    if (curveMode === "7day") {
      const todayI = diurnalPoints.findIndex((pt) => pt?.isToday || String(pt?.label || "").toLowerCase() === "today");
      return todayI >= 0 ? todayI : diurnalPoints.length - 1;
    }
    const nowDec = now.getHours() + now.getMinutes() / 60;
    let bestI = 0;
    let bestDist = Infinity;
    diurnalPoints.forEach((pt, idx) => {
      let slotH = pt?.hour != null ? Number(pt.hour) : NaN;
      if (!Number.isFinite(slotH)) {
        const m = String(pt?.label || "").match(/^(\d{1,2})/);
        slotH = m ? parseInt(m[1], 10) : idx * 4;
      }
      const normH = ((slotH % 24) + 24) % 24;
      const diff = Math.abs(nowDec - normH);
      const circDist = Math.min(diff, 24 - diff);
      if (circDist < bestDist) {
        bestDist = circDist;
        bestI = idx;
      }
    });
    return bestI;
  })();
  const peakPhoto = Math.max(...numericVals).toFixed(1);

  const svgCoords = diurnalPoints.map((pt, idx) => {
    const x = 14 + idx * (372 / Math.max(1, diurnalPoints.length - 1));
    const valNum = Number(pt.transpiration_pct || 75);
    const norm = Math.max(0, Math.min(1, (valNum - axisMin) / axisSpan));
    const y = 84 - norm * 68;
    const rawLbl = String(pt.label || "");
    const shortSlot = rawLbl.includes(":") ? `${rawLbl.slice(0, 2)}h` : rawLbl.slice(0, 6);
    return {
      x,
      y,
      label: rawLbl,
      shortSlot,
      val: valNum,
      temp: pt.temp_c != null ? Number(pt.temp_c).toFixed(1) : (parseFloat(tempStr) || 24.0).toFixed(1),
    };
  });

  // Smooth Catmull-Rom cubic Bezier SVG path matching the mobile curve styling
  const buildSmoothLine = (pts) => {
    if (!pts || pts.length === 0) return "";
    if (pts.length === 1) return `M${pts[0].x.toFixed(1)},${pts[0].y.toFixed(1)}`;
    let d = `M${pts[0].x.toFixed(1)},${pts[0].y.toFixed(1)}`;
    for (let i = 0; i < pts.length - 1; i++) {
      const p0 = pts[Math.max(0, i - 1)];
      const p1 = pts[i];
      const p2 = pts[i + 1];
      const p3 = pts[Math.min(pts.length - 1, i + 2)];
      const cp1x = p1.x + (p2.x - p0.x) / 6;
      const cp1y = Math.max(6, Math.min(92, p1.y + (p2.y - p0.y) / 6));
      const cp2x = p2.x - (p3.x - p1.x) / 6;
      const cp2y = Math.max(6, Math.min(92, p2.y - (p3.y - p1.y) / 6));
      d += ` C${cp1x.toFixed(1)},${cp1y.toFixed(1)} ${cp2x.toFixed(1)},${cp2y.toFixed(1)} ${p2.x.toFixed(1)},${p2.y.toFixed(1)}`;
    }
    return d;
  };
  const linePath = buildSmoothLine(svgCoords);
  const lastCoord = svgCoords[svgCoords.length - 1] || { x: 386, y: 80 };
  const firstCoord = svgCoords[0] || { x: 14, y: 80 };
  const areaPath = svgCoords.length ? `${linePath} L${lastCoord.x.toFixed(1)},94 L${firstCoord.x.toFixed(1)},94 Z` : "";
  const pinnedCoord = svgCoords[pinnedIdx] || svgCoords[0];
  const hoveredCoord = (hoveredCurveIdx != null && hoveredCurveIdx >= 0 && hoveredCurveIdx < svgCoords.length)
    ? svgCoords[hoveredCurveIdx]
    : null;
  const showHoverBand = Boolean(hoveredCoord && hoveredCurveIdx !== pinnedIdx);
  const colStep = 372 / Math.max(1, svgCoords.length - 1);
  const hoverBandW = Math.min(62, Math.max(42, colStep * 0.78));
  const hoverBandX = hoveredCoord ? Math.max(2, Math.min(398 - hoverBandW, hoveredCoord.x - hoverBandW / 2)) : 0;

  // Dynamic 7-Day Trailing Nutrient Uptake series ending on Today
  const nutrientSeries = (Array.isArray(dailyPrediction?.nutrient_uptake_7d) && dailyPrediction.nutrient_uptake_7d.length > 0)
    ? dailyPrediction.nutrient_uptake_7d.slice(-7).map((d, idx, arr) => {
        const isLast = idx === arr.length - 1;
        const parsedDay = (d.short_day && d.short_day !== "Today")
          ? d.short_day
          : (d.day_label ? String(d.day_label).split(" ")[0] : String(d.date || "").slice(8));
        return {
          day: isLast ? "Today" : parsedDay,
          val: Number(d.n_uptake_kg_ha || parcel.n || 74.2),
          date: d.day_label || d.date,
          isToday: isLast,
        };
      })
    : Array.from({ length: 7 }, (_, i) => {
        const dt = new Date(now.getTime() - (6 - i) * 86400000);
        const dayRatio = 0.86 + 0.14 * Math.sin(((effectivePhenPct + i * 2) / 100) * Math.PI);
        const val = Math.round((Number(parcel.idealN || 80) * dayRatio + ((dt.getDate() + i) % 5) - 2) * 10) / 10;
        return {
          day: i === 6 ? "Today" : dt.toLocaleDateString("en-IN", { weekday: "short" }).slice(0, 2),
          val,
          date: dt.toLocaleDateString("en-IN", { day: "2-digit", month: "short" }),
          isToday: i === 6,
        };
      });
  const currentNitrogenUptake = nutrientSeries[nutrientSeries.length - 1]?.val ?? (Number(parcel.n) || 74.2);
  const maxNutrientBar = Math.max(100, parcel.idealN || 90, ...nutrientSeries.map((b) => b.val));

  const calYear = now.getFullYear();
  const calMonthIdx = now.getMonth();
  const calMonthLabel = now.toLocaleDateString(lang === "hi" ? "hi-IN" : lang === "pa" ? "pa-IN" : "en-IN", { month: "long", year: "numeric" });
  const daysInMonth = new Date(calYear, calMonthIdx + 1, 0).getDate();
  const firstDayOffset = new Date(calYear, calMonthIdx, 1).getDay();
  const todayDayNum = now.getDate();
  const forecastSprayDays = new Set();
  if (liveForecast?.daily_forecast) {
    liveForecast.daily_forecast.forEach((d) => {
      if (d.can_spray && d.date) {
        const parsed = new Date(d.date + "T00:00:00");
        if (parsed.getMonth() === calMonthIdx && parsed.getFullYear() === calYear) {
          forecastSprayDays.add(parsed.getDate());
        }
      }
    });
  }
  if (forecastSprayDays.size === 0) {
    [todayDayNum, Math.min(daysInMonth, todayDayNum + 3), Math.min(daysInMonth, todayDayNum + 7)].forEach((d) => forecastSprayDays.add(d));
  }

  // Voice Briefing Playback via free /api/voice/tts with SpeechSynthesis fallback
  const handlePlayVoiceBriefing = () => {
    const farmerGreeting = currentUser?.name || "Farmer";
    const text = lang === "hi"
      ? `नमस्ते ${farmerGreeting}। ${parcel.name} में आपकी ${parcel.crop} की फसल ${effectiveStage} अवस्था में है। तापमान ${tempStr}, नमी ${humStr} और मिट्टी की नमी ${moistureVal} प्रतिशत है। सलाह: ${sprayVerdict}।`
      : lang === "pa"
      ? `ਸਤਿ ਸ੍ਰੀ ਅਕਾਲ ${farmerGreeting}। ${parcel.name} ਵਿੱਚ ਤੁਹਾਡੀ ${parcel.crop} ਦੀ ਫ਼ਸਲ ${effectiveStage} ਅਵਸਥਾ ਵਿੱਚ ਹੈ। ਤਾਪਮਾਨ ${tempStr}, ਨਮੀ ${humStr} ਅਤੇ ਮਿੱਟੀ ਦੀ ਨਮੀ ${moistureVal} ਪ੍ਰਤੀਸ਼ਤ ਹੈ।`
      : `Namaste ${farmerGreeting}. Daily briefing for ${parcel.name}. Crop is ${parcel.crop} at ${effectiveStage}. Ambient temperature is ${tempStr} with ${humStr} humidity and wind ${windStr}. Sporulation index is ${sgiStr}. Spray window: ${sprayVerdict}.`;
    speakAgroText(text, lang);
    if (onToast) onToast("Voice Briefing Playing", `Reading live briefing for ${parcel.shortName}...`);
  };

  const hasRegisteredParcels = Array.isArray(parcels) && parcels.length > 0;
  const regionalTempStr = liveForecast?.temperature != null ? `${liveForecast.temperature}°C` : "--";
  const regionalHumStr = liveForecast?.humidity != null ? `${liveForecast.humidity}%` : "--";
  const regionalWindStr = liveForecast?.wind_speed_kmh != null ? `${liveForecast.wind_speed_kmh} km/h` : "--";
  const regionalRainStr = liveForecast?.rainfall != null ? `${liveForecast.rainfall} mm` : "--";

  return (
    <div className="space-y-6">
      
      {/* ACTIVE PARCEL SUMMARY & QUICK ACTIONS BAR */}
      <div data-tour="dash-parcel-bar" className="flex flex-col md:flex-row md:items-center md:justify-between gap-3 bg-white px-4 py-3 rounded-2xl border border-[#DCE2D5] shadow-xs">
        <div className="flex items-center gap-2.5 min-w-0 flex-1">
          <span className="text-[11px] font-extrabold text-[#646E62] uppercase tracking-wider shrink-0">
            {t("active_parcel", "Active Parcel")}:
          </span>
          {hasRegisteredParcels ? (
            <div className="flex items-center gap-2 min-w-0 flex-wrap sm:flex-nowrap">
              <span className="text-sm font-extrabold text-[#252525] truncate">
                {parcel?.name || parcel?.shortName || "Primary Farm"}
              </span>
              <span className="inline-flex items-center justify-center px-2.5 py-1 rounded-lg bg-[#EBF2E4] border border-[#B8CFA6] text-[11px] font-bold text-[#425C31] shrink-0 leading-none">
                {parcel?.crop || "Wheat"}
              </span>
              {parcel?.block && (
                <span className="hidden md:inline text-xs text-[#646E62] truncate">
                  · {parcel.block}
                </span>
              )}
            </div>
          ) : (
            <div className="flex items-center gap-2 min-w-0 flex-wrap sm:flex-nowrap">
              <span className="text-sm font-extrabold text-[#252525] truncate">
                {t("no_parcel_added", "No Farm Parcel Added")}
              </span>
              <span className="inline-flex items-center justify-center px-2.5 py-1 rounded-lg bg-[#FDF4E7] border border-[#E8CCA4] text-[11px] font-bold text-[#9A6121] shrink-0 leading-none">
                0 {t("parcels_count", "Parcels")}
              </span>
            </div>
          )}
        </div>

        <div className="shrink-0 md:ml-auto w-full md:w-auto">
          <ClickSpark sparkColor="#5E7F47" sparkRadius={14} sparkSize={6} sparkCount={6}>
            <div className="grid grid-cols-1 xs:grid-cols-2 sm:flex sm:items-center sm:justify-end gap-2 w-full md:w-auto">
              {hasRegisteredParcels ? (
                <button
                  data-tour="dash-voice-btn"
                  onClick={handlePlayVoiceBriefing}
                  className="th-btn-secondary text-xs px-3.5 py-2 sm:py-1.5 rounded-xl font-bold flex items-center justify-center gap-1.5 shadow-xs whitespace-nowrap"
                  title="Listen to today's agronomic advisory read aloud"
                >
                  <AgroIcon name="volume" />
                  <span>{t("daily_voice_briefing", "Daily Voice Briefing")}</span>
                </button>
              ) : (
                onOpenParcelModal && (
                  <button
                    onClick={() => onOpenParcelModal("add")}
                    className="th-btn-secondary text-xs px-3.5 py-2 sm:py-1.5 rounded-xl font-bold flex items-center justify-center gap-1.5 shadow-xs whitespace-nowrap"
                  >
                    <span>+ {t("add_parcel_btn", "Add Farm Parcel")}</span>
                  </button>
                )
              )}
              <Magnet padding={8} magnetStrength={2}>
                <button
                  onClick={() => onNavigate("diagnosis")}
                  className="th-btn-primary w-full sm:w-auto text-xs px-3.5 py-2 sm:py-1.5 rounded-xl font-bold flex items-center justify-center gap-1.5 shadow-xs whitespace-nowrap"
                >
                  <svg className="w-3.5 h-3.5 shrink-0" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 4v16m8-8H4" />
                  </svg>
                  <span>{t("scan_specimen", "Scan Specimen")}</span>
                </button>
              </Magnet>
            </div>
          </ClickSpark>
        </div>
      </div>

      {!hasRegisteredParcels ? (
        <div className="space-y-6">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
            <div className="lg:col-span-8 space-y-5">
              <div className="th-card p-6 space-y-3 border-2 border-dashed border-[#B8CFA6] bg-[#F8FAF5]">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <h3 className="text-base font-extrabold text-[#252525]">
                      {t("add_first_parcel_title", "Add Your First Farm Parcel")}
                    </h3>
                    <p className="text-xs text-[#646E62] mt-1 max-w-2xl leading-relaxed">
                      {t("add_first_parcel_desc", "You currently have 0 registered farm parcels. Soil moisture, crop growth stage (phenology), NPK uptake, and disease sporulation (SGI) telemetry only calculate after you add your crop parcel.")}
                    </p>
                  </div>
                  {onOpenParcelModal && (
                    <button
                      onClick={() => onOpenParcelModal("add")}
                      className="th-btn-primary text-xs px-4 py-2.5 rounded-xl font-bold shrink-0"
                    >
                      + {t("add_parcel_btn", "Add Farm Parcel")}
                    </button>
                  )}
                </div>
              </div>

              <div className="th-card p-5 space-y-4">
                <div className="flex items-center justify-between border-b border-[#DCE2D5] pb-3">
                  <div>
                    <h3 className="text-sm font-extrabold text-[#252525]">{t("regional_weather_only", "Regional Live Weather")}</h3>
                    <span className="text-[11px] font-medium text-[#646E62]">
                      {(currentUser?.district || currentUser?.state || "Regional")} • Open-Meteo (No Farm Crop Telemetry Active)
                    </span>
                  </div>
                  <button
                    type="button"
                    onClick={() => onRefreshDaily && onRefreshDaily()}
                    className="agro-inline-micro text-[10px] font-bold bg-[#EBF2E4] text-[#425C31] px-2.5 py-1 rounded-full border border-[#B8CFA6] inline-flex items-center gap-1.5"
                  >
                    <span className="w-1.5 h-1.5 rounded-full bg-[#88A76E]"></span>
                    <span>{agroTr(lang, "Live Open-Meteo", "लाइव Open-Meteo", "ਲਾਈਵ Open-Meteo")}</span>
                  </button>
                </div>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-center">
                  <div className="p-3 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5]">
                    <div className="text-[10px] text-[#646E62] font-semibold">{t("temperature", "Temperature")}</div>
                    <div className="text-base font-extrabold text-[#252525] mt-0.5 tabular-nums">{regionalTempStr}</div>
                  </div>
                  <div className="p-3 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5]">
                    <div className="text-[10px] text-[#646E62] font-semibold">{t("humidity", "Humidity")}</div>
                    <div className="text-base font-extrabold text-[#252525] mt-0.5 tabular-nums">{regionalHumStr}</div>
                  </div>
                  <div className="p-3 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5]">
                    <div className="text-[10px] text-[#646E62] font-semibold">{t("wind_speed", "Wind Speed")}</div>
                    <div className="text-base font-extrabold text-[#252525] mt-0.5 tabular-nums">{regionalWindStr}</div>
                  </div>
                  <div className="p-3 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5]">
                    <div className="text-[10px] text-[#646E62] font-semibold">{t("rain_risk", "Rain Risk")}</div>
                    <div className="text-base font-extrabold text-[#5E7F47] mt-0.5 tabular-nums">{regionalRainStr}</div>
                  </div>
                </div>
              </div>
            </div>

            <div className="lg:col-span-4 space-y-5">
              <div className="th-card p-5 space-y-3">
                <span className="text-xs font-bold text-[#252525]">{t("field_actions", "Field Actions")}</span>
                <div className="space-y-2">
                  <button
                    onClick={() => onNavigate("diagnosis")}
                    className="w-full text-left p-2.5 rounded-xl bg-[#EBF2E4] border border-[#DCE2D5] hover:border-[#B8CFA6] transition text-xs flex items-center justify-between"
                  >
                    <div>
                      <div className="font-bold text-[#252525]">{t("run_vision_ai", "Run Vision AI Diagnosis")}</div>
                      <div className="text-[10px] text-[#646E62]">{t("multimodal_test", "Multimodal pathology test")}</div>
                    </div>
                    <span className="text-[#5E7F47] font-bold">→</span>
                  </button>
                  <button
                    onClick={() => onNavigate("geospatial")}
                    className="w-full text-left p-2.5 rounded-xl bg-[#EBF2E4] border border-[#DCE2D5] hover:border-[#B8CFA6] transition text-xs flex items-center justify-between"
                  >
                    <div>
                      <div className="font-bold text-[#252525]">{t("gis_farm_map", "GIS Farm Map")}</div>
                      <div className="text-[10px] text-[#646E62]">{t("regional_contagion_buffer", "Regional contagion buffer")}</div>
                    </div>
                    <span className="text-[#5E7F47] font-bold">→</span>
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>
      ) : (
        <>

      {/* ROW 1: 4 TEAMHUB-STYLE CIRCULAR PROGRESS METRIC CARDS */}
      <div data-tour="dash-kpis" className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        
        {/* Metric 1: Soil Moisture */}
        <SpotlightCard
          theme="light"
          spotlightColor="#5E7F47"
          intensity={0.14}
          borderGlow={0.45}
          proximity={80}
          className="p-4 flex items-center justify-between"
          style={{ borderRadius: "16px", padding: "1rem", boxShadow: "var(--shadow-xs)" }}
        >
          <div>
            <div className="text-xs font-bold text-[#646E62]">{t("card_mean_moisture", "Soil Moisture")}</div>
            <div className="text-2xl font-extrabold text-[#252525] mt-1 tabular-nums">
              <CountUp to={Number(moistureVal) || 0} decimals={1} suffix="%" duration={0.75} easing="easeOut" trigger="load" replayOnHover />
            </div>
            <div className="text-[10px] font-semibold text-[#5E7F47] mt-0.5">
              {parcel.statusBadge && parcel.statusBadge !== "Root-Zone Monitored"
                ? parcel.statusBadge
                : agroTr(lang, "Root-Zone Monitored", "जड़-क्षेत्र निगरानी चालू", "ਜੜ੍ਹ-ਖੇਤਰ ਨਿਗਰਾਨੀ ਚਾਲੂ")}
            </div>
          </div>
          <div className="w-14 h-14">
            <svg viewBox="0 0 36 36" className="th-circular-chart">
              <path className="th-circle-bg" d="M18 2.0845 a 15.9155 15.9155 0 0 1 0 31.831 a 15.9155 15.9155 0 0 1 0 -31.831" />
              <path
                className="th-circle-bar th-circle-bar-olive"
                strokeDasharray={`${Math.min(100, Math.round(moistureVal))}, 100`}
                d="M18 2.0845 a 15.9155 15.9155 0 0 1 0 31.831 a 15.9155 15.9155 0 0 1 0 -31.831"
              />
              <text x="18" y="20.5" className="th-circle-text tabular-nums">{Math.round(moistureVal)}%</text>
            </svg>
          </div>
        </SpotlightCard>

        {/* Metric 2: Canopy Health */}
        <SpotlightCard
          theme="light"
          spotlightColor="#5E7F47"
          intensity={0.14}
          borderGlow={0.45}
          proximity={80}
          className="p-4 flex items-center justify-between"
          style={{ borderRadius: "16px", padding: "1rem", boxShadow: "var(--shadow-xs)" }}
        >
          <div>
            <div className="text-xs font-bold text-[#646E62]">{t("card_canopy_health", "Canopy Health")}</div>
            <div className="text-2xl font-extrabold text-[#3E4F47] mt-1 tabular-nums">
              <CountUp to={healthIndex} mode="roll" duration={0.85} suffix=" / 100" trigger="load" replayOnHover />
            </div>
            <div className="text-[10px] font-semibold text-[#3E4F47] mt-0.5">
              {reports
                ? `${reports.filter((r) => (r.risk_score || 0) >= 60).length} ${agroTr(lang, "High Risk Scans", "उच्च जोखिम जांच", "ਉੱਚ ਜੋਖ਼ਮ ਜਾਂਚਾਂ")}`
                : t("active_outbreaks", "0 Active Outbreaks")}
            </div>
          </div>
          <div className="w-14 h-14">
            <svg viewBox="0 0 36 36" className="th-circular-chart">
              <path className="th-circle-bg" d="M18 2.0845 a 15.9155 15.9155 0 0 1 0 31.831 a 15.9155 15.9155 0 0 1 0 -31.831" />
              <path
                className="th-circle-bar th-circle-bar-sage"
                strokeDasharray={`${healthIndex}, 100`}
                d="M18 2.0845 a 15.9155 15.9155 0 0 1 0 31.831 a 15.9155 15.9155 0 0 1 0 -31.831"
              />
              <text x="18" y="20.5" className="th-circle-text tabular-nums">{healthIndex}%</text>
            </svg>
          </div>
        </SpotlightCard>

        {/* Metric 3: Sporulation Risk */}
        <SpotlightCard
          theme="light"
          spotlightColor="#C98842"
          intensity={0.14}
          borderGlow={0.45}
          proximity={80}
          className="p-4 flex items-center justify-between"
          style={{ borderRadius: "16px", padding: "1rem", boxShadow: "var(--shadow-xs)" }}
        >
          <div data-tour="dash-sgi-card">
            <div className="text-xs font-bold text-[#646E62] flex items-center">
              <span>{t("card_sporulation_sgi", "Sporulation SGI")}</span>
              <AgroTooltip
                tourId="dash-sgi-btn"
                term={agroTr(lang, "Sporulation Growth Index (SGI)", "स्पोरुलेशन ग्रोथ इंडेक्स (SGI)", "ਸਪੋਰੂਲੇਸ਼ਨ ਗ੍ਰੋਥ ਇੰਡੈਕਸ (SGI)")}
                description={agroTr(
                  lang,
                  "0–10 fungal spore germination risk model driven by ambient temperature, relative humidity, and leaf wetness duration.",
                  "0–10 फफूंद बीजाणु जोखिम मॉडल जो तापमान, सापेक्ष आर्द्रता और पत्ती के गीले रहने के समय से गणना होता है।",
                  "0–10 ਉੱਲੀ ਬੀਜਾਣੂ ਖ਼ਤਰਾ ਮਾਡਲ ਜੋ ਤਾਪਮਾਨ, ਨਮੀ ਅਤੇ ਪੱਤੇ ਗਿੱਲੇ ਰਹਿਣ ਦੇ ਸਮੇਂ 'ਤੇ ਆਧਾਰਿਤ ਹੈ।",
                )}
              />
            </div>
            <div className="text-2xl font-extrabold text-[#646E62] mt-1 tabular-nums">
              <CountUp to={Number(sgiNum) || 0} decimals={1} suffix=" SGI" duration={0.75} easing="easeOut" trigger="load" replayOnHover />
            </div>
            <div className="text-[10px] font-semibold text-[#B3712C] mt-0.5">{riskLabelSgi}</div>
          </div>
          <div className="w-14 h-14">
            <svg viewBox="0 0 36 36" className="th-circular-chart">
              <path className="th-circle-bg" d="M18 2.0845 a 15.9155 15.9155 0 0 1 0 31.831 a 15.9155 15.9155 0 0 1 0 -31.831" />
              <path className="th-circle-bar th-circle-bar-earth" strokeDasharray={`${Math.min(100, Math.round(sgiNum * 8))}, 100`} d="M18 2.0845 a 15.9155 15.9155 0 0 1 0 31.831 a 15.9155 15.9155 0 0 1 0 -31.831" />
              <text x="18" y="20.5" className="th-circle-text tabular-nums">{sgiNum}</text>
            </svg>
          </div>
        </SpotlightCard>

        {/* Metric 4: Spray Window */}
        <SpotlightCard
          theme="light"
          spotlightColor="#5E7F47"
          intensity={0.14}
          borderGlow={0.45}
          proximity={80}
          className="p-4 flex items-center justify-between gap-3"
          style={{ borderRadius: "16px", padding: "1rem", boxShadow: "var(--shadow-xs)" }}
        >
          <div className="min-w-0">
            <div className="text-xs font-bold text-[#646E62]">{t("card_spray_window", "Spray Window")}</div>
            <div className="text-2xl font-extrabold text-[#252525] mt-1 tabular-nums">
              <CountUp to={liveForecast?.temperature != null ? liveForecast.temperature : (parcel.tempNum || 24.5)} decimals={1} suffix="°C" duration={0.75} easing="easeOut" trigger="load" replayOnHover />
            </div>
            <div className="text-[10px] font-semibold text-[#5E7F47] mt-0.5 tabular-nums">{agroTr(lang, "Wind", "हवा", "ਹਵਾ")}: {windStr} • RH: {humStr}</div>
          </div>
          <span className={`shrink-0 inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg border text-[11px] font-bold ${
            canSpray
              ? "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6]"
              : "bg-[#FDF4E7] text-[#9A6121] border-[#E8CCA4]"
          }`}>
            <span className={`w-2 h-2 rounded-full ${canSpray ? "bg-[#5E7F47]" : "bg-[#C98842]"}`}></span>
            <span>{canSpray ? t("spray_open", "Open") : agroTr(lang, "Hold", "रोकें", "ਰੋਕੋ")}</span>
          </span>
        </SpotlightCard>
      </div>

      {/* ROW 2: MAIN TEAMHUB 3-COLUMN CONTENT GRID */}
      <div data-tour="dash-charts" className="grid grid-cols-1 lg:grid-cols-12 gap-5">
        
        {/* LEFT COLUMN (4 COLS): PROFILE + SOIL BAR CHART + NOTES */}
        <div className="lg:col-span-4 space-y-5">
          {/* Farm Hero Card */}
          <div className="th-card p-5 space-y-4 text-center">
            <div className="relative w-20 h-20 mx-auto">
              <div className="w-20 h-20 rounded-full bg-[#5E7F47] text-white flex items-center justify-center font-bold text-2xl shadow-sm border-2 border-[#88A76E] overflow-hidden">
                {currentUser?.photo_url ? (
                  <img src={currentUser.photo_url} alt={currentUser.name || "User"} referrerPolicy="no-referrer" className="w-full h-full object-cover" />
                ) : (
                  currentUser?.name ? currentUser.name.split(" ").map(w => w[0]).join("").slice(0, 2) : "RP"
                )}
              </div>
              <span className="w-4 h-4 rounded-full bg-[#88A76E] border-2 border-white absolute bottom-0 right-0"></span>
            </div>

            <div>
              <h3 className="text-base font-extrabold text-[#252525]">{currentUser?.name || "AGROVISION Farmer"}</h3>
              <p className="text-xs font-semibold text-[#646E62] mt-0.5 truncate" title={`${parcel.name} • ${parcel.block}`}>
                {parcel.name} • {parcel.block}
              </p>
              
              <div className="flex items-center justify-center gap-2 mt-2.5 flex-wrap">
                <span className="inline-flex items-center justify-center leading-none text-[10px] font-bold bg-[#EBF2E4] text-[#425C31] px-2.5 py-1.5 rounded-full border border-[#B8CFA6] tabular-nums min-h-[28px]">
                  {parcel.acreage} • {parcel.crop}
                </span>
                {onOpenParcelModal && (
                  <button
                    onClick={() => onOpenParcelModal("edit", parcel)}
                    className="agro-inline-micro min-h-[28px] text-[10px] leading-none font-bold bg-[#FDF4E7] text-[#9A6121] px-2.5 py-1.5 rounded-full border border-[#E8CCA4] hover:bg-[#DCE2D5]/60 transition inline-flex items-center justify-center gap-1"
                  >
                    <AgroIcon name="edit" className="w-3 h-3" />
                    <span>{t("parcel_edit_title", "Edit Parcel")}</span>
                  </button>
                )}
              </div>
            </div>

            {/* Farm Specification List */}
            <div className="pt-3 border-t border-[#DCE2D5] text-left text-xs space-y-2 text-[#3E4F47]">
              <div className="flex justify-between py-1 border-b border-[#F3F5F0]">
                <span className="text-[#646E62]">{t("growth_stage", "Growth Stage")}</span>
                <span className="font-bold text-[#252525]">{effectiveStage}</span>
              </div>
              <div className="flex justify-between py-1 border-b border-[#F3F5F0]">
                <span className="text-[#646E62]">{t("soil_type", "Soil Type")}</span>
                <span className="font-bold text-[#252525]">{parcel.soil}</span>
              </div>
              <div className="flex justify-between py-1 border-b border-[#F3F5F0]">
                <span className="text-[#646E62]">{t("sowing_date", "Sowing Date")}</span>
                <span className="font-bold text-[#252525] tabular-nums">{effectiveSowing}</span>
              </div>
              <div className="flex justify-between py-1">
                <span className="text-[#646E62]">{t("pathology_shield", "Pathology Shield")}</span>
                <span className="font-bold text-[#5E7F47] tabular-nums">{agroTr(lang, "100% Active", "100% सक्रिय", "100% ਚਾਲੂ")}</span>
              </div>
            </div>

            {/* Primary Profile Action */}
            <div className="pt-1">
              <button
                onClick={() => onNavigate("assistant")}
                className="w-full th-btn-secondary text-xs py-2.5 rounded-xl font-semibold flex items-center justify-center gap-1.5"
              >
                <AgroIcon name="message" className="w-3.5 h-3.5 text-[#5E7F47]" />
                <span>{t("btn_kisan_chat", "Ask Kisan AI About Parcel")}</span>
              </button>
            </div>
          </div>

          {/* 7-Day In-Situ Soil Chemistry Bar Chart */}
          <div className="th-card p-5 space-y-4">
            <div className="flex items-center justify-between border-b border-[#DCE2D5] pb-3">
              <div>
                <div className="text-xs font-bold text-[#646E62]">{t("soil_nutrient_uptake", "Soil Nutrient Uptake")}</div>
                <div className="text-xl font-extrabold text-[#252525] mt-0.5 tabular-nums">
                  <CountUp to={currentNitrogenUptake} decimals={1} suffix=" kg/ha N" duration={0.75} easing="easeOut" trigger="load" replayOnHover />
                </div>
              </div>
              <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-[#EBF2E4] text-[#425C31] border border-[#B8CFA6]">
                {t("this_week", "This Week")}
              </span>
            </div>

            {/* Refined Earth & Botanical Column Chart with Value Labels & Subtle Axis Guides */}
            <div className="relative pt-4 pb-1 px-1">
              <div className="pointer-events-none absolute inset-x-1 top-6 bottom-6 flex flex-col justify-between">
                <div className="border-t border-dashed border-[#D5D8B3]/70"></div>
                <div className="border-t border-dashed border-[#D5D8B3]/50"></div>
                <div className="border-t border-[#D5D8B3]/80"></div>
              </div>
              <div className="relative z-10 h-32 flex items-end justify-between gap-1.5 sm:gap-3 px-1">
                {nutrientSeries.map((item, idx) => {
                  const heightPct = Math.max(18, Math.min(100, Math.round((item.val / maxNutrientBar) * 100)));
                  const isOptimal = item.val >= (parcel.idealN || 80) * 0.88;
                  const barBg = item.isToday
                    ? "linear-gradient(180deg, #C98842 0%, #9E632B 100%)"
                    : isOptimal
                    ? "linear-gradient(180deg, #6E854C 0%, #4E6633 100%)"
                    : "linear-gradient(180deg, #D5AA7A 0%, #B48453 100%)";
                  return (
                    <div key={idx} className="flex-1 flex flex-col items-center justify-end h-full gap-1 group min-w-0">
                      <span
                        className={`text-[9px] sm:text-[10px] font-mono font-bold tabular-nums leading-none ${
                          item.isToday ? "text-[#9E632B]" : "text-[#646E62]"
                        }`}
                      >
                        {item.val}
                      </span>
                      <div className="w-full flex items-end justify-center h-[84px]">
                        <div
                          className={`w-4 sm:w-5 rounded-t-md rounded-b-[3px] transition-all duration-500 shadow-[inset_0_1px_0_rgba(255,255,255,0.35)] ${
                            item.isToday ? "ring-2 ring-[#C98842]/25" : ""
                          }`}
                          style={{
                            height: `${heightPct}%`,
                            background: barBg,
                          }}
                          title={`${item.date}: ${item.val} kg/ha N`}
                        ></div>
                      </div>
                      <span
                        className={`text-[10px] font-bold leading-none pt-0.5 ${
                          item.isToday ? "text-[#9E632B] underline decoration-[#C98842]/60 underline-offset-2" : "text-[#646E62]"
                        }`}
                      >
                        {item.day}
                      </span>
                    </div>
                  );
                })}
              </div>
            </div>
            <div className="flex items-center gap-3 text-[10px] font-semibold text-[#646E62]">
              <span className="inline-flex items-center gap-1"><span className="w-2 h-2 rounded-full bg-[#B98456]"></span>{agroTr(lang, "Today", "आज", "ਅੱਜ")}</span>
              <span className="inline-flex items-center gap-1"><span className="w-2 h-2 rounded-full bg-[#5E7F47]"></span>{agroTr(lang, "Optimal", "उत्तम", "ਉੱਤਮ")}</span>
              <span className="inline-flex items-center gap-1"><span className="w-2 h-2 rounded-full bg-[#CFA679]"></span>{agroTr(lang, "Moderate", "मध्यम", "ਦਰਮਿਆਨਾ")}</span>
            </div>

            <div className="pt-2 border-t border-[#DCE2D5] flex items-center justify-between text-xs text-[#3E4F47]">
              <span>{agroTr(lang, "Ideal N-P-K", "आदर्श N-P-K", "ਆਦਰਸ਼ N-P-K")}: <b>{parcel.idealN}-{parcel.idealP}-{parcel.idealK}</b></span>
              <span>{agroTr(lang, "Soil pH", "मिट्टी pH", "ਮਿੱਟੀ pH")}: <b>{parcel.ph}</b></span>
            </div>
          </div>

          {/* Crop-Specific Pathology & Field Scouting Directives Card */}
          <div className="th-card p-5 space-y-3">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold text-[#252525]">{agroTr(lang, `Field Scouting Directives (${parcel.crop})`, `खेत निरीक्षण निर्देश (${parcel.crop})`, `ਖੇਤ ਨਿਰੀਖਣ ਹਦਾਇਤਾਂ (${parcel.crop})`)}</span>
              <span className="text-[10px] font-bold bg-[#FDF4E7] text-[#9A6121] px-2 py-0.5 rounded-md border border-[#E8CCA4]">
                {sgiNum >= 6 ? agroTr(lang, "Priority 1", "प्राथमिकता 1", "ਪਹਿਲ 1") : agroTr(lang, "Active Watch", "सक्रिय निगरानी", "ਸਰਗਰਮ ਨਿਗਰਾਨੀ")}
              </span>
            </div>
            <p className="text-xs text-[#3E4F47] leading-relaxed">
              {agroTr(lang, `Primary threat for ${parcel.crop}: ${parcel.commonDisease || "Foliar Blight"}. ${parcel.preventiveMeasure || "Scout leaf surfaces regularly."} Spray verdict: ${sprayVerdict}.`, `${parcel.crop} के लिए मुख्य खतरा: ${parcel.commonDisease || "पत्ती झुलसा"}। ${parcel.preventiveMeasure || "पत्तियों का नियमित निरीक्षण करें।"} स्प्रे स्थिति: ${sprayVerdict}।`, `${parcel.crop} ਲਈ ਮੁੱਖ ਖ਼ਤਰਾ: ${parcel.commonDisease || "ਪੱਤਾ ਝੁਲਸਾ"}। ${parcel.preventiveMeasure || "ਪੱਤਿਆਂ ਦੀ ਨਿਯਮਤ ਜਾਂਚ ਕਰੋ।"} ਸਪਰੇਅ ਸਥਿਤੀ: ${sprayVerdict}।`)}
            </p>
            <div className="pt-2 border-t border-[#DCE2D5] flex items-center justify-between text-[11px] text-[#646E62]">
              <span>{agroTr(lang, "Tailored via 104-Crop Pathology DB", "104-फसल रोग डेटाबेस द्वारा निर्देशित", "104-ਫ਼ਸਲ ਬਿਮਾਰੀ ਡਾਟਾਬੇਸ ਅਨੁਸਾਰ")}</span>
              <span className="font-semibold text-[#5E7F47]">{weatherSourceBadge}</span>
            </div>
          </div>
        </div>

        {/* CENTRE COLUMN (5 COLS): 3D CANOPY + CLIMATE CONDITIONS */}
        <div className="lg:col-span-5 space-y-5">
          
          {/* 24-Hour Diurnal Canopy Health & 7-Day Daily Tracked Curve */}
          <div className="th-card p-5 space-y-4">
            <div className="flex items-center justify-between gap-2 flex-wrap border-b border-[#DCE2D5] pb-3">
              <div>
                <h3 className="text-sm font-extrabold text-[#252525]">
                  {t("canopy_curve", "Canopy Transpiration & Health Curve")}
                </h3>
                <span className="text-[11px] font-medium text-[#646E62]">
                  {curveMode === "7day"
                    ? agroTr(lang, "7-Day Auto-Updated Health Trajectory", "7-दिन स्वचालित स्वास्थ्य ट्रेंड", "7-ਦਿਨ ਆਟੋ-ਅੱਪਡੇਟ ਸਿਹਤ ਗ੍ਰਾਫ")
                    : t("diurnal_telemetry", "Diurnal Agronomic Telemetry")}
                </span>
              </div>
              <div className="flex items-center gap-1.5">
                <div className="flex bg-[#F3F5F0] p-0.5 rounded-lg border border-[#DCE2D5] text-[10px] font-bold">
                  <button
                    type="button"
                    onClick={() => setCurveMode("diurnal")}
                    className={`px-2 py-0.5 rounded-md transition ${curveMode === "diurnal" ? "bg-[#5E7F47] text-white" : "text-[#646E62]"}`}
                  >
                    {agroTr(lang, "Today", "आज", "ਅੱਜ")}
                  </button>
                  <button
                    type="button"
                    data-tour="dash-curve-toggle"
                    onClick={() => setCurveMode("7day")}
                    className={`px-2 py-0.5 rounded-md transition ${curveMode === "7day" ? "bg-[#5E7F47] text-white" : "text-[#646E62]"}`}
                  >
                    {agroTr(lang, "7-Day Trend", "7-दिन ट्रेंड", "7-ਦਿਨ ਰੁਝਾਨ")}
                  </button>
                </div>
                <button
                  type="button"
                  onClick={() => onRefreshDaily && onRefreshDaily()}
                  title="Auto-updates daily & every 5 min (click to refresh now)"
                  className="text-[10px] font-bold bg-[#EBF2E4] text-[#425C31] px-2.5 py-0.5 rounded-full border border-[#B8CFA6] flex items-center gap-1 hover:bg-[#DCE2D5]/50 transition"
                >
                  <span className="w-1.5 h-1.5 rounded-full bg-[#88A76E]"></span>
                  {weatherSourceBadge}
                </button>
              </div>
            </div>

            {/* Smooth SVG Area Graph matching Mobile Diurnal Transpiration Efficiency */}
            <div
              className="canopy-curve-wrap relative w-full rounded-2xl bg-[#FFFDF4] border border-[#DCE0C2] p-3.5 flex flex-col gap-3 overflow-hidden"
              onMouseLeave={() => setHoveredCurveIdx(null)}
            >
              {/* Pinned Current Time Banner + Separate-Hue Hover Preview Pill */}
              <div
                data-testid="canopy-curve-banner"
                className="flex flex-wrap items-center justify-between gap-2 px-3 py-2 rounded-xl bg-[#EFF1DC] border border-[#D8DDBF] text-xs"
              >
                <div className="flex items-center gap-2 min-w-0">
                  <span className="canopy-now-tag text-[9px] font-extrabold uppercase tracking-wider px-1.5 py-0.5 rounded shrink-0 tabular-nums">
                    {curveMode === "7day"
                      ? agroTr(lang, "Today", "आज", "ਅੱਜ")
                      : `${agroTr(lang, "Now", "अभी", "ਹੁਣ")} ${nowClockStr}`}
                  </span>
                  <span className="font-bold text-[#3E4F47] truncate">
                    {pinnedCoord?.label || (curveMode === "7day" ? "Today" : "00:00 (Midnight)")}
                  </span>
                </div>
                <div className="flex items-center gap-2 flex-wrap justify-end">
                  <span className="font-mono font-extrabold text-[#252525] tabular-nums">
                    {Number(pinnedCoord?.val ?? peakPhoto).toFixed(1)}% • {pinnedCoord?.temp || parseFloat(tempStr) || 24.0}°C • {humStr} RH
                  </span>
                  {showHoverBand && hoveredCoord && (
                    <span
                      data-testid="canopy-hover-pill"
                      className="canopy-hover-pill text-[10px] font-bold px-2 py-0.5 rounded-full font-mono tabular-nums"
                    >
                      {hoveredCoord.shortSlot}: {Number(hoveredCoord.val).toFixed(1)}% • {hoveredCoord.temp}°C
                    </span>
                  )}
                </div>
              </div>

              {/* Smooth Curve SVG with Pinned Current-Time Blob & Separate-Hue Hover Highlight Area */}
              <div className="flex items-stretch gap-2 h-32">
                <div className="flex flex-col justify-between text-[10px] font-mono font-semibold text-[#646E62] py-1 pr-1 select-none shrink-0">
                  <span>{axisMax}%</span>
                  <span>{axisMid}%</span>
                  <span>{axisMin}%</span>
                </div>
                <div className="flex-1 relative">
                  <svg viewBox="0 0 400 100" className="w-full h-full overflow-visible" preserveAspectRatio="none">
                    <defs>
                      <linearGradient id="canopyCurveGrad" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="0%" stopColor="#6A7E4B" stopOpacity="0.24" />
                        <stop offset="100%" stopColor="#A6B37D" stopOpacity="0.01" />
                      </linearGradient>
                    </defs>
                    <line x1="0" y1="14" x2="400" y2="14" stroke="#DCE0C2" strokeDasharray="3,4" strokeWidth="1" />
                    <line x1="0" y1="50" x2="400" y2="50" stroke="#DCE0C2" strokeDasharray="3,4" strokeWidth="1" />
                    <line x1="0" y1="86" x2="400" y2="86" stroke="#DCE0C2" strokeDasharray="3,4" strokeWidth="1" />

                    {/* Hovered Time Region Highlight in Separate Cool Slate-Teal Hue (Blob Does NOT Move) */}
                    {showHoverBand && hoveredCoord && (
                      <g data-testid="canopy-hover-region" className="pointer-events-none">
                        <rect
                          x={hoverBandX}
                          y="6"
                          width={hoverBandW}
                          height="88"
                          rx="8"
                          style={{
                            fill: "var(--canopy-hover-fill)",
                            stroke: "var(--canopy-hover-stroke)",
                          }}
                          strokeWidth="1"
                        />
                        <line
                          x1={hoveredCoord.x}
                          y1="8"
                          x2={hoveredCoord.x}
                          y2="92"
                          style={{ stroke: "var(--canopy-hover-line)" }}
                          strokeDasharray="3,3"
                          strokeWidth="1.3"
                        />
                      </g>
                    )}

                    {/* Pinned Current-Time Dashed Guide */}
                    {pinnedCoord && (
                      <line
                        data-testid="canopy-pinned-line"
                        x1={pinnedCoord.x}
                        y1="8"
                        x2={pinnedCoord.x}
                        y2="92"
                        stroke="#C69C72"
                        strokeDasharray="4,4"
                        strokeWidth="1.5"
                      />
                    )}
                    <path d={areaPath} fill="url(#canopyCurveGrad)" />
                    <path d={linePath} fill="none" stroke="#6A7E4B" strokeWidth="2.8" strokeLinecap="round" strokeLinejoin="round" />

                    {/* Invisible Column Hit Zones so hovering anywhere in a time region previews that area */}
                    {svgCoords.map((pt, i) => {
                      const hitW = Math.max(36, colStep);
                      const hitX = Math.max(0, Math.min(400 - hitW, pt.x - hitW / 2));
                      return (
                        <rect
                          key={`hit-${i}`}
                          x={hitX}
                          y="0"
                          width={hitW}
                          height="100"
                          fill="transparent"
                          className="cursor-pointer"
                          onMouseEnter={() => setHoveredCurveIdx(i)}
                          onClick={() => setHoveredCurveIdx((prev) => (prev === i ? null : i))}
                        />
                      );
                    })}

                    {svgCoords.map((pt, i) => {
                      const isPinned = i === pinnedIdx;
                      const isHovered = showHoverBand && i === hoveredCurveIdx;
                      return (
                        <g
                          key={i}
                          className="cursor-pointer"
                          onMouseEnter={() => setHoveredCurveIdx(i)}
                          onClick={() => setHoveredCurveIdx((prev) => (prev === i ? null : i))}
                        >
                          {isPinned && (
                            <circle cx={pt.x} cy={pt.y} r="10.5" fill="#B98456" fillOpacity="0.26" />
                          )}
                          {isHovered && (
                            <circle
                              data-testid="canopy-hover-marker"
                              cx={pt.x}
                              cy={pt.y}
                              r="8.5"
                              style={{ fill: "var(--canopy-hover-color)" }}
                              fillOpacity="0.22"
                            />
                          )}
                          <circle
                            data-testid={isPinned ? "canopy-pinned-blob" : undefined}
                            cx={pt.x}
                            cy={pt.y}
                            r={isPinned ? "4.8" : isHovered ? "4.2" : "3.2"}
                            style={{
                              fill: isPinned ? "#B98456" : isHovered ? "var(--canopy-hover-color)" : "#6A7E4B",
                              stroke: "var(--canopy-dot-halo)",
                            }}
                            strokeWidth="2"
                          >
                            <title>{`${pt.label}: ${pt.val}%`}</title>
                          </circle>
                        </g>
                      );
                    })}
                  </svg>
                </div>
              </div>

              {/* Interactive Time / Day Readout Chips */}
              <div className={`grid ${svgCoords.length >= 6 ? "grid-cols-3 sm:grid-cols-6" : "grid-cols-5"} md:flex md:justify-between gap-1.5 pt-1`}>
                {svgCoords.map((pt, idx) => {
                  const isPinned = idx === pinnedIdx;
                  const isHovered = showHoverBand && idx === hoveredCurveIdx;
                  return (
                    <button
                      key={idx}
                      type="button"
                      data-testid={`canopy-slot-chip-${idx}`}
                      data-pinned={isPinned ? "true" : "false"}
                      data-hovered={isHovered ? "true" : "false"}
                      onMouseEnter={() => setHoveredCurveIdx(idx)}
                      onFocus={() => setHoveredCurveIdx(idx)}
                      onBlur={() => setHoveredCurveIdx((prev) => (prev === idx ? null : prev))}
                      onClick={() => setHoveredCurveIdx((prev) => (prev === idx ? null : idx))}
                      className={`canopy-slot-chip flex-1 py-1.5 px-1.5 rounded-lg text-center transition ${
                        isPinned
                          ? "canopy-slot-chip--pinned"
                          : isHovered
                          ? "canopy-slot-chip--hovered"
                          : ""
                      }`}
                    >
                      <div className="text-[11px] font-bold leading-tight truncate flex items-center justify-center gap-1">
                        {isPinned && <span className="w-1.5 h-1.5 rounded-full bg-[#B98456] shrink-0" aria-hidden="true" />}
                        <span>{pt.shortSlot}</span>
                      </div>
                      <div className="canopy-slot-chip__val text-[10px] font-mono tabular-nums">
                        {Math.round(pt.val)}%
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Auto-Updating Daily Phenology & Growth Stage Progress Bar */}
            <div className="p-3.5 bg-white rounded-xl border border-[#DCE2D5] space-y-2">
              <div className="flex justify-between items-center gap-2 text-xs">
                <span className="font-bold text-[#252525]">{t("phenology_stage", "Phenology Stage")}: {effectiveStage}</span>
                <span className="text-[10px] font-bold text-[#5E7F47] tabular-nums shrink-0">{effectivePhenPct}% {agroTr(lang, "of Season Complete", "सीज़न पूर्ण", "ਸੀਜ਼ਨ ਪੂਰਾ")}</span>
              </div>
              <div className="w-full h-2 rounded-full bg-[#F3F5F0] border border-[#DCE2D5] overflow-hidden">
                <div
                  className="h-full rounded-full bg-[#88A76E] transition-all duration-700"
                  style={{ width: `${effectivePhenPct}%` }}
                ></div>
              </div>
              <div className="flex flex-wrap justify-between gap-2 text-[10px] text-[#646E62] tabular-nums">
                <span>{agroTr(lang, "Sown", "बुवाई", "ਬਿਜਾਈ")}: {effectiveSowing}</span>
                {livePhen?.gdd_cumulative != null && (
                  <span className="text-[#425C31] font-semibold">
                    GDD: {livePhen.gdd_cumulative} °C·d (+{livePhen.gdd_today} {agroTr(lang, "today", "आज", "ਅੱਜ")})
                  </span>
                )}
                <span>{t("estimated_harvest", "Estimated Harvest")}: {effectiveHarvest}</span>
              </div>
            </div>
          </div>

          {/* Microclimate Environmental Conditions Card */}
          <FadeContent yOffset={8} duration={360}>
            <div className="th-card p-5 space-y-4">
              <div className="flex items-center justify-between border-b border-[#DCE2D5] pb-3">
                <div>
                  <h3 className="text-sm font-extrabold text-[#252525]">{t("in_situ_telemetry", "In-Situ Parcel Telemetry")}</h3>
                  <span className="text-[11px] font-medium text-[#646E62]">{t("microclimate_station", "Microclimate Station")}</span>
                </div>
                <button
                  type="button"
                  onClick={() => onRefreshDaily && onRefreshDaily()}
                  title="Auto-updates daily & every 5 min (click to refresh now)"
                  className="agro-inline-micro text-[10px] font-bold bg-[#EBF2E4] text-[#425C31] px-2.5 py-1 rounded-full border border-[#B8CFA6] inline-flex items-center gap-1.5 hover:bg-[#DCE2D5]/50 transition shrink-0"
                >
                  <span className="w-1.5 h-1.5 rounded-full bg-[#88A76E]"></span>
                  <span>{weatherSourceBadge}</span>
                </button>
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-center">
                <div className="p-3 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5]">
                  <div className="text-[10px] text-[#646E62] font-semibold">{t("temperature", "Temperature")}</div>
                  <div className="text-base font-extrabold text-[#252525] mt-0.5 tabular-nums">
                    {Number.isFinite(parseFloat(tempStr)) ? <CountUp to={parseFloat(tempStr)} suffix="°C" duration={0.65} trigger="load" /> : tempStr}
                  </div>
                </div>
                <div className="p-3 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5]">
                  <div className="text-[10px] text-[#646E62] font-semibold">{t("humidity", "Humidity")}</div>
                  <div className="text-base font-extrabold text-[#252525] mt-0.5 tabular-nums">
                    {Number.isFinite(parseFloat(humStr)) ? <CountUp to={parseFloat(humStr)} suffix="%" duration={0.65} trigger="load" /> : humStr}
                  </div>
                </div>
                <div className="p-3 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5]">
                  <div className="text-[10px] text-[#646E62] font-semibold">{t("wind_speed", "Wind Speed")}</div>
                  <div className="text-base font-extrabold text-[#252525] mt-0.5 tabular-nums">
                    {Number.isFinite(parseFloat(windStr)) ? <CountUp to={parseFloat(windStr)} suffix=" km/h" duration={0.65} trigger="load" /> : windStr}
                  </div>
                </div>
                <div className="p-3 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5]">
                  <div className="text-[10px] text-[#646E62] font-semibold">{t("rain_risk", "Rain Risk")}</div>
                  <div className="text-base font-extrabold text-[#5E7F47] mt-0.5 tabular-nums">
                    {Number.isFinite(parseFloat(rainStr)) ? <CountUp to={parseFloat(rainStr)} decimals={1} suffix=" mm" duration={0.65} trigger="load" /> : rainStr}
                  </div>
                </div>
              </div>

            <div className="p-3 bg-[#EBF2E4] border border-[#B8CFA6] rounded-xl text-xs text-[#425C31] flex items-center justify-between gap-2 flex-wrap">
              <span className="font-bold">{agroTr(lang, "Automated Spray Verdict:", "स्वचालित छिड़काव निर्णय:", "ਆਟੋਮੈਟਿਕ ਸਪਰੇਅ ਫੈਸਲਾ:")}</span>
              <span className="font-semibold">{sprayVerdict}</span>
            </div>
            {hasHardwareProbe && (
              <div className="p-3 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl text-[11px] text-[#3E4F47] flex flex-wrap items-center justify-between gap-2 agro-fade-row">
                <span className="font-bold inline-flex items-center gap-1.5 text-[#252525]">
                  <span className="w-2 h-2 rounded-full bg-[#5E7F47]"></span>
                  <span>{liveForecast.sensor_node.label} ({liveForecast.sensor_node.device_code})</span>
                </span>
                <span className="tabular-nums text-[#646E62]">
                  {liveForecast.sensor_node.leaf_wetness_pct != null ? `Leaf Wet: ${liveForecast.sensor_node.leaf_wetness_pct}%` : "Active Node"}
                  {liveForecast.sensor_node.battery_pct != null ? ` • Batt: ${liveForecast.sensor_node.battery_pct}%` : ""}
                  {liveForecast.sensor_node.signal_rssi_dbm != null ? ` • RSSI: ${liveForecast.sensor_node.signal_rssi_dbm} dBm` : ""}
                </span>
              </div>
            )}
            </div>
          </FadeContent>
        </div>

        {/* RIGHT COLUMN (3 COLS): AGRONOMIC CALENDAR + QUICK ACTIONS */}
        <div className="lg:col-span-3 space-y-5">
          
          {/* Dynamic Real-Month Agronomic Calendar */}
          <div className="th-card p-5 space-y-3">
            <div className="flex items-center justify-between border-b border-[#DCE2D5] pb-2">
              <span className="text-xs font-bold text-[#252525] capitalize">{calMonthLabel}</span>
              <span className="text-[10px] font-bold text-[#5E7F47]">{getSeasonForMonth(calMonthIdx)}</span>
            </div>
            
            <div className="grid grid-cols-7 gap-1 text-center text-[10px] font-bold text-[#646E62] pt-1">
              {(lang === "hi"
                ? ["र", "सो", "मं", "बु", "गु", "शु", "श"]
                : lang === "pa"
                ? ["ਐ", "ਸੋ", "ਮੰ", "ਬੁੱ", "ਵੀ", "ਸ਼ੁੱ", "ਸ਼"]
                : ["S", "M", "T", "W", "T", "F", "S"]
              ).map((d, i) => (
                <div key={i} className="py-1">{d}</div>
              ))}
              {Array.from({ length: firstDayOffset }).map((_, i) => (
                <div key={`pad-${i}`} className="py-1.5"></div>
              ))}
              {Array.from({ length: daysInMonth }).map((_, i) => {
                const day = i + 1;
                const isToday = day === todayDayNum;
                const hasSpray = forecastSprayDays.has(day);
                return (
                  <div
                    key={day}
                    className={`py-1.5 rounded-lg text-[10px] font-semibold transition ${
                      isToday
                        ? "bg-[#5E7F47] text-white font-extrabold shadow-xs"
                        : hasSpray
                        ? "bg-[#FDF4E7] text-[#9A6121] border border-[#E8CCA4]"
                        : "hover:bg-[#F3F5F0] text-[#3E4F47]"
                    }`}
                  >
                    {day}
                  </div>
                );
              })}
            </div>

            <div className="pt-2 border-t border-[#DCE2D5] flex items-center justify-between text-[10px] text-[#646E62]">
              <span className="flex items-center gap-1">
                <span className="w-2 h-2 rounded-full bg-[#5E7F47]"></span> {t("today", "Today")}
              </span>
              <span className="flex items-center gap-1">
                <span className="w-2 h-2 rounded-full bg-[#C98842]"></span> {t("spray_day", "Spray Day")}
              </span>
            </div>
          </div>

          {/* Quick Actions Panel */}
          <div className="th-card p-5 space-y-3">
            <span className="text-xs font-bold text-[#252525]">{t("field_actions", "Field Actions")}</span>
            <ClickSpark block sparkColor="#5E7F47" sparkRadius={16} sparkSize={7} sparkCount={7}>
              <div className="space-y-2">
                <button
                  onClick={() => onNavigate("diagnosis")}
                  className="w-full text-left p-2.5 rounded-xl bg-[#EBF2E4] border border-[#DCE2D5] hover:border-[#B8CFA6] transition text-xs flex items-center justify-between group"
                >
                  <div>
                    <div className="font-bold text-[#252525]">{t("run_vision_ai", "Run Vision AI Diagnosis")}</div>
                    <div className="text-[10px] text-[#646E62]">{t("multimodal_test", "Multimodal pathology test")}</div>
                  </div>
                  <span className="text-[#5E7F47] font-bold group-hover:translate-x-0.5 transition">→</span>
                </button>

                <button
                  onClick={() => onNavigate("geospatial")}
                  className="w-full text-left p-2.5 rounded-xl bg-[#EBF2E4] border border-[#DCE2D5] hover:border-[#B8CFA6] transition text-xs flex items-center justify-between group"
                >
                  <div>
                    <div className="font-bold text-[#252525]">{t("gis_farm_map", "GIS Farm Map")}</div>
                    <div className="text-[10px] text-[#646E62]">{t("regional_contagion_buffer", "Regional contagion buffer")}</div>
                  </div>
                  <span className="text-[#5E7F47] font-bold group-hover:translate-x-0.5 transition">→</span>
                </button>

                <button
                  onClick={() => onNavigate("analytics")}
                  className="w-full text-left p-2.5 rounded-xl bg-[#EBF2E4] border border-[#DCE2D5] hover:border-[#B8CFA6] transition text-xs flex items-center justify-between group"
                >
                  <div>
                    <div className="font-bold text-[#252525]">{t("sporulation_sandbox", "Sporulation Sandbox")}</div>
                    <div className="text-[10px] text-[#646E62]">{t("what_if_modeling", "What-if climate modeling")}</div>
                  </div>
                  <span className="text-[#5E7F47] font-bold group-hover:translate-x-0.5 transition">→</span>
                </button>
              </div>
            </ClickSpark>
          </div>

        </div>
      </div>
        </>
      )}

      {/* ROW 3: RECENT CLINICAL SCANS TABLE (Full Width) */}
      <div data-tour="dash-reports" className="th-card p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#DCE2D5] pb-3">
          <div>
            <h3 className="text-sm font-extrabold text-[#252525]">
              <BlurText text={agroTr(lang, "Recent Specimen Diagnostic Scans", "हालिया फसल रोग जांच रिपोर्ट", "ਹਾਲੀਆ ਫ਼ਸਲ ਬਿਮਾਰੀ ਜਾਂਚ ਰਿਪੋਰਟਾਂ")} delay={35} duration={320} trigger="view" />
            </h3>
            <p className="text-xs text-[#646E62]">{agroTr(lang, "Historical neural model outputs with verified lab feedback", "सत्यापित लैब फीडबैक के साथ पूर्व AI रोग जांच परिणाम", "ਪ੍ਰਮਾਣਿਤ ਲੈਬ ਫੀਡਬੈਕ ਸਮੇਤ ਪਿਛਲੇ AI ਜਾਂਚ ਨਤੀਜੇ")}</p>
          </div>
          <ClickSpark sparkColor="#5E7F47" sparkRadius={14} sparkSize={6}>
            <button
              onClick={() => onNavigate("diagnosis")}
              className="text-xs font-bold text-[#5E7F47] hover:text-[#3E4F47] transition"
            >
              {agroTr(lang, "New Scan +", "नई जांच +", "ਨਵੀਂ ਜਾਂਚ +")}
            </button>
          </ClickSpark>
        </div>

        {(!reports || reports.length === 0) ? (
          <div className="p-6 sm:p-8 text-center bg-[#EBF2E4] rounded-2xl border border-dashed border-[#B8CFA6] space-y-3">
            <div className="w-11 h-11 rounded-xl bg-white border border-[#B8CFA6] text-[#5E7F47] flex items-center justify-center mx-auto shadow-xs">
              <AgroIcon name="microscope" className="w-5 h-5" />
            </div>
            <div className="text-sm font-extrabold text-[#252525]">{t("rep_empty_title", "No Diagnostic Scans Recorded Yet")}</div>
            <p className="text-xs text-[#646E62] max-w-md mx-auto">
              {t("rep_empty_desc", "Upload or capture a leaf photo from your parcel to run SAHI neural vision diagnosis and view personalized reports here.")}
            </p>
            <div className="flex flex-wrap items-center justify-center gap-2.5">
              <button
                onClick={() => onNavigate("diagnosis")}
                className="th-btn-primary text-xs px-5 py-2.5 rounded-xl font-extrabold shadow-xs"
              >
                {t("rep_first_scan_btn", "Run First Specimen Scan")}
              </button>
              {tourActive && (
                <button
                  type="button"
                  data-tour="dash-view-report"
                  onClick={() => onOpenReport && onOpenReport({
                    id: "SAMPLE-TOUR-01",
                    condition: "Early Blight (Sample Tour Preview)",
                    crop: parcel?.crop || "Wheat",
                    confidence_percent: 94.2,
                    severity: "Moderate",
                    risk_score: 48,
                    immediate_action: "Sample preview showing what a clinical diagnostic certificate looks like once you scan a leaf in Diagnosis Lab.",
                    organic_treatment: "Apply neem-based botanical protectant @ 5 ml/L during cool morning spray window.",
                  })}
                  className="px-4 py-2.5 rounded-xl bg-white border border-[#5E7F47] text-xs font-extrabold text-[#425C31] hover:bg-[#F3F5F0] transition shadow-xs"
                >
                  View Report →
                </button>
              )}
            </div>
          </div>
        ) : (
        <>
          {/* Mobile Cards Layout (< md) */}
          <div className="md:hidden space-y-2.5">
            {reports.map((rawRow, i) => {
              const row = (rawRow && rawRow.prediction && window.AgriAPI && window.AgriAPI._normalizeReportOut)
                ? window.AgriAPI._normalizeReportOut(rawRow)
                : rawRow;
              const repId = row.id || row.report_id || `REP-${i + 1}`;
              const cond = row.condition || "Healthy Foliage";
              const cropLabel = row.crop || parcel.crop;
              const confNum = row.confidence_percent != null
                ? Number(row.confidence_percent)
                : (row.confidence != null ? (row.confidence <= 1 ? row.confidence * 100 : row.confidence) : 95.0);
              const sevText = row.severity || (row.risk_score > 60 ? "High" : row.risk_score > 30 ? "Moderate" : "Optimal");
              const isHigh = /high|critical|severe/i.test(sevText) || (row.risk_score || 0) >= 65;
              const isMed = !isHigh && (/mod|caution|med/i.test(sevText) || (row.risk_score || 0) >= 35);
              const sevCls = isHigh
                ? "bg-[#FAF0ED] text-[#96473A] border-[#E8C4BE]"
                : isMed
                ? "bg-[#FDF4E7] text-[#9A6121] border-[#E8CCA4]"
                : "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6]";
              const actionSummary = row.immediate_action || row.treatment || row.organic_treatment || "Monitor parcel hydration & foliage.";
              return (
                <div key={"m-" + repId + i} className="p-3.5 rounded-xl bg-[#FAFBEE] border border-[#DCE2D5] space-y-2 text-xs">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-mono font-bold text-[#252525] tabular-nums">#{String(repId).slice(0, 8)} · {cropLabel}</span>
                    <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full border shrink-0 ${sevCls}`}>
                      {sevText}
                    </span>
                  </div>
                  <div className="font-bold text-[#252525] capitalize">{cond}</div>
                  <p className="text-[11px] text-[#646E62] line-clamp-2">{actionSummary}</p>
                  <div className="flex items-center justify-between pt-1 border-t border-[#DCE2D5]/70">
                    <span className="font-bold text-[#3E4F47] tabular-nums">{confNum.toFixed(1)}% {agroTr(lang, "Conf.", "सटीकता", "ਭਰੋਸਾ")}</span>
                    <button
                      data-tour={i === 0 ? "dash-view-report" : undefined}
                      onClick={() => (onOpenReport ? onOpenReport(row) : onNavigate("diagnosis"))}
                      className="text-xs font-extrabold text-[#5E7F47] hover:text-[#3E4F47]"
                    >
                      {agroTr(lang, "View Report →", "रिपोर्ट देखें →", "ਰਿਪੋਰਟ ਵੇਖੋ →")}
                    </button>
                  </div>
                </div>
              );
            })}
          </div>

          {/* Desktop Table Layout (md+) */}
          <div className="hidden md:block overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-[#DCE2D5] text-[#646E62] font-bold">
                  <th className="pb-2.5 pl-1">{agroTr(lang, "Report ID", "रिपोर्ट ID", "ਰਿਪੋਰਟ ID")}</th>
                  <th className="pb-2.5">{agroTr(lang, "Pathology / Specimen", "रोग / नमूना", "ਬਿਮਾਰੀ / ਨਮੂਨਾ")}</th>
                  <th className="pb-2.5">{agroTr(lang, "Crop", "फसल", "ਫ਼ਸਲ")}</th>
                  <th className="pb-2.5">{agroTr(lang, "Confidence", "सटीकता", "ਭਰੋਸਾ")}</th>
                  <th className="pb-2.5">{agroTr(lang, "Risk Level", "जोखिम स्तर", "ਜੋਖ਼ਮ ਪੱਧਰ")}</th>
                  <th className="pb-2.5">{agroTr(lang, "Recommended Action", "सुझाया गया उपचार", "ਸੁਝਾਈ ਕਾਰਵਾਈ")}</th>
                  <th className="pb-2.5 text-right pr-1">{agroTr(lang, "Action", "विकल्प", "ਕਾਰਵਾਈ")}</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#DCE2D5]/50">
                {reports.map((rawRow, i) => {
                  const row = (rawRow && rawRow.prediction && window.AgriAPI && window.AgriAPI._normalizeReportOut)
                    ? window.AgriAPI._normalizeReportOut(rawRow)
                    : rawRow;
                  const repId = row.id || row.report_id || `REP-${i + 1}`;
                  const cond = row.condition || "Healthy Foliage";
                  const cropLabel = row.crop || parcel.crop;
                  const confNum = row.confidence_percent != null
                    ? Number(row.confidence_percent)
                    : (row.confidence != null ? (row.confidence <= 1 ? row.confidence * 100 : row.confidence) : 95.0);
                  const sevText = row.severity || (row.risk_score > 60 ? "High" : row.risk_score > 30 ? "Moderate" : "Optimal");
                  const isHigh = /high|critical|severe/i.test(sevText) || (row.risk_score || 0) >= 65;
                  const isMed = !isHigh && (/mod|caution|med/i.test(sevText) || (row.risk_score || 0) >= 35);
                  const sevCls = isHigh
                    ? "bg-[#FAF0ED] text-[#96473A] border-[#E8C4BE]"
                    : isMed
                    ? "bg-[#FDF4E7] text-[#9A6121] border-[#E8CCA4]"
                    : "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6]";
                  const actionSummary = row.immediate_action || row.treatment || row.organic_treatment || "Monitor parcel hydration & foliage.";
                  return (
                    <tr key={repId + i} className="hover:bg-[#F3F5F0] transition">
                      <td className="py-3 pl-1 font-mono font-bold text-[#252525] tabular-nums" title={repId}>
                        #{String(repId).slice(0, 8)}
                      </td>
                      <td className="py-3 font-semibold text-[#252525] capitalize">{cond}</td>
                      <td className="py-3 text-[#646E62]">{cropLabel}</td>
                      <td className="py-3 font-bold text-[#3E4F47] tabular-nums">{confNum.toFixed(1)}%</td>
                      <td className="py-3">
                        <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${sevCls}`}>
                          {sevText}
                        </span>
                      </td>
                      <td className="py-3 text-[#646E62] max-w-xs truncate" title={actionSummary}>{actionSummary}</td>
                      <td className="py-3 text-right pr-1">
                        <button
                          data-tour={i === 0 ? "dash-view-report" : undefined}
                          onClick={() => (onOpenReport ? onOpenReport(row) : onNavigate("diagnosis"))}
                          className="text-xs font-bold text-[#5E7F47] hover:text-[#3E4F47] transition"
                        >
                          {agroTr(lang, "View Report →", "रिपोर्ट देखें →", "ਰਿਪੋਰਟ ਵੇਖੋ →")}
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </>
        )}
      </div>
    </div>
  );
}

// =========================================================================
// 4. DIAGNOSIS LAB VIEW (With Dropzone, 5 Sample Specimens, Feedback & SMS)
// =========================================================================
function DiagnosisView({ parcel, currentUser, onNavigate, onToast, onNewReport, lang, notifTargetPhone, onChangeNotifTargetPhone }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));
  const [loading, setLoading] = useState(false);
  const [loadingStage, setLoadingStage] = useState("");
  const [result, setResult] = useState(null);
  const [selectedCrop, setSelectedCrop] = useState(parcel.crop || "Rice");

  // Load 104 Crops Dataset from window.CROPS_104_DATA
  const allCrops = (typeof window !== "undefined" && window.CROPS_104_DATA && window.CROPS_104_DATA.length > 0)
    ? window.CROPS_104_DATA
    : [];

  // Group 104 crops by Category
  const categoryOrder = [
    "Cereals & Millets",
    "Pulses & Legumes",
    "Vegetables",
    "Fruits & Nuts",
    "Oilseeds",
    "Cash & Commercial",
    "Spices & Plantation"
  ];

  const groupedCrops = categoryOrder.map(cat => ({
    category: cat,
    crops: allCrops.filter(c => c.category === cat)
  })).filter(g => g.crops.length > 0);

  // Normalized selected crop value
  const normalizedCropVal = (selectedCrop === "Paddy") ? "Rice" : selectedCrop;
  const currentCropData = allCrops.find(c => c.crop_name === normalizedCropVal || c.crop_name === selectedCrop) || null;
  const [symptom, setSymptom] = useState("");
  const [previewUrl, setPreviewUrl] = useState(null);
  const [selectedFile, setSelectedFile] = useState(null);
  const [activeSampleId, setActiveSampleId] = useState(null);
  const [isDragging, setIsDragging] = useState(false);
  
  // Feedback state
  const [feedbackSubmitted, setFeedbackSubmitted] = useState(false);
  
  // SMS & WhatsApp state (synced with active notification recipient)
  const [smsPhone, setSmsPhone] = useState(notifTargetPhone || "9382657200");
  const [smsLoading, setSmsLoading] = useState(false);
  const [smsSent, setSmsSent] = useState(false);
  const [waLoading, setWaLoading] = useState(false);
  const [waSent, setWaSent] = useState(null);

  useEffect(() => {
    if (parcel?.crop) setSelectedCrop(parcel.crop === "Paddy" ? "Rice" : parcel.crop);
  }, [parcel?.id, parcel?.crop]);

  useEffect(() => {
    if (notifTargetPhone) setSmsPhone(notifTargetPhone);
  }, [notifTargetPhone]);

  const fileInputRef = useRef(null);

  // File handler
  const handleFile = (file) => {
    if (!file) return;
    setSelectedFile(file);
    setActiveSampleId(null);
    const url = URL.createObjectURL(file);
    setPreviewUrl(url);
    setFeedbackSubmitted(false);
    setSmsSent(false);
    setWaSent(null);
  };

  // Click on sample specimen
  const handleSelectSample = async (sample) => {
    setActiveSampleId(sample.id);
    setSelectedCrop(sample.crop);
    setSymptom(sample.symptom);
    setPreviewUrl(sample.img);
    setFeedbackSubmitted(false);
    setSmsSent(false);
    setWaSent(null);

    try {
      const res = await fetch(sample.img, { cache: "no-store" });
      const blob = await res.blob();
      const file = new File([blob], `${sample.id}.jpg`, { type: "image/jpeg" });
      setSelectedFile(file);
    } catch (e) {
      console.warn("Could not convert sample to file blob:", e);
      try {
        const dummyBlob = new Blob(["sample"], { type: "image/jpeg" });
        const file = new File([dummyBlob], `${sample.id}.jpg`, { type: "image/jpeg" });
        setSelectedFile(file);
      } catch (err2) {
        setSelectedFile({ name: `${sample.id}.jpg`, type: "image/jpeg" });
      }
    }
  };

  const handleClearImage = () => {
    setPreviewUrl(null);
    setSelectedFile(null);
    setActiveSampleId(null);
    if (fileInputRef.current) fileInputRef.current.value = "";
  };

  // Run Inference
  const handleRunDiagnosis = async () => {
    setLoading(true);
    setFeedbackSubmitted(false);
    setSmsSent(false);
    setWaSent(null);
    setLoadingStage("Extracting foliar optical features...");

    setTimeout(() => {
      setLoadingStage("Running multimodal Vision Transformer...");
    }, 600);

    setTimeout(() => {
      setLoadingStage("Matching thermodynamic sporulation thresholds...");
    }, 1200);

    const formData = new FormData();
    if (selectedFile) {
      formData.append("files", selectedFile);
      formData.append("file", selectedFile);
    }
    formData.append("crop_type", selectedCrop);
    formData.append("crop", selectedCrop);
    formData.append("crop_stage", parcel?.rawStage || parcel?.stage || "Vegetative");
    if (parcel?.lat != null) formData.append("latitude", String(parcel.lat));
    if (parcel?.lon != null) formData.append("longitude", String(parcel.lon));
    if (currentUser?.farmer_id) formData.append("farmer_id", currentUser.farmer_id);
    if (parcel?.id) formData.append("farm_id", parcel.id);
    formData.append("language", lang || "en");
    formData.append("farmer_symptoms", symptom || "Foliar discoloration observed in field.");
    formData.append("symptom", symptom || "Foliar discoloration observed in field.");
    if (activeSampleId) {
      formData.append("sample_id", activeSampleId);
    }

    try {
      const res = await window.AgriAPI.predictCrop(formData);
      setResult(res);
      if (onNewReport) onNewReport(res);
      if (onToast) onToast("Diagnosis Complete", `Identified: ${res.condition}`, "success");
    } catch (err) {
      if (onToast) onToast("Inference Error", err.message, "error");
    } finally {
      setLoading(false);
      setLoadingStage("");
    }
  };

  // Submit Feedback
  const handleFeedback = async (isHelpful) => {
    if (!result) return;
    try {
      await window.AgriAPI.submitFeedback({
        report_id: result.id,
        is_helpful: isHelpful,
        rating: isHelpful ? 5 : 2,
        correct_label: isHelpful ? result.condition : "",
        comments: isHelpful ? "Confirmed by lead agronomist." : "Requires recalibration on regional variant.",
      });
      setFeedbackSubmitted(true);
      if (onToast) onToast("Feedback Submitted", "Logged into telemetry audit log for model retraining.", "success");
    } catch (err) {
      if (onToast) onToast("Submission Failed", err.message, "error");
    }
  };

  // Send SMS
  const handleSendSMS = async () => {
    if (!result || !smsPhone) return;
    setSmsLoading(true);
    try {
      await window.AgriAPI.sendSMS(result.id, smsPhone);
      setSmsSent(true);
      if (onToast) onToast("SMS Dispatched", `Advisory dispatched to +91 ${smsPhone}`, "success");
    } catch (err) {
      if (onToast) onToast("SMS Failed", err.message, "error");
    } finally {
      setSmsLoading(false);
    }
  };

  const handleSendWhatsApp = async () => {
    if (!result) return;
    const clean10 = (smsPhone || notifTargetPhone || "9382657200").replace(/\D/g, "").slice(-10) || "9382657200";
    const repId = result.id || result.report_id || null;
    const msg = `🌾 AGROVISION Report (${selectedCrop}): ${result.condition || "Assessment"} (${result.severity || "Moderate"}, Risk ${result.risk_score || 0}/100). Action: ${result.immediate_action || "Monitor foliage."}`;
    setWaLoading(true);
    try {
      const res = await window.AgriAPI.sendNotification({
        farmer_id: currentUser?.farmer_id || null,
        phone_number: clean10,
        channel: "whatsapp",
        report_id: repId,
        message_text: msg,
        live: true,
      });
      const st = res?.sent?.[0]?.status || "QUEUED";
      setWaSent({ phone: clean10, status: st });
      if (onChangeNotifTargetPhone) onChangeNotifTargetPhone(clean10);
      if (onToast) {
        onToast(
          `WhatsApp ${st === "FAILED" ? "Failed" : "Sent"}`,
          `Report dispatched to +91 ${clean10} (${st})`,
          st === "FAILED" ? "error" : "success"
        );
      }
    } catch (err) {
      if (onToast) onToast("WhatsApp Failed", err.message, "error");
    } finally {
      setWaLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      
      {/* HEADER CARD */}
      <div className="th-card p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#DCE2D5] pb-3">
          <div>
            <h2 className="text-xl font-extrabold text-[#252525]">
              <BlurText text={t("diag_title", "Vision AI Crop Diagnosis Lab")} delay={40} duration={360} />
            </h2>
            <p className="text-xs text-[#646E62]">
              {t("diag_subtitle", "Multimodal pathology, pest & nutrient classification trained across 54 classes (17,527 verified field & lab specimens covering 104 crops).")}
            </p>
          </div>
          <span className="text-xs font-bold bg-[#EBF2E4] text-[#425C31] px-3 py-1 rounded-full border border-[#B8CFA6]">
            {t("active_parcel", "Active Parcel")}: {parcel.shortName} ({parcel.crop})
          </span>
        </div>

        {/* SAMPLE SPECIMEN GALLERY (1-Click Test Row) */}
        <div data-tour="diag-upload">
          <div className="text-xs font-bold text-[#3E4F47] mb-2 flex items-center justify-between">
            <span>{t("diag_samples_title", "Or test immediately with field specimen samples:")}</span>
            <span className="text-[10px] text-[#646E62]">{t("diag_click_hint", "Click any thumbnail to test")}</span>
          </div>
          <ClickSpark block sparkColor="#5E7F47" sparkRadius={16} sparkSize={7}>
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
              {SAMPLE_SPECIMENS.map((s, sIdx) => {
                const isSelected = activeSampleId === s.id;
                return (
                  <div
                    key={s.id}
                    data-sample-card={s.id}
                    data-tour={sIdx === 0 ? "diag-sample-first" : undefined}
                    onClick={() => handleSelectSample(s)}
                    className={`p-2.5 rounded-xl border transition cursor-pointer text-left space-y-1.5 ${
                      isSelected
                        ? "bg-[#EBF2E4] border-[#B8CFA6] ring-2 ring-[#88A76E]/30 shadow-xs"
                        : "bg-white border-[#DCE2D5] hover:border-[#B8CFA6]/50 hover:bg-[#EBF2E4]/30"
                    }`}
                  >
                    <div className="w-full h-20 rounded-lg overflow-hidden bg-[#F3F5F0]">
                      <GlareHover
                        width="100%"
                        height="5rem"
                        borderRadius="0.5rem"
                        borderColor="#DCE2D5"
                        background="#F3F5F0"
                        mode="hover"
                        variant="sheen"
                        glareColor="#ffffff"
                        glareOpacity={0.45}
                        glareSize={34}
                        softness={0.7}
                        glareAngle={-45}
                        blendMode="screen"
                        rimGlint={true}
                        transitionDuration={600}
                      >
                        <img
                          src={s.img}
                          alt={s.title}
                          className="w-full h-full object-cover"
                          onError={(e) => { e.target.style.display = 'none'; }}
                        />
                      </GlareHover>
                    </div>
                    <div className="text-xs font-bold text-[#252525] truncate">{s.title}</div>
                    <div className="flex items-center justify-between text-[10px] text-[#646E62]">
                      <span>{s.crop === "Rice" ? "Rice (Paddy)" : s.crop}</span>
                      <span className="text-[9px] bg-[#F3F5F0] px-1.5 py-0.2 rounded border border-[#DCE2D5] font-semibold">{s.category}</span>
                    </div>
                  </div>
                );
              })}
            </div>
          </ClickSpark>
        </div>

        {/* UPLOAD DROPZONE & CONFIGURATION */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6 pt-2">
          
          {/* Dropzone Container */}
          <div
            onDragOver={(e) => { e.preventDefault(); setIsDragging(true); }}
            onDragLeave={() => setIsDragging(false)}
            onDrop={(e) => {
              e.preventDefault();
              setIsDragging(false);
              if (e.dataTransfer.files && e.dataTransfer.files[0]) {
                handleFile(e.dataTransfer.files[0]);
              }
            }}
            className={`border-2 border-dashed rounded-2xl p-6 text-center space-y-3 transition flex flex-col justify-center items-center min-h-[220px] ${
              isDragging
                ? "border-[#B8CFA6] bg-[#EBF2E4]"
                : previewUrl
                ? "border-[#B8CFA6]/60 bg-[#EBF2E4]"
                : "border-[#DCE2D5] bg-[#EBF2E4] hover:border-[#B8CFA6]"
            }`}
          >
            <input
              type="file"
              ref={fileInputRef}
              accept="image/*"
              className="hidden"
              onChange={(e) => {
                if (e.target.files && e.target.files[0]) {
                  handleFile(e.target.files[0]);
                }
              }}
            />

            {previewUrl ? (
              <div className="space-y-3 w-full">
                <TiltedCard rotateAmplitude={6} scaleOnHover={1.03} className="w-40 h-32 mx-auto rounded-xl overflow-hidden border border-[#DCE2D5] shadow-xs bg-white">
                  <img src={previewUrl} alt="Specimen Preview" className="w-full h-full object-cover" />
                </TiltedCard>
                <div>
                  <div className="text-xs font-bold text-[#252525]">{t("diag_staged", "Specimen Staged for AI Inference")}</div>
                  <p className="text-[10px] text-[#646E62] mt-0.5">
                    {selectedFile ? selectedFile.name : activeSampleId ? `${activeSampleId}.jpg` : "Leaf Image"}
                  </p>
                </div>
                <div className="flex justify-center gap-2">
                  <button
                    onClick={() => fileInputRef.current.click()}
                    className="th-btn-secondary text-[11px] py-1 px-3 rounded-lg font-semibold"
                  >
                    {t("diag_change_img", "Change Image")}
                  </button>
                  <button
                    onClick={handleClearImage}
                    className="text-[11px] py-1 px-3 rounded-lg font-semibold text-[#96473A] bg-[#FAF0ED] border border-[#E8C4BE] hover:bg-[#E8C4BE]/50"
                  >
                    {t("diag_remove_img", "Remove")}
                  </button>
                </div>
              </div>
            ) : (
              <>
                <div className="w-12 h-12 rounded-full bg-white text-[#3E4F47] border border-[#DCE2D5] flex items-center justify-center mx-auto shadow-xs">
                  <svg className="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M4 16l4.586-4.586a2 2 0 012.828 0L16 16m-2-2l1.586-1.586a2 2 0 012.828 0L20 14m-6-6h.01M6 20h12a2 2 0 002-2V6a2 2 0 00-2-2H6a2 2 0 00-2 2v12a2 2 0 002 2z" />
                  </svg>
                </div>
                <div>
                  <div className="text-sm font-bold text-[#252525]">{t("diag_dropzone_title", "Drag and drop crop specimen image")}</div>
                  <p className="text-xs text-[#646E62] mt-0.5">{t("diag_dropzone_sub", "JPG, PNG, or WEBP up to 10MB")}</p>
                </div>
                <button
                  type="button"
                  onClick={() => fileInputRef.current.click()}
                  className="th-btn-secondary text-xs py-1.5 px-4 rounded-xl font-semibold shadow-xs"
                >
                  {t("diag_select_img_btn", "Select Image File")}
                </button>
              </>
            )}
          </div>

          {/* Context Options */}
          <div className="space-y-3 flex flex-col justify-between">
            <div className="space-y-3">
              <div>
                <div className="flex items-center justify-between mb-1">
                  <label className="text-xs font-bold text-[#3E4F47]">Crop Species (104 Crops Directory)</label>
                  <span className="text-[10px] font-bold text-[#5E7F47]">All 104 Crops</span>
                </div>
                <select
                  value={normalizedCropVal}
                  onChange={(e) => {
                    const newCrop = e.target.value;
                    setSelectedCrop(newCrop);
                    const cMeta = allCrops.find(c => c.crop_name === newCrop);
                    if (cMeta && (!symptom || symptom.includes("Field scouting alert for"))) {
                      setSymptom(`Field scouting alert for ${cMeta.crop_name}: Primary threat is ${cMeta.common_disease}. Preventive protocol: ${cMeta.preventive_measure}`);
                    }
                  }}
                  className="w-full bg-[#EBF2E4] border border-[#DCE2D5] rounded-xl text-xs text-[#252525] p-2.5 font-semibold focus:ring-2 focus:ring-[#88A76E] cursor-pointer"
                >
                  {groupedCrops.length > 0 ? (
                    groupedCrops.map(group => (
                      <optgroup key={group.category} label={`${group.category} (${group.crops.length} Crops)`}>
                        {group.crops.map(c => (
                          <option key={c.crop_name} value={c.crop_name}>
                            {c.crop_name === "Rice" ? "Rice / Paddy (Oryza sativa)" : c.crop_name}
                          </option>
                        ))}
                      </optgroup>
                    ))
                  ) : (
                    <option value={selectedCrop}>{selectedCrop}</option>
                  )}
                </select>

                {/* Selected Crop Agronomic Meta Strip */}
                {currentCropData && (
                  <div className="mt-2 p-2 bg-[#FDF4E7] rounded-lg border border-[#E8CCA4] flex flex-wrap items-center justify-between gap-2 text-[10px] text-[#9A6121]">
                    <div>
                      Category: <span className="font-bold text-[#252525]">{currentCropData.category}</span>
                    </div>
                    <div>
                      Primary Threat: <span className="font-bold text-[#646E62]">{currentCropData.common_disease ? currentCropData.common_disease.split('/')[0].trim() : "Pathogen"}</span>
                    </div>
                    <div>
                      Optimal pH: <span className="font-bold text-[#3E4F47]">{currentCropData.optimal_ph}</span>
                    </div>
                  </div>
                )}
              </div>

              <div>
                <label className="text-xs font-bold text-[#3E4F47] block mb-1">{t("diag_symptoms_label", "Observed Foliar Symptoms")}</label>
                <textarea
                  rows="3"
                  value={symptom}
                  onChange={(e) => setSymptom(e.target.value)}
                  placeholder={t("diag_symptoms_placeholder", "Describe visible lesions, chlorosis, bore-holes, wilting, or pest clusters...")}
                  className="w-full bg-[#EBF2E4] border border-[#DCE2D5] rounded-xl text-xs text-[#252525] p-2.5 focus:ring-2 focus:ring-[#88A76E]"
                ></textarea>
              </div>
            </div>

            <ClickSpark block sparkColor="#FFFFFF" sparkRadius={18} sparkSize={8}>
              <Magnet block padding={24} magnetStrength={9}>
                <button
                  onClick={handleRunDiagnosis}
                  disabled={loading}
                  className="w-full th-btn-primary py-3 rounded-xl text-xs font-bold flex items-center justify-center gap-2 shadow-xs disabled:opacity-50"
                >
                  {loading ? (
                    <>
                      <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin"></div>
                      <span>{loadingStage || "Running Neural Vision Inference..."}</span>
                    </>
                  ) : (
                    <>
                      <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M13 10V3L4 14h7v7l9-11h-7z" />
                      </svg>
                      <span>{t("diag_execute_btn", "Execute Pre-Symptomatic Diagnosis")}</span>
                    </>
                  )}
                </button>
              </Magnet>
            </ClickSpark>
          </div>
        </div>
      </div>

      {/* DIAGNOSIS RESULTS CARD */}
      {result && (
        <div className="th-card p-6 space-y-5 border-2 border-[#88A76E]/50 bg-[#F5F6E0] shadow-sm animate-in fade-in zoom-in-95 duration-200">
          
          {/* Header Row */}
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#DCE2D5] pb-3">
            <div>
              <div className="flex items-center gap-2">
                <span className="text-[10px] font-bold uppercase tracking-wider text-[#3E4F47]">{t("diag_verif_title", "Inference Verification")}</span>
                <span className="text-[10px] font-semibold bg-[#FDF4E7] px-2 py-0.5 rounded border border-[#E8CCA4]">
                  <ShinyText text="EfficientNetV2-S 320px SAHI v4.2" variant="amber" speed={4.2} />
                </span>
              </div>
              <div className="flex flex-wrap items-center gap-2 mt-1">
                <h3 className="text-2xl font-extrabold text-[#252525]">
                  {result.condition}
                </h3>
                {result.vernacular && (
                  <span className="text-xs font-bold text-[#9A6121] bg-[#FDF4E7] px-2.5 py-0.5 rounded-full border border-[#E8CCA4]">
                    {result.vernacular}
                  </span>
                )}
              </div>
              <p className="text-xs text-[#646E62] mt-1">
                Crop: <strong className="text-[#252525]">{result.crop || selectedCrop}</strong> • 
                Specimen ID: <code className="font-mono text-[#252525] bg-[#F3F5F0] px-1.5 py-0.5 rounded">{result.id}</code>
                {result.scientific_name && <span className="ml-2 italic text-[#3E4F47]">({result.scientific_name})</span>}
                {result.category && <span className="ml-2 text-[#646E62]">• {result.category}</span>}
              </p>
            </div>
            <div className="flex items-center gap-2">
              <span className="text-xs font-bold bg-[#EBF2E4] text-[#425C31] px-3 py-1 rounded-full border border-[#B8CFA6] tabular-nums">
                {t("diag_confidence", "Confidence")}: <CountUp key={`${result.id}-conf`} to={Number(((result.confidence || 0) * 100).toFixed(1))} decimals={1} suffix="%" duration={0.35} trigger="load" />
              </span>
              <span className={`text-xs font-bold px-3 py-1 rounded-full border tabular-nums ${
                result.risk_score > 60
                  ? "bg-[#FAF0ED] text-[#96473A] border-[#E8C4BE]"
                  : result.risk_score > 30
                  ? "bg-[#FDF4E7] text-[#9A6121] border-[#E8CCA4]"
                  : "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6]"
              }`}>
                {t("diag_risk_score", "Risk Score")}: <CountUp key={`${result.id}-risk`} to={Number(result.risk_score) || 0} decimals={0} duration={0.35} trigger="load" /> / 100
              </span>
              {result.leaf_lesion_pct != null && (
                <span className="text-xs font-bold bg-[#F3F5F0] text-[#3E4F47] px-3 py-1 rounded-full border border-[#DCE2D5] tabular-nums">
                  Leaf Area Affected: {result.leaf_lesion_pct}%
                </span>
              )}
            </div>
          </div>

          {(result.is_ood_suspect || (result.quality_warnings && result.quality_warnings.length > 0) || result.needs_differential) && (
            <div className="p-3.5 rounded-xl border border-[#E8CCA4] bg-[#FDF4E7] space-y-2 text-xs text-[#252525]">
              {(result.is_ood_suspect || (result.quality_warnings && result.quality_warnings.length > 0)) && (
                <div className="font-bold text-[#9A6121]">
                  {result.is_ood_suspect
                    ? "Safety Guard: Photo looks unclear or non-agricultural — please retake a closer leaf photo before spraying."
                    : `Photo Quality Notice: ${result.quality_warnings.map((w) => w.replace(/_/g, " ")).join(", ")} — clearer lighting/focus recommended.`}
                </div>
              )}
              {result.needs_differential && result.top_candidates && result.top_candidates.length > 1 && (
                <div className="flex flex-wrap items-center gap-2">
                  <span className="font-bold text-[#3E4F47]">Differential Diagnosis (Top Candidates):</span>
                  {result.top_candidates.slice(0, 3).map((c) => (
                    <span key={c.condition} className="px-2.5 py-0.5 rounded-full bg-white border border-[#E8CCA4] font-semibold">
                      {`${c.display_name} (${Number(c.confidence_percent).toFixed(1)}%)`}
                    </span>
                  ))}
                </div>
              )}
            </div>
          )}

          {/* Model Class Probabilities Distribution */}
          {result.all_probabilities && Object.keys(result.all_probabilities).length > 0 && (
            <div className="p-3.5 bg-white rounded-xl border border-[#DCE2D5] space-y-2">
              <div className="flex items-center justify-between text-[11px] font-bold text-[#646E62]">
                <span className="flex items-center gap-1.5">
                  <span className="w-2 h-2 rounded-full bg-[#88A76E]"></span>
                  Neural Network Multi-Class Probability Distribution ({Object.keys(result.all_probabilities).length} Pathology & Pest Classes)
                </span>
                <span className="text-[10px] text-[#3E4F47] uppercase tracking-wider font-extrabold">Top Pathogens</span>
              </div>
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-1">
                {Object.entries(result.all_probabilities)
                  .sort((a, b) => b[1] - a[1])
                  .slice(0, 4)
                  .map(([cls, prob]) => {
                    const normProb = prob > 1.0 ? prob / 100 : prob;
                    const pct = (normProb * 100).toFixed(1).replace(/\.0$/, "");
                    const pctWidth = Math.min(100, Math.max(4, Math.round(normProb * 100)));
                    const isTop = cls === result.condition_code || prob === Math.max(...Object.values(result.all_probabilities));
                    return (
                      <div key={cls} className={`p-2 rounded-lg border transition ${isTop ? "bg-[#EBF2E4] border-[#B8CFA6]" : "bg-[#F5F6E0] border-[#DCE2D5]"}`}>
                        <div className="flex items-center justify-between text-[11px] font-bold">
                          <span className={`truncate capitalize ${isTop ? "text-[#252525] font-extrabold" : "text-[#646E62]"}`}>
                            {cls.replace(/_/g, " ")}
                          </span>
                          <span className="font-mono text-[10px] ml-1">{pct}%</span>
                        </div>
                        <div className="w-full bg-[#DCE2D5] h-1.5 rounded-full overflow-hidden mt-1.5">
                          <div className={`h-full rounded-full transition-all duration-500 ${isTop ? "bg-[#5E7F47]" : "bg-[#C98842]"}`} style={{ width: `${pctWidth}%` }}></div>
                        </div>
                      </div>
                    );
                  })}
              </div>
            </div>
          )}

          {/* Immediate Action Alert */}
          {result.immediate_action && (
            <div className="p-3.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl flex items-start gap-3">
              <span className="mt-0.5 text-[#5E7F47]">
                <AgroIcon name="zap" className="w-4 h-4" />
              </span>
              <div>
                <div className="text-xs font-extrabold text-[#252525]">{t("diag_immediate_action", "Immediate Agronomic Action Required")}</div>
                <p className="text-xs text-[#3E4F47] mt-0.5 leading-relaxed">{result.immediate_action}</p>
              </div>
            </div>
          )}

          {/* Dual Protocol Treatments */}
          <FadeContent trigger="load" yOffset={8} duration={380}>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <SpotlightCard
                theme="light"
                spotlightColor="#5E7F47"
                intensity={0.12}
                borderGlow={0.4}
                proximity={70}
                style={{ borderRadius: "0.75rem", padding: "1rem", "--spotlight-card-shadow": "none" }}
              >
                <div className="space-y-2">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-extrabold text-[#3E4F47] uppercase tracking-wider inline-flex items-center gap-1.5">
                    <AgroIcon name="leaf" className="w-3.5 h-3.5 text-[#5E7F47]" />
                    <span>{t("diag_organic_proto", "Biological / Organic Protocol")}</span>
                  </span>
                  <span className="text-[10px] bg-[#EBF2E4] text-[#425C31] px-2 py-0.2 rounded font-bold">{t("diag_eco_safe", "Eco-Safe")}</span>
                </div>
                <p className="text-xs text-[#3E4F47] leading-relaxed">
                  {result.organic_treatment || "Apply cold-pressed Neem seed kernel extract (5%) or Trichoderma harzianum foliar spray."}
                </p>
                </div>
              </SpotlightCard>

              <SpotlightCard
                theme="light"
                spotlightColor="#9A6121"
                intensity={0.12}
                borderGlow={0.4}
                proximity={70}
                style={{ borderRadius: "0.75rem", padding: "1rem", "--spotlight-card-shadow": "none" }}
              >
                <div className="space-y-2">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-extrabold text-[#646E62] uppercase tracking-wider inline-flex items-center gap-1.5">
                    <AgroIcon name="flask" className="w-3.5 h-3.5 text-[#646E62]" />
                    <span>{t("diag_chemical_proto", "Synthetic Chemical Protocol")}</span>
                  </span>
                  <span className="text-[10px] bg-[#F3F5F0] text-[#646E62] px-2 py-0.2 rounded font-bold">{t("diag_targeted", "Targeted")}</span>
                </div>
                <p className="text-xs text-[#3E4F47] leading-relaxed">
                  {result.chemical_treatment || "Apply Propiconazole 25% EC @ 1 ml/L or Azoxystrobin 23% SC."}
                </p>
                </div>
              </SpotlightCard>
            </div>
          </FadeContent>

          {/* Prescription Specs */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 pt-1 text-center text-xs">
            <div className="bg-white p-3 rounded-xl border border-[#DCE2D5]">
              <div className="text-[10px] text-[#646E62] font-bold">{t("diag_dosage", "Recommended Dosage")}</div>
              <div className="font-extrabold text-[#252525] mt-0.5">{result.dosage || "200 ml / acre in 200L water"}</div>
            </div>
            <div className="bg-white p-3 rounded-xl border border-[#DCE2D5]">
              <div className="text-[10px] text-[#646E62] font-bold">{t("diag_spray_window", "Favorable Spray Window")}</div>
              <div className="font-extrabold text-[#3E4F47] mt-0.5">{result.spray_window || "Tomorrow 06:30 - 09:30 AM"}</div>
            </div>
            <div className="bg-white p-3 rounded-xl border border-[#DCE2D5]">
              <div className="text-[10px] text-[#646E62] font-bold">{t("diag_phi", "Pre-Harvest Interval (PHI)")}</div>
              <div className="font-extrabold text-[#646E62] mt-0.5">{result.phi_days || 21} Days</div>
            </div>
          </div>

          {/* MODEL FEEDBACK & SMS DISPATCH SECTION */}
          <div className="pt-4 border-t border-[#DCE2D5] grid grid-cols-1 md:grid-cols-2 gap-4">
            
            {/* Feedback Calibration */}
            <div className="bg-white p-4 rounded-xl border border-[#DCE2D5] space-y-2.5">
              <div className="flex items-center justify-between">
                <span className="text-xs font-extrabold text-[#252525]">{t("diag_feedback_title", "Model Accuracy Feedback")}</span>
                <span className="text-[10px] text-[#646E62]">Self-learning loop</span>
              </div>
              <p className="text-xs text-[#646E62]">
                {t("diag_feedback_sub", "Confirm or correct this diagnosis to update neural weights for your micro-region.")}
              </p>
              {feedbackSubmitted ? (
                <div className="p-2.5 bg-[#EBF2E4] border border-[#B8CFA6] rounded-lg text-xs font-bold text-[#425C31] flex items-center gap-2">
                  <span>✓</span> Feedback logged in telemetry audit log. Thank you!
                </div>
              ) : (
                <div className="flex gap-2 pt-1">
                  <button
                    onClick={() => handleFeedback(true)}
                    className="flex-1 py-1.5 px-3 bg-[#EBF2E4] hover:bg-[#DCE2D5] border border-[#B8CFA6] rounded-lg text-xs font-bold text-[#425C31] transition inline-flex items-center justify-center gap-1.5"
                  >
                    <AgroIcon name="thumbsUp" className="w-3.5 h-3.5" />
                    <span>{t("diag_feedback_accurate", "Accurate / Helpful")}</span>
                  </button>
                  <button
                    onClick={() => handleFeedback(false)}
                    className="flex-1 py-1.5 px-3 bg-[#FDF4E7] hover:bg-[#DCE2D5] border border-[#E8CCA4] rounded-lg text-xs font-bold text-[#9A6121] transition inline-flex items-center justify-center gap-1.5"
                  >
                    <AgroIcon name="thumbsDown" className="w-3.5 h-3.5" />
                    <span>{t("diag_feedback_incorrect", "Needs Correction")}</span>
                  </button>
                </div>
              )}
            </div>

            {/* Automated Hourly WhatsApp Briefings Active */}
            <div className="bg-[#F9FAF0] p-4 rounded-xl border border-[#DCE2D5] flex flex-col justify-between gap-2.5">
              <div className="space-y-1">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-extrabold text-[#252525] inline-flex items-center gap-1.5">
                    <AgroIcon name="message" className="w-3.5 h-3.5 text-[#5E7F47]" />
                    <span>{t("diag_auto_notif_title", "Automated WhatsApp Alerts")}</span>
                  </span>
                  <span className="text-[10px] bg-[#EBF2E4] text-[#425C31] border border-[#B8CFA6] px-2 py-0.5 rounded-full font-bold">
                    1x / Hour
                  </span>
                </div>
                <p className="text-xs text-[#646E62] leading-relaxed">
                  {t(
                    "diag_auto_notif_sub",
                    "This diagnosis is saved to your parcel record and automatically included in hourly WhatsApp briefings for your registered mobile."
                  )}
                </p>
              </div>
              <div className="flex items-center justify-between gap-2 text-[11px] text-[#3E4F47] bg-white px-3 py-2 rounded-lg border border-[#DCE2D5]">
                <span className="font-semibold">Registered Mobile</span>
                <span className="font-mono font-bold text-[#252525]">+91 {currentUser?.phone || notifTargetPhone || "9382657200"}</span>
              </div>
            </div>

          </div>

        </div>
      )}

    </div>
  );
}

// =========================================================================
// 5. GIS FARM MAP VIEW (100% Free Open-Source Maps: OSM & Topo)
// =========================================================================
function GeospatialView({ parcel, parcels = [], lang }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));
  const mapContainerRef = useRef(null);
  const mapInstanceRef = useRef(null);
  const tileLayerRef = useRef(null);
  const markersGroupRef = useRef(null);
  const buffersGroupRef = useRef(null);

  const [farms, setFarms] = useState([]);
  const [selectedFarm, setSelectedFarm] = useState(null);
  const [filter, setFilter] = useState("all");
  const [activeBasemap, setActiveBasemap] = useState("esri_sat");
  const [showBuffers, setShowBuffers] = useState(true);
  const [currentZoom, setCurrentZoom] = useState(parcels?.length > 0 ? 12.5 : 8.5);
  const [mapCenter, setMapCenter] = useState({ lat: parcel?.lat || 23.2324, lon: parcel?.lon || 87.8615 });
  const [mapReady, setMapReady] = useState(false);

  // 100% Free Open-Source Basemaps (Satellite first by default so fields are visually clear)
  const FREE_BASEMAPS = {
    esri_sat: {
      name: t("basemap_sat", "Open Satellite"),
      tag: t("basemap_sat_tag", "Orthophoto Field View"),
      icon: "satellite",
      url: "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}",
      attribution: 'Tiles &copy; Esri &mdash; Open GIS Community',
      maxZoom: 19,
    },
    osm: {
      name: t("basemap_osm", "OpenStreetMap"),
      tag: t("basemap_osm_tag", "Standard Open-Source"),
      icon: "map",
      url: "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright" target="_blank">OpenStreetMap</a> contributors',
      maxZoom: 19,
    },
    topo: {
      name: t("basemap_topo", "OpenTopoMap"),
      tag: t("basemap_topo_tag", "Contours & Watersheds"),
      icon: "mountain",
      url: "https://{s}.tile.opentopomap.org/{z}/{x}/{y}.png",
      subdomains: ["a", "b", "c"],
      attribution: '&copy; <a href="https://opentopomap.org" target="_blank">OpenTopoMap</a> (&copy; OSM)',
      maxZoom: 17,
    },
    osm_hot: {
      name: t("basemap_clean", "OSM Agro-Clean"),
      tag: t("basemap_clean_tag", "High-Contrast Pastel"),
      icon: "leaf",
      url: "https://{s}.tile.openstreetmap.fr/hot/{z}/{x}/{y}.png",
      subdomains: ["a", "b", "c"],
      attribution: '&copy; OpenStreetMap contributors, Humanitarian Style',
      maxZoom: 19,
    }
  };

  // Indian Agronomic Basin Regional Presets
  const INDIA_REGIONS = [
    { id: "all_india", icon: "globe", label: t("reg_all_india", "All India"), center: [22.50, 82.00], zoom: 5 },
    { id: "gangetic", icon: "leaf", label: t("reg_gangetic", "Gangetic Delta (WB)"), center: [23.2324, 87.8615], zoom: 9.5 },
    { id: "punjab", icon: "tractor", label: t("reg_punjab", "Punjab Canal (PB)"), center: [30.9010, 75.8573], zoom: 9.5 },
    { id: "narmada", icon: "leaf", label: t("reg_narmada", "Malwa Narmada (MP)"), center: [22.7196, 75.8577], zoom: 9 },
    { id: "deccan", icon: "leaf", label: t("reg_deccan", "Deccan Cotton (MH)"), center: [19.75, 75.71], zoom: 8.5 }
  ];

  // Fetch live farm points & overlay user's registered parcels
  useEffect(() => {
    window.AgriAPI.getGeospatialFarms().then((data) => {
      const ownPoints = (parcels || []).map((p) => ({
        farm_id: p.id,
        state: p.state || "India",
        district: p.district || p.shortName,
        block: `My Parcel: ${p.name}`,
        latitude: p.lat || 23.2324,
        longitude: p.lon || 87.8615,
        crop: p.crop,
        live_moisture_pct: p.soil_moisture || 48.0,
        live_temp_c: p.tempNum || 25.0,
        live_humidity_pct: p.humidityNum || 72,
        visual_diagnosis: `${p.crop} (${p.rawStage || "Active"})`,
        risk_score: parseFloat(p.sgi) >= 6 ? 68 : 28,
        risk_level: parseFloat(p.sgi) >= 6 ? "High" : "Optimal",
        acreage_hectares: Math.round((p.acreageNum || 2.5) * 0.4047 * 100) / 100,
        isOwnParcel: true,
      }));
      const regionalPoints = (Array.isArray(data) ? data : []).map((rf) => ({
        ...rf,
        isOwnParcel: Boolean(rf?.isOwnParcel),
      }));
      const combined = [...ownPoints, ...regionalPoints];
      setFarms(combined);
      const preferredOwn = ownPoints.find((op) => op.farm_id === parcel?.id) || ownPoints[0];
      if (preferredOwn) {
        setSelectedFarm(preferredOwn);
        if (mapInstanceRef.current) {
          mapInstanceRef.current.flyTo([preferredOwn.latitude, preferredOwn.longitude], 12.5, { duration: 1.0 });
        }
      } else if (combined.length > 0) {
        setSelectedFarm(combined[0]);
      }
    });
  }, [parcel?.id, parcels?.length]);

  // Initialize Leaflet Map with robust timing & cleanup
  useEffect(() => {
    let timer1, timer2, pollInterval;

    const initMap = () => {
      if (!mapContainerRef.current) return;
      if (mapInstanceRef.current) return;

      const container = mapContainerRef.current;
      const w = container.clientWidth || container.offsetWidth;
      const h = container.clientHeight || container.offsetHeight;

      // Ensure Leaflet has a non-zero DOM container before initializing
      if (w === 0 || h === 0) return;

      try {
        const initialCfg = FREE_BASEMAPS[activeBasemap] || FREE_BASEMAPS.esri_sat;

        const map = L.map(container, {
          center: [parcel?.lat || 23.2324, parcel?.lon || 87.8615],
          zoom: parcels?.length > 0 ? 12.5 : 8.5,
          minZoom: 4,
          maxZoom: 19,
          zoomControl: true,
          attributionControl: true,
        });

        const initialLayer = L.tileLayer(initialCfg.url, {
          maxZoom: initialCfg.maxZoom,
          attribution: initialCfg.attribution,
          subdomains: initialCfg.subdomains || "abc",
        }).addTo(map);

        mapInstanceRef.current = map;
        tileLayerRef.current = initialLayer;
        markersGroupRef.current = L.layerGroup().addTo(map);
        buffersGroupRef.current = L.layerGroup().addTo(map);

        map.on("moveend", () => {
          const c = map.getCenter();
          setMapCenter({ lat: parseFloat(c.lat.toFixed(4)), lon: parseFloat(c.lng.toFixed(4)) });
          setCurrentZoom(parseFloat(map.getZoom().toFixed(1)));
        });

        setMapReady(true);
        setTimeout(() => map.invalidateSize(), 150);
        setTimeout(() => map.invalidateSize(), 500);
      } catch (err) {
        console.warn("Leaflet Map init retry:", err);
      }
    };

    // Staged initialization ticks
    timer1 = setTimeout(initMap, 80);
    timer2 = setTimeout(initMap, 250);

    let attempts = 0;
    pollInterval = setInterval(() => {
      attempts++;
      if (mapInstanceRef.current || attempts > 15) {
        clearInterval(pollInterval);
      } else {
        initMap();
      }
    }, 200);

    const handleResize = () => {
      if (mapInstanceRef.current) {
        mapInstanceRef.current.invalidateSize();
      }
    };
    window.addEventListener("resize", handleResize);

    return () => {
      clearTimeout(timer1);
      clearTimeout(timer2);
      clearTimeout(pollInterval);
      window.removeEventListener("resize", handleResize);
      if (mapInstanceRef.current) {
        try {
          mapInstanceRef.current.remove();
        } catch (e) {}
        mapInstanceRef.current = null;
      }
    };
  }, []);

  // Switch Free Open-Source Basemap
  const switchBasemap = (key) => {
    setActiveBasemap(key);
    if (!mapInstanceRef.current || !FREE_BASEMAPS[key]) return;

    if (tileLayerRef.current) {
      mapInstanceRef.current.removeLayer(tileLayerRef.current);
    }

    const cfg = FREE_BASEMAPS[key];
    const opts = {
      maxZoom: cfg.maxZoom,
      attribution: cfg.attribution,
    };
    if (cfg.subdomains) opts.subdomains = cfg.subdomains;

    const newLayer = L.tileLayer(cfg.url, opts);
    newLayer.addTo(mapInstanceRef.current);
    tileLayerRef.current = newLayer;

    setTimeout(() => {
      if (mapInstanceRef.current) mapInstanceRef.current.invalidateSize();
    }, 100);
  };

  // Jump to Region
  const handleRegionJump = (region) => {
    if (mapInstanceRef.current) {
      mapInstanceRef.current.flyTo(region.center, region.zoom, { duration: 1.4 });
    }
  };

  // Render Markers & 5km Buffers
  useEffect(() => {
    if (!mapInstanceRef.current || !markersGroupRef.current || !buffersGroupRef.current) return;

    const markersGroup = markersGroupRef.current;
    const buffersGroup = buffersGroupRef.current;

    markersGroup.clearLayers();
    buffersGroup.clearLayers();

    if (farms && farms.length > 0) {
      farms.forEach((f) => {
        const isHigh = f.risk_level === "High" || f.risk_score > 60;
        const color = isHigh ? "#96473A" : "#5E7F47";
        const isSel = selectedFarm && selectedFarm.farm_id === f.farm_id;

        // 5 km Contagion Buffer Ring
        if (showBuffers) {
          L.circle([f.latitude, f.longitude], {
            radius: 5000,
            color: color,
            fillColor: color,
            fillOpacity: isSel ? 0.25 : 0.12,
            weight: isSel ? 2.5 : 1.5,
            dashArray: isHigh ? "6, 4" : "4, 6",
          }).addTo(buffersGroup);
        }

        // Precision Farm Marker
        const marker = L.circleMarker([f.latitude, f.longitude], {
          radius: isSel ? 10 : 8,
          fillColor: color,
          color: "#ffffff",
          weight: isSel ? 3 : 2,
          opacity: 1,
          fillOpacity: 0.95,
        }).addTo(markersGroup);

        const riskBadge = isHigh ? t("gis_risk_high", "High Risk") : t("gis_risk_normal", "Normal Risk");
        const farmIdLabel = t("gis_farm_id", "Farm ID");
        const cropLabel = t("gis_crop", "Crop");
        const haUnit = t("gis_unit_ha", "ha");
        const diagLabel = t("gis_diagnosis", "Diagnosis");
        const moistureLabel = t("gis_moisture", "Moisture");
        const tempLabel = t("gis_temp", "Temp");
        const riskLabel = t("gis_risk_label", "Risk");

        const ownershipLabel = f.isOwnParcel
          ? t("gis_my_farm_parcel", "MY FARM PARCEL")
          : t("gis_regional_node", "REGIONAL SURVEILLANCE NODE (NOT YOUR FARM)");
        const ownershipBg = f.isOwnParcel ? "#EBF2E4" : "#F3F5F0";
        const ownershipBorder = f.isOwnParcel ? "#B8CFA6" : "#DCE2D5";
        const ownershipText = f.isOwnParcel ? "#425C31" : "#646E62";

        marker.bindPopup(`
          <div style="font-family: 'Plus Jakarta Sans', sans-serif; font-size: 11px; padding: 4px; line-height: 1.4;">
            <div style="display:inline-block; margin-bottom:4px; padding:2px 6px; border-radius:4px; font-weight:800; font-size:9px; background:${ownershipBg}; color:${ownershipText}; border:1px solid ${ownershipBorder};">
              ${ownershipLabel}
            </div>
            <div style="font-size: 12px; font-weight: 800; color: #252525; border-bottom: 1px solid #DCE2D5; padding-bottom: 3px; margin-bottom: 4px;">
              ${f.district} • ${f.block}
            </div>
            <div style="color: #646E62;">${farmIdLabel}: <b>${f.farm_id}</b></div>
            <div style="color: #3E4F47;">${cropLabel}: <b>${f.crop}</b> (${f.acreage_hectares} ${haUnit})</div>
            <div style="color: #3E4F47;">${diagLabel}: <b>${f.visual_diagnosis}</b></div>
            <div style="color: #646E62; margin-top: 3px;">
              ${moistureLabel}: <b>${f.live_moisture_pct}%</b> • ${tempLabel}: <b>${f.live_temp_c}°C</b>
            </div>
            <div style="margin-top: 5px; padding: 2px 6px; border-radius: 4px; display: inline-block; font-weight: bold; font-size: 10px; background: ${isHigh ? '#FAF0ED' : '#EBF2E4'}; color: ${isHigh ? '#96473A' : '#425C31'}; border: 1px solid ${isHigh ? '#E8C4BE' : '#B8CFA6'};">
              ${riskLabel}: ${f.risk_score} / 100 (${riskBadge})
            </div>
          </div>
        `);

        marker.on("click", () => {
          setSelectedFarm(f);
        });
      });
    }
  }, [farms, showBuffers, selectedFarm, lang]);

  const handleFocusFarm = (f) => {
    setSelectedFarm(f);
    if (mapInstanceRef.current) {
      mapInstanceRef.current.flyTo([f.latitude, f.longitude], 12.5, { duration: 1.2 });
    }
  };

  const filteredFarms = farms.filter((f) => {
    if (filter === "high") return f.risk_level === "High" || f.risk_score > 60;
    if (filter === "low") return f.risk_level === "Low" || f.risk_score < 40;
    return true;
  });

  return (
    <div className="space-y-6">
      
      {/* HEADER CARD */}
      <div data-tour="geo-map" className="th-card p-6 space-y-4">
        
        {/* Title & Coordinates */}
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#DCE2D5] pb-3">
          <div>
            <h2 className="text-xl font-extrabold text-[#252525]">
              <BlurText text={t("gis_farm_map_title", "GIS Farm Map & Geospatial Surveillance")} delay={40} duration={360} />
            </h2>
            <p className="text-xs text-[#646E62] mt-0.5">
              {t("gis_farm_map_subtitle", "High-definition OpenStreetMap & OpenTopoMap tile grid tracking Indian crop corridors and 5 km contagion zones.")}
            </p>
          </div>

          <div className="flex items-center gap-2">
            <span className="text-xs font-mono font-bold bg-[#F3F5F0] text-[#3E4F47] px-3 py-1.5 rounded-xl border border-[#DCE2D5] inline-flex items-center gap-1.5 tabular-nums">
              <AgroIcon name="pin" className="w-3.5 h-3.5 text-[#5E7F47]" />
              <span>{mapCenter.lat}°N, {mapCenter.lon}°E ({t("gis_zoom", "Zoom")}: {currentZoom}x)</span>
            </span>
          </div>
        </div>

        {/* OPEN-SOURCE BASEMAP SWITCHER & REGIONAL PRESETS BAR */}
        <div data-tour="geo-layers" className="flex flex-wrap items-center justify-between gap-3 bg-[#F3F5F0] p-3 rounded-xl border border-[#DCE2D5]">
          
          {/* Basemap Switcher */}
          <div className="flex items-center gap-2 flex-wrap">
            <span className="text-[11px] font-extrabold text-[#646E62] uppercase tracking-wider">
              {t("gis_open_map_layer", "Open Map Layer:")}
            </span>
            <div className="flex flex-wrap gap-1">
              {Object.entries(FREE_BASEMAPS).map(([key, cfg]) => {
                const isAct = activeBasemap === key;
                return (
                  <button
                    key={key}
                    data-tour={key === "esri_sat" ? "geo-satellite-btn" : undefined}
                    onClick={() => switchBasemap(key)}
                    className={`px-2.5 py-1 rounded-lg text-xs font-bold transition flex items-center gap-1.5 ${
                      isAct
                        ? "bg-[#5E7F47] text-white shadow-xs"
                        : "bg-white text-[#3E4F47] hover:bg-[#DCE2D5]/50 border border-[#DCE2D5]"
                    }`}
                  >
                    <AgroIcon name={cfg.icon} />
                    <span>{cfg.name}</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* 5km Buffer Toggle */}
          <button
            onClick={() => setShowBuffers(!showBuffers)}
            className={`px-3 py-1 rounded-lg text-xs font-bold transition flex items-center gap-1.5 border ${
              showBuffers
                ? "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6]"
                : "bg-white text-[#646E62] border-[#DCE2D5]"
            }`}
          >
            <span>{showBuffers ? "✓" : "○"}</span>
            <span>{t("gis_buffers_toggle", "5 km Contagion Buffers")}</span>
          </button>
        </div>

        {/* INDIA REGIONAL BASIN PRESET PILLS */}
        <div className="flex items-center gap-2 flex-wrap pt-1">
          <span className="text-[11px] font-extrabold text-[#646E62] uppercase tracking-wider">
            {t("gis_presets_label", "India Basin Presets:")}
          </span>
          {INDIA_REGIONS.map((reg) => (
            <button
              key={reg.id}
              onClick={() => handleRegionJump(reg)}
              className="px-2.5 py-1 rounded-lg text-xs font-semibold bg-white hover:bg-[#F3F5F0] border border-[#DCE2D5] text-[#3E4F47] transition inline-flex items-center gap-1.5"
            >
              <AgroIcon name={reg.icon || "pin"} className="w-3.5 h-3.5 text-[#5E7F47]" />
              <span>{reg.label}</span>
            </button>
          ))}
        </div>

        {/* MAP & SIDEBAR GRID */}
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 pt-2">
          
          {/* MAP CANVAS (8 COLS) WITH EXPLICIT PIXEL HEIGHT */}
          <div
            className="lg:col-span-8 rounded-2xl overflow-hidden border border-[#DCE2D5] bg-[#F3F5F0] relative shadow-inner"
            style={{ height: "520px", minHeight: "520px" }}
          >
            {/* The Actual Leaflet Map Viewport */}
            <div
              ref={mapContainerRef}
              id="gisLeafletMap"
              style={{
                width: "100%",
                height: "520px",
                minHeight: "520px",
                position: "relative",
                zIndex: 10,
                backgroundColor: "#F3F5F0",
              }}
            ></div>

            {/* Fallback & Layer Badge */}
            <div className="absolute bottom-3 left-3 z-20 bg-white/95 backdrop-blur-xs border border-[#DCE2D5] rounded-xl px-3 py-1.5 text-[10px] font-bold text-[#3E4F47] shadow-sm flex items-center gap-2">
              <span className="w-2 h-2 rounded-full bg-[#88A76E] animate-pulse"></span>
              <span>{t("gis_layer_status", "Layer")}: {FREE_BASEMAPS[activeBasemap].name} ({FREE_BASEMAPS[activeBasemap].tag})</span>
            </div>
          </div>

          {/* PARCEL LIST (4 COLS) */}
          <div className="lg:col-span-4 space-y-3 flex flex-col" style={{ height: "520px" }}>
            
            <div className="flex items-center justify-between pb-1 shrink-0 gap-2">
              <div className="min-w-0">
                <span className="text-xs font-extrabold text-[#646E62] uppercase tracking-wider block">
                  {t("gis_parcels_title", "Indian Farm Parcels")} ({filteredFarms.length})
                </span>
                <span className="text-[10px] font-semibold text-[#646E62] block truncate">
                  {(parcels || []).length > 0
                    ? `${(parcels || []).length} ${t("gis_my_parcels_count", "My Parcels")} • Regional IoT Nodes`
                    : t("gis_zero_personal_parcels", "0 Personal Parcels • Showing Regional Surveillance Nodes")}
                </span>
              </div>
              <div className="flex gap-1 text-[11px]">
                <button
                  onClick={() => setFilter("all")}
                  className={`px-2 py-0.5 rounded font-bold ${filter === "all" ? "bg-[#5E7F47] text-white" : "text-[#646E62]"}`}
                >
                  {t("all", "All")}
                </button>
                <button
                  onClick={() => setFilter("high")}
                  className={`px-2 py-0.5 rounded font-bold ${filter === "high" ? "bg-[#646E62] text-white" : "text-[#646E62]"}`}
                >
                  {t("gis_filter_outbreaks", "Outbreaks")}
                </button>
              </div>
            </div>

            <div className="flex-1 min-h-0">
              <AnimatedList
                items={filteredFarms}
                selectedIndex={filteredFarms.findIndex((f) => selectedFarm && selectedFarm.farm_id === f.farm_id)}
                onItemSelect={(f) => handleFocusFarm(f)}
                selectOnHover={false}
                enableArrowNavigation={true}
                animation="fade"
                animateOnce={true}
                stagger={0.03}
                showGradients={true}
                fadeSize={32}
                displayScrollbar={true}
                frame={false}
                theme="auto"
                accentColor="#88A76E"
                radius={12}
                gap={10}
                width="100%"
                maxHeight={472}
                itemClassName="animated-list__item--custom"
                renderItem={(f) => {
                  const isHigh = f.risk_level === "High" || f.risk_score > 60;
                  return (
                    <div className="space-y-1.5">
                      <div className="flex items-center justify-between gap-2">
                        <span className={`text-[9px] font-extrabold uppercase tracking-wide px-1.5 py-0.5 rounded border ${
                          f.isOwnParcel
                            ? "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6]"
                            : "bg-[#F3F5F0] text-[#646E62] border-[#DCE2D5]"
                        }`}>
                          {f.isOwnParcel ? t("gis_my_farm_parcel", "MY FARM PARCEL") : t("gis_regional_node_short", "REGIONAL NODE (NOT YOUR FARM)")}
                        </span>
                      </div>
                      <div className="flex items-center justify-between">
                        <span className="text-xs font-bold text-[#252525]">{f.district} • {f.block}</span>
                        <span className={`text-[10px] font-bold px-2 py-0.2 rounded-full border ${
                          isHigh
                            ? "bg-[#FAF0ED] text-[#96473A] border-[#E8C4BE]"
                            : "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6]"
                        }`}>
                          {isHigh ? t("gis_risk_high", "High Risk") : t("gis_risk_normal", "Normal Risk")}
                        </span>
                      </div>

                      <div className="text-xs text-[#3E4F47]">
                        {t("gis_crop", "Crop")}: <b>{f.crop}</b> • {f.acreage_hectares} {t("gis_unit_ha", "ha")}
                      </div>

                      <div className="grid grid-cols-2 gap-2 text-[11px] pt-1 border-t border-[#DCE2D5] text-[#646E62]">
                        <div>{t("gis_moisture", "Moisture")}: <b>{f.live_moisture_pct}%</b></div>
                        <div>{t("gis_temp", "Temp")}: <b>{f.live_temp_c}°C</b></div>
                      </div>

                      <div className="text-[10px] text-[#3E4F47] font-bold truncate">
                        {t("gis_diagnosis", "Diagnosis")}: {f.visual_diagnosis}
                      </div>
                    </div>
                  );
                }}
              />
            </div>

          </div>

        </div>

      </div>
    </div>
  );
}
function AnalyticsView({ parcel, liveForecast: parentLiveForecast, dailyPrediction: parentPrediction, onDailyPredictionUpdated, lang }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));
  const [predData, setPredData] = useState(parentPrediction || null);
  const [syncingPred, setSyncingPred] = useState(false);
  const [weatherTimeline, setWeatherTimeline] = useState([]);
  const [mandiPrices, setMandiPrices] = useState([]);
  const [marketMeta, setMarketMeta] = useState({ source: "Agmarknet + Futures Live", usd_inr: 92.4, last_updated_iso: null, live: true });
  const [syncingMarket, setSyncingMarket] = useState(false);
  const [forecastSource, setForecastSource] = useState("Open-Meteo Live API");
  const [forecastUpdatedIso, setForecastUpdatedIso] = useState(null);

  useEffect(() => {
    if (parentPrediction) setPredData(parentPrediction);
  }, [parentPrediction]);

  const mapForecastTimeline = (arr) => arr.map((d, i) => ({
    day: d.day_label || d.date,
    isToday: Boolean(d.is_today || i === 0),
    tempNow: d.temp_now_c ?? null,
    temp: d.temp_max_c,
    tempMin: d.temp_min_c,
    humidity: d.rh_now_pct ?? d.humidity_mean_pct,
    windMax: d.wind_now_kmh ?? d.wind_max_kmh,
    rainfall: d.rain_mm,
    canSpray: d.can_spray,
    verdict: d.spray_verdict,
    predictedSgi: d.predicted_sgi,
    infectionProb: d.infection_probability_pct,
  }));

  const fetchRealtimeForecast = async (forceRefresh = false) => {
    if (forceRefresh) setSyncingPred(true);
    try {
      const data = await window.AgriAPI.getDailyPredictions({
        farm_id: parcel?.id || "farm_wb_01",
        lat: parcel?.lat,
        lon: parcel?.lon,
        crop: parcel?.crop || "Wheat",
        sowing_date: parcel?.rawSowingDate || parcel?.sowingDate || "",
        state: parcel?.state || "",
        district: parcel?.district || "",
        force: forceRefresh,
      });
      if (data) {
        setPredData(data);
        if (onDailyPredictionUpdated) onDailyPredictionUpdated(data);
        if (Array.isArray(data.forecast_7d) && data.forecast_7d.length > 0) {
          setWeatherTimeline(mapForecastTimeline(data.forecast_7d));
          setForecastSource(data.weather_source || "Open-Meteo Live API");
          setForecastUpdatedIso(data.last_updated_iso || new Date().toISOString());
        }
        return true;
      }
    } finally {
      if (forceRefresh) setSyncingPred(false);
    }
    return false;
  };

  const fetchRealtimeMarket = async (forceRefresh = false) => {
    if (forceRefresh) setSyncingMarket(true);
    try {
      const bundle = await window.AgriAPI.getMarketPricesLive({
        limit: 12,
        activeCrop: parcel?.crop || "",
        force: forceRefresh,
      });
      if (bundle && Array.isArray(bundle.items)) {
        setMandiPrices(bundle.items);
        setMarketMeta({
          source: bundle.source || "Agmarknet + CBOT Live",
          usd_inr: bundle.usd_inr || 92.4,
          last_updated_iso: bundle.last_updated_iso || new Date().toISOString(),
          live: Boolean(bundle.live),
        });
      }
    } finally {
      if (forceRefresh) setSyncingMarket(false);
    }
  };

  // Real-time initial fetch + 45s Forecast & 30s Market auto-polling
  useEffect(() => {
    let active = true;
    const initAll = async () => {
      const ok = await fetchRealtimeForecast(false);
      if (active && !ok && parentLiveForecast?.daily_forecast?.length > 0) {
        setWeatherTimeline(mapForecastTimeline(parentLiveForecast.daily_forecast));
        setForecastSource(parentLiveForecast.source || "Open-Meteo Live API");
        setForecastUpdatedIso(parentLiveForecast.last_updated_iso || new Date().toISOString());
      }
      if (active) await fetchRealtimeMarket(false);
    };
    initAll();

    const weatherTimer = window.setInterval(() => {
      if (document.visibilityState === "visible") fetchRealtimeForecast(true);
    }, 45000);
    const marketTimer = window.setInterval(() => {
      if (document.visibilityState === "visible") fetchRealtimeMarket(true);
    }, 30000);
    return () => {
      active = false;
      window.clearInterval(weatherTimer);
      window.clearInterval(marketTimer);
    };
  }, [parcel?.id, parcel?.lat, parcel?.lon, parcel?.crop, parcel?.rawSowingDate]);

  const handleSyncPredictionNow = () => fetchRealtimeForecast(true);

  // Fallback derived epidemiological metrics if backend is momentarily offline
  const curTemp = predData?.current_prediction?.ambient_temp_c ?? parentLiveForecast?.temperature ?? parcel?.tempNum ?? 24.5;
  const curHum = predData?.current_prediction?.relative_humidity_pct ?? parentLiveForecast?.humidity ?? parcel?.humidityNum ?? 78;
  const curWet = predData?.current_prediction?.estimated_wet_hours ?? parentLiveForecast?.wet_hours_24h ?? 4.0;
  const dewPt = predData?.current_prediction?.dew_point_c ?? Math.round((curTemp - (100 - curHum) / 5) * 10) / 10;
  const dpdVal = predData?.current_prediction?.dew_point_depression_c ?? Math.max(0, Math.round((curTemp - dewPt) * 10) / 10);
  const sgiVal = Number(predData?.current_prediction?.sporulation_index ?? parentLiveForecast?.sgi ?? parseFloat(parcel?.sgi) ?? 3.4);
  const infProb = Number(predData?.current_prediction?.infection_probability_pct ?? Math.min(95, Math.max(5, Math.round(sgiVal * 9.5))));
  const riskLevel = predData?.current_prediction?.risk_level || (sgiVal >= 6.8 ? "High" : sgiVal >= 4.2 ? "Moderate" : "Low");
  const dominantPathogen = predData?.current_prediction?.dominant_pathogen || parcel?.commonDisease || "Foliar Rust / Blight";
  const onsetWindow = predData?.current_prediction?.days_to_symptoms || (sgiVal >= 6.8 ? "48 - 72 hours" : "Low spore germination velocity");
  const recAction = predData?.current_prediction?.recommended_action || parcel?.preventiveMeasure || "Routine field monitoring every 3 days";
  const phenObj = predData?.phenology || calcPhenologyProgress(parcel?.rawSowingDate || parcel?.sowingDate, parcel?.crop);
  const lastUpdatedLabel = predData?.last_updated_iso
    ? new Date(predData.last_updated_iso).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })
    : "Auto";
  const combinedSeries = [
    ...(Array.isArray(predData?.history_series) ? predData.history_series.slice(-5).map((h, i, arr) => ({
      label: i === arr.length - 1 ? "Today" : (h.day_label || h.date).slice(0, 6),
      sgi: Number(h.sgi || 0),
      prob: Number(h.infection_probability_pct || 0),
      kind: i === arr.length - 1 ? "today" : "history",
      date: h.date,
    })) : []),
    ...(Array.isArray(predData?.forecast_7d) ? predData.forecast_7d.slice(1, 7).map((f) => ({
      label: (f.day_label || f.date).slice(0, 6),
      sgi: Number(f.predicted_sgi || 0),
      prob: Number(f.infection_probability_pct || 0),
      kind: "forecast",
      date: f.date,
    })) : []),
  ];

  return (
    <div className="space-y-6">
      
      {/* AUTONOMOUS DAILY FUNGAL SPORULATION & DISEASE PREDICTION ENGINE */}
      <div data-tour="analytics-main" className="th-card p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#DCE2D5] pb-3">
          <div>
            <h2 className="text-xl font-extrabold text-[#252525]">
              <BlurText text={t("climate_sim_title", "Autonomous Daily Disease & Sporulation Model")} delay={40} duration={360} />
            </h2>
            <p className="text-xs text-[#646E62]">
              {t("climate_sim_sub", "Self-updating epidemiological & thermal prediction engine synced daily from live meteorological feeds.")}
            </p>
          </div>
          <div className="flex items-center gap-2 flex-wrap">
            <span className="text-[11px] font-bold bg-[#EBF2E4] px-3 py-1 rounded-full border border-[#B8CFA6]">
              <ShinyText text={t("climate_first_principles", "Auto-Updating EpiGDD Engine")} variant="olive" speed={4.5} /> • <span className="text-[#425C31]">{predData?.as_of_date || new Date().toISOString().slice(0, 10)}</span>
            </span>
            <button
              type="button"
              data-tour="analytics-sync-btn"
              onClick={handleSyncPredictionNow}
              disabled={syncingPred}
              className="px-3 py-1 rounded-full bg-white border border-[#DCE2D5] hover:border-[#88A76E] text-[11px] font-bold text-[#3E4F47] transition disabled:opacity-50"
            >
              {syncingPred ? "Syncing..." : t("climate_sync_now", "Sync Now")} ({lastUpdatedLabel})
            </button>
          </div>
        </div>

        {/* Live Auto-Tracked Microclimate & Crop Thermal Drivers (Zero Manual Input) */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 pt-1">
          <div className="p-3.5 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5] space-y-1">
            <div className="text-[11px] font-bold text-[#646E62]">{t("climate_temp", "Ambient Temperature")}</div>
            <div className="text-xl font-extrabold text-[#252525] tabular-nums">
              <CountUp to={Number(curTemp) || 0} decimals={1} suffix="°C" duration={0.6} trigger="load" />
            </div>
            <div className="text-[10px] text-[#3E4F47]">
              Crop Optimum: <b>{predData?.current_prediction?.crop_disease_temp_opt_c ?? 22}°C</b>
            </div>
          </div>

          <div className="p-3.5 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5] space-y-1">
            <div className="text-[11px] font-bold text-[#646E62]">{t("climate_humidity", "Relative Humidity")}</div>
            <div className="text-xl font-extrabold text-[#252525] tabular-nums">
              <CountUp to={Number(curHum) || 0} decimals={0} suffix="%" duration={0.6} trigger="load" />
            </div>
            <div className="text-[10px] text-[#3E4F47] tabular-nums">
              Dew Point: <b>{dewPt}°C</b> (ΔT {dpdVal}°C)
            </div>
          </div>

          <div className="p-3.5 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5] space-y-1">
            <div className="text-[11px] font-bold text-[#646E62]">{t("climate_leaf_wetness", "Leaf Wetness Duration")}</div>
            <div className="text-xl font-extrabold text-[#252525] tabular-nums">
              <CountUp to={Number(curWet) || 0} suffix=" hrs/24h" duration={0.6} trigger="load" />
            </div>
            <div className="text-[10px] text-[#3E4F47] tabular-nums">
              Soil Moisture: <b>{predData?.current_prediction?.soil_moisture_pct ?? parcel?.soil_moisture ?? 48}%</b>
            </div>
          </div>

          <div className="p-3.5 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5] space-y-1">
            <div className="text-[11px] font-bold text-[#646E62]">{t("climate_gdd_driver", "Thermal Accumulation (GDD)")}</div>
            <div className="text-xl font-extrabold text-[#425C31] tabular-nums">
              <CountUp to={Number(phenObj.gdd_today ?? 12.5)} prefix="+" decimals={1} suffix=" °C·d" duration={0.6} trigger="load" />
            </div>
            <div className="text-[10px] text-[#3E4F47] tabular-nums">
              Day <b>{phenObj.days_elapsed ?? phenObj.daysElapsed}/{phenObj.total_days ?? phenObj.totalDays}</b> ({phenObj.gdd_cumulative ?? 640} °C·d total)
            </div>
          </div>
        </div>

        {/* Dynamic Auto-Predicted Readout Card */}
        <div className="p-4 bg-white rounded-xl border border-[#DCE2D5] flex flex-wrap items-center justify-between gap-4">
          <div className="max-w-xl space-y-1.5">
            <div className="text-xs font-bold text-[#646E62]">{t("climate_sgi_title", "Predicted Sporulation Growth Index (SGI)")}</div>
            <div className="flex items-baseline gap-4 flex-wrap">
              <div className="text-3xl font-extrabold text-[#252525] tabular-nums">
                <CountUp to={sgiVal} decimals={1} duration={0.6} easing="easeOut" trigger="load" replayOnHover /> <span className="text-sm font-semibold text-[#646E62]">/ 10.0</span>
              </div>
              <div className="text-xs font-bold text-[#425C31] bg-[#EBF2E4] px-2.5 py-0.5 rounded-full border border-[#B8CFA6] tabular-nums">
                {t("climate_infection_prob", "Infection Probability")}: <CountUp to={infProb} decimals={1} suffix="%" duration={0.6} trigger="load" />
              </div>
            </div>
            <div className="text-xs text-[#3E4F47] font-semibold">
              {t("climate_dominant_pathogen", "Target Crop Pathogen")}: <span className="font-bold text-[#252525]">{dominantPathogen}</span>
            </div>
            <div className="text-xs text-[#646E62]">
              {t("climate_status", "Status")}: <span className="font-bold text-[#252525]">{onsetWindow}</span>
            </div>
          </div>

          <div className="text-right space-y-1.5 max-w-sm ml-auto">
            <span className={`inline-block text-xs font-extrabold px-3 py-1 rounded-full border ${
              riskLevel === "High"
                ? "bg-[#FAF0ED] text-[#96473A] border-[#E8C4BE]"
                : riskLevel === "Moderate"
                ? "bg-[#FDF4E7] text-[#9A6121] border-[#E8CCA4]"
                : "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6]"
            }`}>
              {riskLevel} {t("climate_urgency", "Pathogen Urgency")}
            </span>
            <div className="text-xs text-[#646E62] leading-snug">{recAction}</div>
            <div className="text-[10px] font-semibold text-[#646E62]">
              Model: <b>{predData?.model_version || "AGROVISION-EpiGDD-v2.4"}</b> • Store: <code>daily_predictions.json</code>
            </div>
          </div>
        </div>

        {/* Multi-Day Tracked History & 7-Day Forward SGI Trajectory */}
        {combinedSeries.length > 0 && (
          <div className="p-4 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5] space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs font-bold text-[#252525]">{t("climate_trajectory_title", "Tracked Multi-Day History & 7-Day SGI Trajectory")}</span>
              <div className="flex items-center gap-3 text-[10px] font-semibold text-[#646E62]">
                <span className="flex items-center gap-1"><span className="w-2 h-2 rounded-sm bg-[#B8CFA6]"></span> {agroTr(lang, "Tracked History", "पिछला रिकॉर्ड", "ਪਿਛਲਾ ਰਿਕਾਰਡ")}</span>
                <span className="flex items-center gap-1"><span className="w-2 h-2 rounded-sm bg-[#5E7F47]"></span> {agroTr(lang, "Today Live", "आज लाइव", "ਅੱਜ ਲਾਈਵ")}</span>
                <span className="flex items-center gap-1"><span className="w-2 h-2 rounded-sm bg-[#C98842]"></span> {agroTr(lang, "Forward Forecast", "आगामी पूर्वानुमान", "ਅਗਲੀ ਭਵਿੱਖਬਾਣੀ")}</span>
              </div>
            </div>
            <div className="overflow-x-auto pb-1">
              <div className="grid grid-cols-11 gap-1.5 sm:gap-2 items-end h-28 pt-2 min-w-[420px] sm:min-w-0">
              {combinedSeries.map((pt, i) => {
                const barPct = Math.max(12, Math.min(100, Math.round((pt.sgi / 10.0) * 100)));
                const barColor =
                  pt.kind === "today" ? "#5E7F47" :
                  pt.kind === "forecast" ? (pt.sgi >= 6.8 ? "#96473A" : "#C98842") :
                  "#B8CFA6";
                return (
                  <div key={pt.date + i} className="flex flex-col items-center justify-end h-full gap-1">
                    <span className="text-[9px] font-bold text-[#3E4F47] tabular-nums">{pt.sgi.toFixed(1)}</span>
                    <div
                      className="w-full max-w-[28px] rounded-t-md transition-all duration-500"
                      style={{ height: `${barPct}%`, backgroundColor: barColor }}
                      title={`${pt.date}: SGI ${pt.sgi} • Infection Prob ${pt.prob}% (${pt.kind})`}
                    ></div>
                    <span className={`text-[9px] font-bold truncate max-w-full ${pt.kind === "today" ? "text-[#425C31]" : "text-[#646E62]"}`}>
                      {pt.label}
                    </span>
                  </div>
                );
              })}
              </div>
            </div>
          </div>
        )}
      </div>

      {/* 7-DAY MICROCLIMATE TREND CARDS */}
      <div className="th-card p-4 sm:p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#DCE2D5] pb-3">
          <div>
            <h3 className="text-sm font-extrabold text-[#252525]">{t("climate_7day_title", "7-Day Microclimate Forecast & Spray Windows")}</h3>
            <p className="text-xs text-[#646E62]">{t("climate_7day_sub", "Atmospheric inversion and dew point monitoring")}</p>
          </div>
          <div className="flex items-center gap-2 flex-wrap">
            <span className="inline-flex items-center gap-1.5 text-[11px] font-bold bg-[#EBF2E4] text-[#425C31] px-2.5 py-0.5 rounded-full border border-[#B8CFA6]">
              <span className="w-1.5 h-1.5 rounded-full bg-[#5E7F47] animate-pulse"></span>
              LIVE • {forecastUpdatedIso ? new Date(forecastUpdatedIso).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit", second: "2-digit" }) : lastUpdatedLabel}
            </span>
            <span className="text-xs font-bold text-[#3E4F47]">{forecastSource}</span>
            <button
              type="button"
              onClick={() => fetchRealtimeForecast(true)}
              disabled={syncingPred}
              className="px-2.5 py-1 rounded-lg bg-[#F3F5F0] border border-[#DCE2D5] hover:border-[#88A76E] text-[11px] font-bold text-[#3E4F47] transition disabled:opacity-50"
            >
              {syncingPred ? agroTr(lang, "Updating...", "अपडेट हो रहा है...", "ਅੱਪਡੇਟ ਹੋ ਰਿਹਾ ਹੈ...") : agroTr(lang, "Refresh", "रीफ़्रेश", "ਰੀਫ੍ਰੈਸ਼")}
            </button>
          </div>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-2.5 sm:gap-3">
          {(weatherTimeline.length > 0 ? weatherTimeline : Array.from({ length: 7 }, (_, dIdx) => {
            const dt = new Date(Date.now() + dIdx * 86400000);
            const doy = Math.floor((dt - new Date(dt.getFullYear(), 0, 0)) / 86400000);
            const tDay = Math.round((24.5 + Math.sin(doy * 0.45) * 1.4) * 10) / 10;
            const rhDay = Math.round(74 + Math.cos(doy * 0.38) * 6);
            return {
              day: dt.toLocaleDateString("en-IN", { weekday: "short", day: "numeric", month: "short" }),
              isToday: dIdx === 0,
              tempNow: dIdx === 0 ? curTemp : null,
              temp: tDay,
              humidity: rhDay,
              rainfall: rhDay > 80 ? 1.8 : 0.0,
              canSpray: rhDay <= 80,
              predictedSgi: dIdx === 0 ? sgiVal : Math.round(Math.max(1.2, (rhDay - 55) * 0.16) * 10) / 10,
            };
          })).map((w, idx) => {
            const isWet = w.canSpray === false || w.rainfall > 1.0;
            return (
            <SpotlightCard
              key={idx}
              theme="light"
              spotlightColor={isWet ? "#96473A" : "#5E7F47"}
              intensity={0.14}
              borderGlow={0.45}
              proximity={60}
              className="text-center transition"
              style={{
                padding: "0.75rem",
                borderRadius: "0.75rem",
                "--spotlight-card-surface": isWet ? "rgba(250, 240, 237, 0.45)" : (w.isToday ? "#EBF2E4" : "#F3F5F0"),
                "--spotlight-card-border": isWet ? "#E8C4BE" : (w.isToday ? "#88A76E" : "#DCE2D5"),
                "--spotlight-card-shadow": "none",
              }}
            >
              <div className="space-y-1">
              <div className="text-xs font-extrabold text-[#252525] flex items-center justify-center gap-1">
                <span>{w.day}</span>
                {w.isToday && <span className="text-[8px] font-extrabold bg-[#5E7F47] text-white px-1 rounded">NOW</span>}
              </div>
              <div className="text-lg font-extrabold text-[#3E4F47] tabular-nums">
                {w.isToday && w.tempNow != null ? `${w.tempNow}°` : `${w.temp}°`}
              </div>
              {w.isToday && w.tempNow != null ? (
                <div className="text-[9px] text-[#646E62] tabular-nums">Hi {w.temp}° / Lo {w.tempMin}°</div>
              ) : (
                w.tempMin != null && <div className="text-[9px] text-[#646E62] tabular-nums">Min {w.tempMin}°</div>
              )}
              <div className="text-[10px] text-[#646E62] tabular-nums">RH: {w.humidity}%</div>
              {w.predictedSgi != null && (
                <div className="text-[10px] font-bold text-[#9A6121] tabular-nums">SGI {w.predictedSgi}</div>
              )}
              <div className={`text-[10px] font-bold pt-1 border-t border-[#DCE2D5] inline-flex items-center justify-center gap-1 w-full ${isWet ? "text-[#96473A]" : "text-[#425C31]"}`}>
                <span className={`w-1.5 h-1.5 rounded-full ${isWet ? "bg-[#96473A]" : "bg-[#5E7F47]"}`}></span>
                <span>{isWet ? t("climate_wet", "Hold Spray") : t("climate_spray_ok", "Spray OK")}</span>
              </div>
              </div>
            </SpotlightCard>
            );
          })}
        </div>
      </div>

      {/* MANDI MARKET COMMODITY PRICES TABLE */}
      <div data-tour="analytics-mandi" className="th-card p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#DCE2D5] pb-3">
          <div>
            <h3 className="text-sm font-extrabold text-[#252525]">{t("climate_mandi_title", "Mandi Commodity Real-Time Market Prices")}</h3>
            <p className="text-xs text-[#646E62]">{t("climate_mandi_sub", "Government Minimum Support Price (MSP) vs Real Mandi Spot Rates")}</p>
          </div>
          <div className="flex items-center gap-2 flex-wrap">
            <span className="inline-flex items-center gap-1.5 text-[11px] font-bold bg-[#EBF2E4] text-[#425C31] px-2.5 py-0.5 rounded-full border border-[#B8CFA6]">
              <span className="w-1.5 h-1.5 rounded-full bg-[#5E7F47] animate-pulse"></span>
              LIVE • {marketMeta.last_updated_iso ? new Date(marketMeta.last_updated_iso).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit", second: "2-digit" }) : "Auto (30s)"}
            </span>
            <span className="text-[11px] font-bold text-[#3E4F47] tabular-nums">
              USD/INR ₹{marketMeta.usd_inr || 92.4}
            </span>
            <span className="text-[11px] font-semibold text-[#646E62]">{t("climate_rates_unit", "Rates per Quintal (100 kg)")}</span>
            <button
              type="button"
              data-tour="mandi-refresh-btn"
              onClick={() => fetchRealtimeMarket(true)}
              disabled={syncingMarket}
              className="px-2.5 py-1 rounded-lg bg-[#F3F5F0] border border-[#DCE2D5] hover:border-[#88A76E] text-[11px] font-bold text-[#3E4F47] transition disabled:opacity-50"
            >
              {syncingMarket ? agroTr(lang, "Fetching...", "ला रहे हैं...", "ਲਿਆ ਰਹੇ ਹਾਂ...") : agroTr(lang, "Refresh", "रीफ़्रेश", "ਰੀਫ੍ਰੈਸ਼")}
            </button>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead>
              <tr className="border-b border-[#DCE2D5] text-[#646E62] font-bold">
                <th className="pb-2.5">{t("climate_th_commodity", "Crop Commodity")}</th>
                <th className="pb-2.5">{t("climate_th_msp", "Govt MSP (₹)")}</th>
                <th className="pb-2.5">{t("climate_th_spot", "Mandi Spot Price (₹)")}</th>
                <th className="pb-2.5">{t("climate_th_trend", "Market Trend")}</th>
                <th className="pb-2.5">{agroTr(lang, "Live Source / Reporting", "लाइव स्रोत / मंडी रिपोर्ट", "ਲਾਈਵ ਸਰੋਤ / ਮੰਡੀ ਰਿਪੋਰਟ")}</th>
                <th className="pb-2.5 text-right">{t("climate_th_demand", "Demand Outlook")}</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#DCE2D5]/50">
              {mandiPrices.map((m, idx) => {
                const actCropLower = (parcel?.crop || "").toLowerCase();
                const isActiveCrop = actCropLower && (m.crop.toLowerCase() === actCropLower || (actCropLower === "paddy" && m.crop.toLowerCase() === "rice"));
                const isUp = Number(m.change_pct || 0) > 0.25 || String(m.price_trend || "").includes("+");
                const isDown = Number(m.change_pct || 0) < -0.25 || String(m.price_trend || "").includes("Downward");
                return (
                <tr key={m.crop + idx} className={`transition ${isActiveCrop ? "bg-[#EBF2E4]/55" : "hover:bg-[#F3F5F0]"}`}>
                  <td className="py-3 font-bold text-[#252525]">
                    <span>{m.crop}</span>
                    {isActiveCrop && (
                      <span className="ml-2 text-[9px] font-extrabold bg-[#5E7F47] text-white px-1.5 py-0.5 rounded">{agroTr(lang, "My Parcel", "मेरा खेत", "ਮੇਰਾ ਖੇਤ")}</span>
                    )}
                  </td>
                  <td className="py-3 font-mono text-[#646E62] tabular-nums">₹{m.msp_inr}</td>
                  <td className="py-3 font-mono font-extrabold text-[#252525] tabular-nums">₹{m.current_mandi_price}</td>
                  <td className={`py-3 font-bold tabular-nums ${isUp ? "text-[#425C31]" : isDown ? "text-[#96473A]" : "text-[#646E62]"}`}>
                    {isUp ? "▲ " : isDown ? "▼ " : ""}{m.price_trend}
                  </td>
                  <td className="py-3 text-[11px] text-[#646E62] tabular-nums">
                    {m.data_source || "Agmarknet Live"}{m.markets_reporting ? ` • ${m.markets_reporting} mandis` : ""}
                  </td>
                  <td className="py-3 text-right">
                    <span className="text-[10px] font-bold bg-[#EBF2E4] text-[#425C31] px-2 py-0.5 rounded-full border border-[#B8CFA6]">
                      {m.demand_forecast}
                    </span>
                  </td>
                </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

    </div>
  );
}

// =========================================================================
// 7. MY PLANTED CROP GUIDE (Farmer View — Planted Parcel Crops Only)
// =========================================================================
function AdvisoryView({ lang, parcel, parcels = [], onSelectParcel, onOpenParcelModal, onNavigate }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));

  const [crops, setCrops] = useState(() => {
    if (typeof window !== "undefined" && window.CROPS_104_DATA && Array.isArray(window.CROPS_104_DATA) && window.CROPS_104_DATA.length >= 100) {
      return window.CROPS_104_DATA;
    }
    return [];
  });

  const [selectedCropName, setSelectedCropName] = useState(() => parcel?.crop || "");

  useEffect(() => {
    if (parcel?.crop) setSelectedCropName(parcel.crop);
  }, [parcel?.crop, parcel?.id]);

  useEffect(() => {
    window.AgriAPI.getCrops().then((data) => {
      if (Array.isArray(data) && data.length > 0) {
        setCrops(data);
      }
    });
  }, []);

  const plantedParcels = Array.isArray(parcels) ? parcels : [];
  const plantedCrops = useMemo(() => {
    const seen = new Set();
    const out = [];
    plantedParcels.forEach((p) => {
      const cname = String(p?.crop || "").trim();
      if (!cname) return;
      const key = cname.toLowerCase();
      if (seen.has(key)) return;
      seen.add(key);
      out.push({ cropName: cname, parcel: p });
    });
    return out;
  }, [plantedParcels]);

  const activeTargetCrop = selectedCropName || plantedCrops[0]?.cropName || "";
  const activeCrop = useMemo(() => {
    if (!plantedCrops.length || !crops.length) return null;
    const targetLower = activeTargetCrop.toLowerCase();
    return (
      crops.find((c) => String(c.crop_name || "").toLowerCase() === targetLower) ||
      crops.find((c) => {
        const cn = String(c.crop_name || "").toLowerCase();
        return cn.includes(targetLower) || targetLower.includes(cn);
      }) ||
      null
    );
  }, [crops, plantedCrops.length, activeTargetCrop]);

  const getCategoryColor = (cat) => {
    switch (cat) {
      case "Cereals & Millets": return "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6]";
      case "Pulses & Legumes": return "bg-[#FDF4E7] text-[#9A6121] border-[#E8CCA4]";
      case "Oilseeds": return "bg-[#F3F5F0] text-[#3E4F47] border-[#DCE2D5]";
      case "Vegetables": return "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6]";
      case "Fruits & Nuts": return "bg-[#FDF4E7] text-[#9A6121] border-[#E8CCA4]";
      case "Spices & Plantation": return "bg-[#FAF0ED] text-[#96473A] border-[#E8C4BE]";
      case "Cash & Commercial": return "bg-[#F3F5F0] text-[#252525] border-[#DCE2D5]";
      default: return "bg-[#F3F5F0] text-[#3E4F47] border-[#DCE2D5]";
    }
  };

  const npkMax = activeCrop ? Math.max(150, Number(activeCrop.ideal_n || 0), Number(activeCrop.ideal_p || 0), Number(activeCrop.ideal_k || 0)) : 150;
  const phPct = activeCrop ? Math.max(4, Math.min(96, ((Number(activeCrop.optimal_ph || 6.5) - 4.0) / 5.0) * 100)) : 50;

  return (
    <div className="space-y-5">
      {/* Header Card Scoped Strictly to Farmer's Planted Crop(s) */}
      <div data-tour="advisory-main" className="th-card p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#DCE2D5] pb-4">
          <div>
            <h2 className="text-xl font-extrabold text-[#252525]">
              <BlurText text={agroTr(lang, "My Planted Crop Agronomy Protocol", "मेरी रोपी गई फसल का कृषि प्रोटोकॉल", "ਮੇਰੀ ਬੀਜੀ ਫ਼ਸਲ ਦਾ ਖੇਤੀ ਪ੍ਰੋਟੋਕੋਲ")} delay={35} duration={340} />
            </h2>
            <p className="text-xs text-[#646E62] mt-0.5">
              {agroTr(
                lang,
                "Tailored N-P-K ratios, soil pH targets, microclimate limits, and disease protection strictly for crops planted on your farm.",
                "केवल आपके खेतों में रोपी गई फसलों के लिए सटीक N-P-K अनुपात, मिट्टी pH, मौसम सीमाएं और रोग सुरक्षा।",
                "ਸਿਰਫ਼ ਤੁਹਾਡੇ ਖੇਤਾਂ ਵਿੱਚ ਬੀਜੀਆਂ ਫ਼ਸਲਾਂ ਲਈ ਸਹੀ N-P-K ਤੱਤ, ਮਿੱਟੀ pH, ਮੌਸਮ ਹੱਦਾਂ ਅਤੇ ਬਿਮਾਰੀ ਸੁਰੱਖਿਆ।"
              )}
            </p>
          </div>

          <div className="flex items-center gap-2 flex-wrap">
            {plantedCrops.length > 0 ? (
              plantedCrops.map((item) => {
                const isSel = item.cropName.toLowerCase() === activeTargetCrop.toLowerCase();
                return (
                  <button
                    key={item.cropName}
                    type="button"
                    data-tour={isSel ? "advisory-mycrop" : undefined}
                    onClick={() => {
                      setSelectedCropName(item.cropName);
                      if (onSelectParcel && item.parcel?.id) onSelectParcel(item.parcel.id);
                    }}
                    className={`px-3 py-2 rounded-xl text-xs font-bold border transition inline-flex items-center gap-1.5 ${
                      isSel
                        ? "bg-[#5E7F47] text-white border-[#5E7F47] shadow-xs"
                        : "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6] hover:bg-[#DCE2D5]/70"
                    }`}
                  >
                    <AgroIcon name="leaf" className={`w-3.5 h-3.5 ${isSel ? "text-white" : "text-[#5E7F47]"}`} />
                    <span>{item.cropName} · {item.parcel?.shortName || item.parcel?.name}</span>
                  </button>
                );
              })
            ) : (
              onOpenParcelModal && (
                <button
                  type="button"
                  data-tour="advisory-mycrop"
                  onClick={() => onOpenParcelModal("add")}
                  className="th-btn-primary text-xs px-4 py-2 rounded-xl font-bold shadow-xs"
                >
                  + {t("add_parcel_btn", "Add Farm Parcel")}
                </button>
              )
            )}
          </div>
        </div>
      </div>

      {plantedCrops.length === 0 ? (
        <div className="th-card p-8 text-center space-y-3 border-2 border-dashed border-[#B8CFA6] bg-[#F8FAF5]">
          <div className="w-12 h-12 rounded-2xl bg-white border border-[#B8CFA6] text-[#5E7F47] flex items-center justify-center mx-auto shadow-xs">
            <AgroIcon name="leaf" className="w-6 h-6" />
          </div>
          <h3 className="text-base font-extrabold text-[#252525]">
            {agroTr(lang, "No Planted Farm Parcels Registered Yet", "अभी कोई रोपी गई फसल पंजीकृत नहीं है", "ਅਜੇ ਕੋਈ ਬੀਜੀ ਫ਼ਸਲ ਦਰਜ ਨਹੀਂ ਹੈ")}
          </h3>
          <p className="text-xs text-[#646E62] max-w-lg mx-auto leading-relaxed">
            {agroTr(
              lang,
              "Add your farm parcel and select the crop you planted to unlock its customized NPK nutrition plan, optimal soil pH band, and disease thresholds.",
              "अपना खेत जोड़ें और रोपी गई फसल चुनें ताकि आपको सटीक NPK पोषण, मिट्टी pH और रोग सुरक्षा प्रोटोकॉल मिल सके।",
              "ਆਪਣਾ ਖੇਤ ਜੋੜੋ ਅਤੇ ਬੀਜੀ ਫ਼ਸਲ ਚੁਣੋ ਤਾਂ ਜੋ ਤੁਹਾਨੂੰ ਸਹੀ NPK ਖਾਦ, ਮਿੱਟੀ pH ਅਤੇ ਬਿਮਾਰੀ ਪ੍ਰੋਟੋਕੋਲ ਮਿਲ ਸਕੇ।"
            )}
          </p>
          {onOpenParcelModal && (
            <button
              type="button"
              onClick={() => onOpenParcelModal("add")}
              className="th-btn-primary text-xs px-5 py-2.5 rounded-xl font-extrabold shadow-xs"
            >
              + {t("add_parcel_btn", "Add Farm Parcel")}
            </button>
          )}
        </div>
      ) : activeCrop ? (
        <FadeContent trigger="load" yOffset={8} duration={320} key={activeCrop.crop_name}>
          <div className="th-card p-6 space-y-5">
            {/* Dossier Header */}
            <div className="flex flex-wrap items-start justify-between gap-3 border-b border-[#DCE2D5] pb-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2.5 flex-wrap">
                  <h3 className="text-2xl font-extrabold text-[#252525] tracking-tight">
                    {activeCrop.display_name || activeCrop.crop_name}
                  </h3>
                  <span className={`text-xs font-bold px-2.5 py-0.5 rounded-md border ${getCategoryColor(activeCrop.category)}`}>
                    {activeCrop.category}
                  </span>
                </div>
                <p className="text-xs text-[#646E62]">
                  {agroTr(lang, "Primary Pathology Watch:", "प्रमुख रोग निगरानी:", "ਮੁੱਖ ਬਿਮਾਰੀ ਨਿਗਰਾਨੀ:")} <b className="text-[#96473A]">{activeCrop.common_disease || "Foliar Blight"}</b>
                </p>
              </div>

              {onNavigate && (
                <ClickSpark sparkColor="#FFFFFF" sparkRadius={14} sparkSize={6}>
                  <Magnet padding={18} magnetStrength={8}>
                    <button
                      type="button"
                      onClick={() => onNavigate("diagnosis")}
                      className="th-btn-primary text-xs px-3.5 py-2 rounded-xl font-bold shadow-xs"
                    >
                      <AgroIcon name="microscope" className="w-3.5 h-3.5" />
                      <span>{agroTr(lang, `Scan ${activeCrop.crop_name} Leaf`, `${activeCrop.crop_name} पत्ती जांचें`, `${activeCrop.crop_name} ਪੱਤਾ ਜਾਂਚੋ`)}</span>
                    </button>
                  </Magnet>
                </ClickSpark>
              )}
            </div>

            {/* Visual NPK Ratio + Soil pH & Climate Matrix */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
              {/* Macro Nutrient Ratio Panel */}
              <div className="p-4 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5] space-y-3.5">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-extrabold text-[#252525]">{agroTr(lang, "Target N-P-K Nutrient Profile", "लक्षित N-P-K पोषक अनुपात", "ਲੋੜੀਂਦਾ N-P-K ਪੋਸ਼ਣ ਅਨੁਪਾਤ")}</span>
                  <span className="text-[11px] font-bold text-[#646E62] tabular-nums">{agroTr(lang, "kg / hectare", "किग्रा / हेक्टेयर", "ਕਿਲੋ / ਹੈਕਟੇਅਰ")}</span>
                </div>

                {[
                  { label: agroTr(lang, "Nitrogen (N)", "नाइट्रोजन (N)", "ਨਾਈਟ੍ਰੋਜਨ (N)"), val: Number(activeCrop.ideal_n || 0), color: "#5E7F47" },
                  { label: agroTr(lang, "Phosphorus (P)", "फॉस्फोरस (P)", "ਫਾਸਫੋਰਸ (P)"), val: Number(activeCrop.ideal_p || 0), color: "#88A76E" },
                  { label: agroTr(lang, "Potassium (K)", "पोटाश (K)", "ਪੋਟਾਸ਼ (K)"), val: Number(activeCrop.ideal_k || 0), color: "#C98842" },
                ].map((n) => (
                  <div key={n.label} className="space-y-1">
                    <div className="flex justify-between text-xs">
                      <span className="font-semibold text-[#3E4F47]">{n.label}</span>
                      <span className="font-extrabold text-[#252525] tabular-nums">
                        <CountUp key={`${activeCrop.crop_name}-${n.label}`} to={n.val} suffix=" kg/ha" duration={0.45} trigger="load" />
                      </span>
                    </div>
                    <div className="w-full h-2 rounded-full bg-white border border-[#DCE2D5] overflow-hidden">
                      <div
                        className="h-full rounded-full transition-all duration-500"
                        style={{ width: `${Math.max(8, Math.min(100, Math.round((n.val / npkMax) * 100)))}%`, backgroundColor: n.color }}
                      ></div>
                    </div>
                  </div>
                ))}

                {activeCrop.critical_micronutrients && (
                  <div className="pt-2 border-t border-[#DCE2D5] text-[11px] text-[#3E4F47]">
                    {agroTr(lang, "Critical Micronutrients:", "मुख्य सूक्ष्म पोषक:", "ਮੁੱਖ ਸੂਖਮ ਤੱਤ:")} <b className="text-[#252525]">{activeCrop.critical_micronutrients}</b>
                  </div>
                )}
              </div>

              {/* Soil pH Gauge & Climate Envelope */}
              <div className="p-4 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5] space-y-3.5">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-extrabold text-[#252525]">{agroTr(lang, "Optimal Soil & Microclimate", "अनुकूल मिट्टी एवं सूक्ष्म जलवायु", "ਅਨੁਕੂਲ ਮਿੱਟੀ ਅਤੇ ਮੌਸਮ")}</span>
                  <span className="text-xs font-extrabold text-[#425C31] tabular-nums">
                    <CountUp key={`${activeCrop.crop_name}-ph`} to={Number(activeCrop.optimal_ph) || 6.5} prefix="pH " duration={0.45} trigger="load" />
                  </span>
                </div>

                <div className="space-y-1">
                  <div className="relative w-full h-2.5 rounded-full bg-gradient-to-r from-[#C98842] via-[#88A76E] to-[#3E4F47] border border-[#DCE2D5]">
                    <span
                      className="w-4 h-4 rounded-full bg-white border-2 border-[#252525] shadow-sm absolute top-1/2 -translate-y-1/2 -translate-x-1/2 transition-all duration-500"
                      style={{ left: `${phPct}%` }}
                    ></span>
                  </div>
                  <div className="flex justify-between text-[10px] text-[#646E62] tabular-nums">
                    <span>4.0 ({agroTr(lang, "Acidic", "अम्लीय", "ਤੇਜ਼ਾਬੀ")})</span>
                    <span>7.0 ({agroTr(lang, "Neutral", "उदासीन", "ਨਿਰਪੱਖ")})</span>
                    <span>9.0 ({agroTr(lang, "Alkaline", "क्षारीय", "ਖਾਰੀ")})</span>
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-2.5 pt-1 text-xs tabular-nums">
                  <div className="p-2.5 bg-white rounded-lg border border-[#DCE2D5]">
                    <div className="text-[10px] text-[#646E62]">{agroTr(lang, "Optimal Temp", "अनुकूल तापमान", "ਅਨੁਕੂਲ ਤਾਪਮਾਨ")}</div>
                    <div className="text-sm font-extrabold text-[#252525]">
                      <CountUp key={`${activeCrop.crop_name}-temp`} to={Number(activeCrop.optimal_temp_c) || 24} suffix="°C" duration={0.45} trigger="load" />
                    </div>
                  </div>
                  <div className="p-2.5 bg-white rounded-lg border border-[#DCE2D5]">
                    <div className="text-[10px] text-[#646E62]">{agroTr(lang, "Optimal Humidity", "अनुकूल नमी", "ਅਨੁਕੂਲ ਨਮੀ")}</div>
                    <div className="text-sm font-extrabold text-[#252525]">
                      <CountUp key={`${activeCrop.crop_name}-rh`} to={Number(activeCrop.optimal_humidity_pct) || 70} suffix="%" duration={0.45} trigger="load" />
                    </div>
                  </div>
                  <div className="p-2.5 bg-white rounded-lg border border-[#DCE2D5]">
                    <div className="text-[10px] text-[#646E62]">{agroTr(lang, "Seasonal Rainfall", "मौसमी वर्षा", "ਮੌਸਮੀ ਮੀਂਹ")}</div>
                    <div className="text-sm font-extrabold text-[#252525]">
                      <CountUp key={`${activeCrop.crop_name}-rain`} to={Number(activeCrop.optimal_rainfall_mm) || 800} decimals={0} suffix=" mm" duration={0.45} trigger="load" />
                    </div>
                  </div>
                  <div className="p-2.5 bg-white rounded-lg border border-[#DCE2D5]">
                    <div className="text-[10px] text-[#646E62]">{agroTr(lang, "Root Moisture Band", "जड़ नमी सीमा", "ਜੜ੍ਹ ਨਮੀ ਹੱਦ")}</div>
                    <div className="text-sm font-extrabold text-[#252525]">
                      {activeCrop.irrigation_min_moisture ?? 35}% - {activeCrop.waterlogging_max_moisture ?? 75}%
                    </div>
                  </div>
                </div>
              </div>
            </div>

            {/* Environmental Risk Threshold Strip */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs tabular-nums">
              <div className="p-3 rounded-xl bg-white border border-[#DCE2D5]">
                <div className="text-[10px] text-[#646E62] font-semibold">{agroTr(lang, "Cold Limit", "शीत सीमा", "ਠੰਡ ਹੱਦ")}</div>
                <div className="text-sm font-extrabold text-[#252525] mt-0.5">{activeCrop.chilling_injury_threshold_c ?? 5}°C</div>
              </div>
              <div className="p-3 rounded-xl bg-white border border-[#DCE2D5]">
                <div className="text-[10px] text-[#646E62] font-semibold">{agroTr(lang, "Heat Stress Limit", "गर्मी तनाव सीमा", "ਗਰਮੀ ਤਣਾਅ ਹੱਦ")}</div>
                <div className="text-sm font-extrabold text-[#96473A] mt-0.5">{activeCrop.heat_stress_threshold_c ?? 35}°C</div>
              </div>
              <div className="p-3 rounded-xl bg-white border border-[#DCE2D5]">
                <div className="text-[10px] text-[#646E62] font-semibold">{agroTr(lang, "Disease Window", "रोग जोखिम स्थिति", "ਬਿਮਾਰੀ ਖ਼ਤਰਾ ਸਥਿਤੀ")}</div>
                <div className="text-sm font-extrabold text-[#9A6121] mt-0.5">
                  {activeCrop.disease_risk_temp_c ?? 22}°C • ≥{activeCrop.disease_risk_humidity_pct ?? 80}% RH
                </div>
              </div>
              <div className="p-3 rounded-xl bg-white border border-[#DCE2D5]">
                <div className="text-[10px] text-[#646E62] font-semibold">{agroTr(lang, "Flood Alert", "जलभराव चेतावनी", "ਪਾਣੀ ਭਰਨ ਚੇਤਾਵਨੀ")}</div>
                <div className="text-sm font-extrabold text-[#3E4F47] mt-0.5">{activeCrop.flood_risk_rainfall_mm ?? 150} mm</div>
              </div>
            </div>

            {/* Full Nutrient & Pathology Action Protocols */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="p-4 rounded-xl bg-[#EBF2E4]/75 border border-[#B8CFA6] space-y-2">
                <div className="flex items-center gap-1.5 text-xs font-extrabold text-[#425C31]">
                  <AgroIcon name="flask" className="w-4 h-4 text-[#5E7F47]" />
                  <span>{t("crops_ideal_npk", "Fertilizer & Micronutrient Schedule")}</span>
                </div>
                <p className="text-xs text-[#252525] leading-relaxed font-medium">
                  {activeCrop.fertilisers || agroTr(lang, "Apply balanced NPK fertilizer split across basal and vegetative stages.", "बुवाई और वनस्पति अवस्था में संतुलित NPK उर्वरक दें।", "ਬਿਜਾਈ ਅਤੇ ਵਾਧੇ ਦੇ ਪੜਾਅ ਵਿੱਚ ਸੰਤੁਲਿਤ NPK ਖਾਦ ਪਾਓ।")}
                </p>
                {activeCrop.micronutrient_advisory && (
                  <p className="text-[11px] text-[#3E4F47] pt-1.5 border-t border-[#B8CFA6]/60 leading-relaxed">
                    <b>{agroTr(lang, "Micronutrient Guide:", "सूक्ष्म पोषक सलाह:", "ਸੂਖਮ ਪੋਸ਼ਕ ਸਲਾਹ:")}</b> {activeCrop.micronutrient_advisory}
                  </p>
                )}
                {activeCrop.deficiency_symptoms && (
                  <p className="text-[11px] text-[#646E62] leading-relaxed">
                    <b>{agroTr(lang, "Deficiency Sign:", "कमी के लक्षण:", "ਕਮੀ ਦੇ ਲੱਛਣ:")}</b> {activeCrop.deficiency_symptoms}
                  </p>
                )}
              </div>

              <div className="p-4 rounded-xl bg-[#FAF0ED]/70 border border-[#E8C4BE] space-y-2">
                <div className="flex items-center gap-1.5 text-xs font-extrabold text-[#96473A]">
                  <AgroIcon name="alert" className="w-4 h-4 text-[#C98842]" />
                  <span>{t("crops_preventive_protocol", "Disease Prevention & Field Protocol")}</span>
                </div>
                <p className="text-xs text-[#252525] leading-relaxed font-semibold">
                  {activeCrop.common_disease}
                </p>
                <p className="text-xs text-[#3E4F47] leading-relaxed">
                  {activeCrop.preventive_measure}
                </p>
                {(activeCrop.custom_heat_alert || activeCrop.custom_flood_alert) && (
                  <div className="pt-1.5 border-t border-[#E8C4BE]/70 space-y-1 text-[11px] text-[#646E62]">
                    {activeCrop.custom_heat_alert && <div><b>{agroTr(lang, "Heat Impact:", "गर्मी का प्रभाव:", "ਗਰਮੀ ਦਾ ਅਸਰ:")}</b> {activeCrop.custom_heat_alert}</div>}
                    {activeCrop.custom_flood_alert && <div><b>{agroTr(lang, "Waterlogging Impact:", "जलभराव प्रभाव:", "ਪਾਣੀ ਖੜ੍ਹਨ ਦਾ ਅਸਰ:")}</b> {activeCrop.custom_flood_alert}</div>}
                  </div>
                )}
              </div>
            </div>
          </div>
        </FadeContent>
      ) : (
        <div className="th-card p-10 text-center text-xs text-[#646E62]">
          {agroTr(lang, `Loading agronomy protocol for ${activeTargetCrop}…`, `${activeTargetCrop} प्रोटोकॉल लोड हो रहा है…`, `${activeTargetCrop} ਪ੍ਰੋਟੋਕੋਲ ਲੋਡ ਹੋ ਰਿਹਾ ਹੈ…`)}
        </div>
      )}
    </div>
  );
}


// =========================================================================
// 8. KISAN AI ASSISTANT VIEW (Voice Mic Recognition & Audio Speech Playback)
// =========================================================================
function AssistantView({ parcel, currentUser, lang }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));
  const greetingForUser = () => {
    const fname = currentUser?.name || "Farmer";
    if (lang === "hi") return `नमस्ते ${fname}! मैं ${parcel.name} (${parcel.crop}) के लिए आपका AI कृषि विशेषज्ञ हूँ। आज मैं आपकी क्या सहायता कर सकता हूँ?`;
    if (lang === "pa") return `ਸਤਿ ਸ੍ਰੀ ਅਕਾਲ ${fname}! ਮੈਂ ${parcel.name} (${parcel.crop}) ਲਈ ਤੁਹਾਡਾ AI ਖੇਤੀਬਾੜੀ ਮਾਹਰ ਹਾਂ। ਅੱਜ ਮੈਂ ਤੁਹਾਡੀ ਕੀ ਮਦਦ ਕਰ ਸਕਦਾ ਹਾਂ?`;
    return `Namaste ${fname}! I am your AI agronomist for ${parcel.name}. How can I assist your ${parcel.crop} parcel today?`;
  };
  const [messages, setMessages] = useState([
    {
      sender: "bot",
      text: greetingForUser(),
      time: "Just now",
    }
  ]);
  const [input, setInput] = useState("");
  const [loading, setLoading] = useState(false);
  const [isListening, setIsListening] = useState(false);
  const [speakingIndex, setSpeakingIndex] = useState(null);

  const recognitionRef = useRef(null);

  // Quick prompt chips adapted to farmer's crop & language
  const cropName = parcel?.crop || "Wheat";
  const promptChips = (lang === "pa") ? [
    `${cropName} ਵਿੱਚ ਮੁੱਖ ਬਿਮਾਰੀ ਦਾ ਇਲਾਜ?`,
    `${cropName} ਵਿੱਚ ਚੇਪੇ / ਕੀੜਿਆਂ ਦੀ ਰੋਕਥਾਮ?`,
    `${cropName} ਲਈ ਸੰਤੁਲਿਤ N-P-K ਖਾਦ ਸ਼ਡਿਊਲ`,
    "ਜੈਵਿਕ ਨਿੰਮ ਦੇ ਤੇਲ ਦਾ ਘੋਲ ਬਣਾਉਣ ਦੀ ਵਿਧੀ"
  ] : (lang === "hi") ? [
    `${cropName} में प्रमुख रोग का सफल उपचार?`,
    `${cropName} में कीट प्रबंधन एवं सही मात्रा?`,
    `${cropName} के लिए संतुलित N-P-K खाद मात्रा`,
    "जैविक नीम तेल इमल्शन बनाने की विधि"
  ] : [
    `Optimal spray window for ${cropName}?`,
    `Top pathology risks for ${cropName}?`,
    `Balanced N-P-K recommendation for ${cropName}`,
    "Organic neem oil emulsion preparation",
  ];

  // Voice Input (SpeechRecognition)
  const handleToggleVoiceInput = () => {
    const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SpeechRecognition) {
      alert("Voice speech recognition is not supported in this browser. Please use Chrome or Edge.");
      return;
    }

    if (isListening && recognitionRef.current) {
      recognitionRef.current.stop();
      setIsListening(false);
      return;
    }

    try {
      const rec = new SpeechRecognition();
      rec.continuous = false;
      rec.interimResults = false;
      rec.lang = (lang === "pa" ? "pa-IN" : (lang === "hi" ? "hi-IN" : "en-IN"));

      rec.onstart = () => setIsListening(true);
      rec.onresult = (e) => {
        const text = e.results[0][0].transcript;
        setInput(text);
        setIsListening(false);
      };
      rec.onerror = () => setIsListening(false);
      rec.onend = () => setIsListening(false);

      recognitionRef.current = rec;
      rec.start();
    } catch (e) {
      setIsListening(false);
    }
  };

  // Text-to-Speech Playback via free /api/voice/tts with SpeechSynthesis fallback
  const handleSpeak = (text, index) => {
    if (speakingIndex === index) {
      try {
        if (window.__agroAudio) { window.__agroAudio.pause(); window.__agroAudio = null; }
        if (window.speechSynthesis) window.speechSynthesis.cancel();
      } catch (e) {}
      setSpeakingIndex(null);
      return;
    }
    setSpeakingIndex(index);
    speakAgroText(text, lang, () => setSpeakingIndex(null));
  };

  // Send message with live parcel context
  const handleSend = async (textToSend) => {
    const msg = typeof textToSend === "string" ? textToSend : input;
    if (!msg.trim()) return;

    setInput("");
    setMessages((prev) => [...prev, { sender: "user", text: msg, time: "Now" }]);
    setLoading(true);

    try {
      const reply = await window.AgriAPI.sendChat(msg, [], {
        crop_type: parcel?.crop || "Wheat",
        crop_stage: parcel?.rawStage || "Vegetative",
        location: parcel?.block || "India",
        language: lang || "en",
      });
      setMessages((prev) => [...prev, { sender: "bot", text: reply, time: "Now" }]);
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        { sender: "bot", text: "Unable to reach Kisan AI. Please check server connectivity.", time: "Now" }
      ]);
    } finally {
      setLoading(false);
    }
  };

  const hasUserMessages = messages.some((m) => m.sender === "user");

  return (
    <div data-tour="assistant-main" className="th-card p-4 sm:p-6 space-y-3 sm:space-y-4 max-w-3xl mx-auto flex flex-col h-[calc(100vh-13rem)] min-h-[420px] max-h-[620px]">
      
      {/* Header */}
      <div className="flex items-center justify-between border-b border-[#DCE2D5] pb-3 shrink-0">
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-xl bg-[#5E7F47] text-white flex items-center justify-center font-extrabold text-sm shadow-xs">
            AI
          </div>
          <div>
            <h3 className="text-sm font-extrabold text-[#252525]">{t("kisan_title", "Kisan AI Conversational Agronomist")}</h3>
          </div>
        </div>
        <div className="flex items-center gap-2">
          {hasUserMessages && (
            <button
              type="button"
              onClick={() => setMessages([{ sender: "bot", text: greetingForUser(), time: "Just now" }])}
              className="text-[11px] font-bold px-2.5 py-1 rounded-lg bg-[#F3F5F0] border border-[#DCE2D5] text-[#3E4F47] hover:bg-[#DCE2D5]/50 transition"
            >
              New Chat
            </button>
          )}
          <span className="text-[10px] font-bold bg-[#EBF2E4] text-[#425C31] px-2.5 py-0.5 rounded-full border border-[#B8CFA6] flex items-center gap-1">
            <span className="w-1.5 h-1.5 rounded-full bg-[#88A76E] animate-pulse"></span>
            {t("kisan_online", "Online")}
          </span>
        </div>
      </div>

      {!hasUserMessages ? (
        /* Centered Starter Composer State (no empty white void) */
        <div className="flex-1 flex flex-col items-center justify-center px-4 text-center space-y-5">
          <div className="max-w-lg space-y-1.5">
            <div className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md bg-[#EBF2E4] border border-[#B8CFA6] text-[11px] font-bold text-[#425C31]">
              <AgroIcon name="leaf" className="w-3.5 h-3.5 text-[#5E7F47]" />
              <span>{parcel.name} • {parcel.crop}</span>
            </div>
            <p className="text-sm font-bold text-[#252525] leading-relaxed">
              {greetingForUser()}
            </p>
          </div>

          <ClickSpark block sparkColor="#5E7F47" sparkRadius={14} sparkSize={6}>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 w-full max-w-xl text-left">
              {promptChips.map((chip, idx) => (
                <button
                  key={idx}
                  data-tour={idx === 0 ? "assistant-starter-first" : undefined}
                  onClick={() => handleSend(chip)}
                  className="p-3 bg-[#F3F5F0] hover:bg-[#EBF2E4] border border-[#DCE2D5] hover:border-[#B8CFA6] rounded-xl text-xs font-semibold text-[#252525] transition flex items-center justify-between gap-2 group"
                >
                  <span className="line-clamp-2">{chip}</span>
                  <span className="text-[#5E7F47] font-bold shrink-0 group-hover:translate-x-0.5 transition">→</span>
                </button>
              ))}
            </div>
          </ClickSpark>
        </div>
      ) : (
        <>
          {/* Compact Wrap Suggestion Pills */}
          <div className="flex flex-wrap gap-1.5 shrink-0">
            {promptChips.map((chip, idx) => (
              <button
                key={idx}
                data-tour={idx === 0 ? "assistant-starter-first" : undefined}
                onClick={() => handleSend(chip)}
                className="px-2.5 py-1 bg-[#F3F5F0] hover:bg-[#DCE2D5]/50 border border-[#DCE2D5] rounded-lg text-[11px] font-semibold text-[#3E4F47] transition"
              >
                {chip}
              </button>
            ))}
          </div>

          {/* Messages Scroll Area */}
          <div className="flex-1 overflow-y-auto space-y-3 p-2">
            {messages.map((m, idx) => (
              <div key={idx} className={`flex agro-fade-row ${m.sender === "user" ? "justify-end" : "justify-start"}`}>
                <div
                  className={`p-3.5 rounded-xl max-w-lg text-xs leading-relaxed space-y-1.5 shadow-xs ${
                    m.sender === "user"
                      ? "bg-[#5E7F47] text-white"
                      : "bg-[#F3F5F0] text-[#252525] border border-[#DCE2D5]"
                  }`}
                >
                  <p>{m.text}</p>
                  
                  {m.sender === "bot" && (
                    <div className="flex items-center justify-between pt-1 border-t border-[#DCE2D5]/50 text-[10px] text-[#646E62]">
                      <span>{m.time}</span>
                      <button
                        onClick={() => handleSpeak(m.text, idx)}
                        className="hover:text-[#3E4F47] font-bold inline-flex items-center gap-1"
                        title="Read advice aloud"
                      >
                        <AgroIcon name={speakingIndex === idx ? "stop" : "volume"} className="w-3 h-3" />
                        <span>{speakingIndex === idx ? agroTr(lang, "Stop", "रोकें", "ਰੋਕੋ") : agroTr(lang, "Listen", "सुनें", "ਸੁਣੋ")}</span>
                      </button>
                    </div>
                  )}
                </div>
              </div>
            ))}

            {loading && (
              <div className="flex items-center gap-2 text-xs text-[#646E62] italic">
                <div className="w-3 h-3 border-2 border-[#3E4F47] border-t-transparent rounded-full animate-spin"></div>
                <span>{agroTr(lang, "Agronomist analyzing parcel conditions...", "कृषि विशेषज्ञ खेत की स्थिति का विश्लेषण कर रहे हैं...", "ਖੇਤੀ ਮਾਹਰ ਖੇਤ ਦੀ ਸਥਿਤੀ ਦੀ ਜਾਂਚ ਕਰ ਰਹੇ ਹਨ...")}</span>
              </div>
            )}
          </div>
        </>
      )}

      {/* Voice Mic & Chat Input */}
      <div className="pt-2 border-t border-[#DCE2D5] flex items-center gap-2 shrink-0">
        
        {/* Voice Microphone Button */}
        <button
          onClick={handleToggleVoiceInput}
          className={`w-10 h-10 rounded-xl border flex items-center justify-center transition shrink-0 ${
            isListening
              ? "bg-[#FAF0ED] text-[#96473A] border-[#E8C4BE] animate-pulse"
              : "bg-[#F3F5F0] text-[#3E4F47] border border-[#DCE2D5] hover:bg-[#DCE2D5]/50"
          }`}
          title={isListening ? "Listening... Click to stop" : "Speak to Kisan AI (Voice input)"}
        >
          <AgroIcon name={isListening ? "stop" : "mic"} className="w-4 h-4" />
        </button>

        <input
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          onKeyDown={(e) => e.key === "Enter" && handleSend()}
          placeholder={isListening ? t("kisan_listening", "Listening... Speak now...") : t("kisan_placeholder", "Ask in Hindi, Punjabi, or English...")}
          className="flex-1 bg-[#EBF2E4] border border-[#DCE2D5] rounded-xl text-xs p-2.5 text-[#252525] focus:outline-none focus:ring-2 focus:ring-[#88A76E]"
        />

        <button
          onClick={() => handleSend()}
          disabled={!input.trim() || loading}
          className="th-btn-primary text-xs px-4 py-2.5 rounded-xl font-bold disabled:opacity-50"
        >
          {t("kisan_send", "Send")}
        </button>
      </div>

    </div>
  );
}

// =========================================================================
// 9. PLATFORM OVERVIEW VIEW
// =========================================================================
function OverviewView({ onNavigate, lang }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));
  return (
    <div className="th-card p-8 space-y-6 text-center max-w-4xl mx-auto">
      <div className="inline-flex items-center gap-2 bg-[#F3F5F0] border border-[#DCE2D5] text-[#3E4F47] text-xs font-semibold px-3 py-1 rounded-full uppercase">
        {t("overview_enterprise", "Enterprise Agritech & Crop Pathology Suite")}
      </div>
      <h1 className="text-3xl font-extrabold text-[#252525]">
        {t("overview_heading", "Pre-Symptomatic Crop Health & Edge Agricultural Intelligence")}
      </h1>
      <p className="text-sm text-[#646E62] max-w-2xl mx-auto leading-relaxed">
        {t("overview_desc", "Predict fungal outbreaks 48 to 72 hours before visible foliar symptoms emerge using first-principles thermodynamic microclimate modeling and 69,600-image multimodal vision AI.")}
      </p>

      <div className="flex justify-center gap-3 pt-2">
        <button
          onClick={() => onNavigate("diagnosis")}
          className="th-btn-primary text-xs px-6 py-2.5 rounded-xl font-bold"
        >
          {t("overview_open_lab", "Open Diagnosis Lab")}
        </button>
        <button
          onClick={() => onNavigate("dashboard")}
          className="th-btn-secondary text-xs px-6 py-2.5 rounded-xl font-semibold"
        >
          {t("overview_launch_cmd", "Launch Command Centre")}
        </button>
      </div>
    </div>
  );
}

// =========================================================================
// 10. FARM PROFILE VIEW
// =========================================================================
function ProfileView({ parcel, parcels = [], currentParcelId, onSelectParcel, reports, currentUser, onOpenParcelModal, onDeleteParcel, deletingParcelId, onDeleteAccountRequest, onTelemetryUpdated, onToast, lang, themePref = "system", layoutPref = "comfortable", onUpdatePreferences, onReplayTour, onRefreshWorkspace }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));
  const [soilProfile, setSoilProfile] = useState(null);
  const [manageParcels, setManageParcels] = useState(false);
  const [deletedParcels, setDeletedParcels] = useState([]);
  const [restoringId, setRestoringId] = useState(null);

  useEffect(() => {
    if (!currentUser?.farmer_id) return;
    window.AgriAPI.getDeletedFarms().then((rows) => {
      if (Array.isArray(rows)) setDeletedParcels(rows);
    });
  }, [currentUser?.farmer_id, parcels.length]);
  const parcelTilePalettes = [
    { bg: "from-[#5E7F47] to-[#3E5830]", accent: "#EBF2E4" },
    { bg: "from-[#C98842] to-[#986228]", accent: "#FDF4E7" },
    { bg: "from-[#3E6B7A] to-[#274954]", accent: "#E8F3F6" },
    { bg: "from-[#7E639B] to-[#56406E]", accent: "#F2EDF7" },
    { bg: "from-[#8F6547] to-[#63422B]", accent: "#F6ECE4" },
  ];
  const user = currentUser || {
    name: "AGROVISION Farmer",
    phone: "",
    role: "Farm Operator",
    district: parcel?.district || "",
    state: parcel?.state || "",
    farm_name: parcel?.name || "Primary Farm",
  };

  useEffect(() => {
    let active = true;
    window.AgriAPI.getSoilIndicators(parcel?.state || user.state || "", parcel?.district || user.district || "").then((list) => {
      if (active && Array.isArray(list) && list.length > 0) {
        setSoilProfile(list[0]);
      }
    });
    return () => { active = false; };
  }, [parcel?.state, parcel?.district]);

  return (
    <div className="space-y-6 max-w-4xl mx-auto">
      <div className="th-card p-6 space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#DCE2D5] pb-4">
          <div className="flex items-center gap-4">
            <div className="w-16 h-16 rounded-2xl bg-[#5E7F47] text-white flex items-center justify-center font-extrabold text-2xl shadow-sm overflow-hidden">
              {user.photo_url ? (
                <img src={user.photo_url} alt={user.name} referrerPolicy="no-referrer" className="w-full h-full object-cover" />
              ) : (
                (user.name || "F").split(" ").map(w => w[0]).join("").slice(0, 2)
              )}
            </div>
            <div>
              <h2 className="text-xl font-extrabold text-[#252525]">{user.name}</h2>
              <p className="text-xs text-[#646E62]">
                {user.auth_provider === "google" ? (user.email || t("auth_google_verified", "Google Verified")) : user.role}
                {(parcel?.district || user.district) ? ` • ${parcel?.district || user.district}, ${parcel?.state || user.state}` : ""}
              </p>
            </div>
          </div>
          <span className="text-xs font-bold bg-[#EBF2E4] text-[#425C31] px-3 py-1 rounded-full border border-[#B8CFA6]">
            {t("profile_title", "Verified Farm Profile")}
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div className="p-4 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5]">
            <div className="text-xs font-bold text-[#646E62]">{t("profile_primary_parcel", "Primary Farm Parcel")}</div>
            <div className="text-base font-extrabold text-[#252525] mt-1">{parcel.name}</div>
            <div className="text-[11px] text-[#3E4F47] mt-0.5">{parcel.acreage} • {parcel.crop}</div>
          </div>
          <div className="p-4 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5]">
            <div className="text-xs font-bold text-[#646E62]">{user.email && !user.phone ? "Google Account" : t("profile_mobile", "Mobile Contact")}</div>
            <div className="text-base font-extrabold font-mono text-[#252525] mt-1 truncate">
              {user.phone ? `+91 ${user.phone}` : (user.email || "Not Linked")}
            </div>
            <div className="text-[11px] text-[#646E62] mt-0.5">
              {user.auth_provider === "google" ? t("auth_google_verified", "Google Verified") : t("profile_sms_enabled", "SMS Alerts Enabled")}
            </div>
          </div>
          <div className="p-4 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5]">
            <div className="text-xs font-bold text-[#646E62]">{t("profile_historical_diag", "Historical Diagnostics")}</div>
            <div className="text-base font-extrabold text-[#252525] mt-1">{reports ? reports.length : 0} {t("profile_scans_completed", "Scans Completed")}</div>
            <div className="text-[11px] text-[#3E4F47] mt-0.5">{t("profile_audit_verified", "100% Audit Verified")}</div>
          </div>
        </div>

        {/* Registered Farm Parcels (Netflix-Style Switcher Grid) */}
        <div data-tour="profile-parcels" className="space-y-5 pt-4 border-t border-[#DCE2D5]">
          <div className="text-center space-y-1">
            <h3 className="text-base sm:text-lg font-extrabold text-[#252525]">
              {agroTr(lang, "My Registered Farm Parcels", "मेरे पंजीकृत खेत", "ਮੇਰੇ ਦਰਜ ਖੇਤ")} (<CountUp to={parcels.length} duration={0.45} trigger="view" />)
            </h3>
            <p className="text-xs text-[#646E62]">
              {manageParcels
                ? agroTr(lang, "Select a parcel tile to edit details or remove it from your farm.", "विवरण बदलने या हटाने के लिए किसी खेत टाइल पर टैप करें।", "ਵੇਰਵਾ ਬਦਲਣ ਜਾਂ ਹਟਾਉਣ ਲਈ ਕਿਸੇ ਖੇਤ ਟਾਈਲ 'ਤੇ ਟੈਪ ਕਰੋ।")
                : agroTr(lang, "Choose which farm parcel you want to monitor across your dashboard.", "डैशबोर्ड पर देखने के लिए अपना सक्रिय खेत चुनें।", "ਡੈਸ਼ਬੋਰਡ 'ਤੇ ਵੇਖਣ ਲਈ ਆਪਣਾ ਸਰਗਰਮ ਖੇਤ ਚੁਣੋ।")}
            </p>
          </div>

          <div className="flex flex-wrap items-start justify-center gap-5 sm:gap-7 py-2">
            {parcels.map((p, idx) => {
              const isActive = p.id === (parcel?.id || currentParcelId);
              const palette = parcelTilePalettes[idx % parcelTilePalettes.length];
              return (
                <div key={p.id} className="group flex flex-col items-center w-28 sm:w-32">
                  <div className="relative">
                    <ClickSpark sparkColor="#5E7F47" sparkRadius={16} sparkSize={6}>
                      <GlareHover width="auto" height="auto" borderRadius="1rem" glareColor="#ffffff" glareOpacity={0.28} glareSize={42} borderColor="transparent" background="transparent" mode="hover" variant="sheen">
                        <button
                          type="button"
                          onClick={() => {
                            if (manageParcels) {
                              if (onOpenParcelModal) onOpenParcelModal("edit", p);
                            } else if (onSelectParcel) {
                              onSelectParcel(p.id);
                            }
                          }}
                          className={`relative w-24 h-24 sm:w-28 sm:h-28 rounded-2xl bg-gradient-to-br ${palette.bg} text-white flex flex-col items-center justify-center shadow-md transition-all duration-200 group-hover:scale-105 ${
                            isActive
                              ? "ring-4 ring-[#5E7F47] ring-offset-2 ring-offset-[#FFFDF5]"
                              : "opacity-90 group-hover:opacity-100 ring-1 ring-black/10"
                          }`}
                        >
                          <svg viewBox="0 0 64 64" className="w-16 h-16 sm:w-20 sm:h-20" aria-hidden="true">
                            <circle cx="22" cy="24" r="3.4" fill="rgba(255,255,255,0.95)" />
                            <circle cx="42" cy="24" r="3.4" fill="rgba(255,255,255,0.95)" />
                            <path
                              d="M19 37 C26 44, 38 44, 46 35"
                              fill="none"
                              stroke="rgba(255,255,255,0.95)"
                              strokeWidth="3.6"
                              strokeLinecap="round"
                            />
                          </svg>
                          <span className="absolute bottom-1.5 right-1.5 px-1.5 py-0.5 rounded-md text-[9px] font-extrabold bg-black/25 text-white/95 backdrop-blur-xs max-w-[82px] truncate">
                            {p.crop}
                          </span>

                          {manageParcels && (
                            <div className="absolute inset-0 rounded-2xl bg-black/45 flex items-center justify-center gap-2 backdrop-blur-[1px]">
                              <span className="w-8 h-8 rounded-full bg-white/90 text-[#252525] flex items-center justify-center shadow-sm" title={agroTr(lang, "Edit Parcel", "खेत संपादित करें", "ਖੇਤ ਸੋਧੋ")}>
                                <AgroIcon name="edit" className="w-3.5 h-3.5" />
                              </span>
                            </div>
                          )}
                        </button>
                      </GlareHover>
                    </ClickSpark>

                    {isActive && !manageParcels && (
                      <span className="absolute -top-2.5 -right-2.5 z-10 pointer-events-none px-2 py-0.5 rounded-full bg-[#14281F] text-[#EBF2E4] text-[9px] font-extrabold tracking-wide uppercase shadow-md border border-[#B8CFA6]/80">
                        {agroTr(lang, "Active", "सक्रिय", "ਸਰਗਰਮ")}
                      </span>
                    )}

                    {manageParcels && onDeleteParcel && (
                      <button
                        type="button"
                        disabled={deletingParcelId === p.id}
                        onClick={(e) => {
                          e.stopPropagation();
                          onDeleteParcel(p);
                        }}
                        aria-label={`${agroTr(lang, "Delete", "हटाएं", "ਹਟਾਓ")} ${p.name}`}
                        title={agroTr(lang, "Delete Parcel", "खेत हटाएं", "ਖੇਤ ਹਟਾਓ")}
                        className="absolute -top-2 -right-2 w-7 h-7 rounded-full bg-[#96473A] hover:bg-[#7A382D] text-white flex items-center justify-center shadow-md border-2 border-white text-xs font-extrabold transition disabled:opacity-40 z-10"
                      >
                        {deletingParcelId === p.id ? "…" : "×"}
                      </button>
                    )}
                  </div>

                  <button
                    type="button"
                    onClick={() => {
                      if (manageParcels) {
                        if (onOpenParcelModal) onOpenParcelModal("edit", p);
                      } else if (onSelectParcel) {
                        onSelectParcel(p.id);
                      }
                    }}
                    className={`mt-2.5 text-center w-full transition ${
                      isActive ? "text-[#252525]" : "text-[#3E4F47] group-hover:text-[#252525]"
                    }`}
                  >
                    <div className="text-xs sm:text-sm font-extrabold truncate">{p.shortName || p.name}</div>
                    <div className="text-[10px] text-[#646E62] truncate mt-0.5">
                      {p.acreage} • {p.block || p.district || "India"}
                    </div>
                  </button>
                </div>
              );
            })}

            {onOpenParcelModal && (
              <div className="group flex flex-col items-center w-28 sm:w-32">
                <ClickSpark sparkColor="#5E7F47" sparkRadius={16} sparkSize={6}>
                  <button
                    type="button"
                    data-tour="profile-add-btn"
                    aria-label={agroTr(lang, "Add Parcel", "खेत जोड़ें", "ਖੇਤ ਜੋੜੋ")}
                    onClick={() => onOpenParcelModal("add")}
                    className="w-24 h-24 sm:w-28 sm:h-28 rounded-2xl bg-[#F3F5F0] hover:bg-[#EBF2E4] border-2 border-dashed border-[#B8CFA6] text-[#5E7F47] flex items-center justify-center transition-all duration-200 group-hover:scale-105 shadow-xs"
                  >
                    <span className="w-11 h-11 rounded-full bg-white border border-[#DCE2D5] flex items-center justify-center text-2xl font-bold text-[#5E7F47] shadow-xs">
                      +
                    </span>
                  </button>
                </ClickSpark>
                <span className="mt-2.5 text-xs sm:text-sm font-bold text-[#646E62] group-hover:text-[#252525] text-center">
                  {t("parcel_add_btn", agroTr(lang, "Add Parcel", "खेत जोड़ें", "ਖੇਤ ਜੋੜੋ"))}
                </span>
              </div>
            )}
          </div>

          <div className="flex justify-center pt-1">
            <button
              type="button"
              data-tour="profile-manage-btn"
              onClick={() => setManageParcels((v) => !v)}
              className={`px-5 py-2 rounded-lg text-xs font-extrabold tracking-wider uppercase border transition ${
                manageParcels
                  ? "bg-[#5E7F47] text-white border-[#5E7F47]"
                  : "bg-transparent text-[#646E62] hover:text-[#252525] border-[#B5BE98] hover:border-[#5E7F47]"
              }`}
            >
              {manageParcels ? agroTr(lang, "Done Managing", "प्रबंधन पूर्ण", "ਪ੍ਰਬੰਧਨ ਮੁਕੰਮਲ") : agroTr(lang, "Manage Parcels", "खेत प्रबंधित करें", "ਖੇਤ ਸੰਭਾਲੋ")}
            </button>
          </div>
        </div>

        {/* Soil & Aquifer Regional Context */}
        {soilProfile && (
          <div className="p-4 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5] space-y-2">
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <span className="text-xs font-extrabold text-[#252525]">
                {agroTr(lang, "Regional Soil & Groundwater Audit", "क्षेत्रीय मिट्टी और भूजल जांच", "ਖੇਤਰੀ ਮਿੱਟੀ ਅਤੇ ਭੂ-ਜਲ ਰਿਪੋਰਟ")} ({soilProfile.block}, {soilProfile.state})
              </span>
              <span className="text-[10px] font-bold bg-white px-2 py-0.5 rounded-full border border-[#DCE2D5] text-[#3E4F47]">
                {soilProfile.salinity_status}
              </span>
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
              <div><span className="text-[#646E62]">{agroTr(lang, "Texture", "संरचना", "ਬਣਾਵਟ")}:</span> <b>{soilProfile.predominant_texture}</b></div>
              <div><span className="text-[#646E62]">{agroTr(lang, "Water Holding", "जल धारण", "ਪਾਣੀ ਸੰਭਾਲ")}:</span> <b>{soilProfile.water_holding_capacity_pct}%</b></div>
              <div><span className="text-[#646E62]">{agroTr(lang, "EC Salinity", "लवणता (EC)", "ਖਾਰਾਪਣ (EC)")}:</span> <b>{soilProfile.electrical_conductivity_ds_m} dS/m</b></div>
              <div><span className="text-[#646E62]">{agroTr(lang, "Aquifer Depth", "भूजल गहराई", "ਪਾਣੀ ਡੂੰਘਾਈ")}:</span> <b>{soilProfile.water_table_depth_m != null ? `${soilProfile.water_table_depth_m} m` : agroTr(lang, "Tracked", "ट्रैक किया गया", "ਟਰੈਕ ਕੀਤਾ")}</b></div>
            </div>
          </div>
        )}
      </div>

      {/* Synced UX Preferences, Theme, Layout & Notification Matrix */}
      <SpotlightCard theme="auto" spotlightColor="#88A76E" intensity={0.09} className="th-card p-6 space-y-6" style={{ borderRadius: "1rem", padding: "1.5rem" }}>
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#DCE2D5] pb-3">
          <div>
            <h3 className="text-base font-extrabold text-[#252525]">
              {agroTr(lang, "Appearance, Accessibility & Alert Preferences", "थीम, सुगमता और अलर्ट प्राथमिकताएं", "ਦਿੱਖ, ਸੁਗਮਤਾ ਅਤੇ ਅਲਰਟ ਸੈਟਿੰਗਾਂ")}
            </h3>
            <p className="text-xs text-[#646E62]">
              {agroTr(lang, "Synced automatically across your AGROVISION Web & Android sessions.", "आपके वेब और एंड्रॉइड ऐप में स्वतः सिंक रहता है।", "ਤੁਹਾਡੇ ਵੈੱਬ ਅਤੇ ਐਂਡਰਾਇਡ ਸੈਸ਼ਨਾਂ ਵਿੱਚ ਆਪਣੇ-ਆਪ ਸਿੰਕ ਹੁੰਦਾ ਹੈ।")}
            </p>
          </div>
          {onReplayTour && (
            <ClickSpark sparkColor="#5E7F47" sparkRadius={14} sparkSize={6}>
              <button
                type="button"
                onClick={onReplayTour}
                className="px-3.5 py-2 rounded-xl bg-[#EFF1DC] border border-[#D5D8B3] text-xs font-extrabold text-[#3E4F47] hover:bg-[#EBF2E4]"
              >
                {agroTr(lang, "Replay Feature Tour", "गाइडेड टूर फिर देखें", "ਗਾਈਡਡ ਟੂਰ ਦੁਬਾਰਾ ਵੇਖੋ")}
              </button>
            </ClickSpark>
          )}
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="p-4 rounded-2xl bg-[#F3F5F0] border border-[#DCE2D5] space-y-2">
            <div className="text-xs font-extrabold text-[#252525]">{agroTr(lang, "Color Theme", "रंग थीम", "ਰੰਗ ਥੀਮ")}</div>
            <div className="grid grid-cols-3 gap-2">
              {[
                { id: "light", label: agroTr(lang, "Light", "लाइट", "ਲਾਈਟ") },
                { id: "dark", label: agroTr(lang, "Dark", "डार्क", "ਡਾਰਕ") },
                { id: "system", label: agroTr(lang, "System", "सिस्टम", "ਸਿਸਟਮ") },
              ].map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  aria-pressed={themePref === opt.id}
                  onClick={() => onUpdatePreferences && onUpdatePreferences({ theme: opt.id })}
                  className={`py-2 px-3 rounded-xl text-xs font-extrabold border transition ${
                    themePref === opt.id
                      ? "bg-[#5E7F47] text-white border-[#4D6B39]"
                      : "bg-white text-[#3E4F47] border-[#DCE2D5] hover:bg-[#EBF2E4]"
                  }`}
                >
                  {opt.label}
                </button>
              ))}
            </div>
          </div>

          <div className="p-4 rounded-2xl bg-[#F3F5F0] border border-[#DCE2D5] space-y-2">
            <div className="text-xs font-extrabold text-[#252525]">{agroTr(lang, "Dashboard Density", "डैशबोर्ड लेआउट", "ਡੈਸ਼ਬੋਰਡ ਦਿੱਖ")}</div>
            <div className="grid grid-cols-2 gap-2">
              {[
                { id: "comfortable", label: agroTr(lang, "Comfortable", "आरामदायक", "ਆਰਾਮਦਾਇਕ") },
                { id: "compact", label: agroTr(lang, "Compact", "संकुचित", "ਸੰਖੇਪ") },
              ].map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  aria-pressed={layoutPref === opt.id}
                  onClick={() => onUpdatePreferences && onUpdatePreferences({ layout: opt.id })}
                  className={`py-2 px-3 rounded-xl text-xs font-extrabold border transition ${
                    layoutPref === opt.id
                      ? "bg-[#5E7F47] text-white border-[#4D6B39]"
                      : "bg-white text-[#3E4F47] border-[#DCE2D5] hover:bg-[#EBF2E4]"
                  }`}
                >
                  {opt.label}
                </button>
              ))}
            </div>
          </div>
        </div>

        {currentUser?.farmer_id && (
          <NotificationPreferencesMatrix farmerId={currentUser.farmer_id} lang={lang} onToast={onToast} />
        )}

        {deletedParcels.length > 0 && (
          <div className="p-4 rounded-2xl bg-[#FAFBEE] border border-[#DCE2D5] space-y-2.5">
            <div className="text-xs font-extrabold text-[#252525] flex items-center gap-2">
              <span>{agroTr(lang, "Recently Removed Parcels (30-Day Recovery Trash)", "हाल ही में हटाए गए खेत (30-दिन रिकवरी)", "ਹਾਲ ਹੀ ਵਿੱਚ ਹਟਾਏ ਖੇਤ (30-ਦਿਨ ਰਿਕਵਰੀ)")}</span>
              <span className="px-2 py-0.5 rounded-full bg-[#FDF4E7] border border-[#E8CCA4] text-[10px] font-extrabold text-[#8A5218] tabular-nums">
                <CountUp to={deletedParcels.length} duration={0.35} trigger="view" />
              </span>
            </div>
            <div className="space-y-2">
              {deletedParcels.map((dp) => (
                <div key={dp.id} className="flex flex-wrap items-center justify-between gap-2 p-2.5 rounded-xl bg-white border border-[#DCE2D5] text-xs">
                  <div>
                    <span className="font-extrabold text-[#252525]">{dp.farm_name}</span>
                    <span className="text-[#646E62] ml-2">
                      {dp.current_crop} · {agroTr(lang, "Removed", "हटाया गया", "ਹਟਾਇਆ ਗਿਆ")} {dp.deleted_at && window.AgroTime ? window.AgroTime.formatDateTime(dp.deleted_at) : ""}
                    </span>
                  </div>
                  <ClickSpark sparkColor="#5E7F47" sparkRadius={14} sparkSize={5}>
                    <button
                      type="button"
                      disabled={restoringId === dp.id}
                      onClick={async () => {
                        setRestoringId(dp.id);
                        try {
                          await window.AgriAPI.restoreFarm(dp.id);
                          setDeletedParcels((prev) => prev.filter((x) => x.id !== dp.id));
                          if (onRefreshWorkspace) await onRefreshWorkspace();
                          if (onToast) onToast(agroTr(lang, "Parcel Restored", "खेत पुनर्स्थापित", "ਖੇਤ ਬਹਾਲ ਹੋਇਆ"), `${dp.farm_name}`);
                        } catch (err) {
                          if (onToast) onToast(agroTr(lang, "Restore Failed", "पुनर्स्थापना विफल", "ਬਹਾਲੀ ਅਸਫਲ"), err.message, "error");
                        } finally {
                          setRestoringId(null);
                        }
                      }}
                      className="px-3 py-1.5 rounded-lg bg-[#5E7F47] text-white font-extrabold text-[11px] disabled:opacity-50"
                    >
                      {restoringId === dp.id ? agroTr(lang, "Restoring…", "पुनर्स्थापित हो रहा है…", "ਬਹਾਲ ਹੋ ਰਿਹਾ ਹੈ…") : agroTr(lang, "Restore Parcel", "खेत वापस लाएं", "ਖੇਤ ਵਾਪਸ ਲਿਆਓ")}
                    </button>
                  </ClickSpark>
                </div>
              ))}
            </div>
          </div>
        )}
      </SpotlightCard>

      {/* Danger Zone: Account Deletion */}
      <div className="th-card p-6 border-[#E8C4BE] bg-[#FAF0ED]/40 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h3 className="text-sm font-extrabold text-[#96473A]">{t("del_acc_btn", "Delete Account Permanently")}</h3>
          <p className="text-xs text-[#646E62] mt-0.5 max-w-xl">
            {t("del_acc_warning", "This will permanently erase your farmer profile, all saved farm parcels, diagnostic scan reports, uploaded leaf photos, and SMS logs.")}
          </p>
        </div>
        {onDeleteAccountRequest && (
          <button
            onClick={onDeleteAccountRequest}
            className="px-4 py-2.5 rounded-xl bg-[#96473A] hover:bg-[#7A382D] text-white text-xs font-extrabold shadow-xs transition"
          >
            {t("del_acc_btn", "Delete Account Permanently")}
          </button>
        )}
      </div>
    </div>
  );
}

// =========================================================================
// =========================================================================
// 11. ACCOUNT LOCKED SCREEN (Multilingual Reason + Voice Note Unblock Appeal)
// =========================================================================
function LockedAccountView({ lockInfo, lang, onSetLang, onBackToLogin }) {
  const maskedPhone = lockInfo?.phone ? `+91 ******${String(lockInfo.phone).slice(-4)}` : null;
  const farmerName = lockInfo?.farmer_name || null;
  const localizedReason = (lockInfo?.reason_i18n && lockInfo.reason_i18n[lang])
    || lockInfo?.reason
    || (lang === "hi"
      ? "प्रशासनिक सुरक्षा समीक्षा के कारण निलंबित"
      : lang === "pa"
      ? "ਪ੍ਰਸ਼ਾਸਕੀ ਸੁਰੱਖਿਆ ਸਮੀਖਿਆ ਕਾਰਨ ਰੋਕਿਆ ਗਿਆ"
      : "Administrative security review");

  const [recording, setRecording] = useState(false);
  const [recordSeconds, setRecordSeconds] = useState(0);
  const [audioBlob, setAudioBlob] = useState(null);
  const [audioPreviewUrl, setAudioPreviewUrl] = useState("");
  const [appealNote, setAppealNote] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [appealErr, setAppealErr] = useState("");
  const [appealSubmitted, setAppealSubmitted] = useState(null);
  const recorderRef = useRef(null);
  const streamRef = useRef(null);
  const chunksRef = useRef([]);
  const timerRef = useRef(null);
  const filePickRef = useRef(null);

  useEffect(() => {
    return () => {
      if (timerRef.current) clearInterval(timerRef.current);
      if (streamRef.current) streamRef.current.getTracks().forEach((tr) => tr.stop());
      if (audioPreviewUrl) URL.revokeObjectURL(audioPreviewUrl);
    };
  }, [audioPreviewUrl]);

  const startRecording = async () => {
    setAppealErr("");
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
      setAppealErr(
        lang === "hi"
          ? "माइक्रोफ़ोन उपलब्ध नहीं है — कृपया ऑडियो फ़ाइल चुनें।"
          : lang === "pa"
          ? "ਮਾਈਕ੍ਰੋਫ਼ੋਨ ਉਪਲਬਧ ਨਹੀਂ ਹੈ — ਕਿਰਪਾ ਕਰਕੇ ਆਡੀਓ ਫ਼ਾਈਲ ਚੁਣੋ।"
          : "Microphone recording unavailable in this browser — please upload an audio clip below."
      );
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      streamRef.current = stream;
      chunksRef.current = [];
      const rec = new MediaRecorder(stream);
      recorderRef.current = rec;
      rec.ondataavailable = (evt) => {
        if (evt.data && evt.data.size > 0) chunksRef.current.push(evt.data);
      };
      rec.onstop = () => {
        const mime = rec.mimeType || "audio/webm";
        const blob = new Blob(chunksRef.current, { type: mime });
        if (audioPreviewUrl) URL.revokeObjectURL(audioPreviewUrl);
        setAudioBlob(blob);
        setAudioPreviewUrl(URL.createObjectURL(blob));
        if (streamRef.current) {
          streamRef.current.getTracks().forEach((tr) => tr.stop());
          streamRef.current = null;
        }
      };
      rec.start();
      setRecording(true);
      setRecordSeconds(0);
      timerRef.current = setInterval(() => {
        setRecordSeconds((s) => s + 1);
      }, 1000);
    } catch (err) {
      setAppealErr(
        lang === "hi"
          ? "माइक्रोफ़ोन अनुमति अस्वीकृत हुई — आप नीचे से ऑडियो फ़ाइल अपलोड कर सकते हैं।"
          : lang === "pa"
          ? "ਮਾਈਕ੍ਰੋਫ਼ੋਨ ਇਜਾਜ਼ਤ ਨਹੀਂ ਮਿਲੀ — ਤੁਸੀਂ ਹੇਠਾਂ ਤੋਂ ਆਡੀਓ ਫ਼ਾਈਲ ਅਪਲੋਡ ਕਰ ਸਕਦੇ ਹੋ।"
          : "Microphone access denied — you can upload a short voice recording file below instead."
      );
    }
  };

  const stopRecording = () => {
    if (timerRef.current) {
      clearInterval(timerRef.current);
      timerRef.current = null;
    }
    if (recorderRef.current && recorderRef.current.state !== "inactive") {
      recorderRef.current.stop();
    }
    setRecording(false);
  };

  const clearRecordedAudio = () => {
    if (audioPreviewUrl) URL.revokeObjectURL(audioPreviewUrl);
    setAudioBlob(null);
    setAudioPreviewUrl("");
    setRecordSeconds(0);
  };

  const handleSubmitAppeal = async (e) => {
    if (e && e.preventDefault) e.preventDefault();
    if (!audioBlob) return;
    setAppealErr("");
    setSubmitting(true);
    try {
      const res = await window.AgriAPI.submitUnlockRequest({
        farmerId: lockInfo?.farmer_id || null,
        phone: lockInfo?.phone || null,
        language: lang || "en",
        note: appealNote,
        durationSec: recordSeconds || null,
        audioBlob,
        filename: audioBlob.name || `appeal_${Date.now()}.webm`,
      });
      setAppealSubmitted(res);
    } catch (err) {
      setAppealErr(err?.message || "Unable to submit voice appeal.");
    } finally {
      setSubmitting(false);
    }
  };

  const fmtTimer = (sec) => {
    const m = String(Math.floor(sec / 60)).padStart(2, "0");
    const s = String(sec % 60).padStart(2, "0");
    return `${m}:${s}`;
  };

  const copy = lang === "hi"
    ? {
        title: "खाता अस्थायी रूप से लॉक किया गया है",
        subtitle: "प्रशासक द्वारा इस AGROVISION खाते तक पहुँच निलंबित कर दी गई है।",
        reasonLabel: "ब्लॉक / लॉक करने का कारण",
        listenBtn: "कारण सुनें",
        appealTitle: "वॉइस नोट द्वारा अनलॉक अनुरोध भेजें",
        appealSub: "बोलकर अपना स्पष्टीकरण रिकॉर्ड करें — प्रशासक सुनकर आपका खाता अनलॉक करेंगे।",
        recStart: "वॉइस नोट रिकॉर्ड करें",
        recStop: "रिकॉर्डिंग रोकें",
        recRedo: "दोबारा रिकॉर्ड करें",
        uploadAlt: "या ऑडियो फ़ाइल चुनें",
        notePh: "वैकल्पिक छोटा संदेश (यदि आवश्यक हो)...",
        sendBtn: "अनलॉक अनुरोध भेजें",
        sendingBtn: "भेजा जा रहा है...",
        sentTitle: "वॉइस अनुरोध प्रशासक को भेजा गया!",
        sentDesc: "समीक्षा पूरी होने पर आपका खाता अनलॉक कर दिया जाएगा।",
        backBtn: "साइन इन स्क्रीन पर लौटें",
      }
    : lang === "pa"
    ? {
        title: "ਖਾਤਾ ਅਸਥਾਈ ਤੌਰ 'ਤੇ ਲੌਕ ਕੀਤਾ ਗਿਆ ਹੈ",
        subtitle: "ਪ੍ਰਸ਼ਾਸਕ ਵੱਲੋਂ ਇਸ AGROVISION ਖਾਤੇ ਦੀ ਪਹੁੰਚ ਰੋਕ ਦਿੱਤੀ ਗਈ ਹੈ।",
        reasonLabel: "ਬਲੌਕ / ਲੌਕ ਕਰਨ ਦਾ ਕਾਰਨ",
        listenBtn: "ਕਾਰਨ ਸੁਣੋ",
        appealTitle: "ਵੌਇਸ ਨੋਟ ਰਾਹੀਂ ਅਨਲੌਕ ਬੇਨਤੀ ਭੇਜੋ",
        appealSub: "ਬੋਲ ਕੇ ਆਪਣਾ ਸਪਸ਼ਟੀਕਰਨ ਰਿਕਾਰਡ ਕਰੋ — ਪ੍ਰਸ਼ਾਸਕ ਸੁਣ ਕੇ ਤੁਹਾਡਾ ਖਾਤਾ ਅਨਲੌਕ ਕਰਨਗੇ।",
        recStart: "ਵੌਇਸ ਨੋਟ ਰਿਕਾਰਡ ਕਰੋ",
        recStop: "ਰਿਕਾਰਡਿੰਗ ਰੋਕੋ",
        recRedo: "ਦੁਬਾਰਾ ਰਿਕਾਰਡ ਕਰੋ",
        uploadAlt: "ਜਾਂ ਆਡੀਓ ਫ਼ਾਈਲ ਚੁਣੋ",
        notePh: "ਵਿਕਲਪਿਕ ਛੋਟਾ ਸੁਨੇਹਾ (ਜੇ ਲੋੜ ਹੋਵੇ)...",
        sendBtn: "ਅਨਲੌਕ ਬੇਨਤੀ ਭੇਜੋ",
        sendingBtn: "ਭੇਜਿਆ ਜਾ ਰਿਹਾ ਹੈ...",
        sentTitle: "ਵੌਇਸ ਬੇਨਤੀ ਪ੍ਰਸ਼ਾਸਕ ਨੂੰ ਭੇਜੀ ਗਈ!",
        sentDesc: "ਜਾਂਚ ਪੂਰੀ ਹੋਣ 'ਤੇ ਤੁਹਾਡਾ ਖਾਤਾ ਅਨਲੌਕ ਕਰ ਦਿੱਤਾ ਜਾਵੇਗਾ।",
        backBtn: "ਸਾਈਨ ਇਨ ਸਕ੍ਰੀਨ 'ਤੇ ਵਾਪਸ ਜਾਓ",
      }
    : {
        title: "Account Locked by Administrator",
        subtitle: "Access to this AGROVISION farmer account has been temporarily suspended.",
        reasonLabel: "Suspension Reason",
        listenBtn: "Listen Reason",
        appealTitle: "Request Unlock via Voice Note",
        appealSub: "Record a quick voice message explaining why your account should be unlocked.",
        recStart: "Record Voice Note",
        recStop: "Stop Recording",
        recRedo: "Re-record",
        uploadAlt: "Or choose audio file",
        notePh: "Optional short note (if needed)...",
        sendBtn: "Send Unblock Voice Request",
        sendingBtn: "Sending Appeal...",
        sentTitle: "Voice Unblock Request Sent!",
        sentDesc: "The administrator will listen to your voice note and review your account.",
        backBtn: "Back to Sign In",
      };

  return (
    <div className="min-h-screen w-full bg-[#F5F6E0] flex flex-col items-center justify-center p-4 sm:p-6">
      <div className="w-full max-w-md bg-white border border-[#E8C4BE] rounded-3xl shadow-xl p-5 sm:p-7 space-y-4 text-center">
        <div className="flex justify-end">
          <div className="inline-flex items-center bg-[#EBF2E4] p-1 rounded-xl border border-[#B8CFA6]/80 text-[11px] font-bold">
            {[
              ["en", "English"],
              ["hi", "हिन्दी"],
              ["pa", "ਪੰਜਾਬੀ"],
            ].map(([code, lbl]) => (
              <button
                key={code}
                type="button"
                onClick={() => onSetLang && onSetLang(code)}
                className={`px-2 py-1 rounded-lg transition ${
                  lang === code ? "bg-[#5E7F47] text-white" : "text-[#3E4F47] hover:bg-white/70"
                }`}
              >
                {lbl}
              </button>
            ))}
          </div>
        </div>

        <div className="w-14 h-14 mx-auto rounded-2xl bg-[#FAF0ED] border border-[#E8C4BE] flex items-center justify-center text-[#96473A]">
          <svg className="w-7 h-7" fill="none" stroke="currentColor" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z" />
          </svg>
        </div>

        <div className="space-y-1">
          <h1 className="text-lg sm:text-xl font-extrabold text-[#252525]">{copy.title}</h1>
          <p className="text-xs text-[#646E62]">{copy.subtitle}</p>
        </div>

        {(farmerName || maskedPhone) && (
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-[#F3F5F0] border border-[#DCE2D5] text-xs font-bold text-[#3E4F47]">
            {farmerName && <span>{farmerName}</span>}
            {farmerName && maskedPhone && <span>·</span>}
            {maskedPhone && <span className="font-mono">{maskedPhone}</span>}
          </div>
        )}

        <div className="p-3.5 rounded-2xl bg-[#FAF0ED] border border-[#E8C4BE] text-left space-y-1.5">
          <div className="flex items-center justify-between gap-2">
            <span className="text-[10px] font-extrabold uppercase tracking-wider text-[#96473A]">{copy.reasonLabel}</span>
            <button
              type="button"
              onClick={() => speakAgroText(localizedReason, lang)}
              className="text-[10px] font-bold px-2 py-0.5 rounded-lg bg-white border border-[#E8C4BE] text-[#96473A] hover:bg-[#FAF0ED] inline-flex items-center gap-1"
            >
              <span>🔊</span>
              <span>{copy.listenBtn}</span>
            </button>
          </div>
          <div className="text-xs font-bold text-[#252525] leading-relaxed">{localizedReason}</div>
        </div>

        {/* Voice Note Unblock Appeal Card */}
        <div className="p-4 rounded-2xl bg-[#FAFBEE] border border-[#D5D8B3] text-left space-y-3">
          <div>
            <div className="text-xs font-extrabold text-[#252525] flex items-center gap-1.5">
              <span>🎙️</span>
              <span>{copy.appealTitle}</span>
            </div>
            <p className="text-[11px] text-[#646E62] mt-0.5">{copy.appealSub}</p>
          </div>

          {appealErr && (
            <div className="p-2.5 rounded-xl bg-[#FAF0ED] border border-[#E8C4BE] text-[11px] font-bold text-[#96473A]">
              {appealErr}
            </div>
          )}

          {appealSubmitted ? (
            <div className="p-3 rounded-xl bg-[#EBF2E4] border border-[#B8CFA6] space-y-1">
              <div className="text-xs font-extrabold text-[#425C31]">✓ {copy.sentTitle}</div>
              <div className="text-[11px] text-[#3E4F47]">{copy.sentDesc}</div>
              <div className="text-[10px] font-mono text-[#5E7F47]">ID: {appealSubmitted.request_id}</div>
            </div>
          ) : (
            <form onSubmit={handleSubmitAppeal} className="space-y-2.5">
              {!audioPreviewUrl ? (
                <div className="space-y-2">
                  {!recording ? (
                    <button
                      type="button"
                      onClick={startRecording}
                      className="w-full py-2.5 px-3 rounded-xl bg-[#C98842] hover:bg-[#A86F31] text-white text-xs font-extrabold transition flex items-center justify-center gap-2 shadow-xs"
                    >
                      <span>🎙️</span>
                      <span>{copy.recStart}</span>
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={stopRecording}
                      className="w-full py-2.5 px-3 rounded-xl bg-[#96473A] hover:bg-[#7D3A2F] text-white text-xs font-extrabold transition flex items-center justify-center gap-2 shadow-xs"
                    >
                      <span className="w-2.5 h-2.5 rounded-full bg-white animate-pulse"></span>
                      <span>{copy.recStop} ({fmtTimer(recordSeconds)})</span>
                    </button>
                  )}

                  <div className="flex items-center justify-center">
                    <input
                      ref={filePickRef}
                      type="file"
                      accept="audio/*"
                      className="hidden"
                      onChange={(e) => {
                        const f = e.target.files && e.target.files[0];
                        if (!f) return;
                        if (audioPreviewUrl) URL.revokeObjectURL(audioPreviewUrl);
                        setAudioBlob(f);
                        setAudioPreviewUrl(URL.createObjectURL(f));
                      }}
                    />
                    <button
                      type="button"
                      onClick={() => filePickRef.current && filePickRef.current.click()}
                      className="text-[11px] font-bold text-[#5E7F47] hover:underline"
                    >
                      {copy.uploadAlt}
                    </button>
                  </div>
                </div>
              ) : (
                <div className="space-y-2">
                  <audio controls src={audioPreviewUrl} className="w-full h-9" />
                  <div className="flex items-center justify-between text-[11px]">
                    <span className="font-mono text-[#646E62]">
                      {recordSeconds > 0 ? `${fmtTimer(recordSeconds)} recorded` : "Audio clip ready"}
                    </span>
                    <button
                      type="button"
                      onClick={clearRecordedAudio}
                      className="font-bold text-[#96473A] hover:underline"
                    >
                      {copy.recRedo}
                    </button>
                  </div>
                </div>
              )}

              <input
                type="text"
                maxLength="240"
                value={appealNote}
                onChange={(e) => setAppealNote(e.target.value)}
                placeholder={copy.notePh}
                className="w-full px-3 py-2 bg-white border border-[#DCE2D5] rounded-xl text-xs text-[#252525]"
              />

              {audioBlob && (
                <button
                  type="submit"
                  disabled={submitting}
                  className="w-full py-2.5 px-4 rounded-xl bg-[#5E7F47] hover:bg-[#486635] text-white text-xs font-extrabold transition disabled:opacity-50"
                >
                  {submitting ? copy.sendingBtn : copy.sendBtn}
                </button>
              )}
            </form>
          )}
        </div>

        <button
          type="button"
          onClick={onBackToLogin}
          className="w-full py-2.5 px-4 rounded-xl bg-[#EFF1DC] hover:bg-[#E2E6C5] border border-[#D5D8B3] text-[#3E4F47] text-xs font-extrabold transition"
        >
          {copy.backBtn}
        </button>
      </div>
    </div>
  );
}

// =========================================================================
// 11. AUTHENTICATION VIEW (Dedicated Standalone Portal with Language Support)
// =========================================================================
function AuthView({ currentUser, onLogin, onLogout, onNavigate, onAccountLocked, lang, onSetLang }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));
  const [mode, setMode] = useState("login");
  const [loginMethod, setLoginMethod] = useState("pin"); // "pin" | "otp"
  const [phone, setPhone] = useState("");
  const [pin, setPin] = useState("");
  const [showPin, setShowPin] = useState(false);
  const [newPin, setNewPin] = useState("");
  const [signupPin, setSignupPin] = useState("");
  const [signupConfirmPin, setSignupConfirmPin] = useState("");
  const [otp, setOtp] = useState("");
  const [challengeId, setChallengeId] = useState("");
  const [otpMessage, setOtpMessage] = useState("");
  const [otpCooldown, setOtpCooldown] = useState(0);
  const [otpLoading, setOtpLoading] = useState(false);
  const [name, setName] = useState("");
  const [farmName, setFarmName] = useState("");
  const [state, setState] = useState("Punjab");
  const [district, setDistrict] = useState("");
  const [loading, setLoading] = useState(false);
  const [googleLoading, setGoogleLoading] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (otpCooldown <= 0) return;
    const timer = setTimeout(() => setOtpCooldown((c) => Math.max(0, c - 1)), 1000);
    return () => clearTimeout(timer);
  }, [otpCooldown]);

  const resetAuthChallenges = () => {
    setError("");
    setOtp("");
    setChallengeId("");
    setOtpMessage("");
    setOtpCooldown(0);
  };

  const handlePhoneInput = (val) => {
    const cleaned = val.replace(/\D/g, "").slice(0, 10);
    setPhone(cleaned);
    if (challengeId) {
      setChallengeId("");
      setOtp("");
      setOtpMessage("");
    }
    if (error) setError("");
  };

  const handleSendOtp = async (purpose = "login") => {
    if (!phone || phone.length < 10) {
      setError(lang === "hi" ? "कृपया 10 अंकों का वैध मोबाइल नंबर दर्ज करें।" : lang === "pa" ? "ਕਿਰਪਾ ਕਰਕੇ 10 ਅੰਕਾਂ ਦਾ ਵੈਧ ਮੋਬਾਈਲ ਨੰਬਰ ਦਰਜ ਕਰੋ।" : "Please provide a valid 10-digit mobile number.");
      return false;
    }
    setError("");
    setOtpMessage("");
    setOtpLoading(true);
    try {
      const res = await window.AgriAPI.sendPhoneOtp(phone, purpose);
      setChallengeId(res.challenge_id || "");
      setOtpMessage(
        res.message ||
          (lang === "hi"
            ? "आपके WhatsApp पर 6 अंकों का सत्यापन OTP भेजा गया है।"
            : lang === "pa"
            ? "ਤੁਹਾਡੇ WhatsApp 'ਤੇ 6 ਅੰਕਾਂ ਦਾ ਪੁਸ਼ਟੀਕਰਨ OTP ਭੇਜਿਆ ਗਿਆ ਹੈ।"
            : "6-digit verification OTP sent to your WhatsApp.")
      );
      setOtpCooldown(30);
      return true;
    } catch (err) {
      if (err?.code === "ACCOUNT_LOCKED" && onAccountLocked) {
        onAccountLocked(err.lockInfo);
        return false;
      }
      setError(err?.message || "Unable to send WhatsApp verification OTP.");
      return false;
    } finally {
      setOtpLoading(false);
    }
  };

  const handleGoogleLogin = async () => {
    if (!window.AgroFirebaseAuth || !window.AgroFirebaseAuth.isReady) {
      setError(lang === "hi" ? "Firebase अभी लोड हो रहा है, कृपया एक क्षण में पुनः प्रयास करें।" : lang === "pa" ? "Firebase ਲੋਡ ਹੋ ਰਿਹਾ ਹੈ, ਕਿਰਪਾ ਕਰਕੇ ਕੁਝ ਸਕਿੰਟਾਂ ਵਿੱਚ ਦੁਬਾਰਾ ਕੋਸ਼ਿਸ਼ ਕਰੋ।" : "Firebase Google Sign-In is still initializing. Please try again in a moment.");
      return;
    }
    setError("");
    setGoogleLoading(true);
    try {
      const fbUser = await window.AgroFirebaseAuth.signInWithGoogle();
      let backendUser = null;
      if (window.AgriAPI && typeof window.AgriAPI.googleLogin === "function") {
        backendUser = await window.AgriAPI.googleLogin(fbUser.idToken, lang || "en", fbUser);
      }
      const loggedUser = {
        farmer_id: (backendUser && backendUser.farmer_id) || fbUser.uid,
        firebase_uid: fbUser.uid,
        auth_token: (backendUser && backendUser.auth_token) || null,
        name: (backendUser && backendUser.name) || fbUser.displayName,
        email: (backendUser && backendUser.email) || fbUser.email,
        photo_url: (backendUser && backendUser.photo_url) || fbUser.photoURL,
        phone: (backendUser && backendUser.phone) || "",
        auth_provider: "google",
        has_pin: Boolean(backendUser && backendUser.has_pin),
        onboarded: Boolean(backendUser && backendUser.onboarded),
        farm_id: (backendUser && backendUser.farm_id) || null,
        role: lang === "hi" ? "Google सत्यापित किसान" : lang === "pa" ? "Google ਪ੍ਰਮਾਣਿਤ ਕਿਸਾਨ" : "Google Verified Farmer",
        district: (backendUser && backendUser.district) || "",
        state: (backendUser && backendUser.state) || "",
        farm_name: (backendUser && backendUser.farm_name) || "",
      };
      onLogin(loggedUser);
      onNavigate("dashboard");
    } catch (err) {
      if (err?.code === "ACCOUNT_LOCKED" && onAccountLocked) {
        onAccountLocked(err.lockInfo);
        return;
      }
      if (err && err.code === "auth/popup-closed-by-user") {
        setError(lang === "hi" ? "Google साइन-इन पॉपअप बंद हो गया था।" : lang === "pa" ? "Google ਸਾਈਨ-ਇਨ ਪੌਪਅੱਪ ਬੰਦ ਹੋ ਗਿਆ ਸੀ।" : "Google Sign-In popup was closed before completing login.");
      } else if (err && err.code === "auth/unauthorized-domain") {
        const hostUrl = `${window.location.protocol}//localhost:${window.location.port || "3000"}`;
        setError(lang === "hi" ? `कृपया Google लॉगिन के लिए ${hostUrl} खोलें या Firebase Console में डोमेन जोड़ें।` : lang === "pa" ? `Google ਲੌਗਇਨ ਲਈ ${hostUrl} ਖੋਲ੍ਹੋ ਜਾਂ Firebase Console ਵਿੱਚ ਡੋਮੇਨ ਸ਼ਾਮਲ ਕਰੋ।` : `This host (${window.location.hostname}) is not authorized in Firebase Console yet. Open ${hostUrl} to sign in with Google.`);
      } else {
        setError(err?.message || "Google Sign-In failed. Please try again.");
      }
    } finally {
      setGoogleLoading(false);
    }
  };

  const handleLogin = async (e, demoShortcut = false) => {
    if (e && e.preventDefault) e.preventDefault();
    const targetPhone = demoShortcut ? "9382657200" : phone;
    if (!targetPhone || targetPhone.length < 10) {
      setError(lang === "hi" ? "कृपया 10 अंकों का वैध मोबाइल नंबर दर्ज करें।" : lang === "pa" ? "ਕਿਰਪਾ ਕਰਕੇ 10 ਅੰਕਾਂ ਦਾ ਵੈਧ ਮੋਬਾਈਲ ਨੰਬਰ ਦਰਜ ਕਰੋ।" : "Please provide a valid 10-digit mobile number.");
      return;
    }

    let payload;
    if (demoShortcut) {
      payload = { phone: "9382657200", demo_login: true };
    } else if (loginMethod === "otp") {
      if (!challengeId) {
        await handleSendOtp("login");
        return;
      }
      if (!otp || otp.trim().length < 4) {
        setError(lang === "hi" ? "कृपया WhatsApp पर प्राप्त 6 अंकों का OTP दर्ज करें।" : lang === "pa" ? "ਕਿਰਪਾ ਕਰਕੇ WhatsApp 'ਤੇ ਪ੍ਰਾਪਤ 6 ਅੰਕਾਂ ਦਾ OTP ਦਰਜ ਕਰੋ।" : "Please enter the 6-digit OTP sent to your WhatsApp.");
        return;
      }
      if (newPin.trim() && newPin.trim().length < 4) {
        setError(lang === "hi" ? "नया सुरक्षा PIN कम से कम 4 अक्षरों का होना चाहिए।" : lang === "pa" ? "ਨਵਾਂ ਸੁਰੱਖਿਆ PIN ਘੱਟੋ-ਘੱਟ 4 ਅੱਖਰਾਂ ਦਾ ਹੋਣਾ ਚਾਹੀਦਾ ਹੈ।" : "New Security PIN must be at least 4 characters.");
        return;
      }
      payload = {
        phone: targetPhone,
        otp: otp.trim(),
        challenge_id: challengeId,
        new_pin: newPin.trim() || undefined,
      };
    } else {
      if (!pin || pin.trim().length < 4) {
        setError(lang === "hi" ? "खाता सुरक्षित करने के लिए कृपया अपना सुरक्षा PIN दर्ज करें या WhatsApp OTP से सत्यापित करें।" : lang === "pa" ? "ਖਾਤੇ ਦੀ ਸੁਰੱਖਿਆ ਲਈ ਆਪਣਾ ਸੁਰੱਖਿਆ PIN ਦਰਜ ਕਰੋ ਜਾਂ WhatsApp OTP ਨਾਲ ਪ੍ਰਮਾਣਿਤ ਕਰੋ।" : "Please enter your Security PIN (min 4 chars) or switch to WhatsApp OTP.");
        return;
      }
      payload = { phone: targetPhone, pin: pin.trim() };
    }

    setError("");
    setLoading(true);
    try {
      const res = await window.AgriAPI.login(payload);
      const isDemo = res.phone === "9382657200";
      const loggedUser = {
        farmer_id: res.farmer_id,
        auth_token: res.auth_token || null,
        name: res.name || (isDemo ? "Adhayan Dam" : "AGROVISION Farmer"),
        phone: res.phone || targetPhone,
        auth_provider: res.auth_provider || "phone",
        has_pin: Boolean(res.has_pin),
        onboarded: Boolean(res.onboarded),
        farm_id: res.farm_id || null,
        role: isDemo ? "Lead Agronomist" : "Farm Owner",
        district: res.district || "",
        state: res.state || "",
        farm_name: res.farm_name || "",
      };
      onLogin(loggedUser);
      onNavigate("dashboard");
    } catch (err) {
      if (err?.code === "ACCOUNT_LOCKED" && onAccountLocked) {
        onAccountLocked(err.lockInfo);
        return;
      }
      const msg = err?.message || "Authentication failed. Please check your credentials.";
      setError(msg);
      if (!demoShortcut && loginMethod === "pin" && /does not have a Security PIN|locked|WhatsApp OTP/i.test(msg)) {
        setLoginMethod("otp");
      }
    } finally {
      setLoading(false);
    }
  };

  const handleSignup = async (e) => {
    if (e && e.preventDefault) e.preventDefault();
    if (!phone || phone.length < 10 || !name.trim()) {
      setError(lang === "hi" ? "कृपया अपना नाम और 10 अंकों का मोबाइल नंबर भरें।" : lang === "pa" ? "ਕਿਰਪਾ ਕਰਕੇ ਆਪਣਾ ਨਾਮ ਅਤੇ 10 ਅੰਕਾਂ ਦਾ ਮੋਬਾਈਲ ਨੰਬਰ ਭਰੋ।" : "Please fill your full name and valid 10-digit mobile number.");
      return;
    }
    if (!signupPin || signupPin.trim().length < 4) {
      setError(lang === "hi" ? "कम से कम 4 अक्षरों/अंकों का सुरक्षा PIN बनाएं।" : lang === "pa" ? "ਘੱਟੋ-ਘੱਟ 4 ਅੱਖਰਾਂ/ਅੰਕਾਂ ਦਾ ਸੁਰੱਖਿਆ PIN ਬਣਾਓ।" : "Please create a Security PIN / Password (at least 4 characters).");
      return;
    }
    if (signupPin.trim() !== signupConfirmPin.trim()) {
      setError(lang === "hi" ? "दोनों सुरक्षा PIN मेल नहीं खाते।" : lang === "pa" ? "ਦੋਵੇਂ ਸੁਰੱਖਿਆ PIN ਮੇਲ ਨਹੀਂ ਖਾਂਦੇ।" : "Security PIN and Confirm PIN do not match.");
      return;
    }
    if (!challengeId) {
      await handleSendOtp("signup");
      return;
    }
    if (!otp || otp.trim().length < 4) {
      setError(lang === "hi" ? "मोबाइल नंबर सत्यापित करने के लिए WhatsApp पर भेजा गया 6 अंकों का OTP दर्ज करें।" : lang === "pa" ? "ਮੋਬਾਈਲ ਨੰਬਰ ਦੀ ਪੁਸ਼ਟੀ ਕਰਨ ਲਈ WhatsApp 'ਤੇ ਭੇਜਿਆ 6 ਅੰਕਾਂ ਦਾ OTP ਦਰਜ ਕਰੋ।" : "Please enter the 6-digit WhatsApp OTP sent to verify ownership of this mobile number.");
      return;
    }
    setError("");
    setLoading(true);
    try {
      const res = await window.AgriAPI.signup({
        phone,
        name: name.trim(),
        pin: signupPin.trim(),
        otp: otp.trim(),
        challenge_id: challengeId,
        farm_name: farmName.trim() || `${name.trim()}'s Farm`,
        state: state || "Punjab",
        district: district.trim() || "Ludhiana",
        preferred_language: lang || "en",
      });
      const registeredUser = {
        farmer_id: res.farmer_id,
        auth_token: res.auth_token || null,
        name: res.name || name.trim(),
        phone: res.phone || phone,
        auth_provider: res.auth_provider || "phone",
        has_pin: true,
        onboarded: Boolean(res.onboarded),
        farm_id: res.farm_id || null,
        role: "Farm Owner & Operator",
        district: res.district || district,
        state: res.state || state,
        farm_name: res.farm_name || (farmName || `${name.trim()}'s Farm`),
      };
      onLogin(registeredUser);
      onNavigate("dashboard");
    } catch (err) {
      setError(err?.message || "Registration verification failed. Please check your OTP and details.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#F5F6E0] flex flex-col font-sans select-none">
      {/* 1. STANDALONE TOP BAR (Minimal Header on Auth Page) */}
      <header className="w-full bg-white/90 backdrop-blur-md border-b border-[#DCE2D5] px-6 py-3 flex items-center justify-between shadow-xs sticky top-0 z-50">
        {/* BRAND IDENTITY WITH OFFICIAL LOGO */}
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-[#14281F] flex items-center justify-center overflow-hidden shadow-xs border border-[#28402D] p-1">
            <img
              src="images/agrovision_logo.jpg"
              alt="AGROVISION Logo"
              className="w-full h-full object-contain"
            />
          </div>
          <span className="text-xl font-extrabold tracking-tight text-[#252525] font-sans">
            AGROVISION
          </span>
        </div>

        {/* RIGHT SIDE: LANGUAGE SELECTOR + BACK TO DASHBOARD IF AUTHENTICATED */}
        <div className="flex items-center gap-3">
          {/* Prominent Language Bar */}
          <div className="flex items-center bg-[#EBF2E4] p-1 rounded-xl border border-[#B8CFA6]/70 shadow-xs">
            <span className="px-1.5 text-[#5E7F47] hidden sm:inline-flex items-center">
              <AgroIcon name="globe" className="w-3.5 h-3.5" />
            </span>
            <button
              type="button"
              onClick={() => onSetLang && onSetLang("en")}
              className={`px-3 py-1 rounded-lg text-xs font-bold transition ${
                lang === "en"
                  ? "bg-[#5E7F47] text-white shadow-xs font-extrabold"
                  : "text-[#3E4F47] hover:text-[#252525] hover:bg-white/70"
              }`}
              title="Switch to English"
            >
              English
            </button>
            <button
              type="button"
              onClick={() => onSetLang && onSetLang("hi")}
              className={`px-3 py-1 rounded-lg text-xs font-bold transition ${
                lang === "hi"
                  ? "bg-[#5E7F47] text-white shadow-xs font-extrabold"
                  : "text-[#3E4F47] hover:text-[#252525] hover:bg-white/70"
              }`}
              title="हिन्दी में बदलें"
            >
              हिन्दी
            </button>
            <button
              type="button"
              onClick={() => onSetLang && onSetLang("pa")}
              className={`px-3 py-1 rounded-lg text-xs font-bold transition ${
                lang === "pa"
                  ? "bg-[#5E7F47] text-white shadow-xs font-extrabold"
                  : "text-[#3E4F47] hover:text-[#252525] hover:bg-white/70"
              }`}
              title="ਪੰਜਾਬੀ ਵਿੱਚ ਬਦਲੋ"
            >
              ਪੰਜਾਬੀ
            </button>
          </div>

          {/* Return to Dashboard if currentUser exists */}
          {currentUser && (
            <button
              type="button"
              onClick={() => onNavigate("dashboard")}
              className="px-3.5 py-1.5 rounded-xl bg-white border border-[#DCE2D5] text-[#3E4F47] hover:text-[#252525] hover:bg-[#F3F5F0] text-xs font-bold transition flex items-center gap-1.5 shadow-xs"
            >
              <AgroIcon name="arrowLeft" className="w-3.5 h-3.5" />
              <span>{lang === "hi" ? "डैशबोर्ड पर वापस जाएं" : lang === "pa" ? "ਡੈਸ਼ਬੋਰਡ 'ਤੇ ਵਾਪਸ ਜਾਓ" : "Back to Dashboard"}</span>
            </button>
          )}
        </div>
      </header>

      {/* 2. CENTERED AUTHENTICATION CARD */}
      <div className="flex-1 flex items-center justify-center p-6 sm:p-10">
        <SpotlightCard
          theme="light"
          spotlightColor="#5E7F47"
          intensity={0.09}
          borderGlow={0.35}
          proximity={90}
          className="w-full max-w-md"
          style={{ borderRadius: "1.5rem", padding: "2rem" }}
        >
          <div className="space-y-6">
          
          {/* Card Header */}
          <div className="text-center space-y-2 border-b border-[#DCE2D5] pb-5">
            <div className="w-16 h-16 rounded-2xl bg-[#14281F] flex items-center justify-center mx-auto shadow-sm border border-[#28402D] overflow-hidden p-1.5">
              <img
                src="images/agrovision_logo.jpg"
                alt="AGROVISION Logo"
                className="w-full h-full object-contain"
              />
            </div>
            <h2 className="text-xl font-extrabold text-[#252525] tracking-tight flex justify-center">
              <BlurText text={t("auth_title", "AGROVISION Farmer Portal")} delay={40} duration={340} />
            </h2>
            <p className="text-xs text-[#646E62] max-w-xs mx-auto leading-relaxed">
              {t("auth_subtitle", "Access localized field telemetry, diagnostic history, and advisory SMS alerts.")}
            </p>
          </div>

          {/* Mode Switcher Tabs */}
          <div className="flex bg-[#F3F5F0] p-1.5 rounded-2xl border border-[#DCE2D5]">
            <button
              type="button"
              onClick={() => { setMode("login"); resetAuthChallenges(); }}
              className={`flex-1 py-2 rounded-xl text-xs font-bold transition ${
                mode === "login" ? "bg-white text-[#252525] shadow-xs font-extrabold" : "text-[#646E62] hover:text-[#252525]"
              }`}
            >
              {t("auth_tab_login", "Sign In")}
            </button>
            <button
              type="button"
              onClick={() => { setMode("signup"); resetAuthChallenges(); }}
              className={`flex-1 py-2 rounded-xl text-xs font-bold transition ${
                mode === "signup" ? "bg-white text-[#252525] shadow-xs font-extrabold" : "text-[#646E62] hover:text-[#252525]"
              }`}
            >
              {t("auth_tab_signup", "Register Farm")}
            </button>
          </div>

          {/* Error / OTP Status Messages */}
          {error && (
            <div className="p-3 bg-[#FAF0ED] text-[#96473A] border border-[#E8C4BE] rounded-xl text-xs font-semibold flex items-center gap-2">
              <AgroIcon name="alert" className="w-4 h-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}
          {otpMessage && !error && (
            <div className="p-3 bg-[#EBF2E4] text-[#3E4F47] border border-[#B8CFA6] rounded-xl text-xs font-semibold flex items-center gap-2">
              <AgroIcon name="check" className="w-4 h-4 shrink-0 text-[#5E7F47]" />
              <span>{otpMessage}</span>
            </div>
          )}

          {/* Google Sign-In via Firebase */}
          <div className="space-y-3">
            <ClickSpark block sparkColor="#5E7F47" sparkRadius={14} sparkSize={6}>
              <Magnet block padding={22} magnetStrength={9}>
                <button
                  type="button"
                  onClick={handleGoogleLogin}
                  disabled={googleLoading || loading}
                  className="w-full py-2.5 px-4 bg-white hover:bg-[#F3F5F0] text-[#252525] border border-[#DCE2D5] rounded-xl text-xs font-extrabold shadow-xs transition disabled:opacity-50 flex items-center justify-center gap-2.5"
                >
                  <svg className="w-4 h-4 shrink-0" viewBox="0 0 24 24" aria-hidden="true">
                    <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"/>
                    <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"/>
                    <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z"/>
                    <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"/>
                  </svg>
                  <span>{googleLoading ? t("auth_google_loading", "Connecting with Google...") : t("auth_google_btn", "Continue with Google")}</span>
                </button>
              </Magnet>
            </ClickSpark>

            <div className="relative flex items-center py-0.5">
              <div className="flex-grow border-t border-[#DCE2D5]"></div>
              <span className="shrink mx-3 text-[10px] font-bold uppercase tracking-wider text-[#646E62]">
                {t("auth_or_divider", "or continue with mobile")}
              </span>
              <div className="flex-grow border-t border-[#DCE2D5]"></div>
            </div>
          </div>

          {/* Form Content */}
          {mode === "login" ? (
            <form onSubmit={(e) => handleLogin(e, false)} className="space-y-4">
              <div>
                <label className="block text-xs font-bold text-[#3E4F47] mb-1.5">
                  {t("auth_phone", "Mobile Phone Number")}
                </label>
                <div className="relative">
                  <span className="absolute left-3.5 top-2.5 text-xs font-extrabold text-[#646E62] border-r border-[#DCE2D5] pr-2.5">
                    +91
                  </span>
                  <input
                    type="tel"
                    maxLength="10"
                    value={phone}
                    onChange={(e) => handlePhoneInput(e.target.value)}
                    placeholder="9382657200"
                    className="w-full pl-16 pr-4 py-2.5 bg-[#EBF2E4] border border-[#DCE2D5] rounded-xl text-xs font-mono font-bold text-[#252525] focus:ring-2 focus:ring-[#88A76E] focus:outline-none"
                  />
                </div>
              </div>

              {/* Verification Method Toggle: Security PIN vs WhatsApp OTP */}
              <div className="flex items-center justify-between gap-2 bg-[#F3F5F0] p-1 rounded-xl border border-[#DCE2D5]">
                <button
                  type="button"
                  onClick={() => { setLoginMethod("pin"); setError(""); }}
                  className={`flex-1 py-1.5 rounded-lg text-[11px] font-bold transition ${
                    loginMethod === "pin" ? "bg-white text-[#252525] shadow-xs" : "text-[#646E62] hover:text-[#252525]"
                  }`}
                >
                  {lang === "hi" ? "सुरक्षा PIN से लॉगिन" : lang === "pa" ? "ਸੁਰੱਖਿਆ PIN ਨਾਲ ਲੌਗਇਨ" : "Verify with Security PIN"}
                </button>
                <button
                  type="button"
                  onClick={() => { setLoginMethod("otp"); setError(""); }}
                  className={`flex-1 py-1.5 rounded-lg text-[11px] font-bold transition ${
                    loginMethod === "otp" ? "bg-white text-[#252525] shadow-xs" : "text-[#646E62] hover:text-[#252525]"
                  }`}
                >
                  {lang === "hi" ? "WhatsApp OTP से सत्यापित करें" : lang === "pa" ? "WhatsApp OTP ਨਾਲ ਪੁਸ਼ਟੀ ਕਰੋ" : "Verify via WhatsApp OTP"}
                </button>
              </div>

              {loginMethod === "pin" ? (
                <div className="space-y-1">
                  <div className="flex items-center justify-between">
                    <label htmlFor="login-pin-input" className="block text-xs font-bold text-[#3E4F47]">
                      {lang === "hi" ? "सुरक्षा PIN / पासवर्ड" : lang === "pa" ? "ਸੁਰੱਖਿਆ PIN / ਪਾਸਵਰਡ" : "Security PIN / Password"}
                    </label>
                    <button
                      type="button"
                      onClick={() => { setLoginMethod("otp"); setError(""); }}
                      className="agro-inline-micro text-[11px] font-bold text-[#5E7F47] hover:underline"
                    >
                      {lang === "hi" ? "PIN भूल गए? OTP भेजें" : lang === "pa" ? "PIN ਭੁੱਲ ਗਏ? OTP ਭੇਜੋ" : "Forgot PIN? Use WhatsApp OTP"}
                    </button>
                  </div>
                  <PasswordField
                    id="login-pin-input"
                    value={pin}
                    onChange={(e) => { setPin(e.target.value); if (error) setError(""); }}
                    placeholder={lang === "hi" ? "अपना सुरक्षा PIN दर्ज करें" : lang === "pa" ? "ਆਪਣਾ ਸੁਰੱਖਿਆ PIN ਦਰਜ ਕਰੋ" : "Enter your 4+ char PIN"}
                    autoComplete="current-password"
                    maxLength={32}
                  />
                </div>
              ) : (
                <div className="space-y-3 bg-[#F8FAF6] p-3 rounded-xl border border-[#DCE2D5]">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-[11px] font-bold text-[#3E4F47]">
                      {lang === "hi" ? "WhatsApp सत्यापन कोड" : lang === "pa" ? "WhatsApp ਪੁਸ਼ਟੀਕਰਨ ਕੋਡ" : "WhatsApp Verification Code"}
                    </span>
                    <button
                      type="button"
                      onClick={() => handleSendOtp("login")}
                      disabled={otpLoading || otpCooldown > 0 || phone.length < 10}
                      className="px-3 py-1 rounded-lg bg-[#5E7F47] text-white text-[11px] font-bold disabled:opacity-50"
                    >
                      {otpLoading
                        ? (lang === "hi" ? "भेजा जा रहा है..." : lang === "pa" ? "ਭੇਜਿਆ ਜਾ ਰਿਹਾ ਹੈ..." : "Sending...")
                        : otpCooldown > 0
                        ? `${otpCooldown}s`
                        : challengeId
                        ? (lang === "hi" ? "OTP पुनः भेजें" : lang === "pa" ? "OTP ਦੁਬਾਰਾ ਭੇਜੋ" : "Resend OTP")
                        : (lang === "hi" ? "OTP भेजें" : lang === "pa" ? "OTP ਭੇਜੋ" : "Send WhatsApp OTP")}
                    </button>
                  </div>
                  {challengeId && (
                    <>
                      <input
                        type="text"
                        inputMode="numeric"
                        maxLength="6"
                        value={otp}
                        onChange={(e) => setOtp(e.target.value.replace(/\D/g, "").slice(0, 6))}
                        placeholder={lang === "hi" ? "6 अंकों का WhatsApp OTP दर्ज करें" : lang === "pa" ? "6 ਅੰਕਾਂ ਦਾ WhatsApp OTP ਦਰਜ ਕਰੋ" : "Enter 6-digit WhatsApp OTP"}
                        className="w-full px-3.5 py-2 bg-white border border-[#DCE2D5] rounded-xl text-xs font-mono font-bold tracking-widest text-[#252525] focus:ring-2 focus:ring-[#88A76E] focus:outline-none"
                      />
                      <PasswordField
                        id="reset-new-pin-input"
                        value={newPin}
                        onChange={(e) => setNewPin(e.target.value)}
                        placeholder={lang === "hi" ? "वैकल्पिक: नया सुरक्षा PIN सेट करें (4+ अक्षर)" : lang === "pa" ? "ਵਿਕਲਪਿਕ: ਨਵਾਂ ਸੁਰੱਖਿਆ PIN ਸੈੱਟ ਕਰੋ (4+ ਅੱਖਰ)" : "Optional: Set/Update Security PIN (4+ chars)"}
                        autoComplete="new-password"
                        maxLength={32}
                        className="bg-white"
                      />
                    </>
                  )}
                </div>
              )}

              <ClickSpark block sparkColor="#FFFFFF" sparkRadius={16} sparkSize={7}>
                <Magnet block padding={22} magnetStrength={9}>
                  <button
                    type="submit"
                    disabled={loading || otpLoading}
                    className="w-full py-3 bg-[#5E7F47] hover:bg-[#486635] text-white rounded-xl text-xs font-extrabold shadow-xs transition disabled:opacity-50 flex items-center justify-center gap-2"
                  >
                    {loading ? (
                      <span>{lang === "hi" ? "सत्यापित हो रहा है..." : lang === "pa" ? "ਪ੍ਰਮਾਣਿਤ ਹੋ ਰਿਹਾ ਹੈ..." : "Verifying Identity..."}</span>
                    ) : loginMethod === "otp" && !challengeId ? (
                      <span>{lang === "hi" ? "WhatsApp सत्यापन OTP भेजें" : lang === "pa" ? "WhatsApp ਪੁਸ਼ਟੀਕਰਨ OTP ਭੇਜੋ" : "Send WhatsApp Verification OTP"}</span>
                    ) : loginMethod === "otp" ? (
                      <span>{lang === "hi" ? "OTP सत्यापित करें और साइन इन करें" : lang === "pa" ? "OTP ਦੀ ਪੁਸ਼ਟੀ ਕਰੋ ਅਤੇ ਸਾਈਨ ਇਨ ਕਰੋ" : "Verify OTP & Sign In"}</span>
                    ) : (
                      <span>{lang === "hi" ? "PIN सत्यापित करें और साइन इन करें" : lang === "pa" ? "PIN ਦੀ ਪੁਸ਼ਟੀ ਕਰੋ ਅਤੇ ਸਾਈਨ ਇਨ ਕਰੋ" : "Verify PIN & Sign In"}</span>
                    )}
                  </button>
                </Magnet>
              </ClickSpark>

              <button
                type="button"
                onClick={() => handleLogin(null, true)}
                disabled={loading}
                className="w-full py-2.5 bg-[#F3F5F0] hover:bg-[#DCE2D5]/60 text-[#3E4F47] border border-[#DCE2D5] rounded-xl text-xs font-bold transition flex items-center justify-center gap-1.5"
              >
                <AgroIcon name="leaf" className="w-3.5 h-3.5 text-[#5E7F47]" />
                <span>{lang === "hi" ? "1-क्लिक डेमो क्रेडेंशियल (अध्ययन दाम)" : lang === "pa" ? "1-ਕਲਿੱਕ ਡੈਮੋ ਖਾਤਾ (ਅਧਯਨ ਦਾਮ)" : "1-Click Demo Credentials (Adhayan Dam)"}</span>
              </button>
            </form>
          ) : (
            <form onSubmit={handleSignup} className="space-y-3.5">
              <div>
                <label className="block text-xs font-bold text-[#3E4F47] mb-1">
                  {t("auth_name", "Full Name")}
                </label>
                <input
                  type="text"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Adhayan Dam"
                  className="w-full p-2.5 bg-[#EBF2E4] border border-[#DCE2D5] rounded-xl text-xs text-[#252525] focus:ring-2 focus:ring-[#88A76E] focus:outline-none"
                  required
                />
              </div>
              <div>
                <label className="block text-xs font-bold text-[#3E4F47] mb-1">
                  {t("auth_phone", "Mobile Phone Number")}
                </label>
                <div className="flex gap-2">
                  <div className="relative flex-1">
                    <span className="absolute left-3 top-2.5 text-xs font-extrabold text-[#646E62] border-r border-[#DCE2D5] pr-2">
                      +91
                    </span>
                    <input
                      type="tel"
                      maxLength="10"
                      value={phone}
                      onChange={(e) => handlePhoneInput(e.target.value)}
                      placeholder="9382657200"
                      className="w-full pl-14 pr-3 py-2.5 bg-[#EBF2E4] border border-[#DCE2D5] rounded-xl text-xs font-mono font-bold text-[#252525] focus:ring-2 focus:ring-[#88A76E] focus:outline-none"
                      required
                    />
                  </div>
                  <button
                    type="button"
                    onClick={() => handleSendOtp("signup")}
                    disabled={otpLoading || otpCooldown > 0 || phone.length < 10}
                    className="px-3 py-2 rounded-xl bg-[#3E4F47] hover:bg-[#2E3C35] text-white text-[11px] font-bold whitespace-nowrap disabled:opacity-50"
                  >
                    {otpLoading
                      ? "..."
                      : otpCooldown > 0
                      ? `${otpCooldown}s`
                      : challengeId
                      ? (lang === "hi" ? "पुनः भेजें" : lang === "pa" ? "ਦੁਬਾਰਾ ਭੇਜੋ" : "Resend")
                      : (lang === "hi" ? "OTP भेजें" : lang === "pa" ? "OTP ਭੇਜੋ" : "Send OTP")}
                  </button>
                </div>
              </div>

              {challengeId && (
                <div className="bg-[#F8FAF6] p-3 rounded-xl border border-[#B8CFA6]">
                  <label className="block text-[11px] font-bold text-[#3E4F47] mb-1">
                    {lang === "hi" ? "WhatsApp सत्यापन OTP (6 अंक)" : lang === "pa" ? "WhatsApp ਪੁਸ਼ਟੀਕਰਨ OTP (6 ਅੰਕ)" : "WhatsApp Verification OTP (6 digits)"}
                  </label>
                  <input
                    type="text"
                    inputMode="numeric"
                    maxLength="6"
                    value={otp}
                    onChange={(e) => setOtp(e.target.value.replace(/\D/g, "").slice(0, 6))}
                    placeholder="123456"
                    className="w-full p-2.5 bg-white border border-[#DCE2D5] rounded-xl text-xs font-mono font-bold tracking-widest text-[#252525] focus:ring-2 focus:ring-[#88A76E] focus:outline-none"
                    required
                  />
                </div>
              )}

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                <PasswordField
                  id="signup-pin-input"
                  label={lang === "hi" ? "सुरक्षा PIN बनाएं" : lang === "pa" ? "ਸੁਰੱਖਿਆ PIN ਬਣਾਓ" : "Create Security PIN"}
                  value={signupPin}
                  onChange={(e) => setSignupPin(e.target.value)}
                  placeholder="4+ chars"
                  autoComplete="new-password"
                  maxLength={32}
                  required
                />
                <PasswordField
                  id="signup-confirm-pin-input"
                  label={lang === "hi" ? "PIN की पुष्टि करें" : lang === "pa" ? "PIN ਦੀ ਪੁਸ਼ਟੀ ਕਰੋ" : "Confirm PIN"}
                  value={signupConfirmPin}
                  onChange={(e) => setSignupConfirmPin(e.target.value)}
                  placeholder="Re-enter PIN"
                  autoComplete="new-password"
                  maxLength={32}
                  required
                />
              </div>

              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="block text-xs font-bold text-[#3E4F47] mb-1">
                    {t("auth_state", "State")}
                  </label>
                  <select
                    value={state}
                    onChange={(e) => setState(e.target.value)}
                    className="w-full p-2.5 bg-[#EBF2E4] border border-[#DCE2D5] rounded-xl text-xs text-[#252525] focus:ring-2 focus:ring-[#88A76E]"
                  >
                    <option value="West Bengal">West Bengal</option>
                    <option value="Punjab">Punjab</option>
                    <option value="Madhya Pradesh">Madhya Pradesh</option>
                    <option value="Maharashtra">Maharashtra</option>
                    <option value="Haryana">Haryana</option>
                    <option value="Uttar Pradesh">Uttar Pradesh</option>
                    <option value="Rajasthan">Rajasthan</option>
                    <option value="Gujarat">Gujarat</option>
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-bold text-[#3E4F47] mb-1">
                    {t("auth_district", "District")}
                  </label>
                  <input
                    type="text"
                    value={district}
                    onChange={(e) => setDistrict(e.target.value)}
                    placeholder="Bardhaman"
                    className="w-full p-2.5 bg-[#EBF2E4] border border-[#DCE2D5] rounded-xl text-xs text-[#252525] focus:ring-2 focus:ring-[#88A76E]"
                  />
                </div>
              </div>
              <div>
                <label className="block text-xs font-bold text-[#3E4F47] mb-1">
                  {t("auth_farm_name", "Farm Name / Village")}
                </label>
                <input
                  type="text"
                  value={farmName}
                  onChange={(e) => setFarmName(e.target.value)}
                  placeholder="Bardhaman North Farm"
                  className="w-full p-2.5 bg-[#EBF2E4] border border-[#DCE2D5] rounded-xl text-xs text-[#252525] focus:ring-2 focus:ring-[#88A76E]"
                />
              </div>

              <ClickSpark block sparkColor="#FFFFFF" sparkRadius={16} sparkSize={7}>
                <Magnet block padding={22} magnetStrength={9}>
                  <button
                    type="submit"
                    disabled={loading || otpLoading}
                    className="w-full py-3 bg-[#5E7F47] hover:bg-[#486635] text-white rounded-xl text-xs font-extrabold shadow-xs transition mt-2 disabled:opacity-50"
                  >
                    {loading ? (
                      <span>{lang === "hi" ? "पंजीकरण हो रहा है..." : lang === "pa" ? "ਰਜਿਸਟ੍ਰੇਸ਼ਨ ਹੋ ਰਿਹਾ ਹੈ..." : "Verifying & Registering..."}</span>
                    ) : !challengeId ? (
                      <span>{lang === "hi" ? "WhatsApp OTP भेजें और नंबर सत्यापित करें" : lang === "pa" ? "WhatsApp OTP ਭੇਜੋ ਅਤੇ ਨੰਬਰ ਦੀ ਪੁਸ਼ਟੀ ਕਰੋ" : "Send WhatsApp OTP to Verify Phone"}</span>
                    ) : (
                      <span>{t("auth_submit_signup", "Complete Farm Registration")}</span>
                    )}
                  </button>
                </Magnet>
              </ClickSpark>
            </form>
          )}
          </div>
        </SpotlightCard>
      </div>
    </div>
  );
}

// =========================================================================
// 12. FIRST-LOGIN FARM ONBOARDING WIZARD
// =========================================================================
function OnboardingView({ currentUser, onComplete, onLogout, onDeleteRequest, onToast, lang, onSetLang }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));
  const [name, setName] = useState(currentUser?.name || "");
  const [phone, setPhone] = useState(currentUser?.phone || "");
  const [farmName, setFarmName] = useState("");
  const [state, setState] = useState("Punjab");
  const [district, setDistrict] = useState("");
  const [latitude, setLatitude] = useState(30.9010);
  const [longitude, setLongitude] = useState(75.8573);
  const [crop, setCrop] = useState("Wheat");
  const [stage, setStage] = useState("Vegetative");
  const [acreage, setAcreage] = useState("3.5");
  const [soilType, setSoilType] = useState("Alluvial Loam");
  const [sowingDate, setSowingDate] = useState(() => {
    const d = new Date();
    d.setDate(d.getDate() - 30);
    return d.toISOString().slice(0, 10);
  });
  const [geoMatches, setGeoMatches] = useState([]);
  const [locLoading, setLocLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [step, setStep] = useState(1);

  const allCrops = (typeof window !== "undefined" && Array.isArray(window.CROPS_104_DATA) && window.CROPS_104_DATA.length > 0)
    ? window.CROPS_104_DATA
    : [{ crop_name: "Wheat" }, { crop_name: "Rice" }, { crop_name: "Soybean" }, { crop_name: "Cotton" }];

  const handleDetectGPS = () => {
    if (!navigator.geolocation) {
      if (onToast) onToast("GPS Unavailable", "Enter district name and click Find Coordinates.", "info");
      return;
    }
    setLocLoading(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setLatitude(parseFloat(pos.coords.latitude.toFixed(4)));
        setLongitude(parseFloat(pos.coords.longitude.toFixed(4)));
        setLocLoading(false);
        if (onToast) onToast(t("onb_gps_success", "GPS coordinates linked"), `${pos.coords.latitude.toFixed(4)}, ${pos.coords.longitude.toFixed(4)}`);
      },
      () => {
        setLocLoading(false);
        if (onToast) onToast("Location Permission Denied", "Use Find Coordinates below to search your village/district.", "info");
      },
      { timeout: 6000 }
    );
  };

  const handleFindCoordinates = async () => {
    const q = district.trim() || state;
    if (!q) return;
    setLocLoading(true);
    try {
      const results = await window.AgriAPI.geocodeLocation(q);
      setGeoMatches(results);
      if (results.length > 0) {
        const first = results[0];
        setLatitude(first.latitude);
        setLongitude(first.longitude);
        if (first.state) setState(first.state);
        if (first.district || first.name) setDistrict(first.district || first.name);
      } else if (onToast) {
        onToast("No Match Found", "Try entering a nearby city or district name.", "info");
      }
    } finally {
      setLocLoading(false);
    }
  };

  const handleAdvanceStep = (e) => {
    if (e && e.preventDefault) e.preventDefault();
    if (e && e.stopPropagation) e.stopPropagation();
    if (step === 1) {
      if (!name.trim()) {
        if (onToast) onToast("Name Required", "Please enter your farmer name before continuing.", "error");
        return;
      }
      setStep(2);
      return;
    }
    if (step === 2) {
      if (!farmName.trim() || !district.trim()) {
        if (onToast) onToast("Location Required", "Please enter your farm plot name and district/village.", "error");
        return;
      }
      setStep(3);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (step < 3) {
      handleAdvanceStep();
      return;
    }
    if (!name.trim() || !farmName.trim() || !district.trim()) {
      if (onToast) onToast("Incomplete Details", "Please fill farmer name, farm name, and district/village.", "error");
      return;
    }
    setSaving(true);
    try {
      const saved = await window.AgriAPI.saveOnboarding({
        farmer_id: currentUser.farmer_id,
        name: name.trim(),
        phone: phone.trim() || null,
        preferred_language: lang || "en",
        farm_name: farmName.trim(),
        state: state.trim(),
        district: district.trim(),
        latitude: parseFloat(latitude),
        longitude: parseFloat(longitude),
        acreage: parseFloat(acreage) || 2.5,
        current_crop: crop,
        crop_stage: stage,
        soil_type: soilType,
        sowing_date: sowingDate,
      });
      onComplete({
        ...currentUser,
        auth_token: saved.auth_token || currentUser.auth_token || null,
        name: saved.name || name.trim(),
        phone: saved.phone || phone.trim(),
        onboarded: true,
        farm_id: saved.farm_id || currentUser.farm_id,
        farm_name: saved.farm_name || farmName.trim(),
        state: saved.state || state,
        district: saved.district || district,
      });
    } catch (err) {
      if (onToast) onToast("Save Failed", err.message || "Could not save onboarding profile.", "error");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#F5F6E0] flex flex-col font-sans">
      <header className="w-full bg-white border-b border-[#DCE2D5] px-6 py-3 flex items-center justify-between shadow-xs">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-[#14281F] flex items-center justify-center overflow-hidden border border-[#28402D] p-1">
            <img src="images/agrovision_logo.jpg" alt="AGROVISION Logo" className="w-full h-full object-contain" />
          </div>
          <span className="text-xl font-extrabold text-[#252525]">AGROVISION</span>
        </div>
        <div className="flex items-center gap-3">
          <div className="flex items-center bg-[#EBF2E4] p-1 rounded-xl border border-[#B8CFA6]/70 text-xs">
            <button type="button" onClick={() => onSetLang("en")} className={`px-2 py-1 rounded-lg font-bold ${lang === "en" ? "bg-[#5E7F47] text-white" : "text-[#646E62]"}`}>EN</button>
            <button type="button" onClick={() => onSetLang("hi")} className={`px-2 py-1 rounded-lg font-bold ${lang === "hi" ? "bg-[#5E7F47] text-white" : "text-[#646E62]"}`}>हिन्दी</button>
            <button type="button" onClick={() => onSetLang("pa")} className={`px-2 py-1 rounded-lg font-bold ${lang === "pa" ? "bg-[#5E7F47] text-white" : "text-[#646E62]"}`}>ਪੰਜਾਬੀ</button>
          </div>
          <button type="button" onClick={onLogout} className="text-xs font-bold text-[#646E62] hover:text-[#96473A]">
            {t("sign_out", "Sign Out")}
          </button>
        </div>
      </header>

      <div className="flex-1 flex items-center justify-center p-6">
        <div className="w-full max-w-2xl bg-white border border-[#DCE2D5] rounded-2xl p-6 sm:p-7 shadow-sm space-y-5">
          <div className="space-y-1 border-b border-[#DCE2D5] pb-4">
            <div className="flex items-center justify-between flex-wrap gap-2">
              <h1 className="text-xl font-extrabold text-[#252525]">{t("onb_title", "Personalize Your Farm Profile")}</h1>
              <span className="text-[11px] font-bold bg-[#EBF2E4] text-[#425C31] px-3 py-1 rounded-md border border-[#B8CFA6]">
                {currentUser?.email || currentUser?.phone || "First Login Setup"}
              </span>
            </div>
            <p className="text-xs text-[#646E62] leading-relaxed">
              {t("onb_subtitle", "Tell us about your land parcel and primary crop so weather forecasts, NPK targets, and AI pathology alerts are tailored exclusively to your farm.")}
            </p>
          </div>

          {/* 3-Step React Bits Stepper */}
          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (step < 3) handleAdvanceStep(e);
              else handleSubmit(e);
            }}
          >
            <Stepper
              step={step}
              onStepChange={setStep}
              indicator="numbers"
              orientation="horizontal"
              transition="slide"
              linear={true}
              theme="light"
              accentColor="#5E7F47"
              frame={false}
              radius={16}
              width="100%"
              backButtonText={t("back_btn", "Back")}
              nextButtonText={String(t("next_step_btn", "Continue")).replace(/\s*→\s*$/, "")}
              completeButtonText={saving ? t("onb_saving", "Tailoring Dashboard...") : t("onb_submit", "Save & Open My Personalized Dashboard")}
              nextButtonProps={{
                disabled: saving,
                onClick: (e) => {
                  if (step === 1 && !name.trim()) {
                    e.preventDefault();
                    if (onToast) onToast("Name Required", "Please enter your farmer name before continuing.", "error");
                    return;
                  }
                  if (step === 2 && (!farmName.trim() || !district.trim())) {
                    e.preventDefault();
                    if (onToast) onToast("Location Required", "Please enter your farm plot name and district/village.", "error");
                    return;
                  }
                  if (step === 3) {
                    e.preventDefault();
                    handleSubmit(e);
                  }
                },
              }}
            >
              <Step title={t("onb_step_profile", "Farmer Profile")}>
                <div className="space-y-4">
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                      <label className="block text-xs font-bold text-[#3E4F47] mb-1">{t("onb_farmer_name", "Farmer Full Name")} *</label>
                      <input
                        type="text"
                        required
                        value={name}
                        onChange={(e) => setName(e.target.value)}
                        className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl text-xs font-semibold text-[#252525] focus:ring-2 focus:ring-[#88A76E] focus:outline-none"
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-bold text-[#3E4F47] mb-1">{t("onb_phone", "Mobile Number (+91 for SMS alerts, optional)")}</label>
                      <input
                        type="tel"
                        value={phone}
                        onChange={(e) => setPhone(e.target.value.replace(/[^\d]/g, "").slice(0, 10))}
                        placeholder="Optional 10-digit mobile"
                        className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl text-xs font-mono text-[#252525] focus:ring-2 focus:ring-[#88A76E] focus:outline-none"
                      />
                    </div>
                  </div>
                </div>
              </Step>

              <Step title={t("onb_step_location", "Location & Pin")}>
                <div className="space-y-4">
                  <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                    <div className="sm:col-span-1">
                      <label className="block text-xs font-bold text-[#3E4F47] mb-1">{t("onb_farm_name", "Farm / Plot Name")} *</label>
                      <input
                        type="text"
                        required
                        value={farmName}
                        onChange={(e) => setFarmName(e.target.value)}
                        placeholder="e.g., Green Valley Plot 1"
                        className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl text-xs font-semibold text-[#252525] focus:ring-2 focus:ring-[#88A76E] focus:outline-none"
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-bold text-[#3E4F47] mb-1">{t("onb_state", "State")}</label>
                      <select
                        value={state}
                        onChange={(e) => setState(e.target.value)}
                        className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl text-xs font-semibold text-[#252525]"
                      >
                        {INDIA_STATES_LIST.map((s) => <option key={s} value={s}>{s}</option>)}
                      </select>
                    </div>
                    <div>
                      <label className="block text-xs font-bold text-[#3E4F47] mb-1">{t("onb_district", "District / Village")} *</label>
                      <input
                        type="text"
                        required
                        value={district}
                        onChange={(e) => setDistrict(e.target.value)}
                        placeholder="e.g., Ludhiana, Nashik, Indore"
                        className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl text-xs font-semibold text-[#252525] focus:ring-2 focus:ring-[#88A76E] focus:outline-none"
                      />
                    </div>
                  </div>

                  {/* Free Open-Meteo Geocode + Browser GPS Row */}
                  <div className="p-3 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5] space-y-2">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="text-[11px] font-bold text-[#3E4F47]">
                        Parcel Coordinates (for live weather): <span className="font-mono text-[#252525] tabular-nums">{latitude}°N, {longitude}°E</span>
                      </div>
                      <div className="flex gap-2">
                        <button
                          type="button"
                          disabled={locLoading}
                          onClick={handleDetectGPS}
                          className="px-3 py-1 rounded-lg bg-white border border-[#DCE2D5] text-[11px] font-bold text-[#3E4F47] hover:border-[#88A76E] transition inline-flex items-center gap-1.5"
                        >
                          <AgroIcon name="pin" className="w-3 h-3 text-[#5E7F47]" />
                          <span>{t("onb_detect_gps", "Use Current GPS Location")}</span>
                        </button>
                        <button
                          type="button"
                          disabled={locLoading}
                          onClick={handleFindCoordinates}
                          className="px-3 py-1 rounded-lg bg-[#5E7F47] text-white text-[11px] font-bold hover:bg-[#486635] transition inline-flex items-center gap-1.5"
                        >
                          <AgroIcon name="search" className="w-3 h-3" />
                          <span>{t("onb_lookup_city", "Find Coordinates")}</span>
                        </button>
                      </div>
                    </div>
                    {geoMatches.length > 0 && (
                      <div className="flex flex-wrap gap-1.5 pt-1">
                        {geoMatches.map((g, idx) => (
                          <button
                            key={idx}
                            type="button"
                            onClick={() => {
                              setLatitude(g.latitude);
                              setLongitude(g.longitude);
                              if (g.state) setState(g.state);
                              if (g.district || g.name) setDistrict(g.district || g.name);
                            }}
                            className="text-[10px] font-bold px-2.5 py-1 rounded-full bg-white border border-[#B8CFA6] text-[#425C31] hover:bg-[#EBF2E4]"
                          >
                            {g.name}{g.state ? `, ${g.state}` : ""} ({g.latitude}, {g.longitude})
                          </button>
                        ))}
                      </div>
                    )}
                  </div>
                </div>
              </Step>

              <Step title={t("onb_step_crop", "Crop & Soil")}>
                <div className="space-y-4">
                  <div className="p-2.5 bg-[#EBF2E4]/70 border border-[#B8CFA6] rounded-xl flex flex-wrap items-center justify-between gap-2 text-[11px] text-[#425C31]">
                    <span className="font-bold">{farmName} • {district}, {state}</span>
                    <span className="font-mono tabular-nums">{latitude}°N, {longitude}°E</span>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                      <label className="block text-xs font-bold text-[#3E4F47] mb-1">{t("onb_crop", "Primary Crop (104 Crops Database)")}</label>
                      <select
                        value={crop}
                        onChange={(e) => setCrop(e.target.value)}
                        className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl text-xs font-semibold text-[#252525]"
                      >
                        {allCrops.map((c, i) => (
                          <option key={c.crop_name + i} value={c.crop_name}>
                            {c.display_name || c.crop_name}
                          </option>
                        ))}
                      </select>
                    </div>
                    <div>
                      <label className="block text-xs font-bold text-[#3E4F47] mb-1">{t("onb_stage", "Current Growth Stage")}</label>
                      <select
                        value={stage}
                        onChange={(e) => setStage(e.target.value)}
                        className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl text-xs font-semibold text-[#252525]"
                      >
                        {GROWTH_STAGES_LIST.map((st) => <option key={st} value={st}>{st}</option>)}
                      </select>
                    </div>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                    <div>
                      <label className="block text-xs font-bold text-[#3E4F47] mb-1">{t("onb_acreage", "Plot Size (Acres)")}</label>
                      <input
                        type="number"
                        step="0.5"
                        min="0.5"
                        value={acreage}
                        onChange={(e) => setAcreage(e.target.value)}
                        className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl text-xs font-semibold text-[#252525] tabular-nums"
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-bold text-[#3E4F47] mb-1">{t("onb_soil_type", "Soil Texture / Type")}</label>
                      <select
                        value={soilType}
                        onChange={(e) => setSoilType(e.target.value)}
                        className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl text-xs font-semibold text-[#252525]"
                      >
                        {SOIL_TEXTURES_LIST.map((s) => <option key={s} value={s}>{s}</option>)}
                      </select>
                    </div>
                    <div>
                      <label className="block text-xs font-bold text-[#3E4F47] mb-1">{t("onb_sowing_date", "Sowing Date")}</label>
                      <input
                        type="date"
                        value={sowingDate}
                        onChange={(e) => setSowingDate(e.target.value)}
                        className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl text-xs font-semibold text-[#252525]"
                      />
                    </div>
                  </div>
                </div>
              </Step>
            </Stepper>
          </form>

          <div className="pt-3 border-t border-[#DCE2D5] flex justify-end">
            <button
              type="button"
              onClick={onDeleteRequest}
              className="text-[11px] font-bold text-[#96473A] hover:underline inline-flex items-center gap-1"
            >
              <AgroIcon name="trash" className="w-3 h-3" />
              <span>{t("del_acc_btn", "Delete Account Permanently")}</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}

// =========================================================================
// 13. DIAGNOSTIC REPORT DETAIL MODAL
// =========================================================================
function ReportDetailModal({ report, parcel, currentUser, lang, onClose, onNewScan, onToast, notifTargetPhone, onChangeNotifTargetPhone }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));
  const [smsPhone, setSmsPhone] = useState(notifTargetPhone || "9382657200");
  const [smsSending, setSmsSending] = useState(false);
  const [waSending, setWaSending] = useState(false);
  const [waStatusNote, setWaStatusNote] = useState(null);

  useEffect(() => {
    if (notifTargetPhone) setSmsPhone(notifTargetPhone);
  }, [notifTargetPhone]);

  if (!report) return null;

  const r = (report.prediction && window.AgriAPI && window.AgriAPI._normalizeReportOut)
    ? window.AgriAPI._normalizeReportOut(report)
    : report;

  const repId = r.id || r.report_id || "REP";
  const confPct = r.confidence_percent != null
    ? Number(r.confidence_percent)
    : (r.confidence != null ? (r.confidence <= 1 ? r.confidence * 100 : r.confidence) : 95.0);
  const sev = r.severity || "Moderate";
  const isHigh = /high|critical/i.test(sev) || (r.risk_score || 0) >= 65;

  const handleListen = () => {
    const summary = `${r.crop || "Crop"} specimen report ${String(repId).slice(0, 8)}: ${r.condition} at ${confPct.toFixed(1)} percent confidence, risk score ${r.risk_score} out of 100. Immediate action: ${r.immediate_action}. Organic remedy: ${r.organic_treatment || "Monitor foliage"}. Spray window: ${r.spray_window}.`;
    speakAgroText(summary, lang);
  };

  const handleSendSmsReport = async () => {
    const num = smsPhone.replace(/[^\d]/g, "");
    if (num.length < 10) {
      if (onToast) onToast("Phone Required", "Enter a 10-digit mobile number to dispatch advisory SMS.", "info");
      return;
    }
    setSmsSending(true);
    try {
      await window.AgriAPI.sendSMS(repId, num.slice(-10));
      if (onToast) onToast("SMS Dispatched", `Report ${String(repId).slice(0, 8)} sent to +91 ${num.slice(-10)}.`);
    } catch (err) {
      if (onToast) onToast("SMS Error", err.message, "error");
    } finally {
      setSmsSending(false);
    }
  };

  const handleSendWhatsAppReport = async () => {
    const num = (smsPhone || notifTargetPhone || "9382657200").replace(/[^\d]/g, "").slice(-10) || "9382657200";
    const msg = `🌾 AGROVISION Report #${String(repId).slice(0, 8)}\nCrop: ${r.crop || parcel?.crop}\nDiagnosis: ${r.condition} (${confPct.toFixed(1)}%)\nAction: ${r.immediate_action}`;
    setWaSending(true);
    try {
      const res = await window.AgriAPI.sendNotification({
        farmer_id: currentUser?.farmer_id || null,
        phone_number: num,
        channel: "whatsapp",
        report_id: repId,
        message_text: msg,
        live: true,
      });
      const st = res?.sent?.[0]?.status || "QUEUED";
      setWaStatusNote(`WhatsApp ${st} → +91 ${num}`);
      if (onChangeNotifTargetPhone) onChangeNotifTargetPhone(num);
      if (onToast) {
        onToast(
          `WhatsApp ${st === "FAILED" ? "Failed" : "Sent"}`,
          `Report ${String(repId).slice(0, 8)} → +91 ${num} (${st})`,
          st === "FAILED" ? "error" : "success"
        );
      }
    } catch (err) {
      if (onToast) onToast("WhatsApp Error", err.message, "error");
    } finally {
      setWaSending(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4 overflow-y-auto">
      <div className="bg-white border border-[#DCE2D5] rounded-3xl max-w-3xl w-full max-h-[90vh] overflow-y-auto shadow-2xl p-6 space-y-5 animate-in fade-in duration-150">
        {/* Modal Header */}
        <div className="flex flex-wrap items-start justify-between gap-3 border-b border-[#DCE2D5] pb-4">
          <div>
            <div className="flex items-center gap-2 flex-wrap">
              <span className="text-[11px] font-mono font-bold px-2.5 py-0.5 rounded-lg bg-[#F3F5F0] border border-[#DCE2D5] text-[#252525]">
                #{repId}
              </span>
              <span className={`text-[10px] font-bold px-2.5 py-0.5 rounded-full border ${isHigh ? "bg-[#FAF0ED] text-[#96473A] border-[#E8C4BE]" : "bg-[#EBF2E4] text-[#425C31] border-[#B8CFA6]"}`}>
                {sev} Risk ({r.risk_score || 0}/100)
              </span>
              {r.created_at && (
                <span className="text-[11px] text-[#646E62]">
                  {new Date(r.created_at).toLocaleString("en-IN")}
                </span>
              )}
            </div>
            <h2 className="text-xl font-extrabold text-[#252525] mt-1.5 capitalize">{r.condition}</h2>
            <p className="text-xs text-[#646E62]">
              {t("rep_scientific", "Pathogen / Taxon")}: <i className="font-semibold text-[#3E4F47]">{r.scientific_name || "Phytopathology Diagnosis"}</i> • Crop: <b>{r.crop || parcel?.crop}</b> ({r.crop_stage || "Vegetative"})
            </p>
          </div>
          <button
            onClick={onClose}
            className="w-8 h-8 rounded-xl bg-[#F3F5F0] hover:bg-[#DCE2D5] text-[#3E4F47] font-extrabold text-sm flex items-center justify-center"
          >
            ✕
          </button>
        </div>

        {/* Uploaded Images + Neural Confidence */}
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 items-center bg-[#F3F5F0] p-4 rounded-2xl border border-[#DCE2D5]">
          {Array.isArray(r.images) && r.images.length > 0 ? (
            <div className="sm:col-span-1">
              <img
                src={r.images[0].image_url}
                alt="Specimen"
                className="w-full h-32 object-cover rounded-xl border border-[#DCE2D5] bg-white"
              />
            </div>
          ) : null}
          <div className={(Array.isArray(r.images) && r.images.length > 0) ? "sm:col-span-2 grid grid-cols-2 gap-3" : "sm:col-span-3 grid grid-cols-2 sm:grid-cols-4 gap-3"}>
            <div className="p-3 bg-white rounded-xl border border-[#DCE2D5]">
              <div className="text-[10px] font-bold text-[#646E62]">{t("rep_confidence", "Neural Confidence")}</div>
              <div className="text-lg font-extrabold text-[#3E4F47] mt-0.5">{confPct.toFixed(1)}%</div>
            </div>
            <div className="p-3 bg-white rounded-xl border border-[#DCE2D5]">
              <div className="text-[10px] font-bold text-[#646E62]">{t("rep_risk_score", "Spread Risk Score")}</div>
              <div className="text-lg font-extrabold text-[#646E62] mt-0.5">{r.risk_score || 0} / 100</div>
            </div>
            <div className="p-3 bg-white rounded-xl border border-[#DCE2D5]">
              <div className="text-[10px] font-bold text-[#646E62]">{t("temperature", "Temperature")}</div>
              <div className="text-sm font-extrabold text-[#252525] mt-0.5">{r.temperature != null ? `${r.temperature}°C` : (parcel?.temp || "--")}</div>
            </div>
            <div className="p-3 bg-white rounded-xl border border-[#DCE2D5]">
              <div className="text-[10px] font-bold text-[#646E62]">{t("humidity", "Humidity")}</div>
              <div className="text-sm font-extrabold text-[#252525] mt-0.5">{r.humidity != null ? `${r.humidity}%` : (parcel?.humidity || "--")}</div>
            </div>
          </div>
        </div>

        {/* Soil NPK Snapshot if recorded */}
        {(r.soil_n != null || r.soil_ph != null) && (
          <div className="p-3 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5] flex flex-wrap gap-4 text-xs text-[#3E4F47]">
            <span className="font-bold text-[#252525]">{t("rep_weather_soil", "Parcel Weather & Soil Snapshot")}:</span>
            <span>N: <b>{r.soil_n ?? "-"}</b> kg/ha</span>
            <span>P: <b>{r.soil_p ?? "-"}</b> kg/ha</span>
            <span>K: <b>{r.soil_k ?? "-"}</b> kg/ha</span>
            <span>pH: <b>{r.soil_ph ?? "-"}</b></span>
            <span>Moisture: <b>{r.soil_moisture != null ? `${r.soil_moisture}%` : "-"}</b></span>
          </div>
        )}

        {/* Immediate Action */}
        <div className="p-4 bg-[#EBF2E4] rounded-2xl border border-[#B8CFA6] space-y-1">
          <div className="text-xs font-extrabold text-[#3E4F47] inline-flex items-center gap-1.5">
            <AgroIcon name="zap" className="w-3.5 h-3.5 text-[#5E7F47]" />
            <span>{t("rep_immediate_action", "Immediate Field Action")}</span>
          </div>
          <p className="text-xs text-[#252525] leading-relaxed">{r.immediate_action}</p>
        </div>

        {/* Treatments Grid */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="p-4 bg-[#F3F5F0] rounded-2xl border border-[#DCE2D5] space-y-1.5">
            <div className="text-xs font-extrabold text-[#3E4F47] inline-flex items-center gap-1.5">
              <AgroIcon name="leaf" className="w-3.5 h-3.5 text-[#5E7F47]" />
              <span>{t("rep_organic_tx", "Bio-Safe / Organic Remedy")}</span>
            </div>
            <p className="text-xs text-[#252525] leading-relaxed">{r.organic_treatment || "Neem oil (3 ml/L) + Trichoderma viride soil drenching."}</p>
          </div>
          <div className="p-4 bg-[#F3F5F0] rounded-2xl border border-[#DCE2D5] space-y-1.5">
            <div className="text-xs font-extrabold text-[#646E62] inline-flex items-center gap-1.5">
              <AgroIcon name="flask" className="w-3.5 h-3.5" />
              <span>{t("rep_chemical_tx", "Targeted Chemical Protocol")}</span>
            </div>
            <p className="text-xs text-[#252525] leading-relaxed">{r.chemical_treatment || "Consult local extension officer before chemical application."}</p>
          </div>
        </div>

        {/* Dosage, Window, PHI, Factors */}
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs">
          <div className="p-3 bg-white rounded-xl border border-[#DCE2D5]">
            <div className="text-[10px] font-bold text-[#646E62]">{t("rep_dosage", "Dosage & Application")}</div>
            <div className="font-semibold text-[#252525] mt-1">{r.dosage || "As per label instructions"}</div>
          </div>
          <div className="p-3 bg-white rounded-xl border border-[#DCE2D5]">
            <div className="text-[10px] font-bold text-[#646E62]">{t("rep_spray_window", "Optimal Spray Window")}</div>
            <div className="font-semibold text-[#252525] mt-1">{r.spray_window || "06:30 AM - 09:30 AM"}</div>
          </div>
          <div className="p-3 bg-white rounded-xl border border-[#DCE2D5]">
            <div className="text-[10px] font-bold text-[#646E62]">{t("rep_phi", "Pre-Harvest Safe Interval")}</div>
            <div className="font-semibold text-[#252525] mt-1">{r.phi_days != null ? `${r.phi_days} days` : "14 days"}</div>
          </div>
        </div>

        {Array.isArray(r.contributing_factors) && r.contributing_factors.length > 0 && (
          <div className="space-y-1.5">
            <div className="text-xs font-bold text-[#646E62]">{t("rep_factors", "Contributing Agronomic Drivers")}:</div>
            <div className="flex flex-wrap gap-1.5">
              {r.contributing_factors.map((f, idx) => (
                <span key={idx} className="text-[11px] font-semibold px-2.5 py-1 rounded-full bg-[#F3F5F0] border border-[#DCE2D5] text-[#3E4F47]">
                  {f}
                </span>
              ))}
            </div>
          </div>
        )}

        {r.monitoring_guide && (
          <div className="p-3 bg-[#F3F5F0] rounded-xl border border-[#DCE2D5] text-xs text-[#3E4F47]">
            <b>{t("rep_monitoring", "7-Day Scouting Guide")}:</b> {r.monitoring_guide}
          </div>
        )}

        {/* Footer Actions: Voice + SMS + New Scan */}
        <div className="pt-4 border-t border-[#DCE2D5] flex flex-wrap items-center justify-between gap-3">
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={handleListen}
              className="th-btn-secondary px-3.5 py-2 rounded-xl text-xs font-bold flex items-center gap-1.5"
            >
              <AgroIcon name="volume" />
              <span>{t("rep_listen_audio", "Listen in Selected Language")}</span>
            </button>
            <span className="inline-flex items-center gap-1.5 text-[11px] font-bold bg-[#EBF2E4] text-[#425C31] border border-[#B8CFA6] px-2.5 py-1.5 rounded-xl">
              <span>🤖</span>
              <span>{agroTr(lang, "Hourly Auto-Briefings Active", "प्रति घंटा ऑटो-ब्रीफिंग सक्रिय", "ਹਰ ਘੰਟੇ ਆਟੋ-ਬ੍ਰੀਫਿੰਗ ਚਾਲੂ")}</span>
            </span>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onNewScan}
              className="px-3.5 py-2 rounded-xl bg-[#EBF2E4] border border-[#DCE2D5] text-xs font-bold text-[#425C31] hover:border-[#B8CFA6] inline-flex items-center gap-1.5"
            >
              <AgroIcon name="microscope" />
              <span>{agroTr(lang, "New Scan", "नई जांच", "ਨਵੀਂ ਜਾਂਚ")}</span>
            </button>
            <button
              type="button"
              onClick={onClose}
              className="th-btn-primary px-4 py-2 rounded-xl text-xs font-extrabold"
            >
              {t("rep_close", "Close Report")}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}

// =========================================================================
// 14. ADD / EDIT PARCEL MODAL
// =========================================================================
function ParcelFormModal({ mode, initialParcel, currentUser, lang, onClose, onSaved, onDelete, onToast }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));
  const isEdit = mode === "edit" && initialParcel;
  const draftKey = !isEdit && currentUser?.farmer_id ? `agro_draft_parcel_${currentUser.farmer_id}` : null;
  const restoredDraft = useMemo(() => {
    if (!draftKey) return null;
    try {
      const parsed = JSON.parse(localStorage.getItem(draftKey) || "null");
      return parsed?.data || null;
    } catch (e) {
      return null;
    }
  }, [draftKey]);

  const [farmName, setFarmName] = useState(isEdit ? (initialParcel.name || "") : (restoredDraft?.farmName || ""));
  const [state, setState] = useState(isEdit ? (initialParcel.state || "Punjab") : (restoredDraft?.state || "Punjab"));
  const [district, setDistrict] = useState(isEdit ? (initialParcel.district || "") : (restoredDraft?.district || ""));
  const [crop, setCrop] = useState(isEdit ? (initialParcel.crop || "Wheat") : (restoredDraft?.crop || "Wheat"));
  const [stage, setStage] = useState(isEdit ? (initialParcel.rawStage || "Vegetative") : (restoredDraft?.stage || "Vegetative"));
  const [acreage, setAcreage] = useState(isEdit ? String(initialParcel.acreageNum || 2.5) : (restoredDraft?.acreage || "3.0"));
  const [soilType, setSoilType] = useState(isEdit ? (initialParcel.soil || "Alluvial Loam") : (restoredDraft?.soilType || "Alluvial Loam"));
  const [sowingDate, setSowingDate] = useState(isEdit ? (initialParcel.rawSowingDate || "") : (restoredDraft?.sowingDate || new Date().toISOString().slice(0, 10)));
  const [lat, setLat] = useState(isEdit ? (initialParcel.lat || 23.2324) : (restoredDraft?.lat || 23.2324));
  const [lon, setLon] = useState(isEdit ? (initialParcel.lon || 87.8615) : (restoredDraft?.lon || 87.8615));
  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});
  const [conflictBanner, setConflictBanner] = useState("");
  const [dirty, setDirty] = useState(false);
  const farmNameRef = useRef(null);
  const districtRef = useRef(null);
  const acreageRef = useRef(null);

  const draftPayload = { farmName, state, district, crop, stage, acreage, soilType, sowingDate, lat, lon };
  const { status: draftStatus, retrySave, clearDraft } = useDebouncedDraftAutosave(draftKey, draftPayload, {
    enabled: Boolean(draftKey) && dirty,
  });

  useEffect(() => {
    if (!dirty) return undefined;
    const onBeforeUnload = (e) => {
      e.preventDefault();
      e.returnValue = "";
    };
    window.addEventListener("beforeunload", onBeforeUnload);
    return () => window.removeEventListener("beforeunload", onBeforeUnload);
  }, [dirty]);

  const requestClose = () => {
    if (dirty && !window.confirm("You have unsaved changes in this parcel form. Discard changes and close?")) {
      return;
    }
    onClose();
  };

  const allCrops = (typeof window !== "undefined" && Array.isArray(window.CROPS_104_DATA) && window.CROPS_104_DATA.length > 0)
    ? window.CROPS_104_DATA
    : [{ crop_name: "Wheat" }, { crop_name: "Rice" }, { crop_name: "Soybean" }, { crop_name: "Cotton" }];

  const handleGeocode = async () => {
    const q = district.trim() || state;
    const res = await window.AgriAPI.geocodeLocation(q);
    if (res.length > 0) {
      setLat(res[0].latitude);
      setLon(res[0].longitude);
      if (res[0].state) setState(res[0].state);
      setDirty(true);
      if (onToast) onToast("Coordinates Updated", `${res[0].latitude}, ${res[0].longitude}`);
    }
  };

  const handleSave = async (e) => {
    e.preventDefault();
    if (saving || deleting) return;
    const errs = {};
    if (!farmName.trim()) errs.farmName = "Farm / plot name is required.";
    if (!district.trim()) errs.district = "District or village name is required.";
    const parsedAcre = parseFloat(acreage);
    if (!Number.isFinite(parsedAcre) || parsedAcre <= 0 || parsedAcre > 100000) {
      errs.acreage = "Enter a valid area greater than 0 acres.";
    }
    if (Object.keys(errs).length > 0) {
      setFieldErrors(errs);
      if (errs.farmName) farmNameRef.current?.focus();
      else if (errs.district) districtRef.current?.focus();
      else if (errs.acreage) acreageRef.current?.focus();
      return;
    }
    setFieldErrors({});
    setConflictBanner("");
    setSaving(true);
    try {
      const payload = {
        farmer_id: currentUser.farmer_id,
        farm_name: farmName.trim(),
        state,
        district: district.trim(),
        region: `${district.trim()}, ${state}`,
        latitude: parseFloat(lat),
        longitude: parseFloat(lon),
        acreage: parsedAcre,
        current_crop: crop,
        crop_stage: stage,
        soil_type: soilType,
        sowing_date: sowingDate || null,
        ...(isEdit ? { version: initialParcel.version || 1 } : {}),
      };
      if (isEdit) {
        const res = await window.AgriAPI.updateFarm(initialParcel.id, payload);
        const dupMsg = res?.duplicate_warnings?.[0] ? ` ${res.duplicate_warnings[0]}` : "";
        if (onToast) onToast("Parcel Updated", `${payload.farm_name} saved.${dupMsg}`);
      } else {
        const res = await window.AgriAPI.createFarm(payload);
        clearDraft();
        const dupMsg = res?.duplicate_warnings?.[0] ? ` ${res.duplicate_warnings[0]}` : "";
        if (onToast) onToast("Parcel Added", `${payload.farm_name} registered.${dupMsg}`);
      }
      setDirty(false);
      onSaved();
    } catch (err) {
      if (err?.code === "VERSION_CONFLICT") {
        setConflictBanner("Another session updated this parcel first. Close and reopen to load the newest version before saving.");
      }
      if (onToast) onToast("Save Failed", err.message, "error");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4" role="dialog" aria-modal="true" aria-label={isEdit ? "Edit Farm Parcel" : "Add New Farm Parcel"}>
      <div className="bg-white border border-[#DCE2D5] rounded-3xl max-w-lg w-full p-6 shadow-2xl space-y-4">
        <div className="flex items-center justify-between border-b border-[#DCE2D5] pb-3">
          <div>
            <h3 className="text-base font-extrabold text-[#252525]">
              {isEdit ? t("parcel_edit_title", "Edit Farm Parcel") : t("parcel_add_title", "Add New Farm Parcel")}
            </h3>
            <DraftStatusBadge status={draftStatus} onRetry={retrySave} />
          </div>
          <button type="button" onClick={requestClose} aria-label="Close parcel form" className="w-11 h-11 rounded-xl bg-[#F3F5F0] text-xs font-bold">✕</button>
        </div>
        {conflictBanner && (
          <div role="alert" className="p-3 rounded-xl bg-[#FDF4E7] border border-[#E8CCA4] text-xs font-bold text-[#9A6121]">
            {conflictBanner}
          </div>
        )}
        <form onSubmit={handleSave} noValidate className="space-y-3 text-xs">
          <div>
            <label htmlFor="parcel-farm-name" className="block font-bold text-[#3E4F47] mb-1">{t("onb_farm_name", "Farm / Plot Name")}</label>
            <input
              id="parcel-farm-name"
              ref={farmNameRef}
              type="text"
              required
              value={farmName}
              onChange={(e) => { setFarmName(e.target.value); setDirty(true); setFieldErrors((p) => ({ ...p, farmName: "" })); }}
              aria-invalid={fieldErrors.farmName ? "true" : "false"}
              className={`w-full p-2.5 bg-[#F3F5F0] border rounded-xl ${fieldErrors.farmName ? "border-[#B43C2E]" : "border-[#DCE2D5]"}`}
            />
            {fieldErrors.farmName && <p role="alert" className="mt-1 text-[11px] font-bold text-[#B43C2E]">{fieldErrors.farmName}</p>}
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="parcel-state" className="block font-bold text-[#3E4F47] mb-1">{t("onb_state", "State")}</label>
              <select id="parcel-state" value={state} onChange={(e) => { setState(e.target.value); setDirty(true); }} className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl">
                {INDIA_STATES_LIST.map((s) => <option key={s} value={s}>{s}</option>)}
              </select>
            </div>
            <div>
              <label htmlFor="parcel-district" className="block font-bold text-[#3E4F47] mb-1">{t("onb_district", "District / Village")}</label>
              <div className="flex gap-1">
                <input
                  id="parcel-district"
                  ref={districtRef}
                  type="text"
                  required
                  value={district}
                  onChange={(e) => { setDistrict(e.target.value); setDirty(true); setFieldErrors((p) => ({ ...p, district: "" })); }}
                  aria-invalid={fieldErrors.district ? "true" : "false"}
                  className={`w-full p-2.5 bg-[#F3F5F0] border rounded-xl ${fieldErrors.district ? "border-[#B43C2E]" : "border-[#DCE2D5]"}`}
                />
                <button type="button" onClick={handleGeocode} className="px-2.5 rounded-xl bg-[#5E7F47] text-white font-bold">Pin</button>
              </div>
              {fieldErrors.district && <p role="alert" className="mt-1 text-[11px] font-bold text-[#B43C2E]">{fieldErrors.district}</p>}
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="parcel-crop" className="block font-bold text-[#3E4F47] mb-1">{t("onb_crop", "Primary Crop")}</label>
              <select id="parcel-crop" value={crop} onChange={(e) => { setCrop(e.target.value); setDirty(true); }} className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl">
                {allCrops.map((c, idx) => <option key={idx} value={c.crop_name}>{c.display_name || c.crop_name}</option>)}
              </select>
            </div>
            <div>
              <label htmlFor="parcel-stage" className="block font-bold text-[#3E4F47] mb-1">{t("onb_stage", "Growth Stage")}</label>
              <select id="parcel-stage" value={stage} onChange={(e) => { setStage(e.target.value); setDirty(true); }} className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl">
                {GROWTH_STAGES_LIST.map((s) => <option key={s} value={s}>{s}</option>)}
              </select>
            </div>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
            <div>
              <label htmlFor="parcel-acreage" className="block font-bold text-[#3E4F47] mb-1">{t("onb_acreage", "Acres")}</label>
              <input
                id="parcel-acreage"
                ref={acreageRef}
                type="number"
                step="0.5"
                min="0.5"
                value={acreage}
                onChange={(e) => { setAcreage(e.target.value); setDirty(true); setFieldErrors((p) => ({ ...p, acreage: "" })); }}
                aria-invalid={fieldErrors.acreage ? "true" : "false"}
                className={`w-full p-2.5 bg-[#F3F5F0] border rounded-xl ${fieldErrors.acreage ? "border-[#B43C2E]" : "border-[#DCE2D5]"}`}
              />
              {fieldErrors.acreage && <p role="alert" className="mt-1 text-[11px] font-bold text-[#B43C2E]">{fieldErrors.acreage}</p>}
            </div>
            <div>
              <label htmlFor="parcel-soil" className="block font-bold text-[#3E4F47] mb-1">{t("onb_soil_type", "Soil")}</label>
              <select id="parcel-soil" value={soilType} onChange={(e) => { setSoilType(e.target.value); setDirty(true); }} className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl">
                {SOIL_TEXTURES_LIST.map((s) => <option key={s} value={s}>{s}</option>)}
              </select>
            </div>
            <div>
              <label htmlFor="parcel-sowing" className="block font-bold text-[#3E4F47] mb-1">{t("onb_sowing_date", "Sown")}</label>
              <input id="parcel-sowing" type="date" value={sowingDate} onChange={(e) => { setSowingDate(e.target.value); setDirty(true); }} className="w-full p-2.5 bg-[#F3F5F0] border border-[#DCE2D5] rounded-xl" />
            </div>
          </div>
          <div className="flex items-center justify-between gap-2 pt-3 border-t border-[#DCE2D5]">
            {isEdit && onDelete && initialParcel ? (
              <button
                type="button"
                disabled={saving || deleting}
                onClick={async () => {
                  setDeleting(true);
                  try {
                    await onDelete(initialParcel);
                    setDirty(false);
                    onClose();
                  } finally {
                    setDeleting(false);
                  }
                }}
                className="px-3.5 py-2 rounded-xl bg-[#FAF0ED] border border-[#E8C4BE] text-[#96473A] hover:bg-[#F5DFDA] font-extrabold text-xs disabled:opacity-40 transition inline-flex items-center gap-1.5"
              >
                <AgroIcon name="trash" />
                <span>{deleting ? "..." : t("parcel_delete_btn", "Delete Parcel")}</span>
              </button>
            ) : <div />}
            <div className="flex items-center gap-2">
              <button type="button" onClick={requestClose} className="px-4 py-2 rounded-xl bg-[#F3F5F0] font-bold text-[#3E4F47]">{t("parcel_cancel", "Cancel")}</button>
              <button type="submit" disabled={saving || deleting} className="th-btn-primary px-5 py-2 rounded-xl font-extrabold">{saving ? "Saving…" : t("parcel_save", "Save Parcel")}</button>
            </div>
          </div>
        </form>
      </div>
    </div>
  );
}

// =========================================================================
// 15. PERMANENT ACCOUNT DELETION MODAL
// =========================================================================
function DeleteAccountModal({ currentUser, deleting, lang, onCancel, onConfirmDelete }) {
  const t = (k, d) => (window.t ? window.t(k, d) : (d || k));
  const [confirmText, setConfirmText] = useState("");
  const canDelete = confirmText.trim().toUpperCase() === "DELETE";

  return (
    <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-white border border-[#E8C4BE] rounded-3xl max-w-md w-full p-6 shadow-2xl space-y-4">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-full bg-[#FAF0ED] text-[#96473A] flex items-center justify-center border border-[#E8C4BE]">
            <AgroIcon name="trash" className="w-4 h-4" />
          </div>
          <div>
            <h3 className="text-base font-extrabold text-[#96473A]">{t("del_acc_title", "Permanently Delete Account?")}</h3>
            <div className="text-[11px] text-[#646E62]">{currentUser?.email || currentUser?.phone || currentUser?.name}</div>
          </div>
        </div>
        <p className="text-xs text-[#3E4F47] leading-relaxed bg-[#F3F5F0] p-3 rounded-xl border border-[#DCE2D5]">
          {t("del_acc_warning", "This will permanently erase your farmer profile, all saved farm parcels, diagnostic scan reports, uploaded leaf photos, and SMS logs.")}
        </p>
        <div className="space-y-1.5">
          <label className="block text-xs font-bold text-[#252525]">{t("del_acc_confirm_label", "Type DELETE to confirm permanent removal:")}</label>
          <input
            type="text"
            value={confirmText}
            onChange={(e) => setConfirmText(e.target.value)}
            placeholder="DELETE"
            className="w-full p-2.5 bg-[#F3F5F0] border border-[#E8C4BE] rounded-xl text-xs font-mono font-bold text-[#96473A] focus:outline-none"
          />
        </div>
        <div className="flex items-center justify-end gap-2 pt-2 border-t border-[#DCE2D5]">
          <button
            type="button"
            disabled={deleting}
            onClick={onCancel}
            className="px-4 py-2 rounded-xl bg-[#F3F5F0] text-xs font-bold text-[#3E4F47] hover:bg-[#DCE2D5]"
          >
            {t("del_acc_cancel", "Keep My Account")}
          </button>
          <button
            type="button"
            disabled={!canDelete || deleting}
            onClick={onConfirmDelete}
            className="px-4 py-2 rounded-xl bg-[#96473A] hover:bg-[#7A382D] text-white text-xs font-extrabold disabled:opacity-40 transition"
          >
            {deleting ? t("del_acc_deleting", "Deleting Account...") : t("del_acc_confirm_btn", "Delete Everything Forever")}
          </button>
        </div>
      </div>
    </div>
  );
}

// =========================================================================
// 16. NOTIFICATION BELL POPOVER (Fixed Sender 9046249846 -> Recipient 9382657200)
// =========================================================================
function NotificationBellPopover({
  lang,
  currentUser,
  parcel,
  notifications,
  filteredNotifications,
  unreadCount,
  notifFilter,
  setNotifFilter,
  markAllRead,
  markOneRead,
  deleteNotification,
  onNavigate,
  onToast,
  onNotificationsUpdated,
  defaultTargetPhone = "9382657200",
  onChangeTargetPhone,
}) {
  const farmerId = currentUser?.farmer_id || "global";
  const FIXED_SENDER = "9046249846";
  const DEFAULT_RECIPIENT = "9382657200";

  const [config, setConfig] = useState({
    farmer_id: farmerId,
    sender_phone: FIXED_SENDER,
    test_phone: DEFAULT_RECIPIENT,
    whatsapp_enabled: true,
    whatsapp_provider: "local_qr",
    callmebot_apikey: "",
    meta_phone_number_id: "",
    meta_access_token: "",
    meta_verify_token: "agrovision-verify-2026",
    sms_enabled: true,
    sms_provider: "android_gateway",
    android_gateway_url: "",
    android_gateway_key: "",
    fast2sms_apikey: "",
    auto_reply_enabled: true,
    notify_on_weather_alert: true,
  });
  const [dailyStatus, setDailyStatus] = useState(null);
  const [targetPhone, setTargetPhone] = useState(defaultTargetPhone || DEFAULT_RECIPIENT);
  const [customMessage, setCustomMessage] = useState("");
  const [showSetup, setShowSetup] = useState(false);
  const [bridgeStatus, setBridgeStatus] = useState({ status: "connecting", qrDataUrl: null, pairingCode: null });
  const [pairingCode, setPairingCode] = useState("");
  const [pairingLoading, setPairingLoading] = useState(false);
  const [inboundText, setInboundText] = useState("WEATHER");
  const [inboundChannel, setInboundChannel] = useState("whatsapp");
  const [sending, setSending] = useState(false);
  const [savingCfg, setSavingCfg] = useState(false);
  const [simLoading, setSimLoading] = useState(false);
  const [lastResult, setLastResult] = useState(null);
  const [msgLogs, setMsgLogs] = useState([]);
  const [notifPermission, setNotifPermission] = useState(
    typeof Notification !== "undefined" ? Notification.permission : "unsupported"
  );

  const loadBellData = async () => {
    const [cfg, logs, daily] = await Promise.all([
      window.AgriAPI.getNotificationConfig(farmerId),
      window.AgriAPI.getNotificationLogs(farmerId, "all", 25),
      window.AgriAPI.getDailyDigestStatus ? window.AgriAPI.getDailyDigestStatus() : Promise.resolve(null),
    ]);
    if (daily) setDailyStatus(daily);
    if (cfg) {
      setConfig(cfg);
      if (cfg.bridge_status) {
        setBridgeStatus(cfg.bridge_status);
        if (cfg.bridge_status.pairingCode) setPairingCode(cfg.bridge_status.pairingCode);
      }
      if (!defaultTargetPhone && cfg.test_phone && cfg.test_phone !== "9382657200") {
        setTargetPhone(cfg.test_phone);
      }
    }
    if (Array.isArray(logs)) setMsgLogs(logs);
  };

  const refreshBridgeOnly = async () => {
    const br = await window.AgriAPI.getWhatsAppBridgeStatus();
    if (br) {
      setBridgeStatus(br);
      if (br.pairingCode) setPairingCode(br.pairingCode);
    }
  };

  useEffect(() => {
    if (defaultTargetPhone && defaultTargetPhone !== targetPhone) {
      setTargetPhone(defaultTargetPhone);
    }
  }, [defaultTargetPhone]);

  useEffect(() => {
    loadBellData();
  }, [farmerId]);

  useEffect(() => {
    if (!showSetup || config.whatsapp_provider !== "local_qr" || bridgeStatus?.status === "connected") return;
    const id = setInterval(refreshBridgeOnly, 3000);
    return () => clearInterval(id);
  }, [showSetup, config.whatsapp_provider, bridgeStatus?.status]);

  const cleanRecipient10 = (targetPhone || DEFAULT_RECIPIENT).replace(/\D/g, "").slice(-10) || DEFAULT_RECIPIENT;
  const sender10 = config.sender_phone || FIXED_SENDER;
  const previewText = customMessage.trim() || `🌾 AGROVISION Alert (From +91 ${sender10} → +91 ${cleanRecipient10}): ${parcel?.crop || "Wheat"} @ ${parcel?.block || "Farm"}`;
  const waDirectUrl = `https://wa.me/91${cleanRecipient10}?text=${encodeURIComponent(previewText)}`;
  const smsDirectUrl = `sms:+91${cleanRecipient10}?body=${encodeURIComponent(previewText.slice(0, 160))}`;

  const handleSendNotification = async (channel) => {
    setSending(true);
    try {
      const res = await window.AgriAPI.sendNotification({
        farmer_id: farmerId,
        phone_number: cleanRecipient10,
        channel,
        message_text: customMessage.trim() || null,
        live: true,
      });
      setLastResult(res);
      const logs = await window.AgriAPI.getNotificationLogs(farmerId, "all", 25);
      if (Array.isArray(logs)) setMsgLogs(logs);
      const firstStatus = res?.sent?.[0]?.status || "SENT";
      if (onToast) onToast(`${channel.toUpperCase()} Dispatched (${firstStatus})`, `To +91 ${cleanRecipient10}`, firstStatus === "FAILED" ? "error" : "success");
    } catch (err) {
      if (onToast) onToast("Dispatch Error", err.message, "error");
    } finally {
      setSending(false);
    }
  };

  const handleSaveConfig = async (e) => {
    if (e && e.preventDefault) e.preventDefault();
    setSavingCfg(true);
    try {
      const updated = await window.AgriAPI.saveNotificationConfig({
        ...config,
        farmer_id: farmerId,
        test_phone: cleanRecipient10,
      });
      setConfig(updated);
      if (onToast) onToast("Gateway Saved", `Sender +91 ${sender10} · Default Target +91 ${cleanRecipient10}`);
    } catch (err) {
      if (onToast) onToast("Save Error", err.message, "error");
    } finally {
      setSavingCfg(false);
    }
  };

  const handleGetPairingCode = async () => {
    setPairingLoading(true);
    try {
      const res = await window.AgriAPI.requestWhatsAppPairingCode();
      if (res?.connected) {
        await refreshBridgeOnly();
        if (onToast) onToast("WhatsApp Already Connected", `Linked to +${res.connectedPhone}`, "success");
      } else if (res?.pairingCode) {
        setPairingCode(res.pairingCode);
        if (onToast) onToast("Pairing Code Ready", `Enter ${res.pairingCode} in WhatsApp Linked Devices for +91 ${sender10}`, "info");
      } else {
        if (onToast) onToast("Pairing Code Unavailable", res?.error || "Wait 2s for QR socket initialization.", "error");
      }
    } catch (err) {
      if (onToast) onToast("Pairing Error", err.message, "error");
    } finally {
      setPairingLoading(false);
    }
  };

  const handleSimulateInbound = async (e) => {
    if (e && e.preventDefault) e.preventDefault();
    if (!inboundText.trim()) return;
    setSimLoading(true);
    try {
      await window.AgriAPI.simulateInboundNotification({
        farmer_id: farmerId,
        phone_number: cleanRecipient10,
        channel: inboundChannel,
        message_text: inboundText.trim(),
        live_reply: false,
      });
      const logs = await window.AgriAPI.getNotificationLogs(farmerId, "all", 25);
      if (Array.isArray(logs)) setMsgLogs(logs);
      if (onToast) onToast("Inbound Received + AI Replied", `From +91 ${cleanRecipient10}`, "success");
    } catch (err) {
      if (onToast) onToast("Inbound Error", err.message, "error");
    } finally {
      setSimLoading(false);
    }
  };

  return (
    <div className="fixed inset-x-3 top-16 sm:inset-x-auto sm:top-auto sm:absolute sm:right-0 sm:mt-2 w-auto sm:w-[400px] max-h-[82vh] overflow-y-auto bg-white border border-[#DCE2D5] rounded-2xl shadow-2xl z-50 animate-in fade-in zoom-in-95 duration-150">
      {/* Header */}
      <div className="p-3 bg-[#F3F5F0] border-b border-[#DCE2D5] flex items-center justify-between sticky top-0 z-10">
        <div className="flex items-center gap-2">
          <span className="text-xs font-extrabold text-[#252525] uppercase tracking-wider">Automated Alerts</span>
          {unreadCount > 0 && (
            <span className="text-[10px] bg-[#5E7F47] text-white px-2 py-0.2 rounded-full font-bold">
              {unreadCount} new
            </span>
          )}
        </div>
        <div className="flex items-center gap-2">
          {typeof Notification !== "undefined" && notifPermission !== "granted" && (
            <button
              type="button"
              onClick={async () => {
                const perm = await Notification.requestPermission();
                setNotifPermission(perm);
              }}
              className="text-[10px] font-bold px-2 py-0.5 rounded-lg bg-white border border-[#DCE2D5] text-[#3E4F47] inline-flex items-center gap-1"
            >
              <AgroIcon name="bell" className="w-3 h-3" />
              <span className="hidden sm:inline">Enable Desktop</span>
            </button>
          )}
          {unreadCount > 0 && (
            <button onClick={markAllRead} className="text-[10px] font-bold text-[#5E7F47] hover:underline">
              Mark read
            </button>
          )}
        </div>
      </div>

      {/* Automated Hourly Recurring WhatsApp Briefing Status & Toggle (Manual Sending Removed) */}
      <div className="p-3 bg-[#F9FAF0] border-b border-[#DCE2D5] space-y-2">
        <div className="flex items-center justify-between gap-2 px-2.5 py-2 bg-[#FFFDF4] rounded-xl border border-[#D8DDBF] text-[10px]">
          <div className="flex items-center gap-1.5 min-w-0">
            <span className={`w-2 h-2 rounded-full shrink-0 ${config.notify_on_weather_alert !== false ? "bg-[#5E7F47]" : "bg-[#B98456]"}`}></span>
            <span className="font-bold text-[#3E4F47] truncate">
              Hourly Auto-Alert (1x/hr):{" "}
              {dailyStatus?.sent_this_hour
                ? `Sent (${dailyStatus.current_hour_ist?.slice(11) || "now"}:00 IST)`
                : config.notify_on_weather_alert !== false
                ? "Running automatically"
                : "Paused"}
            </span>
          </div>
          <button
            type="button"
            disabled={savingCfg}
            onClick={async () => {
              const nextEnabled = config.notify_on_weather_alert === false;
              const nextCfg = { ...config, notify_on_weather_alert: nextEnabled };
              setConfig(nextCfg);
              setSavingCfg(true);
              try {
                await window.AgriAPI.saveNotificationConfig({ ...nextCfg, farmer_id: farmerId, test_phone: cleanRecipient10 });
                if (onToast) onToast("Hourly Schedule Updated", nextEnabled ? "Automated 1x/hour WhatsApp updates enabled." : "Automated hourly updates paused.", "info");
              } catch (err) {}
              setSavingCfg(false);
            }}
            className={`px-2 py-0.5 rounded-lg font-extrabold border shrink-0 transition ${
              config.notify_on_weather_alert !== false
                ? "bg-[#EBF0D9] text-[#425C31] border-[#B8CFA6]"
                : "bg-[#F6ECE1] text-[#835A32] border-[#E2C6A6]"
            }`}
          >
            {config.notify_on_weather_alert !== false ? "Active" : "Paused"}
          </button>
        </div>
        <div className="flex items-center justify-between gap-2 px-1 text-[10px] text-[#646E62]">
          <span className="truncate">Registered WhatsApp: <b className="font-mono text-[#252525]">+91 {cleanRecipient10}</b></span>
          <span className="shrink-0 font-semibold text-[#5E7F47]">Auto-sent on signup & hourly</span>
        </div>
      </div>

      {/* Filter Pills */}
      <div className="px-3 py-2 bg-white border-b border-[#DCE2D5] flex items-center justify-between gap-1.5 text-[10px]">
        <div className="flex items-center gap-1 flex-wrap">
          <button
            onClick={() => setNotifFilter("all")}
            className={`px-2 py-1 rounded-lg font-bold ${notifFilter === "all" ? "bg-[#5E7F47] text-white" : "text-[#646E62] hover:bg-[#F3F5F0]"}`}
          >
            All ({notifications.length})
          </button>
          <button
            onClick={() => setNotifFilter("alerts")}
            className={`px-2 py-1 rounded-lg font-bold ${notifFilter === "alerts" ? "bg-[#C98842] text-white" : "text-[#646E62] hover:bg-[#F3F5F0]"}`}
          >
            Alerts
          </button>
          <button
            onClick={() => setNotifFilter("advisory")}
            className={`px-2 py-1 rounded-lg font-bold ${notifFilter === "advisory" ? "bg-[#5E7F47] text-white" : "text-[#646E62] hover:bg-[#F3F5F0]"}`}
          >
            Advisory
          </button>
          <button
            onClick={() => setNotifFilter("messages")}
            className={`px-2 py-1 rounded-lg font-bold ${notifFilter === "messages" ? "bg-[#5E7F47] text-white" : "text-[#646E62] hover:bg-[#F3F5F0]"}`}
          >
            Messages ({msgLogs.length})
          </button>
        </div>
        {notifFilter === "messages" && msgLogs.length > 0 && (
          <button
            type="button"
            onClick={async () => { await window.AgriAPI.clearNotificationLogs(farmerId); setMsgLogs([]); }}
            className="text-[#96473A] font-bold hover:underline"
          >
            Clear Logs
          </button>
        )}
      </div>

      {/* Notification Feed List */}
      <div className="max-h-64 overflow-y-auto divide-y divide-[#DCE2D5]/60">
        {notifFilter === "messages" ? (
          msgLogs.length === 0 ? (
            <div className="p-5 text-center text-xs text-[#646E62]">No WhatsApp dispatches logged yet.</div>
          ) : (
            msgLogs.map((l, idx) => (
              <div key={l.id} style={{ animationDelay: `${Math.min(idx, 6) * 35}ms` }} className="p-3 hover:bg-[#F3F5F0] transition space-y-1 text-[11px] agro-fade-row">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-bold text-[#252525] inline-flex items-center gap-1.5">
                    <AgroIcon name={l.channel === "whatsapp" ? "message" : "mail"} className="w-3 h-3 text-[#5E7F47]" />
                    <span>{l.channel === "whatsapp" ? "WA" : "SMS"} · {l.direction === "inbound" ? `From +91 ${l.phone_number}` : `To +91 ${l.phone_number}`}</span>
                  </span>
                  <span className={`text-[9px] font-extrabold px-1.5 py-0.5 rounded-full ${l.status === "DELIVERED" || l.status === "RECEIVED" ? "bg-[#EBF2E4] text-[#425C31]" : l.status === "FAILED" ? "bg-[#FAF0ED] text-[#96473A]" : "bg-[#EBF2E4] text-[#646E62]"}`}>
                    {l.status}
                  </span>
                </div>
                <p className="text-[#3E4F47] whitespace-pre-wrap leading-snug">{l.message_text}</p>
              </div>
            ))
          )
        ) : filteredNotifications.length === 0 ? (
          <div className="p-5 text-center text-xs text-[#646E62]">No notifications in this category.</div>
        ) : (
          filteredNotifications.map((n, idx) => (
            <div
              key={n.id}
              style={{ animationDelay: `${Math.min(idx, 6) * 35}ms` }}
              onClick={() => {
                markOneRead(n.id);
                if (n.tab) onNavigate(n.tab);
              }}
              className={`p-3 hover:bg-[#F3F5F0] transition cursor-pointer flex gap-2.5 items-start agro-fade-row ${
                !n.read ? "bg-[#F3F5F0]/40 font-semibold" : "opacity-85"
              }`}
            >
              <div className="mt-0.5 shrink-0">
                {n.type === "alert" ? (
                  <span className="w-6 h-6 rounded-lg bg-[#FAF0ED] text-[#96473A] border border-[#E8C4BE] flex items-center justify-center">
                    <AgroIcon name="alert" className="w-3.5 h-3.5" />
                  </span>
                ) : n.type === "advisory" ? (
                  <span className="w-6 h-6 rounded-lg bg-[#EBF2E4] text-[#425C31] border border-[#B8CFA6] flex items-center justify-center">
                    <AgroIcon name="leaf" className="w-3.5 h-3.5" />
                  </span>
                ) : (
                  <span className="w-6 h-6 rounded-lg bg-[#F3F5F0] text-[#3E4F47] border border-[#DCE2D5] flex items-center justify-center">
                    <AgroIcon name="chart" className="w-3.5 h-3.5" />
                  </span>
                )}
              </div>
              <div className="flex-1 min-w-0">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-bold text-[#252525] truncate">{n.title}</span>
                  <span className="text-[10px] text-[#646E62] ml-2 shrink-0">{n.time}</span>
                </div>
                <p className="text-[11px] text-[#3E4F47] mt-0.5 line-clamp-2 leading-relaxed">{n.desc}</p>
              </div>
              <button
                onClick={(e) => deleteNotification(n.id, e)}
                className="text-[#646E62] hover:text-[#96473A] text-xs p-1"
                title="Dismiss"
              >
                ×
              </button>
            </div>
          ))
        )}
      </div>
    </div>
  );
}

// Global Error Boundary to prevent blank screens
class ErrorBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { hasError: false, error: null };
  }
  static getDerivedStateFromError(error) {
    return { hasError: true, error };
  }
  componentDidCatch(error, errorInfo) {
    console.error("ErrorBoundary caught:", error, errorInfo);
  }
  render() {
    if (this.state.hasError) {
      return (
        <div className="min-h-screen bg-[#F5F6E0] flex items-center justify-center p-6 font-sans">
          <div className="bg-white border border-[#DCE2D5] rounded-2xl p-8 max-w-md shadow-sm text-center">
            <div className="w-12 h-12 rounded-full bg-[#FDF4E7] text-[#9A6121] flex items-center justify-center mx-auto mb-4 border border-[#E8CCA4]">
              <AgroIcon name="alert" className="w-5 h-5" />
            </div>
            <h2 className="text-base font-bold text-[#252525]">Agrovision Interface Alert</h2>
            <p className="text-xs text-[#252525] mt-2 bg-[#F3F5F0] p-3 rounded-lg border border-[#DCE2D5] font-mono break-words">
              {this.state.error?.message || "An unexpected error occurred during rendering."}
            </p>
            <button
              onClick={() => { this.setState({ hasError: false, error: null }); window.location.reload(); }}
              className="mt-5 px-5 py-2.5 bg-[#5E7F47] hover:bg-[#486635] text-white text-xs font-bold rounded-xl shadow-xs transition"
            >
              Reload Interface
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}

// Mount root
const rootEl = document.getElementById("root");
if (rootEl) {
  ReactDOM.createRoot(rootEl).render(
    <ErrorBoundary>
      <App />
    </ErrorBoundary>
  );
}
