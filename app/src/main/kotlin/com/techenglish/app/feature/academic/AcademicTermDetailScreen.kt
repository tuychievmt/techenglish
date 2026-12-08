package com.techenglish.app.feature.academic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.DifficultyBadge
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.HighlightedExampleQuoteCard
import com.techenglish.app.core.designsystem.IpaTextStyle
import com.techenglish.app.core.designsystem.PartOfSpeechBadge
import com.techenglish.app.core.designsystem.PracticalExplanationCard
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.StatusBadge
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileSegmentedControl
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TermDisplayTextStyle
import com.techenglish.app.core.designsystem.TranslationContainerCard
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.rememberTechHaptics
import com.techenglish.domain.model.TranslationLanguage

// ==================== 2. ACADEMIC TERM DETAIL SCREEN (PROGRESSIVE DISCLOSURE УИ-2.3) ====================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademicTermDetailScreen(
    onBack: () -> Unit,
    onOpenComments: (termId: Int, termTitle: String) -> Unit = { _, _ -> },
    viewModel: AcademicTermDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptics = rememberTechHaptics()
    val palette = TactileTheme.palette
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { viewModel.events.collect { snackbarHostState.showSnackbar(it) } }

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { TactileSnackbarHost(snackbarHostState) },
        topBar = {
            TactileTopBar(
                title = state.detail?.term?.domain ?: "Термин",
                onBack = onBack,
                actions = {
                    state.detail?.term?.let { t ->
                        IconButton(onClick = { onOpenComments(t.id, t.term) }) {
                            Icon(Icons.Rounded.Forum, contentDescription = "Комментарии и мнемоники", tint = palette.textPrimary)
                        }
                    }
                    val currentLocale = playbackState.speechLocaleTag
                    TactileChip(
                        label = currentLocale,
                        selected = true,
                        onClick = {
                            val next = if (currentLocale == "en-US") "en-GB" else "en-US"
                            viewModel.switchAccent(next)
                        },
                        useMonoStyle = true
                    )
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            SkeletonListPlaceholder(modifier = Modifier.padding(padding), statusMessage = "Подготовка данных…")
            return@Scaffold
        }
        val detail = state.detail
        if (detail == null) {
            EmptyStateView(title = "Термин не найден", subtitle = "Вернитесь к списку.")
            return@Scaffold
        }
        val term = detail.term

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(navigationBarContentPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TactileCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DifficultyBadge(difficulty = term.difficultyLevel)
                        PartOfSpeechBadge(partOfSpeech = term.partOfSpeech)
                        StatusBadge(
                            text = "CEFR ${term.cefrLevel}",
                            containerColor = palette.surfaceElevated,
                            contentColor = palette.textPrimary
                        )
                        if (term.abbreviations.isNotBlank()) {
                            StatusBadge(
                                text = term.abbreviations,
                                containerColor = palette.selectedTileSurface,
                                contentColor = palette.accentBlue
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(text = term.term, style = TermDisplayTextStyle, color = palette.textPrimary)
                        if (term.phoneticTranscription.isNotBlank()) {
                            Text(text = term.phoneticTranscription, style = IpaTextStyle, color = palette.textSecondary)
                        }
                    }

                    TranslationContainerCard(
                        translationText = term.displayTranslation(state.translationLanguage),
                        secondaryTranslationText = if (state.translationLanguage == TranslationLanguage.TJ && term.hasTajikTranslation) {
                            "RU: ${term.translationRu}"
                        } else {
                            term.translationTg.takeIf { it.isNotBlank() }?.let { "TJ: $it" }
                        }
                    )

                    HighlightedExampleQuoteCard(
                        exampleEn = term.exampleEn,
                        targetTerm = term.term,
                        exampleRu = term.exampleRu
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TactileChip(
                            label = "Слушать",
                            selected = false,
                            onClick = { viewModel.speak(term.term) },
                            leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp
                        )
                        TactileChip(
                            label = "Пример",
                            selected = false,
                            onClick = { viewModel.speak(term.exampleEn) },
                            leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp
                        )
                        TactileChip(
                            label = if (term.isFavorite) "В избранном" else "В избранное",
                            selected = term.isFavorite,
                            accentColor = palette.accentGold,
                            onClick = viewModel::onToggleFavorite,
                            leadingIcon = if (term.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder
                        )
                        TactileChip(
                            label = if (term.isInSrs) "В очереди SRS" else "В очередь SRS",
                            selected = term.isInSrs,
                            accentColor = palette.primaryGreen,
                            onClick = viewModel::onToggleInSrs,
                            leadingIcon = if (term.isInSrs) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder
                        )
                    }

                    Chunky3DButton(
                        text = if (term.isMastered) "Изучено" else "Отметить изученным",
                        onClick = {
                            haptics.onCorrectAnswer()
                            viewModel.onMarkAsLearned()
                        },
                        leadingIcon = Icons.Rounded.CheckCircle,
                        enabled = !term.isMastered,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            val tabs = AcademicDetailTab.entries
            TactileSegmentedControl(
                options = tabs.map { tab ->
                    val badgeCount = when (tab) {
                        AcademicDetailTab.SENSES -> detail.senses.size
                        AcademicDetailTab.RELATIONS -> term.relatedTerms.size + term.synonyms.size
                        else -> 0
                    }
                    if (badgeCount > 0) "${tab.labelRu} ($badgeCount)" else tab.labelRu
                },
                selectedIndex = selectedTabIndex,
                onSelect = { idx ->
                    haptics.onWordTap()
                    selectedTabIndex = idx
                },
                modifier = Modifier.fillMaxWidth()
            )

            when (tabs[selectedTabIndex]) {
                AcademicDetailTab.EXPLANATIONS -> {
                    TactileCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Техническое определение (EN)", style = MaterialTheme.typography.titleSmall, color = palette.accentBlue)
                                IconButton(onClick = { viewModel.speak(term.definitionEn) }) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Озвучить определение", tint = palette.textPrimary)
                                }
                            }
                            Text(term.definitionEn, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                            HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                            Text("Техническое определение (RU)", style = MaterialTheme.typography.titleSmall, color = palette.accentBlue)
                            Text(term.definitionRu, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                    }
                    TactileCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Академическое объяснение", style = MaterialTheme.typography.titleSmall, color = palette.accentPurple)
                            Text(term.academicExplanationEn, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                            Text(term.academicExplanationRu, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                    }
                    PracticalExplanationCard(explanationText = term.practicalExplanation)
                }

                AcademicDetailTab.SENSES -> {
                    TactileCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Значения по областям (${detail.senses.size})", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            if (detail.senses.isEmpty()) {
                                Text(
                                    text = "Термин однозначен в рамках домена «${term.domain}» (${term.subdomain}).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            } else {
                                detail.senses.forEach { sense ->
                                    TactileCard(
                                        containerColor = palette.surfaceElevated,
                                        contentPadding = PaddingValues(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                StatusBadge(text = "#${sense.senseNumber} • ${sense.domain}")
                                                Text(sense.senseLabel, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                            }
                                            Text(sense.definitionEn, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                            Text(sense.definitionRu, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                            HighlightedExampleQuoteCard(
                                                exampleEn = sense.exampleEn,
                                                targetTerm = term.term,
                                                exampleRu = sense.exampleRu
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AcademicDetailTab.RELATIONS -> {
                    TactileCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (term.synonyms.isNotEmpty()) {
                                Text("Синонимы:", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    term.synonyms.forEach { syn -> StatusBadge(text = syn) }
                                }
                            }
                            if (term.relatedTerms.isNotEmpty()) {
                                Text("Связанные термины:", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    term.relatedTerms.forEach { rel ->
                                        TactileChip(
                                            label = rel,
                                            selected = false,
                                            onClick = {
                                                haptics.onWordTap()
                                                viewModel.onRelatedTermClicked(rel)
                                            },
                                            useMonoStyle = true
                                        )
                                    }
                                }
                            }
                            if (term.synonyms.isEmpty() && term.relatedTerms.isEmpty()) {
                                Text("Дополнительные синонимы не зафиксированы.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                            }
                        }
                    }
                }

                AcademicDetailTab.SOURCES -> AcademicDetailSourcesCard(detail = detail)
            }
        }
    }
}
