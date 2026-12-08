package com.techenglish.domain.usecase

import com.techenglish.domain.algorithm.Sm2Engine
import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.DailyQuest
import com.techenglish.domain.model.DailyQuestType
import com.techenglish.domain.model.DailyQuestsState
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonCompletionRecord
import com.techenglish.domain.model.LessonCompletionResult
import com.techenglish.domain.model.LessonStepOutcome
import com.techenglish.domain.model.LessonXpBreakdown
import com.techenglish.domain.model.OnboardingDraft
import com.techenglish.domain.model.PathNodeStatus
import com.techenglish.domain.model.PathNodeType
import com.techenglish.domain.model.ReviewQuality
import com.techenglish.domain.model.StudyActionType
import com.techenglish.domain.model.StudyLog
import com.techenglish.domain.model.TrackDefinition
import com.techenglish.domain.model.TrackPath
import com.techenglish.domain.model.TrackProgress
import com.techenglish.domain.repository.LearningPathRepository
import com.techenglish.domain.repository.StudyLogRepository
import com.techenglish.domain.repository.VocabularyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.roundToInt

// =========================================================================
// XP rules of a path lesson
// =========================================================================

object LessonXpRules {
    const val BASE_XP: Int = 10
    const val BOSS_BASE_XP: Int = 20
    const val XP_PER_CORRECT: Int = 2
    const val COMBO_STEP: Int = 5
    const val COMBO_BONUS_PER_STEP: Int = 5
    const val PERFECT_BONUS_XP: Int = 10

    fun maxCombo(outcomes: List<LessonStepOutcome>): Int {
        var best = 0
        var current = 0
        outcomes.forEach { outcome ->
            current = if (outcome.isCorrect) current + 1 else 0
            best = maxOf(best, current)
        }
        return best
    }

    fun calculate(nodeType: PathNodeType, correct: Int, total: Int, maxCombo: Int): LessonXpBreakdown {
        val base = if (nodeType == PathNodeType.DEBUG_BOSS || nodeType == PathNodeType.UNIT_EXAM) BOSS_BASE_XP else BASE_XP
        return LessonXpBreakdown(
            baseXp = base,
            correctAnswersXp = correct * XP_PER_CORRECT,
            comboBonusXp = (maxCombo / COMBO_STEP) * COMBO_BONUS_PER_STEP,
            perfectBonusXp = if (total > 0 && correct == total) PERFECT_BONUS_XP else 0
        )
    }
}

internal fun DailyQuestsState.increment(type: DailyQuestType, amount: Int): DailyQuestsState {
    if (amount <= 0) return this
    val current = quest(type)
    return replace(current.copy(progress = (current.progress + amount).coerceAtMost(current.target)))
}

/** Replaces one quest keeping the canonical COMPLETE_LESSON → REVIEW_10_TERMS → PRACTICE_OR_ARENA order. */
internal fun DailyQuestsState.replace(updated: DailyQuest): DailyQuestsState =
    copy(quests = DailyQuestType.entries.map { type -> if (type == updated.type) updated else quest(type) })

internal fun localDateIso(nowMillis: Long, zoneId: ZoneId): String =
    Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate().toString()

// =========================================================================
// Path state
// =========================================================================

/** Resolves LOCKED / ACTIVE / COMPLETED for every node of a track from the stored progress. */
class ResolveTrackPathUseCase @Inject constructor() {
    operator fun invoke(track: TrackDefinition, progress: TrackProgress): TrackPath {
        val allIds = track.allNodes.map { it.id }
        val activeId = progress.currentNodeId
            ?.takeIf { it in allIds && it !in progress.completedNodeIds }
            ?: allIds.firstOrNull { it !in progress.completedNodeIds }
        val units = track.units.map { unit ->
            unit.copy(
                nodes = unit.nodes.map { node ->
                    node.copy(
                        status = when (node.id) {
                            in progress.completedNodeIds -> PathNodeStatus.COMPLETED
                            activeId -> PathNodeStatus.ACTIVE
                            else -> PathNodeStatus.LOCKED
                        }
                    )
                }
            )
        }
        return TrackPath(track = track, progress = progress, units = units)
    }
}

