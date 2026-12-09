package com.techenglish.app.feature.lesson

import com.techenglish.app.core.designsystem.TactileContract
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileOptionTile
import com.techenglish.app.core.designsystem.TactileOptionTileState
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.WordBankPill
import com.techenglish.app.core.designsystem.flatTactileLip
import com.techenglish.domain.model.LessonStep

const val LESSON_STEP_SELECT_TAG = "lesson_step_select_meaning"
const val LESSON_STEP_BUILD_TAG = "lesson_step_build_phrase"
const val LESSON_STEP_MATCH_TAG = "lesson_step_match_pairs"
const val LESSON_STEP_DEBUG_TAG = "lesson_step_debug_snippet"
const val LESSON_STEP_LISTEN_TAG = "lesson_step_listen_or_speak"
const val LESSON_STEP_EXPLAIN_TAG = "lesson_step_explain_code"
const val LESSON_AUDIO_SKIP_BUTTON_TAG = "lesson_audio_skip_button"
const val LESSON_LISTEN_INPUT_TAG = "lesson_listen_input"
const val LESSON_SPEAKER_BUTTON_TAG = "lesson_speaker_button"
const val LESSON_SLOW_SPEAKER_BUTTON_TAG = "lesson_slow_speaker_button"

@Composable
fun LessonStepContent(
    step: LessonStep,
    inputState: LessonInputState,
    verdictState: LessonVerdictState,
    onSelectOption: (Int) -> Unit,
    onTapBankToken: (Int) -> Unit,
    onRemoveAnswerToken: (Int) -> Unit,
    onSelectMatchLeft: (Int) -> Unit,
    onSelectMatchRight: (Int) -> Unit,
    onSpokenOrTypedTextChange: (String) -> Unit,
    onSpeak: (text: String, speed: Float) -> Unit,
    onToggleMic: () -> Unit,
    onSkipAudio: () -> Unit,
    onSubmitKeyboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (step) {
        is LessonStep.SelectMeaning -> SelectMeaningStepView(
            step = step,
            selectedIndex = inputState.selectedOptionIndex,
            verdictState = verdictState,
            onSelectOption = onSelectOption,
            onSpeak = { onSpeak(step.audioText, 1.0f) },
            modifier = modifier
        )

        is LessonStep.BuildPhrase -> BuildPhraseStepView(
            step = step,
            inputState = inputState,
            verdictState = verdictState,
            onTapBankToken = onTapBankToken,
            onRemoveAnswerToken = onRemoveAnswerToken,
            modifier = modifier
        )

        is LessonStep.MatchPairs -> MatchPairsStepView(
            inputState = inputState,
            onSelectLeft = onSelectMatchLeft,
            onSelectRight = onSelectMatchRight,
            modifier = modifier
        )

        is LessonStep.DebugSnippet -> DebugSnippetStepView(
            step = step,
            selectedIndex = inputState.selectedOptionIndex,
            verdictState = verdictState,
            onSelectOption = onSelectOption,
            modifier = modifier
        )

        is LessonStep.ListenOrSpeak -> ListenOrSpeakStepView(
            step = step,
            inputState = inputState,
            verdictState = verdictState,
            onTextChange = onSpokenOrTypedTextChange,
            onSpeakNormal = { onSpeak(step.targetText, 1.0f) },
            onSpeakSlow = { onSpeak(step.targetText, 0.7f) },
            onToggleMic = onToggleMic,
            onSkipAudio = onSkipAudio,
            onSubmitKeyboard = onSubmitKeyboard,
            modifier = modifier
        )

        is LessonStep.ExplainCode -> ExplainCodeStepView(
            step = step,
            selectedIndex = inputState.selectedOptionIndex,
            verdictState = verdictState,
            onSelectOption = onSelectOption,
            modifier = modifier
        )
    }
}

// =========================================================================
// 1. SelectMeaning
// =========================================================================

