package com.techenglish.app.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SyncEventBodyDto(
    @SerialName("event_id") val eventId: String,
    @SerialName("event_type") val eventType: String,
    @SerialName("client_reported_xp") val clientReportedXp: Int,
    @SerialName("client_timestamp_ms") val clientTimestampMs: Long,
    @SerialName("session_duration_ms") val sessionDurationMs: Long = 3000L,
    @SerialName("is_correct") val isCorrect: Boolean = true,
    @SerialName("payload_json") val payloadJson: String = "{}"
)

@Serializable
data class Sm2ItemPayloadDto(
    @SerialName("normalized_term") val normalizedTerm: String,
    val repetitions: Int,
    @SerialName("ease_factor") val easeFactor: Float,
    @SerialName("interval_days") val intervalDays: Int,
    @SerialName("next_review_at_ms") val nextReviewAtMs: Long,
    @SerialName("client_timestamp_ms") val clientTimestampMs: Long
)

@Serializable
data class Sm2StateRemoteDto(
    @SerialName("normalized_term") val normalizedTerm: String,
    val repetitions: Int,
    @SerialName("ease_factor") val easeFactor: Float,
    @SerialName("interval_days") val intervalDays: Int,
    @SerialName("next_review_at_ms") val nextReviewAtMs: Long,
    @SerialName("client_timestamp_ms") val clientTimestampMs: Long,
    @SerialName("server_received_ms") val serverReceivedMs: Long = 0L
)

@Serializable
data class SyncStateResponseDto(
    @SerialName("user_id") val userId: String = "",
    @SerialName("server_total_xp") val serverTotalXp: Int = 0,
    @SerialName("rank_title") val rankTitle: String = "",
    val league: String = "BRONZE",
    @SerialName("sm2_states") val sm2States: List<Sm2StateRemoteDto> = emptyList(),
    @SerialName("favorite_terms") val favoriteTerms: List<String> = emptyList(),
    @SerialName("custom_words") val customWords: Map<String, String> = emptyMap()
)

@Serializable
data class SyncBatchBodyDto(
    val events: List<SyncEventBodyDto> = emptyList(),
    @SerialName("sm2_updates") val sm2Updates: List<Sm2ItemPayloadDto> = emptyList(),
    @SerialName("favorite_terms") val favoriteTerms: List<String> = emptyList(),
    @SerialName("custom_words") val customWords: Map<String, String> = emptyMap(),
    @SerialName("play_integrity_token") val playIntegrityToken: String? = null,
    @SerialName("play_integrity_nonce") val playIntegrityNonce: String? = null,
    @SerialName("sync_mode") val syncMode: String = "ranked"
)

@Serializable
data class RejectedSyncEventDto(
    @SerialName("event_id") val eventId: String = "",
    val reason: String = ""
)

@Serializable
data class SyncBatchResponseDto(
    @SerialName("accepted_event_ids") val acceptedEventIds: List<String> = emptyList(),
    @SerialName("duplicate_event_ids") val duplicateEventIds: List<String> = emptyList(),
    @SerialName("rejected_events") val rejectedEvents: List<RejectedSyncEventDto> = emptyList(),
    @SerialName("awarded_xp") val awardedXp: Int = 0,
    @SerialName("server_total_xp") val serverTotalXp: Int = 0,
    @SerialName("tampering_flags") val tamperingFlags: Int = 0,
    @SerialName("sm2_updated") val sm2Updated: Int = 0,
    @SerialName("sm2_conflicts_kept_existing") val sm2ConflictsKeptExisting: Int = 0
)

@Serializable
data class IntegrityNonceResponseDto(
    val nonce: String = "",
    @SerialName("expires_in_seconds") val expiresInSeconds: Int = 300
)

@Serializable
data class OtaPackManifestItemDto(
    @SerialName("pack_id") val packId: String,
    val version: Int,
    @SerialName("title_ru") val titleRu: String,
    val domain: String = "",
    @SerialName("item_count") val itemCount: Int = 0,
    @SerialName("sha256_hex") val sha256Hex: String,
    @SerialName("data_only") val dataOnly: Boolean = true,
    @SerialName("download_url") val downloadUrl: String? = null
)

@Serializable
data class OtaManifestResponseDto(
    val packs: List<OtaPackManifestItemDto> = emptyList()
)

@Serializable
data class OtaPackDownloadDto(
    @SerialName("pack_id") val packId: String,
    @SerialName("sha256_hex") val sha256Hex: String,
    @SerialName("payload_json") val payloadJson: String
)

@Serializable
data class AppVersionMetadataDto(
    @SerialName("latest_version_code") val latestVersionCode: Int = 0,
    @SerialName("latest_version_name") val latestVersionName: String = "",
    @SerialName("min_supported_version_code") val minSupportedVersionCode: Int = 0,
    @SerialName("force_update") val forceUpdate: Boolean = false,
    @SerialName("apk_url") val apkUrl: String = "",
    @SerialName("apk_sha256") val apkSha256: String = "",
    @SerialName("changelog_ru") val changelogRu: String = ""
)
