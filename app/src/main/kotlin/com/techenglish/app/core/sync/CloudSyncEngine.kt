package com.techenglish.app.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.techenglish.app.BuildConfig
import com.techenglish.app.core.database.ContentPackImporter
import com.techenglish.app.core.database.dao.OtaContentMetaDao
import com.techenglish.app.core.database.dao.SocialCacheDao
import com.techenglish.app.core.database.dao.SyncQueueDao
import com.techenglish.app.core.database.dao.WordDao
import com.techenglish.app.core.database.entity.ActivityFeedCacheEntity
import com.techenglish.app.core.database.entity.FriendsCacheEntity
import com.techenglish.app.core.database.entity.LeaderboardCacheEntity
import com.techenglish.app.core.database.entity.OtaContentMetaEntity
import com.techenglish.app.core.database.entity.SyncQueueEntity
import com.techenglish.app.core.database.entity.WordEntity
import com.techenglish.app.core.datastore.UserPreferencesDataStore
import com.techenglish.app.core.integrity.DefaultPlayIntegrityTokenProvider
import com.techenglish.app.core.integrity.PlayIntegrityTokenProvider
import com.techenglish.app.core.network.ApiHttpException
import com.techenglish.app.core.network.ProfileUpdateBodyDto
import com.techenglish.app.core.network.Sm2ItemPayloadDto
import com.techenglish.app.core.network.SyncBatchBodyDto
import com.techenglish.app.core.network.SyncEventBodyDto
import com.techenglish.app.core.network.TechEnglishApiClient
import com.techenglish.app.core.security.AndroidKeystoreTokenStore
import com.techenglish.domain.model.ConflictWinner
import com.techenglish.domain.model.LeaderboardTab
import com.techenglish.domain.model.Sm2SyncSnapshot
import com.techenglish.domain.model.SyncEventType
import com.techenglish.domain.usecase.ResolveSm2SyncConflictUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class SyncRunSummary(
    val isOffline: Boolean = false,
    val syncedEventsCount: Int = 0,
    val appliedOtaPacks: Int = 0,
    val messageRu: String = "",
    val hadTransientFailure: Boolean = false,
    val failedEventsCount: Int = 0
)

/**
 * ФТ-9.2 & ФТ-14.5 — Bidirectional Outbox Sync & Data-Only OTA Content Delivery Engine.
 */
