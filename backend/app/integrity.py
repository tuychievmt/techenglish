from __future__ import annotations

import hmac
import json
import logging
import os
import secrets
import threading
import time
from dataclasses import dataclass
from typing import Any, Callable, Dict, List, Optional, Protocol, Set

import httpx

from app.config import is_prod_env
from app.redis_client import get_redis_client

logger = logging.getLogger("techenglish.integrity")

DEFAULT_PACKAGE_NAME = "com.techenglish.app"
DEFAULT_MAX_TOKEN_AGE_MS = 5 * 60 * 1000
VALID_DEVICE_VERDICTS = {"MEETS_DEVICE_INTEGRITY", "MEETS_STRONG_INTEGRITY"}
PLAY_INTEGRITY_SCOPE = "https://www.googleapis.com/auth/playintegrity"
INTEGRITY_NONCE_TTL_SECONDS = 300

_MEMORY_NONCES: Dict[str, float] = {}
_MEMORY_NONCE_LOCK = threading.Lock()


def issue_integrity_nonce(
    user_id: str,
    redis_client: Optional[Any] = None,
    ttl_seconds: int = INTEGRITY_NONCE_TTL_SECONDS,
) -> str:
    """Issues a single-use server Play Integrity nonce stored in Redis (5-min TTL)."""
    nonce = secrets.token_urlsafe(32)
    key = f"integrity_nonce:{user_id}:{nonce}"
    ttl = max(1, int(ttl_seconds))
    try:
        client = redis_client if redis_client is not None else get_redis_client()
        client.set(key, "1", ex=ttl)
        return nonce
    except Exception as exc:
        logger.error("Failed to store Play Integrity nonce in Redis: %s", exc)
        if is_prod_env():
            raise RuntimeError("Integrity nonce store unavailable") from exc

    with _MEMORY_NONCE_LOCK:
        now = time.monotonic()
        expired = [k for k, exp in _MEMORY_NONCES.items() if exp <= now]
        for k in expired:
            _MEMORY_NONCES.pop(k, None)
        _MEMORY_NONCES[key] = now + ttl
    return nonce


def consume_integrity_nonce(
    user_id: str,
    nonce: Optional[str],
    redis_client: Optional[Any] = None,
) -> bool:
    """Atomically consumes a single-use server Play Integrity nonce."""
    if not nonce or not nonce.strip():
        return False
    key = f"integrity_nonce:{user_id}:{nonce.strip()}"
    try:
        client = redis_client if redis_client is not None else get_redis_client()
        if hasattr(client, "getdel"):
            val = client.getdel(key)
        else:
            pipe = client.pipeline()
            pipe.get(key)
            pipe.delete(key)
            val, _ = pipe.execute()
        if val is not None:
            return True
    except Exception as exc:
        logger.error("Failed to consume Play Integrity nonce from Redis: %s", exc)
        if is_prod_env():
            raise RuntimeError("Integrity nonce store unavailable") from exc

    if not is_prod_env():
        with _MEMORY_NONCE_LOCK:
            exp = _MEMORY_NONCES.pop(key, None)
            if exp is not None and time.monotonic() <= exp:
                return True
    return False


@dataclass(frozen=True)
class IntegrityVerificationResult:
    is_valid: bool
    reason: str
    app_recognition: Optional[str] = None
    device_recognition: Optional[List[str]] = None


class ClientIntegrityVerifier(Protocol):
    is_fake: bool

    def verify(
        self,
        token: Optional[str],
        expected_nonce: Optional[str] = None,
    ) -> IntegrityVerificationResult: ...


