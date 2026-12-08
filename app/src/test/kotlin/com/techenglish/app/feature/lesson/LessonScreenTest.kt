package com.techenglish.app.feature.lesson

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.techenglish.app.core.designsystem.LESSON_COMBO_BADGE_TAG
import com.techenglish.app.core.designsystem.LESSON_PROGRESS_CLOSE_TAG
import com.techenglish.app.core.designsystem.TactileDarkPalette
import com.techenglish.app.core.designsystem.TactileTheme4
import com.techenglish.app.core.designsystem.parseHexColor
import com.techenglish.app.feature.home.resolveUnitAccentPair
import com.techenglish.app.feature.onboarding.FIRST_STREAK_TAG
import com.techenglish.app.feature.onboarding.FirstStreakCelebrationScreen
import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonStep
import com.techenglish.domain.model.LessonXpBreakdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LessonScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `feature lesson files follow Flat Tactile Dark strictly without blur, shadow, or radialGradient`() {
        val lessonDir = listOf(
            File("src/main/kotlin/com/techenglish/app/feature/lesson"),
            File("app/src/main/kotlin/com/techenglish/app/feature/lesson")
        ).first { it.isDirectory }

        val files = lessonDir.listFiles { f -> f.extension == "kt" }.orEmpty()
        assertTrue("Expected lesson Kotlin files", files.isNotEmpty())
        for (file in files) {
            val content = file.readText()
            assertFalse("${file.name} must not use Modifier.blur", content.contains(".blur("))
            assertFalse("${file.name} must not use radialGradient", content.contains("radialGradient("))
            assertFalse("${file.name} must not use .shadow(", content.contains(".shadow("))
            assertFalse("${file.name} must not use LiquidGlass", content.contains("LiquidGlass"))
        }
    }

    @Test
    fun `renders SelectMeaning step, enables check on selection, and triggers TTS speaker`() {
        var spoken = ""
        var selectedOption = -1
        var checked = 0

        val step = LessonStep.SelectMeaning(
            wordId = 1,
            prompt = "Idempotency",
            audioText = "Idempotency",
            options = listOf("Идемпотентность", "Кэширование", "Шардирование", "Балансировка"),
            correctIndex = 0
        )
        var state by mutableStateOf(
            LessonUiState(
                isLoading = false,
                stepsQueue = listOf(LessonStepEntry(step)),
                initialStepCount = 1
            )
        )

        composeRule.setContent {
            TactileTheme4 {
                LessonScreenContent(
                    state = state,
                    onRequestExit = {},
                    onDismissExit = {},
                    onConfirmExit = {},
                    onRetryLoad = {},
                    onSelectOption = { idx ->
                        selectedOption = idx
                        state = state.copy(inputState = state.inputState.copy(selectedOptionIndex = idx))
                    },
                    onTapBankToken = {},
                    onRemoveAnswerToken = {},
                    onSelectMatchLeft = {},
                    onSelectMatchRight = {},
                    onSpokenOrTypedTextChange = {},
                    onSpeak = { text, _ -> spoken = text },
                    onToggleMic = {},
                    onSkipAudio = {},
                    onCheckAnswer = { checked++ },
                    onContinueAfterVerdict = {},
                    onAskWhyAi = {},
                    onDismissAiDialog = {},
                    onOpenSignIn = {},
                    onCompleteContinue = {}
                )
            }
        }

        composeRule.onNodeWithTag(LESSON_STEP_SELECT_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Idempotency").assertIsDisplayed()
        composeRule.onNodeWithTag(LESSON_CHECK_BUTTON_TAG).assertIsNotEnabled()

        composeRule.onNodeWithTag(LESSON_SPEAKER_BUTTON_TAG).performClick()
        assertEquals("Idempotency", spoken)

        composeRule.onNodeWithTag("lesson_option_0").performClick()
        assertEquals(0, selectedOption)
        composeRule.onNodeWithTag(LESSON_CHECK_BUTTON_TAG).assertIsEnabled().performClick()
        assertEquals(1, checked)
    }

    @Test
    fun `renders BuildPhrase step and moves WordBankPill to answer zone and back`() {
        val step = LessonStep.BuildPhrase(
            prompt = "Соберите фразу с термином «retry»",
            targetTokens = listOf("Add", "retry", "policy"),
            distractorTokens = listOf("delete", "cache"),
            explanation = "Add retry policy"
        )
        var state by mutableStateOf(
            LessonUiState(
                isLoading = false,
                stepsQueue = listOf(LessonStepEntry(step)),
                initialStepCount = 1,
                inputState = LessonInputState(
                    phraseBankTokens = listOf("Add", "retry", "policy", "delete", "cache")
                )
            )
        )

        composeRule.setContent {
            TactileTheme4 {
                LessonScreenContent(
                    state = state,
                    onRequestExit = {},
                    onDismissExit = {},
                    onConfirmExit = {},
                    onRetryLoad = {},
                    onSelectOption = {},
                    onTapBankToken = { idx ->
                        state = state.copy(
                            inputState = state.inputState.copy(
                                selectedBankIndices = state.inputState.selectedBankIndices + idx
                            )
                        )
                    },
                    onRemoveAnswerToken = { pos ->
                        val updated = state.inputState.selectedBankIndices.toMutableList().apply { removeAt(pos) }
                        state = state.copy(inputState = state.inputState.copy(selectedBankIndices = updated))
                    },
                    onSelectMatchLeft = {},
                    onSelectMatchRight = {},
                    onSpokenOrTypedTextChange = {},
                    onSpeak = { _, _ -> },
                    onToggleMic = {},
                    onSkipAudio = {},
                    onCheckAnswer = {},
                    onContinueAfterVerdict = {},
                    onAskWhyAi = {},
                    onDismissAiDialog = {},
                    onOpenSignIn = {},
                    onCompleteContinue = {}
                )
            }
        }

        composeRule.onNodeWithTag(LESSON_STEP_BUILD_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag("lesson_bank_token_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("lesson_answer_token_0").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(state.inputState.selectedBankIndices.isEmpty())
    }

    @Test
    fun `renders MatchPairs step with both columns and handles tile clicks`() {
        var leftClicked = -1
        var rightClicked = -1
        val step = LessonStep.MatchPairs(
            pairs = listOf(
                "Latency" to "Задержка",
                "Throughput" to "Пропускная способность",
                "Shard" to "Шард",
                "Cache" to "Кэш"
            )
        )
        val state = LessonUiState(
            isLoading = false,
            stepsQueue = listOf(LessonStepEntry(step)),
            initialStepCount = 1,
            inputState = LessonInputState(
                matchLeftItems = step.pairs.map { it.first },
                matchRightItems = step.pairs.map { it.second }.reversed()
            )
        )

        composeRule.setContent {
            TactileTheme4 {
                LessonScreenContent(
                    state = state,
                    onRequestExit = {}, onDismissExit = {}, onConfirmExit = {}, onRetryLoad = {},
                    onSelectOption = {}, onTapBankToken = {}, onRemoveAnswerToken = {},
                    onSelectMatchLeft = { leftClicked = it },
                    onSelectMatchRight = { rightClicked = it },
                    onSpokenOrTypedTextChange = {}, onSpeak = { _, _ -> }, onToggleMic = {},
                    onSkipAudio = {}, onCheckAnswer = {}, onContinueAfterVerdict = {},
                    onAskWhyAi = {}, onDismissAiDialog = {}, onOpenSignIn = {}, onCompleteContinue = {}
                )
            }
        }

        composeRule.onNodeWithTag(LESSON_STEP_MATCH_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag("lesson_match_left_0").performClick()
        composeRule.onNodeWithTag("lesson_match_right_3").performClick()
        assertEquals(0, leftClicked)
        assertEquals(3, rightClicked)
    }

    @Test
    fun `renders DebugSnippet and ExplainCode steps with code blocks and options`() {
        val debugStep = LessonStep.DebugSnippet(
            language = "Kotlin",
            buggyCode = "fun fecthData(): String = \"ok\"",
            options = listOf("Заменить fecthData на fetchData", "Удалить fun", "Добавить ;", "Ничего не менять"),
            correctIndex = 0,
            explanation = "Опечатка в имени функции"
        )
        val explainStep = LessonStep.ExplainCode(
            language = "Python",
            codeSnippet = "def retry(fn, times=3):\n    return fn()",
            options = listOf("Повторный вызов функции", "Удаление базы", "Сортировка массива", "Шифрование"),
            correctIndex = 0,
            explanation = "Функция-обёртка для ретрая"
        )
        var currentState by mutableStateOf(
            LessonUiState(
                isLoading = false,
                stepsQueue = listOf(LessonStepEntry(debugStep)),
                initialStepCount = 2
            )
        )

        composeRule.setContent {
            TactileTheme4 {
                LessonScreenContent(
                    state = currentState,
                    onRequestExit = {}, onDismissExit = {}, onConfirmExit = {}, onRetryLoad = {},
                    onSelectOption = {}, onTapBankToken = {}, onRemoveAnswerToken = {},
                    onSelectMatchLeft = {}, onSelectMatchRight = {}, onSpokenOrTypedTextChange = {},
                    onSpeak = { _, _ -> }, onToggleMic = {}, onSkipAudio = {}, onCheckAnswer = {},
                    onContinueAfterVerdict = {}, onAskWhyAi = {}, onDismissAiDialog = {},
                    onOpenSignIn = {}, onCompleteContinue = {}
                )
            }
        }

        composeRule.onNodeWithTag(LESSON_STEP_DEBUG_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Kotlin").assertIsDisplayed()

        currentState = currentState.copy(stepsQueue = listOf(LessonStepEntry(explainStep)))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LESSON_STEP_EXPLAIN_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Python").assertIsDisplayed()
    }

    @Test
    fun `renders ListenOrSpeak step with normal speaker, 0_7x slow button, and 15-min skip button`() {
        var lastSpeed = 0f
        var skipped = 0
        val step = LessonStep.ListenOrSpeak(
            prompt = "Послушайте и произнесите: Контейнер",
            targetText = "container",
            acceptableVariants = listOf("container"),
            canSkipAudio = true
        )
        val state = LessonUiState(
            isLoading = false,
            stepsQueue = listOf(LessonStepEntry(step)),
            initialStepCount = 1
        )

        composeRule.setContent {
            TactileTheme4 {
                LessonScreenContent(
                    state = state,
                    onRequestExit = {}, onDismissExit = {}, onConfirmExit = {}, onRetryLoad = {},
                    onSelectOption = {}, onTapBankToken = {}, onRemoveAnswerToken = {},
                    onSelectMatchLeft = {}, onSelectMatchRight = {}, onSpokenOrTypedTextChange = {},
                    onSpeak = { _, speed -> lastSpeed = speed },
                    onToggleMic = {},
                    onSkipAudio = { skipped++ },
                    onCheckAnswer = {}, onContinueAfterVerdict = {}, onAskWhyAi = {},
                    onDismissAiDialog = {}, onOpenSignIn = {}, onCompleteContinue = {}
                )
            }
        }

        composeRule.onNodeWithTag(LESSON_STEP_LISTEN_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(LESSON_SLOW_SPEAKER_BUTTON_TAG).performClick()
        assertEquals(0.7f, lastSpeed, 0.01f)

        composeRule.onNodeWithTag(LESSON_AUDIO_SKIP_BUTTON_TAG).performScrollTo().performClick()
        assertEquals(1, skipped)
    }

    @Test
    fun `verdict sheet shows combo banner on 5 streak and Why AI button on wrong answer`() {
        var askedAi = 0
        val step = LessonStep.SelectMeaning(
            wordId = 1,
            prompt = "Deadlock",
            audioText = "Deadlock",
            options = listOf("Взаимная блокировка", "Кэш"),
            correctIndex = 0
        )
        var state by mutableStateOf(
            LessonUiState(
                isLoading = false,
                stepsQueue = listOf(LessonStepEntry(step)),
                initialStepCount = 8,
                comboCount = 5,
                verdictState = LessonVerdictState.Correct(comboCount = 5)
            )
        )

        composeRule.setContent {
            TactileTheme4 {
                LessonScreenContent(
                    state = state,
                    onRequestExit = {}, onDismissExit = {}, onConfirmExit = {}, onRetryLoad = {},
                    onSelectOption = {}, onTapBankToken = {}, onRemoveAnswerToken = {},
                    onSelectMatchLeft = {}, onSelectMatchRight = {}, onSpokenOrTypedTextChange = {},
                    onSpeak = { _, _ -> }, onToggleMic = {}, onSkipAudio = {}, onCheckAnswer = {},
                    onContinueAfterVerdict = {},
                    onAskWhyAi = { askedAi++ },
                    onDismissAiDialog = {}, onOpenSignIn = {}, onCompleteContinue = {}
                )
            }
        }

        composeRule.onNodeWithTag(LESSON_COMBO_BADGE_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("5 подряд!").assertIsDisplayed()
        composeRule.onNodeWithText("ДАЛЬШЕ").assertIsDisplayed()

        state = state.copy(
            comboCount = 0,
            verdictState = LessonVerdictState.Wrong(
                correctAnswer = "Взаимная блокировка",
                explanation = "Два потока ждут ресурсы друг друга.",
                userAnswer = "Кэш",
                stepPrompt = "Deadlock",
                stepType = "SelectMeaning"
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Правильный ответ: Взаимная блокировка").assertIsDisplayed()
        composeRule.onNodeWithTag(LESSON_VERDICT_WHY_AI_TAG).assertIsDisplayed().performClick()
        assertEquals(1, askedAi)
        composeRule.onNodeWithText("ПОНЯТНО").assertIsDisplayed()
    }

    @Test
    fun `exit confirmation dialog and LessonCompleteScreen display expected copy and actions`() {
        var exitConfirmed = 0
        var completeContinued = 0
        val step = LessonStep.SelectMeaning(1, "API", "API", listOf("Интерфейс"), 0)
        var state by mutableStateOf(
            LessonUiState(
                isLoading = false,
                stepsQueue = listOf(LessonStepEntry(step)),
                initialStepCount = 1,
                showExitDialog = false
            )
        )

        composeRule.setContent {
            TactileTheme4 {
                LessonScreenContent(
                    state = state,
                    onRequestExit = { state = state.copy(showExitDialog = true) },
                    onDismissExit = { state = state.copy(showExitDialog = false) },
                    onConfirmExit = { exitConfirmed++ },
                    onRetryLoad = {}, onSelectOption = {}, onTapBankToken = {}, onRemoveAnswerToken = {},
                    onSelectMatchLeft = {}, onSelectMatchRight = {}, onSpokenOrTypedTextChange = {},
                    onSpeak = { _, _ -> }, onToggleMic = {}, onSkipAudio = {}, onCheckAnswer = {},
                    onContinueAfterVerdict = {}, onAskWhyAi = {}, onDismissAiDialog = {},
                    onOpenSignIn = {},
                    onCompleteContinue = { completeContinued++ }
                )
            }
        }

        composeRule.onNodeWithTag(LESSON_PROGRESS_CLOSE_TAG).performClick()
        composeRule.onNodeWithTag(LESSON_EXIT_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Выйти из урока?").assertIsDisplayed()
        composeRule.onNodeWithText("ВЫЙТИ").performClick()
        assertEquals(1, exitConfirmed)

        // Transition to LessonCompleteScreen
        state = state.copy(
            showExitDialog = false,
            summary = LessonSummaryState(
                totalXp = 41,
                xpBreakdown = LessonXpBreakdown(10, 16, 5, 10),
                accuracyPercent = 100,
                elapsedSeconds = 125,
                streakDays = 3,
                maxCombo = 8,
                unitTitleRu = "HTTP и REST",
                isOnboarding = false
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LESSON_COMPLETE_SCREEN_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Урок пройден!").assertIsDisplayed()
        composeRule.onNodeWithText("+41").assertIsDisplayed()
        composeRule.onNodeWithText("100%").assertIsDisplayed()
        composeRule.onNodeWithText("2:05").assertIsDisplayed()
        composeRule.onNodeWithTag(LESSON_COMPLETE_CONTINUE_TAG).performClick()
        assertEquals(1, completeContinued)
    }

    @Test
    fun `AiMistakeExplainDialog shows inline AI explanation for signed-in users and single sign-in button for guests`() {
        var signInClicks = 0
        var dialogState by mutableStateOf(
            AiMistakeExplainState(
                stepType = "SelectMeaning",
                stepPrompt = "Latency",
                userAnswer = "Шард",
                correctAnswer = "Задержка",
                explanation = "«Latency» переводится как «Задержка».",
                aiExplanation = "Latency — это время отклика от запроса до ответа.",
                remainingQuota = 14
            )
        )

        composeRule.setContent {
            TactileTheme4 {
                AiMistakeExplainDialog(
                    state = dialogState,
                    onOpenSignIn = { signInClicks++ },
                    onRetryAi = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag(LESSON_AI_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Latency — это время отклика от запроса до ответа.").assertIsDisplayed()

        dialogState = dialogState.copy(isGuest = true, aiExplanation = null, remainingQuota = null)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("«Latency» переводится как «Задержка».").assertIsDisplayed()
        composeRule.onNodeWithText("ВОЙТИ В АККАУНТ").performClick()
        assertEquals(1, signInClicks)
    }

    @Test
    fun `onboarding LessonComplete shows completion summary and invokes continue callback`() {
        var continued = 0
        val state = LessonUiState(
            isLoading = false,
            isOnboarding = true,
            summary = LessonSummaryState(
                totalXp = 36,
                xpBreakdown = LessonXpBreakdown(10, 16, 0, 10),
                accuracyPercent = 100,
                elapsedSeconds = 64,
                streakDays = 1,
                maxCombo = 8,
                unitTitleRu = "HTTP и REST",
                isOnboarding = true
            )
        )

        composeRule.setContent {
            TactileTheme4 {
                LessonScreenContent(
                    state = state,
                    onRequestExit = {}, onDismissExit = {}, onConfirmExit = {}, onRetryLoad = {},
                    onSelectOption = {}, onTapBankToken = {}, onRemoveAnswerToken = {},
                    onSelectMatchLeft = {}, onSelectMatchRight = {}, onSpokenOrTypedTextChange = {},
                    onSpeak = { _, _ -> }, onToggleMic = {}, onSkipAudio = {}, onCheckAnswer = {},
                    onContinueAfterVerdict = {}, onAskWhyAi = {}, onDismissAiDialog = {},
                    onOpenSignIn = {},
                    onCompleteContinue = { continued++ }
                )
            }
        }

        composeRule.onNodeWithTag(LESSON_COMPLETE_SCREEN_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Урок пройден!").assertIsDisplayed()
        composeRule.onNodeWithTag(LESSON_COMPLETE_CONTINUE_TAG).performClick()
        assertEquals(1, continued)
    }

    @Test
    fun `FirstStreakCelebrationScreen displays first streak milestone and XP`() {
        var continued = 0
        composeRule.setContent {
            TactileTheme4 {
                FirstStreakCelebrationScreen(
                    xpEarned = 36,
                    streakDays = 1,
                    onContinue = { continued++ }
                )
            }
        }

        composeRule.onNodeWithTag(FIRST_STREAK_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("1 день в ударе!").assertIsDisplayed()
        composeRule.onNodeWithText("Первый урок пройден: +36 XP").assertIsDisplayed()
        composeRule.onNodeWithText("ПРОДОЛЖИТЬ").performClick()
        assertEquals(1, continued)
    }

    @Test
    fun `resolveUnitAccentPair matches track hex color for System Design purple and Red`() {
        val systemDesignUnit = TrackCatalog.track(LearningTrackId.SYSTEM_DESIGN).units.first()
        val (purpleBg, purpleLip) = resolveUnitAccentPair(systemDesignUnit, TactileDarkPalette)
        assertEquals(parseHexColor(TrackCatalog.PURPLE, TactileDarkPalette.primaryGreen), purpleBg)
        assertEquals(TactileDarkPalette.accentPurpleLip, purpleLip)

        val redUnit = systemDesignUnit.copy(id = "alg_u1", accentColorHex = TrackCatalog.RED)
        val (_, redLip) = resolveUnitAccentPair(redUnit, TactileDarkPalette)
        assertEquals(TactileDarkPalette.dangerRedLip, redLip)
    }
}
