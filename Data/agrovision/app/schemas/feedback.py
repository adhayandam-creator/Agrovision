from pydantic import BaseModel
from typing import Optional
from datetime import datetime

class FeedbackCreate(BaseModel):
    report_id: str
    outcome: str  # "Yes", "Partially", "No", "Not sure"
    comments: Optional[str] = None

class FeedbackOut(BaseModel):
    id: str
    report_id: str
    outcome: str
    comments: Optional[str] = None
    created_at: datetime

    class Config:
        from_attributes = True
