from __future__ import annotations

import base64
import hashlib
import json
import os
import sys
import time
from pathlib import Path
from typing import Any, Dict
from unittest.mock import patch
from urllib.parse import parse_qs, urlparse

import pytest
from fastapi.testclient import TestClient
from sqlalchemy.exc import IntegrityError

BACKEND_DIR = Path(__file__).resolve().parent.parent
if str(BACKEND_DIR) not in sys.path:
    sys.path.insert(0, str(BACKEND_DIR))

os.environ.setdefault("DATABASE_URL", f"sqlite:///{BACKEND_DIR / 'test_stage3.db'}")
os.environ["PLAY_INTEGRITY_STRICT"] = "false"

from app.ai_proxy import MAX_AI_REQUESTS_PER_DAY  # noqa: E402
from app.anti_cheat import utc5_day_str, utc5_yesterday_str  # noqa: E402
from app.main import app  # noqa: E402
from app.models import Base, SessionLocal, SyncEventRow, UserRow, engine  # noqa: E402


@pytest.fixture(autouse=True)
def reset_database():
    Base.metadata.drop_all(bind=engine)
    Base.metadata.create_all(bind=engine)
    yield
    Base.metadata.drop_all(bind=engine)


client = TestClient(app)


def _register(email: str, username: str, password: str = "StrongPassword123!") -> Dict[str, Any]:
    res = client.post(
        "/v1/auth/register",
        json={
            "email": email,
            "password": password,
            "username": username,
            "display_name": username,
            "age_confirmed_16_plus": True,
        },
    )
    assert res.status_code == 201, res.text
    return res.json()


def test_login_rate_limited(monkeypatch: pytest.MonkeyPatch):
    _register("ratelimit@example.com", "ratelimit_user")
    monkeypatch.setenv("TRUSTED_PROXY_HOPS", "1")

    # 1. Per-email login rate limit (5 attempts / 15 min) even if client spoofs left-most X-Forwarded-For
    for idx in range(5):
        resp = client.post(
            "/v1/auth/login",
            headers={"X-Forwarded-For": f"203.0.113.{idx + 1}, 198.51.100.10"},
            json={"email": "ratelimit@example.com", "password": "WrongPassword999!"},
        )
        assert resp.status_code == 401

    blocked = client.post(
        "/v1/auth/login",
        headers={"X-Forwarded-For": "203.0.113.200, 198.51.100.10"},
        json={"email": "ratelimit@example.com", "password": "StrongPassword123!"},
    )
    assert blocked.status_code == 429

    # 2. Per-IP login rate limit (20 attempts / 15 min) cannot be bypassed by spoofing X-Forwarded-For left-hand entries
    for idx in range(20):
        resp = client.post(
            "/v1/auth/login",
            headers={"X-Forwarded-For": f"10.0.0.{idx + 1}, 198.51.100.77"},
            json={"email": f"unknown_{idx}@example.com", "password": "WrongPassword999!"},
        )
        assert resp.status_code == 401

    ip_blocked = client.post(
        "/v1/auth/login",
        headers={"X-Forwarded-For": "172.16.0.99, 198.51.100.77"},
        json={"email": "unknown_fresh@example.com", "password": "WrongPassword999!"},
    )
    assert ip_blocked.status_code == 429


def test_refresh_revoked_after_logout():
    reg = _register("logout_ref@example.com", "logout_ref")
    hdr = {"Authorization": f"Bearer {reg['access_token']}"}
    refresh_tok = reg["refresh_token"]

    out = client.post("/v1/auth/logout", headers=hdr, json={"refresh_token": refresh_tok})
    assert out.status_code == 200
    assert out.json()["logged_out"] is True

    ref = client.post("/v1/auth/refresh", json={"refresh_token": refresh_tok})
    assert ref.status_code == 401

    # Logout all_sessions revokes access token as well via token_version bump
    reg2 = client.post(
        "/v1/auth/login",
        json={"email": "logout_ref@example.com", "password": "StrongPassword123!"},
    ).json()
    hdr2 = {"Authorization": f"Bearer {reg2['access_token']}"}
    out_all = client.post("/v1/auth/logout", headers=hdr2, json={"all_sessions": True})
    assert out_all.status_code == 200
    assert client.get("/v1/sync/state", headers=hdr2).status_code == 401
    assert client.post("/v1/auth/refresh", json={"refresh_token": reg2["refresh_token"]}).status_code == 401


