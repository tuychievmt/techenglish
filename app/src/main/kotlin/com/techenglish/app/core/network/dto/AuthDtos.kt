package com.techenglish.app.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RegisterBodyDto(
    val email: String,
    val password: String,
    val username: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("age_confirmed_16_plus") val ageConfirmed16Plus: Boolean = true
)

@Serializable
data class LoginBodyDto(
    val email: String,
    val password: String
)

@Serializable
data class RegisterDeviceTokenBodyDto(
    val token: String,
    val platform: String = "ANDROID"
)

@Serializable
data class UnregisterDeviceTokenBodyDto(
    val token: String? = null
)

@Serializable
data class OAuthTicketExchangeBodyDto(
    val ticket: String,
    @SerialName("code_verifier") val codeVerifier: String? = null
)

@Serializable
data class AuthResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("user_id") val userId: String,
    val username: String,
    val provider: String = "EMAIL",
    @SerialName("is_email_verified") val isEmailVerified: Boolean = false
)

@Serializable
data class RefreshTokenBodyDto(
    @SerialName("refresh_token") val refreshToken: String
)

@Serializable
data class LogoutBodyDto(
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("all_sessions") val allSessions: Boolean = false
)
