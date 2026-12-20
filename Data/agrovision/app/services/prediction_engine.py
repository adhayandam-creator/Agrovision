import asyncio
import hashlib
import json
import logging
import math
import os
import threading
from datetime import date, datetime, timedelta, timezone
from typing import Any, Dict, List, Optional

import pandas as pd

from app.config import (
    DAILY_PREDICTIONS_PATH,
    GIS_TELEMETRY_PATH,
    THRESHOLDS_PATH,
)
from app.services.weather_service import weather_service

logger = logging.getLogger("agrovision.prediction_engine")

# Crop lifecycle duration (days) and GDD thermal parameters across major crop groups
CROP_LIFECYCLE_PARAMS: Dict[str, Dict[str, Any]] = {
    "wheat": {"total_days": 120, "t_base": 4.5, "gdd_target": 1550, "pathogen": "Leaf Rust (Puccinia triticina)"},
    "paddy": {"total_days": 125, "t_base": 10.0, "gdd_target": 1950, "pathogen": "Rice Blast / Sheath Blight"},
    "rice": {"total_days": 125, "t_base": 10.0, "gdd_target": 1950, "pathogen": "Rice Blast (Magnaporthe oryzae)"},
    "soybean": {"total_days": 105, "t_base": 10.0, "gdd_target": 1450, "pathogen": "Soybean Rust / Pod Blight"},
    "cotton": {"total_days": 150, "t_base": 15.0, "gdd_target": 1850, "pathogen": "Alternaria Leaf Spot / Boll Rot"},
    "maize": {"total_days": 110, "t_base": 10.0, "gdd_target": 1650, "pathogen": "Maydis Leaf Blight"},
    "potato": {"total_days": 95, "t_base": 7.0, "gdd_target": 1200, "pathogen": "Late Blight (Phytophthora infestans)"},
    "tomato": {"total_days": 100, "t_base": 10.0, "gdd_target": 1350, "pathogen": "Early & Late Blight"},
    "mustard": {"total_days": 115, "t_base": 5.0, "gdd_target": 1400, "pathogen": "Alternaria Blight / White Rust"},
    "chickpea": {"total_days": 110, "t_base": 6.0, "gdd_target": 1380, "pathogen": "Ascochyta Blight"},
    "sugarcane": {"total_days": 300, "t_base": 12.0, "gdd_target": 3600, "pathogen": "Red Rot (Colletotrichum falcatum)"},
}

DEFAULT_PARCEL_SPECS: List[Dict[str, Any]] = [
    {
        "farm_id": "farm_wb_01",
        "name": "Bardhaman North Farm",
        "state": "West Bengal",
        "district": "Bardhaman",
        "crop": "Wheat",
        "lat": 23.2324,
        "lon": 87.8615,
        "sowing_date": "2026-10-10",
    },
    {
        "farm_id": "farm_wb_02",
        "name": "Kalna Delta Farm",
        "state": "West Bengal",
        "district": "Bardhaman",
        "crop": "Paddy",
        "lat": 23.2189,
        "lon": 88.3648,
        "sowing_date": "2026-11-05",
    },
    {
        "farm_id": "farm_mp_01",
        "name": "Malwa Black Soil Parcel",
        "state": "Madhya Pradesh",
        "district": "Indore",
        "crop": "Soybean",
        "lat": 22.7196,
        "lon": 75.8577,
        "sowing_date": "2026-09-15",
    },
    {
        "farm_id": "farm_pb_01",
        "name": "Ludhiana Canal Belt",
        "state": "Punjab",
        "district": "Ludhiana",
        "crop": "Cotton",
        "lat": 30.9010,
        "lon": 75.8573,
        "sowing_date": "2026-08-20",
    },
]


def _parse_sowing_date(raw: Optional[str], default_days_ago: int = 42) -> date:
    """Parses ISO or readable dates ('10 Oct 2026') safely with fallback."""
    today = date.today()
    if raw and str(raw).strip():
        text = str(raw).strip()
        for fmt in ("%Y-%m-%d", "%d %b %Y", "%d %B %Y", "%d-%m-%Y", "%Y/%m/%d"):
            try:
                return datetime.strptime(text[:20], fmt).date()
            except ValueError:
                continue
        try:
            return datetime.fromisoformat(text.replace("Z", "")).date()
        except ValueError:
            pass
    return today - timedelta(days=default_days_ago)


