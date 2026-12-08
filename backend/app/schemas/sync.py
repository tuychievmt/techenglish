from __future__ import annotations

from typing import Dict, List, Literal, Optional

from pydantic import BaseModel, Field, field_validator


class Sm2ItemPayload(BaseModel):
    normalized_term: str = Field(min_length=1, max_length=128)
    repetitions: int = Field(default=0, ge=0, le=1000)
    ease_factor: float = Field(default=2.5, ge=1.3, le=5.0)
    interval_days: int = Field(default=0, ge=0, le=36500)
    next_review_at_ms: int = Field(default=0, ge=0, le=4102444800000)
    client_timestamp_ms: int


class SyncEventInput(BaseModel):
    event_id: str = Field(min_length=1, max_length=128)
    event_type: str = Field(min_length=1, max_length=64)
    client_reported_xp: int = 0
    client_timestamp_ms: int
    session_duration_ms: int = 2000
    is_correct: bool = True
    payload_json: str = Field(default="{}", max_length=4096)


SyncEventItem = SyncEventInput


class SyncBatchRequest(BaseModel):
    events: List[SyncEventInput] = Field(default_factory=list, max_length=200)
    sm2_updates: List[Sm2ItemPayload] = Field(default_factory=list, max_length=1000)
    favorite_terms: List[str] = Field(default_factory=list, max_length=1000)
    custom_words: Dict[str, str] = Field(default_factory=dict)
    play_integrity_token: Optional[str] = Field(default=None, max_length=4096)
    play_integrity_nonce: Optional[str] = Field(default=None, max_length=256)
    sync_mode: Literal["ranked", "unranked"] = "ranked"

    @field_validator("favorite_terms")
    @classmethod
    def check_favorite_terms(cls, terms: List[str]) -> List[str]:
        for term in terms:
            if len(term) > 128:
                raise ValueError("favorite_terms item exceeds 128 characters")
        return terms

    @field_validator("custom_words")
    @classmethod
    def check_custom_words(cls, words: Dict[str, str]) -> Dict[str, str]:
        if len(words) > 500:
            raise ValueError("custom_words cannot exceed 500 entries")
        for key, val in words.items():
            if len(key) > 128:
                raise ValueError("custom_words key exceeds 128 characters")
            if len(val) > 256:
                raise ValueError("custom_words value exceeds 256 characters")
        return words