class ObserveTrackPathUseCase @Inject constructor(
    private val repository: LearningPathRepository,
    private val resolveTrackPath: ResolveTrackPathUseCase
) {
    operator fun invoke(trackId: LearningTrackId): Flow<TrackPath> {
        val track = TrackCatalog.track(trackId)
        return repository.observeTrackProgress(trackId).map { resolveTrackPath(track, it) }
    }
}

class SelectActiveTrackUseCase @Inject constructor(
    private val repository: LearningPathRepository
) {
    suspend operator fun invoke(trackId: LearningTrackId, nowMillis: Long = System.currentTimeMillis()) {
        repository.setActiveTrack(trackId, nowMillis)
    }
}

// =========================================================================
// Lesson completion
// =========================================================================

class CompleteLessonNodeUseCase @Inject constructor(
    private val learningPathRepository: LearningPathRepository,
    private val vocabularyRepository: VocabularyRepository,
    private val studyLogRepository: StudyLogRepository,
    private val sm2Engine: Sm2Engine,
    private val calculateStreak: CalculateStreakUseCase
) {

    suspend operator fun invoke(
        trackId: LearningTrackId,
        nodeId: String,
        outcomes: List<LessonStepOutcome>,
        startedAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): LessonCompletionResult {
        require(outcomes.isNotEmpty()) { "A lesson needs at least one answered step" }
        val track = TrackCatalog.track(trackId)
        val node = requireNotNull(track.findNode(nodeId)) { "Unknown node $nodeId for track $trackId" }

        val correct = outcomes.count { it.isCorrect }
        val accuracy = (correct * 100.0 / outcomes.size).roundToInt()
        val maxCombo = LessonXpRules.maxCombo(outcomes)
        val xp = LessonXpRules.calculate(node.type, correct, outcomes.size, maxCombo)

        // 1. Path progress: complete the node and open the next unfinished one.
        val previous = learningPathRepository.getTrackProgress(trackId)
        val completed = previous.completedNodeIds + nodeId
        val allNodes = track.allNodes
        val index = allNodes.indexOfFirst { it.id == nodeId }
        val nextNode = (allNodes.drop(index + 1) + allNodes.take(index + 1)).firstOrNull { it.id !in completed }
        val isActive = previous.isActive || learningPathRepository.getActiveTrackId() == null
        val progress = previous.copy(
            isActive = isActive,
            currentNodeId = nextNode?.id,
            completedNodeIds = completed,
            bestAccuracyPercent = maxOf(previous.bestAccuracyPercent, accuracy),
            lessonsCompleted = previous.lessonsCompleted + 1,
            totalXpEarned = previous.totalXpEarned + xp.totalXp,
            completedAtMillis = nowMillis
        )

        // 2. Daily quests.
        val reviewedWordIds = outcomes.flatMap { it.step.wordIds }.distinct()
        val dateIso = localDateIso(nowMillis, zoneId)
        val practiceTypes = setOf(PathNodeType.SM2_PRACTICE, PathNodeType.DEBUG_BOSS, PathNodeType.UNIT_EXAM)
        val quests = learningPathRepository.getDailyQuests(dateIso)
            .increment(DailyQuestType.COMPLETE_LESSON, 1)
            .increment(DailyQuestType.REVIEW_10_TERMS, reviewedWordIds.size)
            .increment(DailyQuestType.PRACTICE_OR_ARENA, if (node.type in practiceTypes) 1 else 0)

        val sessionDurationMs = (nowMillis - startedAtMillis).coerceAtLeast(MIN_SESSION_MS)
        learningPathRepository.recordLessonCompletion(
            LessonCompletionRecord(
                trackId = trackId,
                nodeId = nodeId,
                nodeType = node.type,
                updatedProgress = progress,
                updatedQuests = quests,
                xpEarned = xp.totalXp,
                accuracyPercent = accuracy,
                maxCombo = maxCombo,
                sessionDurationMs = sessionDurationMs,
                completedAtMillis = nowMillis
            )
        )

        // 3. SM-2: a word answered correctly everywhere is GOOD, any mistake resets it (FORGOT).
        reviewedWordIds.forEach { wordId ->
            val word = vocabularyRepository.getWordById(wordId) ?: return@forEach
            val allCorrect = outcomes.filter { wordId in it.step.wordIds }.all { it.isCorrect }
            val sm2 = sm2Engine.calculate(
                currentRepetitions = word.repetitions,
                currentEaseFactor = word.easeFactor,
                currentIntervalDays = word.intervalDays,
                quality = if (allCorrect) ReviewQuality.GOOD else ReviewQuality.FORGOT,
                nowMillis = nowMillis
            )
            vocabularyRepository.updateSrsState(
                wordId = wordId,
                repetitions = sm2.repetitions,
                easeFactor = sm2.easeFactor,
                intervalDays = sm2.intervalDays,
                nextReviewAt = sm2.nextReviewAt,
                srsUpdatedAt = nowMillis
            )
        }

        // 4. XP + streak + per-step accuracy/reviews live in study_logs (sync event is enqueued by recordLessonCompletion).
        outcomes.forEachIndexed { idx, outcome ->
            studyLogRepository.insertLog(
                StudyLog(
                    wordId = outcome.step.wordIds.firstOrNull(),
                    actionType = StudyActionType.LESSON,
                    isCorrect = outcome.isCorrect,
                    xpEarned = if (idx == 0) xp.totalXp else 0,
                    timestamp = nowMillis,
                    sessionDurationMs = if (idx == 0) sessionDurationMs else 0L
                )
            )
        }

        // 5. Lesson-first onboarding: remember that the first lesson happened before OAuth.
        val draft = learningPathRepository.getOnboardingDraft()
        if (!draft.firstLessonCompleted) {
            learningPathRepository.saveOnboardingDraft(
                draft.copy(firstLessonCompleted = true, firstLessonNodeId = nodeId, updatedAtMillis = nowMillis)
            )
        }

        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val streak = calculateStreak(studyLogRepository.observeAllLogs().first().map { it.timestamp }, today, zoneId)

        return LessonCompletionResult(
            xp = xp,
            accuracyPercent = accuracy,
            maxCombo = maxCombo,
            nextNodeId = nextNode?.id,
            progress = progress,
            quests = quests,
            streakDays = streak,
            reviewedWordIds = reviewedWordIds
        )
    }

    companion object {
        const val PASS_ACCURACY_PERCENT: Int = 50
        const val MIN_SESSION_MS: Long = 1_000L
    }
}

