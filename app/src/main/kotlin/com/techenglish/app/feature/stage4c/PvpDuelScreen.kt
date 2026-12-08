package com.techenglish.app.feature.stage4c

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileOptionTile
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.feature.stage3.OfflineModeBanner
import com.techenglish.domain.model.PvpMatchState

@Composable
fun PvpDuelScreen(
    onBack: () -> Unit,
    viewModel: PvpDuelViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    BackHandler {
        viewModel.handleDisconnectGracefully()
        onBack()
    }

    PvpDuelContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = {
            viewModel.handleDisconnectGracefully()
            onBack()
        },
        onStartRanked = viewModel::startRankedSearch,
        onStartTraining = viewModel::startTrainingFallbackRound,
        onSelectAnswer = viewModel::submitAnswer,
        onDisconnect = viewModel::handleDisconnectGracefully
    )
}

@Composable
fun PvpDuelContent(
    state: PvpDuelUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onStartRanked: () -> Unit,
    onStartTraining: () -> Unit,
    onSelectAnswer: (Int) -> Unit,
    onDisconnect: () -> Unit
) {
    val palette = TactileTheme.palette
    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "1v1 PvP-дуэль",
                onBack = onBack
            )
        },
        snackbarHost = { TactileSnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding),
            contentPadding = navigationBarContentPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.isOffline) {
                item { OfflineModeBanner("Офлайн-режим: доступен тренировочный раунд без рейтинговых очков.") }
            }

            when (state.matchState) {
                PvpMatchState.IDLE -> {
                    item {
                        TactileCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = palette.accentGold)
                                    Text(
                                        text = "60-секундная дуэль разработчиков",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                }
                                Text(
                                    text = "• 8 вопросов: перевод терминов, диагностика логов и фразы для Pull Request.\n" +
                                        "• Ожидание соперника — 15 секунд; если соперник не найден, доступен тренировочный раунд.\n" +
                                        "• При потере связи матч завершается корректно.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                                Chunky3DButton(
                                    text = "Найти соперника (1v1)",
                                    onClick = onStartRanked,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Chunky3DButton(
                                    text = "Тренировочный раунд",
                                    onClick = onStartTraining,
                                    containerColor = palette.surfaceElevated,
                                    lipColor = palette.borderSubtle,
                                    contentColor = palette.textPrimary,
                                    borderColor = palette.borderSubtle,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                PvpMatchState.SEARCHING -> {
                    item {
                        TactileCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Поиск соперника близкого ранга…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Осталось ${state.matchmakingSecondsLeft} с до тренировочного режима",
                                    style = MonoTagTextStyle,
                                    color = palette.accentBlue
                                )
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = palette.accentBlue,
                                    trackColor = palette.surfaceElevated
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Chunky3DButton(
                                        text = "К тренировке",
                                        onClick = onStartTraining,
                                        containerColor = palette.accentBlue,
                                        lipColor = palette.accentBlueLip,
                                        contentColor = palette.onAccentBlue,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Chunky3DButton(
                                        text = "Отмена",
                                        onClick = onDisconnect,
                                        containerColor = palette.surfaceElevated,
                                        lipColor = palette.borderSubtle,
                                        contentColor = palette.textPrimary,
                                        borderColor = palette.borderSubtle,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                PvpMatchState.IN_PROGRESS -> {
                    val q = state.questions.getOrNull(state.currentQuestionIndex)
                    item {
                        TactileCard(
                            containerColor = palette.selectedTileSurface,
                            borderColor = palette.accentBlue,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${state.mode.labelRu} • Вопрос ${state.currentQuestionIndex + 1}/${state.questions.size} • Вы ${state.playerScore}:${state.opponentScore} Соперник",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = palette.accentBlue, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "${state.roundSecondsLeft}s",
                                        style = MonoTagTextStyle,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accentBlue
                                    )
                                }
                            }
                        }
                    }
                    if (q != null) {
                        item {
                            TactileCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = q.categoryTag,
                                        style = MonoTagTextStyle,
                                        color = palette.accentBlue,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(palette.selectedTileSurface)
                                            .border(1.5.dp, palette.accentBlue, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                    Text(
                                        text = q.promptEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                    q.options.forEachIndexed { idx, opt ->
                                        TactileOptionTile(
                                            text = opt,
                                            indexLabel = ('A' + idx).toString(),
                                            onClick = { onSelectAnswer(idx) }
                                        )
                                    }
                                    HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                                    Chunky3DButton(
                                        text = "Завершить дуэль",
                                        onClick = onDisconnect,
                                        leadingIcon = Icons.Rounded.Close,
                                        containerColor = palette.dangerRed,
                                        lipColor = palette.dangerRedLip,
                                        contentColor = palette.onDangerRed,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                PvpMatchState.COMPLETED,
                PvpMatchState.DISCONNECTED_FORFEIT,
                PvpMatchState.DISCONNECTED_OPPONENT_LEFT -> {
                    item {
                        val out = state.outcome
                        TactileCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (state.matchState == PvpMatchState.COMPLETED) "Матч завершён" else "Матч прерван (разрыв связи)",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = out?.summaryRu ?: "Счёт: ${state.playerScore}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                                Text(
                                    text = "Рейтинговый XP: +${out?.rankedXpAwarded ?: 0} • Дельта рейтинга: ${out?.ratingDelta ?: 0}",
                                    style = MonoTagTextStyle,
                                    color = palette.accentBlue
                                )
                                Chunky3DButton(
                                    text = "Сыграть ещё раз",
                                    onClick = onStartRanked,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
