# TechEnglish 4.0.0 — Мастер-план, дизайн-контракт и промпты для ИИ-агентов

Единая инструкция для перевода **TechEnglish** с версии `3.2.2` (коммит `7309061`) на архитектуру **4.0.0 (Flat Tactile Core)** с петлёй обучения в логике Duolingo. Раздел 1 сохраняется в репозитории как `docs/TECHENGLISH_4_0_SPEC.md`, чтобы оба агента (**Claude Code** и **Google Antigravity**) опирались на один контракт и не конфликтовали.

---

## 1. Дизайн-контракт и архитектура 4.0.0 (`docs/TECHENGLISH_4_0_SPEC.md`)

### Жёсткие запреты (удаляется полностью)
* Никаких `Modifier.blur`, `LiquidGlassComponents`, `AmbientTopGlow`, полупрозрачных карточек и прозрачных экранов в `NavHost`.
* Никакой плавающей нижней капсулы (`FloatingCapsuleNavDock`) — только полноширинный плоский `TechBottomBar` с фиксированной высотой и верхней границей `2.dp`.
* Никакой кривой Безье на `Canvas` на экране «Путь» — узлы выстраиваются чистой синусоидой (`offsetX`).
* Никаких дублирующих Bento-плиток разделов на главном экране и никакого принудительного OAuth до первого урока.

### Визуальные токены (Flat Tactile Dark — тема по умолчанию)
| Токен | HEX | Применение |
|---|---|---|
| `BgCanvas` | `#131F24` | Непрозрачный фон всех экранов |
| `SurfaceCard` | `#1F2F37` | Карточки, плитки вариантов, шторки |
| `BorderSubtle` | `#37464F` | Рамки `2.dp` у карточек, инпутов и неактивных плиток |
| `TextPrimary` | `#FFFFFF` | Заголовки, текст заданий, активные подписи |
| `TextSecondary` | `#AFAFAF` | Подзаголовки, метаданные, неактивные табы |
| `PrimaryGreen` / `Lip` | `#58CC02` / `#46A302` | Главная 3D-кнопка действия, верный ответ, активный юнит |
| `AccentBlue` / `Lip` | `#1CB0F6` / `#1899D6` | Выбор плитки, ссылки, трек, озвучка |
| `AccentPurple` / `Lip` | `#CE82FF` / `#A560E8` | AI-ментор, модуль System Design, босс-уровни |
| `AccentGold` / `Lip` | `#FFC800` / `#E5A000` | Стрик, сундуки, комбо `5 ПОДРЯД`, лиги |
| `DangerRed` / `Lip` | `#FF4B4B` / `#EA2B2B` | Ошибка ответа, сброс, предупреждения |

**Правило 3D-тактильности:** каждая интерактивная кнопка и плитка имеет нижнюю «губу» (`4.dp` цвета `Lip`), при нажатии (`isPressed`) верхний слой смещается вниз на `4.dp` — без теней, свечений и градиентов. Светлая тема и 5 IDE-тем из `3.2.2` сохраняются как опциональные пресеты в настройках поверх тех же плоских компонентов.

### Информационная архитектура (5 вкладок)
1. **Путь (`path`)** — главный экран: верхняя утилитарная панель (`Трек ▾` | `XP` | `🔥 Стрик` | `⚡ AI-заряды`), липкая цветная плашка текущего модуля с кнопкой **«Шпаргалка модуля»**, вертикальная синусоида узлов (урок → практика SM-2 → сундук → дебаг-босс → «Перейти сюда?»).
2. **Справочник (`reference`)** — 3 чистых сегмента без лишних баннеров: `Словарь (20k+)` | `19 Языков` | `Документация`.
3. **Арена (`arena`)** — сверху 3 дневных квеста с полосками прогресса и сундуками, ниже компактный список режимов: Лиги, PvP 1v1, Тематические комнаты, Peer Review, Отряды, Друзья, Колоды, Краудсорсинг PR.
4. **Ментор (`mentor`)** — AI-чат с Senior-разработчиком + приём контекста ошибки прямо из урока (*«Объяснить ошибку»*).
5. **Профиль (`profile`)** — аватар, `@username`, активные треки, календарь стрика, статистика, друзья, темы/язык (`RU`/`TG`), облачный аккаунт и синк.

### Единый движок урока (`LessonRunner`)
Каждый узел на «Пути» запускает один 2-минутный урок из **8–10 шагов**, собранных из офлайн-БД (`tech_english.db`) с приоритетом карточек SM-2. Поддерживаются **6 типов шагов**:
1. `SelectMeaning` — термин/фраза + озвучка → 4 тактильные плитки выбора перевода.
2. `BuildPhrase` — сборка технической фразы или строки кода из банка плиток (`WordBank`).
3. `MatchPairs` — 2 колонки по 4–5 элементов (EN ↔ RU/код), пары подсвечиваются и гаснут при совпадении.
4. `DebugSnippet` — короткий фрагмент кода/лога с ошибкой → выбор верного исправления.
5. `ListenOrSpeak` — аудирование или произношение термина с обязательной кнопкой *«Не могу говорить сейчас»* (пропуск аудио-шагов на 15 минут).
6. `ExplainCode` — мини-сниппет на языке выбранного трека → выбор верного технического описания.

