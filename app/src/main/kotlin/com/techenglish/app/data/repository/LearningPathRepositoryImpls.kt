package com.techenglish.app.data.repository

import androidx.room.withTransaction
import com.techenglish.app.core.database.TechEnglishDatabase
import com.techenglish.app.core.database.dao.LearningPathDao
import com.techenglish.app.core.database.dao.SyncQueueDao
import com.techenglish.app.core.database.dao.WordDao
import com.techenglish.app.core.database.entity.SyncQueueEntity
import com.techenglish.app.data.mapper.toDailyQuestsState
import com.techenglish.app.data.mapper.toDomain
import com.techenglish.app.data.mapper.toEntities
import com.techenglish.app.data.mapper.toEntity
import com.techenglish.domain.model.DailyQuestType
import com.techenglish.domain.model.DailyQuestsState
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonCompletionRecord
import com.techenglish.domain.model.OnboardingDraft
import com.techenglish.domain.model.SyncEventType
import com.techenglish.domain.model.TrackProgress
import com.techenglish.domain.model.Word
import com.techenglish.domain.repository.LearningPathRepository
import com.techenglish.domain.repository.LessonContentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LessonContentRepositoryImpl @Inject constructor(
    private val wordDao: WordDao
) : LessonContentRepository {
    override suspend fun getWordsByCategoryNames(categoryNames: List<String>): List<Word> =
        if (categoryNames.isEmpty()) emptyList() else wordDao.getWordsByCategoryNames(categoryNames).map { it.toDomain() }
}

@Singleton
class LearningPathRepositoryImpl @Inject constructor(
    private val database: TechEnglishDatabase,
    private val learningPathDao: LearningPathDao,
    private val syncQueueDao: SyncQueueDao
) : LearningPathRepository {

    override fun observeActiveTrackId(): Flow<LearningTrackId?> =
        learningPathDao.observeActiveTrackId().map { LearningTrackId.fromRaw(it) }

    override suspend fun getActiveTrackId(): LearningTrackId? =
        LearningTrackId.fromRaw(learningPathDao.getActiveTrackId())

    override suspend fun setActiveTrack(trackId: LearningTrackId, nowMillis: Long) {
        database.withTransaction {
            learningPathDao.deactivateOtherTracks(trackId.name, nowMillis)
            val current = getTrackProgress(trackId)
            learningPathDao.upsertTrackProgress(current.copy(isActive = true).toEntity(nowMillis))
        }
    }

    override fun observeTrackProgress(trackId: LearningTrackId): Flow<TrackProgress> =
        learningPathDao.observeTrackProgress(trackId.name).map { it?.toDomain() ?: TrackProgress(trackId) }

    override suspend fun getTrackProgress(trackId: LearningTrackId): TrackProgress =
        learningPathDao.getTrackProgress(trackId.name)?.toDomain() ?: TrackProgress(trackId)

    override suspend fun saveTrackProgress(progress: TrackProgress, nowMillis: Long) {
        database.withTransaction {
            if (progress.isActive) learningPathDao.deactivateOtherTracks(progress.trackId.name, nowMillis)
            learningPathDao.upsertTrackProgress(progress.toEntity(nowMillis))
        }
    }

    override fun observeDailyQuests(dateIso: String): Flow<DailyQuestsState> =
        learningPathDao.observeQuests(dateIso).map { it.toDailyQuestsState(dateIso) }

    override suspend fun getDailyQuests(dateIso: String): DailyQuestsState =
        learningPathDao.getQuests(dateIso).toDailyQuestsState(dateIso)

    override suspend fun saveDailyQuests(state: DailyQuestsState, nowMillis: Long) {
        database.withTransaction {
            learningPathDao.upsertQuests(state.toEntities(nowMillis))
            learningPathDao.pruneQuestsBefore(retentionCutoff(state.dateIso))
        }
    }

    override suspend fun recordLessonCompletion(record: LessonCompletionRecord) {
        val payload = buildJsonObject {
            put("trackId", record.trackId.name)
            put("nodeId", record.nodeId)
            put("nodeType", record.nodeType.name)
            put("xp", record.xpEarned)
            put("accuracy", record.accuracyPercent)
            put("maxCombo", record.maxCombo)
            put("completedNodes", record.updatedProgress.completedNodeIds.size)
        }.toString()
        database.withTransaction {
            saveTrackProgress(record.updatedProgress, record.completedAtMillis)
            saveDailyQuests(record.updatedQuests, record.completedAtMillis)
            enqueue(SyncEventType.LESSON_NODE_COMPLETED, payload, record.completedAtMillis, record.sessionDurationMs)
        }
    }

    override suspend fun recordQuestClaim(state: DailyQuestsState, type: DailyQuestType, nowMillis: Long) {
        val payload = buildJsonObject {
            put("date", state.dateIso)
            put("quest", type.name)
            put("xp", state.quest(type).rewardXp)
        }.toString()
        database.withTransaction {
            saveDailyQuests(state, nowMillis)
            enqueue(SyncEventType.DAILY_QUEST_CLAIMED, payload, nowMillis, DEFAULT_SESSION_MS)
        }
    }

    override fun observeOnboardingDraft(): Flow<OnboardingDraft> =
        learningPathDao.observeOnboardingDraft().map { it?.toDomain() ?: OnboardingDraft() }

    override suspend fun getOnboardingDraft(): OnboardingDraft =
        learningPathDao.getOnboardingDraft()?.toDomain() ?: OnboardingDraft()

    override suspend fun saveOnboardingDraft(draft: OnboardingDraft) {
        learningPathDao.upsertOnboardingDraft(draft.toEntity())
    }

    /** Plain outbox events: never `ROOM_MESSAGE_OUTBOX`, so CloudSyncEngine sends them to `/v1/sync`. */
    private suspend fun enqueue(type: SyncEventType, payload: String, createdAt: Long, sessionDurationMs: Long) {
        syncQueueDao.enqueue(
            SyncQueueEntity(
                eventId = UUID.randomUUID().toString(),
                eventType = type.name,
                payloadJson = payload,
                createdAt = createdAt,
                syncStatus = "PENDING",
                sessionDurationMs = sessionDurationMs
            )
        )
    }

    private fun retentionCutoff(dateIso: String): String =
        runCatching { java.time.LocalDate.parse(dateIso).minusDays(QUEST_RETENTION_DAYS).toString() }.getOrDefault(dateIso)

    companion object {
        const val QUEST_RETENTION_DAYS = 30L
        const val DEFAULT_SESSION_MS = 3_000L
    }
}
