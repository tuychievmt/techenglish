package com.techenglish.app.feature.vocabulary

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.R
import com.techenglish.app.core.designsystem.AuroraScreenContainer
import com.techenglish.app.core.designsystem.ComboStreakBanner
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.HighlightedExampleQuoteCard
import com.techenglish.app.core.designsystem.IpaTextStyle
import com.techenglish.app.core.designsystem.LocalLiquidGlassPalette
import com.techenglish.app.core.designsystem.LocalShowTactileToast
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.PracticalExplanationCard
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.StatusBadge
import com.techenglish.app.core.designsystem.Tactile3DButton
import com.techenglish.app.core.designsystem.TactileButtonTone
import com.techenglish.app.core.designsystem.TermDisplayTextStyle
import com.techenglish.app.core.designsystem.TranslationContainerCard
import com.techenglish.app.core.designsystem.TtsVoiceStatusBanner
import com.techenglish.app.core.designsystem.rememberTechHaptics
import com.techenglish.domain.model.ReviewQuality
import com.techenglish.domain.model.Word
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardsScreen(
    onBack: () -> Unit,
    viewModel: FlashcardsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val haptics = rememberTechHaptics()
    val glass = LocalLiquidGlassPalette.current
    val showToast = LocalShowTactileToast.current

    val hasActiveSession = !state.isLoading && !state.isSessionFinished && state.currentWord != null
    var showExitSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = hasActiveSession) {
        showExitSheet = true
    }

    val currentCardNumber = (state.currentIndex + 1).coerceAtMost(state.totalInSession.coerceAtLeast(1))
    val targetProgress = if (hasActiveSession && state.totalInSession > 0) {
        (currentCardNumber.toFloat() / state.totalInSession.toFloat()).coerceIn(0.08f, 1f)
    } else if (state.isSessionFinished && state.reviewedCount > 0) {
        1f
    } else {
        0.08f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "lesson_progress"
    )

    AuroraScreenContainer {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Lesson Top Bar: Close + Animated Progress Bar + Counter/Combo Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (hasActiveSession) showExitSheet = true else onBack()
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = glass.elevated,
                            border = BorderStroke(1.dp, glass.border),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Выйти из урока",
                                    tint = glass.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(12.dp)
                            .clip(CircleShape)
                            .background(glass.elevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(glass.green, glass.cyan)
                                    )
                                )
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (state.comboState.currentStreak > 0) glass.amberSoft else glass.elevated,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (state.comboState.currentStreak > 0) glass.amber.copy(alpha = 0.45f) else glass.border
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (state.comboState.currentStreak > 0) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = glass.amber,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "x${state.comboState.currentStreak}",
                                    style = MonoTagTextStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.amber
                                )
                            } else {
                                Text(
                                    text = if (state.totalInSession > 0) "$currentCardNumber/${state.totalInSession}" else "SM-2",
                                    style = MonoTagTextStyle,
                                    color = glass.textSecondary
                                )
                            }
                        }
                    }
                }

                TtsVoiceStatusBanner(
                    voiceStatus = voiceStatus,
                    installIntentProvider = { viewModel.audioController.buildInstallTtsVoiceIntent() },
                    onRecheck = { viewModel.audioController.recheckVoiceStatus() }
                )

                when {
                    state.isLoading -> SkeletonListPlaceholder(itemCount = 2)
                    state.isSessionFinished && state.reviewedCount == 0 -> {
                        EmptyStateView(
                            title = stringResource(R.string.flashcards_empty_title),
                            subtitle = stringResource(R.string.flashcards_empty_subtitle),
                            icon = Icons.Rounded.CheckCircle,
                            actionLabel = stringResource(R.string.flashcards_back_btn),
                            onAction = onBack
                        )
                    }
                    state.isSessionFinished -> {
                        SessionCompletedCard(
                            reviewed = state.reviewedCount,
                            correct = state.correctCount,
                            xp = state.xpEarned,
                            onPracticeMore = { viewModel.loadSession() },
                            onDone = onBack
                        )
                    }
                    else -> {
                        val word = state.currentWord ?: return@Column

                        ComboStreakBanner(comboState = state.comboState)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            SwipeableFlipFlashcard(
                                word = word,
                                isFlipped = state.isFlipped,
                                onFlip = {
                                    haptics.onCardFlip()
                                    viewModel.flipCard()
                                },
                                onSpeakUs = {
                                    viewModel.audioController.setSpeechLocale("en-US")
                                    viewModel.speak(word.term)
                                    showToast("Озвучка (US): ${word.term}", glass.cyan)
                                },
                                onSpeakUk = {
                                    viewModel.audioController.setSpeechLocale("en-GB")
                                    viewModel.speak(word.term)
                                    showToast("Озвучка (UK): ${word.term}", glass.cyan)
                                },
                                onToggleFavorite = viewModel::toggleCurrentFavorite,
                                onSwipeLeft = {
                                    haptics.onSwipe()
                                    viewModel.rateCurrentCard(ReviewQuality.FORGOT)
                                },
                                onSwipeRight = {
                                    haptics.onCorrectAnswer()
                                    viewModel.rateCurrentCard(ReviewQuality.GOOD)
                                }
                            )
                        }

                        if (!state.isFlipped) {
                            Tactile3DButton(
                                text = "ПОКАЗАТЬ ОТВЕТ",
                                onClick = {
                                    haptics.onCardFlip()
                                    viewModel.flipCard()
                                },
                                tone = TactileButtonTone.GREEN,
                                leadingIcon = Icons.Rounded.Flip,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.flashcards_rate_prompt),
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Tactile3DButton(
                                        text = ReviewQuality.FORGOT.labelRu,
                                        trailingText = formatIntervalPreview(state.intervalPreviews[ReviewQuality.FORGOT] ?: 0),
                                        tone = TactileButtonTone.ROSE,
                                        onClick = {
                                            haptics.onSwipe()
                                            viewModel.rateCurrentCard(ReviewQuality.FORGOT)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Tactile3DButton(
                                        text = ReviewQuality.HARD.labelRu,
                                        trailingText = formatIntervalPreview(state.intervalPreviews[ReviewQuality.HARD] ?: 1),
                                        tone = TactileButtonTone.AMBER,
                                        onClick = {
                                            haptics.onCorrectAnswer()
                                            viewModel.rateCurrentCard(ReviewQuality.HARD)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Tactile3DButton(
                                        text = ReviewQuality.GOOD.labelRu,
                                        trailingText = formatIntervalPreview(state.intervalPreviews[ReviewQuality.GOOD] ?: 6),
                                        tone = TactileButtonTone.CYAN,
                                        onClick = {
                                            haptics.onCorrectAnswer()
                                            viewModel.rateCurrentCard(ReviewQuality.GOOD)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Tactile3DButton(
                                        text = ReviewQuality.EASY.labelRu,
                                        trailingText = formatIntervalPreview(state.intervalPreviews[ReviewQuality.EASY] ?: 14),
                                        tone = TactileButtonTone.GREEN,
                                        onClick = {
                                            haptics.onCorrectAnswer()
                                            viewModel.rateCurrentCard(ReviewQuality.EASY)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExitSheet) {
        ModalBottomSheet(
            onDismissRequest = { showExitSheet = false },
            containerColor = glass.cardSolid
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Выйти из урока?",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = glass.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Текущий прогресс не сохранится. Карточка $currentCardNumber из ${state.totalInSession}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Tactile3DButton(
                    text = "ПРОДОЛЖИТЬ УРОК",
                    tone = TactileButtonTone.GREEN,
                    onClick = { showExitSheet = false },
                    modifier = Modifier.fillMaxWidth()
                )
                Tactile3DButton(
                    text = "ВЫЙТИ",
                    tone = TactileButtonTone.KEY,
                    onClick = {
                        showExitSheet = false
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun formatIntervalPreview(days: Int): String =
    if (days <= 0) "10м" else "${days}д"

@Composable
private fun SwipeableFlipFlashcard(
    word: Word,
    isFlipped: Boolean,
    onFlip: () -> Unit,
    onSpeakUs: () -> Unit,
    onSpeakUk: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit
) {
    val reduceMotion = LocalTechInteractionConfig.current.reduceMotionEnabled
    val glass = LocalLiquidGlassPalette.current
    var dragOffsetX by remember(word.id) { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "swipe_offset"
    )
    val flipAngle by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = 0)
        } else {
            spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "card_flip"
    )

    val swipeHintColor = when {
        dragOffsetX > 90f -> glass.green
        dragOffsetX < -90f -> glass.rose
        else -> glass.borderStrong
    }

    val cardShape = RoundedCornerShape(26.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
            .graphicsLayer {
                rotationY = flipAngle
                rotationZ = (animatedOffsetX / 35f).coerceIn(-12f, 12f)
                cameraDistance = 12f * density
            }
            .pointerInput(word.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragOffsetX > 180f -> {
                                dragOffsetX = 0f
                                onSwipeRight()
                            }
                            dragOffsetX < -180f -> {
                                dragOffsetX = 0f
                                onSwipeLeft()
                            }
                            else -> dragOffsetX = 0f
                        }
                    },
                    onDragCancel = { dragOffsetX = 0f },
                    onHorizontalDrag = { _, dragAmount -> dragOffsetX += dragAmount }
                )
            },
        shape = cardShape,
        color = glass.cardSolid,
        border = BorderStroke(
            width = if (abs(dragOffsetX) > 90f) 2.dp else 1.5.dp,
            color = swipeHintColor
        ),
        shadowElevation = 10.dp
    ) {
        if (flipAngle <= 90f) {
            // Front Face
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onFlip)
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FlashcardTopRow(
                    word = word,
                    showFlipBack = false,
                    onFlipBack = onFlip,
                    onSpeakUs = onSpeakUs,
                    onSpeakUk = onSpeakUk,
                    onToggleFavorite = onToggleFavorite
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = word.term,
                        style = TermDisplayTextStyle,
                        color = glass.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    if (word.transcription.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = glass.elevated,
                            border = BorderStroke(1.dp, glass.border)
                        ) {
                            Text(
                                text = word.transcription,
                                style = IpaTextStyle,
                                color = glass.cyan,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Text(
                    text = when {
                        dragOffsetX > 90f -> "Свайп вправо: Хорошо"
                        dragOffsetX < -90f -> "Свайп влево: Повторить снова"
                        else -> "Нажмите на карточку, чтобы перевернуть"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (abs(dragOffsetX) > 90f) swipeHintColor else glass.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            // Back Face with dedicated scrollable body so long content never clips or steals taps
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onFlip)
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlashcardTopRow(
                        word = word,
                        showFlipBack = true,
                        onFlipBack = onFlip,
                        onSpeakUs = onSpeakUs,
                        onSpeakUk = onSpeakUk,
                        onToggleFavorite = onToggleFavorite
                    )
                    Text(
                        text = word.term,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = glass.cyan,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (word.transcription.isNotBlank()) {
                        Text(
                            text = word.transcription,
                            style = IpaTextStyle,
                            color = glass.textSecondary
                        )
                    }
                }

                HorizontalDivider(color = glass.border)

                val backScrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(backScrollState)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TranslationContainerCard(translationText = word.translation)

                    if (word.example.isNotBlank()) {
                        HighlightedExampleQuoteCard(
                            exampleEn = word.example,
                            targetTerm = word.term
                        )
                    }

                    if (word.explanationRu.isNotBlank()) {
                        PracticalExplanationCard(
                            title = "ПРАКТИЧЕСКОЕ ПРИМЕНЕНИЕ",
                            explanationText = word.explanationRu
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardTopRow(
    word: Word,
    showFlipBack: Boolean,
    onFlipBack: () -> Unit,
    onSpeakUs: () -> Unit,
    onSpeakUk: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            StatusBadge(
                text = word.categoryName,
                containerColor = glass.elevated,
                contentColor = glass.textSecondary
            )
            word.languageName?.let {
                StatusBadge(
                    text = it,
                    containerColor = glass.cyanSoft,
                    contentColor = glass.cyan
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TtsLocaleChip(label = "US", onClick = onSpeakUs)
            TtsLocaleChip(label = "UK", onClick = onSpeakUk)
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = if (word.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = stringResource(R.string.flashcards_favorite_cd),
                    tint = if (word.isFavorite) glass.amber else glass.textMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (showFlipBack) {
                IconButton(
                    onClick = onFlipBack,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flip,
                        contentDescription = "Перевернуть карточку",
                        tint = glass.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TtsLocaleChip(
    label: String,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = glass.cyanSoft,
        border = BorderStroke(1.dp, glass.cyan.copy(alpha = 0.40f)),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Озвучить ($label)",
                tint = glass.cyan,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MonoTagTextStyle,
                fontWeight = FontWeight.Bold,
                color = glass.cyan,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun SessionCompletedCard(
    reviewed: Int,
    correct: Int,
    xp: Int,
    onPracticeMore: () -> Unit,
    onDone: () -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    val accuracy = if (reviewed == 0) 0 else (correct * 100) / reviewed
    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = glass.green.copy(alpha = 0.45f),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = glass.green,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = stringResource(R.string.flashcards_session_done),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = glass.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Повторено: $reviewed · Точность: $accuracy% · +$xp XP",
                style = MaterialTheme.typography.bodyLarge,
                color = glass.cyan,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Tactile3DButton(
                text = stringResource(R.string.flashcards_repeat_batch),
                tone = TactileButtonTone.GREEN,
                onClick = onPracticeMore,
                modifier = Modifier.fillMaxWidth()
            )
            Tactile3DButton(
                text = stringResource(R.string.action_done),
                tone = TactileButtonTone.KEY,
                onClick = onDone,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
