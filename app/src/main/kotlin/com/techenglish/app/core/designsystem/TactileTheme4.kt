package com.techenglish.app.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.techenglish.domain.model.ThemeMode

/**
 * Exact Flat Tactile Dark visual tokens defined in docs/TECHENGLISH_4_0_SPEC.md.
 * All surfaces are strictly opaque matte with 2.dp crisp borders and 3D bottom lips.
 */
object TactileDarkTokens {
    val BgCanvas = Color(0xFF131F24)
    val SurfaceCard = Color(0xFF1F2F37)
    val SurfaceElevated = Color(0xFF263842)
    val BorderSubtle = Color(0xFF37464F)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFAFAFAF)

    val PrimaryGreen = Color(0xFF58CC02)
    val PrimaryGreenLip = Color(0xFF46A302)
    val OnPrimaryGreen = Color(0xFF0A1A00)

    val AccentBlue = Color(0xFF1CB0F6)
    val AccentBlueLip = Color(0xFF1899D6)
    val OnAccentBlue = Color(0xFF031A26)
    val AccentBlueTint = Color(0x1F1CB0F6) // rgba(28, 176, 246, 0.12)

    val AccentPurple = Color(0xFFCE82FF)
    val AccentPurpleLip = Color(0xFFA560E8)
    val OnAccentPurple = Color(0xFF1E0830)

    val AccentGold = Color(0xFFFFC800)
    val AccentGoldLip = Color(0xFFE5A000)
    val OnAccentGold = Color(0xFF261C00)

    val DangerRed = Color(0xFFFF4B4B)
    val DangerRedLip = Color(0xFFEA2B2B)
    val OnDangerRed = Color(0xFF240505)

    val DisabledSurface = Color(0xFF37464F)
    val DisabledLip = Color(0xFF26333B)
    val DisabledText = Color(0xFF7B8C96)

    val CodeSurface = Color(0xFF0D161A)
    val SelectedTileSurface = Color(0xFF162C38)
    val CorrectTileSurface = Color(0xFF18301B)
    val WrongTileSurface = Color(0xFF361D22)
}

@Immutable
data class TactilePalette(
    val bgCanvas: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val primaryGreen: Color,
    val primaryGreenLip: Color,
    val onPrimaryGreen: Color,
    val accentBlue: Color,
    val accentBlueLip: Color,
    val onAccentBlue: Color,
    val accentBlueTint: Color,
    val accentPurple: Color,
    val accentPurpleLip: Color,
    val onAccentPurple: Color,
    val accentGold: Color,
    val accentGoldLip: Color,
    val onAccentGold: Color,
    val dangerRed: Color,
    val dangerRedLip: Color,
    val onDangerRed: Color,
    val disabledSurface: Color,
    val disabledLip: Color,
    val disabledText: Color,
    val codeSurface: Color,
    val selectedTileSurface: Color,
    val correctTileSurface: Color,
    val wrongTileSurface: Color,
    val isDark: Boolean,
    /** Amber «warning» accent, e.g. the SM-2 «Сложно» rating; same hue in every theme. */
    val warningOrange: Color = Color(0xFFFF9600),
    val warningOrangeLip: Color = Color(0xFFD97E00),
    val onWarningOrange: Color = Color(0xFF261400)
)

