import os
import json
import logging
from typing import List, Dict, Any, Tuple, Optional
import numpy as np
import cv2
import tensorflow as tf

from app.config import (
    MODEL_V4_PT_PATH,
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
    _pt_model = None
    _pt_device = None
    _pt_img_size: int = 256
    _pt_temperature: float = 1.0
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
                logger.info(f"Loaded class names from {MODEL_CLASSES_PATH}: {len(self._classes)} classes")
            except Exception as e:
                logger.warning(f"Error loading {MODEL_CLASSES_PATH}: {e}. Using defaults.")
                self._classes = DEFAULT_CLASS_NAMES
        else:
            self._classes = DEFAULT_CLASS_NAMES

        self._pt_model = None
        self._model = None

        # Prefer upgraded PyTorch v4 model (92.91%+ test accuracy) when available
        if MODEL_V4_PT_PATH.exists():
            try:
                import torch
                import timm
                device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
                ckpt = torch.load(str(MODEL_V4_PT_PATH), map_location=device, weights_only=False)
                pt_classes = ckpt.get("classes") or self._classes
                backbone = ckpt.get("backbone", "tf_efficientnetv2_s.in21k_ft_in1k")
                self._pt_img_size = int(ckpt.get("img_size", 256))
                self._pt_temperature = float(ckpt.get("temperature", 1.0))
                net = timm.create_model(backbone, pretrained=False, num_classes=len(pt_classes)).to(device)
                net.load_state_dict(ckpt["model"])
                net.eval()
                self._pt_model = net
                self._pt_device = device
                self._classes = list(pt_classes)
                logger.info(f"Loaded Vision AI PyTorch model from {MODEL_V4_PT_PATH} on {device} ({len(self._classes)} classes, img={self._pt_img_size}, T={self._pt_temperature:.4f})")
                return
            except Exception as e:
                logger.warning(f"Failed loading PyTorch v4 model ({e}); falling back to Keras.")

        # Fallback: load Keras model
        if MODEL_PATH.exists():
            try:
                self._model = tf.keras.models.load_model(str(MODEL_PATH))
                logger.info(f"Successfully loaded Vision AI Keras model from {MODEL_PATH}")
            except Exception as e:
                logger.error(f"Failed to load Vision AI model from {MODEL_PATH}: {e}")
                self._model = None
        else:
            logger.error(f"Vision AI model not found at {MODEL_PATH}")
            self._model = None

    @property
    def is_ready(self) -> bool:
        return (self._pt_model is not None) or (self._model is not None)

    @property
    def class_names(self) -> List[str]:
        return self._classes

    def reload_resources(self):
        """Hot-reloads classes & model from disk after training updates."""
        self._load_resources()

    def _extract_sahi_views(self, img_bgr: np.ndarray) -> Tuple[np.ndarray, np.ndarray]:
        """Builds weighted multi-scale TTA + center-focused SAHI views at native model resolution."""
        h, w, _ = img_bgr.shape
        target_sz = (self._pt_img_size, self._pt_img_size) if self._pt_model is not None else IMAGE_SIZE
        slice_min = self._pt_img_size if self._pt_model is not None else SAHI_SLICE_SIZE
        rgb_full = cv2.cvtColor(cv2.resize(img_bgr, target_sz), cv2.COLOR_BGR2RGB).astype(np.float32)

        views: List[np.ndarray] = [
            rgb_full,
            np.ascontiguousarray(rgb_full[:, ::-1, :]),
        ]
        weights: List[float] = [0.45, 0.15]

        # Center 75% optical crop focuses on leaf lesions/insects over background bokeh
        cw, ch = max(48, int(w * 0.75)), max(48, int(h * 0.75))
        cx0, cy0 = max(0, (w - cw) // 2), max(0, (h - ch) // 2)
        center_crop = img_bgr[cy0:cy0 + ch, cx0:cx0 + cw]
        center_rgb = cv2.cvtColor(cv2.resize(center_crop, target_sz), cv2.COLOR_BGR2RGB).astype(np.float32)
        views.append(center_rgb)
        weights.append(0.25)

        # Quadrant SAHI views only for larger high-res uploads (>= 320px shortest side)
        if min(h, w) >= 320:
            tw = min(w, max(slice_min, int(w * 0.60)))
            th = min(h, max(slice_min, int(h * 0.60)))
            tiles: List[np.ndarray] = []
            for y0 in (0, max(0, h - th)):
                for x0 in (0, max(0, w - tw)):
                    patch = img_bgr[y0:y0 + th, x0:x0 + tw]
                    patch_rgb = cv2.cvtColor(cv2.resize(patch, target_sz), cv2.COLOR_BGR2RGB).astype(np.float32)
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

        quality_warnings = self._assess_image_quality(img)
        leaf_lesion_pct = self._estimate_leaf_lesion_pct(img)
        ood_energy = None

        batch, view_weights = self._extract_sahi_views(img)
        if self._pt_model is not None:
            import torch
            sz = self._pt_img_size
            # Resize SAHI/TTA RGB patches [0..255] to v4 model input size & ImageNet normalize
            t = torch.from_numpy(batch).permute(0, 3, 1, 2).float() / 255.0
            if t.shape[-1] != sz or t.shape[-2] != sz:
                t = torch.nn.functional.interpolate(t, size=(sz, sz), mode="bilinear", align_corners=False)
            mean = torch.tensor([0.485, 0.456, 0.406]).view(1, 3, 1, 1)
            std = torch.tensor([0.229, 0.224, 0.225]).view(1, 3, 1, 1)
            t = ((t - mean) / std).to(self._pt_device)
            with torch.no_grad():
                if self._pt_device.type == "cuda":
                    with torch.amp.autocast("cuda"):
                        logits = self._pt_model(t)
                else:
                    logits = self._pt_model(t)
                temp = max(0.2, float(self._pt_temperature))
                scaled_logits = logits.float() / temp
                w_t = torch.tensor(view_weights, device=scaled_logits.device, dtype=torch.float32)
                ood_energy = float((-temp * torch.logsumexp(scaled_logits, dim=-1) * w_t).sum().item())
                preds = torch.softmax(scaled_logits, dim=1).cpu().numpy()
        else:
            preds = self._model.predict(batch, verbose=0)
        mean_probs = np.sum(preds * view_weights[:, None], axis=0)

        probs_dict = {
            self._classes[i]: round(float(mean_probs[i]) * 100, 2)
            for i in range(len(self._classes))
        }

        best_idx = int(np.argmax(mean_probs))
        primary_class = self._classes[best_idx]
        confidence_pct = round(float(mean_probs[best_idx]) * 100, 1)
        is_ood_suspect = (primary_class == "non_crop") or (ood_energy is not None and ood_energy > -4.2)

        return {
            "primary_condition": primary_class,
            "confidence_percent": confidence_pct,
            "probabilities": probs_dict,
            "num_patches": len(batch),
            "quality_warnings": quality_warnings,
            "leaf_lesion_pct": leaf_lesion_pct,
            "ood_energy": round(ood_energy, 3) if ood_energy is not None else None,
            "is_ood_suspect": is_ood_suspect,
        }

    def _assess_image_quality(self, img_bgr: np.ndarray) -> List[str]:
        """Checks resolution, focus blur, and exposure extremes before diagnosis."""
        h, w = img_bgr.shape[:2]
        gray = cv2.cvtColor(img_bgr, cv2.COLOR_BGR2GRAY)
        blur_var = float(cv2.Laplacian(gray, cv2.CV_32F).var())
        mean_luma = float(np.mean(gray))
        warnings: List[str] = []
        if min(h, w) < 160:
            warnings.append("low_resolution")
        if blur_var < 35.0:
            warnings.append("motion_blur_or_out_of_focus")
        if mean_luma < 35.0:
            warnings.append("underexposed_dark")
        elif mean_luma > 225.0:
            warnings.append("overexposed_glare")
        return warnings

    def _estimate_leaf_lesion_pct(self, img_bgr: np.ndarray) -> Optional[float]:
        """Estimates visible chlorotic/necrotic/fungal lesion area (%) within foliar pixels."""
        h, w = img_bgr.shape[:2]
        y0, y1 = int(h * 0.10), max(int(h * 0.90), int(h * 0.10) + 1)
        x0, x1 = int(w * 0.10), max(int(w * 0.90), int(w * 0.10) + 1)
        roi = cv2.resize(img_bgr[y0:y1, x0:x1], (160, 160))
        hsv = cv2.cvtColor(roi, cv2.COLOR_BGR2HSV)
        hue, sat, val = hsv[:, :, 0], hsv[:, :, 1], hsv[:, :, 2]

        healthy_green = (hue >= 34) & (hue <= 90) & (sat >= 30) & (val >= 35)
        damaged_tissue = (
            ((hue < 34) & (sat >= 28) & (val >= 28))
            | ((hue >= 145) & (sat >= 25) & (val >= 25))
        )
        plant_pixels = int(np.sum(healthy_green | damaged_tissue))
        if plant_pixels < 300:
            return None
        return round(float(np.sum(damaged_tissue)) * 100.0 / float(plant_pixels), 1)

    def predict_multi_images(self, img_paths: List[str]) -> Dict[str, Any]:
        """
        Ensemble inference across 1 to 5 uploaded images.
        Combines diagnostic angles to produce robust consensus.
        """
        if not img_paths:
            raise ValueError("No images provided for Vision AI.")

        all_probs_list = []
        total_patches = 0
        quality_warnings: List[str] = []
        lesion_pcts: List[float] = []
        energies: List[float] = []
        ood_flags: List[bool] = []

        for path in img_paths:
            res = self.predict_single_image(path)
            all_probs_list.append(res["probabilities"])
            total_patches += res["num_patches"]
            for qw in res.get("quality_warnings") or []:
                if qw not in quality_warnings:
                    quality_warnings.append(qw)
            if res.get("leaf_lesion_pct") is not None:
                lesion_pcts.append(float(res["leaf_lesion_pct"]))
            if res.get("ood_energy") is not None:
                energies.append(float(res["ood_energy"]))
            ood_flags.append(bool(res.get("is_ood_suspect")))

        # Average probability across all images
        avg_probs = {}
        for cls in self._classes:
            vals = [p.get(cls, 0.0) for p in all_probs_list]
            avg_probs[cls] = round(float(np.mean(vals)), 2)

        ranked = sorted(avg_probs.items(), key=lambda kv: kv[1], reverse=True)
        best_condition, confidence_percent = ranked[0]
        second_conf = ranked[1][1] if len(ranked) > 1 else 0.0
        top2_margin = round(float(confidence_percent - second_conf), 2)
        top_candidates = [
            {
                "condition": c,
                "display_name": DISPLAY_NAMES.get(c, c.replace("_", " ").title()),
                "confidence_percent": round(float(v), 2),
            }
            for c, v in ranked[:3]
        ]

        leaf_lesion_pct = round(float(np.mean(lesion_pcts)), 1) if lesion_pcts else None
        mean_energy = round(float(np.mean(energies)), 3) if energies else None
        is_ood_suspect = (best_condition == "non_crop") or any(ood_flags) or (mean_energy is not None and mean_energy > -4.2)

        # Determine severity rating decoupled from classification confidence via leaf lesion %
        severity = self._compute_severity(best_condition, confidence_percent, leaf_lesion_pct)

        is_low_conf = (confidence_percent < (LOW_CONFIDENCE_THRESHOLD * 100)) or is_ood_suspect or (best_condition == "non_crop")
        needs_differential = (not is_ood_suspect) and (best_condition != "healthy_leaf") and ((confidence_percent < 80.0) or (top2_margin < 20.0))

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
            "quality_warnings": quality_warnings,
            "is_ood_suspect": is_ood_suspect,
            "ood_energy": mean_energy,
            "leaf_lesion_pct": leaf_lesion_pct,
            "top_candidates": top_candidates,
            "top2_margin": top2_margin,
            "needs_differential": needs_differential,
        }

    def _compute_severity(self, condition: str, confidence: float, leaf_lesion_pct: Optional[float] = None) -> str:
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
        if leaf_lesion_pct is not None:
            if condition in critical_set:
                if leaf_lesion_pct >= 25.0:
                    return "Critical"
                if leaf_lesion_pct >= 8.0:
                    return "High"
                return "Moderate"
            if condition in high_mod_set:
                if leaf_lesion_pct >= 45.0:
                    return "Critical"
                if leaf_lesion_pct >= 20.0:
                    return "High"
                if leaf_lesion_pct >= 5.0:
                    return "Moderate"
                return "Low"
            if leaf_lesion_pct >= 40.0:
                return "High"
            if leaf_lesion_pct >= 12.0:
                return "Moderate"
            return "Low"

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
