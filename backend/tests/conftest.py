from __future__ import annotations

import os
import sys
from pathlib import Path

import pytest

BACKEND_DIR = Path(__file__).resolve().parent.parent
if str(BACKEND_DIR) not in sys.path:
    sys.path.insert(0, str(BACKEND_DIR))

# Preserve any externally configured DATABASE_URL (e.g. PostgreSQL service in CI)
# before individual legacy test modules set local SQLite defaults.
_initial_db_url = os.environ.get("DATABASE_URL")
if _initial_db_url and not os.environ.get("ALEMBIC_DATABASE_URL"):
    os.environ["ALEMBIC_DATABASE_URL"] = _initial_db_url


def _clear_ephemeral_state() -> None:
    try:
        from app.deps import _AUTH_RATE_BUCKETS

        _AUTH_RATE_BUCKETS.clear()
    except Exception:
        pass

    try:
        from app.routers.ai import _AI_MEM_LOCK, _AI_MEM_RPM

        with _AI_MEM_LOCK:
            _AI_MEM_RPM.clear()
    except Exception:
        pass

    try:
        from app.routers.realtime import _ROOM_RL_BUCKETS, _ROOM_RL_LOCK

        with _ROOM_RL_LOCK:
            _ROOM_RL_BUCKETS.clear()
    except Exception:
        pass

    try:
        from app.integrity import _MEMORY_NONCE_LOCK, _MEMORY_NONCES

        with _MEMORY_NONCE_LOCK:
            _MEMORY_NONCES.clear()
    except Exception:
        pass

    try:
        from app.ai_proxy import clear_ai_cache

        clear_ai_cache()
    except Exception:
        pass

    try:
        from app.redis_client import get_redis_client

        r = get_redis_client()
        for pattern in ("auth_rl:*", "ai_rpm:*", "ai_quota:*", "room_msg_rl:*", "integrity_nonce:*"):
            keys = list(r.keys(pattern))
            if keys:
                r.delete(*keys)
    except Exception:
        pass


@pytest.fixture(autouse=True)
def reset_rate_limits_and_caches():
    _clear_ephemeral_state()
    yield
    _clear_ephemeral_state()
