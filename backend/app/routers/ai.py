from __future__ import annotations

import logging
import threading
import uuid
from typing import Any, Dict, List, Optional

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import func
from sqlalchemy.orm import Session
from starlette.concurrency import run_in_threadpool

from app.ai_proxy import (
    MAX_AI_REQUESTS_PER_DAY,
    GeminiAiClient,
    evaluate_interview_answer_async,
    explain_mistake_async,
    get_daily_ai_limit,
    get_gemini_client,
    review_pr_comment_async,
)
from app.config import is_prod_env
from app.deps import get_current_user, get_db, now_ms, utc_day_str
from app.models import AiUsageLogRow, UserRow
from app.redis_client import get_redis_client
from app.schemas.ai import ExplainMistakeRequest
from app.schemas.realtime import AiCodeReviewRequest, AiInterviewRequest

router = APIRouter(tags=['ai'])
logger = logging.getLogger("techenglish.ai")

AI_RPM_LIMIT = 5
AI_RPM_WINDOW_SECONDS = 60
AI_QUOTA_TTL_SECONDS = 24 * 60 * 60

_AI_MEM_RPM: Dict[str, List[int]] = {}
_AI_MEM_LOCK = threading.Lock()


def _ai_used_today(db: Session, user_id: str, day: Optional[str] = None) -> int:
    target_day = day or utc_day_str()
    return int(
        db.query(func.count(AiUsageLogRow.id))
        .filter(AiUsageLogRow.user_id == user_id, AiUsageLogRow.utc_day == target_day)
        .scalar()
        or 0
    )


def _record_ai_usage(db: Session, user_id: str, feature: str, day: str) -> None:
    db.add(
        AiUsageLogRow(
            id=str(uuid.uuid4()),
            user_id=user_id,
            feature=feature,
            utc_day=day,
            created_at_ms=now_ms(),
        )
    )
    db.commit()


def _is_fallback_result(result: Dict[str, Any]) -> bool:
    return bool(result.get("is_fallback")) or bool(result.get("used_fallback")) or (
        result.get("provider") in ("heuristic-fallback", "heuristic_fallback")
    )


def _acquire_ai_quota(redis_client: Any, user_id: str, day: str, limit: int) -> tuple[bool, int]:
    """
    Atomically checks per-minute AI rate limit (5/min) and increments daily quota in Redis.
    Returns (used_redis, current_daily_count).
    """
    rpm_key = f"ai_rpm:{user_id}"
    quota_key = f"ai_quota:{user_id}:{day}"
    try:
        rpm_count = int(redis_client.incr(rpm_key))
        if rpm_count == 1:
            redis_client.expire(rpm_key, AI_RPM_WINDOW_SECONDS)
        if rpm_count > AI_RPM_LIMIT:
            raise HTTPException(
                status_code=status.HTTP_429_TOO_MANY_REQUESTS,
                detail="AI rate limit exceeded: max 5 requests per minute.",
            )

        daily_count = int(redis_client.incr(quota_key))
        if daily_count == 1:
            redis_client.expire(quota_key, AI_QUOTA_TTL_SECONDS)
        if daily_count > limit:
            redis_client.decr(quota_key)
            raise HTTPException(
                status_code=status.HTTP_429_TOO_MANY_REQUESTS,
                detail="Daily AI request quota exceeded (ФТ-8.3).",
            )
        return True, daily_count
    except HTTPException:
        raise
    except Exception as exc:
        logger.error("Redis AI quota error for user=%s: %s", user_id, exc)
        if is_prod_env():
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail="AI quota service unavailable",
            ) from exc

    now = now_ms()
    with _AI_MEM_LOCK:
        hits = [ts for ts in _AI_MEM_RPM.get(user_id, []) if now - ts < AI_RPM_WINDOW_SECONDS * 1000]
        if len(hits) >= AI_RPM_LIMIT:
            _AI_MEM_RPM[user_id] = hits
            raise HTTPException(
                status_code=status.HTTP_429_TOO_MANY_REQUESTS,
                detail="AI rate limit exceeded: max 5 requests per minute.",
            )
        hits.append(now)
        _AI_MEM_RPM[user_id] = hits
    return False, 0


def _release_ai_quota(redis_client: Any, user_id: str, day: str) -> int:
    quota_key = f"ai_quota:{user_id}:{day}"
    try:
        new_val = int(redis_client.decr(quota_key))
        if new_val < 0:
            redis_client.set(quota_key, 0, ex=AI_QUOTA_TTL_SECONDS)
            return 0
        return new_val
    except Exception as exc:
        logger.warning("Failed to release AI quota key=%s: %s", quota_key, exc)
        return 0


@router.get("/v1/ai/quota")
def get_ai_quota(
    user: UserRow = Depends(get_current_user),
    db: Session = Depends(get_db),
    redis_client: Any = Depends(get_redis_client),
):
    limit = get_daily_ai_limit()
    day = utc_day_str()
    used_db = _ai_used_today(db, user.id, day=day)
    used_redis = 0
    try:
        raw = redis_client.get(f"ai_quota:{user.id}:{day}")
        if raw is not None:
            used_redis = max(0, int(raw))
    except Exception:
        used_redis = 0
    used = max(used_db, used_redis)
    return {
        "daily_limit": limit,
        "used_today": used,
        "remaining_today": max(0, limit - used),
        "audio_stored": False,
        "profile_pii_forwarded": False,
    }


