package com.techenglish.app.feature.vocabulary

import com.techenglish.app.core.designsystem.TactileContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.feature.documentation.DocumentationListScreen
import com.techenglish.app.feature.programming.LanguagesCatalogScreen

enum class ReferenceSegment(val index: Int, val labelRu: String) {
    DICTIONARY(0, "Словарь"),
    LANGUAGES(1, "19 Языков"),
    DOCUMENTATION(2, "Документация")
}

fun referenceSegmentTestTag(segment: ReferenceSegment): String = "reference_segment_${segment.name.lowercase()}"

@Composable
fun ReferenceHubScreen(
    onStartSm2Lesson: () -> Unit,
    onStartFlashcards: (categoryId: Int?) -> Unit,
    onOpenAcademicDictionary: () -> Unit,
    onOpenDeckImportExport: () -> Unit,
    onOpenCommunityDecks: () -> Unit,
    onOpenLanguage: (Int) -> Unit,
    onOpenCompare: (Int, Int) -> Unit,
    onOpenDocArticle: (Int) -> Unit
) {
    val palette = TactileTheme.palette
    var selectedSegmentIndex by rememberSaveable { mutableIntStateOf(ReferenceSegment.DICTIONARY.index) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
            .statusBarsPadding()
    ) {
        ReferenceSegmentSwitcher(
            selectedIndex = selectedSegmentIndex,
            onSelect = { selectedSegmentIndex = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedSegmentIndex) {
                ReferenceSegment.DICTIONARY.index -> {
                    VocabularyScreen(
                        onStartFlashcards = { _ -> onStartSm2Lesson() },
                        onOpenAcademicDictionary = onOpenAcademicDictionary,
                        onOpenLanguages = { selectedSegmentIndex = ReferenceSegment.LANGUAGES.index },
                        onOpenDeckImportExport = onOpenDeckImportExport,
                        onOpenCommunityDecks = onOpenCommunityDecks,
                        embeddedInReferenceHub = true
                    )
                }
                ReferenceSegment.LANGUAGES.index -> {
                    LanguagesCatalogScreen(
                        onOpenLanguage = onOpenLanguage,
                        onOpenCompare = onOpenCompare,
                        onBack = null,
                        embeddedInReferenceHub = true
                    )
                }
                else -> {
                    DocumentationListScreen(
                        onBack = { selectedSegmentIndex = ReferenceSegment.DICTIONARY.index },
                        onOpenArticle = onOpenDocArticle,
                        embeddedInReferenceHub = true
                    )
                }
            }
        }
    }
}

@Composable
internal fun ReferenceSegmentSwitcher(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val containerShape = RoundedCornerShape(14.dp)
    val pillShape = RoundedCornerShape(10.dp)

    Row(
        modifier = modifier
            .clip(containerShape)
            .background(palette.surfaceCard)
            .border(TactileContract.BorderWidth, palette.borderSubtle, containerShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ReferenceSegment.entries.forEach { segment ->
            val isActive = selectedIndex == segment.index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(pillShape)
                    .background(if (isActive) palette.accentBlueTint else palette.surfaceCard)
                    .then(
                        if (isActive) Modifier.border(TactileContract.BorderWidth, palette.accentBlue, pillShape)
                        else Modifier
                    )
                    .testTag(referenceSegmentTestTag(segment))
                    .semantics { selected = isActive }
                    .clickable(role = Role.Tab) { onSelect(segment.index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = segment.labelRu,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = if (isActive) palette.accentBlue else palette.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
}
