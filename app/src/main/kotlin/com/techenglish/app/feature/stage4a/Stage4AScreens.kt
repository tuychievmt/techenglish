package com.techenglish.app.feature.stage4a

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileSegmentedControl
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.feature.stage3.OfflineModeBanner
import com.techenglish.domain.model.CommentSortOrder
import com.techenglish.domain.model.CommunityComment
import com.techenglish.domain.model.CommunityDeck
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// =========================================================================
// 1. Comments & Mnemonics Screen (ФТ-13.1 — StackOverflow Format)
// =========================================================================

@Composable
fun CommentsMnemonicsScreen(
    onBack: () -> Unit,
    viewModel: CommentsMnemonicsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    CommentsMnemonicsContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSelectSort = viewModel::setSortOrder,
        onRefresh = viewModel::refresh,
        onPostComment = viewModel::postComment,
        onVote = viewModel::voteComment,
        onReportAndBlock = viewModel::reportAndBlockComment
    )
}

@Composable
fun CommentsMnemonicsContent(
    state: CommentsMnemonicsUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onSelectSort: (CommentSortOrder) -> Unit,
    onRefresh: () -> Unit,
    onPostComment: (String) -> Unit,
    onVote: (CommunityComment, Int) -> Unit,
    onReportAndBlock: (CommunityComment, String, Boolean) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var moderationTarget by remember { mutableStateOf<CommunityComment?>(null) }
    val sortOrders = CommentSortOrder.entries
    val selectedSortIdx = sortOrders.indexOf(state.sortOrder).coerceAtLeast(0)

    val palette = TactileTheme.palette
    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Комментарии и мнемоники",
                subtitle = state.targetTitle.ifBlank { null },
                onBack = onBack,
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Обновить", tint = palette.textPrimary)
                    }
                }
            )
        },
        snackbarHost = { TactileSnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .imePadding(),
            contentPadding = navigationBarContentPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isOffline) {
                item {
                    OfflineModeBanner("Офлайн-режим: показаны сохранённые мнемоники.")
                }
            }

            item {
                TactileCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Поделиться мнемоникой или опытом с собеседования",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        val len = draft.trim().length
                        TactileTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            label = "Подсказка по запоминанию (5–1000 символов)",
                            supportingText = if (len in 0..4) "Минимум 5 символов ($len/5)" else null,
                            singleLine = false,
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Chunky3DButton(
                            text = "Опубликовать комментарий",
                            onClick = {
                                onPostComment(draft)
                                draft = ""
                            },
                            leadingIcon = Icons.AutoMirrored.Rounded.Send,
                            enabled = len >= 5 && !state.isBusy,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                TactileSegmentedControl(
                    options = sortOrders.map { it.labelRu },
                    selectedIndex = selectedSortIdx,
                    onSelect = { idx -> onSelectSort(sortOrders[idx]) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.comments.isEmpty()) {
                item {
                    TactileCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Forum, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(36.dp))
                            Text("Пока нет комментариев", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                text = "Напишите первую мнемонику или реальный пример употребления с собеседования!",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(state.comments, key = { it.id }) { comment ->
                    CommentCard(
                        comment = comment,
                        onUpvote = { onVote(comment, 1) },
                        onDownvote = { onVote(comment, -1) },
                        onReport = { moderationTarget = comment }
                    )
                }
            }
        }
    }

    moderationTarget?.let { target ->
        UgcModerationDialog(
            title = "Пожаловаться на комментарий @${target.authorUsername}",
            onDismiss = { moderationTarget = null },
            onSubmit = { reason, blockAuthor ->
                onReportAndBlock(target, reason, blockAuthor)
                moderationTarget = null
            }
        )
    }
}

@Composable
private fun CommentCard(
    comment: CommunityComment,
    onUpvote: () -> Unit,
    onDownvote: () -> Unit,
    onReport: () -> Unit
) {
    val palette = TactileTheme.palette
    val dateLabel = Instant.ofEpochMilli(comment.createdAtMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("dd.MM HH:mm"))

    TactileCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onUpvote, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Голос за",
                        tint = if (comment.userVote == 1) palette.primaryGreen else palette.textSecondary
                    )
                }
                Text(
                    text = "${comment.score}",
                    style = MonoTagTextStyle,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        comment.score > 0 -> palette.primaryGreen
                        comment.score < 0 -> palette.dangerRed
                        else -> palette.textPrimary
                    }
                )
                IconButton(onClick = onDownvote, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Голос против",
                        tint = if (comment.userVote == -1) palette.dangerRed else palette.textSecondary
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "@${comment.authorUsername} • ${comment.authorRankTitle}",
                        style = MonoTagTextStyle,
                        color = palette.accentBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onReport, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Rounded.Flag,
                            contentDescription = "Пожаловаться на комментарий",
                            modifier = Modifier.size(18.dp),
                            tint = palette.textSecondary
                        )
                    }
                }
                Text(text = comment.body, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = dateLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(13.dp), tint = palette.textSecondary)
                        Text("${comment.upvotes}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Rounded.ThumbDown, contentDescription = null, modifier = Modifier.size(13.dp), tint = palette.textSecondary)
                        Text("${comment.downvotes}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. Community Decks Screen (ФТ-13.2 + ФТ-9.4 UGC Moderation)
// =========================================================================

@Composable
fun CommunityDecksScreen(
    onBack: () -> Unit,
    viewModel: CommunityDecksViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    CommunityDecksContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSearchChange = viewModel::setSearchQuery,
        onTagClick = viewModel::setTagFilter,
        onRefresh = viewModel::refreshFromServer,
        onDownloadDeck = viewModel::downloadDeckToRoom,
        onPublishDeck = viewModel::publishFromMyWords,
        onRateDeck = viewModel::rateDeck,
        onReportAndBlock = viewModel::reportAndBlockDeck
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityDecksContent(
    state: CommunityDecksUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onSearchChange: (String) -> Unit,
    onTagClick: (String) -> Unit,
    onRefresh: () -> Unit,
    onDownloadDeck: (CommunityDeck) -> Unit,
    onPublishDeck: (String, String, String) -> Unit,
    onRateDeck: (CommunityDeck, Int) -> Unit,
    onReportAndBlock: (CommunityDeck, String, Boolean) -> Unit
) {
    var showPublishDialog by remember { mutableStateOf(false) }
    var ratingTarget by remember { mutableStateOf<CommunityDeck?>(null) }
    var moderationTarget by remember { mutableStateOf<CommunityDeck?>(null) }
    val popularTags = listOf("backend", "android", "kotlin", "interview", "devops", "system-design")

    val palette = TactileTheme.palette
    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Колоды сообщества",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Обновить", tint = palette.textPrimary)
                    }
                }
            )
        },
        snackbarHost = { TactileSnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .imePadding(),
            contentPadding = navigationBarContentPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isOffline) {
                item {
                    OfflineModeBanner("Офлайн-режим: скачивание сохранённых колод доступно без интернета.")
                }
            }

            item {
                TactileCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TactileTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchChange,
                            label = "Поиск колод по названию или тегу",
                            singleLine = true,
                            showClearButton = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            popularTags.forEach { tag ->
                                TactileChip(
                                    label = "#$tag",
                                    selected = state.selectedTag == tag,
                                    onClick = { onTagClick(tag) },
                                    useMonoStyle = true
                                )
                            }
                        }
                        Chunky3DButton(
                            text = "Опубликовать из «Мои слова» (${state.myCustomWordsCount})",
                            onClick = { showPublishDialog = true },
                            leadingIcon = Icons.Rounded.CloudUpload,
                            containerColor = palette.accentBlue,
                            lipColor = palette.accentBlueLip,
                            contentColor = palette.onAccentBlue,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            items(state.decks, key = { it.id }) { deck ->
                TactileCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(deck.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "@${deck.authorUsername} • ${deck.termCount} слов",
                                        style = MonoTagTextStyle,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(13.dp), tint = palette.textSecondary)
                                    Text(
                                        text = "${deck.downloadsCount}",
                                        style = MonoTagTextStyle,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.surfaceElevated)
                                        .border(1.5.dp, palette.accentGold, RoundedCornerShape(8.dp))
                                        .clickable { ratingTarget = deck }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.Star, contentDescription = "Оценить", tint = palette.accentGold, modifier = Modifier.size(15.dp))
                                    Text("${"%.1f".format(deck.rating)}", style = MonoTagTextStyle, color = palette.accentGold)
                                }
                                IconButton(onClick = { moderationTarget = deck }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.Flag, contentDescription = "Пожаловаться на колоду", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (deck.description.isNotBlank()) {
                            Text(deck.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }

                        if (deck.tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                deck.tags.forEach { tag ->
                                    Text(
                                        text = "#$tag",
                                        style = MonoTagTextStyle,
                                        color = palette.accentPurple,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(palette.surfaceElevated)
                                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Chunky3DButton(
                                text = if (deck.isDownloadedLocally) "Обновить офлайн" else "Скачать офлайн",
                                onClick = { onDownloadDeck(deck) },
                                leadingIcon = if (deck.isDownloadedLocally) Icons.Rounded.CheckCircle else Icons.Rounded.CloudDownload,
                                enabled = !state.isBusy,
                                modifier = Modifier.weight(1f)
                            )
                            Chunky3DButton(
                                text = "Оценить",
                                onClick = { ratingTarget = deck },
                                containerColor = palette.surfaceElevated,
                                lipColor = palette.borderSubtle,
                                contentColor = palette.textPrimary,
                                borderColor = palette.borderSubtle
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPublishDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var tags by remember { mutableStateOf("backend, interview") }
        AlertDialog(
            onDismissRequest = { showPublishDialog = false },
            containerColor = palette.surfaceCard,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Публикация из «Мои слова»") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Будут опубликованы ваши пользовательские термины (${state.myCustomWordsCount} шт.) из категории «Мои слова».",
                        style = MaterialTheme.typography.bodySmall
                    )
                    TactileTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "Название колоды",
                        supportingText = if (title.trim().length < 4) "Минимум 4 символа" else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TactileTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = "Краткое описание",
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TactileTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = "Теги через запятую",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Chunky3DButton(
                    text = "Опубликовать",
                    onClick = {
                        onPublishDeck(title, desc, tags)
                        showPublishDialog = false
                    },
                    enabled = title.trim().length >= 4
                )
            },
            dismissButton = {
                TextButton(onClick = { showPublishDialog = false }) { Text("Отмена", color = palette.textSecondary) }
            }
        )
    }

    ratingTarget?.let { target ->
        var selectedStars by remember { mutableIntStateOf(5) }
        AlertDialog(
            onDismissRequest = { ratingTarget = null },
            containerColor = palette.surfaceCard,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Оценить «${target.title}»") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    (1..5).forEach { stars ->
                        TactileChip(
                            label = "$stars",
                            selected = selectedStars == stars,
                            accentColor = palette.accentGold,
                            onClick = { selectedStars = stars },
                            trailingContent = {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(13.dp))
                            },
                            useMonoStyle = true
                        )
                    }
                }
            },
            confirmButton = {
                Chunky3DButton(
                    text = "Отправить",
                    onClick = {
                        onRateDeck(target, selectedStars)
                        ratingTarget = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { ratingTarget = null }) { Text("Отмена", color = palette.textSecondary) }
            }
        )
    }

    moderationTarget?.let { target ->
        UgcModerationDialog(
            title = "Пожаловаться на колоду «${target.title}»",
            onDismiss = { moderationTarget = null },
            onSubmit = { reason, blockAuthor ->
                onReportAndBlock(target, reason, blockAuthor)
                moderationTarget = null
            }
        )
    }
}

@Composable
private fun UgcModerationDialog(
    title: String,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, blockAuthor: Boolean) -> Unit
) {
    var reason by remember { mutableStateOf("Спам или недостоверный контент") }
    var blockAuthor by remember { mutableStateOf(false) }

    val palette = TactileTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceCard,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Контент будет скрыт у вас немедленно и отправлен в очередь модерации.",
                    style = MaterialTheme.typography.bodySmall
                )
                TactileTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = "Причина жалобы",
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { blockAuthor = !blockAuthor }
                ) {
                    Checkbox(checked = blockAuthor, onCheckedChange = { blockAuthor = it })
                    Spacer(Modifier.width(6.dp))
                    Text("Также заблокировать автора", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                }
            }
        },
        confirmButton = {
            Chunky3DButton(
                text = "Отправить жалобу",
                onClick = { onSubmit(reason, blockAuthor) },
                leadingIcon = Icons.Rounded.Block,
                containerColor = palette.dangerRed,
                lipColor = palette.dangerRedLip,
                contentColor = palette.onDangerRed
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = palette.textSecondary) }
        }
    )
}
