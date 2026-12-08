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

@Deprecated("Replaced by Flat Tactile Dark 4.0 surfaces; removed in Phase 5.")
enum class AmbientTabAccent { PATH, DICTIONARY, PRACTICE, ARENA, MENTOR }

/** No-op compatibility shim: specular edges are banned in Flat Tactile Dark 4.0. */
internal fun Modifier.topSpecularEdge(
    color: Color,
    horizontalInset: Dp = 12.dp
): Modifier = this

/** Compatibility delegate to [flatTactileLip]. */
internal fun Modifier.tactile3DLip(
    lipColor: Color,
    cornerRadius: Dp,
    lipDepth: Dp = 4.dp
): Modifier = flatTactileLip(lipColor = lipColor, cornerRadius = cornerRadius, lipDepth = lipDepth)

/**
 * Legacy compatibility wrapper rendered as a strictly opaque matte Flat Tactile Dark card
 * with a crisp 2.dp border (no shadows, no blur, no translucent fill).
 */
@Deprecated("Use Flat Tactile Dark surfaces with TactileTheme.palette; removed in Phase 5.")
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    containerColor: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedBg = containerColor?.copy(alpha = 1f) ?: palette.surfaceCard

    Column(
        modifier = modifier
            .clip(shape)
            .background(resolvedBg)
            .border(2.dp, borderColor ?: palette.borderSubtle, shape)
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
 * Legacy no-op compatibility wrapper: ambient radial glows are strictly removed in v4.0.0.
 */
@Deprecated("AmbientTopGlow is banned in Flat Tactile Dark 4.0 and renders nothing; removed in Phase 5.")
@Composable
fun AmbientTopGlow(
    accent: AmbientTabAccent,
    modifier: Modifier = Modifier
) {
    // Intentionally empty: Flat Tactile Dark 4.0 forbids ambient glows and gradients.
}

@Immutable
data class GlassToastMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val accent: Color? = null
)

val LocalShowGlassToast = staticCompositionLocalOf<(String, Color?) -> Unit> { { _, _ -> } }

/** Legacy compatibility wrapper rendered as an opaque matte pill toast with 2.dp border. */
@Deprecated("Use Flat Tactile Dark feedback banners; removed in Phase 5.")
@Composable
fun InAppGlassToast(
    message: GlassToastMessage?,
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
                .border(2.dp, palette.borderSubtle, shape)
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

/** Legacy compatibility wrapper rendered as an opaque matte top bar with 2.dp bottom border. */
@Deprecated("Use TopStatsBar or Flat Tactile Dark headers; removed in Phase 5.")
@Composable
fun FrostedLargeTitleTopBar(
    compactTitle: String,
    isScrolled: Boolean,
    modifier: Modifier = Modifier,
    leadingContent: @Composable RowScope.() -> Unit = {},
    trailingContent: @Composable RowScope.() -> Unit = {}
) {
    val palette = TactileTheme.palette
    val duration = if (LocalTechInteractionConfig.current.reduceMotionEnabled) 0 else 200
    val hairline by animateColorAsState(
        targetValue = if (isScrolled) palette.borderSubtle else Color.Transparent,
        animationSpec = tween(duration),
        label = "topbar_border"
    )
    val titleAlpha by animateFloatAsState(if (isScrolled) 1f else 0f, tween(duration), label = "topbar_alpha")
    val titleShift by animateDpAsState(if (isScrolled) 0.dp else 4.dp, tween(duration), label = "topbar_shift")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .background(palette.bgCanvas)
            .drawBehind {
                val stroke = 2.dp.toPx()
                drawLine(hairline, Offset(0f, size.height - stroke * 0.5f), Offset(size.width, size.height - stroke * 0.5f), stroke)
            }
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), content = leadingContent)
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(
                text = compactTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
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

/** Legacy compatibility wrapper rendered with Flat Tactile Dark typography and colors. */
@Deprecated("Use Flat Tactile Dark headers; removed in Phase 5.")
@Composable
fun LargeTitleHeader(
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
                    fontSize = 27.sp,
                    lineHeight = 31.sp,
                    letterSpacing = (-0.8).sp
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

const val GUEST_AVATAR_INITIAL = "M"

/** Avatar letter from the single profile state: displayName, then username, then [GUEST_AVATAR_INITIAL]. */
fun resolveProfileAvatarInitial(displayName: String?, username: String?): String {
    val source = displayName?.trim().orEmpty().ifEmpty { username?.trim().orEmpty() }
    return source.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: GUEST_AVATAR_INITIAL
}

/** Avatar letter provided once by the nav shell so all tabs show the same profile. */
val LocalProfileAvatarInitial = compositionLocalOf<String?> { null }

/** Legacy compatibility wrapper rendered as a flat opaque matte avatar button (48.dp hitbox). */
@Deprecated("Use Flat Tactile Dark profile tab or TopStatsBar; removed in Phase 5.")
@Composable
fun ProfileAvatarButton(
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
            .clip(CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(palette.surfaceCard)
                .border(2.dp, palette.accentPurple, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = displayInitial,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold),
                color = palette.accentPurple,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** Legacy compatibility wrapper rendered as a flat opaque matte 3D tactile tile. */
@Deprecated("Use TactileOptionTile or Chunky3DButton; removed in Phase 5.")
@Composable
fun BentoTile(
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
        label = "bento_tile_press"
    )
    val cornerRadius = 16.dp
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 118.dp)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button) {
                if (config.hapticFeedbackEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
            .flatTactileLip(palette.borderSubtle, cornerRadius, lipDepth = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 118.dp)
                .graphicsLayer { translationY = pressTravel.toPx() }
                .clip(shape)
                .background(palette.surfaceCard)
                .border(2.dp, palette.borderSubtle, shape)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(iconBg), Alignment.Center) {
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
