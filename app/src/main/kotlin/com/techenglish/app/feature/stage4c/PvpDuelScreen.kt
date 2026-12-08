package com.techenglish.app.feature.stage4c

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.tactileCardColors
import com.techenglish.app.core.designsystem.tactileTopAppBarColors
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

@OptIn(ExperimentalMaterial3Api::class)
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
            TopAppBar(
                title = { Text("1v1 PvP-дуэль (WebSockets)") },
                colors = tactileTopAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        snackbarHost = { TactileSnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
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
                        ElevatedCard(colors = tactileCardColors(), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = TechColors.AmberDark)
                                    Text("60-секундная дуэль разработчиков", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = "• 8 вопросов с сервера: перевод терминов, диагностика логов и фразы для Pull Request.\n" +
                                        "• Ожидание соперника — 15 секунд; если соперник не найден, предлагается тренировочный раунд без рейтинговых очков.\n" +
                                        "• При разрыве связи матч корректно завершается без зависания.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(onClick = onStartRanked, modifier = Modifier.fillMaxWidth()) {
                                    Text("Найти соперника (Рейтинговая 1v1)")
                                }
                                OutlinedButton(onClick = onStartTraining, modifier = Modifier.fillMaxWidth()) {
                                    Text("Тренировочный раунд (0 рейтинговых очков)")
                                }
                            }
                        }
                    }
                }

                PvpMatchState.SEARCHING -> {
                    item {
                        ElevatedCard(colors = tactileCardColors(), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Поиск соперника близкого ранга…", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Осталось ${state.matchmakingSecondsLeft} с до тренировочного режима",
                                    style = MonoTagTextStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(onClick = onStartTraining) {
                                        Text("Перейти к тренировке сейчас")
                                    }
                                    OutlinedButton(onClick = onDisconnect) {
                                        Text("Отмена")
                                    }
                                }
                            }
                        }
                    }
                }

                PvpMatchState.IN_PROGRESS -> {
                    val q = state.questions.getOrNull(state.currentQuestionIndex)
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${state.mode.labelRu} • Вопрос ${state.currentQuestionIndex + 1}/${state.questions.size} • Вы ${state.playerScore}:${state.opponentScore} Соперник",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("${state.roundSecondsLeft}s", style = MonoTagTextStyle, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (q != null) {
                        item {
                            ElevatedCard(colors = tactileCardColors(), modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("[${q.categoryTag}]", style = MonoTagTextStyle, color = MaterialTheme.colorScheme.primary)
                                    Text(q.promptEn, style = MaterialTheme.typography.titleMedium)
                                    q.options.forEachIndexed { idx, opt ->
                                        FilledTonalButton(
                                            onClick = { onSelectAnswer(idx) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(opt)
                                        }
                                    }
                                    HorizontalDivider()
                                    OutlinedButton(
                                        onClick = onDisconnect,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Завершить / Сдаться (Disconnect)")
                                    }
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
                        ElevatedCard(colors = tactileCardColors(), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (state.matchState == PvpMatchState.COMPLETED) "Матч завершён" else "Матч прерван (разрыв связи)",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(out?.summaryRu ?: "Счёт: ${state.playerScore}", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Рейтинговый XP: +${out?.rankedXpAwarded ?: 0} • Дельта рейтинга: ${out?.ratingDelta ?: 0}",
                                    style = MonoTagTextStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Button(onClick = onStartRanked, modifier = Modifier.fillMaxWidth()) {
                                    Text("Сыграть ещё раз")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
