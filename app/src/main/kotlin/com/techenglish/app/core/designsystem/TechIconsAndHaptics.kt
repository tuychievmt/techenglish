package com.techenglish.app.core.designsystem

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.getValue
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun categoryIconVector(iconName: String): ImageVector = when (iconName.lowercase()) {
    "dns" -> Icons.Rounded.Dns
    "web" -> Icons.Rounded.Web
    "merge_type" -> Icons.AutoMirrored.Rounded.MergeType
    "account_tree" -> Icons.Rounded.AccountTree
    "groups" -> Icons.Rounded.Groups
    "cloud_sync" -> Icons.Rounded.CloudSync
    "storage" -> Icons.Rounded.Storage
    "code" -> Icons.Rounded.Code
    "lan" -> Icons.Rounded.Lan
    "shield" -> Icons.Rounded.Shield
    "bookmark_added" -> Icons.Rounded.BookmarkAdded
    else -> Icons.Rounded.Code
}

fun parseHexColor(hex: String, fallback: Color = TechColors.Indigo): Color = try {
    val clean = hex.removePrefix("#")
    val value = clean.toLong(16)
    if (clean.length == 6) Color(0xFF000000 or value) else Color(value)
} catch (_: Throwable) {
    fallback
}

/**
 * Ensures a dynamic language accent color meets WCAG AA contrast (>= 4.5:1) against [background].
 */
fun ensureAccessibleAccent(rawColor: Color, background: Color): Color {
    if (calculateContrastRatio(rawColor, background) >= 4.5) return rawColor
    val target = if (background.relativeLuminance() < 0.5) Color.White else Color.Black
    for (step in 1..20) {
        val candidate = lerp(rawColor, target, step / 20f)
        if (calculateContrastRatio(candidate, background) >= 4.55) {
            return candidate
        }
    }
    return target
}

// ==================== HAPTIC FEEDBACK (УИ-3.1) ====================

class TechHapticsController(
    private val enabled: Boolean,
    private val performViewHaptic: (Int) -> Unit
) {
    fun onCardFlip() {
        if (enabled) performViewHaptic(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun onSwipe() {
        if (enabled) performViewHaptic(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun onCorrectAnswer() {
        if (enabled) performViewHaptic(HapticFeedbackConstants.CONFIRM)
    }

    fun onWordTap() {
        if (enabled) performViewHaptic(HapticFeedbackConstants.KEYBOARD_TAP)
    }
}

@Composable
fun rememberTechHaptics(): TechHapticsController {
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    return remember(config.hapticFeedbackEnabled, view) {
        TechHapticsController(
            enabled = config.hapticFeedbackEnabled,
            performViewHaptic = { constant ->
                runCatching { view.performHapticFeedback(constant) }
            }
        )
    }
}

// ==================== SKELETON & DEVELOPER LOADING STATUSES (УИ-3.3, НФТ-7.5) ====================

private val DeveloperLoadingStatuses = listOf(
    "Загрузка словаря…",
    "Подготовка данных…",
    "Почти готово…"
)

@Composable
fun SkeletonListPlaceholder(
    itemCount: Int = 5,
    statusMessage: String = DeveloperLoadingStatuses[0],
    modifier: Modifier = Modifier
) {
    val interactionConfig = LocalTechInteractionConfig.current
    val alpha = if (interactionConfig.reduceMotionEnabled) {
        0.45f
    } else {
        val transition = rememberInfiniteTransition(label = "skeleton")
        val animated by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "skeleton_alpha"
        )
        animated
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .semantics { contentDescription = statusMessage },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Terminal,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = statusMessage,
                style = MonoTagTextStyle,
                color = MaterialTheme.colorScheme.primary
            )
        }
        // Only the header line carries text: a label inside the first block repeated it («Загрузка словаря…» twice).
        repeat(itemCount) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha))
                    .padding(12.dp)
            )
        }
    }
}

const val DEFAULT_ACADEMIC_TERMS_COUNT = 20_659

fun formatCountSpaced(count: Int): String =
    count.coerceAtLeast(0).toString().reversed().chunked(3).joinToString(" ").reversed()

@Composable
fun navigationBarContentPadding(
    horizontal: Dp = 16.dp,
    top: Dp = 16.dp,
    extraBottom: Dp = 24.dp
): PaddingValues {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return PaddingValues(
        start = horizontal,
        end = horizontal,
        top = top,
        bottom = navBottom + extraBottom
    )
}

// ==================== TERMINAL SEARCH FIELD WITH BLINKING CURSOR '_' (УИ-3.3) ====================

/**
 * Contract search field: magnifier icon (never a terminal «>_» prompt), neutral surface,
 * 1.5.dp border that turns blue while focused, 16.dp corners, >= 48.dp height.
 */
@Composable
fun TactileSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholderText: String,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null
) {
    val palette = TactileTheme.palette
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(TactileContract.CornerRadius)

    Row(
        modifier = modifier
            .heightIn(min = TactileContract.MinTouchTarget)
            .clip(shape)
            .background(palette.surfaceCard)
            .border(TactileContract.BorderWidth, if (isFocused) palette.accentBlue else palette.borderSubtle, shape)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = if (isFocused) palette.accentBlue else palette.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholderText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused },
                singleLine = true,
                maxLines = 1,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                cursorBrush = SolidColor(palette.accentBlue)
            )
        }
        if (value.isNotEmpty()) {
            IconButton(
                onClick = { onClear?.invoke() ?: onValueChange("") },
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Clear,
                    contentDescription = "Очистить поиск",
                    modifier = Modifier.size(18.dp),
                    tint = palette.textSecondary
                )
            }
        }
    }
}

/** Legacy name kept for callers; renders [TactileSearchField] (magnifier, no terminal prompt). */
@Composable
fun TerminalSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholderText: String,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null
) {
    TactileSearchField(value, onValueChange, placeholderText, modifier.fillMaxWidth(), onClear)
}

