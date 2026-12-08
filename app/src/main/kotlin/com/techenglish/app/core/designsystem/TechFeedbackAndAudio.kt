package com.techenglish.app.core.designsystem

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techenglish.app.core.audio.AudioPlaybackState
import com.techenglish.app.core.audio.TtsVoiceStatus

// ==================== EXISTING CORE COMPONENTS ====================

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Rounded.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            val palette = TactileTheme.palette
            Chunky3DButton(
                text = actionLabel,
                onClick = onAction,
                containerColor = palette.accentBlue,
                lipColor = palette.accentBlueLip,
                contentColor = palette.onAccentBlue
            )
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = "Ошибка",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Произошла ошибка",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (onRetry != null) {
            Spacer(Modifier.height(16.dp))
            Chunky3DButton(text = "Повторить", onClick = onRetry)
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Удалить",
    dismissLabel: String = "Отмена",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = TactileTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceCard,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Chunky3DButton(
                text = confirmLabel,
                onClick = onConfirm,
                containerColor = if (isDestructive) palette.dangerRed else palette.primaryGreen,
                lipColor = if (isDestructive) palette.dangerRedLip else palette.primaryGreenLip,
                contentColor = if (isDestructive) palette.onDangerRed else palette.onPrimaryGreen
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel, color = palette.textSecondary)
            }
        }
    )
}

@Composable
fun StatusBadge(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MonoTagTextStyle,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun TtsVoiceStatusBanner(
    voiceStatus: TtsVoiceStatus,
    installIntentProvider: () -> Intent,
    onRecheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    when (voiceStatus) {
        is TtsVoiceStatus.MissingVoiceData, is TtsVoiceStatus.Error, is TtsVoiceStatus.ReadyOnlineOnly -> {
            val message = when (voiceStatus) {
                is TtsVoiceStatus.MissingVoiceData -> voiceStatus.message
                is TtsVoiceStatus.Error -> voiceStatus.message
                is TtsVoiceStatus.ReadyOnlineOnly ->
                    "Офлайн-пакет английского голоса (en-US) не обнаружен. Установите голосовой пакет для работы озвучки без интернета."
                else -> ""
            }
            val palette = TactileTheme.palette
            TactileCard(
                modifier = modifier.fillMaxWidth(),
                containerColor = palette.wrongTileSurface,
                borderColor = palette.dangerRed
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = "Офлайн-голос отсутствует",
                        tint = palette.dangerRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Офлайн-голос TTS",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Chunky3DButton(
                        text = "Установить голос",
                        onClick = { launchInstallIntentSafely(context, installIntentProvider()) },
                        leadingIcon = Icons.Rounded.Download,
                        containerColor = palette.accentBlue,
                        lipColor = palette.accentBlueLip,
                        contentColor = palette.onAccentBlue,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRecheck) {
                        Text("Проверить снова", color = palette.textPrimary)
                    }
                }
            }
        }
        else -> Unit
    }
}

private fun launchInstallIntentSafely(context: Context, intent: Intent) {
    runCatching { context.startActivity(intent) }
}

@Composable
fun AudioControlBar(
    playbackState: AudioPlaybackState,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onReplay: () -> Unit,
    onStop: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    TactileCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = palette.surfaceCard,
        borderColor = palette.borderSubtle,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                FilledTonalIconButton(
                    onClick = if (playbackState.isPlaying) onPause else onPlay,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Пауза" else "Воспроизвести",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onReplay, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Replay, contentDescription = "Повторить", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onStop, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Стоп", modifier = Modifier.size(18.dp))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(0.75f to "0.75x", 1.0f to "1x", 1.25f to "1.25x").forEach { (speed, label) ->
                    val selected = kotlin.math.abs(playbackState.playbackSpeed - speed) < 0.05f
                    TactileChip(
                        label = label,
                        selected = selected,
                        onClick = { onSpeedChange(speed) },
                        useMonoStyle = true
                    )
                }
            }
        }

        if (playbackState.isPlaying || playbackState.progress > 0f) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { playbackState.progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
            )
        }

        if (playbackState.errorMessage != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = playbackState.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = palette.dangerRed
            )
        }
    }
}
