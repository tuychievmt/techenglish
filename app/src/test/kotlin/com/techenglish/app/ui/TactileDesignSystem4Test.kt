package com.techenglish.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.LESSON_COMBO_BADGE_TAG
import com.techenglish.app.core.designsystem.LESSON_PROGRESS_CLOSE_TAG
import com.techenglish.app.core.designsystem.LessonProgressBar
import com.techenglish.app.core.designsystem.LocalTactilePalette
import com.techenglish.app.core.designsystem.MascotMood
import com.techenglish.app.core.designsystem.TOP_STATS_AI_TAG
import com.techenglish.app.core.designsystem.TOP_STATS_STREAK_TAG
import com.techenglish.app.core.designsystem.TOP_STATS_TRACK_TAG
import com.techenglish.app.core.designsystem.TOP_STATS_XP_TAG
import com.techenglish.app.core.designsystem.TactileDarkPalette
import com.techenglish.app.core.designsystem.TactileDarkTokens
import com.techenglish.app.core.designsystem.TactileOptionTile
import com.techenglish.app.core.designsystem.TactileOptionTileState
import com.techenglish.app.core.designsystem.TactilePalette
import com.techenglish.app.core.designsystem.TactileTheme4
import com.techenglish.app.core.designsystem.TechBottomBar
import com.techenglish.app.core.designsystem.TechMascotBadge
import com.techenglish.app.core.designsystem.TopStatsBar
import com.techenglish.app.core.designsystem.WordBankPill
import com.techenglish.app.core.designsystem.calculateContrastRatio
import com.techenglish.app.core.designsystem.defaultTechBottomBarItems
import com.techenglish.app.core.designsystem.resolveTactilePalette
import com.techenglish.app.core.designsystem.techBottomBarItemTestTag
import com.techenglish.domain.model.ThemeMode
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
class TactileDesignSystem4Test {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TactileDarkTokens match exact TechEnglish 4_0_0 spec hex values and all 7 themes are opaque`() {
        assertEquals(Color(0xFF131F24), TactileDarkTokens.BgCanvas)
        assertEquals(Color(0xFF1F2F37), TactileDarkTokens.SurfaceCard)
        assertEquals(Color(0xFF37464F), TactileDarkTokens.BorderSubtle)
        assertEquals(Color(0xFFFFFFFF), TactileDarkTokens.TextPrimary)
        assertEquals(Color(0xFFAFAFAF), TactileDarkTokens.TextSecondary)
        assertEquals(Color(0xFF58CC02), TactileDarkTokens.PrimaryGreen)
        assertEquals(Color(0xFF46A302), TactileDarkTokens.PrimaryGreenLip)
        assertEquals(Color(0xFF1CB0F6), TactileDarkTokens.AccentBlue)
        assertEquals(Color(0xFF1899D6), TactileDarkTokens.AccentBlueLip)
        assertEquals(Color(0xFFCE82FF), TactileDarkTokens.AccentPurple)
        assertEquals(Color(0xFFA560E8), TactileDarkTokens.AccentPurpleLip)
        assertEquals(Color(0xFFFFC800), TactileDarkTokens.AccentGold)
        assertEquals(Color(0xFFE5A000), TactileDarkTokens.AccentGoldLip)
        assertEquals(Color(0xFFFF4B4B), TactileDarkTokens.DangerRed)
        assertEquals(Color(0xFFEA2B2B), TactileDarkTokens.DangerRedLip)

        val allModes = listOf(
            ThemeMode.DARK to true,
            ThemeMode.LIGHT to false,
            ThemeMode.TOKYO_NIGHT to true,
            ThemeMode.DRACULA to true,
            ThemeMode.GITHUB_DARK to true,
            ThemeMode.NORD to true,
            ThemeMode.GRUVBOX to true,
            ThemeMode.SYSTEM to true,
            ThemeMode.SYSTEM to false
        )
        for ((mode, sysDark) in allModes) {
            val p = resolveTactilePalette(mode, sysDark)
            assertEquals("${mode.name} bgCanvas must be opaque", 1f, p.bgCanvas.alpha, 0.001f)
            assertEquals("${mode.name} surfaceCard must be opaque", 1f, p.surfaceCard.alpha, 0.001f)
            assertEquals("${mode.name} borderSubtle must be opaque", 1f, p.borderSubtle.alpha, 0.001f)
            assertTrue(
                "${mode.name} primary text contrast on bgCanvas >= 4.5",
                calculateContrastRatio(p.textPrimary, p.bgCanvas) >= 4.5
            )
            assertTrue(
                "${mode.name} primary text contrast on surfaceCard >= 4.5",
                calculateContrastRatio(p.textPrimary, p.surfaceCard) >= 4.5
            )
            assertTrue(
                "${mode.name} secondary text contrast on surfaceCard >= 4.5",
                calculateContrastRatio(p.textSecondary, p.surfaceCard) >= 4.5
            )
        }
    }

    @Test
    fun `TactileTheme4 defaults to TactileDarkPalette and switches IDE presets via CompositionLocal`() {
        var defaultPalette: TactilePalette? = null
        var draculaPalette: TactilePalette? = null
        var lightPalette: TactilePalette? = null

        composeRule.setContent {
            TactileTheme4 {
                defaultPalette = LocalTactilePalette.current
            }
            TactileTheme4(themeMode = ThemeMode.DRACULA) {
                draculaPalette = LocalTactilePalette.current
            }
            TactileTheme4(themeMode = ThemeMode.LIGHT) {
                lightPalette = LocalTactilePalette.current
            }
        }
        composeRule.waitForIdle()

        assertEquals(TactileDarkPalette, defaultPalette)
        assertEquals(Color(0xFF1A1B26), draculaPalette?.bgCanvas)
        assertEquals(false, lightPalette?.isDark)
    }

    @Test
    fun `v4 designsystem files contain no blur, shadow, or radialGradient glows`() {
        val dsDir = listOf(
            File("src/main/kotlin/com/techenglish/app/core/designsystem"),
            File("app/src/main/kotlin/com/techenglish/app/core/designsystem")
        ).first { it.isDirectory }

        val checkedFiles = listOf(
            "TactileTheme4.kt",
            "TactileComponents4.kt",
            "TactileSurface4.kt",
            "TactileLessonControls4.kt",
            "TechBars4.kt",
            "TechMascotBadge4.kt"
        )
        assertFalse("LiquidGlassComponents.kt must be deleted in Phase 5", File(dsDir, "LiquidGlassComponents.kt").exists())
        val navTerminalSrc = File(dsDir, "TechNavigationAndTerminal.kt").readText()
        assertFalse("FloatingCapsuleNavDock must be deleted in Phase 5", navTerminalSrc.contains("FloatingCapsuleNavDock"))
        for (name in checkedFiles) {
            val text = File(dsDir, name).readText()
            assertFalse("$name must not use Modifier.blur", text.contains(".blur("))
            assertFalse("$name must not use radialGradient", text.contains("radialGradient("))
            assertFalse("$name must not use .shadow(", text.contains(".shadow("))
        }
    }

    @Test
    fun `Chunky3DButton enforces 48dp hitbox, triggers click when enabled, and blocks when disabled`() {
        var enabledClicks = 0
        var disabledClicks = 0

        composeRule.setContent {
            TactileTheme4 {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Chunky3DButton(
                        text = "ПРОВЕРИТЬ",
                        onClick = { enabledClicks++ },
                        modifier = Modifier.fillMaxWidth().testTag("btn_enabled")
                    )
                    Chunky3DButton(
                        text = "ДАЛЬШЕ",
                        onClick = { disabledClicks++ },
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().testTag("btn_disabled")
                    )
                }
            }
        }

        composeRule.onNodeWithTag("btn_enabled")
            .assertIsDisplayed()
            .assertIsEnabled()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeRule.onNodeWithTag("btn_disabled")
            .assertIsDisplayed()
            .assertIsNotEnabled()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, enabledClicks)
        assertEquals(0, disabledClicks)
    }

    @Test
    fun `TactileOptionTile renders all 4 states with 48dp hitbox and handles click`() {
        var clicks = 0

        composeRule.setContent {
            TactileTheme4 {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TactileOptionTile(
                        text = "Idempotency",
                        indexLabel = "1",
                        state = TactileOptionTileState.Default,
                        onClick = { clicks++ },
                        modifier = Modifier.testTag("tile_default")
                    )
                    TactileOptionTile(
                        text = "Backpressure",
                        indexLabel = "2",
                        state = TactileOptionTileState.Selected,
                        onClick = { clicks++ },
                        modifier = Modifier.testTag("tile_selected")
                    )
                    TactileOptionTile(
                        text = "Circuit Breaker",
                        indexLabel = "3",
                        state = TactileOptionTileState.Correct,
                        onClick = {},
                        modifier = Modifier.testTag("tile_correct")
                    )
                    TactileOptionTile(
                        text = "Race Condition",
                        indexLabel = "4",
                        state = TactileOptionTileState.Wrong,
                        onClick = {},
                        modifier = Modifier.testTag("tile_wrong")
                    )
                }
            }
        }

        for (tag in listOf("tile_default", "tile_selected", "tile_correct", "tile_wrong")) {
            composeRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
        composeRule.onNodeWithContentDescription("Верно").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ошибка").assertIsDisplayed()

        composeRule.onNodeWithTag("tile_default").performClick()
        composeRule.onNodeWithTag("tile_selected").performClick()
        assertEquals(2, clicks)
    }

    @Test
    fun `WordBankPill preserves exact size when placed as placeholder`() {
        var activeSize = IntSize.Zero
        var placedSize = IntSize.Zero
        var activeClicks = 0

        composeRule.setContent {
            TactileTheme4 {
                Row {
                    WordBankPill(
                        text = "suspend",
                        isCodeToken = true,
                        isPlaced = false,
                        onClick = { activeClicks++ },
                        modifier = Modifier
                            .testTag("pill_active")
                            .onSizeChanged { activeSize = it }
                    )
                    WordBankPill(
                        text = "suspend",
                        isCodeToken = true,
                        isPlaced = true,
                        onClick = {},
                        modifier = Modifier
                            .testTag("pill_placed")
                            .onSizeChanged { placedSize = it }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("pill_active")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, activeClicks)
        assertTrue("Active pill must have positive size", activeSize.width > 0 && activeSize.height > 0)
        assertEquals("Placed placeholder must match active width", activeSize.width, placedSize.width)
        assertEquals("Placed placeholder must match active height", activeSize.height, placedSize.height)
    }

    @Test
    fun `LessonProgressBar shows close button at least 48dp and combo badge only when streak at least 3`() {
        var closed = 0

        composeRule.setContent {
            TactileTheme4 {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LessonProgressBar(progress = 0.4f, streak = 2, onClose = { closed++ })
                    LessonProgressBar(progress = 0.8f, streak = 5, onClose = {})
                }
            }
        }

        composeRule.onAllNodesWithTag(LESSON_PROGRESS_CLOSE_TAG)[0]
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, closed)
        composeRule.onAllNodesWithTag(LESSON_COMBO_BADGE_TAG).assertCountEquals(1)
        composeRule.onNodeWithText("5 ПОДРЯД").assertIsDisplayed()
    }

    @Test
    fun `TopStatsBar displays clickable track, XP, streak, and AI charges with at least 48dp hitboxes`() {
        var trackClicks = 0
        var xpClicks = 0
        var streakClicks = 0
        var aiClicks = 0

        composeRule.setContent {
            TactileTheme4 {
                TopStatsBar(
                    trackTitle = "Backend",
                    xp = 420,
                    streakDays = 7,
                    aiCharges = 5,
                    onTrackClick = { trackClicks++ },
                    onXpClick = { xpClicks++ },
                    onStreakClick = { streakClicks++ },
                    onAiChargesClick = { aiClicks++ }
                )
            }
        }

        for (tag in listOf(TOP_STATS_TRACK_TAG, TOP_STATS_XP_TAG, TOP_STATS_STREAK_TAG, TOP_STATS_AI_TAG)) {
            composeRule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
                .performClick()
        }

        assertEquals(1, trackClicks)
        assertEquals(1, xpClicks)
        assertEquals(1, streakClicks)
        assertEquals(1, aiClicks)
    }

    @Test
    fun `TechBottomBar renders all 5 equal tabs with at least 48dp hitboxes and selects routes`() {
        val items = defaultTechBottomBarItems()
        assertEquals(5, items.size)
        val clickedRoutes = mutableListOf<String>()

        composeRule.setContent {
            TactileTheme4 {
                TechBottomBar(
                    items = items,
                    selectedRoute = "path",
                    onSelect = { clickedRoutes += it.route }
                )
            }
        }

        composeRule.onNodeWithTag(techBottomBarItemTestTag("path")).assertIsSelected()

        val expectedLabels = listOf("Путь", "Справочник", "Арена", "Ментор", "Профиль")
        expectedLabels.forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }

        items.forEach { item ->
            composeRule.onNodeWithTag(techBottomBarItemTestTag(item.route))
                .assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
                .performClick()
        }

        assertEquals(listOf("path", "reference", "arena", "mentor", "profile"), clickedRoutes)
    }

    @Test
    fun `TechMascotBadge renders all 4 vector moods cleanly`() {
        composeRule.setContent {
            TactileTheme4 {
                Row {
                    MascotMood.entries.forEach { mood ->
                        TechMascotBadge(mood = mood)
                    }
                }
            }
        }
        composeRule.waitForIdle()
        MascotMood.entries.forEach { mood ->
            composeRule.onNodeWithContentDescription("TechEnglish mascot (${mood.name})")
                .assertIsDisplayed()
        }
    }
}
