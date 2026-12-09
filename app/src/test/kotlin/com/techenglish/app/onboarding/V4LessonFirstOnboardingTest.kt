package com.techenglish.app.onboarding

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.techenglish.app.core.database.ContentPackImporter
import com.techenglish.app.core.database.TechEnglishDatabase
import com.techenglish.app.core.datastore.UserPreferencesDataStore
import com.techenglish.app.core.designsystem.TechEnglishTheme
import com.techenglish.app.core.navigation.Routes
import com.techenglish.app.core.navigation.resolveStartDestination
import com.techenglish.app.core.network.AuthResponseDto
import com.techenglish.app.core.network.TechEnglishApiClient
import com.techenglish.app.core.security.AndroidKeystoreTokenStore
import com.techenglish.app.core.security.OAuthCallbackHandler
import com.techenglish.app.core.sync.CloudSyncEngine
import com.techenglish.app.data.repository.LearningPathRepositoryImpl
import com.techenglish.app.data.repository.LessonContentRepositoryImpl
import com.techenglish.app.data.repository.ProgrammingLanguageRepositoryImpl
import com.techenglish.app.data.repository.StudyLogRepositoryImpl
import com.techenglish.app.data.repository.VocabularyRepositoryImpl
import com.techenglish.app.feature.onboarding.BridgeQuestionKind
import com.techenglish.app.feature.onboarding.DailyPaceOption
import com.techenglish.app.feature.onboarding.EnglishLevelOption
import com.techenglish.app.feature.onboarding.FirstStreakCelebrationScreen
import com.techenglish.app.feature.onboarding.LearningGoalOption
import com.techenglish.app.feature.onboarding.LessonBridgeEvent
import com.techenglish.app.feature.onboarding.LessonRoute
import com.techenglish.app.feature.onboarding.LessonRouteArgs
import com.techenglish.app.feature.onboarding.OnboardingEntry
import com.techenglish.app.feature.onboarding.OnboardingEntryInput
import com.techenglish.app.feature.onboarding.OnboardingEntryResolver
import com.techenglish.app.feature.onboarding.OnboardingFlowContent
import com.techenglish.app.feature.onboarding.OnboardingFlowMode
import com.techenglish.app.feature.onboarding.OnboardingFlowNavEvent
import com.techenglish.app.feature.onboarding.OnboardingFlowUiState
import com.techenglish.app.feature.onboarding.OnboardingFlowViewModel
import com.techenglish.app.feature.onboarding.OnboardingGateViewModel
import com.techenglish.app.feature.onboarding.OnboardingLessonBridgeViewModel
import com.techenglish.app.feature.onboarding.OnboardingStep
import com.techenglish.app.feature.onboarding.SAVE_PROGRESS_TITLE_RU
import com.techenglish.app.feature.onboarding.SaveProgressAuthContent
import com.techenglish.app.feature.onboarding.SaveProgressAuthUiState
import com.techenglish.app.feature.onboarding.SaveProgressAuthViewModel
import com.techenglish.app.feature.onboarding.SaveProgressNavEvent
import com.techenglish.app.feature.onboarding.buildStreakWeek
import com.techenglish.app.feature.onboarding.firstOnboardingNodeId
import com.techenglish.app.feature.onboarding.resolveOnboardingEntry
import com.techenglish.app.feature.onboarding.streakTitleRu
import com.techenglish.app.feature.onboarding.toBridgeQuestion
import com.techenglish.app.feature.stage3.GuestProgressTransfer
import com.techenglish.domain.algorithm.Sm2Engine
import com.techenglish.domain.model.AuthProvider
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonStep
import com.techenglish.domain.model.OnboardingDraft
import com.techenglish.domain.model.SyncEventType
import com.techenglish.domain.model.ThemeMode
import com.techenglish.domain.model.TranslationLanguage
import com.techenglish.domain.model.UserSettings
import com.techenglish.domain.repository.SettingsRepository
import com.techenglish.domain.usecase.CalculateStreakUseCase
import com.techenglish.domain.usecase.CompleteLessonNodeUseCase
import com.techenglish.domain.usecase.GenerateLessonUseCase
import com.techenglish.domain.usecase.ResolveSm2SyncConflictUseCase
import com.techenglish.domain.usecase.SelectActiveTrackUseCase
import com.techenglish.domain.usecase.UpdateOnboardingDraftUseCase
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.time.LocalDate
import java.util.concurrent.CopyOnWriteArrayList