def test_refresh_reuse_detection_revokes_family():
    reg = _register("reuse@example.com", "reuse_user")
    rt1 = reg["refresh_token"]

    rot = client.post("/v1/auth/refresh", json={"refresh_token": rt1})
    assert rot.status_code == 200
    rt2 = rot.json()["refresh_token"]
    assert rt2 != rt1

    # Replaying already-rotated rt1 revokes the entire token family
    replay = client.post("/v1/auth/refresh", json={"refresh_token": rt1})
    assert replay.status_code == 401

    # Even the previously valid rt2 is now revoked!
    after_compromise = client.post("/v1/auth/refresh", json={"refresh_token": rt2})
    assert after_compromise.status_code == 401


def test_password_reset_invalidates_refresh():
    from app.email_sender import default_email_sender

    default_email_sender.outbox.clear()
    reg = _register("pwreset@example.com", "pwreset_user")
    old_access = reg["access_token"]
    old_refresh = reg["refresh_token"]

    req = client.post("/v1/auth/password-reset/request?email=pwreset@example.com")
    assert req.status_code == 200
    reset_token = [m for m in default_email_sender.outbox if m["kind"] == "reset"][-1]["token"]

    confirm = client.post(
        "/v1/auth/password-reset/confirm",
        json={
            "email": "pwreset@example.com",
            "reset_token": reset_token,
            "new_password": "BrandNewStrongPassword999!",
        },
    )
    assert confirm.status_code == 200
    assert confirm.json()["reset"] is True

    assert client.get("/v1/sync/state", headers={"Authorization": f"Bearer {old_access}"}).status_code == 401
    assert client.post("/v1/auth/refresh", json={"refresh_token": old_refresh}).status_code == 401


def test_oauth_ticket_exchange_pkce_required_when_bound():
    from app.oauth_provider import OAuthUserInfo, get_oauth_provider

    class MockPkceOAuthProvider:
        is_fake = True

        def build_authorize_url(self, provider: str, state: str, code_challenge: str, callback_url: str) -> str:
            return f"https://provider.mock/{provider.lower()}/authorize?state={state}&code_challenge={code_challenge}"

        def exchange_code_for_user(self, provider: str, code: str, code_verifier: str, callback_url: str) -> OAuthUserInfo:
            return OAuthUserInfo(
                provider=provider,
                sub="pkce-sub-1",
                email="pkce_oauth@example.com",
                email_verified=True,
                username="pkce_oauth",
                avatar_url="preset_terminal",
            )

    verifier = "pkce_verifier_secret_value_with_at_least_43_chars_123456"
    challenge = base64.urlsafe_b64encode(hashlib.sha256(verifier.encode("ascii")).digest()).rstrip(b"=").decode("ascii")

    app.dependency_overrides[get_oauth_provider] = lambda: MockPkceOAuthProvider()
    try:
        auth = client.get(
            "/v1/auth/oauth/github/authorize",
            params={
                "redirect_uri": "techenglish://auth/callback",
                "client_state": "st-pkce",
                "client_code_challenge": challenge,
                "client_code_challenge_method": "S256",
            },
            follow_redirects=False,
        )
        assert auth.status_code in (302, 307), auth.text
        server_state = parse_qs(urlparse(auth.headers["location"]).query)["state"][0]

        cb = client.get(
            f"/v1/auth/oauth/github/callback?code=auth_code_1&state={server_state}",
            follow_redirects=False,
        )
        assert cb.status_code in (302, 307), cb.text
        ticket = parse_qs(urlparse(cb.headers["location"]).query)["ticket"][0]

        # Missing verifier is rejected without consuming valid exchange path
        missing_v = client.post("/v1/auth/oauth/ticket/exchange", json={"ticket": ticket})
        assert missing_v.status_code == 400

        # Re-issue a fresh ticket to test wrong verifier vs right verifier
        auth2 = client.get(
            "/v1/auth/oauth/github/authorize",
            params={
                "redirect_uri": "techenglish://auth/callback",
                "client_code_challenge": challenge,
                "client_code_challenge_method": "S256",
            },
            follow_redirects=False,
        )
        state2 = parse_qs(urlparse(auth2.headers["location"]).query)["state"][0]
        cb2 = client.get(f"/v1/auth/oauth/github/callback?code=auth_code_1&state={state2}", follow_redirects=False)
        ticket2 = parse_qs(urlparse(cb2.headers["location"]).query)["ticket"][0]

        wrong_v = client.post(
            "/v1/auth/oauth/ticket/exchange",
            json={"ticket": ticket2, "code_verifier": "wrong_verifier_value_that_does_not_match_at_all_123"},
        )
        assert wrong_v.status_code == 400

        # Correct verifier succeeds
        auth3 = client.get(
            "/v1/auth/oauth/github/authorize",
            params={
                "redirect_uri": "techenglish://auth/callback",
                "client_code_challenge": challenge,
                "client_code_challenge_method": "S256",
            },
            follow_redirects=False,
        )
        state3 = parse_qs(urlparse(auth3.headers["location"]).query)["state"][0]
        cb3 = client.get(f"/v1/auth/oauth/github/callback?code=auth_code_1&state={state3}", follow_redirects=False)
        ticket3 = parse_qs(urlparse(cb3.headers["location"]).query)["ticket"][0]

        ok_ex = client.post(
            "/v1/auth/oauth/ticket/exchange",
            json={"ticket": ticket3, "code_verifier": verifier},
        )
        assert ok_ex.status_code == 200, ok_ex.text
        assert ok_ex.json()["access_token"]
    finally:
        app.dependency_overrides.pop(get_oauth_provider, None)


