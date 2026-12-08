package com.techenglish.app.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.techenglish.app.core.audio.TtsVoiceStatus
import com.techenglish.app.core.config.FeatureFlags
import com.techenglish.app.core.designsystem.TOP_STATS_TRACK_TAG
import com.techenglish.app.core.designsystem.TactileTheme4
import com.techenglish.app.core.designsystem.TechEnglishTheme
import com.techenglish.app.feature.home.HomePathContent
import com.techenglish.app.feature.home.HomePathUiState
import com.techenglish.app.feature.home.PATH_CHEAT_SHEET_BUTTON_TAG
import com.techenglish.app.feature.home.PATH_TRACK_SWITCHER_TAG
import com.techenglish.app.feature.home.TrackSwitcherItem
import com.techenglish.app.feature.home.computeSinusoidOffsetDp
import com.techenglish.app.feature.stage3.CommunityArenaHubContent
import com.techenglish.app.feature.stage3.OFFLINE_ARENA_LEAGUE_LABEL
import com.techenglish.app.feature.stage3.resolveArenaLeagueLabel
import com.techenglish.app.feature.vocabulary.ReferenceSegment
import com.techenglish.app.feature.vocabulary.ReferenceSegmentSwitcher
import com.techenglish.app.feature.vocabulary.VocabQuickFilter
import com.techenglish.app.feature.vocabulary.VocabularyContent
import com.techenglish.app.feature.vocabulary.VocabularyUiState
import com.techenglish.app.feature.vocabulary.referenceSegmentTestTag
import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.Category
import com.techenglish.domain.model.DailyQuest
import com.techenglish.domain.model.DailyQuestType
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.PathNode
import com.techenglish.domain.model.PathNodeStatus
import com.techenglish.domain.model.Word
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
import kotlin.math.abs
import kotlin.math.sin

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
    fun `computeSinusoidOffsetDp lays out nodes on pure sinusoid without Bezier curves on Canvas`() {
        val maxOffset = 64f
        for (i in 0 until 12) {
            val expected = sin(i * 0.9f) * maxOffset
            val actual = computeSinusoidOffsetDp(i, maxOffset)
            assertEquals(expected, actual, 0.001f)
            assertTrue(abs(actual) <= maxOffset + 0.001f)
        }

        val homeScreenSrc = resolveSourceFile("src/main/kotlin/com/techenglish/app/feature/home/HomePathScreen.kt").readText()
        val homeCompSrc = resolveSourceFile("src/main/kotlin/com/techenglish/app/feature/home/HomePathComponents.kt").readText()
        assertFalse("HomePathScreen must not draw Bezier curves", homeScreenSrc.contains("cubicTo"))
        assertFalse("HomePathComponents must not draw Bezier curves", homeCompSrc.contains("cubicTo"))
        assertFalse("HomePathScreen must not use Canvas path", homeScreenSrc.contains("Canvas("))
        assertFalse("HomePathComponents must not use Canvas path", homeCompSrc.contains("Canvas("))
    }

    @Test
    fun `HomePathContent renders TopStatsBar, Track Switcher, Sticky Unit Banner, Cheat Sheet, and Sinusoid nodes`() {
        val backendTrack = TrackCatalog.track(LearningTrackId.BACKEND)
        val units = backendTrack.units.mapIndexed { uIdx, unit ->
            unit.copy(
                nodes = unit.nodes.mapIndexed { nIdx, node ->
                    node.copy(
                        status = if (uIdx == 0 && nIdx == 0) PathNodeStatus.ACTIVE else PathNodeStatus.LOCKED
                    )
                }
            )
        }.toImmutableList()
        val activeNode = units.first().nodes.first()
        val trackItems = LearningTrackId.entries.map { id ->
            val def = TrackCatalog.track(id)
            TrackSwitcherItem(
                trackId = id,
                titleRu = def.titleRu,
                accentColorHex = def.accentColorHex,
                completedNodes = 2,
                totalNodes = def.allNodes.size,
                isActive = id == LearningTrackId.BACKEND
            )
        }.toImmutableList()

        val state = HomePathUiState(
            isLoading = false,
            activeTrackId = LearningTrackId.BACKEND,
            trackTitleRu = backendTrack.titleRu,
            totalXp = 420,
            streakDays = 7,
            aiCharges = 15,
            units = units,
            activeNodeId = activeNode.id,
            tracks = trackItems
        )

        var selectedTrack: LearningTrackId? = null
        var startedNode: PathNode? = null

        composeRule.setContent {
            TactileTheme4 {
                HomePathContent(
                    state = state,
                    onSelectTrack = { selectedTrack = it },
                    onStartLesson = { startedNode = it },
                    onClaimChest = {},
                    onSpeakTerm = {},
                    onOpenStatistics = {},
                    onOpenMentor = {}
                )
            }
        }

        // TopStatsBar + Sticky Unit Banner
        composeRule.onNodeWithText("Бэкенд").assertIsDisplayed()
        composeRule.onNodeWithText("МОДУЛЬ 1, РАЗДЕЛ 1").assertIsDisplayed()
        composeRule.onNodeWithText("НАЧАТЬ").assertIsDisplayed()

        // Toggle Track Switcher Sheet and pick Android & Kotlin
        composeRule.onNodeWithTag(TOP_STATS_TRACK_TAG).performClick()
        composeRule.onNodeWithTag(PATH_TRACK_SWITCHER_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Android и Kotlin").assertIsDisplayed().performClick()
        assertEquals(LearningTrackId.ANDROID_KOTLIN, selectedTrack)

        // Tap active sinusoid node -> Popover card -> Start lesson
        composeRule.onNodeWithTag("path_node_${activeNode.id}").performClick()
        composeRule.onNodeWithText("НАЧАТЬ +15 XP").assertIsDisplayed().performClick()
        assertEquals(activeNode.id, startedNode?.id)

        // Open Cheat Sheet button exists
        composeRule.onNodeWithTag(PATH_CHEAT_SHEET_BUTTON_TAG).assertIsDisplayed()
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
    fun `CommunityArenaHubContent displays Daily Quests with claim button, league badge, and all 8 modes`() {
        var claimedQuest: DailyQuestType? = null
        var pvpClicks = 0
        var roomsClicks = 0
        var peerReviewClicks = 0
        var squadsClicks = 0
        var leaderboardsClicks = 0
        var friendsClicks = 0
        var decksClicks = 0
        var crowdsourceClicks = 0

        val quests = listOf(
            DailyQuest(DailyQuestType.COMPLETE_LESSON, progress = 1, target = 1, rewardXp = 20, claimed = false),
            DailyQuest(DailyQuestType.REVIEW_10_TERMS, progress = 4, target = 10, rewardXp = 15, claimed = false),
            DailyQuest(DailyQuestType.PRACTICE_OR_ARENA, progress = 0, target = 1, rewardXp = 25, claimed = false)
        ).toImmutableList()

        composeRule.setContent {
            TactileTheme4 {
                CommunityArenaHubContent(
                    leagueLabel = "Gold",
                    dailyQuests = quests,
                    stage4bEnabled = true,
                    stage4cEnabled = true,
                    onClaimQuest = { claimedQuest = it },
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
        composeRule.onNodeWithText("Задания дня").assertIsDisplayed()
        composeRule.onNodeWithText("ЗАБРАТЬ +20 XP").assertIsDisplayed().performClick()
        assertEquals(DailyQuestType.COMPLETE_LESSON, claimedQuest)

        // All 4 competitive modes visible and clickable
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("PvP 1v1 Дуэли"))
        composeRule.onNodeWithText("PvP 1v1 Дуэли").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Тематические комнаты").assertIsDisplayed().performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Peer Review Arena"))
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
    fun `ReferenceSegmentSwitcher switches 3 segments and VocabularyContent renders search, filters, and words`() {
        var selectedSeg = 0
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
            TactileTheme4 {
                androidx.compose.foundation.layout.Column {
                    ReferenceSegmentSwitcher(
                        selectedIndex = selectedSeg,
                        onSelect = { selectedSeg = it }
                    )
                    VocabularyContent(
                        state = sampleState,
                        voiceStatus = TtsVoiceStatus.ReadyOffline("en-US-default"),
                        onStartFlashcards = {},
                        onOpenAcademicDictionary = {},
                        onOpenLanguages = {},
                        onOpenDeckImportExport = {},
                        onOpenCommunityDecks = {},
                        onQueryChange = {},
                        onQuickFilterSelect = {},
                        onCategorySelect = {},
                        onSpeak = {},
                        onToggleFavorite = {},
                        onSaveCustomWord = { _, _, _, _, _, _, _, _ -> },
                        onDeleteCustomWord = {},
                        embeddedInReferenceHub = true
                    )
                }
            }
        }

        composeRule.onNodeWithTag(referenceSegmentTestTag(ReferenceSegment.DICTIONARY)).assertIsDisplayed()
        composeRule.onNodeWithTag(referenceSegmentTestTag(ReferenceSegment.LANGUAGES)).assertIsDisplayed().performClick()
        assertEquals(ReferenceSegment.LANGUAGES.index, selectedSeg)
        composeRule.onNodeWithTag(referenceSegmentTestTag(ReferenceSegment.DOCUMENTATION)).assertIsDisplayed().performClick()
        assertEquals(ReferenceSegment.DOCUMENTATION.index, selectedSeg)
        composeRule.onNodeWithText("backpressure").assertIsDisplayed()
    }
}
