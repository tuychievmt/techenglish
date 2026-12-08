package com.techenglish.app.feature.stage3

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.config.FeatureFlags
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.LocalShowTactileToast
import com.techenglish.app.core.designsystem.TactileActionTile
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileHeader
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.domain.model.DailyQuest
import com.techenglish.domain.model.DailyQuestType
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

private data class ArenaModeEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val onClick: () -> Unit
)

@Suppress("UNUSED_PARAMETER")
@Composable
fun CommunityArenaHubScreen(
    onBack: () -> Unit,
    onOpenLeaderboards: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenCommunityDecks: () -> Unit,
    onOpenAiMentor: () -> Unit,
    onOpenSquads: () -> Unit,
    onOpenCrowdsourcePr: () -> Unit,
    onOpenThematicRooms: () -> Unit,
    onOpenPvpDuel: () -> Unit,
    onOpenPeerReview: () -> Unit,
    onOpenSignIn: () -> Unit = {},
    viewModel: ArenaHubViewModel = hiltViewModel()
) {
    val stage4bEnabled by FeatureFlags.stage4bEnabledFlow.collectAsStateWithLifecycle()
    val stage4cEnabled by FeatureFlags.stage4cEnabledFlow.collectAsStateWithLifecycle()
    val arenaState by viewModel.uiState.collectAsStateWithLifecycle()
    val showToast = LocalShowTactileToast.current
    val palette = TactileTheme.palette

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg -> showToast(msg, palette.accentGold) }
    }

    CommunityArenaHubContent(
        leagueLabel = arenaState.leagueLabel,
        dailyQuests = arenaState.dailyQuests,
        stage4bEnabled = stage4bEnabled,
        stage4cEnabled = stage4cEnabled,
        onClaimQuest = viewModel::claimQuest,
        onOpenLeaderboards = onOpenLeaderboards,
        onOpenFriends = onOpenFriends,
        onOpenCommunityDecks = onOpenCommunityDecks,
        onOpenSquads = onOpenSquads,
        onOpenCrowdsourcePr = onOpenCrowdsourcePr,
        onOpenThematicRooms = onOpenThematicRooms,
        onOpenPvpDuel = onOpenPvpDuel,
        onOpenPeerReview = onOpenPeerReview,
        isGuest = arenaState.isGuest,
        onOpenSignIn = onOpenSignIn
    )
}

@Composable
internal fun CommunityArenaHubContent(
    leagueLabel: String,
    dailyQuests: ImmutableList<DailyQuest> = persistentListOf(),
    stage4bEnabled: Boolean,
    stage4cEnabled: Boolean,
    onClaimQuest: (DailyQuestType) -> Unit = {},
    onOpenLeaderboards: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenCommunityDecks: () -> Unit,
    onOpenSquads: () -> Unit,
    onOpenCrowdsourcePr: () -> Unit,
    onOpenThematicRooms: () -> Unit,
    onOpenPvpDuel: () -> Unit,
    onOpenPeerReview: () -> Unit,
    isGuest: Boolean = false,
    onOpenSignIn: () -> Unit = {}
) {
    val palette = TactileTheme.palette
    val listState = rememberLazyListState()
    val isScrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    val competitiveModes = buildList {
        if (stage4cEnabled) {
            add(
                ArenaModeEntry(
                    title = "PvP 1v1 Дуэли",
                    subtitle = "Дуэль · 60 сек",
                    icon = Icons.Rounded.Bolt,
                    tint = palette.accentGold,
                    bg = palette.bgCanvas,
                    onClick = onOpenPvpDuel
                )
            )
            add(
                ArenaModeEntry(
                    title = "Тематические комнаты",
                    subtitle = "Чаты WS · 4 канала",
                    icon = Icons.Rounded.Forum,
                    tint = palette.accentBlue,
                    bg = palette.bgCanvas,
                    onClick = onOpenThematicRooms
                )
            )
            add(
                ArenaModeEntry(
                    title = "Peer Review Arena",
                    subtitle = "Кейс дня · голос",
                    icon = Icons.Rounded.RateReview,
                    tint = palette.dangerRed,
                    bg = palette.bgCanvas,
                    onClick = onOpenPeerReview
                )
            )
        }
        if (stage4bEnabled) {
            add(
                ArenaModeEntry(
                    title = "Отряды (Squads)",
                    subtitle = "Команда · XP бонус",
                    icon = Icons.Rounded.Groups,
                    tint = palette.accentPurple,
                    bg = palette.bgCanvas,
                    onClick = onOpenSquads
                )
            )
        }
    }

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                compactTitle = "Арена",
                isScrolled = isScrolled,
                modifier = Modifier.statusBarsPadding(),
                trailingContent = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surfaceCard)
                            .border(2.dp, palette.accentGold, RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button, onClick = onOpenLeaderboards)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = palette.accentGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Лига: $leagueLabel",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accentGold,
                            maxLines = 1
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                TactileHeader(
                    title = "Арена",
                    subtitle = "Сообщество и Арена"
                )
            }

            if (isGuest) {
                item { ArenaGuestSignInCard(onOpenSignIn = onOpenSignIn) }
            }

            // Block 1: Daily Quests
            item {
                DailyQuestsSection(
                    quests = dailyQuests,
                    onClaimQuest = onClaimQuest
                )
            }

            // Block 2: Competitive modes grid
            if (competitiveModes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Соревнования и режимы",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.textPrimary
                        )
                        competitiveModes.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { entry ->
                                    TactileActionTile(
                                        title = entry.title,
                                        subtitle = entry.subtitle,
                                        icon = entry.icon,
                                        iconTint = entry.tint,
                                        iconBg = entry.bg,
                                        onClick = entry.onClick,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Block 2 continued: Rankings & Community list
            item {
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Рейтинги и сообщество",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    CommunityHubRow(
                        icon = Icons.Rounded.EmojiEvents,
                        tint = palette.accentGold,
                        title = "Лидерборды",
                        subtitle = "Top-10 и недельные лиги · офлайн-кэш",
                        onClick = onOpenLeaderboards
                    )
                    HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                    CommunityHubRow(
                        icon = Icons.Rounded.Group,
                        tint = palette.primaryGreen,
                        title = "Друзья и лента",
                        subtitle = "Поиск по @username, QR-код, пинги и реакции",
                        onClick = onOpenFriends
                    )
                    HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                    CommunityHubRow(
                        icon = Icons.AutoMirrored.Rounded.LibraryBooks,
                        tint = palette.accentPurple,
                        title = "Колоды сообщества",
                        subtitle = "Публикация, рейтинг и скачивание в 1 тап",
                        onClick = onOpenCommunityDecks
                    )
                    if (stage4bEnabled) {
                        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                        CommunityHubRow(
                            icon = Icons.Rounded.WorkspacePremium,
                            tint = palette.accentBlue,
                            title = "Краудсорсинг PR",
                            subtitle = "Предложить новый термин и заработать +20 XP",
                            onClick = onOpenCrowdsourcePr
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityHubRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = TactileTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.bgCanvas)
                .border(2.dp, palette.borderSubtle, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Guests see one CTA to the clean OAuth screen: leagues, PvP and squads need a cloud account. */
@Composable
private fun ArenaGuestSignInCard(onOpenSignIn: () -> Unit) {
    val palette = TactileTheme.palette
    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = palette.borderSubtle,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Лиги, дуэли и рейтинг доступны после входа в аккаунт.",
                style = MaterialTheme.typography.bodyMedium,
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
    }
}
