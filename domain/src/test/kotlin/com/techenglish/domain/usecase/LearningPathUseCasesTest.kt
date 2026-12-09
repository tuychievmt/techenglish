package com.techenglish.domain.usecase

import com.techenglish.domain.FakeLearningPathRepository
import com.techenglish.domain.FakeStudyLogRepository
import com.techenglish.domain.FakeVocabularyRepository
import com.techenglish.domain.algorithm.Sm2Engine
import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.DailyQuest
import com.techenglish.domain.model.DailyQuestType
import com.techenglish.domain.model.DailyQuestsState
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonStep
import com.techenglish.domain.model.LessonStepOutcome
import com.techenglish.domain.model.PathNodeStatus
import com.techenglish.domain.model.PathNodeType
import com.techenglish.domain.model.StudyActionType
import com.techenglish.domain.model.TrackProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class LearningPathUseCasesTest {

    private val now = LessonFixtures.NOW
    private val zone = ZoneOffset.UTC
    private val today = "2027-01-15" // NOW = 2027-01-15T08:00Z

    private val pathRepo = FakeLearningPathRepository()
    private val vocabRepo = FakeVocabularyRepository(LessonFixtures.words())
    private val logRepo = FakeStudyLogRepository()
    private val complete = CompleteLessonNodeUseCase(pathRepo, vocabRepo, logRepo, Sm2Engine(), CalculateStreakUseCase())

    private fun select(wordId: Int?) = LessonStep.SelectMeaning(wordId, "t", "t", listOf("a", "b", "c", "d"), 0)
    private val code = LessonStep.ExplainCode("Python", "print()", listOf("a", "b", "c", "d"), 0, "")

    private fun outcomes(vararg correct: Boolean, wordIds: List<Int?> = emptyList()) =
        correct.mapIndexed { i, ok -> LessonStepOutcome(wordIds.getOrNull(i)?.let { select(it) } ?: code, ok) }

    @Test
    fun `xp rules give base, per-answer, combo and perfect bonuses`() {
        val perfect = LessonXpRules.calculate(PathNodeType.LESSON, correct = 8, total = 8, maxCombo = 8)
        assertEquals(10 + 16 + 5 + 10, perfect.totalXp)
        val boss = LessonXpRules.calculate(PathNodeType.DEBUG_BOSS, correct = 5, total = 8, maxCombo = 5)
        assertEquals(LessonXpRules.BOSS_BASE_XP, boss.baseXp)
        assertEquals(5, boss.comboBonusXp)
        assertEquals(0, boss.perfectBonusXp)
        assertEquals(0, LessonXpRules.calculate(PathNodeType.LESSON, 0, 0, 0).perfectBonusXp)
        assertEquals(3, LessonXpRules.maxCombo(outcomes(true, true, false, true, true, true, false)))
    }

    @Test
    fun `completing the first node unlocks the next one, awards combo xp and updates quests`() = runTest {
        val result = complete(
            LearningTrackId.BACKEND, "backend-u1-n1",
            outcomes(true, true, true, true, true, true, true, true, wordIds = listOf(1, 801, 3)),
            startedAtMillis = now - 120_000L, nowMillis = now, zoneId = zone
        )

        assertEquals(100, result.accuracyPercent)
        assertEquals(8, result.maxCombo)
        assertEquals(41, result.xp.totalXp)
        assertEquals("backend-u1-n2", result.nextNodeId)
        assertEquals(setOf("backend-u1-n1"), result.progress.completedNodeIds)
        assertTrue(result.progress.isActive)
        assertEquals(1, result.streakDays)
        assertEquals(listOf(1, 801, 3), result.reviewedWordIds)

        assertEquals(today, result.quests.dateIso)
        assertTrue(result.quests.quest(DailyQuestType.COMPLETE_LESSON).isCompleted)
        assertEquals(3, result.quests.quest(DailyQuestType.REVIEW_10_TERMS).progress)
        assertEquals(0, result.quests.quest(DailyQuestType.PRACTICE_OR_ARENA).progress)
        assertEquals(DailyQuestType.entries, result.quests.quests.map { it.type })

        val record = pathRepo.completions.single()
        assertEquals(41, record.xpEarned)
        assertEquals(120_000L, record.sessionDurationMs)
        assertEquals(PathNodeType.LESSON, record.nodeType)

        assertEquals(8, logRepo.currentLogs.size)
        assertTrue(logRepo.currentLogs.all { it.actionType == StudyActionType.LESSON })
        assertEquals(41, logRepo.currentLogs.sumOf { it.xpEarned })
        assertTrue(logRepo.currentLogs.all { it.isCorrect })

        val draft = pathRepo.getOnboardingDraft()
        assertTrue(draft.firstLessonCompleted)
        assertEquals("backend-u1-n1", draft.firstLessonNodeId)
    }

    @Test
    fun `sm2 marks correctly answered words GOOD and resets words with any mistake`() = runTest {
        complete(
            LearningTrackId.BACKEND, "backend-u1-n1",
            listOf(
                LessonStepOutcome(select(3), true),
                LessonStepOutcome(select(4), true),
                LessonStepOutcome(LessonStep.MatchPairs(listOf("a" to "b"), listOf(4)), false),
                LessonStepOutcome(select(9999), true)
            ),
            startedAtMillis = now, nowMillis = now, zoneId = zone
        )
        val good = vocabRepo.getWordById(3)!!
        assertEquals(1, good.repetitions)
        assertEquals(now + 3L * Sm2Engine.MILLIS_PER_DAY, good.nextReviewAt)
        assertEquals(now, good.srsUpdatedAt)
        val reset = vocabRepo.getWordById(4)!!
        assertEquals(0, reset.repetitions)
        assertEquals(now, reset.nextReviewAt)
        // 3 of 4 correct, minimum session length applied
        assertEquals(1_000L, pathRepo.completions.single().sessionDurationMs)
        assertEquals(75, pathRepo.completions.single().accuracyPercent)
    }

    @Test
    fun `practice node advances PRACTICE_OR_ARENA and last node wraps to the first unfinished`() = runTest {
        val track = TrackCatalog.track(LearningTrackId.ALGORITHMS)
        val allButFirst = track.allNodes.drop(1).dropLast(1).map { it.id }.toSet()
        pathRepo.saveTrackProgress(TrackProgress(LearningTrackId.ALGORITHMS, completedNodeIds = allButFirst, bestAccuracyPercent = 90), now)
        pathRepo.setActiveTrack(LearningTrackId.BACKEND, now)

        val last = track.allNodes.last()
        assertEquals(PathNodeType.UNIT_EXAM, last.type)
        val result = complete(LearningTrackId.ALGORITHMS, last.id, outcomes(true, false), now - 5_000, now, zone)

        assertEquals(track.allNodes.first().id, result.nextNodeId)
        assertEquals(90, result.progress.bestAccuracyPercent)
        assertFalse("another track is already active", result.progress.isActive)
        assertEquals(1, result.quests.quest(DailyQuestType.PRACTICE_OR_ARENA).progress)
        assertEquals(LessonXpRules.BOSS_BASE_XP + 2, result.xp.totalXp)

        val done = complete(LearningTrackId.ALGORITHMS, track.allNodes.first().id, outcomes(false), now, now, zone)
        assertNull(done.nextNodeId)
        assertFalse(logRepo.currentLogs.first().isCorrect)
        // onboarding draft is only stamped by the very first lesson
        assertEquals(last.id, pathRepo.getOnboardingDraft().firstLessonNodeId)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `completing without outcomes is rejected`() = runTest {
        complete(LearningTrackId.BACKEND, "backend-u1-n1", emptyList(), now, now, zone)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `completing an unknown node is rejected`() = runTest {
        complete(LearningTrackId.BACKEND, "nope", outcomes(true), now, now, zone)
    }

    @Test
    fun `track path resolves completed, active and locked nodes`() = runTest {
        val track = TrackCatalog.track(LearningTrackId.FRONTEND)
        val resolve = ResolveTrackPathUseCase()

        val fresh = resolve(track, TrackProgress(LearningTrackId.FRONTEND))
        assertEquals("frontend-u1-n1", fresh.activeNode?.id)
        assertEquals(track.allNodes.size - 1, fresh.units.flatMap { it.nodes }.count { it.status == PathNodeStatus.LOCKED })

        val jumped = resolve(
            track,
            TrackProgress(LearningTrackId.FRONTEND, currentNodeId = "frontend-u2-n1", completedNodeIds = setOf("frontend-u1-n1"))
        )
        assertEquals("frontend-u2-n1", jumped.activeNode?.id)
        assertEquals(PathNodeStatus.COMPLETED, jumped.units[0].nodes[0].status)
        assertEquals(PathNodeStatus.LOCKED, jumped.units[0].nodes[1].status)

        val stale = resolve(track, TrackProgress(LearningTrackId.FRONTEND, currentNodeId = "unknown"))
        assertEquals("frontend-u1-n1", stale.activeNode?.id)

        val observe = ObserveTrackPathUseCase(pathRepo, resolve)
        SelectActiveTrackUseCase(pathRepo)(LearningTrackId.FRONTEND, now)
        val observed = observe(LearningTrackId.FRONTEND).first()
        assertTrue(observed.progress.isActive)
        assertEquals(LearningTrackId.FRONTEND, pathRepo.observeActiveTrackId().first())
    }

    @Test
    fun `daily quests increment, cap at target and claim once`() = runTest {
        val increment = IncrementDailyQuestUseCase(pathRepo)
        val claim = ClaimDailyQuestRewardUseCase(pathRepo, logRepo)

        assertEquals(0, claim(DailyQuestType.PRACTICE_OR_ARENA, now, zone))
        assertEquals(0, increment(DailyQuestType.PRACTICE_OR_ARENA, 0, now, zone).quest(DailyQuestType.PRACTICE_OR_ARENA).progress)

        val state = increment(DailyQuestType.REVIEW_10_TERMS, 25, now, zone)
        assertEquals(10, state.quest(DailyQuestType.REVIEW_10_TERMS).progress)
        assertEquals(1f, state.quest(DailyQuestType.REVIEW_10_TERMS).progressFraction)
        assertTrue(state.quest(DailyQuestType.REVIEW_10_TERMS).canClaim)

        assertEquals(15, claim(DailyQuestType.REVIEW_10_TERMS, now, zone))
        assertEquals(0, claim(DailyQuestType.REVIEW_10_TERMS, now, zone))
        assertEquals(listOf(DailyQuestType.REVIEW_10_TERMS to now), pathRepo.questClaims)
        assertEquals(StudyActionType.QUEST_REWARD, logRepo.currentLogs.single().actionType)

        val observed = ObserveDailyQuestsUseCase(pathRepo)(now, zone).first()
        assertTrue(observed.quest(DailyQuestType.REVIEW_10_TERMS).claimed)
        assertEquals(DailyQuestType.entries, observed.quests.map { it.type })

        // next local day starts fresh
        val tomorrow = ObserveDailyQuestsUseCase(pathRepo)(now + Sm2Engine.MILLIS_PER_DAY, zone).first()
        assertEquals("2027-01-16", tomorrow.dateIso)
        assertFalse(tomorrow.quests.any { it.claimed || it.progress > 0 })
    }

    @Test
    fun `onboarding draft update stamps time and activates the chosen track`() = runTest {
        val draft = UpdateOnboardingDraftUseCase(pathRepo)(now) {
            it.copy(trackId = LearningTrackId.SYSTEM_DESIGN, level = "B1", goal = "interview", referralSource = "telegram", pace = "10min")
        }
        assertEquals(now, draft.updatedAtMillis)
        assertEquals(draft, pathRepo.observeOnboardingDraft().first())
        assertEquals(LearningTrackId.SYSTEM_DESIGN, pathRepo.getActiveTrackId())

        UpdateOnboardingDraftUseCase(pathRepo)(now + 1) { it.copy(trackId = null) }
        assertEquals(LearningTrackId.SYSTEM_DESIGN, pathRepo.getActiveTrackId())
    }

    @Test
    fun `model helpers parse raw values and navigate the catalog`() {
        assertEquals(LearningTrackId.ANDROID_KOTLIN, LearningTrackId.fromRaw(" android_kotlin "))
        assertNull(LearningTrackId.fromRaw(null))
        assertEquals(LearningTrackId.BACKEND, LearningTrackId.DEFAULT)
        assertEquals(PathNodeType.CHEST, PathNodeType.fromRaw("chest"))
        assertEquals(PathNodeType.LESSON, PathNodeType.fromRaw("???"))
        assertEquals(DailyQuestType.COMPLETE_LESSON, DailyQuestType.fromRaw("complete_lesson"))
        assertNull(DailyQuestType.fromRaw("x"))

        val track = TrackCatalog.track(LearningTrackId.SYSTEM_DESIGN)
        assertEquals("System Design", track.titleRu)
        assertEquals(TrackCatalog.PURPLE, track.accentColorHex)
        assertEquals("system_design-u2-n1", track.nextNodeAfter("system_design-u1-n6")?.id)
        assertNull(track.nextNodeAfter("missing"))
        assertNull(track.unitOf("missing"))

        assertEquals(1f, DailyQuest(DailyQuestType.COMPLETE_LESSON, target = 0).progressFraction)
        val partial = DailyQuestsState("2027-01-01", emptyList()).quest(DailyQuestType.PRACTICE_OR_ARENA)
        assertEquals(0f, partial.progressFraction)
        assertFalse(partial.canClaim)
    }
}
