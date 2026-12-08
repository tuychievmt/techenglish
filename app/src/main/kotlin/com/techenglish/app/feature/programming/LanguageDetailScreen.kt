package com.techenglish.app.feature.programming

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.StatusBadge
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileSegmentedControl
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.ensureAccessibleAccent
import com.techenglish.app.core.designsystem.localizeDifficultyRu
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.parseHexColor

// ==================== 2. LANGUAGE DETAIL SCREEN ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageDetailScreen(
    onBack: () -> Unit,
    onOpenSnippet: (Int) -> Unit,
    onCompareWith: (Int) -> Unit,
    viewModel: LanguageDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lang = state.language
    val palette = TactileTheme.palette

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = lang?.name ?: "Язык",
                onBack = onBack,
                actions = {
                    if (lang != null) {
                        IconButton(onClick = { onCompareWith(lang.id) }) {
                            Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = "Сравнить", tint = palette.textPrimary)
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            SkeletonListPlaceholder(modifier = Modifier.padding(padding))
            return@Scaffold
        }
        if (lang == null) {
            EmptyStateView(title = "Язык не найден", subtitle = "Вернитесь в каталог.")
            return@Scaffold
        }

        val accent = remember(lang.accentColorHex, palette.surfaceCard) {
            ensureAccessibleAccent(parseHexColor(lang.accentColorHex), palette.surfaceCard)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding),
            contentPadding = navigationBarContentPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                TactileSegmentedControl(
                    options = listOf("Русский (RU)", "English (EN)"),
                    selectedIndex = if (state.showRussian) 0 else 1,
                    onSelect = { idx -> viewModel.toggleLanguageMode(idx == 0) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusBadge(
                                text = localizeDifficultyRu(lang.difficulty, state.showRussian),
                                containerColor = palette.surfaceElevated,
                                contentColor = accent
                            )
                            Text(
                                text = "Создан в ${lang.yearCreated} • ${lang.creator}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary
                            )
                        }
                        Text(
                            text = if (state.showRussian) lang.descriptionRu else lang.descriptionEn,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary
                        )
                        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                        Text("История создания", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Text(
                            text = if (state.showRussian) lang.historyRu else lang.historyEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            item {
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Технические характеристики", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        SpecRow("Типизация", lang.typingSystem)
                        SpecRow("Управление памятью", lang.memoryManagement)
                        SpecRow("Парадигмы", lang.paradigms.joinToString(", "))
                        SpecRow("Области применения", lang.domains.joinToString(", "))
                        Text("Популярные фреймворки", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            lang.frameworks.forEach { fw ->
                                StatusBadge(
                                    text = fw,
                                    containerColor = palette.surfaceElevated,
                                    contentColor = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Практические примеры (${state.snippets.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Chunky3DButton(
                        text = "Сравнить код",
                        onClick = { onCompareWith(lang.id) },
                        leadingIcon = Icons.AutoMirrored.Rounded.CompareArrows,
                        containerColor = palette.accentBlue,
                        lipColor = palette.accentBlueLip,
                        contentColor = palette.onAccentBlue,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            items(state.snippets, key = { it.id }) { snippet ->
                TactileCard(
                    onClick = { onOpenSnippet(snippet.id) },
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (state.showRussian) snippet.taskTitleRu else snippet.taskTitleEn,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (state.showRussian) snippet.explanationRu else snippet.explanationEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    val palette = TactileTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.accentBlue)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
    }
}
