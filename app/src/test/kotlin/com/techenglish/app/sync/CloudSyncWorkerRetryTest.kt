package com.techenglish.app.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import com.techenglish.app.core.database.ContentPackImporter
import com.techenglish.app.core.database.TechEnglishDatabase
import com.techenglish.app.core.database.entity.SyncQueueEntity
import com.techenglish.app.core.network.TechEnglishApiClient
import com.techenglish.app.core.security.AndroidKeystoreTokenStore
import com.techenglish.app.core.sync.CloudSyncEngine
import com.techenglish.app.core.sync.CloudSyncWorker
import com.techenglish.domain.model.AuthProvider
import com.techenglish.domain.usecase.ResolveSm2SyncConflictUseCase
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CloudSyncWorkerRetryTest {

    private lateinit var context: Context
    private lateinit var db: TechEnglishDatabase
    private lateinit var tokenStore: AndroidKeystoreTokenStore

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = ShadowNetworkCapabilities.newInstance()
        shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(cm).setNetworkCapabilities(cm.activeNetwork, caps)

        db = Room.inMemoryDatabaseBuilder(context, TechEnglishDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        tokenStore = AndroidKeystoreTokenStore(context)
        tokenStore.clearSession()
        tokenStore.setApiBaseUrl("https://api.techenglish.app")
        tokenStore.saveTokensAndSession(
            accessToken = "valid_access_token",
            refreshToken = "valid_refresh_token",
            userId = "u-worker",
            username = "worker_dev",
            email = "worker@example.com",
            provider = AuthProvider.EMAIL
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun buildSyncEngine(syncEventsStatus: HttpStatusCode): CloudSyncEngine {
        val mockEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/v1/sync/events" -> {
                    if (syncEventsStatus == HttpStatusCode.OK) {
                        respond(
                            content = """
                                {
                                  "accepted_event_ids": ["evt-worker-1"],
                                  "duplicate_event_ids": [],
                                  "awarded_xp": 5,
                                  "server_total_xp": 105,
                                  "server_rank_title": "Intern",
                                  "server_league": "BRONZE",
                                  "daily_xp_capped": false,
                                  "merged_sm2_count": 0
                                }
                            """.trimIndent(),
                            status = HttpStatusCode.OK,
                            headers = headersOf(HttpHeaders.ContentType, "application/json")
                        )
                    } else {
                        respond(
                            content = """{"detail":"Render server waking up"}""",
                            status = syncEventsStatus,
                            headers = headersOf(HttpHeaders.ContentType, "application/json")
                        )
                    }
                }
                "/v1/sync/state" -> respond(
                    content = """
                        {
                          "user_id": "u-worker",
                          "server_total_xp": 105,
                          "rank_title": "Intern",
                          "league": "BRONZE",
                          "sm2_states": [],
                          "favorite_terms": [],
                          "custom_words": {}
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                "/v1/ota/manifest" -> respond(
                    content = """{"packs":[]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
                else -> respond(
                    content = """{"entries":[],"items":[],"friends":[],"badges":[]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }
        val apiClient = TechEnglishApiClient(
            context = context,
            tokenStore = tokenStore,
            engineOverride = mockEngine
        )
        return CloudSyncEngine(
            context = context,
            syncQueueDao = db.syncQueueDao(),
            socialCacheDao = db.socialCacheDao(),
            otaContentMetaDao = db.otaContentMetaDao(),
            wordDao = db.wordDao(),
            contentPackImporter = ContentPackImporter(database = db),
            apiClient = apiClient,
            tokenStore = tokenStore,
            resolveSm2Conflict = ResolveSm2SyncConflictUseCase()
        )
    }

    private fun buildWorker(engine: CloudSyncEngine, runAttemptCount: Int): CloudSyncWorker {
        return TestListenableWorkerBuilder<CloudSyncWorker>(context)
            .setRunAttemptCount(runAttemptCount)
            .setWorkerFactory(object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters
                ): ListenableWorker = CloudSyncWorker(appContext, workerParameters, engine)
            })
            .build()
    }

    @Test
    fun `CloudSyncWorker retries on transient 503 failure when runAttemptCount is below 3`() = runBlocking {
        db.syncQueueDao().enqueue(
            SyncQueueEntity(
                eventId = "evt-worker-1",
                eventType = "FLASHCARD_CORRECT",
                payloadJson = "{}",
                createdAt = 1_700_000_000_000L,
                retryCount = 0,
                syncStatus = "PENDING",
                lastError = ""
            )
        )
        val worker = buildWorker(buildSyncEngine(HttpStatusCode.ServiceUnavailable), runAttemptCount = 0)
        assertEquals(ListenableWorker.Result.retry(), worker.doWork())
    }

    @Test
    fun `CloudSyncWorker fails after 3 retry attempts on persistent transient 503 failure`() = runBlocking {
        db.syncQueueDao().enqueue(
            SyncQueueEntity(
                eventId = "evt-worker-1",
                eventType = "FLASHCARD_CORRECT",
                payloadJson = "{}",
                createdAt = 1_700_000_000_000L,
                retryCount = 0,
                syncStatus = "PENDING",
                lastError = ""
            )
        )
        val worker = buildWorker(buildSyncEngine(HttpStatusCode.ServiceUnavailable), runAttemptCount = 3)
        assertEquals(ListenableWorker.Result.failure(), worker.doWork())
    }

    @Test
    fun `CloudSyncWorker succeeds when sync completes cleanly`() = runBlocking {
        db.syncQueueDao().enqueue(
            SyncQueueEntity(
                eventId = "evt-worker-1",
                eventType = "FLASHCARD_CORRECT",
                payloadJson = "{}",
                createdAt = 1_700_000_000_000L,
                retryCount = 0,
                syncStatus = "PENDING",
                lastError = ""
            )
        )
        val worker = buildWorker(buildSyncEngine(HttpStatusCode.OK), runAttemptCount = 0)
        assertEquals(ListenableWorker.Result.success(), worker.doWork())
    }
}
