package com.example.messenger.web.dto

import com.google.gson.annotations.SerializedName
import java.util.UUID

data class SendMessageResponse(
    @SerializedName("chatId") val chatId: UUID,
    @SerializedName("clientMessageId") val clientMessageId: UUID,
    @SerializedName("messageId") val messageId: UUID,
    @SerializedName("isSuccess") val isSuccess: Boolean
)
