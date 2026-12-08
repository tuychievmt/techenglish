package com.techenglish.app.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.LessonProgressBar
import com.techenglish.app.core.designsystem.TactileOptionTile
import com.techenglish.app.core.designsystem.TactileOptionTileState
import com.techenglish.app.core.designsystem.TactileTheme

/**
 * Temporary runner behind [LessonRoute] until Phase 4 ships `feature/lesson/LessonScreen`:
 * tactile tiles, verdict panel («Верно» / «Правильный ответ: …») and the 3D «ДАЛЬШЕ» button.
 */
@Composable
fun OnboardingLessonBridgeScreen(
    onFinished: (xpEarned: Int, streakDays: Int, isOnboarding: Boolean) -> Unit,
    onClose: () -> Unit,
    viewModel: OnboardingLessonBridgeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is LessonBridgeEvent.Finished -> onFinished(event.xpEarned, event.streakDays, event.isOnboarding)
                LessonBridgeEvent.Closed -> onClose()
            }
        }
    }
    OnboardingLessonBridgeContent(
        state = state,
        onClose = viewModel::close,
        onSelect = viewModel::select,
        onCheck = viewModel::check,
        onSkipAudio = viewModel::skipAudio,
        onNext = viewModel::next
    )
}

@Composable
fun OnboardingLessonBridgeContent(
    state: LessonBridgeUiState,
    onClose: () -> Unit,
    onSelect: (Int) -> Unit,
    onCheck: () -> Unit,
    onSkipAudio: () -> Unit,
    onNext: () -> Unit
) {
    val palette = TactileTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        LessonProgressBar(progress = state.progress, onClose = onClose, streak = state.combo)
        Spacer(Modifier.height(16.dp))
        val question = state.current
        when {
            state.errorMessage != null -> Text(text = state.errorMessage, color = palette.dangerRed)
            state.isLoading || question == null -> Box(Modifier.weight(1f))
            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) { QuestionBody(question = question, state = state, onSelect = onSelect) }
                Spacer(Modifier.height(12.dp))
                BottomPanel(question = question, state = state, onCheck = onCheck, onSkipAudio = onSkipAudio, onNext = onNext)
            }
        }
    }
}

@Composable
private fun QuestionBody(question: BridgeQuestion, state: LessonBridgeUiState, onSelect: (Int) -> Unit) {
    val palette = TactileTheme.palette
    Text(
        text = question.titleRu,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
        color = palette.textPrimary
    )
    if (question.prompt.isNotBlank()) {
        Text(text = question.prompt, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
    }
    question.code?.let { code -> CodeBlock(code = code, language = question.codeLanguage) }
    when (question.kind) {
        BridgeQuestionKind.SPEAK -> Text(
            text = question.correctText,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.accentBlue,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
        )
        BridgeQuestionKind.CHOICE -> question.options.forEachIndexed { index, option ->
            TactileOptionTile(
                text = option,
                onClick = { onSelect(index) },
                state = optionState(index, question, state),
                enabled = state.isAnswerCorrect == null,
                indexLabel = "${index + 1}",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CodeBlock(code: String, language: String?) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.codeSurface, shape)
            .border(2.dp, palette.borderSubtle, shape)
            .padding(12.dp)
    ) {
        language?.let { Text(text = it, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary) }
        Text(
            text = code,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            color = palette.textPrimary,
            modifier = Modifier.horizontalScroll(rememberScrollState())
        )
    }
}

@Composable
private fun BottomPanel(
    question: BridgeQuestion,
    state: LessonBridgeUiState,
    onCheck: () -> Unit,
    onSkipAudio: () -> Unit,
    onNext: () -> Unit
) {
    val palette = TactileTheme.palette
    val verdict = state.isAnswerCorrect
    if (verdict == null) {
        if (question.kind == BridgeQuestionKind.SPEAK) {
            Chunky3DButton(text = "Я ПРОИЗНЁС ВСЛУХ", onClick = onCheck, modifier = Modifier.fillMaxWidth())
            if (question.canSkipAudio) {
                TextButton(onClick = onSkipAudio, modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Не могу говорить сейчас", color = palette.accentBlue)
                }
            }
        } else {
            Chunky3DButton(
                text = "ПРОВЕРИТЬ",
                onClick = onCheck,
                enabled = state.selectedIndex != null,
                modifier = Modifier.fillMaxWidth()
            )
        }
        return
    }
    val accent = if (verdict) palette.primaryGreen else palette.dangerRed
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceCard, shape)
            .border(2.dp, accent, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = if (verdict) "Верно" else "Правильный ответ: ${question.correctText}",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = accent
        )
        if (question.explanation.isNotBlank()) {
            Text(text = question.explanation, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
        Chunky3DButton(
            text = "ДАЛЬШЕ",
            onClick = onNext,
            enabled = !state.isCompleting,
            containerColor = if (verdict) palette.primaryGreen else palette.dangerRed,
            lipColor = if (verdict) palette.primaryGreenLip else palette.dangerRedLip,
            contentColor = if (verdict) palette.onPrimaryGreen else palette.onDangerRed,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun optionState(index: Int, question: BridgeQuestion, state: LessonBridgeUiState): TactileOptionTileState {
    val verdict = state.isAnswerCorrect
    return when {
        verdict != null && index == question.correctIndex -> TactileOptionTileState.Correct
        verdict == false && index == state.selectedIndex -> TactileOptionTileState.Wrong
        verdict == null && index == state.selectedIndex -> TactileOptionTileState.Selected
        else -> TactileOptionTileState.Default
    }
}
