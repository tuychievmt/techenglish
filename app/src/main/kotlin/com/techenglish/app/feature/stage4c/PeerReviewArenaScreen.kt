package com.techenglish.app.feature.stage4c

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.tactileCardColors
import com.techenglish.app.core.designsystem.tactileTopAppBarColors
import com.techenglish.app.feature.stage3.OfflineModeBanner
import com.techenglish.domain.model.PeerReviewSubmission

@Composable
fun PeerReviewArenaScreen(
    onBack: () -> Unit,
    viewModel: PeerReviewArenaViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    PeerReviewArenaContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRefresh = viewModel::refresh,
        onSubmitResponse = viewModel::submitResponse,
        onSubmitFeedback = viewModel::submitFeedback,
        onReportAndBlock = viewModel::reportAndBlockSubmission,
        onStartRecording = viewModel::startVoiceRecording,
        onStopRecording = viewModel::stopVoiceRecording,
        onClearVoiceClip = viewModel::clearRecordedVoice,
        onPlayVoiceClip = viewModel::playSubmissionVoice,
        onMicPermissionDenied = viewModel::onMicPermissionDenied
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeerReviewArenaContent(
    state: PeerReviewArenaUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSubmitResponse: (text: String, voiceBase64: String?, voiceDurationSeconds: Int) -> Unit,
    onSubmitFeedback: (submissionId: String, stars: Int, comment: String) -> Unit,
    onReportAndBlock: (PeerReviewSubmission, String, Boolean) -> Unit,
    onStartRecording: () -> Unit = {},
    onStopRecording: () -> Unit = {},
    onClearVoiceClip: () -> Unit = {},
    onPlayVoiceClip: (String) -> Unit = {},
    onMicPermissionDenied: () -> Unit = {}
) {
    val context = LocalContext.current
    val recordAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartRecording() else onMicPermissionDenied()
    }
    var answerText by remember { mutableStateOf("") }
    var feedbackTarget by remember { mutableStateOf<PeerReviewSubmission?>(null) }
    var moderationTarget by remember { mutableStateOf<PeerReviewSubmission?>(null) }

    val palette = TactileTheme.palette
    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Peer Review Arena") },
                colors = tactileTopAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Обновить")
                    }
                }
            )
        },
        snackbarHost = { TactileSnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = navigationBarContentPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isOffline) {
                item { OfflineModeBanner("Офлайн-режим: ежедневный кейс доступен для подготовки; отправка требует интернет.") }
            }

            item {
                val c = state.dailyCase
                ElevatedCard(colors = tactileCardColors(), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.RateReview, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Ежедневный кейс (${c.dateIso})", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(c.titleEn, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(c.promptEn, style = MaterialTheme.typography.bodyMedium)
                        Text(c.promptRu, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Голосовые ответы (≤ 20 с) хранятся не более ${state.voiceTtlDays} дней и удаляются вместе с аккаунтом.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        OutlinedTextField(
                            value = answerText,
                            onValueChange = { answerText = it },
                            label = { Text("Ваш ответ на английском (минимум 15 символов)") },
                            supportingText = {
                                val len = answerText.trim().length
                                if (state.recordedVoiceClip == null && len < 15) {
                                    Text("Напишите ещё ${15 - len} симв. или запишите голос")
                                }
                            },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    if (state.isRecordingVoice) {
                                        onStopRecording()
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) onStartRecording()
                                        else recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (state.isRecordingVoice) "Стоп (${state.recordingSecondsElapsed}/20 с)"
                                    else "Записать голос (≤ 20 с)"
                                )
                            }
                            if (state.recordedVoiceClip != null) {
                                OutlinedButton(onClick = onClearVoiceClip) {
                                    Text("Убрать (${state.recordedVoiceClip.durationSeconds} с)")
                                }
                            }
                        }
                        state.micPermissionError?.let { err ->
                            Text(text = err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Button(
                            onClick = {
                                onSubmitResponse(answerText, null, 0)
                                answerText = ""
                            },
                            enabled = (answerText.trim().length >= 15 || state.recordedVoiceClip != null) && !state.isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Отправить ответ на Peer Review")
                        }
                    }
                }
            }

            item {
                Text("Ответы сообщества (${state.submissions.size})", style = MaterialTheme.typography.titleLarge)
            }

            items(state.submissions, key = { it.id }) { sub ->
                ElevatedCard(colors = tactileCardColors(), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "@${sub.authorUsername} • ${sub.authorRankTitle}",
                                style = MonoTagTextStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = { moderationTarget = sub },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Flag, contentDescription = "Пожаловаться на ответ", modifier = Modifier.size(16.dp))
                            }
                        }
                        if (sub.textResponse.isNotBlank()) {
                            Text(sub.textResponse, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (sub.hasVoiceClip) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = TechColors.EmeraldDark)
                                    Text(
                                        text = "Голос: ${sub.voiceDurationSeconds} с (до 30 дн.)",
                                        style = MonoTagTextStyle,
                                        color = TechColors.EmeraldDark
                                    )
                                }
                                TextButton(onClick = { onPlayVoiceClip(sub.id) }) {
                                    Text(if (state.playingSubmissionId == sub.id) "Воспроизведение…" else "Прослушать")
                                }
                            }
                        }
                        sub.feedbackList.forEach { fb ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = TechColors.Amber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${fb.ratingStars} @${fb.reviewerUsername}: ${fb.commentText}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { feedbackTarget = sub },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Оставить Peer Review") }
                    }
                }
            }
        }
    }

    feedbackTarget?.let { target ->
        var stars by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { feedbackTarget = null },
            containerColor = palette.surfaceCard,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Peer Review для @${target.authorUsername}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { s ->
                            FilterChip(
                                selected = stars == s,
                                onClick = { stars = s },
                                label = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("$s", style = MonoTagTextStyle)
                                        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(13.dp))
                                    }
                                }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Разбор формулировок и советы") },
                        supportingText = {
                            val len = comment.trim().length
                            if (len in 0..4) Text("Минимум 5 символов ($len/5)")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitFeedback(target.id, stars, comment)
                        feedbackTarget = null
                    },
                    enabled = comment.trim().length >= 5
                ) { Text("Отправить") }
            },
            dismissButton = {
                TextButton(onClick = { feedbackTarget = null }) { Text("Отмена") }
            }
        )
    }

    moderationTarget?.let { target ->
        Stage4CModerationDialog(
            title = "Пожаловаться на ответ @${target.authorUsername}",
            onDismiss = { moderationTarget = null },
            onSubmit = { reason, blockAuthor ->
                onReportAndBlock(target, reason, blockAuthor)
                moderationTarget = null
            }
        )
    }
}