def test_strict_play_integrity_rejects_missing_token_and_replayed_nonce():
    from app.integrity import GooglePlayIntegrityVerifier, get_integrity_verifier

    reg = _register("strict_pi@example.com", "strict_pi")
    hdr = {"Authorization": f"Bearer {reg['access_token']}"}
    now_ms = int(time.time() * 1000)

    nonce_resp = client.get("/v1/integrity/nonce", headers=hdr)
    assert nonce_resp.status_code == 200
    nonce = nonce_resp.json()["nonce"]
    assert nonce

    strict_verifier = GooglePlayIntegrityVerifier(
        package_name="com.techenglish.app",
        allowed_cert_digests={"PROD_CERT_DIGEST"},
        decode_fn=lambda tok: {
            "tokenPayloadExternal": {
                "requestDetails": {
                    "requestPackageName": "com.techenglish.app",
                    "timestampMillis": str(now_ms),
                    "nonce": nonce,
                },
                "appIntegrity": {
                    "appRecognitionVerdict": "PLAY_RECOGNIZED",
                    "packageName": "com.techenglish.app",
                    "certificateSha256Digest": ["PROD_CERT_DIGEST"],
                },
                "deviceIntegrity": {"deviceRecognitionVerdict": ["MEETS_DEVICE_INTEGRITY"]},
                "accountDetails": {"appLicensingVerdict": "LICENSED"},
            }
        },
    )
    app.dependency_overrides[get_integrity_verifier] = lambda: strict_verifier
    try:
        # 1. Missing token is rejected
        missing_tok = client.post(
            "/v1/sync/events",
            headers=hdr,
            json={"events": [], "play_integrity_nonce": nonce, "sync_mode": "ranked"},
        )
        assert missing_tok.status_code == 403

        # 2. Valid token + fresh server nonce succeeds once
        ok = client.post(
            "/v1/sync/events",
            headers=hdr,
            json={
                "events": [
                    {
                        "event_id": "pi-ok-1",
                        "event_type": "FLASHCARD_CORRECT",
                        "client_reported_xp": 10,
                        "client_timestamp_ms": now_ms - 1000,
                        "session_duration_ms": 2000,
                        "is_correct": True,
                    }
                ],
                "play_integrity_token": "valid.signed.jws",
                "play_integrity_nonce": nonce,
                "sync_mode": "ranked",
            },
        )
        assert ok.status_code == 200, ok.text
        assert ok.json()["awarded_xp"] == 10

        # 3. Replaying the same nonce is rejected (single-use atomic getdel)
        replayed = client.post(
            "/v1/sync/events",
            headers=hdr,
            json={
                "events": [],
                "play_integrity_token": "valid.signed.jws",
                "play_integrity_nonce": nonce,
                "sync_mode": "ranked",
            },
        )
        assert replayed.status_code == 403
    finally:
        app.dependency_overrides.pop(get_integrity_verifier, None)


