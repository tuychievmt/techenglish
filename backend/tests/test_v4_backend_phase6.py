"""TechEnglish 4.0.0 — Фаза 6: Alembic 0008, «Путь» sync events, explain-mistake, apk_sha256 fallback."""
from __future__ import annotations

import json
import os
import sys
import time
import uuid
from pathlib import Path
from typing import Any, Dict, List, Optional

import httpx
import pytest
from fastapi.testclient import TestClient
from sqlalchemy import create_engine, inspect

BACKEND_DIR = Path(__file__).resolve().parent.parent
if str(BACKEND_DIR) not in sys.path:
    sys.path.insert(0, str(BACKEND_DIR))

os.environ.setdefault("DATABASE_URL", f"sqlite:///{BACKEND_DIR / 'test_stage3.db'}")
os.environ["PLAY_INTEGRITY_STRICT"] = "false"

from app.ai_proxy import get_gemini_client  # noqa: E402
from app.anti_cheat import utc5_day_str  # noqa: E402
from app.main import app  # noqa: E402
from app.models import Base, engine  # noqa: E402

client = TestClient(app)


@pytest.fixture(autouse=True)
def reset_database():
    Base.metadata.drop_all(bind=engine)
    Base.metadata.create_all(bind=engine)
    yield
    app.dependency_overrides.pop(get_gemini_client, None)
    Base.metadata.drop_all(bind=engine)


def _register(email: str, username: str) -> Dict[str, str]:
    res = client.post(
        "/v1/auth/register",
        json={
            "email": email,
            "password": "StrongPassword123!",
            "username": username,
            "age_confirmed_16_plus": True,
        },
    )
    assert res.status_code == 201, res.text
    return {"Authorization": f"Bearer {res.json()['access_token']}"}


def _now() -> int:
    return int(time.time() * 1000)


def _event(event_type: str, payload: Dict[str, Any], xp: int, ts: Optional[int] = None,
           duration_ms: int = 95_000, event_id: Optional[str] = None) -> Dict[str, Any]:
    return {
        "event_id": event_id or str(uuid.uuid4()),
        "event_type": event_type,
        "client_reported_xp": xp,
        "client_timestamp_ms": ts if ts is not None else _now() - 1_000,
        "session_duration_ms": duration_ms,
        "payload_json": json.dumps(payload),
    }


def _lesson(node_id: str, accuracy: int = 80, track: str = "BACKEND", **kw: Any) -> Dict[str, Any]:
    payload = {"trackId": track, "nodeId": node_id, "nodeType": "LESSON", "xp": 20,
               "accuracy": accuracy, "maxCombo": 5, "completedNodes": 1}
    return _event("LESSON_NODE_COMPLETED", payload, 20, **kw)


def _sync(headers: Dict[str, str], events: List[Dict[str, Any]], mode: str = "ranked") -> Dict[str, Any]:
    res = client.post("/v1/sync/events", headers=headers, json={"events": events, "sync_mode": mode})
    assert res.status_code == 200, res.text
    return res.json()


def _state(headers: Dict[str, str]) -> Dict[str, Any]:
    res = client.get("/v1/sync/state", headers=headers)
    assert res.status_code == 200, res.text
    return res.json()


# ---------------------------------------------------------------- Alembic 0008

