package com.techenglish.app.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.LessonProgressBar
import com.techenglish.app.core.designsystem.MascotMood
import com.techenglish.app.core.designsystem.TactileOptionTile
import com.techenglish.app.core.designsystem.TactileOptionTileState
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TechMascotBadge
import com.techenglish.domain.model.LearningTrackId

const val ONBOARDING_FLOW_TAG = "onboarding_flow"
const val ONBOARDING_WELCOME_TITLE_RU = "Английский для разработчиков за 5 минут в день"

@Composable
fun OnboardingFlowScreen(
    onNavigateToLesson: (route: String) -> Unit,
    onNavigateToSignIn: () -> Unit,
    onNavigateToSaveProgress: () -> Unit,
    onNavigateToPath: () -> Unit,
    viewModel: OnboardingFlowViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is OnboardingFlowNavEvent.NavigateToLesson -> onNavigateToLesson(event.route)
                OnboardingFlowNavEvent.NavigateToSignIn -> onNavigateToSignIn()
                OnboardingFlowNavEvent.NavigateToSaveProgress -> onNavigateToSaveProgress()
                OnboardingFlowNavEvent.NavigateToPath -> onNavigateToPath()
            }
        }
    }
    BackHandler(enabled = state.mode == OnboardingFlowMode.FULL && state.step != OnboardingStep.WELCOME) {
        viewModel.goBack()
    }

    OnboardingFlowContent(
        state = state,
        onStart = viewModel::onContinue,
        onAlreadyHaveAccount = viewModel::onAlreadyHaveAccount,
        onBack = { viewModel.goBack() },
        onSelectTrack = viewModel::selectTrack,
        onSelectLevel = viewModel::selectLevel,
        onSelectGoal = viewModel::selectGoal,
        onSelectPace = viewModel::selectPace,
        onContinue = viewModel::onContinue
    )
}

@Composable
fun OnboardingFlowContent(
    state: OnboardingFlowUiState,
    onStart: () -> Unit,
    onAlreadyHaveAccount: () -> Unit,
    onBack: () -> Unit,
    onSelectTrack: (LearningTrackId) -> Unit,
    onSelectLevel: (EnglishLevelOption) -> Unit,
    onSelectGoal: (LearningGoalOption) -> Unit,
    onSelectPace: (DailyPaceOption) -> Unit,
    onContinue: () -> Unit
) {
    val palette = TactileTheme.palette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
            .testTag(ONBOARDING_FLOW_TAG)
    ) {
        when {
            state.isLoading -> Unit
            state.step == OnboardingStep.WELCOME -> WelcomeStep(onStart = onStart, onAlreadyHaveAccount = onAlreadyHaveAccount)
            else -> QuestionStep(
                state = state,
                onBack = onBack,
                onSelectTrack = onSelectTrack,
                onSelectLevel = onSelectLevel,
                onSelectGoal = onSelectGoal,
                onSelectPace = onSelectPace,
                onContinue = onContinue
            )
        }
    }
}

@Composable
private fun WelcomeStep(onStart: () -> Unit, onAlreadyHaveAccount: () -> Unit) {
    val palette = TactileTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        TechMascotBadge(mood = MascotMood.Happy, size = 112.dp)
        Spacer(Modifier.height(28.dp))
        Text(
            text = ONBOARDING_WELCOME_TITLE_RU,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Выбери IT-трек, ответь на 4 вопроса и пройди первый 2-минутный урок — без регистрации.",
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.weight(1f))
        Chunky3DButton(text = "НАЧАТЬ", onClick = onStart, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Chunky3DButton(
            text = "У МЕНЯ УЖЕ ЕСТЬ АККАУНТ",
            onClick = onAlreadyHaveAccount,
            modifier = Modifier.fillMaxWidth(),
            containerColor = palette.surfaceCard,
            lipColor = palette.borderSubtle,
            contentColor = palette.accentBlue,
            borderColor = palette.borderSubtle
        )
    }
}

