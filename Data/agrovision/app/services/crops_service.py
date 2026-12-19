import logging
import re
from typing import Dict, Any, List, Optional
from pathlib import Path
import pandas as pd
import numpy as np

from app.config import (
    DATA_ROOT,
    THRESHOLDS_PATH,
    FERTILISER_PATH,
    MICRONUTRIENTS_PATH,
    CROP_DISEASE_PATH,
    CROP_PRIORITY_PATH,
)

logger = logging.getLogger("agrovision.crops")

def normalize_key(name: str) -> str:
    """Normalizes crop name for loose matching (e.g. 'Ash Gourd' -> 'ash_gourd')."""
    if not name:
        return ""
    clean = re.sub(r"[^a-zA-Z0-9]", "_", str(name).strip().lower())
    clean = re.sub(r"_+", "_", clean).strip("_")
    return clean

class CropsRegistryService:
    _instance = None

    def __new__(cls):
        if cls._instance is None:
            cls._instance = super(CropsRegistryService, cls).__new__(cls)
            cls._instance._load_crops_data()
        return cls._instance

    def _load_crops_data(self):
        self.crops_dict: Dict[str, Dict[str, Any]] = {}

        # 1. Load baseline NPK, pH, temp, humidity, rainfall from crop.csv
        crop_csv_path = DATA_ROOT / "crop.csv"
        crop_averages: Dict[str, Dict[str, float]] = {}
        if crop_csv_path.exists():
            try:
                df_crop = pd.read_csv(crop_csv_path)
                grouped = df_crop.groupby("label").agg({
                    "N": "mean",
                    "P": "mean",
                    "K": "mean",
                    "temperature": "mean",
                    "humidity": "mean",
                    "ph": "mean",
                    "rainfall": "mean",
                }).reset_index()

                for _, row in grouped.iterrows():
                    lbl = str(row["label"]).strip()
                    k = normalize_key(lbl)
                    crop_averages[k] = {
                        "ideal_n": round(float(row["N"]), 1),
                        "ideal_p": round(float(row["P"]), 1),
                        "ideal_k": round(float(row["K"]), 1),
                        "optimal_temp_c": round(float(row["temperature"]), 1),
                        "optimal_humidity_pct": round(float(row["humidity"]), 1),
                        "optimal_ph": round(float(row["ph"]), 2),
                        "optimal_rainfall_mm": round(float(row["rainfall"]), 1),
                    }
                logger.info(f"Loaded NPK & environmental averages for {len(crop_averages)} crops from crop.csv.")
            except Exception as e:
                logger.warning(f"Error parsing crop.csv: {e}")

        # 2. Load environmental thresholds (104 crops)
        if THRESHOLDS_PATH.exists():
            try:
                df_thresh = pd.read_csv(THRESHOLDS_PATH)
                for _, row in df_thresh.iterrows():
                    crop_name = str(row.get("Crop_Name", "")).strip()
                    if not crop_name:
                        continue
                    k = normalize_key(crop_name)
                    
                    # Merge with NPK averages if available
                    avg = crop_averages.get(k, {
                        "ideal_n": 80.0,
                        "ideal_p": 40.0,
                        "ideal_k": 40.0,
                        "optimal_temp_c": 26.0,
                        "optimal_humidity_pct": 65.0,
                        "optimal_ph": 6.5,
                        "optimal_rainfall_mm": 100.0,
                    })

                    self.crops_dict[crop_name] = {
                        "crop_name": crop_name,
                        "key": k,
                        "display_name": crop_name,
                        "ideal_n": avg["ideal_n"],
                        "ideal_p": avg["ideal_p"],
                        "ideal_k": avg["ideal_k"],
                        "optimal_temp_c": avg["optimal_temp_c"],
                        "optimal_humidity_pct": avg["optimal_humidity_pct"],
                        "optimal_ph": avg["optimal_ph"],
                        "optimal_rainfall_mm": avg["optimal_rainfall_mm"],
                        "irrigation_min_moisture": float(row.get("Irrigation_Min_Moisture_Pct", 30.0)),
                        "waterlogging_max_moisture": float(row.get("Waterlogging_Max_Moisture_Pct", 70.0)),
                        "heat_stress_threshold_c": float(row.get("Heat_Stress_Threshold_C", 35.0)),
                        "chilling_injury_threshold_c": float(row.get("Chilling_Injury_Threshold_C", 10.0)),
                        "flood_risk_rainfall_mm": float(row.get("Flood_Risk_Rainfall_mm", 120.0)),
                        "disease_risk_temp_c": float(row.get("Disease_Risk_Temp_C", 24.0)),
                        "disease_risk_humidity_pct": float(row.get("Disease_Risk_Humidity_Pct", 80.0)),
                        "pest_outbreak_temp_c": float(row.get("Pest_Outbreak_Temp_C", 28.0)),
                        "pest_outbreak_humidity_pct": float(row.get("Pest_Outbreak_Humidity_Pct", 60.0)),
                        "custom_heat_alert": str(row.get("Custom_Heat_Alert", "")).strip() if pd.notna(row.get("Custom_Heat_Alert")) else "",
                        "custom_flood_alert": str(row.get("Custom_Flood_Alert", "")).strip() if pd.notna(row.get("Custom_Flood_Alert")) else "",
                        "fertilisers": "Balanced N-P-K (120:60:40 kg/ha)",
                        "common_disease": "Leaf Spot / Blight",
                        "preventive_measure": "Clean seed & certified fungicides",
                    }
                logger.info(f"Loaded {len(self.crops_dict)} crops from environmental_thresholds_3.csv.")
            except Exception as e:
                logger.warning(f"Error parsing environmental_thresholds_3.csv: {e}")

        # 3. Augment with Fertiliser.xlsx
        if FERTILISER_PATH.exists():
            try:
                df_fert = pd.read_excel(FERTILISER_PATH)
                for _, row in df_fert.iterrows():
                    c_name = str(row.get("Crop Name", "")).strip()
                    fert = str(row.get("Fertilisers", "")).strip()
                    if c_name in self.crops_dict and fert:
                        self.crops_dict[c_name]["fertilisers"] = fert
                    else:
                        # Try normalized match
                        k = normalize_key(c_name)
                        for existing_name, item in self.crops_dict.items():
                            if item["key"] == k and fert:
                                item["fertilisers"] = fert
                                break
            except Exception as e:
                logger.warning(f"Error enriching fertilizers: {e}")

        # 4. Augment with Crop disease.xlsx
        if CROP_DISEASE_PATH.exists():
            try:
                df_dis = pd.read_excel(CROP_DISEASE_PATH)
                for _, row in df_dis.iterrows():
                    c_name = str(row.get("Crop Name", "")).strip()
                    dis = str(row.get("Most Common Disease", "")).strip()
                    prev = str(row.get("Preventive Measure", "")).strip()
                    k = normalize_key(c_name)
                    for existing_name, item in self.crops_dict.items():
                        if item["key"] == k or existing_name.lower() == c_name.lower():
                            if dis and pd.notna(dis):
                                item["common_disease"] = dis
                            if prev and pd.notna(prev):
                                item["preventive_measure"] = prev
                            break
            except Exception as e:
                logger.warning(f"Error enriching crop diseases: {e}")

        # 5. Augment with Micronutrients.xlsx
        if MICRONUTRIENTS_PATH.exists():
            try:
                df_micro = pd.read_excel(MICRONUTRIENTS_PATH)
                for _, row in df_micro.iterrows():
                    c_name = str(row.get("Crop Name", "")).strip()
                    micro = str(row.get("Critical Micronutrients", "")).strip() if pd.notna(row.get("Critical Micronutrients")) else "Zinc & Boron"
                    defic = str(row.get("Deficiency Symptoms", "")).strip() if pd.notna(row.get("Deficiency Symptoms")) else "Chlorosis of young leaves"
                    app_adv = str(row.get("Application Advisory", "")).strip() if pd.notna(row.get("Application Advisory")) else "Foliar spray of 0.5% micronutrient solution"
                    k = normalize_key(c_name)
                    for existing_name, item in self.crops_dict.items():
                        if item["key"] == k or existing_name.lower() == c_name.lower():
                            item["critical_micronutrients"] = micro
                            item["deficiency_symptoms"] = defic
                            item["micronutrient_advisory"] = app_adv
                            break
            except Exception as e:
                logger.warning(f"Error enriching micronutrients: {e}")

    def list_all_crops(self) -> List[Dict[str, Any]]:
        """Returns all 104 crops sorted alphabetically."""
        return sorted(list(self.crops_dict.values()), key=lambda x: x["crop_name"])

    def get_crop(self, crop_name: str) -> Optional[Dict[str, Any]]:
        """Looks up a crop by exact or normalized name."""
        if crop_name in self.crops_dict:
            return self.crops_dict[crop_name]
        
        k = normalize_key(crop_name)
        for name, data in self.crops_dict.items():
            if data["key"] == k or name.lower() == crop_name.lower():
                return data
        return None

crops_registry_service = CropsRegistryService()
