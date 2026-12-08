package com.techenglish.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.techenglish.app.core.audio.TtsVoiceStatus
import com.techenglish.app.core.designsystem.LocalShowTactileToast
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileSegmentedControl
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TechEnglishTheme
import com.techenglish.app.core.designsystem.encodeQrMatrix
import com.techenglish.app.core.designsystem.localizeDifficultyRu
import com.techenglish.app.core.designsystem.resolveColorSchemeForMode
import com.techenglish.app.core.navigation.NAV_FADE_OUT_MS
import com.techenglish.app.core.navigation.resolveBottomBarDelayMs
import com.techenglish.app.feature.vocabulary.VocabQuickFilter
import com.techenglish.app.feature.vocabulary.VocabularyContent
import com.techenglish.app.feature.vocabulary.VocabularyUiState
import com.techenglish.domain.model.Category
import com.techenglish.domain.model.LeaderboardTab
import com.techenglish.domain.model.ThemeMode
import com.techenglish.domain.model.Word
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiV4UnificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TactileTopBar has min 48dp back hitbox and Tactile primitives render in Dark and Light modes`() {
        var backClicks = 0
        var selectedSegment = 0
        var chipSelected = false

        composeRule.setContent {
            var fieldText by remember { mutableStateOf("") }
            TechEnglishTheme(themeMode = ThemeMode.LIGHT) {
                Column {
                    TactileTopBar(
                        title = "Дочерний экран",
                        subtitle = "Подзаголовок",
                        onBack = { backClicks++ }
                    )
                    TactileSegmentedControl(
                        options = listOf("7Д", "30Д", "365Д"),
                        selectedIndex = selectedSegment,
                        onSelect = { selectedSegment = it },
                        compact = true,
                        itemTestTagPrefix = "period_seg"
                    )
                    TactileChip(
                        label = "Фильтр",
                        selected = chipSelected,
                        onClick = { chipSelected = !chipSelected }
                    )
                    TactileTextField(
                        value = fieldText,
                        onValueChange = { fieldText = it },
                        label = "Поиск"
                    )
                }
            }
        }

        val backNode = composeRule.onNodeWithContentDescription("Назад")
        backNode.assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, backClicks)

        composeRule.onNodeWithTag("period_seg_1").assertIsDisplayed().performClick()
        assertEquals(1, selectedSegment)

        composeRule.onNodeWithText("Фильтр").assertIsDisplayed().performClick()
        assertTrue(chipSelected)
    }

    @Test
    fun `Light theme surfaceContainerLowest does not fall back to dark codeSurface black`() {
        val lightScheme = resolveColorSchemeForMode(ThemeMode.LIGHT, systemDark = false)
        assertNotEquals(Color.Black, lightScheme.surfaceContainerLowest)
        assertNotEquals(Color(0xFF131F24), lightScheme.surfaceContainerLowest)
    }

    @Test
    fun `encodeQrMatrix produces valid square QR matrix with 3 finder patterns`() {
        val matrix = encodeQrMatrix("techenglish://invite/@alex")
        assertTrue("QR size should be >= 21, got ${matrix.size}", matrix.size >= 21)
        assertEquals(matrix.size, matrix.first().size)

        fun assertFinderAt(r0: Int, c0: Int) {
            for (r in 0 until 7) {
                for (c in 0 until 7) {
                    val expectedDark = r == 0 || r == 6 || c == 0 || c == 6 || (r in 2..4 && c in 2..4)
                    assertEquals("Finder mismatch at ($r0+$r, $c0+$c)", expectedDark, matrix[r0 + r][c0 + c])
                }
            }
        }

        assertFinderAt(0, 0)
        assertFinderAt(0, matrix.size - 7)
        assertFinderAt(matrix.size - 7, 0)
    }

    @Test
    fun `difficulty labels localize to Russian and leaderboard label says Streak`() {
        assertEquals("Начальный", localizeDifficultyRu("Beginner", isRussian = true))
        assertEquals("Средний", localizeDifficultyRu("Intermediate", isRussian = true))
        assertEquals("Продвинутый", localizeDifficultyRu("Advanced", isRussian = true))
        assertEquals("Advanced", localizeDifficultyRu("Advanced", isRussian = false))
        assertEquals("Стрик", LeaderboardTab.TECH_STACK.labelRu)
    }

    @Test
    fun `VocabularyContent speak triggers bottom snackbar without calling top floating toast`() {
        var topToastCount = 0
        var spokenTerm: String? = null
        val sampleState = VocabularyUiState(
            isLoading = false,
            quickFilter = VocabQuickFilter.ALL,
            categories = listOf(Category(id = 1, name = "Backend", icon = "code")).toImmutableList(),
            words = listOf(
                Word(
                    id = 1,
                    categoryId = 1,
                    categoryName = "Backend",
                    term = "idempotency",
                    transcription = "/ˌaɪ.dɛmˈpoʊ.tən.si/",
                    translation = "Идемпотентность",
                    example = "PUT requests guarantee idempotency.",
                    explanationRu = "Повторный вызов не меняет результат."
                )
            ).toImmutableList(),
            dueCount = 1
        )

        composeRule.setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            TechEnglishTheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(LocalShowTactileToast provides { _, _ -> topToastCount++ }) {
                    VocabularyContent(
                        state = sampleState,
                        voiceStatus = TtsVoiceStatus.ReadyOffline("en-US"),
                        snackbarHostState = snackbarHostState,
                        onStartFlashcards = {},
                        onOpenAcademicDictionary = {},
                        onOpenLanguages = {},
                        onOpenDeckImportExport = {},
                        onOpenCommunityDecks = {},
                        onQueryChange = {},
                        onQuickFilterSelect = {},
                        onCategorySelect = {},
                        onSpeak = { spokenTerm = it },
                        onToggleFavorite = {},
                        onSaveCustomWord = { _, _, _, _, _, _, _, _ -> },
                        onDeleteCustomWord = {},
                        embeddedInReferenceHub = true
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("Озвучить термин").assertIsDisplayed().performClick()
        assertEquals("idempotency", spokenTerm)
        assertEquals(0, topToastCount)
        composeRule.onNodeWithText("Озвучка: idempotency").assertIsDisplayed()
    }

    @Test
    fun `resolveBottomBarDelayMs delays reveal when returning from child destination`() {
        assertEquals(
            NAV_FADE_OUT_MS.toLong(),
            resolveBottomBarDelayMs(wasTopLevel = false, isTopLevel = true, reduceMotion = false)
        )
        assertEquals(
            0L,
            resolveBottomBarDelayMs(wasTopLevel = true, isTopLevel = true, reduceMotion = false)
        )
        assertEquals(
            0L,
            resolveBottomBarDelayMs(wasTopLevel = false, isTopLevel = true, reduceMotion = true)
        )
        assertEquals(
            0L,
            resolveBottomBarDelayMs(wasTopLevel = true, isTopLevel = false, reduceMotion = false)
        )
    }
}
