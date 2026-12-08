from __future__ import annotations

import json
from pathlib import Path
from typing import Any, Dict

APP_VERSION = "3.2.1"
APP_VERSION_CODE = 321

_OTA_LATEST_PATH = Path(__file__).resolve().parents[2] / "ota" / "latest.json"

_FALLBACK_OTA_DEFAULTS: Dict[str, Any] = {
    "latest_version_code": APP_VERSION_CODE,
    "latest_version_name": APP_VERSION,
    "min_supported_version_code": 320,
    "force_update": False,
    "apk_url": "https://github.com/tuychievmt/techenglish/releases/latest/download/app-standalone-release.apk",
    "apk_sha256": "",
    "changelog_ru": "• Обновлённый интерфейс Liquid Glass iOS + Tactile EdTech\n• 5 вкладок навигации, улучшенный SM-2 урок и AI Ментор\n• Усилена безопасность, стабильность синка и WebSocket",
}


def load_ota_latest_defaults() -> Dict[str, Any]:
    """Loads release metadata defaults from ../../ota/latest.json when present."""
    defaults = dict(_FALLBACK_OTA_DEFAULTS)
    try:
        if _OTA_LATEST_PATH.is_file():
            raw = json.loads(_OTA_LATEST_PATH.read_text(encoding="utf-8"))
            if isinstance(raw, dict):
                defaults.update(raw)
    except (OSError, ValueError):
        pass
    return defaults
