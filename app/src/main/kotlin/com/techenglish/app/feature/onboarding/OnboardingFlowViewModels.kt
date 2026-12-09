package com.techenglish.app.feature.onboarding

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techenglish.app.core.database.dao.SocialCacheDao
import com.techenglish.app.core.designsystem.toUserMessageRu
import com.techenglish.app.core.network.TechEnglishApiClient
import com.techenglish.app.core.security.AndroidKeystoreTokenStore
import com.techenglish.app.core.security.OAuthCallbackEvent
import com.techenglish.app.core.security.OAuthCallbackHandler
import com.techenglish.app.feature.stage3.GuestProgressTransfer
import com.techenglish.domain.model.AuthProvider
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonStepOutcome
import com.techenglish.domain.repository.LearningPathRepository
import com.techenglish.domain.repository.SettingsRepository
import com.techenglish.domain.usecase.CompleteLessonNodeUseCase
import com.techenglish.domain.usecase.GenerateLessonUseCase
import com.techenglish.domain.usecase.SelectActiveTrackUseCase
import com.techenglish.domain.usecase.UpdateOnboardingDraftUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// =========================================================================
// TechEnglish 4.0.0 — lesson-first onboarding and deferred OAuth (Фаза 3)
// =========================================================================

/** Decides on app start whether to show Welcome, only the track question, the save-progress screen or «Путь». */
class OnboardingEntryResolver @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val tokenStore: AndroidKeystoreTokenStore,
    private val socialCacheDao: SocialCacheDao,
    private val learningPathRepository: LearningPathRepository
) {
    suspend fun resolve(): OnboardingEntry {
        val settings = settingsRepository.observeSettings().first()
        val session = tokenStore.sessionFlow.first()
        val hasCloudSession = !session.isGuest && !tokenStore.getAccessToken().isNullOrBlank()
        val hasSavedProfile = runCatching { socialCacheDao.getProfile() }.getOrNull() != null ||
            settings.localUsername.isNotBlank()
        return resolveOnboardingEntry(
            OnboardingEntryInput(
                isInitialSetupCompleted = settings.isInitialSetupCompleted,
                hasCloudSession = hasCloudSession,
                hasSavedProfile = hasSavedProfile,
                activeTrackId = learningPathRepository.getActiveTrackId(),
                draft = learningPathRepository.getOnboardingDraft()
            )
        )
    }
}

/** Used by the nav shell on «Путь»: v3.2.2 users without an IT track get the one-step track question. */
@HiltViewModel
class OnboardingGateViewModel @Inject constructor(
    private val resolver: OnboardingEntryResolver
) : ViewModel() {
    suspend fun needsTrackPick(): Boolean =
        runCatching { resolver.resolve() == OnboardingEntry.TRACK_PICK_ONLY }.getOrDefault(false)
}

enum class OnboardingFlowMode {
    /** New user: Welcome → 5 steps → first lesson. */
    FULL,

    /** Upgraded v3.2.2 user: only the track question, then «Путь». */
    TRACK_ONLY
}

sealed interface OnboardingFlowNavEvent {
    data class NavigateToLesson(val route: String) : OnboardingFlowNavEvent
    data object NavigateToSignIn : OnboardingFlowNavEvent
    data object NavigateToSaveProgress : OnboardingFlowNavEvent
    data object NavigateToPath : OnboardingFlowNavEvent
}

@Immutable
data class OnboardingFlowUiState(
    val isLoading: Boolean = true,
    val mode: OnboardingFlowMode = OnboardingFlowMode.FULL,
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val track: LearningTrackId? = null,
    val level: EnglishLevelOption? = null,
    val goal: LearningGoalOption? = null,
    val pace: DailyPaceOption? = null,
    val motivationPoints: ImmutableList<String> = persistentListOf(),
    val isSaving: Boolean = false
) {
    val canContinue: Boolean
        get() = !isSaving && when (step) {
            OnboardingStep.WELCOME, OnboardingStep.MOTIVATION -> true
            OnboardingStep.TRACK -> track != null
            OnboardingStep.LEVEL -> level != null
            OnboardingStep.GOAL -> goal != null
            OnboardingStep.PACE -> pace != null
        }
}