def evaluate_play_integrity_verdict(
    payload: Dict[str, Any],
    expected_package_name: str,
    allowed_cert_digests: Set[str],
    expected_nonce: Optional[str] = None,
    now_ms: Optional[int] = None,
    max_age_ms: int = DEFAULT_MAX_TOKEN_AGE_MS,
) -> IntegrityVerificationResult:
    """
    Validates a decoded Google Play Integrity API tokenPayloadExternal verdict:
    - requestDetails: package name, freshness timestamp, and optional nonce
    - appIntegrity: PLAY_RECOGNIZED, matching package, matching signing certificate SHA-256 digest
    - deviceIntegrity: MEETS_DEVICE_INTEGRITY or MEETS_STRONG_INTEGRITY
    - accountDetails: rejects UNLICENSED
    """
    ext = payload.get("tokenPayloadExternal") if isinstance(payload, dict) else None
    if not isinstance(ext, dict):
        return IntegrityVerificationResult(is_valid=False, reason="missing_token_payload_external")

    req = ext.get("requestDetails") or {}
    app_int = ext.get("appIntegrity") or {}
    dev_int = ext.get("deviceIntegrity") or {}
    acct = ext.get("accountDetails") or {}

    req_pkg = str(req.get("requestPackageName") or "")
    if req_pkg != expected_package_name:
        return IntegrityVerificationResult(is_valid=False, reason=f"package_mismatch:{req_pkg}")

    try:
        ts_ms = int(req.get("timestampMillis", 0))
    except (TypeError, ValueError):
        return IntegrityVerificationResult(is_valid=False, reason="invalid_timestamp")
    current_ms = now_ms if now_ms is not None else int(time.time() * 1000)
    if ts_ms <= 0 or abs(current_ms - ts_ms) > max_age_ms:
        return IntegrityVerificationResult(is_valid=False, reason="token_expired_or_clock_skew")

    if expected_nonce is not None:
        actual_nonce = str(req.get("nonce") or "")
        if not actual_nonce or not hmac.compare_digest(actual_nonce, expected_nonce):
            return IntegrityVerificationResult(is_valid=False, reason="nonce_mismatch")

    app_verdict = str(app_int.get("appRecognitionVerdict") or "")
    app_pkg = str(app_int.get("packageName") or "")
    if app_verdict != "PLAY_RECOGNIZED":
        return IntegrityVerificationResult(
            is_valid=False,
            reason=f"app_not_play_recognized:{app_verdict}",
            app_recognition=app_verdict,
        )
    if app_pkg != expected_package_name:
        return IntegrityVerificationResult(
            is_valid=False,
            reason=f"app_package_mismatch:{app_pkg}",
            app_recognition=app_verdict,
        )

    certs = {str(c).strip() for c in (app_int.get("certificateSha256Digest") or []) if str(c).strip()}
    if not allowed_cert_digests or not (certs & allowed_cert_digests):
        return IntegrityVerificationResult(
            is_valid=False,
            reason="certificate_digest_mismatch",
            app_recognition=app_verdict,
        )

    dev_verdicts = [str(v) for v in (dev_int.get("deviceRecognitionVerdict") or [])]
    if not (set(dev_verdicts) & VALID_DEVICE_VERDICTS):
        return IntegrityVerificationResult(
            is_valid=False,
            reason="device_integrity_failed",
            app_recognition=app_verdict,
            device_recognition=dev_verdicts,
        )

    licensing = str(acct.get("appLicensingVerdict") or "")
    if licensing == "UNLICENSED":
        return IntegrityVerificationResult(
            is_valid=False,
            reason="app_unlicensed",
            app_recognition=app_verdict,
            device_recognition=dev_verdicts,
        )

    return IntegrityVerificationResult(
        is_valid=True,
        reason="ok",
        app_recognition=app_verdict,
        device_recognition=dev_verdicts,
    )


