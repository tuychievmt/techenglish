package com.techenglish.app.feature.scenarios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.techenglish.app.core.designsystem.AudioControlBar
import com.techenglish.app.core.designsystem.ChameleonScenarioContainer
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.CodeTextStyle
import com.techenglish.app.core.designsystem.ComboStreakBanner
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.StatusBadge
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileOptionTile
import com.techenglish.app.core.designsystem.TactileOptionTileState
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.TtsVoiceStatusBanner
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.rememberTechHaptics
import com.techenglish.domain.model.ChameleonThemeType
import com.techenglish.domain.model.ExerciseType
import com.techenglish.domain.model.ScenarioChameleonRegistry

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScenarioExerciseScreen(
    onBack: () -> Unit,
    viewModel: ScenarioExerciseViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptics = rememberTechHaptics()
    val palette = TactileTheme.palette

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { TactileSnackbarHost(snackbarHostState) },
        topBar = {
            TactileTopBar(
                title = state.scenario?.type?.labelRu ?: "Тренажёр",
                onBack = onBack
            )
        }
    ) { padding ->
        if (state.isLoading) {
            SkeletonListPlaceholder(modifier = Modifier.padding(padding))
            return@Scaffold
        }
        val scenario = state.scenario
        if (scenario == null) {
            EmptyStateView(title = "Сценарий не найден", subtitle = "Вернитесь к списку.")
            return@Scaffold
        }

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
            val chameleonTheme = remember(scenario.type) {
                ScenarioChameleonRegistry.resolveForScenario(scenario.type)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(text = scenario.exerciseType.labelRu, containerColor = palette.surfaceElevated, contentColor = palette.accentBlue)
                StatusBadge(text = "CEFR ${scenario.difficulty}", containerColor = palette.surfaceElevated, contentColor = palette.accentPurple)
                StatusBadge(text = chameleonTheme.labelRu, containerColor = palette.surfaceElevated, contentColor = palette.textSecondary)
            }

            Text(scenario.title, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)

            ComboStreakBanner(comboState = state.comboState)

            TtsVoiceStatusBanner(
                voiceStatus = voiceStatus,
                installIntentProvider = { viewModel.audioController.buildInstallTtsVoiceIntent() },
                onRecheck = { viewModel.audioController.recheckVoiceStatus() }
            )

            ChameleonScenarioContainer(
                themeType = chameleonTheme,
                headerTitle = scenario.type.labelRu,
                headerSubtitle = "${scenario.type.labelRu} • ${scenario.exerciseType.labelRu}"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = scenario.promptRu,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (chameleonTheme == ChameleonThemeType.TERMINAL) TechColors.TerminalBodyFg else palette.textPrimary
                    )

                    if (scenario.exerciseType == ExerciseType.LISTENING_CHOICE) {
                        AudioControlBar(
                            playbackState = playbackState,
                            onPlay = viewModel::playPromptAudio,
                            onPause = { viewModel.audioController.pause() },
                            onReplay = { viewModel.audioController.replay() },
                            onStop = { viewModel.audioController.stop() },
                            onSpeedChange = { viewModel.audioController.setSpeed(it) }
                        )
                        if (state.submissionResult != null) {
                            Text("Расшифровка: «${scenario.prompt}»", style = MaterialTheme.typography.bodySmall, color = palette.accentPurple)
                        }
                    } else {
                        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = scenario.prompt,
                                style = if (chameleonTheme == ChameleonThemeType.TERMINAL) CodeTextStyle else MaterialTheme.typography.bodyLarge,
                                color = if (chameleonTheme == ChameleonThemeType.TERMINAL) TechColors.TerminalSuccessGreen else palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.speak(scenario.prompt) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Озвучить задание", tint = palette.accentBlue)
                            }
                        }
                    }
                }
            }

            when (scenario.exerciseType) {
                ExerciseType.SENTENCE_BUILD -> {
                    TactileCard(containerColor = palette.surfaceElevated, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Ваше предложение:", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                                if (state.selectedSentenceBlocks.isNotEmpty() && state.submissionResult == null) {
                                    TextButton(onClick = viewModel::clearSentenceBlocks) {
                                        Text("Сбросить", color = palette.accentBlue)
                                    }
                                }
                            }
                            if (state.selectedSentenceBlocks.isEmpty()) {
                                Text("Нажимайте на блоки ниже в правильном порядке...", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                            } else {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    state.selectedSentenceBlocks.forEach { idx ->
                                        val word = scenario.options.getOrNull(idx) ?: return@forEach
                                        TactileChip(label = word, selected = true, onClick = { viewModel.toggleSentenceBlock(idx) })
                                    }
                                }
                            }
                        }
                    }

                    Text("Доступные блоки:", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        scenario.options.forEachIndexed { idx, block ->
                            val used = idx in state.selectedSentenceBlocks
                            if (!used) {
                                TactileChip(
                                    label = block,
                                    selected = false,
                                    onClick = { if (state.submissionResult == null) viewModel.toggleSentenceBlock(idx) }
                                )
                            }
                        }
                    }
                }

                ExerciseType.FILL_BLANKS -> {
                    TactileTextField(
                        value = state.customBlankInput,
                        onValueChange = viewModel::onBlankInputChange,
                        enabled = state.submissionResult == null,
                        label = "Введите пропущенное слово или выберите ниже",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        scenario.options.forEach { option ->
                            TactileChip(
                                label = option,
                                selected = state.selectedOption == option,
                                onClick = { if (state.submissionResult == null) viewModel.selectOption(option) }
                            )
                        }
                    }
                }

                ExerciseType.TRANSLATION_CHOICE,
                ExerciseType.PHRASE_CHOICE,
                ExerciseType.INTERVIEW_ANSWER,
                ExerciseType.LISTENING_CHOICE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        scenario.options.forEachIndexed { idx, option ->
                            val isSelected = state.selectedOption == option
                            val result = state.submissionResult
                            val tileState = when {
                                result != null && option == scenario.solution -> TactileOptionTileState.Correct
                                result != null && isSelected && !result.isCorrect -> TactileOptionTileState.Wrong
                                isSelected -> TactileOptionTileState.Selected
                                else -> TactileOptionTileState.Default
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TactileOptionTile(
                                    text = option,
                                    indexLabel = ('A' + idx).toString(),
                                    state = tileState,
                                    enabled = result == null,
                                    onClick = { viewModel.selectOption(option) },
                                    modifier = Modifier.weight(1f)
                                )
                                if (scenario.exerciseType == ExerciseType.PHRASE_CHOICE ||
                                    scenario.exerciseType == ExerciseType.INTERVIEW_ANSWER
                                ) {
                                    IconButton(onClick = { viewModel.speak(option) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Озвучить вариант", tint = palette.accentBlue, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val result = state.submissionResult
            if (result == null) {
                Chunky3DButton(
                    text = "Проверить ответ",
                    onClick = {
                        haptics.onCorrectAnswer()
                        viewModel.submitAnswer()
                    },
                    enabled = state.canSubmit,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                TactileCard(
                    containerColor = if (result.isCorrect) palette.correctTileSurface else palette.wrongTileSurface,
                    borderColor = if (result.isCorrect) palette.primaryGreen else palette.dangerRed,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (result.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                                contentDescription = null,
                                tint = if (result.isCorrect) palette.primaryGreen else palette.dangerRed
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (result.isCorrect) "Верно! +${result.xpEarned} XP" else "Есть ошибка (+${result.xpEarned} XP за попытку)",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (result.isCorrect) palette.primaryGreen else palette.dangerRed
                            )
                        }

                        Text("Эталонный ответ:", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(result.expectedAnswer, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.speak(result.expectedAnswer) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Озвучить эталон", tint = palette.accentBlue)
                            }
                        }

                        Text("Разбор:", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        Text(result.explanationRu, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)

                        if (result.usefulExpressions.isNotEmpty()) {
                            HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                            Text("Полезные выражения:", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                            result.usefulExpressions.forEach { expr ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(expr.en, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                        Text("${expr.ru} • ${expr.context}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                    }
                                    Row {
                                        IconButton(onClick = { viewModel.speak(expr.en) }) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Озвучить", tint = palette.accentBlue, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { viewModel.saveUsefulExpression(expr) }) {
                                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = "В словарь", tint = palette.primaryGreen, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Chunky3DButton(
                                text = "Повторить",
                                onClick = viewModel::retry,
                                leadingIcon = Icons.Rounded.Refresh,
                                containerColor = palette.surfaceElevated,
                                lipColor = palette.borderSubtle,
                                contentColor = palette.textPrimary,
                                borderColor = palette.borderSubtle,
                                modifier = Modifier.weight(1f)
                            )
                            state.nextScenarioId?.let { nextId ->
                                Chunky3DButton(
                                    text = "Дальше",
                                    onClick = { viewModel.loadScenario(nextId) },
                                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