@Composable
private fun SelectMeaningStepView(
    step: LessonStep.SelectMeaning,
    selectedIndex: Int?,
    verdictState: LessonVerdictState,
    onSelectOption: (Int) -> Unit,
    onSpeak: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val locked = verdictState !is LessonVerdictState.Hidden

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(LESSON_STEP_SELECT_TAG),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StepHeaderTitle(title = "Выберите правильный перевод")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surfaceCard)
                .border(TactileContract.BorderWidth, palette.borderSubtle, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TactileSquareAudioButton(
                onClick = onSpeak,
                contentDescription = "Озвучить термин",
                modifier = Modifier.testTag(LESSON_SPEAKER_BUTTON_TAG)
            )
            Text(
                text = step.prompt,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }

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
// 2. BuildPhrase
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildPhraseStepView(
    step: LessonStep.BuildPhrase,
    inputState: LessonInputState,
    verdictState: LessonVerdictState,
    onTapBankToken: (Int) -> Unit,
    onRemoveAnswerToken: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val locked = verdictState !is LessonVerdictState.Hidden
    val isCodeLike = remember(step.targetTokens) {
        step.targetTokens.any { token ->
            token.contains("(") || token.contains(")") || token.contains("=") ||
                token.contains("_") || token.contains("{") || token.contains(";")
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(LESSON_STEP_BUILD_TAG),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StepHeaderTitle(title = "Соберите фразу")

        val mainTaskText = step.contextHintRu.ifBlank { step.prompt }
        val tagLabel = if (step.contextHintRu.isNotBlank()) "ПЕРЕВЕДИТЕ НА АНГЛИЙСКИЙ" else "ЗАДАНИЕ"
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceCard)
                .border(TactileContract.BorderWidth, palette.accentBlue, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = tagLabel,
                style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.accentBlue
            )
            Text(
                text = mainTaskText,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.textPrimary
            )
            if (step.contextHintRu.isNotBlank() &&
                step.prompt.isNotBlank() &&
                step.prompt != "Переведите на английский"
            ) {
                Text(
                    text = step.prompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }

        val zoneBorderColor = when (verdictState) {
            is LessonVerdictState.Correct -> palette.primaryGreen
            is LessonVerdictState.Wrong -> palette.dangerRed
            LessonVerdictState.Hidden -> palette.borderSubtle
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 124.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceCard)
                .border(TactileContract.BorderWidth, zoneBorderColor, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(44.dp)
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
            }

            if (inputState.selectedBankIndices.isEmpty()) {
                Text(
                    text = "Нажимайте на плитки ниже, чтобы собрать ответ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    inputState.selectedBankIndices.forEachIndexed { pos, bankIdx ->
                        val token = inputState.phraseBankTokens.getOrNull(bankIdx).orEmpty()
                        WordBankPill(
                            text = token,
                            isCodeToken = isCodeLike,
                            enabled = !locked,
                            onClick = { onRemoveAnswerToken(pos) },
                            modifier = Modifier.testTag("lesson_answer_token_$pos")
                        )
                    }
                }
            }
        }

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            inputState.phraseBankTokens.forEachIndexed { bankIdx, token ->
                val isPlaced = bankIdx in inputState.selectedBankIndices
                WordBankPill(
                    text = token,
                    isPlaced = isPlaced,
                    isCodeToken = isCodeLike,
                    enabled = !locked && !isPlaced,
                    onClick = { onTapBankToken(bankIdx) },
                    modifier = Modifier.testTag("lesson_bank_token_$bankIdx")
                )
            }
        }
    }
}

// =========================================================================
// 3. MatchPairs
// =========================================================================

