package com.techenglish.app.feature.stage4b

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.LocalShowTactileToast
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.NumericCounterTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.domain.model.AiInterviewTurn
import com.techenglish.domain.model.AiPrReviewFeedback

@Composable
internal fun AiMentorTopBar(
    state: AiMentorUiState,
    isScrolled: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onResetDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    TactileTopBar(
        compactTitle = "AI Ментор",
        isScrolled = isScrolled,
        modifier = modifier,
        leadingContent = {
            if (showBackButton) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceCard)
                            .border(2.dp, palette.borderSubtle, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceCard)
                        .border(2.dp, palette.accentPurple, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = palette.accentGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = aiChargesLabel(state),
                        style = NumericCounterTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                        color = palette.accentPurple
                    )
                }
            }
        },
        trailingContent = {
            IconButton(
                onClick = onResetDialog,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceCard)
                        .border(2.dp, palette.borderSubtle, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Новый диалог",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    )
}

/** User-facing quota counter: «AI-заряды: 12/15». */
internal fun aiChargesLabel(state: AiMentorUiState): String =
    "AI-заряды: ${state.remainingDailyQuota}/${state.dailyLimit}"

/** Fallback notice without internal machine codes such as `gemini_http_error`. */
internal const val AI_FALLBACK_NOTICE_RU =
    "AI сейчас перегружен — показан упрощённый автоматический разбор. Оценка приблизительная."

@Composable
internal fun AiTactileCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = TactileTheme.palette
    TactileCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = palette.accentPurple,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
internal fun AiTurnEvaluationCard(turn: AiInterviewTurn, showQuestion: Boolean = false) {
    val palette = TactileTheme.palette
    AiTactileCard {
        if (showQuestion) {
            LabeledText(label = "ВОПРОС", text = turn.questionEn, emphasize = true)
        }
        LabeledText(label = "ВАШ ОТВЕТ", text = turn.userAnswerEn)
        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScoreProgressMetric(
                label = "English",
                score = turn.englishScore,
                accentColor = palette.primaryGreen,
                modifier = Modifier.weight(1f)
            )
            ScoreProgressMetric(
                label = "Tech",
                score = turn.technicalScore,
                accentColor = palette.accentBlue,
                modifier = Modifier.weight(1f)
            )
        }

        if (turn.isFallback) {
            Text(
                text = AI_FALLBACK_NOTICE_RU,
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentGold
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "ЧТО УСИЛИТЬ",
                style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.textSecondary
            )
            Text(
                text = turn.feedbackRu,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )
        }

        ImprovedPhrasingBlock(
            title = "КАК СКАЗАЛ БЫ SENIOR",
            text = turn.improvedAnswerEn
        )
    }
}

@Composable
internal fun AiPrReviewEvaluationCard(feedback: AiPrReviewFeedback) {
    val palette = TactileTheme.palette
    AiTactileCard {
        if (feedback.isFallback) {
            Text(
                text = AI_FALLBACK_NOTICE_RU,
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentGold
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Оценка тона:",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.accentPurple
            )
            Text(
                text = feedback.toneAssessmentRu,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary
            )
        }

        if (feedback.keySuggestionsRu.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ЧТО УСИЛИТЬ",
                    style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.textSecondary
                )
                feedback.keySuggestionsRu.forEach { tip ->
                    Text(
                        text = "• $tip",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        ImprovedPhrasingBlock(
            title = "КАК СКАЗАЛ БЫ SENIOR",
            text = feedback.improvedEnglishText
        )
    }
}

@Composable
private fun LabeledText(label: String, text: String, emphasize: Boolean = false) {
    val palette = TactileTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.textSecondary
        )
        Text(
            text = text,
            style = if (emphasize) {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            } else {
                MaterialTheme.typography.bodyMedium
            },
            color = palette.textPrimary
        )
    }
}

@Composable
private fun ScoreProgressMetric(
    label: String,
    score: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val clamped = score.coerceIn(0, 100)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                text = "$clamped%",
                style = NumericCounterTextStyle,
                color = accentColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(palette.bgCanvas)
                .border(1.dp, palette.borderSubtle, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped / 100f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
    }
}

@Composable
internal fun ImprovedPhrasingBlock(title: String, text: String) {
    val palette = TactileTheme.palette
    val clipboardManager = LocalClipboardManager.current
    val showToast = LocalShowTactileToast.current
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.bgCanvas)
            .border(2.dp, palette.borderSubtle, shape)
            .padding(start = 12.dp, top = 4.dp, bottom = 12.dp, end = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.accentPurple,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    clipboardManager.setText(AnnotatedString(text))
                    showToast("Скопировано", palette.accentPurple)
                },
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Копировать",
                    tint = palette.accentBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
            modifier = Modifier.padding(end = 8.dp)
        )
    }
}

@Composable
internal fun AiMentorErrorBanner(
    message: String,
    onDismiss: () -> Unit
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.wrongTileSurface)
            .border(2.dp, palette.dangerRed, shape)
            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = palette.dangerRed,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Скрыть ошибку",
                tint = palette.dangerRed,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun AiMentorBusyBanner(text: String) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.surfaceCard)
            .border(2.dp, palette.accentPurple, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = palette.accentPurple
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textPrimary
        )
    }
}

@Composable
internal fun AiComposerBottomBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    canSubmit: Boolean,
    isBusy: Boolean,
    isVoiceListening: Boolean,
    validationHint: String?,
    submitLabel: String,
    onVoiceClick: () -> Unit,
    onSubmit: () -> Unit
) {
    val palette = TactileTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.bgCanvas)
    ) {
        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (validationHint != null) {
                Text(
                    text = validationHint,
                    style = MonoTagTextStyle,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onVoiceClick,
                    enabled = !isBusy,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (isVoiceListening) palette.wrongTileSurface else palette.surfaceCard)
                            .border(
                                width = 2.dp,
                                color = if (isVoiceListening) palette.dangerRed else palette.borderSubtle,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Голосовой ввод",
                            tint = if (isVoiceListening) palette.dangerRed else palette.accentPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = !isBusy,
                    placeholder = {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    minLines = 1,
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.surfaceCard,
                        unfocusedContainerColor = palette.surfaceCard,
                        focusedBorderColor = palette.accentPurple,
                        unfocusedBorderColor = palette.borderSubtle,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )

                Chunky3DButton(
                    text = if (isBusy) "..." else submitLabel,
                    onClick = onSubmit,
                    enabled = canSubmit,
                    containerColor = palette.accentPurple,
                    lipColor = palette.accentPurpleLip,
                    contentColor = palette.onAccentPurple,
                    modifier = Modifier.sizeIn(minWidth = 96.dp, maxWidth = 132.dp)
                )
            }
        }
    }
}
