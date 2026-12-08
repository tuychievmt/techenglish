package com.techenglish.app.feature.documentation

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.AudioControlBar
import com.techenglish.app.core.designsystem.ChameleonScenarioContainer
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.HighlightedExampleQuoteCard
import com.techenglish.app.core.designsystem.IpaTextStyle
import com.techenglish.app.core.designsystem.JetBrainsMonoFontFamily
import com.techenglish.app.core.designsystem.PracticalExplanationCard
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.StatusBadge
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.TermDisplayTextStyle
import com.techenglish.app.core.designsystem.TranslationContainerCard
import com.techenglish.app.core.designsystem.TtsVoiceStatusBanner
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.rememberTechHaptics
import com.techenglish.domain.model.ChameleonThemeType
import com.techenglish.domain.model.DocArticle
import com.techenglish.domain.model.ScenarioChameleonRegistry
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun DocumentationListScreen(
    onBack: () -> Unit,
    onOpenArticle: (Int) -> Unit,
    embeddedInReferenceHub: Boolean = false,
    viewModel: DocListViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = TactileTheme.palette

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!embeddedInReferenceHub) {
                TactileTopBar(
                    title = "Техническая документация",
                    onBack = onBack
                )
            }
        }
    ) { padding ->
        if (state.isLoading) {
            SkeletonListPlaceholder(modifier = Modifier.padding(padding))
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding),
            contentPadding = navigationBarContentPadding(horizontal = 0.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TactileTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = "Поиск по статьям и логам ошибок...",
                    leadingIcon = Icons.Rounded.Search,
                    showClearButton = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }

            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(viewModel.techTags, key = { it }) { tag ->
                        TactileChip(
                            label = tag,
                            selected = state.selectedTag == tag,
                            onClick = { viewModel.onTagToggle(tag) }
                        )
                    }
                }
            }

            if (state.articles.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Статьи не найдены",
                        subtitle = "Попробуйте выбрать другую категорию или очистить поиск.",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(state.articles, key = { it.id }) { article ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        DocArticleCard(article = article, onClick = { onOpenArticle(article.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun DocArticleCard(article: DocArticle, onClick: () -> Unit) {
    val palette = TactileTheme.palette
    TactileCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(
                        text = article.techTag,
                        containerColor = palette.surfaceElevated,
                        contentColor = palette.accentBlue
                    )
                    StatusBadge(
                        text = article.level,
                        containerColor = palette.surfaceElevated,
                        contentColor = palette.accentPurple
                    )
                }
                if (article.isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Прочитано",
                        tint = palette.primaryGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(article.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text(
                text = article.explanationRu,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (article.readingProgress > 0f) {
                LinearProgressIndicator(
                    progress = { article.readingProgress.coerceIn(0f, 1f) },
                    color = palette.primaryGreen,
                    trackColor = palette.surfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                )
            }
        }
    }
}

private const val WORD_TAG = "DOC_WORD"
private val englishWordRegex = Regex("[A-Za-z][A-Za-z0-9'-]*")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DocReaderScreen(
    onBack: () -> Unit,
    viewModel: DocReaderViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val haptics = rememberTechHaptics()
    val palette = TactileTheme.palette

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    LaunchedEffect(scrollState, state.isLoading, state.article?.id) {
        if (state.isLoading || state.article == null) return@LaunchedEffect
        var lastSavedProgress = 0f
        snapshotFlow {
            if (scrollState.maxValue <= 0) 0f
            else (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
        }
            .distinctUntilChanged()
            .collect { progress ->
                if (progress > 0.1f && (progress - lastSavedProgress >= 0.05f || progress >= 0.98f)) {
                    lastSavedProgress = progress
                    viewModel.onScrollProgress(progress)
                }
            }
    }

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { TactileSnackbarHost(snackbarHostState) },
        topBar = {
            TactileTopBar(
                title = state.article?.techTag ?: "Чтение",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.adjustFontSize(-1f) }) {
                        Icon(Icons.Rounded.TextDecrease, contentDescription = "Уменьшить шрифт", tint = palette.textPrimary)
                    }
                    IconButton(onClick = { viewModel.adjustFontSize(1f) }) {
                        Icon(Icons.Rounded.TextIncrease, contentDescription = "Увеличить шрифт", tint = palette.textPrimary)
                    }
                    IconButton(onClick = viewModel::toggleRussianGuide) {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = "Пояснение на русском",
                            tint = if (state.showRussianGuide) palette.accentBlue else palette.textSecondary
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            SkeletonListPlaceholder(modifier = Modifier.padding(padding))
            return@Scaffold
        }
        val article = state.article
        if (article == null) {
            EmptyStateView(title = "Статья не найдена", subtitle = "Вернитесь к списку документации.")
            return@Scaffold
        }

        val glossaryTermsLower = remember(article.glossary) {
            article.glossary.map { it.term.lowercase() }.toSet()
        }
        val highlightColor = palette.accentBlue
        val annotatedContent = remember(article.content, glossaryTermsLower, highlightColor) {
            buildAnnotatedString {
                append(article.content)
                englishWordRegex.findAll(article.content).forEach { match ->
                    val token = match.value
                    addStringAnnotation(
                        tag = WORD_TAG,
                        annotation = token,
                        start = match.range.first,
                        end = match.range.last + 1
                    )
                    if (token.lowercase() in glossaryTermsLower) {
                        addStyle(
                            SpanStyle(
                                color = highlightColor,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline
                            ),
                            match.range.first,
                            match.range.last + 1
                        )
                    }
                }
            }
        }
        var layoutResult by remember(article.id) { mutableStateOf<TextLayoutResult?>(null) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(navigationBarContentPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(
                    text = article.techTag,
                    containerColor = palette.surfaceElevated,
                    contentColor = palette.accentBlue
                )
                StatusBadge(
                    text = "CEFR ${article.level}",
                    containerColor = palette.surfaceElevated,
                    contentColor = palette.accentPurple
                )
                StatusBadge(
                    text = "${state.fontSizeSp.toInt()}sp",
                    containerColor = palette.surfaceElevated,
                    contentColor = palette.textSecondary
                )
            }

            Text(article.title, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)

            TtsVoiceStatusBanner(
                voiceStatus = voiceStatus,
                installIntentProvider = { viewModel.audioController.buildInstallTtsVoiceIntent() },
                onRecheck = { viewModel.audioController.recheckVoiceStatus() }
            )

            AudioControlBar(
                playbackState = playbackState,
                onPlay = viewModel::playArticle,
                onPause = { viewModel.audioController.pause() },
                onReplay = { viewModel.audioController.replay() },
                onStop = { viewModel.audioController.stop() },
                onSpeedChange = { viewModel.audioController.setSpeed(it) }
            )

            TactileCard(
                containerColor = palette.selectedTileSurface,
                borderColor = palette.accentBlue,
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Нажмите на любое английское слово в тексте, чтобы увидеть перевод, пояснение и добавить его в SRS.",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary
                )
            }

            val docChameleonTheme = remember(article.techTag) {
                ScenarioChameleonRegistry.resolveForDocTag(article.techTag)
            }
            val articleTextBlock: @Composable (Boolean) -> Unit = { isTerminal ->
                Text(
                    text = annotatedContent,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = state.fontSizeSp.sp,
                        lineHeight = (state.fontSizeSp * 1.48f).sp,
                        fontFamily = if (isTerminal) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyLarge.fontFamily,
                        color = if (isTerminal) TechColors.TerminalBodyFg else palette.textPrimary
                    ),
                    onTextLayout = { layoutResult = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(annotatedContent) {
                            detectTapGestures { offset ->
                                val charOffset = layoutResult?.getOffsetForPosition(offset) ?: return@detectTapGestures
                                val hit = annotatedContent.getStringAnnotations(
                                    tag = WORD_TAG,
                                    start = charOffset,
                                    end = charOffset
                                ).firstOrNull()
                                if (hit != null) {
                                    haptics.onWordTap()
                                    viewModel.onWordTapped(hit.item)
                                }
                            }
                        }
                )
            }

            if (docChameleonTheme == ChameleonThemeType.TERMINAL) {
                ChameleonScenarioContainer(
                    themeType = docChameleonTheme,
                    headerTitle = article.techTag,
                    headerSubtitle = "${article.title} • CEFR ${article.level}"
                ) {
                    articleTextBlock(true)
                }
            } else {
                TactileCard(
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    articleTextBlock(false)
                }
            }

            if (article.glossary.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Ключевые термины статьи", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        article.glossary.forEach { entry ->
                            TactileChip(
                                label = "${entry.term} — ${entry.translation}",
                                selected = false,
                                onClick = { viewModel.onWordTapped(entry.term) }
                            )
                        }
                    }
                }
            }

            Chunky3DButton(
                text = if (state.showRussianGuide) "Скрыть пояснение на русском" else "Показать пояснение на русском",
                onClick = viewModel::toggleRussianGuide,
                leadingIcon = Icons.Rounded.Translate,
                containerColor = palette.surfaceElevated,
                lipColor = palette.borderSubtle,
                contentColor = palette.textPrimary,
                borderColor = palette.borderSubtle,
                modifier = Modifier.fillMaxWidth()
            )

            if (state.showRussianGuide) {
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Разбор на русском", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Text(article.explanationRu, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                }
            }

            Chunky3DButton(
                text = if (article.isCompleted) "Статья прочитана" else "Отметить прочитанным (+15 XP)",
                onClick = viewModel::markCompleted,
                leadingIcon = Icons.Rounded.CheckCircle,
                enabled = !article.isCompleted,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    state.lookupResult?.let { lookup ->
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissLookup,
            containerColor = palette.bgCanvas
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lookup.term, style = TermDisplayTextStyle, color = palette.textPrimary)
                        Text(lookup.transcription, style = IpaTextStyle, color = palette.textSecondary)
                    }
                    IconButton(onClick = { viewModel.speakWord(lookup.term) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Озвучить", tint = palette.textPrimary)
                    }
                }
                TranslationContainerCard(translationText = lookup.translation)
                PracticalExplanationCard(
                    title = "КОНТЕКСТНОЕ ПОЯСНЕНИЕ",
                    explanationText = lookup.explanationRu
                )
                HighlightedExampleQuoteCard(
                    exampleEn = lookup.example,
                    targetTerm = lookup.term
                )
                Chunky3DButton(
                    text = if (lookup.isAlreadyInVocabulary) "Закрепить в повторении SRS" else "Добавить в словарь SRS",
                    onClick = { viewModel.addLookupToVocabulary(lookup) },
                    leadingIcon = Icons.Rounded.BookmarkAdd,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
