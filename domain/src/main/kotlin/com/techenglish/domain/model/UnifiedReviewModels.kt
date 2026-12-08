package com.techenglish.domain.model

import java.util.Locale

enum class ReviewItemSource {
    CORE_WORD,
    ACADEMIC_TERM
}

/**
 * Unified SRS review card spanning both core IT [Word] and [AcademicTerm] queues (A-07).
 */
data class UnifiedReviewItem(
    val key: String,
    val source: ReviewItemSource,
    val sourceId: Int,
    val term: String,
    val normalizedTerm: String,
    val transcription: String,
    val translation: String,
    val example: String,
    val explanationRu: String,
    val isFavorite: Boolean,
    val repetitions: Int,
    val easeFactor: Float,
    val intervalDays: Int,
    val nextReviewAt: Long
) {
    fun isDue(nowMillis: Long): Boolean = nextReviewAt <= nowMillis
}

fun Word.toUnifiedReviewItem(): UnifiedReviewItem {
    val norm = term.trim().lowercase(Locale.ROOT)
    return UnifiedReviewItem(
        key = "word:$id",
        source = ReviewItemSource.CORE_WORD,
        sourceId = id,
        term = term,
        normalizedTerm = norm,
        transcription = transcription,
        translation = translation,
        example = example,
        explanationRu = explanationRu,
        isFavorite = isFavorite,
        repetitions = repetitions,
        easeFactor = easeFactor,
        intervalDays = intervalDays,
        nextReviewAt = nextReviewAt
    )
}

fun AcademicTerm.toUnifiedReviewItem(
    language: TranslationLanguage = TranslationLanguage.RU
): UnifiedReviewItem = UnifiedReviewItem(
    key = "academic:$id",
    source = ReviewItemSource.ACADEMIC_TERM,
    sourceId = id,
    term = term,
    normalizedTerm = normalizedTerm.trim().lowercase(Locale.ROOT),
    transcription = phoneticTranscription,
    translation = displayTranslation(language),
    example = exampleEn,
    explanationRu = practicalExplanation.ifBlank { academicExplanationRu },
    isFavorite = isFavorite,
    repetitions = repetitions,
    easeFactor = easeFactor,
    intervalDays = intervalDays,
    nextReviewAt = nextReviewAt
)