def test_alembic_0008_creates_and_drops_v4_tables(tmp_path: Path) -> None:
    from alembic import command
    from alembic.config import Config

    url = f"sqlite:///{tmp_path / 'alembic_0008.db'}"
    cfg = Config(str(BACKEND_DIR / "alembic.ini"))
    cfg.set_main_option("sqlalchemy.url", url)
    eng = create_engine(url, future=True)
    try:
        command.upgrade(cfg, "0007_audit_hardening")
        insp = inspect(eng)
        assert "user_track_node_progress" not in insp.get_table_names()
        assert "active_track_id" not in {c["name"] for c in insp.get_columns("users")}

        command.upgrade(cfg, "0008_v4_tracks_and_quests")
        insp = inspect(eng)
        users_cols = {c["name"]: c for c in insp.get_columns("users")}
        assert users_cols["active_track_id"]["nullable"] is True
        assert "BACKEND" in str(users_cols["active_track_id"]["default"])

        node_cols = {c["name"] for c in insp.get_columns("user_track_node_progress")}
        assert {"user_id", "track_id", "node_id", "best_accuracy", "completed_at"} <= node_cols
        node_uniques = [u["column_names"] for u in insp.get_unique_constraints("user_track_node_progress")]
        assert ["user_id", "track_id", "node_id"] in node_uniques

        quest_cols = {c["name"] for c in insp.get_columns("user_daily_quests")}
        assert {"user_id", "quest_date", "quest_type", "progress", "target", "claimed"} <= quest_cols
        quest_uniques = [u["column_names"] for u in insp.get_unique_constraints("user_daily_quests")]
        assert ["user_id", "quest_date", "quest_type"] in quest_uniques

        command.downgrade(cfg, "0007_audit_hardening")
        insp = inspect(eng)
        tables = set(insp.get_table_names())
        assert "user_track_node_progress" not in tables
        assert "user_daily_quests" not in tables
        assert "active_track_id" not in {c["name"] for c in insp.get_columns("users")}

        command.upgrade(cfg, "head")
        assert "user_daily_quests" in set(inspect(eng).get_table_names())
    finally:
        eng.dispose()


# ---------------------------------------------------------------- Sync 4.0

def test_lesson_node_completed_awards_xp_once_and_restores_on_new_device() -> None:
    hdr = _register("v4_nodes@example.com", "v4_nodes")
    first = _lesson("backend-u1-n1", accuracy=70)
    r1 = _sync(hdr, [first, _lesson("backend-u1-n2", accuracy=90)])
    assert len(r1["accepted_event_ids"]) == 2
    assert r1["awarded_xp"] == 40
    assert r1["tampering_flags"] == 0

    # Idempotency: the same event_id is a duplicate and awards nothing.
    r2 = _sync(hdr, [first])
    assert r2["duplicate_event_ids"] == [first["event_id"]]
    assert r2["awarded_xp"] == 0
    assert r2["server_total_xp"] == 40

    # Anti-farming: replaying the node on the same day is accepted (best accuracy kept) with 0 XP.
    r3 = _sync(hdr, [_lesson("backend-u1-n1", accuracy=100)])
    assert len(r3["accepted_event_ids"]) == 1
    assert r3["awarded_xp"] == 0

    state = _state(hdr)
    assert state["server_total_xp"] == 40
    assert state["active_track_id"] == "BACKEND"
    nodes = {n["node_id"]: n for n in state["completed_nodes"]}
    assert set(nodes) == {"backend-u1-n1", "backend-u1-n2"}
    assert nodes["backend-u1-n1"]["best_accuracy"] == 100
    assert nodes["backend-u1-n1"]["track_id"] == "BACKEND"


def test_lesson_node_replay_on_a_later_day_awards_xp_again() -> None:
    hdr = _register("v4_replay@example.com", "v4_replay")
    two_days_ago = _now() - 2 * 24 * 60 * 60 * 1000
    assert _sync(hdr, [_lesson("frontend-u1-n1", track="FRONTEND", ts=two_days_ago)])["awarded_xp"] == 20
    assert _sync(hdr, [_lesson("frontend-u1-n1", track="FRONTEND")])["awarded_xp"] == 20
    node = _state(hdr)["completed_nodes"][0]
    assert node["completed_at_ms"] == two_days_ago


def test_implausibly_fast_lesson_syncs_progress_without_xp() -> None:
    hdr = _register("v4_fast@example.com", "v4_fast")
    res = _sync(hdr, [_lesson("backend-u1-n1", duration_ms=1_000)])
    assert len(res["accepted_event_ids"]) == 1
    assert res["awarded_xp"] == 0
    assert [n["node_id"] for n in _state(hdr)["completed_nodes"]] == ["backend-u1-n1"]


