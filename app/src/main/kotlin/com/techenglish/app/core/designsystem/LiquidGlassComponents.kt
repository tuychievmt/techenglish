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
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import kotlin.math.max

enum class AmbientTabAccent { PATH, DICTIONARY, PRACTICE, ARENA, MENTOR }

/** Shared 1.dp top specular rim highlight (minSdk 26 safe Liquid Glass edge). */
internal fun Modifier.topSpecularEdge(
    color: Color,
    horizontalInset: Dp = 12.dp
): Modifier = drawWithContent {
    drawContent()
    val stroke = 1.dp.toPx()
    val inset = horizontalInset.toPx().coerceAtMost(size.width * 0.4f)
    drawLine(
        brush = Brush.horizontalGradient(listOf(Color.Transparent, color, color, Color.Transparent)),
        start = Offset(inset, stroke * 0.5f),
        end = Offset((size.width - inset).coerceAtLeast(inset), stroke * 0.5f),
        strokeWidth = stroke
    )
}

/** Shared 4.dp bottom 3D tactile lip drawn behind a button/tile container. */
internal fun Modifier.tactile3DLip(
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
 * Translucent Liquid Glass card with 1.dp rim border, top specular edge, and soft shadow.
 * Safe on minSdk = 26 using translucent fill, specular highlight, and elevation shadow.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val isDark = LocalTechInteractionConfig.current.isDarkTheme
    val shape = RoundedCornerShape(cornerRadius)
    val shadowColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.12f)

    Column(
        modifier = modifier
            .shadow(if (isDark) 8.dp else 6.dp, shape, ambientColor = shadowColor, spotColor = shadowColor)
            .clip(shape)
            .background(containerColor ?: palette.card)
            .border(1.dp, borderColor ?: palette.border, shape)
            .topSpecularEdge(palette.specular, horizontalInset = cornerRadius * 0.45f)
            .then(
                if (onClick != null) {
                    Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clickable(role = Role.Button, onClick = onClick)
                } else Modifier
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Soft top radial ambient mesh glow that smoothly shifts hue per active tab (minSdk 26 safe).
 */
@Composable
fun AmbientTopGlow(
    accent: AmbientTabAccent,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val duration = if (LocalTechInteractionConfig.current.reduceMotionEnabled) 0 else 500
    val (targetPrimary, targetSecondary) = when (accent) {
        AmbientTabAccent.PATH -> Color(0xFF22C55E) to Color(0xFF38BDF8)
        AmbientTabAccent.DICTIONARY -> Color(0xFF38BDF8) to Color(0xFF0EA5E9)
        AmbientTabAccent.PRACTICE -> Color(0xFF0EA5E9) to Color(0xFF8B5CF6)
        AmbientTabAccent.ARENA -> Color(0xFFF59E0B) to Color(0xFFF43F5E)
        AmbientTabAccent.MENTOR -> Color(0xFF8B5CF6) to Color(0xFF38BDF8)
    }
    val primary by animateColorAsState(targetPrimary, tween(duration), label = "ambient_primary")
    val secondary by animateColorAsState(targetSecondary, tween(duration), label = "ambient_secondary")
    val opacity = palette.ambientOpacity

    Canvas(modifier = modifier.fillMaxWidth().height(240.dp)) {
        val center = Offset(size.width * 0.5f, -size.height * 0.12f)
        val radius = max(size.width * 0.72f, size.height * 1.15f)
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to primary.copy(alpha = opacity),
                    0.52f to secondary.copy(alpha = opacity * 0.52f),
                    1.0f to Color.Transparent
                ),
                center = center,
                radius = radius
            )
        )
    }
}

@Immutable
data class GlassToastMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val accent: Color? = null
)

val LocalShowGlassToast = staticCompositionLocalOf<(String, Color?) -> Unit> { { _, _ -> } }

