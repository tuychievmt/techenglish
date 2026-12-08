package com.techenglish.app.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LeaderboardRowDto(
    val rank: Int,
    @SerialName("user_id") val userId: String,
    val username: String,
    @SerialName("avatar_key") val avatarKey: String = "preset_terminal",
    @SerialName("rank_title") val rankTitle: String,
    val league: String,
    @SerialName("tech_stack") val techStack: String = "",
    @SerialName("weekly_xp") val weeklyXp: Int = 0,
    @SerialName("total_xp") val totalXp: Int = 0,
    @SerialName("is_current_user") val isCurrentUser: Boolean = false
)

@Serializable
data class LeaderboardResponseDto(
    val tab: String,
    @SerialName("top_10") val top10: List<LeaderboardRowDto> = emptyList(),
    @SerialName("current_user_entry") val currentUserEntry: LeaderboardRowDto? = null
)

@Serializable
data class FriendRowDto(
    @SerialName("user_id") val userId: String,
    val username: String,
    @SerialName("avatar_key") val avatarKey: String = "preset_terminal",
    @SerialName("rank_title") val rankTitle: String,
    @SerialName("streak_days") val streakDays: Int = 0,
    @SerialName("accepts_pings") val acceptsPings: Boolean = true,
    @SerialName("last_pinged_at_ms") val lastPingedAtMs: Long = 0L
)

@Serializable
data class FriendsListResponseDto(
    val friends: List<FriendRowDto> = emptyList()
)

@Serializable
data class FeedItemDto(
    val id: String,
    @SerialName("actor_user_id") val actorUserId: String,
    @SerialName("actor_username") val actorUsername: String,
    @SerialName("summary_ru") val summaryRu: String,
    @SerialName("reaction_count") val reactionCount: Int = 0,
    @SerialName("user_reacted") val userReacted: Boolean = false,
    @SerialName("created_at_ms") val createdAtMs: Long = 0L
)

@Serializable
data class FeedResponseDto(
    val items: List<FeedItemDto> = emptyList()
)

@Serializable
data class FeedReactResponseDto(
    val id: String = "",
    @SerialName("reaction_count") val reactionCount: Int = 0,
    @SerialName("user_reacted") val userReacted: Boolean = true
)

@Serializable
data class ModerationReportBodyDto(
    @SerialName("target_type") val targetType: String = "PROFILE",
    @SerialName("target_id") val targetId: String,
    val reason: String
)

@Serializable
data class AddFriendBodyDto(val username: String)

@Serializable
data class ProfileBadgeDto(
    val id: String = "",
    @SerialName("title_ru") val titleRu: String = "",
    val unlocked: Boolean = false
)

@Serializable
data class ProfileResponseDto(
    @SerialName("user_id") val userId: String = "",
    val username: String = "",
    @SerialName("display_name") val displayName: String = "",
    @SerialName("avatar_key") val avatarKey: String = "preset_terminal",
    @SerialName("status_text") val statusText: String = "",
    @SerialName("tech_stack") val techStack: List<String> = emptyList(),
    @SerialName("github_url") val githubUrl: String = "",
    @SerialName("telegram_handle") val telegramHandle: String = "",
    @SerialName("rank_title") val rankTitle: String = "Intern Developer",
    @SerialName("total_xp") val totalXp: Int = 0,
    @SerialName("streak_days") val streakDays: Int = 0,
    val league: String = "BRONZE",
    @SerialName("accepts_pings") val acceptsPings: Boolean = true,
    val badges: List<ProfileBadgeDto> = emptyList()
)

@Serializable
data class ProfileUpdateBodyDto(
    val username: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("avatar_key") val avatarKey: String? = null,
    @SerialName("status_text") val statusText: String? = null,
    @SerialName("tech_stack") val techStack: List<String>? = null,
    @SerialName("github_url") val githubUrl: String? = null,
    @SerialName("telegram_handle") val telegramHandle: String? = null,
    @SerialName("accepts_pings") val acceptsPings: Boolean? = null
)

// Stage 4A DTOs (ФТ-13.1 Comments/Mnemonics & ФТ-13.2 Community Decks)

@Serializable
data class CommentItemDto(
    val id: String,
    @SerialName("target_type") val targetType: String,
    @SerialName("target_id") val targetId: Int,
    @SerialName("author_user_id") val authorUserId: String,
    @SerialName("author_username") val authorUsername: String,
    @SerialName("author_rank_title") val authorRankTitle: String = "Intern Developer",
    val body: String,
    val upvotes: Int = 0,
    val downvotes: Int = 0,
    @SerialName("user_vote") val userVote: Int = 0,
    @SerialName("created_at_ms") val createdAtMs: Long = 0L
)

@Serializable
data class CommentsListResponseDto(
    val items: List<CommentItemDto> = emptyList()
)

@Serializable
data class CreateCommentBodyDto(
    @SerialName("target_type") val targetType: String,
    @SerialName("target_id") val targetId: Int,
    val body: String
)

@Serializable
data class VoteCommentBodyDto(val vote: Int)

