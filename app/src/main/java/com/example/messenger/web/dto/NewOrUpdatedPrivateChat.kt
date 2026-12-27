package com.example.messenger.web.dto

import com.example.messenger.dto.UserInfo
import java.util.UUID

data class NewOrUpdatedPrivateChat(
    val chatId: UUID,
    val user: UserInfo,
    val newMessages: Array<NewMessage>
)