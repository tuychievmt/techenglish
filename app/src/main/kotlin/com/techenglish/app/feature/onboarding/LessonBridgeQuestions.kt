package com.techenglish.app.feature.onboarding

import androidx.compose.runtime.Immutable
import com.techenglish.domain.model.LessonStep
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

// =========================================================================
// Bridge between the Phase 2 lesson engine and the Phase 4 `LessonScreen`.
// Until the full 6-step UI lands, every [LessonStep] is shown as a tactile multiple choice
// (or a «speak aloud» card that can be skipped), so the onboarding lesson records real outcomes.
// =========================================================================

enum class BridgeQuestionKind { CHOICE, SPEAK }

@Immutable
data class BridgeQuestion(
    val step: LessonStep,
    val kind: BridgeQuestionKind,
    val titleRu: String,
    val prompt: String,
    val code: String?,
    val codeLanguage: String?,
    val options: ImmutableList<String>,
    val correctIndex: Int,
    val explanation: String,
    val canSkipAudio: Boolean = false
) {
    val correctText: String get() = options.getOrElse(correctIndex) { "" }
}

fun LessonStep.toBridgeQuestion(): BridgeQuestion = when (this) {
    is LessonStep.SelectMeaning -> choice(
        titleRu = "Выбери перевод",
        prompt = prompt,
        options = options,
        correct = options.getOrElse(correctIndex) { "" },
        explanation = "$audioText — ${options.getOrElse(correctIndex) { "" }}"
    )

    is LessonStep.DebugSnippet -> choice(
        titleRu = "Найди исправление бага",
        prompt = "",
        code = buggyCode,
        codeLanguage = language,
        options = options,
        correct = options.getOrElse(correctIndex) { "" },
        explanation = explanation
    )

    is LessonStep.ExplainCode -> choice(
        titleRu = "Что делает этот код?",
        prompt = "",
        code = codeSnippet,
        codeLanguage = language,
        options = options,
        correct = options.getOrElse(correctIndex) { "" },
        explanation = explanation
    )

    is LessonStep.MatchPairs -> {
        val target = pairs.firstOrNull() ?: ("" to "")
        val rights = pairs.map { it.second }
        // Rotate so the right answer is not always the first tile.
        val shift = if (rights.isEmpty()) 0 else rights.size / 2
        val rotated = rights.drop(shift) + rights.take(shift)
        choice(
            titleRu = "Найди пару",
            prompt = target.first,
            options = rotated,
            correct = target.second,
            explanation = pairs.joinToString("\n") { "${it.first} — ${it.second}" }
        )
    }

    is LessonStep.BuildPhrase -> {
        val correct = targetTokens.joinToString(" ")
        val reversed = targetTokens.reversed().joinToString(" ")
        val withDistractor = (targetTokens.dropLast(1) + distractorTokens.take(1)).joinToString(" ")
        val candidates = listOf(reversed, withDistractor).filter { it != correct && it.isNotBlank() }.distinct()
        val position = if (candidates.isEmpty()) 0 else targetTokens.size % (candidates.size + 1)
        val options = candidates.toMutableList().apply { add(position, correct) }
        choice(
            titleRu = "Собери фразу",
            prompt = prompt,
            options = options,
            correct = correct,
            explanation = explanation
        )
    }

    is LessonStep.ListenOrSpeak -> BridgeQuestion(
        step = this,
        kind = BridgeQuestionKind.SPEAK,
        titleRu = "Произнеси вслух",
        prompt = prompt,
        code = null,
        codeLanguage = null,
        options = listOf(targetText).toImmutableList(),
        correctIndex = 0,
        explanation = (listOf(targetText) + acceptableVariants).distinct().joinToString(" / "),
        canSkipAudio = canSkipAudio
    )
}

private fun LessonStep.choice(
    titleRu: String,
    prompt: String,
    options: List<String>,
    correct: String,
    explanation: String,
    code: String? = null,
    codeLanguage: String? = null
): BridgeQuestion = BridgeQuestion(
    step = this,
    kind = BridgeQuestionKind.CHOICE,
    titleRu = titleRu,
    prompt = prompt,
    code = code,
    codeLanguage = codeLanguage,
    options = options.toImmutableList(),
    correctIndex = options.indexOf(correct).coerceAtLeast(0),
    explanation = explanation
)
