package com.techenglish.app.feature.vocabulary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ImportExport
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.audio.TtsVoiceStatus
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
import com.techenglish.app.core.designsystem.TermTitleTextStyle
import com.techenglish.app.core.designsystem.TtsVoiceStatusBanner
import com.techenglish.app.core.designsystem.categoryIconVector
import com.techenglish.app.core.designsystem.formatCountSpaced
import com.techenglish.app.core.navigation.LocalOpenProfileSheet
import com.techenglish.domain.model.Word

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

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    VocabularyContent(
        state = state,
        voiceStatus = voiceStatus,
        snackbarHostState = snackbarHostState,
        onStartFlashcards = onStartFlashcards,
        onOpenAcademicDictionary = onOpenAcademicDictionary,
        onOpenLanguages = onOpenLanguages,
        onOpenDeckImportExport = onOpenDeckImportExport,
        onOpenCommunityDecks = onOpenCommunityDecks,
        onQueryChange = viewModel::onQueryChange,
        onQuickFilterSelect = viewModel::onQuickFilterSelect,
        onCategorySelect = viewModel::onCategorySelect,
        onSpeak = viewModel::onSpeak,
        onToggleFavorite = viewModel::onToggleFavorite,
        onSaveCustomWord = viewModel::onSaveCustomWord,
        onDeleteCustomWord = viewModel::onDeleteCustomWord,
        installTtsIntentProvider = { viewModel.audioController.buildInstallTtsVoiceIntent() },
        onRecheckTtsVoice = { viewModel.audioController.recheckVoiceStatus() }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VocabularyContent(
    state: VocabularyUiState,
    voiceStatus: TtsVoiceStatus,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onStartFlashcards: (categoryId: Int?) -> Unit,
    onOpenAcademicDictionary: () -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenDeckImportExport: () -> Unit,
    onOpenCommunityDecks: () -> Unit,
    onQueryChange: (String) -> Unit,
    onQuickFilterSelect: (VocabQuickFilter) -> Unit,
    onCategorySelect: (Int?) -> Unit,
    onSpeak: (String) -> Unit,
    onToggleFavorite: (Word) -> Unit,
    onSaveCustomWord: (
        editingWord: Word?,
        term: String,
        transcription: String,
        translation: String,
        example: String,
        explanationRu: String,
        categoryId: Int?,
        languageId: Int?
    ) -> Unit,
    onDeleteCustomWord: (Word) -> Unit,
    installTtsIntentProvider: () -> android.content.Intent = { android.content.Intent() },
    onRecheckTtsVoice: () -> Unit = {}
) {
    val glass = LocalLiquidGlassPalette.current
    val showToast = LocalShowGlassToast.current
    val openProfileSheet = LocalOpenProfileSheet.current

    var selectedWord by remember { mutableStateOf<Word?>(null) }
    var showWordEditor by remember { mutableStateOf(false) }
    var editingWord by remember { mutableStateOf<Word?>(null) }
    var wordPendingDelete by remember { mutableStateOf<Word?>(null) }
    var showToolsSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0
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
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(role = Role.Button) { onStartFlashcards(state.selectedCategoryId) }
                                .semantics { contentDescription = "Повторить карточки SM-2 (${state.dueCount})" },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = glass.greenSoft,
                                border = BorderStroke(1.dp, glass.green.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Style,
                                        contentDescription = null,
                                        tint = glass.green,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "SM-2 · ${state.dueCount}",
                                        style = MonoTagTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                                        color = glass.green,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    },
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
                contentPadding = PaddingValues(top = 6.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Compact Large Title Header with term count pill
                item(key = "vocab_header") {
                    LargeTitleHeader(
                        title = "Словарь",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        trailing = {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = glass.cyanSoft,
                                border = BorderStroke(1.dp, glass.cyan.copy(alpha = 0.28f))
                            ) {
                                Text(
                                    text = "${formatCountSpaced(state.words.size)} слов",
                                    style = MonoTagTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = glass.cyan,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    )
                }

                // 2. Compact 3-segment mode switcher: Базовый / Академический / Языки
                item(key = "vocab_mode_switcher") {
                    DictionaryModeSwitcher(
                        onOpenAcademicDictionary = onOpenAcademicDictionary,
                        onOpenLanguages = onOpenLanguages,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 3. Compact Liquid Glass Search Field
                item(key = "vocab_search") {
                    LiquidGlassSearchField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        placeholderText = "Поиск термина, перевода или IPA...",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 4. Single Horizontally Scrollable Filter Chips Row (Quick + Categories)
                item(key = "vocab_filters") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(VocabQuickFilter.entries, key = { "quick_${it.name}" }) { filter ->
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
                                onClick = { onQuickFilterSelect(filter) }
                            )
                        }
                        items(state.categories, key = { "cat_${it.id}" }) { cat ->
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
                                onClick = { onCategorySelect(cat.id) }
                            )
                        }
                    }
                }

                // 5. TTS Voice Status Banner (only shown when voice data needs attention)
                if (voiceStatus is TtsVoiceStatus.MissingVoiceData ||
                    voiceStatus is TtsVoiceStatus.Error ||
                    voiceStatus is TtsVoiceStatus.ReadyOnlineOnly
                ) {
                    item(key = "vocab_tts_banner") {
                        TtsVoiceStatusBanner(
                            voiceStatus = voiceStatus,
                            installIntentProvider = installTtsIntentProvider,
                            onRecheck = onRecheckTtsVoice,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                // 6. Term Cards (starts cleanly in upper half of first screen)
                if (state.words.isEmpty()) {
                    item(key = "vocab_empty") {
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
                                onSpeak(word.term)
                                showToast("Озвучка: ${word.term}", glass.cyan)
                            },
                            onToggleFavorite = { onToggleFavorite(word) },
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
                    onSpeak(word.term)
                    showToast("Озвучка: ${word.term}", glass.cyan)
                },
                onSpeakExample = {
                    onSpeak(word.example)
                    showToast("Озвучка примера", glass.cyan)
                },
                onToggleFavorite = {
                    onToggleFavorite(word)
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
                onSaveCustomWord(editingWord, term, ipa, ru, ex, expl, catId, langId)
                showWordEditor = false
            }
        )
    }

    wordPendingDelete?.let { target ->
        ConfirmDialog(
            title = "Удалить термин?",
            message = "Термин «${target.term}» будет удалён из пользовательского словаря. История занятий сохранится.",
            onConfirm = {
                onDeleteCustomWord(target)
                wordPendingDelete = null
            },
            onDismiss = { wordPendingDelete = null }
        )
    }
}

@Composable
private fun DictionaryModeSwitcher(
    onOpenAcademicDictionary: () -> Unit,
    onOpenLanguages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = glass.card,
        border = BorderStroke(1.dp, glass.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModeSegmentPill(
                label = "Базовый",
                isActive = true,
                onClick = {},
                modifier = Modifier.weight(1f)
            )
            ModeSegmentPill(
                label = "Академический",
                isActive = false,
                onClick = onOpenAcademicDictionary,
                modifier = Modifier.weight(1f)
            )
            ModeSegmentPill(
                label = "Языки",
                isActive = false,
                onClick = onOpenLanguages,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ModeSegmentPill(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(shape)
            .background(if (isActive) glass.cyanSoft else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = isActive },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = if (isActive) glass.cyan else glass.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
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
            .heightIn(min = 44.dp),
        shape = RoundedCornerShape(14.dp),
        color = glass.cardSolid,
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = if (isFocused) glass.cyan else glass.borderStrong
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = if (isFocused) glass.cyan else glass.textMuted,
                modifier = Modifier.size(18.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp),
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
