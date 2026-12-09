"""v4: Gemini thinkingBudget=0, 45 s timeout, fallback-model retry, safe logging, low-effort heuristics, HEAD /health."""
from __future__ import annotations

import asyncio
import json
import logging

import httpx
import pytest
from fastapi.testclient import TestClient

from app.ai_proxy import (
    GEMINI_MIN_TIMEOUT_SECONDS,
    GeminiCallError,
    HttpxGeminiClient,
    _heuristic_interview_fallback,
    classify_low_effort_answer,
    evaluate_interview_answer_async,
    get_gemini_client,
)
from app.main import create_app

API_KEY = "test-secret-gemini-key-123"
SCHEMA = {"type": "OBJECT", "properties": {"ok": {"type": "STRING"}}}


def _ok_body(text: str = '{"ok": "yes"}') -> dict:
    return {"candidates": [{"content": {"parts": [{"text": text}]}}]}


class _Recorder:
    def __init__(self, responder):
        self.requests: list[httpx.Request] = []
        self._responder = responder

    def __call__(self, request: httpx.Request) -> httpx.Response:
        self.requests.append(request)
        return self._responder(request, len(self.requests))

    def models(self) -> list[str]:
        return [r.url.path.split("/models/")[1].split(":")[0] for r in self.requests]

    def payloads(self) -> list[dict]:
        return [json.loads(r.content) for r in self.requests]


def _client(recorder: _Recorder, fallback: str | None = "gemini-2.5-flash") -> HttpxGeminiClient:
    return HttpxGeminiClient(
        api_key=API_KEY,
        model="gemini-3.8-flash",
        fallback_model=fallback,
        transport=httpx.MockTransport(recorder),
    )


def test_sends_thinking_budget_zero_and_default_timeout_is_45s():
    rec = _Recorder(lambda req, n: httpx.Response(200, json=_ok_body()))
    client = _client(rec)
    assert client.timeout_seconds >= 45.0
    assert asyncio.run(client.generate_json("hi", SCHEMA)) == {"ok": "yes"}
    payload = rec.payloads()[0]
    assert payload["generationConfig"]["thinkingConfig"] == {"thinkingBudget": 0}
    assert rec.models() == ["gemini-3.8-flash"]
    assert client.last_model_used == "gemini-3.8-flash"
    assert API_KEY not in str(rec.requests[0].url)


def test_env_timeout_below_floor_is_raised_to_45(monkeypatch):
    monkeypatch.setenv("GEMINI_API_KEY", API_KEY)
    monkeypatch.setenv("GEMINI_TIMEOUT_SECONDS", "12.0")
    client = get_gemini_client()
    assert client is not None
    assert client.timeout_seconds == GEMINI_MIN_TIMEOUT_SECONDS == 45.0


def test_rejected_thinking_config_retries_same_model_without_it():
    def responder(req, n):
        body = json.loads(req.content)
        if "thinkingConfig" in body["generationConfig"]:
            return httpx.Response(400, json={"error": {"message": "thinkingConfig is not supported"}})
        return httpx.Response(200, json=_ok_body())

    rec = _Recorder(responder)
    assert asyncio.run(_client(rec).generate_json("hi", SCHEMA)) == {"ok": "yes"}
    assert rec.models() == ["gemini-3.8-flash", "gemini-3.8-flash"]
    assert "thinkingConfig" not in rec.payloads()[1]["generationConfig"]


@pytest.mark.parametrize("status_code", [429, 500, 502, 503, 504])
def test_retryable_status_falls_back_to_secondary_model(status_code, caplog):
    def responder(req, n):
        if "gemini-3.8-flash" in req.url.path:
            return httpx.Response(status_code, text=f"overloaded {API_KEY} " + "x" * 600)
        return httpx.Response(200, json=_ok_body())

    rec = _Recorder(responder)
    client = _client(rec)
    with caplog.at_level(logging.WARNING, logger="techenglish.ai_proxy"):
        assert asyncio.run(client.generate_json("hi", SCHEMA)) == {"ok": "yes"}
    assert rec.models() == ["gemini-3.8-flash", "gemini-2.5-flash"]
    assert client.last_model_used == "gemini-2.5-flash"
    logs = caplog.text
    assert "kind=http_status" in logs and f"status={status_code}" in logs
    assert API_KEY not in logs
    body_logged = logs.split("body=")[1].splitlines()[0]
    assert len(body_logged) <= 300


def test_timeout_falls_back_to_secondary_model(caplog):
    def responder(req, n):
        if "gemini-3.8-flash" in req.url.path:
            raise httpx.ReadTimeout("thinking too long", request=req)
        return httpx.Response(200, json=_ok_body())

    rec = _Recorder(responder)
    with caplog.at_level(logging.WARNING, logger="techenglish.ai_proxy"):
        assert asyncio.run(_client(rec).generate_json("hi", SCHEMA)) == {"ok": "yes"}
    assert rec.models() == ["gemini-3.8-flash", "gemini-2.5-flash"]
    assert "kind=timeout" in caplog.text


def test_non_retryable_status_does_not_try_fallback():
    rec = _Recorder(lambda req, n: httpx.Response(403, text="forbidden"))
    with pytest.raises(GeminiCallError) as err:
        asyncio.run(_client(rec).generate_json("hi", SCHEMA))
    assert err.value.kind == "http_status" and err.value.status_code == 403
    assert rec.models() == ["gemini-3.8-flash"]


def test_both_models_failing_yields_clean_fallback_without_internal_codes_in_text():
    rec = _Recorder(lambda req, n: httpx.Response(503, text="unavailable"))
    result = asyncio.run(
        evaluate_interview_answer_async(
            "backend", "middle", "", "I use idempotency keys stored in the same transaction.", 0, _client(rec)
        )
    )
    assert result["is_fallback"] is True
    assert result["fallback_reason"] == "gemini_http_error"
    for field in ("feedback_ru", "improved_answer_en", "next_question_en"):
        assert "gemini_" not in result[field]


@pytest.mark.parametrize(
    "answer, kind",
    [
        ("i don't know", "refusal"),
        ("Не знаю", "refusal"),
        ("asdkjh qwrtzx plmkn", "gibberish"),
        ("use cache", "too_short"),
        ("I would use idempotency keys with a unique constraint in Postgres.", None),
    ],
)
def test_low_effort_classification(answer, kind):
    assert classify_low_effort_answer(answer) == kind


@pytest.mark.parametrize("answer", ["i don't know", "не знаю", "asdkjh qwrtzx plmkn", "use cache"])
def test_low_effort_answers_score_low_and_are_not_echoed(answer):
    res = _heuristic_interview_fallback("backend", "middle", "Q?", answer, False, 0, "gemini_timeout")
    assert 0 <= res["english_score"] <= 15
    assert 0 <= res["technical_score"] <= 15
    assert "Ответ понятен" not in res["feedback_ru"]
    assert answer.lower() not in res["improved_answer_en"].lower()


def test_health_supports_head_and_get():
    client = TestClient(create_app())
    assert client.head("/health").status_code == 200
    assert client.get("/health").json()["status"] == "ok"
