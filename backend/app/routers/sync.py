from __future__ import annotations

import hashlib
import json
import os
from typing import Any

from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session

from app.anti_cheat import rank_title_for_xp
from app.deps import get_current_user, get_db
from app.integrity import (
    INTEGRITY_NONCE_TTL_SECONDS,
    ClientIntegrityVerifier,
    get_integrity_verifier,
    issue_integrity_nonce,
)
from app.models import Sm2StateRow, UserCustomWordRow, UserFavoriteRow, UserRow
from app.redis_client import get_redis_client
from app.schemas.sync import SyncBatchRequest
from app.deps import now_ms
from app.services.learning_path_sync import build_learning_path_snapshot
from app.services.sync_service import _apply_sync_batch, load_ota_packs
from app.version import APP_VERSION, APP_VERSION_CODE, load_ota_latest_defaults, resolve_apk_sha256

router = APIRouter(tags=['sync'])


@router.get("/v1/integrity/nonce")
def get_integrity_nonce(
    user: UserRow = Depends(get_current_user),
    redis_client: Any = Depends(get_redis_client),
):
    nonce = issue_integrity_nonce(user.id, redis_client=redis_client)
    return {"nonce": nonce, "expires_in_seconds": INTEGRITY_NONCE_TTL_SECONDS}


@router.post("/v1/sync/events")
def sync_events(
    body: SyncBatchRequest,
    user: UserRow = Depends(get_current_user),
    db: Session = Depends(get_db),
    integrity_verifier: ClientIntegrityVerifier = Depends(get_integrity_verifier),
    redis_client: Any = Depends(get_redis_client),
):
    return _apply_sync_batch(
        db,
        user,
        body,
        integrity_verifier=integrity_verifier,
        redis_client=redis_client,
    )


@router.get("/v1/sync/state")
def get_sync_state(user: UserRow = Depends(get_current_user), db: Session = Depends(get_db)):
    sm2 = db.query(Sm2StateRow).filter(Sm2StateRow.user_id == user.id).all()
    favs = [r.normalized_term for r in db.query(UserFavoriteRow).filter(UserFavoriteRow.user_id == user.id).all()]
    custom = {
        r.normalized_term: r.translation
        for r in db.query(UserCustomWordRow).filter(UserCustomWordRow.user_id == user.id).all()
    }
    snapshot = {
        "user_id": user.id,
        "server_total_xp": user.total_xp,
        "rank_title": rank_title_for_xp(user.total_xp),
        "league": user.league,
        "streak_days": user.streak_days,
        "pvp_rating": user.pvp_rating,
        "sm2_states": [
            {
                "normalized_term": s.normalized_term,
                "repetitions": s.repetitions,
                "ease_factor": s.ease_factor,
                "interval_days": s.interval_days,
                "next_review_at_ms": s.next_review_at_ms,
                "client_timestamp_ms": s.client_timestamp_ms,
                "server_received_ms": s.server_received_ms,
            }
            for s in sm2
        ],
        "favorite_terms": favs,
        "custom_words": custom,
    }
    # 4.0.0 additive fields (ignored by v3.2.x clients): active track, completed nodes, today's quests.
    snapshot.update(build_learning_path_snapshot(db, user, now_ms()))
    return snapshot


@router.get("/v1/ota/manifest")
def get_ota_manifest():
    packs = []
    for pack_id, payload in load_ota_packs().items():
        raw_bytes = json.dumps(payload, ensure_ascii=False, sort_keys=True).encode("utf-8")
        sha = hashlib.sha256(raw_bytes).hexdigest()
        item_count = (
            len(payload.get("terms", []))
            + len(payload.get("doc_articles", []))
            + len(payload.get("scenarios", []))
            + len(payload.get("work_phrases", []))
            + len(payload.get("code_snippets", []))
        )
        packs.append(
            {
                "pack_id": pack_id,
                "version": payload["version"],
                "title_ru": payload["title_ru"],
                "domain": payload["domain"],
                "item_count": item_count,
                "sha256_hex": sha,
                "data_only": True,
                "download_url": payload.get("download_url"),
            }
        )
    return {"packs": packs}


@router.get("/v1/ota/packs/{pack_id}")
def get_ota_pack(pack_id: str):
    payload = load_ota_packs().get(pack_id)
    if not payload:
        raise HTTPException(status_code=404, detail="OTA pack not found")
    raw_json = json.dumps(payload, ensure_ascii=False, sort_keys=True)
    sha = hashlib.sha256(raw_json.encode("utf-8")).hexdigest()
    return {"pack_id": pack_id, "sha256_hex": sha, "payload_json": raw_json}


def _parse_int_env(name: str, default: int) -> int:
    raw = os.getenv(name, "").strip()
    if not raw:
        return default
    try:
        return int(raw)
    except ValueError:
        return default


@router.get("/v1/app/version")
def get_app_version():
    defaults = load_ota_latest_defaults()
    default_latest_code = int(defaults.get("latest_version_code", APP_VERSION_CODE))
    default_min_code = int(defaults.get("min_supported_version_code", 320))
    default_latest_name = str(defaults.get("latest_version_name", APP_VERSION)).strip() or APP_VERSION
    default_force = "true" if defaults.get("force_update", False) else "false"
    default_apk_url = str(defaults.get("apk_url", "")).strip()
    default_changelog = str(defaults.get("changelog_ru", "")).strip()

    latest_code = _parse_int_env("LATEST_VERSION_CODE", default_latest_code)
    min_supported_code = _parse_int_env("MIN_SUPPORTED_VERSION_CODE", default_min_code)
    force_update = os.getenv("FORCE_UPDATE", default_force).strip().lower() in {"1", "true", "yes", "on"}
    latest_name = os.getenv("LATEST_VERSION_NAME", default_latest_name).strip() or default_latest_name
    apk_url = os.getenv("LATEST_APK_URL", default_apk_url).strip()
    apk_sha256, _ = resolve_apk_sha256()
    changelog_ru = os.getenv("LATEST_CHANGELOG_RU", default_changelog).replace("\\n", "\n").strip()
    return {
        "latest_version_code": latest_code,
        "latest_version_name": latest_name,
        "min_supported_version_code": min_supported_code,
        "force_update": force_update,
        "apk_url": apk_url,
        "apk_sha256": apk_sha256,
        "changelog_ru": changelog_ru,
    }
