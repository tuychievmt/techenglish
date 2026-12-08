package com.techenglish.app.feature.stage4b

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.LocalShowTactileToast
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.SegmentedPillToggle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileHeader
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.feature.stage3.OfflineModeBanner
import com.techenglish.domain.model.AiInterviewLevel
import com.techenglish.domain.model.AiInterviewRole

@Composable
fun AiMentorScreen(
    onBack: () -> Unit = {},
    onOpenSignIn: () -> Unit = {},
    explainPrompt: String? = null,
    showBackButton: Boolean = false,
    viewModel: AiMentorViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    LaunchedEffect(explainPrompt) {
        if (!explainPrompt.isNullOrBlank()) {
            viewModel.submitExplainMistake(explainPrompt)
        }
    }

    AiMentorContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onOpenSignIn = onOpenSignIn,
        onAcceptConsent = viewModel::acceptAiConsent,
        onSelectTab = viewModel::selectTab,
        onSelectRole = viewModel::selectRole,
        onSelectLevel = viewModel::selectLevel,
        onSubmitInterview = viewModel::submitInterviewAnswer,
        onSubmitPrReview = viewModel::submitPrReview,
        onNextQuestion = viewModel::advanceToNextQuestion,
        onDismissError = viewModel::dismissError,
        showBackButton = showBackButton
    )
}

