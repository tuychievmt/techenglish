package com.techenglish.app.feature.stage4b

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.AuroraScreenContainer
import com.techenglish.app.core.designsystem.GlassCard
import com.techenglish.app.core.designsystem.LargeTitleHeader
import com.techenglish.app.core.designsystem.LocalLiquidGlassPalette
import com.techenglish.app.core.designsystem.LocalShowGlassToast
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.SegmentedPillToggle
import com.techenglish.app.core.designsystem.Tactile3DButton
import com.techenglish.app.core.designsystem.TactileButtonTone
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.navigation.LocalOpenProfileSheet
import com.techenglish.app.feature.stage3.OfflineModeBanner
import com.techenglish.domain.model.AiInterviewLevel
import com.techenglish.domain.model.AiInterviewRole

@Composable
fun AiMentorScreen(
    onBack: () -> Unit = {},
    viewModel: AiMentorViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    AiMentorContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onAcceptConsent = viewModel::acceptAiConsent,
        onSelectTab = viewModel::selectTab,
        onSelectRole = viewModel::selectRole,
        onSelectLevel = viewModel::selectLevel,
        onSubmitInterview = viewModel::submitInterviewAnswer,
        onSubmitPrReview = viewModel::submitPrReview,
        onDismissError = viewModel::dismissError
    )
}

