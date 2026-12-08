package com.techenglish.app.feature.vocabulary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.audio.TtsVoiceStatus
import com.techenglish.app.core.designsystem.ConfirmDialog
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.IpaTextStyle
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.NumericCounterTextStyle
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.TactileAvatarBadge
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileHeader
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TermTitleTextStyle
import com.techenglish.app.core.designsystem.TtsVoiceStatusBanner
import com.techenglish.app.core.designsystem.categoryIconVector
import com.techenglish.app.core.designsystem.formatCountSpaced
import com.techenglish.app.core.navigation.LocalOpenProfileSheet
import com.techenglish.domain.model.Word
import kotlinx.coroutines.launch

@Composable
fun VocabularyScreen(
    onStartFlashcards: (categoryId: Int?) -> Unit,
    onOpenAcademicDictionary: () -> Unit = {},
    onOpenLanguages: () -> Unit = {},
    onOpenDeckImportExport: () -> Unit = {},
    onOpenCommunityDecks: () -> Unit = {},
    embeddedInReferenceHub: Boolean = false,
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
        onRecheckTtsVoice = { viewModel.audioController.recheckVoiceStatus() },
        embeddedInReferenceHub = embeddedInReferenceHub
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
    onRecheckTtsVoice: () -> Unit = {},
    embeddedInReferenceHub: Boolean = false
) {
    val palette = TactileTheme.palette
    val coroutineScope = rememberCoroutineScope()
    val openProfileSheet = LocalOpenProfileSheet.current

    var selectedWord by remember { mutableStateOf<Word?>(null) }
    var showWordEditor by remember { mutableStateOf(false) }
    var editingWord by remember { mutableStateOf<Word?>(null) }
    var wordPendingDelete by remember { mutableStateOf<Word?>(null) }
    var showToolsSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val isScrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    val fabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 24 }
    }

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { TactileSnackbarHost(snackbarHostState) },
        topBar = {
            if (!embeddedInReferenceHub) {
                TactileTopBar(
                    compactTitle = "Словарь",
                    isScrolled = isScrolled,
                    leadingContent = {
                        Sm2PracticePill(
                            dueCount = state.dueCount,
                            onClick = { onStartFlashcards(state.selectedCategoryId) }
                        )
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
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(palette.surfaceCard)
                                        .border(2.dp, palette.borderSubtle, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapVert,
                                        contentDescription = "Импорт, экспорт и колоды сообщества",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            TactileAvatarBadge(onClick = openProfileSheet)
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            Box(
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.primaryGreen)
                    .border(2.dp, palette.primaryGreenLip, RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button) {
                        editingWord = null
                        showWordEditor = true
                    },
                contentAlignment = Alignment.Center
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
                        tint = palette.onPrimaryGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    AnimatedVisibility(visible = fabExpanded) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Добавить слово",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.onPrimaryGreen,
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
                .background(palette.bgCanvas)
                .padding(padding),
            contentPadding = PaddingValues(top = 10.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!embeddedInReferenceHub) {
                item(key = "vocab_header") {
                    TactileHeader(
                        title = "Словарь",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.surfaceCard)
                                    .border(2.dp, palette.accentBlue, RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "${formatCountSpaced(state.words.size)} слов",
                                    style = NumericCounterTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = palette.accentBlue,
                                    maxLines = 1
                                )
                            }
                        }
                    )
                }
            }

            // Search bar + compact SM-2 practice launcher
            item(key = "vocab_search") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TactileSearchField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        placeholderText = "Поиск термина, перевода или IPA...",
                        modifier = Modifier.weight(1f)
                    )
                    if (embeddedInReferenceHub) {
                        Sm2PracticePill(
                            dueCount = state.dueCount,
                            onClick = { onStartFlashcards(state.selectedCategoryId) }
                        )
                        IconButton(
                            onClick = { showToolsSheet = true },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceCard)
                                    .border(2.dp, palette.borderSubtle, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "Импорт, экспорт и колоды сообщества",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Single Horizontally Scrollable Filter Chips Row (Quick + Categories)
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
                        TactileFilterChip(
                            label = label,
                            selected = selected,
                            accentColor = palette.accentBlue,
                            onClick = { onQuickFilterSelect(filter) }
                        )
                    }
                    items(state.categories, key = { "cat_${it.id}" }) { cat ->
                        val selected = state.selectedCategoryId == cat.id
                        TactileFilterChip(
                            label = cat.name,
                            selected = selected,
                            accentColor = palette.accentPurple,
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIconVector(cat.icon),
                                    contentDescription = null,
                                    tint = if (selected) palette.accentPurple else palette.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            onClick = { onCategorySelect(cat.id) }
                        )
                    }
                }
            }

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
                            coroutineScope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(
                                    message = "Озвучка: ${word.term}",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        },
                        onToggleFavorite = { onToggleFavorite(word) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }

    if (showToolsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showToolsSheet = false },
            containerColor = palette.bgCanvas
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
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.textPrimary
                )
                TactileCard(
                    onClick = {
                        showToolsSheet = false
                        onOpenAcademicDictionary()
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
                            Icon(Icons.Rounded.Style, contentDescription = null, tint = palette.accentPurple)
                            Text("Академический словарь", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.textSecondary)
                    }
                }
                TactileCard(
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
                            Icon(Icons.Rounded.ImportExport, contentDescription = null, tint = palette.primaryGreen)
                            Text("Импорт / экспорт колод", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.textSecondary)
                    }
                }
                TactileCard(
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
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = palette.accentBlue)
                            Text("Колоды сообщества", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.textSecondary)
                    }
                }
            }
        }
    }

    selectedWord?.let { word ->
        ModalBottomSheet(
            onDismissRequest = { selectedWord = null },
            containerColor = palette.bgCanvas
        ) {
            WordDetailSheetContent(
                word = word,
                onSpeakTerm = {
                    onSpeak(word.term)
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = "Озвучка: ${word.term}",
                            duration = SnackbarDuration.Short
                        )
                    }
                },
                onSpeakExample = {
                    onSpeak(word.example)
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = "Озвучка примера",
                            duration = SnackbarDuration.Short
                        )
                    }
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
private fun Sm2PracticePill(
    dueCount: Int,
    onClick: () -> Unit
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 44.dp)
            .clip(shape)
            .background(palette.correctTileSurface)
            .border(2.dp, palette.primaryGreen, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Повторить карточки SM-2 ($dueCount)" }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Style,
                contentDescription = null,
                tint = palette.primaryGreen,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "SM-2 · $dueCount",
                style = NumericCounterTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                color = palette.primaryGreen,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TactileSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholderText: String,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(palette.surfaceCard)
            .border(2.dp, if (isFocused) palette.accentBlue else palette.borderSubtle, shape)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = if (isFocused) palette.accentBlue else palette.textSecondary,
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
                    color = palette.textSecondary,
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
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                cursorBrush = SolidColor(palette.accentBlue)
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
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TactileFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(if (selected) palette.selectedTileSurface else palette.surfaceCard)
            .border(2.dp, if (selected) accentColor else palette.borderSubtle, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) leadingIcon()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = if (selected) accentColor else palette.textSecondary,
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
    val palette = TactileTheme.palette
    val (masteryBg, masteryFg, masteryText) = when {
        word.isMastered -> Triple(palette.correctTileSurface, palette.primaryGreen, "SRS · ${word.intervalDays} дн.")
        word.isLearned -> Triple(palette.selectedTileSurface, palette.accentBlue, "SRS · ${word.repetitions}")
        else -> Triple(palette.surfaceElevated, palette.accentGold, "К повторению")
    }

    TactileCard(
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
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.surfaceElevated)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = word.languageName ?: word.categoryName,
                            style = MonoTagTextStyle,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (word.transcription.isNotBlank()) {
                    Text(
                        text = word.transcription,
                        style = IpaTextStyle,
                        color = palette.accentBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = word.translation,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(masteryBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = masteryText,
                        style = MonoTagTextStyle,
                        color = masteryFg,
                        maxLines = 1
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
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.selectedTileSurface)
                            .border(2.dp, palette.accentBlue, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Озвучить термин",
                            tint = palette.accentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = if (word.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Избранное",
                        tint = if (word.isFavorite) palette.accentGold else palette.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
