package com.techenglish.app.feature.stage3

import com.techenglish.app.core.designsystem.TactileContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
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
import com.techenglish.domain.usecase.ValidateSocialActionsUseCase

// =========================================================================
// 2. Developer Profile Card & Badges Screen (ФТ-10.1–10.3, Errata E2)
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperProfileCardScreen(
    onBack: () -> Unit,
    viewModel: DeveloperCardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val palette = TactileTheme.palette

    val existing = state.profile
    var draftInitialized by remember { mutableStateOf(false) }
    val resolvedDefaultUsername = existing?.username
        ?: state.session.username.takeIf { !state.session.isGuest && it.isNotBlank() }
        ?: state.settings.localUsername.ifBlank { state.session.username }
    var username by remember { mutableStateOf(resolvedDefaultUsername) }
    var displayName by remember { mutableStateOf(existing?.displayName ?: state.settings.userName) }
    var avatarKey by remember { mutableStateOf(existing?.avatarKey ?: "preset_terminal") }
    var statusText by remember { mutableStateOf(existing?.statusText ?: "Building offline-first software") }
    var techStack by remember { mutableStateOf(existing?.techStackCsv ?: "Kotlin, Python, SQL") }
    var githubUrl by remember { mutableStateOf(existing?.githubUrl ?: "") }
    var telegramHandle by remember { mutableStateOf(existing?.telegramHandle ?: "") }

    LaunchedEffect(existing, state.session.username, state.settings.localUsername, state.settings.userName) {
        if (!draftInitialized) {
            if (existing != null) {
                username = existing.username
                displayName = existing.displayName
                avatarKey = existing.avatarKey
                statusText = existing.statusText
                techStack = existing.techStackCsv
                githubUrl = existing.githubUrl
                telegramHandle = existing.telegramHandle
                draftInitialized = true
            } else if (!state.session.isGuest || state.settings.localUsername.isNotBlank() || state.settings.userName != "Разработчик") {
                username = resolvedDefaultUsername
                displayName = state.settings.userName
                draftInitialized = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Карточка разработчика",
                onBack = onBack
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                val level = state.dailyProgress?.levelProgress
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PresetAvatarBadge(avatarKey = avatarKey, sizeDp = 56)
                            Column {
                                Text(displayName, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                                Text(
                                    text = "@$username • ${level?.rankTitleRu ?: "Intern Developer"}",
                                    style = MonoTagTextStyle,
                                    color = palette.accentBlue
                                )
                                Text(
                                    text = "${level?.totalXp ?: 0} XP • Серия ${state.dailyProgress?.streakDays ?: 0} дн.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        if (statusText.isNotBlank()) {
                            Text(statusText, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            techStack.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { tag ->
                                Text(
                                    text = tag,
                                    style = MonoTagTextStyle,
                                    color = palette.accentPurple,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.surfaceElevated)
                                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Редактирование публичной карточки", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            text = "Аватар (безопасные пресеты разработчика без загрузки произвольных фото):",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ValidateSocialActionsUseCase.PRESET_AVATARS.forEach { preset ->
                                TactileChip(
                                    label = preset.removePrefix("preset_"),
                                    selected = avatarKey == preset,
                                    onClick = { avatarKey = preset },
                                    leadingContent = { PresetAvatarBadge(avatarKey = preset, sizeDp = 22) },
                                    useMonoStyle = true
                                )
                            }
                        }

                        TactileTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = "@username",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TactileTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = "Имя разработчика",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TactileTextField(
                            value = statusText,
                            onValueChange = { statusText = it },
                            label = "Статус / специализация",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TactileTextField(
                            value = techStack,
                            onValueChange = { techStack = it },
                            label = "Стек технологий (через запятую)",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TactileTextField(
                            value = githubUrl,
                            onValueChange = { githubUrl = it },
                            label = "GitHub профиль (опционально)",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TactileTextField(
                            value = telegramHandle,
                            onValueChange = { telegramHandle = it },
                            label = "Telegram @handle (опционально)",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Chunky3DButton(
                            text = "Сохранить карточку разработчика",
                            onClick = {
                                viewModel.saveDeveloperProfile(
                                    username = username,
                                    displayName = displayName,
                                    avatarKey = avatarKey,
                                    statusText = statusText,
                                    techStackCsv = techStack,
                                    githubUrl = githubUrl,
                                    telegramHandle = telegramHandle
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Text("Витрина бейджей", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }
            items(state.badges, key = { it.id }) { badge ->
                TactileCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (badge.isUnlocked) palette.correctTileSurface else palette.surfaceElevated)
                                .border(TactileContract.BorderWidth, if (badge.isUnlocked) palette.primaryGreen else palette.borderSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = badgeIconFor(badge.iconKey),
                                contentDescription = badge.titleRu,
                                tint = if (badge.isUnlocked) palette.primaryGreen else palette.textSecondary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(badge.titleRu, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(badge.descriptionRu, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                        if (badge.isUnlocked) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Открыто", tint = palette.primaryGreen)
                        }
                    }
                }
            }
        }
    }
}
