package com.techenglish.app.feature.listening

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.AudioControlBar
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileOptionTile
import com.techenglish.app.core.designsystem.TactileOptionTileState
import com.techenglish.app.core.designsystem.TactileSegmentedControl
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TtsVoiceStatusBanner
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.domain.model.ListeningMode

@Composable
fun ListeningScreen(
    onBack: () -> Unit,
    viewModel: ListeningViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val palette = TactileTheme.palette
    val modes = ListeningMode.entries
    val selectedModeIdx = modes.indexOf(state.mode).coerceAtLeast(0)

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Аудирование и произношение",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(navigationBarContentPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TtsVoiceStatusBanner(
                voiceStatus = voiceStatus,
                installIntentProvider = { viewModel.audioController.buildInstallTtsVoiceIntent() },
                onRecheck = { viewModel.audioController.recheckVoiceStatus() }
            )

            TactileSegmentedControl(
                options = modes.map { it.labelRu },
                selectedIndex = selectedModeIdx,
                onSelect = { idx -> viewModel.setMode(modes[idx]) },
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TactileChip(
                    label = "Термины + фразы",
                    selected = state.includePhrases,
                    onClick = { viewModel.setIncludePhrases(true) }
                )
                TactileChip(
                    label = "Только IT-термины",
                    selected = !state.includePhrases,
                    onClick = { viewModel.setIncludePhrases(false) }
                )
            }

            when {
                state.isLoading -> SkeletonListPlaceholder(itemCount = 3)
                state.isFinished -> {
                    TactileCard(contentPadding = PaddingValues(24.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.primaryGreen, modifier = Modifier.size(60.dp))
                            Text("Тренировка завершена!", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                            Text(
                                text = "Правильно: ${state.correctCount} из ${state.questions.size} • +${state.xpEarned} XP",
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.accentBlue
                            )
                            Chunky3DButton(
                                text = "Новая сессия аудирования",
                                onClick = { viewModel.startNewSession() },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Chunky3DButton(
                                text = "Назад",
                                onClick = onBack,
                                containerColor = palette.surfaceElevated,
                                lipColor = palette.borderSubtle,
                                contentColor = palette.textPrimary,
                                borderColor = palette.borderSubtle,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                state.currentQuestion == null -> {
                    EmptyStateView(
                        title = "Нет заданий для аудирования",
                        subtitle = "Попробуйте запустить новую сессию."
                    )
                }
                else -> {
                    val q = state.currentQuestion!!
                    val progress = ((state.currentIndex + 1).toFloat() / state.questions.size.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Задание ${state.currentIndex + 1} из ${state.questions.size}", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        Text(q.contextHintRu, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = palette.primaryGreen,
                        trackColor = palette.surfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )

                    TactileCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.Headphones, contentDescription = null, tint = palette.accentBlue, modifier = Modifier.size(36.dp))
                            Text(
                                text = if (state.mode == ListeningMode.CHOOSE) {
                                    "Прослушайте аудио и выберите верный вариант"
                                } else {
                                    "Прослушайте аудио и введите услышанный текст на английском"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                            AudioControlBar(
                                playbackState = playbackState,
                                onPlay = viewModel::playCurrentAudio,
                                onPause = { viewModel.audioController.pause() },
                                onReplay = { viewModel.audioController.replay() },
                                onStop = { viewModel.audioController.stop() },
                                onSpeedChange = { viewModel.audioController.setSpeed(it) }
                            )
                        }
                    }

                    if (state.mode == ListeningMode.CHOOSE) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            q.options.forEachIndexed { idx, option ->
                                val selected = state.selectedOption == option
                                val eval = state.evaluation
                                val tileState = when {
                                    eval != null && option == q.correctOption -> TactileOptionTileState.Correct
                                    eval != null && selected && !eval.isCorrect -> TactileOptionTileState.Wrong
                                    selected -> TactileOptionTileState.Selected
                                    else -> TactileOptionTileState.Default
                                }
                                TactileOptionTile(
                                    text = option,
                                    indexLabel = ('A' + idx).toString(),
                                    state = tileState,
                                    enabled = eval == null,
                                    onClick = { viewModel.onSelectOption(option) }
                                )
                            }
                        }
                    } else {
                        TactileTextField(
                            value = state.dictationInput,
                            onValueChange = viewModel::onDictationChange,
                            enabled = state.evaluation == null,
                            label = "Введите услышанную фразу на английском",
                            placeholder = "Type what you heard...",
                            supportingText = if (state.evaluation == null && state.dictationInput.isBlank()) {
                                "Прослушайте аудио и введите услышанный текст"
                            } else null,
                            singleLine = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val eval = state.evaluation
                    if (eval == null) {
                        val canCheck = if (state.mode == ListeningMode.CHOOSE) {
                            state.selectedOption != null
                        } else {
                            state.dictationInput.isNotBlank()
                        }
                        if (!canCheck && state.mode == ListeningMode.CHOOSE) {
                            Text("Выберите один из вариантов ответа выше", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                        Chunky3DButton(
                            text = "Проверить",
                            onClick = viewModel::submitCurrentAnswer,
                            enabled = canCheck,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        TactileCard(
                            containerColor = if (eval.isCorrect) palette.correctTileSurface else palette.wrongTileSurface,
                            borderColor = if (eval.isCorrect) palette.primaryGreen else palette.dangerRed,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (eval.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                                        contentDescription = null,
                                        tint = if (eval.isCorrect) palette.primaryGreen else palette.dangerRed
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (eval.isCorrect) {
                                            "Отлично! Совпадение ${eval.similarityPercent}% (+${eval.xpEarned} XP)"
                                        } else {
                                            "Попробуйте ещё раз — совпадение ${eval.similarityPercent}% (+${eval.xpEarned} XP)"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary
                                    )
                                }
                                Text("Оригинал (EN): ${q.audioText}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Text("Перевод (RU): ${q.translationRu}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                Chunky3DButton(
                                    text = "Следующее задание",
                                    onClick = viewModel::nextQuestion,
                                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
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
