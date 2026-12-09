package com.techenglish.app.feature.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.ErrorStateView
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.NumericCounterTextStyle
import com.techenglish.app.core.designsystem.NumericMetricTextStyle
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileSegmentedControl
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.categoryIconVector
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.domain.model.CategoryProgress
import com.techenglish.domain.model.DayActivity
import com.techenglish.domain.model.UserStats

@Composable
fun StatisticsScreen(
    onBack: () -> Unit,
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = TactileTheme.palette

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Статистика обучения",
                onBack = onBack
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
        ) {
            when (val current = state) {
                StatisticsUiState.Loading -> SkeletonListPlaceholder()
                is StatisticsUiState.Error -> ErrorStateView(message = current.message)
                is StatisticsUiState.Content -> StatisticsContent(stats = current.stats)
            }
        }
    }
}

@Composable
private fun StatisticsContent(
    stats: UserStats,
    modifier: Modifier = Modifier
) {
    val isDark = LocalTechInteractionConfig.current.isDarkTheme
    val palette = TactileTheme.palette
    var periodIdx by remember { mutableIntStateOf(2) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = navigationBarContentPadding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatKpiCard(
                        label = "Изучено слов",
                        value = "${stats.learnedWords} / ${stats.totalWords}",
                        icon = Icons.Rounded.School,
                        accent = palette.accentBlue,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        label = "Точность",
                        value = "${stats.accuracyPercent}%",
                        icon = Icons.Rounded.CheckCircle,
                        accent = palette.primaryGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatKpiCard(
                        label = "Серия дней",
                        value = "${stats.streakDays} дн.",
                        icon = Icons.Rounded.LocalFireDepartment,
                        accent = palette.accentGold,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        label = "Опыт и уровень",
                        value = "Ур.${stats.levelProgress.level} · ${stats.levelProgress.totalXp} XP",
                        icon = Icons.Rounded.Bolt,
                        accent = palette.accentPurple,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            TactileCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ежедневная цель", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            text = "${stats.dailyProgress.reviewedCardsToday} / ${stats.dailyProgress.dailyGoal} карточек",
                            style = NumericCounterTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            color = palette.primaryGreen
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated)
                            .border(1.dp, palette.borderSubtle, CircleShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(stats.dailyProgress.goalProgressFraction.coerceIn(0.04f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(palette.primaryGreen)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "Повторений всего: ${stats.reviewedTotal}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = "Статей: ${stats.completedDocsCount} • Сценариев: ${stats.completedScenariosCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        item {
            TactileCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Активность обучения", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        TactileSegmentedControl(
                            options = listOf("7Д", "30Д", "365Д"),
                            selectedIndex = periodIdx,
                            onSelect = { periodIdx = it },
                            compact = true
                        )
                    }

                    when (periodIdx) {
                        0 -> WeeklyBarChart(days = stats.weeklyActivity)
                        1 -> HeatmapGrid(days = stats.monthlyActivity, columns = 10, isDark = isDark)
                        else -> HeatmapGrid(days = stats.yearlyActivity.takeLast(48), columns = 12, isDark = isDark)
                    }
                }
            }
        }

        item {
            Text("Прогресс по категориям", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        }

        items(stats.categoryProgress, key = { it.categoryId }) { cat ->
            CategoryProgressRowCard(cat)
        }
    }
}

@Composable
private fun StatKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    TactileCard(contentPadding = PaddingValues(14.dp), modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Text(value, style = NumericMetricTextStyle, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
    }
}

@Composable
private fun WeeklyBarChart(days: List<DayActivity>) {
    val palette = TactileTheme.palette
    val maxCount = (days.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEach { day ->
            val ratio = (day.count.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (day.count > 0) "${day.count}" else "",
                    style = NumericCounterTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = palette.primaryGreen
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.52f)
                        .height((76f * ratio).dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(if (day.count > 0) palette.primaryGreen else palette.surfaceElevated)
                )
                Spacer(Modifier.height(4.dp))
                Text(day.dayLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun HeatmapGrid(days: List<DayActivity>, columns: Int, isDark: Boolean) {
    val palette = TactileTheme.palette
    val rows = days.chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        rows.forEach { rowDays ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                rowDays.forEach { day ->
                    val color = when {
                        day.count == 0 -> palette.surfaceElevated
                        day.count <= 3 -> if (isDark) TechColors.EmeraldContainerDark else TechColors.HeatmapLowLight
                        day.count <= 10 -> if (isDark) TechColors.EmeraldMid else TechColors.Emerald
                        else -> if (isDark) TechColors.Emerald else TechColors.HeatmapPeakLight
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.35f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(color)
                    )
                }
                repeat((columns - rowDays.size).coerceAtLeast(0)) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryProgressRowCard(cat: CategoryProgress) {
    val palette = TactileTheme.palette
    TactileCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = categoryIconVector(cat.categoryIcon),
                        contentDescription = null,
                        tint = palette.accentBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(cat.categoryName, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                }
                Text(
                    text = "${cat.learnedWords}/${cat.totalWords} (освоено ${cat.masteredWords})",
                    style = NumericCounterTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = palette.textSecondary
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceElevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(cat.progressFraction.coerceIn(0.03f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(palette.primaryGreen)
                )
            }
        }
    }
}
