package com.techenglish.app.feature.lesson

import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonStep
import com.techenglish.domain.model.LessonXpBreakdown
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Time provider for [LessonViewModel] so the 15-minute audio skip window and session duration
 * are deterministic in unit tests.
 */
fun interface LessonClock {
    fun nowMillis(): Long
}

/**
 * In-memory session store remembering the 15-minute "Не могу говорить сейчас" mute window
 * across lessons without polluting Room or DataStore schemas.
 */
@Singleton
class LessonAudioSkipStore @Inject constructor() {
    @Volatile
    var audioSkippedUntilMillis: Long = 0L

    fun isAudioSkipped(nowMillis: Long): Boolean = nowMillis < audioSkippedUntilMillis

    fun skipForMillis(nowMillis: Long, durationMillis: Long = AUDIO_SKIP_DURATION_MILLIS): Long {
        val until = nowMillis + durationMillis
        audioSkippedUntilMillis = until
        return until
    }

    companion object {
        const val AUDIO_SKIP_DURATION_MILLIS: Long = 15L * 60L * 1000L
    }
}

data class LessonStepEntry(
    val step: LessonStep,
    val isRetry: Boolean = false
)

sealed interface MatchFlashState {
    data class Matched(val leftIndex: Int, val rightIndex: Int) : MatchFlashState
    data class Mismatch(val leftIndex: Int, val rightIndex: Int) : MatchFlashState
}

data class LessonInputState(
    val selectedOptionIndex: Int? = null,
    val phraseBankTokens: List<String> = emptyList(),
    val selectedBankIndices: List<Int> = emptyList(),
    val matchLeftItems: List<String> = emptyList(),
    val matchRightItems: List<String> = emptyList(),
    val selectedLeftIndex: Int? = null,
    val selectedRightIndex: Int? = null,
    val matchedLeftIndices: Set<Int> = emptySet(),
    val matchedRightIndices: Set<Int> = emptySet(),
    val matchFlashState: MatchFlashState? = null,
    val hadMatchMistake: Boolean = false,
    val spokenOrTypedText: String = "",
    val isListening: Boolean = false,
    val speechError: String? = null
)

sealed interface LessonVerdictState {
    data object Hidden : LessonVerdictState

    data class Correct(
        val comboCount: Int,
        val explanation: String? = null
    ) : LessonVerdictState

    data class Wrong(
        val correctAnswer: String,
        val explanation: String,
        val userAnswer: String,
        val stepPrompt: String,
        val stepType: String
    ) : LessonVerdictState
}

data class AiMistakeExplainState(
    val stepType: String,
    val stepPrompt: String,
    val userAnswer: String,
    val correctAnswer: String,
    val explanation: String,
    val isLoading: Boolean = false,
    val isGuest: Boolean = false,
    val aiExplanation: String? = null,
    val whyWrong: String? = null,
    val rule: String? = null,
    val example: String? = null,
    val remainingQuota: Int? = null,
    val errorMessage: String? = null
)

data class LessonSummaryState(
    val totalXp: Int,
    val xpBreakdown: LessonXpBreakdown,
    val accuracyPercent: Int,
    val elapsedSeconds: Int,
    val streakDays: Int,
    val maxCombo: Int,
    val unitTitleRu: String,
    val isOnboarding: Boolean
)

data class LessonUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val trackId: LearningTrackId = LearningTrackId.DEFAULT,
    val nodeId: String = "",
    val unitTitleRu: String = "",
    val isOnboarding: Boolean = false,
    val stepsQueue: List<LessonStepEntry> = emptyList(),
    val currentStepIndex: Int = 0,
    val initialStepCount: Int = 0,
    val completedUniqueSteps: Int = 0,
    val comboCount: Int = 0,
    val maxCombo: Int = 0,
    val mistakeCount: Int = 0,
    val audioSkippedUntilMillis: Long = 0L,
    val verdictState: LessonVerdictState = LessonVerdictState.Hidden,
    val inputState: LessonInputState = LessonInputState(),
    val elapsedSeconds: Int = 0,
    val accuracyPercent: Int = 100,
    val showExitDialog: Boolean = false,
    val aiExplainDialog: AiMistakeExplainState? = null,
    val summary: LessonSummaryState? = null
) {
    val currentEntry: LessonStepEntry?
        get() = stepsQueue.getOrNull(currentStepIndex)

    val currentStep: LessonStep?
        get() = currentEntry?.step

    val isRetryStep: Boolean
        get() = currentEntry?.isRetry == true

    val progressFraction: Float
        get() = if (initialStepCount <= 0) 0f
        else (completedUniqueSteps.toFloat() / initialStepCount.toFloat()).coerceIn(0f, 1f)

    val canCheckAnswer: Boolean
        get() {
            if (verdictState !is LessonVerdictState.Hidden) return false
            return when (currentStep) {
                is LessonStep.SelectMeaning,
                is LessonStep.DebugSnippet,
                is LessonStep.ExplainCode -> inputState.selectedOptionIndex != null
                is LessonStep.BuildPhrase -> inputState.selectedBankIndices.isNotEmpty()
                is LessonStep.MatchPairs -> false // Auto-completes when all pairs match
                is LessonStep.ListenOrSpeak -> inputState.spokenOrTypedText.isNotBlank()
                null -> false
            }
        }
}
