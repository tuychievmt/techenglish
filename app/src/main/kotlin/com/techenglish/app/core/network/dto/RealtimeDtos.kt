package com.techenglish.app.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WsTicketResponseDto(
    val ticket: String,
    @SerialName("expires_in_seconds") val expiresInSeconds: Int = 30
)

@Serializable
data class RoomMessageDto(
    val id: String = "",
    @SerialName("room_slug") val roomSlug: String = "",
    @SerialName("author_user_id") val authorUserId: String = "",
    @SerialName("author_username") val authorUsername: String = "",
    @SerialName("author_rank_title") val authorRankTitle: String = "Developer",
    val body: String = "",
    @SerialName("created_at_ms") val createdAtMs: Long = 0L
)

@Serializable
data class RoomMessagesListResponseDto(val messages: List<RoomMessageDto> = emptyList())

@Serializable
data class PostRoomMessageBodyDto(val body: String)

enum class WsConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

@Serializable
data class PvpQuestionDto(
    val id: String,
    @SerialName("prompt_en") val promptEn: String,
    val options: List<String> = emptyList(),
    @SerialName("correct_option_index") val correctOptionIndex: Int = -1,
    @SerialName("category_tag") val categoryTag: String = "VOCAB"
)

@Serializable
data class PvpWsEventDto(
    val type: String = "",
    @SerialName("match_id") val matchId: String = "",
    val mode: String = "",
    @SerialName("question_index") val questionIndex: Int = -1,
    @SerialName("is_correct") val isCorrect: Boolean = false,
    @SerialName("correct_option_index") val correctOptionIndex: Int = -1,
    val score: Int = 0,
    val questions: List<PvpQuestionDto> = emptyList()
)

@Serializable
data class PvpMatchmakeBodyDto(@SerialName("force_training_fallback") val forceTrainingFallback: Boolean = false)

@Serializable
data class PvpMatchmakeResponseDto(
    @SerialName("match_id") val matchId: String,
    val mode: String = "TRAINING_FALLBACK",
    val state: String = "IN_PROGRESS",
    @SerialName("awards_ranked_points") val awardsRankedPoints: Boolean = false,
    @SerialName("round_duration_seconds") val roundDurationSeconds: Int = 60,
    val questions: List<PvpQuestionDto> = emptyList()
)

@Serializable
data class PvpSubmitBodyDto(val answers: List<Int> = emptyList())

@Serializable
data class PvpSubmitResponseDto(
    @SerialName("match_id") val matchId: String,
    val mode: String,
    val state: String,
    @SerialName("player_score") val playerScore: Int = 0,
    @SerialName("total_questions") val totalQuestions: Int = 8,
    @SerialName("ranked_xp_awarded") val rankedXpAwarded: Int = 0,
    @SerialName("rating_delta") val ratingDelta: Int = 0
)

@Serializable
data class PvpDisconnectBodyDto(val reason: String = "network_drop")

@Serializable
data class PeerReviewCaseDto(
    @SerialName("case_id") val caseId: String,
    @SerialName("date_iso") val dateIso: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("prompt_en") val promptEn: String,
    @SerialName("prompt_ru") val promptRu: String,
    @SerialName("target_sentences_count") val targetSentencesCount: Int = 3,
    @SerialName("voice_max_seconds") val voiceMaxSeconds: Int = 20,
    @SerialName("voice_ttl_days") val voiceTtlDays: Int = 30
)

@Serializable
data class PeerReviewFeedbackDto(
    val id: String,
    @SerialName("reviewer_username") val reviewerUsername: String,
    @SerialName("reviewer_rank_title") val reviewerRankTitle: String = "Developer",
    @SerialName("rating_stars") val ratingStars: Int = 5,
    @SerialName("comment_text") val commentText: String,
    @SerialName("created_at_ms") val createdAtMs: Long = 0L
)

@Serializable
data class PeerReviewSubmissionDto(
    val id: String,
    @SerialName("case_id") val caseId: String,
    @SerialName("author_user_id") val authorUserId: String,
    @SerialName("author_username") val authorUsername: String,
    @SerialName("author_rank_title") val authorRankTitle: String = "Developer",
    @SerialName("text_response") val textResponse: String = "",
    @SerialName("has_voice_clip") val hasVoiceClip: Boolean = false,
    @SerialName("voice_duration_seconds") val voiceDurationSeconds: Int = 0,
    @SerialName("voice_expires_at_ms") val voiceExpiresAtMs: Long = 0L,
    @SerialName("created_at_ms") val createdAtMs: Long = 0L,
    val feedback: List<PeerReviewFeedbackDto> = emptyList()
)

@Serializable
data class PeerReviewSubmissionsResponseDto(val items: List<PeerReviewSubmissionDto> = emptyList())

@Serializable
data class PeerReviewSubmitBodyDto(
    @SerialName("case_id") val caseId: String,
    @SerialName("text_response") val textResponse: String,
    @SerialName("voice_base64") val voiceBase64: String? = null,
    @SerialName("voice_duration_seconds") val voiceDurationSeconds: Int = 0,
    @SerialName("voice_content_type") val voiceContentType: String = "audio/mp4"
)

@Serializable
data class PeerReviewFeedbackBodyDto(
    @SerialName("rating_stars") val ratingStars: Int,
    @SerialName("comment_text") val commentText: String
)

@Serializable
data class PeerReviewVoiceUrlResponseDto(
    @SerialName("submission_id") val submissionId: String = "",
    @SerialName("voice_url") val voiceUrl: String = "",
    @SerialName("download_url") val legacyDownloadUrl: String = "",
    @SerialName("expires_in_seconds") val expiresInSeconds: Int = 300
) {
    val downloadUrl: String
        get() = voiceUrl.ifBlank { legacyDownloadUrl }
}
