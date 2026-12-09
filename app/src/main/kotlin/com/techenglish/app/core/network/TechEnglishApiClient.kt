package com.techenglish.app.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.techenglish.app.BuildConfig
import com.techenglish.app.core.security.AndroidKeystoreTokenStore
import com.techenglish.domain.model.AuthProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.plugin
import io.ktor.client.plugins.timeout
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.HttpRequestPipeline
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.prepareGet
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentLength
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.readAvailable
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

class ApiHttpException(val statusCode: Int, val detail: String) : Exception(detail)

/** Render/Neon cold start answers 502/503/504 or times out while the instance boots: safe to retry. */
internal fun isServerWakeRetryable(error: Throwable): Boolean = when (error) {
    is ApiHttpException -> error.statusCode in SERVER_WAKE_RETRY_STATUS_CODES
    is HttpRequestTimeoutException,
    is ConnectTimeoutException,
    is java.net.SocketTimeoutException -> true
    else -> false
}

private val SERVER_WAKE_RETRY_STATUS_CODES = setOf(502, 503, 504)

@Serializable
private data class ApiErrorDetailDto(val detail: String = "")

/**
 * §6.1 — Single Android network stack based on Ktor Client (HTTP + WebSockets) + Kotlinx Serialization (no Retrofit).
 */
