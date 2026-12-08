from __future__ import annotations

import asyncio
import json
import logging
import threading
import uuid
from typing import Any, Dict, List, Optional, Set

from fastapi import APIRouter, Body, Depends, HTTPException, Query, WebSocket, WebSocketDisconnect, status
from sqlalchemy import func
from sqlalchemy.orm import Session
from starlette.concurrency import run_in_threadpool

from app.anti_cheat import rank_title_for_xp, validate_ugc_text, week_start_utc5_ms
from app.config import is_prod_env
from app.deps import get_current_user, get_db, now_ms
from app.models import PvpMatchRow, RoomMessageRow, SessionLocal, SyncEventRow, UserBlockRow, UserRow
from app.redis_client import WS_TICKET_TTL_SECONDS, consume_ws_ticket, get_redis_client, issue_ws_ticket
from app.schemas.realtime import (
    PostRoomMessageRequest,
    PvpDisconnectRequest,
    PvpMatchmakeRequest,
    PvpSubmitRequest,
    WsTicketRequest,
)
from app.services.realtime_broker import RedisRealtimeBroker, get_realtime_broker

router = APIRouter(tags=['realtime'])
logger = logging.getLogger("techenglish.realtime")

ROOM_MSG_RATE_LIMIT_MAX = 5
ROOM_MSG_RATE_LIMIT_WINDOW_SECONDS = 10
PVP_ROUND_TIMEOUT_MS = 65_000

_ROOM_RL_BUCKETS: Dict[str, List[int]] = {}
_ROOM_RL_LOCK = threading.Lock()


def _check_room_message_rate_limit(redis_client: Any, user_id: str) -> bool:
    """Allows at most 5 room messages per 10 seconds per user."""
    key = f"room_msg_rl:{user_id}"
    try:
        count = int(redis_client.incr(key))
        if count == 1:
            redis_client.expire(key, ROOM_MSG_RATE_LIMIT_WINDOW_SECONDS)
        return count <= ROOM_MSG_RATE_LIMIT_MAX
    except Exception as exc:
        logger.error("Redis room rate limit error for user=%s: %s", user_id, exc)
        if is_prod_env():
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail="Rate limiting service unavailable",
            ) from exc

    now = now_ms()
    window_ms = ROOM_MSG_RATE_LIMIT_WINDOW_SECONDS * 1000
    with _ROOM_RL_LOCK:
        hits = [ts for ts in _ROOM_RL_BUCKETS.get(user_id, []) if now - ts < window_ms]
        if len(hits) >= ROOM_MSG_RATE_LIMIT_MAX:
            _ROOM_RL_BUCKETS[user_id] = hits
            return False
        hits.append(now)
        _ROOM_RL_BUCKETS[user_id] = hits
        return True


def _get_blocked_peer_ids(db: Session, user_id: str) -> Set[str]:
    rows = (
        db.query(UserBlockRow)
        .filter((UserBlockRow.blocker_id == user_id) | (UserBlockRow.blocked_id == user_id))
        .all()
    )
    blocked: Set[str] = set()
    for row in rows:
        if row.blocker_id == user_id:
            blocked.add(row.blocked_id)
        else:
            blocked.add(row.blocker_id)
    return blocked


THEMATIC_ROOMS = {
    "code-review-practice": {
        "slug": "code-review-practice",
        "title": "#code-review-practice",
        "description_ru": "Разбор комментариев к Pull Request и вежливых формулировок",
    },
    "daily-standup": {
        "slug": "daily-standup",
        "title": "#daily-standup",
        "description_ru": "Ежедневные статус-апдейты, блокеры и синки команды",
    },
    "interviews": {
        "slug": "interviews",
        "title": "#interviews",
        "description_ru": "Подготовка к техническим и behavioural собеседованиям на английском",
    },
    "backend-english": {
        "slug": "backend-english",
        "title": "#backend-english",
        "description_ru": "Архитектура, базы данных, API-контракты и инциденты",
    },
}

