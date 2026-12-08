package com.techenglish.app.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.ErrorStateView
import com.techenglish.app.core.designsystem.FrostedLargeTitleTopBar
import com.techenglish.app.core.designsystem.LargeTitleHeader
import com.techenglish.app.core.designsystem.LocalLiquidGlassPalette
import com.techenglish.app.core.designsystem.LocalShowGlassToast
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.ProfileAvatarButton
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.formatCountSpaced
import com.techenglish.app.core.navigation.LocalOpenProfileSheet

@Suppress("UNUSED_PARAMETER")
@Composable
fun HomeScreen(
    onStartLearning: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onOpenAcademicDictionary: () -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenCompare: () -> Unit,
    onOpenDocs: () -> Unit,
    onOpenScenarios: () -> Unit,
    onOpenListening: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenLeaderboards: () -> Unit = {},
    onOpenFriends: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        when (val current = state) {
            HomeUiState.Loading -> SkeletonListPlaceholder(
                itemCount = 5,
                modifier = Modifier.statusBarsPadding()
            )
            is HomeUiState.Error -> ErrorStateView(
                message = current.message,
                modifier = Modifier.statusBarsPadding()
            )
            is HomeUiState.Content -> HomeContent(
                content = current,
                onSpeakWord = { term -> viewModel.audioController.speakQuick(term) },
                onStartLearning = onStartLearning,
                onOpenVocabulary = onOpenVocabulary,
                onOpenLanguages = onOpenLanguages,
                onOpenDocs = onOpenDocs,
                onOpenScenarios = onOpenScenarios,
                onOpenStatistics = onOpenStatistics
            )
        }
    }
}

