package com.techenglish.app.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.NumericCounterTextStyle
import com.techenglish.app.core.designsystem.NumericMetricTextStyle
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.domain.model.DayActivity
import com.techenglish.domain.model.UserStats

@Composable
internal fun ProfileAnalyticsSection(
    stats: UserStats?,
    streakFallback: Int,
    yearlyFallback: List<DayActivity>,
    selectedPeriod: Int,
    onSelectPeriod: (Int) -> Unit
) {
    val isDark = LocalTechInteractionConfig.current.isDarkTheme
    val learnedStr = if (stats != null) "${stats.learnedWords} / ${stats.totalWords}" else "—"
    val accuracyStr = if (stats != null) "${stats.accuracyPercent}%" else "—"
    val streakStr = "${stats?.streakDays ?: streakFallback} дн."
    val reviewedStr = if (stats != null) "${stats.reviewedTotal}" else "—"

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileKpiTile(
                label = "Изучено слов",
                value = learnedStr,
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                tint = MaterialTheme.colorScheme.primary,
                badgeBg = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.weight(1f)
            )
            ProfileKpiTile(
                label = "Точность",
                value = accuracyStr,
                icon = Icons.Rounded.CheckCircle,
                tint = if (isDark) TechColors.Emerald else TechColors.EmeraldDark,
                badgeBg = if (isDark) TechColors.EmeraldContainerDark else TechColors.EmeraldContainerLight,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ProfileKpiTile(
                label = "Серия",
                value = streakStr,
                icon = Icons.Rounded.LocalFireDepartment,
                tint = if (isDark) TechColors.Amber else TechColors.AmberDark,
                badgeBg = if (isDark) TechColors.AmberContainerDark else TechColors.AmberContainerLight,
                modifier = Modifier.weight(1f)
            )
            ProfileKpiTile(
                label = "Повторений",
                value = reviewedStr,
                icon = Icons.Rounded.Bolt,
                tint = if (isDark) TechColors.Cyan else TechColors.CyanDark,
                badgeBg = if (isDark) TechColors.CyanContainerDark else TechColors.CyanContainerLight,
                modifier = Modifier.weight(1f)
            )
        }

        val yearly = stats?.yearlyActivity ?: yearlyFallback
        val weekly = stats?.weeklyActivity ?: yearly.takeLast(7)
        val monthly = stats?.monthlyActivity ?: yearly.takeLast(30)

        TactileCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Активность обучения", style = MaterialTheme.typography.titleMedium)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            listOf("7Д", "30Д", "365Д").forEachIndexed { idx, label ->
                                val active = selectedPeriod == idx
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                        .clickable { onSelectPeriod(idx) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = NumericCounterTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                        color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                when (selectedPeriod) {
                    0 -> UnifiedWeeklyBars(weekly)
                    1 -> UnifiedHeatmapCells(monthly.takeLast(30), columns = 10)
                    else -> UnifiedHeatmapCells(yearly.takeLast(48), columns = 12)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Меньше", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    listOf(0, 1, 2, 4).forEach { lvl ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(11.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(heatmapCellColor(lvl, isDark))
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Больше", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ProfileKpiTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    badgeBg: Color,
    modifier: Modifier = Modifier
) {
    TactileCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg, modifier = Modifier.size(28.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Text(value, style = NumericMetricTextStyle, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun UnifiedWeeklyBars(days: List<DayActivity>) {
    val maxCount = (days.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    Row(
        modifier = Modifier.fillMaxWidth().height(96.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEach { day ->
            val ratio = (day.count.toFloat() / maxCount.toFloat()).coerceIn(0.10f, 1f)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.50f)
                        .height((62f * ratio).dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(
                            if (day.count > 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    day.dayLabel.take(3),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun UnifiedHeatmapCells(days: List<DayActivity>, columns: Int) {
    val isDark = LocalTechInteractionConfig.current.isDarkTheme
    val padded = if (days.isEmpty()) List(columns * 4) { DayActivity(0L, "", 0, 0) } else days
    val rows = padded.chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        rows.forEach { rowDays ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                rowDays.forEach { day ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.4f)
                            .clip(RoundedCornerShape(3.dp))
                            .background(heatmapCellColor(day.intensityLevel, isDark))
                    )
                }
                repeat((columns - rowDays.size).coerceAtLeast(0)) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private fun heatmapCellColor(level: Int, isDark: Boolean): Color = when (level) {
    0 -> if (isDark) TechColors.HeatmapEmptyDark else TechColors.HeatmapEmptyLight
    1 -> if (isDark) TechColors.EmeraldContainerDark else TechColors.HeatmapLowLight
    2 -> if (isDark) TechColors.EmeraldMid else TechColors.Emerald
    3 -> if (isDark) TechColors.Emerald else TechColors.HeatmapPeakLight
    else -> if (isDark) TechColors.Emerald else TechColors.EmeraldDark
}