_SERVER_PVP_QUESTIONS = [
    {
        "id": "pvp_q1",
        "prompt_en": "Which term describes an operation that produces the same result when repeated?",
        "options": ["Idempotency", "Sharding", "Starvation", "Deadlock"],
        "correct_option_index": 0,
        "category_tag": "API",
    },
    {
        "id": "pvp_q2",
        "prompt_en": "Log error: 'SQLSTATE 40P01: deadlock detected'. What happened?",
        "options": [
            "Two transactions are mutually waiting for locks",
            "Disk quota exceeded on WAL volume",
            "TLS certificate expired",
            "JSON syntax error in request body",
        ],
        "correct_option_index": 0,
        "category_tag": "LOGS",
    },
    {
        "id": "pvp_q3",
        "prompt_en": "Best polite PR comment to suggest extracting a helper function:",
        "options": [
            "Nit: could we extract this parsing block into a dedicated helper for readability?",
            "Bad code, rewrite immediately.",
            "Delete this file.",
            "Why did you write this?",
        ],
        "correct_option_index": 0,
        "category_tag": "PR",
    },
    {
        "id": "pvp_q4",
        "prompt_en": "What does 'backpressure' prevent in reactive streaming pipelines?",
        "options": [
            "Slow consumers being overwhelmed by fast producers",
            "DNS cache poisoning",
            "SQL injection in prepared statements",
            "Compile-time type erasure",
        ],
        "correct_option_index": 0,
        "category_tag": "SYSTEMS",
    },
    {
        "id": "pvp_q5",
        "prompt_en": "In Kubernetes, what happens when a container fails its livenessProbe?",
        "options": [
            "Kubelet restarts the container",
            "Cluster deletes the namespace",
            "Ingress switches to HTTP/1.0",
            "Secrets are rotated automatically",
        ],
        "correct_option_index": 0,
        "category_tag": "DEVOPS",
    },
    {
        "id": "pvp_q6",
        "prompt_en": "Which phrase best reports a production rollback during an incident?",
        "options": [
            "We have rolled back release v3.2 to mitigate elevated 5xx latency and are investigating root cause.",
            "Everything broke, maybe fixed tomorrow.",
            "Server is sad.",
            "Please restart your laptop.",
        ],
        "correct_option_index": 0,
        "category_tag": "INCIDENT",
    },
    {
        "id": "pvp_q7",
        "prompt_en": "What is a 'canary deployment'?",
        "options": [
            "Gradually routing a small percentage of traffic to a new version before full rollout",
            "Deleting all staging environments",
            "Running unit tests without assertions",
            "Disabling database indexes in production",
        ],
        "correct_option_index": 0,
        "category_tag": "DEVOPS",
    },
    {
        "id": "pvp_q8",
        "prompt_en": "Log error: 'java.lang.OutOfMemoryError: Metaspace'. Which layer is affected?",
        "options": [
            "JVM class metadata memory region",
            "TCP three-way handshake",
            "Git merge driver",
            "Android Room foreign key check",
        ],
        "correct_option_index": 0,
        "category_tag": "LOGS",
    },
]


@router.get("/v1/rooms")
def list_thematic_rooms():
    return {"rooms": list(THEMATIC_ROOMS.values())}