@Singleton
class CloudSyncEngine private constructor(
    private val context: Context,
    private val syncQueueDao: SyncQueueDao,
    private val socialCacheDao: SocialCacheDao,
    private val otaContentMetaDao: OtaContentMetaDao,
    private val wordDao: WordDao,
    private val contentPackImporter: ContentPackImporter,
    private val apiClient: TechEnglishApiClient,
    private val tokenStore: AndroidKeystoreTokenStore,
    private val userPrefs: UserPreferencesDataStore?,
    private val resolveSm2Conflict: ResolveSm2SyncConflictUseCase,
    private val playIntegrityTokenProvider: PlayIntegrityTokenProvider,
    private val isStandaloneBuild: Boolean,
    @Suppress("UNUSED_PARAMETER") primaryMarker: Unit
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        syncQueueDao: SyncQueueDao,
        socialCacheDao: SocialCacheDao,
        otaContentMetaDao: OtaContentMetaDao,
        wordDao: WordDao,
        contentPackImporter: ContentPackImporter,
        apiClient: TechEnglishApiClient,
        tokenStore: AndroidKeystoreTokenStore,
        userPrefs: UserPreferencesDataStore,
        resolveSm2Conflict: ResolveSm2SyncConflictUseCase,
        playIntegrityTokenProvider: PlayIntegrityTokenProvider
    ) : this(
        context = context,
        syncQueueDao = syncQueueDao,
        socialCacheDao = socialCacheDao,
        otaContentMetaDao = otaContentMetaDao,
        wordDao = wordDao,
        contentPackImporter = contentPackImporter,
        apiClient = apiClient,
        tokenStore = tokenStore,
        userPrefs = userPrefs,
        resolveSm2Conflict = resolveSm2Conflict,
        playIntegrityTokenProvider = playIntegrityTokenProvider,
        isStandaloneBuild = BuildConfig.IS_STANDALONE,
        primaryMarker = Unit
    )

    internal constructor(
        context: Context,
        syncQueueDao: SyncQueueDao,
        socialCacheDao: SocialCacheDao,
        otaContentMetaDao: OtaContentMetaDao,
        wordDao: WordDao,
        contentPackImporter: ContentPackImporter,
        apiClient: TechEnglishApiClient,
        tokenStore: AndroidKeystoreTokenStore,
        userPrefs: UserPreferencesDataStore?,
        resolveSm2Conflict: ResolveSm2SyncConflictUseCase,
        playIntegrityTokenProvider: PlayIntegrityTokenProvider,
        isStandaloneBuild: Boolean
    ) : this(
        context = context,
        syncQueueDao = syncQueueDao,
        socialCacheDao = socialCacheDao,
        otaContentMetaDao = otaContentMetaDao,
        wordDao = wordDao,
        contentPackImporter = contentPackImporter,
        apiClient = apiClient,
        tokenStore = tokenStore,
        userPrefs = userPrefs,
        resolveSm2Conflict = resolveSm2Conflict,
        playIntegrityTokenProvider = playIntegrityTokenProvider,
        isStandaloneBuild = isStandaloneBuild,
        primaryMarker = Unit
    )

    constructor(
        context: Context,
        syncQueueDao: SyncQueueDao,
        socialCacheDao: SocialCacheDao,
        otaContentMetaDao: OtaContentMetaDao,
        wordDao: WordDao,
        contentPackImporter: ContentPackImporter,
        apiClient: TechEnglishApiClient,
        tokenStore: AndroidKeystoreTokenStore,
        userPrefs: UserPreferencesDataStore,
        resolveSm2Conflict: ResolveSm2SyncConflictUseCase
    ) : this(
        context = context,
        syncQueueDao = syncQueueDao,
        socialCacheDao = socialCacheDao,
        otaContentMetaDao = otaContentMetaDao,
        wordDao = wordDao,
        contentPackImporter = contentPackImporter,
        apiClient = apiClient,
        tokenStore = tokenStore,
        userPrefs = userPrefs,
        resolveSm2Conflict = resolveSm2Conflict,
        playIntegrityTokenProvider = DefaultPlayIntegrityTokenProvider(context),
        isStandaloneBuild = BuildConfig.IS_STANDALONE,
        primaryMarker = Unit
    )

    constructor(
        context: Context,
        syncQueueDao: SyncQueueDao,
        socialCacheDao: SocialCacheDao,
        otaContentMetaDao: OtaContentMetaDao,
        wordDao: WordDao,
        contentPackImporter: ContentPackImporter,
        apiClient: TechEnglishApiClient,
        tokenStore: AndroidKeystoreTokenStore,
        resolveSm2Conflict: ResolveSm2SyncConflictUseCase
    ) : this(
        context = context,
        syncQueueDao = syncQueueDao,
        socialCacheDao = socialCacheDao,
        otaContentMetaDao = otaContentMetaDao,
        wordDao = wordDao,
        contentPackImporter = contentPackImporter,
        apiClient = apiClient,
        tokenStore = tokenStore,
        userPrefs = null,
        resolveSm2Conflict = resolveSm2Conflict,
        playIntegrityTokenProvider = DefaultPlayIntegrityTokenProvider(context),
        isStandaloneBuild = BuildConfig.IS_STANDALONE,
        primaryMarker = Unit
    )
    private val syncMutex = Mutex()

    suspend fun enqueueOutboxEvent(
        eventType: SyncEventType,
        payloadJson: String = "{}",
        createdAtMillis: Long = System.currentTimeMillis(),
        sessionDurationMs: Long = 3000L
    ): String {
        val eventId = UUID.randomUUID().toString()
        syncQueueDao.enqueue(
            SyncQueueEntity(
                eventId = eventId,
                eventType = eventType.name,
                payloadJson = payloadJson,
                createdAt = createdAtMillis,
                retryCount = 0,
                syncStatus = "PENDING",
                lastError = "",
                sessionDurationMs = sessionDurationMs
            )
        )
        return eventId
    }

    suspend fun runFullSyncNow(): SyncRunSummary = syncMutex.withLock {
        if (!apiClient.isNetworkAvailable()) {
            val failedCount = syncQueueDao.getFailedSyncEventsCount()
            return@withLock SyncRunSummary(
                isOffline = true,
                messageRu = "Офлайн-режим: показан локальный кэш, изменения синхронизируются при подключении.",
                failedEventsCount = failedCount
            )
        }

        var syncedCount = 0
        var hadTransientFailure = false
        val token = tokenStore.getAccessToken()

        if (!token.isNullOrBlank()) {
            pushPendingOnboardingProfileIfNeeded()

            val lastSm2SyncedAtMs = userPrefs?.let {
                runCatching { it.preferencesFlow.first().lastSm2SyncedAtMs }.getOrDefault(0L)
            } ?: 0L
            var currentWatermark = lastSm2SyncedAtMs

            val modifiedWords = wordDao.getWordsModifiedSince(lastSm2SyncedAtMs)
            val sm2Chunks = modifiedWords.chunked(SM2_DELTA_CHUNK_SIZE)
            var sm2ChunkIdx = 0

            val favoriteTerms = wordDao.getFavoriteWords().map { it.term.trim().lowercase() }.distinct()
            val customWords = wordDao.getCustomWords().associate { it.term.trim().lowercase() to it.translation }
            var metaPendingToSend = favoriteTerms.isNotEmpty() || customWords.isNotEmpty()

            var batchesExecuted = 0
            while (batchesExecuted < MAX_BATCHES_PER_RUN) {
                val pending = syncQueueDao.getPendingSyncEventsBatch(limit = OUTBOX_BATCH_SIZE)
                val wordChunk = sm2Chunks.getOrNull(sm2ChunkIdx).orEmpty()
                val includeMeta = metaPendingToSend

                if (pending.isEmpty() && wordChunk.isEmpty() && !includeMeta) {
                    break
                }

                val sm2Updates = wordChunk.map { w ->
                    Sm2ItemPayloadDto(
                        normalizedTerm = w.term.trim().lowercase(),
                        repetitions = w.repetitions,
                        easeFactor = w.easeFactor,
                        intervalDays = w.intervalDays,
                        nextReviewAtMs = w.nextReviewAt,
                        clientTimestampMs = w.srsUpdatedAt
                    )
                }

                val (syncMode, integrityNonce, integrityToken) = resolveIntegrityPayload()

                val batch = SyncBatchBodyDto(
                    events = pending.map { row ->
                        val type = SyncEventType.fromRaw(row.eventType)
                        SyncEventBodyDto(
                            eventId = row.eventId,
                            eventType = type.name,
                            clientReportedXp = type.canonicalXp,
                            clientTimestampMs = row.createdAt,
                            sessionDurationMs = row.sessionDurationMs,
                            payloadJson = row.payloadJson
                        )
                    },
                    sm2Updates = sm2Updates,
                    favoriteTerms = if (includeMeta) favoriteTerms else emptyList(),
                    customWords = if (includeMeta) customWords else emptyMap(),
                    playIntegrityToken = integrityToken,
                    playIntegrityNonce = integrityNonce,
                    syncMode = syncMode
                )

                batchesExecuted++
                try {
                    val res = apiClient.syncEvents(batch)
                    val doneIds = (res.acceptedEventIds + res.duplicateEventIds).distinct()
                    if (doneIds.isNotEmpty()) {
                        syncQueueDao.markSynced(doneIds)
                        syncedCount += doneIds.size
                    }
                    res.rejectedEvents.forEach { rejected ->
                        if (rejected.eventId.isNotBlank()) {
                            syncQueueDao.markFailed(rejected.eventId, rejected.reason.ifBlank { "rejected" })
                        }
                    }
                    syncQueueDao.pruneSynced()

                    if (wordChunk.isNotEmpty()) {
                        val maxChunkTs = wordChunk.maxOf { it.srsUpdatedAt }
                        if (maxChunkTs > currentWatermark) {
                            currentWatermark = maxChunkTs
                            userPrefs?.setLastSm2SyncedAtMs(currentWatermark)
                        }
                        sm2ChunkIdx++
                    }
                    if (includeMeta) {
                        metaPendingToSend = false
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (err: Exception) {
                    val errMsg = (err.localizedMessage ?: err.javaClass.simpleName).take(240)
                    if (isPermanentClientError(err)) {
                        pending.forEach { row ->
                            syncQueueDao.markFailed(row.eventId, errMsg)
                        }
                        if (pending.isEmpty()) break
                    } else {
                        hadTransientFailure = true
                        pending.forEach { row ->
                            if (row.retryCount + 1 >= MAX_EVENT_RETRIES) {
                                syncQueueDao.markFailed(row.eventId, errMsg)
                            } else {
                                syncQueueDao.recordRetryFailure(row.eventId, errMsg)
                            }
                        }
                        break
                    }
                }
            }

            // Pull authoritative remote state via GET /v1/sync/state and merge via Errata E1 / R10
            pullAndMergeRemoteSyncState()

            // Refresh social caches
            refreshOnlineCaches()
        }

        // Check & apply data-only OTA content packs (ФТ-14.5, Errata E3 & E4)
        val otaApplied = syncOtaContentPacks()
        val failedCount = syncQueueDao.getFailedSyncEventsCount()

        SyncRunSummary(
            isOffline = false,
            syncedEventsCount = syncedCount,
            appliedOtaPacks = otaApplied,
            messageRu = "Синхронизация завершена: событий — $syncedCount, OTA-пакетов — $otaApplied.",
            hadTransientFailure = hadTransientFailure,
            failedEventsCount = failedCount
        )
    }

    private suspend fun resolveIntegrityPayload(): Triple<String, String?, String?> {
        if (isStandaloneBuild) {
            return Triple(SYNC_MODE_UNRANKED, null, null)
        }
        val nonce = try {
            apiClient.fetchIntegrityNonce().nonce.trim().takeIf { it.isNotEmpty() }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
        val token = if (nonce != null) {
            try {
                playIntegrityTokenProvider.requestIntegrityToken(nonce)?.takeIf { it.isNotBlank() }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
        return Triple(SYNC_MODE_RANKED, nonce, token)
    }

    private fun isPermanentClientError(err: Throwable): Boolean {
        if (err !is ApiHttpException) return false
        val code = err.statusCode
        return code in 400..499 && code != 401 && code != 408 && code != 429
    }

    internal suspend fun pullAndMergeRemoteSyncState() {
        runCatching { apiClient.fetchSyncState() }.onSuccess { remoteState ->
            val nowMs = System.currentTimeMillis()
            for (remote in remoteState.sm2States) {
                val localWord = wordDao.findEntityByNormalizedTerm(remote.normalizedTerm) ?: continue
                val localSnapshot = Sm2SyncSnapshot(
                    normalizedTerm = localWord.term.trim().lowercase(),
                    repetitions = localWord.repetitions,
                    easeFactor = localWord.easeFactor,
                    intervalDays = localWord.intervalDays,
                    nextReviewAtMillis = localWord.nextReviewAt,
                    clientTimestampMillis = localWord.srsUpdatedAt,
                    serverReceivedAtMillis = nowMs
                )
                val remoteSnapshot = Sm2SyncSnapshot(
                    normalizedTerm = remote.normalizedTerm.trim().lowercase(),
                    repetitions = remote.repetitions,
                    easeFactor = remote.easeFactor,
                    intervalDays = remote.intervalDays,
                    nextReviewAtMillis = remote.nextReviewAtMs,
                    clientTimestampMillis = remote.clientTimestampMs,
                    serverReceivedAtMillis = remote.serverReceivedMs.takeIf { it > 0L } ?: nowMs
                )
                val decision = resolveSm2Conflict(localSnapshot, remoteSnapshot)
                if (decision.winner == ConflictWinner.REMOTE) {
                    val resolved = decision.resolvedSnapshot
                    wordDao.updateSrsState(
                        wordId = localWord.id,
                        repetitions = resolved.repetitions,
                        easeFactor = resolved.easeFactor,
                        intervalDays = resolved.intervalDays,
                        nextReviewAt = resolved.nextReviewAtMillis,
                        srsUpdatedAt = resolved.clientTimestampMillis
                    )
                }
            }

            // Favorites merge: set union
            for (favTerm in remoteState.favoriteTerms) {
                val localWord = wordDao.findEntityByNormalizedTerm(favTerm)
                if (localWord != null && !localWord.isFavorite) {
                    wordDao.updateFavorite(localWord.id, true)
                }
            }

            // Custom words («Мои слова», category_id = 11) merge: set union
            for ((term, translation) in remoteState.customWords) {
                val existing = wordDao.findEntityByNormalizedTerm(term)
                if (existing == null && term.isNotBlank()) {
                    wordDao.insert(
                        WordEntity(
                            categoryId = SYSTEM_CUSTOM_CATEGORY_ID,
                            term = term.trim(),
                            transcription = "",
                            translation = translation.ifBlank { term.trim() },
                            example = "",
                            explanationRu = "",
                            isFavorite = false,
                            isCustom = true
                        )
                    )
                }
            }
        }
    }

    suspend fun refreshOnlineCaches() {
        val now = System.currentTimeMillis()
        runCatching { apiClient.fetchMyProfile() }.onSuccess { profile ->
            if (profile.userId.isNotBlank()) {
                socialCacheDao.upsertProfile(
                    com.techenglish.app.core.database.entity.UserProfileCacheEntity(
                        userId = profile.userId,
                        username = profile.username,
                        displayName = profile.displayName,
                        avatarKey = profile.avatarKey,
                        statusText = profile.statusText,
                        techStackCsv = profile.techStack.joinToString(", "),
                        githubUrl = profile.githubUrl,
                        telegramHandle = profile.telegramHandle,
                        rankTitle = profile.rankTitle,
                        totalXp = profile.totalXp,
                        streakDays = profile.streakDays,
                        league = profile.league,
                        updatedAt = now
                    )
                )
            }
        }
        LeaderboardTab.entries.forEach { tab ->
            runCatching { apiClient.fetchLeaderboard(tab.apiKey) }.onSuccess { dto ->
                val merged = (dto.top10 + listOfNotNull(dto.currentUserEntry)).distinctBy { it.userId }
                socialCacheDao.clearLeaderboardTab(tab.name)
                socialCacheDao.insertLeaderboardEntries(
                    merged.map { row ->
                        LeaderboardCacheEntity(
                            tab = tab.name,
                            userId = row.userId,
                            rank = row.rank,
                            username = row.username,
                            avatarKey = row.avatarKey,
                            rankTitle = row.rankTitle,
                            league = row.league,
                            techStack = row.techStack,
                            weeklyXp = row.weeklyXp,
                            totalXp = row.totalXp,
                            isCurrentUser = row.isCurrentUser,
                            cachedAt = now
                        )
                    }
                )
            }
        }

        runCatching { apiClient.fetchFriends() }.onSuccess { dto ->
            socialCacheDao.clearFriends()
            socialCacheDao.insertFriends(
                dto.friends.map { f ->
                    FriendsCacheEntity(
                        userId = f.userId,
                        username = f.username,
                        avatarKey = f.avatarKey,
                        rankTitle = f.rankTitle,
                        streakDays = f.streakDays,
                        acceptsPings = f.acceptsPings,
                        lastPingedAt = f.lastPingedAtMs,
                        cachedAt = now
                    )
                }
            )
        }

        runCatching { apiClient.fetchActivityFeed() }.onSuccess { dto ->
            val locallyReactedIds = socialCacheDao.observeActivityFeed().first()
                .filter { it.userReacted }
                .map { it.id }
                .toSet()
            socialCacheDao.clearActivityFeed()
            socialCacheDao.insertActivityFeed(
                dto.items.map { item ->
                    ActivityFeedCacheEntity(
                        id = item.id,
                        actorUserId = item.actorUserId,
                        actorUsername = item.actorUsername,
                        summaryRu = item.summaryRu,
                        reactionCount = item.reactionCount,
                        userReacted = item.userReacted || item.id in locallyReactedIds,
                        createdAt = item.createdAtMs
                    )
                }
            )
        }
    }

    suspend fun syncOtaContentPacks(): Int {
        var applied = 0
        runCatching { apiClient.fetchOtaManifest() }.onSuccess { manifest ->
            for (pack in manifest.packs) {
                if (!pack.dataOnly) continue
                val existing = otaContentMetaDao.getPackMeta(pack.packId)
                val alreadyApplied = existing != null &&
                    existing.lastStatus == "APPLIED" &&
                    existing.sha256Hex.equals(pack.sha256Hex, ignoreCase = true)
                if (alreadyApplied) {
                    continue
                }
                val attemptTs = System.currentTimeMillis()
                runCatching {
                    val payloadJson = if (!pack.downloadUrl.isNullOrBlank()) {
                        apiClient.fetchExternalOtaPayload(pack.downloadUrl)
                    } else {
                        apiClient.fetchOtaPack(pack.packId).payloadJson
                    }
                    contentPackImporter.importFromJson(
                        jsonString = payloadJson,
                        expectedSha256Hex = pack.sha256Hex
                    )
                    otaContentMetaDao.upsertPackMeta(
                        OtaContentMetaEntity(
                            packId = pack.packId,
                            version = pack.version,
                            titleRu = pack.titleRu,
                            sha256Hex = pack.sha256Hex,
                            itemCount = pack.itemCount,
                            appliedAt = attemptTs,
                            lastStatus = "APPLIED",
                            lastError = "",
                            lastAttemptAt = attemptTs
                        )
                    )
                    applied++
                }.onFailure { err ->
                    otaContentMetaDao.upsertPackMeta(
                        OtaContentMetaEntity(
                            packId = pack.packId,
                            version = pack.version,
                            titleRu = pack.titleRu,
                            sha256Hex = if (existing?.lastStatus == "APPLIED") existing.sha256Hex else "",
                            itemCount = existing?.itemCount ?: 0,
                            appliedAt = existing?.appliedAt ?: 0L,
                            lastStatus = "FAILED",
                            lastError = (err.localizedMessage ?: err.javaClass.simpleName).take(240),
                            lastAttemptAt = attemptTs
                        )
                    )
                }
            }
        }
        return applied
    }

    private suspend fun pushPendingOnboardingProfileIfNeeded() {
        val localUserPrefs = userPrefs ?: return
        val prefs = runCatching { localUserPrefs.preferencesFlow.first() }.getOrNull() ?: return
        if (!prefs.pendingProfileSync) return
        val desiredUsername = prefs.localUsername.trim().takeIf { it.isNotBlank() }
        val desiredDisplayName = prefs.userName.trim().takeIf { it.isNotBlank() }
        try {
            val updated = apiClient.updateMyProfile(
                ProfileUpdateBodyDto(
                    username = desiredUsername,
                    displayName = desiredDisplayName,
                    statusText = "${prefs.developerRole.ifBlank { "Middle" }} Developer"
                )
            )
            tokenStore.updateSessionProfile(username = updated.username)
            localUserPrefs.setLocalUsername(updated.username)
            localUserPrefs.setPendingProfileSync(false)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            if (err is com.techenglish.app.core.network.ApiHttpException &&
                (err.statusCode == 409 || err.statusCode == 422)
            ) {
                localUserPrefs.setPendingProfileSync(false)
            }
        }
    }

    fun scheduleBackgroundSync() {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val periodic = PeriodicWorkRequestBuilder<CloudSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME_PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic
            )
        }
    }

    fun triggerImmediateSync() {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val oneShot = OneTimeWorkRequestBuilder<CloudSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueue(oneShot)
        }
    }

    companion object {
        const val WORK_NAME_PERIODIC = "techenglish_cloud_sync_periodic"
        const val SYSTEM_CUSTOM_CATEGORY_ID = 11
        const val OUTBOX_BATCH_SIZE = 50
        const val SM2_DELTA_CHUNK_SIZE = 500
        const val MAX_BATCHES_PER_RUN = 10
        const val MAX_EVENT_RETRIES = 10
        const val SYNC_MODE_RANKED = "ranked"
        const val SYNC_MODE_UNRANKED = "unranked"
    }
}

@HiltWorker
class CloudSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val syncEngine: CloudSyncEngine
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val retryOrFail = if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.failure()
        return try {
            val summary = syncEngine.runFullSyncNow()
            if (summary.hadTransientFailure) retryOrFail else Result.success()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            retryOrFail
        }
    }

    companion object {
        const val MAX_RETRY_ATTEMPTS = 3
    }
}
