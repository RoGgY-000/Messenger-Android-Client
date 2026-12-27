package com.example.messenger.dto

import java.util.UUID

data class MessageInfo(
    val clientMessageId: UUID,
    val chatId: UUID?,
    val isSent: Boolean,
    val isSentByMe: Boolean,
    val messageId: UUID,
    val senderName: String,
    val text: String,
)
