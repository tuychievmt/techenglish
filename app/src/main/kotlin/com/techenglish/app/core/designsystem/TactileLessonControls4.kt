package com.techenglish.app.core.designsystem

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Tactile word/code token pill for BuildPhrase exercises.
 * When [isPlaced] is true, keeps an empty recessed placeholder of the exact same size so the bank never shifts.
 */
@Composable
fun WordBankPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPlaced: Boolean = false,
    isCodeToken: Boolean = false,
    enabled: Boolean = true
) {
    val palette = TactileTheme.palette
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val cornerRadius = 14.dp
    val shape = RoundedCornerShape(cornerRadius)
    val textStyle = if (isCodeToken) {
        CodeTextStyle.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp)
    } else {
        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
    }

    if (isPlaced) {
        Box(
            modifier = modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .padding(bottom = 3.dp)
                .clip(shape)
                .background(palette.borderSubtle.copy(alpha = 0.45f))
                .border(TactileContract.BorderWidth, palette.borderSubtle, shape)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = textStyle,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.alpha(0f)
            )
        }
        return
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressTravel by animateDpAsState(
        targetValue = if (isPressed && enabled) 3.dp else 0.dp,
        animationSpec = tween(if (config.reduceMotionEnabled) 0 else 70),
        label = "word_bank_pill_press"
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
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
            .flatTactileLip(lipColor = palette.borderSubtle, cornerRadius = cornerRadius, lipDepth = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 45.dp)
                .graphicsLayer { translationY = pressTravel.toPx() }
                .clip(shape)
                .background(if (isCodeToken) palette.codeSurface else palette.surfaceCard)
                .border(TactileContract.BorderWidth, palette.borderSubtle, shape)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = textStyle,
                color = if (enabled) palette.textPrimary else palette.disabledText,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

const val LESSON_PROGRESS_CLOSE_TAG = "lesson_progress_close"
const val LESSON_COMBO_BADGE_TAG = "lesson_combo_badge"

/**
 * Rounded lesson progress bar with flat inner highlight strip, 48.dp close button on the left,
 * and animated combo badge when [streak] >= 3 (turns gold when [streak] >= 5).
 */
@Composable
fun LessonProgressBar(
    progress: Float,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    streak: Int = 0,
    closeContentDescription: String = "Закрыть урок"
) {
    val palette = TactileTheme.palette
    val config = LocalTechInteractionConfig.current
    val duration = if (config.reduceMotionEnabled) 0 else 220
    val clampedProgress = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = tween(duration),
        label = "lesson_progress_fill"
    )
    val isGoldStreak = streak >= 5
    val fillColor by animateColorAsState(
        targetValue = if (isGoldStreak) palette.accentGold else palette.primaryGreen,
        animationSpec = tween(duration),
        label = "lesson_progress_color"
    )
    val highlightColor = Color.White.copy(alpha = 0.28f)
    val barShape = RoundedCornerShape(999.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .testTag(LESSON_PROGRESS_CLOSE_TAG)
                .semantics { contentDescription = closeContentDescription }
                .clickable(role = Role.Button, onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(24.dp)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(16.dp)
                .clip(barShape)
                .background(palette.borderSubtle)
        ) {
            if (animatedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceAtLeast(0.06f))
                        .fillMaxHeight()
                        .clip(barShape)
                        .background(fillColor)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .height(4.dp)
                            .clip(barShape)
                            .background(highlightColor)
                            .align(Alignment.TopCenter)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = streak >= 3,
            enter = fadeIn(tween(duration)) + scaleIn(tween(duration), 0.85f),
            exit = fadeOut(tween(duration)) + scaleOut(tween(duration), 0.85f)
        ) {
            val badgeBg = if (isGoldStreak) palette.accentGold else palette.primaryGreen
            val badgeFg = if (isGoldStreak) palette.onAccentGold else palette.onPrimaryGreen
            Row(
                modifier = Modifier
                    .testTag(LESSON_COMBO_BADGE_TAG)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = badgeFg,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "$streak ПОДРЯД",
                    style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                    color = badgeFg,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
