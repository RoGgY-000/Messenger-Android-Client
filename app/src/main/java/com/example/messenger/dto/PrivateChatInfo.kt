package com.example.messenger.dto

import java.util.UUID

data class PrivateChatInfo(
    val chatId : UUID?,
    val name: String,
    val lastMessageText: String,
    val lastMessageSenderName: String,
    val userId: UUID
    )