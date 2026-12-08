package com.techenglish.app.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.techenglish.app.core.database.TechEnglishDatabase
import com.techenglish.app.data.repository.LearningPathRepositoryImpl
import com.techenglish.app.data.repository.LessonContentRepositoryImpl
import com.techenglish.app.data.repository.ProgrammingLanguageRepositoryImpl
import com.techenglish.app.data.repository.StudyLogRepositoryImpl
import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.DailyQuestType
import com.techenglish.domain.model.DailyQuestsState
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonCompletionRecord
import com.techenglish.domain.model.LessonStep
import com.techenglish.domain.model.OnboardingDraft
import com.techenglish.domain.model.PathNodeType
import com.techenglish.domain.model.StudyActionType
import com.techenglish.domain.model.StudyLog
import com.techenglish.domain.model.TrackProgress
import com.techenglish.domain.usecase.GenerateLessonUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

/** TechEnglish 4.0.0 Фаза 2: Room v7 → v8 migration and the learning-path data layer. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V4LearningPathMigrationTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    private fun createRawDbFromSchemaJson(dbName: String, version: Int, populate: (SQLiteDatabase) -> Unit) {
        val file = context.getDatabasePath(dbName)
        file.parentFile?.mkdirs()
        val schemaFile = listOf(
            File("schemas/com.techenglish.app.core.database.TechEnglishDatabase/$version.json"),
            File("app/schemas/com.techenglish.app.core.database.TechEnglishDatabase/$version.json")
        ).first { it.exists() }
        val schema = JSONObject(schemaFile.readText()).getJSONObject("database")
        val raw = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                raw.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                entity.optJSONArray("indices")?.let { indices ->
                    for (j in 0 until indices.length()) {
                        raw.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                    }
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) raw.execSQL(setup.getString(i))
            raw.version = version
            populate(raw)
        } finally {
            raw.close()
        }
    }

    private fun openMigrated(dbName: String): TechEnglishDatabase =
        Room.databaseBuilder(context, TechEnglishDatabase::class.java, dbName)
            .addMigrations(*TechEnglishDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

    private fun inMemory(): TechEnglishDatabase =
        Room.inMemoryDatabaseBuilder(context, TechEnglishDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @Test
    fun `MIGRATION_7_8 keeps v3_2_2 progress and creates the three learning path tables`() = runTest {
        val dbName = "mig_v7_v8_${UUID.randomUUID()}.db"
        createRawDbFromSchemaJson(dbName, 7) { raw ->
            raw.execSQL("INSERT INTO categories (id, name, icon, is_system) VALUES (1, 'Backend', 'dns', 0)")
            raw.execSQL(
                "INSERT INTO words (id, category_id, term, transcription, translation, example, explanation_ru, is_favorite, is_custom, " +
                    "repetitions, ease_factor, interval_days, next_review_at, normalized_search, srs_updated_at) " +
                    "VALUES (701, 1, 'Idempotency', '/i/', 'идемпотентность', 'ex', 'ru', 1, 0, 4, 2.7, 15, 1800000000000, 'idempotency', 1760000000000)"
            )
            raw.execSQL("INSERT INTO study_logs (word_id, action_type, is_correct, xp_earned, timestamp) VALUES (701, 'FLASHCARD', 1, 10, 1760000000000)")
            raw.execSQL("INSERT INTO sync_queue (event_id, event_type, payload_json, created_at, retry_count, sync_status, last_error, session_duration_ms) VALUES ('ev-v7', 'FLASHCARD_CORRECT', '{}', 1760000000000, 0, 'PENDING', '', 4200)")
            raw.execSQL("INSERT INTO sync_queue (event_id, event_type, payload_json, created_at, retry_count, sync_status, last_error, session_duration_ms) VALUES ('room-v7', 'ROOM_MESSAGE_OUTBOX', '{}', 1760000000001, 0, 'PENDING', '', 3000)")
            raw.execSQL("INSERT INTO ota_content_meta (pack_id, version, title_ru, sha256_hex, item_count, applied_at, last_status, last_error, last_attempt_at) VALUES ('pack-v7', 3, 'Пак', 'abc', 12, 1760000000000, 'APPLIED', '', 1760000000000)")
        }

        val db = openMigrated(dbName)
        try {
            val word = db.wordDao().getById(701)!!
            assertEquals(4, word.repetitions)
            assertEquals(2.7f, word.easeFactor)
            assertEquals(15, word.intervalDays)
            assertEquals(1800000000000L, word.nextReviewAt)
            assertEquals(1760000000000L, word.srsUpdatedAt)
            assertTrue(word.isFavorite)

            assertEquals(1, db.studyLogDao().getAll().size)
            assertEquals(listOf("ev-v7"), db.syncQueueDao().getPendingSyncEventsBatch(10).map { it.eventId })
            assertEquals(listOf("room-v7"), db.syncQueueDao().getPendingRoomOutboxBatch(10).map { it.eventId })
            assertEquals(4200L, db.syncQueueDao().getPendingSyncEventsBatch(10).single().sessionDurationMs)
            assertEquals(3, db.otaContentMetaDao().getPackMeta("pack-v7")!!.version)

            val dao = db.learningPathDao()
            assertNull(dao.getActiveTrackId())
            assertTrue(dao.getQuests("2027-01-15").isEmpty())
            assertNull(dao.getOnboardingDraft())

            val raw = db.openHelper.readableDatabase
            val version = raw.query("PRAGMA user_version").use { c -> c.moveToFirst(); c.getInt(0) }
            assertEquals(8, version)
            listOf("user_track_progress", "daily_quests_state", "onboarding_draft_state").forEach { table ->
                val exists = raw.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { it.moveToFirst() }
                assertTrue("$table must exist after MIGRATION_7_8", exists)
            }
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `MIGRATION_6_7 and MIGRATION_7_8 chain upgrades v6 to v8 without data loss`() = runTest {
        val dbName = "mig_v6_v8_${UUID.randomUUID()}.db"
        createRawDbFromSchemaJson(dbName, 6) { raw ->
            raw.execSQL("INSERT INTO categories (id, name, icon, is_system) VALUES (11, 'Мои слова', 'bookmark_added', 1)")
            raw.execSQL("INSERT INTO words (id, category_id, term, transcription, translation, example, explanation_ru, is_favorite, is_custom, repetitions, ease_factor, interval_days, next_review_at, normalized_search) VALUES (601, 11, 'Deadlock', '/d/', 'взаимоблокировка', 'ex', 'ru', 0, 1, 3, 2.6, 10, 1800000000000, 'deadlock')")
        }
        val db = openMigrated(dbName)
        try {
            assertEquals(3, db.wordDao().getById(601)!!.repetitions)
            val repo = LearningPathRepositoryImpl(db, db.learningPathDao(), db.syncQueueDao())
            repo.setActiveTrack(LearningTrackId.ALGORITHMS, 1L)
            assertEquals(LearningTrackId.ALGORITHMS, repo.getActiveTrackId())
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `learning path repository persists progress, quests and draft and enqueues sync events`() = runTest {
        val db = inMemory()
        try {
            val repo = LearningPathRepositoryImpl(db, db.learningPathDao(), db.syncQueueDao())
            val now = 1_800_000_000_000L

            assertEquals(TrackProgress(LearningTrackId.BACKEND), repo.getTrackProgress(LearningTrackId.BACKEND))
            repo.setActiveTrack(LearningTrackId.BACKEND, now)
            repo.setActiveTrack(LearningTrackId.FRONTEND, now)
            assertEquals(LearningTrackId.FRONTEND, repo.observeActiveTrackId().first())
            assertFalse(repo.getTrackProgress(LearningTrackId.BACKEND).isActive)

            val quests = DailyQuestsState.fresh("2027-01-15").let { s ->
                s.copy(quests = s.quests.map { if (it.type == DailyQuestType.COMPLETE_LESSON) it.copy(progress = 1) else it })
            }
            val progress = TrackProgress(
                trackId = LearningTrackId.BACKEND,
                isActive = true,
                currentNodeId = "backend-u1-n2",
                completedNodeIds = setOf("backend-u1-n1"),
                bestAccuracyPercent = 88,
                lessonsCompleted = 1,
                totalXpEarned = 41,
                completedAtMillis = now
            )
            repo.recordLessonCompletion(
                LessonCompletionRecord(
                    trackId = LearningTrackId.BACKEND, nodeId = "backend-u1-n1", nodeType = PathNodeType.LESSON,
                    updatedProgress = progress, updatedQuests = quests, xpEarned = 41, accuracyPercent = 88,
                    maxCombo = 6, sessionDurationMs = 95_000L, completedAtMillis = now
                )
            )

            assertEquals(progress, repo.observeTrackProgress(LearningTrackId.BACKEND).first())
            assertEquals(LearningTrackId.BACKEND, repo.getActiveTrackId())
            assertFalse(repo.getTrackProgress(LearningTrackId.FRONTEND).isActive)
            assertEquals(quests, repo.observeDailyQuests("2027-01-15").first())

            val claimed = quests.copy(quests = quests.quests.map { if (it.type == DailyQuestType.COMPLETE_LESSON) it.copy(claimed = true) else it })
            repo.recordQuestClaim(claimed, DailyQuestType.COMPLETE_LESSON, now + 1)
            assertTrue(repo.getDailyQuests("2027-01-15").quest(DailyQuestType.COMPLETE_LESSON).claimed)

            val events = db.syncQueueDao().getPendingSyncEventsBatch(10)
            assertEquals(listOf("LESSON_NODE_COMPLETED", "DAILY_QUEST_CLAIMED"), events.map { it.eventType })
            val lessonPayload = JSONObject(events[0].payloadJson)
            assertEquals("backend-u1-n1", lessonPayload.getString("nodeId"))
            assertEquals(41, lessonPayload.getInt("xp"))
            assertEquals(95_000L, events[0].sessionDurationMs)
            assertEquals(20, JSONObject(events[1].payloadJson).getInt("xp"))
            assertTrue(db.syncQueueDao().getPendingRoomOutboxBatch(10).isEmpty())

            // quests older than 30 days are pruned on save
            repo.saveDailyQuests(DailyQuestsState.fresh("2026-11-01"), now)
            repo.saveDailyQuests(DailyQuestsState.fresh("2027-01-16"), now)
            assertTrue(db.learningPathDao().getQuests("2026-11-01").isEmpty())

            assertEquals(OnboardingDraft(), repo.getOnboardingDraft())
            val draft = OnboardingDraft(LearningTrackId.ANDROID_KOTLIN, "B1", "job", "github", "15min", true, "android_kotlin-u1-n1", now)
            repo.saveOnboardingDraft(draft)
            assertEquals(draft, repo.observeOnboardingDraft().first())

            // lesson XP goes to study_logs without a duplicate generic sync event
            StudyLogRepositoryImpl(db.studyLogDao(), db.syncQueueDao()).insertLog(
                StudyLog(actionType = StudyActionType.LESSON, isCorrect = true, xpEarned = 41, timestamp = now)
            )
            assertEquals(2, db.syncQueueDao().getPendingCount())
            assertEquals(StudyActionType.LESSON.name, db.studyLogDao().getAll().single().actionType)
        } finally {
            db.close()
        }
    }

    @Test
    fun `lesson generator builds 8-step lessons for all 5 tracks from the seeded database`() = runTest {
        val dbName = "seed_v8_${UUID.randomUUID()}.db"
        val db = Room.databaseBuilder(context, TechEnglishDatabase::class.java, dbName)
            .createFromAsset(TechEnglishDatabase.SEED_ASSET_PATH)
            .addMigrations(*TechEnglishDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val content = LessonContentRepositoryImpl(db.wordDao())
            assertTrue(content.getWordsByCategoryNames(emptyList()).isEmpty())
            val generate = GenerateLessonUseCase(content, ProgrammingLanguageRepositoryImpl(db.programmingLanguageDao(), db.codeSnippetDao()))
            TrackCatalog.tracks.forEach { track ->
                val categories = track.units.flatMap { it.wordCategoryNames }.distinct()
                assertTrue("seed words for ${track.id}", content.getWordsByCategoryNames(categories).size >= 20)
                track.units.forEach { unit ->
                    val lesson = generate(track.id, unit.nodes.first().id)
                    assertEquals(8, lesson.steps.size)
                    assertTrue("${unit.id} must use real seeded words", lesson.wordIds.isNotEmpty())
                    val explain = lesson.steps.filterIsInstance<LessonStep.ExplainCode>().first()
                    assertFalse("${unit.id} must use seeded snippets", explain.explanation.startsWith("«"))
                    assertNotNull(lesson.steps.filterIsInstance<LessonStep.DebugSnippet>().firstOrNull())
                }
            }
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }
}
