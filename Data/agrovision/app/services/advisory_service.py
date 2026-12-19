import logging
from typing import Dict, Any, Optional
import pandas as pd

from app.config import (
    AGROCHEMICALS_PATH,
    FERTILISER_PATH,
    CROP_DISEASE_PATH,
)

logger = logging.getLogger("agrovision.advisory")

class AIAdvisoryEngine:
    def __init__(self):
        self.agro_df = None
        self.fertiliser_df = None
        self.disease_df = None
        self._load_databases()

    def _load_databases(self):
        if AGROCHEMICALS_PATH.exists():
            try:
                self.agro_df = pd.read_excel(AGROCHEMICALS_PATH)
                logger.info(f"Loaded {len(self.agro_df)} agrochemicals master entries.")
            except Exception as e:
                logger.warning(f"Error loading agrochemicals: {e}")

        if FERTILISER_PATH.exists():
            try:
                self.fertiliser_df = pd.read_excel(FERTILISER_PATH)
                logger.info(f"Loaded {len(self.fertiliser_df)} fertiliser schedule entries.")
            except Exception as e:
                logger.warning(f"Error loading fertilisers: {e}")

        if CROP_DISEASE_PATH.exists():
            try:
                self.disease_df = pd.read_excel(CROP_DISEASE_PATH)
                logger.info(f"Loaded {len(self.disease_df)} crop disease records.")
            except Exception as e:
                logger.warning(f"Error loading crop disease data: {e}")

    def generate_advisory(
        self,
        condition: str,
        crop_name: str,
        crop_stage: str,
        risk_level: str,
        weather: Dict[str, Any],
        is_low_confidence: bool = False,
        language: str = "en",
    ) -> Dict[str, Any]:
        """
        Generates comprehensive, actionable, verified agronomic advisory.
        """
        lang = language.lower() if language else "en"
        can_spray = weather.get("can_spray", True)
        spray_window = weather.get(
            "spray_window", "Spray during calm morning hours (7 AM - 10 AM) or late afternoon."
        )

        # 1. Non-crop / Healthy Leaf Fast Paths
        if condition == "non_crop":
            non_crop_text = (
                "Non-agricultural object or background detected. Re-capture a clear close-up photograph "
                "of the symptomatic crop leaf, stem, or pest against natural field lighting."
            )
            audio_by_lang = {
                "en": "Non-crop specimen detected. No agrochemical spray needed. Please take a clear close-up photo of the affected leaf or pest.",
                "hi": "गैर-कृषि वस्तु पहचानी गई है। किसी छिड़काव की आवश्यकता नहीं है। कृपया प्रभावित पत्ती या कीट की स्पष्ट नजदीकी तस्वीर लें।",
                "pa": "ਗੈਰ-ਖੇਤੀ ਵਸਤੂ ਪਛਾਣੀ ਗਈ ਹੈ। ਕਿਸੇ ਛਿੜਕਾਅ ਦੀ ਲੋੜ ਨਹੀਂ ਹੈ। ਕਿਰਪਾ ਕਰਕੇ ਪ੍ਰਭਾਵਿਤ ਪੱਤੇ ਜਾਂ ਕੀੜੇ ਦੀ ਸਾਫ਼ ਨੇੜਲੀ ਫੋਟੋ ਲਓ।",
                "ta": "பயிர் அல்லாத பொருள் கண்டறியப்பட்டது. பாதிக்கப்பட்ட இலையின் தெளிவான புகைப்படத்தை எடுக்கவும்.",
                "te": "పంట కాని చిత్రం గుర్తించబడింది. దయచేసి ఆకు లేదా పురుగు యొక్క స్పష్టమైన ఫోటో తీయండి.",
                "kn": "ಬೆಳೆಯಲ್ಲದ ವಸ್ತು ಕಂಡುಬಂದಿದೆ. ದಯವಿಟ್ಟು ಎಲೆ ಅಥವಾ ಕೀಟದ ಸ್ಪಷ್ಟ ಚಿತ್ರವನ್ನು ತೆಗೆಯಿರಿ.",
                "mr": "बिगर-शेती वस्तू आढळली आहे. कृपया बाधित पानाचा किंवा किडीचा स्पष्ट जवळून फोटो घ्या.",
            }
            return {
                "immediate_action": non_crop_text,
                "organic_treatment": "Hold camera 15-25 cm from the symptomatic plant part under clear daylight.",
                "chemical_treatment": "No agrochemical action required for non-crop specimen.",
                "dosage_and_application": "N/A",
                "ipm_recommendations": "Ensure at least 60% of the frame contains crop foliage, stem lesions, or the target insect.",
                "spray_timing_window": "Not applicable until valid crop diagnosis.",
                "harvest_safety_interval_days": 0,
                "monitoring_guide": "Re-scan leaf canopy and avoid blank walls, fingers, or indoor objects.",
                "audio_readout_text": audio_by_lang.get(lang, audio_by_lang["en"]),
                "audio_readout_by_lang": audio_by_lang,
            }

        if condition == "healthy_leaf":
            fert_rec = self._get_fertiliser_recommendation(crop_name, crop_stage)
            immediate = "Your crop canopy appears healthy with no visible pest or disease damage."
            organic = "Maintain preventive foliar spray of Neem oil (1500 ppm @ 3 ml/L) every 15 days as protective barrier."
            chemical = "No pesticide or fungicide needed at this time."
            dosage = "N/A - Protect beneficial insects (bees, ladybirds, spiders)."
            ipm = "Set up yellow sticky traps (4-5 per acre) for early warning surveillance of airborne sucking pests."
            monitoring = "Inspect leaf undersides and stem nodes twice a week."
            phi = 0
            audio_by_lang = {
                "en": f"Great news! Your {crop_name} crop is healthy with no active pest or disease detected. Maintain balanced irrigation and monitor leaf undersides weekly.",
                "hi": f"शुभ समाचार! आपकी {crop_name} की फसल पूरी तरह स्वस्थ है। किसी कीटनाशक की आवश्यकता नहीं है। संतुलित सिंचाई और पोषण बनाए रखें।",
                "ta": f"நல்ல செய்தி! உங்கள் {crop_name} பயிர் ஆரோக்கியமாக உள்ளது. பூச்சிக்கொல்லி மருந்து தேவையில்லை. சீரான பாசனம் செய்யவும்.",
                "te": f"శుభవార్త! మీ {crop_name} పంట ఆరోగ్యంగా ఉంది. ఎలాంటి పురుగుమందు అవసరం లేదు. సకాలంలో నీటి యాజమాన్యం చేయండి.",
                "kn": f"ಶುಭ ಸುದ್ದಿ! ನಿಮ್ಮ {crop_name} ಬೆಳೆ ಆರೋಗ್ಯಕರವಾಗಿದೆ. ಯಾವುದೇ ಕೀಟನಾಶಕದ ಅಗತ್ಯವಿಲ್ಲ. ಸಮತೋಲಿತ ನೀರಾವರಿ ನಿರ್ವಹಿಸಿ.",
                "mr": f"आनंदाची बातमी! तुमचे {crop_name} पीक पूर्णपणे निरोगी आहे. कोणत्याही कीटकनाशकाची गरज नाही. योग्य पाणी व्यवस्थापन ठेवा.",
                "pa": f"ਵਧੀਆ ਖ਼ਬਰ! ਤੁਹਾਡੀ {crop_name} ਦੀ ਫ਼ਸਲ ਪੂਰੀ ਤਰ੍ਹਾਂ ਤੰਦਰੁਸਤ ਹੈ। ਕਿਸੇ ਕੀਟਨਾਸ਼ਕ ਦੀ ਲੋੜ ਨਹੀਂ ਹੈ। ਸੰਤੁਲਿਤ ਸਿੰਚਾਈ ਅਤੇ ਨਿਗਰਾਨੀ ਰੱਖੋ।",
            }
            audio_text = audio_by_lang.get(lang, audio_by_lang["en"])

            return {
                "immediate_action": immediate,
                "organic_treatment": organic,
                "chemical_treatment": chemical,
                "dosage_and_application": dosage,
                "ipm_recommendations": ipm,
                "spray_timing_window": spray_window,
                "harvest_safety_interval_days": phi,
                "monitoring_guide": monitoring,
                "audio_readout_text": audio_text,
                "audio_readout_by_lang": audio_by_lang,
            }

        # 2. Match Target Pest/Pathogen from Excel Database + Comprehensive 54-Class Clinical Protocols
        query_aliases = {
            "alternaria_blight": "alternaria",
            "anthracnose": "anthracnose",
            "aphids": "aphid",
            "apple_scab": "scab",
            "armyworm": "spodoptera",
            "ascochyta_blight": "ascochyta",
            "bacterial_blight": "bacterial blight",
            "black_rot": "black rot",
            "black_sigatoka": "sigatoka",
            "blister_gray_blight": "blister blight",
            "bollworm_pod_borer": "bollworm",
            "botrytis_gray_mold": "botrytis",
            "brown_fruit_rot": "brown rot",
            "citrus_canker": "canker",
            "citrus_greening": "greening",
            "clubroot_crown_gall": "clubroot",
            "coffee_leaf_rust": "coffee leaf rust",
            "downy_mildew": "downy mildew",
            "early_blight": "early blight",
            "esca_black_measles": "esca",
            "fusarium_wilt": "wilt",
            "grasshopper_locust": "grasshopper",
            "late_blight": "late blight",
            "leaf_beetle": "beetle",
            "leaf_curl_virus": "leaf curl",
            "leaf_miner_pest": "leaf miner",
            "leaf_mold": "leaf mold",
            "leaf_rust": "rust",
            "leaf_scorch": "leaf scald",
            "leaf_spot": "leaf spot",
            "mealybug_scale": "mealybug",
            "mosaic_virus": "mosaic",
            "nitrogen_deficiency": "nitrogen",
            "peach_leaf_curl": "leaf curl",
            "phytophthora_blight_rot": "phytophthora",
            "planthopper_leafhopper": "hopper",
            "powdery_mildew": "powdery mildew",
            "purple_blotch_blight": "purple blotch",
            "red_rot_stalk_rot": "red rot",
            "rice_blast": "blast",
            "sclerotinia_stem_rot": "sclerotinia",
            "sheath_blight": "sheath blight",
            "slug_snail_pest": "snail",
            "smut_bunt": "smut",
            "sooty_mold": "sooty mold",
            "spider_mites": "mite",
            "stem_borer": "stem borer",
            "thrips_pest": "thrips",
            "tungro_viral": "tungro",
            "white_rust": "white rust",
            "whitefly_vector": "whitefly",
            "yellow_mosaic": "yellow mosaic",
        }
        query_key = query_aliases.get(condition, condition.replace("_", " "))

        match = None
        if self.agro_df is not None and not self.agro_df.empty:
            sub = self.agro_df[
                self.agro_df["Target Pest / Disease / Weed"]
                .astype(str)
                .str.lower()
                .str.contains(query_key, regex=False)
            ]
            if not sub.empty:
                crop_sub = sub[
                    sub["Primary Target Crops"]
                    .astype(str)
                    .str.lower()
                    .str.contains(crop_name.lower(), regex=False)
                ]
                match = crop_sub.iloc[0] if not crop_sub.empty else sub.iloc[0]

        clinical_table = {
            "alternaria_blight": ("Mancozeb 75% WP or Iprodione + Carbendazim", "2.0 g/L Mancozeb in 500 L water/ha at initial concentric lesions", "Trichoderma harzianum @ 5 g/L or Neem oil 1500 ppm @ 5 ml/L foliar shield", 14, "Dark concentric target-board Alternaria lesions on {crop}. Remove badly spotted lower leaves before spraying protectant.", "Use hot-water / fungicide treated seed; ensure balanced potash & avoid tight row shading.", "Examine middle-canopy foliage every 4 days after fog/dew for new black-ring spots."),
            "anthracnose": ("Carbendazim 50% WP or Azoxystrobin 23% SC", "1.0 g/L WP or 1.0 ml/L SC in 500 L water/ha", "Copper Oxychloride 50% WP @ 2.5 g/L + prune infected twigs", 14, "Sunken dark necrotic lesions spotted on {crop}; spray protective fungicide across canopy & developing fruit.", "Collect fallen infected leaves/fruits; ensure good canopy airflow and pruning.", "Inspect fruit panicles and young foliage every 4 days for expanding black rings."),
            "aphids": ("Imidacloprid 17.8% SL or Thiamethoxam 25% WG", "0.5 ml/L (100 ml/ha) or 0.3 g/L", "Neem Oil 1500 ppm @ 5 ml/L or release Coccinellid ladybird beetles", 14, "Sap-sucking aphid colonies detected on {crop}. Direct spray onto shoot tips and leaf undersides.", "Conserve ladybird beetles/lacewings; place yellow sticky traps (6-8/acre) on bunds.", "Inspect leaf undersides and shoot tips after 72 hours for honeydew/sooty mold."),
            "apple_scab": ("Captan 50% WP or Dodine 65% WP", "2.0 g/L Captan or 0.75 g/L Dodine at green-tip/petal fall", "Wettable Sulphur 80% WP @ 2.5 g/L + urea post-harvest leaf dip", 14, "Olive-brown velvety scab lesions detected on {crop}. Apply protective fungicide before rain events.", "Rake and shred fallen autumn leaves; prune dense interior branches for rapid drying.", "Monitor emerging rosette leaves every 48 hours following spring rainfall."),
            "armyworm": ("Chlorantraniliprole 18.5% SC or Spinetoram 11.7% SC", "0.4 ml/L (150-200 ml/ha) directed into plant whorls", "Bacillus thuringiensis (Bt) @ 2 g/L or dry sand + neem cake in whorls", 14, "URGENT: Lepidopteran caterpillars (Armyworm/Cutworm) defoliate rapidly in {stage}. Spray directly into whorls/pods.", "Install pheromone traps @ 5/acre and erect bird perches (10-15/acre).", "Scout 20 random plants across 5 spots in 48 hours for fresh frass and windowing holes."),
            "ascochyta_blight": ("Chlorothalonil 75% WP or Azoxystrobin + Difenoconazole", "2.0 g/L Chlorothalonil or 1.0 ml/L Azoxystrobin mix in 400 L water/ha", "Seed dressing with Trichoderma viride @ 4 g/kg + foliar Pseudomonas spray", 14, "Pale concentric spots studded with dark pycnidia on {crop} foliage/stems. Spray before cool rainy fronts.", "Use certified clean seed; avoid planting next to previous season chickpea/lentil stubble.", "Check lower stipules and young stems after rain showers for girdling lesions."),
            "bacterial_blight": ("Copper Oxychloride 50% WP + Streptocycline (90:10)", "Copper Oxychloride 2.5 g/L + Streptocycline 0.1 g/L", "Pseudomonas fluorescens @ 10 g/L foliar spray; drain standing excess water", 15, "Water-soaked bacterial lesions advancing along leaf veins on {crop}. Halt nitrogen top-dressing immediately.", "Avoid clipping seedling leaf tips; balance potash; disinfect pruning tools cleanly.", "Check field margin strips in 3 days to verify halting of lesion advance."),
            "black_rot": ("Mancozeb 75% WP or Captan 50% WP", "2.5 g/L in 500 L water/ha (cover fruit clusters and foliage)", "Copper Hydroxide 77% WP @ 2.0 g/L + sanitize mummified berries/twigs", 14, "Dark circular frog-eye spots / black rot mummies detected on {crop}. Remove infected berries and apply protectant.", "Remove cankers and mummified fruit before winter pruning; maintain weed-free rows.", "Re-check fruit clusters and lower canes 4 days post-spray."),
            "black_sigatoka": ("Propiconazole 25% EC or Azoxystrobin 23% SC", "1.0 ml/L + mineral spray oil @ 5 ml/L alternating systemic classes", "Remove severely tattered lower leaves + Bacillus subtilis @ 5 g/L", 14, "Dark reddish-brown longitudinal leaf streaks of Black Sigatoka on {crop}. De-leaf scorched blades before systemic spray.", "Ensure wide sucker spacing and crisp trench drainage to speed morning leaf drying.", "Audit newly unfurled cigar leaves every 5 days for early speckling."),
            "blister_gray_blight": ("Hexaconazole 5% EC or Copper Oxychloride 50% WP", "1.5 ml/L Hexaconazole or 2.5 g/L Copper Oxychloride across plucking table", "Trichoderma bio-protectant spray + light shade pruning", 7, "Translucent sunken blister/gray blight spots on tender shoots of {crop}. Pluck affected shoots and spray protectant.", "Maintain shade-tree regulation (40% dappled light) to curb leaf wetness duration.", "Inspect newly emerging buds and fish-leaf shoots after 5 days."),
            "bollworm_pod_borer": ("Emamectin Benzoate 5% SG or Indoxacarb 14.5% SC", "0.4 g/L Emamectin or 1.0 ml/L Indoxacarb targeting squares/pods", "HaNPV / SlNPV viral bio-spray (250 LE/ha) + pheromone traps @ 5/acre", 14, "CRITICAL POD/FRUIT THREAT: Bollworm / pod borer larvae detected on {crop}. Target evening buds, bolls, and pods cleanly.", "Plant marigold/castor trap border rows and install 10 bird perches per acre.", "Check 25 fruiting bodies/pods after 72 hours for stopped entry holes."),
            "botrytis_gray_mold": ("Iprodione 50% WP or Fenhexamid / Azoxystrobin", "2.0 g/L in dry daytime air targeting flower clusters and berries", "Trichoderma harzianum bio-fungicide @ 5 g/L; prune dense leaves cleanly", 7, "Fuzzy gray Botrytis sporulation on flowers/fruit of {crop}. Remove rotting berries carefully without shaking spores.", "Water strictly via drip in morning hours; avoid flower wetness at dusk.", "Inspect shaded fruit trusses every 48 hours during cool misty weather."),
            "brown_fruit_rot": ("Captan 50% WP or Tebuconazole 25.9% EC", "2.0 g/L Captan or 1.0 ml/L Tebuconazole at pre-harvest/fruit stage", "Wettable Sulphur @ 2.5 g/L + collect and bury all fallen/mummified fruits", 14, "Soft expanding brown fruit rot / Koleroga on {crop}. Pick off decaying nuts/fruits cleanly before spray.", "Maintain orchard floor sanitation and improve canopy sunlight penetration.", "Check mature fruit clusters every 3 days ahead of monsoon or rain showers."),
            "citrus_canker": ("Copper Hydroxide 77% WP + Streptocycline", "Copper Hydroxide 2.0 g/L + Streptocycline 0.1 g/L at new flush", "Pseudomonas fluorescens @ 10 g/L + Neem oil 1500 ppm against leafminer wounds", 15, "Corked crater-like citrus canker lesions with yellow halos on {crop}. Prune cankered twigs cleanly and disinfect shears.", "Control citrus leafminer first so larval tunnels do not open bacterial entry.", "Inspect young vegetative flush after 7 days for fresh raised pustules."),
            "citrus_greening": ("Imidacloprid 17.8% SL or Thiamethoxam 25% WG (vector control)", "0.5 ml/L targeted foliar spray against Asian Citrus Psyllid", "Kaolin clay surround spray + Neem oil 1500 ppm @ 5 ml/L; zinc-boron foliar nutrition", 21, "ALERT: Blotchy yellow mottling symptomatic of Huanglongbing (HLB) on {crop}. Control psyllid vector immediately and confirm via KVK.", "Deploy yellow sticky traps; strictly plant certified pathogen-free nursery budwood; rogue severely stunted trees.", "Scout flush shoots weekly for psyllid nymphs and crooked yellow midribs."),
            "clubroot_crown_gall": ("Soil Lime Conditioning + Fluazinam drench (nursery)", "Raise soil pH to 7.2-7.4 with agricultural lime + rogue infected rootstocks", "Streptomyces / Agrobacterium radiobacter K84 bio-dip for clean transplants", 21, "Swollen root clubbing or woody crown galls detected on {crop}. Do not bury galled roots in compost piles.", "Rotate away from susceptible brassicas/stone-fruits for 4+ years; improve drainage.", "Inspect nursery seedling roots before field transplanting."),
            "coffee_leaf_rust": ("Copper Oxychloride 50% WP or Epoxyconazole / Triadimefon", "Copper Oxychloride 3.0 g/L (pre-monsoon) or Triadimefon 1.0 g/L", "Bordeaux mixture (0.5-1%) foliar spray across leaf undersides cleanly", 21, "Bright orange-yellow powdery Hemileia rust spots under {crop} leaves. Spray upward targeting lower leaf surfaces.", "Regulate overhead shade density and apply balanced potash after blossom showers.", "Monitor shade-heavy estate blocks monthly from pre-monsoon through winter."),
            "downy_mildew": ("Metalaxyl-M 4% + Mancozeb 64% WP or Cymoxanil + Mancozeb", "2.5 g/L sprayed thoroughly on both upper and lower leaf surfaces", "Potassium phosphonate / Copper Hydroxide @ 2.0 g/L preventive barrier", 10, "Angular yellow upper blotches with purplish-white downy tuft underneath on {crop}. Spray promptly ahead of cool dewy nights.", "Avoid overhead evening irrigation; increase vine/row spacing for morning dry-off.", "Check undersides of shaded lower leaves in 72 hours for sporulation arrest."),
            "early_blight": ("Mancozeb 75% WP or Azoxystrobin 23% SC", "2.5 g/L Mancozeb or 1.0 ml/L Azoxystrobin", "Trichoderma viride @ 5 g/L foliar spray + Neem leaf extract mulch", 10, "Concentric target-ring brown lesions on {crop}. Prune severely blighted lower leaves before fungicidal spray.", "Practice 3-year non-solanaceous crop rotation; stake plants and use drip instead of overhead sprinklers.", "Examine lower and middle canopy leaves in 4 days for new dark bullseye lesions."),
            "esca_black_measles": ("Thiophanate-methyl 70% WP (pruning wound sealant)", "2.0 g/L wound protectant paste on fresh pruning cuts", "Trichoderma atroviride bio-paste applied directly to pruning wounds", 21, "Tiger-stripe interveinal necrosis of Esca trunk complex detected on {crop}. Mark vines for remedial trunk surgery.", "Prune strictly during dry winter dormancy; disinfect shears between vines; protect large cuts immediately.", "Audit marked vines over the next 2 weeks for shoot dieback or berry spotting."),
            "fusarium_wilt": ("Carbendazim 50% WP soil drench + Potash boost", "2.0 g/L Carbendazim spot drench at root zone of neighboring healthy plants", "Trichoderma viride / harzianum (2.5 kg/ha in 100 kg FYM) root-zone drench", 21, "CRITICAL VASCULAR WILT: Flagging leaves and vascular browning detected on {crop}. Uproot wilted plants cleanly; drench adjacent root zones.", "Maintain soil organic carbon, solarize summer beds, and plant Fusarium-resistant rootstocks.", "Track adjacent plants in the affected row every 3 days for sudden midday drooping."),
            "grasshopper_locust": ("Chlorpyrifos 20% EC or Lambda-cyhalothrin 5% EC", "2.0 ml/L Chlorpyrifos or 1.0 ml/L Lambda-cyhalothrin along bunds & canopy", "Metarhizium acridum biopesticide or NSKE 5% perimeter barrier spray", 14, "Defoliating grasshoppers/locusts chewing ragged leaf margins on {crop}. Treat field borders in early morning.", "Deep plough bunds post-harvest to expose buried egg pods to sunlight and birds.", "Walk field borders at dawn tomorrow to assess hopping swarm density."),
            "late_blight": ("Cymoxanil 8% + Mancozeb 64% WP or Metalaxyl-M + Mancozeb", "2.5 g/L (1.25 kg/acre in 500 L water) before cool humid fronts", "Copper Hydroxide 77% WP @ 2.0 g/L preventive + destroy infected haulms", 10, "CRITICAL: Rapidly expanding water-soaked late blight lesions on {crop}. Spray immediately ahead of high humidity.", "Use certified healthy tubers/transplants; hill ridges well; destroy volunteer culled plants.", "Inspect damp low-lying field pockets daily when RH stays above 85%."),
            "leaf_beetle": ("Chlorantraniliprole 18.5% SC or Lambda-cyhalothrin 5% EC", "0.4 ml/L or 1.0 ml/L foliar spray targeting feeding adults & grubs", "Beauveria bassiana @ 5 g/L + Neem Oil 1500 ppm @ 5 ml/L", 14, "Shot-hole defoliation from leaf beetles/flea beetles/weevils on {crop}. Spray uniformly across new leaf flush.", "Hand-pick egg masses; clean bund weeds that shelter overwintering adults.", "Check newly unfurled upper leaves in 4 days for fresh feeding holes."),
            "leaf_curl_virus": ("Imidacloprid 17.8% SL or Diafenthiuron 50% WP (whitefly vector)", "0.5 ml/L Imidacloprid or 1.0 g/L Diafenthiuron to halt viral vector transmission", "Rogue curled virus plants early + Neem oil 5 ml/L + yellow sticky traps (10/acre)", 14, "VIRAL LEAF CURL ALERT on {crop}: Upward/downward puckered curling with vein swelling. Rogue early curled hills first, then spray vector.", "Grow 2-row maize/sorghum windbreaks; use virus-tolerant seedlings grown under insect-proof net.", "Count adult whiteflies on 15 tender leaves 72 hours post-spray."),
            "leaf_miner_pest": ("Abamectin 1.9% EC or Spinosad 45% SC (translaminar)", "0.5 ml/L Abamectin or 0.3 ml/L Spinosad targeting larvae inside serpentine mines", "NSKE 5% or Neem oil 1500 ppm @ 5 ml/L + conserve Diglyphus parasitoid wasps", 7, "Silvery serpentine feeding tunnels of Leaf Miner detected in {crop}. Use translaminar spray against feeding maggots.", "Remove heavily mined lower cotyledon leaves; hang yellow sticky cards at canopy height.", "Check upper new leaves in 5 days for fresh translucent mines."),
            "leaf_mold": ("Chlorothalonil 75% WP or Azoxystrobin + Difenoconazole", "2.0 g/L Chlorothalonil or 1.0 ml/L Azoxystrobin mix", "Potassium bicarbonate @ 3 g/L + improve greenhouse/canopy ventilation", 7, "Pale yellow upper blotches with olive velvety mold underneath on {crop}. Lower canopy humidity immediately.", "Increase plant spacing; prune lower sucker leaves; water early morning at root zone only.", "Inspect undersides of lower leaves in 3 days for fresh olive sporulation."),
            "leaf_rust": ("Propiconazole 25% EC or Tebuconazole 25.9% EC", "1.0 ml/L water (500 ml/ha in 500 L spray volume)", "Wettable Sulphur 80% WP @ 2.5 g/L + Trichoderma foliar bio-shield", 21, "Rust pustules erupting on {crop} foliage. Apply systemic triazole fungicide promptly to protect upper flag leaves.", "Avoid excess late nitrogen; cultivate rust-resistant varieties; destroy volunteer cereal hosts.", "Survey 25 upper canopy/flag leaves in 5 days to verify pustules are desiccating."),
            "leaf_scorch": ("Mancozeb 75% WP or Carbendazim + Mancozeb", "2.5 g/L foliar spray at early scorching lesions", "Copper Oxychloride 50% WP @ 2.5 g/L + remove heavily scorched lower blades", 14, "Purplish-brown scorching blotches / rice leaf scald detected on {crop}. Drain stagnant paddy water if flooded.", "Avoid overcrowding and excessive nitrogen; sanitize crop residues between seasons.", "Monitor leaf tips and water-margin leaves after 4 days."),
            "leaf_spot": ("Mancozeb 75% WP or Carbendazim 50% WP", "2.5 g/L Mancozeb or 1.0 g/L Carbendazim", "Bacillus subtilis @ 5 g/L or Neem kernel extract (5%)", 15, "Cercospora / Tikka / Brown Spot necrotic lesions on {crop}. Protect clean upper leaves immediately.", "Ensure balanced potassium nutrition (Brown Spot rises under K deficiency); rotate with non-hosts.", "Inspect lower-to-mid canopy leaves in 5 days for lesion halo expansion."),
            "mealybug_scale": ("Buprofezin 25% SC or Profenofos 50% EC + sticky ant band", "1.5 ml/L Buprofezin + 1 ml/L non-ionic surfactant to penetrate waxy coating", "Scrape waxy clusters + Verticillium lecanii @ 5 g/L or Cryptolaemus beetles", 14, "Waxy white mealybug / scale clusters colonizing stems & fruit stalks on {crop}. Band trunks with grease to block protective ants.", "Control attendant black ants and prune touching branches.", "Inspect bark crevices and fruit pedicels in 7 days for crawlers."),
            "mosaic_virus": ("Imidacloprid 17.8% SL or Acetamiprid 20% SP (vector control)", "0.5 ml/L Imidacloprid to suppress aphid/whitefly viral vectors", "Rogue and bury virus-infected plants; spray Neem oil @ 5 ml/L + skimmed milk 10%", 14, "Mottled light/dark green viral mosaic symptoms on {crop}. Uproot severely infected plants carefully; wash hands/tools.", "Do not smoke/handle tobacco before handling solanaceous crops; install barrier borders (maize/sorghum).", "Scout bordering healthy rows in 3 days for aphid/whitefly migration."),
            "nitrogen_deficiency": ("Foliar Urea (1-2%) or Nano-Urea + Balanced NPK", "2.0 g/L Nano-Urea or 10 g/L Urea foliar feed; verify soil NPK moisture", "Azotobacter / Rhizobium bio-fertilizer enrichment + Vermicompost top-dressing", 0, "Uniform yellowing of older lower leaves indicating Nitrogen/Nutrient deficiency on {crop}. NOT a fungal spray target — feed crop nutrition promptly.", "Split nitrogen doses cleanly across vegetative and tillering stages with adequate root moisture.", "Monitor new emerging leaves after 5 days for deep chlorophyll greening."),
            "peach_leaf_curl": ("Ziram / Chlorothalonil / Copper (dormant bud-swell protectant)", "Copper Oxychloride 3.0 g/L or Chlorothalonil 2.0 g/L at dormant bud swell", "Remove curled blistered leaves early + liquid kelp/zinc boost for new flush", 14, "Blistered crimson puckering of Taphrina Leaf Curl on {crop}. Pluck curled shoots cleanly; note chemical curative sprays don't reverse old curls—schedule dormant winter spray.", "Apply dormant protectant thoroughly before buds crack open next spring.", "Monitor emerging summer shoot flush and ensure adequate water during fruit swell."),
            "phytophthora_blight_rot": ("Metalaxyl-M + Mancozeb or Fosetyl-Al 80% WP drench", "2.5 g/L collar drench + foliar protectant; clear flooded basin immediately", "Trichoderma harzianum bio-drench @ 10 g/L + ridge earthing-up drainage", 14, "URGENT PHYTOPHTHORA ROT / QUICK WILT on {crop}: Blackened water-soaked stem/foot lesions. Open drainage trenches immediately!", "Raise planting beds above flood level; mulch soil so rain splash never carries spores onto stems.", "Inspect lower collar regions daily for 7 days following monsoon rains."),
            "planthopper_leafhopper": ("Pymetrozine 50% WG or Dinotefuran 20% SG", "0.6 g/L Pymetrozine or 0.4 g/L Dinotefuran aimed at culm base / leaf undersides", "Light traps + Neem oil 1500 ppm @ 5 ml/L; alternate wetting and drying drainage", 14, "Planthoppers / Jassids / Mirid bugs draining sap on {crop}. Aim nozzle down into lower stem base where BPH congregates (prevent hopperburn!).", "Drain paddy standing water for 3-4 days and avoid resurgent synthetic pyrethroids.", "Tap rice hills / leaves over a white pan in 4 days to ensure nymph drop below 5/hill."),
            "powdery_mildew": ("Wettable Sulphur 80% WP or Hexaconazole 5% EC", "2.5 g/L Sulphur (cool hours) or 1.0 ml/L Hexaconazole / Myclobutanil", "Potassium bicarbonate @ 4 g/L or Ampelomyces quisqualis bio-fungicide", 10, "White powdery fungal mycelium across {crop} leaf surfaces. Spray thoroughly at morning/evening to avoid sulphur scorch.", "Avoid excess canopy shade and overhead watering; prune overly dense lateral shoots.", "Re-check middle foliage after 5 days for disappearance of powdery patches."),
            "purple_blotch_blight": ("Mancozeb 75% WP or Tebuconazole + Trifloxystrobin", "2.5 g/L Mancozeb + sticking agent (0.5 ml/L surfactant) on waxy leaves", "Trichoderma viride @ 5 g/L + thrips control (thrips scars let Alternaria enter)", 14, "Sunken purple-centered lesions along tubular foliage of {crop}. Add wetting/sticking agent so spray clings to waxy vertical leaves.", "Control onion thrips concurrently and avoid overhead irrigation late in day.", "Check newly emerged central leaves in 5 days for necrotic tip spread."),
            "red_rot_stalk_rot": ("Carbendazim 50% WP / Thiophanate-methyl sett treatment", "Rogue affected clumps + Carbendazim 1.0 g/L trench drench cleanly", "Dip seed setts in Trichoderma harzianum slurry (10 g/L) before planting", 21, "CRITICAL STALK/RED ROT ALERT on {crop}: Reddened split-pith internal lesions or foul-smelling soft stalk rot. Uproot affected clumps cleanly.", "Do not ratoon severely red-rot infected fields; drain stagnant irrigation channels.", "Split suspect stalks weekly to ensure asymptomatic spread has halted."),
            "rice_blast": ("Tricyclazole 75% WP or Isoprothiolane 40% EC", "0.6 g/L Tricyclazole (300 g/ha) or 1.5 ml/L Isoprothiolane", "Pseudomonas fluorescens @ 10 g/L seed/foliar treatment; split N doses", 21, "ALERT: Diamond-shaped gray-centered blast lesions on {crop}. Protect panicle neck emergence immediately!", "Maintain shallow continuous flooding if safe; avoid excessive urea; burn infected straw post-harvest.", "Examine panicle necks and top 3 leaves every 3 days through booting/heading."),
            "sclerotinia_stem_rot": ("Carbendazim 50% WP or Boscalid / Tebuconazole at early bloom", "1.0 g/L Carbendazim aimed onto stem base and lower petals", "Apply Coniothyrium minitans / Trichoderma to crop residue before sowing", 21, "Cottony white mold with hard black rat-droppings sclerotia inside {crop} stems. Clear fallen petals and stop excess irrigation.", "Rotate with cereal crops for 3 years; deep plough cleanly to bury surface sclerotia.", "Check lower branching stems 7 days later for bleached girdling lesions."),
            "sheath_blight": ("Hexaconazole 5% SC or Validamycin 3% L", "2.0 ml/L Hexaconazole or 2.5 ml/L Validamycin directed toward culm base", "Trichoderma harzianum / Pseudomonas fluorescens @ 10 g/L at base", 15, "Water-soaked banded sheath blight lesions near waterline on {crop}. Drain excess standing water before base spray.", "Avoid overly dense hill spacing; eliminate bund sedges/weeds that harbor sclerotia.", "Inspect lower leaf sheaths of 15 hills after 4 days."),
            "slug_snail_pest": ("Metaldehyde 2.5% DP / Iron Phosphate bait pellets", "Scatter Iron Phosphate pellets @ 5 kg/ha safely along damp crop rows at dusk", "Copper tape rings, diatomaceous earth barrier, or shallow beer/yeast traps", 7, "Soft-bodied slugs/snails feeding at night on {crop} seedlings. Clear damp mulch directly touching stems.", "Eliminate daytime hiding boards/debris; encourage ground beetles and ducks in paddy bunds.", "Check damp lower stems and bait stations early tomorrow morning."),
            "smut_bunt": ("Carboxin + Thiram or Tebuconazole 2% DS (seed treatment)", "Tebuconazole 2% DS @ 1.5 g/kg seed before next planting; bag infected heads", "Carefully enclose smutted panicles in paper bags BEFORE cutting & burning", 21, "BLACKENED SMUT / BUNT SORI on {crop}: Cover emerging smut whips/ears gently in plastic/paper bags cleanly before removing so powdery spores do not blow across neighboring stalks!", "Strictly sow certified disease-free seed treated with systemic triazole before planting.", "Inspect emerging panicles weekly before spore membranes burst."),
            "sooty_mold": ("Imidacloprid 17.8% SL (eliminate sap-suckers) + Starch wash", "Soluble starch 2% wash + Imidacloprid 0.4 ml/L ONLY if aphids/mealybugs/scales remain active", "Spray Neem oil 1500 ppm @ 5 ml/L + mild soap solution to flake off black fungus", 10, "Black papery Sooty Mold coating leaves of {crop}. Sooty mold does not infect plant tissue—it feeds on sticky honeydew dropped by sap-sucking insects!", "Target aphids, scales, hoppers, or whiteflies underneath upper branches first.", "Check clean sunlight recovery on upper foliage 7 days post honeydew wash."),
            "spider_mites": ("Spiromesifen 22.9% SC or Abamectin 1.9% EC", "1.0 ml/L Spiromesifen or 0.5 ml/L Abamectin targeting leaf undersides", "Wettable Sulphur @ 2 g/L + strong morning water jet or predatory Phytoseiulus mites", 14, "Bronzing stippled leaves with fine silk webbing underneath on {crop}. Spray upwards onto undersides cleanly.", "Avoid dusty field borders and broad-spectrum pyrethroids (which trigger mite flare-ups).", "Check leaf undersides with 10x hand lens in 4 days for hatching nymphs."),
            "stem_borer": ("Chlorantraniliprole 0.4% GR or Cartap Hydrochloride 4% GR", "18 kg/ha granular broadcast or 150 ml/ha Chlorantraniliprole 18.5% SC", "Pheromone traps (5/acre) + release Trichogramma japonicum egg parasitoids", 20, "Stem/shoot borer tunneling detected on {crop}. Inspect for dead-hearts in tillers or pinholes in stems.", "Harvest close to ground level and destroy stubbles; clip seedling leaf tips prior to transplanting.", "Scout 20 hills across 5 spots in 4 days for fresh frass or wilting central shoots."),
            "thrips_pest": ("Spinosad 45% SC or Fipronil 5% SC", "0.3 ml/L Spinosad or 1.5 ml/L Fipronil targeting flower buds and leaf curls", "Blue sticky traps (8-10/acre) + Neem oil 1500 ppm @ 5 ml/L", 10, "Silvery scraping scars & upward boat-shaped leaf curl caused by Thrips on {crop}. Overhead water mist disrupts thrips populations.", "Conserve Orius predatory pirate bugs; mulch soil beds cleanly with silver/straw mulch.", "Tap flower buds gently over white paper in 4 days to verify < 3 thrips per bloom."),
            "tungro_viral": ("Thiamethoxam 25% WG or Buprofezin 25% SC (leafhopper vector)", "0.3 g/L Thiamethoxam to halt Green Leafhopper viral spread", "Rogue infected yellow-orange stunted hills immediately + Neem oil 5 ml/L", 21, "WARNING: Yellow-orange discoloration symptomatic of Rice Tungro Virus on {crop}. Rogue infected hills and suppress leafhoppers rapidly.", "Synchronize planting dates regionally; rotate with tungro-tolerant varieties; plow stubble promptly.", "Monitor paddy light traps and sweep-net leafhopper counts every 3 days."),
            "white_rust": ("Metalaxyl-M + Mancozeb or Ridomil Gold", "2.0 g/L Metalaxyl-M + Mancozeb at early white blister pustules", "Spray Bordeaux mixture (0.8%) early + destroy staghead malformed racemes", 14, "Raised chalky-white Albugo pustules underneath {crop} leaves. Spray before systemic staghead stem distortion sets in.", "Practice clean 2-year crop rotation and remove wild cruciferous weed hosts cleanly.", "Inspect flower stalks and lower leaves after 5 days for staghead malformation."),
            "whitefly_vector": ("Spiromesifen 22.9% SC or Pyriproxyfen 10% EC + Diafenthiuron", "1.0 ml/L aimed upward at whitefly nymphs/adults underneath leaves", "Yellow sticky traps (12/acre) + NSKE 5% or Lecanicillium lecanii spray", 10, "Clouds of tiny whiteflies beneath {crop} foliage transmitting mosaic/leaf-curl viruses. Treat undersides early morning while adults are sluggish.", "Install insect-proof nursery nets and maintain barrier crops around plots.", "Inspect 15 leaf undersides after 72 hours for red-eyed puparial mortality."),
            "yellow_mosaic": ("Imidacloprid 17.8% SL or Diafenthiuron 50% WP (whitefly control)", "0.5 ml/L Imidacloprid or 1.0 g/L Diafenthiuron against Bemisia tabaci", "Install yellow sticky traps (10/acre) + NSKE 5% spray; rogue early infected plants", 14, "Bright yellow leaf curling/mosaic on {crop}. Remove heavily curled source plants first, then suppress whitefly vectors.", "Grow border barrier rows of pearl millet/maize; use UV-reflective mulch where feasible.", "Inspect tender top leaves after 4 days for reduced whitefly adults and healthy flush."),
        }

        proto = clinical_table.get(condition)
        if match is not None:
            chem_name = str(match.get("Chemical Name (Active Ingredient)", proto[0] if proto else "Consult local KVK"))
            dosage_val = str(match.get("Dosage Per Hectare / Rate", proto[1] if proto else "Follow certified product label"))
            bio_val = str(match.get("Bio-Alternative / Cultural Control", proto[2] if proto else "Neem oil 1500 ppm @ 5 ml/L"))
            try:
                phi_val = int(match.get("Pre-Harvest Interval (Days)", proto[3] if proto else 14))
            except (ValueError, TypeError):
                phi_val = proto[3] if proto else 14
        elif proto:
            chem_name, dosage_val, bio_val, phi_val = proto[0], proto[1], proto[2], proto[3]
        else:
            chem_name = "Consult local Krishi Vigyan Kendra (KVK) for certified active ingredient."
            dosage_val = "Apply as per product label with safety goggles and gloves."
            bio_val = "Neem seed kernel extract (NSKE 5%)"
            phi_val = 14

        if proto:
            immediate = proto[4].format(crop=crop_name, stage=crop_stage)
            ipm = proto[5]
            monitoring = proto[6]
        else:
            immediate = f"Targeted treatment recommended for identified symptoms on {crop_name}."
            ipm = "Practice crop rotation and use disease-free certified seeds."
            monitoring = "Observe crop response 3 to 5 days after application."

        caution_note = ""
        if is_low_confidence:
            caution_note = (
                " [NOTE: AI diagnosis confidence is below 60%. Please verify with your local KVK or "
                "agriculture extension officer before large-scale pesticide spraying.]"
            )

        supported_langs = ["en", "hi", "ta", "te", "kn", "mr", "pa"]
        audio_by_lang = {
            l_code: self._build_multilingual_audio_text(
                lang=l_code,
                condition=condition,
                crop_name=crop_name,
                risk_level=risk_level,
                immediate=immediate,
                bio_val=bio_val,
                chem_name=chem_name,
                dosage_val=dosage_val,
            )
            for l_code in supported_langs
        }
        audio_text = audio_by_lang.get(lang, audio_by_lang["en"])

        return {
            "immediate_action": immediate + caution_note,
            "organic_treatment": bio_val,
            "chemical_treatment": chem_name,
            "dosage_and_application": f"{dosage_val}. Dilute in clean water; use hollow-cone nozzle. Wear protective gear.",
            "ipm_recommendations": ipm,
            "spray_timing_window": spray_window,
            "harvest_safety_interval_days": phi_val,
            "monitoring_guide": monitoring,
            "audio_readout_text": audio_text,
            "audio_readout_by_lang": audio_by_lang,
        }

    def _build_multilingual_audio_text(
        self,
        lang: str,
        condition: str,
        crop_name: str,
        risk_level: str,
        immediate: str,
        bio_val: str,
        chem_name: str,
        dosage_val: str,
    ) -> str:
        if condition == "non_crop":
            if lang == "hi":
                return "गैर-कृषि वस्तु पहचानी गई है। किसी छिड़काव की आवश्यकता नहीं है। कृपया प्रभावित पत्ती या कीट की स्पष्ट तस्वीर लें।"
            if lang == "pa":
                return "ਗੈਰ-ਖੇਤੀ ਵਸਤੂ ਪਛਾਣੀ ਗਈ ਹੈ। ਕਿਸੇ ਛਿੜਕਾਅ ਦੀ ਲੋੜ ਨਹੀਂ ਹੈ। ਕਿਰਪਾ ਕਰਕੇ ਪ੍ਰਭਾਵਿਤ ਪੱਤੇ ਦੀ ਸਾਫ਼ ਫੋਟੋ ਲਓ।"
            return "Non-crop specimen detected. Please capture a clear close-up photo of the affected crop leaf or pest."

        if condition == "healthy_leaf":
            if lang == "hi":
                return f"शुभ समाचार! आपकी {crop_name} की फसल पूरी तरह स्वस्थ है। किसी कीटनाशक की आवश्यकता नहीं है। संतुलित सिंचाई और पोषण बनाए रखें।"
            elif lang == "ta":
                return f"நல்ல செய்தி! உங்கள் {crop_name} பயிர் ஆரோக்கியமாக உள்ளது. பூச்சிக்கொல்லி மருந்து தேவையில்லை. சீரான பாசனம் செய்யவும்."
            elif lang == "te":
                return f"శుభవార్త! మీ {crop_name} పంట ఆరోగ్యంగా ఉంది. ఎలాంటి పురుగుమందు అవసరం లేదు. సకాలంలో నీటి యాజమాన్యం చేయండి."
            elif lang == "kn":
                return f"ಶುಭ ಸುದ್ದಿ! ನಿಮ್ಮ {crop_name} ಬೆಳೆ ಆರೋಗ್ಯಕರವಾಗಿದೆ. ಯಾವುದೇ ಕೀಟನಾಶಕದ ಅಗತ್ಯವಿಲ್ಲ. ಸಮತೋಲಿತ ನೀರಾವರಿ ನಿರ್ವಹಿಸಿ."
            elif lang == "mr":
                return f"आनंदाची बातमी! तुमचे {crop_name} पीक पूर्णपणे निरोगी आहे. कोणत्याही कीटकनाशकाची गरज नाही."
            elif lang == "pa":
                return f"ਵਧੀਆ ਖ਼ਬਰ! ਤੁਹਾਡੀ {crop_name} ਦੀ ਫ਼ਸਲ ਪੂਰੀ ਤਰ੍ਹਾਂ ਤੰਦਰੁਸਤ ਹੈ। ਕਿਸੇ ਕੀਟਨਾਸ਼ਕ ਦੀ ਲੋੜ ਨਹੀਂ ਹੈ। ਸੰਤੁਲਿਤ ਸਿੰਚਾਈ ਅਤੇ ਨਿਗਰਾਨੀ ਰੱਖੋ।"
            return f"Great news! Your {crop_name} crop is healthy with no active pest or disease detected. Maintain balanced irrigation."

        # Pest/Disease case
        if lang == "hi":
            cond_map = {
                "alternaria_blight": "अल्टरनेरिया झुलसा / काला धब्बा रोग",
                "anthracnose": "एन्थ्रेक्नोज़ / श्यामव्रण रोग",
                "aphids": "माहू या लाही कीट",
                "apple_scab": "सेब स्कैब / पपड़ी रोग",
                "armyworm": "फॉल आर्मीवॉर्म / सैनिक इल्ली",
                "ascochyta_blight": "एस्कोकाइटा झुलसा रोग",
                "bacterial_blight": "जीवाणु झुलसा रोग",
                "black_rot": "काला सड़न रोग",
                "black_sigatoka": "केले का काला सिगाटोका रोग",
                "blister_gray_blight": "फफोला एवं धूसर झुलसा रोग",
                "bollworm_pod_borer": "फली छेदक / गूलर सुंडी",
                "botrytis_gray_mold": "बोट्राइटिस धूसर फफूंद रोग",
                "brown_fruit_rot": "भूरा फल सड़न / कोलेरोगा रोग",
                "citrus_canker": "सिट्रस कैंकर रोग",
                "citrus_greening": "सिट्रस ग्रीनिंग रोग",
                "clubroot_crown_gall": "क्लब्रूट / जड़ गांठ रोग",
                "coffee_leaf_rust": "कॉफी पत्ती रतुआ रोग",
                "downy_mildew": "मृदुरोमिल आसिता (डाउनी मिल्ड्यू)",
                "early_blight": "अगेती झुलसा रोग",
                "esca_black_measles": "एस्का फफूंद रोग",
                "fusarium_wilt": "उकठा / म्लानि (विल्ट) रोग",
                "grasshopper_locust": "टिड्डा कीट",
                "late_blight": "पछेती झुलसा रोग",
                "leaf_beetle": "पत्ती भृंग / घुन कीट",
                "leaf_curl_virus": "पत्ती मरोड़ (पर्ण कुंचन) विषाणु रोग",
                "leaf_miner_pest": "पत्ती सुरंगी कीट",
                "leaf_mold": "पत्ती फफूंदी रोग",
                "leaf_rust": "रतुआ / गेरुआ / पीला किट्ट रोग",
                "leaf_scorch": "पत्ती झुलसा / स्काल्ड रोग",
                "leaf_spot": "टिक्का / भूरा धब्बा रोग",
                "mealybug_scale": "मिलीबग / शल्क कीट",
                "mosaic_virus": "मोज़ेक विषाणु रोग",
                "nitrogen_deficiency": "नाइट्रोजन एवं पोषक तत्व की कमी",
                "peach_leaf_curl": "आड़ू पत्ती मरोड़ फफूंद रोग",
                "phytophthora_blight_rot": "फाइटोफ्थोरा त्वरित गलन व सड़न",
                "planthopper_leafhopper": "फुदका / जैसिड कीट",
                "powdery_mildew": "चूर्णिल आसिता / सफेद फफूंद",
                "purple_blotch_blight": "बैंगनी धब्बा / झुलसा रोग",
                "red_rot_stalk_rot": "लाल सड़न / तना सड़न रोग",
                "rice_blast": "धान का झोंका (ब्लास्ट) रोग",
                "sclerotinia_stem_rot": "स्क्लेरोटिनिया तना सड़न रोग",
                "sheath_blight": "शीथ ब्लाइट रोग",
                "slug_snail_pest": "घोंघा / स्लग कीट",
                "smut_bunt": "कंडुआ / करनाल बंट / अर्गट रोग",
                "sooty_mold": "काला कालिख फफूंद रोग",
                "spider_mites": "लाल मकड़ी / माइट कीट",
                "stem_borer": "तना छेदक कीट",
                "thrips_pest": "थ्रिप्स / चूरडा कीट",
                "tungro_viral": "धान का टुंगरो विषाणु रोग",
                "white_rust": "सफेद रतुआ / श्वेत किट्ट रोग",
                "whitefly_vector": "सफेद मक्खी कीट",
                "yellow_mosaic": "पीला मोज़ेक / पत्ती मरोड़ रोग",
            }
            c_hi = cond_map.get(condition, condition.replace("_", " "))
            return (
                f"ध्यान दें किसान भाई! आपकी {crop_name} की फसल में {c_hi} का प्रकोप है, जो कि {risk_level} जोखिम पर है। "
                f"तुरंत उपाय: {immediate.split('.')[0]}। "
                f"जैविक रोकथाम के लिए {bio_val.split('/')[0]} का छिड़काव करें। "
                f"रासायनिक दवा: {chem_name} {dosage_val} की दर से छिड़कें।"
            )
        elif lang == "ta":
            cond_map = {
                "aphids": "அசுவினி பேன்",
                "armyworm": "படைப்புழு",
                "stem_borer": "தண்டு துளைப்பான்",
            }
            c_ta = cond_map.get(condition, condition)
            return (
                f"கவனம்! உங்கள் {crop_name} பயிரில் {c_ta} தாக்குதல் கண்டறியப்பட்டுள்ளது. "
                f"உடனடி நடவடிக்கை: {immediate.split('.')[0]}! "
                f"இயற்கை வழி: {bio_val.split('/')[0]}. "
                f"ரசாயன மருந்து: {chem_name} ({dosage_val})."
            )
        elif lang == "te":
            cond_map = {
                "aphids": "పేనుబంక",
                "armyworm": "లద్దె పురుగు",
                "stem_borer": "కాండం తొలిచే పురుగు",
            }
            c_te = cond_map.get(condition, condition)
            return (
                f"హెచ్చరిక! మీ {crop_name} పంటలో {c_te} ఆశించింది. ప్రమాద స్థాయి {risk_level}. "
                f"తక్షణ చర్య: {immediate.split('.')[0]}. "
                f"సేంద్రీయ పద్ధతి: {bio_val.split('/')[0]}. "
                f"పురుగుమందు: {chem_name} మోతాదు {dosage_val}."
            )
        elif lang == "kn":
            cond_map = {
                "aphids": "ಜಿಗಿಹುಳು ಅಥವಾ ಹೇನು",
                "armyworm": "ಸೈನಿಕ ಹುಳು",
                "stem_borer": "ಕಾಂಡ ಕೊರೆಯುವ ಹುಳು",
            }
            c_kn = cond_map.get(condition, condition)
            return (
                f"ಎಚ್ಚರಿಕೆ! ನಿಮ್ಮ {crop_name} ಬೆಳೆಯಲ್ಲಿ {c_kn} ಬಾಧೆ ಕಂಡುಬಂದಿದೆ. "
                f"ತಕ್ಷಣದ ಕ್ರಮ: {immediate.split('.')[0]}. "
                f"ಸಾವಯವ ನಿಯಂತ್ರಣಕ್ಕೆ {bio_val.split('/')[0]} ಬಳಸಿ. "
                f"ಕೀಟನಾಶಕ: {chem_name} ಪ್ರಮಾಣ {dosage_val}."
            )
        elif lang == "mr":
            cond_map = {
                "aphids": "मावा कीड",
                "armyworm": "लष्करी अळी",
                "stem_borer": "खोडकीड",
            }
            c_mr = cond_map.get(condition, condition)
            return (
                f"सावधान! तुमच्या {crop_name} पिकावर {c_mr} प्रादुर्भाव आढळला आहे. "
                f"तातडीचा उपाय: {immediate.split('.')[0]}. "
                f"जैविक उपाय: {bio_val.split('/')[0]}. "
                f"रासायनिक औषध: {chem_name} मात्रा {dosage_val}."
            )
        elif lang == "pa":
            cond_map = {
                "alternaria_blight": "ਅਲਟਰਨੇਰੀਆ ਝੁਲਸ / ਕਾਲਾ ਧੱਬਾ ਰੋਗ",
                "anthracnose": "ਐਂਥ੍ਰੈਕਨੋਜ਼ ਧੱਬਾ ਰੋਗ",
                "aphids": "ਚੇਪਾ ਜਾਂ ਤੇਲਾ",
                "apple_scab": "ਸੇਬ ਦਾ ਸਕੈਬ ਰੋਗ",
                "armyworm": "ਲਸ਼ਕਰੀ ਸੁੰਡੀ",
                "ascochyta_blight": "ਐਸਕੋਕਾਈਟਾ ਝੁਲਸ ਰੋਗ",
                "bacterial_blight": "ਜੀਵਾਣੂ ਝੁਲਸ ਰੋਗ",
                "black_rot": "ਕਾਲਾ ਸੜਨ ਰੋਗ",
                "black_sigatoka": "ਕੇਲੇ ਦਾ ਕਾਲਾ ਸਿਗਾਟੋਕਾ ਰੋਗ",
                "blister_gray_blight": "ਫਫੋਲਾ / ਸਲੇਟੀ ਝੁਲਸ ਰੋਗ",
                "bollworm_pod_borer": "ਟੀਂਡਾ / ਫਲੀ ਛੇਦਕ ਸੁੰਡੀ",
                "botrytis_gray_mold": "ਬੋਟਰਾਈਟਿਸ ਸਲੇਟੀ ਉੱਲੀ ਰੋਗ",
                "brown_fruit_rot": "ਭੂਰਾ ਫਲ ਸੜਨ ਰੋਗ",
                "citrus_canker": "ਨਿੰਬੂ ਜਾਤੀ ਕੈਂਕਰ ਰੋਗ",
                "citrus_greening": "ਸਿਟਰਸ ਗ੍ਰੀਨਿੰਗ ਰੋਗ",
                "clubroot_crown_gall": "ਜੜ੍ਹ ਗੰਢ / ਕ੍ਰਾਊਨ ਗਾਲ ਰੋਗ",
                "coffee_leaf_rust": "ਕੌਫੀ ਪੱਤਾ ਕੁੰਗੀ ਰੋਗ",
                "downy_mildew": "ਮ੍ਰਿਦੂਰੋਮਿਲ ਉੱਲੀ / ਡਾਊਨੀ ਮਿਲਡਿਊ",
                "early_blight": "ਅਗੇਤਾ ਝੁਲਸ ਰੋਗ",
                "esca_black_measles": "ਐਸਕਾ ਫੰਗਲ ਰੋਗ",
                "fusarium_wilt": "ਉਖੇੜਾ / ਮੁਰਝਾਉਣ (ਵਿਲਟ) ਰੋਗ",
                "grasshopper_locust": "ਟਿੱਡਾ ਕੀਟ",
                "late_blight": "ਪਛੇਤਾ ਝੁਲਸ ਰੋਗ",
                "leaf_beetle": "ਪੱਤਾ ਭੂੰਡ / ਘੁਣ ਕੀਟ",
                "leaf_curl_virus": "ਪੱਤਾ ਮਰੋੜ ਵਾਇਰਸ ਰੋਗ",
                "leaf_miner_pest": "ਪੱਤਾ ਸੁਰੰਗੀ ਕੀਟ",
                "leaf_mold": "ਪੱਤਾ ਉੱਲੀ ਰੋਗ",
                "leaf_rust": "ਕੁੰਗੀ / ਰਤੂਆ / ਪੀਲੀ ਕੁੰਗੀ ਰੋਗ",
                "leaf_scorch": "ਪੱਤਾ ਸਕਾਲਡ ਰੋਗ",
                "leaf_spot": "ਟਿੱਕਾ / ਭੂਰੇ ਧੱਬਿਆਂ ਦਾ ਰੋਗ",
                "mealybug_scale": "ਮਿਲੀਬੱਗ / ਸਕੇਲ ਕੀਟ",
                "mosaic_virus": "ਮੋਜ਼ੇਕ ਵਾਇਰਸ ਰੋਗ",
                "nitrogen_deficiency": "ਨਾਈਟ੍ਰੋਜਨ ਅਤੇ ਖੁਰਾਕੀ ਤੱਤਾਂ ਦੀ ਘਾਟ",
                "peach_leaf_curl": "ਆੜੂ ਪੱਤਾ ਮਰੋੜ ਉੱਲੀ ਰੋਗ",
                "phytophthora_blight_rot": "ਫਾਈਟੋਪਥੋਰਾ ਤੇਜ਼ ਸੜਨ ਰੋਗ",
                "planthopper_leafhopper": "ਟਿੱਡਾ / ਜੈਸਿਡ / ਤੇਲਾ ਕੀਟ",
                "powdery_mildew": "ਚਿੱਟਾ ਚੂਰਨੀ ਰੋਗ",
                "purple_blotch_blight": "ਜਾਮਨੀ ਧੱਬਾ ਝੁਲਸ ਰੋਗ",
                "red_rot_stalk_rot": "ਲਾਲ ਸੜਨ / ਤਣਾ ਸੜਨ ਰੋਗ",
                "rice_blast": "ਝੋਨੇ ਦਾ ਭੁਰੜ / ਬਲਾਸਟ ਰੋਗ",
                "sclerotinia_stem_rot": "ਸਕਲੇਰੋਟੀਨੀਆ ਚਿੱਟੀ ਸੜਨ ਰੋਗ",
                "sheath_blight": "ਝੋਨੇ ਦਾ ਸ਼ੀਥ ਬਲਾਈਟ ਰੋਗ",
                "slug_snail_pest": "ਘੋਗਾ / ਸਲੱਗ ਕੀਟ",
                "smut_bunt": "ਕਾਂਗਿਆਰੀ / ਕਰਨਾਲ ਬੰਟ ਰੋਗ",
                "sooty_mold": "ਕਾਲੀ ਉੱਲੀ / ਸੂਟੀ ਮੋਲਡ",
                "spider_mites": "ਲਾਲ ਮੱਕੜੀ / ਮਾਈਟ ਕੀਟ",
                "stem_borer": "ਤਣਾ ਛੇਦਕ ਸੁੰਡੀ",
                "thrips_pest": "ਥ੍ਰਿਪਸ ਕੀਟ",
                "tungro_viral": "ਝੋਨੇ ਦਾ ਟੰਗਰੋ ਵਾਇਰਸ ਰੋਗ",
                "white_rust": "ਚਿੱਟੀ ਕੁੰਗੀ (ਵ੍ਹਾਈਟ ਰਸਟ)",
                "whitefly_vector": "ਚਿੱਟੀ ਮੱਖੀ ਕੀਟ",
                "yellow_mosaic": "ਪੀਲਾ ਮੋਜ਼ੇਕ / ਪੱਤਾ ਮਰੋੜ ਰੋਗ",
            }
            c_pa = cond_map.get(condition, condition.replace("_", " "))
            return (
                f"ਧਿਆਨ ਦਿਓ ਕਿਸਾਨ ਵੀਰੋ! ਤੁਹਾਡੀ {crop_name} ਦੀ ਫ਼ਸਲ ਵਿੱਚ {c_pa} ਦਾ ਹਮਲਾ ਦੇਖਿਆ ਗਿਆ ਹੈ, ਜੋ ਕਿ {risk_level} ਜੋਖਮ 'ਤੇ ਹੈ। "
                f"ਤੁਰੰਤ ਕਦਮ: {immediate.split('.')[0]}। "
                f"ਕੁਦਰਤੀ ਰੋਕਥਾਮ ਲਈ {bio_val.split('/')[0]} ਦਾ ਛਿੜਕਾਅ ਕਰੋ। "
                f"ਕੈਮੀਕਲ ਦਵਾਈ: {chem_name} {dosage_val} ਦੀ ਦਰ ਨਾਲ ਛਿੜਕੋ।"
            )

        # Default English
        return (
            f"Attention: {condition.replace('_', ' ').title()} identified on your {crop_name} crop with {risk_level} risk. "
            f"Immediate step: {immediate.split('.')[0]}. "
            f"Recommended organic option: {bio_val.split('/')[0]}. "
            f"Chemical dosage: {chem_name} at {dosage_val}."
        )

    def _get_fertiliser_recommendation(self, crop_name: str, crop_stage: str) -> str:
        if self.fertiliser_df is not None and not self.fertiliser_df.empty:
            matches = self.fertiliser_df[
                self.fertiliser_df["Crop Name"].str.contains(crop_name, case=False, na=False)
            ]
            if not matches.empty:
                fert = matches.iloc[0].get("Fertilisers", "Balanced N-P-K")
                return f"Apply {fert} suited for {crop_stage} development."
        return "Apply balanced N-P-K (120:60:40 kg/ha) with split nitrogen application."

ai_advisory_engine = AIAdvisoryEngine()