@router.post("/v1/ai/interview")
async def ai_mock_interview(
    body: AiInterviewRequest,
    user: UserRow = Depends(get_current_user),
    db: Session = Depends(get_db),
    gemini_client: Optional[GeminiAiClient] = Depends(get_gemini_client),
    redis_client: Any = Depends(get_redis_client),
):
    if not body.consent_accepted:
        raise HTTPException(
            status_code=400,
            detail="Explicit user consent is required before sending text to the AI proxy (ФТ-8.3).",
        )
    if len(body.user_answer_text.strip()) < 5:
        raise HTTPException(status_code=422, detail="Answer must be at least 5 characters.")

    limit = get_daily_ai_limit()
    day = utc_day_str()
    used_redis, redis_count = _acquire_ai_quota(redis_client, user.id, day, limit)
    if not used_redis:
        used_db = await run_in_threadpool(_ai_used_today, db, user.id, day)
        if used_db >= limit:
            raise HTTPException(status_code=429, detail="Daily AI request quota exceeded (ФТ-8.3).")
        redis_count = used_db + 1

    result = await evaluate_interview_answer_async(
        role=body.role,
        level=body.level,
        question_en=body.question_en,
        user_answer_raw=body.user_answer_text,
        turn_index=body.turn_index,
        gemini_client=gemini_client,
    )
    if _is_fallback_result(result):
        current_used = _release_ai_quota(redis_client, user.id, day) if used_redis else (redis_count - 1)
    else:
        await run_in_threadpool(_record_ai_usage, db, user.id, "INTERVIEW", day)
        current_used = redis_count

    result["remaining_daily_quota"] = max(0, limit - current_used)
    result["audio_stored"] = False
    return result


@router.post("/v1/ai/code-review")
async def ai_code_review(
    body: AiCodeReviewRequest,
    user: UserRow = Depends(get_current_user),
    db: Session = Depends(get_db),
    gemini_client: Optional[GeminiAiClient] = Depends(get_gemini_client),
    redis_client: Any = Depends(get_redis_client),
):
    if not body.consent_accepted:
        raise HTTPException(
            status_code=400,
            detail="Explicit user consent is required before sending text to the AI proxy (ФТ-8.3).",
        )
    if len(body.draft_text.strip()) < 5:
        raise HTTPException(status_code=422, detail="Draft text must be at least 5 characters.")

    limit = get_daily_ai_limit()
    day = utc_day_str()
    used_redis, redis_count = _acquire_ai_quota(redis_client, user.id, day, limit)
    if not used_redis:
        used_db = await run_in_threadpool(_ai_used_today, db, user.id, day)
        if used_db >= limit:
            raise HTTPException(status_code=429, detail="Daily AI request quota exceeded (ФТ-8.3).")
        redis_count = used_db + 1

    result = await review_pr_comment_async(
        raw_text=body.draft_text,
        context=body.context,
        gemini_client=gemini_client,
    )
    if _is_fallback_result(result):
        current_used = _release_ai_quota(redis_client, user.id, day) if used_redis else (redis_count - 1)
    else:
        await run_in_threadpool(_record_ai_usage, db, user.id, "CODE_REVIEW", day)
        current_used = redis_count

    result["remaining_daily_quota"] = max(0, limit - current_used)
    return result


@router.post("/v1/ai/explain-mistake")
async def ai_explain_mistake(
    body: ExplainMistakeRequest,
    user: UserRow = Depends(get_current_user),
    db: Session = Depends(get_db),
    gemini_client: Optional[GeminiAiClient] = Depends(get_gemini_client),
    redis_client: Any = Depends(get_redis_client),
):
    """4.0.0 «Почему? (AI)»: 3–4 sentences on a lesson mistake, under the shared AI rate limits."""
    limit = get_daily_ai_limit()
    day = utc_day_str()
    used_redis, redis_count = _acquire_ai_quota(redis_client, user.id, day, limit)
    if not used_redis:
        used_db = await run_in_threadpool(_ai_used_today, db, user.id, day)
        if used_db >= limit:
            raise HTTPException(status_code=429, detail="Daily AI request quota exceeded (ФТ-8.3).")
        redis_count = used_db + 1

    result = await explain_mistake_async(
        track_id=body.track_id,
        step_type=body.step_type,
        prompt_text=body.prompt,
        user_answer=body.user_answer,
        correct_answer=body.correct_answer,
        locale=body.locale,
        gemini_client=gemini_client,
    )
    if _is_fallback_result(result):
        current_used = _release_ai_quota(redis_client, user.id, day) if used_redis else (redis_count - 1)
    else:
        await run_in_threadpool(_record_ai_usage, db, user.id, "EXPLAIN_MISTAKE", day)
        current_used = redis_count

    result["remaining_daily_quota"] = max(0, limit - current_used)
    result["track_id"] = body.track_id
    result["step_type"] = body.step_type
    return result