def test_tampered_lesson_xp_is_clamped_to_canonical() -> None:
    hdr = _register("v4_tamper@example.com", "v4_tamper")
    ev = _lesson("backend-u1-n1")
    ev["client_reported_xp"] = 5000
    res = _sync(hdr, [ev])
    assert res["awarded_xp"] == 20
    assert res["tampering_flags"] == 1


def test_invalid_v4_payloads_are_rejected_without_side_effects() -> None:
    hdr = _register("v4_invalid@example.com", "v4_invalid")
    bad_track = _lesson("backend-u1-n1", track="COBOL")
    bad_node = _event("LESSON_NODE_COMPLETED", {"trackId": "BACKEND", "nodeId": "../etc"}, 20)
    bad_json = _event("TRACK_CHANGED", {}, 0)
    bad_json["payload_json"] = "not-json"
    bad_quest = _event("DAILY_QUEST_CLAIMED", {"date": utc5_day_str(_now()), "quest": "WIN_LOTTERY"}, 0)
    stale_quest_date = _event("DAILY_QUEST_CLAIMED", {"date": "2020-01-01", "quest": "COMPLETE_LESSON"}, 0)
    res = _sync(hdr, [bad_track, bad_node, bad_json, bad_quest, stale_quest_date])
    assert res["accepted_event_ids"] == []
    assert {r["reason"] for r in res["rejected_events"]} == {"INVALID_PAYLOAD"}
    assert len(res["rejected_events"]) == 5
    state = _state(hdr)
    assert state["completed_nodes"] == []
    assert state["daily_quests"] == []
    assert state["server_total_xp"] == 0


def test_track_changed_is_last_writer_wins_by_client_time() -> None:
    hdr = _register("v4_track@example.com", "v4_track")
    now = _now()
    newer = _event("TRACK_CHANGED", {"trackId": "SYSTEM_DESIGN"}, 0, ts=now - 1_000)
    older = _event("TRACK_CHANGED", {"trackId": "FRONTEND"}, 0, ts=now - 60_000)
    res = _sync(hdr, [newer, older])
    assert len(res["accepted_event_ids"]) == 2
    assert res["awarded_xp"] == 0
    assert _state(hdr)["active_track_id"] == "SYSTEM_DESIGN"

    # An old offline event arriving in a later batch cannot undo the newer switch.
    _sync(hdr, [_event("TRACK_CHANGED", {"track_id": "algorithms"}, 0, ts=now - 120_000)])
    assert _state(hdr)["active_track_id"] == "SYSTEM_DESIGN"

    _sync(hdr, [_event("TRACK_CHANGED", {"trackId": "ANDROID_KOTLIN"}, 0, ts=now)])
    assert _state(hdr)["active_track_id"] == "ANDROID_KOTLIN"


def test_daily_quest_claim_is_idempotent_and_awards_no_ranked_xp() -> None:
    hdr = _register("v4_quest@example.com", "v4_quest")
    today = utc5_day_str(_now())
    claim = _event("DAILY_QUEST_CLAIMED", {"date": today, "quest": "REVIEW_10_TERMS", "xp": 15}, 0)
    r1 = _sync(hdr, [claim])
    assert r1["accepted_event_ids"] == [claim["event_id"]]
    assert r1["awarded_xp"] == 0

    # A second claim of the same quest (new event_id) keeps a single row.
    again = _event("DAILY_QUEST_CLAIMED", {"date": today, "quest": "REVIEW_10_TERMS"}, 0)
    _sync(hdr, [again, claim])

    state = _state(hdr)
    assert state["daily_quests_date"] == today
    assert state["server_total_xp"] == 0
    assert state["daily_quests"] == [
        {"quest_date": today, "quest_type": "REVIEW_10_TERMS", "progress": 10, "target": 10, "claimed": True}
    ]


