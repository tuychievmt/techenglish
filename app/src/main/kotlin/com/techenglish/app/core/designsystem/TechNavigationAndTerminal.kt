package com.techenglish.app.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Recessed dark-slate IDE terminal card with macOS window dots (used in both Dark & Light Ceramic).
 */
@Composable
fun IdeTerminalCard(
    fileName: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    trailingActionLabel: String? = null,
    onTrailingAction: (() -> Unit)? = null,
    compactHeader: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalTechInteractionConfig.current.isDarkTheme
    val bg = if (isDark) TechColors.TerminalObsidian else TechColors.TerminalSlate
    val borderCol = if (isDark) Color(0xFF242B42) else Color(0xFF1E293B)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, borderCol)
    ) {
        Column(
            modifier = Modifier.padding(if (compactHeader) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compactHeader) 8.dp else 10.dp)
        ) {
            if (compactHeader) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(TechColors.MacRed))
                            Box(Modifier.size(7.dp).clip(CircleShape).background(TechColors.MacYellow))
                            Box(Modifier.size(7.dp).clip(CircleShape).background(TechColors.MacGreen))
                        }
                        if (!badgeText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF292042)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MonoTagTextStyle,
                                    color = Color(0xFFEDE9FE),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Text(
                                text = fileName,
                                style = IpaTextStyle,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (trailingActionLabel != null && onTrailingAction != null) {
                        Text(
                            text = trailingActionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TechColors.Cyan,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(onClick = onTrailingAction)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(TechColors.MacRed))
                            Box(Modifier.size(9.dp).clip(CircleShape).background(TechColors.MacYellow))
                            Box(Modifier.size(9.dp).clip(CircleShape).background(TechColors.MacGreen))
                        }
                        if (!badgeText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF292042)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MonoTagTextStyle,
                                    color = Color(0xFFEDE9FE),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (trailingActionLabel != null && onTrailingAction != null) {
                        Text(
                            text = trailingActionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TechColors.Cyan,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.clickable(onClick = onTrailingAction)
                        )
                    } else {
                        Text(
                            text = fileName,
                            style = IpaTextStyle,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            content()
        }
    }
}

private val DockHorizontalInset = 10.dp

/** Stable test tag of a dock slot, used by UI tests to tap each of the 5 tabs. */
fun dockItemTestTag(route: String): String = "dock_item_$route"

@Immutable
data class CapsuleDockItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val activeColor: Color? = null
)

/**
 * Floating Liquid Glass capsule navigation dock with sliding active glass pill
 * and automatic slide-down hide when the IME keyboard is visible or [visible] is false.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FloatingCapsuleNavDock(
    items: List<CapsuleDockItem>,
    selectedRoute: String?,
    onSelect: (CapsuleDockItem) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true
) {
    val config = LocalTechInteractionConfig.current
    val palette = LocalLiquidGlassPalette.current
    val isDark = config.isDarkTheme
    val reduceMotion = config.reduceMotionEnabled
    val imeVisible = WindowInsets.isImeVisible
    val showDock = visible && !imeVisible && items.isNotEmpty()
    val slideDuration = if (reduceMotion) 0 else 260

    AnimatedVisibility(
        visible = showDock,
        modifier = modifier,
        enter = slideInVertically(tween(slideDuration)) { it } + fadeIn(tween(slideDuration)),
        exit = slideOutVertically(tween(slideDuration)) { it } + fadeOut(tween(slideDuration))
    ) {
        val dockShape = RoundedCornerShape(32.dp)
        val pillShape = RoundedCornerShape(26.dp)
        val shadowAlpha = if (isDark) 0.42f else 0.16f

        // Keep the capsule clear of the gesture-nav bar and of the side back-gesture zones, so the
        // edge tabs (the rightmost «Ментор») are not swallowed by the system on gesture-navigation devices.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.systemGestures.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 6.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(if (isDark) 16.dp else 12.dp, dockShape, ambientColor = Color.Black.copy(alpha = shadowAlpha), spotColor = Color.Black.copy(alpha = shadowAlpha))
                    .clip(dockShape)
                    .background(palette.glassDock)
                    .border(1.dp, palette.borderStrong, dockShape)
                    .topSpecularEdge(palette.specular, horizontalInset = 22.dp)
                    // Horizontal inset keeps the edge slots inside the straight part of the 32.dp corners.
                    .padding(horizontal = DockHorizontalInset, vertical = 5.dp)
            ) {
                val itemCount = items.size.coerceAtLeast(1)
                val slotWidth = maxWidth / itemCount
                val slotHeight = 52.dp
                val selectedIndex = items.indexOfFirst { it.route == selectedRoute }
                val pillOffset by animateDpAsState(
                    targetValue = if (selectedIndex >= 0) slotWidth * selectedIndex else 0.dp,
                    animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "dock_sliding_pill_offset"
                )

                if (selectedIndex >= 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = pillOffset)
                            .width(slotWidth)
                            .height(slotHeight)
                            .clip(pillShape)
                            .background(palette.elevated)
                            .border(1.dp, palette.borderStrong, pillShape)
                            .topSpecularEdge(palette.specular, horizontalInset = 14.dp)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    items.forEach { item ->
                        val selected = selectedRoute == item.route
                        val tintColor by animateColorAsState(
                            targetValue = if (selected) item.activeColor ?: palette.green else palette.textSecondary,
                            animationSpec = tween(if (reduceMotion) 0 else 180),
                            label = "dock_item_tint"
                        )
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val itemScale by animateFloatAsState(
                            targetValue = if (pressed && !reduceMotion) 0.92f else 1f,
                            animationSpec = tween(if (reduceMotion) 0 else 110),
                            label = "dock_item_scale"
                        )

                        // The hit box is the whole, unscaled slot (>= 48.dp): clip first, then clickable.
                        // The press scale is applied only to the content, so it never shrinks the touch target.
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minWidth = 48.dp, minHeight = maxOf(slotHeight, 48.dp))
                                .clip(RoundedCornerShape(24.dp))
                                .selectable(
                                    selected = selected,
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab
                                ) { onSelect(item) }
                                .testTag(dockItemTestTag(item.route)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .graphicsLayer { scaleX = itemScale; scaleY = itemScale }
                                    .padding(vertical = 5.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                            ) {
                                Icon(imageVector = item.icon, contentDescription = null, tint = tintColor, modifier = Modifier.size(20.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    color = tintColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Sleek rounded pill segmented switch matching Stitch Obsidian & Ceramic Glass.
 */
@Composable
fun SegmentedPillToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalTechInteractionConfig.current.isDarkTheme
    val trackColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerLowest
    else MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = trackColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val pillBg = when {
                    selected && isDark -> MaterialTheme.colorScheme.primaryContainer
                    selected -> MaterialTheme.colorScheme.surface
                    else -> Color.Transparent
                }
                val textColor = when {
                    selected && isDark -> MaterialTheme.colorScheme.onPrimaryContainer
                    selected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(pillBg)
                        .then(
                            if (selected && isDark) {
                                Modifier.border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.40f),
                                    RoundedCornerShape(50)
                                )
                            } else Modifier
                        )
                        .clickable { onSelect(idx) }
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
