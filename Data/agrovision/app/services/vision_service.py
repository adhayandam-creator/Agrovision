import os
import json
import logging
from typing import List, Dict, Any, Tuple
import numpy as np
import cv2
import tensorflow as tf

from app.config import (
    MODEL_PATH,
    MODEL_CLASSES_PATH,
    DEFAULT_CLASS_NAMES,
    CONFIDENCE_THRESHOLD,
    LOW_CONFIDENCE_THRESHOLD,
    IMAGE_SIZE,
    SAHI_SLICE_SIZE,
    SAHI_STRIDE,
)

logger = logging.getLogger("agrovision.vision")

DISPLAY_NAMES: Dict[str, str] = {
    "alternaria_blight": "Alternaria Leaf Blight / Black Spot (अल्टरनेरिया झुलसा / काला धब्बा रोग)",
    "anthracnose": "Anthracnose / Fruit & Leaf Spot (एन्थ्रेक्नोज़ / श्यामव्रण रोग)",
    "aphids": "Aphid Infestation (माहू / लाही / चेंपा)",
    "apple_scab": "Apple & Pear Scab (सेब / नाशपाती स्कैब रोग)",
    "armyworm": "Fall Armyworm & Cutworm Caterpillar (फॉल आर्मीवॉर्म / सैनिक इल्ली)",
    "ascochyta_blight": "Ascochyta Blight (एस्कोकाइटा झुलसा रोग)",
    "bacterial_blight": "Bacterial Blight / Oily Spot (जीवाणु झुलसा / तेलीय धब्बा रोग)",
    "black_rot": "Black Rot (काला सड़न रोग)",
    "black_sigatoka": "Banana Black Sigatoka (केला काला सिगाटोका धब्बा रोग)",
    "blister_gray_blight": "Blister, Gray & Brown Blight (फफोला / भूरा-धूसर झुलसा रोग)",
    "bollworm_pod_borer": "Bollworm & Pod / Fruit Borer (सुंडी / फली एवं फल बेधक)",
    "botrytis_gray_mold": "Botrytis Gray Mold / Fruit Rot (बोट्राइटिस धूसर फफूंद रोग)",
    "brown_fruit_rot": "Brown Rot / Koleroga Fruit Rot (भूरा फल सड़न / कोलेरोगा रोग)",
    "citrus_canker": "Citrus Canker & Melanose (नींबू वर्गीय कैंकर रोग)",
    "citrus_greening": "Citrus Greening / HLB (सिट्रस ग्रीनिंग रोग)",
    "clubroot_crown_gall": "Clubroot & Crown Gall (क्लब्रूट / क्राउन गॉल गांठ रोग)",
    "coffee_leaf_rust": "Coffee Leaf Rust - Hemileia (कॉफी पत्ती रतुआ रोग)",
    "downy_mildew": "Downy Mildew (मृदुरोमिल आसिता / डाउनी मिल्ड्यू)",
    "early_blight": "Early Blight (अगेती झुलसा रोग)",
    "esca_black_measles": "Grapevine Esca / Black Measles (अंगूर एस्का रोग)",
    "fusarium_wilt": "Fusarium / Panama Vascular Wilt (उकठा / म्लानि / पनामा विल्ट रोग)",
    "grasshopper_locust": "Grasshopper & Locust Defoliator (टिड्डा कीट)",
    "healthy_leaf": "Healthy Crop (स्वस्थ फसल - No Active Disease)",
    "late_blight": "Late Blight (पछेती झुलसा रोग)",
    "leaf_beetle": "Leaf Beetle, Flea Beetle & Weevil Pest (पत्ती भृंग / घुन कीट)",
    "leaf_curl_virus": "Leaf Curl Virus (पत्ती मरोड़ / पर्ण कुंचन विषाणु रोग)",
    "leaf_miner_pest": "Leaf Miner Larval Galleries (पत्ती सुरंगी कीट)",
    "leaf_mold": "Foliar Leaf Mold (पत्ती फफूंदी रोग)",
    "leaf_rust": "Cereal, Pulse & Cane Rust - Yellow / Stripe / Brown (रतुआ / गेरुआ / पीला किट्ट रोग)",
    "leaf_scorch": "Leaf Scorch / Rice Scald (पत्ती झुलसा / स्काल्ड रोग)",
    "leaf_spot": "Cercospora / Tikka / Brown Leaf Spot (टिक्का / भूरा धब्बा रोग)",
    "mealybug_scale": "Mealybug & Scale Insect Colony (मिलीबग / शल्क कीट)",
    "mosaic_virus": "Mosaic Virus Complex (मोज़ेक विषाणु रोग)",
    "nitrogen_deficiency": "Nitrogen & Chlorotic Nutrient Deficiency (नाइट्रोजन / पोषक तत्व कमी)",
    "non_crop": "Non-Agricultural Scene (गैर-कृषि वस्तु / पृष्ठभूमि)",
    "peach_leaf_curl": "Peach & Stone-Fruit Leaf Curl - Taphrina (आड़ू पत्ती मरोड़ फफूंद)",
    "phytophthora_blight_rot": "Phytophthora Wilt, Quick Wilt & Pod Rot (फाइटोफ्थोरा त्वरित म्लानि / सड़न)",
    "planthopper_leafhopper": "Planthopper, Jassid & Mirid Bug (फुदका / जैसिड / टी मॉस्किटो कीट)",
    "powdery_mildew": "Powdery Mildew (चूर्णिल आसिता / सफेद फफूंद रोग)",
    "purple_blotch_blight": "Purple Blotch & Stemphylium Blight (बैंगनी धब्बा / झुलसा रोग)",
    "red_rot_stalk_rot": "Sugarcane Red Rot & Stalk / Stem Rot (लाल सड़न / तना सड़न रोग)",
    "rice_blast": "Rice & Millet Blast (धान व मडुआ का झोंका / ब्लास्ट रोग)",
    "sclerotinia_stem_rot": "Sclerotinia White Mold & Stem Rot (स्क्लेरोटिनिया सफेद सड़न रोग)",
    "sheath_blight": "Rice Sheath Blight (धान का शीथ ब्लाइट रोग)",
    "slug_snail_pest": "Slug & Snail Pest (घोंघा / स्लग कीट)",
    "smut_bunt": "Smut, Karnal Bunt & Ergot (कंडुआ / करनाल बंट / अर्गट रोग)",
    "sooty_mold": "Sooty Mold (काला कालिख फफूंद रोग)",
    "spider_mites": "Two-Spotted & Red Spider Mites (लाल मकड़ी / माइट कीट)",
    "stem_borer": "Stem & Shoot Borer (तना छेदक कीट)",
    "thrips_pest": "Thrips Sap-Sucking Pest (थ्रिप्स / चूरडा कीट)",
    "tungro_viral": "Rice Tungro Virus (धान का टुंगरो विषाणु रोग)",
    "white_rust": "Crucifer White Rust - Albugo (सफेद रतुआ / श्वेत किट्ट रोग)",
    "whitefly_vector": "Whitefly Virus Vector (सफेद मक्खी कीट)",
    "yellow_mosaic": "Yellow Mosaic / Begomovirus (पीला मोज़ेक / वाईएमवी विषाणु रोग)",
}

