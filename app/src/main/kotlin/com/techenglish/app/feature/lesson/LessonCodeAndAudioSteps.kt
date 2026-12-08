package com.techenglish.app.feature.lesson

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techenglish.app.core.designsystem.CodeSyntaxHighlighter
import com.techenglish.app.core.designsystem.CodeTextStyle
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileOptionTile
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.flatTactileLip
import com.techenglish.domain.model.LessonStep

// =========================================================================
// 4. DebugSnippet
// =========================================================================

@Composable
internal fun DebugSnippetStepView(
    step: LessonStep.DebugSnippet,
    selectedIndex: Int?,
    verdictState: LessonVerdictState,
    onSelectOption: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val locked = verdictState !is LessonVerdictState.Hidden

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(LESSON_STEP_DEBUG_TAG),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StepHeaderTitle(
            title = "Найдите и исправьте ошибку",
            badgeText = step.language,
            isBugBadge = true
        )

        TactileCodeBlock(
            code = step.buggyCode,
            language = step.language
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            step.options.forEachIndexed { index, option ->
                val tileState = resolveChoiceTileState(
                    index = index,
                    selectedIndex = selectedIndex,
                    correctIndex = step.correctIndex,
                    verdictState = verdictState
                )
                TactileOptionTile(
                    text = option,
                    indexLabel = "${index + 1}",
                    state = tileState,
                    enabled = !locked,
                    onClick = { onSelectOption(index) },
                    modifier = Modifier.testTag("lesson_option_$index")
                )
            }
        }
    }
}

// =========================================================================
// 5. ListenOrSpeak
// =========================================================================

@Composable
internal fun ListenOrSpeakStepView(
    step: LessonStep.ListenOrSpeak,
    inputState: LessonInputState,
    verdictState: LessonVerdictState,
    onTextChange: (String) -> Unit,
    onSpeakNormal: () -> Unit,
    onSpeakSlow: () -> Unit,
    onToggleMic: () -> Unit,
    onSkipAudio: () -> Unit,
    onSubmitKeyboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val locked = verdictState !is LessonVerdictState.Hidden
    val fieldShape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .testTag(LESSON_STEP_LISTEN_TAG),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StepHeaderTitle(title = "Аудирование и произношение")

        Text(
            text = step.prompt,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TactileSquareAudioButton(
                onClick = onSpeakNormal,
                contentDescription = "Прослушать",
                sizeDp = 72,
                modifier = Modifier.testTag(LESSON_SPEAKER_BUTTON_TAG)
            )
            TactileSlowAudioButton(
                onClick = onSpeakSlow,
                modifier = Modifier.testTag(LESSON_SLOW_SPEAKER_BUTTON_TAG)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceCard)
                .border(2.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = inputState.spokenOrTypedText,
                onValueChange = onTextChange,
                enabled = !locked,
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Введите или продиктуйте термин на английском",
                        color = palette.textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                textStyle = MaterialTheme.typography.titleSmall.copy(
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                ),
                shape = fieldShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.bgCanvas,
                    unfocusedContainerColor = palette.bgCanvas,
                    disabledContainerColor = palette.bgCanvas,
                    focusedBorderColor = palette.accentBlue,
                    unfocusedBorderColor = palette.borderSubtle,
                    cursorColor = palette.accentBlue,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmitKeyboard() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(LESSON_LISTEN_INPUT_TAG)
            )

            val micBg = if (inputState.isListening) palette.dangerRed else palette.surfaceElevated
            val micBorder = if (inputState.isListening) palette.dangerRed else palette.borderSubtle
            val micFg = if (inputState.isListening) palette.onDangerRed else palette.textPrimary
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(micBg)
                    .border(2.dp, micBorder, RoundedCornerShape(12.dp))
                    .clickable(enabled = !locked, role = Role.Button, onClick = onToggleMic)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (inputState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = micFg,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (inputState.isListening) "Остановить запись" else "Произнести вслух",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = micFg
                )
            }

            if (!inputState.speechError.isNullOrBlank()) {
                Text(
                    text = inputState.speechError,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.accentGold
                )
            }
        }

        if (step.canSkipAudio && !locked) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .testTag(LESSON_AUDIO_SKIP_BUTTON_TAG)
                    .clickable(role = Role.Button, onClick = onSkipAudio),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "НЕ МОГУ ГОВОРИТЬ СЕЙЧАС",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = palette.textSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

// =========================================================================
// 6. ExplainCode
// =========================================================================

