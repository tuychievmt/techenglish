package com.techenglish.app.feature.onboarding

import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.OnboardingDraft

// =========================================================================
// TechEnglish 4.0.0 — lesson-first onboarding (docs/techenglish_4_0_0.md §1 «Отложенная регистрация», §3 Фаза 3)
// Welcome → 4 questions + motivation card → first 2-minute lesson → first streak → save progress (OAuth or «Позже»).
// =========================================================================

/** Screens of [OnboardingFlowScreen]: Welcome, then steps 1–5 under a progress bar. */
enum class OnboardingStep(val number: Int) {
    WELCOME(0),
    TRACK(1),
    LEVEL(2),
    GOAL(3),
    PACE(4),
    MOTIVATION(5);

    val next: OnboardingStep? get() = entries.getOrNull(ordinal + 1)
    val previous: OnboardingStep? get() = entries.getOrNull(ordinal - 1)

    /** Fill of the top progress bar: 1/5 on the track question, 5/5 on the motivation card. */
    val progressFraction: Float get() = number.toFloat() / QUESTION_STEPS

    companion object {
        const val QUESTION_STEPS: Int = 5
    }
}

enum class EnglishLevelOption(val labelRu: String, val developerRole: String) {
    DICTIONARY("Читаю со словарём", "Junior"),
    DOCS("Читаю доки", "Middle"),
    INTERVIEWS("Прохожу интервью", "Middle"),
    RFC("Пишу RFC и выступаю", "Senior");

    companion object {
        fun fromRaw(raw: String?): EnglishLevelOption? = entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class LearningGoalOption(val labelRu: String, val outcomeRu: String) {
    JOB("Работа и собеседования", "пройдёшь техническое интервью на английском без заготовок"),
    DOCS("Чтение документации", "будешь читать RFC и доки библиотек без переводчика"),
    STUDY("Учёба / диплом", "напишешь abstract и разберёшь научную статью по CS"),
    RELOCATION("Переезд / удалёнка", "уверенно проведёшь stand-up и code review с зарубежной командой");

    companion object {
        fun fromRaw(raw: String?): LearningGoalOption? = entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class DailyPaceOption(val labelRu: String, val minutes: Int, val dailyGoalCards: Int) {
    LIGHT("5 мин — Лёгкий", 5, 10),
    REGULAR("10 мин — Обычный", 10, 20),
    SERIOUS("15 мин — Серьёзный", 15, 30),
    INTENSE("20 мин — Интенсив", 20, 40);

    companion object {
        val DEFAULT: DailyPaceOption = REGULAR

        fun fromRaw(raw: String?): DailyPaceOption? = entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

/** Short hint under each track tile on step 1. */
val LearningTrackId.onboardingHintRu: String
    get() = when (this) {
        LearningTrackId.BACKEND -> "API, базы данных, HTTP, очереди"
        LearningTrackId.ANDROID_KOTLIN -> "Kotlin, Compose, корутины, Gradle"
        LearningTrackId.FRONTEND -> "TypeScript, React, CSS, браузер"
        LearningTrackId.SYSTEM_DESIGN -> "Масштабирование, кэши, консистентность"
        LearningTrackId.ALGORITHMS -> "Сложность, структуры данных, графы"
    }

/** Bullet points of the «Вот чего ты достигнешь за 30 дней» card (step 5). */
fun motivationPointsRu(track: LearningTrackId?, goal: LearningGoalOption?, pace: DailyPaceOption?): List<String> {
    val resolvedPace = pace ?: DailyPaceOption.DEFAULT
    val resolvedTrack = track ?: LearningTrackId.DEFAULT
    val lessonsPerMonth = resolvedPace.minutes / LESSON_MINUTES * DAYS_IN_CHALLENGE
    val terms = resolvedPace.dailyGoalCards * DAYS_IN_CHALLENGE
    return listOf(
        "≈ $lessonsPerMonth уроков трека «${resolvedTrack.titleRu}» по 2 минуты",
        "$terms+ терминов в интервальном повторении SM-2",
        "Ты ${(goal ?: LearningGoalOption.JOB).outcomeRu}"
    )
}

/** First node of the track: the lesson opened right after the questionnaire. */
fun firstOnboardingNodeId(trackId: LearningTrackId): String =
    TrackCatalog.track(trackId).allNodes.first().id

private const val LESSON_MINUTES = 2
private const val DAYS_IN_CHALLENGE = 30

// =========================================================================
// Entry gate: who sees what on app start
// =========================================================================

enum class OnboardingEntry {
    /** New user: Welcome → questions → first lesson. */
    WELCOME,

    /** v3.2.2 user (cloud token or saved profile) without an IT track: one track question, then «Путь». */
    TRACK_PICK_ONLY,

    /** New user who already finished the first lesson but closed the app before the save-progress screen. */
    SAVE_PROGRESS,

    /** Nothing to ask: straight to «Путь». */
    PATH
}

data class OnboardingEntryInput(
    val isInitialSetupCompleted: Boolean,
    val hasCloudSession: Boolean,
    val hasSavedProfile: Boolean,
    val activeTrackId: LearningTrackId?,
    val draft: OnboardingDraft
)

/**
 * Users upgrading from v3.2.2 (setup completed, a cloud token or a saved profile) never see OAuth again:
 * they only pick an IT track when none is active. New users get the lesson-first flow.
 */
fun resolveOnboardingEntry(input: OnboardingEntryInput): OnboardingEntry {
    val isReturningUser = input.isInitialSetupCompleted || input.hasCloudSession || input.hasSavedProfile
    return when {
        isReturningUser && input.activeTrackId == null -> OnboardingEntry.TRACK_PICK_ONLY
        isReturningUser -> OnboardingEntry.PATH
        input.draft.firstLessonCompleted -> OnboardingEntry.SAVE_PROGRESS
        else -> OnboardingEntry.WELCOME
    }
}
