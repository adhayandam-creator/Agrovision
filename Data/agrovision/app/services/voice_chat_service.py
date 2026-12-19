import logging
from typing import Dict, Any, List, Optional
import pandas as pd
from pathlib import Path

from app.config import THRESHOLDS_PATH, GIS_TELEMETRY_PATH

logger = logging.getLogger("agrovision.voice_chat")

# Supported Indian Language Codes with Native Display Names
SUPPORTED_LANGUAGES = {
    "en": "English",
    "hi": "हिन्दी (Hindi)",
    "ta": "தமிழ் (Tamil)",
    "te": "తెలుగు (Telugu)",
    "kn": "ಕನ್ನಡ (Kannada)",
    "mr": "मराठी (Marathi)",
    "pa": "ਪੰਜਾਬੀ (Punjabi)",
}

# Localized agronomic dictionary for prompt generation
AGRO_I18N = {
    "en": {
        "step_action": "1. Action & Dosage",
        "step_timing": "2. Application Timing",
        "step_safety": "3. Safety & Pre-Harvest Interval (PHI)",
        "step_source": "4. Verified Source",
        "greeting": "Namaste Kisan Mitra! I am your AGROVISION AI Agricultural Assistant. How can I help with your crops, weather, or fertilizers today?",
        "ask_crop": "To provide exact chemical dosages and spray timings, which crop are you cultivating?",
        "ask_stage": "What is the current growth stage of your crop?",
        "ask_location": "Which district or corridor is your farm located in?",
        "diagnose_guidance": "To diagnose crop diseases accurately:\n1. Action & Dosage: Tap 'Diagnose Crop' or upload a clear, focused leaf photo in natural sunlight without flash.\n2. Application Timing: Inspect both upper and lower leaf surfaces for lesions, mycelium, or insect frass.\n3. Safety: Avoid touching active fungal spores with bare hands.\n4. Verified Source: ICAR-IARI Crop Pathology Guidelines.",
        "weather_safe": "1. Action & Dosage: Weather conditions are optimal for foliar application.\n2. Application Timing: Spray between 7:00 AM – 10:00 AM or late afternoon (4:00 PM – 6:30 PM). Avoid midday heat (>32°C).\n3. Safety: Ensure wind speed is below 10 km/h to prevent spray drift.\n4. Verified Source: IMD Agro-Meteorological Advisory.",
        "weather_rain": "1. Action & Dosage: ⚠️ Rain or high humidity is forecasted. Do NOT spray chemicals or fertilizers today.\n2. Application Timing: Postpone spraying until 24 hours of dry weather are assured to avoid chemical wash-off.\n3. Safety: Ensure field perimeter drainage channels are unblocked to prevent root-zone waterlogging.\n4. Verified Source: IMD Krishi Weather Alert.",
        "organic_advice": "1. Action & Dosage: Apply Neem Oil 1500 ppm @ 5 ml per liter of water (approx 75 ml per 15L backpack pump) mixed with 1 ml liquid soap as emulsifier.\n2. Application Timing: Spray in late afternoon when pollinating honeybees have returned to hives.\n3. Safety: Safe for beneficial predators; zero residue; Pre-Harvest Interval is 0 days.\n4. Verified Source: National Centre for Organic & Natural Farming (NCONF).",
        "phi_safety": "1. Action & Dosage: Observe the statutory Pre-Harvest Interval (PHI) strictly before plucking produce.\n2. Application Timing: For standard systemic fungicides/insecticides, wait minimum 14 to 21 days after spraying.\n3. Safety: Wear nitrile gloves, protective eyewear, and cloth mask while handling concentrates. Wash produce thoroughly.\n4. Verified Source: Central Insecticides Board & Registration Committee (CIBRC).",
        "fertilizer_general": "1. Action & Dosage: Apply balanced N:P:K based on soil test values. Standard recommendation per acre: 45 kg Urea, 50 kg DAP, and 25 kg MOP.\n2. Application Timing: Split nitrogen application: 50% basal at sowing, 25% at active tillering, and 25% at panicle initiation.\n3. Safety: Never broadcast urea onto wet foliar canopy to prevent chemical leaf scorching.\n4. Verified Source: ICAR Agronomic Package of Practices.",
        "source_attribution": "ICAR-IARI Agronomic Package of Practices • CIBRC Registered Pesticides",
    },
    "hi": {
        "step_action": "1. अनुशंसित कार्य व मात्रा (डोस)",
        "step_timing": "2. छिड़काव का सही समय",
        "step_safety": "3. सुरक्षा सावधानियां और तुड़ाई अंतराल (PHI)",
        "step_source": "4. प्रमाणित स्रोत",
        "greeting": "नमस्ते किसान भाई! मैं आपका एग्रोविज़न कृषि सहायक हूँ। आज मैं आपकी फसल, मौसम या खाद के बारे में क्या मदद कर सकता हूँ?",
        "ask_crop": "सटीक दवा की मात्रा और सलाह के लिए, कृपया बताएं आप कौन सी फसल उगा रहे हैं?",
        "ask_stage": "आपकी फसल अभी किस विकास अवस्था में है?",
        "ask_location": "आपका खेत किस जिले या ब्लॉक में स्थित है?",
        "diagnose_guidance": "1. अनुशंसित कार्य व मात्रा: 'फसल जांचें' बटन दबाकर प्राकृतिक रोशनी में रोगग्रस्त पत्ती की साफ फोटो खींचकर अपलोड करें।\n2. छिड़काव का सही समय: पत्ती की ऊपरी और निचली सतह दोनों की जांच करें।\n3. सुरक्षा सावधानियां: फफूंद या कीड़ों को सीधे नंगे हाथों से न छुएं।\n4. प्रमाणित स्रोत: भारतीय कृषि अनुसंधान परिषद (ICAR) पादप रोग विज्ञान।",
        "weather_safe": "1. अनुशंसित कार्य व मात्रा: मौसम छिड़काव के लिए पूरी तरह अनुकूल है।\n2. छिड़काव का सही समय: सुबह 7:00 से 10:00 बजे के बीच या शाम 4:00 से 6:30 बजे छिड़काव करें। दोपहर की तेज धूप (32°C से अधिक) में न छिड़कें।\n3. सुरक्षा सावधानियां: हवा की गति 10 किमी/घंटा से कम होने पर ही छिड़कें ताकि दवा उड़े नहीं।\n4. प्रमाणित स्रोत: भारत मौसम विज्ञान विभाग (IMD) कृषि मौसम सलाह।",
        "weather_rain": "1. अनुशंसित कार्य व मात्रा: ⚠️ बारिश या तेज हवा का अनुमान है। आज कीटनाशक या खाद का छिड़काव बिल्कुल न करें।\n2. छिड़काव का सही समय: बारिश रुकने और पत्तियां सूखने के बाद ही छिड़काव करें ताकि दवा धुल न जाए।\n3. सुरक्षा सावधानियां: खेत के निकास नालों को खुला रखें ताकि पानी न भरे।\n4. प्रमाणित स्रोत: IMD कृषि मौसम चेतावनी।",
        "organic_advice": "1. अनुशंसित कार्य व मात्रा: जैविक उपचार के लिए 1500 ppm नीम का तेल 5 मिली प्रति लीटर पानी (75 मिली प्रति 15 लीटर टंकी) में 1 मिली साबुन घोल मिलाकर छिड़कें।\n2. छिड़काव का सही समय: शाम के समय छिड़कें जब मधुमक्खियां छत्ते में लौट चुकी हों।\n3. सुरक्षा सावधानियां: मित्र कीटों के लिए पूरी तरह सुरक्षित; तुड़ाई अंतराल (PHI) 0 दिन है।\n4. प्रमाणित स्रोत: राष्ट्रीय जैविक एवं प्राकृतिक खेती केंद्र (NCONF)।",
        "phi_safety": "1. अनुशंसित कार्य व मात्रा: दवा छिड़कने के बाद तुड़ाई अंतराल (PHI) का कड़ाई से पालन करें।\n2. छिड़काव का सही समय: रासायनिक कीटनाशकों के बाद कम से कम 14 से 21 दिन तक फसल की तुड़ाई या बिक्री न करें।\n3. सुरक्षा सावधानियां: दवा मिलाते समय मास्क और दस्ताने पहनें। फल-सब्जियों को उपयोग से पहले अच्छी तरह धोएं।\n4. प्रमाणित स्रोत: केंद्रीय कीटनाशी बोर्ड एवं पंजीकरण समिति (CIBRC)।",
        "fertilizer_general": "1. अनुशंसित कार्य व मात्रा: संतुलित N:P:K का प्रयोग करें। प्रति एकड़ मानक मात्रा: 45 किग्रा यूरिया, 50 किग्रा DAP, और 25 किग्रा MOP।\n2. छिड़काव का सही समय: यूरिया को 2-3 किस्तों में दें: आधी बुवाई के समय, चौथाई कल्ले फूटते समय और चौथाई बालियां निकलते समय।\n3. सुरक्षा सावधानियां: गीली पत्तियों पर यूरिया कभी न डालें, इससे पत्तियां झुलस सकती हैं।\n4. प्रमाणित स्रोत: ICAR शस्य विज्ञान संस्तुतियां।",
        "source_attribution": "भारतीय कृषि अनुसंधान परिषद (ICAR) • केंद्रीय कीटनाशी बोर्ड (CIBRC)",
    },
    "ta": {
        "step_action": "1. மருந்து மற்றும் பரிந்துரைக்கப்பட்ட அளவு",
        "step_timing": "2. தெளிக்கும் உகந்த நேரம்",
        "step_safety": "3. பாதுகாப்பு மற்றும் அறுவடை இடைவெளி (PHI)",
        "step_source": "4. சரிபார்க்கப்பட்ட ஆதாரம்",
        "greeting": "வணக்கம் விவசாய நண்பரே! நான் உங்கள் அக்ரோவிஷன் வேளாண் உதவியாளர். உங்கள் பயிர், வானிலை அல்லது உரங்கள் பற்றி என்ன தகவல் வேண்டும்?",
        "ask_crop": "துல்லியமான மருந்தளவு வழங்க, நீங்கள் என்ன பயிர் சாகுபடி செய்கிறீர்கள் என்று கூறுங்கள்?",
        "ask_stage": "உங்கள் பயிர் இப்போது எந்த வளர்ச்சி நிலையில் உள்ளது?",
        "ask_location": "உங்கள் பண்ணை எந்த மாவட்டத்தில் அமைந்துள்ளது?",
        "diagnose_guidance": "1. பரிந்துரைக்கப்பட்ட அளவு: 'பயிர் பரிசோதனை' பொத்தானை அழுத்தி பாதிக்கப்பட்ட இலையின் தெளிவான புகைப்படத்தை பதிவேற்றவும்.\n2. தெளிக்கும் உகந்த நேரம்: இலையின் மேல் மற்றும் கீழ் பகுதிகளை நன்கு கவனிக்கவும்.\n3. பாதுகாப்பு: பூஞ்சை பாதித்த பாகங்களை வெறும் கைகளால் தொடாதீர்கள்.\n4. ஆதாரம்: தமிழ்நாடு வேளாண்மைப் பல்கலைக்கழகம் (TNAU) பயிர் பாதுகாப்பு வழிகாட்டி.",
        "weather_safe": "1. பரிந்துரைக்கப்பட்ட அளவு: மருந்து தெளிப்பதற்கு வானிலை மிகவும் சாதகமாக உள்ளது.\n2. தெளிக்கும் உகந்த நேரம்: காலை 7:00 முதல் 10:00 மணிக்குள் அல்லது மாலை 4:00 முதல் 6:30 மணிக்குள் தெளிக்கவும்.\n3. பாதுகாப்பு: காற்றின் வேகம் குறைவாக இருக்கும்போது தெளிக்கவும்.\n4. ஆதாரம்: இந்திய வானிலை ஆய்வுத் துறை (IMD) வேளாண் ஆலோசனை.",
        "weather_rain": "1. பரிந்துரைக்கப்பட்ட அளவு: ⚠️ மழை வாய்ப்பு உள்ளதால் இன்று மருந்து தெளிக்க வேண்டாம்.\n2. தெளிக்கும் உகந்த நேரம்: மழை நின்ற பின் இலைகள் காய்ந்ததும் தெளிக்கவும்.\n3. பாதுகாப்பு: வயலில் நீர் தேங்காமல் வடிகால் வசதி செய்யவும்.\n4. ஆதாரம்: IMD வேளாண் எச்சரிக்கை.",
        "organic_advice": "1. பரிந்துரைக்கப்பட்ட அளவு: வேப்பெண்ணெய் (Neem Oil 1500 ppm) 5 மி.லி ஒரு லிட்டர் தண்ணீரில் (15 லிட்டர் தெளிப்பானுக்கு 75 மி.லி) கலந்து தெளிக்கவும்.\n2. தெளிக்கும் உகந்த நேரம்: மாலை வேளையில் தெளிப்பது சிறந்தது.\n3. பாதுகாப்பு: இயற்கை முறை; அறுவடை இடைவெளி 0 நாட்கள்.\n4. ஆதாரம்: தமிழ்நாடு வேளாண்மைப் பல்கலைக்கழகம் (TNAU) இயற்கை வேளாண்மை பிரிவு.",
        "phi_safety": "1. பரிந்துரைக்கப்பட்ட அளவு: மருந்து தெளித்த பின் அறுவடை இடைவெளியை (PHI) கண்டிப்பாக பின்பற்றவும்.\n2. தெளிக்கும் உகந்த நேரம்: ரசாயன மருந்துகளுக்கு குறைந்தது 14 நாட்கள் கழித்தே அறுவடை செய்ய வேண்டும்.\n3. பாதுகாப்பு: முகக்கவசம் மற்றும் கையுறைகள் அணியவும்.\n4. ஆதாரம்: மத்திய பூச்சிக்கொல்லி வாரியம் (CIBRC).",
        "fertilizer_general": "1. பரிந்துரைக்கப்பட்ட அளவு: ஏக்கருக்கு 45 கிலோ யூரியா, 50 கிலோ டிஏபி (DAP), 25 கிலோ பொட்டாஷ் (MOP) பரிந்துரைக்கப்படுகிறது.\n2. தெளிக்கும் உகந்த நேரம்: யூரியாவை சம தவணைகளாக பிரித்து இடவும்.\n3. பாதுகாப்பு: ஈரமாக இருக்கும் இலைகள் மீது யூரியா இடக்கூடாது.\n4. ஆதாரம்: TNAU மற்றும் ICAR உர பரிந்துரைகள்.",
        "source_attribution": "தமிழ்நாடு வேளாண்மைப் பல்கலைக்கழகம் (TNAU) • ICAR வழிகாட்டுதல்கள்",
    },
    "te": {
        "step_action": "1. చర్య & సిఫార్సు చేసిన మోతాదు",
        "step_timing": "2. పిచికారీ చేయడానికి సరైన సమయం",
        "step_safety": "3. భద్రతా జాగ్రత్తలు & కోత విరామం (PHI)",
        "step_source": "4. ధృవీకరించబడిన మూలం",
        "greeting": "నమస్కారం రైతు సోదరా! నేను మీ అగ్రోవిజన్ AI సహాయకుడిని. మీ పంట, వాతావరణం లేదా ఎరువుల గురించి నన్ను అడగండి.",
        "ask_crop": "ఖచ్చితమైన మందుల మోతాదు కోసం, మీరు ఏ పంట సాగు చేస్తున్నారో చెప్పండి?",
        "ask_stage": "మీ పంట ప్రస్తుతం ఏ దశలో ఉంది?",
        "ask_location": "మీ పొలం ఏ జిల్లాలో ఉంది?",
        "diagnose_guidance": "1. సిఫార్సు చేసిన మోతాదు: 'పంట నిర్ధారణ' బటన్ నొక్కి తెగులు సోకిన ఆకు స్పష్టమైన ఫోటోను అప్‌లోడ్ చేయండి.\n2. సమయం: ఆకు పైభాగం మరియు క్రింది భాగాన్ని పరిశీలించండి.\n3. భద్రత: తెగులు సోకిన భాగాలను చేతులతో తాకవద్దు.\n4. మూలం: ఆచార్య ఎన్.జి. రంగా వ్యవసాయ విశ్వవిద్యాలయం (ANGRAU).",
        "weather_safe": "1. సిఫార్సు చేసిన మోతాదు: మందుల పిచికారీకి వాతావరణం అనుకూలంగా ఉంది.\n2. సమయం: ఉదయం 7:00 నుండి 10:00 గంటల మధ్య లేదా సాయంత్రం 4:00 నుండి 6:30 గంటల మధ్య పిచికారీ చేయండి.\n3. భద్రత: గాలి వేగం తక్కువగా ఉన్నప్పుడు పిచికారీ చేయండి.\n4. మూలం: IMD వ్యవసాయ వాతావరణ సలహా.",
        "weather_rain": "1. సిఫార్సు చేసిన మోతాదు: ⚠️ వర్షం పడే అవకాశం ఉంది. ఈ రోజు ఎలాంటి మందులు పిచికారీ చేయవద్దు.\n2. సమయం: వర్షం తగ్గిన తర్వాత ఆకులు ఆరిన తర్వాత మాత్రమే పిచికారీ చేయండి.\n3. భద్రత: పొలంలో నీరు నిల్వ ఉండకుండా చూసుకోండి.\n4. మూలం: IMD వాతావరణ హెచ్చరిక.",
        "organic_advice": "1. సిఫార్సు చేసిన మోతాదు: వేప నూనె (Neem Oil 1500 ppm) లీటరు నీటికి 5 మి.లీ (15 లీటర్ల పంపుకి 75 మి.లీ) కలిపి పిచికారీ చేయండి.\n2. సమయం: సాయంత్రం వేళలో పిచికారీ చేయడం ఉత్తమం.\n3. భద్రత: పర్యావరణ అనుకూలం; కోత విరామం 0 రోజులు.\n4. మూలం: సేంద్రీయ వ్యవసాయ పరిశోధనా కేంద్రం.",
        "phi_safety": "1. సిఫార్సు చేసిన మోతాదు: పురుగుమందు పిచికారీ చేసిన తర్వాత కోత విరామం (PHI) పాటించండి.\n2. సమయం: రసాయన మందుల పిచికారీ తర్వాత కనీసం 14 రోజుల వరకు పంట కోయవద్దు.\n3. భద్రత: మాస్క్ మరియు చేతి తొడుగులు ధరించండి.\n4. మూలం: సెంట్రల్ ఇన్‌సెక్టిసైడ్స్ బోర్డు (CIBRC).",
        "fertilizer_general": "1. సిఫార్సు చేసిన మోతాదు: ఎకరాకు 45 కిలోల యూరియా, 50 కిలోల డీఏపీ (DAP), 25 కిలోల పొటాష్ (MOP) వాడండి.\n2. సమయం: యూరియాను రెండు మూడు దఫాలుగా వేయండి.\n3. భద్రత: తడి ఆకులపై యూరియా చల్లవద్దు.\n4. మూలం: PJTSAU & ICAR ఎరువుల యాజమాన్యం.",
        "source_attribution": "ప్రొఫెసర్ జయశంకర్ తెలంగాణ వ్యవసాయ విశ్వవిద్యాలయం • ICAR",
    },
    "kn": {
        "step_action": "1. ಕ್ರಮ ಮತ್ತು ಶಿಫಾರಸು ಮಾಡಿದ ಪ್ರಮಾಣ",
        "step_timing": "2. ಸಿಂಪಡಣೆಗೆ ಸೂಕ್ತ ಸಮಯ",
        "step_safety": "3. ಸುರಕ್ಷತಾ ಮುನ್ನೆಚ್ಚರಿಕೆಗಳು & ಕೊಯ್ಲು ಮಧ್ಯಂತರ (PHI)",
        "step_source": "4. ದೃಢೀಕರಿಸಿದ ಮೂಲ",
        "greeting": "ನಮಸ್ಕಾರ ರೈತ ಬಾಂಧವರೇ! ನಾನು ನಿಮ್ಮ ಆಗ್ರೋವಿಷನ್ ಕೃಷಿ ಸಹಾಯಕ. ಬೆಳೆ, ಹವಾಮಾನ ಅಥವಾ ರಸಗೊಬ್ಬರದ ಬಗ್ಗೆ ಏನು ಬೇಕಾದರೂ ಕೇಳಿ.",
        "ask_crop": "ನಿಖರವಾದ ಔಷಧ ಪ್ರಮಾಣಕ್ಕಾಗಿ, ನೀವು ಯಾವ ಬೆಳೆ ಬೆಳೆಯುತ್ತಿದ್ದೀರಿ ಎಂದು ತಿಳಿಸಿ?",
        "ask_stage": "ನಿಮ್ಮ ಬೆಳೆ ಪ್ರಸ್ತುತ ಯಾವ ಬೆಳವಣಿಗೆಯ ಹಂತದಲ್ಲಿದೆ?",
        "ask_location": "ನಿಮ್ಮ ಜಮೀನು ಯಾವ ಜಿಲ್ಲೆಯಲ್ಲಿದೆ?",
        "diagnose_guidance": "1. ಕ್ರಮ: 'ಬೆಳೆ ರೋಗ ಪರೀಕ್ಷೆ' ಒತ್ತಿ ರೋಗಬಾಧಿತ ಎಲೆಯ ಸ್ಪಷ್ಟ ಫೋಟೋ ಅಪ್ಲೋಡ್ ಮಾಡಿ.\n2. ಸಮಯ: ಎಲೆಯ ಮೇಲ್ಭಾಗ ಮತ್ತು ಕೆಳಭಾಗವನ್ನು ಚೆನ್ನಾಗಿ ಗಮನಿಸಿ.\n3. ಸುರಕ್ಷತೆ: ಸೋಂಕಿತ ಭಾಗಗಳನ್ನು ಬರಿಗೈಯಿಂದ ಮುಟ್ಟಬೇಡಿ.\n4. ಮೂಲ: ಕೃಷಿ ವಿಜ್ಞಾನಗಳ ವಿಶ್ವವಿದ್ಯಾಲಯ (UAS) ಬೆಂಗಳೂರು.",
        "weather_safe": "1. ಕ್ರಮ: ಸಿಂಪಡಣೆಗೆ ಹವಾಮಾನವು ಸೂಕ್ತವಾಗಿದೆ.\n2. ಸಮಯ: ಬೆಳಿಗ್ಗೆ 7:00 ರಿಂದ 10:00 ಅಥವಾ ಸಂಜೆ 4:00 ರಿಂದ 6:30 ರ ನಡುವೆ ಸಿಂಪಡಿಸಿ.\n3. ಸುರಕ್ಷತೆ: ಗಾಳಿಯ ವೇಗ ಕಡಿಮೆ ಇರುವಾಗ ಸಿಂಪಡಿಸಿ.\n4. ಮೂಲ: IMD ಕೃಷಿ ಹವಾಮಾನ ಸಲಹಾ ವರದಿ.",
        "weather_rain": "1. ಕ್ರಮ: ⚠️ ಮಳೆಯಾಗುವ ಮುನ್ಸೂಚನೆ ಇದೆ. ಇಂದು ಕೀಟನಾಶಕ ಸಿಂಪಡಿಸಬೇಡಿ.\n2. ಸಮಯ: ಮಳೆ ನಿಂತು ಎಲೆಗಳು ಒಣಗಿದ ನಂತರ ಸಿಂಪಡಿಸಿ.\n3. ಸುರಕ್ಷತೆ: ಜಮೀನಿನಲ್ಲಿ ನೀರು ನಿಲ್ಲದಂತೆ ಬಸಿದು ಹೋಗಲು ಕಾಲುವೆ ಮಾಡಿ.\n4. ಮೂಲ: IMD ಹವಾಮಾನ ಎಚ್ಚರಿಕೆ.",
        "organic_advice": "1. ಕ್ರಮ: ಸಾವಯವ ನಿಯಂತ್ರಣಕ್ಕಾಗಿ ಬೇವಿನ ಎಣ್ಣೆ (Neem Oil 1500 ppm) ಪ್ರತಿ ಲೀಟರ್ ನೀರಿಗೆ 5 ಮಿ.ಲೀ ಬೆರೆಸಿ ಸಿಂಪಡಿಸಿ.\n2. ಸಮಯ: ಸಂಜೆಯ ವೇಳೆಯಲ್ಲಿ ಸಿಂಪಡಿಸುವುದು ಉತ್ತಮ.\n3. ಸುರಕ್ಷತೆ: ಜೇನುನೊಣಗಳಿಗೆ ಸುರಕ್ಷಿತ; ಕೊಯ್ಲು ಮಧ್ಯಂತರ 0 ದಿನ.\n4. ಮೂಲ: ಸಾವಯವ ಕೃಷಿ ಸಂಶೋಧನಾ ಸಂಸ್ಥೆ.",
        "phi_safety": "1. ಕ್ರಮ: ಕೀಟನಾಶಕ ಸಿಂಪಡಿಸಿದ ನಂತರ ಕೊಯ್ಲು ಮಧ್ಯಂತರವನ್ನು (PHI) ಕಟ್ಟುನಿಟ್ಟಾಗಿ ಪಾಲಿಸಿ.\n2. ಸಮಯ: ಕನಿಷ್ಠ 14 ದಿನಗಳವರೆಗೆ ಬೆಳೆ ಕಟಾವು ಮಾಡಬೇಡಿ.\n3. ಸುರಕ್ಷತೆ: ಮುಖವಾಡ ಮತ್ತು ಕೈಗವಸುಗಳನ್ನು ಧರಿಸಿ.\n4. ಮೂಲ: ಕೇಂದ್ರ ಕೀಟನಾಶಕಗಳ ಮಂಡಳಿ (CIBRC).",
        "fertilizer_general": "1. ಕ್ರಮ: ಎಕರೆಗೆ 45 ಕೆಜಿ ಯೂರಿಯಾ, 50 ಕೆಜಿ ಡಿಎಪಿ (DAP), 25 ಕೆಜಿ ಎಂಒಪಿ (MOP) ಶಿಫಾರಸು ಮಾಡಲಾಗಿದೆ.\n2. ಸಮಯ: ಯೂರಿಯಾವನ್ನು ಕಂತುಗಳಲ್ಲಿ ನೀಡಿ.\n3. ಸುರಕ್ಷತೆ: ಒದ್ದೆಯಾದ ಎಲೆಗಳ ಮೇಲೆ ಯೂರಿಯಾ ಹಾಕಬೇಡಿ.\n4. ಮೂಲ: UAS & ICAR ರಸಗೊಬ್ಬರ ಶಿಫಾರಸುಗಳು.",
        "source_attribution": "ಕೃಷಿ ವಿಜ್ಞಾನಗಳ ವಿಶ್ವವಿದ್ಯಾಲಯ (UAS) • ICAR",
    },
    "mr": {
        "step_action": "1. कृती व शिफारस केलेले प्रमाण (डोस)",
        "step_timing": "2. फवारणीची योग्य वेळ",
        "step_safety": "3. सुरक्षितता आणि काढणीचा कालावधी (PHI)",
        "step_source": "4. प्रमाणित स्रोत",
        "greeting": "नमस्कार शेतकरी मित्रांनो! मी आपला अ‍ॅग्रोव्हिजन कृषी सहाय्यक आहे. पीक संरक्षण, हवामान किंवा खतांबद्दल काहीही विचारा.",
        "ask_crop": "औषधाचे अचूक प्रमाण जाणून घेण्यासाठी, आपण कोणते पीक घेतले आहे ते सांगा?",
        "ask_stage": "आपले पीक सध्या कोणत्या वाढीच्या अवस्थेत आहे?",
        "ask_location": "आपली शेती कोणत्या जिल्ह्यात आहे?",
        "diagnose_guidance": "1. कृती: 'पीक निदान' वर टॅप करून रोगट पानाचा स्पष्ट फोटो अपलोड करा.\n2. वेळ: पानांची वरची आणि खालची बाजू तपासा.\n3. सुरक्षितता: बुरशी लागलेल्या पानांना थेट हाताने स्पर्श करू नका.\n4. स्रोत: महात्मा फुले कृषी विद्यापीठ (MPKV) राहुरी.",
        "weather_safe": "1. कृती: हवामान फवारणीसाठी अनुकूल आहे.\n2. वेळ: सकाळी 7:00 ते 10:00 किंवा संध्याकाळी 4:00 ते 6:30 दरम्यान फवारणी करा.\n3. सुरक्षितता: वाऱ्याचा वेग कमी असतानाच फवारणी करा.\n4. स्रोत: IMD कृषी हवामान सल्ला.",
        "weather_rain": "1. कृती: ⚠️ पावसाची शक्यता आहे. आज कोणतीही फवारणी करू नका.\n2. वेळ: पाऊस थांबल्यानंतर पाने सुकल्यावरच फवारणी करा.\n3. सुरक्षितता: शेतात पाणी साचणार नाही याची काळजी घ्या.\n4. स्रोत: IMD हवामान इशारा.",
        "organic_advice": "1. कृती: सेंद्रिय उपायासाठी निंबोळी तेल (Neem Oil 1500 ppm) प्रति लिटर पाण्यात 5 मिली मिसळून फवारा.\n2. वेळ: संध्याकाळच्या वेळी फवारणी करणे सर्वोत्तम.\n3. सुरक्षितता: मधमाश्यांसाठी सुरक्षित; काढणी कालावधी (PHI) 0 दिवस.\n4. स्रोत: सेंद्रिय शेती संशोधन केंद्र.",
        "phi_safety": "1. कृती: कीटकनाशक फवारणीनंतर काढणीचा कालावधी (PHI) पाळा.\n2. वेळ: रासायनिक औषधांनंतर किमान 14 दिवस पिकाची तोडणी करू नका.\n3. सुरक्षितता: फवारणी करताना मास्क आणि हातमोजे वापरा.\n4. स्रोत: केंद्रीय कीटकनाशक मंडळ (CIBRC).",
        "fertilizer_general": "1. कृती: एकरी 45 किलो युरिया, 50 किलो डीएपी (DAP), 25 किलो पोटॅश (MOP) द्या.\n2. वेळ: युरिया विभागून द्या.\n3. सुरक्षितता: ओल्या पानांवर युरिया टाकू नका.\n4. स्रोत: MPKV आणि ICAR खत व्यवस्थापन.",
        "source_attribution": "महात्मा फुले कृषी विद्यापीठ (MPKV) • ICAR",
    },
    "pa": {
        "step_action": "1. ਕਾਰਵਾਈ ਅਤੇ ਸਿਫਾਰਸ਼ ਕੀਤੀ ਖੁਰਾਕ",
        "step_timing": "2. ਸਪਰੇਅ ਕਰਨ ਦਾ ਸਹੀ ਸਮਾਂ",
        "step_safety": "3. ਸੁਰੱਖਿਆ ਸਾਵਧਾਨੀਆਂ ਅਤੇ ਵਾਢੀ ਦਾ ਵਕਫ਼ਾ (PHI)",
        "step_source": "4. ਪ੍ਰਮਾਣਿਤ ਸਰੋਤ",
        "greeting": "ਸਤਿ ਸ਼੍ਰੀ ਅਕਾਲ ਕਿਸਾਨ ਵੀਰੋ! ਮੈਂ ਤੁਹਾਡਾ ਐਗਰੋਵਿਜ਼ਨ ਖੇਤੀ ਸਹਾਇਕ ਹਾਂ। ਫ਼ਸਲ, ਮੌਸਮ ਜਾਂ ਖਾਦਾਂ ਬਾਰੇ ਪੁੱਛੋ।",
        "ask_crop": "ਸਹੀ ਖੁਰਾਕ ਅਤੇ ਸਲਾਹ ਲਈ, ਕਿਰਪਾ ਕਰਕੇ ਦੱਸੋ ਕਿ ਤੁਸੀਂ ਕਿਹੜੀ ਫ਼ਸਲ ਬੀਜੀ ਹੈ?",
        "ask_stage": "ਤੁਹਾਡੀ ਫ਼ਸਲ ਹੁਣ ਕਿਸ ਵਾਧੇ ਦੇ ਪੜਾਅ 'ਤੇ ਹੈ?",
        "ask_location": "ਤੁਹਾਡਾ ਖੇਤ ਕਿਸ ਜ਼ਿਲ੍ਹੇ ਵਿੱਚ ਹੈ?",
        "diagnose_guidance": "1. ਕਾਰਵਾਈ: 'ਫ਼ਸਲ ਜਾਂਚ' 'ਤੇ ਕਲਿੱਕ ਕਰਕੇ ਬਿਮਾਰੀ ਵਾਲੇ ਪੱਤੇ ਦੀ ਸਾਫ਼ ਫ਼ੋਟੋ ਅੱਪਲੋਡ ਕਰੋ।\n2. ਸਮਾਂ: ਪੱਤੇ ਦੇ ਉੱਪਰ ਅਤੇ ਹੇਠਾਂ ਦੋਵੇਂ ਪਾਸੇ ਚੈੱਕ ਕਰੋ।\n3. ਸੁਰੱਖਿਆ: ਬਿਮਾਰ ਪੱਤਿਆਂ ਨੂੰ ਨੰਗੇ ਹੱਥਾਂ ਨਾਲ ਨਾ ਛੂਹੋ।\n4. ਸਰੋਤ: ਪੰਜਾਬ ਐਗਰੀਕਲਚਰਲ ਯੂਨੀਵਰਸਿਟੀ (PAU) ਲੁਧਿਆਣਾ।",
        "weather_safe": "1. ਕਾਰਵਾਈ: ਮੌਸਮ ਸਪਰੇਅ ਕਰਨ ਲਈ ਬਿਲਕੁਲ ਠੀਕ ਹੈ।\n2. ਸਮਾਂ: ਸਵੇਰੇ 7:00 ਤੋਂ 10:00 ਜਾਂ ਸ਼ਾਮ 4:00 ਤੋਂ 6:30 ਵਜੇ ਦੇ ਵਿਚਕਾਰ ਸਪਰੇਅ ਕਰੋ। ਦੁਪਹਿਰ ਦੀ ਤੇਜ਼ ਧੁੱਪ ਵਿੱਚ ਨਾ ਛਿੜਕੋ।\n3. ਸੁਰੱਖਿਆ: ਜਦੋਂ ਹਵਾ ਦੀ ਗਤੀ ਘੱਟ ਹੋਵੇ ਤਾਂ ਹੀ ਸਪਰੇਅ ਕਰੋ।\n4. ਸਰੋਤ: IMD ਖੇਤੀਬਾੜੀ ਮੌਸਮ ਸਲਾਹ।",
        "weather_rain": "1. ਕਾਰਵਾਈ: ⚠️ ਮੀਂਹ ਜਾਂ ਤੇਜ਼ ਹਵਾ ਦੀ ਸੰਭਾਵਨਾ ਹੈ। ਅੱਜ ਕੋਈ ਸਪਰੇਅ ਜਾਂ ਖਾਦ ਨਾ ਪਾਓ।\n2. ਸਮਾਂ: ਮੀਂਹ ਰੁਕਣ ਅਤੇ ਪੱਤੇ ਸੁੱਕਣ ਤੋਂ ਬਾਅਦ ਹੀ ਸਪਰੇਅ ਕਰੋ।\n3. ਸੁਰੱਖਿਆ: ਖੇਤ ਵਿੱਚੋਂ ਪਾਣੀ ਦੀ ਨਿਕਾਸੀ ਦਾ ਪ੍ਰਬੰਧ ਰੱਖੋ।\n4. ਸਰੋਤ: IMD ਮੌਸਮ ਚਿਤਾਵਨੀ।",
        "organic_advice": "1. ਕਾਰਵਾਈ: ਜੈਵਿਕ ਰੋਕਥਾਮ ਲਈ ਨਿੰਮ ਦਾ ਤੇਲ (Neem Oil 1500 ppm) 5 ਮਿਲੀਲੀਟਰ ਪ੍ਰਤੀ ਲੀਟਰ ਪਾਣੀ (15 ਲੀਟਰ ਪੰਪ ਵਿੱਚ 75 ਮਿਲੀਲੀਟਰ) ਘੋਲ ਕੇ ਛਿੜਕੋ।\n2. ਸਮਾਂ: ਸ਼ਾਮ ਵੇਲੇ ਛਿੜਕਾਅ ਕਰਨਾ ਸਭ ਤੋਂ ਵਧੀਆ ਹੈ।\n3. ਸੁਰੱਖਿਆ: ਮਿੱਤਰ ਕੀੜਿਆਂ ਲਈ ਸੁਰੱਖਿਅਤ; ਵਾਢੀ ਦਾ ਵਕਫ਼ਾ 0 ਦਿਨ ਹੈ।\n4. ਸਰੋਤ: ਪੰਜਾਬ ਐਗਰੀਕਲਚਰਲ ਯੂਨੀਵਰਸਿਟੀ (PAU) ਜੈਵਿਕ ਖੇਤੀ।",
        "phi_safety": "1. ਕਾਰਵਾਈ: ਦਵਾਈ ਛਿੜਕਣ ਤੋਂ ਬਾਅਦ ਵਾਢੀ ਦੇ ਵਕਫ਼ੇ (PHI) ਦੀ ਸਖ਼ਤੀ ਨਾਲ ਪਾਲਣਾ ਕਰੋ।\n2. ਸਮਾਂ: ਰਸਾਇਣਕ ਕੀਟਨਾਸ਼ਕਾਂ ਤੋਂ ਬਾਅਦ ਘੱਟੋ-ਘੱਟ 14 ਦਿਨਾਂ ਤੱਕ ਫ਼ਸਲ ਦੀ ਤੁੜਾਈ ਨਾ ਕਰੋ।\n3. ਸੁਰੱਖਿਆ: ਮਾਸਕ ਅਤੇ ਦਸਤਾਨੇ ਪਾ ਕੇ ਸਪਰੇਅ ਕਰੋ।\n4. ਸਰੋਤ: ਸੈਂਟਰਲ ਇਨਸੈਕਟੀਸਾਈਡਜ਼ ਬੋਰਡ (CIBRC)।",
        "fertilizer_general": "1. ਕਾਰਵਾਈ: ਪ੍ਰਤੀ ਏਕੜ 45 ਕਿਲੋ ਯੂਰੀਆ, 50 ਕਿਲੋ ਡੀਏਪੀ (DAP), ਅਤੇ 25 ਕਿਲੋ ਪੋਟਾਸ਼ (MOP) ਪਾਓ।\n2. ਸਮਾਂ: ਯੂਰੀਆ ਨੂੰ ਕਿਸ਼ਤਾਂ ਵਿੱਚ ਵੰਡ ਕੇ ਪਾਓ।\n3. ਸੁਰੱਖਿਆ: ਗਿੱਲੇ ਪੱਤਿਆਂ 'ਤੇ ਯੂਰੀਆ ਨਾ ਸੁੱਟੋ।\n4. ਸਰੋਤ: PAU ਖਾਦ ਸਿਫ਼ਾਰਸ਼ਾਂ।",
        "source_attribution": "ਪੰਜਾਬ ਐਗਰੀਕਲਚਰਲ ਯੂਨੀਵਰਸਿਟੀ (PAU) • ICAR",
    },
}