@router.get("/v1/rooms/{room_slug}/messages")
def list_room_messages(
    room_slug: str,
    user: UserRow = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    if room_slug not in THEMATIC_ROOMS:
        raise HTTPException(status_code=404, detail="Room not found")
    blocked_ids = _get_blocked_peer_ids(db, user.id)
    rows = (
        db.query(RoomMessageRow)
        .filter(RoomMessageRow.room_slug == room_slug, RoomMessageRow.is_hidden == False)  # noqa: E712
        .order_by(RoomMessageRow.created_at_ms.desc())
        .limit(60)
        .all()
    )
    rows.reverse()
    return {
        "room_slug": room_slug,
        "messages": [
            {
                "id": m.id,
                "room_slug": m.room_slug,
                "author_user_id": m.author_user_id,
                "author_username": m.author_username,
                "author_rank_title": m.author_rank_title,
                "body": m.body,
                "created_at_ms": m.created_at_ms,
            }
            for m in rows
            if m.author_user_id not in blocked_ids
        ],
    }


@router.post("/v1/rooms/{room_slug}/messages", status_code=status.HTTP_201_CREATED)
def post_room_message(
    room_slug: str,
    body: PostRoomMessageRequest,
    user: UserRow = Depends(get_current_user),
    db: Session = Depends(get_db),
    broker: RedisRealtimeBroker = Depends(get_realtime_broker),
):
    if room_slug not in THEMATIC_ROOMS:
        raise HTTPException(status_code=404, detail="Room not found")
    if not _check_room_message_rate_limit(broker._redis, user.id):
        raise HTTPException(
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            detail="Rate limit exceeded: max 5 room messages per 10 seconds.",
        )
    try:
        clean_body = validate_ugc_text(body.body, min_len=2, max_len=800)
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc))

    msg = RoomMessageRow(
        id=str(uuid.uuid4()),
        room_slug=room_slug,
        author_user_id=user.id,
        author_username=user.username,
        author_rank_title=rank_title_for_xp(user.total_xp),
        body=clean_body,
        is_hidden=False,
        created_at_ms=now_ms(),
    )
    db.add(msg)
    db.commit()
    payload = {
        "id": msg.id,
        "room_slug": msg.room_slug,
        "author_user_id": msg.author_user_id,
        "author_username": msg.author_username,
        "author_rank_title": msg.author_rank_title,
        "body": msg.body,
        "created_at_ms": msg.created_at_ms,
    }
    broker.publish_room_event(room_slug, {"type": "message", **payload})
    return payload


def _normalize_ws_scope(raw_scope: Optional[str]) -> str:
    val = (raw_scope or "rooms").strip().lower()
    if val in ("room", "rooms"):
        return "rooms"
    if val == "pvp":
        return "pvp"
    raise HTTPException(status_code=422, detail="Invalid WS ticket scope; expected 'room', 'rooms', or 'pvp'.")


@router.post("/v1/ws/ticket")
def issue_websocket_ticket(
    scope: Optional[str] = Query(default=None, max_length=32),
    body: Optional[WsTicketRequest] = Body(default=None),
    user: UserRow = Depends(get_current_user),
    redis_client=Depends(get_redis_client),
):
    """Issues a short-lived (~30s), single-use, scoped WebSocket ticket stored in Redis (SP1-07a / S-15)."""
    resolved_scope = _normalize_ws_scope(scope if scope is not None else (body.scope if body else None))
    ticket = issue_ws_ticket(redis_client, user_id=user.id, scope=resolved_scope, ttl_seconds=WS_TICKET_TTL_SECONDS)
    return {"ticket": ticket, "scope": resolved_scope, "expires_in_seconds": WS_TICKET_TTL_SECONDS}


def _resolve_ws_user_id(redis_client: Any, ticket: str, expected_scope: str) -> Optional[str]:
    if not ticket:
        return None
    return consume_ws_ticket(redis_client, ticket, expected_scope=expected_scope)


def _db_load_room_user(uid: str) -> Optional[tuple[str, str]]:
    with SessionLocal() as db:
        user = db.get(UserRow, uid)
        if not user:
            return None
        return user.username, rank_title_for_xp(user.total_xp)


def _db_save_room_message(
    msg_id: str,
    room_slug: str,
    uid: str,
    username: str,
    rank_title: str,
    clean: str,
    ts: int,
) -> None:
    with SessionLocal() as db:
        db.add(
            RoomMessageRow(
                id=msg_id,
                room_slug=room_slug,
                author_user_id=uid,
                author_username=username,
                author_rank_title=rank_title,
                body=clean,
                is_hidden=False,
                created_at_ms=ts,
            )
        )
        db.commit()


