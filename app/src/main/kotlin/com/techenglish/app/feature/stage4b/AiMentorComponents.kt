package com.techenglish.app.feature.stage4b

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techenglish.app.core.designsystem.FrostedLargeTitleTopBar
import com.techenglish.app.core.designsystem.LocalLiquidGlassPalette
import com.techenglish.app.core.designsystem.LocalShowGlassToast
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.ProfileAvatarButton
import com.techenglish.domain.model.AiInterviewTurn
import com.techenglish.domain.model.AiPrReviewFeedback

@Composable
internal fun AiMentorTopBar(
    state: AiMentorUiState,
    isScrolled: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onResetDialog: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    FrostedLargeTitleTopBar(
        compactTitle = "AI Ментор",
        isScrolled = isScrolled,
        leadingContent = {
            if (showBackButton) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = glass.elevated,
                        border = BorderStroke(1.dp, glass.border),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Назад",
                                tint = glass.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = glass.violetSoft,
                    border = BorderStroke(1.dp, glass.violet.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = glass.green,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "PII · ${state.remainingDailyQuota}/${state.dailyLimit}",
                            style = MonoTagTextStyle,
                            color = glass.violet
                        )
                    }
                }
            }
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onResetDialog,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = glass.elevated,
                        border = BorderStroke(1.dp, glass.border),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Новый диалог",
                                tint = glass.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                ProfileAvatarButton(
                    initial = "D",
                    onClick = onOpenProfile,
                    contentDescription = "Профиль и настройки"
                )
            }
        }
    )
}

@Composable
internal fun AiGlowCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = glass.cardSolid,
        border = BorderStroke(1.5.dp, glass.violet.copy(alpha = 0.45f)),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            glass.violet.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun AiTurnEvaluationCard(turn: AiInterviewTurn) {
    val glass = LocalLiquidGlassPalette.current
    AiGlowCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScoreProgressMetric(
                label = "English",
                score = turn.englishScore,
                accentColor = glass.green,
                modifier = Modifier.weight(1f)
            )
            ScoreProgressMetric(
                label = "Tech",
                score = turn.technicalScore,
                accentColor = glass.cyan,
                modifier = Modifier.weight(1f)
            )
        }

        if (turn.isFallback) {
            Text(
                text = "Резервный эвристический разбор" +
                    (turn.fallbackReason?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = glass.amber
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "ЧТО УСИЛИТЬ",
                style = MonoTagTextStyle,
                fontWeight = FontWeight.Bold,
                color = glass.textMuted
            )
            Text(
                text = turn.feedbackRu,
                style = MaterialTheme.typography.bodyMedium,
                color = glass.textPrimary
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
    val glass = LocalLiquidGlassPalette.current
    AiGlowCard {
        if (feedback.isFallback) {
            Text(
                text = "Резервный эвристический разбор" +
                    (feedback.fallbackReason?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = glass.amber
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Оценка тона:",
                style = MaterialTheme.typography.labelLarge,
                color = glass.violet
            )
            Text(
                text = feedback.toneAssessmentRu,
                style = MaterialTheme.typography.bodyMedium,
                color = glass.textPrimary
            )
        }

        if (feedback.keySuggestionsRu.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ЧТО УСИЛИТЬ",
                    style = MonoTagTextStyle,
                    fontWeight = FontWeight.Bold,
                    color = glass.textMuted
                )
                feedback.keySuggestionsRu.forEach { tip ->
                    Text(
                        text = "• $tip",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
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
private fun ScoreProgressMetric(
    label: String,
    score: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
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
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = glass.textPrimary
            )
            Text(
                text = "$clamped%",
                style = MonoTagTextStyle,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(glass.elevated)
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
    val glass = LocalLiquidGlassPalette.current
    val clipboardManager = LocalClipboardManager.current
    val showToast = LocalShowGlassToast.current

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = glass.elevated,
        border = BorderStroke(1.dp, glass.violet.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    style = MonoTagTextStyle,
                    fontWeight = FontWeight.ExtraBold,
                    color = glass.violet,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(text))
                        showToast("Скопировано", glass.violet)
                    },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Копировать",
                        tint = glass.cyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = glass.textPrimary,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    }
}

@Composable
internal fun AiMentorErrorBanner(
    message: String,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = glass.roseSoft,
        border = BorderStroke(1.dp, glass.rose.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = glass.rose,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = glass.textPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Скрыть ошибку",
                    tint = glass.rose,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun AiMentorBusyBanner(text: String) {
    val glass = LocalLiquidGlassPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = glass.violetSoft,
        border = BorderStroke(1.dp, glass.violet.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = glass.violet
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = glass.textPrimary
            )
        }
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
    val glass = LocalLiquidGlassPalette.current
    Surface(
        color = glass.glassBar,
        border = BorderStroke(1.dp, glass.border)
    ) {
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
                    color = glass.textMuted,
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
                    Surface(
                        shape = CircleShape,
                        color = if (isVoiceListening) glass.roseSoft else glass.elevated,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isVoiceListening) glass.roseBtn else glass.borderStrong
                        ),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Голосовой ввод",
                                tint = if (isVoiceListening) glass.rose else glass.violet,
                                modifier = Modifier.size(20.dp)
                            )
                        }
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
                            color = glass.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    minLines = 1,
                    maxLines = 3,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = glass.cardSolid,
                        unfocusedContainerColor = glass.cardSolid,
                        focusedBorderColor = glass.violet,
                        unfocusedBorderColor = glass.borderStrong,
                        focusedTextColor = glass.textPrimary,
                        unfocusedTextColor = glass.textPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )

                TactileVioletSendButton(
                    label = if (isBusy) "Отправка…" else submitLabel,
                    enabled = canSubmit,
                    isBusy = isBusy,
                    onClick = onSubmit
                )
            }
        }
    }
}

@Composable
private fun TactileVioletSendButton(
    label: String,
    enabled: Boolean,
    isBusy: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val lipDepth = 4.dp
    val pressTravel by animateDpAsState(
        targetValue = if (isPressed && enabled) 3.dp else 0.dp,
        animationSpec = tween(durationMillis = if (config.reduceMotionEnabled) 0 else 80),
        label = "ai_send_press"
    )
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.48f)
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    if (config.hapticFeedbackEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    onClick()
                }
            )
            .drawBehind {
                val lipPx = lipDepth.toPx()
                val radiusPx = 16.dp.toPx()
                drawRoundRect(
                    color = glass.violetLip,
                    topLeft = Offset(0f, lipPx),
                    size = Size(size.width, (size.height - lipPx).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            }
            .padding(bottom = lipDepth)
    ) {
        Row(
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 44.dp)
                .graphicsLayer { translationY = pressTravel.toPx() }
                .clip(shape)
                .background(Brush.verticalGradient(listOf(glass.violet, glass.violetBtn)))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = glass.violetInk
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = glass.violetInk,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
