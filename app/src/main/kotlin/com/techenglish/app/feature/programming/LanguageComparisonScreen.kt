package com.techenglish.app.feature.programming

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileSegmentedControl
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.navigationBarContentPadding

@Composable
fun LanguageComparisonScreen(
    onBack: () -> Unit,
    onOpenSnippetBreakdown: (Int) -> Unit,
    viewModel: LanguageComparisonViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = TactileTheme.palette
    var codeViewMode by remember { mutableIntStateOf(0) } // 0=A, 1=B, 2=Split

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Сравнение языков",
                onBack = onBack,
                actions = {
                    if (state.allLanguages.isNotEmpty()) {
                        Text(
                            text = "${state.allLanguages.size} ЯЗЫКОВ",
                            style = MonoTagTextStyle,
                            color = palette.accentBlue,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.selectedTileSurface)
                                .border(1.5.dp, palette.accentBlue, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            SkeletonListPlaceholder(modifier = Modifier.padding(padding))
            return@Scaffold
        }
        val comp = state.comparison
        if (comp == null) {
            EmptyStateView(
                title = "Недостаточно данных",
                subtitle = "Выберите два языка для сравнения.",
                modifier = Modifier.padding(padding)
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding),
            contentPadding = navigationBarContentPadding(horizontal = 0.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LanguageSelectorPill(
                            selected = comp.languageA,
                            all = state.allLanguages,
                            accentDot = palette.accentPurple,
                            alignEndPadding = true,
                            onSelect = viewModel::selectLanguageA,
                            modifier = Modifier.weight(1f)
                        )
                        LanguageSelectorPill(
                            selected = comp.languageB,
                            all = state.allLanguages,
                            accentDot = palette.accentBlue,
                            alignEndPadding = false,
                            onSelect = viewModel::selectLanguageB,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated)
                            .border(2.dp, palette.accentBlue, CircleShape)
                            .clickable(onClick = viewModel::swapLanguages),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.SwapHoriz,
                            contentDescription = "Поменять местами",
                            tint = palette.accentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TactileSegmentedControl(
                        options = listOf("Объяснения RU", "Explanations EN"),
                        selectedIndex = if (state.explanationInRussian) 0 else 1,
                        onSelect = { viewModel.setExplanationLanguage(it == 0) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    TactileCard(contentPadding = PaddingValues(0.dp), modifier = Modifier.fillMaxWidth()) {
                        SpecsMatrixRow("Типизация", comp.languageA.typingSystem, comp.languageB.typingSystem, palette.accentPurple, palette.accentBlue)
                        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                        SpecsMatrixRow("Память", comp.languageA.memoryManagement, comp.languageB.memoryManagement, palette.textPrimary, palette.textPrimary)
                        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                        SpecsMatrixRow("Парадигмы", comp.languageA.paradigms.joinToString(", "), comp.languageB.paradigms.joinToString(", "), palette.textPrimary, palette.textPrimary)
                    }
                }
            }

            item {
                if (comp.commonTasks.isEmpty()) {
                    EmptyStateView(
                        title = "Нет общих задач для этой пары",
                        subtitle = "Выберите другую комбинацию языков.",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                } else {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(comp.commonTasks, key = { it.taskKey }) { task ->
                            TactileChip(
                                label = if (state.explanationInRussian) task.titleRu else task.titleEn,
                                selected = comp.selectedTaskKey == task.taskKey,
                                onClick = { viewModel.selectTask(task.taskKey) }
                            )
                        }
                    }
                }
            }

            if (comp.snippetA != null && comp.snippetB != null) {
                item {
                    TactileSegmentedControl(
                        options = listOf(
                            "Код A (${comp.languageA.name})",
                            "Код B (${comp.languageB.name})",
                            "Split"
                        ),
                        selectedIndex = codeViewMode,
                        onSelect = { codeViewMode = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }

                if (codeViewMode == 2) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CodeWorkspacePanel(
                                language = comp.languageA,
                                snippet = comp.snippetA!!,
                                inRussian = state.explanationInRussian,
                                onOpenBreakdown = { onOpenSnippetBreakdown(comp.snippetA!!.id) },
                                isSplitMode = true,
                                modifier = Modifier.weight(1f)
                            )
                            CodeWorkspacePanel(
                                language = comp.languageB,
                                snippet = comp.snippetB!!,
                                inRussian = state.explanationInRussian,
                                onOpenBreakdown = { onOpenSnippetBreakdown(comp.snippetB!!.id) },
                                isSplitMode = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    val activeLang = if (codeViewMode == 0) comp.languageA else comp.languageB
                    val activeSnippet = if (codeViewMode == 0) comp.snippetA!! else comp.snippetB!!
                    item {
                        CodeWorkspacePanel(
                            language = activeLang,
                            snippet = activeSnippet,
                            inRussian = state.explanationInRussian,
                            onOpenBreakdown = { onOpenSnippetBreakdown(activeSnippet.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}
