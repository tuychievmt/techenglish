package com.techenglish.app.feature.stage4c

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.tactileCardColors
import com.techenglish.app.core.designsystem.tactileTopAppBarColors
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
            TopAppBar(
                title = { Text("Тематические комнаты (Rooms)") },
                colors = tactileTopAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        snackbarHost = { TactileSnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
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
                        FilterChip(
                            selected = state.selectedRoom == room,
                            onClick = { onSelectRoom(room) },
                            label = { Text(room.title, style = MonoTagTextStyle) }
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = palette.surfaceCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.selectedRoom.title, style = MaterialTheme.typography.titleSmall)
                            Text(state.selectedRoom.descriptionRu, style = MaterialTheme.typography.bodySmall)
                        }
                        if (state.isWebSocketConnected) {
                            Icon(Icons.Rounded.Wifi, contentDescription = "WebSocket подключён", tint = TechColors.EmeraldDark)
                        }
                    }
                }
            }

            item {
                ElevatedCard(colors = tactileCardColors(), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            label = { Text("Сообщение в ${state.selectedRoom.title}") },
                            supportingText = {
                                val len = draft.trim().length
                                if (len in 0..4) Text("Минимум 5 символов ($len/5)")
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onSendMessage(draft)
                                draft = ""
                            },
                            enabled = draft.trim().length >= 5 && !state.isBusy
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Отправить")
                        }
                    }
                }
            }

            if (state.messages.isEmpty()) {
                item {
                    ElevatedCard(colors = tactileCardColors(), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(32.dp))
                            Text("В комнате пока нет сообщений", style = MaterialTheme.typography.titleSmall)
                            Text("Поделитесь фразой с Code Review или вопросом с интервью.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else {
                items(state.messages, key = { it.id }) { msg ->
                    ElevatedCard(colors = tactileCardColors(), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "@${msg.authorUsername} • ${msg.authorRankTitle}",
                                    style = MonoTagTextStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { moderationTarget = msg },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.Flag, contentDescription = "Пожаловаться на сообщение", modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(msg.body, style = MaterialTheme.typography.bodyMedium)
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
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Причина жалобы") },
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
                    Text("Также заблокировать автора", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(reason, blockAuthor) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Отправить жалобу")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
