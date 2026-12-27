package com.example.messenger.storage.room.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class PrivateChat(
    @PrimaryKey val userId: String,
    val chatId: String,
    val lastMessageText: String,
    val lastMessageClientId: String,
    val name: String
)
