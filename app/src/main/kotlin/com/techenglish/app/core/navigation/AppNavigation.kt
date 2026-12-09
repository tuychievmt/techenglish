package com.techenglish.app.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.techenglish.app.core.config.FeatureFlags
import com.techenglish.app.core.designsystem.LocalProfileAvatarInitial
import com.techenglish.app.core.designsystem.LocalShowTactileToast
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileToastBanner
import com.techenglish.app.core.designsystem.TactileToastMessage
import com.techenglish.app.core.designsystem.TechBottomBar
import com.techenglish.app.core.designsystem.TechBottomBarItem
import com.techenglish.app.core.designsystem.TechEmptyView
import kotlinx.coroutines.delay
import com.techenglish.app.feature.academic.AcademicDictionaryScreen
import com.techenglish.app.feature.academic.AcademicSrsScreen
import com.techenglish.app.feature.academic.AcademicTermDetailScreen
import com.techenglish.app.feature.documentation.DocReaderScreen
import com.techenglish.app.feature.documentation.DocumentationListScreen
import com.techenglish.app.feature.home.HomePathScreen
import com.techenglish.app.feature.lesson.LessonScreen
import com.techenglish.app.feature.lesson.LessonViewModel
import com.techenglish.app.feature.listening.ListeningScreen
import com.techenglish.app.feature.onboarding.FirstStreakCelebrationScreen
import com.techenglish.app.feature.auth.AuthScreen
import com.techenglish.app.feature.onboarding.OnboardingAuthScreen
import com.techenglish.app.feature.onboarding.OnboardingFlowScreen
import com.techenglish.app.feature.onboarding.OnboardingGateViewModel
import com.techenglish.app.feature.onboarding.OnboardingProfileSetupScreen
import com.techenglish.app.feature.onboarding.SaveProgressAuthScreen
import com.techenglish.app.feature.profile.ProfileScreen
import com.techenglish.app.feature.programming.CodeBreakdownScreen
import com.techenglish.app.feature.programming.LanguageComparisonScreen
import com.techenglish.app.feature.programming.LanguageDetailScreen
import com.techenglish.app.feature.programming.LanguagesCatalogScreen
import com.techenglish.app.feature.scenarios.PracticeHubScreen
import com.techenglish.app.feature.scenarios.ScenarioExerciseScreen
import com.techenglish.app.feature.stage2.DebugTheLogScreen
import com.techenglish.app.feature.stage2.DeckImportExportScreen
import com.techenglish.app.feature.stage2.PronunciationTrainerScreen
import com.techenglish.app.feature.stage2.ReadYourOwnDocsScreen
import com.techenglish.app.feature.stage2.TimeAttackScreen
import com.techenglish.app.feature.stage3.CloudAccountSyncScreen
import com.techenglish.app.feature.stage3.CommunityArenaHubScreen
import com.techenglish.app.feature.stage3.DeveloperProfileCardScreen
import com.techenglish.app.feature.stage3.FriendsAndFeedScreen
import com.techenglish.app.feature.stage3.LeaderboardsScreen
import com.techenglish.app.feature.stage3.ProfileAvatarViewModel
import com.techenglish.app.feature.stage4a.CommentsMnemonicsScreen
import com.techenglish.app.feature.stage4a.CommunityDecksScreen
import com.techenglish.app.feature.stage4b.AiMentorScreen
import com.techenglish.app.feature.stage4b.CrowdsourcePrScreen
import com.techenglish.app.feature.stage4b.SquadsScreen
import com.techenglish.app.feature.stage4c.PeerReviewArenaScreen
import com.techenglish.app.feature.stage4c.PvpDuelScreen
import com.techenglish.app.feature.stage4c.ThematicRoomsScreen
import com.techenglish.app.feature.statistics.StatisticsScreen
import com.techenglish.app.feature.vocabulary.FlashcardsScreen
import com.techenglish.app.feature.vocabulary.ReferenceHubScreen
import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.PathNodeType

object LessonRoute {
    const val ARG_TRACK_ID = LessonViewModel.ARG_TRACK_ID
    const val ARG_NODE_ID = LessonViewModel.ARG_NODE_ID
    const val ARG_IS_ONBOARDING = LessonViewModel.ARG_IS_ONBOARDING
    const val PATTERN = "lesson/{$ARG_TRACK_ID}/{$ARG_NODE_ID}?$ARG_IS_ONBOARDING={$ARG_IS_ONBOARDING}"

