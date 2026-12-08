package com.techenglish.app.feature.vocabulary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.AuroraScreenContainer
import com.techenglish.app.core.designsystem.ConfirmDialog
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.FrostedLargeTitleTopBar
import com.techenglish.app.core.designsystem.GlassCard
import com.techenglish.app.core.designsystem.IpaTextStyle
import com.techenglish.app.core.designsystem.LargeTitleHeader
import com.techenglish.app.core.designsystem.LocalLiquidGlassPalette
import com.techenglish.app.core.designsystem.LocalShowGlassToast
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.ProfileAvatarButton
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.Tactile3DButton
import com.techenglish.app.core.designsystem.TactileButtonTone
import com.techenglish.app.core.designsystem.TermTitleTextStyle
import com.techenglish.app.core.designsystem.TtsVoiceStatusBanner
import com.techenglish.app.core.designsystem.categoryIconVector
import com.techenglish.app.core.designsystem.formatCountSpaced
import com.techenglish.app.core.navigation.LocalOpenProfileSheet
import com.techenglish.domain.model.Word

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyScreen(
    onStartFlashcards: (categoryId: Int?) -> Unit,
    onOpenAcademicDictionary: () -> Unit = {},
    onOpenLanguages: () -> Unit = {},
    onOpenDeckImportExport: () -> Unit = {},
    onOpenCommunityDecks: () -> Unit = {},
    viewModel: VocabularyViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val glass = LocalLiquidGlassPalette.current
    val showToast = LocalShowGlassToast.current
    val openProfileSheet = LocalOpenProfileSheet.current

    var selectedWord by remember { mutableStateOf<Word?>(null) }
    var showWordEditor by remember { mutableStateOf(false) }
    var editingWord by remember { mutableStateOf<Word?>(null) }
    var wordPendingDelete by remember { mutableStateOf<Word?>(null) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var tipDismissed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }
    val fabExpanded by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 24
        }
    }

    AuroraScreenContainer {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                FrostedLargeTitleTopBar(
                    compactTitle = "Словарь",
                    isScrolled = isScrolled,
                    trailingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { showToolsSheet = true },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = glass.elevated,
                                    border = BorderStroke(1.dp, glass.border),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapVert,
                                            contentDescription = "Импорт, экспорт и колоды сообщества",
                                            tint = glass.textPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            ProfileAvatarButton(
                                initial = "D",
                                onClick = openProfileSheet,
                                contentDescription = "Профиль и настройки"
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                Surface(
                    onClick = {
                        editingWord = null
                        showWordEditor = true
                    },
                    shape = RoundedCornerShape(50),
                    color = glass.green,
                    contentColor = glass.greenInk,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = if (fabExpanded) {
                            Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        } else {
                            Modifier.size(48.dp)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Добавить слово",
                            modifier = Modifier.size(22.dp)
                        )
                        AnimatedVisibility(visible = fabExpanded) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Добавить слово",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        ) { padding ->
            if (state.isLoading) {
                SkeletonListPlaceholder(modifier = Modifier.padding(padding))
                return@Scaffold
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. iOS Large Title Header
                item {
                    val subtitleText = buildString {
                        append(formatCountSpaced(state.words.size))
                        append(" терминов · к повторению ")
                        append(state.dueCount)
                    }
                    LargeTitleHeader(
                        title = "Словарь",
                        subtitle = subtitleText,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 2. Quick SM-2 Review CTA
                item {
                    Tactile3DButton(
                        text = "Повторить карточки",
                        trailingText = "${state.dueCount}",
                        leadingIcon = Icons.Rounded.Style,
                        tone = TactileButtonTone.GREEN,
                        onClick = { onStartFlashcards(state.selectedCategoryId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }

                // 3. Liquid Glass Search Field with 48.dp Clear Button
                item {
                    LiquidGlassSearchField(
                        value = state.query,
                        onValueChange = viewModel::onQueryChange,
                        placeholderText = "Поиск термина, перевода или IPA...",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 4. Horizontal Scrollable Quick & Domain Filters
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(VocabQuickFilter.entries, key = { it.name }) { filter ->
                                val selected = state.quickFilter == filter
                                val label = if (filter == VocabQuickFilter.DUE) {
                                    "${filter.labelRu} (${state.dueCount})"
                                } else {
                                    filter.labelRu
                                }
                                LiquidGlassFilterChip(
                                    label = label,
                                    selected = selected,
                                    accentColor = glass.cyan,
                                    accentSoft = glass.cyanSoft,
                                    onClick = { viewModel.onQuickFilterSelect(filter) }
                                )
                            }
                        }

                        if (state.categories.isNotEmpty()) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(state.categories, key = { it.id }) { cat ->
                                    val selected = state.selectedCategoryId == cat.id
                                    LiquidGlassFilterChip(
                                        label = cat.name,
                                        selected = selected,
                                        accentColor = glass.violet,
                                        accentSoft = glass.violetSoft,
                                        leadingIcon = {
                                            Icon(
                                                imageVector = categoryIconVector(cat.icon),
                                                contentDescription = null,
                                                tint = if (selected) glass.violet else glass.textSecondary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        onClick = { viewModel.onCategorySelect(cat.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Academic Technical Dictionary & Languages Strips
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassCard(
                            onClick = onOpenAcademicDictionary,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = glass.cyanSoft,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.School,
                                            contentDescription = null,
                                            tint = glass.cyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Academic Technical Dictionary",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = glass.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatCountSpaced(state.academicTermCount)} терминов · FTS4",
                                        style = MonoTagTextStyle,
                                        color = glass.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = glass.cyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        GlassCard(
                            onClick = onOpenLanguages,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = glass.violetSoft,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Code,
                                            contentDescription = null,
                                            tint = glass.violet,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Языки программирования",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = glass.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${state.languages.size.coerceAtLeast(19)} языков · синтаксис и термины",
                                        style = MonoTagTextStyle,
                                        color = glass.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = glass.violet,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 6. TTS Voice Status Banner
                item {
                    TtsVoiceStatusBanner(
                        voiceStatus = voiceStatus,
                        installIntentProvider = { viewModel.audioController.buildInstallTtsVoiceIntent() },
                        onRecheck = { viewModel.audioController.recheckVoiceStatus() },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 7. Dismissible Guide Tip
                if (!tipDismissed) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            borderColor = glass.cyan.copy(alpha = 0.35f),
                            contentPadding = PaddingValues(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = glass.cyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Нажмите на значок динамика для быстрой озвучки или на карточку для примера и SM-2.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { tipDismissed = true },
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Скрыть подсказку",
                                        tint = glass.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 8. Term Cards
                if (state.words.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "Слова не найдены",
                            subtitle = "Попробуйте изменить запрос или добавьте собственный технический термин.",
                            actionLabel = "Добавить свой термин",
                            onAction = {
                                editingWord = null
                                showWordEditor = true
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    items(state.words, key = { it.id }) { word ->
                        WordListCard(
                            word = word,
                            onClick = { selectedWord = word },
                            onSpeak = {
                                viewModel.onSpeak(word.term)
                                showToast("Озвучка: ${word.term}", glass.cyan)
                            },
                            onToggleFavorite = { viewModel.onToggleFavorite(word) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showToolsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showToolsSheet = false },
            containerColor = glass.cardSolid
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Инструменты словаря",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textPrimary
                )
                GlassCard(
                    onClick = {
                        showToolsSheet = false
                        onOpenDeckImportExport()
                    },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.ImportExport, contentDescription = null, tint = glass.green)
                            Text("Импорт / экспорт колод", style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = glass.textSecondary)
                    }
                }
                GlassCard(
                    onClick = {
                        showToolsSheet = false
                        onOpenCommunityDecks()
                    },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = glass.cyan)
                            Text("Колоды сообщества", style = MaterialTheme.typography.titleSmall, color = glass.textPrimary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = glass.textSecondary)
                    }
                }
            }
        }
    }

    selectedWord?.let { word ->
        ModalBottomSheet(
            onDismissRequest = { selectedWord = null },
            containerColor = glass.cardSolid
        ) {
            WordDetailSheetContent(
                word = word,
                onSpeakTerm = {
                    viewModel.onSpeak(word.term)
                    showToast("Озвучка: ${word.term}", glass.cyan)
                },
                onSpeakExample = {
                    viewModel.onSpeak(word.example)
                    showToast("Озвучка примера", glass.cyan)
                },
                onToggleFavorite = {
                    viewModel.onToggleFavorite(word)
                    selectedWord = word.copy(isFavorite = !word.isFavorite)
                },
                onEdit = if (word.isCustom) {
                    {
                        editingWord = word
                        selectedWord = null
                        showWordEditor = true
                    }
                } else null,
                onDelete = if (word.isCustom) {
                    {
                        wordPendingDelete = word
                        selectedWord = null
                    }
                } else null
            )
        }
    }

    if (showWordEditor) {
        CustomWordEditorDialog(
            editingWord = editingWord,
            categories = state.categories,
            languages = state.languages,
            onDismiss = { showWordEditor = false },
            onSave = { term, ipa, ru, ex, expl, catId, langId ->
                viewModel.onSaveCustomWord(editingWord, term, ipa, ru, ex, expl, catId, langId)
                showWordEditor = false
            }
        )
    }

    wordPendingDelete?.let { target ->
        ConfirmDialog(
            title = "Удалить термин?",
            message = "Термин «${target.term}» будет удалён из пользовательского словаря. История занятий сохранится.",
            onConfirm = {
                viewModel.onDeleteCustomWord(target)
                wordPendingDelete = null
            },
            onDismiss = { wordPendingDelete = null }
        )
    }
}

@Composable
private fun LiquidGlassSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholderText: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(16.dp),
        color = glass.cardSolid,
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = if (isFocused) glass.cyan else glass.borderStrong
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = if (isFocused) glass.cyan else glass.textMuted,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholderText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textMuted,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused },
                    singleLine = true,
                    maxLines = 1,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = glass.textPrimary),
                    cursorBrush = SolidColor(glass.cyan)
                )
            }
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Очистить поиск",
                        tint = glass.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    accentSoft: Color,
    onClick: () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val glass = LocalLiquidGlassPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) accentSoft else glass.card,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor.copy(alpha = 0.65f) else glass.border
        ),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) leadingIcon()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accentColor else glass.textSecondary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun WordListCard(
    word: Word,
    onClick: () -> Unit,
    onSpeak: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    val (masteryBg, masteryFg, masteryText) = when {
        word.isMastered -> Triple(glass.greenSoft, glass.green, "SRS · ${word.intervalDays} дн.")
        word.isLearned -> Triple(glass.cyanSoft, glass.cyan, "SRS · ${word.repetitions}")
        else -> Triple(glass.amberSoft, glass.amber, "К повторению")
    }

    GlassCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = word.term,
                        style = TermTitleTextStyle,
                        color = glass.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = glass.elevated
                    ) {
                        Text(
                            text = word.languageName ?: word.categoryName,
                            style = MonoTagTextStyle,
                            color = glass.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (word.transcription.isNotBlank()) {
                    Text(
                        text = word.transcription,
                        style = IpaTextStyle,
                        color = glass.cyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = word.translation,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = glass.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = masteryBg
                ) {
                    Text(
                        text = masteryText,
                        style = MonoTagTextStyle,
                        color = masteryFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onSpeak,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = glass.cyanSoft,
                        border = BorderStroke(1.dp, glass.cyan.copy(alpha = 0.35f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Озвучить термин",
                                tint = glass.cyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = if (word.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Избранное",
                        tint = if (word.isFavorite) glass.amber else glass.textMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