@router.websocket("/ws/rooms/{room_slug}")
async def room_websocket(
    websocket: WebSocket,
    room_slug: str,
    ticket: str = Query(default=""),
    redis_client=Depends(get_redis_client),
):
    if room_slug not in THEMATIC_ROOMS:
        await websocket.close(code=1008)
        return
    uid = _resolve_ws_user_id(redis_client, ticket=ticket, expected_scope="rooms")
    if not uid:
        await websocket.close(code=1008)
        return

    user_info = await run_in_threadpool(_db_load_room_user, uid)
    if not user_info:
        await websocket.close(code=1008)
        return
    username, rank_title = user_info

    broker = RedisRealtimeBroker(redis_client)
    pubsub = broker.subscribe_room(room_slug)
    stop_event = asyncio.Event()
    await websocket.accept()
    forward_task = asyncio.create_task(
        broker.forward_pubsub_to_websocket(pubsub, websocket, stop_event)
    )
    try:
        while True:
            raw = await websocket.receive_json()
            try:
                allowed = _check_room_message_rate_limit(redis_client, uid)
            except HTTPException:
                await websocket.send_json({"type": "error", "detail": "Rate limiting service unavailable"})
                continue
            if not allowed:
                await websocket.send_json(
                    {"type": "error", "detail": "Rate limit exceeded: max 5 messages per 10 seconds."}
                )
                continue

            text = str(raw.get("body", "")).strip()
            try:
                clean = validate_ugc_text(text, min_len=2, max_len=800)
            except ValueError as exc:
                await websocket.send_json({"type": "error", "detail": str(exc)})
                continue
            ts = now_ms()
            msg_id = str(uuid.uuid4())
            await run_in_threadpool(
                _db_save_room_message,
                msg_id,
                room_slug,
                uid,
                username,
                rank_title,
                clean,
                ts,
            )
            event = {
                "type": "message",
                "id": msg_id,
                "room_slug": room_slug,
                "author_user_id": uid,
                "author_username": username,
                "author_rank_title": rank_title,
                "body": clean,
                "created_at_ms": ts,
            }
            broker.publish_room_event(room_slug, event)
    except WebSocketDisconnect:
        pass
    finally:
        stop_event.set()
        await asyncio.gather(forward_task, return_exceptions=True)
        try:
            pubsub.close()
        except Exception:
            pass


# ---- ФТ-14.1 — 1v1 PvP Duels (Server Questions, 15s Training Fallback, Disconnect) ----


def _public_pvp_questions(questions: List[dict]) -> List[dict]:
    """Strip authoritative answer keys before sending PvP questions to clients (SP3-01 / BUG-09)."""
    return [
        {
            "id": q["id"],
            "prompt_en": q["prompt_en"],
            "options": list(q["options"]),
            "category_tag": q.get("category_tag", "VOCAB"),
        }
        for q in questions
    ]


def _load_match_for_update(db: Session, match_id: str) -> Optional[PvpMatchRow]:
    query = db.query(PvpMatchRow).filter(PvpMatchRow.id == match_id)
    dialect = db.bind.dialect.name if db.bind is not None else ""
    if dialect != "sqlite":
        query = query.with_for_update()
    return query.first()


def _compute_pvp_outcome(score: int, opp_score: int) -> tuple[int, int]:
    if score > opp_score:
        return 30, 15
    if score == opp_score:
        return 15, 0
    return 5, -10


def _award_pvp_player_result(
    db: Session,
    match_id: str,
    player_id: str,
    score: int,
    opp_score: int,
    xp_award: int,
    rating_delta: int,
    ts: int,
) -> None:
    player = db.get(UserRow, player_id)
    if not player:
        return
    player.pvp_rating = max(0, int(player.pvp_rating or 1000) + rating_delta)
    ev_id = f"pvp:{match_id}:{player_id}"
    if not db.query(SyncEventRow).filter_by(user_id=player_id, event_id=ev_id).first():
        db.add(
            SyncEventRow(
                event_id=ev_id,
                user_id=player_id,
                event_type="PVP_RESULT",
                payload_json=json.dumps(
                    {"match_id": match_id, "score": score, "opponent_score": opp_score}
                ),
                awarded_xp=xp_award,
                client_timestamp_ms=ts,
                server_received_ms=ts,
                week_start_utc5_ms=week_start_utc5_ms(ts),
            )
        )
    db.flush()
    recalculated = (
        db.query(func.coalesce(func.sum(SyncEventRow.awarded_xp), 0))
        .filter(SyncEventRow.user_id == player_id)
        .scalar()
        or 0
    )
    player.total_xp = int(recalculated)


