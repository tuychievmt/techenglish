from __future__ import annotations

import json
import logging
import os
import uuid
from pathlib import Path
from typing import Any, Dict, List, Optional, Set

from fastapi import HTTPException, status
from sqlalchemy import func
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.anti_cheat import (
    MAX_FUTURE_SKEW_MS,
    clamp_client_timestamp,
    evaluate_ranked_event,
    rank_title_for_xp,
    should_incoming_sm2_win,
    utc5_day_str,
    utc5_yesterday_str,
    week_start_utc5_ms,
)
from app.config import is_prod_env, settings
from app.deps import now_ms
from app.integrity import (
    ClientIntegrityVerifier,
    consume_integrity_nonce,
    get_integrity_verifier,
)
from app.models import (
    ActivityFeedRow,
    Sm2StateRow,
    SyncEventRow,
    UserCustomWordRow,
    UserFavoriteRow,
    UserRow,
)
from app.schemas.sync import SyncBatchRequest
from app.security import create_jwt
from app.services.learning_path_sync import (
    V4_EVENT_TYPES,
    InvalidV4Payload,
    LearningPathSyncContext,
    parse_v4_payload,
)

logger = logging.getLogger("techenglish.sync")


OTA_PACKS: Dict[str, Dict[str, Any]] = {
    "ota_docker_linux_week_v3": {
        "pack_id": "ota_docker_linux_week_v3",
        "version": 3,
        "title_ru": "Неделя Docker и Linux (OTA-пакет)",
        "domain": "DevOps & Infrastructure",
        "terms": [
            {
                "term": "cgroups v2 Unified Hierarchy",
                "normalized_term": "cgroups v2 unified hierarchy",
                "phonetic_transcription": "/ˈsiː.ɡruːps ˈjuː.nɪ.faɪd ˈhaɪə.rɑːr.ki/",
                "ipa_source_url": "https://github.com/open-dict-data/ipa-dict",
                "ipa_license": "MIT / CC-BY-SA-3.0",
                "part_of_speech": "noun phrase",
                "translation_ru": "единая иерархия контрольных групп cgroups v2",
                "definition_en": "Linux kernel resource isolation hierarchy enforcing unified CPU, memory, and I/O limits across container processes.",
                "definition_ru": "Единая иерархия контрольных групп ядра Linux для изоляции CPU, памяти и ввода-вывода контейнеров.",
                "major_category": "Software Engineering & Compiler Technology",
                "category_id": 108,
                "subcategory_id": 1,
                "domain": "DevOps & Infrastructure",
                "subdomain": "DevOps",
                "difficulty_level": "Advanced",
                "cefr_level": "C1",
                "source_reference": "Linux Kernel Documentation — Control Group v2",
                "verification_status": "verified",
            }
        ],
    }
}


def load_ota_packs() -> Dict[str, Dict[str, Any]]:
    """Returns built-in OTA packs merged with valid JSON packs from OTA_PACKS_DIR."""
    packs: Dict[str, Dict[str, Any]] = dict(OTA_PACKS)
    extra_dir = os.getenv("OTA_PACKS_DIR", "").strip()
    if not extra_dir:
        return packs
    dir_path = Path(extra_dir)
    if not dir_path.is_dir():
        return packs
    for json_file in sorted(dir_path.glob("*.json")):
        try:
            payload = json.loads(json_file.read_text(encoding="utf-8"))
            if not isinstance(payload, dict):
                continue
            pack_id = str(payload.get("pack_id") or json_file.stem).strip()
            if not pack_id:
                continue
            if "version" not in payload or "title_ru" not in payload or "domain" not in payload:
                logger.warning("Skipping OTA pack %s: missing required metadata fields", json_file)
                continue
            payload["pack_id"] = pack_id
            packs[pack_id] = payload
        except (OSError, ValueError) as exc:
            logger.warning("Failed to load OTA pack %s: %s", json_file, exc)
    return packs


def _require_verified_email_for_ranked_xp() -> bool:
    return is_prod_env() or os.getenv("REQUIRE_VERIFIED_EMAIL_FOR_RANKED_XP", "false").strip().lower() == "true"


def _issue_tokens(user: UserRow) -> Dict[str, Any]:
    return {
        "access_token": create_jwt(user.id, "access", settings.access_token_ttl_seconds),
        "refresh_token": create_jwt(user.id, "refresh", settings.refresh_token_ttl_seconds),
        "token_type": "bearer",
        "user_id": user.id,
        "username": user.username,
        "provider": user.provider,
        "is_email_verified": user.is_email_verified,
    }


