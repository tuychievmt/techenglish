"""TechEnglish 4.0.0 «Путь» sync: tracks, completed nodes and daily quests.

Handles the LESSON_NODE_COMPLETED, TRACK_CHANGED and DAILY_QUEST_CLAIMED sync events
(docs/techenglish_4_0_0.md, Фаза 6). Older event types never reach this module, so
v3.2.x clients keep the exact same /v1/sync/events behaviour.
"""
from __future__ import annotations

import json
import re
from dataclasses import dataclass
from datetime import date, timedelta
from typing import Any, Dict, List, Optional

from sqlalchemy import func
from sqlalchemy.orm import Session

from app.anti_cheat import (
    DEFAULT_TRACK_ID,
    MIN_LESSON_SESSION_MS,
    V4_DAILY_QUEST_TARGETS,
    V4_TRACK_IDS,
    clamp_client_timestamp,
    utc5_day_str,
    utc5_yesterday_str,
)
from app.models import SyncEventRow, UserDailyQuestRow, UserRow, UserTrackNodeProgressRow

LESSON_NODE_COMPLETED = "LESSON_NODE_COMPLETED"
TRACK_CHANGED = "TRACK_CHANGED"
DAILY_QUEST_CLAIMED = "DAILY_QUEST_CLAIMED"
V4_EVENT_TYPES = frozenset({LESSON_NODE_COMPLETED, TRACK_CHANGED, DAILY_QUEST_CLAIMED})

_NODE_ID_RE = re.compile(r"^[a-z0-9][a-z0-9_.:\-]{0,63}$")
_ISO_DATE_RE = re.compile(r"^\d{4}-\d{2}-\d{2}$")
# A quest date may differ from the server UTC+5 day of the event by the client's time zone.
_MAX_QUEST_DATE_DRIFT_DAYS = 1


class InvalidV4Payload(ValueError):
    """The event payload is malformed: the event is rejected with INVALID_PAYLOAD."""


@dataclass(frozen=True)
class LessonNodeCompleted:
    track_id: str
    node_id: str
    accuracy: int


@dataclass(frozen=True)
class TrackChanged:
    track_id: str


@dataclass(frozen=True)
class DailyQuestClaimed:
    quest_date: str
    quest_type: str


V4Payload = Any  # LessonNodeCompleted | TrackChanged | DailyQuestClaimed


def _load_json_object(raw: str) -> Dict[str, Any]:
    try:
        data = json.loads(raw or "{}")
    except ValueError as exc:
        raise InvalidV4Payload("payload_json is not valid JSON") from exc
    if not isinstance(data, dict):
        raise InvalidV4Payload("payload_json must be a JSON object")
    return data


def _pick(data: Dict[str, Any], *keys: str) -> Any:
    for key in keys:
        if key in data and data[key] is not None:
            return data[key]
    return None


def _track_id(data: Dict[str, Any]) -> str:
    raw = _pick(data, "trackId", "track_id")
    track = str(raw or "").strip().upper()
    if track not in V4_TRACK_IDS:
        raise InvalidV4Payload(f"unknown track_id {raw!r}")
    return track


def parse_v4_payload(event_type: str, payload_json: str, client_timestamp_ms: int, server_now_ms: int) -> V4Payload:
    """Validates the payload of a 4.0 event; raises InvalidV4Payload on bad input."""
    data = _load_json_object(payload_json)
    if event_type == LESSON_NODE_COMPLETED:
        node_id = str(_pick(data, "nodeId", "node_id") or "").strip().lower()
        if not _NODE_ID_RE.match(node_id):
            raise InvalidV4Payload("invalid node_id")
        raw_accuracy = _pick(data, "accuracy", "accuracyPercent", "best_accuracy")
        try:
            accuracy = int(raw_accuracy if raw_accuracy is not None else 0)
        except (TypeError, ValueError) as exc:
            raise InvalidV4Payload("accuracy must be an integer") from exc
        return LessonNodeCompleted(track_id=_track_id(data), node_id=node_id, accuracy=max(0, min(100, accuracy)))
    if event_type == TRACK_CHANGED:
        return TrackChanged(track_id=_track_id(data))
    if event_type == DAILY_QUEST_CLAIMED:
        quest_type = str(_pick(data, "quest", "questType", "quest_type") or "").strip().upper()
        if quest_type not in V4_DAILY_QUEST_TARGETS:
            raise InvalidV4Payload(f"unknown quest_type {quest_type!r}")
        quest_date = str(_pick(data, "date", "questDate", "quest_date") or "").strip()
        if not _ISO_DATE_RE.match(quest_date):
            raise InvalidV4Payload("quest_date must be YYYY-MM-DD")
        try:
            parsed = date.fromisoformat(quest_date)
        except ValueError as exc:
            raise InvalidV4Payload("quest_date is not a calendar date") from exc
        sanitized_ts, _ = clamp_client_timestamp(client_timestamp_ms, server_now_ms)
        event_day = date.fromisoformat(utc5_day_str(sanitized_ts))
        if abs((parsed - event_day).days) > _MAX_QUEST_DATE_DRIFT_DAYS:
            raise InvalidV4Payload("quest_date does not match the event time")
        return DailyQuestClaimed(quest_date=quest_date, quest_type=quest_type)
    raise InvalidV4Payload(f"not a 4.0 event type: {event_type}")