def test_unranked_standalone_sync_accepted_zero_xp():
    from app.integrity import IntegrityVerificationResult, get_integrity_verifier

    reg = _register("standalone@example.com", "standalone_dev")
    hdr = {"Authorization": f"Bearer {reg['access_token']}"}
    now_ms = int(time.time() * 1000)

    class AlwaysRejectRankedVerifier:
        is_fake = False

        def verify(self, token, expected_nonce=None):
            return IntegrityVerificationResult(is_valid=False, reason="unranked_build")

    app.dependency_overrides[get_integrity_verifier] = lambda: AlwaysRejectRankedVerifier()
    try:
        resp = client.post(
            "/v1/sync/events",
            headers=hdr,
            json={
                "sync_mode": "unranked",
                "events": [
                    {
                        "event_id": "unranked-ev-1",
                        "event_type": "FLASHCARD_CORRECT",
                        "client_reported_xp": 10,
                        "client_timestamp_ms": now_ms - 500,
                        "session_duration_ms": 2500,
                        "is_correct": True,
                    }
                ],
                "sm2_updates": [
                    {
                        "normalized_term": "idempotency",
                        "repetitions": 2,
                        "ease_factor": 2.6,
                        "interval_days": 6,
                        "next_review_at_ms": now_ms + 86_400_000,
                        "client_timestamp_ms": now_ms - 500,
                    }
                ],
                "favorite_terms": ["idempotency"],
                "custom_words": {"backpressure": "противодавление"},
            },
        )
        assert resp.status_code == 200, resp.text
        data = resp.json()
        assert data["is_unranked"] is True
        assert data["sync_mode"] == "unranked"
        assert data["awarded_xp"] == 0
        assert data["server_total_xp"] == 0
        assert data["sm2_updated"] == 1
        assert "unranked-ev-1" in data["accepted_event_ids"]

        state = client.get("/v1/sync/state", headers=hdr).json()
        assert state["server_total_xp"] == 0
        assert len(state["sm2_states"]) == 1
        assert state["favorite_terms"] == ["idempotency"]
        assert state["custom_words"] == {"backpressure": "противодавление"}
    finally:
        app.dependency_overrides.pop(get_integrity_verifier, None)


def test_pvp_double_submit_rejected():
    p1 = _register("pvp_d1@example.com", "pvp_d1")
    p2 = _register("pvp_d2@example.com", "pvp_d2")
    h1 = {"Authorization": f"Bearer {p1['access_token']}"}
    h2 = {"Authorization": f"Bearer {p2['access_token']}"}

    m1 = client.post("/v1/pvp/matchmake", headers=h1, json={"force_training_fallback": False}).json()
    m2 = client.post("/v1/pvp/matchmake", headers=h2, json={"force_training_fallback": False}).json()
    match_id = m2["match_id"]
    assert match_id == m1["match_id"]

    sub1 = client.post(f"/v1/pvp/{match_id}/submit", headers=h1, json={"answers": [0] * 8})
    assert sub1.status_code == 200
    assert sub1.json()["state"] == "WAITING_OPPONENT"

    double_sub = client.post(f"/v1/pvp/{match_id}/submit", headers=h1, json={"answers": [0] * 8})
    assert double_sub.status_code == 409


