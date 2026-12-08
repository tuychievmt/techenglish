package com.techenglish.app.feature.academic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.BentoGlassCard
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TerminalSearchField
import com.techenglish.app.core.designsystem.formatCountSpaced
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.rememberTechHaptics

// ==================== 1. ACADEMIC TECHNICAL DICTIONARY MAIN SCREEN ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicDictionaryScreen(
    onBack: () -> Unit,
    onOpenTermDetail: (Int) -> Unit,
    onOpenAcademicSrs: () -> Unit,
    viewModel: AcademicDictionaryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dashboard by viewModel.dashboardState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptics = rememberTechHaptics()

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    val palette = TactileTheme.palette
    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { TactileSnackbarHost(snackbarHostState) },
        topBar = {
            val total = dashboard?.totalVerifiedTerms ?: state.totalMatchingCount
            TactileTopBar(
                title = "Академический словарь",
                subtitle = "${formatCountSpaced(total)} терминов · Найдено: ${formatCountSpaced(state.totalMatchingCount)}",
                onBack = onBack,
                actions = {
                    TactileChip(
                        label = state.translationLanguage.shortLabel,
                        selected = true,
                        onClick = viewModel::toggleTranslationLanguage,
                        useMonoStyle = true
                    )
                    IconButton(onClick = viewModel::toggleAdvancedFilters) {
                        Icon(
                            Icons.Rounded.FilterList,
                            contentDescription = "Фильтры",
                            tint = if (state.showAdvancedFilters) palette.accentBlue else palette.textSecondary
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding),
            contentPadding = navigationBarContentPadding(horizontal = 0.dp, top = 8.dp, extraBottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dashboard?.let { dash ->
                item {
                    BentoGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "База: ${formatCountSpaced(dash.totalVerifiedTerms)} терминов",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "10 категорий · 30 областей · SM-2",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Chunky3DButton(
                                // 0 due -> the button starts a fresh 10-card session, so «SRS (0)» was misleading.
                                text = academicSrsButtonLabel(dash.dueSrsCount),
                                onClick = onOpenAcademicSrs,
                                leadingIcon = Icons.Rounded.PlayArrow
                            )
                        }
                    }
                }
            }

            item {
                TerminalSearchField(
                    value = state.filter.query,
                    onValueChange = viewModel::updateQuery,
                    placeholderText = "Поиск термина, перевода или аббревиатуры...",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            dashboard?.let { dash ->
                item {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "quick_favorites") {
                            TactileChip(
                                label = "Избранное (${dash.favoritesCount})",
                                selected = state.filter.onlyFavorites,
                                onClick = viewModel::toggleOnlyFavorites
                            )
                        }
                        item(key = "quick_due") {
                            TactileChip(
                                label = "К повторению (${dash.dueSrsCount})",
                                selected = state.filter.onlyDue,
                                onClick = viewModel::toggleOnlyDue
                            )
                        }
                        item(key = "quick_difficult") {
                            TactileChip(
                                label = "Сложные",
                                selected = state.filter.onlyDifficult,
                                onClick = viewModel::toggleOnlyDifficult
                            )
                        }
                        items(dash.majorCategories, key = { it.categoryId }) { cat ->
                            TactileChip(
                                label = "${cat.majorCategory} (${cat.termCount})",
                                selected = state.filter.majorCategory == cat.majorCategory,
                                onClick = { viewModel.selectMajorCategory(cat.majorCategory) }
                            )
                        }
                    }
                }
            }

            if (state.showAdvancedFilters) {
                dashboard?.recentlyStudied?.takeIf { it.isNotEmpty() }?.let { recentList ->
                    item {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(recentList, key = { it.id }) { recent ->
                                TactileChip(
                                    label = recent.term,
                                    selected = false,
                                    onClick = { onOpenTermDetail(recent.id) },
                                    useMonoStyle = true
                                )
                            }
                        }
                    }
                }
                item {
                    AcademicAdvancedFiltersCard(
                        filter = state.filter,
                        difficulties = viewModel.difficulties,
                        cefrLevels = viewModel.cefrLevels,
                        partsOfSpeech = viewModel.partsOfSpeech,
                        domains = dashboard?.domains.orEmpty(),
                        onSelectDifficulty = viewModel::selectDifficulty,
                        onSelectCefr = viewModel::selectCefr,
                        onSelectPartOfSpeech = viewModel::selectPartOfSpeech,
                        onSelectStudyFilter = viewModel::selectStudyFilter,
                        onSelectDomain = viewModel::selectDomain,
                        onClearAllFilters = viewModel::clearAllFilters,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            if (state.isLoading) {
                item {
                    SkeletonListPlaceholder(
                        itemCount = 4,
                        statusMessage = "Загрузка словаря…",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else if (state.items.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Термины не найдены",
                        subtitle = "Попробуйте изменить поисковый запрос или сбросить активные фильтры.",
                        actionLabel = "Сбросить фильтры",
                        onAction = viewModel::clearAllFilters,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(state.items, key = { it.id }) { term ->
                    AcademicTermRowCard(
                        term = term,
                        onClick = {
                            haptics.onWordTap()
                            onOpenTermDetail(term.id)
                        },
                        onSpeak = { viewModel.speak(term.term) },
                        onToggleFavorite = { viewModel.onToggleFavorite(term) },
                        onToggleSrs = { viewModel.onToggleSrsQueue(term) },
                        translationLanguage = state.translationLanguage,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                if (state.hasMorePages) {
                    item {
                        LaunchedEffect(state.items.size) {
                            viewModel.loadNextPage()
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Chunky3DButton(
                                text = "Загрузить ещё (${formatCountSpaced(state.items.size)} из ${formatCountSpaced(state.totalMatchingCount)})",
                                onClick = viewModel::loadNextPage,
                                containerColor = palette.surfaceElevated,
                                lipColor = palette.borderSubtle,
                                contentColor = palette.textPrimary,
                                borderColor = palette.borderSubtle,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}


internal fun academicSrsButtonLabel(dueCount: Int): String =
    if (dueCount <= 0) "Учить SRS" else "SRS ($dueCount)"