def _apply_sync_batch(
    db: Session,
    user: UserRow,
    body: SyncBatchRequest,
    integrity_verifier: Optional[ClientIntegrityVerifier] = None,
    redis_client: Optional[Any] = None,
) -> Dict[str, Any]:
    is_unranked = getattr(body, "sync_mode", "ranked") == "unranked"

    if not is_unranked:
        verifier = integrity_verifier or get_integrity_verifier()
        verdict = verifier.verify(body.play_integrity_token, expected_nonce=body.play_integrity_nonce)
        if not verdict.is_valid:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail=f"Play Integrity verification failed ({verdict.reason})",
            )
        if body.play_integrity_nonce:
            if not consume_integrity_nonce(user.id, body.play_integrity_nonce, redis_client=redis_client):
                raise HTTPException(
                    status_code=status.HTTP_403_FORBIDDEN,
                    detail="Play Integrity nonce is invalid, expired, or already used",
                )
        elif is_prod_env() or not verifier.is_fake:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="Play Integrity nonce is required for ranked sync",
            )

    srv_now = now_ms()
    wk_start = week_start_utc5_ms(srv_now)
    one_min_ago = srv_now - 60_000
    day_start = srv_now - (24 * 60 * 60 * 1000)

    xp_last_min = (
        db.query(func.coalesce(func.sum(SyncEventRow.awarded_xp), 0))
        .filter(SyncEventRow.user_id == user.id, SyncEventRow.server_received_ms >= one_min_ago)
        .scalar()
        or 0
    )
    xp_today = (
        db.query(func.coalesce(func.sum(SyncEventRow.awarded_xp), 0))
        .filter(SyncEventRow.user_id == user.id, SyncEventRow.server_received_ms >= day_start)
        .scalar()
        or 0
    )

    # Pre-fetch existing rows with batch IN queries to eliminate N+1 queries (B-01)
    batch_event_ids = {ev.event_id for ev in body.events if ev.event_id}
    existing_event_ids: Set[str] = set()
    if batch_event_ids:
        existing_event_ids = {
            row[0]
            for row in db.query(SyncEventRow.event_id)
            .filter(SyncEventRow.user_id == user.id, SyncEventRow.event_id.in_(batch_event_ids))
            .all()
        }

    sm2_terms = {item.normalized_term.strip().lower() for item in body.sm2_updates if item.normalized_term.strip()}
    existing_sm2: Dict[str, Sm2StateRow] = {}
    if sm2_terms:
        for row in (
            db.query(Sm2StateRow)
            .filter(Sm2StateRow.user_id == user.id, Sm2StateRow.normalized_term.in_(sm2_terms))
            .all()
        ):
            existing_sm2[row.normalized_term] = row

    fav_terms = {fav.strip().lower() for fav in body.favorite_terms if fav.strip()}
    existing_favs: Set[str] = set()
    if fav_terms:
        existing_favs = {
            row[0]
            for row in db.query(UserFavoriteRow.normalized_term)
            .filter(UserFavoriteRow.user_id == user.id, UserFavoriteRow.normalized_term.in_(fav_terms))
            .all()
        }

    custom_terms = {term.strip().lower() for term in body.custom_words.keys() if term.strip()}
    existing_custom: Set[str] = set()
    if custom_terms:
        existing_custom = {
            row[0]
            for row in db.query(UserCustomWordRow.normalized_term)
            .filter(UserCustomWordRow.user_id == user.id, UserCustomWordRow.normalized_term.in_(custom_terms))
            .all()
        }

    ranked_xp_blocked_unverified = (
        (not is_unranked)
        and _require_verified_email_for_ranked_xp()
        and (not bool(user.is_email_verified))
    )

    accepted_ids: List[str] = []
    duplicate_ids: List[str] = []
    rejected_events: List[Dict[str, str]] = []
    seen_event_ids: Set[str] = set()
    tampering_flags = 0
    awarded_batch_xp = 0
    learning_path = LearningPathSyncContext(db, user, srv_now)

    for ev in body.events:
        if ev.event_id in seen_event_ids or ev.event_id in existing_event_ids:
            duplicate_ids.append(ev.event_id)
            continue
        seen_event_ids.add(ev.event_id)

        v4_payload = None
        if ev.event_type in V4_EVENT_TYPES:
            try:
                v4_payload = parse_v4_payload(ev.event_type, ev.payload_json, ev.client_timestamp_ms, srv_now)
            except InvalidV4Payload as exc:
                logger.info("Rejected %s event %s: %s", ev.event_type, ev.event_id, exc)
                rejected_events.append({"event_id": ev.event_id, "reason": "INVALID_PAYLOAD"})
                continue

        if is_unranked:
            if ev.client_timestamp_ms > srv_now + MAX_FUTURE_SKEW_MS:
                tampering_flags += 1
                rejected_events.append({"event_id": ev.event_id, "reason": "FUTURE_TIMESTAMP_SKEW"})
                continue
            event_xp = 0
        else:
            verdict = evaluate_ranked_event(
                event_type=ev.event_type,
                client_reported_xp=ev.client_reported_xp,
                client_timestamp_ms=ev.client_timestamp_ms,
                server_received_ms=srv_now,
                session_duration_ms=ev.session_duration_ms,
                is_correct=ev.is_correct,
                xp_last_minute=xp_last_min,
                xp_today=xp_today,
            )
            if verdict.tampering_detected:
                tampering_flags += 1
            if not verdict.accepted:
                rejected_events.append({"event_id": ev.event_id, "reason": verdict.reject_reason or "REJECTED"})
                continue
            event_xp = 0 if ranked_xp_blocked_unverified else verdict.awarded_xp
            if event_xp > 0 and v4_payload is not None and not learning_path.is_xp_eligible(
                ev.event_type, v4_payload, ev.client_timestamp_ms, ev.session_duration_ms
            ):
                event_xp = 0

        try:
            with db.begin_nested():
                db.add(
                    SyncEventRow(
                        event_id=ev.event_id,
                        user_id=user.id,
                        event_type=ev.event_type,
                        payload_json=ev.payload_json,
                        awarded_xp=event_xp,
                        client_timestamp_ms=ev.client_timestamp_ms,
                        server_received_ms=srv_now,
                        week_start_utc5_ms=wk_start,
                    )
                )
                if v4_payload is not None:
                    learning_path.apply(v4_payload, ev.client_timestamp_ms)
                db.flush()
        except IntegrityError:
            duplicate_ids.append(ev.event_id)
            continue

        existing_event_ids.add(ev.event_id)
        xp_last_min += event_xp
        xp_today += event_xp
        awarded_batch_xp += event_xp
        accepted_ids.append(ev.event_id)

    # SM-2 conflict resolution per Errata E1
    sm2_updated = 0
    sm2_conflicts_kept_existing = 0
    for item in body.sm2_updates:
        norm = item.normalized_term.strip().lower()
        if not norm:
            continue
        existing = existing_sm2.get(norm)
        if existing is None:
            sanitized_ts, _ = clamp_client_timestamp(item.client_timestamp_ms, srv_now)
            new_row = Sm2StateRow(
                user_id=user.id,
                normalized_term=norm,
                repetitions=item.repetitions,
                ease_factor=max(1.3, item.ease_factor),
                interval_days=max(0, item.interval_days),
                next_review_at_ms=item.next_review_at_ms,
                client_timestamp_ms=sanitized_ts,
                server_received_ms=srv_now,
            )
            db.add(new_row)
            existing_sm2[norm] = new_row
            sm2_updated += 1
        else:
            inc_wins, sanitized_ts, _ = should_incoming_sm2_win(
                existing_client_ts=existing.client_timestamp_ms,
                existing_reps=existing.repetitions,
                existing_server_ts=existing.server_received_ms,
                incoming_client_ts=item.client_timestamp_ms,
                incoming_reps=item.repetitions,
                incoming_server_ts=srv_now,
            )
            if inc_wins:
                existing.repetitions = item.repetitions
                existing.ease_factor = max(1.3, item.ease_factor)
                existing.interval_days = max(0, item.interval_days)
                existing.next_review_at_ms = item.next_review_at_ms
                existing.client_timestamp_ms = sanitized_ts
                existing.server_received_ms = srv_now
                sm2_updated += 1
            else:
                sm2_conflicts_kept_existing += 1

    # Favorites & custom words merge by set union
    for fav in body.favorite_terms:
        norm = fav.strip().lower()
        if norm and norm not in existing_favs:
            db.add(UserFavoriteRow(user_id=user.id, normalized_term=norm))
            existing_favs.add(norm)

    for term, transl in body.custom_words.items():
        norm = term.strip().lower()
        if norm and norm not in existing_custom:
            db.add(UserCustomWordRow(user_id=user.id, normalized_term=norm, translation=transl.strip()))
            existing_custom.add(norm)

    # Recompute total XP strictly from accepted server sync_events
    db.flush()
    recalculated_total_xp = (
        db.query(func.coalesce(func.sum(SyncEventRow.awarded_xp), 0))
        .filter(SyncEventRow.user_id == user.id)
        .scalar()
        or 0
    )
    user.total_xp = int(recalculated_total_xp)
    if awarded_batch_xp > 0:
        today_utc5 = utc5_day_str(srv_now)
        yesterday_utc5 = utc5_yesterday_str(srv_now)
        if user.last_active_day == today_utc5:
            user.streak_days = max(int(user.streak_days or 0), 1)
        elif user.last_active_day == yesterday_utc5:
            user.streak_days = int(user.streak_days or 0) + 1
        else:
            user.streak_days = 1
        user.last_active_day = today_utc5
        db.add(
            ActivityFeedRow(
                id=str(uuid.uuid4()),
                actor_user_id=user.id,
                summary_ru=f"Заработал +{awarded_batch_xp} XP (ранг: {rank_title_for_xp(user.total_xp)})",
                reaction_count=0,
                created_at_ms=srv_now,
            )
        )
    db.commit()

    return {
        "accepted_event_ids": accepted_ids,
        "duplicate_event_ids": duplicate_ids,
        "rejected_events": rejected_events,
        "awarded_xp": awarded_batch_xp,
        "server_total_xp": user.total_xp,
        "tampering_flags": tampering_flags,
        "sm2_updated": sm2_updated,
        "sm2_conflicts_kept_existing": sm2_conflicts_kept_existing,
        "streak_days": user.streak_days,
        "sync_mode": body.sync_mode,
        "is_unranked": is_unranked,
    }