@HiltViewModel
class OnboardingFlowViewModel @Inject constructor(
    private val resolver: OnboardingEntryResolver,
    private val updateOnboardingDraft: UpdateOnboardingDraftUseCase,
    private val selectActiveTrack: SelectActiveTrackUseCase,
    private val learningPathRepository: LearningPathRepository,
    private val settingsRepository: SettingsRepository,
    private val apiClient: TechEnglishApiClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingFlowUiState())
    val uiState: StateFlow<OnboardingFlowUiState> = _uiState.asStateFlow()

    // A Channel (not a SharedFlow): the entry decision is sent from init, possibly before the screen collects.
    private val _navEvents = Channel<OnboardingFlowNavEvent>(Channel.BUFFERED)
    val navEvents: Flow<OnboardingFlowNavEvent> = _navEvents.receiveAsFlow()

    init {
        viewModelScope.launch {
            when (resolver.resolve()) {
                OnboardingEntry.PATH -> _navEvents.send(OnboardingFlowNavEvent.NavigateToPath)
                OnboardingEntry.SAVE_PROGRESS -> _navEvents.send(OnboardingFlowNavEvent.NavigateToSaveProgress)
                OnboardingEntry.TRACK_PICK_ONLY -> {
                    _uiState.update {
                        it.copy(isLoading = false, mode = OnboardingFlowMode.TRACK_ONLY, step = OnboardingStep.TRACK)
                    }
                    warmUpServer()
                }
                OnboardingEntry.WELCOME -> {
                    val draft = learningPathRepository.getOnboardingDraft()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            track = draft.trackId,
                            level = EnglishLevelOption.fromRaw(draft.level),
                            goal = LearningGoalOption.fromRaw(draft.goal),
                            pace = DailyPaceOption.fromRaw(draft.pace)
                        )
                    }
                }
            }
        }
    }

    fun selectTrack(track: LearningTrackId) = _uiState.update { it.copy(track = track) }
    fun selectLevel(level: EnglishLevelOption) = _uiState.update { it.copy(level = level) }
    fun selectGoal(goal: LearningGoalOption) = _uiState.update { it.copy(goal = goal) }
    fun selectPace(pace: DailyPaceOption) = _uiState.update { it.copy(pace = pace) }

    fun onAlreadyHaveAccount() {
        _navEvents.trySend(OnboardingFlowNavEvent.NavigateToSignIn)
    }

    /** Back arrow of steps 1–5; returns false on Welcome / track-only so the screen does nothing. */
    fun goBack(): Boolean {
        val state = _uiState.value
        if (state.mode == OnboardingFlowMode.TRACK_ONLY) return false
        val previous = state.step.previous ?: return false
        _uiState.update { it.copy(step = previous) }
        return true
    }

    /** НАЧАТЬ / ДАЛЕЕ / НАЧАТЬ ПЕРВЫЙ УРОК. */
    fun onContinue() {
        val state = _uiState.value
        if (!state.canContinue) return
        if (state.mode == OnboardingFlowMode.TRACK_ONLY) {
            finishTrackOnly(requireNotNull(state.track))
            return
        }
        if (state.step == OnboardingStep.MOTIVATION) {
            startFirstLesson(state)
            return
        }
        val next = state.step.next ?: return
        _uiState.update {
            it.copy(
                step = next,
                motivationPoints = motivationPointsRu(it.track, it.goal, it.pace).toImmutableList()
            )
        }
        if (next == OnboardingStep.TRACK) warmUpServer()
        if (state.step != OnboardingStep.WELCOME) persistDraft(state)
    }

    /**
     * Silent `GET /health` on step 1: Render + Neon boot while the user answers and takes the
     * 2-minute lesson, so the deferred OAuth no longer hits a cold 502.
     */
    private fun warmUpServer() {
        viewModelScope.launch { runCatching { apiClient.warmUpServerSilently() } }
    }

    private fun persistDraft(state: OnboardingFlowUiState) {
        viewModelScope.launch { saveDraft(state) }
    }

    private suspend fun saveDraft(state: OnboardingFlowUiState) {
        updateOnboardingDraft { draft ->
            draft.copy(
                trackId = state.track ?: draft.trackId,
                level = state.level?.name ?: draft.level,
                goal = state.goal?.name ?: draft.goal,
                pace = state.pace?.name ?: draft.pace
            )
        }
    }

    private fun startFirstLesson(state: OnboardingFlowUiState) {
        val track = state.track ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            saveDraft(state)
            state.pace?.let { settingsRepository.setDailyGoal(it.dailyGoalCards) }
            _uiState.update { it.copy(isSaving = false) }
            _navEvents.send(
                OnboardingFlowNavEvent.NavigateToLesson(
                    LessonRoute.create(track, firstOnboardingNodeId(track), isOnboarding = true)
                )
            )
        }
    }

    private fun finishTrackOnly(track: LearningTrackId) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            selectActiveTrack(track)
            settingsRepository.setInitialSetupCompleted(true)
            _uiState.update { it.copy(isSaving = false) }
            _navEvents.send(OnboardingFlowNavEvent.NavigateToPath)
        }
    }
}

