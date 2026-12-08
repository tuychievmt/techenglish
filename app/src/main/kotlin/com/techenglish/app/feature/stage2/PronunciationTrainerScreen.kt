package com.techenglish.app.feature.stage2

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.JetBrainsMonoFontFamily
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.rememberTechHaptics

// =========================================================================
// ФТ-7.3 — Speaking / Shadowing Pronunciation Trainer Screen
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PronunciationTrainerScreen(
    onBack: () -> Unit,
    viewModel: PronunciationTrainerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = rememberTechHaptics()
    val palette = TactileTheme.palette

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        viewModel.refreshAvailability()
        if (granted) viewModel.startRecording()
    }

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Shadowing · Произношение",
                onBack = onBack
            )
        }
    ) { padding ->
        val prompt = state.currentPrompt ?: return@Scaffold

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
            state.availability.statusBannerRu?.let { banner ->
                TactileCard(
                    containerColor = palette.surfaceElevated,
                    borderColor = palette.accentGold,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = palette.accentGold)
                        Text(text = banner, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.prompts.forEachIndexed { idx, item ->
                    TactileChip(
                        label = item.targetEn.substringBefore(" ").take(14),
                        selected = idx == state.currentIndex,
                        onClick = { viewModel.selectPrompt(idx) }
                    )
                }
            }

            TactileCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(prompt.categoryLabelRu, style = MaterialTheme.typography.labelMedium, color = palette.accentBlue)
                    Text(prompt.targetEn, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Text(prompt.ipa, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodyMedium, color = palette.accentPurple)
                    Text(prompt.translationRu, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    Text("Совет: ${prompt.focusNoteRu}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    Chunky3DButton(
                        text = "Прослушать эталон",
                        onClick = { viewModel.audioController.speakQuick(prompt.targetEn) },
                        leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                        containerColor = palette.accentBlue,
                        lipColor = palette.accentBlueLip,
                        contentColor = palette.onAccentBlue,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Chunky3DButton(
                text = if (state.isListening) "Остановить запись" else "Говорить в микрофон",
                onClick = {
                    haptics.onWordTap()
                    if (state.isListening) {
                        viewModel.stopRecording()
                    } else if (!hasAudioPermission) {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        viewModel.startRecording()
                    }
                },
                leadingIcon = if (state.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                containerColor = if (state.isListening) palette.dangerRed else palette.primaryGreen,
                lipColor = if (state.isListening) palette.dangerRedLip else palette.primaryGreenLip,
                contentColor = if (state.isListening) palette.onDangerRed else palette.onPrimaryGreen,
                modifier = Modifier.fillMaxWidth()
            )

            state.errorMessage?.let { err ->
                Text(text = err, style = MaterialTheme.typography.bodySmall, color = palette.dangerRed)
            }

            TactileTextField(
                value = state.manualTranscriptInput,
                onValueChange = viewModel::updateManualTranscript,
                label = "Или введите произнесённую фразу для проверки",
                supportingText = if (state.manualTranscriptInput.isBlank()) "Введите текст для пословной проверки без микрофона" else null,
                singleLine = false,
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Chunky3DButton(
                text = "Проверить совпадение слов",
                onClick = {
                    haptics.onWordTap()
                    viewModel.evaluateManualInput()
                },
                leadingIcon = Icons.Rounded.GraphicEq,
                enabled = state.manualTranscriptInput.isNotBlank(),
                containerColor = palette.surfaceElevated,
                lipColor = palette.borderSubtle,
                contentColor = palette.textPrimary,
                borderColor = palette.borderSubtle,
                modifier = Modifier.fillMaxWidth()
            )

            state.evaluation?.let { eval ->
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Точность произношения: ${eval.accuracyPercent}% (+${eval.xpEarned} XP)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            eval.wordStatuses.forEach { ws ->
                                Text(
                                    text = ws.referenceWord,
                                    color = if (ws.isCorrect) palette.primaryGreen else palette.dangerRed,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (ws.isCorrect) palette.correctTileSurface else palette.wrongTileSurface)
                                        .border(1.5.dp, if (ws.isCorrect) palette.primaryGreen else palette.dangerRed, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
