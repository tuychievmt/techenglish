package com.techenglish.app.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.techenglish.app.core.database.ContentPackImporter
import com.techenglish.app.core.database.TechEnglishDatabase
import com.techenglish.app.core.database.entity.CategoryEntity
import com.techenglish.app.core.database.entity.WordEntity
import com.techenglish.app.core.integrity.PlayIntegrityTokenProvider
import com.techenglish.app.core.network.Sm2StateRemoteDto
import com.techenglish.app.core.network.SyncBatchBodyDto
import com.techenglish.app.core.network.SyncBatchResponseDto
import com.techenglish.app.core.network.SyncStateResponseDto
import com.techenglish.app.core.network.TechEnglishApiClient
import com.techenglish.app.core.security.AndroidKeystoreTokenStore
import com.techenglish.app.core.sync.CloudSyncEngine
import com.techenglish.domain.model.AuthProvider
import com.techenglish.domain.usecase.ResolveSm2SyncConflictUseCase
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MultiDeviceSm2SyncTest {

    private lateinit var context: Context
    private lateinit var dbAName: String
    private lateinit var dbBName: String
    private lateinit var dbA: TechEnglishDatabase
    private lateinit var dbB: TechEnglishDatabase
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = ShadowNetworkCapabilities.newInstance()
        shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(cm).setNetworkCapabilities(cm.activeNetwork, caps)

        dbAName = "device_a_${UUID.randomUUID()}.db"
        dbBName = "device_b_${UUID.randomUUID()}.db"
        dbA = Room.databaseBuilder(context, TechEnglishDatabase::class.java, dbAName)
            .allowMainThreadQueries()
            .build()
        dbB = Room.databaseBuilder(context, TechEnglishDatabase::class.java, dbBName)
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val cat = CategoryEntity(id = 1, name = "Architecture", icon = "code", isSystem = false)
            dbA.categoryDao().insertAll(listOf(cat))
            dbB.categoryDao().insertAll(listOf(cat))

            val seedWord = WordEntity(
                id = 10,
                categoryId = 1,
                term = "Idempotency",
                transcription = "/ˌaɪ.dəmˈpoʊ.tən.si/",
                translation = "идемпотентность",
                example = "PUT is idempotent.",
                explanationRu = "Повторный вызов не меняет результат.",
                repetitions = 0,
                easeFactor = 2.5f,
                intervalDays = 0,
                nextReviewAt = 0L,
                srsUpdatedAt = 0L
            )
            dbA.wordDao().insert(seedWord)
            dbB.wordDao().insert(seedWord)
        }
    }

    @After
    fun tearDown() {
        dbA.close()
        dbB.close()
        context.deleteDatabase(dbAName)
        context.deleteDatabase(dbBName)
        File(context.getDatabasePath(dbAName).path).delete()
        File(context.getDatabasePath(dbBName).path).delete()
    }

    @Test
    fun `device B receives device A newer SM-2 review and server clamps future clock skew per Errata E1`() = runBlocking {
        val serverNowMs = System.currentTimeMillis()
        val maxFutureSkewMs = 5L * 60L * 1000L
        val serverSm2Store = linkedMapOf<String, Sm2StateRemoteDto>()

        val mockEngine = MockEngine { request ->
            val path = request.url.encodedPath
            when (path) {
                "/v1/sync/events" -> {
                    val raw = (request.body as TextContent).text
                    val batch = json.decodeFromString<SyncBatchBodyDto>(raw)
                    var updated = 0
                    var kept = 0
                    batch.sm2Updates.forEach { item ->
                        val norm = item.normalizedTerm.trim().lowercase()
                        val clampedTs = if (item.clientTimestampMs > serverNowMs + maxFutureSkewMs) {
                            serverNowMs
                        } else {
                            item.clientTimestampMs
                        }
                        val existing = serverSm2Store[norm]
                        if (existing == null || clampedTs > existing.clientTimestampMs ||
                            (clampedTs == existing.clientTimestampMs && item.repetitions > existing.repetitions)
                        ) {
                            serverSm2Store[norm] = Sm2StateRemoteDto(
                                normalizedTerm = norm,
                                repetitions = item.repetitions,
                                easeFactor = item.easeFactor,
                                intervalDays = item.intervalDays,
                                nextReviewAtMs = item.nextReviewAtMs,
                                clientTimestampMs = clampedTs,
                                serverReceivedMs = serverNowMs
                            )
                            updated++
                        } else {
                            kept++
                        }
                    }
                    respond(
                        content = json.encodeToString(
                            SyncBatchResponseDto(
                                acceptedEventIds = batch.events.map { it.eventId },
                                sm2Updated = updated,
                                sm2ConflictsKeptExisting = kept
                            )
                        ),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json")
                    )
                }
                "/v1/sync/state" -> {
                    respond(
                        content = json.encodeToString(
                            SyncStateResponseDto(
                                userId = "u-sync",
                                sm2States = serverSm2Store.values.toList()
                            )
                        ),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json")
                    )
                }
                else -> respond(
                    content = """{"packs":[]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }

        val tokenStore = AndroidKeystoreTokenStore(context).apply {
            clearSession()
            setApiBaseUrl("https://api.techenglish.dev")
            saveTokensAndSession(
                accessToken = "acc-sync",
                refreshToken = "ref-sync",
                userId = "u-sync",
                username = "sync_dev",
                email = "sync@techenglish.dev",
                provider = AuthProvider.EMAIL
            )
        }
        val apiClient = TechEnglishApiClient(context, tokenStore, engineOverride = mockEngine)
        val resolver = ResolveSm2SyncConflictUseCase()
        val noIntegrity = object : PlayIntegrityTokenProvider {
            override suspend fun requestIntegrityToken(nonce: String): String? = null
        }

        val engineA = CloudSyncEngine(
            context = context,
            syncQueueDao = dbA.syncQueueDao(),
            socialCacheDao = dbA.socialCacheDao(),
            otaContentMetaDao = dbA.otaContentMetaDao(),
            wordDao = dbA.wordDao(),
            contentPackImporter = ContentPackImporter(dbA),
            apiClient = apiClient,
            tokenStore = tokenStore,
            userPrefs = null,
            resolveSm2Conflict = resolver,
            playIntegrityTokenProvider = noIntegrity,
            isStandaloneBuild = true
        )
        val engineB = CloudSyncEngine(
            context = context,
            syncQueueDao = dbB.syncQueueDao(),
            socialCacheDao = dbB.socialCacheDao(),
            otaContentMetaDao = dbB.otaContentMetaDao(),
            wordDao = dbB.wordDao(),
            contentPackImporter = ContentPackImporter(dbB),
            apiClient = apiClient,
            tokenStore = tokenStore,
            userPrefs = null,
            resolveSm2Conflict = resolver,
            playIntegrityTokenProvider = noIntegrity,
            isStandaloneBuild = true
        )

        // 1. Device A reviews "Idempotency" with a future-skewed clock (+1 hour > +5m Errata E1 cap)
        val skewedFutureTs = serverNowMs + 3_600_000L
        dbA.wordDao().updateSrsState(
            wordId = 10,
            repetitions = 2,
            easeFactor = 2.6f,
            intervalDays = 6,
            nextReviewAt = serverNowMs + 86_400_000L,
            srsUpdatedAt = skewedFutureTs
        )
        engineA.runFullSyncNow()

        // Server clamped future timestamp to serverNowMs
        assertEquals(serverNowMs, serverSm2Store["idempotency"]?.clientTimestampMs)

        // 2. Device B syncs and receives Device A's review
        engineB.runFullSyncNow()
        val wordOnB = dbB.wordDao().getById(10)!!
        assertEquals(2, wordOnB.repetitions)
        assertEquals(6, wordOnB.intervalDays)
        assertEquals(2.6f, wordOnB.easeFactor, 0.01f)
        assertEquals(serverNowMs, wordOnB.srsUpdatedAt)

        // 3. Device B performs a newer review (serverNowMs + 60_000) -> MUST beat Device A's clamped timestamp!
        val newerValidTs = serverNowMs + 60_000L
        dbB.wordDao().updateSrsState(
            wordId = 10,
            repetitions = 3,
            easeFactor = 2.7f,
            intervalDays = 15,
            nextReviewAt = serverNowMs + 1_296_000_000L,
            srsUpdatedAt = newerValidTs
        )
        engineB.runFullSyncNow()
        assertEquals(3, serverSm2Store["idempotency"]?.repetitions)
        assertEquals(newerValidTs, serverSm2Store["idempotency"]?.clientTimestampMs)
    }
}
