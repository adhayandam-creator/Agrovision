from pydantic import BaseModel
from typing import Optional, List, Dict, Any

class ChatMessage(BaseModel):
    role: str  # "user" or "assistant"
    content: str

class ChatRequest(BaseModel):
    message: str
    crop_type: Optional[str] = None
    crop_stage: Optional[str] = None
    current_condition: Optional[str] = None
    location: Optional[str] = None
    language: Optional[str] = "en"
    history: Optional[List[ChatMessage]] = []

class ActionStep(BaseModel):
    step_number: int
    title: str
    instruction: str
    dosage_or_metric: Optional[str] = None
    timing_window: Optional[str] = None
    safety_precaution: Optional[str] = None
    source: Optional[str] = None

class ClarifyingQuestion(BaseModel):
    field: str
    question: str
    options: List[str]

class ChatResponse(BaseModel):
    reply: str
    language: str
    audio_readout_text: Optional[str] = None
    quick_suggestions: List[str] = []
    actions: Optional[List[ActionStep]] = []
    clarifying_question: Optional[ClarifyingQuestion] = None
    source_attribution: Optional[str] = None