val TactileDarkPalette = TactilePalette(
    bgCanvas = TactileDarkTokens.BgCanvas,
    surfaceCard = TactileDarkTokens.SurfaceCard,
    surfaceElevated = TactileDarkTokens.SurfaceElevated,
    borderSubtle = TactileDarkTokens.BorderSubtle,
    textPrimary = TactileDarkTokens.TextPrimary,
    textSecondary = TactileDarkTokens.TextSecondary,
    primaryGreen = TactileDarkTokens.PrimaryGreen,
    primaryGreenLip = TactileDarkTokens.PrimaryGreenLip,
    onPrimaryGreen = TactileDarkTokens.OnPrimaryGreen,
    accentBlue = TactileDarkTokens.AccentBlue,
    accentBlueLip = TactileDarkTokens.AccentBlueLip,
    onAccentBlue = TactileDarkTokens.OnAccentBlue,
    accentBlueTint = TactileDarkTokens.AccentBlueTint,
    accentPurple = TactileDarkTokens.AccentPurple,
    accentPurpleLip = TactileDarkTokens.AccentPurpleLip,
    onAccentPurple = TactileDarkTokens.OnAccentPurple,
    accentGold = TactileDarkTokens.AccentGold,
    accentGoldLip = TactileDarkTokens.AccentGoldLip,
    onAccentGold = TactileDarkTokens.OnAccentGold,
    dangerRed = TactileDarkTokens.DangerRed,
    dangerRedLip = TactileDarkTokens.DangerRedLip,
    onDangerRed = TactileDarkTokens.OnDangerRed,
    disabledSurface = TactileDarkTokens.DisabledSurface,
    disabledLip = TactileDarkTokens.DisabledLip,
    disabledText = TactileDarkTokens.DisabledText,
    codeSurface = TactileDarkTokens.CodeSurface,
    selectedTileSurface = TactileDarkTokens.SelectedTileSurface,
    correctTileSurface = TactileDarkTokens.CorrectTileSurface,
    wrongTileSurface = TactileDarkTokens.WrongTileSurface,
    isDark = true
)

val TactileLightPalette = TactilePalette(
    bgCanvas = Color(0xFFF4F7F9),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE9EFF4),
    borderSubtle = Color(0xFFD5DFE6),
    textPrimary = Color(0xFF131F24),
    textSecondary = Color(0xFF52636D),
    primaryGreen = Color(0xFF58CC02),
    primaryGreenLip = Color(0xFF46A302),
    onPrimaryGreen = Color(0xFF0A1A00),
    accentBlue = Color(0xFF1CB0F6),
    accentBlueLip = Color(0xFF1899D6),
    onAccentBlue = Color(0xFF031A26),
    accentBlueTint = Color(0x1F1CB0F6),
    // Darker than the dark-theme purple so the «AI-заряды» badge text keeps >= 4.5:1 on light surfaces.
    accentPurple = Color(0xFF8B3FD9),
    accentPurpleLip = Color(0xFF6E2BB5),
    onAccentPurple = Color(0xFFFFFFFF),
    accentGold = Color(0xFFFFC800),
    accentGoldLip = Color(0xFFE5A000),
    onAccentGold = Color(0xFF261C00),
    dangerRed = Color(0xFFFF4B4B),
    dangerRedLip = Color(0xFFEA2B2B),
    onDangerRed = Color(0xFF240505),
    disabledSurface = Color(0xFFE2E8EC),
    disabledLip = Color(0xFFCBD5DC),
    disabledText = Color(0xFF8C9CA6),
    codeSurface = Color(0xFF131F24),
    selectedTileSurface = Color(0xFFE4F6FE),
    correctTileSurface = Color(0xFFE6F8D8),
    wrongTileSurface = Color(0xFFFFE5E5),
    isDark = false
)

val TactileTokyoNightPalette = TactileDarkPalette.copy(
    bgCanvas = Color(0xFF111522),
    surfaceCard = Color(0xFF1A2033),
    surfaceElevated = Color(0xFF222940),
    borderSubtle = Color(0xFF323C59),
    textPrimary = Color(0xFFEEF2FF),
    textSecondary = Color(0xFFA9B1D6),
    accentBlue = Color(0xFF7AA2F7),
    accentBlueLip = Color(0xFF567ED6),
    accentBlueTint = Color(0x1F7AA2F7),
    accentPurple = Color(0xFFBB9AF7),
    accentPurpleLip = Color(0xFF9672D8),
    codeSurface = Color(0xFF0A0D16)
)

val TactileDraculaPalette = TactileDarkPalette.copy(
    bgCanvas = Color(0xFF1A1B26),
    surfaceCard = Color(0xFF282A36),
    surfaceElevated = Color(0xFF343746),
    borderSubtle = Color(0xFF4B506B),
    textPrimary = Color(0xFFF8F8F2),
    textSecondary = Color(0xFFC8CEE8),
    primaryGreen = Color(0xFF50FA7B),
    primaryGreenLip = Color(0xFF2ED45A),
    accentBlue = Color(0xFF8BE9FD),
    accentBlueLip = Color(0xFF5AC7DF),
    accentBlueTint = Color(0x1F8BE9FD),
    accentPurple = Color(0xFFBD93F9),
    accentPurpleLip = Color(0xFF986BD9),
    codeSurface = Color(0xFF14151E)
)