class VisionAIService:
    _instance = None
    _model = None
    _classes: List[str] = []

    def __new__(cls):
        if cls._instance is None:
            cls._instance = super(VisionAIService, cls).__new__(cls)
            cls._instance._load_resources()
        return cls._instance

    def _load_resources(self):
        # Load class names
        if MODEL_CLASSES_PATH.exists():
            try:
                with open(MODEL_CLASSES_PATH, "r", encoding="utf-8") as f:
                    self._classes = json.load(f)
                logger.info(f"Loaded class names from {MODEL_CLASSES_PATH}: {self._classes}")
            except Exception as e:
                logger.warning(f"Error loading {MODEL_CLASSES_PATH}: {e}. Using defaults.")
                self._classes = DEFAULT_CLASS_NAMES
        else:
            self._classes = DEFAULT_CLASS_NAMES

        # Load MobileNetV2 Keras model
        if MODEL_PATH.exists():
            try:
                self._model = tf.keras.models.load_model(str(MODEL_PATH))
                logger.info(f"Successfully loaded Vision AI model from {MODEL_PATH}")
            except Exception as e:
                logger.error(f"Failed to load Vision AI model from {MODEL_PATH}: {e}")
                self._model = None
        else:
            logger.error(f"Vision AI model not found at {MODEL_PATH}")
            self._model = None

    @property
    def is_ready(self) -> bool:
        return self._model is not None

    @property
    def class_names(self) -> List[str]:
        return self._classes

    def reload_resources(self):
        """Hot-reloads classes & model from disk after training updates."""
        self._load_resources()

    def _extract_sahi_views(self, img_bgr: np.ndarray) -> Tuple[np.ndarray, np.ndarray]:
        """Builds weighted multi-scale TTA + center-focused SAHI views matching v3 training."""
        h, w, _ = img_bgr.shape
        rgb_full = cv2.cvtColor(cv2.resize(img_bgr, IMAGE_SIZE), cv2.COLOR_BGR2RGB).astype(np.float32)

        views: List[np.ndarray] = [
            rgb_full,
            np.ascontiguousarray(rgb_full[:, ::-1, :]),
        ]
        weights: List[float] = [0.45, 0.15]

        # Center 75% optical crop focuses on leaf lesions/insects over background bokeh
        cw, ch = max(48, int(w * 0.75)), max(48, int(h * 0.75))
        cx0, cy0 = max(0, (w - cw) // 2), max(0, (h - ch) // 2)
        center_crop = img_bgr[cy0:cy0 + ch, cx0:cx0 + cw]
        center_rgb = cv2.cvtColor(cv2.resize(center_crop, IMAGE_SIZE), cv2.COLOR_BGR2RGB).astype(np.float32)
        views.append(center_rgb)
        weights.append(0.25)

        # Quadrant SAHI views only for larger high-res uploads (>= 320px shortest side)
        if min(h, w) >= 320:
            tw = min(w, max(SAHI_SLICE_SIZE, int(w * 0.60)))
            th = min(h, max(SAHI_SLICE_SIZE, int(h * 0.60)))
            tiles: List[np.ndarray] = []
            for y0 in (0, max(0, h - th)):
                for x0 in (0, max(0, w - tw)):
                    patch = img_bgr[y0:y0 + th, x0:x0 + tw]
                    patch_rgb = cv2.cvtColor(cv2.resize(patch, IMAGE_SIZE), cv2.COLOR_BGR2RGB).astype(np.float32)
                    tiles.append(patch_rgb)
            per_tile_w = 0.15 / len(tiles)
            views.extend(tiles)
            weights.extend([per_tile_w] * len(tiles))

        w_arr = np.array(weights, dtype=np.float32)
        w_arr /= float(w_arr.sum())
        return np.array(views, dtype=np.float32), w_arr

    def predict_single_image(self, img_path: str) -> Dict[str, Any]:
        """Runs multi-scale TTA + SAHI inference on a single image file."""
        if not self.is_ready:
            raise RuntimeError("Vision AI model is not loaded.")

        if not os.path.exists(img_path):
            raise FileNotFoundError(f"Image not found at {img_path}")

        img = cv2.imread(img_path)
        if img is None:
            raise ValueError(f"Failed to decode image from {img_path}")

        batch, view_weights = self._extract_sahi_views(img)
        preds = self._model.predict(batch, verbose=0)
        mean_probs = np.sum(preds * view_weights[:, None], axis=0)

        probs_dict = {
            self._classes[i]: round(float(mean_probs[i]) * 100, 2)
            for i in range(len(self._classes))
        }

        best_idx = int(np.argmax(mean_probs))
        primary_class = self._classes[best_idx]
        confidence_pct = round(float(mean_probs[best_idx]) * 100, 1)

        return {
            "primary_condition": primary_class,
            "confidence_percent": confidence_pct,
            "probabilities": probs_dict,
            "num_patches": len(batch),
        }

    def predict_multi_images(self, img_paths: List[str]) -> Dict[str, Any]:
        """
        Ensemble inference across 1 to 5 uploaded images.
        Combines diagnostic angles to produce robust consensus.
        """
        if not img_paths:
            raise ValueError("No images provided for Vision AI.")

        all_probs_list = []
        total_patches = 0

        for path in img_paths:
            res = self.predict_single_image(path)
            all_probs_list.append(res["probabilities"])
            total_patches += res["num_patches"]

        # Average probability across all images
        avg_probs = {}
        for cls in self._classes:
            vals = [p.get(cls, 0.0) for p in all_probs_list]
            avg_probs[cls] = round(float(np.mean(vals)), 2)

        best_condition = max(avg_probs, key=avg_probs.get)
        confidence_percent = avg_probs[best_condition]

        # Determine severity rating
        severity = self._compute_severity(best_condition, confidence_percent)

        is_low_conf = confidence_percent < (LOW_CONFIDENCE_THRESHOLD * 100)

        return {
            "primary_condition": best_condition,
            "condition_display_name": DISPLAY_NAMES.get(
                best_condition, best_condition.replace("_", " ").title()
            ),
            "confidence_percent": confidence_percent,
            "severity": severity,
            "is_low_confidence": is_low_conf,
            "all_probabilities": avg_probs,
            "image_count": len(img_paths),
            "patch_count": total_patches,
        }

    def _compute_severity(self, condition: str, confidence: float) -> str:
        if condition in ("healthy_leaf", "non_crop"):
            return "None"
        critical_set = {
            "rice_blast", "late_blight", "citrus_greening", "esca_black_measles",
            "tungro_viral", "bacterial_blight", "armyworm", "fusarium_wilt",
            "black_sigatoka", "phytophthora_blight_rot", "red_rot_stalk_rot", "sclerotinia_stem_rot",
        }
        high_mod_set = {
            "stem_borer", "yellow_mosaic", "leaf_curl_virus", "early_blight", "anthracnose",
            "black_rot", "sheath_blight", "downy_mildew", "alternaria_blight", "ascochyta_blight",
            "coffee_leaf_rust", "citrus_canker", "bollworm_pod_borer", "brown_fruit_rot",
            "botrytis_gray_mold", "purple_blotch_blight", "smut_bunt", "peach_leaf_curl", "clubroot_crown_gall",
        }
        if condition in critical_set:
            return "Critical" if confidence >= 70.0 else "High"
        if condition in high_mod_set:
            return "High" if confidence >= 65.0 else "Moderate"
        if condition in (
            "aphids", "spider_mites", "grasshopper_locust", "leaf_beetle", "slug_snail_pest",
            "leaf_rust", "powdery_mildew", "white_rust", "whitefly_vector", "thrips_pest",
            "planthopper_leafhopper", "mealybug_scale", "leaf_miner_pest", "nitrogen_deficiency", "sooty_mold",
        ):
            return "High" if confidence >= 80.0 else ("Moderate" if confidence >= 55.0 else "Low")
        return "Moderate" if confidence >= 55.0 else "Low"

# Singleton accessor
vision_ai_service = VisionAIService()
