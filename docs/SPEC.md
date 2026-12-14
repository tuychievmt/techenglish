# SPEC.md — TechEnglish v4.0 → Платформа v5 (Strict Grounding ≥80% · Mobile + Desktop + Web)

## 1. Архитектура и стек (Гибрид Варианта A · 8.5/10)
- **Единое ядро:** Pure Kotlin KMP (`:core-engine`) → Android/iOS, Desktop JVM, KMP-JS для Web.
- **Клиенты:** Compose Multiplatform (Mobile + Desktop) + Тонкий React/Next.js (Web: SEO, KaTeX, Pyodide, Monaco).
- **Бэкенд и пайплайн:** Python (Marker/MinerU → Extractor → Wrapper → Task Factory → Critic/Validator), FastAPI + PostgreSQL + Redis + Cloudflare R2.
- **Синхронизация:** Event Sourcing / Append-only Review Log (без перезаписи D/S).
- **Git-изоляция:** `v4.0.0-frozen` неприкосновенна; разработка в `exp/v5-core` + `.v5demo` (TechEnglish Lab).

## 2. Математическое ядро и 6 исправленных багов
- **Иерархия:** Курс → Раздел (+Босс) → Модуль (**5 атомов**) → Атом (20% текста / 80% действия).
- **Формула:** `M = 0.2*S1 + 0.4*S2 + 0.4*S3 >= 80%`, Hard Gate `S3 >= 60%`, `PARKED <= 20%` (1 из 5 атомов). M считается только по непаркованным атомам; PARKED-атом уходит в очередь долгов.
- **Mastery Loop + Confusion Tracker:** A(1.0) → пара путаницы → B(0.5) → Буфер 2–3 задачи → C(1.0) → FSRS-5.
- **Circuit Breaker:** 1. Тильт (<2–4с) → 2. Рельсы → 3. Пререквизит → 4. AI-ментор (после 3-й ош. + офлайн-фолбэк) → 5. PARKED.
- **Code Sandbox:** Pyodide WASM (Web/Desktop), Parsons/Cloze (Mobile), Judge0/Piston VPS (C++/Java/Олимпиады). Декларативный JSON-DSL без `eval()`.

## 3. Roadmap (Этапы 0 → 5)
- **Этап 0 · Фундамент и защита v4.0 (1 нед.)** [CLI]: Тег v4.0.0-frozen + ветка exp/v5-core. Единая схема cartridge_schema.json (6 сущностей + A/B/C + provenance) + Python-валидатор (DAG, лицензии, 5 атомов/модуль). Ветка v4.0 не тронута.
- **Этап 1 · Единое ядро :core-engine (3–4 нед.)** [KMP JVM+JS]: Pure Kotlin KMP: SkillGraph, FSRS-5, формула M≥80% + S₃≥60%, Mastery Loop, 5-ступенчатый Circuit Breaker, Confusion Tracker, Event-log синка. Тесты ≥90% + 30-дневная симуляция.
- **Этап 2 · Тест анти-хардкода: TechEnglish + Python (2–3 нед.)** [Android + Desktop]: Картридж №1 (TechEnglish) + Картридж №2 (3 главы Python через Strict Grounding + DSL) на Android (.v5demo) + Desktop. Python подключается с 0 правок ядра + «правило 3 дней».
- **Этап 3 · Web-клиент + Event-Sync + Веб/SQL (3–4 нед.)** [Web]: Тонкий React/Next.js на KMP-JS ядре + Pyodide в браузере + Event-sync между телефоном, ПК и Web + кейс Веб/SQL/Алгоритмы.
- **Этап 4 · Абитуриенты 9–11: ММТ и Олимпиады (4–6 нед.)** [iOS + All]: 2–3 экзаменационных предмета (силлабус + OpenStax + методист), спринты с таймером, SVG/KaTeX формулы, Judge0 для олимпиадного кода + iOS.
- **Этап 5 · Школа 5–8 классы: Детский контур <16** [All]: Базовые предметы 5–8, приключенческая обёртка, жёсткий фильтр <16 (Google Play Families / Apple Kids) и экран отчёта для родителей.
