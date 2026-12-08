package com.techenglish.app.network

import com.techenglish.app.core.network.AppVersionMetadataDto
import com.techenglish.app.core.network.AuthResponseDto
import com.techenglish.app.core.network.Sm2ItemPayloadDto
import com.techenglish.app.core.network.SyncBatchBodyDto
import com.techenglish.app.core.network.SyncBatchResponseDto
import com.techenglish.app.core.network.SyncEventBodyDto
import com.techenglish.app.core.network.SyncStateResponseDto
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiContractDtoTest {

    private val strictJson = Json {
        ignoreUnknownKeys = true
        isLenient = false
        encodeDefaults = true
    }

    @Test
    fun `SyncBatchBodyDto and SyncBatchResponseDto round-trip under strict JSON`() {
        val body = SyncBatchBodyDto(
            events = listOf(
                SyncEventBodyDto(
                    eventId = "ev-contract-1",
                    eventType = "FLASHCARD_CORRECT",
                    clientReportedXp = 10,
                    clientTimestampMs = 1_760_000_000_000L,
                    sessionDurationMs = 4200L,
                    isCorrect = true,
                    payloadJson = """{"word_id":1}"""
                )
            ),
            sm2Updates = listOf(
                Sm2ItemPayloadDto(
                    normalizedTerm = "idempotency",
                    repetitions = 3,
                    easeFactor = 2.6f,
                    intervalDays = 10,
                    nextReviewAtMs = 1_760_864_000_000L,
                    clientTimestampMs = 1_760_000_000_000L
                )
            ),
            favoriteTerms = listOf("idempotency"),
            customWords = mapOf("backpressure" to "противодавление"),
            playIntegrityToken = "jws.tok",
            playIntegrityNonce = "nonce-123",
            syncMode = "ranked"
        )

        val encoded = strictJson.encodeToString(body)
        assertTrue(encoded.contains("\"sync_mode\":\"ranked\""))
        assertTrue(encoded.contains("\"session_duration_ms\":4200"))

        val decodedBody = strictJson.decodeFromString<SyncBatchBodyDto>(encoded)
        assertEquals(body, decodedBody)

        val rawServerResponse = """
            {
              "accepted_event_ids": ["ev-contract-1"],
              "duplicate_event_ids": [],
              "rejected_events": [{"event_id": "ev-bad", "reason": "IMPLAUSIBLE_SESSION_SPEED"}],
              "awarded_xp": 10,
              "server_total_xp": 110,
              "tampering_flags": 1,
              "sm2_updated": 1,
              "sm2_conflicts_kept_existing": 0,
              "streak_days": 5
            }
        """.trimIndent()
        val decodedResp = strictJson.decodeFromString<SyncBatchResponseDto>(rawServerResponse)
        assertEquals(listOf("ev-contract-1"), decodedResp.acceptedEventIds)
        assertEquals(10, decodedResp.awardedXp)
        assertEquals(110, decodedResp.serverTotalXp)
        assertEquals(1, decodedResp.rejectedEvents.size)
        assertEquals("IMPLAUSIBLE_SESSION_SPEED", decodedResp.rejectedEvents.first().reason)
    }

    @Test
    fun `AuthResponseDto AppVersionMetadataDto and SyncStateResponseDto parse backend JSON strictly`() {
        val authRaw = """
            {
              "access_token": "acc.jwt.1",
              "refresh_token": "ref.jwt.1",
              "token_type": "bearer",
              "user_id": "u-100",
              "username": "arch_dev",
              "provider": "GITHUB",
              "is_email_verified": true
            }
        """.trimIndent()
        val auth = strictJson.decodeFromString<AuthResponseDto>(authRaw)
        assertEquals("u-100", auth.userId)
        assertEquals("GITHUB", auth.provider)
        assertTrue(auth.isEmailVerified)

        val versionRaw = """
            {
              "latest_version_code": 320,
              "latest_version_name": "3.2.0",
              "min_supported_version_code": 320,
              "force_update": false,
              "apk_url": "https://github.com/tuychievmt/techenglish/releases/download/v3.2.0/app-standalone-release.apk",
              "apk_sha256": "fc6708f32ee6ff84547c82783aeb58291b305c40a0fb1094d8673bdd585b2e5a",
              "changelog_ru": "• Обновление 3.2.0"
            }
        """.trimIndent()
        val version = strictJson.decodeFromString<AppVersionMetadataDto>(versionRaw)
        assertEquals(320, version.latestVersionCode)
        assertEquals("3.2.0", version.latestVersionName)
        assertFalse(version.forceUpdate)
        assertEquals(64, version.apkSha256.length)

        val syncStateRaw = """
            {
              "user_id": "u-100",
              "server_total_xp": 650,
              "rank_title": "Middle Developer",
              "league": "SILVER",
              "sm2_states": [
                {
                  "normalized_term": "idempotency",
                  "repetitions": 4,
                  "ease_factor": 2.65,
                  "interval_days": 15,
                  "next_review_at_ms": 1765000000000,
                  "client_timestamp_ms": 1760000000000,
                  "server_received_ms": 1760000001000
                }
              ],
              "favorite_terms": ["idempotency"],
              "custom_words": {"sharding": "шардирование"}
            }
        """.trimIndent()
        val state = strictJson.decodeFromString<SyncStateResponseDto>(syncStateRaw)
        assertEquals("u-100", state.userId)
        assertEquals(650, state.serverTotalXp)
        assertEquals(1, state.sm2States.size)
        assertEquals(4, state.sm2States.first().repetitions)
        assertEquals("шардирование", state.customWords["sharding"])
    }

    @Test(expected = SerializationException::class)
    fun `strict JSON rejects unquoted lenient JSON payloads`() {
        val malformed = "{latest_version_code: 320, latest_version_name: 3.2.0}"
        strictJson.decodeFromString<AppVersionMetadataDto>(malformed)
    }
}