@Composable
internal fun HomeContent(
    content: HomeUiState.Content,
    onSpeakWord: (String) -> Unit,
    onStartLearning: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onOpenLanguages: () -> Unit,
    onOpenDocs: () -> Unit,
    onOpenScenarios: () -> Unit,
    onOpenStatistics: () -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    val openProfileSheet = LocalOpenProfileSheet.current
    val showToast = LocalShowGlassToast.current
    val daily = content.dailyProgress
    val level = daily.levelProgress
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0
        }
    }
    var chestClaimed by rememberSaveable { mutableStateOf(false) }

    val firstPack = content.categoryPacks.firstOrNull()
    val remaining = (daily.dailyGoal - daily.reviewedCardsToday).coerceAtLeast(0)
    val journeyNodes = remember(
        firstPack,
        daily.dueWordsCount,
        remaining,
        daily.isGoalReached,
        content.languagesCount,
        content.completedScenariosCount,
        chestClaimed
    ) {
        listOf(
            JourneyNodeSpec(
                id = "node_done_pack",
                title = firstPack?.categoryName ?: "HTTP & Idempotency",
                subtitle = if (firstPack != null) {
                    "${firstPack.learnedWords}/${firstPack.totalWords} слов · Офлайн"
                } else {
                    "Пройдено · 100%"
                },
                kind = JourneyNodeKind.DONE,
                icon = Icons.Rounded.Check,
                offsetX = (-18).dp,
                onClick = onOpenVocabulary
            ),
            JourneyNodeSpec(
                id = "node_active_sm2",
                title = "Повторение SM-2 · ${daily.dueWordsCount.coerceAtLeast(6)} слов",
                subtitle = if (daily.isGoalReached) "Цель дня выполнена · +45 XP" else "Осталось $remaining · +45 XP",
                kind = JourneyNodeKind.ACTIVE,
                icon = Icons.Rounded.PlayArrow,
                offsetX = 22.dp,
                badgeText = if (daily.isGoalReached) "ПОВТОРИТЬ" else "НАЧАТЬ",
                onClick = onStartLearning
            ),
            JourneyNodeSpec(
                id = "node_languages_code",
                title = "Разбор кода и языки",
                subtitle = "${content.languagesCount} языков · сравнение EN / RU",
                kind = JourneyNodeKind.SECONDARY,
                icon = Icons.Rounded.Code,
                offsetX = (-22).dp,
                onClick = onOpenLanguages
            ),
            JourneyNodeSpec(
                id = "node_practice_scenarios",
                title = "Инженерные сценарии",
                subtitle = "Пройдено: ${content.completedScenariosCount} · PR & Standup",
                kind = JourneyNodeKind.SECONDARY,
                icon = Icons.Rounded.Forum,
                offsetX = 18.dp,
                onClick = onOpenScenarios
            ),
            JourneyNodeSpec(
                id = "node_daily_chest",
                title = if (chestClaimed) "Сундук открыт (+50 XP)" else "Сундук дня (+50 XP)",
                subtitle = if (daily.isGoalReached) "Нажми, чтобы забрать награду" else "Бонус за дневной урок",
                kind = JourneyNodeKind.CHEST,
                icon = Icons.Rounded.CardGiftcard,
                offsetX = 0.dp,
                isClaimed = chestClaimed,
                onClick = {
                    if (!chestClaimed) {
                        chestClaimed = true
                        showToast("Сундук дня открыт! +50 XP", glass.amber)
                    } else {
                        showToast("Сундук дня уже открыт (+50 XP)", glass.green)
                    }
                }
            )
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FrostedLargeTitleTopBar(
            compactTitle = "Путь · Ур. ${level.level}",
            isScrolled = isScrolled,
            modifier = Modifier.zIndex(1f),
            leadingContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TopStatPillButton(
                        icon = Icons.Rounded.LocalFireDepartment,
                        label = "${daily.streakDays}",
                        tint = glass.amber,
                        containerColor = glass.amberSoft,
                        contentDescription = "Серия ${daily.streakDays} дней",
                        onClick = onOpenStatistics
                    )
                    TopStatPillButton(
                        icon = Icons.Rounded.Bolt,
                        label = formatCountSpaced(level.totalXp),
                        tint = glass.cyan,
                        containerColor = glass.cyanSoft,
                        contentDescription = "Опыт ${level.totalXp} XP",
                        onClick = onOpenStatistics
                    )
                }
            },
            trailingContent = {
                ProfileAvatarButton(onClick = openProfileSheet)
            }
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. iOS Large Title Header + Quick Docs Chip
            item(key = "home_large_title") {
                LargeTitleHeader(
                    title = "Путь",
                    subtitle = "Ур. ${level.level} · ${level.rankTitleRu}",
                    trailing = {
                        QuickDocsChip(onClick = onOpenDocs)
                    }
                )
            }

            // 2. Hero Mission Card (1 tap SM-2 start without scrolling)
            item(key = "home_hero_mission") {
                HeroMissionCard(
                    moduleLabel = firstPack?.categoryName ?: "Distributed Systems",
                    daily = daily,
                    onStartLearning = onStartLearning
                )
            }

            // 3. S-Path Journey Map with bounded local-coordinate cubic Bezier curve
            item(key = "home_s_path") {
                SPathJourneyMap(nodes = journeyNodes)
            }

            // 4. Word of the Day Card with 48.dp TTS button + GlassToast
            item(key = "home_word_of_day") {
                WordOfTheDaySpotlightCard(
                    word = content.wordOfTheDay,
                    onSpeak = onSpeakWord,
                    onOpenVocabulary = onOpenVocabulary
                )
            }
        }
    }
}

@Composable
private fun TopStatPillButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    containerColor: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = containerColor,
            border = BorderStroke(1.dp, tint.copy(alpha = 0.28f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MonoTagTextStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold),
                    color = tint,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun QuickDocsChip(
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Открыть справку и документацию" },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = glass.cyanSoft,
            border = BorderStroke(1.dp, glass.cyan.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = null,
                    tint = glass.cyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Справка",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = glass.cyan,
                    maxLines = 1
                )
            }
        }
    }
}