После ответа снизу выезжает **шторка вердикта** (`#1F2F37` с зелёной или красной шапкой): «Верно» / «Правильный ответ: …», кнопка **«Почему? (AI)»** при ошибке и 3D-кнопка **«ДАЛЬШЕ»**. При 5 верных ответах подряд полоса прогресса сверху загорается золотым с бейджем `5 ПОДРЯД`.

### Отложенная регистрация (решает UX и Cold Start Render)
Новый пользователь видит: `Welcome` → `5 коротких вопросов (трек, уровень, цель, откуда узнал, темп)` → **тихий фоновый `GET /health`** → `Первый 2-минутный урок (без входа)` → `Экран стрика («1 день в ударе»)` → `Экран сохранения прогресса (Google / GitHub OAuth или «Позже»)`. Пока человек проходит вопросы и урок (~2 минуты), Render + Neon успевают полностью проснуться.

---

## 2. Матрица распределения задач между агентами

| Фаза | Агент | Зона ответственности | Параллельность | Коммит |
|---|---|---|---|---|
| **Фаза 0** | Вручную (1 мин) | Ветка `v4/tactile-core` + `docs/TECHENGLISH_4_0_SPEC.md` | Старт | `docs(v4): add TechEnglish 4.0.0 spec` |
| **Фаза 1** | **Google Antigravity** | `app/.../core/designsystem/**` (Flat Tactile Dark + плоский BottomBar + TopStatsBar) | Параллельно с Фазой 2 | `feat(ui-v4): flat tactile dark design system and bottom bar` |
| **Фаза 2** | **Claude Code** | `:domain/**` + `app/.../core/database/**` (модель треков, генератор уроков, Room-миграция `+1`) | Параллельно с Фазой 1 | `feat(domain-v4): tracks, lesson engine and room migration` |
| **Фаза 3** | **Claude Code** | `onboarding/**` + `AppNavigation.kt` + `stage3/` (отложенный OAuth + миграция гостевого XP) | После Фаз 1 и 2 | `feat(onboarding-v4): lesson-first onboarding and deferred oauth` |
| **Фаза 4** | **Google Antigravity** | `app/.../feature/lesson/**` (единый `LessonScreen` на 6 типов шагов + шторка вердикта + AI-переход) | После Фаз 1 и 2 | `feat(lesson-v4): interactive 6-step lesson runner screen` |
| **Фаза 5** | **Google Antigravity** | `home/**`, `vocabulary/**`, `stage3/CommunityArenaHubScreen.kt`, `profile/**`, `stage4b/` | После Фаз 3 и 4 | `feat(screens-v4): sinusoid path, track switcher, quests and clean tabs` |
| **Фаза 6** | **Claude Code** | `backend/**` (Alembic `0008`, синк узлов/квестов, `POST /v1/ai/explain-mistake`, фикс `Dockerfile` / `version.py`) | Параллельно с Фазой 5 | `feat(backend-v4): tracks sync, mistake explainer and docker ota manifest` |
| **Фаза 7** | **Google Antigravity** + Ты | Бамп `4.0.0` (`400`), подписанный R8 APK, тесты, мерж в `main`, GitHub Releases + Render | Финал | `release(v4.0.0): tactile core learning loop` |

---

## 3. Готовые промпты по фазам

### Фаза 0 — Подготовка ветки (в терминале)

```bash
cd ~/TechEnglish
git checkout main && git pull origin main
git checkout -b v4/tactile-core
# Сохранить раздел 1 в docs/TECHENGLISH_4_0_SPEC.md
git add docs/TECHENGLISH_4_0_SPEC.md
git commit -m "docs(v4): add TechEnglish 4.0.0 tactile core spec"
```

---

### Фаза 1 — Промпт для Google Antigravity (Дизайн-система Flat Tactile Dark 4.0)

