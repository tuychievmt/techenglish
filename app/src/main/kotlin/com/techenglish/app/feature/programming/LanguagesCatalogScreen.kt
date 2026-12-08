package com.techenglish.app.feature.programming

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.EmptyStateView
import com.techenglish.app.core.designsystem.JetBrainsMonoFontFamily
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.SkeletonListPlaceholder
import com.techenglish.app.core.designsystem.StatusBadge
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.ensureAccessibleAccent
import com.techenglish.app.core.designsystem.localizeDifficultyRu
import com.techenglish.app.core.designsystem.parseHexColor
import com.techenglish.domain.model.ProgrammingLanguage

fun resolveLanguageTicker(slug: String, name: String): String = when (slug.trim().lowercase()) {
    "kotlin" -> "KT"
    "python" -> "PY"
    "rust" -> "RS"
    "go" -> "GO"
    "javascript" -> "JS"
    "typescript" -> "TS"
    "java" -> "JV"
    "cpp" -> "C++"
    "csharp" -> "C#"
    "c" -> "C"
    "swift" -> "SW"
    "scala" -> "SC"
    "sql" -> "SQL"
    "assembly" -> "ASM"
    "pascal" -> "PAS"
    "ruby" -> "RB"
    "dart" -> "DT"
    "vba" -> "VBA"
    "bash" -> "SH"
    "lua" -> "LUA"
    else -> name.take(2).uppercase()
}

@Composable
fun LanguagesCatalogScreen(
    onOpenLanguage: (Int) -> Unit,
    onOpenCompare: (Int, Int) -> Unit,
    onBack: (() -> Unit)? = null,
    embeddedInReferenceHub: Boolean = false,
    viewModel: LanguagesCatalogViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = TactileTheme.palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
    ) {
        if (!embeddedInReferenceHub) {
            TactileTopBar(
                title = "Языки кода",
                subtitle = "${state.languages.size} языков",
                onBack = onBack
            )
        }

        if (state.isLoading) {
            SkeletonListPlaceholder()
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TactileTextField(
                        value = state.query,
                        onValueChange = viewModel::onQueryChange,
                        placeholder = "Поиск языка, фреймворка...",
                        leadingIcon = Icons.Rounded.Search,
                        showClearButton = true,
                        modifier = Modifier.weight(1f)
                    )
                    Chunky3DButton(
                        text = "Сравнить",
                        onClick = { onOpenCompare(1, 8) },
                        leadingIcon = Icons.AutoMirrored.Rounded.CompareArrows,
                        containerColor = palette.accentBlue,
                        lipColor = palette.accentBlueLip,
                        contentColor = palette.onAccentBlue
                    )
                }
            }

            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(viewModel.domains, key = { it }) { domain ->
                        TactileChip(
                            label = domain,
                            selected = state.selectedDomain == domain,
                            onClick = { viewModel.onDomainToggle(domain) }
                        )
                    }
                }
            }

            if (state.languages.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Языки не найдены",
                        subtitle = "Сбросьте фильтр области применения или измените поисковый запрос.",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(state.languages, key = { it.id }) { lang ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        LanguageCatalogCard(lang = lang, onClick = { onOpenLanguage(lang.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageCatalogCard(lang: ProgrammingLanguage, onClick: () -> Unit) {
    val palette = TactileTheme.palette
    val accent = remember(lang.accentColorHex, palette.surfaceCard) {
        ensureAccessibleAccent(parseHexColor(lang.accentColorHex), palette.surfaceCard)
    }
    val ticker = remember(lang.slug, lang.name) { resolveLanguageTicker(lang.slug, lang.name) }

    TactileCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceElevated)
                    .border(2.dp, accent, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ticker,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(lang.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    StatusBadge(
                        text = localizeDifficultyRu(lang.difficulty),
                        containerColor = palette.surfaceElevated,
                        contentColor = palette.textPrimary
                    )
                    Text(
                        text = "${lang.yearCreated}",
                        style = MonoTagTextStyle,
                        color = palette.textSecondary
                    )
                }
                Text(
                    text = lang.descriptionRu,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = lang.domains.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
