FROM python:3.12-slim

WORKDIR /app

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY alembic.ini ./
COPY alembic ./alembic
COPY app ./app

# Render builds from `backend/` (Root Directory), so the repo-root ota/latest.json is not in the
# image. /v1/app/version then falls back to APP_APK_SHA256 in app/version.py: fail the build
# if that fallback is not a valid SHA-256, instead of shipping an empty apk_sha256.
RUN python -c "from app.version import SHA256_HEX_RE, resolve_apk_sha256; sha, src = resolve_apk_sha256(); assert SHA256_HEX_RE.match(sha), f'invalid apk_sha256 from {src}'; print(f'apk_sha256 ({src}): {sha}')"

RUN useradd --create-home --uid 10001 appuser && chown -R 10001:10001 /app
USER 10001

EXPOSE 8000

CMD ["sh", "-c", "alembic upgrade head && exec uvicorn app.main:app --host 0.0.0.0 --port ${PORT:-8000} --workers ${UVICORN_WORKERS:-2} --proxy-headers --forwarded-allow-ips=\"${FORWARDED_ALLOW_IPS:-127.0.0.1}\" --limit-concurrency 64"]
