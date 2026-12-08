package com.techenglish.app.feature.stage2

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.IpaTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.rememberTechHaptics
import com.techenglish.domain.model.DeckFormat

// =========================================================================
// ФТ-7.6 — Deck Import & Export Screen (JSON / CSV / Anki TSV & .apkg)
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeckImportExportScreen(
    onBack: () -> Unit,
    viewModel: DeckImportExportViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = rememberTechHaptics()
    val palette = TactileTheme.palette

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri) ?: "deck.tsv"
            viewModel.importFromUri(context.contentResolver, uri, fileName)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) viewModel.writeExportToUri(context.contentResolver, uri, DeckFormat.JSON)
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) viewModel.writeExportToUri(context.contentResolver, uri, DeckFormat.CSV)
    }

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Импорт и экспорт колод",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(navigationBarContentPadding()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.isBusy) {
                LinearProgressIndicator(
                    color = palette.primaryGreen,
                    trackColor = palette.surfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            state.statusMessage?.let { msg ->
                TactileCard(
                    containerColor = palette.selectedTileSurface,
                    borderColor = palette.accentBlue,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = msg, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                }
            }

            TactileCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Экспорт «Моих слов» и прогресса",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Chunky3DButton(
                            text = "JSON",
                            onClick = { runCatching { exportJsonLauncher.launch("techenglish_deck.json") } },
                            leadingIcon = Icons.Rounded.Download,
                            modifier = Modifier.weight(1f)
                        )
                        Chunky3DButton(
                            text = "CSV",
                            onClick = { runCatching { exportCsvLauncher.launch("techenglish_deck.csv") } },
                            leadingIcon = Icons.Rounded.Download,
                            containerColor = palette.accentBlue,
                            lipColor = palette.accentBlueLip,
                            contentColor = palette.onAccentBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Chunky3DButton(
                        text = "Предпросмотр JSON в приложении",
                        onClick = { viewModel.generateExport(DeckFormat.JSON) },
                        containerColor = palette.surfaceElevated,
                        lipColor = palette.borderSubtle,
                        contentColor = palette.textPrimary,
                        borderColor = palette.borderSubtle,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.exportedPreview.isNotBlank()) {
                        TactileCard(
                            containerColor = palette.surfaceElevated,
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.exportedPreview.take(1500),
                                style = IpaTextStyle,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            TactileCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Импорт колод (JSON / CSV / Anki TSV / .apkg)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "При импорте Anki .apkg извлекаются карточки и теги, а расписанием повторений управляет ваш алгоритм SM-2.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Chunky3DButton(
                        text = "Выбрать файл (.apkg, .tsv, .csv, .json)",
                        onClick = { runCatching { importFileLauncher.launch(arrayOf("*/*")) } },
                        leadingIcon = Icons.Rounded.Upload,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(DeckFormat.ANKI_TSV, DeckFormat.CSV, DeckFormat.JSON).forEach { fmt ->
                            TactileChip(
                                label = fmt.labelRu,
                                selected = state.selectedImportFormat == fmt,
                                onClick = { viewModel.selectImportFormat(fmt) }
                            )
                        }
                    }
                    TactileTextField(
                        value = state.pastedImportText,
                        onValueChange = viewModel::updatePastedImportText,
                        label = "Или вставьте строки колоды вручную",
                        singleLine = false,
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Chunky3DButton(
                        text = "Импортировать в «Мои слова»",
                        onClick = {
                            haptics.onCorrectAnswer()
                            viewModel.importFromPastedText()
                        },
                        leadingIcon = Icons.Rounded.CheckCircle,
                        enabled = !state.isBusy && state.pastedImportText.isNotBlank(),
                        containerColor = palette.accentBlue,
                        lipColor = palette.accentBlueLip,
                        contentColor = palette.onAccentBlue,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

internal fun resolveDisplayName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment
}
