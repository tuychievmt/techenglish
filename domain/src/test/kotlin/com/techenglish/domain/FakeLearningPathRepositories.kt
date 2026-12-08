package com.techenglish.domain

import com.techenglish.domain.model.DailyQuestType
import com.techenglish.domain.model.DailyQuestsState
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonCompletionRecord
import com.techenglish.domain.model.OnboardingDraft
import com.techenglish.domain.model.TrackProgress
import com.techenglish.domain.model.Word
import com.techenglish.domain.repository.LearningPathRepository
import com.techenglish.domain.repository.LessonContentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeLessonContentRepository(private val words: List<Word>) : LessonContentRepository {
    override suspend fun getWordsByCategoryNames(categoryNames: List<String>): List<Word> =
        words.filter { it.categoryName in categoryNames }.sortedBy { it.id }
}

class FakeLearningPathRepository : LearningPathRepository {
    private val progress = MutableStateFlow<Map<LearningTrackId, TrackProgress>>(emptyMap())
    private val quests = MutableStateFlow<Map<String, DailyQuestsState>>(emptyMap())
    private val draft = MutableStateFlow(OnboardingDraft())

    val completions = mutableListOf<LessonCompletionRecord>()
    val questClaims = mutableListOf<Pair<DailyQuestType, Long>>()

    override fun observeActiveTrackId(): Flow<LearningTrackId?> =
        progress.map { map -> map.values.firstOrNull { it.isActive }?.trackId }

    override suspend fun getActiveTrackId(): LearningTrackId? =
        progress.value.values.firstOrNull { it.isActive }?.trackId

    override suspend fun setActiveTrack(trackId: LearningTrackId, nowMillis: Long) {
        saveTrackProgress(getTrackProgress(trackId).copy(isActive = true), nowMillis)
    }

    override fun observeTrackProgress(trackId: LearningTrackId): Flow<TrackProgress> =
        progress.map { it[trackId] ?: TrackProgress(trackId) }

    override suspend fun getTrackProgress(trackId: LearningTrackId): TrackProgress =
        progress.value[trackId] ?: TrackProgress(trackId)

    override suspend fun saveTrackProgress(progress: TrackProgress, nowMillis: Long) {
        val others = this.progress.value.mapValues { (id, p) ->
            if (progress.isActive && id != progress.trackId) p.copy(isActive = false) else p
        }
        this.progress.value = others + (progress.trackId to progress)
    }

    override fun observeDailyQuests(dateIso: String): Flow<DailyQuestsState> =
        quests.map { it[dateIso] ?: DailyQuestsState.fresh(dateIso) }

    override suspend fun getDailyQuests(dateIso: String): DailyQuestsState =
        quests.value[dateIso] ?: DailyQuestsState.fresh(dateIso)

    override suspend fun saveDailyQuests(state: DailyQuestsState, nowMillis: Long) {
        quests.value = quests.value + (state.dateIso to state)
    }

    override suspend fun recordLessonCompletion(record: LessonCompletionRecord) {
        completions += record
        saveTrackProgress(record.updatedProgress, record.completedAtMillis)
        saveDailyQuests(record.updatedQuests, record.completedAtMillis)
    }

    override suspend fun recordQuestClaim(state: DailyQuestsState, type: DailyQuestType, nowMillis: Long) {
        questClaims += type to nowMillis
        saveDailyQuests(state, nowMillis)
    }

    override fun observeOnboardingDraft(): Flow<OnboardingDraft> = draft

    override suspend fun getOnboardingDraft(): OnboardingDraft = draft.value

    override suspend fun saveOnboardingDraft(draft: OnboardingDraft) {
        this.draft.value = draft
    }
}