@Singleton
class TechEnglishApiClient internal constructor(
    private val context: Context,
    private val tokenStore: AndroidKeystoreTokenStore,
    private val engineOverride: HttpClientEngine? = null
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        tokenStore: AndroidKeystoreTokenStore
    ) : this(context = context, tokenStore = tokenStore, engineOverride = null)

    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        isLenient = false
        encodeDefaults = true
    }

    private fun isPublicAuthEndpoint(path: String): Boolean {
        return path.startsWith("/v1/auth/login") ||
            path.startsWith("/v1/auth/register") ||
            path.startsWith("/v1/auth/refresh") ||
            path.startsWith("/v1/auth/oauth") ||
            path.startsWith("/v1/auth/verify-email") ||
            path.startsWith("/v1/auth/password-reset") ||
            path.startsWith("/v1/legal/") ||
            path.startsWith("/v1/ota/") ||
            path == "/v1/app/version" ||
            path == "/v1/peer-review/daily-case" ||
            path == "/health"
    }

    private val authCacheLock = Any()

    @Volatile
    private var cachedAccessTokenSnapshot: String? = null

    private val _isWakingServer = MutableStateFlow(false)

    /** True while a request is waiting for a cold Render + Neon backend before an automatic retry. */
    val isWakingServer: StateFlow<Boolean> = _isWakingServer.asStateFlow()

    /** Pause between cold-start retries; tests shorten it. */
    @Volatile
    internal var serverWakeRetryDelayMs: Long = SERVER_WAKE_RETRY_DELAY_MS

    @Volatile
    private var lastWarmUpStartedAtMs: Long = 0L

    private suspend fun HttpResponse.requireSuccess(): HttpResponse {
        if (status.isSuccess()) return this
        val rawBody = runCatching { bodyAsText() }.getOrDefault("")
        if (status.value in SERVER_WAKE_RETRY_STATUS_CODES && !rawBody.trimStart().startsWith("{")) {
            // Render's edge returns an HTML page here: never show raw HTML to the user.
            throw ApiHttpException(status.value, "Сервер временно недоступен (HTTP ${status.value}). Повторите попытку через минуту.")
        }
        val parsedDetail = runCatching {
            if (rawBody.trimStart().startsWith("{")) {
                jsonConfig.decodeFromString<ApiErrorDetailDto>(rawBody).detail.trim()
            } else {
                ""
            }
        }.getOrDefault("")
        val message = parsedDetail.ifBlank {
            rawBody.trim().take(200).ifBlank { "HTTP ${status.value}: ${status.description}" }
        }
        throw ApiHttpException(status.value, message)
    }

    private suspend fun resolveBaseUrl(): String =
        tokenStore.getApiBaseUrl().ifBlank { DEFAULT_BASE_URL }.trimEnd('/')

    private val httpClient: HttpClient by lazy {
        val engine = engineOverride ?: OkHttp.create {
            config {
                connectTimeout(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                readTimeout(READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                writeTimeout(WRITE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                callTimeout(CALL_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                pingInterval(20, TimeUnit.SECONDS)
            }
        }
        val client = HttpClient(engine) {
            install(HttpTimeout) {
                connectTimeoutMillis = CONNECT_TIMEOUT_MS
                requestTimeoutMillis = REQUEST_TIMEOUT_MS
                socketTimeoutMillis = SOCKET_TIMEOUT_MS
            }
            install(ContentNegotiation) {
                json(jsonConfig)
            }
            install(WebSockets) {
                pingInterval = 20_000L
            }
            install(Auth) {
                bearer {
                    loadTokens {
                        val access = tokenStore.getAccessToken()
                        val refresh = tokenStore.getRefreshToken()
                        synchronized(authCacheLock) {
                            cachedAccessTokenSnapshot = access
                        }
                        if (!access.isNullOrBlank()) {
                            BearerTokens(accessToken = access, refreshToken = refresh.orEmpty())
                        } else {
                            null
                        }
                    }
                    refreshTokens {
                        val refresh = tokenStore.getRefreshToken()?.takeIf { it.isNotBlank() }
                            ?: oldTokens?.refreshToken?.takeIf { it.isNotBlank() }
                            ?: return@refreshTokens null
                        val base = resolveBaseUrl()
                        val resp = try {
                            client.post("$base/v1/auth/refresh") {
                                markAsRefreshTokenRequest()
                                contentType(ContentType.Application.Json)
                                setBody(RefreshTokenBodyDto(refreshToken = refresh))
                            }
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Exception) {
                            return@refreshTokens null
                        }

                        if (!resp.status.isSuccess()) {
                            if (resp.status == HttpStatusCode.Unauthorized || resp.status == HttpStatusCode.Forbidden) {
                                tokenStore.clearSession()
                                synchronized(authCacheLock) {
                                    cachedAccessTokenSnapshot = null
                                    clearAuthCache(client)
                                }
                            }
                            return@refreshTokens null
                        }
                        val refreshed = try {
                            resp.body<AuthResponseDto>()
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Exception) {
                            return@refreshTokens null
                        }
                        val updated = tokenStore.updateTokens(
                            accessToken = refreshed.accessToken,
                            refreshToken = refreshed.refreshToken
                        )
                        if (!updated) {
                            synchronized(authCacheLock) {
                                cachedAccessTokenSnapshot = null
                                clearAuthCache(client)
                            }
                            return@refreshTokens null
                        }
                        synchronized(authCacheLock) {
                            cachedAccessTokenSnapshot = refreshed.accessToken
                        }
                        BearerTokens(
                            accessToken = refreshed.accessToken,
                            refreshToken = refreshed.refreshToken
                        )
                    }
                    sendWithoutRequest { request ->
                        val path = request.url.encodedPath
                        path.startsWith("/v1/") && !isPublicAuthEndpoint(path)
                    }
                }
            }
        }
        // Keep Ktor BearerAuthProvider synchronized with AndroidKeystoreTokenStore whenever tokens change
        // (e.g., immediately after /v1/auth/login, account switch, or logout).
        client.requestPipeline.intercept(HttpRequestPipeline.Before) {
            val path = context.url.encodedPath
            if (path.startsWith("/v1/") && !isPublicAuthEndpoint(path)) {
                val latestAccess = tokenStore.getAccessToken()
                synchronized(authCacheLock) {
                    if (latestAccess != cachedAccessTokenSnapshot) {
                        cachedAccessTokenSnapshot = latestAccess
                        clearAuthCache(client)
                    }
                }
            }
        }
        client
    }

    private fun clearAuthCache(client: HttpClient) {
        runCatching {
            client.plugin(Auth).providers
                .filterIsInstance<BearerAuthProvider>()
                .forEach { it.clearToken() }
        }
    }

    fun clearAuthCache() {
        synchronized(authCacheLock) {
            cachedAccessTokenSnapshot = null
            clearAuthCache(httpClient)
        }
    }

    fun isNetworkAvailable(): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)

    suspend fun register(body: RegisterBodyDto): AuthResponseDto {
        val base = resolveBaseUrl()
        val response: AuthResponseDto = httpClient.post("$base/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.requireSuccess().body()
        tokenStore.saveTokensAndSession(
            accessToken = response.accessToken,
            refreshToken = response.refreshToken,
            userId = response.userId,
            username = response.username,
            email = body.email.trim(),
            provider = AuthProvider.fromRaw(response.provider)
        )
        synchronized(authCacheLock) {
            cachedAccessTokenSnapshot = response.accessToken
            clearAuthCache(httpClient)
        }
        return response
    }

    suspend fun login(body: LoginBodyDto): AuthResponseDto {
        val base = resolveBaseUrl()
        val response: AuthResponseDto = httpClient.post("$base/v1/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.requireSuccess().body()
        tokenStore.saveTokensAndSession(
            accessToken = response.accessToken,
            refreshToken = response.refreshToken,
            userId = response.userId,
            username = response.username,
            email = body.email.trim(),
            provider = AuthProvider.fromRaw(response.provider)
        )
        synchronized(authCacheLock) {
            cachedAccessTokenSnapshot = response.accessToken
            clearAuthCache(httpClient)
        }
        return response
    }

    suspend fun exchangeOAuthTicket(ticket: String, codeVerifier: String? = null): AuthResponseDto {
        val base = resolveBaseUrl()
        // A 502/503/504 or timeout means the cold backend never processed the ticket, so it is still unused.
        val response: AuthResponseDto = withServerWakeRetry {
            httpClient.post("$base/v1/auth/oauth/ticket/exchange") {
                contentType(ContentType.Application.Json)
                setBody(OAuthTicketExchangeBodyDto(ticket = ticket, codeVerifier = codeVerifier))
            }.requireSuccess().body()
        }
        synchronized(authCacheLock) {
            clearAuthCache(httpClient)
        }
        return response
    }

    suspend fun logout(refreshToken: String? = null, allSessions: Boolean = false): Boolean {
        val base = resolveBaseUrl()
        val access = tokenStore.getAccessToken() ?: return false
        if (access.isBlank()) return false
        return runCatching {
            httpClient.post("$base/v1/auth/logout") {
                contentType(ContentType.Application.Json)
                setBody(LogoutBodyDto(refreshToken = refreshToken, allSessions = allSessions))
            }.status.isSuccess()
        }.getOrDefault(false).also {
            clearAuthCache()
        }
    }

    suspend fun fetchIntegrityNonce(): IntegrityNonceResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/integrity/nonce").requireSuccess().body()
    }

    suspend fun syncEvents(batch: SyncBatchBodyDto): SyncBatchResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/sync/events") {
            contentType(ContentType.Application.Json)
            setBody(batch)
        }.requireSuccess().body()
    }

    suspend fun fetchSyncState(): SyncStateResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/sync/state").requireSuccess().body()
    }

    suspend fun linkGuestProgress(batch: SyncBatchBodyDto): SyncBatchResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/auth/guest/link") {
            contentType(ContentType.Application.Json)
            setBody(batch)
        }.requireSuccess().body()
    }

    suspend fun deleteAccount() {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        httpClient.delete("$base/v1/account").requireSuccess()
    }

    suspend fun fetchLeaderboard(tabApiKey: String): LeaderboardResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/leaderboards/$tabApiKey").requireSuccess().body()
    }

    suspend fun fetchFriends(): FriendsListResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/friends").requireSuccess().body()
    }

    suspend fun addFriend(username: String) {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        httpClient.post("$base/v1/friends/add") {
            contentType(ContentType.Application.Json)
            setBody(AddFriendBodyDto(username))
        }.requireSuccess()
    }

    suspend fun pingFriend(friendId: String) {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        httpClient.post("$base/v1/friends/$friendId/ping").requireSuccess()
    }

    suspend fun registerPushDeviceToken(deviceToken: String, platform: String = "ANDROID"): Boolean {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: return false
        val response = httpClient.post("$base/v1/notifications/device-token") {
            contentType(ContentType.Application.Json)
            setBody(RegisterDeviceTokenBodyDto(token = deviceToken, platform = platform))
        }
        return response.status.isSuccess()
    }

    suspend fun unregisterPushDeviceToken(deviceToken: String? = null): Boolean {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: return false
        val response = httpClient.delete("$base/v1/notifications/device-token") {
            contentType(ContentType.Application.Json)
            setBody(UnregisterDeviceTokenBodyDto(token = deviceToken))
        }
        return response.status.isSuccess()
    }

    suspend fun fetchActivityFeed(): FeedResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/friends/feed").requireSuccess().body()
    }

    suspend fun reactToFeedEvent(eventId: String): FeedReactResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/friends/feed/$eventId/react").requireSuccess().body()
    }

    suspend fun fetchMyProfile(): ProfileResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/profile/me").requireSuccess().body()
    }

    suspend fun updateMyProfile(body: ProfileUpdateBodyDto): ProfileResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.patch("$base/v1/profile/me") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.requireSuccess().body()
    }

    suspend fun reportUser(targetId: String, reason: String) {
        reportContent(targetType = "PROFILE", targetId = targetId, reason = reason)
    }

    suspend fun reportContent(targetType: String, targetId: String, reason: String) {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        httpClient.post("$base/v1/moderation/report") {
            contentType(ContentType.Application.Json)
            setBody(ModerationReportBodyDto(targetType = targetType, targetId = targetId, reason = reason))
        }.requireSuccess()
    }

    suspend fun blockUser(targetUserId: String) {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        httpClient.post("$base/v1/moderation/block/$targetUserId").requireSuccess()
    }

    // Stage 4A — Comments & Mnemonics (ФТ-13.1)

    suspend fun fetchComments(targetType: String, targetId: Int, sort: String = "top"): CommentsListResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/comments/$targetType/$targetId?sort=$sort").requireSuccess().body()
    }

    suspend fun postComment(targetType: String, targetId: Int, bodyText: String): CommentItemDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/comments") {
            contentType(ContentType.Application.Json)
            setBody(CreateCommentBodyDto(targetType = targetType, targetId = targetId, body = bodyText))
        }.requireSuccess().body()
    }

    suspend fun voteComment(commentId: String, vote: Int) {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        httpClient.post("$base/v1/comments/$commentId/vote") {
            contentType(ContentType.Application.Json)
            setBody(VoteCommentBodyDto(vote = vote))
        }.requireSuccess()
    }

    // Stage 4A — Community Decks (ФТ-13.2)

    suspend fun fetchCommunityDecks(): CommunityDecksListResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/decks").requireSuccess().body()
    }

    suspend fun publishCommunityDeck(body: PublishDeckBodyDto): CommunityDeckSummaryDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/decks") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.requireSuccess().body()
    }

    suspend fun downloadCommunityDeck(deckId: String): DownloadDeckResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/decks/$deckId/download").requireSuccess().body()
    }

    suspend fun rateCommunityDeck(deckId: String, stars: Int): RateDeckResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/decks/$deckId/rate") {
            contentType(ContentType.Application.Json)
            setBody(RateDeckBodyDto(stars = stars))
        }.requireSuccess().body()
    }

    // Stage 4B — AI Mentor Server Proxy (ФТ-8.1–8.3 — zero client API keys)

    suspend fun fetchAiQuota(): AiQuotaResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/ai/quota").requireSuccess().body()
    }

    suspend fun submitAiInterview(body: AiInterviewRequestDto): AiInterviewResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/ai/interview") {
            configureAiRequestTimeouts(this)
            contentType(ContentType.Application.Json)
            setBody(body)
        }.requireSuccess().body()
    }

    suspend fun submitAiCodeReview(body: AiCodeReviewRequestDto): AiCodeReviewResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/ai/code-review") {
            configureAiRequestTimeouts(this)
            contentType(ContentType.Application.Json)
            setBody(body)
        }.requireSuccess().body()
    }

    /** 4.0.0: short AI explanation of a lesson mistake (shares the AI rate limits and daily quota). */
    suspend fun explainMistake(body: ExplainMistakeRequestDto): ExplainMistakeResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/ai/explain-mistake") {
            configureAiRequestTimeouts(this)
            contentType(ContentType.Application.Json)
            setBody(body)
        }.requireSuccess().body()
    }

    // Stage 4B — Squads (ФТ-14.4)

    suspend fun fetchMySquad(): MySquadResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/squads/my").requireSuccess().body()
    }

    suspend fun createSquad(name: String, weeklyGoalXp: Int): SquadDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/squads") {
            contentType(ContentType.Application.Json)
            setBody(CreateSquadBodyDto(name = name, weeklyGoalXp = weeklyGoalXp))
        }.requireSuccess().body()
    }

    suspend fun joinSquad(inviteCode: String): SquadDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/squads/join") {
            contentType(ContentType.Application.Json)
            setBody(JoinSquadBodyDto(inviteCode = inviteCode))
        }.requireSuccess().body()
    }

    suspend fun leaveSquad() {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        httpClient.post("$base/v1/squads/leave").requireSuccess()
    }

    // Stage 4B — Dictionary Crowdsourcing PRs (ФТ-14.3)

    suspend fun fetchCrowdsourceEligibility(): CrowdsourceEligibilityResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/crowdsource/eligibility").requireSuccess().body()
    }

    suspend fun fetchDictionaryPrs(): DictionaryPrListResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/crowdsource/prs").requireSuccess().body()
    }

    suspend fun submitDictionaryPr(body: SubmitDictionaryPrBodyDto) {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        httpClient.post("$base/v1/crowdsource/prs") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.requireSuccess()
    }

    suspend fun voteDictionaryPr(prId: String, vote: Int) {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        httpClient.post("$base/v1/crowdsource/prs/$prId/vote") {
            contentType(ContentType.Application.Json)
            setBody(VoteCommentBodyDto(vote = vote))
        }.requireSuccess()
    }

    // Stage 4C — Thematic Rooms REST + Ktor WebSockets (ФТ-13.3)

    suspend fun fetchRoomMessages(roomSlug: String): RoomMessagesListResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/rooms/$roomSlug/messages").requireSuccess().body()
    }

    suspend fun postRoomMessage(roomSlug: String, bodyText: String): RoomMessageDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/rooms/$roomSlug/messages") {
            contentType(ContentType.Application.Json)
            setBody(PostRoomMessageBodyDto(body = bodyText))
        }.requireSuccess().body()
    }

    suspend fun requestWsTicket(scope: String = "rooms"): WsTicketResponseDto {
        val cleanScope = scope.trim()
        require(cleanScope.isNotEmpty() && cleanScope != "ws") {
            "Explicit WebSocket ticket scope ('rooms' or 'pvp') is required"
        }
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/ws/ticket?scope=$cleanScope").requireSuccess().body()
    }

    /** Backend may spend 45 s on the primary Gemini model plus a fallback-model retry. */
    internal fun configureAiRequestTimeouts(builder: HttpRequestBuilder) {
        builder.timeout {
            requestTimeoutMillis = AI_REQUEST_TIMEOUT_MS
            socketTimeoutMillis = AI_REQUEST_TIMEOUT_MS
        }
    }

    internal fun configureWebSocketRequestTimeouts(builder: HttpRequestBuilder) {
        builder.timeout {
            connectTimeoutMillis = CONNECT_TIMEOUT_MS
            requestTimeoutMillis = HttpTimeout.INFINITE_TIMEOUT_MS
            socketTimeoutMillis = HttpTimeout.INFINITE_TIMEOUT_MS
        }
    }

    internal fun buildRoomWsUrl(baseUrl: String, roomSlug: String, ticket: String): String {
        val wsBase = baseUrl.trimEnd('/')
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
        return "$wsBase/ws/rooms/$roomSlug?ticket=$ticket"
    }

    suspend fun observeRoomWebSocket(
        roomSlug: String,
        onMessage: suspend (RoomMessageDto) -> Unit,
        onStatusChanged: (WsConnectionState) -> Unit = {}
    ) {
        val base = resolveBaseUrl()
        if (tokenStore.getAccessToken().isNullOrBlank()) {
            onStatusChanged(WsConnectionState.DISCONNECTED)
            return
        }
        onStatusChanged(WsConnectionState.CONNECTING)
        try {
            val ticketDto = requestWsTicket(scope = "rooms")
            val wsUrl = buildRoomWsUrl(base, roomSlug, ticketDto.ticket)
            httpClient.webSocket(
                urlString = wsUrl,
                request = { configureWebSocketRequestTimeouts(this) }
            ) {
                onStatusChanged(WsConnectionState.CONNECTED)
                for (frame in incoming) {
                    if (frame is Frame.Text) {
                        val dto = runCatching {
                            jsonConfig.decodeFromString<RoomMessageDto>(frame.readText())
                        }.getOrNull()
                        if (dto != null && dto.id.isNotBlank()) onMessage(dto)
                    }
                }
            }
            onStatusChanged(WsConnectionState.DISCONNECTED)
        } catch (ce: CancellationException) {
            onStatusChanged(WsConnectionState.DISCONNECTED)
            throw ce
        } catch (exc: Exception) {
            onStatusChanged(WsConnectionState.ERROR)
            throw exc
        }
    }

    internal fun buildPvpWsUrl(baseUrl: String, matchId: String, ticket: String): String {
        val wsBase = baseUrl.trimEnd('/')
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
        return "$wsBase/ws/pvp/$matchId?ticket=$ticket"
    }

    suspend fun connectPvpWebSocket(
        matchId: String,
        outgoingFrames: ReceiveChannel<String>,
        onEvent: suspend (PvpWsEventDto) -> Unit,
        onStatusChanged: (WsConnectionState) -> Unit = {}
    ) {
        val base = resolveBaseUrl()
        if (tokenStore.getAccessToken().isNullOrBlank()) {
            onStatusChanged(WsConnectionState.DISCONNECTED)
            return
        }
        onStatusChanged(WsConnectionState.CONNECTING)
        try {
            val ticketDto = requestWsTicket(scope = "pvp")
            val wsUrl = buildPvpWsUrl(base, matchId, ticketDto.ticket)
            httpClient.webSocket(
                urlString = wsUrl,
                request = { configureWebSocketRequestTimeouts(this) }
            ) {
                onStatusChanged(WsConnectionState.CONNECTED)
                coroutineScope {
                    val senderJob = launch {
                        for (payload in outgoingFrames) {
                            send(Frame.Text(payload))
                        }
                    }
                    try {
                        for (frame in incoming) {
                            if (frame is Frame.Text) {
                                val evt = runCatching {
                                    jsonConfig.decodeFromString<PvpWsEventDto>(frame.readText())
                                }.getOrNull()
                                if (evt != null && evt.type.isNotBlank()) onEvent(evt)
                            }
                        }
                    } finally {
                        senderJob.cancel()
                    }
                }
            }
            onStatusChanged(WsConnectionState.DISCONNECTED)
        } catch (ce: CancellationException) {
            onStatusChanged(WsConnectionState.DISCONNECTED)
            throw ce
        } catch (exc: Exception) {
            onStatusChanged(WsConnectionState.ERROR)
            throw exc
        }
    }

    // Stage 4C — PvP 1v1 Duels (ФТ-14.1)

    suspend fun matchmakePvp(forceTrainingFallback: Boolean = false): PvpMatchmakeResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/pvp/matchmake") {
            contentType(ContentType.Application.Json)
            setBody(PvpMatchmakeBodyDto(forceTrainingFallback = forceTrainingFallback))
        }.requireSuccess().body()
    }

    suspend fun submitPvpAnswers(matchId: String, answers: List<Int>): PvpSubmitResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.post("$base/v1/pvp/$matchId/submit") {
            contentType(ContentType.Application.Json)
            setBody(PvpSubmitBodyDto(answers = answers))
        }.requireSuccess().body()
    }

    suspend fun disconnectPvp(matchId: String, reason: String = "network_drop") {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: return
        try {
            httpClient.post("$base/v1/pvp/$matchId/disconnect") {
                contentType(ContentType.Application.Json)
                setBody(PvpDisconnectBodyDto(reason = reason))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
        }
    }

    // Stage 4C — Peer Review Arena (ФТ-14.2 & Errata E5)

    suspend fun fetchDailyPeerCase(): PeerReviewCaseDto {
        val base = resolveBaseUrl()
        return httpClient.get("$base/v1/peer-review/daily-case").requireSuccess().body()
    }

    suspend fun fetchPeerSubmissions(): PeerReviewSubmissionsResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/peer-review/submissions").requireSuccess().body()
    }

    suspend fun submitPeerReview(body: PeerReviewSubmitBodyDto) {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        httpClient.post("$base/v1/peer-review/submissions") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.requireSuccess()
    }

    suspend fun postPeerFeedback(submissionId: String, ratingStars: Int, commentText: String) {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        httpClient.post("$base/v1/peer-review/submissions/$submissionId/feedback") {
            contentType(ContentType.Application.Json)
            setBody(PeerReviewFeedbackBodyDto(ratingStars = ratingStars, commentText = commentText))
        }.requireSuccess()
    }

    suspend fun fetchPeerReviewVoiceUrl(submissionId: String): PeerReviewVoiceUrlResponseDto {
        val base = resolveBaseUrl()
        tokenStore.getAccessToken() ?: error("Not authenticated")
        return httpClient.get("$base/v1/peer-review/submissions/$submissionId/voice-url").requireSuccess().body()
    }

    suspend fun fetchOtaManifest(): OtaManifestResponseDto {
        val base = resolveBaseUrl()
        return httpClient.get("$base/v1/ota/manifest").requireSuccess().body()
    }

    suspend fun fetchOtaPack(packId: String): OtaPackDownloadDto {
        val base = resolveBaseUrl()
        return httpClient.get("$base/v1/ota/packs/$packId").requireSuccess().body()
    }

    suspend fun fetchExternalOtaPayload(downloadUrl: String): String {
        return httpClient.get(downloadUrl).requireSuccess().body()
    }

    suspend fun fetchAppVersionFromBackend(): AppVersionMetadataDto {
        return fetchAppVersionFromUrl(resolveBaseUrl())
    }

    suspend fun fetchAppVersionFromUrl(baseUrl: String): AppVersionMetadataDto {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val raw = httpClient.get("$cleanBase/v1/app/version") {
            timeout {
                connectTimeoutMillis = 6_000L
                requestTimeoutMillis = 8_000L
                socketTimeoutMillis = 8_000L
            }
        }.requireSuccess().bodyAsText()
        return jsonConfig.decodeFromString<AppVersionMetadataDto>(raw)
    }

    suspend fun fetchAppVersionFromFallback(
        fallbackUrl: String = BuildConfig.OTA_MANIFEST_FALLBACK_URL
    ): AppVersionMetadataDto {
        val raw = httpClient.get(fallbackUrl) {
            timeout {
                connectTimeoutMillis = 8_000L
                requestTimeoutMillis = 10_000L
                socketTimeoutMillis = 10_000L
            }
        }.requireSuccess().bodyAsText()
        return jsonConfig.decodeFromString<AppVersionMetadataDto>(raw)
    }

    suspend fun downloadApkToFile(
        apkUrl: String,
        targetFile: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ) {
        withContext(Dispatchers.IO) {
            targetFile.parentFile?.mkdirs()
            httpClient.prepareGet(apkUrl) {
                timeout {
                    connectTimeoutMillis = 20_000L
                    requestTimeoutMillis = 600_000L
                    socketTimeoutMillis = 120_000L
                }
            }.execute { response ->
                response.requireSuccess()
                val totalBytes = response.contentLength() ?: -1L
                val channel = response.bodyAsChannel()
                FileOutputStream(targetFile).use { fos ->
                    val buffer = ByteArray(32 * 1024)
                    var downloaded = 0L
                    onProgress(0L, totalBytes)
                    while (!channel.isClosedForRead) {
                        val read = channel.readAvailable(buffer, 0, buffer.size)
                        if (read < 0) break
                        if (read > 0) {
                            fos.write(buffer, 0, read)
                            downloaded += read
                            onProgress(downloaded, totalBytes)
                        }
                    }
                    fos.fd.sync()
                }
            }
        }
    }

    suspend fun warmupHealth(): Boolean = runCatching {
        val base = resolveBaseUrl()
        httpClient.get("$base/health").status.isSuccess()
    }.getOrDefault(false)

    /**
     * Silent `GET /health` so Render and Neon start booting while the user is still in the OAuth browser.
     * Never throws and never reports errors; repeated calls within [WARM_UP_DEDUP_WINDOW_MS] are skipped.
     */
    suspend fun warmUpServerSilently() {
        val now = System.currentTimeMillis()
        synchronized(authCacheLock) {
            if (now - lastWarmUpStartedAtMs < WARM_UP_DEDUP_WINDOW_MS) return
            lastWarmUpStartedAtMs = now
        }
        if (!isNetworkAvailable()) return
        try {
            warmupHealth()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            // Warm-up is best effort.
        }
    }

    /**
     * Runs [block], retrying up to [MAX_SERVER_WAKE_RETRIES] times after [serverWakeRetryDelayMs]
     * when the backend is still waking up (HTTP 502/503/504 or a timeout). [isWakingServer] is true meanwhile.
     */
    internal suspend fun <T> withServerWakeRetry(block: suspend () -> T): T {
        var retries = 0
        try {
            while (true) {
                try {
                    return block()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (error: Exception) {
                    if (retries >= MAX_SERVER_WAKE_RETRIES || !isServerWakeRetryable(error)) throw error
                    retries++
                    _isWakingServer.value = true
                    delay(serverWakeRetryDelayMs)
                }
            }
        } finally {
            if (retries > 0) _isWakingServer.value = false
        }
    }

    companion object {
        val DEFAULT_BASE_URL: String = BuildConfig.API_BASE_URL
        const val CONNECT_TIMEOUT_MS = 30_000L
        const val READ_TIMEOUT_MS = 60_000L
        const val WRITE_TIMEOUT_MS = 60_000L
        const val CALL_TIMEOUT_MS = 60_000L
        const val REQUEST_TIMEOUT_MS = CALL_TIMEOUT_MS
        const val SOCKET_TIMEOUT_MS = READ_TIMEOUT_MS
        const val AI_REQUEST_TIMEOUT_MS = 90_000L
        const val MAX_SERVER_WAKE_RETRIES = 2
        const val SERVER_WAKE_RETRY_DELAY_MS = 3_500L
        const val WARM_UP_DEDUP_WINDOW_MS = 60_000L
        const val SERVER_WAKING_MESSAGE_RU = "Пробуждаем сервер…"
    }
}
