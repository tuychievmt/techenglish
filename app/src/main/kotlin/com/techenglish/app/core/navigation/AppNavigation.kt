package com.techenglish.app.core.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.techenglish.app.R
import com.techenglish.app.core.config.FeatureFlags
import com.techenglish.app.core.designsystem.AmbientTabAccent
import com.techenglish.app.core.designsystem.AmbientTopGlow
import com.techenglish.app.core.designsystem.CapsuleDockItem
import com.techenglish.app.core.designsystem.FloatingCapsuleNavDock
import com.techenglish.app.core.designsystem.GlassToastMessage
import com.techenglish.app.core.designsystem.InAppGlassToast
import com.techenglish.app.core.designsystem.LocalLiquidGlassPalette
import com.techenglish.app.core.designsystem.LocalProfileAvatarInitial
import com.techenglish.app.core.designsystem.LocalShowGlassToast
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.TechEmptyView
import kotlinx.coroutines.delay
import com.techenglish.app.feature.academic.AcademicDictionaryScreen
import com.techenglish.app.feature.academic.AcademicSrsScreen
import com.techenglish.app.feature.academic.AcademicTermDetailScreen
import com.techenglish.app.feature.documentation.DocReaderScreen
import com.techenglish.app.feature.documentation.DocumentationListScreen
import com.techenglish.app.feature.home.HomeScreen
import com.techenglish.app.feature.lesson.LessonScreen
import com.techenglish.app.feature.lesson.LessonViewModel
import com.techenglish.app.feature.listening.ListeningScreen
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.app.feature.onboarding.OnboardingAuthScreen
import com.techenglish.app.feature.onboarding.OnboardingProfileSetupScreen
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
import com.techenglish.app.feature.vocabulary.VocabularyScreen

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
    const val LESSON = LessonRoute.PATTERN
    const val ONBOARDING_AUTH = "onboarding_auth"
    const val ONBOARDING_PROFILE_SETUP = "onboarding_profile_setup"

    const val HOME = "home"
    const val VOCABULARY = "vocabulary"
    const val LANGUAGES = "languages"
    const val PRACTICE = "practice"
    const val PROFILE = "profile"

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
    const val COMMUNITY_ARENA_HUB = "community_arena_hub"
    const val CLOUD_ACCOUNT_SYNC = "cloud_account_sync"
    const val DEVELOPER_CARD = "developer_card"
    const val LEADERBOARDS = "leaderboards"
    const val FRIENDS_HUB = "friends_hub"

    // Stage 4A community comments & decks (ФТ-13.1, ФТ-13.2)
    const val COMMENTS = "comments/{targetType}/{targetId}?targetTitle={targetTitle}"
    const val COMMUNITY_DECKS = "community_decks"

    // Stage 4B AI Mentor Proxy, Squads & Dictionary Crowdsourcing (ФТ-8.1–8.3, ФТ-14.3–14.4)
    const val AI_MENTOR = "ai_mentor"
    const val SQUADS_HUB = "squads_hub"
    const val CROWDSOURCE_PR = "crowdsource_pr"

    // Stage 4C Thematic Rooms WS, PvP 1v1 WS & Peer Review Arena (ФТ-13.3, ФТ-14.1, ФТ-14.2)
    const val THEMATIC_ROOMS = "thematic_rooms"
    const val PVP_DUEL = "pvp_duel"
    const val PEER_REVIEW_ARENA = "peer_review_arena"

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
}

val LocalOpenProfileSheet = staticCompositionLocalOf<() -> Unit> { {} }

enum class BottomNavTab(
    val route: String,
    val labelRu: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    HOME(Routes.HOME, "Путь", R.string.nav_home, Icons.Rounded.Route),
    VOCABULARY(Routes.VOCABULARY, "Словарь", R.string.nav_vocabulary, Icons.Rounded.MenuBook),
    PRACTICE(Routes.PRACTICE, "Практика", R.string.nav_practice, Icons.Rounded.Code),
    ARENA(Routes.COMMUNITY_ARENA_HUB, "Арена", R.string.nav_arena, Icons.Rounded.EmojiEvents),
    MENTOR(Routes.AI_MENTOR, "Ментор", R.string.nav_mentor, Icons.Rounded.AutoAwesome)
}

