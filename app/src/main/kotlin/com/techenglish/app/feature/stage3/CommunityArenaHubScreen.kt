package com.techenglish.app.feature.stage3

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.config.FeatureFlags
import com.techenglish.app.core.designsystem.BentoTile
import com.techenglish.app.core.designsystem.FrostedLargeTitleTopBar
import com.techenglish.app.core.designsystem.GlassCard
import com.techenglish.app.core.designsystem.LargeTitleHeader
import com.techenglish.app.core.designsystem.LocalLiquidGlassPalette
import com.techenglish.app.core.designsystem.ProfileAvatarButton
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.navigation.LocalOpenProfileSheet

private data class ArenaBentoEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val onClick: () -> Unit
)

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
    onOpenPeerReview: () -> Unit
) {
    val stage4bEnabled by FeatureFlags.stage4bEnabledFlow.collectAsStateWithLifecycle()
    val stage4cEnabled by FeatureFlags.stage4cEnabledFlow.collectAsStateWithLifecycle()
    val glass = LocalLiquidGlassPalette.current
    val openProfileSheet = LocalOpenProfileSheet.current
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24
        }
    }

    val bentoItems = buildList {
        if (stage4cEnabled) {
            add(
                ArenaBentoEntry(
                    title = "PvP 1v1",
                    subtitle = "Дуэль · 60 сек",
                    icon = Icons.Rounded.Bolt,
                    tint = glass.amber,
                    bg = glass.amberSoft,
                    onClick = onOpenPvpDuel
                )
            )
        }
        add(
            ArenaBentoEntry(
                title = "Лидерборды",
                subtitle = "Top-10 и Лиги",
                icon = Icons.Rounded.EmojiEvents,
                tint = glass.amber,
                bg = glass.amberSoft,
                onClick = onOpenLeaderboards
            )
        )
        if (stage4cEnabled) {
            add(
                ArenaBentoEntry(
                    title = "Peer Review",
                    subtitle = "Кейс дня · голос",
                    icon = Icons.Rounded.RateReview,
                    tint = glass.rose,
                    bg = glass.roseSoft,
                    onClick = onOpenPeerReview
                )
            )
        }
        if (stage4bEnabled) {
            add(
                ArenaBentoEntry(
                    title = "AI-ментор",
                    subtitle = "Интервью и PR",
                    icon = Icons.Rounded.AutoAwesome,
                    tint = glass.violet,
                    bg = glass.violetSoft,
                    onClick = onOpenAiMentor
                )
            )
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            FrostedLargeTitleTopBar(
                compactTitle = "Арена",
                isScrolled = isScrolled,
                trailingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = glass.amberSoft,
                            border = BorderStroke(1.dp, glass.amber.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = glass.amber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Лиги · 16+",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.amber,
                                    maxLines = 1
                                )
                            }
                        }
                        ProfileAvatarButton(onClick = openProfileSheet)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = navigationBarContentPadding(horizontal = 16.dp, top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                LargeTitleHeader(
                    title = "Арена",
                    subtitle = "Сообщество и Арена"
                )
            }

            if (bentoItems.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        bentoItems.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { entry ->
                                    BentoTile(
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

            if (stage4bEnabled || stage4cEnabled) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Арена, WebSockets и AI-практика",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = glass.textPrimary
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        if (stage4bEnabled) {
                            CommunityHubRow(
                                icon = Icons.Rounded.AutoAwesome,
                                tint = glass.violet,
                                iconBg = glass.violetSoft,
                                title = "AI-ментор (Интервью и PR Review)",
                                subtitle = "Через серверный прокси • Согласие, лимиты, без PII",
                                onClick = onOpenAiMentor
                            )
                        }
                        if (stage4cEnabled) {
                            if (stage4bEnabled) HorizontalDivider(color = glass.border)
                            CommunityHubRow(
                                icon = Icons.Rounded.Bolt,
                                tint = glass.amber,
                                iconBg = glass.amberSoft,
                                title = "1v1 PvP-дуэли в реальном времени",
                                subtitle = "60 секунд • 8 серверных вопросов • тренировочный фолбэк 15 с",
                                onClick = onOpenPvpDuel
                            )
                            HorizontalDivider(color = glass.border)
                            CommunityHubRow(
                                icon = Icons.Rounded.RateReview,
                                tint = glass.rose,
                                iconBg = glass.roseSoft,
                                title = "Peer Review Arena (Кейс дня)",
                                subtitle = "Текст или голос ≤ 20 с (TTL 30 дн. в S3/MinIO) и разбор от коллег",
                                onClick = onOpenPeerReview
                            )
                            HorizontalDivider(color = glass.border)
                            CommunityHubRow(
                                icon = Icons.Rounded.Forum,
                                tint = glass.cyan,
                                iconBg = glass.cyanSoft,
                                title = "Тематические комнаты (WebSockets)",
                                subtitle = "#code-review-practice, #daily-standup, #interviews, #backend-english",
                                onClick = onOpenThematicRooms
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Рейтинги, друзья и вклад в словарь (16+)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = glass.textPrimary
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    CommunityHubRow(
                        icon = Icons.Rounded.EmojiEvents,
                        tint = glass.amber,
                        iconBg = glass.amberSoft,
                        title = "Лидерборды Top-10 и Лиги",
                        subtitle = "Неделя, Лига, Друзья, Стек • кэш работает офлайн",
                        onClick = onOpenLeaderboards
                    )
                    HorizontalDivider(color = glass.border)
                    CommunityHubRow(
                        icon = Icons.Rounded.Group,
                        tint = glass.green,
                        iconBg = glass.greenSoft,
                        title = "Друзья, QR-код и лента",
                        subtitle = "Поиск по @username, пинги 1/24ч, реакции и модерация",
                        onClick = onOpenFriends
                    )
                    if (stage4bEnabled) {
                        HorizontalDivider(color = glass.border)
                        CommunityHubRow(
                            icon = Icons.Rounded.Groups,
                            tint = glass.cyan,
                            iconBg = glass.cyanSoft,
                            title = "Учебные отряды (Squads 5–10)",
                            subtitle = "Недельная цель XP и нерейтинговый бонус-множитель",
                            onClick = onOpenSquads
                        )
                    }
                    HorizontalDivider(color = glass.border)
                    CommunityHubRow(
                        icon = Icons.AutoMirrored.Rounded.LibraryBooks,
                        tint = glass.violet,
                        iconBg = glass.violetSoft,
                        title = "Колоды сообщества (Community Decks)",
                        subtitle = "Публикация из «Мои слова», рейтинг и скачивание в 1 тап",
                        onClick = onOpenCommunityDecks
                    )
                    if (stage4bEnabled) {
                        HorizontalDivider(color = glass.border)
                        CommunityHubRow(
                            icon = Icons.Rounded.WorkspacePremium,
                            tint = glass.green,
                            iconBg = glass.greenSoft,
                            title = "PR в словарь (Краудсорсинг)",
                            subtitle = "Допуск Middle+ / 14 дн. / 100 слов • Бейдж Contributor",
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
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = glass.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = glass.textMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}
