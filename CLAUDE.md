# TechEnglish v5 — правила для Claude Code

Ты работаешь по этапам. Человек не объясняет задачи — они уже записаны.

1. На любую команду `/next`, «Далее», «Продолжай», «Дальше» выполняй алгоритм из `workflow/PROTOCOL.md`, раздел 2.
2. Где мы сейчас — `workflow/STATE.md`. Что делать — раздел текущего этапа в `workflow/STAGES.md`.
3. Ты — агент «Claude Code». Этапы с «Агент: Google Antigravity» не выполняешь: отвечай шаблоном «Не мой этап».
4. За один ответ — один этап (или одна партия). После него — шаблон из PROTOCOL.md, раздел 3, и стоп.
5. Отвечай человеку на русском. Коммить в конце каждого этапа, это разрешено человеком заранее (сообщение коммита `SNN: <название>`).
6. Твоя зона: `schema/`, `core-engine/`, `pipeline/`, `server/` (бэкенд v5), `sandbox/`, `glossary/`, `sources_md/`, `cartridges/`, `docs/`. UI-папки (`apps/*/ui`, `apps/web`, `design/`) только читаешь, если этап не говорит иначе.
7. `backend/` — это работающий бэкенд v4 (синк, AI-прокси, соцфункции): только чтение. Новый серверный код v5 пишется в `server/` (решение V5-DEC-04).
8. Никогда: менять тег `v4.0.0-frozen` и ветку `v4/tactile-core`, изменять `tech_english.db`, удалять или менять PDF в `sources/` и на рабочем столе, использовать `eval()`/`exec()` в шаблонах задач.

---

<!-- Ниже — прежнее содержимое CLAUDE.md репозитория (v4), сохранено без изменений. -->

# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

TechEnglish is an Android app that teaches technical English to developers. The UI and explanations are mostly in Russian, and Tajik localization sits behind a flag. The app works offline first. A FastAPI backend adds optional cloud features: sync, social, community, AI proxy and realtime.

The original spec is `Техническая_спецификация_исправленная.md`. The v3 spec is `docs/techenglish_v3_2_final.md`. Architectural decisions are logged as `DEC-NN` in `docs/DECISIONS.md`: check it before you change SM-2, XP/streak rules, the network stack or the backend stack.

## Commands

### Android (JDK 17)
```bash
./gradlew :domain:test                                  # pure-Kotlin domain tests
./gradlew :domain:test --tests "*Sm2EngineTest"         # single test class
./gradlew :domain:jacocoTestCoverageVerification        # CI gate: LINE coverage >= 90% on :domain
./gradlew :app:testDebugUnitTest                        # alias for testPadDebugUnitTest (Robolectric)
./gradlew :app:testPadDebugUnitTest --tests "*Sp206NavigationAndHubTest"
./gradlew :app:assembleStandaloneRelease                # sideload APK (DB bundled in assets)
./gradlew :app:bundlePadRelease                         # Play bundle with :content_pack asset pack
```
CI (`.github/workflows/ci.yml`) runs `:domain:test` with the JaCoCo ≥ 90% gate, then `:app:testDebugUnitTest`.

### Backend (`backend/`, Python 3.12)
```bash
cd backend
pip install -r requirements-dev.txt
pytest -v                                   # defaults to SQLite; fakeredis/moto mock Redis/S3
pytest tests/test_sp1_02_rbac.py::test_name # single test
alembic upgrade head                        # migrations (CI runs on PostgreSQL 16)
docker compose up                           # postgres + redis + minio + api on :8000
```
CI sets `ENV=test`, `DATABASE_URL` (Postgres), `REDIS_URL`, `JWT_SECRET` (≥32 chars), `PLAY_INTEGRITY_STRICT=false`. When `ENV` is `prod` or `staging`, `config.py` refuses weak default JWT secrets.

### Seed database
```bash
python3 scripts/build_seed_db.py   # -> content_pack/src/main/assets/databases/tech_english.db (gitignored)
```
The script reads the Room schema JSON it is pointed at (`SCHEMA_PATH`, currently `6.json`). It copies that schema's DDL, indexes and `identityHash` exactly, so the prebuilt DB passes Room's validation. If you change a Room entity, bump the DB version, add a `MIGRATION_N_N+1`, let KSP export the new `app/schemas/.../N.json`, point `SCHEMA_PATH` at it and rebuild the DB. Content comes from `scripts/seed_data/*.py` and the academic vocabulary pipeline in `tools/vocabulary_import/` (`corpus_builder`, `vocabulary_validator`).

## Architecture

