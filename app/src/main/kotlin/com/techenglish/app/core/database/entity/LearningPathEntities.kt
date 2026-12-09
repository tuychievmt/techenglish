package com.techenglish.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

/**
 * Room v8 (MIGRATION_7_8) tables of the 4.0 learning path (docs/techenglish_4_0_0.md, Фаза 2):
 * - user_track_progress: one row per IT track (active flag, completed nodes, best accuracy)
 * - daily_quests_state: one row per (local date, quest type)
 * - onboarding_draft_state: single row (id = 1) with lesson-first onboarding answers
 */

@Entity(
    tableName = "user_track_progress",
    primaryKeys = ["track_id"],
    indices = [Index(name = "idx_track_progress_active", value = ["is_active"])]
)
data class UserTrackProgressEntity(
    @ColumnInfo(name = "track_id")
    val trackId: String,
    @ColumnInfo(name = "is_active", defaultValue = "0")
    val isActive: Boolean = false,
    @ColumnInfo(name = "current_node_id")
    val currentNodeId: String? = null,
    /** Comma-separated path node ids, e.g. `backend-u1-n1,backend-u1-n2`. */
    @ColumnInfo(name = "completed_node_ids", defaultValue = "''")
    val completedNodeIds: String = "",
    @ColumnInfo(name = "best_accuracy_percent", defaultValue = "0")
    val bestAccuracyPercent: Int = 0,
    @ColumnInfo(name = "lessons_completed", defaultValue = "0")
    val lessonsCompleted: Int = 0,
    @ColumnInfo(name = "total_xp_earned", defaultValue = "0")
    val totalXpEarned: Int = 0,
    @ColumnInfo(name = "completed_at", defaultValue = "0")
    val completedAt: Long = 0L,
    @ColumnInfo(name = "updated_at", defaultValue = "0")
    val updatedAt: Long = 0L
)

@Entity(
    tableName = "daily_quests_state",
    primaryKeys = ["quest_date", "quest_type"]
)
data class DailyQuestStateEntity(
    /** Local date `YYYY-MM-DD`. */
    @ColumnInfo(name = "quest_date")
    val questDate: String,
    @ColumnInfo(name = "quest_type")
    val questType: String,
    @ColumnInfo(name = "progress", defaultValue = "0")
    val progress: Int = 0,
    @ColumnInfo(name = "target")
    val target: Int,
    @ColumnInfo(name = "reward_xp")
    val rewardXp: Int,
    @ColumnInfo(name = "claimed", defaultValue = "0")
    val claimed: Boolean = false,
    @ColumnInfo(name = "updated_at", defaultValue = "0")
    val updatedAt: Long = 0L
)

@Entity(
    tableName = "onboarding_draft_state",
    primaryKeys = ["id"]
)
data class OnboardingDraftEntity(
    @ColumnInfo(name = "id")
    val id: Int = SINGLETON_ID,
    @ColumnInfo(name = "track_id")
    val trackId: String? = null,
    @ColumnInfo(name = "level", defaultValue = "''")
    val level: String = "",
    @ColumnInfo(name = "goal", defaultValue = "''")
    val goal: String = "",
    @ColumnInfo(name = "referral_source", defaultValue = "''")
    val referralSource: String = "",
    @ColumnInfo(name = "pace", defaultValue = "''")
    val pace: String = "",
    @ColumnInfo(name = "first_lesson_completed", defaultValue = "0")
    val firstLessonCompleted: Boolean = false,
    @ColumnInfo(name = "first_lesson_node_id")
    val firstLessonNodeId: String? = null,
    @ColumnInfo(name = "updated_at", defaultValue = "0")
    val updatedAt: Long = 0L
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
