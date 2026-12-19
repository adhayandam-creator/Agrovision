from fastapi import APIRouter
from app.schemas.chat import ChatRequest, ChatResponse
from app.services.voice_chat_service import voice_chat_service

router = APIRouter(prefix="/api/chat", tags=["Multilingual Conversational Assistant"])

@router.post("", response_model=ChatResponse)
async def chat_with_assistant(req: ChatRequest):
    """
    Multilingual AI Agricultural Chatbot Assistant.
    Provides context-aware treatment, fertilizer, spray window, and PHI guidance.
    """
    res = voice_chat_service.generate_chat_reply(
        message=req.message,
        crop_type=req.crop_type,
        crop_stage=req.crop_stage,
        current_condition=req.current_condition,
        location=req.location,
        language=req.language or "en",
    )
    return ChatResponse(
        reply=res["reply"],
        language=res["language"],
        audio_readout_text=res.get("audio_readout_text"),
        quick_suggestions=res.get("quick_suggestions", []),
        actions=res.get("actions", []),
        clarifying_question=res.get("clarifying_question"),
        source_attribution=res.get("source_attribution"),
    )