@Composable
private fun QuestionStep(
    state: OnboardingFlowUiState,
    onBack: () -> Unit,
    onSelectTrack: (LearningTrackId) -> Unit,
    onSelectLevel: (EnglishLevelOption) -> Unit,
    onSelectGoal: (LearningGoalOption) -> Unit,
    onSelectPace: (DailyPaceOption) -> Unit,
    onContinue: () -> Unit
) {
    val palette = TactileTheme.palette
    val isTrackOnly = state.mode == OnboardingFlowMode.TRACK_ONLY
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (!isTrackOnly) {
            LessonProgressBar(
                progress = state.step.progressFraction,
                onClose = onBack,
                closeContentDescription = "Назад"
            )
            Spacer(Modifier.height(20.dp))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TechMascotBadge(mood = if (state.step == OnboardingStep.MOTIVATION) MascotMood.StreakFire else MascotMood.Thinking, size = 56.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = questionTitleRu(state.step, isTrackOnly),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.textPrimary
                )
            }
            Spacer(Modifier.height(4.dp))
            when (state.step) {
                OnboardingStep.TRACK -> LearningTrackId.entries.forEach { track ->
                    TactileOptionTile(
                        text = track.titleRu,
                        subtitle = track.onboardingHintRu,
                        onClick = { onSelectTrack(track) },
                        state = tileState(state.track == track),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OnboardingStep.LEVEL -> EnglishLevelOption.entries.forEach { level ->
                    TactileOptionTile(
                        text = level.labelRu,
                        onClick = { onSelectLevel(level) },
                        state = tileState(state.level == level),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OnboardingStep.GOAL -> LearningGoalOption.entries.forEach { goal ->
                    TactileOptionTile(
                        text = goal.labelRu,
                        onClick = { onSelectGoal(goal) },
                        state = tileState(state.goal == goal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OnboardingStep.PACE -> DailyPaceOption.entries.forEach { pace ->
                    TactileOptionTile(
                        text = pace.labelRu,
                        onClick = { onSelectPace(pace) },
                        state = tileState(state.pace == pace),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OnboardingStep.MOTIVATION -> MotivationCard(points = state.motivationPoints)
                OnboardingStep.WELCOME -> Unit
            }
        }
        Spacer(Modifier.height(12.dp))
        Chunky3DButton(
            text = continueLabelRu(state.step, isTrackOnly),
            onClick = onContinue,
            enabled = state.canContinue,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun MotivationCard(points: List<String>) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceCard, shape)
            .border(2.dp, palette.borderSubtle, shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        points.forEach { point ->
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = palette.primaryGreen,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(text = point, color = palette.textPrimary, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

private fun tileState(selected: Boolean): TactileOptionTileState =
    if (selected) TactileOptionTileState.Selected else TactileOptionTileState.Default

internal fun questionTitleRu(step: OnboardingStep, isTrackOnly: Boolean): String = when (step) {
    OnboardingStep.TRACK -> if (isTrackOnly) "В TechEnglish 4.0 появились IT-треки. Какой твой?" else "Какой IT-трек тебе ближе?"
    OnboardingStep.LEVEL -> "Как у тебя с техническим английским?"
    OnboardingStep.GOAL -> "Зачем тебе английский?"
    OnboardingStep.PACE -> "Сколько времени в день готов уделять?"
    OnboardingStep.MOTIVATION -> "Вот чего ты достигнешь за 30 дней"
    OnboardingStep.WELCOME -> ""
}

internal fun continueLabelRu(step: OnboardingStep, isTrackOnly: Boolean): String = when {
    isTrackOnly -> "ПЕРЕЙТИ К ПУТИ"
    step == OnboardingStep.MOTIVATION -> "НАЧАТЬ ПЕРВЫЙ УРОК"
    else -> "ДАЛЕЕ"
}