# Crop specific agronomic treatment dosages
CROP_TREATMENT_DATABASE = {
    "rice": {
        "blast": {
            "action": "Spray Tricyclazole 75% WP @ 0.6 g/L or Azoxystrobin 18.2% + Difenoconazole 11.4% SC @ 1.0 ml/L.",
            "timing": "Spray immediately at first appearance of spindle-shaped lesions; repeat after 10 days if humidity >85%.",
            "safety": "Pre-Harvest Interval (PHI) is 21 days. Wear protective clothing.",
            "source": "ICAR-NRRI Cuttack Rice Pathology Protocol",
        },
        "stem_borer": {
            "action": "Apply Chlorantraniliprole 0.4% GR @ 4 kg/acre in standing water or spray Cartap Hydrochloride 50% SP @ 2.0 g/L.",
            "timing": "Apply at 15–20 days after transplanting when dead hearts appear.",
            "safety": "Maintain 2–3 cm standing water for 48 hours after application. PHI is 19 days.",
            "source": "ICAR Rice IPM Directive",
        },
        "fertilizer": {
            "action": "Urea: 55 kg/acre + DAP: 40 kg/acre + MOP: 25 kg/acre + Zinc Sulphate: 10 kg/acre.",
            "timing": "Full DAP & MOP + 1/3rd Urea at transplanting; 1/3rd Urea at tillering (21 DAT); 1/3rd Urea at panicle initiation.",
            "safety": "Do not apply nitrogen during active leaf blast outbreak.",
            "source": "ICAR-NRRI Nutrient Management Guidelines",
        },
    },
    "wheat": {
        "rust": {
            "action": "Spray Propiconazole 25% EC (Tilt) @ 1.0 ml/L or Tebuconazole 25.9% EC @ 1.0 ml/L.",
            "timing": "Spray at initial yellow/brown pustule detection; ensure 200 liters water/acre with hollow cone nozzle.",
            "safety": "Pre-Harvest Interval (PHI) is 28 days. Avoid livestock grazing.",
            "source": "ICAR-IIWBR Karnal Wheat Rust Management",
        },
        "aphids": {
            "action": "Spray Thiamethoxam 25% WG @ 0.2 g/L or Imidacloprid 17.8% SL @ 0.5 ml/L.",
            "timing": "Spray in late afternoon when earhead count exceeds 10 aphids per tiller.",
            "safety": "Pollinator hazard: Never spray during active morning honeybee flight. PHI is 21 days.",
            "source": "PAU Ludhiana Field Crop Package",
        },
        "fertilizer": {
            "action": "Urea: 50 kg/acre + DAP: 55 kg/acre + MOP: 20 kg/acre.",
            "timing": "Full DAP + MOP at sowing; 1st Urea top-dressing at 1st irrigation (CRI stage, 21 days); 2nd Urea at jointing.",
            "safety": "Apply urea when topsoil is moist, followed by light irrigation if rain absent.",
            "source": "PAU / ICAR-IIWBR Nutrient Bulletin",
        },
    },
    "potato": {
        "late_blight": {
            "action": "Prophylactic: Mancozeb 75% WP @ 2.5 g/L. Curative: Cymoxanil 8% + Mancozeb 64% WP @ 3.0 g/L.",
            "timing": "Spray within 24 hours of cool fog/dew (15–22°C with RH >85%).",
            "safety": "Pre-Harvest Interval (PHI) is 14 days. Avoid chemical drift onto neighboring water bodies.",
            "source": "ICAR-CPRI Shimla Late Blight Advisory",
        },
        "fertilizer": {
            "action": "Urea: 75 kg/acre + DAP: 80 kg/acre + MOP: 60 kg/acre.",
            "timing": "Half nitrogen + full DAP and MOP at planting; remaining nitrogen at earthing-up (30–35 DAP).",
            "safety": "Excess nitrogen induces excessive foliage and delays tuber bulking.",
            "source": "ICAR-CPRI Potato Agronomy Guidelines",
        },
    },
}

