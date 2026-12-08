package com.techenglish.app.feature.stage3

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.formatCountSpaced
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.core.designsystem.tactileCardColors
import com.techenglish.app.core.designsystem.tactileTopAppBarColors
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

@OptIn(ExperimentalMaterial3Api::class)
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
            TopAppBar(
                title = { Text(ACCOUNT_SETTINGS_TITLE_RU) },
                colors = tactileTopAppBarColors(),
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад") } }
            )
        },
        snackbarHost = { TactileSnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = navigationBarContentPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.isOffline) {
                item { OfflineModeBanner("Офлайн-режим: обучение доступно полностью, прогресс сохранится и синхронизируется при подключении.") }
            }

            item {
                ElevatedCard(colors = tactileCardColors(), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isGuest) Icons.Rounded.AccountCircle else Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = if (isGuest) MaterialTheme.colorScheme.secondary else TechColors.EmeraldDark,
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    text = if (isGuest) "Гостевой режим" else "@${state.session.username}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (isGuest) {
                                        "Прогресс хранится только на этом устройстве"
                                    } else {
                                        accountProviderLineRu(state.session)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            HorizontalDivider()
                            OutlinedButton(
                                onClick = { viewModel.signOut() },
                                enabled = !state.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Выйти")
                            }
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
                ElevatedCard(colors = tactileCardColors(), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Приватность и данные", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = { showPrivacyDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Политика конфиденциальности") }
                        if (!isGuest) {
                            OutlinedButton(
                                onClick = { showDeleteDialog = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Удалить аккаунт и данные")
                            }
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
                Button(
                    onClick = {
                        viewModel.deleteAccountAndCloudData()
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Отмена") }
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (pending == 0) "Всё синхронизировано" else "Ждут отправки: $pending",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (failed > 0) {
                Text(
                    text = "Не отправлено: $failed — повторим автоматически",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        FilledTonalButton(onClick = onSyncNow, enabled = enabled) {
            Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Синхронизировать")
        }
    }
}

@Composable
private fun ContentUpdatesCard(
    installedPacks: List<String>,
    enabled: Boolean,
    onCheck: () -> Unit
) {
    ElevatedCard(colors = tactileCardColors(), modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Обновления контента", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = if (installedPacks.isEmpty()) {
                    "Встроенная офлайн-база v6: ${formatCountSpaced(DEFAULT_ACADEMIC_TERMS_COUNT)} терминов."
                } else {
                    "Установлено: ${installedPacks.joinToString(", ")}."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilledTonalButton(
                onClick = onCheck,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Проверить обновления")
            }
        }
    }
}