/** TechEnglish 4.0.0 Фаза 3: lesson-first onboarding, v3.2.2 skip and guest XP transfer after deferred OAuth. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V4LessonFirstOnboardingTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var db: TechEnglishDatabase
    private lateinit var tokenStore: AndroidKeystoreTokenStore
    private lateinit var settings: InMemorySettingsRepository
    private lateinit var learningPath: LearningPathRepositoryImpl
    private val requests = CopyOnWriteArrayList<String>()
    private var linkResponder: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { respond("{}", HttpStatusCode.OK) }

    @Before
    fun setUp() = runBlocking {
        Dispatchers.setMain(testDispatcher)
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
        settings = InMemorySettingsRepository()
        learningPath = LearningPathRepositoryImpl(db, db.learningPathDao(), db.syncQueueDao())
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    // ---------------------------------------------------------------------
    // Wiring helpers
    // ---------------------------------------------------------------------

    private fun apiClient(): TechEnglishApiClient = TechEnglishApiClient(
        context = context,
        tokenStore = tokenStore,
        engineOverride = MockEngine { req ->
            requests += req.url.encodedPath
            when (req.url.encodedPath) {
                "/health" -> respond("""{"status":"ok"}""", HttpStatusCode.OK, jsonHeaders)
                "/v1/auth/guest/link" -> linkResponder.invoke(this, req)
                else -> respond("{}", HttpStatusCode.OK, jsonHeaders)
            }
        }
    ).also { it.serverWakeRetryDelayMs = 5L }

    private fun syncEngine(api: TechEnglishApiClient) = CloudSyncEngine(
        context = context,
        syncQueueDao = db.syncQueueDao(),
        socialCacheDao = db.socialCacheDao(),
        otaContentMetaDao = db.otaContentMetaDao(),
        wordDao = db.wordDao(),
        contentPackImporter = ContentPackImporter(db),
        apiClient = api,
        tokenStore = tokenStore,
        userPrefs = UserPreferencesDataStore(context),
        resolveSm2Conflict = ResolveSm2SyncConflictUseCase()
    )

    private fun resolver() = OnboardingEntryResolver(settings, tokenStore, db.socialCacheDao(), learningPath)

    private fun flowViewModel(api: TechEnglishApiClient) = OnboardingFlowViewModel(
        resolver = resolver(),
        updateOnboardingDraft = UpdateOnboardingDraftUseCase(learningPath),
        selectActiveTrack = SelectActiveTrackUseCase(learningPath),
        learningPathRepository = learningPath,
        settingsRepository = settings,
        apiClient = api
    )

    private fun lessonViewModel(trackId: LearningTrackId, nodeId: String) = OnboardingLessonBridgeViewModel(
        savedStateHandle = SavedStateHandle(
            mapOf(
                LessonRoute.ARG_TRACK_ID to trackId.name,
                LessonRoute.ARG_NODE_ID to nodeId,
                LessonRoute.ARG_IS_ONBOARDING to true
            )
        ),
        generateLesson = GenerateLessonUseCase(
            LessonContentRepositoryImpl(db.wordDao()),
            ProgrammingLanguageRepositoryImpl(db.programmingLanguageDao(), db.codeSnippetDao())
        ),
        completeLessonNode = CompleteLessonNodeUseCase(
            learningPathRepository = learningPath,
            vocabularyRepository = VocabularyRepositoryImpl(db.categoryDao(), db.wordDao()),
            studyLogRepository = StudyLogRepositoryImpl(db.studyLogDao(), db.syncQueueDao()),
            sm2Engine = Sm2Engine(),
            calculateStreak = CalculateStreakUseCase()
        )
    )

    private fun saveProgressViewModel(api: TechEnglishApiClient) = SaveProgressAuthViewModel(
        oauthCallbackHandler = OAuthCallbackHandler(
            tokenStore = tokenStore,
            ticketExchanger = { AuthResponseDto("a", "r", "u", "unused", "GOOGLE", true) }
        ),
        apiClient = api,
        settingsRepository = settings,
        learningPathRepository = learningPath,
        guestProgressTransfer = GuestProgressTransfer(tokenStore, db.syncQueueDao(), db.socialCacheDao(), api, syncEngine(api))
    )

    private suspend fun awaitUntil(message: String, condition: suspend () -> Boolean) {
        withTimeout(10_000) {
            while (!condition()) {
                testDispatcher.scheduler.advanceUntilIdle()
                delay(10)
            }
        }
        assertTrue(message, condition())
    }

    private fun <T> CoroutineScope.collectInto(flow: Flow<T>, sink: MutableList<T>) =
        launch(UnconfinedTestDispatcher(testDispatcher.scheduler)) { flow.collect { sink += it } }

    /** Plays the onboarding lesson to the end, answering every question correctly. */
    private suspend fun CoroutineScope.playFirstLesson(trackId: LearningTrackId): LessonBridgeEvent.Finished {
        val vm = lessonViewModel(trackId, firstOnboardingNodeId(trackId))
        val events = CopyOnWriteArrayList<LessonBridgeEvent>()
        val job = collectInto(vm.events, events)
        awaitUntil("lesson must be generated offline") { !vm.uiState.value.isLoading }
        assertNull(vm.uiState.value.errorMessage)
        assertEquals(GenerateLessonUseCase.STEPS_PER_LESSON, vm.uiState.value.questions.size)
        repeat(vm.uiState.value.questions.size) {
            val question = requireNotNull(vm.uiState.value.current)
            if (question.kind == BridgeQuestionKind.CHOICE) vm.select(question.correctIndex)
            vm.check()
            assertEquals(true, vm.uiState.value.isAnswerCorrect)
            vm.next()
        }
        awaitUntil("first lesson must be completed") { events.any { it is LessonBridgeEvent.Finished } }
        job.cancel()
        return events.filterIsInstance<LessonBridgeEvent.Finished>().single()
    }

    private suspend fun pendingLessonEvents() =
        db.syncQueueDao().getPendingSyncEventsBatch(100).filter { it.eventType == SyncEventType.LESSON_NODE_COMPLETED.name }

    // ---------------------------------------------------------------------
    // Pure contracts
    // ---------------------------------------------------------------------

    @Test
    fun `entry gate sends newcomers to Welcome and v3_2_2 users with a token or profile only to the track question`() {
        fun entry(setup: Boolean = false, token: Boolean = false, profile: Boolean = false, track: LearningTrackId? = null, lessonDone: Boolean = false) =
            resolveOnboardingEntry(OnboardingEntryInput(setup, token, profile, track, OnboardingDraft(firstLessonCompleted = lessonDone)))

        assertEquals(OnboardingEntry.WELCOME, entry())
        assertEquals(OnboardingEntry.SAVE_PROGRESS, entry(lessonDone = true))
        assertEquals(OnboardingEntry.TRACK_PICK_ONLY, entry(token = true))
        assertEquals(OnboardingEntry.TRACK_PICK_ONLY, entry(profile = true))
        assertEquals(OnboardingEntry.TRACK_PICK_ONLY, entry(setup = true, lessonDone = true))
        assertEquals(OnboardingEntry.PATH, entry(setup = true, token = true, track = LearningTrackId.FRONTEND))
        assertEquals(Routes.ONBOARDING, resolveStartDestination(isInitialSetupCompleted = false))
        assertEquals(Routes.PATH, resolveStartDestination(isInitialSetupCompleted = true))
    }

    @Test
    fun `LessonRoute builds the lesson route and rejects stale tracks and nodes`() {
        val node = firstOnboardingNodeId(LearningTrackId.SYSTEM_DESIGN)
        val route = LessonRoute.create(LearningTrackId.SYSTEM_DESIGN, node, isOnboarding = true)
        assertEquals("lesson/SYSTEM_DESIGN/$node?isOnboarding=true", route)
        assertEquals("lesson/{trackId}/{nodeId}?isOnboarding={isOnboarding}", Routes.LESSON)
        assertEquals(LessonRouteArgs(LearningTrackId.SYSTEM_DESIGN, node, true), LessonRoute.parse("system_design", node, true))
        assertNull(LessonRoute.parse("COBOL", node, false))
        assertNull(LessonRoute.parse("BACKEND", "backend-u99-n1", false))
        assertNull(LessonRoute.parse("BACKEND", " ", false))
    }

    @Test
    fun `every lesson step type maps to a bridge question whose correct answer is among the options`() {
        val steps = listOf(
            LessonStep.SelectMeaning(1, "endpoint", "endpoint", listOf("конечная точка", "кэш", "очередь", "лог"), 0),
            LessonStep.BuildPhrase("Собери: отправить запрос", listOf("send", "the", "request"), listOf("cache"), "send the request"),
            LessonStep.MatchPairs(listOf("cache" to "кэш", "queue" to "очередь", "log" to "журнал", "retry" to "повтор")),
            LessonStep.DebugSnippet("Kotlin", "val x: Int = null", listOf("val x: Int? = null", "var x = 0"), 0, "Nullable"),
            LessonStep.ListenOrSpeak("Скажи", "idempotent", listOf("idempotent request")),
            LessonStep.ExplainCode("Kotlin", "list.map { it * 2 }", listOf("Удваивает элементы", "Сортирует"), 0, "map")
        )
        steps.map { it.toBridgeQuestion() }.forEach { q ->
            assertTrue("${q.titleRu}: correct index in range", q.correctIndex in q.options.indices)
            assertTrue("${q.titleRu}: non-empty answer", q.correctText.isNotBlank())
        }
        val match = steps[2].toBridgeQuestion()
        assertEquals("cache", match.prompt)
        assertEquals("кэш", match.correctText)
        assertTrue("match answer is not always the first tile", match.correctIndex > 0)
        val build = steps[1].toBridgeQuestion()
        assertEquals("send the request", build.correctText)
        assertEquals(build.options.distinct(), build.options)
        val speak = steps[4].toBridgeQuestion()
        assertEquals(BridgeQuestionKind.SPEAK, speak.kind)
        assertTrue(speak.canSkipAudio)
    }

    @Test
    fun `first streak week marks today and the streak days before it`() {
        val wednesday = LocalDate.of(2026, 12, 9)
        val week = buildStreakWeek(wednesday, streakDays = 1)
        assertEquals(listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"), week.map { it.labelRu })
        assertEquals(listOf(false, false, true, false, false, false, false), week.map { it.isDone })
        assertTrue(week[2].isToday)
        assertEquals(listOf(true, true, true, false, false, false, false), buildStreakWeek(wednesday, 3).map { it.isDone })
        assertEquals("1 день в ударе!", streakTitleRu(1))
        assertEquals("3 дня в ударе!", streakTitleRu(3))
        assertEquals("11 дней в ударе!", streakTitleRu(11))
    }

    // ---------------------------------------------------------------------
    // Newcomer: Welcome → 5 steps → first lesson → SaveProgressAuthScreen
    // ---------------------------------------------------------------------

    @Test
    fun `newcomer goes Welcome, 5 steps with silent health warm-up, first lesson and lands on save progress`() = runBlocking {
        val api = apiClient()
        val vm = flowViewModel(api)
        val nav = CopyOnWriteArrayList<OnboardingFlowNavEvent>()
        val navJob = collectInto(vm.navEvents, nav)
        awaitUntil("flow must load") { !vm.uiState.value.isLoading }
        assertEquals(OnboardingStep.WELCOME, vm.uiState.value.step)
        assertEquals(OnboardingFlowMode.FULL, vm.uiState.value.mode)
        assertTrue("no request before step 1", requests.isEmpty())

        vm.onContinue()
        assertEquals(OnboardingStep.TRACK, vm.uiState.value.step)
        awaitUntil("entering step 1 must fire a silent GET /health") { "/health" in requests }
        assertFalse("cannot continue without a track", vm.uiState.value.canContinue)

        vm.selectTrack(LearningTrackId.ANDROID_KOTLIN); vm.onContinue()
        assertEquals(OnboardingStep.LEVEL, vm.uiState.value.step)
        vm.selectLevel(EnglishLevelOption.RFC); vm.onContinue()
        assertEquals(OnboardingStep.GOAL, vm.uiState.value.step)
        vm.selectGoal(LearningGoalOption.RELOCATION); vm.onContinue()
        assertEquals(OnboardingStep.PACE, vm.uiState.value.step)
        vm.selectPace(DailyPaceOption.SERIOUS); vm.onContinue()
        assertEquals(OnboardingStep.MOTIVATION, vm.uiState.value.step)
        assertEquals(1f, vm.uiState.value.step.progressFraction, 0.0001f)
        assertTrue(vm.uiState.value.motivationPoints.any { "Android и Kotlin" in it })

        vm.onContinue()
        awaitUntil("НАЧАТЬ ПЕРВЫЙ УРОК must open the lesson route") { nav.isNotEmpty() }
        val firstNode = firstOnboardingNodeId(LearningTrackId.ANDROID_KOTLIN)
        assertEquals(
            OnboardingFlowNavEvent.NavigateToLesson("lesson/ANDROID_KOTLIN/$firstNode?isOnboarding=true"),
            nav.single()
        )
        assertTrue("no OAuth before the first lesson", requests.none { it.startsWith("/v1/auth") })
        navJob.cancel()

        val draft = learningPath.getOnboardingDraft()
        assertEquals(LearningTrackId.ANDROID_KOTLIN, draft.trackId)
        assertEquals("RFC", draft.level)
        assertEquals("RELOCATION", draft.goal)
        assertEquals("SERIOUS", draft.pace)
        assertEquals(LearningTrackId.ANDROID_KOTLIN, learningPath.getActiveTrackId())
        assertEquals(30, settings.flow.value.dailyGoal)

        val finished = playFirstLesson(LearningTrackId.ANDROID_KOTLIN)
        assertTrue(finished.isOnboarding)
        assertTrue("first lesson earns XP", finished.xpEarned > 0)
        assertEquals(1, finished.streakDays)
        assertTrue(learningPath.getOnboardingDraft().firstLessonCompleted)
        assertEquals("first lesson is queued in sync_queue", 1, pendingLessonEvents().size)

        // Closing the app here brings the newcomer straight back to the save-progress screen.
        assertEquals(OnboardingEntry.SAVE_PROGRESS, resolver().resolve())
        val reopened = flowViewModel(api)
        val reopenedNav = CopyOnWriteArrayList<OnboardingFlowNavEvent>()
        val reopenedJob = collectInto(reopened.navEvents, reopenedNav)
        awaitUntil("re-opened onboarding must jump to save progress") { reopenedNav.isNotEmpty() }
        assertEquals(OnboardingFlowNavEvent.NavigateToSaveProgress, reopenedNav.single())
        reopenedJob.cancel()

        // «Позже»: setup is finished locally, progress stays queued for a later account link.
        val save = saveProgressViewModel(api)
        val saveNav = CopyOnWriteArrayList<SaveProgressNavEvent>()
        val saveJob = collectInto(save.navEvents, saveNav)
        save.later()
        awaitUntil("Позже must open the Path") { saveNav.isNotEmpty() }
        saveJob.cancel()
        val saved = settings.flow.value
        assertTrue(saved.isInitialSetupCompleted)
        assertEquals("Senior", saved.developerRole)
        assertEquals(30, saved.dailyGoal)
        assertTrue(requests.none { it == "/v1/auth/guest/link" })
        assertEquals(1, pendingLessonEvents().size)
        assertEquals(OnboardingEntry.PATH, resolver().resolve())
    }

    @Test
    fun `welcome screen shows the mascot title, START and the existing account button`() {
        var started = false
        composeRule.setContent {
            TechEnglishTheme(themeMode = ThemeMode.DARK) {
                OnboardingFlowContent(
                    state = OnboardingFlowUiState(isLoading = false),
                    onStart = { started = true },
                    onAlreadyHaveAccount = {},
                    onBack = {},
                    onSelectTrack = {},
                    onSelectLevel = {},
                    onSelectGoal = {},
                    onSelectPace = {},
                    onContinue = {}
                )
            }
        }
        composeRule.onNodeWithText("Английский для разработчиков за 5 минут в день").assertIsDisplayed()
        composeRule.onNodeWithText("У МЕНЯ УЖЕ ЕСТЬ АККАУНТ").assertIsDisplayed()
        composeRule.onNodeWithText("НАЧАТЬ").performClick()
        composeRule.runOnIdle { assertTrue(started) }
    }

    @Test
    fun `first streak screen celebrates 1 day in a row with the earned XP`() {
        composeRule.setContent {
            TechEnglishTheme(themeMode = ThemeMode.DARK) {
                FirstStreakCelebrationScreen(xpEarned = 36, streakDays = 1, onContinue = {})
            }
        }
        composeRule.onNodeWithText("1 день в ударе!").assertIsDisplayed()
        composeRule.onNodeWithText("Первый урок пройден: +36 XP").assertIsDisplayed()
    }

    @Test
    fun `save progress screen offers Google, GitHub and Later and shows the waking server status`() {
        var later = false
        composeRule.setContent {
            TechEnglishTheme(themeMode = ThemeMode.DARK) {
                SaveProgressAuthContent(
                    state = SaveProgressAuthUiState(isWakingServer = true),
                    onGoogle = {},
                    onGitHub = {},
                    onLater = { later = true },
                    onDismissError = {}
                )
            }
        }
        composeRule.onNodeWithText(SAVE_PROGRESS_TITLE_RU).assertIsDisplayed()
        composeRule.onNodeWithText("Продолжить с Google").assertIsDisplayed()
        composeRule.onNodeWithText("Продолжить с GitHub").assertIsDisplayed()
        composeRule.onNodeWithText(TechEnglishApiClient.SERVER_WAKING_MESSAGE_RU).assertIsDisplayed()
        composeRule.onNodeWithText("Позже").performClick()
        composeRule.runOnIdle { assertTrue(later) }
    }

    // ---------------------------------------------------------------------
    // v3.2.2 user with a saved token: no onboarding, no OAuth, one track question
    // ---------------------------------------------------------------------

    @Test
    fun `v3_2_2 user with a saved token skips onboarding and OAuth and only picks a track`() = runBlocking {
        tokenStore.saveTokensAndSession(
            accessToken = "v322_jwt",
            refreshToken = "v322_refresh",
            userId = "u-v322",
            username = "legacy_dev",
            email = "legacy@example.com",
            provider = AuthProvider.GOOGLE
        )
        settings.flow.value = settings.flow.value.copy(isInitialSetupCompleted = true, localUsername = "legacy_dev")
        assertEquals(Routes.PATH, resolveStartDestination(settings.flow.value.isInitialSetupCompleted))

        val gate = OnboardingGateViewModel(resolver())
        assertTrue("no IT track yet: the Path asks for one", gate.needsTrackPick())

        val api = apiClient()
        val vm = flowViewModel(api)
        val nav = CopyOnWriteArrayList<OnboardingFlowNavEvent>()
        val navJob = collectInto(vm.navEvents, nav)
        awaitUntil("flow must load") { !vm.uiState.value.isLoading }
        assertEquals(OnboardingFlowMode.TRACK_ONLY, vm.uiState.value.mode)
        assertEquals("no Welcome, straight to the track question", OnboardingStep.TRACK, vm.uiState.value.step)
        assertFalse("back from the single track step does nothing", vm.goBack())

        vm.selectTrack(LearningTrackId.SYSTEM_DESIGN)
        vm.onContinue()
        awaitUntil("track pick must open the Path") { nav.isNotEmpty() }
        assertEquals(listOf<OnboardingFlowNavEvent>(OnboardingFlowNavEvent.NavigateToPath), nav.toList())
        navJob.cancel()

        assertEquals(LearningTrackId.SYSTEM_DESIGN, learningPath.getActiveTrackId())
        assertFalse(gate.needsTrackPick())
        assertEquals(OnboardingEntry.PATH, resolver().resolve())
        assertFalse("session is kept", tokenStore.sessionFlow.first().isGuest)
        assertTrue("v3.2.2 users never go through OAuth again", requests.none { it.startsWith("/v1/auth") })
        assertEquals("legacy_dev", settings.flow.value.localUsername)
    }

    @Test
    fun `v3_2_2 user with a saved profile but no token and no finished setup also gets only the track question`() = runBlocking {
        settings.flow.value = settings.flow.value.copy(localUsername = "offline_ninja")
        val vm = flowViewModel(apiClient())
        awaitUntil("flow must load") { !vm.uiState.value.isLoading }
        assertEquals(OnboardingFlowMode.TRACK_ONLY, vm.uiState.value.mode)
        vm.selectTrack(LearningTrackId.ALGORITHMS)
        vm.onContinue()
        awaitUntil("setup must be completed") { settings.flow.value.isInitialSetupCompleted }
        assertEquals(LearningTrackId.ALGORITHMS, learningPath.getActiveTrackId())
    }

    // ---------------------------------------------------------------------
    // Deferred OAuth: guest XP of the first lesson moves into the cloud account
    // ---------------------------------------------------------------------

    @Test
    fun `after Google or GitHub OAuth the guest first lesson XP is transferred through a waking 503 server`() = runBlocking {
        UpdateOnboardingDraftUseCase(learningPath).invoke {
            it.copy(trackId = LearningTrackId.BACKEND, level = "DOCS", goal = "JOB", pace = "INTENSE")
        }
        val finished = playFirstLesson(LearningTrackId.BACKEND)
        val queued = pendingLessonEvents()
        assertEquals(1, queued.size)

        var linkCalls = 0
        var linkedBody = ""
        linkResponder = { req ->
            linkCalls++
            if (linkCalls == 1) {
                respond("""{"detail":"Render waking up"}""", HttpStatusCode.ServiceUnavailable, jsonHeaders)
            } else {
                linkedBody = req.bodyText()
                val ids = Regex("\"event_id\":\"([^\"]+)\"").findAll(linkedBody).map { it.groupValues[1] }.toList()
                respond(
                    """{"accepted_event_ids":[${ids.joinToString(",") { "\"$it\"" }}],"awarded_xp":${finished.xpEarned}}""",
                    HttpStatusCode.OK,
                    jsonHeaders
                )
            }
        }
        val api = apiClient()
        val save = saveProgressViewModel(api)
        val nav = CopyOnWriteArrayList<SaveProgressNavEvent>()
        val navJob = collectInto(save.navEvents, nav)

        // OAuthCallbackHandler has stored the tokens of the new GitHub account.
        tokenStore.saveTokensAndSession(
            accessToken = "gh_jwt",
            refreshToken = "gh_refresh",
            userId = "u-gh-1",
            username = "kotlin_amir",
            email = "amir@example.com",
            provider = AuthProvider.GITHUB
        )
        save.onCloudAuthSucceeded("kotlin_amir")
        awaitUntil("OAuth success must open the Path") { nav.isNotEmpty() }
        navJob.cancel()

        assertEquals("503 while Render + Neon wake up is retried", 2, linkCalls)
        assertTrue("the queued first lesson is sent to the account", queued.single().eventId in linkedBody)
        assertTrue(pendingLessonEvents().isEmpty())
        val link = db.socialCacheDao().observeAccountLink().first()
        assertNotNull(link)
        assertEquals("u-gh-1", link!!.remoteUserId)
        assertEquals("GITHUB", link.provider)
        assertTrue(save.uiState.value.transferMessage!!.contains("+${finished.xpEarned} XP"))
        assertFalse(save.uiState.value.isWakingServer)

        val saved = settings.flow.value
        assertTrue(saved.isInitialSetupCompleted)
        assertEquals("kotlin_amir", saved.localUsername)
        assertEquals("Middle", saved.developerRole)
        assertEquals(40, saved.dailyGoal)
        assertEquals(LearningTrackId.BACKEND, learningPath.getActiveTrackId())
    }

    @Test
    fun `when the server never wakes up the guest progress stays queued and the user still reaches the Path`() = runBlocking {
        playFirstLesson(LearningTrackId.FRONTEND)
        linkResponder = { respond("""{"detail":"Bad gateway"}""", HttpStatusCode.BadGateway, jsonHeaders) }
        val api = apiClient()
        val save = saveProgressViewModel(api)
        val nav = CopyOnWriteArrayList<SaveProgressNavEvent>()
        val navJob = collectInto(save.navEvents, nav)
        tokenStore.saveTokensAndSession("g_jwt", "g_refresh", "u-g-1", "dev_0a1b2c3d", "g@example.com", AuthProvider.GOOGLE)

        save.onCloudAuthSucceeded("dev_0a1b2c3d")
        awaitUntil("user is not blocked by a cold server") { nav.isNotEmpty() }
        navJob.cancel()

        assertEquals(1 + TechEnglishApiClient.MAX_SERVER_WAKE_RETRIES, requests.count { it == "/v1/auth/guest/link" })
        assertEquals("progress stays in sync_queue for the background sync", 1, pendingLessonEvents().size)
        assertEquals("auto-generated usernames are not saved as @username", "", settings.flow.value.localUsername)
        assertTrue(settings.flow.value.isInitialSetupCompleted)
    }

    private companion object {
        val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

        fun HttpRequestData.bodyText(): String = when (val content = body) {
            is TextContent -> content.text
            is ByteArrayContent -> String(content.bytes())
            else -> ""
        }
    }

    private class InMemorySettingsRepository(initial: UserSettings = UserSettings()) : SettingsRepository {
        val flow = MutableStateFlow(initial)
        override fun observeSettings(): Flow<UserSettings> = flow
        override suspend fun setUserName(name: String) { flow.value = flow.value.copy(userName = name) }
        override suspend fun setDailyGoal(goal: Int) { flow.value = flow.value.copy(dailyGoal = goal) }
        override suspend fun setThemeMode(mode: ThemeMode) { flow.value = flow.value.copy(themeMode = mode) }
        override suspend fun setDynamicColors(enabled: Boolean) { flow.value = flow.value.copy(dynamicColors = enabled) }
        override suspend fun setReadingFontSize(sizeSp: Float) { flow.value = flow.value.copy(readingFontSizeSp = sizeSp) }
        override suspend fun setNotificationsEnabled(enabled: Boolean) { flow.value = flow.value.copy(notificationsEnabled = enabled) }
        override suspend fun setReminderTime(hour: Int, minute: Int) {
            flow.value = flow.value.copy(reminderHour = hour, reminderMinute = minute)
        }
        override suspend fun setHapticFeedbackEnabled(enabled: Boolean) { flow.value = flow.value.copy(hapticFeedbackEnabled = enabled) }
        override suspend fun setReduceMotionEnabled(enabled: Boolean) { flow.value = flow.value.copy(reduceMotionEnabled = enabled) }
        override suspend fun setTranslationLanguage(language: TranslationLanguage) {
            flow.value = flow.value.copy(translationLanguage = language)
        }
        override suspend fun setLocalUsername(username: String) { flow.value = flow.value.copy(localUsername = username) }
        override suspend fun setInitialSetupCompleted(completed: Boolean) {
            flow.value = flow.value.copy(isInitialSetupCompleted = completed)
        }
        override suspend fun completeInitialSetup(
            localUsername: String,
            displayName: String,
            developerRole: String,
            dailyGoal: Int,
            translationLanguage: TranslationLanguage,
            themeMode: ThemeMode,
            pendingProfileSync: Boolean
        ) {
            flow.value = flow.value.copy(
                localUsername = localUsername,
                userName = displayName,
                developerRole = developerRole,
                dailyGoal = dailyGoal,
                translationLanguage = translationLanguage,
                themeMode = themeMode,
                pendingProfileSync = pendingProfileSync,
                ageVerified16Plus = true,
                isInitialSetupCompleted = true
            )
        }
    }
}
