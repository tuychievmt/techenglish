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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class TactileButtonTone { GREEN, CYAN, AMBER, VIOLET, ROSE, KEY }

enum class TactileOptionState { DEFAULT, CORRECT, WRONG }

@Immutable
private data class TactileToneColors(
    val topColor: Color,
    val bottomColor: Color,
    val lipColor: Color,
    val contentColor: Color,
    val specularColor: Color,
    val borderColor: Color? = null
)

private fun resolveTactileToneColors(
    tone: TactileButtonTone,
    palette: LiquidGlassPalette
): TactileToneColors = when (tone) {
    TactileButtonTone.GREEN -> TactileToneColors(
        Color(0xFF34D399), palette.green, palette.greenLip, palette.greenInk, Color.White.copy(alpha = 0.42f)
    )
    TactileButtonTone.CYAN -> TactileToneColors(
        Color(0xFF38BDF8), palette.cyan, palette.cyanLip, palette.cyanInk, Color.White.copy(alpha = 0.35f)
    )
    TactileButtonTone.AMBER -> TactileToneColors(
        Color(0xFFFBBF24), palette.amber, palette.amberLip, palette.amberInk, Color.White.copy(alpha = 0.35f)
    )
    TactileButtonTone.VIOLET -> TactileToneColors(
        Color(0xFFA78BFA), palette.violetBtn, palette.violetLip, palette.violetInk, Color.White.copy(alpha = 0.32f)
    )
    TactileButtonTone.ROSE -> TactileToneColors(
        Color(0xFFFB7185), palette.roseBtn, palette.roseLip, palette.roseInk, Color.White.copy(alpha = 0.28f)
    )
    TactileButtonTone.KEY -> TactileToneColors(
        palette.keySurface, palette.keySurface, palette.keyLip, palette.textPrimary, palette.specular, palette.keyBorder
    )
}

/**
 * 3D mechanical tactile CTA button with 4.dp bottom lip, 1.dp top specular highlight,
 * and 3.dp press travel (minHeight = 48.dp, minSdk 26 safe).
 */
@Composable
fun Tactile3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: TactileButtonTone = TactileButtonTone.GREEN,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingText: String? = null
) {
    val palette = LocalLiquidGlassPalette.current
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val colors = resolveTactileToneColors(tone, palette)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressTravel by animateDpAsState(
        targetValue = if (isPressed && enabled) 3.dp else 0.dp,
        animationSpec = tween(if (config.reduceMotionEnabled) 0 else 80),
        label = "tactile_3d_press"
    )
    val cornerRadius = 16.dp
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.48f)
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                if (config.hapticFeedbackEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
            .tactile3DLip(colors.lipColor, cornerRadius)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .graphicsLayer { translationY = pressTravel.toPx() }
                .clip(shape)
                .background(Brush.verticalGradient(listOf(colors.topColor, colors.bottomColor)))
                .then(if (colors.borderColor != null) Modifier.border(1.5.dp, colors.borderColor, shape) else Modifier)
                .topSpecularEdge(colors.specularColor, horizontalInset = cornerRadius * 0.45f)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = colors.contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.15).sp),
                color = colors.contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!trailingText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.contentColor.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = trailingText,
                        style = MonoTagTextStyle,
                        color = colors.contentColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Mechanical 3D quiz/exercise option key with 4.dp bottom lip, 3.dp press travel,
 * >= 50.dp height, and smooth default/correct/wrong visual states.
 */
@Composable
fun TactileOptionKey(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: TactileOptionState = TactileOptionState.DEFAULT,
    indexLabel: String? = null,
    enabled: Boolean = true
) {
    val palette = LocalLiquidGlassPalette.current
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val colorDuration = if (config.reduceMotionEnabled) 0 else 140

    val surfaceColor by animateColorAsState(
        targetValue = when (state) {
            TactileOptionState.DEFAULT -> palette.keySurface
            TactileOptionState.CORRECT -> palette.greenSoft
            TactileOptionState.WRONG -> palette.roseSoft
        },
        animationSpec = tween(colorDuration),
        label = "option_key_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when (state) {
            TactileOptionState.DEFAULT -> palette.keyBorder
            TactileOptionState.CORRECT -> palette.green
            TactileOptionState.WRONG -> palette.roseBtn
        },
        animationSpec = tween(colorDuration),
        label = "option_key_border"
    )
    val lipColor by animateColorAsState(
        targetValue = when (state) {
            TactileOptionState.DEFAULT -> palette.keyLip
            TactileOptionState.CORRECT -> palette.greenLip
            TactileOptionState.WRONG -> palette.roseLip
        },
        animationSpec = tween(colorDuration),
        label = "option_key_lip"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressTravel by animateDpAsState(
        targetValue = if (isPressed && enabled) 3.dp else 0.dp,
        animationSpec = tween(if (config.reduceMotionEnabled) 0 else 80),
        label = "option_key_press"
    )
    val cornerRadius = 17.dp
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled || state != TactileOptionState.DEFAULT) 1f else 0.62f)
            .sizeIn(minWidth = 48.dp, minHeight = 50.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                if (config.hapticFeedbackEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
            .tactile3DLip(lipColor, cornerRadius)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minWidth = 48.dp, minHeight = 50.dp)
                .graphicsLayer { translationY = pressTravel.toPx() }
                .clip(shape)
                .background(surfaceColor)
                .border(1.5.dp, borderColor, shape)
                .topSpecularEdge(palette.specular, horizontalInset = cornerRadius * 0.45f)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!indexLabel.isNullOrBlank()) {
                val badgeBg = when (state) {
                    TactileOptionState.DEFAULT -> palette.elevated
                    TactileOptionState.CORRECT -> palette.green.copy(alpha = 0.22f)
                    TactileOptionState.WRONG -> palette.roseBtn.copy(alpha = 0.22f)
                }
                val badgeText = when (state) {
                    TactileOptionState.DEFAULT -> palette.textSecondary
                    TactileOptionState.CORRECT -> palette.green
                    TactileOptionState.WRONG -> palette.rose
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .border(1.dp, borderColor.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = indexLabel, style = MonoTagTextStyle, color = badgeText, maxLines = 1, softWrap = false)
                }
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 19.sp),
                color = palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
            when (state) {
                TactileOptionState.CORRECT -> Icon(Icons.Rounded.CheckCircle, null, tint = palette.green, modifier = Modifier.size(20.dp))
                TactileOptionState.WRONG -> Icon(Icons.Rounded.Cancel, null, tint = palette.roseBtn, modifier = Modifier.size(20.dp))
                TactileOptionState.DEFAULT -> Unit
            }
        }
    }
}
