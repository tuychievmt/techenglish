package com.techenglish.app.feature.academic

import com.techenglish.app.core.designsystem.TactilePalette
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.ComboStreakBanner
import com.techenglish.app.core.designsystem.DifficultyBadge
import com.techenglish.app.core.designsystem.HighlightedExampleQuoteCard
import com.techenglish.app.core.designsystem.IpaTextStyle
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.StatusBadge
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileOptionTile
import com.techenglish.app.core.designsystem.TactileOptionTileState
import com.techenglish.app.core.designsystem.TactileSegmentedControl
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TermDisplayTextStyle
import com.techenglish.app.core.designsystem.TranslationContainerCard
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.rememberTechHaptics
import com.techenglish.domain.model.AcademicSrsMode
import com.techenglish.domain.model.ReviewQuality
import com.techenglish.domain.model.TranslationLanguage

// ==================== 3. ADVANCED SRS & DEFINITION QUIZ SCREEN ====================

@Composable
fun AcademicSrsScreen(
    onBack: () -> Unit,
    viewModel: AcademicSrsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = rememberTechHaptics()
    val palette = TactileTheme.palette
    val formats = AcademicPracticeFormat.entries
    val selectedFmtIdx = formats.indexOf(state.format).coerceAtLeast(0)

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Продвинутый SRS",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(navigationBarContentPadding(horizontal = 0.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AcademicSrsMode.entries, key = { it.name }) { mode ->
                    TactileChip(
                        label = mode.labelRu,
                        selected = state.mode == mode,
                        onClick = { viewModel.selectMode(mode) }
                    )
                }
            }

            TactileSegmentedControl(
                options = formats.map { it.labelRu },
                selectedIndex = selectedFmtIdx,
                onSelect = { idx -> viewModel.selectFormat(formats[idx]) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            ComboStreakBanner(
                comboState = state.comboState,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    state.isLoading -> SkeletonListPlaceholder(itemCount = 2)
                    state.isSessionFinished -> {
                        TactileCard(contentPadding = PaddingValues(24.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null, tint = palette.primaryGreen, modifier = Modifier.size(56.dp))
                                Text(
                                    text = if (state.reviewedCount > 0) "Сессия завершена!" else "В этой очереди пока нет карточек",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                if (state.reviewedCount > 0) {
                                    Text(
                                        text = "Повторено: ${state.reviewedCount} • Верно: ${state.correctCount} • +${state.xpEarned} XP",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.accentBlue
                                    )
                                } else {
                                    Text(
                                        text = "Выберите другой тематический режим выше или добавьте термины из Академического словаря кнопкой «В очередь SRS».",
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                        color = palette.textSecondary
                                    )
                                }
                                Chunky3DButton(
                                    text = "Загрузить новый набор",
                                    onClick = { viewModel.loadDeck() },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    else -> {
                        val term = state.currentTerm ?: return@Column
                        val progress = ((state.currentIndex + 1).toFloat() / state.deck.size.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Text(
                            text = "${state.mode.labelRu} • Карточка ${state.currentIndex + 1} из ${state.deck.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            color = palette.primaryGreen,
                            trackColor = palette.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )

                        if (state.format == AcademicPracticeFormat.SM2_CARDS) {
                            TactileCard(
                                contentPadding = PaddingValues(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.onCardFlip()
                                        viewModel.flipCard()
                                    }
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusBadge(text = term.domain, containerColor = palette.surfaceElevated, contentColor = palette.accentBlue)
                                            DifficultyBadge(difficulty = term.difficultyLevel)
                                        }
                                        IconButton(onClick = { viewModel.speak(term.term) }) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Озвучить", tint = palette.textPrimary)
                                        }
                                    }
                                    Text(term.term, style = TermDisplayTextStyle, color = palette.textPrimary)
                                    if (term.phoneticTranscription.isNotBlank()) {
                                        Text(term.phoneticTranscription, style = IpaTextStyle, color = palette.textSecondary)
                                    }
                                    if (state.isFlipped) {
                                        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                                        TranslationContainerCard(
                                            translationText = term.displayTranslation(state.translationLanguage),
                                            secondaryTranslationText = if (state.translationLanguage == TranslationLanguage.TJ && term.hasTajikTranslation) {
                                                "RU: ${term.translationRu}"
                                            } else {
                                                term.translationTg.takeIf { it.isNotBlank() }?.let { "TJ: $it" }
                                            }
                                        )
                                        Text(term.definitionEn, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                        Text(term.definitionRu, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                        HighlightedExampleQuoteCard(
                                            exampleEn = term.exampleEn,
                                            targetTerm = term.term,
                                            exampleRu = term.exampleRu
                                        )
                                    } else {
                                        Text(
                                            "Нажмите на карточку, чтобы увидеть перевод, определение и пример",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }

                            if (!state.isFlipped) {
                                Chunky3DButton(
                                    text = "Показать определение и перевод",
                                    onClick = {
                                        haptics.onCardFlip()
                                        viewModel.flipCard()
                                    },
                                    leadingIcon = Icons.Rounded.Flip,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ReviewQuality.entries.forEach { q ->
                                        val style = srsRatingStyle(q, palette)
                                        Chunky3DButton(
                                            text = "${srsRatingLabel(q)}\n${srsIntervalLabel(state.intervalPreviews[q] ?: 0)}",
                                            onClick = {
                                                if (q.isCorrect) haptics.onCorrectAnswer() else haptics.onSwipe()
                                                viewModel.rateCard(q)
                                            },
                                            containerColor = style.container,
                                            lipColor = style.lip,
                                            contentColor = style.content,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        } else {
                            TactileCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusBadge(
                                        text = "${term.domain} • ${term.subdomain}",
                                        containerColor = palette.surfaceElevated,
                                        contentColor = palette.accentBlue
                                    )
                                    Text("Выберите термин, соответствующий определению:", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                                    Text(term.definitionEn, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                                    Text(term.definitionRu, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                }
                            }

                            val correctOption = "${term.term} — ${term.displayTranslation(state.translationLanguage)}"
                            state.quizOptions.forEachIndexed { idx, option ->
                                val selected = state.selectedQuizOption == option
                                val answered = state.selectedQuizOption != null
                                val tileState = when {
                                    answered && option == correctOption -> TactileOptionTileState.Correct
                                    answered && selected && option != correctOption -> TactileOptionTileState.Wrong
                                    selected -> TactileOptionTileState.Selected
                                    else -> TactileOptionTileState.Default
                                }
                                TactileOptionTile(
                                    text = option,
                                    indexLabel = ('A' + idx).toString(),
                                    state = tileState,
                                    enabled = !answered,
                                    onClick = {
                                        if (option == correctOption) haptics.onCorrectAnswer() else haptics.onSwipe()
                                        viewModel.answerQuiz(option)
                                    }
                                )
                            }

                            if (state.selectedQuizOption != null) {
                                val isRight = state.selectedQuizOption == correctOption
                                TactileCard(
                                    containerColor = if (isRight) palette.correctTileSurface else palette.wrongTileSurface,
                                    borderColor = if (isRight) palette.primaryGreen else palette.dangerRed,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = if (isRight) "Верно! Интервал SM-2 обновлён." else "Правильный ответ: $correctOption",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.textPrimary
                                        )
                                        Chunky3DButton(
                                            text = "Следующий термин",
                                            onClick = viewModel::nextAfterQuiz,
                                            leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal data class SrsRatingStyle(val container: Color, val lip: Color, val content: Color)

/** Short labels so four buttons fit one row without «Не помню…» being cut off. */
internal fun srsRatingLabel(q: ReviewQuality): String = when (q) {
    ReviewQuality.FORGOT -> "Снова"
    ReviewQuality.HARD -> "Сложно"
    ReviewQuality.GOOD -> "Хорошо"
    ReviewQuality.EASY -> "Легко"
}

/** FORGOT keeps the card due now (DEC-03), so it comes back within the same session. */
internal fun srsIntervalLabel(days: Int): String = if (days <= 0) "< 10 мин" else "$days дн."

internal fun srsRatingStyle(q: ReviewQuality, palette: TactilePalette): SrsRatingStyle = when (q) {
    ReviewQuality.FORGOT -> SrsRatingStyle(palette.dangerRed, palette.dangerRedLip, palette.onDangerRed)
    ReviewQuality.HARD -> SrsRatingStyle(palette.warningOrange, palette.warningOrangeLip, palette.onWarningOrange)
    ReviewQuality.GOOD -> SrsRatingStyle(palette.accentBlue, palette.accentBlueLip, palette.onAccentBlue)
    ReviewQuality.EASY -> SrsRatingStyle(palette.primaryGreen, palette.primaryGreenLip, palette.onPrimaryGreen)
}
