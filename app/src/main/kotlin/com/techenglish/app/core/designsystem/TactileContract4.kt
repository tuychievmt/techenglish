package com.techenglish.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Flat Tactile 4.0 DESIGN CONTRACT — the single source of truth for shapes, strokes and roles.
 *
 * 1. Cards: neutral `surfaceCard` + 1.5.dp `borderSubtle`, 16.dp corners ([TactileCard], [TactileCardTone]).
 *    Coloured full-card borders exist only as *state* (selected / success / error), never as decoration.
 * 2. Buttons: primary CTA = [Chunky3DButton] (16.dp, 4.dp lip, UPPERCASE bold Inter, green);
 *    secondary = [TactileOutlineButton] (16.dp, 48.dp, surface + 1.5.dp border). No capsules.
 * 3. Icon actions (top bar, TTS, filters): [TactileIconButton] — 40.dp visual, >= 48.dp target, 12.dp corners.
 *    TTS always uses [TactileSpeakButton] (VolumeUp). Search fields always use the magnifier icon.
 * 4. Typography: Inter for titles and terms; JetBrains Mono only for code, IPA and technical tags.
 * 5. Colour roles: green = CTA/progress/success, blue = active tab/selected filter/navigation,
 *    purple = compact AI badges only, red/orange = destructive / SM-2 rating semantics.
 */
object TactileContract {
    val CornerRadius = 16.dp
    val BorderWidth = 1.5.dp
    val LipDepth = 4.dp
    val IconButtonRadius = 12.dp
    val IconButtonVisualSize = 40.dp
    val MinTouchTarget = 48.dp
    val OutlineButtonHeight = 48.dp

    /** WCAG AA for normal-size text on coloured buttons. */
    const val MinTextContrast = 4.5
}

/** Card states allowed by the contract: decoration-only colours are deliberately not representable. */
enum class TactileCardTone { Neutral, Inset, Selected, Success, Error, Code }

@Immutable
data class TactileCardColors(val container: Color, val border: Color)

fun TactileCardTone.colors(palette: TactilePalette): TactileCardColors = when (this) {
    TactileCardTone.Neutral -> TactileCardColors(palette.surfaceCard, palette.borderSubtle)
    TactileCardTone.Inset -> TactileCardColors(palette.surfaceElevated, palette.borderSubtle)
    TactileCardTone.Selected -> TactileCardColors(palette.selectedTileSurface, palette.accentBlue)
    TactileCardTone.Success -> TactileCardColors(palette.correctTileSurface, palette.primaryGreen)
    TactileCardTone.Error -> TactileCardColors(palette.wrongTileSurface, palette.dangerRed)
    TactileCardTone.Code -> TactileCardColors(palette.codeSurface, palette.borderSubtle)
}

/**
 * Fill colours a [Chunky3DButton] may use. [Primary] (green) is the one CTA colour; the others carry
 * meaning: [Danger] for destructive / wrong-answer actions, [Warning] and [Info] for SM-2 ratings.
 */
enum class TactileActionTone { Primary, Danger, Warning, Info }

@Immutable
data class TactileActionColors(val container: Color, val lip: Color, val content: Color)

fun TactileActionTone.colors(palette: TactilePalette): TactileActionColors = when (this) {
    TactileActionTone.Primary -> TactileActionColors(palette.primaryGreen, palette.primaryGreenLip, palette.onPrimaryGreen)
    TactileActionTone.Danger -> TactileActionColors(palette.dangerRed, palette.dangerRedLip, palette.onDangerRed)
    TactileActionTone.Warning -> TactileActionColors(palette.warningOrange, palette.warningOrangeLip, palette.onWarningOrange)
    TactileActionTone.Info -> TactileActionColors(palette.accentBlue, palette.accentBlueLip, palette.onAccentBlue)
}

/** WCAG 2.x contrast ratio between two opaque colours. */
fun tactileContrastRatio(foreground: Color, background: Color): Double {
    val l1 = foreground.luminance().toDouble()
    val l2 = background.luminance().toDouble()
    val (hi, lo) = if (l1 >= l2) l1 to l2 else l2 to l1
    return (hi + 0.05) / (lo + 0.05)
}

/**
 * Unified square-ish icon action: 40.dp visual, >= 48.dp touch target, 12.dp corners,
 * neutral surface + 1.5.dp border. [selected] switches to the blue «active» role.
 */
@Composable
fun TactileIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    tint: Color? = null
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(TactileContract.IconButtonRadius)
    val resolvedTint = when {
        !enabled -> palette.disabledText
        tint != null -> tint
        selected -> palette.accentBlue
        else -> palette.textPrimary
    }
    Box(
        modifier = modifier
            .sizeIn(minWidth = TactileContract.MinTouchTarget, minHeight = TactileContract.MinTouchTarget)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(
                if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription }
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(TactileContract.IconButtonVisualSize)
                .clip(shape)
                .background(if (selected) palette.selectedTileSurface else palette.surfaceCard)
                .border(
                    TactileContract.BorderWidth,
                    if (selected) palette.accentBlue else palette.borderSubtle,
                    shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** The one TTS control of the app: [TactileIconButton] with the VolumeUp icon. */
@Composable
fun TactileSpeakButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Озвучить",
    enabled: Boolean = true
) {
    TactileIconButton(
        icon = Icons.AutoMirrored.Rounded.VolumeUp,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled
    )
}

/**
 * Secondary action: 16.dp corners, 48.dp height, neutral surface + 1.5.dp border, no lip, no capsule.
 */
@Composable
fun TactileOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingText: String? = null,
    contentDescription: String? = null
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(TactileContract.CornerRadius)
    val fg = if (enabled) palette.textPrimary else palette.disabledText
    Row(
        modifier = modifier
            .sizeIn(minWidth = TactileContract.MinTouchTarget)
            .heightIn(min = TactileContract.OutlineButtonHeight)
            .clip(shape)
            .background(if (enabled) palette.surfaceCard else palette.disabledSurface)
            .border(TactileContract.BorderWidth, palette.borderSubtle, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(
                if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription }
                else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(imageVector = leadingIcon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = fg,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (!trailingText.isNullOrBlank()) {
            Text(text = trailingText, style = NumericCounterTextStyle, color = fg, maxLines = 1, softWrap = false)
        }
    }
}

/** Small uppercase section caption used inside cards and sheets (labelSmall, textSecondary). */
@Composable
fun TactileSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = TactileCaptionTextStyle,
        color = TactileTheme.palette.textSecondary,
        modifier = modifier
    )
}

/** Same 40.dp / 12.dp tile as [TactileIconButton] with a short text (e.g. «RU», «US») instead of an icon. */
@Composable
fun TactileTextIconButton(
    text: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(TactileContract.IconButtonRadius)
    Box(
        modifier = modifier
            .sizeIn(minWidth = TactileContract.MinTouchTarget, minHeight = TactileContract.MinTouchTarget)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .sizeIn(minWidth = TactileContract.IconButtonVisualSize)
                .size(height = TactileContract.IconButtonVisualSize, width = TactileContract.IconButtonVisualSize)
                .clip(shape)
                .background(palette.surfaceCard)
                .border(TactileContract.BorderWidth, palette.borderSubtle, shape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                color = if (enabled) palette.textPrimary else palette.disabledText,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
