package com.example.messenger.web.dto

import java.util.UUID

data class SendMessageToUserRequest(
    val clientMessageId: UUID,
    val recipientId: UUID,
    val senderId: UUID,
    val text: String
    )
