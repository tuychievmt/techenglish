package com.techenglish.app.core.designsystem

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val TOP_STATS_TRACK_TAG = "top_stats_track"
const val TOP_STATS_XP_TAG = "top_stats_xp"
const val TOP_STATS_STREAK_TAG = "top_stats_streak"
const val TOP_STATS_AI_TAG = "top_stats_ai"

/**
 * 56.dp opaque top utility bar: active IT-track dropdown button on the left,
 * clickable XP, Streak fire, and AI-charges counters on the right (all >= 48.dp hitbox).
 */
@Composable
fun TopStatsBar(
    trackTitle: String,
    xp: Int,
    streakDays: Int,
    aiCharges: Int,
    onTrackClick: () -> Unit,
    onXpClick: () -> Unit,
    onStreakClick: () -> Unit,
    onAiChargesClick: () -> Unit,
    modifier: Modifier = Modifier,
    trackIcon: ImageVector = Icons.Rounded.Code
) {
    val palette = TactileTheme.palette

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(palette.bgCanvas)
            .drawBehind {
                val stroke = 2.dp.toPx()
                drawLine(
                    color = palette.borderSubtle,
                    start = Offset(0f, size.height - stroke * 0.5f),
                    end = Offset(size.width, size.height - stroke * 0.5f),
                    strokeWidth = stroke
                )
            }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .testTag(TOP_STATS_TRACK_TAG)
                .semantics { contentDescription = "Трек: $trackTitle" }
                .clickable(role = Role.Button, onClick = onTrackClick)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surfaceCard)
                    .border(TactileContract.BorderWidth, palette.accentBlue, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = trackIcon,
                    contentDescription = null,
                    tint = palette.accentBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = trackTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TopStatCounter(
                icon = Icons.Rounded.AutoAwesome,
                value = "$xp",
                tint = palette.accentBlue,
                contentDesc = "Опыт: $xp XP",
                testTag = TOP_STATS_XP_TAG,
                onClick = onXpClick
            )
            TopStatCounter(
                icon = Icons.Rounded.LocalFireDepartment,
                value = "$streakDays",
                tint = palette.accentGold,
                contentDesc = "Стрик: $streakDays",
                testTag = TOP_STATS_STREAK_TAG,
                onClick = onStreakClick
            )
            TopStatCounter(
                icon = Icons.Rounded.Bolt,
                value = "$aiCharges",
                tint = palette.accentPurple,
                contentDesc = "AI-заряды: $aiCharges",
                testTag = TOP_STATS_AI_TAG,
                onClick = onAiChargesClick
            )
        }
    }
}

@Composable
private fun TopStatCounter(
    icon: ImageVector,
    value: String,
    tint: Color,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .testTag(testTag)
            .semantics { contentDescription = contentDesc }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = value,
            style = NumericCounterTextStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold),
            color = tint,
            maxLines = 1,
            softWrap = false
        )
    }
}

fun techBottomBarItemTestTag(route: String): String = "tech_bottom_bar_item_$route"

@Immutable
data class TechBottomBarItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val contentDescription: String = label
)

fun defaultTechBottomBarItems(): List<TechBottomBarItem> = listOf(
    TechBottomBarItem(route = "path", label = "Путь", icon = Icons.Rounded.Route),
    TechBottomBarItem(route = "reference", label = "Справочник", icon = Icons.AutoMirrored.Rounded.MenuBook),
    TechBottomBarItem(route = "arena", label = "Арена", icon = Icons.Rounded.EmojiEvents),
    TechBottomBarItem(route = "mentor", label = "Ментор", icon = Icons.Rounded.SmartToy),
    TechBottomBarItem(route = "profile", label = "Профиль", icon = Icons.Rounded.Person)
)

/**
 * Full-width flat opaque bottom navigation bar (#131F24, top 2.dp #37464F border, navigationBarsPadding).
 * 5 equal slots; active icon highlighted with #1CB0F6 2.dp border and rgba(28,176,246,0.12) fill.
 */
@Composable
fun TechBottomBar(
    items: List<TechBottomBarItem>,
    selectedRoute: String?,
    onSelect: (TechBottomBarItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val activeIconShape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.bgCanvas)
            .drawBehind {
                val stroke = 2.dp.toPx()
                drawLine(
                    color = palette.borderSubtle,
                    start = Offset(0f, stroke * 0.5f),
                    end = Offset(size.width, stroke * 0.5f),
                    strokeWidth = stroke
                )
            }
            .navigationBarsPadding()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val selected = item.route == selectedRoute
            Column(
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minWidth = 48.dp, minHeight = 56.dp)
                    .testTag(techBottomBarItemTestTag(item.route))
                    .semantics { contentDescription = item.contentDescription }
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = {
                            if (config.hapticFeedbackEnabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                            onSelect(item)
                        }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 34.dp)
                        .clip(activeIconShape)
                        .then(
                            if (selected) {
                                Modifier
                                    .background(palette.accentBlueTint)
                                    .border(TactileContract.BorderWidth, palette.accentBlue, activeIconShape)
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (selected) palette.accentBlue else palette.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = if (selected) palette.textPrimary else palette.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
