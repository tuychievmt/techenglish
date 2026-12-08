package com.techenglish.app.feature.scenarios

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.LocalLiquidGlassPalette
import com.techenglish.app.core.designsystem.LocalShowTactileToast
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.StatusBadge
import com.techenglish.app.core.designsystem.Tactile3DButton
import com.techenglish.app.core.designsystem.TactileActionTile
import com.techenglish.app.core.designsystem.TactileAvatarBadge
import com.techenglish.app.core.designsystem.TactileButtonTone
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileHeader
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TerminalSearchField
import com.techenglish.app.core.navigation.LocalOpenProfileSheet
import com.techenglish.domain.model.ScenarioType
import com.techenglish.domain.model.WorkPhrase
import com.techenglish.domain.model.WorkScenario
import kotlinx.coroutines.launch

@Composable
fun PracticeHubScreen(
    onOpenScenario: (Int) -> Unit,
    onOpenDocs: () -> Unit,
    onOpenListening: () -> Unit,
    onOpenReadOwnDocs: () -> Unit = {},
    onOpenDebugTheLog: () -> Unit = {},
    onOpenPronunciation: () -> Unit = {},
    onOpenTimeAttack: () -> Unit = {},
    viewModel: PracticeHubViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val glass = LocalLiquidGlassPalette.current
    val showToast = LocalShowTactileToast.current
    val openProfileSheet = LocalOpenProfileSheet.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            showToast(msg, glass.green)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TactileTopBar(
                compactTitle = "Практика",
                isScrolled = isScrolled,
                trailingContent = {
                    TactileAvatarBadge(onClick = openProfileSheet)
                }
            )

            if (state.isLoading) {
                SkeletonListPlaceholder(modifier = Modifier.weight(1f))
                return@Column
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 0. Large Title Header
                item(key = "practice_header") {
                    TactileHeader(
                        title = "Практика",
                        subtitle = "Инженерные тренажёры",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 1. Top Hero GlassCard — Разбор кода
                item(key = "practice_hero_code") {
                    CodeBreakdownHeroCard(
                        onClick = onOpenReadOwnDocs,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // 2. Compact 2x2 Bento Grid (all 4 primary trainers immediately visible)
                item(key = "practice_bento_grid") {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TactileActionTile(
                                title = "Debug Log",
                                subtitle = "Deadlock & OOM",
                                icon = Icons.Rounded.BugReport,
                                iconTint = glass.rose,
                                iconBg = glass.roseSoft,
                                onClick = onOpenDebugTheLog,
                                modifier = Modifier.weight(1f)
                            )
                            TactileActionTile(
                                title = "Документация",
                                subtitle = "166 статей · глоссарий",
                                icon = Icons.AutoMirrored.Rounded.MenuBook,
                                iconTint = glass.cyan,
                                iconBg = glass.cyanSoft,
                                onClick = onOpenDocs,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TactileActionTile(
                                title = "Блиц 60 сек",
                                subtitle = "Таймер и комбо",
                                icon = Icons.Rounded.Bolt,
                                iconTint = glass.amber,
                                iconBg = glass.amberSoft,
                                onClick = onOpenTimeAttack,
                                modifier = Modifier.weight(1f)
                            )
                            TactileActionTile(
                                title = "Сценарии",
                                subtitle = "PR Review & Standup",
                                icon = Icons.Rounded.Forum,
                                iconTint = glass.green,
                                iconBg = glass.greenSoft,
                                onClick = {
                                    viewModel.selectTab(0)
                                    val featured = state.scenarios.firstOrNull()
                                    if (featured != null && listState.firstVisibleItemIndex >= 2) {
                                        onOpenScenario(featured.id)
                                    } else {
                                        coroutineScope.launch {
                                            listState.animateScrollToItem(4)
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 3. Remaining trainers in compact GlassCards (Listening & Shadowing)
                item(key = "practice_extra_trainers") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactTrainerCard(
                            icon = Icons.Rounded.Headphones,
                            tint = glass.rose,
                            iconBg = glass.roseSoft,
                            title = "Аудирование",
                            subtitle = "Диктант офлайн",
                            onClick = onOpenListening,
                            modifier = Modifier.weight(1f)
                        )
                        CompactTrainerCard(
                            icon = Icons.Rounded.Mic,
                            tint = glass.violet,
                            iconBg = glass.violetSoft,
                            title = "Shadowing",
                            subtitle = "Произношение",
                            onClick = onOpenPronunciation,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 4. Segmented Tab Selector: Сценарии / Фразы
                item(key = "practice_tabs") {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        SegmentedButton(
                            selected = state.selectedTab == 0,
                            onClick = { viewModel.selectTab(0) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2)
                        ) {
                            Text(
                                text = "Сценарии (${state.scenarios.size})",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        SegmentedButton(
                            selected = state.selectedTab == 1,
                            onClick = { viewModel.selectTab(1) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2)
                        ) {
                            Text(
                                text = "Фразы (${state.phrases.size})",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // 5. Scenario Type Filter Chips
                item(key = "practice_filter_chips") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(ScenarioType.entries, key = { it.name }) { type ->
                            FilterChip(
                                selected = state.selectedScenarioType == type,
                                onClick = { viewModel.toggleType(type) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                label = { Text(type.labelRu, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }

                if (state.selectedTab == 0) {
                    if (state.scenarios.isEmpty()) {
                        item(key = "practice_scenarios_empty") {
                            EmptyStateView(
                                title = "Сценарии не найдены",
                                subtitle = "Сбросьте фильтр, чтобы увидеть все тренажёры.",
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(state.scenarios, key = { it.id }) { scenario ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                ScenarioCard(
                                    scenario = scenario,
                                    isCompleted = scenario.id in state.completedScenarioIds,
                                    onClick = { onOpenScenario(scenario.id) }
                                )
                            }
                        }
                    }
                } else {
                    item(key = "practice_phrase_search") {
                        TerminalSearchField(
                            value = state.phraseQuery,
                            onValueChange = viewModel::onPhraseQueryChange,
                            placeholderText = "Поиск рабочей фразы на EN или RU...",
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    if (state.phrases.isEmpty()) {
                        item(key = "practice_phrases_empty") {
                            EmptyStateView(
                                title = "Фразы не найдены",
                                subtitle = "Попробуйте другой поисковый запрос.",
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(state.phrases, key = { it.id }) { phrase ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                WorkPhraseCard(
                                    phrase = phrase,
                                    onSpeak = {
                                        viewModel.speak(phrase.phraseEn)
                                        showToast("Озвучка: ${phrase.phraseEn.take(28)}", glass.cyan)
                                    },
                                    onSave = { viewModel.savePhraseToVocabulary(phrase) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeBreakdownHeroCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    val shape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 8.dp, shape = shape, clip = false),
        shape = shape,
        color = glass.cardSolid,
        border = BorderStroke(1.dp, glass.cyan.copy(alpha = 0.38f))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.cyan.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width, 0f),
                        radius = size.width * 0.68f
                    ),
                    radius = size.width * 0.68f,
                    center = Offset(size.width, 0f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, glass.specular, Color.Transparent)
                        )
                    )
                    .align(Alignment.TopCenter)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(50), color = glass.cyanSoft) {
                        Text(
                            text = "РЕКОМЕНДУЕМ",
                            style = MonoTagTextStyle,
                            color = glass.cyan,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Импорт .md · README · код",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Разбор кода",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = glass.textPrimary
                    )
                    Text(
                        text = "Вставь свой README, PR или сниппет кода — изучай английские термины прямо в контексте.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textSecondary
                    )
                }

                Tactile3DButton(
                    text = "ОТКРЫТЬ РАЗБОР КОДА",
                    onClick = onClick,
                    tone = TactileButtonTone.CYAN,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CompactTrainerCard(
    icon: ImageVector,
    tint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    TactileCard(
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 56.dp),
        cornerRadius = 18.dp,
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconBg,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = glass.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ScenarioCard(
    scenario: WorkScenario,
    isCompleted: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    TactileCard(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 56.dp),
        cornerRadius = 20.dp,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(text = scenario.type.labelRu)
                    StatusBadge(
                        text = scenario.exerciseType.labelRu,
                        containerColor = glass.cyanSoft,
                        contentColor = glass.cyan
                    )
                    StatusBadge(text = scenario.difficulty)
                }
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Пройдено",
                        tint = glass.green,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = scenario.title,
                style = MaterialTheme.typography.titleMedium,
                color = glass.textPrimary
            )
            Text(
                text = scenario.promptRu,
                style = MaterialTheme.typography.bodySmall,
                color = glass.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WorkPhraseCard(
    phrase: WorkPhrase,
    onSpeak: () -> Unit,
    onSave: () -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(text = phrase.category.labelRu)
                    StatusBadge(text = phrase.difficulty)
                }
                Row {
                    IconButton(
                        onClick = onSpeak,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Озвучить фразу",
                            tint = glass.cyan
                        )
                    }
                    IconButton(
                        onClick = onSave,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = "Добавить в словарь",
                            tint = glass.violet
                        )
                    }
                }
            }
            Text(
                text = phrase.phraseEn,
                style = MaterialTheme.typography.titleSmall,
                color = glass.textPrimary
            )
            Text(
                text = phrase.translationRu,
                style = MaterialTheme.typography.bodyMedium,
                color = glass.cyan
            )
            Text(
                text = phrase.contextRu,
                style = MaterialTheme.typography.bodySmall,
                color = glass.textSecondary
            )
        }
    }
}
