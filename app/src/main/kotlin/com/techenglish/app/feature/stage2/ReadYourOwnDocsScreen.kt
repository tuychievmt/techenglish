package com.techenglish.app.feature.stage2

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.DEFAULT_ACADEMIC_TERMS_COUNT
import com.techenglish.app.core.designsystem.JetBrainsMonoFontFamily
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.TranslationContainerCard
import com.techenglish.app.core.designsystem.formatCountSpaced
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.rememberTechHaptics

// =========================================================================
// ФТ-7.1 — Read Your Own Docs Screen
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadYourOwnDocsScreen(
    onBack: () -> Unit,
    viewModel: ReadYourOwnDocsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = rememberTechHaptics()
    val palette = TactileTheme.palette

    BackHandler(enabled = state.activeDoc != null) {
        viewModel.closeActiveDoc()
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri) ?: "imported_doc.md"
            viewModel.importFromUri(context.contentResolver, uri, fileName)
        }
    }

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = state.activeDoc?.title ?: "Свои документы",
                onBack = {
                    if (state.activeDoc != null) viewModel.closeActiveDoc() else onBack()
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            state.statusMessage?.let { msg ->
                TactileCard(
                    containerColor = palette.selectedTileSurface,
                    borderColor = palette.accentBlue,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Text(text = msg, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
            }

            if (state.isScanning) {
                LinearProgressIndicator(
                    color = palette.primaryGreen,
                    trackColor = palette.surfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
                Text(
                    text = "Сканируем n-граммы по словарю ${formatCountSpaced(DEFAULT_ACADEMIC_TERMS_COUNT)} терминов...",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }

            val activeDoc = state.activeDoc
            if (activeDoc != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(navigationBarContentPadding(horizontal = 0.dp, top = 8.dp)),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TactileCard(
                        containerColor = palette.selectedTileSurface,
                        borderColor = palette.accentBlue,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Найдено терминов: ${activeDoc.detectedTermsCount} (нажмите на выделенный термин)",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary
                        )
                    }

                    val highlightBg = palette.selectedTileSurface
                    val highlightFg = palette.accentBlue
                    val annotated = remember(activeDoc.content, activeDoc.detectedTerms, highlightBg, highlightFg) {
                        buildAnnotatedString {
                            append(activeDoc.content)
                            activeDoc.detectedTerms.forEachIndexed { idx, term ->
                                if (term.startOffset in 0..activeDoc.content.length &&
                                    term.endOffset in term.startOffset..activeDoc.content.length
                                ) {
                                    addStyle(
                                        style = SpanStyle(
                                            color = highlightFg,
                                            background = highlightBg,
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = TextDecoration.Underline
                                        ),
                                        start = term.startOffset,
                                        end = term.endOffset
                                    )
                                    addStringAnnotation("TERM_IDX", idx.toString(), term.startOffset, term.endOffset)
                                }
                            }
                        }
                    }

                    TactileCard(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                        @Suppress("DEPRECATION")
                        ClickableText(
                            text = annotated,
                            style = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary, lineHeight = 26.sp),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { offset ->
                                annotated.getStringAnnotations("TERM_IDX", offset, offset)
                                    .firstOrNull()?.item?.toIntOrNull()?.let { idx ->
                                        activeDoc.detectedTerms.getOrNull(idx)?.let {
                                            haptics.onWordTap()
                                            viewModel.selectTerm(it)
                                        }
                                    }
                            }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = navigationBarContentPadding(horizontal = 0.dp, top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        TactileCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Импортируйте README, .md или .txt файл",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Приложение офлайн найдёт и подсветит сложные IT-термины, покажет перевод и добавит их в SRS.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                                Chunky3DButton(
                                    text = "Открыть .md / .txt файл",
                                    onClick = { runCatching { openDocLauncher.launch(arrayOf("text/*", "application/octet-stream")) } },
                                    leadingIcon = Icons.Rounded.FileOpen,
                                    containerColor = palette.accentBlue,
                                    lipColor = palette.accentBlueLip,
                                    contentColor = palette.onAccentBlue,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                                TactileTextField(
                                    value = state.draftTitle,
                                    onValueChange = viewModel::updateDraftTitle,
                                    label = "Название документа",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TactileTextField(
                                    value = state.draftText,
                                    onValueChange = viewModel::updateDraftText,
                                    label = "Или вставьте английский текст / README",
                                    singleLine = false,
                                    minLines = 4,
                                    maxLines = 8,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Chunky3DButton(
                                    text = "Просканировать термины офлайн",
                                    onClick = {
                                        haptics.onWordTap()
                                        viewModel.scanAndSaveDraft()
                                    },
                                    leadingIcon = Icons.Rounded.Description,
                                    enabled = !state.isScanning && state.draftText.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    if (state.savedDocs.isNotEmpty()) {
                        item {
                            Text(
                                text = "Сохранённые документы (${state.savedDocs.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(state.savedDocs, key = { it.id }) { doc ->
                            TactileCard(
                                onClick = { viewModel.openSavedDoc(doc) },
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                        Text("${doc.sourceFileName} · Найдено терминов: ${doc.detectedTermsCount}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                    }
                                    IconButton(onClick = { viewModel.deleteDoc(doc.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить документ", tint = palette.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val selectedTerm = state.selectedTerm
    if (selectedTerm != null) {
        ModalBottomSheet(onDismissRequest = { viewModel.selectTerm(null) }, containerColor = palette.bgCanvas) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedTerm.headword, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        if (selectedTerm.transcription.isNotBlank()) {
                            Text(selectedTerm.transcription, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodyMedium, color = palette.accentBlue)
                        }
                    }
                    IconButton(onClick = { viewModel.audioController.speakQuick(selectedTerm.headword) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Озвучить термин", tint = palette.textPrimary)
                    }
                }
                TranslationContainerCard(
                    translationText = selectedTerm.displayTranslation(state.translationLanguage),
                    secondaryTranslationText = "${selectedTerm.domain} · Язык: ${state.translationLanguage.shortLabel}"
                )
                if (selectedTerm.explanationRu.isNotBlank()) {
                    Text(selectedTerm.explanationRu, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
                Chunky3DButton(
                    text = "Добавить в SRS-повторение",
                    onClick = {
                        haptics.onCorrectAnswer()
                        viewModel.addSelectedTermToSrs()
                    },
                    leadingIcon = Icons.Rounded.Add,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