@router.post("/v1/pvp/matchmake")
def pvp_matchmake(
    body: PvpMatchmakeRequest,
    user: UserRow = Depends(get_current_user),
    db: Session = Depends(get_db),
    broker: RedisRealtimeBroker = Depends(get_realtime_broker),
):
    ts = now_ms()
    questions = _SERVER_PVP_QUESTIONS[:8]  # 8 server-issued questions (within 7–10 spec)

    if not body.force_training_fallback:
        requeue_ids: List[str] = []
        matched: Optional[PvpMatchRow] = None
        while True:
            waiting_id = broker.dequeue_pvp_match()
            if not waiting_id:
                break
            candidate = db.get(PvpMatchRow, waiting_id)
            if not candidate or candidate.state != "SEARCHING":
                continue
            if candidate.player1_id == user.id:
                requeue_ids.append(waiting_id)
                continue
            matched = candidate
            break
        for rid in requeue_ids:
            broker.enqueue_pvp_match(rid)
        if matched is not None:
            matched.player2_id = user.id
            matched.mode = "RANKED_1V1"
            matched.state = "IN_PROGRESS"
            matched.created_at_ms = ts
            db.commit()
            broker.publish_pvp_event(
                matched.id,
                {"type": "match_matched", "match_id": matched.id, "player2_id": user.id},
            )
            return {
                "match_id": matched.id,
                "mode": matched.mode,
                "state": matched.state,
                "awards_ranked_points": True,
                "round_duration_seconds": 60,
                "matchmaking_timeout_seconds": 15,
                "questions": _public_pvp_questions(json.loads(matched.questions_json)),
            }

    mode = "TRAINING_FALLBACK" if body.force_training_fallback else "RANKED_1V1"
    initial_state = "IN_PROGRESS" if body.force_training_fallback else "SEARCHING"
    match_id = str(uuid.uuid4())
    match = PvpMatchRow(
        id=match_id,
        player1_id=user.id,
        player2_id=None,
        mode=mode,
        state=initial_state,
        questions_json=json.dumps(questions, ensure_ascii=False),
        created_at_ms=ts,
    )
    db.add(match)
    db.commit()
    if initial_state == "SEARCHING":
        broker.enqueue_pvp_match(match_id)

    return {
        "match_id": match.id,
        "mode": match.mode,
        "state": match.state,
        "awards_ranked_points": match.mode == "RANKED_1V1",
        "round_duration_seconds": 60,
        "matchmaking_timeout_seconds": 15,
        "questions": _public_pvp_questions(questions),
    }