class VoiceChatService:
    def extract_crop_entity(self, text: str) -> Optional[str]:
        """Detects mentioned crop from text across languages."""
        t = text.lower()
        mapping = {
            "Rice": ["rice", "paddy", "dhan", "धान", "चावल", "நெல்", "వరి", "ಭತ್ತ", "भात"],
            "Wheat": ["wheat", "gehun", "गेहूं", "கோதுமை", "గోధుమ", "ಗೋಧಿ", "गहू", "ਕਣਕ"],
            "Potato": ["potato", "aloo", "alu", "आलू", "உருளை", "బంగాళాదుంప", "ಆಲೂಗಡ್ಡೆ", "बटाटा"],
            "Tomato": ["tomato", "tamatar", "टमाटर", "தக்காளி", "టమోటా", "ಟೊಮೆಟೊ"],
            "Maize": ["maize", "corn", "makka", "मक्का", "மக்காச்சோளம்", "మొక్కజొన్న", "ಮೆಕ್ಕೆಜೋಳ"],
            "Mustard": ["mustard", "sarson", "सरसों", "கடுகு", "ఆవాలు", "ಸಾಸಿವೆ", "ਮੋਠੀ"],
            "Cotton": ["cotton", "kapas", "कपास", "பருத்தி", "పత్తి", "ಹತ್ತಿ", "ਕਪਾਹ"],
            "Sugarcane": ["sugarcane", "ganna", "गन्ना", "கரும்பு", "చెరకు", "ಕಬ್ಬು"],
        }
        for crop, kws in mapping.items():
            if any(kw in t for kw in kws):
                return crop
        return None

    def extract_stage_entity(self, text: str) -> Optional[str]:
        """Detects growth stage from user query."""
        t = text.lower()
        if any(w in t for w in ["seedling", "germination", "transplant", "shuru", "ankuran", "अंकुरण", "நாற்று"]):
            return "Seedling / Germination"
        if any(w in t for w in ["flowering", "flower", "phool", "fool", "anthesis", "फूल", "பூக்கும்", "పూత"]):
            return "Flowering / Anthesis"
        if any(w in t for w in ["grain", "pod", "dāna", "bali", "dana", "दाने", "தானியம்", "గింజ"]):
            return "Grain Filling / Podding"
        if any(w in t for w in ["harvest", "mature", "maturity", "katayi", "कटाई", "அறுவடை", "కోత"]):
            return "Maturity / Harvest"
        if any(w in t for w in ["tillering", "vegetative", "badhwar", "badh", "वृद्धि", "வளர்ச்சி"]):
            return "Vegetative Growth"
        return None

    def extract_location_entity(self, text: str) -> Optional[str]:
        """Detects district or region from text."""
        t = text.lower()
        locs = ["nadia", "hooghly", "burdwan", "bardhaman", "murshidabad", "ludhiana", "jalandhar", "amritsar", "bathinda", "punjab", "bengal"]
        for loc in locs:
            if loc in t:
                return loc.title()
        return None

    def generate_chat_reply(
        self,
        message: str,
        crop_type: Optional[str] = None,
        crop_stage: Optional[str] = None,
        current_condition: Optional[str] = None,
        location: Optional[str] = None,
        language: str = "en",
    ) -> Dict[str, Any]:
        """
        Generates contextual agricultural advice for the conversational assistant.
        Strictly enforces 7 supported Indian languages, numbered actions, and clarifying questions.
        """
        lang = language.lower().strip()
        if lang not in SUPPORTED_LANGUAGES:
            lang = "en"

        text_lower = (message or "").lower().strip()
        i18n = AGRO_I18N.get(lang, AGRO_I18N["en"])

        # Context detection
        detected_crop = self.extract_crop_entity(text_lower) or crop_type
        detected_stage = self.extract_stage_entity(text_lower) or crop_stage
        detected_loc = self.extract_location_entity(text_lower) or location

        # Topic 1: Weather & Spray Timing Suitability
        has_weather_keyword = any(w in text_lower for w in [
            "weather", "rain", "barish", "mausam", "hava", "हवा", "बारिश", "मौसम", "மழை",
            "வானிலை", "వర్షం", "వాతావరణం", "ಹವಾಮಾನ", "पाऊस", "ਮੌਸਮ", "ਮੀਂਹ", "forecast", "badal", "बादल"
        ])
        has_spray_window_phrase = any(p in text_lower for p in ["spray today", "can i spray", "spray window", "safe to spray"])
        is_disease_or_pest_mentioned = any(w in text_lower for w in ["blast", "rust", "aphid", "borer", "blight", "caterpillar", "keeda", "worm", "rot", "what should i spray", "which spray"])
        is_weather_q = (has_weather_keyword or has_spray_window_phrase) and not is_disease_or_pest_mentioned
        
        # Topic 2: Fertilizer & Nutrient Dosing
        is_fertilizer_q = any(w in text_lower for w in ["fertilizer", "urea", "dap", "mop", "npk", "khad", "dose", "खाद", "यूरिया", "उर्वरक", "உரம்", "ఎరువులు", "ರಸಗೊಬ್ಬರ", "ਖਾਦ"])

        # Topic 3: Diagnosis & Leaf Health
        is_diagnosis_q = any(w in text_lower for w in ["diagnose", "spot", "leaf", "blight", "yellow", "disease", "peela", "dhabba", "रोग", "बीमारी", "धब्बा", "நோய்", "తెగులు", "ರೋಗ", "ਰੋਗ"])

        # Topic 4: Pest & Insect Attack
        is_pest_q = any(w in text_lower for w in ["pest", "insect", "worm", "caterpillar", "aphid", "keeda", "illi", "कीड़ा", "इल्ली", "பூச்சி", "పురుగు", "ಕೀಟ", "ਕੀੜੇ"])

        # Topic 5: Organic & Bio Alternatives
        is_organic_q = any(w in text_lower for w in ["organic", "neem", "bio", "jaivik", "जैविक", "இயற்கை", "సేంద్రీయ", "ಸಾವಯವ", "सेंद्रिय", "ਜੈਵਿਕ"])

        # Topic 6: Harvest Safety & PHI
        is_phi_q = any(w in text_lower for w in ["phi", "safety", "harvest", "interval", "eat", "suraksha", "कटाई", "सुरक्षा", "அறுவடை", "కోత", "ಕಟಾವು", "ਵਾਢੀ"])

        # Clarifying Question 1: Missing Crop for specific Agronomic Questions
        if (is_fertilizer_q or is_diagnosis_q or is_pest_q) and not detected_crop:
            clarifying = {
                "field": "crop_type",
                "question": i18n["ask_crop"],
                "options": ["Rice (Paddy)", "Wheat", "Potato", "Tomato", "Maize", "Cotton"],
            }
            reply = f"{i18n['ask_crop']}\n\n1. 🌾 Rice (Paddy)\n2. 🌾 Wheat\n3. 🥔 Potato\n4. 🍅 Tomato\n5. 🌽 Maize\n6. 🌱 Cotton"
            audio = i18n["ask_crop"]
            return {
                "reply": reply,
                "language": lang,
                "audio_readout_text": audio,
                "quick_suggestions": ["Rice", "Wheat", "Potato", "Tomato"],
                "actions": [],
                "clarifying_question": clarifying,
                "source_attribution": i18n["source_attribution"],
            }

        # Clarifying Question 2: Missing Stage for Fertilizer dosing
        if is_fertilizer_q and detected_crop and not detected_stage:
            clarifying = {
                "field": "crop_stage",
                "question": f"{i18n['ask_stage']} ({detected_crop})",
                "options": ["Seedling / Basal", "Vegetative Growth", "Flowering / Anthesis", "Grain / Podding"],
            }
            reply = f"For {detected_crop}: {i18n['ask_stage']}\n\n1. 🌱 Seedling / Basal Sowing\n2. 🌿 Active Vegetative Tillering\n3. 🌸 Flowering / Anthesis\n4. 🌾 Grain / Pod Formation"
            audio = f"For {detected_crop}, {i18n['ask_stage']}"
            return {
                "reply": reply,
                "language": lang,
                "audio_readout_text": audio,
                "quick_suggestions": ["Seedling", "Vegetative", "Flowering", "Grain Filling"],
                "actions": [],
                "clarifying_question": clarifying,
                "source_attribution": i18n["source_attribution"],
            }

        # Response 1: Weather & Spray Advisory
        if is_weather_q:
            has_rain_kw = any(w in text_lower for w in ["rain", "barish", "badal", "बारिश", "மழை", "వర్షం", "ಮಳೆ", "पाऊस", "ਮੀਂਹ"])
            reply = i18n["weather_rain"] if has_rain_kw else i18n["weather_safe"]
            audio = "Weather warning: rain is forecasted. Do not spray today." if has_rain_kw else "Weather is favorable for foliar spraying. Spray during morning or evening hours."
            if lang == "hi":
                audio = "बारिश का अनुमान है। आज कीटनाशक का छिड़काव न करें।" if has_rain_kw else "मौसम छिड़काव के लिए अनुकूल है। सुबह या शाम को छिड़काव करें।"
            elif lang == "ta":
                audio = "மழை வாய்ப்பு உள்ளது. இன்று மருந்து தெளிக்க வேண்டாம்." if has_rain_kw else "மருந்து தெளிக்க வானிலை சாதகமாக உள்ளது. காலை அல்லது மாலையில் தெளிக்கவும்."
            
            return {
                "reply": reply,
                "language": lang,
                "audio_readout_text": audio,
                "quick_suggestions": ["Can I apply fertilizer today?", "What organic spray can I use?", "When is the next dry window?"],
                "actions": [
                    {
                        "step_number": 1,
                        "title": "Action & Spray Decision",
                        "instruction": "Suspend spraying" if has_rain_kw else "Proceed with spraying",
                        "dosage_or_metric": "0 mm rain window required",
                        "timing_window": "Wait 24h" if has_rain_kw else "7:00 AM – 10:00 AM",
                        "safety_precaution": "Avoid chemical wash-off and environmental loss",
                        "source": "IMD Agro-Meteorological Grid",
                    }
                ],
                "clarifying_question": None,
                "source_attribution": i18n["source_attribution"],
            }

        # Response 2: Crop-Specific Fertilizer Advisory
        if is_fertilizer_q and detected_crop:
            crop_key = detected_crop.lower()
            crop_data = CROP_TREATMENT_DATABASE.get(crop_key, {}).get("fertilizer")
            if crop_data:
                reply = (
                    f"**{detected_crop} ({detected_stage or 'All Stages'}) Fertilizer Schedule:**\n\n"
                    f"1. **Action & Dosage**: {crop_data['action']}\n"
                    f"2. **Application Timing**: {crop_data['timing']}\n"
                    f"3. **Safety & Precautions**: {crop_data['safety']}\n"
                    f"4. **Verified Source**: {crop_data['source']}"
                )
                audio = f"For {detected_crop}, apply {crop_data['action']}. {crop_data['timing']}"
            else:
                reply = f"**{detected_crop} Fertilizer Recommendation:**\n\n{i18n['fertilizer_general']}"
                audio = f"For {detected_crop}, apply balanced NPK. {i18n['fertilizer_general']}"

            return {
                "reply": reply,
                "language": lang,
                "audio_readout_text": audio,
                "quick_suggestions": ["Can I spray today?", "What micronutrient is needed?", "Is organic manure sufficient?"],
                "actions": [
                    {
                        "step_number": 1,
                        "title": "Fertilizer Dosing",
                        "instruction": crop_data["action"] if crop_data else "Balanced NPK application",
                        "dosage_or_metric": "Standard dosage per acre",
                        "timing_window": crop_data["timing"] if crop_data else "Split nitrogen application",
                        "safety_precaution": "Do not apply onto wet canopy",
                        "source": crop_data["source"] if crop_data else i18n["source_attribution"],
                    }
                ],
                "clarifying_question": None,
                "source_attribution": i18n["source_attribution"],
            }

        # Response 3: Organic Bio-Control
        if is_organic_q:
            return {
                "reply": i18n["organic_advice"],
                "language": lang,
                "audio_readout_text": "For organic control, apply Neem Oil 1500 ppm at 5 ml per liter of water during late afternoon.",
                "quick_suggestions": ["How to prepare NSKE?", "Can I mix with Trichoderma?", "Is it safe for pollinators?"],
                "actions": [
                    {
                        "step_number": 1,
                        "title": "Bio-Pesticide Application",
                        "instruction": "Neem Oil 1500 ppm foliar spray",
                        "dosage_or_metric": "5 ml / L water (75 ml per 15L pump)",
                        "timing_window": "Late afternoon (4:00 PM – 6:30 PM)",
                        "safety_precaution": "Zero residue, safe for pollinators and livestock",
                        "source": "National Centre for Organic & Natural Farming",
                    }
                ],
                "clarifying_question": None,
                "source_attribution": i18n["source_attribution"],
            }

        # Response 4: Safety & PHI
        if is_phi_q:
            return {
                "reply": i18n["phi_safety"],
                "language": lang,
                "audio_readout_text": "Always observe statutory Pre-Harvest Intervals of 14 to 21 days after spraying chemical pesticides.",
                "quick_suggestions": ["Which chemical has lowest PHI?", "What safety gear is required?", "Can produce be washed?"],
                "actions": [
                    {
                        "step_number": 1,
                        "title": "Pre-Harvest Interval (PHI)",
                        "instruction": "Wait minimum 14 days before harvest",
                        "dosage_or_metric": "14–21 days interval",
                        "timing_window": "Between last spray and harvest",
                        "safety_precaution": "Wear protective PPE, gloves and face mask",
                        "source": "Central Insecticides Board & Registration Committee",
                    }
                ],
                "clarifying_question": None,
                "source_attribution": i18n["source_attribution"],
            }

        # Condition entity detection if crop is detected or mentioned
        detected_condition = current_condition
        if not detected_condition and detected_crop:
            crop_key = detected_crop.lower()
            crop_treatments = CROP_TREATMENT_DATABASE.get(crop_key, {})
            for cond_k in crop_treatments.keys():
                if cond_k == "fertilizer":
                    continue
                cond_words = cond_k.replace("_", " ").split()
                if any(w in text_lower for w in cond_words) or cond_k in text_lower:
                    detected_condition = cond_k
                    break

        is_spray_or_treatment = any(w in text_lower for w in [
            "spray", "treat", "treatment", "control", "cure", "medicine", "dawa", "दवा", "इलाज",
            "छिड़काव", "மருந்து", "నివారణ", "ಔಷಧ", "ਦਵਾਈ", "fungicide", "pesticide", "insecticide"
        ])

        # Response 5: Targeted Pest / Condition Specific Treatment (Numbered Action Steps)
        if detected_crop and (is_pest_q or detected_condition or is_spray_or_treatment):
            crop_key = detected_crop.lower()
            treatments = CROP_TREATMENT_DATABASE.get(crop_key, {})
            treatment_item = None
            if detected_condition and detected_condition in treatments:
                treatment_item = treatments[detected_condition]
            else:
                for cond_k, cond_v in treatments.items():
                    if cond_k != "fertilizer":
                        treatment_item = cond_v
                        detected_condition = cond_k
                        break

            if treatment_item:
                cond_title = (detected_condition.replace("_", " ").title() if detected_condition else "Pest & Disease Control")
                reply = (
                    f"**{detected_crop} {cond_title} Protocol ({detected_stage or 'Active Season'}):**\n\n"
                    f"1. **Action & Dosage**: {treatment_item['action']}\n"
                    f"2. **Application Timing**: {treatment_item['timing']}\n"
                    f"3. **Safety & PHI**: {treatment_item['safety']}\n"
                    f"4. **Verified Source**: {treatment_item['source']}"
                )
                audio = f"For {detected_crop}, {treatment_item['action']}. {treatment_item['timing']}"
                return {
                    "reply": reply,
                    "language": lang,
                    "audio_readout_text": audio,
                    "quick_suggestions": ["Can I spray today?", "What organic option can I use?", "What is the Pre-Harvest Interval (PHI)?"],
                    "actions": [
                        {
                            "step_number": 1,
                            "title": f"{detected_crop} {cond_title}",
                            "instruction": treatment_item["action"],
                            "dosage_or_metric": "Exact dosage per liter of water",
                            "timing_window": treatment_item["timing"],
                            "safety_precaution": treatment_item["safety"],
                            "source": treatment_item["source"],
                        }
                    ],
                    "clarifying_question": None,
                    "source_attribution": treatment_item["source"],
                }

        # Response 6: Diagnosis Guidance (Visual leaf scan guidance)
        if is_diagnosis_q:
            return {
                "reply": i18n["diagnose_guidance"],
                "language": lang,
                "audio_readout_text": "To diagnose crop diseases, take a clear focused photo of the affected leaf in natural sunlight and upload it to the diagnose screen.",
                "quick_suggestions": ["Take photo of leaf", "Check common diseases", "How to prevent fungal rot?"],
                "actions": [
                    {
                        "step_number": 1,
                        "title": "Visual Diagnosis",
                        "instruction": "Capture clear leaf photo without flash in natural daylight",
                        "dosage_or_metric": "Single focused photo",
                        "timing_window": "Inspect mornings for fresh sporulation",
                        "safety_precaution": "Do not touch spores with bare hands",
                        "source": "ICAR-IARI Crop Pathology Guidelines",
                    }
                ],
                "clarifying_question": None,
                "source_attribution": i18n["source_attribution"],
            }

        # Default Greeting / Agronomic Fallback
        return {
            "reply": i18n["greeting"],
            "language": lang,
            "audio_readout_text": i18n["greeting"],
            "quick_suggestions": [
                "📸 Diagnose Crop",
                "🌦️ Can I spray today?",
                "🧪 Fertilizer advice for Wheat",
                "🌿 Organic pest spray",
            ],
            "actions": [],
            "clarifying_question": None,
            "source_attribution": i18n["source_attribution"],
        }

voice_chat_service = VoiceChatService()