### Gradle modules
- **`:domain`**: plain Kotlin JVM, with no Android dependencies, enforced at compile time. It holds the models, repository interfaces, `Sm2Engine` and the use cases. Tests use `FakeRepositories.kt`. Coverage must stay ≥ 90%, so add tests with any new domain logic.
- **`:app`**: Android with Compose (Material 3), Hilt, Room, DataStore, WorkManager, Media3, Glance widget and Ktor Client. The dependency flow is Clean Architecture + MVVM/UDF: `feature/*` (Screens + ViewModels exposing immutable `UiState` StateFlows) → domain use cases → `data/repository/RepositoryImpls.kt` (which implements the domain interfaces) → `core/database` DAOs. Mappers live in `data/mapper/EntityMappers.kt`, and Hilt wiring in `di/AppModules.kt`.
- **`:content_pack`**: a Play Asset Delivery install-time pack that contains only the seed `tech_english.db`.

### Distribution flavors
- **`pad`**: the DB arrives through the asset pack.
- **`standalone`**: the DB is bundled directly in the app's assets.

`app/build.gradle.kts` leaves out `assetPacks` when only Standalone tasks are requested. `debug` and `test` source sets also pull in `content_pack/src/main/assets`, so you need to build the seed DB before running the Room tests locally. `DatabaseBootstrapManager` unpacks the DB off the main thread on first run.

### Feature naming
Features from the early specs are named by domain: `academic`, `programming`, `documentation`, `scenarios`, `listening`, `home`, `profile`. Later features are grouped by delivery stage:
- `stage2`: offline extras such as Time Attack, Debug the Log and Pronunciation.
- `stage3`: cloud account, sync, leaderboards and friends.
- `stage4a`: community comments and decks.
- `stage4b`: AI mentor, squads and crowdsourcing.
- `stage4c`: WebSocket rooms, PvP and peer-review voice.

Domain models, use cases, DAOs and entities use the same `StageN` file names. Tests are named after sprint or requirement IDs (`Sp203…`, `Gap04…`, `Rel07…`), which trace back to `docs/REQUIREMENTS_TRACEABILITY.md` and the sprint reports in `docs/`.

### Source-scanning tests
Several `:app` tests read source files, Gradle files or the manifest as text and assert on structure, so refactors can break them. One example is `architecture/Sp203ComposeStructureTest`:
- Files under `feature/` and `core/designsystem/` must stay ≤ 900 lines.
- Files under `feature/stage2`, `feature/stage3`, `feature/academic`, `feature/programming` and `core/designsystem` must stay ≤ 450 lines. `*ViewModel(s).kt` and `Theme.kt` are exempt.
- Key UiState classes must be `@Immutable` and use `ImmutableList`.

When a test fails after a rename or split, read the test before changing the code.

### Network, sync and security
- Ktor Client is the only HTTP/WebSocket stack: no Retrofit and no Supabase (DEC-09).
- `TechEnglishApiClient` handles auth refresh.
- `CloudSyncEngine` pushes a Room `sync_queue` outbox to the backend `/v1/sync` endpoint.
- Tokens are stored in `AndroidKeystoreTokenStore` (AES-GCM + DataStore).
- The client never holds AI API keys: AI goes through the backend `ai_proxy.py`.
- The `BuildConfig` fields `API_BASE_URL`, `OTA_MANIFEST_FALLBACK_URL`, `SENTRY_DSN`, `CRASH_REPORTING_ENABLED` and `TAJIK_UI_LOCALIZATION_ENABLED` come from Gradle properties or environment variables.
- Release signing reads `KEYSTORE_*` environment variables or `keystore/keystore.properties`, which is gitignored.

### Backend
FastAPI app factory in `backend/app/main.py`:
- `create_app()` registers the routers under `app/routers/` (auth, sync, social, community, ai, squads, crowdsource, realtime, peer_review, profile_moderation).
- Business logic lives in `app/services/` (sync_service, realtime_broker over Redis, push_gateway/FCM).
- Server-side checks are in `anti_cheat.py` and `integrity.py` (Play Integrity).
- `voice_storage.py` stores voice clips in S3/MinIO with a 30-day TTL.
- Tables use SQLAlchemy 2.0 models (`models.py`) with Alembic migrations in `alembic/versions/`. A schema change needs a new numbered migration, and `test_alembic_migrations.py` checks it.

### Releases and OTA
- Version numbers live in `app/build.gradle.kts`: `versionCode` (e.g. 320) and `versionName` (e.g. 3.2.0).
- `ota/latest.json` is the update manifest that `AppUpdateGateManager` reads (from the raw GitHub URL as fallback). It holds the version, `min_supported_version_code`/`force_update` for the force-update gate, and the standalone APK URL with its SHA-256. Update it with each release.
- `docs/index.html`, `privacy.html` and `terms.html` are the GitHub Pages site needed for Google OAuth.

## Safety and build rules
- Never read or modify `.env`, `*.jks`, `keystore/keystore.properties`, or any secrets/keys.
- Run Android unit tests with: `./gradlew testDebugUnitTest`
- Stack: Android (Kotlin, Jetpack Compose, Room, Ktor) + Backend (Python FastAPI on Render, Redis, Cloudflare R2).