@router.post("/v1/pvp/{match_id}/submit")
def pvp_submit_answers(
    match_id: str,
    body: PvpSubmitRequest,
    user: UserRow = Depends(get_current_user),
    db: Session = Depends(get_db),
    broker: RedisRealtimeBroker = Depends(get_realtime_broker),
):
    match = _load_match_for_update(db, match_id)
    if not match or user.id not in (match.player1_id, match.player2_id):
        raise HTTPException(status_code=404, detail="PvP match not found")

    if match.state in ("COMPLETED", "DISCONNECTED_FORFEIT"):
        raise HTTPException(status_code=409, detail="PvP match is already finalized")

    is_player1 = user.id == match.player1_id
    if (is_player1 and match.player1_submitted) or (not is_player1 and match.player2_submitted):
        raise HTTPException(status_code=409, detail="Player already submitted answers for this match")

    questions = json.loads(match.questions_json)
    correct_count = 0
    for idx, q in enumerate(questions):
        if idx < len(body.answers) and body.answers[idx] == q["correct_option_index"]:
            correct_count += 1

    ts = now_ms()
    if is_player1:
        match.player1_score = correct_count
        match.player1_submitted = True
    else:
        match.player2_score = correct_count
        match.player2_submitted = True

    if match.mode == "TRAINING_FALLBACK":
        match.state = "COMPLETED"
        match.finished_at_ms = ts
        match.ranked_xp_awarded = 0
        db.commit()
        return {
            "match_id": match.id,
            "mode": match.mode,
            "state": match.state,
            "player_score": correct_count,
            "total_questions": len(questions),
            "ranked_xp_awarded": 0,
            "rating_delta": 0,
        }

    both_submitted = bool(match.player1_submitted and match.player2_submitted)
    timeout_elapsed = (ts - int(match.created_at_ms or 0)) >= PVP_ROUND_TIMEOUT_MS

    if not both_submitted and not timeout_elapsed:
        match.state = "WAITING_OPPONENT"
        db.commit()
        broker.publish_pvp_event(
            match.id,
            {"type": "player_submitted", "match_id": match.id, "user_id": user.id},
        )
        return {
            "match_id": match.id,
            "mode": match.mode,
            "state": match.state,
            "player_score": correct_count,
            "total_questions": len(questions),
            "ranked_xp_awarded": 0,
            "rating_delta": 0,
        }

    match.state = "COMPLETED"
    match.finished_at_ms = ts

    if match.player2_id:
        p1_xp, p1_delta = _compute_pvp_outcome(match.player1_score, match.player2_score)
        p2_xp, p2_delta = _compute_pvp_outcome(match.player2_score, match.player1_score)
        _award_pvp_player_result(
            db, match.id, match.player1_id, match.player1_score, match.player2_score, p1_xp, p1_delta, ts
        )
        _award_pvp_player_result(
            db, match.id, match.player2_id, match.player2_score, match.player1_score, p2_xp, p2_delta, ts
        )
        caller_xp = p1_xp if is_player1 else p2_xp
        caller_delta = p1_delta if is_player1 else p2_delta
        opp_score = match.player2_score if is_player1 else match.player1_score
    else:
        caller_xp = 0
        caller_delta = 0
        opp_score = 0

    match.ranked_xp_awarded = caller_xp
    db.commit()
    broker.publish_pvp_event(
        match.id,
        {"type": "match_completed", "match_id": match.id, "state": match.state},
    )
    return {
        "match_id": match.id,
        "mode": match.mode,
        "state": match.state,
        "player_score": correct_count,
        "opponent_score": opp_score,
        "total_questions": len(questions),
        "ranked_xp_awarded": caller_xp,
        "rating_delta": caller_delta,
    }


@router.post("/v1/pvp/{match_id}/disconnect")
def pvp_disconnect(
    match_id: str,
    body: PvpDisconnectRequest,
    user: UserRow = Depends(get_current_user),
    db: Session = Depends(get_db),
    broker: RedisRealtimeBroker = Depends(get_realtime_broker),
):
    match = _load_match_for_update(db, match_id)
    if not match or user.id not in (match.player1_id, match.player2_id):
        raise HTTPException(status_code=404, detail="PvP match not found")
    broker.remove_pvp_match(match_id)
    rating_delta = 0
    if match.state not in ("COMPLETED", "DISCONNECTED_FORFEIT"):
        match.state = "DISCONNECTED_FORFEIT"
        match.finished_at_ms = now_ms()
        match.ranked_xp_awarded = 0
        if match.mode == "RANKED_1V1":
            rating_delta = -10
            user.pvp_rating = max(0, int(user.pvp_rating or 1000) + rating_delta)
        db.commit()
    broker.publish_pvp_event(
        match.id,
        {"type": "opponent_disconnected", "match_id": match.id, "user_id": user.id, "reason": body.reason},
    )
    return {
        "match_id": match.id,
        "mode": match.mode,
        "state": match.state,
        "ranked_xp_awarded": 0,
        "rating_delta": rating_delta if rating_delta else (-10 if match.mode == "RANKED_1V1" else 0),
        "reason": body.reason,
    }


