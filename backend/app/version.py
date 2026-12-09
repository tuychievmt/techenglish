from __future__ import annotations

import json
import os
import re
from pathlib import Path
from typing import Any, Dict, Optional, Tuple

APP_VERSION = "4.0.0"
APP_VERSION_CODE = 400
# SHA-256 of the standalone APK for APP_VERSION. Render builds the Docker image from `backend/`
# only, so the repo-root `ota/latest.json` is NOT in the container: this constant is the
# fallback that keeps `/v1/app/version` returning a non-empty `apk_sha256` there.
# Keep it equal to ota/latest.json on every release (tests/test_v4_backend_phase6.py checks it).
APP_APK_SHA256 = "edab0167f710b59c9b77960c9d5f1a259019ac456c7f95513af5dc69ac726849"

SHA256_HEX_RE = re.compile(r"^[0-9a-f]{64}$")

_REPO_OTA_LATEST_PATH = Path(__file__).resolve().parents[2] / "ota" / "latest.json"
# Backwards-compatible alias.
_OTA_LATEST_PATH = _REPO_OTA_LATEST_PATH

_FALLBACK_OTA_DEFAULTS: Dict[str, Any] = {
    "latest_version_code": APP_VERSION_CODE,
    "latest_version_name": APP_VERSION,
    "min_supported_version_code": 320,
    "force_update": False,
    "apk_url": "https://github.com/tuychievmt/techenglish/releases/download/v4.0.0/app-standalone-release.apk",
    "apk_sha256": APP_APK_SHA256,
    "changelog_ru": "• Новый дизайн Flat Tactile 4.0: единые кнопки, карточки и озвучка на всех экранах\n• Уроки из 6 шагов и 5 IT-треков на «Пути»\n• Вход только через Google/GitHub, без паролей\n• Обновлённый AI Ментор: быстрее ответы и понятные AI-заряды\n• Единый SM-2 с разными интервалами для «Трудно», «Хорошо» и «Легко»",
}


def _ota_latest_path() -> Path:
    override = os.getenv("OTA_LATEST_JSON_PATH", "").strip()
    return Path(override) if override else _REPO_OTA_LATEST_PATH


def _read_ota_latest_json() -> Optional[Dict[str, Any]]:
    path = _ota_latest_path()
    try:
        if path.is_file():
            raw = json.loads(path.read_text(encoding="utf-8"))
            if isinstance(raw, dict):
                return raw
    except (OSError, ValueError):
        pass
    return None


def load_ota_latest_defaults() -> Dict[str, Any]:
    """Release metadata defaults: ota/latest.json when present, else the constants above.

    Blank values in ota/latest.json never overwrite a non-blank fallback.
    """
    defaults = dict(_FALLBACK_OTA_DEFAULTS)
    raw = _read_ota_latest_json()
    if raw:
        for key, value in raw.items():
            if isinstance(value, str) and not value.strip() and str(defaults.get(key, "")).strip():
                continue
            defaults[key] = value
    return defaults


def resolve_apk_sha256() -> Tuple[str, str]:
    """Returns (apk_sha256, source) with priority ENV > ota/latest.json > app/version.py.

    A blank LATEST_APK_SHA256 (e.g. an empty Render env var) is treated as unset.
    """
    env_value = os.getenv("LATEST_APK_SHA256", "").strip().lower()
    if env_value:
        return env_value, "env"
    raw = _read_ota_latest_json()
    if raw:
        ota_value = str(raw.get("apk_sha256", "") or "").strip().lower()
        if ota_value:
            return ota_value, "ota_latest_json"
    return APP_APK_SHA256.strip().lower(), "version_py"
