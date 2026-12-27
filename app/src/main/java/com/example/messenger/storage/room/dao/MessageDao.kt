package com.example.messenger.storage.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.messenger.storage.room.entities.Message
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessages(messages: List<Message>)

    @Query("UPDATE Message SET serverId = :serverId, chatId = :chatId, isSent = 1 WHERE clientId = :clientId")
    suspend fun updateMessageOnSent(
        clientId: String,
        serverId: String,
        chatId: String
    )

    @Query("SELECT senderId FROM Message WHERE serverId = :messageId OR clientId = :messageId LIMIT 1")
    suspend fun getSenderId(messageId: String): String?

    @Query("SELECT EXISTS (SELECT 1 FROM Message WHERE serverId = :serverId)")
    suspend fun isMessageExistsByServerId(serverId: String): Boolean

    @Query("SELECT text FROM Message WHERE clientId = :clientId LIMIT 1")
    suspend fun getMessageTextByClientId(clientId: String): String?

    @Query("SELECT * FROM Message WHERE chatId = :chatId ORDER BY serverId")
    fun getMessagesFlowForChat(chatId: String): Flow<List<Message>>
}
