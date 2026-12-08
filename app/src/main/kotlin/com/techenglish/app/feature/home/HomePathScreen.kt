package com.techenglish.app.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.ErrorStateView
import com.techenglish.app.core.designsystem.LocalShowTactileToast
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TopStatsBar
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.PathNode
import com.techenglish.domain.model.PathNodeStatus
import com.techenglish.domain.model.PathNodeType
import com.techenglish.domain.model.TrackUnit
import kotlinx.coroutines.launch

const val PATH_SCROLL_TO_ACTIVE_TAG = "path_scroll_to_active"

private data class StickyUnitBannerState(
    val unit: TrackUnit,
    val bgColor: Color,
    val lipColor: Color
)

private sealed interface PathListRow {
    val key: String
    val unit: TrackUnit

    data class UnitDividerRow(
        override val unit: TrackUnit,
        val examNode: PathNode
    ) : PathListRow {
        override val key: String = "divider_${unit.id}"
    }

    data class NodeRow(
        override val unit: TrackUnit,
        val node: PathNode,
        val indexInUnit: Int,
        val globalIndex: Int
    ) : PathListRow {
        override val key: String = "node_${node.id}"
    }
}

@Composable
fun HomePathScreen(
    onOpenLesson: (trackId: LearningTrackId, nodeId: String) -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenMentor: () -> Unit,
    viewModel: HomePathViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val showToast = LocalShowTactileToast.current
    val palette = TactileTheme.palette
    var chestReward by remember { mutableStateOf<ChestRewardEvent?>(null) }

    LaunchedEffect(Unit) {
        viewModel.chestEvents.collect { event ->
            chestReward = event
            showToast("Сундук открыт: +${event.xpEarned} XP!", palette.accentGold)
        }
    }

    HomePathContent(
        state = state,
        onSelectTrack = viewModel::onSelectTrack,
        onStartLesson = { node -> onOpenLesson(state.activeTrackId, node.id) },
        onClaimChest = viewModel::onClaimChest,
        onSpeakTerm = viewModel::onSpeakTerm,
        onOpenStatistics = onOpenStatistics,
        onOpenMentor = onOpenMentor
    )

    chestReward?.let { reward ->
        AlertDialog(
            onDismissRequest = { chestReward = null },
            containerColor = palette.surfaceCard,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = null,
                    tint = palette.accentGold,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(
                    text = "Сундук открыт!",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "Вы получили +${reward.xpEarned} XP за продвижение по треку.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Chunky3DButton(
                    text = "ОТЛИЧНО",
                    onClick = { chestReward = null },
                    containerColor = palette.accentGold,
                    lipColor = palette.accentGoldLip,
                    contentColor = palette.onAccentGold,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }
}

@Composable
internal fun HomePathContent(
    state: HomePathUiState,
    onSelectTrack: (LearningTrackId) -> Unit,
    onStartLesson: (PathNode) -> Unit,
    onClaimChest: (PathNode) -> Unit,
    onSpeakTerm: (String) -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenMentor: () -> Unit
) {
    val palette = TactileTheme.palette
    var showTrackSwitcher by remember { mutableStateOf(false) }
    var selectedNodeId by remember(state.activeTrackId) { mutableStateOf<String?>(null) }
    var cheatSheetUnit by remember { mutableStateOf<TrackUnit?>(null) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val rows: List<PathListRow> = remember(state.units) {
        buildList {
            var globalIdx = 0
            state.units.forEachIndexed { unitIdx, unit ->
                if (unitIdx > 0) {
                    val examNode = unit.nodes.lastOrNull { it.type == PathNodeType.UNIT_EXAM }
                        ?: unit.nodes.lastOrNull()
                    if (examNode != null) {
                        add(PathListRow.UnitDividerRow(unit = unit, examNode = examNode))
                    }
                }
                unit.nodes.forEachIndexed { idxInUnit, node ->
                    add(
                        PathListRow.NodeRow(
                            unit = unit,
                            node = node,
                            indexInUnit = idxInUnit,
                            globalIndex = globalIdx++
                        )
                    )
                }
            }
        }
    }

    val activeRowIndex = remember(rows, state.activeNodeId) {
        rows.indexOfFirst { it is PathListRow.NodeRow && it.node.id == state.activeNodeId }
    }

    val stickyBannerState by remember(rows, listState, palette) {
        derivedStateOf {
            val unit = rows.getOrNull(listState.firstVisibleItemIndex)?.unit ?: state.units.firstOrNull()
            unit?.let {
                val (bg, lip) = resolveUnitAccentPair(it, palette)
                StickyUnitBannerState(unit = it, bgColor = bg, lipColor = lip)
            }
        }
    }

    val activeOffScreenDirection by remember(activeRowIndex, listState) {
        derivedStateOf {
            if (activeRowIndex < 0) 0
            else {
                val visible = listState.layoutInfo.visibleItemsInfo
                if (visible.isEmpty()) 0
                else {
                    val first = visible.first().index
                    val last = visible.last().index
                    when {
                        activeRowIndex < first -> -1 // above
                        activeRowIndex > last -> 1   // below
                        else -> 0
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgCanvas)
                    .statusBarsPadding()
            ) {
                TopStatsBar(
                    trackTitle = state.trackTitleRu,
                    xp = state.totalXp,
                    streakDays = state.streakDays,
                    aiCharges = state.aiCharges,
                    trackIcon = trackIconFor(state.activeTrackId),
                    onTrackClick = { showTrackSwitcher = !showTrackSwitcher },
                    onXpClick = onOpenStatistics,
                    onStreakClick = onOpenStatistics,
                    onAiChargesClick = onOpenMentor
                )
                TrackSwitcherSheet(
                    visible = showTrackSwitcher,
                    tracks = state.tracks,
                    onSelectTrack = { trackId ->
                        onSelectTrack(trackId)
                        showTrackSwitcher = false
                        selectedNodeId = null
                    }
                )
                stickyBannerState?.let { banner ->
                    StickyUnitBanner(
                        unit = banner.unit,
                        bgColor = banner.bgColor,
                        lipColor = banner.lipColor,
                        onOpenCheatSheet = { cheatSheetUnit = banner.unit }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
        ) {
            when {
                state.isLoading -> SkeletonListPlaceholder(modifier = Modifier.padding(16.dp))
                state.errorMessage != null -> ErrorStateView(
                    message = state.errorMessage,
                    onRetry = { onSelectTrack(state.activeTrackId) }
                )
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 14.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        itemsIndexed(rows, key = { _, row -> row.key }) { _, row ->
                            when (row) {
                                is PathListRow.UnitDividerRow -> {
                                    UnitJumpDivider(
                                        unit = row.unit,
                                        onJumpHere = { onStartLesson(row.examNode) }
                                    )
                                }
                                is PathListRow.NodeRow -> {
                                    val (accent, lip) = resolveUnitAccentPair(row.unit, palette)
                                    val completedInUnit = row.unit.nodes.count { it.status == PathNodeStatus.COMPLETED }
                                    val unitFraction = if (row.unit.nodes.isEmpty()) 0f
                                    else completedInUnit.toFloat() / row.unit.nodes.size
                                    val isSelected = selectedNodeId == row.node.id

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SinusoidPathNodeButton(
                                            node = row.node,
                                            globalIndex = row.globalIndex,
                                            unitAccent = accent,
                                            unitAccentLip = lip,
                                            unitProgressFraction = unitFraction,
                                            isSelected = isSelected,
                                            onClick = {
                                                selectedNodeId = if (isSelected) null else row.node.id
                                            }
                                        )
                                        AnimatedVisibility(visible = isSelected) {
                                            NodeActionPopoverCard(
                                                unit = row.unit,
                                                node = row.node,
                                                nodeIndexInUnit = row.indexInUnit,
                                                unitAccent = accent,
                                                unitAccentLip = lip,
                                                onStartLesson = {
                                                    selectedNodeId = null
                                                    onStartLesson(row.node)
                                                },
                                                onClaimChest = {
                                                    selectedNodeId = null
                                                    onClaimChest(row.node)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = activeOffScreenDirection != 0 && activeRowIndex >= 0,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceCard)
                                .border(2.dp, palette.accentBlue, CircleShape)
                                .testTag(PATH_SCROLL_TO_ACTIVE_TAG)
                                .semantics { contentDescription = "Перейти к текущему узлу" }
                                .clickable(role = Role.Button) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(activeRowIndex)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (activeOffScreenDirection > 0) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = palette.accentBlue,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    cheatSheetUnit?.let { unit ->
        UnitCheatSheetModal(
            unit = unit,
            onSpeak = onSpeakTerm,
            onDismiss = { cheatSheetUnit = null }
        )
    }
}
