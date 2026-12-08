from __future__ import annotations

from typing import Any, List, Literal, Optional

from pydantic import BaseModel, Field, field_validator

from app.voice_storage import MAX_VOICE_SECONDS

AiRole = Literal["backend", "android", "system_design", "devops_sre", "ml_ai"]
AiLevel = Literal["intern", "junior", "middle", "senior", "staff", "lead"]
AiReviewContext = Literal[
    "pull_request",
    "github_pr",
    "pr_comment",
    "code_review",
    "commit_message",
    "incident_report",
    "slack_thread",
    "issue",
]


def _normalize_lower(value: Any) -> Any:
    if isinstance(value, str):
        return value.strip().lower()
    return value


class AiInterviewRequest(BaseModel):
    role: AiRole = "backend"
    level: AiLevel = "middle"
    question_en: str = Field(default="", max_length=600)
    user_answer_text: str = Field(max_length=4000)
    turn_index: int = Field(default=0, ge=0, le=1000)
    consent_accepted: bool = Field(default=False)

    @field_validator("role", "level", mode="before")
    @classmethod
    def normalize_enum_fields(cls, value: Any) -> Any:
        return _normalize_lower(value)


class AiCodeReviewRequest(BaseModel):
    draft_text: str = Field(max_length=4000)
    context: AiReviewContext = "pull_request"
    consent_accepted: bool = Field(default=False)

    @field_validator("context", mode="before")
    @classmethod
    def normalize_context(cls, value: Any) -> Any:
        return _normalize_lower(value)


class WsTicketRequest(BaseModel):
    scope: Optional[str] = Field(default=None, max_length=32)


class PostRoomMessageRequest(BaseModel):
    body: str


class PvpMatchmakeRequest(BaseModel):
    force_training_fallback: bool = False


class PvpSubmitRequest(BaseModel):
    answers: List[int] = Field(default_factory=list)


class PvpDisconnectRequest(BaseModel):
    reason: str = "network_drop"


class PeerReviewSubmitRequest(BaseModel):
    case_id: str = "daily_deploy_rollback"
    text_response: str = ""
    voice_base64: Optional[str] = None
    voice_duration_seconds: int = Field(default=0, ge=0, le=MAX_VOICE_SECONDS)
    voice_content_type: str = "audio/mp4"


class PeerReviewFeedbackRequest(BaseModel):
    rating_stars: int = Field(ge=1, le=5)
    comment_text: str