val TactileGitHubDarkPalette = TactileDarkPalette.copy(
    bgCanvas = Color(0xFF0D1117),
    surfaceCard = Color(0xFF161B22),
    surfaceElevated = Color(0xFF21262D),
    borderSubtle = Color(0xFF30363D),
    textPrimary = Color(0xFFE6EDF3),
    textSecondary = Color(0xFF9EA7B3),
    primaryGreen = Color(0xFF56D364),
    primaryGreenLip = Color(0xFF36AE44),
    accentBlue = Color(0xFF58A6FF),
    accentBlueLip = Color(0xFF3282DE),
    accentBlueTint = Color(0x1F58A6FF),
    codeSurface = Color(0xFF090C10)
)

val TactileNordPalette = TactileDarkPalette.copy(
    bgCanvas = Color(0xFF242933),
    surfaceCard = Color(0xFF2E3440),
    surfaceElevated = Color(0xFF3B4252),
    borderSubtle = Color(0xFF4C566A),
    textPrimary = Color(0xFFECEFF4),
    textSecondary = Color(0xFFC4CCD9),
    primaryGreen = Color(0xFFA3BE8C),
    primaryGreenLip = Color(0xFF809E68),
    accentBlue = Color(0xFF88C0D0),
    accentBlueLip = Color(0xFF629DAE),
    accentBlueTint = Color(0x1F88C0D0),
    codeSurface = Color(0xFF1E222B)
)

val TactileGruvboxPalette = TactileDarkPalette.copy(
    bgCanvas = Color(0xFF1D2021),
    surfaceCard = Color(0xFF282828),
    surfaceElevated = Color(0xFF3C3836),
    borderSubtle = Color(0xFF504945),
    textPrimary = Color(0xFFEBDBB2),
    textSecondary = Color(0xFFBDAE93),
    primaryGreen = Color(0xFFB8BB26),
    primaryGreenLip = Color(0xFF949715),
    accentBlue = Color(0xFF83A598),
    accentBlueLip = Color(0xFF608376),
    accentBlueTint = Color(0x1F83A598),
    accentGold = Color(0xFFFABD2F),
    accentGoldLip = Color(0xFFD79921),
    codeSurface = Color(0xFF161819)
)

fun resolveTactilePalette(
    themeMode: ThemeMode,
    systemDark: Boolean = true
): TactilePalette = when (themeMode) {
    ThemeMode.DARK -> TactileDarkPalette
    ThemeMode.LIGHT -> TactileLightPalette
    ThemeMode.TOKYO_NIGHT -> TactileTokyoNightPalette
    ThemeMode.DRACULA -> TactileDraculaPalette
    ThemeMode.GITHUB_DARK -> TactileGitHubDarkPalette
    ThemeMode.NORD -> TactileNordPalette
    ThemeMode.GRUVBOX -> TactileGruvboxPalette
    ThemeMode.SYSTEM -> if (systemDark) TactileDarkPalette else TactileLightPalette
}

val LocalTactilePalette = staticCompositionLocalOf { TactileDarkPalette }

object TactileTheme {
    val palette: TactilePalette
        @Composable
        @ReadOnlyComposable
        get() = LocalTactilePalette.current
}

/**
 * Entry point for TechEnglish 4.0.0 Flat Tactile theme (defaults to [ThemeMode.DARK]).
 * Supports Light and all 5 IDE presets via [TactilePalette] CompositionLocal.
 */
@Composable
fun TactileTheme4(
    themeMode: ThemeMode = ThemeMode.DARK,
    hapticFeedbackEnabled: Boolean = true,
    reduceMotionEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    TechEnglishTheme(
        themeMode = themeMode,
        dynamicColor = false,
        hapticFeedbackEnabled = hapticFeedbackEnabled,
        reduceMotionEnabled = reduceMotionEnabled,
        content = content
    )
}
