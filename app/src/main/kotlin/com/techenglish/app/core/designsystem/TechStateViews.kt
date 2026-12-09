package com.techenglish.app.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.techenglish.app.R
import com.techenglish.app.core.network.ApiHttpException
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Standard spacing tokens across TechEnglish screens and components.
 */
object TechSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
}

/**
 * Unified UI state container for screen-level loading, empty, error, and content states.
 */
@Immutable
sealed interface UiState<out T> {
    @Immutable
    data object Loading : UiState<Nothing>

    @Immutable
    data class Empty(val message: String) : UiState<Nothing>

    @Immutable
    data class Error(val message: String) : UiState<Nothing>

    @Immutable
    data class Content<T>(val data: T) : UiState<T>
}

@Composable
fun TechLoadingView(
    message: String = stringResource(R.string.state_loading),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(TechSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(36.dp),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(TechSpacing.md))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun TechEmptyView(
    message: String,
    title: String = stringResource(R.string.state_empty_title),
    icon: ImageVector = Icons.Rounded.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    EmptyStateView(
        title = title,
        subtitle = message,
        icon = icon,
        actionLabel = actionLabel,
        onAction = onAction,
        modifier = modifier
    )
}

@Composable
fun TechErrorView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(TechSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = stringResource(R.string.state_error_title),
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(TechSpacing.md))
        Text(
            text = stringResource(R.string.state_error_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(TechSpacing.sm))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(TechSpacing.lg))
        Chunky3DButton(
            text = stringResource(R.string.action_retry),
            onClick = onRetry
        )
    }
}

/**
 * Maps network, HTTP, and serialization exceptions into clean, user-facing Russian messages
 * without leaking hostnames, raw stack traces, or internal exception strings.
 */
fun Throwable.toUserMessageRu(): String = when (this) {
    is UnknownHostException -> "Нет подключения к интернету. Проверьте сеть."
    is SocketTimeoutException -> "Сервер не ответил вовремя. Повторите попытку."
    is ConnectException -> "Не удалось подключиться к серверу. Попробуйте позже."
    is SSLException -> "Ошибка защищённого соединения. Проверьте настройки сети и времени."
    is IOException -> "Ошибка сетевого соединения. Проверьте интернет и повторите."
    is SerializationException -> "Не удалось обработать ответ сервера."
    is ApiHttpException -> when (statusCode) {
        401 -> "Сессия истекла или неверные учётные данные. Войдите снова."
        403 -> "Доступ ограничен или действие требует подтверждения."
        404 -> "Запрашиваемые данные не найдены."
        409 -> "Конфликт данных. Возможно, запись или имя уже заняты."
        422 -> "Проверьте корректность введённых данных."
        429 -> "Слишком много запросов. Подождите немного и повторите."
        in 500..599 -> "Сервер временно недоступен (код $statusCode). Попробуйте позже."
        else -> "Ошибка запроса (код $statusCode). Повторите попытку."
    }
    else -> {
        val nested = cause
        if (nested != null && nested !== this) {
            nested.toUserMessageRu()
        } else {
            "Произошла ошибка. Повторите попытку."
        }
    }
}
