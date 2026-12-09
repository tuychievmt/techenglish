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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Contract card: opaque neutral surface, 1.5.dp border, 16.dp corners. Only [TactileCardTone] states may
 * tint it (selected / success / error / code); decorative coloured borders are not expressible.
 */
@Composable
fun TactileCard(
    modifier: Modifier = Modifier,
    tone: TactileCardTone = TactileCardTone.Neutral,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = tone.colors(TactileTheme.palette)
    val shape = RoundedCornerShape(TactileContract.CornerRadius)

    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.container)
            .border(TactileContract.BorderWidth, colors.border, shape)
            .then(
                if (onClick != null) {
                    Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Flat opaque matte 3D tactile action tile with 2.dp border and 4.dp bottom lip.
 */
@Composable
fun TactileActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressTravel by animateDpAsState(
        targetValue = if (isPressed) 4.dp else 0.dp,
        animationSpec = tween(if (config.reduceMotionEnabled) 0 else 70),
        label = "tactile_tile_press"
    )
    val cornerRadius = 16.dp
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 112.dp)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button) {
                if (config.hapticFeedbackEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
            .flatTactileLip(palette.borderSubtle, cornerRadius, lipDepth = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 112.dp)
                .graphicsLayer { translationY = pressTravel.toPx() }
                .clip(shape)
                .background(palette.surfaceCard)
                .border(TactileContract.BorderWidth, palette.borderSubtle, shape)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, lineHeight = 18.sp),
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Flat opaque top bar with 2.dp bottom border when scrolled.
 */
@Composable
fun TactileTopBar(
    compactTitle: String,
    isScrolled: Boolean,
    modifier: Modifier = Modifier,
    leadingContent: @Composable RowScope.() -> Unit = {},
    trailingContent: @Composable RowScope.() -> Unit = {}
) {
    val palette = TactileTheme.palette
    val duration = if (LocalTechInteractionConfig.current.reduceMotionEnabled) 0 else 180
    val hairline by animateColorAsState(
        targetValue = if (isScrolled) palette.borderSubtle else Color.Transparent,
        animationSpec = tween(duration),
        label = "tactile_topbar_border"
    )
    val titleAlpha by animateFloatAsState(if (isScrolled) 1f else 0f, tween(duration), label = "tactile_topbar_alpha")
    val titleShift by animateDpAsState(if (isScrolled) 0.dp else 4.dp, tween(duration), label = "tactile_topbar_shift")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .background(palette.bgCanvas)
            .drawBehind {
                val stroke = 2.dp.toPx()
                drawLine(
                    hairline,
                    Offset(0f, size.height - stroke * 0.5f),
                    Offset(size.width, size.height - stroke * 0.5f),
                    stroke
                )
            }
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), content = leadingContent)
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(
                text = compactTitle,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp
                ),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha
                    translationY = titleShift.toPx()
                }
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), content = trailingContent)
    }
}

/**
 * Clean Flat Tactile Dark screen/section header.
 */
@Composable
fun TactileHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val palette = TactileTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    letterSpacing = (-0.6).sp
                ),
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}

@Immutable
data class TactileToastMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val accent: Color? = null
)

val LocalShowTactileToast = staticCompositionLocalOf<(String, Color?) -> Unit> { { _, _ -> } }

/** Flat opaque matte pill toast with 2.dp border. */
@Composable
fun TactileToastBanner(
    message: TactileToastMessage?,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val duration = if (LocalTechInteractionConfig.current.reduceMotionEnabled) 0 else 200
    var lastMessage by remember { mutableStateOf(message) }
    if (message != null) lastMessage = message
    val shape = RoundedCornerShape(16.dp)

    AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = fadeIn(tween(duration)) + slideInVertically(tween(duration)) { -it / 2 } + scaleIn(tween(duration), 0.96f),
        exit = fadeOut(tween(duration)) + slideOutVertically(tween(duration)) { -it / 2 } + scaleOut(tween(duration), 0.96f)
    ) {
        val current = lastMessage ?: return@AnimatedVisibility
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 360.dp)
                .clip(shape)
                .background(palette.surfaceCard)
                .border(TactileContract.BorderWidth, palette.borderSubtle, shape)
                .padding(horizontal = 15.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(current.accent ?: palette.accentBlue))
            Text(
                text = current.text,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

const val GUEST_AVATAR_INITIAL = "M"

/** Avatar letter from the single profile state: displayName, then username, then [GUEST_AVATAR_INITIAL]. */
fun resolveProfileAvatarInitial(displayName: String?, username: String?): String {
    val source = displayName?.trim().orEmpty().ifEmpty { username?.trim().orEmpty() }
    return source.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: GUEST_AVATAR_INITIAL
}

/** Avatar letter provided once by the nav shell so all tabs show the same profile. */
val LocalProfileAvatarInitial = compositionLocalOf<String?> { null }

/** Flat opaque matte avatar button (48.dp hitbox). */
@Composable
fun TactileAvatarBadge(
    initial: String = GUEST_AVATAR_INITIAL,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Профиль и настройки"
) {
    val palette = TactileTheme.palette
    val displayInitial = (LocalProfileAvatarInitial.current ?: initial)
        .trim().take(1).uppercase().ifEmpty { GUEST_AVATAR_INITIAL }

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(TactileContract.IconButtonRadius))
            .semantics { this.contentDescription = contentDescription }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Same tile as TactileIconButton so every top-bar action reads as one family (contract §3).
        Box(
            modifier = Modifier
                .size(TactileContract.IconButtonVisualSize)
                .clip(RoundedCornerShape(TactileContract.IconButtonRadius))
                .background(palette.surfaceCard)
                .border(TactileContract.BorderWidth, palette.borderSubtle, RoundedCornerShape(TactileContract.IconButtonRadius)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = displayInitial,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold),
                color = palette.textPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
