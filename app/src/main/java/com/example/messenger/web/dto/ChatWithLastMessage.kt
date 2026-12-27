package com.example.messenger.web.dto

import java.util.UUID

data class ChatWithLastMessage(
    val chatId: UUID,
    val lastMessageId: UUID
)
