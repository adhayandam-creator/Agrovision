from fastapi import APIRouter, Query, Response
from fastapi.responses import StreamingResponse
from app.services.voice_service import voice_service

router = APIRouter(prefix="/api/voice", tags=["Multilingual AI Voice Streaming"])

@router.get("/tts")
async def stream_text_to_speech(
    text: str = Query(..., min_length=1, description="Text to speak in native language"),
    lang: str = Query("en", description="Language code: en, hi, ta, te, kn, mr"),
):
    """
    Streams high-fidelity native speech audio (MP3) in the requested Indian language.
    Guarantees native pronunciation regardless of browser or OS-installed voice packs.
    """
    audio_io = voice_service.generate_speech_stream(text=text, lang=lang)
    audio_io.seek(0)

    return StreamingResponse(
        audio_io,
        media_type="audio/mpeg",
        headers={
            "Content-Disposition": "inline; filename=agrovision_speech.mp3",
            "Cache-Control": "public, max-age=3600",
        },
    )

@router.get("/advisory-speech")
async def stream_advisory_speech(
    condition: str = Query("healthy_leaf", description="Crop condition or pest name"),
    crop: str = Query("Wheat", description="Crop name"),
    risk: str = Query("Low", description="Risk level"),
    lang: str = Query("en", description="Language code: en, hi, ta, te, kn, mr"),
):
    """
    Direct endpoint to generate and stream localized advisory speech on-the-fly.
    Strictly ensures English speaks English, Hindi speaks Hindi, and regional languages speak their native script.
    """
    audio_io = voice_service.generate_advisory_stream(
        condition=condition,
        crop_name=crop,
        risk_level=risk,
        lang=lang,
    )
    audio_io.seek(0)

    return StreamingResponse(
        audio_io,
        media_type="audio/mpeg",
        headers={
            "Content-Disposition": f"inline; filename=advisory_{lang}.mp3",
            "Cache-Control": "public, max-age=3600",
        },
    )