def test_pvp_two_player_completion_persists_rating_and_xp():
    p1 = _register("pvp_w@example.com", "pvp_winner")
    p2 = _register("pvp_l@example.com", "pvp_loser")
    h1 = {"Authorization": f"Bearer {p1['access_token']}"}
    h2 = {"Authorization": f"Bearer {p2['access_token']}"}

    m1 = client.post("/v1/pvp/matchmake", headers=h1, json={"force_training_fallback": False}).json()
    m2 = client.post("/v1/pvp/matchmake", headers=h2, json={"force_training_fallback": False}).json()
    match_id = m2["match_id"]
    assert match_id == m1["match_id"]

    # Winner answers all 8 correctly (index 0), loser answers all wrong (index 3)
    s1 = client.post(f"/v1/pvp/{match_id}/submit", headers=h1, json={"answers": [0] * 8})
    assert s1.status_code == 200
    assert s1.json()["state"] == "WAITING_OPPONENT"

    s2 = client.post(f"/v1/pvp/{match_id}/submit", headers=h2, json={"answers": [3] * 8})
    assert s2.status_code == 200, s2.text
    s2_body = s2.json()
    assert s2_body["state"] == "COMPLETED"
    assert s2_body["player_score"] == 0
    assert s2_body["opponent_score"] == 8
    assert s2_body["ranked_xp_awarded"] == 5
    assert s2_body["rating_delta"] == -10

    st1 = client.get("/v1/sync/state", headers=h1).json()
    st2 = client.get("/v1/sync/state", headers=h2).json()
    assert st1["server_total_xp"] == 30
    assert st1["pvp_rating"] == 1015
    assert st2["server_total_xp"] == 5
    assert st2["pvp_rating"] == 990

    with SessionLocal() as db:
        evs = db.query(SyncEventRow).filter(SyncEventRow.event_type == "PVP_RESULT").all()
        assert len(evs) == 2


def test_ai_quota_fallback_refund():
    from app.ai_proxy import get_gemini_client

    reg = _register("ai_refund@example.com", "ai_refund")
    hdr = {"Authorization": f"Bearer {reg['access_token']}"}

    app.dependency_overrides[get_gemini_client] = lambda: None
    try:
        fb = client.post(
            "/v1/ai/interview",
            headers=hdr,
            json={
                "role": "backend",
                "level": "middle",
                "user_answer_text": "We enforce database transactions with idempotency keys.",
                "consent_accepted": True,
            },
        )
        assert fb.status_code == 200, fb.text
        assert fb.json()["is_fallback"] is True
        assert fb.json()["remaining_daily_quota"] == MAX_AI_REQUESTS_PER_DAY

        quota = client.get("/v1/ai/quota", headers=hdr).json()
        assert quota["used_today"] == 0
        assert quota["remaining_today"] == MAX_AI_REQUESTS_PER_DAY
    finally:
        app.dependency_overrides.pop(get_gemini_client, None)


def test_ai_enum_validation():
    reg = _register("ai_enum@example.com", "ai_enum")
    hdr = {"Authorization": f"Bearer {reg['access_token']}"}

    bad_role = client.post(
        "/v1/ai/interview",
        headers=hdr,
        json={"role": "hacker", "level": "middle", "user_answer_text": "Hello world test", "consent_accepted": True},
    )
    assert bad_role.status_code == 422

    bad_level = client.post(
        "/v1/ai/interview",
        headers=hdr,
        json={"role": "backend", "level": "godmode", "user_answer_text": "Hello world test", "consent_accepted": True},
    )
    assert bad_level.status_code == 422

    bad_ctx = client.post(
        "/v1/ai/code-review",
        headers=hdr,
        json={"draft_text": "Could we optimize this query?", "context": "invalid_context", "consent_accepted": True},
    )
    assert bad_ctx.status_code == 422

    ok_norm = client.post(
        "/v1/ai/code-review",
        headers=hdr,
        json={"draft_text": "Could we optimize this query?", "context": "GitHub_PR", "consent_accepted": True},
    )
    assert ok_norm.status_code == 200


def test_sync_batch_too_large_422():
    reg = _register("batch201@example.com", "batch_big")
    hdr = {"Authorization": f"Bearer {reg['access_token']}"}
    now_ms = int(time.time() * 1000)

    events = [
        {
            "event_id": f"ev-{i}",
            "event_type": "FLASHCARD_CORRECT",
            "client_reported_xp": 10,
            "client_timestamp_ms": now_ms - 1000,
            "session_duration_ms": 2000,
            "is_correct": True,
        }
        for i in range(201)
    ]
    res = client.post("/v1/sync/events", headers=hdr, json={"events": events})
    assert res.status_code == 422