fun resolveStartDestination(isInitialSetupCompleted: Boolean): String =
    if (isInitialSetupCompleted) Routes.HOME else Routes.ONBOARDING_AUTH

internal fun resolveAmbientAccent(route: String?): AmbientTabAccent = when (route) {
    Routes.VOCABULARY,
    Routes.ACADEMIC_DICTIONARY,
    Routes.ACADEMIC_TERM_DETAIL,
    Routes.ACADEMIC_SRS,
    Routes.DECK_IMPORT_EXPORT,
    Routes.COMMUNITY_DECKS -> AmbientTabAccent.DICTIONARY

    Routes.PRACTICE,
    Routes.LANGUAGES,
    Routes.LANGUAGE_DETAIL,
    Routes.CODE_BREAKDOWN,
    Routes.LANGUAGE_COMPARE,
    Routes.DOCS_LIST,
    Routes.DOC_READER,
    Routes.SCENARIO_EXERCISE,
    Routes.LISTENING,
    Routes.READ_OWN_DOCS,
    Routes.DEBUG_THE_LOG,
    Routes.PRONUNCIATION_TRAINER,
    Routes.TIME_ATTACK -> AmbientTabAccent.PRACTICE

    Routes.COMMUNITY_ARENA_HUB,
    Routes.LEADERBOARDS,
    Routes.FRIENDS_HUB,
    Routes.SQUADS_HUB,
    Routes.CROWDSOURCE_PR,
    Routes.THEMATIC_ROOMS,
    Routes.PVP_DUEL,
    Routes.PEER_REVIEW_ARENA,
    Routes.COMMENTS -> AmbientTabAccent.ARENA

    Routes.AI_MENTOR -> AmbientTabAccent.MENTOR

    else -> AmbientTabAccent.PATH
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechEnglishNavShell(
    startDestination: String = Routes.HOME,
    openFlashcardsOnLaunch: Boolean = false,
    pendingDestination: String? = null,
    onDestinationConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val topLevelRoutes = remember { BottomNavTab.entries.map { it.route }.toSet() }
    val showBottomBar = currentDestination?.route in topLevelRoutes
    val glass = LocalLiquidGlassPalette.current
    val reduceMotion = LocalTechInteractionConfig.current.reduceMotionEnabled

    var showProfileSheet by remember { mutableStateOf(false) }
    var currentToast by remember { mutableStateOf<GlassToastMessage?>(null) }
    val showGlassToast: (String, Color?) -> Unit = remember {
        { text, accent ->
            currentToast = GlassToastMessage(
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

    val bgScale by animateFloatAsState(
        targetValue = if (showProfileSheet && !reduceMotion) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
        label = "profile_sheet_bg_scale"
    )
    val bgCorner by animateDpAsState(
        targetValue = if (showProfileSheet && !reduceMotion) 26.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
        label = "profile_sheet_bg_corner"
    )
    val bgTranslateY by animateFloatAsState(
        targetValue = if (showProfileSheet && !reduceMotion) 10f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
        label = "profile_sheet_bg_translate_y"
    )

    LaunchedEffect(openFlashcardsOnLaunch, pendingDestination, currentDestination?.route) {
        val currentRoute = currentDestination?.route ?: return@LaunchedEffect
        if (currentRoute == Routes.ONBOARDING_AUTH || currentRoute == Routes.ONBOARDING_PROFILE_SETUP) {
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
                Routes.AI_MENTOR -> if (FeatureFlags.stage4bEnabled) navController.navigate(Routes.AI_MENTOR) { launchSingleTop = true }
            }
            onDestinationConsumed()
        }
    }

    fun navigateTopLevel(route: String) {
        // After onboarding the graph start (onboarding_auth) is no longer on the back stack, and popUpTo
        // to it would be ignored: anchor the tabs on «Путь» instead so every tab switch behaves the same.
        val homeOnBackStack = runCatching { navController.getBackStackEntry(Routes.HOME) }.isSuccess
        navController.navigate(route) {
            if (homeOnBackStack) {
                popUpTo(Routes.HOME) { saveState = true }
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
            navigateTopLevel(Routes.HOME)
        }
    }

    val dockLabels = BottomNavTab.entries.map { stringResource(it.labelRes) }
    val dockItems = remember(dockLabels, glass) {
        BottomNavTab.entries.mapIndexed { idx, tab ->
            val activeColor = when (tab) {
                BottomNavTab.HOME -> glass.green
                BottomNavTab.VOCABULARY -> glass.cyan
                BottomNavTab.PRACTICE -> glass.cyan
                BottomNavTab.ARENA -> glass.amber
                BottomNavTab.MENTOR -> glass.violet
            }
            CapsuleDockItem(
                route = tab.route,
                label = dockLabels[idx],
                icon = tab.icon,
                activeColor = activeColor
            )
        }
    }
    val activeDockRoute = BottomNavTab.entries
        .firstOrNull { tab -> currentDestination?.hierarchy?.any { it.route == tab.route } == true }
        ?.route
    val avatarViewModel: ProfileAvatarViewModel = hiltViewModel()
    val avatarInitial by avatarViewModel.avatarInitial.collectAsStateWithLifecycle()

    CompositionLocalProvider(
        LocalShowGlassToast provides showGlassToast,
        LocalOpenProfileSheet provides { showProfileSheet = true },
        LocalProfileAvatarInitial provides avatarInitial
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glass.canvas)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = bgScale
                        scaleY = bgScale
                        translationY = bgTranslateY * density
                        shape = RoundedCornerShape(bgCorner)
                        clip = showProfileSheet || bgCorner > 0.5.dp
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }
                    .background(glass.canvas)
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    bottomBar = {
                        FloatingCapsuleNavDock(
                            items = dockItems,
                            selectedRoute = activeDockRoute,
                            onSelect = { item -> navigateTopLevel(item.route) },
                            visible = showBottomBar
                        )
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
            screen(Routes.ONBOARDING_AUTH) {
                OnboardingAuthScreen(
                    onNavigateToProfileSetup = { navigateSafe(Routes.ONBOARDING_PROFILE_SETUP) },
                    onNavigateToHome = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.ONBOARDING_AUTH) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            screen(Routes.ONBOARDING_PROFILE_SETUP) {
                OnboardingProfileSetupScreen(
                    onBack = { safePopBack() },
                    onSetupCompleted = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(navController.graph.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(
                route = LessonRoute.PATTERN,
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
                    onLessonCompleted = { isOnboarding ->
                        if (isOnboarding) {
                            navigateSafe(Routes.ONBOARDING_PROFILE_SETUP)
                        } else {
                            navigateBackOrHome()
                        }
                    },
                    onOpenAiMentor = { _ ->
                        if (FeatureFlags.stage4bEnabled) {
                            navigateSafe(Routes.AI_MENTOR)
                        }
                    }
                )
            }

            screen(Routes.HOME) {
                HomeScreen(
                    onStartLearning = { navigateSafe(Routes.flashcards()) },
                    onOpenVocabulary = { navigateTopLevel(Routes.VOCABULARY) },
                    onOpenAcademicDictionary = { navigateSafe(Routes.ACADEMIC_DICTIONARY) },
                    onOpenLanguages = { navigateSafe(Routes.LANGUAGES) },
                    onOpenCompare = { navigateSafe(Routes.languageCompare(1, 8)) },
                    onOpenDocs = { navigateSafe(Routes.DOCS_LIST) },
                    onOpenScenarios = { navigateTopLevel(Routes.PRACTICE) },
                    onOpenListening = { navigateSafe(Routes.LISTENING) },
                    onOpenStatistics = { navigateSafe(Routes.STATISTICS) },
                    onOpenLeaderboards = { navigateSafe(Routes.LEADERBOARDS) },
                    onOpenFriends = { navigateSafe(Routes.FRIENDS_HUB) }
                )
            }

            screen(Routes.VOCABULARY) {
                VocabularyScreen(
                    onStartFlashcards = { catId -> navController.navigate(Routes.flashcards(catId)) },
                    onOpenAcademicDictionary = { navController.navigate(Routes.ACADEMIC_DICTIONARY) },
                    onOpenLanguages = { navigateSafe(Routes.LANGUAGES) },
                    onOpenDeckImportExport = { navController.navigate(Routes.DECK_IMPORT_EXPORT) },
                    onOpenCommunityDecks = { navController.navigate(Routes.COMMUNITY_DECKS) }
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
                    onOpenDeveloperCard = { navController.navigate(Routes.DEVELOPER_CARD) },
                    onOpenCommunityArenaHub = { navController.navigate(Routes.COMMUNITY_ARENA_HUB) }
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
                    onOpenPeerReview = { navController.navigate(Routes.PEER_REVIEW_ARENA) }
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
                CloudAccountSyncScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.DEVELOPER_CARD) {
                DeveloperProfileCardScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.LEADERBOARDS) {
                LeaderboardsScreen(onBack = { navController.popBackStack() })
            }

            screen(Routes.FRIENDS_HUB) {
                FriendsAndFeedScreen(onBack = { navController.popBackStack() })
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
                    AiMentorScreen(onBack = { navigateBackOrHome() })
                } else {
                    FeatureDisabledFallback(onBack = { navigateBackOrHome() })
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
            }

            InAppGlassToast(
                message = currentToast,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp, start = 16.dp, end = 16.dp)
            )

            if (showProfileSheet) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showProfileSheet = false },
                    sheetState = sheetState,
                    containerColor = glass.cardSolid,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    dragHandle = { BottomSheetDefaults.DragHandle(color = glass.borderStrong) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.92f)
                    ) {
                        ProfileScreen(
                            onOpenStatistics = {
                                showProfileSheet = false
                                navigateSafe(Routes.STATISTICS)
                            },
                            onOpenCloudSync = {
                                showProfileSheet = false
                                navigateSafe(Routes.CLOUD_ACCOUNT_SYNC)
                            },
                            onOpenDeveloperCard = {
                                showProfileSheet = false
                                navigateSafe(Routes.DEVELOPER_CARD)
                            },
                            onOpenCommunityArenaHub = {
                                showProfileSheet = false
                                navigateTopLevel(Routes.COMMUNITY_ARENA_HUB)
                            }
                        )
                    }
                }
            }
        }
    }
}

private const val NAV_FADE_OUT_MS = 90
private const val NAV_FADE_IN_MS = 210

private fun navEnterTransition(reduceMotion: Boolean): EnterTransition =
    if (reduceMotion) EnterTransition.None
    else fadeIn(tween(durationMillis = NAV_FADE_IN_MS, delayMillis = NAV_FADE_OUT_MS))

private fun navExitTransition(reduceMotion: Boolean): ExitTransition =
    if (reduceMotion) ExitTransition.None
    else fadeOut(tween(durationMillis = NAV_FADE_OUT_MS))

const val NAV_DESTINATION_SURFACE_TAG = "nav_destination_surface"

/**
 * Registers a destination whose content sits on an opaque [MaterialTheme.colorScheme.background] base
 * with its own [AmbientTopGlow], so during transitions screens cover each other instead of showing through.
 */
private fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable (NavBackStackEntry) -> Unit
) {
    val accent = resolveAmbientAccent(route)
    composable(route = route, arguments = arguments) { entry ->
        OpaqueDestinationSurface(accent = accent) { content(entry) }
    }
}

@Composable
internal fun OpaqueDestinationSurface(
    accent: AmbientTabAccent,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag(NAV_DESTINATION_SURFACE_TAG)
    ) {
        AmbientTopGlow(accent = accent, modifier = Modifier.align(Alignment.TopCenter))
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