// =========================================================================
// Daily quests
// =========================================================================

class ObserveDailyQuestsUseCase @Inject constructor(
    private val repository: LearningPathRepository
) {
    operator fun invoke(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Flow<DailyQuestsState> = repository.observeDailyQuests(localDateIso(nowMillis, zoneId))
}

/** Used by the Arena (PvP, rooms) to advance `PRACTICE_OR_ARENA`, or by any screen that reviews terms. */
class IncrementDailyQuestUseCase @Inject constructor(
    private val repository: LearningPathRepository
) {
    suspend operator fun invoke(
        type: DailyQuestType,
        amount: Int = 1,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DailyQuestsState {
        val state = repository.getDailyQuests(localDateIso(nowMillis, zoneId))
        val updated = state.increment(type, amount)
        if (updated != state) repository.saveDailyQuests(updated, nowMillis)
        return updated
    }
}

class ClaimDailyQuestRewardUseCase @Inject constructor(
    private val repository: LearningPathRepository,
    private val studyLogRepository: StudyLogRepository
) {
    /** Returns the XP granted, or 0 when the quest is not finished or already claimed. */
    suspend operator fun invoke(
        type: DailyQuestType,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val state = repository.getDailyQuests(localDateIso(nowMillis, zoneId))
        val quest = state.quest(type)
        if (!quest.canClaim) return 0
        val updated = state.replace(quest.copy(claimed = true))
        repository.recordQuestClaim(updated, type, nowMillis)
        studyLogRepository.insertLog(
            StudyLog(
                actionType = StudyActionType.QUEST_REWARD,
                isCorrect = true,
                xpEarned = quest.rewardXp,
                timestamp = nowMillis
            )
        )
        return quest.rewardXp
    }
}

// =========================================================================
// Lesson-first onboarding draft
// =========================================================================

class UpdateOnboardingDraftUseCase @Inject constructor(
    private val repository: LearningPathRepository
) {
    suspend operator fun invoke(
        nowMillis: Long = System.currentTimeMillis(),
        transform: (OnboardingDraft) -> OnboardingDraft
    ): OnboardingDraft {
        val updated = transform(repository.getOnboardingDraft()).copy(updatedAtMillis = nowMillis)
        repository.saveOnboardingDraft(updated)
        updated.trackId?.let { repository.setActiveTrack(it, nowMillis) }
        return updated
    }
}
