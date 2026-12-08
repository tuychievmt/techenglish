package com.techenglish.app.feature.stage3

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.DEFAULT_ACADEMIC_TERMS_COUNT
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.formatCountSpaced
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.security.OAuthCallbackHandler
import com.techenglish.domain.model.AuthSession

const val ACCOUNT_SETTINGS_TITLE_RU = "Аккаунт и синхронизация"

/** «Вход через Google», plus the e-mail only when the provider returned one (no dangling «•»). */
internal fun accountProviderLineRu(session: AuthSession): String {
    val provider = "Вход через ${OAuthCallbackHandler.providerBrandName(session.provider.name)}"
    val email = session.email.trim()
    return if (email.isEmpty()) provider else "$provider · $email"
}

// =========================================================================
// 1. Account & sync settings (signed-in users; guests get one CTA to the OAuth screen)
// =========================================================================

@Composable
fun CloudAccountSyncScreen(
    onBack: () -> Unit,
    onOpenSignIn: () -> Unit = {},
    viewModel: CloudAccountSyncViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    val palette = TactileTheme.palette
    val isGuest = state.session.isGuest
    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = ACCOUNT_SETTINGS_TITLE_RU,
                onBack = onBack
            )
        },
        snackbarHost = { TactileSnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding),
            contentPadding = navigationBarContentPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.isOffline) {
                item { OfflineModeBanner("Офлайн-режим: обучение доступно полностью, прогресс сохранится и синхронизируется при подключении.") }
            }

            item {
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isGuest) Icons.Rounded.AccountCircle else Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = if (isGuest) palette.accentBlue else palette.primaryGreen,
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    text = if (isGuest) "Гостевой режим" else "@${state.session.username}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (isGuest) {
                                        "Прогресс хранится только на этом устройстве"
                                    } else {
                                        accountProviderLineRu(state.session)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        if (isGuest) {
                            Chunky3DButton(
                                text = "ВОЙТИ В АККАУНТ",
                                onClick = onOpenSignIn,
                                containerColor = palette.accentBlue,
                                lipColor = palette.accentBlueLip,
                                contentColor = palette.onAccentBlue,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            SyncStatusRow(
                                pending = state.pendingSyncEvents,
                                failed = state.failedSyncEvents,
                                enabled = !state.isBusy,
                                onSyncNow = viewModel::syncNow
                            )
                            HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)
                            Chunky3DButton(
                                text = "Выйти",
                                onClick = { viewModel.signOut() },
                                enabled = !state.isBusy,
                                containerColor = palette.surfaceElevated,
                                lipColor = palette.borderSubtle,
                                contentColor = palette.textPrimary,
                                borderColor = palette.borderSubtle,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                ContentUpdatesCard(
                    installedPacks = state.appliedOtaPacks.map { "${it.titleRu} v${it.version}" },
                    enabled = !state.isBusy,
                    onCheck = viewModel::checkOtaPacks
                )
            }

            item {
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Приватность и данные", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Chunky3DButton(
                            text = "Политика конфиденциальности",
                            onClick = { showPrivacyDialog = true },
                            containerColor = palette.surfaceElevated,
                            lipColor = palette.borderSubtle,
                            contentColor = palette.textPrimary,
                            borderColor = palette.borderSubtle,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!isGuest) {
                            Chunky3DButton(
                                text = "Удалить аккаунт и данные",
                                onClick = { showDeleteDialog = true },
                                leadingIcon = Icons.Rounded.DeleteForever,
                                containerColor = palette.dangerRed,
                                lipColor = palette.dangerRedLip,
                                contentColor = palette.onDangerRed,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }

    if (showDeleteDialog && !isGuest) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = palette.surfaceCard,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Удалить аккаунт?") },
            text = {
                Text("Аккаунт и сохранённый в облаке прогресс будут удалены без возможности восстановления. Словарь и уроки на этом устройстве останутся доступны.")
            },
            confirmButton = {
                Chunky3DButton(
                    text = "Удалить",
                    onClick = {
                        viewModel.deleteAccountAndCloudData()
                        showDeleteDialog = false
                    },
                    containerColor = palette.dangerRed,
                    lipColor = palette.dangerRedLip,
                    contentColor = palette.onDangerRed
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Отмена", color = palette.textSecondary) }
            }
        )
    }
}

@Composable
private fun SyncStatusRow(
    pending: Int,
    failed: Int,
    enabled: Boolean,
    onSyncNow: () -> Unit
) {
    val palette = TactileTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (pending == 0) "Всё синхронизировано" else "Ждут отправки: $pending",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.primaryGreen
        )
        if (failed > 0) {
            Text(
                text = "Не отправлено: $failed — повторим автоматически",
                style = MaterialTheme.typography.bodySmall,
                color = palette.dangerRed
            )
        }
        Chunky3DButton(
            text = "Синхронизировать",
            onClick = onSyncNow,
            leadingIcon = Icons.Rounded.CloudSync,
            enabled = enabled,
            containerColor = palette.accentBlue,
            lipColor = palette.accentBlueLip,
            contentColor = palette.onAccentBlue,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ContentUpdatesCard(
    installedPacks: List<String>,
    enabled: Boolean,
    onCheck: () -> Unit
) {
    val palette = TactileTheme.palette
    TactileCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, tint = palette.accentBlue)
                Text("Обновления контента", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
            Text(
                text = if (installedPacks.isEmpty()) {
                    "Встроенная офлайн-база v6: ${formatCountSpaced(DEFAULT_ACADEMIC_TERMS_COUNT)} терминов."
                } else {
                    "Установлено: ${installedPacks.joinToString(", ")}."
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            Chunky3DButton(
                text = "Проверить обновления",
                onClick = onCheck,
                enabled = enabled,
                containerColor = palette.accentBlue,
                lipColor = palette.accentBlueLip,
                contentColor = palette.onAccentBlue,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
