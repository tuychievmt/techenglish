package com.techenglish.app.feature.lesson

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonStep
import com.techenglish.domain.model.LessonStepOutcome
import com.techenglish.domain.usecase.CompleteLessonNodeUseCase
import com.techenglish.domain.usecase.GenerateLessonUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlin.random.Random

@HiltViewModel
class LessonViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val generateLessonUseCase: GenerateLessonUseCase,
    private val completeLessonNodeUseCase: CompleteLessonNodeUseCase,
    private val audioSkipStore: LessonAudioSkipStore,
    private val clock: LessonClock,
    private val mediaController: LessonMediaController,
    private val aiExplainer: LessonAiExplainer
) : ViewModel() {

    private val trackId: LearningTrackId = LearningTrackId.fromRaw(
        savedStateHandle.get<String>(ARG_TRACK_ID)
    ) ?: LearningTrackId.DEFAULT

    private val nodeId: String = savedStateHandle.get<String>(ARG_NODE_ID)
        ?.takeIf { it.isNotBlank() }
        ?: TrackCatalog.track(trackId).allNodes.first().id

    private val isOnboarding: Boolean = savedStateHandle.get<Boolean>(ARG_IS_ONBOARDING) ?: false

    private val _uiState = MutableStateFlow(
        LessonUiState(
            isLoading = true,
            trackId = trackId,
            nodeId = nodeId,
            isOnboarding = isOnboarding,
            audioSkippedUntilMillis = audioSkipStore.audioSkippedUntilMillis
        )
    )
    val uiState: StateFlow<LessonUiState> = _uiState.asStateFlow()

    private var startedAtMillis: Long = 0L
    private val firstAttemptOutcomes = mutableListOf<LessonStepOutcome>()
    private var flashResetJob: Job? = null
    private var aiExplainJob: Job? = null
    private var completionInFlight: Boolean = false

    init {
        loadLesson()
    }

    fun loadLesson() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, summary = null) }
            runCatching {
                val now = clock.nowMillis()
                startedAtMillis = now
                firstAttemptOutcomes.clear()
                completionInFlight = false
                generateLessonUseCase(trackId = trackId, nodeId = nodeId, nowMillis = now)
            }.onSuccess { lesson ->
                val entries = lesson.steps.map { LessonStepEntry(step = it, isRetry = false) }
                val now = clock.nowMillis()
                val (startIdx, autoSkipped) = findNextPlayableIndex(
                    entries = entries,
                    fromIndex = 0,
                    nowMillis = now
                )
                val firstStep = entries.getOrNull(startIdx)?.step
                _uiState.value = LessonUiState(
                    isLoading = false,
                    trackId = lesson.trackId,
                    nodeId = lesson.nodeId,
                    unitTitleRu = lesson.unitTitleRu,
                    isOnboarding = isOnboarding,
                    stepsQueue = entries,
                    currentStepIndex = startIdx,
                    initialStepCount = entries.size,
                    completedUniqueSteps = autoSkipped,
                    audioSkippedUntilMillis = audioSkipStore.audioSkippedUntilMillis,
                    inputState = firstStep?.let { prepareInputState(it, startIdx) } ?: LessonInputState()
                )
                if (firstStep == null) {
                    finishLesson()
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Не удалось загрузить урок"
                    )
                }
            }
        }
    }

    // ------------------------------------------------------------------ Step inputs

    fun onSelectOption(index: Int) {
        val state = _uiState.value
        if (state.verdictState !is LessonVerdictState.Hidden) return
        _uiState.update { it.copy(inputState = it.inputState.copy(selectedOptionIndex = index)) }
    }

    fun onTapPhraseBankToken(bankIndex: Int) {
        val state = _uiState.value
        if (state.verdictState !is LessonVerdictState.Hidden) return
        val input = state.inputState
        if (bankIndex !in input.phraseBankTokens.indices) return
        if (bankIndex in input.selectedBankIndices) return
        _uiState.update {
            it.copy(
                inputState = input.copy(
                    selectedBankIndices = input.selectedBankIndices + bankIndex
                )
            )
        }
    }

    fun onRemoveAnswerToken(answerPosition: Int) {
        val state = _uiState.value
        if (state.verdictState !is LessonVerdictState.Hidden) return
        val input = state.inputState
        if (answerPosition !in input.selectedBankIndices.indices) return
        val updated = input.selectedBankIndices.toMutableList().apply { removeAt(answerPosition) }
        _uiState.update {
            it.copy(inputState = input.copy(selectedBankIndices = updated))
        }
    }

    fun onSelectMatchLeft(leftIndex: Int) {
        val state = _uiState.value
        val step = state.currentStep as? LessonStep.MatchPairs ?: return
        if (state.verdictState !is LessonVerdictState.Hidden) return
        val input = state.inputState
        if (leftIndex in input.matchedLeftIndices) return

        val toggledLeft = if (input.selectedLeftIndex == leftIndex) null else leftIndex
        val rightIdx = input.selectedRightIndex
        if (toggledLeft != null && rightIdx != null) {
            evaluateMatchSelection(step, toggledLeft, rightIdx)
        } else {
            _uiState.update {
                it.copy(inputState = input.copy(selectedLeftIndex = toggledLeft, matchFlashState = null))
            }
        }
    }

    fun onSelectMatchRight(rightIndex: Int) {
        val state = _uiState.value
        val step = state.currentStep as? LessonStep.MatchPairs ?: return
        if (state.verdictState !is LessonVerdictState.Hidden) return
        val input = state.inputState
        if (rightIndex in input.matchedRightIndices) return

        val toggledRight = if (input.selectedRightIndex == rightIndex) null else rightIndex
        val leftIdx = input.selectedLeftIndex
        if (leftIdx != null && toggledRight != null) {
            evaluateMatchSelection(step, leftIdx, toggledRight)
        } else {
            _uiState.update {
                it.copy(inputState = input.copy(selectedRightIndex = toggledRight, matchFlashState = null))
            }
        }
    }

    private fun evaluateMatchSelection(step: LessonStep.MatchPairs, leftIdx: Int, rightIdx: Int) {
        val state = _uiState.value
        val input = state.inputState
        val leftTerm = input.matchLeftItems.getOrNull(leftIdx) ?: return
        val rightTranslation = input.matchRightItems.getOrNull(rightIdx) ?: return
        val isMatch = step.pairs.any { it.first == leftTerm && it.second == rightTranslation }

        flashResetJob?.cancel()
        if (isMatch) {
            val newMatchedLeft = input.matchedLeftIndices + leftIdx
            val newMatchedRight = input.matchedRightIndices + rightIdx
            val allMatched = newMatchedLeft.size >= step.pairs.size

            if (allMatched) {
                val entry = state.currentEntry ?: return
                val cleanStep = !input.hadMatchMistake
                if (!entry.isRetry) {
                    firstAttemptOutcomes += LessonStepOutcome(step = step, isCorrect = cleanStep)
                }
                val nextCombo = if (cleanStep) state.comboCount + 1 else 1
                val nextMaxCombo = maxOf(state.maxCombo, nextCombo)
                _uiState.update {
                    it.copy(
                        comboCount = nextCombo,
                        maxCombo = nextMaxCombo,
                        completedUniqueSteps = (it.completedUniqueSteps + 1).coerceAtMost(it.initialStepCount),
                        accuracyPercent = computeAccuracyPercent(),
                        elapsedSeconds = currentElapsedSeconds(),
                        inputState = input.copy(
                            selectedLeftIndex = null,
                            selectedRightIndex = null,
                            matchedLeftIndices = newMatchedLeft,
                            matchedRightIndices = newMatchedRight,
                            matchFlashState = MatchFlashState.Matched(leftIdx, rightIdx)
                        ),
                        verdictState = LessonVerdictState.Correct(comboCount = nextCombo)
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        inputState = input.copy(
                            selectedLeftIndex = null,
                            selectedRightIndex = null,
                            matchedLeftIndices = newMatchedLeft,
                            matchedRightIndices = newMatchedRight,
                            matchFlashState = MatchFlashState.Matched(leftIdx, rightIdx)
                        )
                    )
                }
                scheduleFlashClear()
            }
        } else {
            _uiState.update {
                it.copy(
                    comboCount = 0,
                    mistakeCount = it.mistakeCount + 1,
                    inputState = input.copy(
                        selectedLeftIndex = null,
                        selectedRightIndex = null,
                        matchFlashState = MatchFlashState.Mismatch(leftIdx, rightIdx),
                        hadMatchMistake = true
                    )
                )
            }
            scheduleFlashClear()
        }
    }

    private fun scheduleFlashClear() {
        flashResetJob = viewModelScope.launch {
            delay(MATCH_FLASH_DURATION_MS)
            _uiState.update { state ->
                if (state.inputState.matchFlashState != null) {
                    state.copy(inputState = state.inputState.copy(matchFlashState = null))
                } else {
                    state
                }
            }
        }
    }

    fun onSpokenOrTypedTextChange(text: String) {
        val state = _uiState.value
        if (state.verdictState !is LessonVerdictState.Hidden) return
        _uiState.update {
            it.copy(inputState = it.inputState.copy(spokenOrTypedText = text, speechError = null))
        }
    }

    fun onSpeechListeningChanged(listening: Boolean) {
        _uiState.update {
            it.copy(inputState = it.inputState.copy(isListening = listening, speechError = null))
        }
    }

    fun onSpeechRecognized(text: String, isFinal: Boolean) {
        _uiState.update {
            it.copy(
                inputState = it.inputState.copy(
                    spokenOrTypedText = text,
                    isListening = !isFinal,
                    speechError = null
                )
            )
        }
    }

    fun onSpeechError(message: String) {
        _uiState.update {
            it.copy(
                inputState = it.inputState.copy(
                    isListening = false,
                    speechError = message
                )
            )
        }
    }

    fun speakText(text: String, speed: Float = 1.0f) {
        mediaController.speak(text = text, speed = speed)
    }

    fun toggleMicListening() {
        val state = _uiState.value
        if (state.verdictState !is LessonVerdictState.Hidden) return
        if (state.inputState.isListening) {
            mediaController.stopListening()
            onSpeechListeningChanged(false)
            return
        }
        val started = mediaController.startListening(
            onPartialResult = { partial -> onSpeechRecognized(partial, isFinal = false) },
            onFinalResult = { finalText -> onSpeechRecognized(finalText, isFinal = true) },
            onError = { errorMsg -> onSpeechError(errorMsg) }
        )
        if (started) {
            onSpeechListeningChanged(true)
        }
    }

    fun stopMedia() {
        mediaController.stopAudio()
        mediaController.stopListening()
        if (_uiState.value.inputState.isListening) {
            onSpeechListeningChanged(false)
        }
    }

    override fun onCleared() {
        super.onCleared()
        mediaController.stopAudio()
        mediaController.stopListening()
    }

    fun skipAudioFor15Minutes() {
        val state = _uiState.value
        if (state.currentStep !is LessonStep.ListenOrSpeak) return
        val now = clock.nowMillis()
        val until = audioSkipStore.skipForMillis(now)
        val updatedCompleted = (state.completedUniqueSteps + 1).coerceAtMost(state.initialStepCount)
        _uiState.update {
            it.copy(
                audioSkippedUntilMillis = until,
                completedUniqueSteps = updatedCompleted,
                verdictState = LessonVerdictState.Hidden
            )
        }
        advanceFromCurrentStep()
    }

    // ------------------------------------------------------------------ Checking & flow

    fun checkCurrentStep() {
        val state = _uiState.value
        if (!state.canCheckAnswer) return
        val entry = state.currentEntry ?: return
        val step = entry.step
        val input = state.inputState

        val evaluation = evaluateStep(step, input)
        if (!entry.isRetry) {
            firstAttemptOutcomes += LessonStepOutcome(step = step, isCorrect = evaluation.isCorrect)
        }

        if (evaluation.isCorrect) {
            val nextCombo = state.comboCount + 1
            val nextMaxCombo = maxOf(state.maxCombo, nextCombo)
            _uiState.update {
                it.copy(
                    comboCount = nextCombo,
                    maxCombo = nextMaxCombo,
                    completedUniqueSteps = (it.completedUniqueSteps + 1).coerceAtMost(it.initialStepCount),
                    accuracyPercent = computeAccuracyPercent(),
                    elapsedSeconds = currentElapsedSeconds(),
                    verdictState = LessonVerdictState.Correct(
                        comboCount = nextCombo,
                        explanation = evaluation.explanation.takeIf { exp -> exp.isNotBlank() }
                    )
                )
            }
        } else {
            val retryQueue = state.stepsQueue + LessonStepEntry(step = step, isRetry = true)
            _uiState.update {
                it.copy(
                    stepsQueue = retryQueue,
                    comboCount = 0,
                    mistakeCount = it.mistakeCount + 1,
                    accuracyPercent = computeAccuracyPercent(),
                    elapsedSeconds = currentElapsedSeconds(),
                    verdictState = LessonVerdictState.Wrong(
                        correctAnswer = evaluation.correctAnswer,
                        explanation = evaluation.explanation,
                        userAnswer = evaluation.userAnswer,
                        stepPrompt = evaluation.stepPrompt,
                        stepType = evaluation.stepType
                    )
                )
            }
        }
    }

    fun continueAfterVerdict() {
        val state = _uiState.value
        if (state.verdictState is LessonVerdictState.Hidden) return
        advanceFromCurrentStep()
    }

    private fun advanceFromCurrentStep() {
        stopMedia()
        val state = _uiState.value
        val now = clock.nowMillis()
        val (nextIdx, autoSkipped) = findNextPlayableIndex(
            entries = state.stepsQueue,
            fromIndex = state.currentStepIndex + 1,
            nowMillis = now
        )
        val totalCompleted = (state.completedUniqueSteps + autoSkipped).coerceAtMost(state.initialStepCount)
        val nextStep = state.stepsQueue.getOrNull(nextIdx)?.step
        if (nextStep == null) {
            _uiState.update {
                it.copy(
                    currentStepIndex = nextIdx,
                    completedUniqueSteps = totalCompleted,
                    verdictState = LessonVerdictState.Hidden,
                    aiExplainDialog = null,
                    elapsedSeconds = currentElapsedSeconds()
                )
            }
            aiExplainJob?.cancel()
            finishLesson()
        } else {
            aiExplainJob?.cancel()
            _uiState.update {
                it.copy(
                    currentStepIndex = nextIdx,
                    completedUniqueSteps = totalCompleted,
                    verdictState = LessonVerdictState.Hidden,
                    aiExplainDialog = null,
                    inputState = prepareInputState(nextStep, nextIdx),
                    elapsedSeconds = currentElapsedSeconds()
                )
            }
        }
    }

    private fun finishLesson() {
        if (completionInFlight) return
        completionInFlight = true
        viewModelScope.launch {
            val now = clock.nowMillis()
            val elapsed = ((now - startedAtMillis) / 1000L).toInt().coerceAtLeast(1)
            val state = _uiState.value
            val outcomes = if (firstAttemptOutcomes.isNotEmpty()) {
                firstAttemptOutcomes.toList()
            } else {
                // Edge case: if every step in a custom test lesson was skipped, keep a valid outcome.
                state.stepsQueue.firstOrNull()?.let { listOf(LessonStepOutcome(it.step, true)) }.orEmpty()
            }
            if (outcomes.isEmpty()) {
                completionInFlight = false
                return@launch
            }
            runCatching {
                completeLessonNodeUseCase(
                    trackId = state.trackId,
                    nodeId = state.nodeId,
                    outcomes = outcomes,
                    startedAtMillis = startedAtMillis,
                    nowMillis = now
                )
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        elapsedSeconds = elapsed,
                        accuracyPercent = result.accuracyPercent,
                        summary = LessonSummaryState(
                            totalXp = result.xp.totalXp,
                            xpBreakdown = result.xp,
                            accuracyPercent = result.accuracyPercent,
                            elapsedSeconds = elapsed,
                            streakDays = result.streakDays,
                            maxCombo = maxOf(it.maxCombo, result.maxCombo),
                            unitTitleRu = it.unitTitleRu,
                            isOnboarding = it.isOnboarding
                        )
                    )
                }
            }.onFailure { err ->
                completionInFlight = false
                _uiState.update {
                    it.copy(errorMessage = err.localizedMessage ?: "Не удалось сохранить результат урока")
                }
            }
        }
    }

    // ------------------------------------------------------------------ Dialogs

    fun requestExit() {
        if (_uiState.value.summary != null) return
        _uiState.update { it.copy(showExitDialog = true) }
    }

    fun dismissExitDialog() {
        _uiState.update { it.copy(showExitDialog = false) }
    }

    fun openAiExplainDialog() {
        val wrong = _uiState.value.verdictState as? LessonVerdictState.Wrong ?: return
        val initial = AiMistakeExplainState(
            stepType = wrong.stepType,
            stepPrompt = wrong.stepPrompt,
            userAnswer = wrong.userAnswer,
            correctAnswer = wrong.correctAnswer,
            explanation = wrong.explanation,
            isLoading = true
        )
        _uiState.update { it.copy(aiExplainDialog = initial) }
        fetchAiMistakeExplanation(initial)
    }

    fun retryAiExplain() {
        val current = _uiState.value.aiExplainDialog ?: return
        val loading = current.copy(isLoading = true, isGuest = false, errorMessage = null)
        _uiState.update { it.copy(aiExplainDialog = loading) }
        fetchAiMistakeExplanation(loading)
    }

    private fun fetchAiMistakeExplanation(request: AiMistakeExplainState) {
        aiExplainJob?.cancel()
        val track = _uiState.value.trackId
        aiExplainJob = viewModelScope.launch {
            val result = aiExplainer.explainMistake(
                trackId = track,
                stepType = request.stepType,
                prompt = request.stepPrompt,
                userAnswer = request.userAnswer,
                correctAnswer = request.correctAnswer
            )
            _uiState.update { state ->
                val active = state.aiExplainDialog ?: return@update state
                val updated = when (result) {
                    is MistakeAiExplainResult.Success -> active.copy(
                        isLoading = false,
                        isGuest = false,
                        aiExplanation = result.explanation,
                        whyWrong = result.whyWrong.takeIf { it.isNotBlank() && it != result.explanation },
                        rule = result.rule.takeIf { it.isNotBlank() && it != result.explanation },
                        example = result.example.takeIf { it.isNotBlank() },
                        remainingQuota = result.remainingQuota,
                        errorMessage = null
                    )
                    MistakeAiExplainResult.GuestNotSignedIn -> active.copy(
                        isLoading = false,
                        isGuest = true,
                        errorMessage = null
                    )
                    is MistakeAiExplainResult.Failure -> active.copy(
                        isLoading = false,
                        isGuest = false,
                        errorMessage = result.messageRu
                    )
                }
                state.copy(aiExplainDialog = updated)
            }
        }
    }

    fun dismissAiExplainDialog() {
        aiExplainJob?.cancel()
        _uiState.update { it.copy(aiExplainDialog = null) }
    }

    // ------------------------------------------------------------------ Helpers

    private fun findNextPlayableIndex(
        entries: List<LessonStepEntry>,
        fromIndex: Int,
        nowMillis: Long
    ): Pair<Int, Int> {
        var idx = fromIndex
        var autoSkipped = 0
        while (idx < entries.size) {
            val entry = entries[idx]
            if (entry.step is LessonStep.ListenOrSpeak && audioSkipStore.isAudioSkipped(nowMillis)) {
                autoSkipped++
                idx++
            } else {
                break
            }
        }
        return idx to autoSkipped
    }

    private fun prepareInputState(step: LessonStep, seedOffset: Int): LessonInputState {
        val random = Random("${trackId.name}:$nodeId:$seedOffset".hashCode())
        return when (step) {
            is LessonStep.BuildPhrase -> {
                val bank = (step.targetTokens + step.distractorTokens).shuffled(random)
                LessonInputState(phraseBankTokens = bank)
            }
            is LessonStep.MatchPairs -> {
                val left = step.pairs.map { it.first }
                val right = step.pairs.map { it.second }.shuffled(random)
                LessonInputState(matchLeftItems = left, matchRightItems = right)
            }
            else -> LessonInputState()
        }
    }

    private data class StepEvaluation(
        val isCorrect: Boolean,
        val correctAnswer: String,
        val explanation: String,
        val userAnswer: String,
        val stepPrompt: String,
        val stepType: String
    )

    private fun evaluateStep(step: LessonStep, input: LessonInputState): StepEvaluation = when (step) {
        is LessonStep.SelectMeaning -> {
            val chosenIdx = input.selectedOptionIndex
            val correctText = step.options.getOrNull(step.correctIndex).orEmpty()
            val userText = chosenIdx?.let { step.options.getOrNull(it) }.orEmpty()
            StepEvaluation(
                isCorrect = chosenIdx == step.correctIndex,
                correctAnswer = correctText,
                explanation = "«${step.prompt}» переводится как «$correctText».",
                userAnswer = userText,
                stepPrompt = step.prompt,
                stepType = "SelectMeaning"
            )
        }
        is LessonStep.BuildPhrase -> {
            val chosenTokens = input.selectedBankIndices.mapNotNull { input.phraseBankTokens.getOrNull(it) }
            val isCorrect = chosenTokens.size == step.targetTokens.size &&
                chosenTokens.zip(step.targetTokens).all { (a, b) -> a.equals(b, ignoreCase = true) }
            StepEvaluation(
                isCorrect = isCorrect,
                correctAnswer = step.targetTokens.joinToString(" "),
                explanation = step.explanation,
                userAnswer = chosenTokens.joinToString(" "),
                stepPrompt = step.prompt,
                stepType = "BuildPhrase"
            )
        }
        is LessonStep.DebugSnippet -> {
            val chosenIdx = input.selectedOptionIndex
            val correctText = step.options.getOrNull(step.correctIndex).orEmpty()
            val userText = chosenIdx?.let { step.options.getOrNull(it) }.orEmpty()
            StepEvaluation(
                isCorrect = chosenIdx == step.correctIndex,
                correctAnswer = correctText,
                explanation = step.explanation,
                userAnswer = userText,
                stepPrompt = "Debug (${step.language}): ${step.buggyCode.lines().firstOrNull().orEmpty()}",
                stepType = "DebugSnippet"
            )
        }
        is LessonStep.ExplainCode -> {
            val chosenIdx = input.selectedOptionIndex
            val correctText = step.options.getOrNull(step.correctIndex).orEmpty()
            val userText = chosenIdx?.let { step.options.getOrNull(it) }.orEmpty()
            StepEvaluation(
                isCorrect = chosenIdx == step.correctIndex,
                correctAnswer = correctText,
                explanation = step.explanation,
                userAnswer = userText,
                stepPrompt = "Explain (${step.language}): ${step.codeSnippet.lines().firstOrNull().orEmpty()}",
                stepType = "ExplainCode"
            )
        }
        is LessonStep.ListenOrSpeak -> {
            val normalizedUser = normalizeSpeech(input.spokenOrTypedText)
            val accepted = (listOf(step.targetText) + step.acceptableVariants)
                .map(::normalizeSpeech)
                .filter { it.isNotEmpty() }
                .toSet()
            StepEvaluation(
                isCorrect = normalizedUser in accepted,
                correctAnswer = step.targetText,
                explanation = "Правильный термин: «${step.targetText}».",
                userAnswer = input.spokenOrTypedText.trim(),
                stepPrompt = step.prompt,
                stepType = "ListenOrSpeak"
            )
        }
        is LessonStep.MatchPairs -> {
            StepEvaluation(
                isCorrect = !input.hadMatchMistake,
                correctAnswer = step.pairs.joinToString(", ") { "${it.first} — ${it.second}" },
                explanation = "",
                userAnswer = "",
                stepPrompt = "MatchPairs",
                stepType = "MatchPairs"
            )
        }
    }

    private fun computeAccuracyPercent(): Int {
        if (firstAttemptOutcomes.isEmpty()) return 100
        val correct = firstAttemptOutcomes.count { it.isCorrect }
        return (correct * 100.0 / firstAttemptOutcomes.size).roundToInt()
    }

    private fun currentElapsedSeconds(): Int {
        if (startedAtMillis <= 0L) return 0
        return ((clock.nowMillis() - startedAtMillis) / 1000L).toInt().coerceAtLeast(0)
    }

    companion object {
        const val ARG_TRACK_ID = "trackId"
        const val ARG_NODE_ID = "nodeId"
        const val ARG_IS_ONBOARDING = "isOnboarding"
        private const val MATCH_FLASH_DURATION_MS = 380L
        private val NORMALIZE_REGEX = Regex("[^a-z0-9а-яё ]")
        private val MULTISPACE_REGEX = Regex("\\s+")

        internal fun normalizeSpeech(raw: String): String = raw
            .trim()
            .lowercase()
            .replace('-', ' ')
            .replace(NORMALIZE_REGEX, "")
            .replace(MULTISPACE_REGEX, " ")
            .trim()
    }
}
