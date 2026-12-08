from __future__ import annotations

import re
from typing import Optional

from pydantic import BaseModel, Field, field_validator

_EMAIL_RE = re.compile(r"^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)+$")


def _validate_email(value: str) -> str:
    cleaned = value.strip().lower()
    if len(cleaned) < 5 or len(cleaned) > 254 or not _EMAIL_RE.match(cleaned):
        raise ValueError("Invalid email address")
    return cleaned


class RegisterRequest(BaseModel):
    email: str = Field(min_length=5, max_length=254)
    password: str = Field(min_length=8, max_length=128)
    username: str = Field(min_length=3, max_length=24)
    display_name: str = Field(default="Разработчик", max_length=60)
    age_confirmed_16_plus: bool

    @field_validator("email")
    @classmethod
    def check_email(cls, v: str) -> str:
        return _validate_email(v)


class LoginRequest(BaseModel):
    email: str = Field(min_length=5, max_length=254)
    password: str = Field(min_length=1, max_length=128)

    @field_validator("email")
    @classmethod
    def check_email(cls, v: str) -> str:
        return _validate_email(v)


class RefreshRequest(BaseModel):
    refresh_token: str = Field(min_length=1, max_length=4096)


class LogoutRequest(BaseModel):
    refresh_token: Optional[str] = Field(default=None, max_length=4096)
    all_sessions: bool = False


class OAuthPkceExchangeRequest(BaseModel):
    authorization_code: str = Field(min_length=4)
    code_verifier: str = Field(min_length=43, max_length=128)
    code_challenge: str = Field(min_length=20)
    provider_email: str
    suggested_username: str
    oauth_avatar_url: Optional[str] = None


class PasswordResetConfirmRequest(BaseModel):
    email: str = Field(min_length=5, max_length=254)
    reset_token: str = Field(min_length=1, max_length=256)
    new_password: str = Field(min_length=8, max_length=128)

    @field_validator("email")
    @classmethod
    def check_email(cls, v: str) -> str:
        return _validate_email(v)


class OAuthTicketExchangeRequest(BaseModel):
    ticket: str = Field(min_length=16, max_length=256)
    code_verifier: Optional[str] = Field(default=None, max_length=256)
