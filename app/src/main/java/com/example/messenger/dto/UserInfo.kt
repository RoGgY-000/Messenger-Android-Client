package com.example.messenger.dto

import java.util.UUID

data class UserInfo(
    val id: UUID,
    val username: String,
    val name: String
)
