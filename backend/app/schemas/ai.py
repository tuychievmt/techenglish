from __future__ import annotations

import re
from typing import Any, Literal

from pydantic import BaseModel, Field, field_validator

from app.anti_cheat import V4_TRACK_IDS

LessonStepType = Literal[
    "SelectMeaning",
    "BuildPhrase",
    "MatchPairs",
    "DebugSnippet",
    "ListenOrSpeak",
    "ExplainCode",
]

# Accepts "SelectMeaning", "select_meaning", "SELECT_MEANING" and the domain StepKind short names.
_STEP_ALIASES = {
    "selectmeaning": "SelectMeaning",
    "select": "SelectMeaning",
    "buildphrase": "BuildPhrase",
    "build": "BuildPhrase",
    "matchpairs": "MatchPairs",
    "match": "MatchPairs",
    "debugsnippet": "DebugSnippet",
    "debug": "DebugSnippet",
    "listenorspeak": "ListenOrSpeak",
    "listen": "ListenOrSpeak",
    "explaincode": "ExplainCode",
    "explain": "ExplainCode",
}


class ExplainMistakeRequest(BaseModel):
    """POST /v1/ai/explain-mistake — «Почему? (AI)» in the lesson verdict sheet."""

    track_id: str = Field(default="BACKEND", max_length=32)
    step_type: LessonStepType
    prompt: str = Field(min_length=1, max_length=1200)
    user_answer: str = Field(default="", max_length=600)
    correct_answer: str = Field(min_length=1, max_length=600)
    locale: Literal["ru", "tg"] = "ru"

    @field_validator("track_id", mode="before")
    @classmethod
    def normalize_track(cls, value: Any) -> Any:
        track = str(value or "BACKEND").strip().upper()
        if track not in V4_TRACK_IDS:
            raise ValueError(f"unknown track_id; expected one of {sorted(V4_TRACK_IDS)}")
        return track

    @field_validator("step_type", mode="before")
    @classmethod
    def normalize_step(cls, value: Any) -> Any:
        if isinstance(value, str):
            key = re.sub(r"[^a-z]", "", value.lower())
            return _STEP_ALIASES.get(key, value)
        return value

    @field_validator("locale", mode="before")
    @classmethod
    def normalize_locale(cls, value: Any) -> Any:
        if isinstance(value, str):
            return value.strip().lower()[:2]
        return value