/** Animated in-app glass toast pill placed below the top bar (never overlapping the status bar). */
@Composable
fun InAppGlassToast(
    message: GlassToastMessage?,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val duration = if (LocalTechInteractionConfig.current.reduceMotionEnabled) 0 else 240
    var lastMessage by remember { mutableStateOf(message) }
    if (message != null) lastMessage = message
    val shape = RoundedCornerShape(999.dp)

    AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = fadeIn(tween(duration)) + slideInVertically(tween(duration)) { -it / 2 } + scaleIn(tween(duration), 0.95f),
        exit = fadeOut(tween(duration)) + slideOutVertically(tween(duration)) { -it / 2 } + scaleOut(tween(duration), 0.95f)
    ) {
        val current = lastMessage ?: return@AnimatedVisibility
        val shadowColor = Color.Black.copy(alpha = 0.36f)
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 360.dp)
                .shadow(12.dp, shape, ambientColor = shadowColor, spotColor = shadowColor)
                .clip(shape)
                .background(palette.toastBg)
                .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                .topSpecularEdge(Color.White.copy(alpha = 0.12f), horizontalInset = 18.dp)
                .padding(horizontal = 15.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(current.accent ?: palette.cyan))
            Text(
                text = current.text,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                color = palette.toastText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** iOS-style sticky frosted glass top bar revealing [compactTitle] and frosted surface on scroll. */
@Composable
fun FrostedLargeTitleTopBar(
    compactTitle: String,
    isScrolled: Boolean,
    modifier: Modifier = Modifier,
    leadingContent: @Composable RowScope.() -> Unit = {},
    trailingContent: @Composable RowScope.() -> Unit = {}
) {
    val palette = LocalLiquidGlassPalette.current
    val duration = if (LocalTechInteractionConfig.current.reduceMotionEnabled) 0 else 220
    val barBg by animateColorAsState(if (isScrolled) palette.glassBar else Color.Transparent, tween(duration), label = "topbar_bg")
    val hairline by animateColorAsState(if (isScrolled) palette.border else Color.Transparent, tween(duration), label = "topbar_border")
    val titleAlpha by animateFloatAsState(if (isScrolled) 1f else 0f, tween(duration), label = "topbar_alpha")
    val titleShift by animateDpAsState(if (isScrolled) 0.dp else 4.dp, tween(duration), label = "topbar_shift")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .background(barBg)
            .drawBehind {
                val stroke = 1.dp.toPx()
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

/** iOS-inspired 27.sp ExtraBold Large Title header with optional subtitle and trailing action. */
@Composable
fun LargeTitleHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val palette = LocalLiquidGlassPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = InterFontFamily, fontWeight = FontWeight.ExtraBold,
                    fontSize = 27.sp, lineHeight = 31.sp, letterSpacing = (-0.8).sp
                ),
                color = palette.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = palette.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis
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

/** Avatar letter provided once by the nav shell so all 5 tabs show the same profile. */
val LocalProfileAvatarInitial = compositionLocalOf<String?> { null }

/**
 * 48.dp touch target wrapping a 36.dp circular violet-glow profile avatar button.
 * The letter comes from [LocalProfileAvatarInitial] when the nav shell provides it; [initial] is only a fallback.
 */
@Composable
fun ProfileAvatarButton(
    initial: String = GUEST_AVATAR_INITIAL,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Профиль и настройки"
) {
    val palette = LocalLiquidGlassPalette.current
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
                .shadow(6.dp, CircleShape, ambientColor = palette.violetBtn, spotColor = palette.violetBtn)
                .clip(CircleShape)
                .background(palette.violetSoft)
                .border(1.5.dp, palette.violet, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = displayInitial,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold),
                color = palette.violet, maxLines = 1, softWrap = false
            )
        }
    }
}

/** 3D tactile Bento tile (minHeight = 118.dp, 4.dp bottom lip, 3.dp press travel). */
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
    val palette = LocalLiquidGlassPalette.current
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressTravel by animateDpAsState(
        targetValue = if (isPressed) 3.dp else 0.dp,
        animationSpec = tween(if (config.reduceMotionEnabled) 0 else 80),
        label = "bento_tile_press"
    )
    val cornerRadius = 20.dp
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 118.dp)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button) {
                if (config.hapticFeedbackEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
            .tactile3DLip(palette.keyLip, cornerRadius)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 118.dp)
                .graphicsLayer { translationY = pressTravel.toPx() }
                .clip(shape)
                .background(palette.keySurface)
                .border(1.5.dp, palette.keyBorder, shape)
                .topSpecularEdge(palette.specular, horizontalInset = cornerRadius * 0.45f)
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
                    color = palette.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                    color = palette.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
