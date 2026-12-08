package com.techenglish.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.MascotMood
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TechMascotBadge
import com.techenglish.app.core.network.TechEnglishApiClient
import com.techenglish.domain.model.AuthProvider

const val AUTH_SCREEN_TAG = "auth_screen"
const val AUTH_SCREEN_TITLE_RU = "Войди, чтобы сохранить прогресс"

/**
 * Clean OAuth-only sign-in (Flat Tactile Dark 4.0): mascot, title and two tactile buttons, nothing else.
 * After a successful Google / GitHub callback the guest progress is moved automatically and [onSignedIn]
 * returns the user to the screen that opened sign-in.
 */
@Composable
fun AuthScreen(
    onBack: () -> Unit,
    onSignedIn: (messageRu: String) -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is AuthNavEvent.SignedIn -> onSignedIn(event.messageRu)
            }
        }
    }
    AuthContent(
        state = state,
        onBack = onBack,
        onGoogle = { viewModel.startOAuth(context, AuthProvider.GOOGLE) },
        onGitHub = { viewModel.startOAuth(context, AuthProvider.GITHUB) },
        onDismissError = viewModel::dismissError
    )
}

@Composable
fun AuthContent(
    state: AuthUiState,
    onBack: () -> Unit,
    onGoogle: () -> Unit,
    onGitHub: () -> Unit,
    onDismissError: () -> Unit
) {
    val palette = TactileTheme.palette
    val busy = state.isBusy || state.isProcessingOAuth
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgCanvas)
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .testTag(AUTH_SCREEN_TAG),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад", tint = palette.textPrimary)
            }
        }
        Spacer(Modifier.weight(1f))
        TechMascotBadge(mood = MascotMood.Happy, size = 96.dp)
        Spacer(Modifier.height(20.dp))
        Text(
            text = AUTH_SCREEN_TITLE_RU,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Стрик, XP и слова перенесутся в аккаунт автоматически и будут доступны на любом устройстве.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
        val status = when {
            state.isWakingServer -> TechEnglishApiClient.SERVER_WAKING_MESSAGE_RU
            busy -> "Входим и переносим прогресс…"
            else -> null
        }
        status?.let {
            Spacer(Modifier.height(16.dp))
            Text(text = it, style = MaterialTheme.typography.bodyMedium, color = palette.accentBlue, textAlign = TextAlign.Center)
        }
        state.errorMessage?.let { message ->
            Spacer(Modifier.height(16.dp))
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = palette.dangerRed, textAlign = TextAlign.Center)
            TextButton(onClick = onDismissError) { Text(text = "Понятно", color = palette.textSecondary) }
        }
        Spacer(Modifier.weight(1f))
        Chunky3DButton(
            text = "Продолжить с Google",
            onClick = onGoogle,
            enabled = !busy,
            containerColor = palette.accentBlue,
            lipColor = palette.accentBlueLip,
            contentColor = palette.onAccentBlue,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Chunky3DButton(
            text = "Продолжить с GitHub",
            onClick = onGitHub,
            enabled = !busy,
            containerColor = palette.surfaceCard,
            lipColor = palette.borderSubtle,
            contentColor = palette.textPrimary,
            borderColor = palette.borderSubtle,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))
    }
}
