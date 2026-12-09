package com.techenglish.app.feature.auth

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techenglish.app.core.network.TechEnglishApiClient
import com.techenglish.app.core.security.OAuthCallbackEvent
import com.techenglish.app.core.security.OAuthCallbackHandler
import com.techenglish.app.feature.stage3.GuestProgressTransfer
import com.techenglish.domain.model.AuthProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class AuthUiState(
    val isBusy: Boolean = false,
    val isProcessingOAuth: Boolean = false,
    /** Cold Render + Neon: the OAuth exchange or the guest transfer is retrying 502/503/504. */
    val isWakingServer: Boolean = false,
    val errorMessage: String? = null
)

sealed interface AuthNavEvent {
    /** OAuth succeeded and the guest progress was moved: go back to the screen that opened sign-in. */
    data class SignedIn(val messageRu: String) : AuthNavEvent
}

/**
 * OAuth-only sign-in (TechEnglish 4.0): Google / GitHub through Custom Tabs. When the callback lands, the guest's
 * offline progress is transferred to the new account automatically, with no «Привязать гостя» button.
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val oauthCallbackHandler: OAuthCallbackHandler,
    private val apiClient: TechEnglishApiClient,
    private val guestProgressTransfer: GuestProgressTransfer
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _navEvents = Channel<AuthNavEvent>(Channel.BUFFERED)
    val navEvents: Flow<AuthNavEvent> = _navEvents.receiveAsFlow()

    init {
        viewModelScope.launch { runCatching { apiClient.warmUpServerSilently() } }
        viewModelScope.launch {
            oauthCallbackHandler.isProcessingCallback.collect { processing ->
                _uiState.update { it.copy(isProcessingOAuth = processing) }
            }
        }
        viewModelScope.launch {
            apiClient.isWakingServer.collect { waking -> _uiState.update { it.copy(isWakingServer = waking) } }
        }
        viewModelScope.launch {
            oauthCallbackHandler.callbackResults.collect { evt ->
                when (evt) {
                    is OAuthCallbackEvent.Error -> _uiState.update {
                        it.copy(isBusy = false, isProcessingOAuth = false, isWakingServer = false, errorMessage = evt.messageRu)
                    }
                    is OAuthCallbackEvent.Success -> onSignedIn(evt.auth.provider, evt.auth.username)
                }
            }
        }
    }

    fun dismissError() = _uiState.update { it.copy(errorMessage = null) }

    fun startOAuth(context: Context, provider: AuthProvider) {
        viewModelScope.launch {
            if (!apiClient.isNetworkAvailable()) {
                val brand = OAuthCallbackHandler.providerBrandName(provider.name)
                _uiState.update { it.copy(errorMessage = "Нет подключения к сети. Вход через $brand недоступен офлайн.") }
                return@launch
            }
            _uiState.update { it.copy(errorMessage = null) }
            oauthCallbackHandler.launchCustomTab(context, oauthCallbackHandler.prepareAuthorizeUrl(provider))
        }
    }

    /** Visible for tests: tokens are already stored by [OAuthCallbackHandler]; move the guest progress over. */
    internal suspend fun onSignedIn(rawProvider: String, username: String) {
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        val transferNote = try {
            val transfer = guestProgressTransfer.transfer()
            transfer.messageRu.takeIf { transfer.queuedForBackgroundSync }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
        _uiState.update { it.copy(isBusy = false) }
        val base = OAuthCallbackHandler.signInSuccessMessageRu(rawProvider, username)
        _navEvents.send(AuthNavEvent.SignedIn(listOfNotNull(base, transferNote).joinToString(" ")))
    }
}