// ---- Lesson bridge (route `lesson/{trackId}/{nodeId}` until Phase 4 ships LessonScreen) ----

sealed interface LessonBridgeEvent {
    data class Finished(val xpEarned: Int, val streakDays: Int, val isOnboarding: Boolean) : LessonBridgeEvent
    data object Closed : LessonBridgeEvent
}

@Immutable
data class LessonBridgeUiState(
    val isLoading: Boolean = true,
    val unitTitleRu: String = "",
    val questions: ImmutableList<BridgeQuestion> = persistentListOf(),
    val index: Int = 0,
    val selectedIndex: Int? = null,
    /** null until checked; then true / false. */
    val isAnswerCorrect: Boolean? = null,
    val combo: Int = 0,
    val isCompleting: Boolean = false,
    val errorMessage: String? = null
) {
    val current: BridgeQuestion? get() = questions.getOrNull(index)
    val progress: Float
        get() = if (questions.isEmpty()) 0f else (index + if (isAnswerCorrect != null) 1 else 0).toFloat() / questions.size
}

@HiltViewModel
class OnboardingLessonBridgeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val generateLesson: GenerateLessonUseCase,
    private val completeLessonNode: CompleteLessonNodeUseCase
) : ViewModel() {

    private val args: LessonRouteArgs? = LessonRoute.parse(
        rawTrackId = savedStateHandle.get<String>(LessonRoute.ARG_TRACK_ID),
        rawNodeId = savedStateHandle.get<String>(LessonRoute.ARG_NODE_ID),
        isOnboarding = savedStateHandle.get<Boolean>(LessonRoute.ARG_IS_ONBOARDING) ?: false
    )
    private val startedAtMillis = System.currentTimeMillis()
    private val outcomes = mutableListOf<LessonStepOutcome>()

    private val _uiState = MutableStateFlow(LessonBridgeUiState())
    val uiState: StateFlow<LessonBridgeUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<LessonBridgeEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<LessonBridgeEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val routeArgs = args
            if (routeArgs == null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Урок не найден. Вернитесь на «Путь».") }
                return@launch
            }
            try {
                val lesson = generateLesson(routeArgs.trackId, routeArgs.nodeId)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        unitTitleRu = lesson.unitTitleRu,
                        questions = lesson.steps.map { step -> step.toBridgeQuestion() }.toImmutableList()
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Не удалось собрать урок: ${err.toUserMessageRu()}") }
            }
        }
    }

    fun select(optionIndex: Int) {
        if (_uiState.value.isAnswerCorrect != null) return
        _uiState.update { it.copy(selectedIndex = optionIndex) }
    }

    /** ПРОВЕРИТЬ (choice) or «Я произнёс» (speak). */
    fun check() {
        val state = _uiState.value
        val question = state.current ?: return
        if (state.isAnswerCorrect != null) return
        val correct = when (question.kind) {
            BridgeQuestionKind.SPEAK -> true
            BridgeQuestionKind.CHOICE -> state.selectedIndex?.let { it == question.correctIndex } ?: return
        }
        outcomes += LessonStepOutcome(question.step, correct)
        _uiState.update { it.copy(isAnswerCorrect = correct, combo = if (correct) it.combo + 1 else 0) }
    }

    /** «Не могу говорить сейчас»: the audio step is skipped without an outcome. */
    fun skipAudio() {
        val question = _uiState.value.current ?: return
        if (!question.canSkipAudio || _uiState.value.isAnswerCorrect != null) return
        advance()
    }

    /** ДАЛЬШЕ under the verdict. */
    fun next() {
        if (_uiState.value.isAnswerCorrect == null) return
        advance()
    }

    fun close() {
        _events.tryEmit(LessonBridgeEvent.Closed)
    }

    private fun advance() {
        val state = _uiState.value
        if (state.index + 1 < state.questions.size) {
            _uiState.update { it.copy(index = it.index + 1, selectedIndex = null, isAnswerCorrect = null) }
        } else {
            complete()
        }
    }

    private fun complete() {
        val routeArgs = args ?: return
        if (_uiState.value.isCompleting) return
        _uiState.update { it.copy(isCompleting = true) }
        viewModelScope.launch {
            try {
                val recorded = outcomes.ifEmpty { _uiState.value.questions.map { LessonStepOutcome(it.step, true) } }
                val result = completeLessonNode(routeArgs.trackId, routeArgs.nodeId, recorded, startedAtMillis)
                _events.emit(LessonBridgeEvent.Finished(result.xp.totalXp, result.streakDays, routeArgs.isOnboarding))
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Exception) {
                _uiState.update { it.copy(isCompleting = false, errorMessage = "Не удалось сохранить урок: ${err.toUserMessageRu()}") }
            }
        }
    }
}

