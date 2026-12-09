package com.techenglish.app.feature.lesson

import com.techenglish.app.core.designsystem.TactileContract
import com.techenglish.app.core.designsystem.TactileCaptionTextStyle
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.LessonProgressBar
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.domain.model.LessonStep

const val LESSON_CHECK_BUTTON_TAG = "lesson_check_button"
const val LESSON_RETRY_BADGE_TAG = "lesson_retry_badge"

@Composable
fun LessonScreen(
    onExit: () -> Unit,
    onLessonCompleted: (isOnboarding: Boolean, xpEarned: Int, streakDays: Int) -> Unit,
    onOpenSignIn: () -> Unit = {},
    viewModel: LessonViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.toggleMicListening()
        } else {
            viewModel.onSpeechError("Нет разрешения на микрофон. Можно ввести ответ с клавиатуры.")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopMedia()
        }
    }

    LessonScreenContent(
        state = state,
        onRequestExit = viewModel::requestExit,
        onDismissExit = viewModel::dismissExitDialog,
        onConfirmExit = {
            viewModel.stopMedia()
            viewModel.dismissExitDialog()
            onExit()
        },
        onRetryLoad = viewModel::loadLesson,
        onSelectOption = viewModel::onSelectOption,
        onTapBankToken = viewModel::onTapPhraseBankToken,
        onRemoveAnswerToken = viewModel::onRemoveAnswerToken,
        onSelectMatchLeft = viewModel::onSelectMatchLeft,
        onSelectMatchRight = viewModel::onSelectMatchRight,
        onSpokenOrTypedTextChange = viewModel::onSpokenOrTypedTextChange,
        onSpeak = viewModel::speakText,
        onToggleMic = {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission || state.inputState.isListening) {
                viewModel.toggleMicListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onSkipAudio = viewModel::skipAudioFor15Minutes,
        onCheckAnswer = viewModel::checkCurrentStep,
        onContinueAfterVerdict = viewModel::continueAfterVerdict,
        onAskWhyAi = viewModel::openAiExplainDialog,
        onRetryAiExplain = viewModel::retryAiExplain,
        onDismissAiDialog = viewModel::dismissAiExplainDialog,
        onOpenSignIn = {
            viewModel.dismissAiExplainDialog()
            viewModel.stopMedia()
            onOpenSignIn()
        },
        onCompleteContinue = {
            val summary = state.summary
            val onboarding = summary?.isOnboarding ?: state.isOnboarding
            val xpEarned = summary?.totalXp ?: 15
            val streakDays = (summary?.streakDays ?: 1).coerceAtLeast(1)
            onLessonCompleted(onboarding, xpEarned, streakDays)
        }
    )
}

@Composable
fun LessonScreenContent(
    state: LessonUiState,
    onRequestExit: () -> Unit,
    onDismissExit: () -> Unit,
    onConfirmExit: () -> Unit,
    onRetryLoad: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onTapBankToken: (Int) -> Unit,
    onRemoveAnswerToken: (Int) -> Unit,
    onSelectMatchLeft: (Int) -> Unit,
    onSelectMatchRight: (Int) -> Unit,
    onSpokenOrTypedTextChange: (String) -> Unit,
    onSpeak: (text: String, speed: Float) -> Unit,
    onToggleMic: () -> Unit,
    onSkipAudio: () -> Unit,
    onCheckAnswer: () -> Unit,
    onContinueAfterVerdict: () -> Unit,
    onAskWhyAi: () -> Unit,
    onRetryAiExplain: () -> Unit = {},
    onDismissAiDialog: () -> Unit,
    onOpenSignIn: () -> Unit = {},
    onCompleteContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette

    BackHandler(enabled = state.summary == null) {
        if (state.aiExplainDialog != null) {
            onDismissAiDialog()
        } else if (state.showExitDialog) {
            onDismissExit()
        } else {
            onRequestExit()
        }
    }

    val summary = state.summary
    if (summary != null) {
        LessonCompleteScreen(
            summary = summary,
            onContinue = onCompleteContinue,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
            .statusBarsPadding()
            .imePadding()
    ) {
        LessonProgressBar(
            progress = state.progressFraction,
            streak = state.comboCount,
            onClose = onRequestExit
        )

        if (state.isRetryStep) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .testTag(LESSON_RETRY_BADGE_TAG)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceCard)
                    .border(TactileContract.BorderWidth, palette.accentGold, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = palette.accentGold,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "ПОВТОР ОШИБКИ",
                    style = TactileCaptionTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.accentGold
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
        ) {
            when {
                state.isLoading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = palette.primaryGreen)
                        Text(
                            text = "Подготавливаем урок…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }

                state.errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Chunky3DButton(
                            text = "ПОПРОБОВАТЬ СНОВА",
                            onClick = onRetryLoad,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                state.currentStep != null -> {
                    val step = state.currentStep!!
                    key(state.currentStepIndex) {
                        if (step is LessonStep.ListenOrSpeak) {
                            LessonStepContent(
                                step = step,
                                inputState = state.inputState,
                                verdictState = state.verdictState,
                                onSelectOption = onSelectOption,
                                onTapBankToken = onTapBankToken,
                                onRemoveAnswerToken = onRemoveAnswerToken,
                                onSelectMatchLeft = onSelectMatchLeft,
                                onSelectMatchRight = onSelectMatchRight,
                                onSpokenOrTypedTextChange = onSpokenOrTypedTextChange,
                                onSpeak = onSpeak,
                                onToggleMic = onToggleMic,
                                onSkipAudio = onSkipAudio,
                                onSubmitKeyboard = {
                                    if (state.canCheckAnswer) onCheckAnswer()
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                LessonStepContent(
                                    step = step,
                                    inputState = state.inputState,
                                    verdictState = state.verdictState,
                                    onSelectOption = onSelectOption,
                                    onTapBankToken = onTapBankToken,
                                    onRemoveAnswerToken = onRemoveAnswerToken,
                                    onSelectMatchLeft = onSelectMatchLeft,
                                    onSelectMatchRight = onSelectMatchRight,
                                    onSpokenOrTypedTextChange = onSpokenOrTypedTextChange,
                                    onSpeak = onSpeak,
                                    onToggleMic = onToggleMic,
                                    onSkipAudio = onSkipAudio,
                                    onSubmitKeyboard = {
                                        if (state.canCheckAnswer) onCheckAnswer()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Check button OR Verdict Sheet
        if (state.verdictState !is LessonVerdictState.Hidden) {
            LessonVerdictSheet(
                verdictState = state.verdictState,
                onContinue = onContinueAfterVerdict,
                onAskWhyAi = onAskWhyAi
            )
        } else if (!state.isLoading && state.errorMessage == null && state.currentStep !is LessonStep.MatchPairs) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgCanvas)
            ) {
                HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Chunky3DButton(
                        text = "ПРОВЕРИТЬ",
                        onClick = onCheckAnswer,
                        enabled = state.canCheckAnswer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(LESSON_CHECK_BUTTON_TAG)
                    )
                }
            }
        }
    }

    if (state.showExitDialog) {
        LessonExitConfirmDialog(
            onStay = onDismissExit,
            onConfirmExit = onConfirmExit
        )
    }

    val aiExplain = state.aiExplainDialog
    if (aiExplain != null) {
        AiMistakeExplainDialog(
            state = aiExplain,
            onOpenSignIn = onOpenSignIn,
            onRetryAi = onRetryAiExplain,
            onDismiss = onDismissAiDialog
        )
    }
}
