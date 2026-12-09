package com.techenglish.app.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AiQuotaResponseDto(
    @SerialName("daily_limit") val dailyLimit: Int = 15,
    @SerialName("used_today") val usedToday: Int = 0,
    @SerialName("remaining_today") val remainingToday: Int = 15
)

@Serializable
data class AiInterviewRequestDto(
    val role: String,
    val level: String,
    @SerialName("question_en") val questionEn: String,
    @SerialName("user_answer_text") val userAnswerText: String,
    @SerialName("turn_index") val turnIndex: Int = 0,
    @SerialName("consent_accepted") val consentAccepted: Boolean = true
)

@Serializable
data class AiInterviewResponseDto(
    val provider: String? = null,
    @SerialName("is_fallback") val isFallback: Boolean? = null,
    @SerialName("fallback_reason") val fallbackReason: String? = null,
    @SerialName("question_en") val questionEn: String = "",
    @SerialName("english_score") val englishScore: Int = 80,
    @SerialName("technical_score") val technicalScore: Int = 80,
    @SerialName("feedback_ru") val feedbackRu: String = "",
    @SerialName("improved_answer_en") val improvedAnswerEn: String = "",
    @SerialName("next_question_en") val nextQuestionEn: String = "",
    @SerialName("remaining_daily_quota") val remainingDailyQuota: Int = 14
)

@Serializable
data class AiCodeReviewRequestDto(
    @SerialName("draft_text") val draftText: String,
    val context: String = "pull_request",
    @SerialName("consent_accepted") val consentAccepted: Boolean = true
)

@Serializable
data class AiCodeReviewResponseDto(
    val provider: String? = null,
    @SerialName("is_fallback") val isFallback: Boolean? = null,
    @SerialName("fallback_reason") val fallbackReason: String? = null,
    @SerialName("tone_assessment_ru") val toneAssessmentRu: String = "",
    @SerialName("improved_english_text") val improvedEnglishText: String = "",
    @SerialName("key_suggestions_ru") val keySuggestionsRu: List<String> = emptyList(),
    @SerialName("remaining_daily_quota") val remainingDailyQuota: Int = 14
)

/** 4.0.0 «Почему? (AI)»: `POST /v1/ai/explain-mistake`. `stepType` is a LessonStep name, e.g. `SelectMeaning`. */
@Serializable
data class ExplainMistakeRequestDto(
    @SerialName("track_id") val trackId: String,
    @SerialName("step_type") val stepType: String,
    val prompt: String,
    @SerialName("user_answer") val userAnswer: String,
    @SerialName("correct_answer") val correctAnswer: String,
    val locale: String = "ru"
)

@Serializable
data class ExplainMistakeResponseDto(
    val provider: String? = null,
    @SerialName("is_fallback") val isFallback: Boolean? = null,
    @SerialName("fallback_reason") val fallbackReason: String? = null,
    val explanation: String = "",
    @SerialName("why_wrong") val whyWrong: String = "",
    val rule: String = "",
    val example: String = "",
    val locale: String = "ru",
    @SerialName("remaining_daily_quota") val remainingDailyQuota: Int = 0
)
