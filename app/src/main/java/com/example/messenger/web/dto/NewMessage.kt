package com.example.messenger.web.dto

import com.google.gson.annotations.SerializedName
import java.util.UUID

data class NewMessage(
    @SerializedName("chatId") val chatId : UUID,
    @SerializedName("id") val id: UUID,
    @SerializedName("senderId") val senderId: UUID,
    @SerializedName("text") val text: String
)
