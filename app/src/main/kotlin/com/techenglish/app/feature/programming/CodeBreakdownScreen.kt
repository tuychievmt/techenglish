package com.techenglish.app.feature.programming

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.CodeSyntaxHighlighter
import com.techenglish.app.core.designsystem.CodeTextStyle
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.StatusBadge
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileSegmentedControl
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.ensureAccessibleAccent
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.parseHexColor
import com.techenglish.app.core.designsystem.rememberTechHaptics
import com.techenglish.domain.model.KeywordTooltip

// ==================== 3. INTERACTIVE CODE BREAKDOWN SCREEN ====================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CodeBreakdownScreen(
    onBack: () -> Unit,
    onOpenComments: (snippetId: Int, snippetTitle: String) -> Unit = { _, _ -> },
    viewModel: CodeBreakdownViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptics = rememberTechHaptics()
    val palette = TactileTheme.palette

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { TactileSnackbarHost(snackbarHostState) },
        topBar = {
            val title = state.snippet?.let {
                "${state.language?.name ?: ""} • ${it.taskTitleEn}"
            } ?: "Разбор кода"
            TactileTopBar(
                title = title,
                onBack = onBack,
                actions = {
                    state.snippet?.let { s ->
                        IconButton(onClick = { onOpenComments(s.id, s.taskTitleEn) }) {
                            Icon(Icons.Rounded.Forum, contentDescription = "Комментарии и мнемоники", tint = palette.textPrimary)
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            SkeletonListPlaceholder(modifier = Modifier.padding(padding))
            return@Scaffold
        }
        val snippet = state.snippet
        val language = state.language
        if (snippet == null || language == null) {
            EmptyStateView(title = "Фрагмент кода не найден", subtitle = "Вернитесь назад.")
            return@Scaffold
        }

        val isDark = LocalTechInteractionConfig.current.isDarkTheme
        val langAccent = remember(language.accentColorHex, palette.surfaceCard) {
            ensureAccessibleAccent(parseHexColor(language.accentColorHex), palette.surfaceCard)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding),
            contentPadding = navigationBarContentPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                TactileSegmentedControl(
                    options = listOf("Пояснения RU", "Explanations EN"),
                    selectedIndex = if (state.showRussian) 0 else 1,
                    onSelect = { idx -> viewModel.setShowRussian(idx == 0) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(
                        text = language.name,
                        containerColor = palette.surfaceElevated,
                        contentColor = langAccent
                    )
                    StatusBadge(
                        text = snippet.taskKey,
                        containerColor = palette.surfaceElevated,
                        contentColor = palette.textSecondary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (state.showRussian) snippet.explanationRu else snippet.explanationEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }

            item {
                InteractiveCodeBlock(
                    code = snippet.code,
                    languageSlug = language.slug,
                    keywords = snippet.keywords,
                    selectedLine = state.selectedLine,
                    isDark = isDark,
                    onLineClick = viewModel::selectLine,
                    onKeywordClick = { kw ->
                        haptics.onWordTap()
                        viewModel.openKeyword(kw)
                    }
                )
            }

            if (snippet.keywords.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Интерактивные ключевые слова (нажмите для разбора):",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            snippet.keywords.forEach { kw ->
                                TactileChip(
                                    label = kw.keyword,
                                    selected = false,
                                    onClick = {
                                        haptics.onWordTap()
                                        viewModel.openKeyword(kw.keyword)
                                    },
                                    useMonoStyle = true
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Построчный разбор", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }

            items(snippet.lineExplanations, key = { it.line }) { lineExpl ->
                val isSelected = state.selectedLine == lineExpl.line
                TactileCard(
                    onClick = { viewModel.selectLine(lineExpl.line) },
                    containerColor = if (isSelected) palette.selectedTileSurface else palette.surfaceCard,
                    borderColor = if (isSelected) palette.accentBlue else palette.borderSubtle,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) palette.accentBlue else palette.surfaceElevated)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "L${lineExpl.line}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = if (isSelected) palette.onAccentBlue else palette.textSecondary
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(lineExpl.en, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                            Text(lineExpl.ru, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }
            }

            item {
                Chunky3DButton(
                    text = if (state.isLoggedCompleted) "Разбор завершён (+10 XP)" else "Отметить разбор изученным (+10 XP)",
                    onClick = viewModel::markBreakdownStudied,
                    leadingIcon = Icons.Rounded.CheckCircle,
                    enabled = !state.isLoggedCompleted,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    state.selectedKeyword?.let { kw ->
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissKeyword,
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
                    Text(
                        text = kw.keyword,
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Monospace,
                        color = palette.accentBlue
                    )
                    IconButton(onClick = { viewModel.speak(kw.keyword) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Озвучить", tint = palette.textPrimary)
                    }
                }
                Text(kw.ru, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                Text(kw.en, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                if (kw.example.isNotBlank()) {
                    TactileCard(
                        containerColor = palette.codeSurface,
                        borderColor = palette.borderSubtle,
                        contentPadding = PaddingValues(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = kw.example, style = CodeTextStyle, color = TechColors.TerminalBodyFg)
                    }
                }
                Chunky3DButton(
                    text = "Добавить термин в словарь SRS",
                    onClick = {
                        viewModel.addKeywordToVocabulary(kw)
                        viewModel.dismissKeyword()
                    },
                    leadingIcon = Icons.Rounded.BookmarkAdd,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun InteractiveCodeBlock(
    code: String,
    languageSlug: String,
    keywords: List<KeywordTooltip>,
    selectedLine: Int?,
    isDark: Boolean,
    onLineClick: (Int) -> Unit,
    onKeywordClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lines = remember(code) { code.lines() }
    val bgColor = if (isDark) TechColors.CodeBgDark else TechColors.CodeBgLight
    val gutterColor = if (isDark) TechColors.CodeGutterDark else TechColors.CodeGutterLight
    val borderColor = if (isDark) TechColors.CodeBorderDark else TechColors.CodeBorderLight
    val highlightRowColor = TactileTheme.palette.accentBlue.copy(alpha = 0.14f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(2.dp, borderColor, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                lines.forEachIndexed { idx, rawLine ->
                    val lineNum = idx + 1
                    val annotated = remember(rawLine, languageSlug, isDark, keywords) {
                        CodeSyntaxHighlighter.highlightLine(rawLine, languageSlug, isDark, keywords)
                    }
                    val latestOnLineClick by androidx.compose.runtime.rememberUpdatedState(onLineClick)
                    val latestOnKeywordClick by androidx.compose.runtime.rememberUpdatedState(onKeywordClick)
                    var layoutResult by remember(rawLine) { mutableStateOf<TextLayoutResult?>(null) }

                    Row(
                        modifier = Modifier
                            .background(if (selectedLine == lineNum) highlightRowColor else Color.Transparent)
                            .clickable { latestOnLineClick(lineNum) }
                            .padding(end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .background(gutterColor)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = lineNum.toString(),
                                style = CodeTextStyle,
                                color = TactileTheme.palette.textSecondary
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = annotated,
                            style = CodeTextStyle,
                            softWrap = false,
                            onTextLayout = { layoutResult = it },
                            modifier = Modifier.pointerInput(annotated, lineNum) {
                                detectTapGestures { offset ->
                                    val pos = layoutResult?.getOffsetForPosition(offset) ?: return@detectTapGestures
                                    val kwHit = annotated.getStringAnnotations(
                                        tag = CodeSyntaxHighlighter.KEYWORD_ANNOTATION_TAG,
                                        start = pos,
                                        end = pos
                                    ).firstOrNull()
                                    if (kwHit != null) latestOnKeywordClick(kwHit.item) else latestOnLineClick(lineNum)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
