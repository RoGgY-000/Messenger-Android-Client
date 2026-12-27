package com.example.messenger.web.dto

import com.google.gson.annotations.SerializedName
import java.time.LocalDateTime
import java.util.UUID

data class AuthResponse(
    @SerializedName("userId") val userId: UUID,
    @SerializedName("accessToken") val accessToken: String,
    @SerializedName("refreshToken") val refreshToken: String,
    @SerializedName("expiresAt") val expiresAt: String,
    @SerializedName("username") val username: String,
    @SerializedName("name") val name: String
)
