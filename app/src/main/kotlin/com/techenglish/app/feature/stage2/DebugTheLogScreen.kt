package com.techenglish.app.feature.stage2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.ChameleonScenarioContainer
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.CodeTextStyle
import com.techenglish.app.core.designsystem.ComboStreakBanner
import com.techenglish.app.core.designsystem.JetBrainsMonoFontFamily
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileOptionTile
import com.techenglish.app.core.designsystem.TactileOptionTileState
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.rememberTechHaptics
import com.techenglish.domain.model.ChameleonThemeType

// =========================================================================
// ФТ-7.2 — Interactive «Debug the Log» Trainer Screen
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebugTheLogScreen(
    onBack: () -> Unit,
    viewModel: DebugTheLogViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberTechHaptics()
    val challenge = state.currentChallenge
    val palette = TactileTheme.palette

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Debug the Log · Тренажёр",
                onBack = onBack
            )
        }
    ) { padding ->
        if (challenge == null) return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(navigationBarContentPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ComboStreakBanner(comboState = state.comboStreak)

            ChameleonScenarioContainer(
                themeType = ChameleonThemeType.TERMINAL,
                headerTitle = challenge.stackKind,
                headerSubtitle = "Задача #${challenge.id} из ${state.challenges.size}"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = challenge.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TechColors.TerminalBodyFg
                    )
                    TactileCard(
                        containerColor = TechColors.TerminalDarkBg,
                        borderColor = palette.borderSubtle,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = challenge.rawLog,
                            style = CodeTextStyle,
                            color = TechColors.TerminalErrorRed
                        )
                    }
                }
            }

            Text(
                text = challenge.rootCauseQuestionRu,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )

            challenge.rootCauseOptions.forEachIndexed { idx, option ->
                val isSelected = state.selectedRootCause == option
                TactileOptionTile(
                    text = option,
                    indexLabel = ('A' + idx).toString(),
                    state = if (isSelected) TactileOptionTileState.Selected else TactileOptionTileState.Default,
                    enabled = state.evaluation == null,
                    onClick = {
                        haptics.onWordTap()
                        viewModel.selectRootCause(option)
                    }
                )
            }

            Text(
                text = challenge.reportPromptRu,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )

            TactileCard(
                containerColor = palette.surfaceElevated,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text(
                    text = state.selectedReportTokens.joinToString(" ").ifBlank {
                        "Нажимайте на фразы ниже, чтобы собрать баг-репорт для Jira / GitHub..."
                    },
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                challenge.reportTokens.forEach { token ->
                    val picked = token in state.selectedReportTokens
                    TactileChip(
                        label = token,
                        selected = picked,
                        onClick = {
                            if (state.evaluation == null) {
                                haptics.onWordTap()
                                viewModel.toggleReportToken(token)
                            }
                        }
                    )
                }
            }

            val eval = state.evaluation
            if (eval == null) {
                val canDiagnose = state.selectedRootCause != null && state.selectedReportTokens.isNotEmpty()
                if (!canDiagnose) {
                    Text(
                        text = "Выберите вероятную причину и хотя бы один фрагмент отчёта",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Chunky3DButton(
                        text = "Очистить",
                        onClick = viewModel::clearReportTokens,
                        containerColor = palette.surfaceElevated,
                        lipColor = palette.borderSubtle,
                        contentColor = palette.textPrimary,
                        borderColor = palette.borderSubtle,
                        modifier = Modifier.weight(1f)
                    )
                    Chunky3DButton(
                        text = "Проверить диагноз",
                        onClick = {
                            haptics.onWordTap()
                            viewModel.submitDiagnosis()
                        },
                        leadingIcon = Icons.Rounded.BugReport,
                        enabled = canDiagnose,
                        modifier = Modifier.weight(2f)
                    )
                }
            } else {
                TactileCard(
                    containerColor = if (eval.isFullySolved) palette.correctTileSurface else palette.wrongTileSurface,
                    borderColor = if (eval.isFullySolved) palette.primaryGreen else palette.dangerRed,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (eval.isFullySolved) "Отличный диагноз! +${eval.xpEarned} XP" else "Частичный результат (+${eval.xpEarned} XP)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Эталонный баг-репорт: ${eval.expectedReportEn}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                        Text(text = eval.explanationRu, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        Chunky3DButton(
                            text = "Следующий стектрейс →",
                            onClick = {
                                haptics.onWordTap()
                                viewModel.nextChallenge()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
