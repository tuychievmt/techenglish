package com.techenglish.domain.model

// =========================================================================
// TechEnglish 4.0.0 — IT tracks, path nodes and the unified lesson engine
// (docs/techenglish_4_0_0.md §1 «Единый движок урока», §3 Фаза 2)
// =========================================================================

enum class LearningTrackId(val titleRu: String, val titleEn: String) {
    BACKEND("Бэкенд", "Backend"),
    ANDROID_KOTLIN("Android и Kotlin", "Android & Kotlin"),
    FRONTEND("Фронтенд", "Frontend"),
    SYSTEM_DESIGN("System Design", "System Design"),
    ALGORITHMS("Алгоритмы", "Algorithms");

    companion object {
        val DEFAULT: LearningTrackId = BACKEND

        fun fromRaw(raw: String?): LearningTrackId? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

/** One line of a module cheat sheet («Шпаргалка модуля»): a key term plus a tiny code hint. */
data class CheatSheetEntry(
    val term: String,
    val translationRu: String,
    val code: String
)

enum class PathNodeType {
    LESSON,
    SM2_PRACTICE,
    CHEST,
    DEBUG_BOSS,
    UNIT_EXAM;

    companion object {
        fun fromRaw(raw: String?): PathNodeType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: LESSON
    }
}

enum class PathNodeStatus {
    LOCKED,
    ACTIVE,
    COMPLETED
}

data class PathNode(
    val id: String,
    val unitId: String,
    val order: Int,
    val type: PathNodeType,
    val status: PathNodeStatus = PathNodeStatus.LOCKED
)

data class TrackUnit(
    val id: String,
    val trackId: LearningTrackId,
    val number: Int,
    val titleRu: String,
    val titleEn: String,
    val accentColorHex: String,
    /** Word categories (seed `categories.name`) this module draws vocabulary from. */
    val wordCategoryNames: List<String>,
    /** `code_snippets.task_key` values this module draws code examples from. */
    val snippetTaskKeys: List<String>,
    val cheatSheet: List<CheatSheetEntry>,
    val nodes: List<PathNode>
)

data class TrackDefinition(
    val id: LearningTrackId,
    val descriptionRu: String,
    val accentColorHex: String,
    /** Programming language slugs (`programming_languages.slug`), primary first. */
    val languageSlugs: List<String>,
    val units: List<TrackUnit>
) {
    val titleRu: String get() = id.titleRu
    val allNodes: List<PathNode> get() = units.flatMap { it.nodes }

    fun findNode(nodeId: String): PathNode? = allNodes.firstOrNull { it.id == nodeId }

    fun unitOf(nodeId: String): TrackUnit? = units.firstOrNull { unit -> unit.nodes.any { it.id == nodeId } }

    fun nextNodeAfter(nodeId: String): PathNode? {
        val nodes = allNodes
        val index = nodes.indexOfFirst { it.id == nodeId }
        return if (index < 0) null else nodes.getOrNull(index + 1)
    }
}

// =========================================================================
// Lesson steps (6 types) — one lesson = 8 steps
// =========================================================================

sealed interface LessonStep {
    /** Words whose SM-2 state is updated by the outcome of this step. */
    val wordIds: List<Int>

    data class SelectMeaning(
        val wordId: Int?,
        val prompt: String,
        val audioText: String,
        val options: List<String>,
        val correctIndex: Int
    ) : LessonStep {
        override val wordIds: List<Int> get() = listOfNotNull(wordId)
    }

    data class BuildPhrase(
        val prompt: String,
        val targetTokens: List<String>,
        val distractorTokens: List<String>,
        val explanation: String,
        val contextHintRu: String = "",
        override val wordIds: List<Int> = emptyList()
    ) : LessonStep

    data class MatchPairs(
        val pairs: List<Pair<String, String>>,
        override val wordIds: List<Int> = emptyList()
    ) : LessonStep

    data class DebugSnippet(
        val language: String,
        val buggyCode: String,
        val options: List<String>,
        val correctIndex: Int,
        val explanation: String
    ) : LessonStep {
        override val wordIds: List<Int> get() = emptyList()
    }

    data class ListenOrSpeak(
        val prompt: String,
        val targetText: String,
        val acceptableVariants: List<String>,
        val canSkipAudio: Boolean = true,
        override val wordIds: List<Int> = emptyList()
    ) : LessonStep

    data class ExplainCode(
        val language: String,
        val codeSnippet: String,
        val options: List<String>,
        val correctIndex: Int,
        val explanation: String
    ) : LessonStep {
        override val wordIds: List<Int> get() = emptyList()
    }
}

data class Lesson(
    val trackId: LearningTrackId,
    val nodeId: String,
    val nodeType: PathNodeType,
    val unitTitleRu: String,
    val steps: List<LessonStep>
) {
    val wordIds: List<Int> get() = steps.flatMap { it.wordIds }.distinct()
}

data class LessonStepOutcome(
    val step: LessonStep,
    val isCorrect: Boolean
)

// =========================================================================
// Progress, daily quests and onboarding draft (Room v8 tables)
// =========================================================================

data class TrackProgress(
    val trackId: LearningTrackId,
    val isActive: Boolean = false,
    val currentNodeId: String? = null,
    val completedNodeIds: Set<String> = emptySet(),
    val bestAccuracyPercent: Int = 0,
    val lessonsCompleted: Int = 0,
    val totalXpEarned: Int = 0,
    val completedAtMillis: Long = 0L
)

data class TrackPath(
    val track: TrackDefinition,
    val progress: TrackProgress,
    val units: List<TrackUnit>
) {
    val activeNode: PathNode? get() = units.flatMap { it.nodes }.firstOrNull { it.status == PathNodeStatus.ACTIVE }
}

enum class DailyQuestType(val titleRu: String, val target: Int, val rewardXp: Int) {
    COMPLETE_LESSON("Пройти урок", target = 1, rewardXp = 20),
    REVIEW_10_TERMS("Повторить 10 терминов", target = 10, rewardXp = 15),
    PRACTICE_OR_ARENA("Практика или Арена", target = 1, rewardXp = 25);

    companion object {
        fun fromRaw(raw: String?): DailyQuestType? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

data class DailyQuest(
    val type: DailyQuestType,
    val progress: Int = 0,
    val target: Int = type.target,
    val rewardXp: Int = type.rewardXp,
    val claimed: Boolean = false
) {
    val isCompleted: Boolean get() = progress >= target
    val canClaim: Boolean get() = isCompleted && !claimed
    val progressFraction: Float get() = if (target <= 0) 1f else (progress.toFloat() / target).coerceIn(0f, 1f)
}

data class DailyQuestsState(
    /** Local date in ISO `YYYY-MM-DD`. */
    val dateIso: String,
    val quests: List<DailyQuest>
) {
    fun quest(type: DailyQuestType): DailyQuest = quests.firstOrNull { it.type == type } ?: DailyQuest(type)

    companion object {
        fun fresh(dateIso: String): DailyQuestsState =
            DailyQuestsState(dateIso, DailyQuestType.entries.map { DailyQuest(it) })
    }
}

data class OnboardingDraft(
    val trackId: LearningTrackId? = null,
    val level: String = "",
    val goal: String = "",
    val referralSource: String = "",
    val pace: String = "",
    val firstLessonCompleted: Boolean = false,
    val firstLessonNodeId: String? = null,
    val updatedAtMillis: Long = 0L
)

/** Everything a completed lesson changes; persisted atomically by [com.techenglish.domain.repository.LearningPathRepository]. */
data class LessonCompletionRecord(
    val trackId: LearningTrackId,
    val nodeId: String,
    val nodeType: PathNodeType,
    val updatedProgress: TrackProgress,
    val updatedQuests: DailyQuestsState,
    val xpEarned: Int,
    val accuracyPercent: Int,
    val maxCombo: Int,
    val sessionDurationMs: Long,
    val completedAtMillis: Long
)

data class LessonXpBreakdown(
    val baseXp: Int,
    val correctAnswersXp: Int,
    val comboBonusXp: Int,
    val perfectBonusXp: Int
) {
    val totalXp: Int get() = baseXp + correctAnswersXp + comboBonusXp + perfectBonusXp
}

data class LessonCompletionResult(
    val xp: LessonXpBreakdown,
    val accuracyPercent: Int,
    val maxCombo: Int,
    val nextNodeId: String?,
    val progress: TrackProgress,
    val quests: DailyQuestsState,
    val streakDays: Int,
    val reviewedWordIds: List<Int>
)