def test_sm2_bounds_422():
    reg = _register("sm2bounds@example.com", "sm2_bounds")
    hdr = {"Authorization": f"Bearer {reg['access_token']}"}
    now_ms = int(time.time() * 1000)

    for bad_item in (
        {"normalized_term": "x", "repetitions": -1, "ease_factor": 2.5, "interval_days": 1, "next_review_at_ms": now_ms, "client_timestamp_ms": now_ms},
        {"normalized_term": "x", "repetitions": 1, "ease_factor": 0.9, "interval_days": 1, "next_review_at_ms": now_ms, "client_timestamp_ms": now_ms},
        {"normalized_term": "x", "repetitions": 1, "ease_factor": 2.5, "interval_days": 40000, "next_review_at_ms": now_ms, "client_timestamp_ms": now_ms},
    ):
        res = client.post("/v1/sync/events", headers=hdr, json={"sm2_updates": [bad_item]})
        assert res.status_code == 422


def test_duplicate_event_in_same_batch_no_500():
    reg = _register("dupbatch@example.com", "dup_batch")
    hdr = {"Authorization": f"Bearer {reg['access_token']}"}
    now_ms = int(time.time() * 1000)

    ev = {
        "event_id": "same-batch-dup-1",
        "event_type": "FLASHCARD_CORRECT",
        "client_reported_xp": 10,
        "client_timestamp_ms": now_ms - 1000,
        "session_duration_ms": 2000,
        "is_correct": True,
    }
    res = client.post("/v1/sync/events", headers=hdr, json={"events": [ev, ev]})
    assert res.status_code == 200, res.text
    body = res.json()
    assert body["accepted_event_ids"] == ["same-batch-dup-1"]
    assert body["duplicate_event_ids"] == ["same-batch-dup-1"]
    assert body["awarded_xp"] == 10
    assert body["server_total_xp"] == 10


def test_age_gate_required_422():
    missing = client.post(
        "/v1/auth/register",
        json={
            "email": "noage@example.com",
            "password": "StrongPassword123!",
            "username": "no_age_user",
        },
    )
    assert missing.status_code == 422

    false_age = client.post(
        "/v1/auth/register",
        json={
            "email": "underage@example.com",
            "password": "StrongPassword123!",
            "username": "underage_user",
            "age_confirmed_16_plus": False,
        },
    )
    assert false_age.status_code == 400


def test_password_max_length_422():
    too_long = "A" * 129
    reg = client.post(
        "/v1/auth/register",
        json={
            "email": "longpw@example.com",
            "password": too_long,
            "username": "long_pw_user",
            "age_confirmed_16_plus": True,
        },
    )
    assert reg.status_code == 422

    login = client.post("/v1/auth/login", json={"email": "longpw@example.com", "password": too_long})
    assert login.status_code == 422


def test_register_race_409():
    from app.deps import get_db

    def _raced_session():
        db = SessionLocal()
        orig_commit = db.commit

        def _commit_with_race():
            raise IntegrityError("INSERT INTO users", {}, Exception("UNIQUE constraint failed"))

        db.commit = _commit_with_race  # type: ignore[method-assign]
        try:
            yield db
        finally:
            db.commit = orig_commit  # type: ignore[method-assign]
            db.close()

    app.dependency_overrides[get_db] = _raced_session
    try:
        res = client.post(
            "/v1/auth/register",
            json={
                "email": "race@example.com",
                "password": "StrongPassword123!",
                "username": "race_user",
                "age_confirmed_16_plus": True,
            },
        )
        assert res.status_code == 409
    finally:
        app.dependency_overrides.pop(get_db, None)


