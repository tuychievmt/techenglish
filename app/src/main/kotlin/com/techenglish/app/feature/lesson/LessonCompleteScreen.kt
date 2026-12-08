package com.techenglish.app.feature.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.MascotMood
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.NumericCounterTextStyle
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TechMascotBadge

const val LESSON_COMPLETE_SCREEN_TAG = "lesson_complete_screen"
const val LESSON_COMPLETE_CONTINUE_TAG = "lesson_complete_continue"

@Composable
fun LessonCompleteScreen(
    summary: LessonSummaryState,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val formattedTime = formatLessonDuration(summary.elapsedSeconds)

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag(LESSON_COMPLETE_SCREEN_TAG)
            .background(palette.bgCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            TechMascotBadge(
                mood = MascotMood.StreakFire,
                size = 96.dp,
                contentDescription = "Урок завершён"
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Урок пройден!",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.accentGold,
                textAlign = TextAlign.Center
            )

            if (summary.unitTitleRu.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = summary.unitTitleRu,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            if (summary.streakDays > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceCard)
                        .border(2.dp, palette.accentGold, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = palette.accentGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Стрик: ${summary.streakDays} дн.",
                        style = NumericCounterTextStyle,
                        color = palette.accentGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 3 Flat Tactile Metric Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LessonMetricCard(
                    label = "Всего XP",
                    value = "+${summary.totalXp}",
                    accentColor = palette.accentGold,
                    icon = Icons.Rounded.Bolt,
                    modifier = Modifier.weight(1f)
                )
                LessonMetricCard(
                    label = "Точность",
                    value = "${summary.accuracyPercent}%",
                    accentColor = palette.primaryGreen,
                    icon = Icons.Rounded.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
                LessonMetricCard(
                    label = "Время",
                    value = formattedTime,
                    accentColor = palette.accentBlue,
                    icon = Icons.Rounded.Timer,
                    modifier = Modifier.weight(1f)
                )
            }

            if (summary.xpBreakdown.comboBonusXp > 0 || summary.xpBreakdown.perfectBonusXp > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceCard)
                        .border(2.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (summary.xpBreakdown.comboBonusXp > 0) {
                        Text(
                            text = "Комбо: +${summary.xpBreakdown.comboBonusXp} XP",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentGold
                        )
                    }
                    if (summary.xpBreakdown.perfectBonusXp > 0) {
                        Text(
                            text = "Без ошибок: +${summary.xpBreakdown.perfectBonusXp} XP",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryGreen
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Chunky3DButton(
            text = "ПРОДОЛЖИТЬ",
            onClick = onContinue,
            containerColor = palette.primaryGreen,
            lipColor = palette.primaryGreenLip,
            contentColor = palette.onPrimaryGreen,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(LESSON_COMPLETE_CONTINUE_TAG)
        )
    }
}

@Composable
private fun LessonMetricCard(
    label: String,
    value: String,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .background(accentColor)
            .border(2.dp, accentColor, shape),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(),
            style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.bgCanvas,
            maxLines = 1,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceCard)
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = accentColor,
                maxLines = 1
            )
        }
    }
}

internal fun formatLessonDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
