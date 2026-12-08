package com.techenglish.app.feature.stage4c

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.feature.stage3.OfflineModeBanner
import com.techenglish.domain.model.RoomChatMessage
import com.techenglish.domain.model.ThematicRoomChannel

@Composable
fun ThematicRoomsScreen(
    onBack: () -> Unit,
    viewModel: ThematicRoomsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    ThematicRoomsContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSelectRoom = viewModel::selectRoom,
        onSendMessage = viewModel::sendMessage,
        onReportAndBlock = viewModel::reportAndBlockMessage
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThematicRoomsContent(
    state: ThematicRoomsUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onSelectRoom: (ThematicRoomChannel) -> Unit,
    onSendMessage: (String) -> Unit,
    onReportAndBlock: (RoomChatMessage, String, Boolean) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var moderationTarget by remember { mutableStateOf<RoomChatMessage?>(null) }

    val palette = TactileTheme.palette
    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Тематические комнаты",
                onBack = onBack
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
                item { OfflineModeBanner("Офлайн-режим: показана локальная история сообщений.") }
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThematicRoomChannel.entries.forEach { room ->
                        TactileChip(
                            label = room.title,
                            selected = state.selectedRoom == room,
                            onClick = { onSelectRoom(room) },
                            useMonoStyle = true
                        )
                    }
                }
            }

            item {
                TactileCard(
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.selectedRoom.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(state.selectedRoom.descriptionRu, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                        if (state.isWebSocketConnected) {
                            Icon(Icons.Rounded.Wifi, contentDescription = "Подключено", tint = palette.primaryGreen)
                        }
                    }
                }
            }

            item {
                TactileCard(
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val len = draft.trim().length
                        TactileTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            label = "Сообщение в ${state.selectedRoom.title}",
                            supportingText = if (len in 0..4) "Минимум 5 символов ($len/5)" else null,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Chunky3DButton(
                            text = "Отправить",
                            onClick = {
                                onSendMessage(draft)
                                draft = ""
                            },
                            leadingIcon = Icons.AutoMirrored.Rounded.Send,
                            enabled = len >= 5 && !state.isBusy,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (state.messages.isEmpty()) {
                item {
                    TactileCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Forum, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(32.dp))
                            Text("В комнате пока нет сообщений", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(
                                text = "Поделитесь фразой с Code Review или вопросом с интервью.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(state.messages, key = { it.id }) { msg ->
                    TactileCard(
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "@${msg.authorUsername} • ${msg.authorRankTitle}",
                                    style = MonoTagTextStyle,
                                    color = palette.accentBlue
                                )
                                IconButton(
                                    onClick = { moderationTarget = msg },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Flag,
                                        contentDescription = "Пожаловаться на сообщение",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                    }
                }
            }
        }
    }

    moderationTarget?.let { target ->
        Stage4CModerationDialog(
            title = "Пожаловаться на сообщение @${target.authorUsername}",
            onDismiss = { moderationTarget = null },
            onSubmit = { reason, blockAuthor ->
                onReportAndBlock(target, reason, blockAuthor)
                moderationTarget = null
            }
        )
    }
}

@Composable
internal fun Stage4CModerationDialog(
    title: String,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, blockAuthor: Boolean) -> Unit
) {
    var reason by remember { mutableStateOf("Спам или нарушение правил сообщества") }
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
