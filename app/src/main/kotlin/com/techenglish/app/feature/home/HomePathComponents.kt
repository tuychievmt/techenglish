package com.techenglish.app.feature.home

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactilePalette
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.NumericCounterTextStyle
import com.techenglish.app.core.designsystem.parseHexColor
import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.CheatSheetEntry
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.PathNode
import com.techenglish.domain.model.PathNodeStatus
import com.techenglish.domain.model.PathNodeType
import com.techenglish.domain.model.TrackUnit
import kotlinx.collections.immutable.ImmutableList
import kotlin.math.sin

const val PATH_TRACK_SWITCHER_TAG = "path_track_switcher"
const val PATH_UNIT_BANNER_TAG = "path_unit_banner"
const val PATH_CHEAT_SHEET_BUTTON_TAG = "path_cheat_sheet_button"

/**
 * Pure horizontal sinusoid offset for learning path nodes (NO Bezier curves on Canvas).
 */
internal fun computeSinusoidOffsetDp(index: Int, maxOffsetDp: Float = 64f): Float =
    (sin(index * 0.9f) * maxOffsetDp)

internal fun trackIconFor(trackId: LearningTrackId): ImageVector = when (trackId) {
    LearningTrackId.BACKEND -> Icons.Rounded.Dns
    LearningTrackId.ANDROID_KOTLIN -> Icons.Rounded.Android
    LearningTrackId.FRONTEND -> Icons.Rounded.Web
    LearningTrackId.SYSTEM_DESIGN -> Icons.Rounded.Hub
    LearningTrackId.ALGORITHMS -> Icons.Rounded.AccountTree
}

internal fun resolveUnitAccentPair(unit: TrackUnit, palette: TactilePalette): Pair<Color, Color> {
    val normalizedHex = unit.accentColorHex.trim().uppercase()
    val parsed = parseHexColor(normalizedHex, fallback = palette.primaryGreen)
    val lip = when (normalizedHex) {
        TrackCatalog.GREEN -> palette.primaryGreenLip
        TrackCatalog.BLUE -> palette.accentBlueLip
        TrackCatalog.PURPLE -> palette.accentPurpleLip
        TrackCatalog.GOLD -> palette.accentGoldLip
        TrackCatalog.RED -> palette.dangerRedLip
        else -> parsed.copy(
            red = (parsed.red * 0.78f).coerceIn(0f, 1f),
            green = (parsed.green * 0.78f).coerceIn(0f, 1f),
            blue = (parsed.blue * 0.78f).coerceIn(0f, 1f)
        )
    }
    return parsed to lip
}

internal fun nodeTypeLabelRu(type: PathNodeType): String = when (type) {
    PathNodeType.LESSON -> "Урок"
    PathNodeType.SM2_PRACTICE -> "Практика SM-2"
    PathNodeType.CHEST -> "Сундук с наградой"
    PathNodeType.DEBUG_BOSS -> "Дебаг-босс"
    PathNodeType.UNIT_EXAM -> "Экзамен модуля"
}

@Composable
internal fun TrackSwitcherSheet(
    visible: Boolean,
    tracks: ImmutableList<TrackSwitcherItem>,
    onSelectTrack: (LearningTrackId) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val duration = if (LocalTechInteractionConfig.current.reduceMotionEnabled) 0 else 200

    AnimatedVisibility(
        visible = visible,
        modifier = modifier.testTag(PATH_TRACK_SWITCHER_TAG),
        enter = expandVertically(tween(duration)) + fadeIn(tween(duration)),
        exit = shrinkVertically(tween(duration)) + fadeOut(tween(duration))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surfaceCard)
                .border(width = 0.dp, color = Color.Transparent)
                .padding(top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "IT-ТРЕКИ ОБУЧЕНИЯ",
                style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp),
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(tracks, key = { it.trackId.name }) { item ->
                    val accent = parseHexColor(item.accentColorHex, fallback = palette.accentBlue)
                    val borderColor = if (item.isActive) palette.accentBlue else palette.borderSubtle
                    val bgColor = if (item.isActive) palette.selectedTileSurface else palette.bgCanvas
                    val shape = RoundedCornerShape(16.dp)

                    Column(
                        modifier = Modifier
                            .width(142.dp)
                            .sizeIn(minHeight = 96.dp)
                            .clip(shape)
                            .background(bgColor)
                            .border(2.dp, borderColor, shape)
                            .clickable(role = Role.Button) { onSelectTrack(item.trackId) }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.surfaceCard)
                                    .border(2.dp, accent, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = trackIconFor(item.trackId),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "${item.progressPercent}%",
                                style = NumericCounterTextStyle,
                                color = if (item.isActive) palette.accentBlue else palette.textSecondary
                            )
                        }
                        Text(
                            text = item.titleRu,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette.borderSubtle)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((item.progressPercent / 100f).coerceIn(0f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(accent)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
        }
    }
}