    fun create(
        trackId: LearningTrackId,
        nodeId: String,
        isOnboarding: Boolean = false
    ): String = create(trackId.name, nodeId, isOnboarding)

    fun create(
        trackId: String,
        nodeId: String,
        isOnboarding: Boolean = false
    ): String = "lesson/$trackId/$nodeId?$ARG_IS_ONBOARDING=$isOnboarding"
}

object Routes {
    // TechEnglish 4.0 lesson-first onboarding (Фаза 3)
    const val ONBOARDING = "onboarding"
    const val FIRST_STREAK = "first_streak?xp={xp}&streak={streak}"
    const val SAVE_PROGRESS = "save_progress"
    const val LESSON = LessonRoute.PATTERN

    // Legacy sign-in for «У МЕНЯ УЖЕ ЕСТЬ АККАУНТ» and the v3 profile form
    const val ONBOARDING_AUTH = "onboarding_auth"
    const val ONBOARDING_PROFILE_SETUP = "onboarding_profile_setup"

    // 5 tabs of the flat TechBottomBar (docs/techenglish_4_0_0.md §1 «Информационная архитектура»)
    const val PATH = "path"
    const val REFERENCE = "reference"
    const val ARENA = "arena"
    const val MENTOR = "mentor"
    const val PROFILE = "profile"

    // v3 names kept for the screens and tests that still use them
    const val HOME = PATH
    const val VOCABULARY = REFERENCE
    const val LANGUAGES = "languages"
    const val PRACTICE = "practice"

    const val FLASHCARDS = "flashcards?categoryId={categoryId}"
    const val LANGUAGE_DETAIL = "language_detail/{languageId}"
    const val CODE_BREAKDOWN = "code_breakdown/{snippetId}"
    const val LANGUAGE_COMPARE = "language_compare?langAId={langAId}&langBId={langBId}"
    const val DOCS_LIST = "docs_list"
    const val DOC_READER = "doc_reader/{articleId}"
    const val SCENARIO_EXERCISE = "scenario_exercise/{scenarioId}"
    const val LISTENING = "listening"
    const val STATISTICS = "statistics"
    const val ACADEMIC_DICTIONARY = "academic_dictionary"
    const val ACADEMIC_TERM_DETAIL = "academic_term_detail/{termId}"
    const val ACADEMIC_SRS = "academic_srs"

    // Stage 2 offline trainers (ФТ-7.1 — ФТ-7.6)
    const val READ_OWN_DOCS = "read_own_docs"
    const val DEBUG_THE_LOG = "debug_the_log"
    const val PRONUNCIATION_TRAINER = "pronunciation_trainer"
    const val TIME_ATTACK = "time_attack"
    const val DECK_IMPORT_EXPORT = "deck_import_export"

    // Stage 3 cloud, sync, social & OTA (ФТ-9 — ФТ-12, ФТ-14.5)
    const val COMMUNITY_ARENA_HUB = ARENA
    const val CLOUD_ACCOUNT_SYNC = "cloud_account_sync"

    /** Clean OAuth-only sign-in (Google / GitHub); every «Войти в аккаунт» button leads here. */
    const val AUTH = "auth"
    const val DEVELOPER_CARD = "developer_card"
    const val LEADERBOARDS = "leaderboards"
    const val FRIENDS_HUB = "friends_hub"

    // Stage 4A community comments & decks (ФТ-13.1, ФТ-13.2)
    const val COMMENTS = "comments/{targetType}/{targetId}?targetTitle={targetTitle}"
    const val COMMUNITY_DECKS = "community_decks"

    // Stage 4B AI Mentor Proxy, Squads & Dictionary Crowdsourcing (ФТ-8.1–8.3, ФТ-14.3–14.4)
    const val AI_MENTOR = MENTOR
    const val AI_MENTOR_EXPLAIN = "mentor/explain?explainPrompt={explainPrompt}"

    /** v3 push / shortcut destination string of the mentor tab. */
    const val LEGACY_AI_MENTOR = "ai_mentor"
    const val SQUADS_HUB = "squads_hub"
    const val CROWDSOURCE_PR = "crowdsource_pr"