@Composable
fun AiMentorContent(
    state: AiMentorUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onOpenSignIn: () -> Unit = {},
    onAcceptConsent: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onSelectRole: (AiInterviewRole) -> Unit,
    onSelectLevel: (AiInterviewLevel) -> Unit,
    onSubmitInterview: (String) -> Unit,
    onSubmitPrReview: (String) -> Unit,
    onNextQuestion: () -> Unit = {},
    onDismissError: () -> Unit = {},
    showBackButton: Boolean = false
) {
    val palette = TactileTheme.palette
    val showToast = LocalShowTactileToast.current

    var interviewInput by remember { mutableStateOf("") }
    var prDraftInput by remember { mutableStateOf("") }
    var isVoiceListening by remember { mutableStateOf(false) }
    var hiddenTurnIds by remember { mutableStateOf(emptySet<String>()) }
    var resetPrSeq by remember { mutableIntStateOf(-1) }

    val listState = rememberLazyListState()
    LaunchedEffect(state.interviewSubmitSuccessSeq) {
        if (state.interviewSubmitSuccessSeq > 0) {
            interviewInput = ""
            // Bring the answered question + its review into view instead of leaving the list mid-scroll.
            listState.animateScrollToItem(0)
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        isVoiceListening = false
        if (res.resultCode == Activity.RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val transcript = matches?.firstOrNull().orEmpty()
            if (transcript.isNotBlank()) {
                if (state.selectedTabIndex == 0) {
                    interviewInput = if (interviewInput.isBlank()) transcript else "$interviewInput $transcript"
                } else {
                    prDraftInput = if (prDraftInput.isBlank()) transcript else "$prDraftInput $transcript"
                }
            }
        }
    }

    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }

    val activeTurn = state.activeTurn?.takeIf { it.id !in hiddenTurnIds }
    val visibleTurns = remember(state.interviewTurns, hiddenTurnIds, activeTurn) {
        state.interviewTurns.filterNot { it.id in hiddenTurnIds || it.id == activeTurn?.id }
    }
    val mentorReady = state.isSignedIn && state.consentAccepted
    val awaitingNextQuestion = state.selectedTabIndex == 0 && activeTurn != null
    val visiblePrFeedback = if (state.prSubmitSuccessSeq > resetPrSeq) state.prReviewFeedback else null

    val activeInput = if (state.selectedTabIndex == 0) interviewInput else prDraftInput
    val trimmedLength = activeInput.trim().length
    val minRequiredLength = AI_MENTOR_MIN_CHARS

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { TactileSnackbarHost(snackbarHostState) },
        topBar = {
            AiMentorTopBar(
                state = state,
                // With fixed tabs the large header is gone, so the bar always shows the compact title.
                isScrolled = isScrolled || mentorReady,
                showBackButton = showBackButton,
                onBack = onBack,
                onResetDialog = {
                    hiddenTurnIds = state.interviewTurns.map { it.id }.toSet()
                    resetPrSeq = state.prSubmitSuccessSeq
                    interviewInput = ""
                    prDraftInput = ""
                    isVoiceListening = false
                    onDismissError()
                    onSelectRole(state.role)
                    showToast("Начат новый диалог", palette.accentPurple)
                },
                modifier = Modifier.statusBarsPadding()
            )
        },
        bottomBar = {
            if (state.consentAccepted && state.isSignedIn) {
                AiComposerBottomBar(
                    value = activeInput,
                    onValueChange = {
                        if (state.errorMessage != null) onDismissError()
                        if (state.selectedTabIndex == 0) interviewInput = it else prDraftInput = it
                    },
                    placeholder = if (state.selectedTabIndex == 0) {
                        "Ваш ответ на английском..."
                    } else {
                        "Черновик комментария к PR..."
                    },
                    canSubmit = trimmedLength >= minRequiredLength && !state.isBusy && !awaitingNextQuestion,
                    isBusy = state.isBusy,
                    isVoiceListening = isVoiceListening,
                    validationHint = when {
                        state.isBusy -> null
                        awaitingNextQuestion -> "Разберите ответ и нажмите «Следующий вопрос»"
                        trimmedLength < minRequiredLength ->
                            "Минимум $minRequiredLength ${ruCharsWord(minRequiredLength)} ($trimmedLength/$minRequiredLength)"
                        else -> null
                    },
                    submitLabel = if (state.selectedTabIndex == 0) "Отправить →" else "Проверить →",
                    onVoiceClick = {
                        if (isVoiceListening) {
                            isVoiceListening = false
                            showToast("Голосовой ввод остановлен", palette.textSecondary)
                        } else {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in English")
                            }
                            isVoiceListening = true
                            val launched = runCatching { speechLauncher.launch(intent) }.isSuccess
                            if (launched) {
                                showToast("Слушаю английскую речь…", palette.dangerRed)
                            } else {
                                isVoiceListening = false
                                showToast("Голосовой ввод недоступен на устройстве", palette.accentGold)
                            }
                        }
                    },
                    onSubmit = {
                        if (state.selectedTabIndex == 0) {
                            onSubmitInterview(interviewInput)
                        } else {
                            onSubmitPrReview(prDraftInput)
                        }
                    }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
        ) {
            // Banners sit above the list: inserting them as list items made LazyColumn keep its anchor
            // and push them (and the tabs) off-screen under the top bar.
            if (state.isOffline || state.errorMessage != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.isOffline) {
                        OfflineModeBanner("Офлайн-режим: AI-прокси работает онлайн; локальные тренажёры доступны без сети.")
                    }
                    state.errorMessage?.let { errMsg ->
                        AiMentorErrorBanner(message = errMsg, onDismiss = onDismissError)
                    }
                }
            }
            if (mentorReady) {
                // Tabs live outside the LazyColumn so they can never scroll or get clipped under the top bar.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.bgCanvas)
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (showBackButton) {
                        Text(
                            text = aiChargesLabel(state),
                            style = MonoTagTextStyle,
                            color = palette.accentPurple
                        )
                    }
                    SegmentedPillToggle(
                        options = listOf("Mock Interview", "Code / PR Reviewer"),
                        selectedIndex = state.selectedTabIndex,
                        onSelect = onSelectTab
                    )
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!mentorReady) {
                    item(key = "header") {
                        TactileHeader(title = "AI Ментор", subtitle = aiChargesLabel(state))
                    }
                }


                if (!state.isSignedIn) {
                    item {
                        TactileCard(
                            borderColor = palette.accentPurple,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Войдите в аккаунт для AI-ментора",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "AI Mock Interview и проверка PR-комментариев доступны после входа в облачный аккаунт.",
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
                    }
                    return@LazyColumn
                }

                if (!state.consentAccepted) {
                    item {
                        TactileCard(
                            borderColor = palette.accentPurple,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PrivacyTip,
                                        contentDescription = null,
                                        tint = palette.accentPurple
                                    )
                                    Text(
                                        text = "Согласие на обработку текста AI-прокси",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = palette.textPrimary
                                    )
                                }
                                Text(
                                    text = "• Запросы идут строго через серверный FastAPI-прокси (без API-ключей в приложении).\n" +
                                        "• Персональные данные профиля (email, username, ссылки) автоматически удаляются.\n" +
                                        "• Голосовой ввод распознаётся на устройстве — аудиозаписи НЕ сохраняются и не отправляются.\n" +
                                        "• Действует серверный дневной лимит (${state.dailyLimit} запросов/день).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                                Chunky3DButton(
                                    text = "Принять условия и включить AI-ментора",
                                    onClick = onAcceptConsent,
                                    containerColor = palette.accentPurple,
                                    lipColor = palette.accentPurpleLip,
                                    contentColor = palette.onAccentPurple,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    return@LazyColumn
                }

                if (state.selectedTabIndex == 0) {
                    item(key = "role_level") {
                        TactileCard(contentPadding = PaddingValues(vertical = 12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(AiInterviewRole.entries, key = { it.name }) { role ->
                                        val selected = state.role == role
                                        val shape = RoundedCornerShape(12.dp)
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(shape)
                                                .background(if (selected) palette.surfaceElevated else palette.bgCanvas)
                                                .border(2.dp, if (selected) palette.accentPurple else palette.borderSubtle, shape)
                                                .clickable(role = Role.Button) { onSelectRole(role) }
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = role.labelRu,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                                ),
                                                color = if (selected) palette.accentPurple else palette.textSecondary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AiInterviewLevel.entries.forEach { lvl ->
                                        val selected = state.level == lvl
                                        val shape = RoundedCornerShape(10.dp)
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(shape)
                                                .background(if (selected) palette.selectedTileSurface else palette.bgCanvas)
                                                .border(2.dp, if (selected) palette.accentBlue else palette.borderSubtle, shape)
                                                .clickable(role = Role.Button) { onSelectLevel(lvl) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = lvl.labelRu,
                                                style = MonoTagTextStyle,
                                                color = if (selected) palette.accentBlue else palette.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "question") {
                        TactileCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = palette.accentPurple,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.bgCanvas)
                                        .border(2.dp, palette.accentPurple, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "ВОПРОС ИНТЕРВЬЮЕРА · EN",
                                        style = MonoTagTextStyle,
                                        color = palette.accentPurple
                                    )
                                }
                                Text(
                                    text = state.currentQuestionEn,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }

                    if (state.isBusy) {
                        item(key = "busy_interview") {
                            AiMentorBusyBanner(text = "AI-ментор анализирует ваш ответ…")
                        }
                    }

                    activeTurn?.let { turn ->
                        item(key = "active_${turn.id}") {
                            AiTurnEvaluationCard(turn = turn)
                        }
                        item(key = "next_question") {
                            Chunky3DButton(
                                text = "СЛЕДУЮЩИЙ ВОПРОС",
                                onClick = onNextQuestion,
                                containerColor = palette.accentPurple,
                                lipColor = palette.accentPurpleLip,
                                contentColor = palette.onAccentPurple,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (visibleTurns.isNotEmpty()) {
                        item(key = "history_title") {
                            Text(
                                text = "ПРЕДЫДУЩИЕ ОТВЕТЫ",
                                style = MonoTagTextStyle,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                    items(visibleTurns, key = { it.id }) { turn ->
                        AiTurnEvaluationCard(turn = turn, showQuestion = true)
                    }
                } else {
                    item {
                        TactileCard(contentPadding = PaddingValues(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Code / PR Reviewer",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Введите черновик комментария к Pull Request в поле ниже — AI-ментор оценит тон и предложит более вежливую и точную формулировку.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }

                    if (state.isBusy) {
                        item(key = "busy_pr") {
                            AiMentorBusyBanner(text = "AI-ментор проверяет тон PR-комментария…")
                        }
                    }

                    visiblePrFeedback?.let { fb ->
                        item {
                            AiPrReviewEvaluationCard(feedback = fb)
                        }
                    }
                }
            }
        }
    }
}
