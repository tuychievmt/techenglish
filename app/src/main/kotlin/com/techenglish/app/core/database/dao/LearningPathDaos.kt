package com.techenglish.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.techenglish.app.core.database.entity.DailyQuestStateEntity
import com.techenglish.app.core.database.entity.OnboardingDraftEntity
import com.techenglish.app.core.database.entity.UserTrackProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LearningPathDao {
    // user_track_progress
    @Query("SELECT * FROM user_track_progress WHERE track_id = :trackId LIMIT 1")
    fun observeTrackProgress(trackId: String): Flow<UserTrackProgressEntity?>

    @Query("SELECT * FROM user_track_progress WHERE track_id = :trackId LIMIT 1")
    suspend fun getTrackProgress(trackId: String): UserTrackProgressEntity?

    @Query("SELECT track_id FROM user_track_progress WHERE is_active = 1 LIMIT 1")
    fun observeActiveTrackId(): Flow<String?>

    @Query("SELECT track_id FROM user_track_progress WHERE is_active = 1 LIMIT 1")
    suspend fun getActiveTrackId(): String?

    @Query("UPDATE user_track_progress SET is_active = 0, updated_at = :nowMillis WHERE is_active = 1 AND track_id != :trackId")
    suspend fun deactivateOtherTracks(trackId: String, nowMillis: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackProgress(entity: UserTrackProgressEntity)

    // daily_quests_state
    @Query("SELECT * FROM daily_quests_state WHERE quest_date = :dateIso")
    fun observeQuests(dateIso: String): Flow<List<DailyQuestStateEntity>>

    @Query("SELECT * FROM daily_quests_state WHERE quest_date = :dateIso")
    suspend fun getQuests(dateIso: String): List<DailyQuestStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuests(entities: List<DailyQuestStateEntity>)

    @Query("DELETE FROM daily_quests_state WHERE quest_date < :beforeDateIso")
    suspend fun pruneQuestsBefore(beforeDateIso: String)

    // onboarding_draft_state
    @Query("SELECT * FROM onboarding_draft_state WHERE id = 1 LIMIT 1")
    fun observeOnboardingDraft(): Flow<OnboardingDraftEntity?>

    @Query("SELECT * FROM onboarding_draft_state WHERE id = 1 LIMIT 1")
    suspend fun getOnboardingDraft(): OnboardingDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOnboardingDraft(entity: OnboardingDraftEntity)
}