def test_friend_request_block_enforcement():
    alice = _register("fr_alice@example.com", "fr_alice")
    bob = _register("fr_bob@example.com", "fr_bob")
    carol = _register("fr_carol@example.com", "fr_carol")
    h_alice = {"Authorization": f"Bearer {alice['access_token']}"}
    h_bob = {"Authorization": f"Bearer {bob['access_token']}"}
    h_carol = {"Authorization": f"Bearer {carol['access_token']}"}

    # 1. Request starts PENDING (does not immediately become ACCEPTED)
    req = client.post("/v1/friends/request", headers=h_alice, json={"username": "fr_bob"})
    assert req.status_code == 200
    assert req.json()["status"] == "PENDING"
    assert client.get("/v1/friends", headers=h_alice).json()["friends"] == []

    # 2. Bob accepts -> becomes ACCEPTED for both
    acc = client.post("/v1/friends/accept", headers=h_bob, json={"user_id": alice["user_id"]})
    assert acc.status_code == 200
    assert acc.json()["status"] == "ACCEPTED"
    assert len(client.get("/v1/friends", headers=h_alice).json()["friends"]) == 1

    # 3. Carol blocks Alice -> neither Alice nor Carol can send/accept friend requests
    blk = client.post(f"/v1/moderation/block/{alice['user_id']}", headers=h_carol)
    assert blk.status_code == 200

    blocked_req = client.post("/v1/friends/request", headers=h_alice, json={"username": "fr_carol"})
    assert blocked_req.status_code == 403
    blocked_rev = client.post("/v1/friends/request", headers=h_carol, json={"username": "fr_alice"})
    assert blocked_rev.status_code == 403


def test_room_message_rate_limit():
    u = _register("room_rl@example.com", "room_rl_user")
    hdr = {"Authorization": f"Bearer {u['access_token']}"}

    for i in range(5):
        r = client.post(
            "/v1/rooms/backend-english/messages",
            headers=hdr,
            json={"body": f"Valid architectural discussion message #{i}"},
        )
        assert r.status_code == 201, r.text

    sixth = client.post(
        "/v1/rooms/backend-english/messages",
        headers=hdr,
        json={"body": "Sixth rapid message should be rate limited"},
    )
    assert sixth.status_code == 429


def test_streak_days_utc5_increment():
    u = _register("streak@example.com", "streak_user")
    hdr = {"Authorization": f"Bearer {u['access_token']}"}
    now_ms = int(time.time() * 1000)

    # Seed user as active yesterday in UTC+5 with streak=3
    with SessionLocal() as db:
        row = db.get(UserRow, u["user_id"])
        assert row is not None
        row.streak_days = 3
        row.last_active_day = utc5_yesterday_str(now_ms)
        db.commit()

    # Sync ranked event today -> streak increments to 4
    r1 = client.post(
        "/v1/sync/events",
        headers=hdr,
        json={
            "events": [
                {
                    "event_id": "streak-ev-1",
                    "event_type": "FLASHCARD_CORRECT",
                    "client_reported_xp": 10,
                    "client_timestamp_ms": now_ms - 1000,
                    "session_duration_ms": 2000,
                    "is_correct": True,
                }
            ]
        },
    )
    assert r1.status_code == 200, r1.text
    assert r1.json()["streak_days"] == 4

    # Same-day UTC+5 second sync keeps streak at 4
    r2 = client.post(
        "/v1/sync/events",
        headers=hdr,
        json={
            "events": [
                {
                    "event_id": "streak-ev-2",
                    "event_type": "FLASHCARD_CORRECT",
                    "client_reported_xp": 10,
                    "client_timestamp_ms": now_ms - 500,
                    "session_duration_ms": 2000,
                    "is_correct": True,
                }
            ]
        },
    )
    assert r2.status_code == 200
    assert r2.json()["streak_days"] == 4

    with SessionLocal() as db:
        row = db.get(UserRow, u["user_id"])
        assert row is not None
        assert row.last_active_day == utc5_day_str(now_ms)


def test_app_version_reads_400_and_sha256():
    ota_json = json.loads((BACKEND_DIR.parent / "ota" / "latest.json").read_text(encoding="utf-8"))
    resp = client.get("/v1/app/version")
    assert resp.status_code == 200
    body = resp.json()
    assert body["latest_version_code"] == 400
    assert body["latest_version_name"] == "4.0.0"
    assert body["apk_sha256"] == ota_json["apk_sha256"].lower()
    assert len(body["apk_sha256"]) == 64