def _db_load_pvp_match(match_id: str, uid: str) -> Optional[tuple[List[dict], str]]:
    with SessionLocal() as db:
        match = db.get(PvpMatchRow, match_id)
        if not match or uid not in (match.player1_id, match.player2_id):
            return None
        return json.loads(match.questions_json), match.mode


def _db_finish_pvp_ws(match_id: str, uid: str, score: int) -> None:
    with SessionLocal() as db:
        m = _load_match_for_update(db, match_id)
        if m and m.state not in ("COMPLETED", "DISCONNECTED_FORFEIT"):
            m.state = "COMPLETED"
            m.finished_at_ms = now_ms()
            if uid == m.player1_id:
                m.player1_score = score
                m.player1_submitted = True
            else:
                m.player2_score = score
                m.player2_submitted = True
            db.commit()


def _db_forfeit_pvp_ws(match_id: str) -> None:
    with SessionLocal() as db:
        m = _load_match_for_update(db, match_id)
        if m and m.state not in ("COMPLETED", "DISCONNECTED_FORFEIT"):
            m.state = "DISCONNECTED_FORFEIT"
            m.finished_at_ms = now_ms()
            db.commit()


@router.websocket("/ws/pvp/{match_id}")
async def pvp_websocket(
    websocket: WebSocket,
    match_id: str,
    ticket: str = Query(default=""),
    redis_client=Depends(get_redis_client),
):
    uid = _resolve_ws_user_id(redis_client, ticket=ticket, expected_scope="pvp")
    if not uid:
        await websocket.close(code=1008)
        return

    match_info = await run_in_threadpool(_db_load_pvp_match, match_id, uid)
    if not match_info:
        await websocket.close(code=1008)
        return
    questions, mode = match_info

    broker = RedisRealtimeBroker(redis_client)
    pubsub = broker.subscribe_pvp(match_id)
    stop_event = asyncio.Event()
    await websocket.accept()
    await websocket.send_json(
        {
            "type": "match_ready",
            "match_id": match_id,
            "mode": mode,
            "round_duration_seconds": 60,
            "questions": _public_pvp_questions(questions),
        }
    )
    forward_task = asyncio.create_task(
        broker.forward_pubsub_to_websocket(
            pubsub,
            websocket,
            stop_event,
            predicate=lambda evt: evt.get("user_id") != uid,
        )
    )
    score = 0
    try:
        while True:
            msg = await websocket.receive_json()
            if msg.get("type") == "answer":
                q_idx = int(msg.get("question_index", -1))
                opt_idx = int(msg.get("option_index", -1))
                correct_idx = questions[q_idx]["correct_option_index"] if 0 <= q_idx < len(questions) else -1
                is_correct = correct_idx >= 0 and correct_idx == opt_idx
                if is_correct:
                    score += 1
                await websocket.send_json(
                    {
                        "type": "answer_ack",
                        "question_index": q_idx,
                        "is_correct": is_correct,
                        "correct_option_index": correct_idx,
                        "score": score,
                    }
                )
                broker.publish_pvp_event(
                    match_id,
                    {"type": "opponent_score", "match_id": match_id, "user_id": uid, "score": score},
                )
            elif msg.get("type") == "finish":
                await run_in_threadpool(_db_finish_pvp_ws, match_id, uid, score)
                broker.publish_pvp_event(
                    match_id,
                    {"type": "opponent_finished", "match_id": match_id, "user_id": uid, "score": score},
                )
                await websocket.send_json({"type": "match_completed", "score": score, "mode": mode})
                break
    except WebSocketDisconnect:
        # Cleanly finalize match on socket drop without hanging state
        broker.remove_pvp_match(match_id)
        await run_in_threadpool(_db_forfeit_pvp_ws, match_id)
        broker.publish_pvp_event(
            match_id,
            {"type": "opponent_disconnected", "match_id": match_id, "user_id": uid},
        )
    finally:
        stop_event.set()
        await asyncio.gather(forward_task, return_exceptions=True)
        try:
            pubsub.close()
        except Exception:
            pass
