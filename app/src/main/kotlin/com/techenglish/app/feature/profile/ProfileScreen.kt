package com.techenglish.app.feature.profile

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.R
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileTheme

@Composable
fun ProfileScreen(
    onOpenStatistics: () -> Unit,
    onOpenCloudSync: () -> Unit = {},
    onOpenDeveloperCard: () -> Unit = {},
    onOpenCommunityArenaHub: () -> Unit = {},
    onOpenFriends: () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val isDark = LocalTechInteractionConfig.current.isDarkTheme
    val palette = TactileTheme.palette
    var showNameDialog by remember { mutableStateOf(false) }
    var showAboutLicensesDialog by remember { mutableStateOf(false) }
    var analyticsPeriodIdx by remember { mutableIntStateOf(2) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.setNotificationsEnabled(true)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Developer Identity, Active Tracks & Friends CTA
            item {
                ProfileIdentityHeroCard(
                    state = state,
                    onEditName = { showNameDialog = true },
                    onOpenFriends = onOpenFriends,
                    onOpenDeveloperCard = onOpenDeveloperCard,
                    onOpenCloudSync = onOpenCloudSync,
                    onOpenCommunityArenaHub = onOpenCommunityArenaHub,
                    onOpenStatistics = onOpenStatistics
                )
            }

            // 2. Unified Analytics & Streak Calendar Section
            item {
                ProfileAnalyticsSection(
                    stats = state.userStats,
                    streakFallback = state.dailyProgress?.streakDays ?: 0,
                    yearlyFallback = state.dailyProgress?.yearlyActivity.orEmpty(),
                    selectedPeriod = analyticsPeriodIdx,
                    onSelectPeriod = { analyticsPeriodIdx = it }
                )
            }

            // 3. Group A: IDE-темы и оформление
            item {
                ProfileThemeSettingsCard(
                    themeMode = state.settings.themeMode,
                    dynamicColors = state.settings.dynamicColors,
                    onThemeModeSelected = viewModel::setThemeMode,
                    onDynamicColorsChanged = viewModel::setDynamicColors
                )
            }

            // 4. Group B: Обучение и доступность (RU / TG)
            item {
                ProfileLearningSettingsCard(
                    settings = state.settings,
                    onDailyGoalSelected = viewModel::setDailyGoal,
                    onTranslationLanguageSelected = viewModel::setTranslationLanguage,
                    onHapticChanged = viewModel::setHapticFeedbackEnabled,
                    onReduceMotionChanged = viewModel::setReduceMotionEnabled,
                    onFontSizeChanged = viewModel::setReadingFontSize
                )
            }

            // 5. Notifications, Offline TTS & About/SIL OFL Licenses
            item {
                ProfileNotificationsAndTtsCard(
                    settings = state.settings,
                    voiceStatus = voiceStatus,
                    isDark = isDark,
                    onToggleNotifications = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !state.hasNotificationPermission) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.setNotificationsEnabled(enable)
                        }
                    },
                    onSelectReminderHour = viewModel::setReminderHour,
                    onSendTestNotification = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !state.hasNotificationPermission) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.sendTestNotification()
                        }
                    },
                    installIntentProvider = { viewModel.audioController.buildInstallTtsVoiceIntent() },
                    onRecheckTts = { viewModel.audioController.recheckVoiceStatus() },
                    onOpenAboutLicenses = { showAboutLicensesDialog = true }
                )
            }
        }
    }

    if (showNameDialog) {
        ProfileNameDialog(
            initialName = state.settings.userName,
            onSave = viewModel::setUserName,
            onDismiss = { showNameDialog = false }
        )
    }

    if (showAboutLicensesDialog) {
        ProfileAboutLicensesDialog(onDismiss = { showAboutLicensesDialog = false })
    }
}

@Composable
private fun ProfileIdentityHeroCard(
    state: ProfileUiState,
    onEditName: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenDeveloperCard: () -> Unit,
    onOpenCloudSync: () -> Unit,
    onOpenCommunityArenaHub: () -> Unit,
    onOpenStatistics: () -> Unit
) {
    val palette = TactileTheme.palette
    val daily = state.dailyProgress
    val level = daily?.levelProgress
    val xpPct = ((level?.progressFraction ?: 0f) * 100).toInt()

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = palette.borderSubtle,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.bgCanvas)
                        .border(2.dp, palette.accentPurple, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Person,
                        contentDescription = "Аватар профиля",
                        tint = palette.accentPurple,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = state.settings.userName,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(palette.bgCanvas)
                                .border(2.dp, palette.borderSubtle, CircleShape)
                                .clickable(onClick = onEditName),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Изменить имя",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    state.displayUsername?.let { handle ->
                        Text(
                            text = "@$handle",
                            style = MonoTagTextStyle,
                            color = palette.accentBlue
                        )
                    }
                    Text(
                        text = if (level != null) "Ур. ${level.level} · ${level.rankTitleRu}" else stringResource(R.string.state_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }

            if (level != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(palette.bgCanvas)
                            .border(1.dp, palette.borderSubtle, CircleShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(level.progressFraction.coerceIn(0.05f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(palette.primaryGreen)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${level.totalXp} XP · Серия ${daily.streakDays} дн.",
                            style = MonoTagTextStyle,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "$xpPct% до Ур. ${level.level + 1}",
                            style = MonoTagTextStyle,
                            color = palette.primaryGreen
                        )
                    }
                }
            }

            if (state.activeTracks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "АКТИВНЫЕ ТРЕКИ",
                        style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.textSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.activeTracks, key = { it.trackId.name }) { track ->
                            val shape = RoundedCornerShape(10.dp)
                            Row(
                                modifier = Modifier
                                    .clip(shape)
                                    .background(if (track.isActive) palette.selectedTileSurface else palette.bgCanvas)
                                    .border(
                                        2.dp,
                                        if (track.isActive) palette.accentBlue else palette.borderSubtle,
                                        shape
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = track.titleRu,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (track.isActive) palette.accentBlue else palette.textPrimary
                                )
                                Text(
                                    text = "${track.progressPercent}%",
                                    style = MonoTagTextStyle,
                                    color = if (track.isActive) palette.accentBlue else palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Chunky3DButton(
                text = "+ ДОБАВИТЬ ДРУЗЕЙ",
                onClick = onOpenFriends,
                containerColor = palette.accentBlue,
                lipColor = palette.accentBlueLip,
                contentColor = palette.onAccentBlue,
                leadingIcon = Icons.Rounded.PersonAdd,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileQuickActionTile(
                    icon = Icons.Rounded.Badge,
                    tint = palette.accentPurple,
                    label = state.displayUsername?.let { "Карточка (@$it)" } ?: "Карточка и бейджи",
                    onClick = onOpenDeveloperCard,
                    modifier = Modifier.weight(1f)
                )
                ProfileQuickActionTile(
                    icon = Icons.Rounded.CloudSync,
                    tint = palette.accentBlue,
                    label = stringResource(R.string.settings_cloud_sync),
                    onClick = onOpenCloudSync,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileQuickActionTile(
                    icon = Icons.Rounded.Groups,
                    tint = palette.accentGold,
                    label = stringResource(R.string.settings_community_arena),
                    onClick = onOpenCommunityArenaHub,
                    modifier = Modifier.weight(1f)
                )
                ProfileQuickActionTile(
                    icon = Icons.Rounded.BarChart,
                    tint = palette.primaryGreen,
                    label = stringResource(R.string.settings_detailed_stats),
                    onClick = onOpenStatistics,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
