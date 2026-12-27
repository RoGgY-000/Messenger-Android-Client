package com.example.messenger.storage.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.messenger.storage.room.entities.PrivateChat
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChatsIgnore(chats: List<PrivateChat>)

    @Query(
        """
        UPDATE PrivateChat 
        SET lastMessageText = :lastMessage, 
            lastMessageClientId = :lastMessageId
        WHERE chatId = :chatId
    """
    )
    suspend fun updateChatPreview(
        chatId: String,
        lastMessage: String,
        lastMessageId: String
    ): Int

    @Query("SELECT lastMessageClientId FROM PRIVATECHAT WHERE chatId = :chatId")
    suspend fun lastMessageId(chatId: String): String

    @Query("SELECT EXISTS (SELECT 1 FROM PrivateChat WHERE chatId = :chatId)")
    suspend fun isChatExists(chatId: String): Boolean

    @Query("SELECT EXISTS (SELECT 1 FROM PrivateChat WHERE chatId = :chatId AND lastMessageClientId = :newLastMessageId)")
    suspend fun isLastMessageEqual(chatId: String, newLastMessageId: String): Boolean

    @Query("SELECT * FROM PrivateChat WHERE userId = :userId")
    fun getPrivateChatByUserId(userId: String): Flow<PrivateChat?>

    @Query("SELECT chatId FROM PrivateChat WHERE userId = :userId")
    suspend fun getChatIdByUserId(userId: String): String?

    @Query("SELECT * FROM PrivateChat")
    fun getAllChatsFlow(): Flow<List<PrivateChat>>
}