def test_unranked_sync_restores_v4_progress_with_zero_xp() -> None:
    hdr = _register("v4_unranked@example.com", "v4_unranked")
    res = _sync(
        hdr,
        [_lesson("algorithms-u1-n1", track="ALGORITHMS"),
         _event("TRACK_CHANGED", {"trackId": "ALGORITHMS"}, 0)],
        mode="unranked",
    )
    assert len(res["accepted_event_ids"]) == 2
    assert res["awarded_xp"] == 0
    state = _state(hdr)
    assert state["active_track_id"] == "ALGORITHMS"
    assert state["completed_nodes"][0]["node_id"] == "algorithms-u1-n1"


def test_v3_sync_contract_is_unchanged() -> None:
    hdr = _register("v4_legacy@example.com", "v4_legacy")
    legacy = {
        "event_id": str(uuid.uuid4()),
        "event_type": "SCENARIO_CORRECT",
        "client_reported_xp": 20,
        "client_timestamp_ms": _now() - 3_000,
        "session_duration_ms": 4_000,
        "is_correct": True,
    }
    res = _sync(hdr, [legacy])
    assert res["awarded_xp"] == 20
    assert set(res) >= {
        "accepted_event_ids", "duplicate_event_ids", "rejected_events", "awarded_xp", "server_total_xp",
        "tampering_flags", "sm2_updated", "sm2_conflicts_kept_existing", "streak_days", "sync_mode", "is_unranked",
    }
    state = _state(hdr)
    for key in ("user_id", "server_total_xp", "rank_title", "league", "streak_days", "pvp_rating",
                "sm2_states", "favorite_terms", "custom_words"):
        assert key in state


# ---------------------------------------------------------------- POST /v1/ai/explain-mistake

_EXPLAIN_BODY = {
    "track_id": "backend",
    "step_type": "SELECT_MEANING",
    "prompt": "What does 'idempotent' mean for an HTTP endpoint?",
    "user_answer": "It is very fast",
    "correct_answer": "Repeating the request has the same effect as sending it once",
    "locale": "ru",
}


class _FakeGemini:
    model = "gemini-2.0-flash"

    def __init__(self, response: Optional[Dict[str, Any]] = None, error: Optional[Exception] = None) -> None:
        self.response = response
        self.error = error
        self.calls: List[Dict[str, Any]] = []

    async def generate_json(self, prompt: str, response_schema: Dict[str, Any],
                            system_instruction: Optional[str] = None) -> Dict[str, Any]:
        self.calls.append({"prompt": prompt, "schema": response_schema, "system": system_instruction})
        if self.error:
            raise self.error
        return dict(self.response or {})


def test_explain_mistake_uses_gemini_with_strict_short_prompt() -> None:
    hdr = _register("v4_explain@example.com", "v4_explain")
    fake = _FakeGemini({
        "why_wrong": "Скорость тут ни при чём. Idempotent описывает эффект повтора. Лишнее предложение.",
        "rule": "Повторный идемпотентный запрос не меняет состояние повторно. И ещё одно.",
        "example": "PUT /users/42 дважды оставит того же пользователя.",
    })
    app.dependency_overrides[get_gemini_client] = lambda: fake

    res = client.post("/v1/ai/explain-mistake", headers=hdr, json=_EXPLAIN_BODY)
    assert res.status_code == 200, res.text
    body = res.json()
    assert body["provider"] == "gemini:gemini-2.0-flash"
    assert body["is_fallback"] is False
    assert body["track_id"] == "BACKEND"
    assert body["step_type"] == "SelectMeaning"
    # Hard cap: 2 sentences for «why» + 1 rule + 1 example = 4 sentences.
    assert "Лишнее" not in body["explanation"]
    assert "И ещё одно" not in body["explanation"]
    assert body["explanation"].count(".") <= 4
    assert body["remaining_daily_quota"] >= 0

    call = fake.calls[0]
    assert "3 to 4 short sentences" in call["system"]
    assert "Russian" in call["system"]
    assert "<user_input>" in call["prompt"]
    assert set(call["schema"]["required"]) == {"why_wrong", "rule", "example"}

    # Same input is served from the cache (no second Gemini call).
    res2 = client.post("/v1/ai/explain-mistake", headers=hdr, json=_EXPLAIN_BODY)
    assert res2.json()["cached"] is True
    assert len(fake.calls) == 1

    quota = client.get("/v1/ai/quota", headers=hdr).json()
    assert quota["used_today"] >= 1


