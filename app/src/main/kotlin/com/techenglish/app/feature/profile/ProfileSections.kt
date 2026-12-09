package com.techenglish.app.feature.profile

import com.techenglish.app.core.designsystem.TactileContract
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techenglish.app.R
import com.techenglish.app.core.audio.TtsVoiceStatus
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileSegmentedControl
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.TtsVoiceStatusBanner
import com.techenglish.app.core.designsystem.resolveColorSchemeForMode
import com.techenglish.app.core.designsystem.tactileSliderColors
import com.techenglish.app.core.designsystem.tactileSwitchColors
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
    val palette = TactileTheme.palette
    TactileCard(contentPadding = PaddingValues(vertical = 16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.settings_themes_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            val baseModes = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
            val baseSelectedIdx = baseModes.indexOf(themeMode).coerceAtLeast(-1)
            TactileSegmentedControl(
                options = baseModes.map { it.labelRu },
                selectedIndex = baseSelectedIdx,
                onSelect = { idx -> onThemeModeSelected(baseModes[idx]) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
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
                    TactileChip(
                        label = ideMode.labelRu,
                        selected = selected,
                        onClick = { onThemeModeSelected(ideMode) },
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(preview.primary)
                            )
                        }
                    )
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
                        Text(
                            text = stringResource(R.string.settings_dynamic_colors),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_dynamic_colors_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Switch(
                        checked = dynamicColors,
                        onCheckedChange = onDynamicColorsChanged,
                        colors = tactileSwitchColors()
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
    val palette = TactileTheme.palette
    TactileCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.settings_learning_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_daily_goal),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 20, 30).forEach { goal ->
                        TactileChip(
                            label = "$goal",
                            selected = settings.dailyGoal == goal,
                            onClick = { onDailyGoalSelected(goal) },
                            useMonoStyle = true
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_translation_lang),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TranslationLanguage.entries.forEach { lang ->
                        TactileChip(
                            label = lang.labelRu,
                            selected = settings.translationLanguage == lang,
                            onClick = { onTranslationLanguageSelected(lang) }
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_haptics),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = settings.hapticFeedbackEnabled,
                    onCheckedChange = onHapticChanged,
                    colors = tactileSwitchColors()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_reduce_motion),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = settings.reduceMotionEnabled,
                    onCheckedChange = onReduceMotionChanged,
                    colors = tactileSwitchColors()
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_doc_font_size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${settings.readingFontSizeSp.toInt()} sp",
                        style = MonoTagTextStyle,
                        color = palette.primaryGreen
                    )
                }
                Slider(
                    value = settings.readingFontSizeSp,
                    onValueChange = onFontSizeChanged,
                    valueRange = 13f..24f,
                    steps = 10,
                    colors = tactileSliderColors()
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
    installIntentProvider: () -> Intent,
    onRecheckTts: () -> Unit,
    onOpenAboutLicenses: () -> Unit
) {
    val palette = TactileTheme.palette
    TactileCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = palette.accentBlue)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_reminders),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_reminders_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
                Switch(
                    checked = settings.notificationsEnabled,
                    onCheckedChange = onToggleNotifications,
                    colors = tactileSwitchColors()
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(9, 13, 19, 21).forEach { hour ->
                    TactileChip(
                        label = "%02d:00".format(hour),
                        selected = settings.reminderHour == hour,
                        onClick = { onSelectReminderHour(hour) },
                        useMonoStyle = true
                    )
                }
            }

            HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = palette.accentPurple)
                Text(
                    text = stringResource(R.string.settings_tts_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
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
                    is TtsVoiceStatus.ReadyOffline -> "Готов офлайн"
                    is TtsVoiceStatus.ReadyOnlineOnly -> "Английский голос найден (установите офлайн-пакет)"
                    is TtsVoiceStatus.Initializing -> "Инициализация озвучки..."
                    is TtsVoiceStatus.MissingVoiceData -> "Офлайн-пакет английского голоса отсутствует"
                    is TtsVoiceStatus.Error -> voiceStatus.message
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (voiceStatus is TtsVoiceStatus.ReadyOffline) {
                        if (isDark) TechColors.Emerald else TechColors.EmeraldDark
                    } else palette.textSecondary
                )
            }
            TtsVoiceStatusBanner(
                voiceStatus = voiceStatus,
                installIntentProvider = installIntentProvider,
                onRecheck = onRecheckTts
            )

            HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAboutLicenses)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = palette.accentBlue)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.settings_about_licenses),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Inter & JetBrains Mono (SIL OFL 1.1)",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Открыть сведения о лицензиях",
                    tint = palette.textSecondary
                )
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
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.surfaceElevated)
            .border(TactileContract.BorderWidth, palette.borderSubtle, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
