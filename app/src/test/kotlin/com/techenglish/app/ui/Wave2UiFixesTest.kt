package com.techenglish.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.techenglish.app.core.audio.TtsVoiceStatus
import com.techenglish.app.core.config.FeatureFlags
import com.techenglish.app.core.designsystem.TechEnglishTheme
import com.techenglish.app.feature.home.HomeContent
import com.techenglish.app.feature.home.HomeUiState
import com.techenglish.app.feature.home.Recommendation
import com.techenglish.app.feature.home.RecommendationTarget
import com.techenglish.app.feature.home.computeSPathSegments
import com.techenglish.app.feature.stage3.CommunityArenaHubContent
import com.techenglish.app.feature.stage3.OFFLINE_ARENA_LEAGUE_LABEL
import com.techenglish.app.feature.stage3.resolveArenaLeagueLabel
import com.techenglish.app.feature.vocabulary.VocabQuickFilter
import com.techenglish.app.feature.vocabulary.VocabularyContent
import com.techenglish.app.feature.vocabulary.VocabularyUiState
import com.techenglish.domain.model.Category
import com.techenglish.domain.model.DailyProgress
import com.techenglish.domain.model.LevelProgress
import com.techenglish.domain.model.Word
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Wave2UiFixesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun resolveSourceFile(relativePath: String): File {
        val candidates = listOf(File(relativePath), File("app/$relativePath"))
        return candidates.firstOrNull { it.exists() }
            ?: error("Cannot locate $relativePath from ${File(".").absolutePath}")
    }

    @Test
    fun `FeatureFlags enables ready Stage 4B and 4C modules by default for release builds`() {
        try {
            FeatureFlags.resetToDefaults()
            assertTrue(FeatureFlags.DEFAULT_STAGE_4B_ENABLED)
            assertTrue(FeatureFlags.DEFAULT_STAGE_4C_ENABLED)
            assertTrue(FeatureFlags.stage4bEnabled)
            assertTrue(FeatureFlags.stage4cEnabled)

            val src = resolveSourceFile("src/main/kotlin/com/techenglish/app/core/config/FeatureFlags.kt").readText()
            assertFalse(
                "FeatureFlags.kt must not gate ready modules behind BuildConfig.DEBUG",
                src.contains("BuildConfig.DEBUG")
            )

            FeatureFlags.applyRemoteConfig(stage4b = false, stage4c = false)
            assertFalse(FeatureFlags.stage4bEnabled)
            assertFalse(FeatureFlags.stage4cEnabled)
        } finally {
            FeatureFlags.resetToDefaults()
        }
    }

    @Test
    fun `computeSPathSegments clamps x coordinates and produces smooth local S-curve control points`() {
        val width = 360f
        val margin = 36f
        val segments = computeSPathSegments(
            centers = listOf(
                Offset(-20f, 40f),
                Offset(410f, 160f),
                Offset(180f, 280f)
            ),
            canvasWidth = width,
            horizontalMarginPx = margin
        )

        assertEquals(2, segments.size)

        val first = segments[0]
        assertEquals(36f, first.x1, 0.01f)
        assertEquals(324f, first.x2, 0.01f)
        assertEquals(36f, first.cx1, 0.01f)
        assertEquals(100f, first.cy1, 0.01f)
        assertEquals(324f, first.cx2, 0.01f)
        assertEquals(100f, first.cy2, 0.01f)

        val second = segments[1]
        assertEquals(324f, second.x1, 0.01f)
        assertEquals(180f, second.x2, 0.01f)
        assertEquals(220f, second.cy1, 0.01f)
        assertEquals(220f, second.cy2, 0.01f)

        segments.forEach { seg ->
            assertTrue(seg.x1 in margin..(width - margin))
            assertTrue(seg.x2 in margin..(width - margin))
            assertTrue(seg.cx1 in margin..(width - margin))
            assertTrue(seg.cx2 in margin..(width - margin))
        }
    }

    @Test
    fun `HomeContent shows Hero SM-2, S-Path and Word of the Day without duplicate module tiles`() {
        val state = HomeUiState.Content(
            greetingRu = "Добрый день",
            userName = "Alex",
            dailyProgress = DailyProgress(
                reviewedCardsToday = 4,
                totalActivitiesToday = 5,
                dailyGoal = 10,
                dueWordsCount = 12,
                streakDays = 5,
                levelProgress = LevelProgress(
                    level = 3,
                    rankTitleRu = "Middle Developer",
                    totalXp = 640,
                    xpInCurrentLevel = 140,
                    xpForNextLevel = 300
                )
            ),
            recentActivity = persistentListOf(),
            languagesCount = 19,
            completedDocsCount = 2,
            completedScenariosCount = 1,
            recommendation = Recommendation(
                title = "Повторите термины по SM-2",
                subtitle = "12 слов",
                actionLabel = "Начать",
                destination = RecommendationTarget.FLASHCARDS
            ),
            wordOfTheDay = Word(
                id = 1,
                categoryId = 1,
                categoryName = "Backend",
                term = "idempotency",
                transcription = "/ˌaɪdɛmˈpoʊtənsi/",
                translation = "Идемпотентность",
                example = "POST /payments with Idempotency-Key",
                explanationRu = "Повторный запрос не меняет состояние."
            )
        )

        composeRule.setContent {
            TechEnglishTheme {
                HomeContent(
                    content = state,
                    onSpeakWord = {},
                    onStartLearning = {},
                    onOpenVocabulary = {},
                    onOpenLanguages = {},
                    onOpenDocs = {},
                    onOpenScenarios = {},
                    onOpenStatistics = {}
                )
            }
        }

        composeRule.onNodeWithText("Путь").assertIsDisplayed()
        composeRule.onAllNodesWithText("Повторение SM-2 · 12 слов").onFirst().assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("СЛОВО ДНЯ"))
        composeRule.onNodeWithText("СЛОВО ДНЯ").assertIsDisplayed()

        // Duplicate module tiles removed from Home
        composeRule.onAllNodesWithText("Инструменты и модули").assertCountEquals(0)
        composeRule.onAllNodesWithText("Сравнение").assertCountEquals(0)
        composeRule.onAllNodesWithText("Аудирование").assertCountEquals(0)
        composeRule.onAllNodesWithText("Друзья и лента").assertCountEquals(0)
    }

    @Test
    fun `resolveArenaLeagueLabel maps cached tiers and falls back to Start offline`() {
        assertEquals("Bronze", resolveArenaLeagueLabel("BRONZE"))
        assertEquals("Silver", resolveArenaLeagueLabel("silver"))
        assertEquals("Gold", resolveArenaLeagueLabel("GOLD"))
        assertEquals("Platinum", resolveArenaLeagueLabel("PLATINUM"))
        assertEquals("Diamond", resolveArenaLeagueLabel("DIAMOND"))
        assertEquals(OFFLINE_ARENA_LEAGUE_LABEL, resolveArenaLeagueLabel(null))
        assertEquals(OFFLINE_ARENA_LEAGUE_LABEL, resolveArenaLeagueLabel("  "))
        assertEquals(OFFLINE_ARENA_LEAGUE_LABEL, resolveArenaLeagueLabel("UNKNOWN"))
    }

    @Test
    fun `CommunityArenaHubContent displays real league badge, single Leaderboards entry, and all 8 modes`() {
        var pvpClicks = 0
        var roomsClicks = 0
        var peerReviewClicks = 0
        var squadsClicks = 0
        var leaderboardsClicks = 0
        var friendsClicks = 0
        var decksClicks = 0
        var crowdsourceClicks = 0

        composeRule.setContent {
            TechEnglishTheme {
                CommunityArenaHubContent(
                    leagueLabel = "Gold",
                    stage4bEnabled = true,
                    stage4cEnabled = true,
                    onOpenLeaderboards = { leaderboardsClicks++ },
                    onOpenFriends = { friendsClicks++ },
                    onOpenCommunityDecks = { decksClicks++ },
                    onOpenSquads = { squadsClicks++ },
                    onOpenCrowdsourcePr = { crowdsourceClicks++ },
                    onOpenThematicRooms = { roomsClicks++ },
                    onOpenPvpDuel = { pvpClicks++ },
                    onOpenPeerReview = { peerReviewClicks++ }
                )
            }
        }

        composeRule.onNodeWithText("Лига: Gold").assertIsDisplayed()
        composeRule.onAllNodesWithText("Лиги · 16+").assertCountEquals(0)
        composeRule.onAllNodesWithText("16+").assertCountEquals(0)

        // All 4 competitive Bento modes visible and clickable
        composeRule.onNodeWithText("PvP 1v1 Дуэли").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Тематические комнаты").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Peer Review Arena").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Отряды (Squads)").assertIsDisplayed().performClick()

        // Single Leaderboards entry (no duplicate) + Friends, Decks, Crowdsourcing PR
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Краудсорсинг PR"))
        composeRule.onAllNodesWithText("Лидерборды").assertCountEquals(1)
        composeRule.onNodeWithText("Лидерборды").performClick()
        composeRule.onNodeWithText("Друзья и лента").performClick()
        composeRule.onNodeWithText("Колоды сообщества").performClick()
        composeRule.onNodeWithText("Краудсорсинг PR").performClick()

        assertEquals(1, pvpClicks)
        assertEquals(1, roomsClicks)
        assertEquals(1, peerReviewClicks)
        assertEquals(1, squadsClicks)
        assertEquals(1, leaderboardsClicks)
        assertEquals(1, friendsClicks)
        assertEquals(1, decksClicks)
        assertEquals(1, crowdsourceClicks)
    }

    @Test
    fun `VocabularyContent renders compact mode switcher, single filter row, words, and has no hardcoded initial D`() {
        val vocabSrc = resolveSourceFile("src/main/kotlin/com/techenglish/app/feature/vocabulary/VocabularyScreen.kt").readText()
        assertFalse(
            "VocabularyScreen.kt must not hardcode initial = \"D\" on ProfileAvatarButton",
            vocabSrc.contains("initial = \"D\"")
        )

        var academicClicked = false
        var languagesClicked = false
        val sampleState = VocabularyUiState(
            isLoading = false,
            quickFilter = VocabQuickFilter.ALL,
            categories = listOf(
                Category(id = 1, name = "Backend", icon = "code"),
                Category(id = 2, name = "Databases", icon = "storage")
            ).toImmutableList(),
            words = listOf(
                Word(
                    id = 10,
                    categoryId = 1,
                    categoryName = "Backend",
                    term = "backpressure",
                    transcription = "/ˈbækˌprɛʃər/",
                    translation = "Противодавление потока",
                    example = "Reactive streams handle backpressure.",
                    explanationRu = "Механизм защиты потребителя."
                )
            ).toImmutableList(),
            dueCount = 7
        )

        composeRule.setContent {
            TechEnglishTheme {
                VocabularyContent(
                    state = sampleState,
                    voiceStatus = TtsVoiceStatus.ReadyOffline("en-US-default"),
                    onStartFlashcards = {},
                    onOpenAcademicDictionary = { academicClicked = true },
                    onOpenLanguages = { languagesClicked = true },
                    onOpenDeckImportExport = {},
                    onOpenCommunityDecks = {},
                    onQueryChange = {},
                    onQuickFilterSelect = {},
                    onCategorySelect = {},
                    onSpeak = {},
                    onToggleFavorite = {},
                    onSaveCustomWord = { _, _, _, _, _, _, _, _ -> },
                    onDeleteCustomWord = {}
                )
            }
        }

        composeRule.onNodeWithText("Базовый").assertIsDisplayed()
        composeRule.onNodeWithText("Академический").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Языки").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("backpressure").assertIsDisplayed()

        assertTrue(academicClicked)
        assertTrue(languagesClicked)
    }
}