```text
РОЛЬ: Senior Android Jetpack Compose UI Architect.
ЗАДАЧА: Выполнить Фазу 1 обновления TechEnglish 4.0.0 — создать чистую матовую дизайн-систему Flat Tactile Dark (в логике Duolingo) по спецификации `docs/TECHENGLISH_4_0_SPEC.md` и подготовить базовые UI-компоненты.

ЖЁСТКИЕ ОГРАНИЧЕНИЯ:
1. Работай ТОЛЬКО внутри `app/src/main/kotlin/com/techenglish/app/core/designsystem/` (и связанных UI-тестов дизайн-системы). НЕ трогай `:domain`, Room, ViewModel, `backend/` и экраны `feature/**` (кроме минимальных адаптеров совместимости, чтобы проект продолжал компилироваться).
2. ПОЛНЫЙ ЗАПРЕТ на `Modifier.blur`, полупрозрачные стеклянные фоны, `AmbientTopGlow` и градиентные свечения. Все поверхности — строго непрозрачные матовые с чёткой границей `2.dp`.
3. НЕ ломай сборку существующих экранов v3.2.2 — если старые функции из `LiquidGlassComponents.kt` ещё вызываются на экранах, оставь их как `@Deprecated` обёртки над новыми матовыми компонентами (они будут удалены на Фазе 5).

ЧТО РЕАЛИЗОВАТЬ:
1. `TactileTheme4.kt` (и обновить `Theme.kt`):
   - Тема по умолчанию `TactileDark`: фон `#131F24`, поверхность `#1F2F37`, рамка `#37464F`, текст `#FFFFFF` / `#AFAFAF`, акценты Green `#58CC02`/`#46A302`, Blue `#1CB0F6`/`#1899D6`, Purple `#CE82FF`/`#A560E8`, Gold `#FFC800`/`#E5A000`, Red `#FF4B4B`/`#EA2B2B`.
   - Сохранить поддержку переключения Light и 5 IDE-тем из настроек через ту же семантическую палитру `TactilePalette` (`CompositionLocal`).

2. Библиотека компонентов `TactileComponents4.kt`:
   - `Chunky3DButton`: скругление `16.dp`, нижняя «губа» `4.dp` (цвета `lipColor`), при нажатии сдвиг контента вниз на `4.dp`, поддержка `enabled` (серая палитра `#37464F`), haptic feedback.
   - `TactileOptionTile`: карточка выбора варианта с рамкой `2.dp` + нижней губой `3.dp`, 4 состояния (`Default`, `Selected` синяя, `Correct` зелёная, `Wrong` красная).
   - `WordBankPill`: тактильная плитка слова/токена кода с пустым плейсхолдером того же размера, когда слово перемещено в строку ответа.
   - `LessonProgressBar`: скруглённая полоса прогресса с внутренним бликом, кнопкой закрытия `X` слева и анимированным бейджем комбо (`5 ПОДРЯД`) при `streak >= 3`.
   - `TopStatsBar`: верхняя утилитарная полоса высотой `56.dp` (кнопка активного IT-трека со стрелкой слева, счётчики XP, огня стрика и AI-зарядов справа — все кликабельные с минимальным хитбоксом `48.dp`).
   - `TechBottomBar`: полноширинный плоский нижний бар (`#131F24`, верхняя линия `2.dp` `#37464F`, `navigationBarsPadding()`), 5 равных слотов (Путь, Справочник, Арена, Ментор, Профиль), активная иконка выделена рамкой `#1CB0F6` + заливкой `rgba(28,176,246,0.12)`.
   - `TechMascotBadge`: минималистичный векторный терминальный маскот-бот (`Canvas`/Vector) в 4 состояниях (`Neutral`, `Happy`, `Thinking`, `StreakFire`) без растровых картинок.

3. Верификация и коммит:
   - Добавь unit/Compose-тесты для `Chunky3DButton`, `TactileOptionTile`, `LessonProgressBar` и `TechBottomBar` (проверка хитбоксов `>= 48.dp` и всех 5 табов).
   - Прогони `./gradlew :app:testDebugUnitTest --no-daemon` — 0 падений.
   - Сделай коммит в текущую ветку `v4/tactile-core`: `feat(ui-v4): flat tactile dark design system and bottom bar`.
```

---

### Фаза 2 — Промпт для Claude Code (Доменная модель треков, движок уроков и Room-миграция)

```text
Ты — Senior Android Domain & Database Engineer.
Задача: выполнить Фазу 2 обновления TechEnglish 4.0.0 по спецификации `docs/TECHENGLISH_4_0_SPEC.md` — построить доменную модель IT-треков, модулей, узлов, единый офлайн-генератор 6-шаговых уроков на базе `tech_english.db` и неразрушающую миграцию Room.

ЖЁСТКИЕ ОГРАНИЧЕНИЯ:
1. Работай ТОЛЬКО в `:domain/**`, `app/src/main/kotlin/com/techenglish/app/core/database/**`, `app/src/main/kotlin/com/techenglish/app/data/**`, `app/src/main/kotlin/com/techenglish/app/di/**` и их тестах. НЕ трогай Compose-экраны (`feature/**`, `core/designsystem/**`).
2. ЗАПРЕЩЕНО `fallbackToDestructiveMigration()` и ЗАПРЕЩЕНО ломать существующие таблицы (`words`, SM-2 прогресс, `sync_queue`, `ota_content_meta`). Пользователи с `v3.2.2` обязаны сохранить весь свой прогресс.
3. Проверь актуальную версию в `TechEnglishDatabase.kt` и подними её ровно на `+1`, сгенерировав новую схему JSON в `app/schemas/` и написав явный `Migration(N, N+1)` с тестом миграции.

ЧТО РЕАЛИЗОВАТЬ:
1. Модели в `:domain`:
   - `LearningTrackId` (enum: `BACKEND`, `ANDROID_KOTLIN`, `FRONTEND`, `SYSTEM_DESIGN`, `ALGORITHMS`).
   - `TrackDefinition`, `TrackUnit` (номер модуля, название, акцентный цвет, список ключевых слов/кода для шпаргалки модуля), `PathNode` (`id`, `unitId`, `order`, `type`: `LESSON` / `SM2_PRACTICE` / `CHEST` / `DEBUG_BOSS` / `UNIT_EXAM`, `status`: `LOCKED` / `ACTIVE` / `COMPLETED`).
   - Sealed hierarchy `LessonStep` (6 типов):
     1) `SelectMeaning(wordId, prompt, audioText, options, correctIndex)`
     2) `BuildPhrase(prompt, targetTokens, distractorTokens, explanation)`
     3) `MatchPairs(pairs: List<Pair<String, String>>)`
     4) `DebugSnippet(language, buggyCode, options, correctIndex, explanation)`
     5) `ListenOrSpeak(prompt, targetText, acceptableVariants, canSkipAudio = true)`
     6) `ExplainCode(language, codeSnippet, options, correctIndex, explanation)`
   - `DailyQuest` (3 дневных квеста: `COMPLETE_LESSON`, `REVIEW_10_TERMS`, `PRACTICE_OR_ARENA` с `progress`, `target`, `rewardXp`, `claimed`).

2. Офлайн-каталог треков и `GenerateLessonUseCase` (`:domain` + `:app/data`):
   - Определи 5 полноценных IT-треков, в каждом минимум 4 модуля по 5–6 узлов (итого 100+ узлов).
   - `GenerateLessonUseCase(trackId, nodeId)`: собирает детерминированный, но живой урок из **8 шагов** (микс из всех 6 типов) на основе реальных слов из `WordDao` (с приоритетом просроченных SM-2 терминов по категории трека) и примеров кода из каталога 19 языков программирования. Работает на 100% офлайн.
   - `CompleteLessonNodeUseCase`: начисляет XP (с бонусом за комбо и 100% точность), обновляет SM-2 по словам из урока, открывает следующий узел пути, инкрементирует стрик и дневные квесты, добавляет событие в `sync_queue` (не конфликтуя с `ROOM_MESSAGE_OUTBOX`).

3. Room-миграция `+1`:
   - Таблицы: `user_track_progress` (активный трек, пройденные узлы, лучший % точности, `completedAt`), `daily_quests_state` (дата `YYYY-MM-DD`, прогресс и статус награды по 3 квестам), `onboarding_draft_state` (ответы анкеты, пройден ли первый урок до OAuth).
   - DAO + мапперы + DI-биндинги в `AppModules.kt`.

4. Верификация и коммит:
   - Покрой unit-тестами: `GenerateLessonUseCase` (для всех 5 треков), `CompleteLessonNodeUseCase` (открытие следующего узла, комбо XP, квесты), и Room-миграцию `N → N+1`.
   - Прогони `./gradlew :domain:test :app:testDebugUnitTest --no-daemon` — все тесты зелёные.
   - Закоммить: `feat(domain-v4): tracks, lesson engine and room migration`.
```

---

### Фаза 3 — Промпт для Claude Code (Онбординг «сначала урок», отложенный OAuth и прогрев 502)

```text
Ты — Senior Android Architecture & Auth Engineer.
Задача: выполнить Фазу 3 обновления TechEnglish 4.0.0 — перестроить стартовый поток по логике отложенной регистрации (как в `docs/TECHENGLISH_4_0_SPEC.md`), чтобы новый пользователь сначала выбирал трек и проходил первый 2-минутный урок, а Google/GitHub OAuth предлагался после получения первого стрика.

ЖЁСТКИЕ ОГРАНИЧЕНИЯ:
1. Работай в `app/src/main/kotlin/com/techenglish/app/feature/onboarding/**`, `app/src/main/kotlin/com/techenglish/app/core/navigation/AppNavigation.kt`, `app/src/main/kotlin/com/techenglish/app/feature/stage3/Stage3ViewModels.kt` и связанных тестах.
2. Используй ТОЛЬКО новые компоненты из `TactileComponents4.kt` (`Chunky3DButton`, `TactileOptionTile`, `LessonProgressBar`, `TechMascotBadge`, `TechBottomBar`). Никакого Liquid Glass и `FloatingCapsuleNavDock`.
3. Существующие пользователи, обновившиеся с `v3.2.2` (у которых уже есть токен или сохранённый профиль), НЕ должны заново проходить OAuth — для них, если не выбран IT-трек, показывается только 1 короткий шаг выбора трека, затем сразу «Путь».

ЧТО РЕАЛИЗОВАТЬ:
1. Новый поток онбординга (`OnboardingFlowScreen` + `OnboardingViewModels.kt`):
   - Экран 0 (`Welcome`): маскот `TechMascotBadge`, заголовок «Английский для разработчиков за 5 минут в день», две 3D-кнопки: `НАЧАТЬ` (зелёная) и `У МЕНЯ УЖЕ ЕСТЬ АККАУНТ` (вторичная, ведёт сразу к OAuth).
   - Шаги 1–5 (единый экран с полосой прогресса сверху, по 1 вопросу на экран, выбор `TactileOptionTile`):
     1) Выбор IT-трека (`Backend`, `Android/Kotlin`, `Frontend`, `System Design`, `Algorithms`).
     2) Текущий уровень технического английского (`Читаю со словарём`, `Читаю доки`, `Прохожу интервью`, `Пишу RFC и выступаю`).
     3) Главная цель (`Работа и собеседования`, `Чтение документации`, `Учёба / диплом`, `Переезд / удалёнка`).
     4) Ежедневный ритм (`5 мин — Лёгкий`, `10 мин — Обычный`, `15 мин — Серьёзный`, `20 мин — Интенсив`).
     5) Карточка-мотивация «Вот чего ты достигнешь за 30 дней» с кнопкой `НАЧАТЬ ПЕРВЫЙ УРОК`.
   - При входе на шаг 1 автоматически запускается тихий фоновый `GET /health` (используя уже готовый механизм прогрева из `v3.2.2`), чтобы Render + Neon успели проснуться до конца первого урока.

2. Переход в первый урок и экран сохранения прогресса:
   - После шага 5 навигация открывает маршрут урока (`lesson/{trackId}/{firstNodeId}?isOnboarding=true`). Если Фаза 4 ещё не влита, сделай чистый контракт маршрута `LessonRoute` с заглушкой/переходником, чтобы навигация компилировалась.
   - После завершения первого урока показывается:
     a) `FirstStreakCelebrationScreen` («1 день в ударе!» + календарь недели + заработанный XP).
     b) `SaveProgressAuthScreen` («Создай профиль, чтобы сохранить стрик и прогресс»: 3D-кнопки `Продолжить с Google`, `Продолжить с GitHub`, и текстовая кнопка `Позже`).
   - При успешном Google/GitHub OAuth локальный прогресс первого урока (выбранный трек, пройденный узел, XP, стрик) автоматически переносится в облачный аккаунт и ставится в `sync_queue`. Сохранить 502/503/504 ретраи и статус «Пробуждаем сервер…».

3. Обновление `AppNavigation.kt`:
   - Заменить `FloatingCapsuleNavDock` на плоский `TechBottomBar` с 5 маршрутами (`path`, `reference`, `arena`, `mentor`, `profile`).
   - Сохранить непрозрачные фоны `TactileTheme4` и быстрый fade-through (90/210 мс) без «призраков» экранов.

4. Верификация и коммит:
   - Добавить unit/UI-тесты: путь новичка до `SaveProgressAuthScreen`, пропуск онбординга для пользователя `v3.2.2` с сохранённым токеном, перенос гостевого XP после OAuth.
   - Прогони `./gradlew :domain:test :app:testDebugUnitTest --no-daemon`.
   - Коммит: `feat(onboarding-v4): lesson-first onboarding and deferred oauth`.
```

---

### Фаза 4 — Промпт для Google Antigravity (Единый интерактивный экран урока `LessonScreen`)

```text
РОЛЬ: Senior Android Jetpack Compose & Interactive EdTech Engineer.
ЗАДАЧА: Выполнить Фазу 4 обновления TechEnglish 4.0.0 — реализовать главный игровой экран приложения `LessonScreen` (6 типов упражнений, комбо-прогресс, шторка вердикта с AI-разбором ошибки и итоговый экран урока) по `docs/TECHENGLISH_4_0_SPEC.md`.

ЖЁСТКИЕ ОГРАНИЧЕНИЯ:
1. Создай новый пакет `app/src/main/kotlin/com/techenglish/app/feature/lesson/` и подключи его к маршруту `LessonRoute` в `AppNavigation.kt` и `AppModules.kt`. НЕ ломай код онбординга (Фаза 3) и `:domain` (Фаза 2).
2. Стиль — строго Flat Tactile Dark (`#131F24`, `#1F2F37`, `#37464F`, `Chunky3DButton`, `TactileOptionTile`, `WordBankPill`, `LessonProgressBar`). Никаких blur, градиентов и прозрачности.
3. Производительность: 60 FPS без лишних рекомпозиций, системный `BackHandler` показывает шторку «Выйти из урока? Прогресс этого урока не сохранится».

ЧТО РЕАЛИЗОВАТЬ:
1. `LessonViewModel.kt`:
   - Загружает 8 шагов через `GenerateLessonUseCase(trackId, nodeId)`.
   - Отслеживает: `currentStepIndex`, `comboCount` (подряд без ошибок), `mistakeSteps` (ошибочные шаги добавляются в хвост урока для обязательного повтора, как в Duolingo), `audioSkippedUntil` (при нажатии «Не могу говорить сейчас» шаги `ListenOrSpeak` автоматически пропускаются на 15 минут), `verdictState` (`Hidden` / `Correct` / `Wrong(correctAnswer, explanation)`), `elapsedSeconds`, `accuracyPercent`.
   - По завершении вызывает `CompleteLessonNodeUseCase` и переводит UI в `LessonSummaryState` (XP + бонус точности + время + стрик).

2. Рендереры всех 6 типов шагов (`LessonStepViews.kt`):
   - `SelectMeaningStep`: крупный термин + синяя тактильная кнопка озвучки (используй существующий TTS-менеджер проекта) + 4 `TactileOptionTile`.
   - `BuildPhraseStep`: верхняя зона собранного ответа (с полосками-линиями как в тетради) + нижний `FlowRow` из `WordBankPill`; тап по плитке переносит её в ответ (оставляя пустой слот внизу), тап по слову в ответе возвращает обратно.
   - `MatchPairsStep`: 2 колонки по 4–5 плиток; при совпадении пара мигает зелёным и мягко становится неактивной (`alpha = 0.35f`), при ошибке мигает красным и сбрасывает выбор.
   - `DebugSnippetStep` и `ExplainCodeStep`: моноширинный блок кода (`JetBrainsMono` / `FontFamily.Monospace`, фон `#0D161A`, рамка `#37464F`, подсветка ключевых слов) + тактильные варианты ответа.
   - `ListenOrSpeakStep`: большая кнопка динамика + кнопка «Медленно» (`0.7x`) + ввод/распознавание и текстовая кнопка `НЕ МОГУ ГОВОРИТЬ СЕЙЧАС`.

3. Нижняя шторка вердикта (`LessonVerdictSheet.kt`) и экран результата (`LessonCompleteScreen.kt`):
   - При нажатии `ПРОВЕРИТЬ` снизу выезжает панель вердикта:
     * При успехе: зелёная полоса, «Отлично!» / «5 подряд!», зелёная `Chunky3DButton("ДАЛЬШЕ")`.
     * При ошибке: красная полоса, «Правильный ответ: ...», краткое объяснение, кнопка **`Почему? (AI)`** (открывает компактный диалог или переход в AI-ментор с предзаполненным контекстом шага и ошибки пользователя) и красная `Chunky3DButton("ПОНЯТНО")`.
   - `LessonCompleteScreen`: маскот `StreakFire`, 3 тактильные карточки метрик (`Всего XP`, `Точность %`, `Время`), 3D-кнопка `ПРОДОЛЖИТЬ` (если `isOnboarding=true` — ведёт на `FirstStreakCelebrationScreen`, иначе — обратно на «Путь»).

4. Верификация и коммит:
   - Напиши unit-тесты `LessonViewModelTest.kt` (комбо-счётчик, повтор ошибочного шага в конце урока, пропуск аудио на 15 мин, вычисление точности и XP) и Compose-тест `LessonScreenTest.kt` для всех 6 шагов.
   - Прогони `./gradlew :domain:test :app:testDebugUnitTest --no-daemon`.
   - Коммит: `feat(lesson-v4): interactive 6-step lesson runner screen`.
```

---

### Фаза 5 — Промпт для Google Antigravity (Главный «Путь» без Безье, шторка треков и чистка 4 вкладок)

```text
РОЛЬ: Senior Android Jetpack Compose & UX Engineer.
ЗАДАЧА: Выполнить Фазу 5 обновления TechEnglish 4.0.0 — пересобрать главный экран «Путь» (чистая синусоида узлов, липкая плашка модуля со шпаргалкой, выпадающая шторка IT-треков) и привести остальные 4 вкладки («Справочник», «Арена и задания», «Ментор», «Профиль») к единому стилю Flat Tactile Dark, удалив все устаревшие компоненты Liquid Glass.

ЖЁСТКИЕ ОГРАНИЧЕНИЯ:
1. НИКАКИХ кривых Безье на `Canvas` на экране «Путь». Узлы располагаются по чистой горизонтальной синусоиде (`offsetX = sin(index * 0.9f) * maxOffsetDp`).
2. Полностью удалить `LiquidGlassComponents.kt`, `AmbientTopGlow` и `FloatingCapsuleNavDock` после перевода всех экранов на `TactileComponents4.kt`.
3. НЕ трогать `:domain`, Room, `backend/` и `LessonScreen`.

ЧТО РЕАЛИЗОВАТЬ:
1. Главный экран «Путь» (`HomePathScreen.kt`, заменить старый `HomeScreen.kt`):
   - Сверху закреплён `TopStatsBar` (активный трек со стрелкой `▾`, XP, огонь стрика, AI-заряды).
   - По клику на трек сверху плавно раскрывается выпадающая панель **Track Switcher Sheet**: горизонтальный список 5 IT-треков с иконкой, названием и прогрессом `%` + мгновенное переключение без перезапуска экрана.
   - Ниже `TopStatsBar` — **липкая цветная плашка текущего модуля** (`МОДУЛЬ 1, РАЗДЕЛ 1` + название темы), цвет которой автоматически обновляется при прокрутке к следующему модулю; справа на плашке — кнопка-иконка блокнота, открывающая **«Шпаргалку модуля»** (ключевые термины, фразы и примеры кода этого юнита + кнопка `Озвучить`).
   - Тело экрана — `LazyColumn` модулей и синусоиды 3D-узлов:
     * Активный узел: крупная круглая 3D-кнопка с кольцом прогресса и выноской `НАЧАТЬ` сверху; нажатие открывает всплывающую карточку узла (`Название + Урок 1 из 5 + кнопка НАЧАТЬ +15 XP`), ведущую в `LessonRoute`.
     * Сундук (`CHEST`): открывает награду XP с анимацией.
     * Разделитель следующего модуля: линия с названием и кнопкой `ПЕРЕЙТИ СЮДА?` (ведёт на `UNIT_EXAM` для досрочного открытия модуля).
     * Если пользователь прокрутил далеко от активного узла — внизу справа появляется компактная кнопка `↓` быстрого возврата к текущему узлу.

2. Вкладка 2 — «Справочник» (`ReferenceHubScreen.kt` + адаптация `VocabularyScreen.kt`, `LanguagesCatalogScreen.kt`, `DocumentationScreens.kt`):
   - Сверху компактный 3-сегментный переключатель (`Словарь` | `19 Языков` | `Документация`).
   - Внутри «Словаря» — только строка поиска, 1 ряд чипсов-фильтров и сразу список слов; быстрая кнопка повторения SM-2 запускает `LessonRoute` в режиме практики.

3. Вкладка 3 — «Арена и задания» (`ArenaAndQuestsScreen.kt`, обновить `CommunityArenaHubScreen.kt`):
   - Блок 1 «Задания дня»: 3 тактильные карточки квестов из `daily_quests_state` с полосками прогресса и кнопкой `ЗАБРАТЬ` у сундука.
   - Блок 2 «Соревнования и сообщество»: компактный аккуратный список/сетка всех 8 живых режимов (`Лиги`, `PvP 1v1`, `Комнаты`, `Peer Review`, `Отряды`, `Друзья`, `Колоды`, `Краудсорсинг PR`) в стиле Flat Tactile Dark.

4. Вкладки 4 и 5 — «Ментор» и «Профиль»:
   - Перевести `AiMentorScreen.kt` и `ProfileScreen.kt` на `TactileTheme4` (непрозрачный `#131F24`, карточки `#1F2F37`, рамки `2.dp`, без стеклянных эффектов).
   - В «Менторе» поддержать входной параметр контекста ошибки из урока (`explainPrompt`), чтобы при нажатии `Почему? (AI)` сразу отправлялся разбор.
   - В «Профиле» добавить блок активных треков, кнопку `+ ДОБАВИТЬ ДРУЗЕЙ`, календарь стрика и переключатель тем/языка (`RU`/`TG`).

5. Очистка и верификация:
   - Удалить неиспользуемые `LiquidGlassComponents.kt`, старые `HomeBentoComponents.kt` и мёртвые импорты.
   - Обновить UI-тесты (`TechEnglishUiTest.kt`, `Sp203ComposeStructureTest.kt`, `Wave2UiFixesTest.kt`).
   - Прогони `./gradlew :app:testDebugUnitTest --no-daemon` и `./gradlew :app:compileStandaloneReleaseKotlin --no-daemon` — 0 ошибок.
   - Коммит: `feat(screens-v4): sinusoid path, track switcher, quests and clean tabs`.
```

---

### Фаза 6 — Промпт для Claude Code (Бэкенд FastAPI v4.0, Alembic `0008` и фикс `Dockerfile`)

```text
Ты — Senior Python FastAPI & DevOps Engineer.
Задача: выполнить Фазу 6 обновления TechEnglish 4.0.0 — расширить бэкенд `backend/` для синхронизации IT-треков, прогресса узлов и дневных квестов, добавить быстрый AI-разбор ошибки урока и навсегда исправить проблему пустого `apk_sha256` в Docker-контейнере Render.

ЖЁСТКИЕ ОГРАНИЧЕНИЯ:
1. Работай ТОЛЬКО в `backend/` (и минимальном клиенте вызова `explain-mistake` в `TechEnglishApiClient.kt` + `CloudSyncEngine.kt`, если требуется синхронизация новых событий).
2. Сохрани полную обратную совместимость с Android-клиентами `v3.2.0–v3.2.2` (все старые эндпоинты `/v1/sync/events`, `/v1/auth/*`, `/v1/app/version`, Peer Review и WS должны работать без изменений контракта).

ЧТО РЕАЛИЗОВАТЬ:
1. Миграция Alembic `0008_v4_tracks_and_quests.py` (поверх `0007_audit_hardening`):
   - Таблица `user_track_node_progress` (`user_id`, `track_id`, `node_id`, `best_accuracy`, `completed_at`, уникальный ключ `(user_id, track_id, node_id)`).
   - Таблица `user_daily_quests` (`user_id`, `quest_date`, `quest_type`, `progress`, `target`, `claimed`, уникальный ключ `(user_id, quest_date, quest_type)`).
   - Поле `active_track_id` (nullable string, default `'BACKEND'`) в таблице профилей/пользователей.

2. Синхронизация 4.0 (`backend/app/routers/sync.py`, `backend/app/services/sync_service.py`):
   - Добавить обработку новых типов событий синка (`LESSON_NODE_COMPLETED`, `TRACK_CHANGED`, `DAILY_QUEST_CLAIMED`) с идемпотентностью и защитой от накрутки XP (`anti_cheat.py`).
   - В `GET /v1/sync/state` (или профильный snapshot) возвращать `active_track_id`, список пройденных узлов и состояние квестов за сегодня для восстановления на новом устройстве.

3. Эндпоинт быстрого разбора ошибки (`POST /v1/ai/explain-mistake` в `backend/app/routers/ai.py`):
   - Принимает `{ track_id, step_type, prompt, user_answer, correct_answer, locale ("ru"|"tg") }`.
   - Использует существующий `ai_proxy.py` (Gemini API) с жёстким системным промптом: ответ максимум 3–4 коротких предложения (почему ответ пользователя неверен, инженерное правило, 1 мини-пример) + уважает существующие rate-limits.

4. Исправление `apk_sha256` на Render (`backend/Dockerfile` + `backend/app/version.py`):
   - Причина бага из v3.2.2: `ota/latest.json` лежит в корне репозитория и не попадает в Docker-контейнер на Render (Root Directory = `backend/`).
   - Решение: хранить актуальный `APP_APK_SHA256` прямо в `backend/app/version.py` как fallback (рядом с `APP_VERSION` и `APP_VERSION_CODE`) с приоритетом `ENV > ota/latest.json > backend/app/version.py`. Валидация при старте (`startup.py`) проверяет, что в `ENV=prod` `apk_sha256` не пустой.

5. Верификация и коммит:
   - Напиши pytest-тесты для миграции `0008` (структура и downgrade/upgrade), синка узлов/квестов, `POST /v1/ai/explain-mistake` (с моком Gemini) и непустого `apk_sha256` из `version.py`.
   - Прогони `cd backend && .venv/bin/pytest -q` — все тесты зелёные.
   - Коммит: `feat(backend-v4): tracks sync, mistake explainer and docker ota manifest`.
```

---

### Фаза 7 — Промпт для Google Antigravity (Финальный R8-релиз `4.0.0` и выкатка)

```text
РОЛЬ: Release Engineer (Android + FastAPI).
ЗАДАЧА: Выполнить Фазу 7 — подготовить и выпустить стабильный релиз TechEnglish v4.0.0 (versionCode = 400), перенести ветку `v4/tactile-core` в `main` и отправить в GitHub для автодеплоя на Render.

ВЫПОЛНИ СТРОГО ПО ПУНКТАМ:
1. Подъём версии:
   - `app/build.gradle.kts`: `versionCode = 400`, `versionName = "4.0.0"`.
   - `backend/app/version.py`: `APP_VERSION = "4.0.0"`, `APP_VERSION_CODE = 400`.
2. Сборка подписанного релизного APK с R8:
   - Выполни `./gradlew :app:assembleStandaloneRelease --no-daemon`.
   - Если R8/ProGuard выдаёт предупреждения по новым классам `LessonStep`, `LearningTrackId` или DTO — добавь точечные `@Keep`/правила в `app/proguard-rules.pro` и пересобери.
   - Проверь подпись (`jarsigner -verify app/build/outputs/apk/standalone/release/app-standalone-release.apk` → `jar verified`).
   - Посчитай точный размер в байтах (`stat -f%z`) и `shasum -a 256`.
3. Синхронизация контрольной суммы и манифеста:
   - Запиши новый `SHA-256` и в `ota/latest.json`, и в `APP_APK_SHA256` в `backend/app/version.py` (чтобы Render отдал хэш сразу после деплоя без ручного ввода в Environment).
   - В `ota/latest.json` укажи: `latest_version_code: 400`, `latest_version_name: "4.0.0"`, `min_supported_version_code: 322`, `force_update: false`, `apk_url: "https://github.com/tuychievmt/techenglish/releases/download/v4.0.0/app-standalone-release.apk"`, и краткий `changelog_ru` для 4.0.0.
4. Полный контрольный прогон:
   - `./gradlew :domain:test :app:testDebugUnitTest --no-daemon` (0 failed).
   - `cd backend && .venv/bin/pytest -q` (0 failed).
   - Проверь `git status --short` — никаких секретов, `.env`, `.keystore` или `.apk` в индексе.
5. Коммит, мерж в `main` и push:
   - Сделай релизный коммит `release(v4.0.0): flat tactile core, 6-step lessons and deferred oauth`.
   - Влей `v4/tactile-core` в `main` (`git checkout main && git merge --no-ff v4/tactile-core`) и выполни `git push origin main`.

В ФИНАЛЬНОМ ОТВЕТЕ ВЫВЕДИ:
1. Хэш коммита в `main`.
2. Размер `app-standalone-release.apk` в байтах и его `SHA-256`.
3. Сводку тестов Gradle и `pytest`.
```

---

## 4. Чек-лист ручной приёмки релиза `v4.0.0` (после Фазы 7)

1. **GitHub Releases:** создать тег `v4.0.0` на ветке `main` и прикрепить `app/build/outputs/apk/standalone/release/app-standalone-release.apk`.
2. **Render Dashboard:** удалить старую переменную `LATEST_APK_SHA256` (с `4.0.0` она подтягивается из `backend/app/version.py`), убедиться в логах деплоя, что накатилась миграция `0008_v4_tracks_and_quests`, и проверить `curl -fsS https://techenglish-trwk.onrender.com/v1/app/version` (`latest_version_code: 400` + непустой `apk_sha256`).
3. **Тест чистой установки на Samsung Galaxy A36:** удалить старое приложение → поставить `v4.0.0` → пройти 5 вопросов анкеты → пройти первый 2-минутный урок (проверить все типы шагов, озвучку и «Не могу говорить») → получить стрик → нажать «Продолжить с Google» (вход обязан пройти с 1-й попытки без `HTTP 502` и сохранить заработанный XP).
4. **Тест обновления поверх `v3.2.2`:** убедиться, что встроенный апдейтер скачивает `v4.0.0`, а после установки старый аккаунт, словарь и SM-2 прогресс остались на месте.