@Composable
internal fun ExplainCodeStepView(
    step: LessonStep.ExplainCode,
    selectedIndex: Int?,
    verdictState: LessonVerdictState,
    onSelectOption: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val locked = verdictState !is LessonVerdictState.Hidden

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(LESSON_STEP_EXPLAIN_TAG),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StepHeaderTitle(
            title = "Что делает этот код?",
            badgeText = step.language,
            isBugBadge = false
        )

        TactileCodeBlock(
            code = step.codeSnippet,
            language = step.language
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            step.options.forEachIndexed { index, option ->
                val tileState = resolveChoiceTileState(
                    index = index,
                    selectedIndex = selectedIndex,
                    correctIndex = step.correctIndex,
                    verdictState = verdictState
                )
                TactileOptionTile(
                    text = option,
                    indexLabel = "${index + 1}",
                    state = tileState,
                    enabled = !locked,
                    onClick = { onSelectOption(index) },
                    modifier = Modifier.testTag("lesson_option_$index")
                )
            }
        }
    }
}

// =========================================================================
// Shared Flat Tactile Dark helpers
// =========================================================================

@Composable
internal fun StepHeaderTitle(
    title: String,
    badgeText: String? = null,
    isBugBadge: Boolean = false
) {
    val palette = TactileTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (!badgeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            val accent = if (isBugBadge) palette.dangerRed else palette.accentPurple
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceCard)
                    .border(2.dp, accent, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isBugBadge) Icons.Rounded.BugReport else Icons.Rounded.Code,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = badgeText,
                    style = MonoTagTextStyle.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
internal fun TactileCodeBlock(
    code: String,
    language: String,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val lines = remember(code) { code.lines() }
    val highlightedLines = remember(code, language) {
        lines.map { line ->
            CodeSyntaxHighlighter.highlightLine(
                line = line,
                languageSlug = language,
                isDark = true
            )
        }
    }
    val scrollState = rememberScrollState()
    LaunchedEffect(code) {
        scrollState.scrollTo(0)
    }
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.codeSurface)
            .border(2.dp, palette.borderSubtle, shape)
            .drawWithContent {
                drawContent()
                val borderPx = 2.dp.toPx()
                val innerHeight = (size.height - borderPx * 2f).coerceAtLeast(0f)
                if (scrollState.canScrollForward && innerHeight > 0f) {
                    val fadeWidth = 24.dp.toPx()
                    val left = (size.width - borderPx - fadeWidth).coerceAtLeast(borderPx)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, palette.codeSurface),
                            startX = left,
                            endX = size.width - borderPx
                        ),
                        topLeft = Offset(left, borderPx),
                        size = Size(fadeWidth, innerHeight)
                    )
                }
                if (scrollState.canScrollBackward && innerHeight > 0f) {
                    val fadeWidth = 16.dp.toPx()
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(palette.codeSurface, Color.Transparent),
                            startX = borderPx,
                            endX = borderPx + fadeWidth
                        ),
                        topLeft = Offset(borderPx, borderPx),
                        size = Size(fadeWidth, innerHeight)
                    )
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(2.dp)
                .horizontalScroll(scrollState)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            highlightedLines.forEachIndexed { idx, annotatedLine ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${idx + 1}".padStart(2, ' '),
                        style = CodeTextStyle.copy(fontSize = 13.sp, color = palette.textSecondary),
                        softWrap = false
                    )
                    Text(
                        text = annotatedLine,
                        style = CodeTextStyle.copy(fontSize = 13.sp),
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
internal fun TactileSquareAudioButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    sizeDp: Int = 56
) {
    val palette = TactileTheme.palette
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressTravel by animateDpAsState(
        targetValue = if (isPressed) 4.dp else 0.dp,
        animationSpec = tween(if (config.reduceMotionEnabled) 0 else 70),
        label = "audio_btn_press"
    )
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                if (config.hapticFeedbackEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                onClick()
            }
            .flatTactileLip(lipColor = palette.accentBlueLip, cornerRadius = 16.dp, lipDepth = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = sizeDp.dp, height = (sizeDp - 4).dp)
                .graphicsLayer { translationY = pressTravel.toPx() }
                .clip(shape)
                .background(palette.accentBlue),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = contentDescription,
                tint = palette.onAccentBlue,
                modifier = Modifier.size((sizeDp * 0.48f).dp)
            )
        }
    }
}

@Composable
internal fun TactileSlowAudioButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressTravel by animateDpAsState(
        targetValue = if (isPressed) 3.dp else 0.dp,
        animationSpec = tween(if (config.reduceMotionEnabled) 0 else 70),
        label = "slow_audio_btn_press"
    )
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .sizeIn(minWidth = 108.dp, minHeight = 56.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                if (config.hapticFeedbackEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                onClick()
            }
            .flatTactileLip(lipColor = palette.accentBlueLip, cornerRadius = 14.dp, lipDepth = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .sizeIn(minWidth = 108.dp, minHeight = 53.dp)
                .graphicsLayer { translationY = pressTravel.toPx() }
                .clip(shape)
                .background(palette.surfaceCard)
                .border(2.dp, palette.accentBlue, shape)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.SlowMotionVideo,
                contentDescription = null,
                tint = palette.accentBlue,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "0.7x",
                style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.accentBlue
            )
        }
    }
}
