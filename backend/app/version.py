from __future__ import annotations

import json
from pathlib import Path
from typing import Any, Dict

APP_VERSION = "3.2.2"
APP_VERSION_CODE = 322

_OTA_LATEST_PATH = Path(__file__).resolve().parents[2] / "ota" / "latest.json"

_FALLBACK_OTA_DEFAULTS: Dict[str, Any] = {
    "latest_version_code": APP_VERSION_CODE,
    "latest_version_name": APP_VERSION,
    "min_supported_version_code": 320,
    "force_update": False,
    "apk_url": "https://github.com/tuychievmt/techenglish/releases/download/v3.2.2/app-standalone-release.apk",
    "apk_sha256": "",
    "changelog_ru": "• Исправлены навигация, вкладка «Ментор» и переходы без наложения экранов\n• Прогрев сервера перед Google/GitHub OAuth (защита от 502)\n• Обновлены «Путь», «Словарь» и все 8 режимов «Арены» в релизе",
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
