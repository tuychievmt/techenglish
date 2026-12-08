package com.techenglish.app.feature.profile

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techenglish.app.R
import com.techenglish.app.core.audio.TtsVoiceStatus
import com.techenglish.app.core.designsystem.BentoGlassCard
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.SegmentedPillToggle
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.TtsVoiceStatusBanner
import com.techenglish.app.core.designsystem.resolveColorSchemeForMode
import com.techenglish.domain.model.ThemeMode
import com.techenglish.domain.model.TranslationLanguage
import com.techenglish.domain.model.UserSettings

@Composable
internal fun ProfileThemeSettingsCard(
    themeMode: ThemeMode,
    dynamicColors: Boolean,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onDynamicColorsChanged: (Boolean) -> Unit
) {
    BentoGlassCard {
        Column(
            modifier = Modifier.padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_themes_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            val baseModes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
            val baseSelectedIdx = baseModes.indexOf(themeMode).coerceAtLeast(-1)
            SegmentedPillToggle(
                options = baseModes.map { it.labelRu },
                selectedIndex = baseSelectedIdx,
                onSelect = { idx -> onThemeModeSelected(baseModes[idx]) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            val ideThemes = listOf(
                ThemeMode.TOKYO_NIGHT,
                ThemeMode.DRACULA,
                ThemeMode.GITHUB_DARK,
                ThemeMode.NORD,
                ThemeMode.GRUVBOX
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ideThemes.forEach { ideMode ->
                    val preview = resolveColorSchemeForMode(ideMode, systemDark = true)
                    val selected = themeMode == ideMode
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.clickable { onThemeModeSelected(ideMode) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(preview.primary)
                            )
                            Text(
                                text = ideMode.labelRu,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_dynamic_colors), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = stringResource(R.string.settings_dynamic_colors_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = dynamicColors,
                        onCheckedChange = onDynamicColorsChanged
                    )
                }
            }
        }
    }
}

@Composable
internal fun ProfileLearningSettingsCard(
    settings: UserSettings,
    onDailyGoalSelected: (Int) -> Unit,
    onTranslationLanguageSelected: (TranslationLanguage) -> Unit,
    onHapticChanged: (Boolean) -> Unit,
    onReduceMotionChanged: (Boolean) -> Unit,
    onFontSizeChanged: (Float) -> Unit
) {
    BentoGlassCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.settings_learning_title), style = MaterialTheme.typography.titleMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.settings_daily_goal), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 20, 30).forEach { goal ->
                        val selected = settings.dailyGoal == goal
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.clickable { onDailyGoalSelected(goal) }
                        ) {
                            Text(
                                text = "$goal",
                                style = MonoTagTextStyle,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.settings_translation_lang), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TranslationLanguage.entries.forEach { lang ->
                        val selected = settings.translationLanguage == lang
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.clickable { onTranslationLanguageSelected(lang) }
                        ) {
                            Text(
                                text = lang.labelRu,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.settings_haptics), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = settings.hapticFeedbackEnabled, onCheckedChange = onHapticChanged)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.settings_reduce_motion), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = settings.reduceMotionEnabled, onCheckedChange = onReduceMotionChanged)
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.settings_doc_font_size), style = MaterialTheme.typography.bodyMedium)
                    Text("${settings.readingFontSizeSp.toInt()} sp", style = MonoTagTextStyle)
                }
                Slider(
                    value = settings.readingFontSizeSp,
                    onValueChange = onFontSizeChanged,
                    valueRange = 13f..24f,
                    steps = 10
                )
            }
        }
    }
}

@Composable
internal fun ProfileNotificationsAndTtsCard(
    settings: UserSettings,
    voiceStatus: TtsVoiceStatus,
    isDark: Boolean,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectReminderHour: (Int) -> Unit,
    onSendTestNotification: () -> Unit,
    installIntentProvider: () -> Intent,
    onRecheckTts: () -> Unit,
    onOpenAboutLicenses: () -> Unit
) {
    BentoGlassCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(stringResource(R.string.settings_reminders), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = stringResource(R.string.settings_reminders_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(checked = settings.notificationsEnabled, onCheckedChange = onToggleNotifications)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(9, 13, 19, 21).forEach { hour ->
                    FilterChip(
                        selected = settings.reminderHour == hour,
                        onClick = { onSelectReminderHour(hour) },
                        label = { Text("%02d:00".format(hour), style = MonoTagTextStyle) }
                    )
                }
            }

            FilledTonalButton(
                onClick = onSendTestNotification,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings_test_notif))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(stringResource(R.string.settings_tts_title), style = MaterialTheme.typography.titleSmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (voiceStatus is TtsVoiceStatus.ReadyOffline) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (isDark) TechColors.Emerald else TechColors.EmeraldDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
                val statusLabel = when (voiceStatus) {
                    is TtsVoiceStatus.ReadyOffline -> "Готов офлайн (${voiceStatus.voiceName})"
                    is TtsVoiceStatus.ReadyOnlineOnly -> "Английский голос найден (установите офлайн-пакет)"
                    is TtsVoiceStatus.Initializing -> "Инициализация движка TTS..."
                    is TtsVoiceStatus.MissingVoiceData -> "Офлайн-пакет en-US отсутствует"
                    is TtsVoiceStatus.Error -> voiceStatus.message
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (voiceStatus is TtsVoiceStatus.ReadyOffline) {
                        if (isDark) TechColors.Emerald else TechColors.EmeraldDark
                    } else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TtsVoiceStatusBanner(
                voiceStatus = voiceStatus,
                installIntentProvider = installIntentProvider,
                onRecheck = onRecheckTts
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAboutLicenses)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(stringResource(R.string.settings_about_licenses), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Inter & JetBrains Mono (SIL OFL 1.1)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Открыть сведения о лицензиях")
            }
        }
    }
}

@Composable
internal fun ProfileQuickActionTile(
    icon: ImageVector,
    tint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