def test_explain_mistake_tajik_locale_and_fallback_on_gemini_error() -> None:
    hdr = _register("v4_explain_tg@example.com", "v4_explain_tg")
    fake = _FakeGemini(error=httpx.ConnectError("down"))
    app.dependency_overrides[get_gemini_client] = lambda: fake

    res = client.post("/v1/ai/explain-mistake", headers=hdr, json={**_EXPLAIN_BODY, "locale": "tg"})
    assert res.status_code == 200, res.text
    body = res.json()
    assert body["is_fallback"] is True
    assert body["provider"] == "heuristic-fallback"
    assert body["locale"] == "tg"
    assert "Ҷавоби" in body["explanation"]
    assert "Tajik" in fake.calls[0]["system"]
    # A fallback does not consume the daily AI quota.
    assert client.get("/v1/ai/quota", headers=hdr).json()["used_today"] == 0


def test_explain_mistake_validates_input_and_respects_rate_limit() -> None:
    hdr = _register("v4_explain_rl@example.com", "v4_explain_rl")
    assert client.post("/v1/ai/explain-mistake", json=_EXPLAIN_BODY).status_code == 401
    assert client.post("/v1/ai/explain-mistake", headers=hdr,
                       json={**_EXPLAIN_BODY, "step_type": "Essay"}).status_code == 422
    assert client.post("/v1/ai/explain-mistake", headers=hdr,
                       json={**_EXPLAIN_BODY, "locale": "de"}).status_code == 422
    assert client.post("/v1/ai/explain-mistake", headers=hdr,
                       json={**_EXPLAIN_BODY, "track_id": "COBOL"}).status_code == 422

    app.dependency_overrides[get_gemini_client] = lambda: _FakeGemini(
        {"why_wrong": "Не то.", "rule": "Правило.", "example": "Пример."}
    )
    codes = [
        client.post("/v1/ai/explain-mistake", headers=hdr,
                    json={**_EXPLAIN_BODY, "user_answer": f"answer {i}"}).status_code
        for i in range(6)
    ]
    assert codes[:5] == [200] * 5
    assert codes[5] == 429


# ---------------------------------------------------------------- apk_sha256 in the Render container

def test_version_py_apk_sha256_fallback_matches_ota_latest_json() -> None:
    from app import version

    assert version.SHA256_HEX_RE.match(version.APP_APK_SHA256)
    ota = json.loads((BACKEND_DIR.parent / "ota" / "latest.json").read_text(encoding="utf-8"))
    # Release hygiene: the in-image fallback must describe the same release as ota/latest.json.
    assert ota["latest_version_code"] == version.APP_VERSION_CODE
    assert ota["latest_version_name"] == version.APP_VERSION
    assert ota["apk_sha256"] == version.APP_APK_SHA256
    assert ota["apk_url"] == version._FALLBACK_OTA_DEFAULTS["apk_url"]


