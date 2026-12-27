package com.example.messenger.storage.room

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.messenger.storage.room.dao.ChatDao
import com.example.messenger.storage.room.dao.MessageDao
import com.example.messenger.storage.room.entities.Message
import com.example.messenger.storage.room.entities.PrivateChat

@Database(entities = [Message::class, PrivateChat::class], version = 2)
abstract class AppDatabase : RoomDatabase() {

    abstract fun messageDao() : MessageDao
    abstract fun chatDao() : ChatDao
}