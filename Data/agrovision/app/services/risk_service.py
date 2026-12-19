import logging
from typing import Dict, Any, List, Optional
import pandas as pd

from app.config import THRESHOLDS_PATH

logger = logging.getLogger("agrovision.risk")

class PredictiveRiskEngine:
    def __init__(self):
        self.thresholds_df = None
        self._load_thresholds()

    def _load_thresholds(self):
        if THRESHOLDS_PATH.exists():
            try:
                self.thresholds_df = pd.read_csv(THRESHOLDS_PATH)
                logger.info(f"Loaded {len(self.thresholds_df)} crop environmental threshold entries.")
            except Exception as e:
                logger.warning(f"Error loading environmental thresholds: {e}")

    def calculate_risk(
        self,
        crop_name: str,
        crop_stage: str,
        vision_condition: str,
        vision_confidence: float,
        weather: Dict[str, Any],
        farmer_symptoms: Optional[str] = None,
    ) -> Dict[str, Any]:
        """
        Calculates a composite agricultural risk score (0-100) and contributing risk factors.
        """
        temp = weather.get("temperature", 28.0)
        humidity = weather.get("humidity", 65.0)
        rainfall = weather.get("rainfall", 0.0)
        moisture = weather.get("soil_moisture", 45.0)

        contributing_factors = []
        base_risk = 20.0  # Ambient background baseline

        # 1. Vision Detection Influence
        if vision_condition == "non_crop":
            return {
                "risk_score": 0,
                "risk_level": "None",
                "contributing_factors": ["Non-agricultural specimen detected; capture foliar or pest close-up for field risk scoring."],
                "temperature": temp,
                "humidity": humidity,
                "rainfall": rainfall,
                "soil_moisture": moisture,
            }
        if vision_condition == "healthy_leaf":
            vision_risk = 5.0
            if vision_confidence >= 80.0:
                base_risk = 10.0
        elif vision_condition in (
            "rice_blast", "late_blight", "bacterial_blight", "citrus_greening",
            "esca_black_measles", "tungro_viral", "armyworm", "fusarium_wilt",
            "black_sigatoka", "phytophthora_blight_rot", "red_rot_stalk_rot", "sclerotinia_stem_rot",
        ):
            vision_risk = 45.0
            contributing_factors.append(f"High-severity threat identified ({vision_condition.replace('_', ' ').title()}); rapid canopy yield protection required.")
        elif vision_condition in (
            "stem_borer", "yellow_mosaic", "leaf_curl_virus", "early_blight", "anthracnose",
            "black_rot", "sheath_blight", "downy_mildew", "alternaria_blight", "ascochyta_blight",
            "coffee_leaf_rust", "citrus_canker", "bollworm_pod_borer", "brown_fruit_rot",
            "botrytis_gray_mold", "purple_blotch_blight", "smut_bunt", "peach_leaf_curl", "clubroot_crown_gall",
        ):
            vision_risk = 36.0
            contributing_factors.append(f"Active pathology/borer pressure ({vision_condition.replace('_', ' ').title()}); targeted field intervention advised.")
        elif vision_condition in (
            "aphids", "spider_mites", "grasshopper_locust", "leaf_beetle", "slug_snail_pest",
            "leaf_rust", "powdery_mildew", "white_rust", "whitefly_vector", "thrips_pest",
            "planthopper_leafhopper", "mealybug_scale", "leaf_miner_pest", "nitrogen_deficiency", "sooty_mold",
            "blister_gray_blight", "leaf_scorch", "leaf_mold", "leaf_spot", "mosaic_virus", "apple_scab",
        ):
            vision_risk = 30.0
            contributing_factors.append(f"Detected {vision_condition.replace('_', ' ').title()} pressure; monitor vectors and apply IPM spray window.")
        else:
            vision_risk = 24.0

        # Scale vision contribution by AI confidence
        vision_contribution = vision_risk * (vision_confidence / 100.0)

        # 2. Threshold Evaluation (from environmental_thresholds_3.csv)
        threshold_match = None
        if self.thresholds_df is not None and not self.thresholds_df.empty:
            matches = self.thresholds_df[
                self.thresholds_df["Crop_Name"].str.contains(crop_name, case=False, na=False)
            ]
            if not matches.empty:
                threshold_match = matches.iloc[0]

        env_risk = 0.0
        if threshold_match is not None:
            heat_limit = float(threshold_match.get("Heat_Stress_Threshold_C", 36.0))
            cold_limit = float(threshold_match.get("Chilling_Injury_Threshold_C", 10.0))
            dis_humi = float(threshold_match.get("Disease_Risk_Humidity_Pct", 80.0))
            dis_temp = float(threshold_match.get("Disease_Risk_Temp_C", 24.0))
            pest_temp = float(threshold_match.get("Pest_Outbreak_Temp_C", 28.0))
            pest_humi = float(threshold_match.get("Pest_Outbreak_Humidity_Pct", 60.0))
            flood_rain = float(threshold_match.get("Flood_Risk_Rainfall_mm", 100.0))

            if temp >= heat_limit:
                env_risk += 15.0
                custom_alert = threshold_match.get("Custom_Heat_Alert", "")
                detail = f": {custom_alert}" if pd.notna(custom_alert) and custom_alert else ""
                contributing_factors.append(f"Heat stress alert: Temperature ({temp}°C) exceeds safety limit ({heat_limit}°C){detail}")
            elif temp <= cold_limit:
                env_risk += 12.0
                contributing_factors.append(f"Chilling warning: Temperature ({temp}°C) falls below growth limit ({cold_limit}°C).")

            if humidity >= dis_humi and temp >= dis_temp:
                env_risk += 18.0
                contributing_factors.append(f"High pathogen pressure: Humidity ({humidity}%) and warm weather ({temp}°C) promote fungal and bacterial disease.")
            
            if temp >= pest_temp and humidity <= pest_humi:
                env_risk += 15.0
                contributing_factors.append(f"High pest reproduction risk: Dry, warm weather ({temp}°C, {humidity}% RH) accelerates pest population growth.")

            if rainfall >= flood_rain:
                env_risk += 20.0
                custom_flood = threshold_match.get("Custom_Flood_Alert", "")
                detail = f": {custom_flood}" if pd.notna(custom_flood) and custom_flood else ""
                contributing_factors.append(f"Waterlogging hazard: High precipitation ({rainfall}mm){detail}")
        else:
            # Fallback environmental rules
            if humidity >= 80.0:
                env_risk += 15.0
                contributing_factors.append(f"High relative humidity ({humidity}%) creates elevated disease risk.")
            if temp >= 35.0:
                env_risk += 12.0
                contributing_factors.append(f"Elevated canopy temperature ({temp}°C) induces crop stress.")
            if rainfall > 50.0:
                env_risk += 10.0
                contributing_factors.append(f"Significant rainfall ({rainfall}mm) causes wet canopy persistence.")

        # 3. Crop Stage Vulnerability Weighting
        stage_risk = 0.0
        stage_clean = crop_stage.lower()
        if "flower" in stage_clean:
            stage_risk = 15.0
            contributing_factors.append("Flowering stage: Critical period with highest vulnerability to flower abortion and pest attacks.")
        elif "seedling" in stage_clean or "germination" in stage_clean:
            stage_risk = 12.0
            contributing_factors.append("Seedling stage: Tender shoot tissues are highly sensitive to cutworms and sucking pests.")
        elif "fruit" in stage_clean or "grain" in stage_clean:
            stage_risk = 10.0
            contributing_factors.append("Fruiting / Grain filling stage: Pest damage directly impacts market yield.")
        else:
            stage_risk = 5.0

        # 4. Farmer Symptoms Corroboration
        if farmer_symptoms:
            s_lower = farmer_symptoms.lower()
            if any(w in s_lower for w in ["yellow", "dry", "curl", "spot", "hole", "worm", "caterpillar", "कीड़ा", "पत्ता"]):
                env_risk += 8.0
                contributing_factors.append("Farmer observation confirms active visual distress symptoms in the field.")

        # Composite Calculation
        raw_score = base_risk + vision_contribution + (env_risk * 0.7) + stage_risk
        final_score = int(max(5, min(100, round(raw_score))))

        # Determine Risk Level Category
        if final_score <= 20:
            risk_level = "Very Low"
        elif final_score <= 40:
            risk_level = "Low"
        elif final_score <= 60:
            risk_level = "Moderate"
        elif final_score <= 80:
            risk_level = "High"
        else:
            risk_level = "Very High"

        if not contributing_factors:
            contributing_factors.append("Environmental indices and leaf canopy are currently within normal safe parameters.")

        return {
            "risk_score": final_score,
            "risk_level": risk_level,
            "temperature": temp,
            "humidity": humidity,
            "rainfall": rainfall,
            "contributing_factors": contributing_factors,
        }

predictive_risk_engine = PredictiveRiskEngine()
