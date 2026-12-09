package com.techenglish.app.feature.onboarding

import com.techenglish.app.core.designsystem.TactileContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.MascotMood
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TechMascotBadge
import java.time.DayOfWeek
import java.time.LocalDate

const val FIRST_STREAK_TAG = "first_streak_celebration"

/** One cell of the Monday-first week strip under the streak counter. */
data class StreakWeekDay(val labelRu: String, val isToday: Boolean, val isDone: Boolean)

/** Week strip for the first streak: today (and the [streakDays] - 1 days before it, within this week) are done. */
fun buildStreakWeek(today: LocalDate, streakDays: Int): List<StreakWeekDay> {
    val monday = today.with(DayOfWeek.MONDAY)
    val labels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    val firstDone = today.minusDays((streakDays.coerceAtLeast(1) - 1).toLong())
    return labels.mapIndexed { index, label ->
        val day = monday.plusDays(index.toLong())
        StreakWeekDay(labelRu = label, isToday = day == today, isDone = !day.isAfter(today) && !day.isBefore(firstDone))
    }
}

fun streakTitleRu(streakDays: Int): String {
    val days = streakDays.coerceAtLeast(1)
    val word = when {
        days % 100 in 11..14 -> "дней"
        days % 10 == 1 -> "день"
        days % 10 in 2..4 -> "дня"
        else -> "дней"
    }
    return "$days $word в ударе!"
}

@Composable
fun FirstStreakCelebrationScreen(
    xpEarned: Int,
    streakDays: Int,
    onContinue: () -> Unit,
    today: LocalDate = LocalDate.now()
) {
    val palette = TactileTheme.palette
    val week = remember(today, streakDays) { buildStreakWeek(today, streakDays) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag(FIRST_STREAK_TAG),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        TechMascotBadge(mood = MascotMood.StreakFire, size = 112.dp)
        Spacer(Modifier.height(20.dp))
        Text(
            text = streakTitleRu(streakDays),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = palette.accentGold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Первый урок пройден: +$xpEarned XP",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum"
            ),
            color = palette.textPrimary
        )
        Spacer(Modifier.height(24.dp))
        WeekStrip(week)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Заходи завтра, чтобы не потерять стрик.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.weight(1f))
        Chunky3DButton(text = "ПРОДОЛЖИТЬ", onClick = onContinue, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun WeekStrip(week: List<StreakWeekDay>) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceCard, shape)
            .border(TactileContract.BorderWidth, palette.borderSubtle, shape)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        week.forEach { day ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = day.labelRu,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (day.isToday) FontWeight.ExtraBold else FontWeight.Medium
                    ),
                    color = if (day.isToday) palette.textPrimary else palette.textSecondary
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(if (day.isDone) palette.accentGold else palette.bgCanvas, CircleShape)
                        .border(TactileContract.BorderWidth, if (day.isDone) palette.accentGoldLip else palette.borderSubtle, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (day.isDone) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = palette.onAccentGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