def _crop_params(crop_name: Optional[str]) -> Dict[str, Any]:
    """Resolves lifecycle duration, GDD base temp, and dominant pathogen."""
    key = (crop_name or "wheat").strip().lower()
    for candidate, params in CROP_LIFECYCLE_PARAMS.items():
        if candidate in key:
            return params
    return {
        "total_days": 115,
        "t_base": 8.0,
        "gdd_target": 1500,
        "pathogen": f"{(crop_name or 'Crop').strip()} Foliar Blight / Rust",
    }


def _stage_from_progress(pct: float, crop_name: Optional[str]) -> str:
    """Maps cumulative season completion percentage to agronomic phenology stage."""
    key = (crop_name or "").lower()
    if pct < 12:
        return "Germination & Emergence"
    if pct < 26:
        return "Early Seedling Establishment"
    if pct < 52:
        return "Tillering / Active Vegetative" if ("rice" in key or "paddy" in key or "wheat" in key) else "Active Vegetative Growth"
    if pct < 74:
        return "Flowering / Panicle Heading" if ("rice" in key or "paddy" in key or "wheat" in key) else "Flowering / Pod & Boll Initiation"
    if pct < 92:
        return "Grain Filling / Ripening"
    return "Physiological Maturity / Harvest Ready"


def _deterministic_delta(seed_str: str, spread: float) -> float:
    """Stable pseudo-variation keyed by parcel+date for missing historical backfill days."""
    h = hashlib.sha256(seed_str.encode("utf-8")).hexdigest()
    frac = int(h[:8], 16) / 0xFFFFFFFF
    return (frac * 2.0 - 1.0) * spread


