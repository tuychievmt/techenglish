package com.techenglish.domain.repository

import com.techenglish.domain.model.DailyQuestType
import com.techenglish.domain.model.DailyQuestsState
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonCompletionRecord
import com.techenglish.domain.model.OnboardingDraft
import com.techenglish.domain.model.TrackProgress
import com.techenglish.domain.model.Word
import kotlinx.coroutines.flow.Flow

/** Offline vocabulary source for the lesson generator (reads the seeded `words` table). */
interface LessonContentRepository {
    /** All words of the given seed categories (`categories.name`), ordered by id. */
    suspend fun getWordsByCategoryNames(categoryNames: List<String>): List<Word>
}

/** Room v8 state of the 4.0 learning path: `user_track_progress`, `daily_quests_state`, `onboarding_draft_state`. */
interface LearningPathRepository {
    fun observeActiveTrackId(): Flow<LearningTrackId?>
    suspend fun getActiveTrackId(): LearningTrackId?
    suspend fun setActiveTrack(trackId: LearningTrackId, nowMillis: Long)

    fun observeTrackProgress(trackId: LearningTrackId): Flow<TrackProgress>
    suspend fun getTrackProgress(trackId: LearningTrackId): TrackProgress
    suspend fun saveTrackProgress(progress: TrackProgress, nowMillis: Long)

    fun observeDailyQuests(dateIso: String): Flow<DailyQuestsState>
    suspend fun getDailyQuests(dateIso: String): DailyQuestsState
    suspend fun saveDailyQuests(state: DailyQuestsState, nowMillis: Long)

    /**
     * Atomically persists track progress + daily quests of a finished lesson and enqueues
     * a `LESSON_NODE_COMPLETED` event into `sync_queue`.
     */
    suspend fun recordLessonCompletion(record: LessonCompletionRecord)

    /** Atomically marks a quest as claimed and enqueues a `DAILY_QUEST_CLAIMED` event. */
    suspend fun recordQuestClaim(state: DailyQuestsState, type: DailyQuestType, nowMillis: Long)

    fun observeOnboardingDraft(): Flow<OnboardingDraft>
    suspend fun getOnboardingDraft(): OnboardingDraft
    suspend fun saveOnboardingDraft(draft: OnboardingDraft)
}