class LearningPathSyncContext:
    """Per-batch state that keeps 4.0 side effects consistent inside one sync request."""

    def __init__(self, db: Session, user: UserRow, server_now_ms: int) -> None:
        self.db = db
        self.user = user
        self.server_now_ms = server_now_ms
        self._last_track_change_ts: Optional[int] = None

    def _latest_track_change_ts(self) -> int:
        if self._last_track_change_ts is None:
            value = (
                self.db.query(func.max(SyncEventRow.client_timestamp_ms))
                .filter(SyncEventRow.user_id == self.user.id, SyncEventRow.event_type == TRACK_CHANGED)
                .scalar()
            )
            self._last_track_change_ts = int(value) if value is not None else -1
        return self._last_track_change_ts

    def _node_row(self, payload: LessonNodeCompleted) -> Optional[UserTrackNodeProgressRow]:
        return (
            self.db.query(UserTrackNodeProgressRow)
            .filter(
                UserTrackNodeProgressRow.user_id == self.user.id,
                UserTrackNodeProgressRow.track_id == payload.track_id,
                UserTrackNodeProgressRow.node_id == payload.node_id,
            )
            .one_or_none()
        )

    def _quest_row(self, payload: DailyQuestClaimed) -> Optional[UserDailyQuestRow]:
        return (
            self.db.query(UserDailyQuestRow)
            .filter(
                UserDailyQuestRow.user_id == self.user.id,
                UserDailyQuestRow.quest_date == payload.quest_date,
                UserDailyQuestRow.quest_type == payload.quest_type,
            )
            .one_or_none()
        )

    def is_xp_eligible(self, event_type: str, payload: V4Payload, client_timestamp_ms: int, session_duration_ms: int) -> bool:
        """Anti-farming: may this accepted event award its canonical ranked XP?"""
        if not isinstance(payload, LessonNodeCompleted):
            return True
        if session_duration_ms < MIN_LESSON_SESSION_MS:
            return False
        existing = self._node_row(payload)
        if existing is None:
            return True
        # Replaying a node awards XP at most once per UTC+5 day.
        sanitized_ts, _ = clamp_client_timestamp(client_timestamp_ms, self.server_now_ms)
        return utc5_day_str(existing.last_completed_at) != utc5_day_str(sanitized_ts)

    def apply(self, payload: V4Payload, client_timestamp_ms: int) -> None:
        """Applies the event's state change. Call inside the savepoint that inserts its SyncEventRow."""
        ts, _ = clamp_client_timestamp(client_timestamp_ms, self.server_now_ms)
        if isinstance(payload, LessonNodeCompleted):
            row = self._node_row(payload)
            if row is None:
                self.db.add(
                    UserTrackNodeProgressRow(
                        user_id=self.user.id,
                        track_id=payload.track_id,
                        node_id=payload.node_id,
                        best_accuracy=payload.accuracy,
                        completed_at=ts,
                        last_completed_at=ts,
                    )
                )
            else:
                row.best_accuracy = max(int(row.best_accuracy or 0), payload.accuracy)
                row.completed_at = min(int(row.completed_at), ts)
                row.last_completed_at = max(int(row.last_completed_at), ts)
        elif isinstance(payload, TrackChanged):
            # Last writer wins by client time, so an old offline event cannot undo a newer switch.
            if ts >= self._latest_track_change_ts():
                self.user.active_track_id = payload.track_id
                self._last_track_change_ts = ts
        elif isinstance(payload, DailyQuestClaimed):
            target = V4_DAILY_QUEST_TARGETS[payload.quest_type]
            row = self._quest_row(payload)
            if row is None:
                self.db.add(
                    UserDailyQuestRow(
                        user_id=self.user.id,
                        quest_date=payload.quest_date,
                        quest_type=payload.quest_type,
                        progress=target,
                        target=target,
                        claimed=True,
                    )
                )
            else:
                row.target = target
                row.progress = max(int(row.progress or 0), target)
                row.claimed = True


def build_learning_path_snapshot(db: Session, user: UserRow, server_now_ms: int) -> Dict[str, Any]:
    """Additive /v1/sync/state fields that restore the «Путь» on a new device."""
    nodes = (
        db.query(UserTrackNodeProgressRow)
        .filter(UserTrackNodeProgressRow.user_id == user.id)
        .order_by(UserTrackNodeProgressRow.track_id, UserTrackNodeProgressRow.completed_at)
        .all()
    )
    today = utc5_day_str(server_now_ms)
    # The client keys quests by its local date, which can be one day off from UTC+5.
    window_start = utc5_yesterday_str(server_now_ms)
    window_end = (date.fromisoformat(today) + timedelta(days=1)).isoformat()
    quests = (
        db.query(UserDailyQuestRow)
        .filter(
            UserDailyQuestRow.user_id == user.id,
            UserDailyQuestRow.quest_date >= window_start,
            UserDailyQuestRow.quest_date <= window_end,
        )
        .order_by(UserDailyQuestRow.quest_date, UserDailyQuestRow.quest_type)
        .all()
    )
    completed: List[Dict[str, Any]] = [
        {
            "track_id": n.track_id,
            "node_id": n.node_id,
            "best_accuracy": n.best_accuracy,
            "completed_at_ms": n.completed_at,
            "last_completed_at_ms": n.last_completed_at,
        }
        for n in nodes
    ]
    return {
        "active_track_id": user.active_track_id or DEFAULT_TRACK_ID,
        "completed_nodes": completed,
        "daily_quests_date": today,
        "daily_quests": [
            {
                "quest_date": q.quest_date,
                "quest_type": q.quest_type,
                "progress": q.progress,
                "target": q.target,
                "claimed": bool(q.claimed),
            }
            for q in quests
        ],
    }