def test_apk_sha256_is_served_without_ota_latest_json(monkeypatch: pytest.MonkeyPatch, tmp_path: Path) -> None:
    from app import version

    # Simulates the Render image: Root Directory = backend/, so ota/latest.json is absent.
    monkeypatch.setenv("OTA_LATEST_JSON_PATH", str(tmp_path / "missing" / "latest.json"))
    monkeypatch.delenv("LATEST_APK_SHA256", raising=False)
    assert version.resolve_apk_sha256() == (version.APP_APK_SHA256, "version_py")
    body = client.get("/v1/app/version").json()
    assert body["apk_sha256"] == version.APP_APK_SHA256
    assert body["latest_version_code"] == version.APP_VERSION_CODE

    # A blank env var (empty Render setting) must not blank the checksum.
    monkeypatch.setenv("LATEST_APK_SHA256", "   ")
    assert client.get("/v1/app/version").json()["apk_sha256"] == version.APP_APK_SHA256


def test_apk_sha256_priority_env_over_ota_over_version_py(monkeypatch: pytest.MonkeyPatch, tmp_path: Path) -> None:
    from app import version

    ota_sha = "b" * 64
    ota_file = tmp_path / "latest.json"
    ota_file.write_text(json.dumps({"apk_sha256": ota_sha.upper()}), encoding="utf-8")
    monkeypatch.setenv("OTA_LATEST_JSON_PATH", str(ota_file))
    monkeypatch.delenv("LATEST_APK_SHA256", raising=False)
    assert version.resolve_apk_sha256() == (ota_sha, "ota_latest_json")

    monkeypatch.setenv("LATEST_APK_SHA256", "C" * 64)
    assert version.resolve_apk_sha256() == ("c" * 64, "env")
    assert client.get("/v1/app/version").json()["apk_sha256"] == "c" * 64

    # An ota/latest.json with a blank checksum falls back to version.py instead of "".
    ota_file.write_text(json.dumps({"apk_sha256": ""}), encoding="utf-8")
    monkeypatch.delenv("LATEST_APK_SHA256", raising=False)
    assert version.resolve_apk_sha256() == (version.APP_APK_SHA256, "version_py")
    assert version.load_ota_latest_defaults()["apk_sha256"] == version.APP_APK_SHA256


def _set_prod_env(monkeypatch: pytest.MonkeyPatch) -> None:
    monkeypatch.setenv("ENV", "prod")
    monkeypatch.setenv("JWT_SECRET", "prod-test-strong-secret-key-at-least-32-characters-long-9988")
    monkeypatch.setenv("SMTP_HOST", "smtp.example.com")
    monkeypatch.setenv("PLAY_INTEGRITY_STRICT", "true")
    monkeypatch.setenv("PLAY_INTEGRITY_CERT_SHA256_DIGESTS", "TEST_CERT_SHA256")
    monkeypatch.setenv("PLAY_INTEGRITY_API_ACCESS_TOKEN", "test-access-token")


def test_prod_startup_accepts_version_py_sha_and_rejects_bad_one(monkeypatch: pytest.MonkeyPatch, tmp_path: Path) -> None:
    from app import version
    from app.services.startup import validate_production_startup_config

    _set_prod_env(monkeypatch)
    monkeypatch.setenv("OTA_LATEST_JSON_PATH", str(tmp_path / "absent.json"))
    monkeypatch.delenv("LATEST_APK_SHA256", raising=False)
    validate_production_startup_config()  # version.py fallback is enough in the Render image

    monkeypatch.setattr(version, "APP_APK_SHA256", "")
    with pytest.raises(RuntimeError, match="APK SHA-256"):
        validate_production_startup_config()

    monkeypatch.setenv("LATEST_APK_SHA256", "not-a-sha")
    with pytest.raises(RuntimeError, match="64-char hex"):
        validate_production_startup_config()


def test_dockerfile_fails_build_without_valid_apk_sha256() -> None:
    dockerfile = (BACKEND_DIR / "Dockerfile").read_text(encoding="utf-8")
    assert "resolve_apk_sha256" in dockerfile
    assert dockerfile.index("COPY app ./app") < dockerfile.index("resolve_apk_sha256")
