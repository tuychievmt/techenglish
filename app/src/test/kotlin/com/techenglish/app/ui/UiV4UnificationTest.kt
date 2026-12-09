package com.techenglish.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterList
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.TactileActionTone
import com.techenglish.app.core.designsystem.TactileContract
import com.techenglish.app.core.designsystem.TactileDarkPalette
import com.techenglish.app.core.designsystem.TactileDraculaPalette
import com.techenglish.app.core.designsystem.TactileGitHubDarkPalette
import com.techenglish.app.core.designsystem.TactileGruvboxPalette
import com.techenglish.app.core.designsystem.TactileIconButton
import com.techenglish.app.core.designsystem.TactileLightPalette
import com.techenglish.app.core.designsystem.TactileNordPalette
import com.techenglish.app.core.designsystem.TactileOutlineButton
import com.techenglish.app.core.designsystem.TactileSpeakButton
import com.techenglish.app.core.designsystem.TactileTokyoNightPalette
import com.techenglish.app.core.designsystem.colors
import com.techenglish.app.core.designsystem.tactileContrastRatio
import java.io.File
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

    // ---- Flat Tactile 4.0 strict design contract ----

    private val allPalettes = listOf(
        "Dark" to TactileDarkPalette, "Light" to TactileLightPalette,
        "TokyoNight" to TactileTokyoNightPalette, "Dracula" to TactileDraculaPalette,
        "GitHubDark" to TactileGitHubDarkPalette, "Nord" to TactileNordPalette, "Gruvbox" to TactileGruvboxPalette
    )

    @Test
    fun `contract tokens are 16dp corners, 1_5dp border, 4dp lip and 48dp touch targets`() {
        assertEquals(16.dp, TactileContract.CornerRadius)
        assertEquals(1.5.dp, TactileContract.BorderWidth)
        assertEquals(4.dp, TactileContract.LipDepth)
        assertEquals(12.dp, TactileContract.IconButtonRadius)
        assertEquals(40.dp, TactileContract.IconButtonVisualSize)
        assertEquals(48.dp, TactileContract.MinTouchTarget)
    }

    @Test
    fun `text on every coloured action tone keeps at least 4_5 to 1 contrast in all themes`() {
        allPalettes.forEach { (name, palette) ->
            TactileActionTone.entries.forEach { tone ->
                val c = tone.colors(palette)
                val ratio = tactileContrastRatio(c.content, c.container)
                assertTrue("$name/$tone on-colour contrast $ratio < 4.5", ratio >= TactileContract.MinTextContrast)
            }
            // Segmented control (7Д / 30Д / 365Д): active label vs active background.
            val activeBg = if (palette.isDark) palette.selectedTileSurface else palette.surfaceCard
            val activeFg = if (palette.isDark) palette.accentBlue else palette.textPrimary
            assertTrue("$name segmented active contrast", tactileContrastRatio(activeFg, activeBg) >= 4.5)
            assertTrue("$name segmented idle contrast", tactileContrastRatio(palette.textSecondary, palette.bgCanvas) >= 4.5)
            // Compact AI badge text (purple) must stay readable on the neutral card.
            assertTrue("$name AI badge contrast", tactileContrastRatio(palette.accentPurple, palette.surfaceCard) >= 4.5)
        }
    }

    @Test
    fun `Chunky3DButton keeps original text in semantics and icon or outline buttons meet 48dp touch target`() {
        var clicks = 0
        composeRule.setContent {
            TechEnglishTheme(themeMode = ThemeMode.LIGHT) {
                Column {
                    Chunky3DButton(text = "Далее", onClick = { clicks++ })
                    Chunky3DButton(text = "Удалить", onClick = {}, tone = TactileActionTone.Danger)
                    TactileOutlineButton(text = "SM-2 · 3", onClick = { clicks++ })
                    TactileIconButton(icon = Icons.Rounded.FilterList, contentDescription = "Фильтры", onClick = { clicks++ })
                    TactileSpeakButton(onClick = { clicks++ })
                }
            }
        }
        // Visual label is upper-cased, but tests / TalkBack still see the authored text.
        composeRule.onNodeWithText("Далее").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Далее").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("SM-2 · 3").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithContentDescription("Фильтры")
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithContentDescription("Озвучить")
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(4, clicks)
    }

    private fun uiSources(): List<File> {
        val root = listOf(File("src/main/kotlin/com/techenglish/app"), File("app/src/main/kotlin/com/techenglish/app"))
            .first { it.exists() }
        return listOf("feature", "core/designsystem").flatMap { dir ->
            File(root, dir).walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        }
    }

    @Test
    fun `source scan - no 2dp borders, capsule shapes or terminal search prompts remain`() {
        val offenders = mutableListOf<String>()
        uiSources().forEach { f ->
            val text = f.readText()
            listOf(".border(2.dp", "BorderStroke(2.dp", "RoundedCornerShape(50)", "\">_", "\"> \"").forEach { bad ->
                if (bad in text) offenders += "${f.name}: $bad"
            }
        }
        assertTrue("Contract violations: $offenders", offenders.isEmpty())
    }

    @Test
    fun `source scan - TTS uses only TactileSpeakButton and top bars only TactileIconButton`() {
        val offenders = mutableListOf<String>()
        val rawIconButton = Regex("""(?<![A-Za-z])IconButton\(""")
        uiSources().forEach { f ->
            val text = f.readText()
            // VolumeUp may only be drawn by the contract speak button.
            if (f.name != "TactileContract4.kt" && Regex("""imageVector = Icons\.[\w.]*VolumeUp|Icon\(\s*Icons\.[\w.]*VolumeUp""").containsMatchIn(text)) {
                offenders += "${f.name}: raw VolumeUp icon"
            }
            var idx = text.indexOf("TactileTopBar(")
            while (idx >= 0) {
                val window = text.substring(idx, minOf(text.length, idx + 1800)).substringBefore(") { padding")
                if (rawIconButton.containsMatchIn(window)) offenders += "${f.name}: raw IconButton in TactileTopBar"
                idx = text.indexOf("TactileTopBar(", idx + 1)
            }
        }
        assertTrue("Contract violations: $offenders", offenders.isEmpty())
    }

    @Test
    fun `source scan - Chunky3DButton and TactileCard accept tones, not free colours`() {
        val offenders = mutableListOf<String>()
        uiSources().forEach { f ->
            val text = f.readText()
            Regex("""(Chunky3DButton|TactileCard)\(([^()]|\([^()]*\))*?(containerColor|borderColor|lipColor)\s*=""")
                .findAll(text).forEach { offenders += "${f.name}: ${it.groupValues[1]} ${it.groupValues[3]}" }
        }
        assertTrue("Contract violations: $offenders", offenders.isEmpty())
    }
}
