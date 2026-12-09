package com.techenglish.app.core.designsystem

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Draws a flat opaque bottom 3D tactile lip behind a rounded container (no shadows, no gradients).
 */
internal fun Modifier.flatTactileLip(
    lipColor: Color,
    cornerRadius: Dp,
    lipDepth: Dp = 4.dp
): Modifier = drawBehind {
    val lipPx = lipDepth.toPx()
    val radiusPx = cornerRadius.toPx()
    drawRoundRect(
        color = lipColor,
        topLeft = Offset(0f, lipPx),
        size = Size(size.width, (size.height - lipPx).coerceAtLeast(0f)),
        cornerRadius = CornerRadius(radiusPx, radiusPx)
    )
}.padding(bottom = lipDepth)

/**
 * Primary Flat Tactile 3D action button (16.dp corner radius, 4.dp bottom lip, 4.dp press travel).
 * Label is drawn UPPERCASE in bold Inter while semantics keep the original text for screen readers.
 * Colour comes only from [TactileActionTone]: green is the CTA colour (see [TactileContract]).
 */
@Composable
fun Chunky3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: TactileActionTone = TactileActionTone.Primary,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingText: String? = null
) {
    val palette = TactileTheme.palette
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressTravel by animateDpAsState(
        targetValue = if (isPressed && enabled) 4.dp else 0.dp,
        animationSpec = tween(if (config.reduceMotionEnabled) 0 else 70),
        label = "chunky_3d_press"
    )

    val toneColors = tone.colors(palette)
    val resolvedBg = if (enabled) toneColors.container else palette.disabledSurface
    val resolvedLip = if (enabled) toneColors.lip else palette.disabledLip
    val resolvedFg = if (enabled) toneColors.content else palette.disabledText
    val resolvedBorder = if (enabled) null else palette.borderSubtle
    val cornerRadius = TactileContract.CornerRadius
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        propagateMinConstraints = true,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 52.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                if (config.hapticFeedbackEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                onClick()
            }
            .flatTactileLip(lipColor = resolvedLip, cornerRadius = cornerRadius, lipDepth = TactileContract.LipDepth)
    ) {
        Row(
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .graphicsLayer { translationY = pressTravel.toPx() }
                .clip(shape)
                .background(resolvedBg)
                .then(
                    if (resolvedBorder != null) Modifier.border(TactileContract.BorderWidth, resolvedBorder, shape)
                    else Modifier
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = resolvedFg,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp
                ),
                color = resolvedFg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clearAndSetSemantics { this.text = AnnotatedString(text) }
            )
            if (!trailingText.isNullOrBlank()) {
                Text(
                    text = trailingText,
                    style = MonoTagTextStyle,
                    color = resolvedFg,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

enum class TactileOptionTileState { Default, Selected, Correct, Wrong }

/**
 * Tactile multiple-choice tile with 2.dp border, 3.dp bottom lip, and 4 visual states:
 * [TactileOptionTileState.Default], [TactileOptionTileState.Selected] (blue),
 * [TactileOptionTileState.Correct] (green), and [TactileOptionTileState.Wrong] (red).
 */
@Composable
fun TactileOptionTile(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: TactileOptionTileState = TactileOptionTileState.Default,
    enabled: Boolean = true,
    indexLabel: String? = null,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null
) {
    val palette = TactileTheme.palette
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val duration = if (config.reduceMotionEnabled) 0 else 120

    val bgColor by animateColorAsState(
        targetValue = when (state) {
            TactileOptionTileState.Default -> palette.surfaceCard
            TactileOptionTileState.Selected -> palette.selectedTileSurface
            TactileOptionTileState.Correct -> palette.correctTileSurface
            TactileOptionTileState.Wrong -> palette.wrongTileSurface
        },
        animationSpec = tween(duration),
        label = "option_tile_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when (state) {
            TactileOptionTileState.Default -> palette.borderSubtle
            TactileOptionTileState.Selected -> palette.accentBlue
            TactileOptionTileState.Correct -> palette.primaryGreen
            TactileOptionTileState.Wrong -> palette.dangerRed
        },
        animationSpec = tween(duration),
        label = "option_tile_border"
    )
    val lipColor by animateColorAsState(
        targetValue = when (state) {
            TactileOptionTileState.Default -> palette.borderSubtle
            TactileOptionTileState.Selected -> palette.accentBlueLip
            TactileOptionTileState.Correct -> palette.primaryGreenLip
            TactileOptionTileState.Wrong -> palette.dangerRedLip
        },
        animationSpec = tween(duration),
        label = "option_tile_lip"
    )
    val accentTint = when (state) {
        TactileOptionTileState.Default -> palette.textSecondary
        TactileOptionTileState.Selected -> palette.accentBlue
        TactileOptionTileState.Correct -> palette.primaryGreen
        TactileOptionTileState.Wrong -> palette.dangerRed
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressTravel by animateDpAsState(
        targetValue = if (isPressed && enabled) 3.dp else 0.dp,
        animationSpec = tween(if (config.reduceMotionEnabled) 0 else 70),
        label = "option_tile_press"
    )
    val cornerRadius = 16.dp
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .sizeIn(minWidth = 48.dp, minHeight = 56.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                if (config.hapticFeedbackEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                onClick()
            }
            .flatTactileLip(lipColor = lipColor, cornerRadius = cornerRadius, lipDepth = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minWidth = 48.dp, minHeight = 52.dp)
                .graphicsLayer { translationY = pressTravel.toPx() }
                .clip(shape)
                .background(bgColor)
                .border(TactileContract.BorderWidth, borderColor, shape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!indexLabel.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.bgCanvas)
                        .border(TactileContract.BorderWidth, borderColor, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = indexLabel,
                        style = MonoTagTextStyle,
                        color = accentTint,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            when (state) {
                TactileOptionTileState.Correct -> Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Верно",
                    tint = palette.primaryGreen,
                    modifier = Modifier.size(22.dp)
                )
                TactileOptionTileState.Wrong -> Icon(
                    imageVector = Icons.Rounded.Cancel,
                    contentDescription = "Ошибка",
                    tint = palette.dangerRed,
                    modifier = Modifier.size(22.dp)
                )
                else -> Unit
            }
        }
    }
}

@Composable
fun TactileSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(14.dp)
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = shape,
            containerColor = palette.surfaceElevated,
            contentColor = palette.textPrimary,
            actionColor = palette.accentBlue,
            actionContentColor = palette.accentBlue,
            dismissActionContentColor = palette.textSecondary,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .border(TactileContract.BorderWidth, palette.borderSubtle, shape)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun tactileTopAppBarColors(): TopAppBarColors {
    val palette = TactileTheme.palette
    return TopAppBarDefaults.topAppBarColors(
        containerColor = palette.bgCanvas,
        scrolledContainerColor = palette.bgCanvas,
        titleContentColor = palette.textPrimary,
        navigationIconContentColor = palette.textPrimary,
        actionIconContentColor = palette.textPrimary
    )
}

@Composable
fun tactileCardColors(): CardColors {
    val palette = TactileTheme.palette
    return CardDefaults.elevatedCardColors(
        containerColor = palette.surfaceCard,
        contentColor = palette.textPrimary
    )
}