@Composable
private fun MatchPairsStepView(
    inputState: LessonInputState,
    onSelectLeft: (Int) -> Unit,
    onSelectRight: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val rowCount = maxOf(inputState.matchLeftItems.size, inputState.matchRightItems.size)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(LESSON_STEP_MATCH_TAG),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StepHeaderTitle(title = "Сопоставьте пары")

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val leftText = inputState.matchLeftItems.getOrNull(row)
                    val rightText = inputState.matchRightItems.getOrNull(row)
                    val flash = inputState.matchFlashState

                    if (leftText != null) {
                        MatchPairTile(
                            text = leftText,
                            isSelected = inputState.selectedLeftIndex == row,
                            isMatched = row in inputState.matchedLeftIndices,
                            isFlashGreen = flash is MatchFlashState.Matched && flash.leftIndex == row,
                            isFlashRed = flash is MatchFlashState.Mismatch && flash.leftIndex == row,
                            onClick = { onSelectLeft(row) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lesson_match_left_$row")
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    if (rightText != null) {
                        MatchPairTile(
                            text = rightText,
                            isSelected = inputState.selectedRightIndex == row,
                            isMatched = row in inputState.matchedRightIndices,
                            isFlashGreen = flash is MatchFlashState.Matched && flash.rightIndex == row,
                            isFlashRed = flash is MatchFlashState.Mismatch && flash.rightIndex == row,
                            onClick = { onSelectRight(row) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lesson_match_right_$row")
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchPairTile(
    text: String,
    isSelected: Boolean,
    isMatched: Boolean,
    isFlashGreen: Boolean,
    isFlashRed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val config = LocalTechInteractionConfig.current
    val view = LocalView.current
    val duration = if (config.reduceMotionEnabled) 0 else 150

    val animatedAlpha by animateFloatAsState(
        targetValue = if (isMatched && !isFlashGreen) 0.35f else 1f,
        animationSpec = tween(duration),
        label = "match_tile_alpha"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isFlashGreen -> palette.correctTileSurface
            isFlashRed -> palette.wrongTileSurface
            isSelected -> palette.selectedTileSurface
            else -> palette.surfaceCard
        },
        animationSpec = tween(duration),
        label = "match_tile_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFlashGreen -> palette.primaryGreen
            isFlashRed -> palette.dangerRed
            isSelected -> palette.accentBlue
            else -> palette.borderSubtle
        },
        animationSpec = tween(duration),
        label = "match_tile_border"
    )
    val lipColor by animateColorAsState(
        targetValue = when {
            isFlashGreen -> palette.primaryGreenLip
            isFlashRed -> palette.dangerRedLip
            isSelected -> palette.accentBlueLip
            else -> palette.borderSubtle
        },
        animationSpec = tween(duration),
        label = "match_tile_lip"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressTravel by animateDpAsState(
        targetValue = if (isPressed && !isMatched) 3.dp else 0.dp,
        animationSpec = tween(if (config.reduceMotionEnabled) 0 else 70),
        label = "match_tile_press"
    )
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .alpha(animatedAlpha)
            .sizeIn(minWidth = 48.dp, minHeight = 60.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !isMatched,
                role = Role.Button
            ) {
                if (config.hapticFeedbackEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                onClick()
            }
            .flatTactileLip(lipColor = lipColor, cornerRadius = 14.dp, lipDepth = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 57.dp)
                .graphicsLayer { translationY = pressTravel.toPx() }
                .clip(shape)
                .background(bgColor)
                .border(TactileContract.BorderWidth, borderColor, shape)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal fun resolveChoiceTileState(
    index: Int,
    selectedIndex: Int?,
    correctIndex: Int,
    verdictState: LessonVerdictState
): TactileOptionTileState = when (verdictState) {
    LessonVerdictState.Hidden -> {
        if (index == selectedIndex) TactileOptionTileState.Selected
        else TactileOptionTileState.Default
    }

    is LessonVerdictState.Correct -> {
        if (index == correctIndex) TactileOptionTileState.Correct
        else TactileOptionTileState.Default
    }

    is LessonVerdictState.Wrong -> when (index) {
        correctIndex -> TactileOptionTileState.Correct
        selectedIndex -> TactileOptionTileState.Wrong
        else -> TactileOptionTileState.Default
    }
}
