package com.techenglish.app.feature.stage3

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileQrCode
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.tactileSwitchColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// =========================================================================
// 4. Friends, QR Invite, Activity Feed & Ping Screen (ФТ-12.1–12.3, Errata E2)
// =========================================================================

@Composable
fun FriendsAndFeedScreen(
    onBack: () -> Unit,
    onOpenSignIn: () -> Unit = {},
    viewModel: FriendsAndFeedViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var friendQuery by remember { mutableStateOf("") }
    var moderationTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    val palette = TactileTheme.palette
    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Друзья и лента",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.isOffline) {
                item { OfflineModeBanner("Офлайн-режим: показан кэш друзей и ленты активности.") }
            }

            item {
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Добавить друга по @username", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        TactileTextField(
                            value = friendQuery,
                            onValueChange = { friendQuery = it },
                            label = "@username друга",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Chunky3DButton(
                            text = "Добавить друга",
                            onClick = {
                                viewModel.addFriend(friendQuery)
                                friendQuery = ""
                            },
                            leadingIcon = Icons.Rounded.PersonAdd,
                            enabled = friendQuery.isNotBlank() && !state.isBusy,
                            modifier = Modifier.fillMaxWidth()
                        )

                        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)

                        if (state.isGuest || state.currentUsername.isBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = palette.accentBlue, modifier = Modifier.size(20.dp))
                                    Text("Персональный QR-код", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                }
                                Text(
                                    text = "Войдите в аккаунт, чтобы получить личную ссылку и QR-код для приглашения друзей.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                                Chunky3DButton(
                                    text = "ВОЙТИ В АККАУНТ",
                                    onClick = onOpenSignIn,
                                    containerColor = palette.accentBlue,
                                    lipColor = palette.accentBlueLip,
                                    contentColor = palette.onAccentBlue,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            val inviteLink = "techenglish://invite/@${state.currentUsername}"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TactileQrCode(content = inviteLink, size = 112.dp)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = palette.accentBlue, modifier = Modifier.size(18.dp))
                                        Text("QR-приглашение", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                    }
                                    Text(inviteLink, style = MonoTagTextStyle, color = palette.accentBlue)
                                    Chunky3DButton(
                                        text = "Поделиться",
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, "Добавляйся ко мне в TechEnglish: $inviteLink")
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(intent, "Поделиться приглашением")) }
                                        },
                                        leadingIcon = Icons.Rounded.Share,
                                        containerColor = palette.accentBlue,
                                        lipColor = palette.accentBlueLip,
                                        contentColor = palette.onAccentBlue,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Разрешить «Пнуть» (Ping) от друзей", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                Text(
                                    text = "Не чаще 1 раза в 24 часа, можно отключить в любой момент",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = state.allowFriendPings,
                                onCheckedChange = viewModel::setAllowFriendPings,
                                colors = tactileSwitchColors()
                            )
                        }
                    }
                }
            }

            item {
                Text("Друзья (${state.friends.size})", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            if (state.friends.isEmpty()) {
                item {
                    Text(
                        text = "Список друзей пока пуст. Найдите коллег по @username или отправьте QR-ссылку.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            } else {
                items(state.friends, key = { it.userId }) { friend ->
                    TactileCard(
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                PresetAvatarBadge(avatarKey = friend.avatarKey, sizeDp = 40)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("@${friend.username}", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                    Text(
                                        text = "${friend.rankTitle} • Серия: ${friend.streakDays} дн.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TactileChip(
                                    label = "Пнуть",
                                    selected = false,
                                    onClick = { viewModel.pingFriend(friend) },
                                    leadingIcon = Icons.Rounded.NotificationsActive
                                )
                                IconButton(onClick = { moderationTarget = friend.userId to friend.username }) {
                                    Icon(Icons.Rounded.Flag, contentDescription = "Пожаловаться / заблокировать", tint = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Лента активности друзей", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            if (state.feed.isEmpty()) {
                item {
                    Text(
                        text = "События друзей (достижения, серии, закрытые модули) появятся здесь после синхронизации.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            } else {
                items(state.feed, key = { it.id }) { item ->
                    val timeLabel = Instant.ofEpochMilli(item.createdAt)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("dd.MM HH:mm"))
                    TactileCard(
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("@${item.actorUsername} • $timeLabel", style = MonoTagTextStyle, color = palette.accentBlue)
                                Spacer(Modifier.height(4.dp))
                                Text(item.summaryRu, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                            }
                            TactileChip(
                                label = "${item.reactionCount}",
                                selected = false,
                                onClick = { viewModel.reactToFeedItem(item.id) },
                                leadingIcon = Icons.Rounded.ThumbUp,
                                useMonoStyle = true
                            )
                        }
                    }
                }
            }
        }
    }

    moderationTarget?.let { (targetId, targetUsername) ->
        var reason by remember { mutableStateOf("Неприемлемый ник или спам") }
        AlertDialog(
            onDismissRequest = { moderationTarget = null },
            containerColor = palette.surfaceCard,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Модерация: @$targetUsername") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Вы можете отправить жалобу и заблокировать пользователя.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    TactileTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = "Причина жалобы",
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Chunky3DButton(
                    text = "Заблокировать",
                    onClick = {
                        viewModel.reportAndBlockUser(targetId, targetUsername, reason)
                        moderationTarget = null
                    },
                    leadingIcon = Icons.Rounded.Block,
                    containerColor = palette.dangerRed,
                    lipColor = palette.dangerRedLip,
                    contentColor = palette.onDangerRed
                )
            },
            dismissButton = {
                TextButton(onClick = { moderationTarget = null }) { Text("Отмена", color = palette.textSecondary) }
            }
        )
    }
}
