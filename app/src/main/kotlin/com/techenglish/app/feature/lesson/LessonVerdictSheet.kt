package com.techenglish.app.feature.lesson

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.TactileTheme

const val LESSON_VERDICT_SHEET_TAG = "lesson_verdict_sheet"
const val LESSON_VERDICT_CONTINUE_TAG = "lesson_verdict_continue"
const val LESSON_VERDICT_WHY_AI_TAG = "lesson_verdict_why_ai"
const val LESSON_EXIT_DIALOG_TAG = "lesson_exit_dialog"
const val LESSON_AI_DIALOG_TAG = "lesson_ai_dialog"

/**
 * Bottom tactile verdict panel sliding up after checking an answer.
 * Strictly opaque SurfaceCard (#1F2F37) with a crisp 3.dp top accent bar (green or red).
 */
@Composable
fun LessonVerdictSheet(
    verdictState: LessonVerdictState,
    onContinue: () -> Unit,
    onAskWhyAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val reduceMotion = LocalTechInteractionConfig.current.reduceMotionEnabled
    val duration = if (reduceMotion) 0 else 180

    AnimatedVisibility(
        visible = verdictState !is LessonVerdictState.Hidden,
        enter = slideInVertically(tween(duration)) { it } + fadeIn(tween(duration)),
        exit = slideOutVertically(tween(duration)) { it } + fadeOut(tween(duration)),
        modifier = modifier
    ) {
        when (verdictState) {
            LessonVerdictState.Hidden -> Unit

            is LessonVerdictState.Correct -> {
                val headline = if (verdictState.comboCount >= 5) {
                    "${verdictState.comboCount} подряд!"
                } else {
                    "Отлично!"
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(LESSON_VERDICT_SHEET_TAG)
                        .background(palette.surfaceCard)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.primaryGreen)
                            .padding(vertical = 2.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.primaryGreen,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = headline,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.primaryGreen
                            )
                        }
                        if (!verdictState.explanation.isNullOrBlank()) {
                            Text(
                                text = verdictState.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                        Chunky3DButton(
                            text = "ДАЛЬШЕ",
                            onClick = onContinue,
                            containerColor = palette.primaryGreen,
                            lipColor = palette.primaryGreenLip,
                            contentColor = palette.onPrimaryGreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(LESSON_VERDICT_CONTINUE_TAG)
                        )
                    }
                }
            }

            is LessonVerdictState.Wrong -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(LESSON_VERDICT_SHEET_TAG)
                        .background(palette.surfaceCard)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.dangerRed)
                            .padding(vertical = 2.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cancel,
                                    contentDescription = null,
                                    tint = palette.dangerRed,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = "Неверно",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.dangerRed
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.bgCanvas)
                                    .border(2.dp, palette.accentPurple, RoundedCornerShape(12.dp))
                                    .testTag(LESSON_VERDICT_WHY_AI_TAG)
                                    .clickable(role = Role.Button, onClick = onAskWhyAi)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.accentPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Почему? (AI)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.accentPurple
                                )
                            }
                        }

                        Text(
                            text = "Правильный ответ: ${verdictState.correctAnswer}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )

                        if (verdictState.explanation.isNotBlank()) {
                            Text(
                                text = verdictState.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }

                        Chunky3DButton(
                            text = "ПОНЯТНО",
                            onClick = onContinue,
                            containerColor = palette.dangerRed,
                            lipColor = palette.dangerRedLip,
                            contentColor = palette.onDangerRed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(LESSON_VERDICT_CONTINUE_TAG)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Flat Tactile Dark confirmation dialog shown on system Back or close (X).
 */
@Composable
fun LessonExitConfirmDialog(
    onStay: () -> Unit,
    onConfirmExit: () -> Unit
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(20.dp)

    Dialog(
        onDismissRequest = onStay,
        properties = DialogProperties(usePlatformDefaultWidth = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(LESSON_EXIT_DIALOG_TAG)
                .clip(shape)
                .background(palette.surfaceCard)
                .border(2.dp, palette.borderSubtle, shape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Выйти из урока?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.textPrimary
            )
            Text(
                text = "Прогресс этого урока не сохранится.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Chunky3DButton(
                    text = "ПРОДОЛЖИТЬ УРОК",
                    onClick = onStay,
                    containerColor = palette.primaryGreen,
                    lipColor = palette.primaryGreenLip,
                    contentColor = palette.onPrimaryGreen,
                    modifier = Modifier.fillMaxWidth()
                )
                Chunky3DButton(
                    text = "ВЫЙТИ",
                    onClick = onConfirmExit,
                    containerColor = palette.dangerRed,
                    lipColor = palette.dangerRedLip,
                    contentColor = palette.onDangerRed,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Compact Flat Tactile Dark AI mistake explainer dialog calling `POST /v1/ai/explain-mistake` inline.
 */
@Composable
fun AiMistakeExplainDialog(
    state: AiMistakeExplainState,
    onOpenSignIn: () -> Unit,
    onRetryAi: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(20.dp)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(LESSON_AI_DIALOG_TAG)
                .clip(shape)
                .background(palette.surfaceCard)
                .border(2.dp, palette.accentPurple, shape)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.accentPurple,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Разбор ошибки",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.textPrimary
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bgCanvas)
                    .border(2.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.userAnswer.isNotBlank()) {
                    Text(
                        text = "Ваш ответ: ${state.userAnswer}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.dangerRed
                    )
                }
                Text(
                    text = "Правильно: ${state.correctAnswer}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryGreen
                )
                if (state.explanation.isNotBlank()) {
                    Text(
                        text = state.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                }
            }

            when {
                state.isLoading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.bgCanvas)
                            .border(2.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = palette.accentPurple
                        )
                        Text(
                            text = "AI разбирает ошибку…",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }

                !state.aiExplanation.isNullOrBlank() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.bgCanvas)
                            .border(2.dp, palette.accentPurple, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = state.aiExplanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        state.whyWrong?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        state.rule?.let {
                            Text(
                                text = "Правило: $it",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentBlue
                            )
                        }
                        state.example?.let {
                            Text(
                                text = "Пример: $it",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        state.remainingQuota?.let { quota ->
                            Text(
                                text = "Осталось AI-запросов сегодня: $quota",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                state.isGuest -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.bgCanvas)
                            .border(2.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Войдите в аккаунт для подробных AI-разборов ошибок.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Chunky3DButton(
                            text = "ВОЙТИ В АККАУНТ",
                            onClick = onOpenSignIn,
                            containerColor = palette.accentPurple,
                            lipColor = palette.accentPurpleLip,
                            contentColor = palette.onAccentPurple,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                !state.errorMessage.isNullOrBlank() -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.bgCanvas)
                            .border(2.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accentGold,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Text(
                            text = "Повторить",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.accentBlue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button, onClick = onRetryAi)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Chunky3DButton(
                text = "ПОНЯТНО",
                onClick = onDismiss,
                containerColor = palette.surfaceElevated,
                lipColor = palette.borderSubtle,
                contentColor = palette.textPrimary,
                borderColor = palette.borderSubtle,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