class GooglePlayIntegrityVerifier:
    """
    Production Play Integrity API server verifier (SP1-11 / R3 / BUG-07).
    Decodes client integrityToken via Google Play Integrity API:
      POST https://playintegrity.googleapis.com/v1/{package_name}:decodeIntegrityToken
    """

    is_fake: bool = False

    def __init__(
        self,
        package_name: str = DEFAULT_PACKAGE_NAME,
        allowed_cert_digests: Optional[Set[str]] = None,
        api_access_token: str = "",
        service_account_json: str = "",
        timeout_seconds: float = 8.0,
        decode_fn: Optional[Callable[[str], Dict[str, Any]]] = None,
    ) -> None:
        self.package_name = package_name
        self.allowed_cert_digests = set(allowed_cert_digests or set())
        self.api_access_token = api_access_token
        self.service_account_json = service_account_json.strip()
        self.timeout_seconds = timeout_seconds
        self._decode_fn = decode_fn
        self._credentials: Any = None
        self._credentials_lock = threading.Lock()

    def _load_service_account_credentials(self) -> Any:
        try:
            from google.oauth2 import service_account
        except ImportError as exc:
            raise RuntimeError(
                "google-auth is required when PLAY_INTEGRITY_SERVICE_ACCOUNT_JSON is configured"
            ) from exc

        raw = self.service_account_json.strip()
        if raw.startswith("{"):
            info = json.loads(raw)
            return service_account.Credentials.from_service_account_info(
                info,
                scopes=[PLAY_INTEGRITY_SCOPE],
            )
        return service_account.Credentials.from_service_account_file(
            raw,
            scopes=[PLAY_INTEGRITY_SCOPE],
        )

    def _get_access_token(self) -> str:
        if self.service_account_json:
            try:
                from google.auth.transport.requests import Request as GoogleAuthRequest
            except ImportError as exc:
                raise RuntimeError(
                    "google-auth is required when PLAY_INTEGRITY_SERVICE_ACCOUNT_JSON is configured"
                ) from exc
            with self._credentials_lock:
                if self._credentials is None:
                    self._credentials = self._load_service_account_credentials()
                if not getattr(self._credentials, "valid", False) or not getattr(self._credentials, "token", None):
                    self._credentials.refresh(GoogleAuthRequest())
                token = getattr(self._credentials, "token", None)
                if not token:
                    raise RuntimeError("Failed to obtain Play Integrity OAuth2 token from service account")
                return str(token)
        if self.api_access_token:
            return self.api_access_token
        raise RuntimeError("Play Integrity API credentials are not configured")

    def _decode_via_google_api(self, integrity_token: str) -> Dict[str, Any]:
        access_token = self._get_access_token()
        url = f"https://playintegrity.googleapis.com/v1/{self.package_name}:decodeIntegrityToken"
        with httpx.Client(timeout=self.timeout_seconds) as client:
            resp = client.post(
                url,
                headers={
                    "Authorization": f"Bearer {access_token}",
                    "Content-Type": "application/json",
                },
                json={"integrityToken": integrity_token},
            )
            resp.raise_for_status()
            return resp.json()

    def verify(
        self,
        token: Optional[str],
        expected_nonce: Optional[str] = None,
    ) -> IntegrityVerificationResult:
        if not token or not token.strip():
            return IntegrityVerificationResult(is_valid=False, reason="missing_integrity_token")
        try:
            decoded = (
                self._decode_fn(token.strip())
                if self._decode_fn is not None
                else self._decode_via_google_api(token.strip())
            )
        except Exception as exc:
            logger.warning("Play Integrity decode failed: %s", exc)
            return IntegrityVerificationResult(is_valid=False, reason="decode_failed")

        return evaluate_play_integrity_verdict(
            payload=decoded,
            expected_package_name=self.package_name,
            allowed_cert_digests=self.allowed_cert_digests,
            expected_nonce=expected_nonce,
        )


class DevAttestationStub:
    """Dev/test stub verifier accepted ONLY when ENV!=prod and PLAY_INTEGRITY_STRICT=false."""

    is_fake: bool = True

    def verify(
        self,
        token: Optional[str],
        expected_nonce: Optional[str] = None,
    ) -> IntegrityVerificationResult:
        if is_prod_env():
            return IntegrityVerificationResult(is_valid=False, reason="fake_verifier_forbidden_in_prod")
        return IntegrityVerificationResult(is_valid=True, reason="dev_stub_ok")


def _parse_cert_digests_env() -> Set[str]:
    raw = os.getenv("PLAY_INTEGRITY_CERT_SHA256_DIGESTS", "").strip()
    return {item.strip() for item in raw.split(",") if item.strip()}


def is_play_integrity_strict() -> bool:
    return os.getenv("PLAY_INTEGRITY_STRICT", "false").strip().lower() == "true"


def get_integrity_verifier() -> ClientIntegrityVerifier:
    if is_prod_env() or is_play_integrity_strict():
        return GooglePlayIntegrityVerifier(
            package_name=os.getenv("PLAY_INTEGRITY_PACKAGE_NAME", DEFAULT_PACKAGE_NAME).strip() or DEFAULT_PACKAGE_NAME,
            allowed_cert_digests=_parse_cert_digests_env(),
            api_access_token=os.getenv("PLAY_INTEGRITY_API_ACCESS_TOKEN", "").strip(),
            service_account_json=os.getenv("PLAY_INTEGRITY_SERVICE_ACCOUNT_JSON", "").strip(),
        )
    return DevAttestationStub()
