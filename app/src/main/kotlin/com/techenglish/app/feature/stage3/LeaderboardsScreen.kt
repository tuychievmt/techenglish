package com.techenglish.app.feature.stage3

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.database.entity.LeaderboardCacheEntity
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileSegmentedControl
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.domain.model.LeaderboardTab

// =========================================================================
// 3. Top-10 Segmented Leaderboards & Weekly Leagues (ФТ-11.1–11.2, НФТ-7.1)
// =========================================================================

@Composable
fun LeaderboardsScreen(
    onBack: () -> Unit,
    viewModel: LeaderboardsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    LeaderboardsContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSelectTab = viewModel::selectTab,
        onRefresh = viewModel::refresh
    )
}

@Composable
fun LeaderboardsContent(
    state: LeaderboardsUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onSelectTab: (LeaderboardTab) -> Unit,
    onRefresh: () -> Unit
) {
    val top10 = state.entries.filter { it.rank <= 10 }
    val pinnedCurrentUser = state.entries.firstOrNull { it.isCurrentUser && it.rank > 10 }
    val tabs = LeaderboardTab.entries
    val selectedIdx = tabs.indexOf(state.selectedTab).coerceAtLeast(0)

    val palette = TactileTheme.palette
    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Лидерборды и Лиги",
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
                .padding(padding),
            contentPadding = navigationBarContentPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isOffline) {
                item {
                    OfflineModeBanner("Офлайн-режим: показан кэш лидерборда из локальной БД.")
                }
            }

            item {
                TactileSegmentedControl(
                    options = tabs.map { it.labelRu },
                    selectedIndex = selectedIdx,
                    onSelect = { idx -> onSelectTab(tabs[idx]) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                TactileCard(
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = palette.accentGold)
                        Text(
                            text = "Обновление лиг каждый понедельник в 00:00. Топ-3 переходят в лигу выше, последние 3 — ниже.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            if (top10.isEmpty()) {
                item {
                    TactileCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(36.dp))
                            Text("Пока нет участников в этой вкладке", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                text = "Войдите в аккаунт и обновите список, чтобы увидеть рейтинг участников.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(top10, key = { "${it.tab}_${it.userId}" }) { row ->
                    LeaderboardEntryRow(row)
                }
            }

            if (pinnedCurrentUser != null) {
                item {
                    HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                    Spacer(Modifier.height(4.dp))
                    Text("Ваша позиция:", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    LeaderboardEntryRow(pinnedCurrentUser)
                }
            }
        }
    }
}

@Composable
private fun LeaderboardEntryRow(entry: LeaderboardCacheEntity) {
    val palette = TactileTheme.palette
    TactileCard(
        containerColor = if (entry.isCurrentUser) palette.selectedTileSurface else palette.surfaceCard,
        borderColor = if (entry.isCurrentUser) palette.accentBlue else palette.borderSubtle,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text(
                    text = "#${entry.rank}",
                    style = MonoTagTextStyle,
                    fontWeight = FontWeight.Bold,
                    color = when (entry.rank) {
                        1 -> palette.accentGold
                        2 -> palette.accentBlue
                        3 -> palette.primaryGreen
                        else -> palette.textSecondary
                    },
                    modifier = Modifier.width(34.dp)
                )
                PresetAvatarBadge(avatarKey = entry.avatarKey, sizeDp = 34)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "@${entry.username}${if (entry.isCurrentUser) " (вы)" else ""}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${entry.rankTitle} • ${entry.league}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            Text(
                text = "${entry.weeklyXp} XP",
                style = MonoTagTextStyle,
                fontWeight = FontWeight.Bold,
                color = palette.accentBlue
            )
        }
    }
}