    // Stage 4C Thematic Rooms WS, PvP 1v1 WS & Peer Review Arena (ФТ-13.3, ФТ-14.1, ФТ-14.2)
    const val THEMATIC_ROOMS = "thematic_rooms"
    const val PVP_DUEL = "pvp_duel"
    const val PEER_REVIEW_ARENA = "peer_review_arena"

    val ONBOARDING_ROUTES: Set<String> = setOf(ONBOARDING, FIRST_STREAK, SAVE_PROGRESS, LESSON, ONBOARDING_AUTH, ONBOARDING_PROFILE_SETUP)

    fun firstStreak(xp: Int, streakDays: Int): String = "first_streak?xp=$xp&streak=$streakDays"

    fun comments(targetType: String, targetId: Int, targetTitle: String = ""): String =
        "comments/$targetType/$targetId?targetTitle=${android.net.Uri.encode(targetTitle)}"

    fun flashcards(categoryId: Int? = null): String =
        "flashcards?categoryId=${categoryId ?: -1}"

    fun academicTermDetail(termId: Int): String = "academic_term_detail/$termId"

    fun languageDetail(languageId: Int): String = "language_detail/$languageId"
    fun codeBreakdown(snippetId: Int): String = "code_breakdown/$snippetId"
    fun languageCompare(langAId: Int = 1, langBId: Int = 8): String =
        "language_compare?langAId=$langAId&langBId=$langBId"

    fun docReader(articleId: Int): String = "doc_reader/$articleId"
    fun scenarioExercise(scenarioId: Int): String = "scenario_exercise/$scenarioId"
    fun lesson(trackId: LearningTrackId, nodeId: String, isOnboarding: Boolean = false): String =
        LessonRoute.create(trackId, nodeId, isOnboarding)

    fun mentorExplain(prompt: String): String =
        "mentor/explain?explainPrompt=${android.net.Uri.encode(prompt)}"
}

val LocalOpenProfileSheet = staticCompositionLocalOf<() -> Unit> { {} }

enum class BottomNavTab(
    val route: String,
    val labelRu: String,
    val icon: ImageVector
) {
    PATH(Routes.PATH, "Путь", Icons.Rounded.Route),
    REFERENCE(Routes.REFERENCE, "Справочник", Icons.AutoMirrored.Rounded.MenuBook),
    ARENA(Routes.ARENA, "Арена", Icons.Rounded.EmojiEvents),
    MENTOR(Routes.MENTOR, "Ментор", Icons.Rounded.SmartToy),
    PROFILE(Routes.PROFILE, "Профиль", Icons.Rounded.Person);

    fun toBarItem(): TechBottomBarItem = TechBottomBarItem(route = route, label = labelRu, icon = icon)
}

/**
 * New users start the lesson-first onboarding (OAuth is offered only after the first lesson and streak);
 * users with a finished setup go straight to «Путь», where [OnboardingGateViewModel] asks v3.2.2 users
 * without an IT track the single track question.
 */
fun resolveStartDestination(isInitialSetupCompleted: Boolean): String =
    if (isInitialSetupCompleted) Routes.PATH else Routes.ONBOARDING