// ---- Save progress (deferred Google / GitHub OAuth) ----

sealed interface SaveProgressNavEvent {
    data object NavigateToPath : SaveProgressNavEvent
}

@Immutable
data class SaveProgressAuthUiState(
    val isBusy: Boolean = false,
    val isProcessingOAuth: Boolean = false,
    /** Cold Render + Neon: the OAuth exchange or progress transfer is retrying 502/503/504. */
    val isWakingServer: Boolean = false,
    val errorMessage: String? = null,
    val transferMessage: String? = null
)

@HiltViewModel
class SaveProgressAuthViewModel @Inject constructor(
    private val oauthCallbackHandler: OAuthCallbackHandler,
    private val apiClient: TechEnglishApiClient,
    private val settingsRepository: SettingsRepository,
    private val learningPathRepository: LearningPathRepository,
    private val guestProgressTransfer: GuestProgressTransfer
) : ViewModel() {

    private val _uiState = MutableStateFlow(SaveProgressAuthUiState())
    val uiState: StateFlow<SaveProgressAuthUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<SaveProgressNavEvent>(extraBufferCapacity = 4)
    val navEvents: SharedFlow<SaveProgressNavEvent> = _navEvents.asSharedFlow()

    init {
        viewModelScope.launch { runCatching { apiClient.warmUpServerSilently() } }
        viewModelScope.launch {
            oauthCallbackHandler.isProcessingCallback.collect { processing ->
                _uiState.update { it.copy(isProcessingOAuth = processing) }
            }
        }
        viewModelScope.launch {
            apiClient.isWakingServer.collect { waking -> _uiState.update { it.copy(isWakingServer = waking) } }
        }
        viewModelScope.launch {
            oauthCallbackHandler.callbackResults.collect { evt ->
                when (evt) {
                    is OAuthCallbackEvent.Error -> _uiState.update {
                        it.copy(isBusy = false, isProcessingOAuth = false, isWakingServer = false, errorMessage = evt.messageRu)
                    }
                    is OAuthCallbackEvent.Success -> onCloudAuthSucceeded(evt.auth.username)
                }
            }
        }
    }

    fun dismissError() = _uiState.update { it.copy(errorMessage = null) }

    fun startOAuth(context: Context, provider: AuthProvider) {
        viewModelScope.launch {
            if (!apiClient.isNetworkAvailable()) {
                _uiState.update {
                    it.copy(errorMessage = "Нет подключения к сети. Нажмите «Позже» — прогресс сохранится на устройстве.")
                }
                return@launch
            }
            _uiState.update { it.copy(errorMessage = null) }
            oauthCallbackHandler.launchCustomTab(context, oauthCallbackHandler.prepareAuthorizeUrl(provider))
        }
    }

    /** «Позже»: keep playing as a guest; the first lesson stays in `sync_queue` until an account is linked. */
    fun later() {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            completeSetup(cloudUsername = null)
            _uiState.update { it.copy(isBusy = false) }
            _navEvents.emit(SaveProgressNavEvent.NavigateToPath)
        }
    }

    /** Visible for tests: the OAuth callback (tokens already stored by [OAuthCallbackHandler]) landed. */
    internal suspend fun onCloudAuthSucceeded(username: String) {
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        val transfer = guestProgressTransfer.transfer()
        val cleanUsername = username.takeUnless { OnboardingAuthViewModel.AUTO_GENERATED_USERNAME_REGEX.matches(it) }
        completeSetup(cloudUsername = cleanUsername)
        _uiState.update { it.copy(isBusy = false, transferMessage = transfer.messageRu) }
        _navEvents.emit(SaveProgressNavEvent.NavigateToPath)
    }

    private suspend fun completeSetup(cloudUsername: String?) {
        val settings = settingsRepository.observeSettings().first()
        val draft = learningPathRepository.getOnboardingDraft()
        val username = cloudUsername ?: settings.localUsername
        settingsRepository.completeInitialSetup(
            localUsername = username,
            displayName = settings.userName.takeIf { it.isNotBlank() && it != DEFAULT_DISPLAY_NAME } ?: username,
            developerRole = EnglishLevelOption.fromRaw(draft.level)?.developerRole ?: settings.developerRole,
            dailyGoal = DailyPaceOption.fromRaw(draft.pace)?.dailyGoalCards ?: settings.dailyGoal,
            translationLanguage = settings.translationLanguage,
            themeMode = settings.themeMode,
            pendingProfileSync = false
        )
    }

    private companion object {
        const val DEFAULT_DISPLAY_NAME = "Разработчик"
    }
}
