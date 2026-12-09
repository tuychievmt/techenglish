package com.techenglish.app.core.security

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import com.techenglish.app.core.network.AuthResponseDto
import com.techenglish.app.core.network.TechEnglishApiClient
import com.techenglish.domain.model.AuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

sealed interface OAuthCallbackEvent {
    data class Success(val auth: AuthResponseDto) : OAuthCallbackEvent
    data class Error(val messageRu: String) : OAuthCallbackEvent
}

/**
 * SP1-03b / BUG-04 — Client-side OAuth 2.0 Custom Tabs + DataStore state + one-time ticket exchange.
 *
 * Flow:
 * 1. Generates cryptographically random `client_state` and persists it strictly in DataStore.
 * 2. Launches Android Custom Tabs to `/v1/auth/oauth/{provider}/authorize?redirect_uri=techenglish://auth/callback&client_state=...`.
 * 3. Server handles PKCE + provider `client_secret` exchange and redirects back to `techenglish://auth/callback?ticket=...&state=...`.
 * 4. [handleCallbackUri] atomically consumes `client_state` from DataStore, rejects foreign/replayed state,
 *    exchanges the single-use `ticket` for JWTs via `POST /v1/auth/oauth/ticket/exchange`, and persists session.
 */
@Singleton
class OAuthCallbackHandler internal constructor(
    private val tokenStore: AndroidKeystoreTokenStore,
    private val ticketExchangerWithVerifier: suspend (String, String?) -> AuthResponseDto,
    private val onTokensSaved: () -> Unit = {}
) {
    internal constructor(
        tokenStore: AndroidKeystoreTokenStore,
        ticketExchanger: suspend (String) -> AuthResponseDto,
        onTokensSaved: () -> Unit = {}
    ) : this(
        tokenStore = tokenStore,
        ticketExchangerWithVerifier = { ticket, _ -> ticketExchanger(ticket) },
        onTokensSaved = onTokensSaved
    )

    @Inject
    constructor(
        tokenStore: AndroidKeystoreTokenStore,
        apiClient: TechEnglishApiClient
    ) : this(
        tokenStore = tokenStore,
        ticketExchangerWithVerifier = { ticket, codeVerifier ->
            apiClient.exchangeOAuthTicket(ticket = ticket, codeVerifier = codeVerifier)
        },
        onTokensSaved = { apiClient.clearAuthCache() }
    )

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _callbackResults = MutableSharedFlow<OAuthCallbackEvent>(extraBufferCapacity = 4)
    val callbackResults: SharedFlow<OAuthCallbackEvent> = _callbackResults.asSharedFlow()

    private val _isProcessingCallback = MutableStateFlow(false)
    val isProcessingCallback: StateFlow<Boolean> = _isProcessingCallback.asStateFlow()

    suspend fun prepareAuthorizeUrl(provider: AuthProvider): Uri {
        val rng = SecureRandom()
        val stateBytes = ByteArray(24)
        rng.nextBytes(stateBytes)
        val clientState = Base64.encodeToString(
            stateBytes,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )

        val verifierBytes = ByteArray(32)
        rng.nextBytes(verifierBytes)
        val codeVerifier = Base64.encodeToString(
            verifierBytes,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        val challengeDigest = MessageDigest.getInstance("SHA-256")
            .digest(codeVerifier.toByteArray(Charsets.US_ASCII))
        val codeChallenge = Base64.encodeToString(
            challengeDigest,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )

        tokenStore.savePendingOAuthState(
            state = clientState,
            provider = provider,
            codeVerifier = codeVerifier
        )

        val base = tokenStore.getApiBaseUrl().trimEnd('/')
        val providerSlug = if (provider == AuthProvider.GITHUB) "github" else "google"
        return Uri.parse("$base/v1/auth/oauth/$providerSlug/authorize")
            .buildUpon()
            .appendQueryParameter("redirect_uri", CALLBACK_REDIRECT_URI)
            .appendQueryParameter("client_state", clientState)
            .appendQueryParameter("client_code_challenge", codeChallenge)
            .appendQueryParameter("client_code_challenge_method", "S256")
            .build()
    }

    fun launchCustomTab(context: Context, authorizeUri: Uri) {
        val launched = runCatching {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(context, authorizeUri)
        }.isSuccess
        if (!launched) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, authorizeUri))
            }
        }
    }

    fun isOAuthCallbackUri(uri: Uri?): Boolean {
        if (uri == null) return false
        val isCustomScheme = uri.scheme == CALLBACK_SCHEME &&
            uri.host == CALLBACK_HOST &&
            uri.path == CALLBACK_PATH
        val isAppLink = uri.scheme == "https" &&
            uri.host == APP_LINK_CALLBACK_HOST &&
            uri.path == APP_LINK_CALLBACK_PATH
        return isCustomScheme || isAppLink
    }

    suspend fun handleCallbackUri(uri: Uri): Result<AuthResponseDto> {
        if (!isOAuthCallbackUri(uri)) {
            return Result.failure(IllegalArgumentException("Unsupported OAuth callback URI"))
        }
        val returnedState = uri.getQueryParameter("state").orEmpty()
        val matchedState = when (val res = tokenStore.consumePendingOAuthStateIfMatches(returnedState)) {
            AndroidKeystoreTokenStore.OAuthStateMatchResult.MISSING -> {
                val msg = "OAuth-сессия истекла или уже использована. Повторите вход."
                _events.tryEmit(msg)
                _callbackResults.tryEmit(OAuthCallbackEvent.Error(msg))
                return Result.failure(IllegalStateException("Missing or already consumed OAuth state"))
            }
            AndroidKeystoreTokenStore.OAuthStateMatchResult.MISMATCH -> {
                val msg = "Ошибка OAuth: неверный параметр state."
                _events.tryEmit(msg)
                _callbackResults.tryEmit(OAuthCallbackEvent.Error(msg))
                return Result.failure(SecurityException("OAuth state mismatch"))
            }
            is AndroidKeystoreTokenStore.OAuthStateMatchResult.Matched -> res
        }

        val oauthError = uri.getQueryParameter("error")
        if (!oauthError.isNullOrBlank()) {
            val msg = "Вход через OAuth отменён или отклонён ($oauthError)."
            _events.tryEmit(msg)
            _callbackResults.tryEmit(OAuthCallbackEvent.Error(msg))
            return Result.failure(IllegalStateException("OAuth error: $oauthError"))
        }

        val ticket = uri.getQueryParameter("ticket")
        if (ticket.isNullOrBlank()) {
            val msg = "Ошибка OAuth: сервер не вернул одноразовый тикет."
            _events.tryEmit(msg)
            _callbackResults.tryEmit(OAuthCallbackEvent.Error(msg))
            return Result.failure(IllegalArgumentException("Missing OAuth ticket"))
        }

        _isProcessingCallback.value = true
        return try {
            val auth = ticketExchangerWithVerifier(ticket, matchedState.codeVerifier)
            tokenStore.saveTokensAndSession(
                accessToken = auth.accessToken,
                refreshToken = auth.refreshToken,
                userId = auth.userId,
                username = auth.username,
                email = "",
                provider = AuthProvider.fromRaw(auth.provider)
            )
            onTokensSaved()
            _events.tryEmit(signInSuccessMessageRu(auth.provider, auth.username))
            _callbackResults.tryEmit(OAuthCallbackEvent.Success(auth))
            Result.success(auth)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Exception) {
            val msg = "Ошибка OAuth-обмена: ${err.localizedMessage ?: "повторите попытку"}"
            _events.tryEmit(msg)
            _callbackResults.tryEmit(OAuthCallbackEvent.Error(msg))
            Result.failure(err)
        } finally {
            _isProcessingCallback.value = false
        }
    }

    companion object {
        const val CALLBACK_SCHEME = "techenglish"
        const val CALLBACK_HOST = "auth"
        const val CALLBACK_PATH = "/callback"
        const val CALLBACK_REDIRECT_URI = "techenglish://auth/callback"
        const val APP_LINK_CALLBACK_HOST = "techenglish-trwk.onrender.com"
        const val APP_LINK_CALLBACK_PATH = "/auth/callback"

        /** Human brand name for the raw server provider (`GOOGLE` → «Google»), never the enum constant. */
        fun providerBrandName(rawProvider: String): String = when (AuthProvider.fromRaw(rawProvider)) {
            AuthProvider.GOOGLE -> "Google"
            AuthProvider.GITHUB -> "GitHub"
            AuthProvider.EMAIL -> "Email"
            AuthProvider.GUEST -> rawProvider.lowercase().replaceFirstChar { it.uppercase() }.ifBlank { "OAuth" }
        }

        /** «Вход через Google выполнен (@nick)». */
        fun signInSuccessMessageRu(rawProvider: String, username: String): String =
            "Вход через ${providerBrandName(rawProvider)} выполнен (@$username)"
    }
}