class DailyPredictionEngine:
    """
    Autonomous epidemiological, GDD phenology, and nutrient uptake prediction engine.
    Persists daily model snapshots per parcel to data/daily_predictions.json and
    automatically updates on schedule or calendar rollover.
    """

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._thresholds_df: Optional[pd.DataFrame] = None
        self._gis_df: Optional[pd.DataFrame] = None
        self._load_datasets()

    def _load_datasets(self) -> None:
        if THRESHOLDS_PATH.exists():
            try:
                self._thresholds_df = pd.read_csv(THRESHOLDS_PATH)
            except Exception as exc:
                logger.warning(f"Failed loading environmental thresholds: {exc}")
        if GIS_TELEMETRY_PATH.exists():
            try:
                self._gis_df = pd.read_csv(GIS_TELEMETRY_PATH)
            except Exception as exc:
                logger.warning(f"Failed loading GIS telemetry: {exc}")

    def _load_store(self) -> Dict[str, Any]:
        with self._lock:
            if DAILY_PREDICTIONS_PATH.exists():
                try:
                    data = json.loads(DAILY_PREDICTIONS_PATH.read_text(encoding="utf-8"))
                    if isinstance(data, dict) and "parcels" in data:
                        return data
                except Exception as exc:
                    logger.warning(f"Corrupt predictions store reset: {exc}")
            return {
                "model_version": "AGROVISION-EpiGDD-v2.4",
                "last_scheduler_run": None,
                "last_scheduler_date": None,
                "parcels": {},
            }

    def _save_store(self, store: Dict[str, Any]) -> None:
        with self._lock:
            DAILY_PREDICTIONS_PATH.parent.mkdir(parents=True, exist_ok=True)
            tmp_path = DAILY_PREDICTIONS_PATH.with_suffix(".tmp")
            tmp_path.write_text(json.dumps(store, indent=2), encoding="utf-8")
            os.replace(tmp_path, DAILY_PREDICTIONS_PATH)

    def _get_crop_threshold(self, crop_name: Optional[str]) -> Dict[str, float]:
        defaults = {
            "dis_temp": 22.0,
            "dis_humi": 80.0,
            "heat_limit": 36.0,
            "cold_limit": 9.0,
            "ideal_n": 80.0,
        }
        if self._thresholds_df is None or self._thresholds_df.empty or not crop_name:
            return defaults
        df = self._thresholds_df
        m = df[df["Crop_Name"].str.lower() == crop_name.strip().lower()]
        if m.empty:
            m = df[df["Crop_Name"].apply(lambda x: crop_name.lower() in str(x).lower() or str(x).lower() in crop_name.lower())]
        if m.empty:
            return defaults
        row = m.iloc[0]
        return {
            "dis_temp": float(row.get("Disease_Risk_Temp_C", 22.0)),
            "dis_humi": float(row.get("Disease_Risk_Humidity_Pct", 80.0)),
            "heat_limit": float(row.get("Heat_Stress_Threshold_C", 36.0)),
            "cold_limit": float(row.get("Chilling_Injury_Threshold_C", 9.0)),
            "ideal_n": 80.0,
        }

    def _compute_day_epidemiology(
        self,
        temp_c: float,
        rh_pct: float,
        wet_hours: float,
        rain_mm: float,
        thresh: Dict[str, float],
        prev_sgi: float = 0.0,
    ) -> Dict[str, Any]:
        """First-principles spore germination & lesion expansion model anchored to crop thresholds."""
        dew_point = temp_c - ((100.0 - rh_pct) / 5.0)
        dpd = max(0.0, temp_c - dew_point)

        # Thermal response centered near crop disease optimum with smooth Gaussian bell (sigma ~ 6.5C)
        t_opt = thresh["dis_temp"]
        thermal_eff = math.exp(-((temp_c - t_opt) ** 2) / (2.0 * 6.8 * 6.8))
        if temp_c > thresh["heat_limit"] or temp_c < thresh["cold_limit"] - 2.0:
            thermal_eff *= 0.25

        # Humidity & foliar wetness activation function
        rh_factor = max(0.0, min(1.0, (rh_pct - 45.0) / max(15.0, thresh["dis_humi"] - 45.0)))
        wet_factor = max(0.15, min(1.35, wet_hours / 6.5 + (0.25 if dpd <= 2.5 or rain_mm >= 1.0 else 0.0)))

        raw_daily_sgi = 7.6 * thermal_eff * (0.35 + 0.65 * rh_factor) * wet_factor
        # Spore cohort persistence: carry over from previous day, decayed when dry/warm
        carry_decay = 0.32 if rh_pct >= 68.0 or wet_hours >= 5.0 else 0.14
        sgi = round(min(10.0, max(0.1, raw_daily_sgi + prev_sgi * carry_decay)), 2)

        # Logistic infection probability (%) & canopy health impact
        inf_prob = round(min(98.0, max(3.0, 100.0 / (1.0 + math.exp(-(sgi - 5.1) * 0.72)))), 1)
        if sgi >= 6.8:
            risk_level = "High"
            onset = "48 - 72 hours to active lesion sporulation"
            action = "Preventive bio-fungicide spray recommended in dawn wind-calm window; inspect lower leaves today."
        elif sgi >= 4.2:
            risk_level = "Moderate"
            onset = "4 - 6 days incubation window if nocturnal dew persists"
            action = "Increase canopy aeration & schedule prophylactic spray ahead of next humid front."
        else:
            risk_level = "Low"
            onset = "Low germination kinetic rate under current microclimate"
            action = "Maintain normal irrigation schedule & routine scouting every 3 days."

        return {
            "dew_point_c": round(dew_point, 1),
            "dew_point_depression_c": round(dpd, 1),
            "thermal_efficiency": round(thermal_eff, 3),
            "sgi": sgi,
            "infection_probability_pct": inf_prob,
            "risk_level": risk_level,
            "days_to_symptoms": onset,
            "recommended_action": action,
        }

    def compute_or_update_parcel(
        self,
        farm_id: str,
        lat: Optional[float] = None,
        lon: Optional[float] = None,
        crop: Optional[str] = "Wheat",
        sowing_date: Optional[str] = None,
        state: Optional[str] = None,
        district: Optional[str] = None,
        force: bool = False,
    ) -> Dict[str, Any]:
        """
        Returns today's self-updating prediction package for the parcel, refreshing
        from live Open-Meteo + persistent history if today's date isn't recorded yet
        or the cached snapshot is older than 3 hours.
        """
        today_dt = date.today()
        today_str = today_dt.isoformat()
        now_utc = datetime.now(timezone.utc)
        parcel_key = str(farm_id or f"{crop}_{round(lat or 23.23, 2)}_{round(lon or 87.86, 2)}")

        store = self._load_store()
        existing = store["parcels"].get(parcel_key)

        if not force and existing and existing.get("as_of_date") == today_str:
            last_iso = existing.get("last_updated_iso")
            if last_iso:
                try:
                    age_sec = (now_utc - datetime.fromisoformat(last_iso)).total_seconds()
                    # Refresh if crop or sowing date changed or cache older than 3 hours
                    same_meta = (
                        existing.get("crop", "").lower() == (crop or "Wheat").strip().lower()
                        and existing.get("sowing_date_input", "") == str(sowing_date or "")
                    )
                    if age_sec < 45 and same_meta:
                        return existing
                except Exception:
                    pass

        # Fetch live meteorological state & 7-day forecast
        region_hint = ", ".join([x for x in [district, state] if x]) or None
        fc = weather_service.get_live_forecast_and_diurnal(lat=lat, lon=lon, region=region_hint, force=force)

        crop_clean = (crop or "Wheat").strip()
        cparams = _crop_params(crop_clean)
        thresh = self._get_crop_threshold(crop_clean)

        sow_dt = _parse_sowing_date(sowing_date, default_days_ago=42)
        total_days = int(cparams["total_days"])
        days_elapsed = max(1, min(total_days, (today_dt - sow_dt).days))
        season_pct = max(4, min(100, round((days_elapsed / total_days) * 100)))
        stage_label = _stage_from_progress(season_pct, crop_clean)

        cur_temp = float(fc.get("temperature", 25.0))
        cur_rh = float(fc.get("humidity", 72.0))
        cur_wet = float(fc.get("wet_hours_24h", 4.0))
        cur_rain = float(fc.get("rainfall", 0.0))

        # Load prior tracked history for spore carry-over & cumulative GDD
        prior_history: List[Dict[str, Any]] = list(existing.get("history_series", [])) if existing else []
        by_date: Dict[str, Dict[str, Any]] = {
            h["date"]: h for h in prior_history if isinstance(h, dict) and h.get("date") and h["date"] < today_str
        }

        # Deterministically seed up to 6 prior days if no tracked records exist yet
        avg_daily_gdd = max(4.5, cur_temp - float(cparams["t_base"]))
        running_sgi = 2.4
        seed_dates = [(today_dt - timedelta(days=offset)).isoformat() for offset in range(6, 0, -1)]
        for dt_iso in seed_dates:
            if dt_iso in by_date:
                running_sgi = float(by_date[dt_iso].get("sgi", running_sgi))
                continue
            d_temp = round(cur_temp + _deterministic_delta(f"{parcel_key}:{dt_iso}:t", 2.2), 1)
            d_rh = round(min(96.0, max(42.0, cur_rh + _deterministic_delta(f"{parcel_key}:{dt_iso}:rh", 9.0))), 1)
            d_wet = round(min(14.0, max(1.0, cur_wet + _deterministic_delta(f"{parcel_key}:{dt_iso}:w", 3.0))), 1)
            d_rain = round(max(0.0, _deterministic_delta(f"{parcel_key}:{dt_iso}:r", 1.8) - 0.9), 1)
            epi = self._compute_day_epidemiology(d_temp, d_rh, d_wet, d_rain, thresh, prev_sgi=running_sgi)
            running_sgi = epi["sgi"]
            d_dt = date.fromisoformat(dt_iso)
            d_elapsed = max(1, min(total_days, (d_dt - sow_dt).days))
            d_pct = max(4, min(100, round((d_elapsed / total_days) * 100)))
            d_gdd = round(max(2.0, d_temp - float(cparams["t_base"])), 1)
            n_curve = 0.55 + 0.45 * math.sin(min(math.pi, (d_pct / 100.0) * math.pi))
            d_n = round(float(thresh["ideal_n"]) * n_curve * (0.94 + 0.06 * math.cos(d_elapsed * 0.4)), 1)
            d_health = int(max(55, min(98, round(94 - running_sgi * 1.6 - max(0.0, d_temp - thresh["heat_limit"]) * 1.5))))
            by_date[dt_iso] = {
                "date": dt_iso,
                "day_label": d_dt.strftime("%a %d %b"),
                "short_day": d_dt.strftime("%a"),
                "temp_c": d_temp,
                "humidity_pct": d_rh,
                "wet_hours": d_wet,
                "rain_mm": d_rain,
                "sgi": epi["sgi"],
                "infection_probability_pct": epi["infection_probability_pct"],
                "risk_level": epi["risk_level"],
                "days_elapsed": d_elapsed,
                "season_pct": d_pct,
                "gdd_day": d_gdd,
                "n_uptake_kg_ha": d_n,
                "canopy_health": d_health,
            }

        # Today's live prediction anchored on yesterday's carried spore load
        prev_day_rec = by_date.get((today_dt - timedelta(days=1)).isoformat())
        prev_sgi_val = float(prev_day_rec["sgi"]) if prev_day_rec else running_sgi
        today_epi = self._compute_day_epidemiology(cur_temp, cur_rh, cur_wet, cur_rain, thresh, prev_sgi=prev_sgi_val)

        # Phenology GDD thermal accumulation & harvest ETA
        gdd_today = round(max(1.5, cur_temp - float(cparams["t_base"])), 1)
        gdd_cumulative = round(days_elapsed * avg_daily_gdd * 0.96 + gdd_today, 1)
        gdd_target = int(cparams["gdd_target"])
        est_days_left = max(0, round((gdd_target - gdd_cumulative) / max(5.0, gdd_today))) if gdd_cumulative < gdd_target else max(0, total_days - days_elapsed)
        harvest_dt = today_dt + timedelta(days=min(180, max(1, est_days_left or (total_days - days_elapsed))))

        # Today's NPK & Canopy Health score
        n_curve_today = 0.55 + 0.45 * math.sin(min(math.pi, (season_pct / 100.0) * math.pi))
        moisture_est = float(fc.get("soil_moisture_est", 48.0))
        moisture_mult = max(0.82, min(1.06, 0.86 + (moisture_est - 35.0) * 0.005))
        n_today = round(float(thresh["ideal_n"]) * n_curve_today * moisture_mult, 1)
        canopy_health_today = int(max(52, min(98, round(95 - today_epi["sgi"] * 1.7))))

        by_date[today_str] = {
            "date": today_str,
            "day_label": today_dt.strftime("%a %d %b"),
            "short_day": "Today",
            "temp_c": round(cur_temp, 1),
            "humidity_pct": round(cur_rh, 1),
            "wet_hours": round(cur_wet, 1),
            "rain_mm": round(cur_rain, 1),
            "sgi": today_epi["sgi"],
            "infection_probability_pct": today_epi["infection_probability_pct"],
            "risk_level": today_epi["risk_level"],
            "days_elapsed": days_elapsed,
            "season_pct": season_pct,
            "gdd_day": gdd_today,
            "n_uptake_kg_ha": n_today,
            "canopy_health": canopy_health_today,
        }

        # Keep up to 30 trailing tracked days sorted chronologically
        sorted_history = [by_date[k] for k in sorted(by_date.keys())[-30:]]
        trailing_7 = sorted_history[-7:]

        # Forward 7-Day Daily Pathogen & Microclimate Predictions chained with spore cohort momentum
        raw_daily = fc.get("daily_forecast") or []
        forecast_7d: List[Dict[str, Any]] = []
        chain_sgi = today_epi["sgi"]
        for idx, d in enumerate(raw_daily[:7]):
            d_tmax = float(d.get("temp_max_c", cur_temp + 2))
            d_tmin = float(d.get("temp_min_c", cur_temp - 6))
            d_tmean = round((d_tmax + d_tmin) * 0.5, 1)
            d_rh = float(d.get("humidity_mean_pct", cur_rh))
            d_rain = float(d.get("rain_mm", 0.0))
            d_wind = float(d.get("wind_max_kmh", fc.get("wind_speed_kmh", 6.0)))
            if idx == 0:
                pred = today_epi
                est_wet = round(cur_wet, 1)
                chain_sgi = today_epi["sgi"]
                day_sgi = today_epi["sgi"]
                day_inf_prob = today_epi["infection_probability_pct"]
                day_risk = today_epi["risk_level"]
                day_can_spray = bool(fc.get("can_spray", d.get("can_spray", True)))
                day_verdict = fc.get("spray_window", d.get("spray_verdict", "Optimal Spray Day"))
            else:
                est_wet = round(min(18.0, max(1.0, (d_rh - 55.0) * 0.24 + (3.5 if d_rain >= 1.0 else 0.0))), 1)
                pred = self._compute_day_epidemiology(d_tmean, d_rh, est_wet, d_rain, thresh, prev_sgi=chain_sgi)
                chain_sgi = pred["sgi"]
                day_sgi = pred["sgi"]
                day_inf_prob = pred["infection_probability_pct"]
                day_risk = pred["risk_level"]
                day_can_spray = bool(d.get("can_spray", True)) and pred["sgi"] < 7.8
                day_verdict = d.get("spray_verdict", "Optimal Spray Day")
            forecast_7d.append({
                "date": d.get("date") or (today_dt + timedelta(days=idx)).isoformat(),
                "day_label": d.get("day_label") or (today_dt + timedelta(days=idx)).strftime("%a %d %b"),
                "is_today": idx == 0,
                "temp_now_c": round(cur_temp, 1) if idx == 0 else None,
                "rh_now_pct": round(cur_rh, 1) if idx == 0 else None,
                "wind_now_kmh": round(float(fc.get("wind_speed_kmh", d_wind)), 1) if idx == 0 else round(d_wind, 1),
                "temp_max_c": round(d_tmax, 1),
                "temp_min_c": round(d_tmin, 1),
                "temp_mean_c": d_tmean,
                "humidity_mean_pct": round(cur_rh, 1) if idx == 0 else round(d_rh, 1),
                "rain_mm": round(d_rain, 1),
                "wind_max_kmh": round(d_wind, 1),
                "predicted_wet_hours": est_wet,
                "predicted_sgi": day_sgi,
                "infection_probability_pct": day_inf_prob,
                "risk_level": day_risk,
                "can_spray": day_can_spray,
                "spray_verdict": day_verdict,
            })

        next_auto = now_utc + timedelta(hours=3)
        payload: Dict[str, Any] = {
            "parcel_key": parcel_key,
            "farm_id": farm_id,
            "crop": crop_clean,
            "sowing_date_input": str(sowing_date or ""),
            "as_of_date": today_str,
            "last_updated_iso": now_utc.isoformat(),
            "next_auto_update_iso": next_auto.isoformat(),
            "weather_source": fc.get("source", "Open-Meteo Live API"),
            "model_version": "AGROVISION-EpiGDD-v2.4",
            "live": bool(fc.get("live", True)),
            "current_prediction": {
                "ambient_temp_c": round(cur_temp, 1),
                "relative_humidity_pct": round(cur_rh, 1),
                "wind_speed_kmh": round(float(fc.get("wind_speed_kmh", 6.0)), 1),
                "rainfall_mm": round(cur_rain, 1),
                "soil_moisture_pct": round(moisture_est, 1),
                "estimated_wet_hours": round(cur_wet, 1),
                "dew_point_c": today_epi["dew_point_c"],
                "dew_point_depression_c": today_epi["dew_point_depression_c"],
                "thermal_efficiency": today_epi["thermal_efficiency"],
                "sporulation_index": today_epi["sgi"],
                "infection_probability_pct": today_epi["infection_probability_pct"],
                "risk_level": today_epi["risk_level"],
                "dominant_pathogen": cparams["pathogen"],
                "days_to_symptoms": today_epi["days_to_symptoms"],
                "recommended_action": today_epi["recommended_action"],
                "can_spray": bool(fc.get("can_spray", True)),
                "spray_window": fc.get("spray_window", "Favorable (06:30 - 09:30 AM)"),
                "canopy_health": canopy_health_today,
                "crop_disease_temp_opt_c": thresh["dis_temp"],
                "crop_disease_rh_thresh_pct": thresh["dis_humi"],
            },
            "phenology": {
                "sowing_date": sow_dt.isoformat(),
                "sowing_label": sow_dt.strftime("%d %b %Y"),
                "today_date": today_str,
                "days_elapsed": days_elapsed,
                "total_days": total_days,
                "season_pct": season_pct,
                "stage_name": stage_label,
                "stage_display": f"{stage_label} (Day {days_elapsed}/{total_days})",
                "gdd_today": gdd_today,
                "gdd_cumulative": gdd_cumulative,
                "gdd_target": gdd_target,
                "days_remaining": max(0, total_days - days_elapsed),
                "harvest_estimate": harvest_dt.strftime("%d %b %Y"),
            },
            "diurnal_curve": fc.get("diurnal_curve", []),
            "nutrient_uptake_7d": trailing_7,
            "history_series": sorted_history,
            "forecast_7d": forecast_7d,
        }

        store["parcels"][parcel_key] = payload
        store["last_scheduler_run"] = now_utc.isoformat()
        store["last_scheduler_date"] = today_str
        self._save_store(store)
        return payload

    async def refresh_all_known_parcels(self) -> int:
        """
        Periodically invoked by the FastAPI lifespan background task to refresh
        daily predictions across default and database farms without manual input.
        """
        targets: List[Dict[str, Any]] = list(DEFAULT_PARCEL_SPECS)
        try:
            from sqlalchemy import select
            from app.database import AsyncSessionLocal
            from app.models.farmer import Farm

            async with AsyncSessionLocal() as db:
                res = await db.execute(select(Farm))
                for f in res.scalars().all():
                    targets.append({
                        "farm_id": f.id,
                        "name": f.farm_name,
                        "state": f.state,
                        "district": f.district,
                        "crop": f.current_crop or "Wheat",
                        "lat": f.latitude,
                        "lon": f.longitude,
                        "sowing_date": f.sowing_date,
                    })
        except Exception as exc:
            logger.warning(f"Database scan for daily prediction sync skipped: {exc}")

        updated = 0
        for item in targets:
            try:
                await asyncio.to_thread(
                    self.compute_or_update_parcel,
                    item["farm_id"],
                    item.get("lat"),
                    item.get("lon"),
                    item.get("crop"),
                    item.get("sowing_date"),
                    item.get("state"),
                    item.get("district"),
                    False,
                )
                updated += 1
            except Exception as exc:
                logger.warning(f"Prediction sync error for {item.get('farm_id')}: {exc}")
        logger.info(f"Daily Prediction Engine synced {updated} parcels (file: {DAILY_PREDICTIONS_PATH.name}).")
        return updated


async def daily_prediction_scheduler_loop() -> None:
    """Background daemon keeping daily_predictions.json & once-a-day notifications synced each day."""
    await asyncio.sleep(2.0)
    while True:
        try:
            await prediction_engine.refresh_all_known_parcels()
        except Exception as exc:
            logger.warning(f"Background daily prediction loop error: {exc}")
        try:
            from app.services.messaging_service import messaging_service
            await messaging_service.run_daily_automated_notifications(force=False)
        except Exception as exc:
            logger.warning(f"Daily automated notification loop error: {exc}")
        # Wake up every 3 hours or shortly after local midnight to catch date rollover promptly
        now = datetime.now()
        next_midnight = datetime.combine(now.date() + timedelta(days=1), datetime.min.time()) + timedelta(seconds=15)
        sec_to_midnight = max(60.0, (next_midnight - now).total_seconds())
        await asyncio.sleep(min(10800.0, sec_to_midnight))


prediction_engine = DailyPredictionEngine()