@Serializable
data class CommunityDeckTermDto(
    val term: String,
    val transcription: String = "",
    val translation: String,
    val example: String = "",
    @SerialName("explanation_ru") val explanationRu: String = ""
)

@Serializable
data class CommunityDeckSummaryDto(
    val id: String,
    val title: String,
    val description: String = "",
    val tags: List<String> = emptyList(),
    @SerialName("author_user_id") val authorUserId: String,
    @SerialName("author_username") val authorUsername: String,
    val rating: Float = 0.0f,
    @SerialName("downloads_count") val downloadsCount: Int = 0,
    @SerialName("term_count") val termCount: Int = 0,
    @SerialName("created_at_ms") val createdAtMs: Long = 0L
)

@Serializable
data class CommunityDecksListResponseDto(
    val decks: List<CommunityDeckSummaryDto> = emptyList()
)

@Serializable
data class PublishDeckBodyDto(
    val title: String,
    val description: String = "",
    val tags: List<String> = emptyList(),
    val terms: List<CommunityDeckTermDto> = emptyList()
)

@Serializable
data class DownloadDeckResponseDto(
    @SerialName("deck_id") val deckId: String,
    val title: String,
    @SerialName("downloads_count") val downloadsCount: Int = 0,
    val terms: List<CommunityDeckTermDto> = emptyList()
)

@Serializable
data class RateDeckBodyDto(val stars: Int)

@Serializable
data class RateDeckResponseDto(
    @SerialName("deck_id") val deckId: String,
    val rating: Float
)

// Stage 4B Social DTOs (Squads ФТ-14.4, Crowdsourcing ФТ-14.3)

@Serializable
data class SquadMemberDto(
    @SerialName("user_id") val userId: String,
    val username: String,
    @SerialName("rank_title") val rankTitle: String,
    @SerialName("weekly_xp") val weeklyXp: Int = 0
)

@Serializable
data class SquadDto(
    val id: String,
    val name: String,
    @SerialName("invite_code") val inviteCode: String,
    @SerialName("weekly_goal_xp") val weeklyGoalXp: Int = 1000,
    @SerialName("current_week_xp") val currentWeekXp: Int = 0,
    @SerialName("next_week_bonus_multiplier") val nextWeekBonusMultiplier: Float = 1.0f,
    @SerialName("is_active_for_challenge") val isActiveForChallenge: Boolean = false,
    val members: List<SquadMemberDto> = emptyList()
)

@Serializable
data class MySquadResponseDto(val squad: SquadDto? = null)

@Serializable
data class CreateSquadBodyDto(
    val name: String,
    @SerialName("weekly_goal_xp") val weeklyGoalXp: Int = 1000
)

@Serializable
data class JoinSquadBodyDto(@SerialName("invite_code") val inviteCode: String)

@Serializable
data class CrowdsourceEligibilityResponseDto(
    @SerialName("is_eligible") val isEligible: Boolean = false,
    @SerialName("meets_rank_middle_plus") val meetsRankMiddlePlus: Boolean = false,
    @SerialName("meets_account_age_14_days") val meetsAccountAge14Days: Boolean = false,
    @SerialName("meets_learned_terms_100") val meetsLearnedTerms100: Boolean = false,
    @SerialName("meets_zero_confirmed_reports") val meetsZeroConfirmedReports: Boolean = true,
    @SerialName("total_xp") val totalXp: Int = 0,
    @SerialName("account_age_days") val accountAgeDays: Int = 0,
    @SerialName("learned_terms_count") val learnedTermsCount: Int = 0,
    @SerialName("confirmed_reports") val confirmedReports: Int = 0,
    @SerialName("unmet_reasons_ru") val unmetReasonsRu: List<String> = emptyList()
)

@Serializable
data class DictionaryPrDto(
    val id: String,
    val term: String,
    @SerialName("proposed_translation_ru") val proposedTranslationRu: String = "",
    @SerialName("proposed_translation_tg") val proposedTranslationTg: String = "",
    @SerialName("proposed_definition_ru") val proposedDefinitionRu: String = "",
    @SerialName("source_reference") val sourceReference: String = "",
    @SerialName("author_username") val authorUsername: String = "",
    val status: String = "OPEN",
    val upvotes: Int = 0,
    val downvotes: Int = 0,
    @SerialName("license_accepted") val licenseAccepted: Boolean = true,
    @SerialName("created_at_ms") val createdAtMs: Long = 0L
)

@Serializable
data class DictionaryPrListResponseDto(val items: List<DictionaryPrDto> = emptyList())

@Serializable
data class SubmitDictionaryPrBodyDto(
    val term: String,
    @SerialName("proposed_translation_ru") val proposedTranslationRu: String,
    @SerialName("proposed_translation_tg") val proposedTranslationTg: String,
    @SerialName("proposed_definition_ru") val proposedDefinitionRu: String,
    @SerialName("source_reference") val sourceReference: String,
    @SerialName("license_accepted") val licenseAccepted: Boolean
)
