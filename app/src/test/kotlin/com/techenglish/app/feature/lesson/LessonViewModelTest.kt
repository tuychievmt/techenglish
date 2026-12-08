package com.techenglish.app.feature.lesson

import androidx.lifecycle.SavedStateHandle
import com.techenglish.domain.algorithm.Sm2Engine
import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.CodeSnippet
import com.techenglish.domain.model.DailyQuestType
import com.techenglish.domain.model.DailyQuestsState
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonCompletionRecord
import com.techenglish.domain.model.LessonStep
import com.techenglish.domain.model.OnboardingDraft
import com.techenglish.domain.model.ProgrammingLanguage
import com.techenglish.domain.model.StudyLog
import com.techenglish.domain.model.TrackProgress
import com.techenglish.domain.model.Word
import com.techenglish.domain.repository.LearningPathRepository
import com.techenglish.domain.repository.LessonContentRepository
import com.techenglish.domain.repository.ProgrammingLanguageRepository
import com.techenglish.domain.repository.StudyLogRepository
import com.techenglish.domain.repository.VocabularyRepository
import com.techenglish.domain.usecase.CalculateStreakUseCase
import com.techenglish.domain.usecase.CompleteLessonNodeUseCase
import com.techenglish.domain.usecase.GenerateLessonUseCase
import com.techenglish.domain.usecase.LessonXpRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LessonViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private var fakeNowMillis: Long = 1_800_000_000_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeNowMillis = 1_800_000_000_000L
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `completing all 8 steps without mistakes grants combo bonus, perfect bonus, and 100 percent accuracy`() = runTest {
        val env = createEnvironment()
        val vm = env.createViewModel()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isLoading)
        assertEquals(8, vm.uiState.value.initialStepCount)

        // Advance time by 95 seconds over the lesson
        fakeNowMillis += 95_000L

        var safety = 0
        while (vm.uiState.value.summary == null && safety < 20) {
            safety++
            answerCurrentStepCorrectly(vm)
            advanceUntilIdle()
            assertTrue(
                "Expected Correct verdict on step $safety",
                vm.uiState.value.verdictState is LessonVerdictState.Correct
            )
            vm.continueAfterVerdict()
            advanceUntilIdle()
        }

        val summary = vm.uiState.value.summary
        assertNotNull("Summary must appear after completing all steps", summary)
        assertEquals(100, summary!!.accuracyPercent)
        assertEquals(8, summary.maxCombo)
        assertEquals(95, summary.elapsedSeconds)
        assertEquals(LessonXpRules.PERFECT_BONUS_XP, summary.xpBreakdown.perfectBonusXp)
        assertEquals(LessonXpRules.COMBO_BONUS_PER_STEP, summary.xpBreakdown.comboBonusXp)
        assertTrue(summary.totalXp > LessonXpRules.BASE_XP)
    }

    @Test
    fun `mistake resets combo, appends step to tail as retry, and reduces accuracy`() = runTest {
        val env = createEnvironment()
        val vm = env.createViewModel()
        advanceUntilIdle()

        val firstStep = vm.uiState.value.currentStep as LessonStep.SelectMeaning
        val wrongIndex = (firstStep.correctIndex + 1) % firstStep.options.size

        // Answer step 0 wrongly
        vm.onSelectOption(wrongIndex)
        vm.checkCurrentStep()
        advanceUntilIdle()

        val wrongState = vm.uiState.value
        assertEquals(0, wrongState.comboCount)
        assertEquals(1, wrongState.mistakeCount)
        assertEquals(9, wrongState.stepsQueue.size)
        assertTrue(wrongState.stepsQueue.last().isRetry)
        assertEquals(firstStep, wrongState.stepsQueue.last().step)
        assertTrue(wrongState.verdictState is LessonVerdictState.Wrong)

        // Open AI mistake explain dialog and verify inline AI explanation
        vm.openAiExplainDialog()
        advanceUntilIdle()
        val aiDialog = vm.uiState.value.aiExplainDialog
        assertNotNull(aiDialog)
        assertEquals(firstStep.options[firstStep.correctIndex], aiDialog!!.correctAnswer)
        assertEquals(firstStep.options[wrongIndex], aiDialog.userAnswer)
        assertEquals("Краткое AI-объяснение ошибки.", aiDialog.aiExplanation)
        assertFalse(aiDialog.isLoading)
        assertFalse(aiDialog.isGuest)
        vm.dismissAiExplainDialog()

        vm.continueAfterVerdict()
        advanceUntilIdle()

        // Complete all remaining steps (including the appended retry at the tail) correctly
        var sawRetryStep = false
        var safety = 0
        while (vm.uiState.value.summary == null && safety < 25) {
            safety++
            if (vm.uiState.value.isRetryStep) {
                sawRetryStep = true
            }
            answerCurrentStepCorrectly(vm)
            advanceUntilIdle()
            vm.continueAfterVerdict()
            advanceUntilIdle()
        }

        assertTrue("Mistaken step must be retried at the end of the lesson", sawRetryStep)
        val summary = vm.uiState.value.summary
        assertNotNull(summary)
        // 7 out of 8 first attempts were correct => 88%
        assertEquals(88, summary!!.accuracyPercent)
        assertEquals(0, summary.xpBreakdown.perfectBonusXp)
    }

    @Test
    fun `skipAudioFor15Minutes skips ListenOrSpeak now and auto-skips in next lesson within 15 minutes`() = runTest {
        val env = createEnvironment()
        val vm1 = env.createViewModel()
        advanceUntilIdle()

        // Advance until we reach the ListenOrSpeak step
        var reachedListen = false
        var safety = 0
        while (vm1.uiState.value.summary == null && safety < 20) {
            safety++
            if (vm1.uiState.value.currentStep is LessonStep.ListenOrSpeak) {
                reachedListen = true
                vm1.skipAudioFor15Minutes()
                advanceUntilIdle()
                break
            }
            answerCurrentStepCorrectly(vm1)
            advanceUntilIdle()
            vm1.continueAfterVerdict()
            advanceUntilIdle()
        }

        assertTrue("Lesson must contain a ListenOrSpeak step", reachedListen)
        val expectedUntil = fakeNowMillis + LessonAudioSkipStore.AUDIO_SKIP_DURATION_MILLIS
        assertEquals(expectedUntil, env.audioSkipStore.audioSkippedUntilMillis)
        assertFalse(
            "Current step must advance immediately past ListenOrSpeak",
            vm1.uiState.value.currentStep is LessonStep.ListenOrSpeak
        )

        // Start a second lesson 5 minutes later — ListenOrSpeak should be auto-skipped
        fakeNowMillis += 5L * 60L * 1000L
        val vm2 = env.createViewModel()
        advanceUntilIdle()

        var encounteredListenInVm2 = false
        safety = 0
        while (vm2.uiState.value.summary == null && safety < 20) {
            safety++
            if (vm2.uiState.value.currentStep is LessonStep.ListenOrSpeak) {
                encounteredListenInVm2 = true
                break
            }
            answerCurrentStepCorrectly(vm2)
            advanceUntilIdle()
            vm2.continueAfterVerdict()
            advanceUntilIdle()
        }
        assertFalse("ListenOrSpeak must be auto-skipped within the 15-minute window", encounteredListenInVm2)
        assertNotNull(vm2.uiState.value.summary)

        // Start a third lesson 16 minutes after skip — ListenOrSpeak should appear again
        fakeNowMillis += 11L * 60L * 1000L
        val vm3 = env.createViewModel()
        advanceUntilIdle()

        var encounteredListenInVm3 = false
        safety = 0
        while (vm3.uiState.value.summary == null && safety < 20) {
            safety++
            if (vm3.uiState.value.currentStep is LessonStep.ListenOrSpeak) {
                encounteredListenInVm3 = true
                break
            }
            answerCurrentStepCorrectly(vm3)
            advanceUntilIdle()
            vm3.continueAfterVerdict()
            advanceUntilIdle()
        }
        assertTrue("ListenOrSpeak must reappear after the 15-minute window expires", encounteredListenInVm3)
    }

    @Test
    fun `match pairs mismatch resets combo and allows recovery`() = runTest {
        val env = createEnvironment()
        val vm = env.createViewModel()
        advanceUntilIdle()

        // Step 0 is SelectMeaning -> answer correctly to get combo = 1
        answerCurrentStepCorrectly(vm)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.comboCount)
        vm.continueAfterVerdict()
        advanceUntilIdle()

        // Step 1 in LESSON template is MatchPairs
        val step = vm.uiState.value.currentStep as LessonStep.MatchPairs
        val input = vm.uiState.value.inputState
        val firstLeftTerm = input.matchLeftItems[0]
        val wrongRightIdx = input.matchRightItems.indexOfFirst { right ->
            step.pairs.none { it.first == firstLeftTerm && it.second == right }
        }
        assertTrue(wrongRightIdx >= 0)

        vm.onSelectMatchLeft(0)
        vm.onSelectMatchRight(wrongRightIdx)
        assertEquals(0, vm.uiState.value.comboCount)
        assertTrue(vm.uiState.value.inputState.hadMatchMistake)
        assertTrue(vm.uiState.value.inputState.matchFlashState is MatchFlashState.Mismatch)

        // Now match all pairs cleanly
        answerMatchPairs(vm, step)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.verdictState is LessonVerdictState.Correct)
    }

    @Test
    fun `guest mistake explain dialog falls back to local explanation and guest flag`() = runTest {
        val env = createEnvironment(aiResult = MistakeAiExplainResult.GuestNotSignedIn)
        val vm = env.createViewModel()
        advanceUntilIdle()

        val firstStep = vm.uiState.value.currentStep as LessonStep.SelectMeaning
        val wrongIndex = (firstStep.correctIndex + 1) % firstStep.options.size
        vm.onSelectOption(wrongIndex)
        vm.checkCurrentStep()
        advanceUntilIdle()

        vm.openAiExplainDialog()
        advanceUntilIdle()
        val dialog = vm.uiState.value.aiExplainDialog!!
        assertFalse(dialog.isLoading)
        assertTrue(dialog.isGuest)
        assertTrue(dialog.explanation.isNotBlank())
    }

    // ------------------------------------------------------------------ Helpers

    private fun answerCurrentStepCorrectly(vm: LessonViewModel) {
        val state = vm.uiState.value
        when (val step = state.currentStep) {
            is LessonStep.SelectMeaning -> {
                vm.onSelectOption(step.correctIndex)
                vm.checkCurrentStep()
            }
            is LessonStep.DebugSnippet -> {
                vm.onSelectOption(step.correctIndex)
                vm.checkCurrentStep()
            }
            is LessonStep.ExplainCode -> {
                vm.onSelectOption(step.correctIndex)
                vm.checkCurrentStep()
            }
            is LessonStep.BuildPhrase -> {
                val bank = state.inputState.phraseBankTokens
                val used = mutableSetOf<Int>()
                step.targetTokens.forEach { target ->
                    val idx = bank.indices.first { it !in used && bank[it].equals(target, ignoreCase = true) }
                    used += idx
                    vm.onTapPhraseBankToken(idx)
                }
                vm.checkCurrentStep()
            }
            is LessonStep.MatchPairs -> {
                answerMatchPairs(vm, step)
            }
            is LessonStep.ListenOrSpeak -> {
                vm.onSpokenOrTypedTextChange(step.targetText)
                vm.checkCurrentStep()
            }
            null -> Unit
        }
    }

    private fun answerMatchPairs(vm: LessonViewModel, step: LessonStep.MatchPairs) {
        val input = vm.uiState.value.inputState
        val usedRight = input.matchedRightIndices.toMutableSet()
        input.matchLeftItems.forEachIndexed { leftIdx, leftTerm ->
            if (leftIdx !in input.matchedLeftIndices) {
                val rightIdx = input.matchRightItems.indices.first { rIdx ->
                    rIdx !in usedRight && step.pairs.any { it.first == leftTerm && it.second == input.matchRightItems[rIdx] }
                }
                usedRight += rightIdx
                vm.onSelectMatchLeft(leftIdx)
                vm.onSelectMatchRight(rightIdx)
            }
        }
    }

    private inner class TestEnv(
        val audioSkipStore: LessonAudioSkipStore,
        val generateLessonUseCase: GenerateLessonUseCase,
        val completeLessonNodeUseCase: CompleteLessonNodeUseCase,
        val aiResult: MistakeAiExplainResult
    ) {
        fun createViewModel(
            trackId: LearningTrackId = LearningTrackId.BACKEND,
            nodeId: String = TrackCatalog.track(trackId).allNodes.first().id,
            isOnboarding: Boolean = false
        ): LessonViewModel = LessonViewModel(
            savedStateHandle = SavedStateHandle(
                mapOf(
                    LessonViewModel.ARG_TRACK_ID to trackId.name,
                    LessonViewModel.ARG_NODE_ID to nodeId,
                    LessonViewModel.ARG_IS_ONBOARDING to isOnboarding
                )
            ),
            generateLessonUseCase = generateLessonUseCase,
            completeLessonNodeUseCase = completeLessonNodeUseCase,
            audioSkipStore = audioSkipStore,
            clock = LessonClock { fakeNowMillis },
            mediaController = NoOpLessonMediaController,
            aiExplainer = object : LessonAiExplainer {
                override suspend fun explainMistake(
                    trackId: LearningTrackId,
                    stepType: String,
                    prompt: String,
                    userAnswer: String,
                    correctAnswer: String
                ): MistakeAiExplainResult = aiResult
            }
        )
    }

    private fun createEnvironment(
        aiResult: MistakeAiExplainResult = MistakeAiExplainResult.Success(
            explanation = "Краткое AI-объяснение ошибки.",
            whyWrong = "Перепутаны термины.",
            rule = "Запомните ключевое отличие.",
            example = "Example usage.",
            remainingQuota = 14
        )
    ): TestEnv {
        val words = listOf("Backend", "Databases", "Networking", "DevOps", "Security").flatMapIndexed { cIdx, cat ->
            (1..5).map { n ->
                Word(
                    id = cIdx * 10 + n,
                    categoryId = cIdx + 1,
                    categoryName = cat,
                    term = "${cat.lowercase()} term$n",
                    transcription = "",
                    translation = "перевод $cat $n",
                    example = "We configure ${cat.lowercase()} term$n for production traffic.",
                    explanationRu = ""
                )
            }
        }
        val languages = listOf("python", "go", "java", "sql", "kotlin").mapIndexed { idx, slug ->
            ProgrammingLanguage(
                id = idx + 1, slug = slug, name = slug.replaceFirstChar { it.uppercase() },
                descriptionEn = "", descriptionRu = "", historyEn = "", historyRu = "",
                paradigms = emptyList(), domains = emptyList(), frameworks = emptyList(),
                typingSystem = "", memoryManagement = "", difficulty = "", yearCreated = 2000,
                creator = "", accentColorHex = "#FFFFFF"
            )
        }
        val snippets = languages.flatMap { lang ->
            listOf("http_request" to "HTTP-запрос", "json_parsing" to "Парсинг JSON", "error_handling" to "Обработка ошибок")
                .mapIndexed { i, (key, title) ->
                    CodeSnippet(
                        id = lang.id * 100 + i, languageId = lang.id, taskKey = key,
                        taskTitleEn = key, taskTitleRu = title,
                        code = "def handle_$key(request):\n    result = process(request)\n    return result",
                        explanationEn = "", explanationRu = "Пример: $title",
                        lineExplanations = emptyList(), keywords = emptyList()
                    )
                }
        }

        val vocabRepo = InMemoryVocabularyRepository(words)
        val studyLogRepo = InMemoryStudyLogRepository()
        val pathRepo = InMemoryLearningPathRepository()
        val generate = GenerateLessonUseCase(
            lessonContentRepository = InMemoryLessonContentRepository(words),
            programmingLanguageRepository = InMemoryProgrammingLanguageRepository(languages, snippets)
        )
        val complete = CompleteLessonNodeUseCase(
            learningPathRepository = pathRepo,
            vocabularyRepository = vocabRepo,
            studyLogRepository = studyLogRepo,
            sm2Engine = Sm2Engine(),
            calculateStreak = CalculateStreakUseCase()
        )
        return TestEnv(LessonAudioSkipStore(), generate, complete, aiResult)
    }

    // ------------------------------------------------------------------ Lightweight Fakes

    private class InMemoryLessonContentRepository(private val words: List<Word>) : LessonContentRepository {
        override suspend fun getWordsByCategoryNames(categoryNames: List<String>): List<Word> {
            val wanted = categoryNames.map { it.lowercase() }.toSet()
            return words.filter { it.categoryName.lowercase() in wanted }
        }
    }

    private class InMemoryProgrammingLanguageRepository(
        private val languages: List<ProgrammingLanguage>,
        private val snippets: List<CodeSnippet>
    ) : ProgrammingLanguageRepository {
        override fun observeAllLanguages(): Flow<List<ProgrammingLanguage>> = flowOf(languages)
        override fun observeLanguageById(id: Int): Flow<ProgrammingLanguage?> = flowOf(languages.firstOrNull { it.id == id })
        override fun observeSnippetsByLanguage(languageId: Int): Flow<List<CodeSnippet>> =
            flowOf(snippets.filter { it.languageId == languageId })
        override suspend fun getAllLanguages(): List<ProgrammingLanguage> = languages
        override suspend fun getLanguageById(id: Int): ProgrammingLanguage? = languages.firstOrNull { it.id == id }
        override suspend fun getSnippetById(snippetId: Int): CodeSnippet? = snippets.firstOrNull { it.id == snippetId }
        override suspend fun getSnippetsByLanguage(languageId: Int): List<CodeSnippet> =
            snippets.filter { it.languageId == languageId }
        override suspend fun getSnippetByLanguageAndTask(languageId: Int, taskKey: String): CodeSnippet? =
            snippets.firstOrNull { it.languageId == languageId && it.taskKey == taskKey }
        override suspend fun getCommonTaskKeys(langAId: Int, langBId: Int): List<String> =
            snippets.map { it.taskKey }.distinct()
    }

    private class InMemoryLearningPathRepository : LearningPathRepository {
        private val progressMap = MutableStateFlow<Map<LearningTrackId, TrackProgress>>(emptyMap())
        private val questsMap = MutableStateFlow<Map<String, DailyQuestsState>>(emptyMap())
        private val draftFlow = MutableStateFlow(OnboardingDraft())

        override fun observeActiveTrackId(): Flow<LearningTrackId?> =
            progressMap.map { map -> map.values.firstOrNull { it.isActive }?.trackId }
        override suspend fun getActiveTrackId(): LearningTrackId? =
            progressMap.value.values.firstOrNull { it.isActive }?.trackId
        override suspend fun setActiveTrack(trackId: LearningTrackId, nowMillis: Long) {
            progressMap.value = progressMap.value.mapValues { (k, v) -> v.copy(isActive = k == trackId) } +
                (trackId to (progressMap.value[trackId] ?: TrackProgress(trackId)).copy(isActive = true))
        }
        override fun observeTrackProgress(trackId: LearningTrackId): Flow<TrackProgress> =
            progressMap.map { it[trackId] ?: TrackProgress(trackId) }
        override suspend fun getTrackProgress(trackId: LearningTrackId): TrackProgress =
            progressMap.value[trackId] ?: TrackProgress(trackId)
        override suspend fun saveTrackProgress(progress: TrackProgress, nowMillis: Long) {
            progressMap.value = progressMap.value + (progress.trackId to progress)
        }
        override fun observeDailyQuests(dateIso: String): Flow<DailyQuestsState> =
            questsMap.map { it[dateIso] ?: DailyQuestsState.fresh(dateIso) }
        override suspend fun getDailyQuests(dateIso: String): DailyQuestsState =
            questsMap.value[dateIso] ?: DailyQuestsState.fresh(dateIso)
        override suspend fun saveDailyQuests(state: DailyQuestsState, nowMillis: Long) {
            questsMap.value = questsMap.value + (state.dateIso to state)
        }
        override suspend fun recordLessonCompletion(record: LessonCompletionRecord) {
            progressMap.value = progressMap.value + (record.trackId to record.updatedProgress)
            questsMap.value = questsMap.value + (record.updatedQuests.dateIso to record.updatedQuests)
        }
        override suspend fun recordQuestClaim(state: DailyQuestsState, type: DailyQuestType, nowMillis: Long) {
            questsMap.value = questsMap.value + (state.dateIso to state)
        }
        override fun observeOnboardingDraft(): Flow<OnboardingDraft> = draftFlow
        override suspend fun getOnboardingDraft(): OnboardingDraft = draftFlow.value
        override suspend fun saveOnboardingDraft(draft: OnboardingDraft) { draftFlow.value = draft }
    }

    private class InMemoryVocabularyRepository(initial: List<Word>) : VocabularyRepository {
        private val words = initial.associateBy { it.id }.toMutableMap()
        override fun observeCategories() = flowOf(emptyList<com.techenglish.domain.model.Category>())
        override fun observeCategoryProgress() = flowOf(emptyList<com.techenglish.domain.model.CategoryProgress>())
        override fun observeAllWords() = flowOf(words.values.toList())
        override fun observeDueWords(nowMillis: Long, limit: Int) = flowOf(words.values.take(limit))
        override fun observeDueCount(nowMillis: Long) = flowOf(words.size)
        override fun observeTotalWordCount() = flowOf(words.size)
        override fun observeLearnedWordCount() = flowOf(words.values.count { it.repetitions > 0 })
        override fun searchWords(query: String) = flowOf(words.values.toList())
        override suspend fun getDueWords(nowMillis: Long, limit: Int, categoryId: Int?): List<Word> = words.values.take(limit)
        override suspend fun getDueCount(nowMillis: Long): Int = words.size
        override suspend fun getWordById(wordId: Int): Word? = words[wordId]
        override suspend fun findByExactTerm(term: String): Word? = words.values.firstOrNull { it.term.equals(term, true) }
        override suspend fun findByTermPrefix(prefix: String): Word? = words.values.firstOrNull { it.term.startsWith(prefix, true) }
        override suspend fun getRandomWords(limit: Int): List<Word> = words.values.take(limit)
        override suspend fun getSystemCategoryId(): Int = 1
        override suspend fun insertWord(word: Word): Long { words[word.id] = word; return word.id.toLong() }
        override suspend fun updateWord(word: Word) { words[word.id] = word }
        override suspend fun updateSrsState(
            wordId: Int, repetitions: Int, easeFactor: Float, intervalDays: Int, nextReviewAt: Long
        ) {
            words[wordId]?.let {
                words[wordId] = it.copy(
                    repetitions = repetitions,
                    easeFactor = easeFactor,
                    intervalDays = intervalDays,
                    nextReviewAt = nextReviewAt
                )
            }
        }
        override suspend fun setFavorite(wordId: Int, isFavorite: Boolean) = Unit
        override suspend fun deleteCustomWord(wordId: Int): Boolean = words.remove(wordId) != null
    }

    private class InMemoryStudyLogRepository : StudyLogRepository {
        private val logs = MutableStateFlow<List<StudyLog>>(emptyList())
        override suspend fun insertLog(log: StudyLog): Long {
            logs.value = logs.value + log
            return logs.value.size.toLong()
        }
        override fun observeAllLogs(): Flow<List<StudyLog>> = logs
        override fun observeRecentLogs(limit: Int): Flow<List<StudyLog>> = logs.map { it.takeLast(limit) }
        override fun observeCompletedScenarioIds(): Flow<Set<Int>> = flowOf(emptySet())
        override fun observeTotalXp(): Flow<Int> = logs.map { list -> list.sumOf { it.xpEarned } }
        override fun observeTodayReviewedCards(startOfDayMillis: Long): Flow<Int> =
            logs.map { list -> list.count { it.timestamp >= startOfDayMillis } }
        override fun observeTodayActivityCount(startOfDayMillis: Long): Flow<Int> =
            logs.map { list -> list.count { it.timestamp >= startOfDayMillis } }
    }
}
