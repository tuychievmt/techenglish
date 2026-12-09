package com.techenglish.app.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.techenglish.app.BuildConfig
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme

@Composable
internal fun ProfileNameDialog(
    initialName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    val palette = TactileTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceCard,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = { Text("Имя профиля") },
        text = {
            TactileTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = "Как к вам обращаться?",
                supportingText = if (nameInput.isBlank()) "Введите имя профиля" else null,
                isError = nameInput.isBlank(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            )
        },
        confirmButton = {
            Chunky3DButton(
                text = "Сохранить",
                onClick = {
                    onSave(nameInput.trim())
                    onDismiss()
                },
                enabled = nameInput.isNotBlank()
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = palette.textSecondary) }
        }
    )
}

/** Taps on the version line in «О приложении» that open the hidden server-URL dialog (debug builds only). */
internal const val DEBUG_SERVER_DIALOG_TAPS = 7

@Composable
internal fun ProfileAboutLicensesDialog(
    onDismiss: () -> Unit,
    apiBaseUrl: String = "",
    onSaveApiBaseUrl: (String) -> Unit = {}
) {
    var versionTaps by remember { mutableIntStateOf(0) }
    var showServerDialog by remember { mutableStateOf(false) }
    val palette = TactileTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceCard,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = { Text("О приложении TechEnglish") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TechEnglish — платформа изучения технического и академического английского языка для разработчиков (Offline-First).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Версия ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        versionTaps += 1
                        if (BuildConfig.DEBUG && versionTaps >= DEBUG_SERVER_DIALOG_TAPS) {
                            versionTaps = 0
                            showServerDialog = true
                        }
                    }
                )
                HorizontalDivider()
                Text(
                    text = "Лицензии встроенных шрифтов (res/font):",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "• Inter (Copyright © The Inter Project Authors) — распространяется по лицензии SIL Open Font License, Version 1.1 (OFL-1.1).",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "• JetBrains Mono (Copyright © JetBrains s.r.o.) — распространяется по лицензии SIL Open Font License, Version 1.1 (OFL-1.1).",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Словарные источники: стандарты NIST, IETF RFC, IEEE, ISO/IEC, OWASP и официальная документация языков и СУБД.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Chunky3DButton(
                text = "Закрыть",
                onClick = onDismiss
            )
        }
    )

    if (BuildConfig.DEBUG && showServerDialog) {
        DebugServerUrlDialog(
            initialUrl = apiBaseUrl,
            onSave = onSaveApiBaseUrl,
            onDismiss = { showServerDialog = false }
        )
    }
}

@Composable
private fun DebugServerUrlDialog(
    initialUrl: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    val palette = TactileTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceCard,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = { Text("Адрес сервера (debug)") },
        text = {
            TactileTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = "HTTPS URL или http://10.0.2.2:8000",
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Chunky3DButton(
                text = "Сохранить",
                onClick = {
                    onSave(urlInput)
                    onDismiss()
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = palette.textSecondary) }
        }
    )
}
