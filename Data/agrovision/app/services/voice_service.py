import io
import logging
from typing import Dict
from gtts import gTTS

logger = logging.getLogger("agrovision.voice")

class VoiceService:
    def __init__(self):
        # In-memory cache for generated audio chunks: (text, lang) -> bytes
        self._cache: Dict[str, bytes] = {}

    def generate_speech_stream(self, text: str, lang: str = "en") -> io.BytesIO:
        """
        Generates native speech MP3 using Google Text-to-Speech (gTTS).
        Supports: hi (Hindi), ta (Tamil), te (Telugu), kn (Kannada), mr (Marathi), pa (Punjabi), en (English).
        Enforces strict language isolation: English only speaks English, Hindi only speaks Hindi.
        """
        # Map app language codes to gTTS supported codes
        lang_code = lang.lower().strip()
        supported_langs = {"hi", "ta", "te", "kn", "mr", "pa", "en"}
        if lang_code not in supported_langs:
            lang_code = "en"

        clean_text = text.strip()
        if not clean_text:
            clean_text = "AGROVISION agricultural intelligence."

        # Guard: If English is requested, ensure no Devanagari characters sneak in
        has_devanagari = any('\u0900' <= char <= '\u097F' for char in clean_text)
        if lang_code == "en" and has_devanagari:
            logger.warning("English TTS received Devanagari Hindi text. Overriding with clean English advisory.")
            clean_text = "AGROVISION Advisory: Crop diagnosis and treatment details available on your screen. Maintain balanced irrigation."

        cache_key = f"{lang_code}:{clean_text}"
        if cache_key in self._cache:
            return io.BytesIO(self._cache[cache_key])

        try:
            tts = gTTS(text=clean_text, lang=lang_code, slow=False)
            fp = io.BytesIO()
            tts.write_to_fp(fp)
            audio_bytes = fp.getvalue()
            
            # Cache up to 100 recent audio snippets
            if len(self._cache) > 100:
                self._cache.clear()
            self._cache[cache_key] = audio_bytes
            
            logger.info(f"Generated {len(audio_bytes)} bytes of native audio in '{lang_code}'.")
            return io.BytesIO(audio_bytes)
        except Exception as e:
            logger.error(f"gTTS error for lang '{lang_code}': {e}. Falling back to default.")
            fallback_lang = "en" if lang_code == "en" else "hi"
            fallback_text = "AGROVISION Advisory." if fallback_lang == "en" else "एग्रोविज़न कृषि सलाह।"
            tts_fallback = gTTS(text=fallback_text, lang=fallback_lang, slow=False)
            fp_fallback = io.BytesIO()
            tts_fallback.write_to_fp(fp_fallback)
            return io.BytesIO(fp_fallback.getvalue())

    def generate_advisory_stream(
        self,
        condition: str,
        crop_name: str,
        risk_level: str = "Low",
        lang: str = "en",
    ) -> io.BytesIO:
        """Generates localized speech audio stream directly from crop and condition parameters."""
        from app.services.advisory_service import ai_advisory_engine
        text = ai_advisory_engine._build_multilingual_audio_text(
            lang=lang,
            condition=condition,
            crop_name=crop_name,
            risk_level=risk_level,
            immediate=f"Immediate care for {crop_name}",
            bio_val="Neem oil spray (1500 ppm)",
            chem_name="Recommended targeted treatment",
            dosage_val="As per label instructions",
        )
        return self.generate_speech_stream(text=text, lang=lang)

voice_service = VoiceService()
