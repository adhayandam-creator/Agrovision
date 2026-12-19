// AGROVISION Clinical Pathology & 104 Crop Disease Dataset
// Auto-generated and verified against agricultural datasets and MobileNetV2-SAHI
window.AGRO_PATHOLOGY_DATASET = {
  "classes": {
    "stem_borer": {
      "id": "stem_borer",
      "condition": "Rice Stem Borer (Scirpophaga incertulas)",
      "vernacular": "\u0924\u0928\u093e \u091b\u0947\u0926\u0915 \u0915\u0940\u091f",
      "scientific_name": "Scirpophaga incertulas",
      "category": "Lepidopteran Borer Larva",
      "severity": "High",
      "risk_score": 78,
      "confidence": 0.962,
      "immediate_action": "Stem borer larvae detected boring inside tillers. Immediately scout for 'dead hearts' (drying of central tillers) and 'white heads'. Drain standing water temporarily and avoid nitrogen top-dressing.",
      "organic_treatment": "Install light traps and pheromone traps (5 per acre). Release egg parasitoid Trichogramma japonicum @ 50,000/ha at weekly intervals. Clip seedling tips before transplanting.",
      "chemical_treatment": "Chlorantraniliprole 18.5% SC @ 150 ml/ha foliar spray OR Cartap Hydrochloride 4% GR @ 18 kg/ha broadcast in standing water.",
      "dosage": "150 ml per hectare in 500 liters of water",
      "spray_window": "Early Morning 06:30 AM - 09:30 AM (Wind < 5 km/h)",
      "phi_days": 20,
      "ipm_recommendations": "Avoid excessive nitrogen; adopt alternate wetting and drying; conserve predatory spider and mirid bug populations.",
      "monitoring_guide": "Scout 20 random hills across the field every 4 days for fresh frass deposits and dead hearts.",
      "associated_crops": [
        "Paddy",
        "Rice",
        "Maize",
        "Sugarcane",
        "Sorghum"
      ]
    },
    "sheath_blight": {
      "id": "sheath_blight",
      "condition": "Rice Sheath Blight (Rhizoctonia solani)",
      "vernacular": "\u0927\u093e\u0928 \u0915\u093e \u0936\u0940\u0925 \u092c\u094d\u0932\u093e\u0907\u091f \u0930\u094b\u0917",
      "scientific_name": "Rhizoctonia solani",
      "category": "Soilborne Fungal Necrosis",
      "severity": "High",
      "risk_score": 72,
      "confidence": 0.948,
      "immediate_action": "Oval water-soaked greenish-gray lesions detected near the water line. Drain stagnant water from field immediately to lower canopy micro-humidity and stop nitrogen application.",
      "organic_treatment": "Soil and foliar application of Pseudomonas fluorescens @ 2.5 kg/ha or Trichoderma viride @ 5 g/L water.",
      "chemical_treatment": "Hexaconazole 5% SC @ 2.0 ml/L OR Azoxystrobin 18.2% + Difenoconazole 11.4% SC @ 1.0 ml/L directed to plant base.",
      "dosage": "1000 ml per hectare in 500 liters of water",
      "spray_window": "Tomorrow 06:30 AM - 09:30 AM (Foliage dry)",
      "phi_days": 15,
      "ipm_recommendations": "Maintain wider plant spacing (20x15 cm); destroy stubbles of previous crop; avoid water stagnation.",
      "monitoring_guide": "Inspect lower leaf sheaths of 15 hills weekly for upward progression of snake-skin lesions.",
      "associated_crops": [
        "Paddy",
        "Rice",
        "Maize",
        "Barley"
      ]
    },
    "aphids": {
      "id": "aphids",
      "condition": "Aphid Colony Infestation (Rhopalosiphum / Aphis)",
      "vernacular": "\u092e\u093e\u0939\u0942 / \u0932\u093e\u0939\u0940 \u0915\u0940\u091f",
      "scientific_name": "Rhopalosiphum padi / Aphis gossypii",
      "category": "Hemipteran Sap-Sucking Pest",
      "severity": "Moderate",
      "risk_score": 54,
      "confidence": 0.954,
      "immediate_action": "Sap-sucking aphid colonies clustering on tender shoot tips and leaf undersides. Wash canopy with light water jet if feasible and suspend nitrogenous fertilizers.",
      "organic_treatment": "Spray cold-pressed Neem Oil 1500 ppm @ 5 ml/L with liquid soap (1 ml/L). Conserve Coccinellid ladybird beetles and syrphid fly maggots.",
      "chemical_treatment": "Imidacloprid 17.8% SL @ 0.5 ml/L water OR Thiamethoxam 25% WG @ 0.3 g/L water.",
      "dosage": "100 ml per hectare in 200 liters of water",
      "spray_window": "Late Afternoon 04:30 PM - 06:30 PM (Protect pollinators)",
      "phi_days": 14,
      "ipm_recommendations": "Install yellow sticky traps @ 8 per acre along border rows to monitor winged alate dispersal.",
      "monitoring_guide": "Check shoot tips and leaf undersides for sticky honeydew and sooty mold every 3 days.",
      "associated_crops": [
        "Wheat",
        "Mustard",
        "Barley",
        "Cotton",
        "Potato",
        "Tomato",
        "Cabbage",
        "Cauliflower"
      ]
    },
    "powdery_mildew": {
      "id": "powdery_mildew",
      "condition": "Powdery Mildew (Blumeria graminis / Erysiphe)",
      "vernacular": "\u091a\u0942\u0930\u094d\u0923\u093f\u0932 \u0906\u0938\u093f\u0924\u093e / \u0938\u092b\u0947\u0926 \u092b\u092b\u0942\u0902\u0926 \u0930\u094b\u0917",
      "scientific_name": "Blumeria graminis / Erysiphe cichoracearum",
      "category": "Fungal Foliar Spore Layer",
      "severity": "Moderate",
      "risk_score": 62,
      "confidence": 0.938,
      "immediate_action": "Superficial white powdery talcum-like patches expanding across foliage and sheaths. Thin dense canopy to increase aeration and sunshine exposure.",
      "organic_treatment": "Foliar spray of Wettable Sulphur 80% WP @ 2.5 g/L or bio-fungicide Ampelomyces quisqualis @ 5 g/L water.",
      "chemical_treatment": "Myclobutanil 10% WP @ 1 g/L OR Propiconazole 25% EC @ 1 ml/L OR Hexaconazole 5% EC @ 1 ml/L.",
      "dosage": "500 g per hectare in 500 liters of water",
      "spray_window": "Morning 07:00 AM - 10:00 AM (Moderate relative humidity)",
      "phi_days": 10,
      "ipm_recommendations": "Avoid overhead sprinkler irrigation; remove heavily infected lower shade leaves; adopt resistant cultivars.",
      "monitoring_guide": "Inspect upper surface of middle and flag leaves every 48 hours for powdery halo enlargement.",
      "associated_crops": [
        "Wheat",
        "Barley",
        "Grapes",
        "Mango",
        "Peas",
        "Bottle Gourd",
        "Cucumber",
        "Pumpkin",
        "Apple"
      ]
    },
    "leaf_rust": {
      "id": "leaf_rust",
      "condition": "Cereal Leaf Rust (Puccinia triticina)",
      "vernacular": "\u0917\u0947\u0939\u0942\u0902 \u0915\u093e \u092d\u0942\u0930\u093e \u0930\u0924\u0941\u0906 / \u0917\u0947\u0930\u0941\u0906 \u0930\u094b\u0917",
      "scientific_name": "Puccinia triticina / Puccinia striiformis",
      "category": "Fungal Foliar Basidiomycete",
      "severity": "High",
      "risk_score": 68,
      "confidence": 0.964,
      "immediate_action": "Orange-brown powdery uredinial pustules erupting across upper leaf surface. Prune infected sentinel tillers and restrict early morning sprinkler irrigation.",
      "organic_treatment": "Neem oil emulsion (3%) + Trichoderma harzianum foliar spray (5g/L). Plant certified rust-resistant varieties.",
      "chemical_treatment": "Propiconazole 25% EC @ 1.0 ml/L water OR Tebuconazole 25.9% EC @ 1.0 ml/L.",
      "dosage": "200 ml per acre dissolved in 200 liters of water",
      "spray_window": "Tomorrow 06:30 AM - 09:30 AM (Wind < 5 km/h)",
      "phi_days": 21,
      "ipm_recommendations": "Timely sowing to avoid peak airborne spore showers; balance potash nutrition (apply MOP @ 40 kg/ha).",
      "monitoring_guide": "Survey 25 flag leaves weekly; spray immediately if pustules appear on >2% leaf area.",
      "associated_crops": [
        "Wheat",
        "Barley",
        "Oats",
        "Coffee",
        "Kidneybeans"
      ]
    },
    "yellow_mosaic": {
      "id": "yellow_mosaic",
      "condition": "Yellow Mosaic Virus (MYMV / Geminivirus)",
      "vernacular": "\u092a\u0940\u0932\u093e \u092e\u094b\u091c\u093c\u0947\u0915 \u0935\u093f\u0937\u093e\u0923\u0941 \u0930\u094b\u0917",
      "scientific_name": "Mungbean Yellow Mosaic India Virus (MYMIV)",
      "category": "Viral Pathogen (Whitefly Vector)",
      "severity": "High",
      "risk_score": 74,
      "confidence": 0.958,
      "immediate_action": "Bright yellow chlorotic patches alternating with green leaf mosaic. Immediately rogue and burn infected plants to stop vector feeding spread.",
      "organic_treatment": "Spray Neem Seed Kernel Extract (NSKE 5%) or Neem oil 1500 ppm @ 5 ml/L. Install yellow sticky traps (10 per acre).",
      "chemical_treatment": "Imidacloprid 17.8% SL @ 0.5 ml/L OR Acetamiprid 20% SP @ 0.3 g/L to suppress whitefly vectors.",
      "dosage": "100 ml per hectare in 300 liters of water",
      "spray_window": "Early Morning 06:00 AM - 08:30 AM",
      "phi_days": 14,
      "ipm_recommendations": "Grow resistant cultivars; maintain clean field borders free from malvaceous and fabaceous weed hosts.",
      "monitoring_guide": "Inspect border rows for whitefly adults (shake plants gently over sticky cards) twice a week.",
      "associated_crops": [
        "Mungbean",
        "Blackgram",
        "Soybean",
        "Mothbeans",
        "Pigeonpeas",
        "Okra"
      ]
    },
    "bacterial_blight": {
      "id": "bacterial_blight",
      "condition": "Bacterial Leaf Blight / Canker (Xanthomonas)",
      "vernacular": "\u091c\u0940\u0935\u093e\u0923\u0941 \u091d\u0941\u0932\u0938\u093e / \u0915\u0948\u0902\u0915\u0930 \u0930\u094b\u0917",
      "scientific_name": "Xanthomonas oryzae / Xanthomonas axonopodis",
      "category": "Bacterial Vascular / Foliar Blight",
      "severity": "High",
      "risk_score": 76,
      "confidence": 0.952,
      "immediate_action": "Translucent water-soaked wavy lesions with creamy bacterial ooze along leaf margins. Drain field water; stop all nitrogen fertilizers immediately.",
      "organic_treatment": "Foliar spray of fresh cow dung slurry filtrate (20%) or Pseudomonas fluorescens @ 5 g/L water.",
      "chemical_treatment": "Streptocycline (90:10) @ 6 g + Copper Oxychloride 50% WP @ 500 g in 200 L water per acre.",
      "dosage": "Copper Oxychloride @ 2.5 g/L + Streptocycline @ 0.1 g/L",
      "spray_window": "Late Morning 08:00 AM - 11:00 AM (Dry foliage)",
      "phi_days": 15,
      "ipm_recommendations": "Avoid clipping seedling leaves during transplanting; maintain optimum potassium levels to strengthen cell walls.",
      "monitoring_guide": "Observe progression of margin drying and leaf wilting (kresek phase) every 3 days.",
      "associated_crops": [
        "Paddy",
        "Rice",
        "Pomegranate",
        "Cotton",
        "Citrus",
        "Lemon",
        "Lime"
      ]
    },
    "late_blight": {
      "id": "late_blight",
      "condition": "Late Blight (Phytophthora infestans)",
      "vernacular": "\u0906\u0932\u0942 / \u091f\u092e\u093e\u091f\u0930 \u0915\u093e \u092a\u091b\u0947\u0924\u0940 \u091d\u0941\u0932\u0938\u093e \u0930\u094b\u0917",
      "scientific_name": "Phytophthora infestans",
      "category": "Oomycete Folio-Tuber Blight",
      "severity": "Critical",
      "risk_score": 86,
      "confidence": 0.972,
      "immediate_action": "Water-soaked dark lesions rapidly enlarging with white cottony down on leaf undersides under cool humid weather. Apply systemic curative fungicide within 24 hours.",
      "organic_treatment": "Preventive sprays of Copper Hydroxide @ 2 g/L or Trichoderma viride soil application @ 2.5 kg/acre.",
      "chemical_treatment": "Cymoxanil 8% + Mancozeb 64% WP @ 2.5 kg/ha OR Metalaxyl-M 4% + Mancozeb 64% WP @ 2.5 g/L.",
      "dosage": "2.5 kg per hectare dissolved in 500 liters of water",
      "spray_window": "Early Morning 06:30 AM - 09:30 AM (Prior to rain)",
      "phi_days": 10,
      "ipm_recommendations": "Use certified disease-free tubers; avoid overhead irrigation; destroy infected volunteer vines.",
      "monitoring_guide": "Scout low-lying humid field pockets every morning during high relative humidity (>85%).",
      "associated_crops": [
        "Potato",
        "Tomato",
        "Eggplant",
        "Chilli"
      ]
    },
    "armyworm": {
      "id": "armyworm",
      "condition": "Fall Armyworm / Caterpillar (Spodoptera frugiperda)",
      "vernacular": "\u0938\u0948\u0928\u093f\u0915 \u0915\u0940\u091f / \u0907\u0932\u094d\u0932\u0940",
      "scientific_name": "Spodoptera frugiperda / Spodoptera litura",
      "category": "Lepidopteran Defoliator Larva",
      "severity": "Critical",
      "risk_score": 82,
      "confidence": 0.966,
      "immediate_action": "Extensive window-pane leaf skeletonization and central whorl destruction with moist sawdust-like frass. Direct spray nozzle right into the leaf whorl funnels.",
      "organic_treatment": "Apply dry sand/sawdust + neem cake mixture into central whorls; spray Bacillus thuringiensis (Bt) kurstaki @ 2 g/L.",
      "chemical_treatment": "Spinetoram 11.7% SC @ 0.5 ml/L OR Chlorantraniliprole 18.5% SC @ 0.4 ml/L directed into central whorls.",
      "dosage": "250 ml per hectare in 400 liters of water",
      "spray_window": "Late Evening 05:00 PM - 07:00 PM (Active larval feeding)",
      "phi_days": 14,
      "ipm_recommendations": "Install pheromone lures (5/acre); erect bird perches (15/acre); deep summer ploughing to expose pupae.",
      "monitoring_guide": "Check whorls of 20 consecutive plants across 5 spots for fresh frass and active larvae.",
      "associated_crops": [
        "Maize",
        "Sorghum",
        "Sugarcane",
        "Cotton",
        "Paddy",
        "Rice"
      ]
    },
    "leaf_spot": {
      "id": "leaf_spot",
      "condition": "Cercospora / Tikka Leaf Spot (Cercospora arachidicola)",
      "vernacular": "\u091f\u093f\u0915\u094d\u0915\u093e / \u092a\u0924\u094d\u0924\u0940 \u0927\u092c\u094d\u092c\u093e \u0930\u094b\u0917",
      "scientific_name": "Cercospora arachidicola / Alternaria solani",
      "category": "Fungal Foliar Spot Necrosis",
      "severity": "Moderate",
      "risk_score": 58,
      "confidence": 0.944,
      "immediate_action": "Sub-circular brown-black necrotic spots surrounded by prominent chlorotic yellow halos on leaf surface. Avoid prolonged leaf wetness.",
      "organic_treatment": "Seed treatment with Trichoderma harzianum @ 10 g/kg seed; foliar spray of crude Neem extract (5%).",
      "chemical_treatment": "Chlorothalonil 75% WP @ 2 g/L OR Mancozeb 75% WP @ 2.5 g/L OR Tebuconazole 25.9% EC @ 1 ml/L.",
      "dosage": "1.0 kg per hectare in 500 liters of water",
      "spray_window": "Morning 07:00 AM - 10:00 AM",
      "phi_days": 15,
      "ipm_recommendations": "Deep summer ploughing; crop rotation with cereals; collect and burn fallen plant debris.",
      "monitoring_guide": "Monitor lower canopy leaves weekly for lesion coalescing and defoliation.",
      "associated_crops": [
        "Groundnut",
        "Peanut",
        "Blackgram",
        "Greengram",
        "Cotton",
        "Sapota"
      ]
    },
    "healthy_leaf": {
      "id": "healthy_leaf",
      "condition": "Healthy Foliar Specimen (\u0938\u094d\u0935\u0938\u094d\u0925 \u092b\u0938\u0932)",
      "vernacular": "\u0938\u094d\u0935\u0938\u094d\u0925 \u092b\u0938\u0932 - \u0915\u094b\u0908 \u0938\u0915\u094d\u0930\u093f\u092f \u0930\u094b\u0917 \u0928\u0939\u0940\u0902",
      "scientific_name": "Normal Foliar Tissues",
      "category": "Vigorous Chlorophyll Assimilation",
      "severity": "Optimal",
      "risk_score": 12,
      "confidence": 0.985,
      "immediate_action": "No pathogen infection detected. Foliage displays optimal leaf turgor, uniform chlorophyll distribution, and healthy cellular integrity.",
      "organic_treatment": "Continue organic compost incorporation and periodic prophylactic seaweed/humic acid foliar nourishment (2 ml/L).",
      "chemical_treatment": "No chemical fungicide or pesticide required. Maintain standard preventive agronomic practices.",
      "dosage": "Prophylactic bio-stimulant @ 2 ml/L water during active growth stages",
      "spray_window": "Standard agronomic scheduling",
      "phi_days": 0,
      "ipm_recommendations": "Maintain balanced N-P-K soil fertilization; avoid excessive nitrogen that could invite pests; ensure clean field bunds.",
      "monitoring_guide": "Continue routine bi-weekly field scouting for early detection of localized pest incursions.",
      "associated_crops": [
        "All 104 Crops"
      ]
    },
    "anthracnose": {
      "id": "anthracnose",
      "condition": "Anthracnose / Fruit & Leaf Spot (Colletotrichum gloeosporioides)",
      "vernacular": "\u090f\u0928\u094d\u0925\u094d\u0930\u0947\u0915\u094d\u0928\u094b\u091c\u093c / \u0936\u094d\u092f\u093e\u092e\u0935\u094d\u0930\u0923 \u0930\u094b\u0917",
      "scientific_name": "Colletotrichum gloeosporioides",
      "category": "Fungal Necrotic Spot",
      "severity": "High",
      "risk_score": 68,
      "confidence": 0.94,
      "immediate_action": "Sunken dark necrotic spots appearing on foliage, stems, or fruits. Prune infected shoots and apply protective fungicide before humidity spikes.",
      "organic_treatment": "Copper Oxychloride 50% WP @ 2.5 g/L + field sanitation of fallen fruit/twigs.",
      "chemical_treatment": "Carbendazim 50% WP @ 1.0 g/L OR Azoxystrobin 23% SC @ 1.0 ml/L.",
      "dosage": "500 g Carbendazim or 500 ml Azoxystrobin per hectare in 500 L water",
      "spray_window": "Morning 07:00 AM - 09:30 AM (Clear weather)",
      "phi_days": 14,
      "ipm_recommendations": "Ensure canopy airflow by summer pruning; avoid wet foliage harvesting; collect dropped infected debris.",
      "monitoring_guide": "Inspect panicles, young pods, and lower canopy every 4 days during humid spells.",
      "associated_crops": ["Mango", "Chilli", "Beans", "Papaya", "Cashew", "Tomato"]
    },
    "apple_scab": {
      "id": "apple_scab",
      "condition": "Apple Scab (Venturia inaequalis)",
      "vernacular": "\u0938\u0947\u092c \u0915\u093e \u092a\u092a\u0921\u093c\u0940 / \u0938\u094d\u0915\u0948\u092c \u0930\u094b\u0917",
      "scientific_name": "Venturia inaequalis",
      "category": "Orchard Fungal Ascomycete",
      "severity": "High",
      "risk_score": 66,
      "confidence": 0.94,
      "immediate_action": "Olive-brown velvety scab spots visible on leaves and young fruit skin. Initiate protective fungicide rotation ahead of rain.",
      "organic_treatment": "Wettable Sulphur 80% WP @ 2.5 g/L + urea spray post-leaf-drop to decompose overwintering spores.",
      "chemical_treatment": "Captan 50% WP @ 2.0 g/L OR Dodine 65% WP @ 0.75 g/L OR Difenoconazole 25% EC @ 0.5 ml/L.",
      "dosage": "2.0 g per liter water covering foliage & fruitlets uniformly",
      "spray_window": "Calm Morning 06:30 AM - 09:30 AM (Pre-rain window)",
      "phi_days": 14,
      "ipm_recommendations": "Shred fallen orchard leaf litter; open tree centers by dormant pruning for rapid dew drying.",
      "monitoring_guide": "Inspect newly unfolding rosette leaves every 48 hours after spring rain.",
      "associated_crops": ["Apple", "Pear"]
    },
    "black_rot": {
      "id": "black_rot",
      "condition": "Black Rot (Botryosphaeria / Guignardia)",
      "vernacular": "\u0915\u093e\u0932\u093e \u0938\u0921\u093c\u0928 \u0930\u094b\u0917",
      "scientific_name": "Botryosphaeria obtusa / Guignardia bidwellii",
      "category": "Fungal Leaf & Fruit Rot",
      "severity": "High",
      "risk_score": 68,
      "confidence": 0.95,
      "immediate_action": "Circular frog-eye brown lesions and darkened berry/fruit mummies detected. Remove mummified fruit and apply protectant fungicide.",
      "organic_treatment": "Copper Hydroxide 77% WP @ 2.0 g/L + strict orchard sanitation of dead wood and mummies.",
      "chemical_treatment": "Mancozeb 75% WP @ 2.5 g/L OR Captan 50% WP @ 2.0 g/L.",
      "dosage": "1.25 kg Mancozeb per hectare in 500 L water",
      "spray_window": "Morning 07:00 AM - 10:00 AM",
      "phi_days": 14,
      "ipm_recommendations": "Prune dead woody cankers well below lesion boundaries; avoid overhead sprinkler wetting.",
      "monitoring_guide": "Examine developing fruit clusters and basal foliage every 4 days.",
      "associated_crops": ["Grapes", "Apple", "Pear", "Cabbage"]
    },
    "citrus_greening": {
      "id": "citrus_greening",
      "condition": "Citrus Greening / Huanglongbing (Candidatus Liberibacter)",
      "vernacular": "\u0938\u093f\u091f\u094d\u0930\u0938 \u0917\u094d\u0930\u0940\u0928\u093f\u0902\u0917 \u0930\u094b\u0917",
      "scientific_name": "Candidatus Liberibacter asiaticus",
      "category": "Bacterial Phloem Disease (Psyllid Vector)",
      "severity": "Critical",
      "risk_score": 84,
      "confidence": 0.99,
      "immediate_action": "Asymmetric blotchy yellowing across leaf midribs detected. Control Asian Citrus Psyllid vectors immediately and verify infection with KVK.",
      "organic_treatment": "Kaolin surround film + Neem Oil 1500 ppm @ 5 ml/L + foliar Zinc and Boron micronutrient boost.",
      "chemical_treatment": "Imidacloprid 17.8% SL @ 0.5 ml/L OR Thiamethoxam 25% WG @ 0.3 g/L targeting psyllids.",
      "dosage": "0.5 ml/L foliar vector cover across young tender flushes",
      "spray_window": "Early Morning 06:00 AM - 08:30 AM",
      "phi_days": 21,
      "ipm_recommendations": "Plant certified disease-free budwood; install yellow sticky traps; rogue severely declined source trees.",
      "monitoring_guide": "Scout new spring/monsoon flush shoots weekly for waxy psyllid nymphs.",
      "associated_crops": ["Orange", "Lemon", "Lime", "Grapefruit", "Kinnow", "Citrus"]
    },
    "early_blight": {
      "id": "early_blight",
      "condition": "Early Blight (Alternaria solani)",
      "vernacular": "\u0905\u0917\u0947\u0924\u0940 \u091d\u0941\u0932\u0938\u093e \u0930\u094b\u0917",
      "scientific_name": "Alternaria solani",
      "category": "Fungal Concentric Ring Blight",
      "severity": "High",
      "risk_score": 68,
      "confidence": 0.93,
      "immediate_action": "Target-board concentric dark rings surrounded by chlorosis detected on older lower leaves. Remove severely blighted lower leaves before spraying.",
      "organic_treatment": "Foliar Trichoderma viride @ 5 g/L + Neem extract (5%); switch from sprinkler to furrow/drip irrigation.",
      "chemical_treatment": "Mancozeb 75% WP @ 2.5 g/L OR Azoxystrobin 23% SC @ 1.0 ml/L.",
      "dosage": "1.25 kg Mancozeb per hectare in 500 L water",
      "spray_window": "Morning 07:00 AM - 10:00 AM",
      "phi_days": 10,
      "ipm_recommendations": "Maintain 3-year rotation with cereals/legumes; mulch soil to prevent rain-splash conidia dispersal.",
      "monitoring_guide": "Inspect lower canopy leaves every 4 days for advancing bullseye rings.",
      "associated_crops": ["Potato", "Tomato", "Brinjal", "Chilli"]
    },
    "esca_black_measles": {
      "id": "esca_black_measles",
      "condition": "Grapevine Esca / Black Measles Complex",
      "vernacular": "\u0905\u0902\u0917\u0942\u0930 \u090f\u0938\u094d\u0915\u093e / \u092c\u094d\u0932\u0948\u0915 \u092e\u0940\u091c\u093c\u0932\u094d\u0938 \u0930\u094b\u0917",
      "scientific_name": "Phaeomoniella chlamydospora",
      "category": "Fungal Trunk & Vascular Complex",
      "severity": "Critical",
      "risk_score": 78,
      "confidence": 0.99,
      "immediate_action": "Distinct tiger-stripe interveinal scorch on grapevine foliage. Tag symptomatic vines for dormant remedial pruning & wound protection.",
      "organic_treatment": "Trichoderma atroviride bio-paste applied on fresh winter pruning cuts to block spore colonization.",
      "chemical_treatment": "Thiophanate-methyl 70% WP @ 2.0 g/L pruning wound sealant paint.",
      "dosage": "Brush wound protectant directly over cuts >1 cm diameter",
      "spray_window": "Dry Dormant Pruning Window",
      "phi_days": 21,
      "ipm_recommendations": "Prune strictly in dry weather; sanitize shears between vines; avoid trunk moisture stress.",
      "monitoring_guide": "Audit tagged vines weekly through veraison for sudden apoplexy or berry spotting.",
      "associated_crops": ["Grapes"]
    },
    "grasshopper_locust": {
      "id": "grasshopper_locust",
      "condition": "Grasshopper & Locust Defoliator (Hieroglyphus / Schistocerca)",
      "vernacular": "\u091f\u093f\u0921\u094d\u0921\u093e \u0915\u0940\u091f",
      "scientific_name": "Hieroglyphus banian / Acrididae",
      "category": "Orthopteran Chewing Pest",
      "severity": "High",
      "risk_score": 65,
      "confidence": 0.92,
      "immediate_action": "Ragged marginal leaf feeding from grasshoppers/locusts. Treat grassy bunds and field borders during cool early morning before adults disperse.",
      "organic_treatment": "Metarhizium acridum biopesticide spray or NSKE 5% perimeter crop deterrent.",
      "chemical_treatment": "Chlorpyrifos 20% EC @ 2.0 ml/L OR Lambda-cyhalothrin 5% EC @ 1.0 ml/L along borders.",
      "dosage": "1.0 L/ha perimeter strip spray in morning stillness",
      "spray_window": "Dawn 05:45 AM - 08:00 AM (Low insect mobility)",
      "phi_days": 14,
      "ipm_recommendations": "Deep plough field bunds after harvest to expose buried egg pods to sun and bird predation.",
      "monitoring_guide": "Walk field edges every 2 days at dawn to count flush hopper counts per square meter.",
      "associated_crops": ["Paddy", "Rice", "Maize", "Millet", "Sorghum", "Sugarcane", "Cotton"]
    },
    "leaf_beetle": {
      "id": "leaf_beetle",
      "condition": "Leaf Beetle & Weevil Pest (Chrysomelidae / Curculionidae)",
      "vernacular": "\u092a\u0924\u094d\u0924\u0940 \u092d\u0943\u0902\u0917 / \u0918\u0941\u0928 \u0915\u0940\u091f",
      "scientific_name": "Dicladispa armigera / Aulacophora spp.",
      "category": "Coleopteran Defoliating Pest",
      "severity": "Moderate",
      "risk_score": 60,
      "confidence": 0.93,
      "immediate_action": "Shot-hole and windowpane leaf feeding caused by foliage beetles/weevils. Spray uniformly over tender flush shoots.",
      "organic_treatment": "Beauveria bassiana @ 5 g/L + Neem Oil 1500 ppm @ 5 ml/L; clean bund weeds.",
      "chemical_treatment": "Chlorantraniliprole 18.5% SC @ 0.4 ml/L OR Lambda-cyhalothrin 5% EC @ 1.0 ml/L.",
      "dosage": "200 ml in 500 L water per hectare",
      "spray_window": "Early Morning or Late Evening (Low wind)",
      "phi_days": 14,
      "ipm_recommendations": "Hand-collect clustered egg masses in nurseries; eliminate cucurbit/solanaceous volunteer weeds.",
      "monitoring_guide": "Examine new upper leaf flushes after 4 days for fresh feeding holes.",
      "associated_crops": ["Rice", "Brinjal", "Cucumber", "Pumpkin", "Beans", "Potato", "Soybean"]
    },
    "leaf_mold": {
      "id": "leaf_mold",
      "condition": "Tomato Leaf Mold (Passalora fulva)",
      "vernacular": "\u092a\u0924\u094d\u0924\u0940 \u092b\u092b\u0942\u0902\u0926\u0940 \u0930\u094b\u0917",
      "scientific_name": "Passalora fulva (Fulvia fulva)",
      "category": "Fungal Foliar Hyphomycete",
      "severity": "Moderate",
      "risk_score": 60,
      "confidence": 0.91,
      "immediate_action": "Pale chlorotic spots on upper leaf surface matched with olive-gray velvety mold underneath. Reduce canopy relative humidity below 85%.",
      "organic_treatment": "Potassium bicarbonate @ 3 g/L + prune lower shaded leaves to open airflow.",
      "chemical_treatment": "Chlorothalonil 75% WP @ 2.0 g/L OR Azoxystrobin + Difenoconazole @ 1.0 ml/L.",
      "dosage": "1.0 kg Chlorothalonil in 500 L water per hectare",
      "spray_window": "Morning 07:00 AM - 09:30 AM",
      "phi_days": 7,
      "ipm_recommendations": "Irrigate only at root zone early in the day; stake plants and increase polyhouse ventilation.",
      "monitoring_guide": "Check underside of lower leaves every 3 days for active olive spore patches.",
      "associated_crops": ["Tomato"]
    },
    "leaf_scorch": {
      "id": "leaf_scorch",
      "condition": "Leaf Scorch / Rice Scald (Diplocarpon / Microdochium)",
      "vernacular": "\u092a\u0924\u094d\u0924\u0940 \u091d\u0941\u0932\u0938\u093e / \u0938\u094d\u0915\u093e\u0932\u094d\u0921 \u0930\u094b\u0917",
      "scientific_name": "Diplocarpon earlianum / Microdochium albescens",
      "category": "Fungal Foliar Necrosis",
      "severity": "Moderate",
      "risk_score": 62,
      "confidence": 0.96,
      "immediate_action": "Zoned reddish-brown scorching blotches advancing from leaf tips/margins. Drain excess paddy water if stagnating and protect healthy flush.",
      "organic_treatment": "Copper Oxychloride 50% WP @ 2.5 g/L + remove severely scorched lower leaves.",
      "chemical_treatment": "Mancozeb 75% WP @ 2.5 g/L OR Carbendazim + Mancozeb @ 2.0 g/L.",
      "dosage": "1.0 kg per hectare in 500 L water",
      "spray_window": "Morning 07:00 AM - 10:00 AM",
      "phi_days": 14,
      "ipm_recommendations": "Avoid excessive dense plant populations and excess urea nitrogen; burn heavily blighted crop trash.",
      "monitoring_guide": "Re-check tips and water-line leaves in 4 days for lesion boundary expansion.",
      "associated_crops": ["Rice", "Paddy", "Strawberry"]
    },
    "mosaic_virus": {
      "id": "mosaic_virus",
      "condition": "Mosaic Virus Complex (Tobamovirus / Cassava Mosaic)",
      "vernacular": "\u092e\u094b\u091c\u093c\u0947\u0915 \u0935\u093f\u0937\u093e\u0923\u0941 \u0930\u094b\u0917",
      "scientific_name": "Tobacco / Tomato / Cassava Mosaic Virus",
      "category": "Viral Vector & Mechanical Pathogen",
      "severity": "High",
      "risk_score": 74,
      "confidence": 0.89,
      "immediate_action": "Mottled light-green and dark-green mosaic patches with leaf distortion. Rogue severely infected plants early and sanitize tools cleanly.",
      "organic_treatment": "Uproot and bury source plants; spray skimmed milk 10% before transplanting & Neem Oil @ 5 ml/L.",
      "chemical_treatment": "Imidacloprid 17.8% SL @ 0.5 ml/L OR Acetamiprid 20% SP @ 0.3 g/L for vector control.",
      "dosage": "100 ml Imidacloprid in 300 L water/ha to curb aphid/whitefly transmission",
      "spray_window": "Early Morning 06:30 AM - 08:30 AM",
      "phi_days": 14,
      "ipm_recommendations": "Select certified virus-free seedlings/cuttings; wash hands with soap after handling diseased stems.",
      "monitoring_guide": "Inspect neighboring plants 3 days post-roguing for new puckered shoot tips.",
      "associated_crops": ["Tomato", "Cassava", "Sugarcane", "Pigeonpeas", "Chilli", "Cucumber"]
    },
    "rice_blast": {
      "id": "rice_blast",
      "condition": "Rice & Millet Blast (Magnaporthe oryzae)",
      "vernacular": "\u0927\u093e\u0928 \u0915\u093e \u091d\u094b\u0902\u0915\u093e / \u092c\u094d\u0932\u093e\u0938\u094d\u091f \u0930\u094b\u0917",
      "scientific_name": "Magnaporthe oryzae (Pyricularia oryzae)",
      "category": "Critical Fungal Cereal Pathogen",
      "severity": "Critical",
      "risk_score": 84,
      "confidence": 0.96,
      "immediate_action": "CRITICAL: Spindle/diamond gray-centered lesions with brown halos detected. Protect flag leaf and panicle neck emergence immediately!",
      "organic_treatment": "Pseudomonas fluorescens @ 10 g/L foliar spray; split remaining nitrogen top-dressing.",
      "chemical_treatment": "Tricyclazole 75% WP @ 0.6 g/L OR Isoprothiolane 40% EC @ 1.5 ml/L.",
      "dosage": "300 g Tricyclazole 75% WP per hectare in 500 L water",
      "spray_window": "Early Morning 06:30 AM - 09:00 AM (Pre-booting critical window)",
      "phi_days": 21,
      "ipm_recommendations": "Avoid heavy single urea doses; maintain continuous shallow submergence during critical vegetative/neck stages.",
      "monitoring_guide": "Scout top 3 leaves and panicle collars every 3 days until milky grain stage.",
      "associated_crops": ["Rice", "Paddy", "Finger Millet", "Maize", "Barley"]
    },
    "slug_snail_pest": {
      "id": "slug_snail_pest",
      "condition": "Slug & Snail Pest (Gastropoda Mollusc)",
      "vernacular": "\u0918\u094b\u0902\u0918\u093e / \u0938\u094d\u0932\u0917 \u0915\u0940\u091f",
      "scientific_name": "Deroceras / Pomacea / Helix spp.",
      "category": "Gastropod Nocturnal Defoliator",
      "severity": "Moderate",
      "risk_score": 56,
      "confidence": 0.95,
      "immediate_action": "Irregular rasped holes with silvery slime trails on damp lower seedlings. Scatter iron-phosphate bait around damp crop borders at dusk.",
      "organic_treatment": "Diatomaceous earth perimeter dust, copper tape barriers, or shallow yeast traps at dusk.",
      "chemical_treatment": "Iron Phosphate bait pellets @ 5 kg/ha OR Metaldehyde 2.5% DP spot barrier on wet bunds.",
      "dosage": "5 kg pellets/ha broadcast evenly along damp row borders at dusk",
      "spray_window": "Dusk / Evening (Before nocturnal foraging peak)",
      "phi_days": 7,
      "ipm_recommendations": "Clear wet debris/boards harboring daytime slugs; encourage ducks/ground beetles in paddy plots.",
      "monitoring_guide": "Check under damp mulch and bait stations at dawn every 48 hours.",
      "associated_crops": ["Rice", "Cabbage", "Lettuce", "Strawberry", "Tomato", "Soybean"]
    },
    "spider_mites": {
      "id": "spider_mites",
      "condition": "Two-Spotted Spider Mites (Tetranychus urticae)",
      "vernacular": "\u0932\u093e\u0932 \u092e\u0915\u0921\u093c\u0940 / \u092e\u093e\u0907\u091f \u0915\u0940\u091f",
      "scientific_name": "Tetranychus urticae / Mononychellus",
      "category": "Acari Sap-Sucking Mite Pest",
      "severity": "High",
      "risk_score": 68,
      "confidence": 0.93,
      "immediate_action": "Fine yellow speckling/bronzing and silk webbing underneath hot, dusty leaves. Angle spray nozzles upwards onto leaf undersides.",
      "organic_treatment": "Wettable Sulphur 80% WP @ 2.0 g/L + high-pressure morning water wash or Neem Oil 1500 ppm.",
      "chemical_treatment": "Spiromesifen 22.9% SC @ 1.0 ml/L OR Abamectin 1.9% EC @ 0.5 ml/L.",
      "dosage": "400-500 ml Spiromesifen in 500 L water covering leaf undersides",
      "spray_window": "Early Morning or Cool Evening (Avoid sulphur >35C)",
      "phi_days": 14,
      "ipm_recommendations": "Avoid broad-spectrum pyrethroids that wipe out predatory Phytoseiulus mites; keep farm roads dust-free.",
      "monitoring_guide": "Examine leaf undersides with 10x hand lens in 4 days for newly hatched nymphs.",
      "associated_crops": ["Tomato", "Cassava", "Brinjal", "Cotton", "Okra", "Strawberry", "Beans"]
    },
    "tungro_viral": {
      "id": "tungro_viral",
      "condition": "Rice Tungro Virus (RTBV / RTSV Complex)",
      "vernacular": "\u0927\u093e\u0928 \u0915\u093e \u091f\u0941\u0902\u0917\u0930\u094b \u0935\u093f\u0937\u093e\u0923\u0941 \u0930\u094b\u0917",
      "scientific_name": "Rice Tungro Bacilliform & Spherical Virus",
      "category": "Viral Paddy Pathogen (Leafhopper Vector)",
      "severity": "Critical",
      "risk_score": 82,
      "confidence": 0.99,
      "immediate_action": "CRITICAL: Yellow-orange leaf discoloration from tip downward and stunted tillering detected. Rogue infected hills and suppress Green Leafhopper immediately!",
      "organic_treatment": "Uproot and bury stunted yellow-orange hills; deploy light traps + Neem oil 1500 ppm @ 5 ml/L.",
      "chemical_treatment": "Thiamethoxam 25% WG @ 0.3 g/L OR Buprofezin 25% SC @ 1.5 ml/L against Nephotettix leafhoppers.",
      "dosage": "150 g Thiamethoxam per hectare in 500 L water",
      "spray_window": "Morning 07:00 AM - 09:30 AM",
      "phi_days": 21,
      "ipm_recommendations": "Plant tungro-tolerant rice varieties; synchronize sowing across village plots; plow stubbles promptly.",
      "monitoring_guide": "Sweep-net scout 10 hills every 3 days for Green Leafhopper adults/nymphs.",
      "associated_crops": ["Rice", "Paddy"]
    },
    "non_crop": {
      "id": "non_crop",
      "condition": "Non-Agricultural Specimen / Foreign Object",
      "vernacular": "\u0917\u0948\u0930-\u0915\u0943\u0937\u093f \u0935\u0938\u094d\u0924\u0941",
      "scientific_name": "Inconclusive Specimen",
      "category": "Image Recognition Filter",
      "severity": "None",
      "risk_score": 0,
      "confidence": 0.991,
      "immediate_action": "Specimen does not contain identifiable crop foliage, stem, or known agricultural pathology symptoms. Please re-scan with a clear, focused foliar photograph.",
      "organic_treatment": "Ensure camera is held 15-20 cm from symptomatic leaf under clear diffuse daytime sunlight.",
      "chemical_treatment": "No agrochemical recommendation applicable.",
      "dosage": "N/A",
      "spray_window": "N/A",
      "phi_days": 0,
      "ipm_recommendations": "Position affected leaves flat against a contrasting neutral background for optimal multi-slice SAHI detection.",
      "monitoring_guide": "Retake foliar photograph showing distinct lesions, margins, or insect colonies.",
      "associated_crops": []
    },
    "alternaria_blight": {
      "id": "alternaria_blight",
      "condition": "Alternaria Leaf Blight / Black Spot (Alternaria brassicae)",
      "vernacular": "अल्टरनेरिया झुलसा / काला धब्बा रोग",
      "scientific_name": "Alternaria brassicae / Alternaria dauci",
      "category": "Fungal Zonate Leaf Blight",
      "severity": "High",
      "risk_score": 70,
      "confidence": 0.92,
      "immediate_action": "Dark concentric target-board spots advancing across lower leaves. Strip severely affected lower blades and apply protectant fungicide.",
      "organic_treatment": "Trichoderma harzianum @ 5 g/L + Neem oil 1500 ppm @ 5 ml/L.",
      "chemical_treatment": "Mancozeb 75% WP @ 2.0 g/L OR Iprodione + Carbendazim @ 1.5 g/L.",
      "dosage": "1.0 kg Mancozeb per hectare in 500 L water",
      "spray_window": "Morning 07:00 AM - 09:30 AM",
      "phi_days": 14,
      "ipm_recommendations": "Treat seed with hot water or Carbendazim; avoid tight shading.",
      "monitoring_guide": "Scout mid-canopy foliage every 4 days after fog or dew.",
      "associated_crops": ["Mustard", "Radish", "Carrot", "Broccoli", "Sunflower", "Cotton"]
    },
    "ascochyta_blight": {
      "id": "ascochyta_blight",
      "condition": "Ascochyta Blight (Ascochyta rabiei / lentis)",
      "vernacular": "एस्कोकाइटा झुलसा रोग",
      "scientific_name": "Ascochyta rabiei / Ascochyta lentis",
      "category": "Pulse Pycnidial Fungal Blight",
      "severity": "High",
      "risk_score": 74,
      "confidence": 0.93,
      "immediate_action": "Concentric pale spots with black pycnidial rings on stems and pods. Spray promptly ahead of cool rain.",
      "organic_treatment": "Trichoderma viride seed dressing @ 4 g/kg + Pseudomonas foliar mist.",
      "chemical_treatment": "Chlorothalonil 75% WP @ 2.0 g/L OR Azoxystrobin + Difenoconazole @ 1.0 ml/L.",
      "dosage": "800 g Chlorothalonil per hectare in 400 L water",
      "spray_window": "Morning 07:00 AM - 10:00 AM",
      "phi_days": 14,
      "ipm_recommendations": "Sow certified pathogen-free seed and bury previous season pulse debris.",
      "monitoring_guide": "Inspect stems and lower stipules after winter rains.",
      "associated_crops": ["Chickpea", "Lentil", "Snow Peas", "Field Pea"]
    },
    "black_sigatoka": {
      "id": "black_sigatoka",
      "condition": "Banana Black Sigatoka (Pseudocercospora fijiensis)",
      "vernacular": "केले का काला सिगाटोका धब्बा रोग",
      "scientific_name": "Pseudocercospora fijiensis",
      "category": "Banana Foliar Ascomycete",
      "severity": "Critical",
      "risk_score": 80,
      "confidence": 0.94,
      "immediate_action": "Dark reddish-brown leaf streaks merging into scorched margins. Trim badly necrotic lower blades and spray systemic fungicide.",
      "organic_treatment": "De-leaf scorched blades cleanly + Bacillus subtilis @ 5 g/L spray.",
      "chemical_treatment": "Propiconazole 25% EC @ 1.0 ml/L + agricultural mineral oil @ 5 ml/L.",
      "dosage": "400 ml Propiconazole in 400 L water/ha across unfurling cigar leaves",
      "spray_window": "Early Morning 06:30 AM - 09:00 AM",
      "phi_days": 14,
      "ipm_recommendations": "Improve trench drainage and wide sucker spacing to dry leaves rapidly.",
      "monitoring_guide": "Check youngest 3 leaves every 5 days for early reddish specks.",
      "associated_crops": ["Banana"]
    },
    "blister_gray_blight": {
      "id": "blister_gray_blight",
      "condition": "Tea Blister, Brown & Gray Blight",
      "vernacular": "फफोला एवं धूसर झुलसा रोग",
      "scientific_name": "Exobasidium vexans / Pestalotiopsis theae",
      "category": "Plantation Shoot & Leaf Blight",
      "severity": "High",
      "risk_score": 68,
      "confidence": 0.91,
      "immediate_action": "Sunken translucent blister or gray-brown patches on tender plucking shoots. Pluck affected shoots and spray protectant.",
      "organic_treatment": "Shade-tree lopping (40% light) + Trichoderma bio-protectant.",
      "chemical_treatment": "Hexaconazole 5% EC @ 1.5 ml/L OR Copper Oxychloride 50% WP @ 2.5 g/L.",
      "dosage": "500 L spray volume per hectare across plucking table",
      "spray_window": "Morning immediately post-plucking",
      "phi_days": 7,
      "ipm_recommendations": "Maintain open shade aeration during misty hill mornings.",
      "monitoring_guide": "Audit emerging shoots 5 days post-spray.",
      "associated_crops": ["Tea"]
    },
    "bollworm_pod_borer": {
      "id": "bollworm_pod_borer",
      "condition": "Bollworm & Pod / Fruit Borer (Helicoverpa armigera)",
      "vernacular": "फली छेदक / गूलर सुंडी",
      "scientific_name": "Helicoverpa armigera / Earias / Maruca",
      "category": "Lepidopteran Pod & Fruit Borer",
      "severity": "Critical",
      "risk_score": 82,
      "confidence": 0.92,
      "immediate_action": "Circular entry holes in bolls, fruits, or pods with exposed larval tails. Spray targeted larvicide at dusk.",
      "organic_treatment": "HaNPV viral bio-spray @ 250 LE/ha + pheromone traps @ 5/acre.",
      "chemical_treatment": "Emamectin Benzoate 5% SG @ 0.4 g/L OR Indoxacarb 14.5% SC @ 1.0 ml/L.",
      "dosage": "200 g Emamectin Benzoate in 500 L water/ha",
      "spray_window": "Late Afternoon / Dusk 04:30 PM - 06:30 PM",
      "phi_days": 14,
      "ipm_recommendations": "Install 10 bird perches/acre and African marigold border trap rows.",
      "monitoring_guide": "Inspect 25 pods/squares in 72 hours for clean feed arrest.",
      "associated_crops": ["Cotton", "Chickpea", "Pigeonpeas", "Tomato", "Okra", "Litchi"]
    },
    "botrytis_gray_mold": {
      "id": "botrytis_gray_mold",
      "condition": "Botrytis Gray Mold (Botrytis cinerea)",
      "vernacular": "बोट्राइटिस धूसर फफूंद रोग",
      "scientific_name": "Botrytis cinerea",
      "category": "Fungal Blossom & Fruit Mold",
      "severity": "High",
      "risk_score": 72,
      "confidence": 0.91,
      "immediate_action": "Velvety gray fungal tufts rotting petals, stems, or berries. Carefully remove moldy fruit into closed bag without shaking spores.",
      "organic_treatment": "Trichoderma harzianum @ 5 g/L + open dense lower leaf canopies.",
      "chemical_treatment": "Iprodione 50% WP @ 2.0 g/L OR Azoxystrobin @ 1.0 ml/L.",
      "dosage": "800 g/ha in 400 L water applied during dry sunshine",
      "spray_window": "Morning 07:30 AM - 10:00 AM",
      "phi_days": 7,
      "ipm_recommendations": "Irrigate strictly via drip; avoid evening wet blossoms.",
      "monitoring_guide": "Check shaded flower trusses every 48 hours in cool damp weather.",
      "associated_crops": ["Strawberry", "Castor", "Grapes", "Tomato"]
    },
    "brown_fruit_rot": {
      "id": "brown_fruit_rot",
      "condition": "Brown Rot / Koleroga Fruit Rot (Monilinia / Phytophthora)",
      "vernacular": "भूरा फल सड़न / कोलेरोगा रोग",
      "scientific_name": "Monilinia fructicola / Phytophthora meadii",
      "category": "Orchard & Nut Fruit Rot",
      "severity": "High",
      "risk_score": 73,
      "confidence": 0.90,
      "immediate_action": "Soft expanding brown decay on developing stone fruits, coconut buttons, or arecanut bunches. Pick off mummified fruit and apply protectant.",
      "organic_treatment": "Bordeaux mixture (1%) pre-monsoon + bury all fallen infected fruits.",
      "chemical_treatment": "Captan 50% WP @ 2.0 g/L OR Tebuconazole 25.9% EC @ 1.0 ml/L.",
      "dosage": "1.0 kg Captan in 500 L water directed at fruit bunches",
      "spray_window": "Clear dry morning 07:00 AM - 10:00 AM",
      "phi_days": 14,
      "ipm_recommendations": "Sanitize orchard floor and prune crowded crossing twigs.",
      "monitoring_guide": "Inspect maturing fruit bunches every 3 days during high humidity.",
      "associated_crops": ["Apricot", "Cherry", "Peach", "Plum", "Arecanut", "Cocoa", "Jackfruit"]
    },
    "citrus_canker": {
      "id": "citrus_canker",
      "condition": "Citrus Canker & Melanose (Xanthomonas citri)",
      "vernacular": "सिट्रस कैंकर रोग",
      "scientific_name": "Xanthomonas citri subsp. citri",
      "category": "Bacterial Orchard Canker",
      "severity": "High",
      "risk_score": 71,
      "confidence": 0.92,
      "immediate_action": "Raised corky crater lesions surrounded by bright yellow halos on leaves, twigs, and fruits. Prune infected twigs carefully.",
      "organic_treatment": "Neem oil 1500 ppm @ 5 ml/L to curb leafminer wounds + Pseudomonas spray.",
      "chemical_treatment": "Copper Hydroxide 77% WP @ 2.0 g/L + Streptocycline @ 0.1 g/L.",
      "dosage": "1.0 kg Copper Hydroxide + 50 g Streptocycline per hectare",
      "spray_window": "Morning at new vegetative flush",
      "phi_days": 15,
      "ipm_recommendations": "Control citrus leafminer first since tunnels invite canker bacteria.",
      "monitoring_guide": "Scout emerging shoot flushes 7 days post-spray.",
      "associated_crops": ["Lemon", "Lime", "Orange", "Grapefruit"]
    },
    "clubroot_crown_gall": {
      "id": "clubroot_crown_gall",
      "condition": "Clubroot & Crown Gall Disease",
      "vernacular": "क्लब्रूट / जड़ गांठ रोग",
      "scientific_name": "Plasmodiophora brassicae / Agrobacterium tumefaciens",
      "category": "Root & Collar Gall Disease",
      "severity": "High",
      "risk_score": 74,
      "confidence": 0.90,
      "immediate_action": "Spindle-swollen roots or hard woody collar galls stunting plants. Raise soil pH with lime and do not compost galled roots.",
      "organic_treatment": "Condition soil pH to 7.2-7.4 with agricultural lime + bio-antagonist root dip.",
      "chemical_treatment": "Fluazinam root drench in nursery seedbeds cleanly prior to transplant.",
      "dosage": "Spot nursery drench per label before field setting",
      "spray_window": "Pre-transplant soil preparation",
      "phi_days": 21,
      "ipm_recommendations": "Rotate away from brassicas/hosts for 4 years and disinfect grafting knives.",
      "monitoring_guide": "Inspect nursery seedling roots before field transplanting.",
      "associated_crops": ["Cabbage", "Cauliflower", "Turnip", "Walnut", "Coriander", "Carrot"]
    },
    "coffee_leaf_rust": {
      "id": "coffee_leaf_rust",
      "condition": "Coffee Leaf Rust (Hemileia vastatrix)",
      "vernacular": "कॉफी पत्ती रतुआ रोग",
      "scientific_name": "Hemileia vastatrix",
      "category": "Tropical Plantation Rust Fungus",
      "severity": "High",
      "risk_score": 75,
      "confidence": 0.94,
      "immediate_action": "Bright orange-yellow powdery pustules underneath coffee leaves. Angle nozzles upward to coat abaxial leaf surfaces.",
      "organic_treatment": "0.5-1% Bordeaux mixture pre- and post-monsoon spray.",
      "chemical_treatment": "Copper Oxychloride 50% WP @ 3.0 g/L OR Triadimefon 25% WP @ 1.0 g/L.",
      "dosage": "1.5 kg Copper Oxychloride per hectare targeting leaf undersides",
      "spray_window": "Clear calm morning 07:00 AM - 10:00 AM",
      "phi_days": 21,
      "ipm_recommendations": "Regulate estate overhead shade and apply post-blossom potash.",
      "monitoring_guide": "Check lower shaded branches monthly from pre-monsoon onward.",
      "associated_crops": ["Coffee"]
    },
    "downy_mildew": {
      "id": "downy_mildew",
      "condition": "Downy Mildew (Peronosporaceae Complex)",
      "vernacular": "मृदुरोमिल आसिता / डाउनी मिल्ड्यू",
      "scientific_name": "Plasmopara viticola / Pseudoperonospora cubensis",
      "category": "Oomycete Downy Mildew",
      "severity": "High",
      "risk_score": 74,
      "confidence": 0.93,
      "immediate_action": "Angular pale-yellow upper mosaic patches with purplish-white downy sporulation underneath. Spray promptly before dewy nights.",
      "organic_treatment": "Copper Hydroxide 77% WP @ 2.0 g/L + morning-only root irrigation.",
      "chemical_treatment": "Metalaxyl-M 4% + Mancozeb 64% WP @ 2.5 g/L OR Cymoxanil + Mancozeb.",
      "dosage": "1.25 kg per hectare in 500 L water covering leaf undersides",
      "spray_window": "Morning after dew dries (08:00 AM - 10:30 AM)",
      "phi_days": 10,
      "ipm_recommendations": "Increase spacing/trellis airflow; avoid late-evening overhead watering.",
      "monitoring_guide": "Inspect undersides of lower leaves after 72 hours for white/gray down.",
      "associated_crops": ["Grapes", "Cucumber", "Ash Gourd", "Bitter Gourd", "Bottle Gourd", "Spinach", "Broccoli", "Muskmelon", "Lettuce"]
    },
    "fusarium_wilt": {
      "id": "fusarium_wilt",
      "condition": "Fusarium / Panama Vascular Wilt",
      "vernacular": "उकठा / म्लानि / पनामा विल्ट रोग",
      "scientific_name": "Fusarium oxysporum / Verticillium albo-atrum",
      "category": "Vascular Soilborne Wilt Fungus",
      "severity": "Critical",
      "risk_score": 85,
      "confidence": 0.93,
      "immediate_action": "CRITICAL VASCULAR WILT: One-sided yellowing and sudden daytime flagging with browned stem xylem. Uproot wilted plants cleanly and drench surrounding healthy roots.",
      "organic_treatment": "Trichoderma viride / harzianum @ 2.5 kg/ha enriched in 100 kg compost around root zones.",
      "chemical_treatment": "Carbendazim 50% WP @ 2.0 g/L basal root-zone drench around neighboring healthy hills.",
      "dosage": "100-150 ml Carbendazim solution drenched per healthy adjacent root zone",
      "spray_window": "Immediate root-zone drench at soil moisture",
      "phi_days": 21,
      "ipm_recommendations": "Practice 3-year non-host rotation, summer solarization, and sow wilt-resistant cultivars.",
      "monitoring_guide": "Check neighboring row plants every 3 days for midday leaf drooping.",
      "associated_crops": ["Chickpea", "Cotton", "Banana", "Watermelon", "Ash Gourd", "Guava", "Eggplant", "Lentil"]
    },
    "leaf_curl_virus": {
      "id": "leaf_curl_virus",
      "condition": "Leaf Curl Virus (Begomovirus Complex)",
      "vernacular": "पत्ती मरोड़ / पर्ण कुंचन विषाणु रोग",
      "scientific_name": "Chilli / Cotton / Tomato Leaf Curl Begomovirus",
      "category": "Viral Puckering & Leaf Curl",
      "severity": "High",
      "risk_score": 78,
      "confidence": 0.92,
      "immediate_action": "Upward boat-shaped puckering, vein thickening, and stunted rosette tops. Rogue early curled plants first and suppress whitefly vectors.",
      "organic_treatment": "Uproot severely curled hills + yellow sticky traps (10/acre) + Neem oil 5 ml/L.",
      "chemical_treatment": "Imidacloprid 17.8% SL @ 0.5 ml/L OR Diafenthiuron 50% WP @ 1.0 g/L.",
      "dosage": "200 ml Imidacloprid in 400 L water targeting young shoot undersides",
      "spray_window": "Early Morning 06:30 AM - 08:30 AM",
      "phi_days": 14,
      "ipm_recommendations": "Raise nursery seedlings under 40-mesh insect-proof net with sorghum border strips.",
      "monitoring_guide": "Check tender shoot tips for adult whiteflies after 72 hours.",
      "associated_crops": ["Chili", "Cotton", "Tomato", "Papaya", "Lemon"]
    },
    "leaf_miner_pest": {
      "id": "leaf_miner_pest",
      "condition": "Leaf Miner Larval Galleries (Liriomyza / Phyllocnistis)",
      "vernacular": "पत्ती सुरंगी कीट",
      "scientific_name": "Liriomyza trifolii / Phyllocnistis citrella",
      "category": "Dipteran / Lepidopteran Leaf Miner",
      "severity": "Moderate",
      "risk_score": 56,
      "confidence": 0.91,
      "immediate_action": "Silvery winding serpentine tunnels etched between upper & lower epidermis. Apply translaminar larvicide rather than contact sprays.",
      "organic_treatment": "NSKE 5% or Neem Oil 1500 ppm @ 5 ml/L + conserve Diglyphus parasitoids.",
      "chemical_treatment": "Abamectin 1.9% EC @ 0.5 ml/L OR Spinosad 45% SC @ 0.3 ml/L.",
      "dosage": "250 ml Abamectin per hectare in 500 L water",
      "spray_window": "Morning 07:00 AM - 10:00 AM",
      "phi_days": 7,
      "ipm_recommendations": "Pluck badly mined lower cotyledon leaves; use yellow sticky traps.",
      "monitoring_guide": "Inspect fresh young flush 5 days post-spray for new translucent mines.",
      "associated_crops": ["Coffee", "Lemon", "Orange", "Ash Gourd", "Tomato", "Cucumber", "Peas"]
    },
    "mealybug_scale": {
      "id": "mealybug_scale",
      "condition": "Mealybug & Scale Insect Colony",
      "vernacular": "मिलीबग / शल्क कीट",
      "scientific_name": "Phenacoccus solenopsis / Planococcus citri",
      "category": "Waxy Sap-Sucking Insect",
      "severity": "High",
      "risk_score": 68,
      "confidence": 0.91,
      "immediate_action": "Cottony white waxy masses or armored scale bumps along stems & fruits. Always add wetting agent to cut waxy shield.",
      "organic_treatment": "Grease/polythene trunk banding to stop protective ants + Verticillium lecanii @ 5 g/L.",
      "chemical_treatment": "Buprofezin 25% SC @ 1.5 ml/L + non-ionic surfactant (1 ml/L).",
      "dosage": "750 ml Buprofezin + surfactant in 500 L water/ha",
      "spray_window": "Early Morning high-volume stem & fruit coverage",
      "phi_days": 14,
      "ipm_recommendations": "Control black attendant ants and release Cryptolaemus montrouzieri beetles.",
      "monitoring_guide": "Inspect stem nodes and fruit crevices in 7 days for crawling nymphs.",
      "associated_crops": ["Custard Apple", "Pineapple", "Papaya", "Cotton", "Mango", "Lemon", "Guava"]
    },
    "nitrogen_deficiency": {
      "id": "nitrogen_deficiency",
      "condition": "Nitrogen & Chlorotic Nutrient Stress",
      "vernacular": "नाइट्रोजन एवं पोषक तत्व की कमी",
      "scientific_name": "Abiotic Chlorotic Stress",
      "category": "Abiotic Nutrient Chlorosis",
      "severity": "Moderate",
      "risk_score": 45,
      "confidence": 0.90,
      "immediate_action": "Uniform pale-yellow chlorosis on older lower leaves without fungal spores. Do NOT waste fungicide — schedule nitrogen/micronutrient top-dressing.",
      "organic_treatment": "Vermicompost soil enrichment + Azotobacter / Rhizobium biofertilizer.",
      "chemical_treatment": "Foliar Urea (1-2%) OR Nano-Urea @ 2.0 ml/L with adequate soil moisture.",
      "dosage": "10 g/L Urea OR 2 ml/L Nano-Urea foliar spray at vegetative stage",
      "spray_window": "Early Morning or Cool Evening (Moist root zone)",
      "phi_days": 0,
      "ipm_recommendations": "Split nitrogen doses cleanly across basal, tillering, and panicle initiation.",
      "monitoring_guide": "Observe upper flush chlorophyll greening within 5 days.",
      "associated_crops": ["Wheat", "Rice", "Maize", "Sugarcane", "Chili", "Lemon"]
    },
    "peach_leaf_curl": {
      "id": "peach_leaf_curl",
      "condition": "Peach & Stone-Fruit Leaf Curl (Taphrina deformans)",
      "vernacular": "आड़ू पत्ती मरोड़ फफूंद रोग",
      "scientific_name": "Taphrina deformans",
      "category": "Fungal Leaf Blister & Curl",
      "severity": "High",
      "risk_score": 66,
      "confidence": 0.93,
      "immediate_action": "Reddish fleshy puckered blisters curling stone-fruit leaves. Hand-pick badly blistered leaves now; mark tree for dormant winter bud-swell spray.",
      "organic_treatment": "Strip deformed blisters early + liquid seaweed/zinc foliar support for healthy summer regrowth.",
      "chemical_treatment": "Copper Oxychloride 50% WP @ 3.0 g/L OR Chlorothalonil @ 2.0 g/L at dormant bud swell.",
      "dosage": "High-volume dormant trunk & bud spray cleanly before spring bud crack",
      "spray_window": "Dormant late-winter bud swell (Preventive next cycle)",
      "phi_days": 14,
      "ipm_recommendations": "Avoid spring fungicides once blisters fully form; maintain tree vigor & irrigation.",
      "monitoring_guide": "Monitor emerging summer foliage for clean unblistered growth.",
      "associated_crops": ["Peach", "Apricot", "Plum", "Almond"]
    },
    "phytophthora_blight_rot": {
      "id": "phytophthora_blight_rot",
      "condition": "Phytophthora Wilt, Quick Wilt & Pod Rot",
      "vernacular": "फाइटोफ्थोरा त्वरित म्लानि / सड़न रोग",
      "scientific_name": "Phytophthora capsici / colocasiae / palmivora",
      "category": "Oomycete Foot & Collar Rot",
      "severity": "Critical",
      "risk_score": 84,
      "confidence": 0.92,
      "immediate_action": "CRITICAL: Water-soaked blackened stem collar / quick wilt / pod rot. Cut surface drainage trenches around waterlogged beds immediately!",
      "organic_treatment": "Trichoderma harzianum slurry @ 10 g/L collar drench + mulch splash barrier.",
      "chemical_treatment": "Metalaxyl-M + Mancozeb @ 2.5 g/L collar drench + foliar protectant.",
      "dosage": "2.5 g/L basal collar drench & lower canopy protection",
      "spray_window": "Immediate post-rain drainage clearance",
      "phi_days": 14,
      "ipm_recommendations": "Raise beds above monsoon water table and apply mulch cleanly around collars.",
      "monitoring_guide": "Check collar bark daily during prolonged wet spells.",
      "associated_crops": ["Black Pepper", "Taro", "Cocoa", "Eggplant", "Mango", "Orange", "Ginger"]
    },
    "planthopper_leafhopper": {
      "id": "planthopper_leafhopper",
      "condition": "Planthopper, Jassid & Mirid Bug (BPH / Helopeltis)",
      "vernacular": "फुदका / जैसिड / टी मॉस्किटो कीट",
      "scientific_name": "Nilaparvata lugens / Amrasca / Helopeltis",
      "category": "Hemipteran Hopper & Mirid Vector",
      "severity": "High",
      "risk_score": 76,
      "confidence": 0.91,
      "immediate_action": "Sap-sucking hoppers/jassids/mirids causing hopperburn & necrotic punctures. Aim spray directly into culm base above waterline.",
      "organic_treatment": "Drain paddy water for 3 days + Neem Oil 1500 ppm @ 5 ml/L + light traps.",
      "chemical_treatment": "Pymetrozine 50% WG @ 0.6 g/L OR Dinotefuran 20% SG @ 0.4 g/L.",
      "dosage": "300 g Pymetrozine in 500 L water aimed at lower stem bases",
      "spray_window": "Early Morning 06:30 AM - 09:00 AM",
      "phi_days": 14,
      "ipm_recommendations": "Never spray synthetic pyrethroids cleanly over paddy (triggers BPH resurgence).",
      "monitoring_guide": "Tap 10 hills in 4 days; keep hopper count under 5/hill.",
      "associated_crops": ["Rice", "Paddy", "Cotton", "Tea", "Cashew", "Mango"]
    },
    "purple_blotch_blight": {
      "id": "purple_blotch_blight",
      "condition": "Onion & Garlic Purple Blotch / Stemphylium Blight",
      "vernacular": "बैंगनी धब्बा / झुलसा रोग",
      "scientific_name": "Alternaria porri / Stemphylium vesicarium",
      "category": "Allium Foliar Blotch Blight",
      "severity": "High",
      "risk_score": 72,
      "confidence": 0.89,
      "immediate_action": "Sunken elliptical purple-centered lesions blighting hollow Allium leaves. Always mix sticker-spreader so fungicide clings cleanly.",
      "organic_treatment": "Trichoderma viride @ 5 g/L + concurrently suppress onion thrips scarring.",
      "chemical_treatment": "Mancozeb 75% WP @ 2.5 g/L OR Tebuconazole + Trifloxystrobin + sticker (0.5 ml/L).",
      "dosage": "1.25 kg Mancozeb + surfactant per hectare in 500 L water",
      "spray_window": "Morning after dew evaporates",
      "phi_days": 14,
      "ipm_recommendations": "Control thrips feeding wounds early and rotate Alliums cleanly every 3 years.",
      "monitoring_guide": "Inspect newly emerged central spear blades every 5 days.",
      "associated_crops": ["Onion", "Garlic"]
    },
    "red_rot_stalk_rot": {
      "id": "red_rot_stalk_rot",
      "condition": "Red Rot, Sett Rot & Stalk Rot Complex",
      "vernacular": "लाल सड़न / तना सड़न रोग",
      "scientific_name": "Colletotrichum falcatum / Ceratocystis paradoxa",
      "category": "Fungal Stalk & Pith Rot",
      "severity": "Critical",
      "risk_score": 82,
      "confidence": 0.92,
      "immediate_action": "CRITICAL STALK ROT: Sour alcoholic odor and brick-red pith with white bands inside split stalks. Rogue affected stools immediately.",
      "organic_treatment": "Dip healthy seed setts in Trichoderma harzianum slurry (10 g/L) before planting.",
      "chemical_treatment": "Carbendazim 50% WP @ 1.0 g/L localized soil trench drench around rogue pits.",
      "dosage": "1.0 g/L drench cleanly around removed stool margins",
      "spray_window": "Immediate rogueing & drainage maintenance",
      "phi_days": 21,
      "ipm_recommendations": "Do not ratoon red-rot infected fields; select healthy seed cane nurseries.",
      "monitoring_guide": "Split suspect yellowing stalks weekly across perimeter bunds.",
      "associated_crops": ["Sugarcane", "Maize", "Jute", "Sorghum"]
    },
    "sclerotinia_stem_rot": {
      "id": "sclerotinia_stem_rot",
      "condition": "Sclerotinia White Mold & Stem Rot",
      "vernacular": "स्क्लेरोटिनिया सफेद सड़न रोग",
      "scientific_name": "Sclerotinia sclerotiorum",
      "category": "Fungal White Mold Stem Rot",
      "severity": "Critical",
      "risk_score": 80,
      "confidence": 0.92,
      "immediate_action": "CRITICAL WHITE MOLD: Bleached papery stems packed with cottony white mycelium and black pellet sclerotia. Suspend excess irrigation cleanly.",
      "organic_treatment": "Treat pre-plant soil trash with Trichoderma / Coniothyrium bio-antagonists.",
      "chemical_treatment": "Carbendazim 50% WP @ 1.0 g/L OR Boscalid/Tebuconazole directed at early bloom stems.",
      "dosage": "500 g Carbendazim in 500 L water coating lower stem forks & petals",
      "spray_window": "Dry morning bloom-drop timing",
      "phi_days": 21,
      "ipm_recommendations": "Deep-plow sclerotia post-harvest and rotate cleanly with non-host cereals for 3 years.",
      "monitoring_guide": "Inspect lower branching stems 7 days post-spray for bleached girdling.",
      "associated_crops": ["Canola", "Mustard", "Soybean", "Chickpea", "Lettuce"]
    },
    "smut_bunt": {
      "id": "smut_bunt",
      "condition": "Smut, Loose Smut, Karnal Bunt & Ergot",
      "vernacular": "कंडुआ / करनाल बंट / अर्गट रोग",
      "scientific_name": "Ustilago / Sporisorium scitamineum / Tilletia indica",
      "category": "Earhead & Panicle Smut Fungus",
      "severity": "High",
      "risk_score": 74,
      "confidence": 0.93,
      "immediate_action": "Blackened powdery smut whips or sooty earheads detected. Bag infected heads BEFORE cutting & burning so wind does not scatter spores.",
      "organic_treatment": "Gently cover smut whips in paper bags, cut off, burn safely away from field.",
      "chemical_treatment": "Tebuconazole 2% DS @ 1.5 g/kg seed treatment OR Carboxin + Thiram before sowing.",
      "dosage": "Pre-sowing seed dressing @ 1.5-2.0 g per kg seed",
      "spray_window": "Quiet calm air bagging / Pre-sowing seed treatment",
      "phi_days": 21,
      "ipm_recommendations": "Always source certified smut-free seed and rouge early smut whips cleanly.",
      "monitoring_guide": "Walk rows weekly during heading/booting before spore membranes rupture.",
      "associated_crops": ["Sugarcane", "Barley", "Wheat", "Sorghum", "Oats", "Pearl Millet"]
    },
    "sooty_mold": {
      "id": "sooty_mold",
      "condition": "Sooty Mold Honeydew Fungus (Capnodium)",
      "vernacular": "काला कालिख फफूंद रोग",
      "scientific_name": "Capnodium / Meliola spp.",
      "category": "Epiphytic Honeydew Fungal Coating",
      "severity": "Moderate",
      "risk_score": 52,
      "confidence": 0.94,
      "immediate_action": "Black papery fungus blocking sunlight across leaves. Fungus grows strictly on sugary honeydew — target aphids, scales, or hoppers underneath!",
      "organic_treatment": "Spray soluble starch 2% + Neem Oil 1500 ppm @ 5 ml/L to flake soot off cleanly.",
      "chemical_treatment": "Imidacloprid 17.8% SL @ 0.4 ml/L ONLY if live honeydew-excreting insects persist.",
      "dosage": "Wash leaves with starch/soap spray; 200 ml/ha Imidacloprid for sap pests",
      "spray_window": "Morning 07:00 AM - 09:30 AM",
      "phi_days": 10,
      "ipm_recommendations": "Check underside of canopy directly above black foliage for scale/mealybug sources.",
      "monitoring_guide": "Verify flaking of black film within 7 days after stopping honeydew.",
      "associated_crops": ["Mango", "Sapota", "Lemon", "Orange", "Guava"]
    },
    "thrips_pest": {
      "id": "thrips_pest",
      "condition": "Thrips Sap-Rasping Infestation",
      "vernacular": "थ्रिप्स / चूरडा कीट",
      "scientific_name": "Thrips tabaci / Scirtothrips dorsalis",
      "category": "Thysanopteran Rasping Pest",
      "severity": "High",
      "risk_score": 66,
      "confidence": 0.90,
      "immediate_action": "Silvery streaked undersides and upward cup-shaped curling on tender shoots. Apply translaminar spray into tight shoot/flower folds.",
      "organic_treatment": "Blue sticky traps (8-10/acre) + Neem oil 1500 ppm @ 5 ml/L.",
      "chemical_treatment": "Spinosad 45% SC @ 0.3 ml/L OR Fipronil 5% SC @ 1.5 ml/L.",
      "dosage": "150 ml Spinosad in 500 L water targeting inner whorls & blooms",
      "spray_window": "Calm afternoon (Protect foraging honeybees)",
      "phi_days": 10,
      "ipm_recommendations": "Reflective straw/silver mulch deters alighting thrips; conserve pirate bugs.",
      "monitoring_guide": "Tap blooms gently over white card 4 days post-spray to count thrips.",
      "associated_crops": ["Chili", "Onion", "Garlic", "Cotton", "Tea", "Capsicum"]
    },
    "white_rust": {
      "id": "white_rust",
      "condition": "Crucifer White Rust / Staghead (Albugo candida)",
      "vernacular": "सफेद रतुआ / श्वेत किट्ट रोग",
      "scientific_name": "Albugo candida",
      "category": "Oomycete Crucifer Blister Rust",
      "severity": "High",
      "risk_score": 70,
      "confidence": 0.92,
      "immediate_action": "Chalky raised white pustules underneath brassica foliage. Treat promptly before flowers twist into swollen 'stagheads'.",
      "organic_treatment": "0.8% Bordeaux spray cleanly under leaves + remove malformed stagheads.",
      "chemical_treatment": "Metalaxyl-M 4% + Mancozeb 64% WP @ 2.0 g/L foliar spray.",
      "dosage": "1.0 kg per hectare in 500 L water covering undersides",
      "spray_window": "Morning dry hours ahead of winter mist",
      "phi_days": 14,
      "ipm_recommendations": "Remove wild mustard weed hosts and sow resistant Brassica varieties.",
      "monitoring_guide": "Inspect flowering racemes and lower leaves every 5 days.",
      "associated_crops": ["Mustard", "Radish", "Turnip", "Cauliflower", "Cabbage"]
    },
    "whitefly_vector": {
      "id": "whitefly_vector",
      "condition": "Whitefly Virus Vector (Bemisia tabaci)",
      "vernacular": "सफेद मक्खी कीट",
      "scientific_name": "Bemisia tabaci / Trialeurodes vaporariorum",
      "category": "Hemipteran Whitefly Vector",
      "severity": "High",
      "risk_score": 74,
      "confidence": 0.90,
      "immediate_action": "Clouds of tiny white moth-like flies underneath leaves transmitting curl/mosaic viruses. Spray upwards at dawn while insects rest coolly.",
      "organic_treatment": "Yellow sticky traps (12/acre) + NSKE 5% or Lecanicillium lecanii spray.",
      "chemical_treatment": "Spiromesifen 22.9% SC @ 1.0 ml/L OR Pyriproxyfen 10% EC + Diafenthiuron.",
      "dosage": "400-500 ml in 500 L water aimed cleanly beneath leaves",
      "spray_window": "Dawn 06:00 AM - 08:00 AM",
      "phi_days": 10,
      "ipm_recommendations": "Do not mix cocktails; plant 2-row cereal barrier around nurseries.",
      "monitoring_guide": "Check 15 undersides after 72 hours for stationary scale-like nymph death.",
      "associated_crops": ["Cotton", "Tomato", "Chili", "Mungbean", "Okra", "Soybean"]
    }
  },
  "crops_104": {
    "rice": {
      "crop": "Rice",
      "disease": "Rice Blast / Sheath Blight",
      "preventive": "Use resistant varieties, maintain proper spacing, avoid overuse of nitrogen, apply Tricyclazole."
    },
    "maize": {
      "crop": "Maize",
      "disease": "Maize Stalk Rot / Fall Armyworm",
      "preventive": "Practice crop rotation, maintain field hygiene, apply Spinetoram for FAW, avoid waterlogging."
    },
    "chickpea": {
      "crop": "Chickpea",
      "disease": "Fusarium Wilt / Ascochyta Blight",
      "preventive": "Use disease-free seeds, treat seeds with Trichoderma, ensure proper field drainage."
    },
    "kidneybeans": {
      "crop": "Kidneybeans",
      "disease": "Bean Rust / Anthracnose",
      "preventive": "Ensure good air circulation, apply appropriate fungicides (Mancozeb), avoid overhead irrigation."
    },
    "pigeonpeas": {
      "crop": "Pigeonpeas",
      "disease": "Sterility Mosaic Disease / Wilt",
      "preventive": "Rogue out infected plants early, use resistant varieties (ICPL 87119), control mite vectors."
    },
    "mothbeans": {
      "crop": "Mothbeans",
      "disease": "Yellow Mosaic Virus",
      "preventive": "Control whitefly population using Neem oil or Imidacloprid, use resistant varieties."
    },
    "mungbean": {
      "crop": "Mungbean",
      "disease": "Mungbean Yellow Mosaic Virus (MYMV)",
      "preventive": "Seed treatment with Imidacloprid, rogue infected plants, control whiteflies."
    },
    "blackgram": {
      "crop": "Blackgram",
      "disease": "Cercospora Leaf Spot / Powdery Mildew",
      "preventive": "Apply wettable sulfur for powdery mildew, use disease-free seeds."
    },
    "lentil": {
      "crop": "Lentil",
      "disease": "Rust / Wilt",
      "preventive": "Seed treatment with Carbendazim, crop rotation with non-legumes, delay sowing slightly if warm."
    },
    "pomegranate": {
      "crop": "Pomegranate",
      "disease": "Bacterial Blight (Oily Spot)",
      "preventive": "Prune infected branches, spray Copper Oxychloride + Streptocycline, maintain orchard sanitation."
    },
    "banana": {
      "crop": "Banana",
      "disease": "Panama Wilt / Black Sigatoka",
      "preventive": "Use tissue-cultured disease-free plantlets, improve drainage, eradicate infected mats."
    },
    "mango": {
      "crop": "Mango",
      "disease": "Powdery Mildew / Anthracnose",
      "preventive": "Spray wettable sulfur before flowering, prune for aeration, spray Carbendazim during fruit set."
    },
    "grapes": {
      "crop": "Grapes",
      "disease": "Downy Mildew / Powdery Mildew",
      "preventive": "Canopy management for aeration, prophylactic spray of Bordeaux mixture, avoid water stagnation."
    },
    "watermelon": {
      "crop": "Watermelon",
      "disease": "Fusarium Wilt / Gummy Stem Blight",
      "preventive": "Long crop rotation, avoid waterlogging, spray Mancozeb."
    },
    "muskmelon": {
      "crop": "Muskmelon",
      "disease": "Powdery Mildew / Downy Mildew",
      "preventive": "Avoid overhead watering, apply sulfur-based fungicides, use resistant cultivars."
    },
    "apple": {
      "crop": "Apple",
      "disease": "Apple Scab / Powdery Mildew",
      "preventive": "Collect and burn fallen leaves, spray Captan or Dodine at bud break, proper pruning."
    },
    "orange": {
      "crop": "Orange",
      "disease": "Citrus Canker / Phytophthora Gummosis",
      "preventive": "Use disease-free nursery stock, prune out infected twigs, apply copper fungicides."
    },
    "papaya": {
      "crop": "Papaya",
      "disease": "Papaya Ring Spot Virus (PRSV)",
      "preventive": "Use netting in nurseries to prevent aphid vectors, rogue infected plants immediately."
    },
    "coconut": {
      "crop": "Coconut",
      "disease": "Bud Rot / Root (Wilt) Disease",
      "preventive": "Apply Bordeaux paste in the crown, ensure drainage, remove heavily infected palms."
    },
    "cotton": {
      "crop": "Cotton",
      "disease": "Cotton Leaf Curl Virus / Bollworm",
      "preventive": "Control whitefly vector, use Bt cotton hybrids, rotate with non-host crops."
    },
    "jute": {
      "crop": "Jute",
      "disease": "Stem Rot / Macrophomina",
      "preventive": "Seed treatment with Carbendazim, ensure good drainage, maintain optimum plant spacing."
    },
    "coffee": {
      "crop": "Coffee",
      "disease": "Coffee Leaf Rust",
      "preventive": "Plant resistant varieties (Chandragiri), apply 0.5% Bordeaux mixture pre and post-monsoon."
    },
    "wheat": {
      "crop": "Wheat",
      "disease": "Yellow Rust / Karnal Bunt",
      "preventive": "Cultivate resistant varieties (HD-2967), avoid excess nitrogen, spray Propiconazole at onset."
    },
    "sugarcane": {
      "crop": "Sugarcane",
      "disease": "Red Rot / Smut",
      "preventive": "Use healthy setts for planting, hot water treatment of setts, crop rotation."
    },
    "mustard": {
      "crop": "Mustard",
      "disease": "White Rust / Alternaria Blight",
      "preventive": "Early sowing, seed treatment with Metalaxyl, spray Mancozeb at 50-60 days."
    },
    "potato": {
      "crop": "Potato",
      "disease": "Late Blight / Early Blight",
      "preventive": "Use certified disease-free seed tubers, spray protective fungicides (Mancozeb/Metalaxyl) before rain."
    },
    "tea": {
      "crop": "Tea",
      "disease": "Blister Blight",
      "preventive": "Pluck at shorter intervals, spray Hexaconazole or Copper fungicides during monsoon."
    },
    "barley": {
      "crop": "Barley",
      "disease": "Stripe Rust / Loose Smut",
      "preventive": "Seed treatment with Vitavax, cultivate resistant varieties."
    },
    "soybean": {
      "crop": "Soybean",
      "disease": "Yellow Mosaic Virus / Charcoal Rot",
      "preventive": "Control whiteflies, seed treatment with Thiram + Carbendazim, maintain soil moisture."
    },
    "sunflower": {
      "crop": "Sunflower",
      "disease": "Alternaria Leaf Blight / Downy Mildew",
      "preventive": "Seed treatment with Metalaxyl, wide spacing, foliar spray of Mancozeb."
    },
    "tomato": {
      "crop": "Tomato",
      "disease": "Late Blight / Tomato Leaf Curl Virus",
      "preventive": "Manage whiteflies, use resistant hybrids (Arka Rakshak), stake plants to keep leaves off soil."
    },
    "onion": {
      "crop": "Onion",
      "disease": "Purple Blotch / Stemphylium Blight",
      "preventive": "Crop rotation, spray Mancozeb + Tricyclazole, ensure good field drainage."
    },
    "sorghum": {
      "crop": "Sorghum",
      "disease": "Grain Smut / Shoot Fly",
      "preventive": "Seed treatment with Thiram, early sowing to escape shoot fly, remove smutted earheads."
    },
    "pearl millet": {
      "crop": "Pearl Millet",
      "disease": "Downy Mildew / Ergot",
      "preventive": "Use certified seeds, steep seeds in 20% salt solution to remove ergot sclerotia."
    },
    "finger millet": {
      "crop": "Finger Millet",
      "disease": "Blast (Leaf, Neck, and Finger)",
      "preventive": "Grow resistant varieties (GPU-28), spray Tricyclazole at heading stage."
    },
    "oats": {
      "crop": "Oats",
      "disease": "Crown Rust / Smut",
      "preventive": "Use resistant varieties, seed treatment, avoid late planting."
    },
    "quinoa": {
      "crop": "Quinoa",
      "disease": "Downy Mildew",
      "preventive": "Ensure wide row spacing for aeration, avoid excessive humidity in canopy, apply copper fungicides."
    },
    "groundnut": {
      "crop": "Groundnut",
      "disease": "Tikka Disease (Leaf Spot) / Collar Rot",
      "preventive": "Seed treatment with Trichoderma, spray Carbendazim + Mancozeb at 30 & 45 DAS."
    },
    "sesame": {
      "crop": "Sesame",
      "disease": "Phyllody / Stem-Root Rot",
      "preventive": "Control leafhopper vector, remove and destroy infected plants, avoid waterlogging."
    },
    "safflower": {
      "crop": "Safflower",
      "disease": "Alternaria Leaf Spot / Wilt",
      "preventive": "Seed treatment with Thiram, crop rotation, foliar spray of Mancozeb."
    },
    "castor": {
      "crop": "Castor",
      "disease": "Botrytis Gray Mold / Wilt",
      "preventive": "Remove infected spikes, defoliate lower leaves for aeration, spray Carbendazim."
    },
    "linseed": {
      "crop": "Linseed",
      "disease": "Rust / Wilt",
      "preventive": "Grow resistant varieties, seed treatment with Carbendazim, avoid sowing in infested fields."
    },
    "canola": {
      "crop": "Canola",
      "disease": "Sclerotinia Stem Rot / Blackleg",
      "preventive": "Use 4-year crop rotation, control weeds, apply fungicides at early bloom if risk is high."
    },
    "cowpea": {
      "crop": "Cowpea",
      "disease": "Cowpea Mosaic Virus / Anthracnose",
      "preventive": "Use virus-free seeds, control aphid vectors, rogue out infected plants."
    },
    "horse gram": {
      "crop": "Horse Gram",
      "disease": "Yellow Mosaic Virus / Root Rot",
      "preventive": "Use resistant varieties, control vectors, avoid water stagnation."
    },
    "fava beans": {
      "crop": "Fava Beans",
      "disease": "Chocolate Spot / Rust",
      "preventive": "Ensure good plant spacing, apply fungicides (e.g., chlorothalonil) during prolonged wet weather."
    },
    "snow peas": {
      "crop": "Snow Peas",
      "disease": "Powdery Mildew / Ascochyta Blight",
      "preventive": "Plant resistant varieties, avoid overhead irrigation, apply sulfur or appropriate fungicides."
    },
    "cabbage": {
      "crop": "Cabbage",
      "disease": "Black Rot / Clubroot",
      "preventive": "Hot water seed treatment, 3-year crop rotation with non-crucifers, maintain soil pH > 7.0 for clubroot."
    },
    "cauliflower": {
      "crop": "Cauliflower",
      "disease": "Damping Off / Black Rot",
      "preventive": "Nursery bed solarization, drench with Copper Oxychloride, avoid field waterlogging."
    },
    "broccoli": {
      "crop": "Broccoli",
      "disease": "Alternaria Leaf Spot / Downy Mildew",
      "preventive": "Apply fungicides like Mancozeb, avoid overhead watering, ensure adequate spacing."
    },
    "spinach": {
      "crop": "Spinach",
      "disease": "Downy Mildew / Leaf Spot",
      "preventive": "Plant resistant varieties, improve air circulation, avoid working in wet fields."
    },
    "lettuce": {
      "crop": "Lettuce",
      "disease": "Bottom Rot / Downy Mildew",
      "preventive": "Plant on raised beds for drainage, increase plant spacing, apply protective fungicides."
    },
    "carrot": {
      "crop": "Carrot",
      "disease": "Alternaria Leaf Blight / Nematodes",
      "preventive": "Crop rotation, solarize soil, spray chlorothalonil at first sign of blight."
    },
    "radish": {
      "crop": "Radish",
      "disease": "White Rust / Alternaria Blight",
      "preventive": "Destroy crop debris, apply Mancozeb, practice crop rotation."
    },
    "beetroot": {
      "crop": "Beetroot",
      "disease": "Cercospora Leaf Spot",
      "preventive": "Plow under crop residues, rotate crops, apply appropriate fungicides when spots appear."
    },
    "turnip": {
      "crop": "Turnip",
      "disease": "Clubroot / Turnip Mosaic Virus",
      "preventive": "Control aphid vectors, maintain soil pH above 6.8, practice long rotations."
    },
    "eggplant": {
      "crop": "Eggplant",
      "disease": "Phomopsis Blight / Little Leaf",
      "preventive": "Control leafhopper vector, use disease-free seeds, treat seeds with hot water."
    },
    "capsicum": {
      "crop": "Capsicum",
      "disease": "Anthracnose / Powdery Mildew",
      "preventive": "Use disease-free seeds, spray Mancozeb or Copper fungicides, manage canopy density."
    },
    "chili": {
      "crop": "Chili",
      "disease": "Leaf Curl Virus / Anthracnose",
      "preventive": "Control thrips and whiteflies, use resistant varieties, spray Copper Oxychloride for fruit rot."
    },
    "cucumber": {
      "crop": "Cucumber",
      "disease": "Downy Mildew / Powdery Mildew",
      "preventive": "Apply fungicides preventatively, ensure good air movement, avoid overhead irrigation."
    },
    "pumpkin": {
      "crop": "Pumpkin",
      "disease": "Powdery Mildew / Mosaic Viruses",
      "preventive": "Control aphid/whitefly vectors, spray sulfur or specialized fungicides for powdery mildew."
    },
    "bottle gourd": {
      "crop": "Bottle Gourd",
      "disease": "Downy Mildew / Anthracnose",
      "preventive": "Improve ventilation via trellising, apply Copper or Mancozeb sprays."
    },
    "bitter gourd": {
      "crop": "Bitter Gourd",
      "disease": "Yellow Mosaic Virus / Downy Mildew",
      "preventive": "Rogue infected plants, control whiteflies, use resistant hybrids."
    },
    "ridge gourd": {
      "crop": "Ridge Gourd",
      "disease": "Downy Mildew / Gummy Stem Blight",
      "preventive": "Trellis plants, apply systemic fungicides during high humidity."
    },
    "sponge gourd": {
      "crop": "Sponge Gourd",
      "disease": "Powdery Mildew / Mosaic Virus",
      "preventive": "Spray wettable sulfur, control vector populations early in the season."
    },
    "ash gourd": {
      "crop": "Ash Gourd",
      "disease": "Fusarium Wilt / Downy Mildew",
      "preventive": "Use clean seeds, avoid waterlogging, spray systemic fungicides."
    },
    "okra": {
      "crop": "Okra",
      "disease": "Yellow Vein Mosaic Virus (YVMV)",
      "preventive": "Plant resistant varieties (e.g., Arka Anamika), control whitefly vector using Imidacloprid."
    },
    "sweet potato": {
      "crop": "Sweet Potato",
      "disease": "Sweet Potato Weevil / Scurf",
      "preventive": "Use pest-free vine cuttings, practice crop rotation, earth-up vines to close soil cracks."
    },
    "yam": {
      "crop": "Yam",
      "disease": "Anthracnose / Yam Mosaic Virus",
      "preventive": "Plant healthy tubers, rogue out infected plants, spray Mancozeb."
    },
    "taro": {
      "crop": "Taro",
      "disease": "Taro Leaf Blight (Phytophthora)",
      "preventive": "Plant on raised beds, use disease-free planting material, spray copper fungicides."
    },
    "garlic": {
      "crop": "Garlic",
      "disease": "Purple Blotch / White Rot",
      "preventive": "Use disease-free cloves, rotate with non-allium crops, apply Mancozeb."
    },
    "ginger": {
      "crop": "Ginger",
      "disease": "Soft Rot (Rhizome Rot) / Bacterial Wilt",
      "preventive": "Select healthy rhizomes, treat with Copper Oxychloride before planting, ensure excellent drainage."
    },
    "turmeric": {
      "crop": "Turmeric",
      "disease": "Leaf Spot / Rhizome Rot",
      "preventive": "Provide good drainage, treat rhizomes with Mancozeb, spray Copper fungicides on foliage."
    },
    "coriander": {
      "crop": "Coriander",
      "disease": "Stem Gall / Powdery Mildew",
      "preventive": "Seed treatment with Thiram, foliar spray of wettable sulfur, avoid late sowing."
    },
    "cumin": {
      "crop": "Cumin",
      "disease": "Wilt / Blight",
      "preventive": "Use disease-free seeds, treat with Trichoderma, spray Mancozeb pre-emptively."
    },
    "fennel": {
      "crop": "Fennel",
      "disease": "Ramularia Blight / Powdery Mildew",
      "preventive": "Spray wettable sulfur, avoid high planting density."
    },
    "fenugreek": {
      "crop": "Fenugreek",
      "disease": "Powdery Mildew / Root Rot",
      "preventive": "Treat seeds with Carbendazim, foliar spray of sulfur fungicides."
    },
    "black pepper": {
      "crop": "Black Pepper",
      "disease": "Quick Wilt (Phytophthora) / Slow Decline",
      "preventive": "Provide good drainage, apply Bordeaux mixture pre-monsoon, apply Neem cake to soil."
    },
    "cardamom": {
      "crop": "Cardamom",
      "disease": "Katte Disease (Mosaic) / Capsule Rot",
      "preventive": "Rogue out Katte-infected plants, spray 1% Bordeaux mixture for capsule rot."
    },
    "clove": {
      "crop": "Clove",
      "disease": "Leaf Rot / Sudden Death",
      "preventive": "Ensure proper drainage, apply protective copper sprays during heavy rains."
    },
    "nutmeg": {
      "crop": "Nutmeg",
      "disease": "Fruit Rot / Leaf Spot",
      "preventive": "Collect and destroy fallen fruits, apply 1% Bordeaux mixture before monsoon."
    },
    "vanilla": {
      "crop": "Vanilla",
      "disease": "Stem Rot / Premature Bean Drop",
      "preventive": "Avoid waterlogging, regulate shade, spray Copper Oxychloride."
    },
    "cocoa": {
      "crop": "Cocoa",
      "disease": "Black Pod / Phytophthora Pod Rot",
      "preventive": "Frequent harvesting, prune for aeration, spray 1% Bordeaux mixture."
    },
    "rubber": {
      "crop": "Rubber",
      "disease": "Abnormal Leaf Fall / Powdery Mildew",
      "preventive": "Prophylactic aerial spray of Copper fungicides, sulfur dusting for powdery mildew."
    },
    "cashew": {
      "crop": "Cashew",
      "disease": "Tea Mosquito Bug / Anthracnose",
      "preventive": "Apply recommended insecticides/fungicides at flushing, flowering, and fruit setting stages."
    },
    "arecanut": {
      "crop": "Arecanut",
      "disease": "Koleroga (Fruit Rot) / Yellow Leaf Disease",
      "preventive": "Spray 1% Bordeaux mixture before monsoon, improve drainage, provide balanced nutrients."
    },
    "pineapple": {
      "crop": "Pineapple",
      "disease": "Heart Rot / Mealybug Wilt",
      "preventive": "Dip planting material in fungicide, ensure excellent drainage, control mealybugs and ants."
    },
    "guava": {
      "crop": "Guava",
      "disease": "Wilt / Anthracnose",
      "preventive": "Maintain tree vigor, avoid water stagnation, spray copper fungicides during fruit development."
    },
    "litchi": {
      "crop": "Litchi",
      "disease": "Fruit Borer / Downy Mildew",
      "preventive": "Bag fruits, apply appropriate insecticides/fungicides during panicle emergence and fruit set."
    },
    "jackfruit": {
      "crop": "Jackfruit",
      "disease": "Rhizopus Fruit Rot / Pink Disease",
      "preventive": "Remove and destroy rotting young fruits, spray Copper Oxychloride on developing fruits."
    },
    "custard apple": {
      "crop": "Custard Apple",
      "disease": "Mealybug / Fruit Rot",
      "preventive": "Control mealybugs early, prune for open canopy, spray protective fungicides."
    },
    "sapota": {
      "crop": "Sapota",
      "disease": "Leaf Spot / Sooty Mold",
      "preventive": "Control sucking pests to prevent sooty mold, spray Copper Oxychloride for leaf spot."
    },
    "strawberry": {
      "crop": "Strawberry",
      "disease": "Botrytis Fruit Rot / Powdery Mildew",
      "preventive": "Use drip irrigation, avoid wetting foliage/fruit, apply fungicides like Captan."
    },
    "plum": {
      "crop": "Plum",
      "disease": "Brown Rot / Plum Pox Virus",
      "preventive": "Prune to improve airflow, remove mummified fruits, spray fungicides at blossom."
    },
    "peach": {
      "crop": "Peach",
      "disease": "Peach Leaf Curl / Brown Rot",
      "preventive": "Spray dormant copper or chlorothalonil before bud break, remove fallen fruit."
    },
    "pear": {
      "crop": "Pear",
      "disease": "Fire Blight / Pear Scab",
      "preventive": "Prune out blighted twigs well below infection, spray Copper at green tip stage."
    },
    "cherry": {
      "crop": "Cherry",
      "disease": "Brown Rot / Leaf Spot",
      "preventive": "Apply fungicides during bloom and pre-harvest, ensure good canopy aeration."
    },
    "apricot": {
      "crop": "Apricot",
      "disease": "Brown Rot / Coryneum Blight",
      "preventive": "Dormant copper sprays, remove mummified fruit, prune out dead wood."
    },
    "almond": {
      "crop": "Almond",
      "disease": "Hull Rot / Shot Hole",
      "preventive": "Avoid excess late-season irrigation, spray Copper or Zinc sulfate in autumn."
    },
    "walnut": {
      "crop": "Walnut",
      "disease": "Walnut Blight / Crown Gall",
      "preventive": "Apply copper-based bactericides starting at early shoot emergence, use disease-free nursery stock."
    },
    "pistachio": {
      "crop": "Pistachio",
      "disease": "Botryosphaeria Panicle and Shoot Blight",
      "preventive": "Prune out blighted shoots, avoid overhead irrigation, apply protective fungicides."
    },
    "lemon": {
      "crop": "Lemon",
      "disease": "Citrus Canker / Greening (HLB)",
      "preventive": "Control Asian Citrus Psyllid, prune out canker-infected twigs, apply copper sprays."
    },
    "lime": {
      "crop": "Lime",
      "disease": "Citrus Tristeza Virus / Canker",
      "preventive": "Use tolerant rootstocks, control aphid vectors, apply copper fungicides."
    },
    "grapefruit": {
      "crop": "Grapefruit",
      "disease": "Citrus Melanose / Scab",
      "preventive": "Prune dead wood, apply copper fungicides post-bloom."
    }
  }
};