@Composable
fun TechEnglishNavShell(
    startDestination: String = Routes.PATH,
    openFlashcardsOnLaunch: Boolean = false,
    pendingDestination: String? = null,
    onDestinationConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val topLevelRoutes = remember { BottomNavTab.entries.map { it.route }.toSet() }
    val isTopLevelDestination = currentDestination?.route in topLevelRoutes
    val palette = TactileTheme.palette
    val reduceMotion = LocalTechInteractionConfig.current.reduceMotionEnabled
    var showBottomBar by remember { mutableStateOf(isTopLevelDestination) }
    var previousTopLevel by remember { mutableStateOf(isTopLevelDestination) }

    LaunchedEffect(isTopLevelDestination, reduceMotion) {
        val delayMs = resolveBottomBarDelayMs(
            wasTopLevel = previousTopLevel,
            isTopLevel = isTopLevelDestination,
            reduceMotion = reduceMotion
        )
        previousTopLevel = isTopLevelDestination
        if (!isTopLevelDestination) {
            showBottomBar = false
        } else {
            if (delayMs > 0L) {
                kotlinx.coroutines.delay(delayMs)
            }
            showBottomBar = true
        }
    }

    var currentToast by remember { mutableStateOf<TactileToastMessage?>(null) }
    val showTactileToast: (String, Color?) -> Unit = remember {
        { text, accent ->
            currentToast = TactileToastMessage(
                id = System.nanoTime(),
                text = text,
                accent = accent
            )
        }
    }

    LaunchedEffect(currentToast?.id) {
        if (currentToast != null) {
            delay(2300L)
            currentToast = null
        }
    }

    LaunchedEffect(openFlashcardsOnLaunch, pendingDestination, currentDestination?.route) {
        val currentRoute = currentDestination?.route ?: return@LaunchedEffect
        if (currentRoute in Routes.ONBOARDING_ROUTES) {
            return@LaunchedEffect
        }
        val target = pendingDestination ?: if (openFlashcardsOnLaunch) "flashcards" else null
        if (!target.isNullOrBlank()) {
            when (target) {
                "flashcards" -> navController.navigate(Routes.flashcards()) { launchSingleTop = true }
                Routes.ACADEMIC_DICTIONARY -> navController.navigate(Routes.ACADEMIC_DICTIONARY) { launchSingleTop = true }
                Routes.FRIENDS_HUB -> navController.navigate(Routes.FRIENDS_HUB) { launchSingleTop = true }
                Routes.PVP_DUEL -> if (FeatureFlags.stage4cEnabled) navController.navigate(Routes.PVP_DUEL) { launchSingleTop = true }
                Routes.THEMATIC_ROOMS -> if (FeatureFlags.stage4cEnabled) navController.navigate(Routes.THEMATIC_ROOMS) { launchSingleTop = true }
                Routes.MENTOR, Routes.LEGACY_AI_MENTOR ->
                    if (FeatureFlags.stage4bEnabled) navController.navigate(Routes.MENTOR) { launchSingleTop = true }
            }
            onDestinationConsumed()
        }
    }

    fun navigateTopLevel(route: String) {
        // After onboarding the graph start is no longer on the back stack, and popUpTo
        // to it would be ignored: anchor the tabs on «Путь» instead so every tab switch behaves the same.
        val pathOnBackStack = runCatching { navController.getBackStackEntry(Routes.PATH) }.isSuccess
        navController.navigate(route) {
            if (pathOnBackStack) {
                popUpTo(Routes.PATH) { saveState = true }
            } else {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateSafe(route: String) {
        navController.navigate(route) { launchSingleTop = true }
    }

    /** Leaves the onboarding for good: «Путь» becomes the only entry of the back stack. */
    fun navigateToPathClearingStack() {
        navController.navigate(Routes.PATH) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    fun safePopBack() {
        val current = navController.currentBackStackEntry
        if (current?.lifecycle?.currentState == androidx.lifecycle.Lifecycle.State.RESUMED) {
            navController.popBackStack()
        }
    }

    fun navigateBackOrHome() {
        val current = navController.currentBackStackEntry
        val popped = navController.previousBackStackEntry != null &&
            current?.lifecycle?.currentState == androidx.lifecycle.Lifecycle.State.RESUMED &&
            navController.popBackStack()
        if (!popped) {
            navigateTopLevel(Routes.PATH)
        }
    }

    // v3.2.2 users land on «Путь» with a finished setup: ask only for the IT track when none is chosen yet.
    val onboardingGate: OnboardingGateViewModel = hiltViewModel()
    LaunchedEffect(currentDestination?.route) {
        if (currentDestination?.route == Routes.PATH && onboardingGate.needsTrackPick()) {
            navController.navigate(Routes.ONBOARDING) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val barItems = remember { BottomNavTab.entries.map { it.toBarItem() } }
    val activeTabRoute = BottomNavTab.entries
        .firstOrNull { tab -> currentDestination?.hierarchy?.any { it.route == tab.route } == true }
        ?.route
    val avatarViewModel: ProfileAvatarViewModel = hiltViewModel()
    val avatarInitial by avatarViewModel.avatarInitial.collectAsStateWithLifecycle()

    CompositionLocalProvider(
        LocalShowTactileToast provides showTactileToast,
        LocalOpenProfileSheet provides { navigateTopLevel(Routes.PROFILE) },
        LocalProfileAvatarInitial provides avatarInitial
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
        ) {
                Scaffold(
                    containerColor = palette.bgCanvas,
                    bottomBar = {
                        if (showBottomBar) {
                            TechBottomBar(
                                items = barItems,
                                selectedRoute = activeTabRoute,
                                onSelect = { item -> navigateTopLevel(item.route) }
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        modifier = Modifier
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding),
                        // Fade-through: the old screen is gone before the new one fades in, so text never overlaps.
                        enterTransition = { navEnterTransition(reduceMotion) },
                        exitTransition = { navExitTransition(reduceMotion) },
                        popEnterTransition = { navEnterTransition(reduceMotion) },
                        popExitTransition = { navExitTransition(reduceMotion) }
                    ) {
            screen(Routes.ONBOARDING) {
                OnboardingFlowScreen(
                    onNavigateToLesson = { route -> navigateSafe(route) },
                    onNavigateToSignIn = { navigateSafe(Routes.ONBOARDING_AUTH) },
                    onNavigateToSaveProgress = {
                        navController.navigate(Routes.SAVE_PROGRESS) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToPath = { navigateToPathClearingStack() }
                )
            }

            screen(
                route = Routes.LESSON,
                arguments = listOf(
                    navArgument(LessonRoute.ARG_TRACK_ID) {
                        type = NavType.StringType
                        defaultValue = LearningTrackId.DEFAULT.name
                    },
                    navArgument(LessonRoute.ARG_NODE_ID) {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument(LessonRoute.ARG_IS_ONBOARDING) {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) {
                LessonScreen(
                    onExit = { navigateBackOrHome() },
                    onLessonCompleted = { isOnboarding, xpEarned, streakDays ->
                        if (isOnboarding) {
                            navController.navigate(Routes.firstStreak(xp = xpEarned, streakDays = streakDays)) {
                                popUpTo(navController.graph.id) { inclusive = true }
                                launchSingleTop = true
                            }
                        } else {
                            navigateBackOrHome()
                        }
                    },
                    onOpenSignIn = { navigateSafe(Routes.AUTH) }
                )
            }

            screen(
                route = Routes.FIRST_STREAK,
                arguments = listOf(
                    navArgument("xp") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("streak") { type = NavType.IntType; defaultValue = 1 }
                )
            ) { entry ->
                FirstStreakCelebrationScreen(
                    xpEarned = entry.arguments?.getInt("xp") ?: 0,
                    streakDays = entry.arguments?.getInt("streak") ?: 1,
                    onContinue = {
                        navController.navigate(Routes.SAVE_PROGRESS) {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            screen(Routes.SAVE_PROGRESS) {
                SaveProgressAuthScreen(onNavigateToPath = { navigateToPathClearingStack() })
            }

            screen(Routes.ONBOARDING_AUTH) {
                OnboardingAuthScreen(
                    onNavigateToProfileSetup = { navigateSafe(Routes.ONBOARDING_PROFILE_SETUP) },
                    onNavigateToHome = { navigateToPathClearingStack() }
                )
            }

            screen(Routes.ONBOARDING_PROFILE_SETUP) {
                OnboardingProfileSetupScreen(
                    onBack = { safePopBack() },
                    onSetupCompleted = { navigateToPathClearingStack() }
                )
            }

            screen(Routes.HOME) {
                HomePathScreen(
                    onOpenLesson = { trackId, nodeId ->
                        navigateSafe(Routes.lesson(trackId, nodeId, isOnboarding = false))
                    },
                    onOpenStatistics = { navigateSafe(Routes.STATISTICS) },
                    onOpenMentor = { navigateTopLevel(Routes.MENTOR) }
                )
            }

            screen(Routes.VOCABULARY) {
                ReferenceHubScreen(
                    onStartSm2Lesson = {
                        val defaultTrack = TrackCatalog.track(LearningTrackId.DEFAULT)
                        val sm2Node = defaultTrack.allNodes.firstOrNull { it.type == PathNodeType.SM2_PRACTICE }
                            ?: defaultTrack.allNodes.first()
                        navigateSafe(Routes.lesson(defaultTrack.id, sm2Node.id, isOnboarding = false))
                    },
                    onStartFlashcards = { catId -> navController.navigate(Routes.flashcards(catId)) },
                    onOpenAcademicDictionary = { navController.navigate(Routes.ACADEMIC_DICTIONARY) },
                    onOpenDeckImportExport = { navController.navigate(Routes.DECK_IMPORT_EXPORT) },
                    onOpenCommunityDecks = { navController.navigate(Routes.COMMUNITY_DECKS) },
                    onOpenLanguage = { id -> navController.navigate(Routes.languageDetail(id)) },
                    onOpenCompare = { a, b -> navController.navigate(Routes.languageCompare(a, b)) },
                    onOpenDocArticle = { id -> navController.navigate(Routes.docReader(id)) }
                )
            }

            screen(Routes.ACADEMIC_DICTIONARY) {
                AcademicDictionaryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenTermDetail = { id -> navController.navigate(Routes.academicTermDetail(id)) },
                    onOpenAcademicSrs = { navController.navigate(Routes.ACADEMIC_SRS) }
                )
            }

            screen(
                route = Routes.ACADEMIC_TERM_DETAIL,
                arguments = listOf(navArgument("termId") { type = NavType.IntType })
            ) {
                AcademicTermDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenComments = { termId, termTitle ->
                        navController.navigate(Routes.comments("TERM", termId, termTitle))
                    }
                )
            }

            screen(Routes.ACADEMIC_SRS) {
                AcademicSrsScreen(onBack = { navController.popBackStack() })
            }

            screen(
                route = Routes.FLASHCARDS,
                arguments = listOf(navArgument("categoryId") { type = NavType.IntType; defaultValue = -1 })
            ) {
                FlashcardsScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.LANGUAGES) {
                LanguagesCatalogScreen(
                    onOpenLanguage = { id -> navController.navigate(Routes.languageDetail(id)) },
                    onOpenCompare = { a, b -> navController.navigate(Routes.languageCompare(a, b)) },
                    onBack = { safePopBack() }
                )
            }

            screen(
                route = Routes.LANGUAGE_DETAIL,
                arguments = listOf(navArgument("languageId") { type = NavType.IntType })
            ) {
                LanguageDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSnippet = { snippetId -> navController.navigate(Routes.codeBreakdown(snippetId)) },
                    onCompareWith = { langId ->
                        val otherId = if (langId == 1) 8 else 1
                        navController.navigate(Routes.languageCompare(langId, otherId))
                    }
                )
            }

            screen(
                route = Routes.CODE_BREAKDOWN,
                arguments = listOf(navArgument("snippetId") { type = NavType.IntType })
            ) {
                CodeBreakdownScreen(
                    onBack = { navController.popBackStack() },
                    onOpenComments = { snippetId, snippetTitle ->
                        navController.navigate(Routes.comments("SNIPPET", snippetId, snippetTitle))
                    }
                )
            }

            screen(
                route = Routes.LANGUAGE_COMPARE,
                arguments = listOf(
                    navArgument("langAId") { type = NavType.IntType; defaultValue = 1 },
                    navArgument("langBId") { type = NavType.IntType; defaultValue = 8 }
                )
            ) {
                LanguageComparisonScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSnippetBreakdown = { snippetId -> navController.navigate(Routes.codeBreakdown(snippetId)) }
                )
            }

            screen(Routes.PRACTICE) {
                PracticeHubScreen(
                    onOpenScenario = { scenarioId -> navController.navigate(Routes.scenarioExercise(scenarioId)) },
                    onOpenDocs = { navController.navigate(Routes.DOCS_LIST) },
                    onOpenListening = { navController.navigate(Routes.LISTENING) },
                    onOpenReadOwnDocs = { navController.navigate(Routes.READ_OWN_DOCS) },
                    onOpenDebugTheLog = { navController.navigate(Routes.DEBUG_THE_LOG) },
                    onOpenPronunciation = { navController.navigate(Routes.PRONUNCIATION_TRAINER) },
                    onOpenTimeAttack = { navController.navigate(Routes.TIME_ATTACK) }
                )
            }

            screen(
                route = Routes.SCENARIO_EXERCISE,
                arguments = listOf(navArgument("scenarioId") { type = NavType.IntType })
            ) {
                ScenarioExerciseScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.DOCS_LIST) {
                DocumentationListScreen(
                    onBack = { navController.popBackStack() },
                    onOpenArticle = { id -> navController.navigate(Routes.docReader(id)) }
                )
            }

            screen(
                route = Routes.DOC_READER,
                arguments = listOf(navArgument("articleId") { type = NavType.IntType })
            ) {
                DocReaderScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.LISTENING) {
                ListeningScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.PROFILE) {
                ProfileScreen(
                    onOpenStatistics = { navController.navigate(Routes.STATISTICS) },
                    onOpenCloudSync = { navController.navigate(Routes.CLOUD_ACCOUNT_SYNC) },
                    onOpenSignIn = { navigateSafe(Routes.AUTH) },
                    onOpenDeveloperCard = { navController.navigate(Routes.DEVELOPER_CARD) },
                    onOpenCommunityArenaHub = { navController.navigate(Routes.COMMUNITY_ARENA_HUB) },
                    onOpenFriends = { navController.navigate(Routes.FRIENDS_HUB) }
                )
            }

            screen(Routes.COMMUNITY_ARENA_HUB) {
                CommunityArenaHubScreen(
                    onBack = { navigateBackOrHome() },
                    onOpenLeaderboards = { navController.navigate(Routes.LEADERBOARDS) },
                    onOpenFriends = { navController.navigate(Routes.FRIENDS_HUB) },
                    onOpenCommunityDecks = { navController.navigate(Routes.COMMUNITY_DECKS) },
                    onOpenAiMentor = { navigateTopLevel(Routes.AI_MENTOR) },
                    onOpenSquads = { navController.navigate(Routes.SQUADS_HUB) },
                    onOpenCrowdsourcePr = { navController.navigate(Routes.CROWDSOURCE_PR) },
                    onOpenThematicRooms = { navController.navigate(Routes.THEMATIC_ROOMS) },
                    onOpenPvpDuel = { navController.navigate(Routes.PVP_DUEL) },
                    onOpenPeerReview = { navController.navigate(Routes.PEER_REVIEW_ARENA) },
                    onOpenSignIn = { navigateSafe(Routes.AUTH) }
                )
            }

            screen(Routes.STATISTICS) {
                StatisticsScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.READ_OWN_DOCS) {
                ReadYourOwnDocsScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.DEBUG_THE_LOG) {
                DebugTheLogScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.PRONUNCIATION_TRAINER) {
                PronunciationTrainerScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.TIME_ATTACK) {
                TimeAttackScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.DECK_IMPORT_EXPORT) {
                DeckImportExportScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.CLOUD_ACCOUNT_SYNC) {
                CloudAccountSyncScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSignIn = { navigateSafe(Routes.AUTH) }
                )
            }

            screen(Routes.AUTH) {
                AuthScreen(
                    onBack = { safePopBack() },
                    onSignedIn = { message ->
                        // Back to the screen that opened sign-in; the toast lives above the NavHost and survives the pop.
                        if (navController.currentBackStackEntry?.destination?.route == Routes.AUTH &&
                            !navController.popBackStack()
                        ) {
                            navigateTopLevel(Routes.PATH)
                        }
                        showTactileToast(message, null)
                    }
                )
            }

            screen(Routes.DEVELOPER_CARD) {
                DeveloperProfileCardScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.LEADERBOARDS) {
                LeaderboardsScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.FRIENDS_HUB) {
                FriendsAndFeedScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSignIn = { navigateSafe(Routes.AUTH) }
                )
            }

            screen(
                route = Routes.COMMENTS,
                arguments = listOf(
                    navArgument("targetType") { type = NavType.StringType; defaultValue = "TERM" },
                    navArgument("targetId") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("targetTitle") { type = NavType.StringType; defaultValue = "" }
                )
            ) {
                CommentsMnemonicsScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.COMMUNITY_DECKS) {
                CommunityDecksScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.AI_MENTOR) {
                val enabled by FeatureFlags.stage4bEnabledFlow.collectAsStateWithLifecycle()
                if (enabled) {
                    AiMentorScreen(
                        onBack = { navigateBackOrHome() },
                        onOpenSignIn = { navigateSafe(Routes.AUTH) }
                    )
                } else {
                    FeatureDisabledFallback(onBack = { navigateBackOrHome() })
                }
            }

            screen(
                route = Routes.AI_MENTOR_EXPLAIN,
                arguments = listOf(
                    navArgument("explainPrompt") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                val enabled by FeatureFlags.stage4bEnabledFlow.collectAsStateWithLifecycle()
                val prompt = entry.arguments?.getString("explainPrompt").orEmpty()
                if (enabled) {
                    AiMentorScreen(
                        onBack = { safePopBack() },
                        onOpenSignIn = { navigateSafe(Routes.AUTH) },
                        explainPrompt = prompt,
                        showBackButton = true
                    )
                } else {
                    FeatureDisabledFallback(onBack = { safePopBack() })
                }
            }

            screen(Routes.SQUADS_HUB) {
                val enabled by FeatureFlags.stage4bEnabledFlow.collectAsStateWithLifecycle()
                if (enabled) {
                    SquadsScreen(onBack = { navController.popBackStack() })
                } else {
                    FeatureDisabledFallback(onBack = { safePopBack() })
                }
            }

            screen(Routes.CROWDSOURCE_PR) {
                val enabled by FeatureFlags.stage4bEnabledFlow.collectAsStateWithLifecycle()
                if (enabled) {
                    CrowdsourcePrScreen(onBack = { navController.popBackStack() })
                } else {
                    FeatureDisabledFallback(onBack = { safePopBack() })
                }
            }

            screen(Routes.THEMATIC_ROOMS) {
                val enabled by FeatureFlags.stage4cEnabledFlow.collectAsStateWithLifecycle()
                if (enabled) {
                    ThematicRoomsScreen(onBack = { navController.popBackStack() })
                } else {
                    FeatureDisabledFallback(onBack = { safePopBack() })
                }
            }

            screen(Routes.PVP_DUEL) {
                val enabled by FeatureFlags.stage4cEnabledFlow.collectAsStateWithLifecycle()
                if (enabled) {
                    PvpDuelScreen(onBack = { navController.popBackStack() })
                } else {
                    FeatureDisabledFallback(onBack = { safePopBack() })
                }
            }

            screen(Routes.PEER_REVIEW_ARENA) {
                val enabled by FeatureFlags.stage4cEnabledFlow.collectAsStateWithLifecycle()
                if (enabled) {
                    PeerReviewArenaScreen(onBack = { navController.popBackStack() })
                } else {
                    FeatureDisabledFallback(onBack = { safePopBack() })
                }
            }
        }
    }

            TactileToastBanner(
                message = currentToast,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}

internal const val NAV_FADE_OUT_MS = 90
private const val NAV_FADE_IN_MS = 210

internal fun resolveBottomBarDelayMs(
    wasTopLevel: Boolean,
    isTopLevel: Boolean,
    reduceMotion: Boolean
): Long = when {
    !isTopLevel -> 0L
    !wasTopLevel && !reduceMotion -> NAV_FADE_OUT_MS.toLong()
    else -> 0L
}

private fun navEnterTransition(reduceMotion: Boolean): EnterTransition =
    if (reduceMotion) EnterTransition.None
    else fadeIn(tween(durationMillis = NAV_FADE_IN_MS, delayMillis = NAV_FADE_OUT_MS))

private fun navExitTransition(reduceMotion: Boolean): ExitTransition =
    if (reduceMotion) ExitTransition.None
    else fadeOut(tween(durationMillis = NAV_FADE_OUT_MS))

const val NAV_DESTINATION_SURFACE_TAG = "nav_destination_surface"

/**
 * Registers a destination whose content sits on the opaque Flat Tactile canvas (#131F24 in the default theme),
 * so during the 90/210 ms fade-through screens cover each other instead of showing through ("ghosts").
 */
private fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit
) {
    composable(route = route, arguments = arguments) { entry ->
        OpaqueDestinationSurface { content(entry) }
    }
}

@Composable
internal fun OpaqueDestinationSurface(
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TactileTheme.palette.bgCanvas)
            .testTag(NAV_DESTINATION_SURFACE_TAG)
    ) {
        content()
    }
}

@Composable
private fun FeatureDisabledFallback(onBack: () -> Unit) {
    TechEmptyView(
        title = "Раздел временно отключён",
        message = "Эта экспериментальная функция сейчас выключена флагом конфигурации.",
        actionLabel = "Назад",
        onAction = onBack
    )
}
