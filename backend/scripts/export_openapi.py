from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

BACKEND_DIR = Path(__file__).resolve().parent.parent
if str(BACKEND_DIR) not in sys.path:
    sys.path.insert(0, str(BACKEND_DIR))

from app.main import app  # noqa: E402


def main() -> int:
    parser = argparse.ArgumentParser(description="Export TechEnglish FastAPI OpenAPI schema JSON.")
    parser.add_argument(
        "-o",
        "--output",
        default="",
        help="Optional file path to write the OpenAPI JSON schema (prints to stdout when omitted).",
    )
    args = parser.parse_args()

    schema = app.openapi()
    payload = json.dumps(schema, ensure_ascii=False, indent=2, sort_keys=True)

    if args.output:
        out_path = Path(args.output)
        out_path.parent.mkdir(parents=True, exist_ok=True)
        out_path.write_text(payload + "\n", encoding="utf-8")
        print(f"Exported OpenAPI schema ({len(schema.get('paths', {}))} paths) to {out_path}")
    else:
        print(payload)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