@Composable
fun AiMentorContent(
    state: AiMentorUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onAcceptConsent: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onSelectRole: (AiInterviewRole) -> Unit,
    onSelectLevel: (AiInterviewLevel) -> Unit,
    onSubmitInterview: (String) -> Unit,
    onSubmitPrReview: (String) -> Unit,
    onDismissError: () -> Unit = {},
    showBackButton: Boolean = false
) {
    val glass = LocalLiquidGlassPalette.current
    val showToast = LocalShowGlassToast.current
    val openProfileSheet = LocalOpenProfileSheet.current

    var interviewInput by remember { mutableStateOf("") }
    var prDraftInput by remember { mutableStateOf("") }
    var isVoiceListening by remember { mutableStateOf(false) }
    var hiddenTurnIds by remember { mutableStateOf(emptySet<String>()) }
    var resetPrSeq by remember { mutableIntStateOf(-1) }

    LaunchedEffect(state.interviewSubmitSuccessSeq) {
        if (state.interviewSubmitSuccessSeq > 0) {
            interviewInput = ""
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

    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }

    val visibleTurns = remember(state.interviewTurns, hiddenTurnIds) {
        state.interviewTurns.filterNot { it.id in hiddenTurnIds }
    }
    val visiblePrFeedback = if (state.prSubmitSuccessSeq > resetPrSeq) state.prReviewFeedback else null

    val activeInput = if (state.selectedTabIndex == 0) interviewInput else prDraftInput
    val trimmedLength = activeInput.trim().length
    val minRequiredLength = AI_MENTOR_MIN_CHARS

    AuroraScreenContainer {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                AiMentorTopBar(
                    state = state,
                    isScrolled = isScrolled,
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
                        showToast("Начат новый диалог", glass.violet)
                    },
                    onOpenProfile = openProfileSheet
                )
            },
            bottomBar = {
                if (state.consentAccepted) {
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
                        canSubmit = trimmedLength >= minRequiredLength && !state.isBusy,
                        isBusy = state.isBusy,
                        isVoiceListening = isVoiceListening,
                        validationHint = if (!state.isBusy && trimmedLength < minRequiredLength) {
                            "Минимум $minRequiredLength символа ($trimmedLength/$minRequiredLength)"
                        } else null,
                        submitLabel = if (state.selectedTabIndex == 0) "Отправить →" else "Проверить →",
                        onVoiceClick = {
                            if (isVoiceListening) {
                                isVoiceListening = false
                                showToast("Голосовой ввод остановлен", glass.textSecondary)
                            } else {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in English")
                                }
                                isVoiceListening = true
                                val launched = runCatching { speechLauncher.launch(intent) }.isSuccess
                                if (launched) {
                                    showToast("Слушаю английскую речь…", glass.rose)
                                } else {
                                    isVoiceListening = false
                                    showToast("Голосовой ввод недоступен на устройстве", glass.amber)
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
                    .padding(padding)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = if (!state.consentAccepted) {
                        navigationBarContentPadding(top = 8.dp)
                    } else {
                        PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)
                    },
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LargeTitleHeader(
                            title = "AI Ментор",
                            subtitle = "PII-фильтр активен · квота ${state.remainingDailyQuota}/${state.dailyLimit}"
                        )
                    }

                    if (state.isOffline) {
                        item {
                            OfflineModeBanner("Офлайн-режим: AI-прокси работает онлайн; локальные тренажёры доступны без сети.")
                        }
                    }

                    state.errorMessage?.let { errMsg ->
                        item {
                            AiMentorErrorBanner(message = errMsg, onDismiss = onDismissError)
                        }
                    }

                    if (!state.consentAccepted) {
                        item {
                            GlassCard(
                                borderColor = glass.violet.copy(alpha = 0.40f),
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
                                            tint = glass.violet
                                        )
                                        Text(
                                            text = "Согласие на обработку текста AI-прокси (ФТ-8.3)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = glass.textPrimary
                                        )
                                    }
                                    Text(
                                        text = "• Запросы идут строго через серверный FastAPI-прокси (без API-ключей в приложении).\n" +
                                            "• Персональные данные профиля (email, username, ссылки) автоматически удаляются.\n" +
                                            "• Голосовой ввод распознаётся на устройстве — аудиозаписи НЕ сохраняются и не отправляются.\n" +
                                            "• Действует серверный дневной лимит (${state.dailyLimit} запросов/день).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.textSecondary
                                    )
                                    Tactile3DButton(
                                        text = "Принять условия и включить AI-ментора",
                                        tone = TactileButtonTone.VIOLET,
                                        onClick = onAcceptConsent,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                        return@LazyColumn
                    }

                    item {
                        SegmentedPillToggle(
                            options = listOf("Mock Interview", "Code / PR Reviewer"),
                            selectedIndex = state.selectedTabIndex,
                            onSelect = onSelectTab
                        )
                    }

                    if (state.selectedTabIndex == 0) {
                        item {
                            GlassCard(contentPadding = PaddingValues(vertical = 12.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(AiInterviewRole.entries, key = { it.name }) { role ->
                                            val selected = state.role == role
                                            Surface(
                                                onClick = { onSelectRole(role) },
                                                shape = RoundedCornerShape(50),
                                                color = if (selected) glass.violetSoft else glass.elevated,
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (selected) glass.violet.copy(alpha = 0.60f) else glass.border
                                                ),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Text(
                                                    text = role.labelRu,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) glass.violet else glass.textSecondary,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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
                                            Surface(
                                                onClick = { onSelectLevel(lvl) },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) glass.cyanSoft else glass.elevated,
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (selected) glass.cyan.copy(alpha = 0.55f) else glass.border
                                                ),
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Text(
                                                    text = lvl.labelRu,
                                                    style = MonoTagTextStyle,
                                                    color = if (selected) glass.cyan else glass.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                color = glass.cardSolid,
                                border = BorderStroke(1.5.dp, glass.violet.copy(alpha = 0.40f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    glass.violet.copy(alpha = 0.14f),
                                                    glass.cyan.copy(alpha = 0.06f)
                                                )
                                            )
                                        )
                                        .padding(16.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = glass.violetSoft,
                                            border = BorderStroke(1.dp, glass.violet.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "ВОПРОС ИНТЕРВЬЮЕРА · EN",
                                                style = MonoTagTextStyle,
                                                color = glass.violet,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = state.currentQuestionEn,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = glass.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (state.isBusy) {
                            item {
                                AiMentorBusyBanner(text = "AI-ментор анализирует ваш ответ…")
                            }
                        }

                        items(visibleTurns, key = { it.id }) { turn ->
                            AiTurnEvaluationCard(turn = turn)
                        }
                    } else {
                        item {
                            GlassCard(contentPadding = PaddingValues(16.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Code / PR Reviewer",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = glass.textPrimary
                                    )
                                    Text(
                                        text = "Введите черновик комментария к Pull Request в поле ниже — AI-ментор оценит тон и предложит более вежливую и точную формулировку.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = glass.textSecondary
                                    )
                                }
                            }
                        }

                        if (state.isBusy) {
                            item {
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
}