@Composable
internal fun StickyUnitBanner(
    unit: TrackUnit,
    bgColor: Color,
    lipColor: Color,
    onOpenCheatSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(PATH_UNIT_BANNER_TAG)
            .clip(shape)
            .background(lipColor)
            .padding(bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(bgColor)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "МОДУЛЬ ${unit.number}, РАЗДЕЛ 1",
                    style = MonoTagTextStyle.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    ),
                    color = Color(0xFF0A1419).copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = unit.titleRu,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color(0xFF0A1419),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A1419).copy(alpha = 0.16f))
                    .border(2.dp, Color(0xFF0A1419).copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    .testTag(PATH_CHEAT_SHEET_BUTTON_TAG)
                    .semantics { contentDescription = "Шпаргалка модуля" }
                    .clickable(role = Role.Button, onClick = onOpenCheatSheet),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = null,
                    tint = Color(0xFF0A1419),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
internal fun SinusoidPathNodeButton(
    node: PathNode,
    globalIndex: Int,
    unitAccent: Color,
    unitAccentLip: Color,
    unitProgressFraction: Float,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val offsetX = computeSinusoidOffsetDp(globalIndex).dp

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressTravel by animateDpAsState(
        targetValue = if (isPressed) 5.dp else 0.dp,
        animationSpec = tween(if (config.reduceMotionEnabled) 0 else 70),
        label = "path_node_press"
    )

    val (bgColor, lipColor, iconTint) = when {
        node.type == PathNodeType.CHEST && node.status != PathNodeStatus.LOCKED ->
            Triple(palette.accentGold, palette.accentGoldLip, palette.onAccentGold)
        node.status == PathNodeStatus.ACTIVE ->
            Triple(unitAccent, unitAccentLip, Color(0xFF0A1419))
        node.status == PathNodeStatus.COMPLETED ->
            Triple(palette.accentGold, palette.accentGoldLip, palette.onAccentGold)
        else ->
            Triple(palette.surfaceCard, palette.borderSubtle, palette.disabledText)
    }

    val nodeIcon = when {
        node.type == PathNodeType.CHEST -> Icons.Rounded.CardGiftcard
        node.status == PathNodeStatus.LOCKED -> Icons.Rounded.Lock
        node.status == PathNodeStatus.COMPLETED -> Icons.Rounded.Check
        node.type == PathNodeType.DEBUG_BOSS -> Icons.Rounded.BugReport
        node.type == PathNodeType.UNIT_EXAM -> Icons.Rounded.EmojiEvents
        node.type == PathNodeType.SM2_PRACTICE -> Icons.Rounded.Refresh
        else -> Icons.Rounded.PlayArrow
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .offset(x = offsetX),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (node.status == PathNodeStatus.ACTIVE) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceCard)
                    .border(2.dp, unitAccent, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (node.type == PathNodeType.CHEST) "ОТКРЫТЬ" else "НАЧАТЬ",
                    style = MonoTagTextStyle.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = unitAccent
                )
            }
        }

        Box(
            modifier = Modifier
                .size(if (node.status == PathNodeStatus.ACTIVE) 92.dp else 78.dp)
                .testTag("path_node_${node.id}"),
            contentAlignment = Alignment.Center
        ) {
            if (node.status == PathNodeStatus.ACTIVE) {
                CircularProgressIndicator(
                    progress = { unitProgressFraction.coerceIn(0.08f, 1f) },
                    modifier = Modifier.size(92.dp),
                    color = unitAccent,
                    trackColor = palette.borderSubtle,
                    strokeWidth = 5.dp,
                    strokeCap = StrokeCap.Round
                )
            }

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button
                    ) {
                        if (config.hapticFeedbackEnabled) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        onClick()
                    }
                    .semantics { contentDescription = "${nodeTypeLabelRu(node.type)} ${node.order}" }
            ) {
                // Bottom 3D tactile lip
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(width = 72.dp, height = 66.dp)
                        .clip(CircleShape)
                        .background(lipColor)
                )
                // Top face
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .size(width = 72.dp, height = 66.dp)
                        .graphicsLayer { translationY = pressTravel.toPx() }
                        .clip(CircleShape)
                        .background(bgColor)
                        .border(
                            width = if (isSelected) 3.dp else 2.dp,
                            color = if (isSelected) palette.textPrimary else lipColor,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = nodeIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun NodeActionPopoverCard(
    unit: TrackUnit,
    node: PathNode,
    nodeIndexInUnit: Int,
    unitAccent: Color,
    unitAccentLip: Color,
    onStartLesson: () -> Unit,
    onClaimChest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val totalInUnit = unit.nodes.size.coerceAtLeast(1)
    val isLocked = node.status == PathNodeStatus.LOCKED
    val isChest = node.type == PathNodeType.CHEST
    val isCompleted = node.status == PathNodeStatus.COMPLETED

    TactileCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        containerColor = palette.surfaceCard,
        borderColor = if (isLocked) palette.borderSubtle else unitAccent
    ) {
        Text(
            text = unit.titleRu,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.textPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${nodeTypeLabelRu(node.type)} ${nodeIndexInUnit + 1} из $totalInUnit",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )
        Spacer(Modifier.height(14.dp))
        when {
            isLocked -> {
                Chunky3DButton(
                    text = "ЗАВЕРШИТЕ ПРЕДЫДУЩИЙ ШАГ",
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            isChest && !isCompleted -> {
                Chunky3DButton(
                    text = "ОТКРЫТЬ СУНДУК +${HomePathViewModel.CHEST_XP_REWARD} XP",
                    onClick = onClaimChest,
                    containerColor = palette.accentGold,
                    lipColor = palette.accentGoldLip,
                    contentColor = palette.onAccentGold,
                    leadingIcon = Icons.Rounded.CardGiftcard,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            isChest && isCompleted -> {
                Chunky3DButton(
                    text = "НАГРАДА ПОЛУЧЕНА",
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            else -> {
                val xpHint = if (node.type == PathNodeType.DEBUG_BOSS || node.type == PathNodeType.UNIT_EXAM) "+25 XP" else "+15 XP"
                val label = if (isCompleted) "ПОВТОРИТЬ $xpHint" else "НАЧАТЬ $xpHint"
                Chunky3DButton(
                    text = label,
                    onClick = onStartLesson,
                    containerColor = unitAccent,
                    lipColor = unitAccentLip,
                    contentColor = Color(0xFF0A1419),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
internal fun UnitJumpDivider(
    unit: TrackUnit,
    onJumpHere: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val (accent, lip) = resolveUnitAccentPair(unit, palette)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), thickness = 2.dp, color = palette.borderSubtle)
            Text(
                text = "МОДУЛЬ ${unit.number} · ${unit.titleRu}",
                style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider(modifier = Modifier.weight(1f), thickness = 2.dp, color = palette.borderSubtle)
        }

        Chunky3DButton(
            text = "ПЕРЕЙТИ СЮДА?",
            onClick = onJumpHere,
            containerColor = palette.surfaceCard,
            lipColor = palette.borderSubtle,
            contentColor = accent,
            borderColor = accent,
            modifier = Modifier.fillMaxWidth(0.72f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UnitCheatSheetModal(
    unit: TrackUnit,
    onSpeak: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = TactileTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bgCanvas,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Шпаргалка модуля ${unit.number}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.textPrimary
            )
            Text(
                text = unit.titleRu,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(unit.cheatSheet, key = { it.term }) { entry: CheatSheetEntry ->
                    TactileCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.term,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.accentBlue
                                )
                                Text(
                                    text = entry.translationRu,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                            }
                            IconButton(
                                onClick = { onSpeak(entry.term) },
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .semantics { contentDescription = "Озвучить ${entry.term}" }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Озвучить",
                                    tint = palette.accentBlue
                                )
                            }
                        }
                        if (entry.code.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.codeSurface)
                                    .border(2.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = entry.code,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.5.sp
                                    ),
                                    color = palette.primaryGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
