package com.example.messenger.storage.room.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Message(
    @PrimaryKey val clientId: String,
    val chatId: String,
    val isSent: Boolean,
    val senderId: String,
    val serverId: String,
    val text: String
)
