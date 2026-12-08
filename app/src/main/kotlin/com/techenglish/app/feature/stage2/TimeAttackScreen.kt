package com.techenglish.app.feature.stage2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.ComboStreakBanner
import com.techenglish.app.core.designsystem.JetBrainsMonoFontFamily
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileOptionTile
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.rememberTechHaptics
import com.techenglish.domain.model.TimeAttackMode

// =========================================================================
// ФТ-7.5 — Time Attack / Speedrun Quiz Screen (60s Sprint)
// =========================================================================

@Composable
fun TimeAttackScreen(
    onBack: () -> Unit,
    viewModel: TimeAttackViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberTechHaptics()
    val palette = TactileTheme.palette

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Time Attack · 60 секунд",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(navigationBarContentPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!state.isRunning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeAttackMode.entries.forEach { mode ->
                        TactileChip(
                            label = mode.labelRu,
                            selected = state.selectedMode == mode,
                            onClick = { viewModel.selectMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                TactileCard(
                    containerColor = palette.selectedTileSurface,
                    borderColor = palette.accentBlue,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Личный рекорд (${state.selectedMode.labelRu}): ${state.personalBest} очков",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Отвечайте максимально быстро за 60 секунд! Серия правильных ответов увеличивает комбо-множитель.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                        Chunky3DButton(
                            text = if (state.isFinished) "Сыграть ещё раз" else "Старт (60 секунд)",
                            onClick = {
                                haptics.onWordTap()
                                viewModel.startRun()
                            },
                            leadingIcon = Icons.Rounded.PlayArrow,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                state.lastSavedRecord?.let { rec ->
                    TactileCard(
                        containerColor = palette.correctTileSurface,
                        borderColor = palette.primaryGreen,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Результат раунда: ${rec.score} очков (+${rec.xpEarned} XP)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Верных ответов: ${rec.correctCount} из ${rec.totalAnswered}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                if (state.leaderboard.isNotEmpty()) {
                    Text(
                        text = "Топ личных рекордов",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    state.leaderboard.take(5).forEachIndexed { idx, rec ->
                        TactileCard(
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("#${idx + 1} · ${rec.mode.labelRu}", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                Text(
                                    text = "${rec.score} очк. (${rec.correctCount}/${rec.totalAnswered})",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accentBlue
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val urgent = state.secondsLeft <= 10
                    TactileCard(
                        containerColor = if (urgent) palette.wrongTileSurface else palette.selectedTileSurface,
                        borderColor = if (urgent) palette.dangerRed else palette.accentBlue,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = if (urgent) palette.dangerRed else palette.accentBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${state.secondsLeft} с",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (urgent) palette.dangerRed else palette.accentBlue
                            )
                        }
                    }
                    Text(
                        text = "Счёт: ${state.score} · Верно: ${state.correctCount}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }

                LinearProgressIndicator(
                    progress = { (state.secondsLeft / 60f).coerceIn(0f, 1f) },
                    color = palette.primaryGreen,
                    trackColor = palette.surfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                )

                ComboStreakBanner(comboState = state.comboStreak)

                state.currentQuestion?.let { q ->
                    TactileCard(contentPadding = PaddingValues(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = q.promptSubtitleRu,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accentBlue
                            )
                            Text(
                                text = q.promptEn,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                        }
                    }

                    q.options.forEachIndexed { idx, option ->
                        TactileOptionTile(
                            text = option,
                            indexLabel = ('A' + idx).toString(),
                            onClick = {
                                if (option == q.correctOption) haptics.onCorrectAnswer() else haptics.onSwipe()
                                viewModel.answerOption(option)
                            }
                        )
                    }
                }
            }
        }
    }
}
