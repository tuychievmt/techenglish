package com.techenglish.app.feature.stage4c

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.navigationBarContentPadding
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
            TactileTopBar(
                title = "Peer Review Arena",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Обновить", tint = palette.textPrimary)
                    }
                }
            )
        },
        snackbarHost = { TactileSnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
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
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.RateReview, contentDescription = null, tint = palette.accentBlue)
                            Text("Ежедневный кейс (${c.dateIso})", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        }
                        Text(c.titleEn, style = MaterialTheme.typography.titleSmall, color = palette.accentBlue)
                        Text(c.promptEn, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        Text(c.promptRu, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                        TactileCard(
                            containerColor = palette.surfaceElevated,
                            borderColor = palette.borderSubtle,
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, tint = palette.accentPurple, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Голосовые ответы (≤ 20 с) хранятся не более ${state.voiceTtlDays} дней и удаляются вместе с аккаунтом.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        val len = answerText.trim().length
                        TactileTextField(
                            value = answerText,
                            onValueChange = { answerText = it },
                            label = "Ваш ответ на английском (минимум 15 символов)",
                            supportingText = if (state.recordedVoiceClip == null && len < 15) {
                                "Напишите ещё ${15 - len} симв. или запишите голос"
                            } else null,
                            singleLine = false,
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Chunky3DButton(
                                text = if (state.isRecordingVoice) "Стоп (${state.recordingSecondsElapsed}/20 с)"
                                else "Записать голос (≤ 20 с)",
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
                                leadingIcon = Icons.Rounded.Mic,
                                containerColor = if (state.isRecordingVoice) palette.dangerRed else palette.surfaceElevated,
                                lipColor = if (state.isRecordingVoice) palette.dangerRedLip else palette.borderSubtle,
                                contentColor = if (state.isRecordingVoice) palette.onDangerRed else palette.textPrimary,
                                borderColor = if (state.isRecordingVoice) null else palette.borderSubtle,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.recordedVoiceClip != null) {
                                Chunky3DButton(
                                    text = "Убрать (${state.recordedVoiceClip.durationSeconds} с)",
                                    onClick = onClearVoiceClip,
                                    containerColor = palette.surfaceCard,
                                    lipColor = palette.borderSubtle,
                                    contentColor = palette.textPrimary,
                                    borderColor = palette.borderSubtle
                                )
                            }
                        }
                        state.micPermissionError?.let { err ->
                            Text(text = err, style = MaterialTheme.typography.bodySmall, color = palette.dangerRed)
                        }
                        Chunky3DButton(
                            text = "Отправить ответ на Peer Review",
                            onClick = {
                                onSubmitResponse(answerText, null, 0)
                                answerText = ""
                            },
                            enabled = (len >= 15 || state.recordedVoiceClip != null) && !state.isBusy,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Text("Ответы сообщества (${state.submissions.size})", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }

            items(state.submissions, key = { it.id }) { sub ->
                TactileCard(
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "@${sub.authorUsername} • ${sub.authorRankTitle}",
                                style = MonoTagTextStyle,
                                color = palette.accentBlue
                            )
                            IconButton(
                                onClick = { moderationTarget = sub },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Flag, contentDescription = "Пожаловаться на ответ", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (sub.textResponse.isNotBlank()) {
                            Text(sub.textResponse, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                        if (sub.hasVoiceClip) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = palette.primaryGreen)
                                    Text(
                                        text = "Голос: ${sub.voiceDurationSeconds} с",
                                        style = MonoTagTextStyle,
                                        color = palette.primaryGreen
                                    )
                                }
                                TactileChip(
                                    label = if (state.playingSubmissionId == sub.id) "Воспроизведение…" else "Прослушать",
                                    selected = state.playingSubmissionId == sub.id,
                                    onClick = { onPlayVoiceClip(sub.id) }
                                )
                            }
                        }
                        sub.feedbackList.forEach { fb ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${fb.ratingStars} @${fb.reviewerUsername}: ${fb.commentText}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Chunky3DButton(
                            text = "Оставить Peer Review",
                            onClick = { feedbackTarget = sub },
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
                            TactileChip(
                                label = "$s",
                                selected = stars == s,
                                accentColor = palette.accentGold,
                                onClick = { stars = s },
                                trailingContent = {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(13.dp))
                                },
                                useMonoStyle = true
                            )
                        }
                    }
                    val len = comment.trim().length
                    TactileTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = "Разбор формулировок и советы",
                        supportingText = if (len in 0..4) "Минимум 5 символов ($len/5)" else null,
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Chunky3DButton(
                    text = "Отправить",
                    onClick = {
                        onSubmitFeedback(target.id, stars, comment)
                        feedbackTarget = null
                    },
                    enabled = comment.trim().length >= 5
                )
            },
            dismissButton = {
                TextButton(onClick = { feedbackTarget = null }) { Text("Отмена", color = palette.textSecondary) }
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
