package com.example.messenger.storage

import android.content.Context
import com.example.messenger.dto.PrivateChatInfo
import com.example.messenger.dto.MessageInfo
import com.example.messenger.dto.UserInfo
import com.example.messenger.storage.room.DatabaseProvider
import com.example.messenger.storage.room.entities.Message
import com.example.messenger.storage.room.entities.PrivateChat
import com.example.messenger.web.api.SignalRService
import com.example.messenger.web.dto.ChatWithLastMessage
import com.example.messenger.web.dto.NewOrUpdatedPrivateChat
import com.example.messenger.web.dto.SendMessageResponse
import com.example.messenger.web.dto.NewMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.logging.Level
import java.util.logging.Logger

object ChatManager {

    var currentPrivateChatUser: UserInfo? = null

    suspend fun addMessageToPrivateChat(
        context: Context,
        clientMessageId: UUID,
        text: String,
        userId: UUID
    ) {
        withContext(Dispatchers.IO) {
            val db = DatabaseProvider.getDatabase(context)
            val chatId = db.chatDao().getChatIdByUserId(userId.toString()) ?: ""
            val message = Message(
                clientId = clientMessageId.toString(),
                chatId = chatId,
                isSent = false,
                senderId = AuthManager.getUserId(context).toString(),
                serverId = "",
                text = text
            )
            Logger.getGlobal().log(Level.INFO, "1")
            db.messageDao().insertMessages(listOf(message))
        }
    }

    suspend fun saveMessage(
        context: Context,
        newMessage: SendMessageResponse
    ) {
        if (!newMessage.isSuccess) return

        withContext(Dispatchers.IO) {
            val db = DatabaseProvider.getDatabase(context)
            val chatDao = db.chatDao()
            val messageDao = db.messageDao()

            val chatIdStr = newMessage.chatId.toString()
            val clientIdStr = newMessage.clientMessageId.toString()
            val serverIdStr = newMessage.messageId.toString()

            val savedText = messageDao.getMessageTextByClientId(clientIdStr) ?: ""

            messageDao.updateMessageOnSent(
                clientId = clientIdStr,
                serverId = serverIdStr,
                chatId = chatIdStr
            )
            Logger.getGlobal().log(Level.INFO, "2")

            val recipient = currentPrivateChatUser
            if (recipient != null) {
                chatDao.insertChatsIgnore(
                    listOf(
                        PrivateChat(
                            userId = recipient.id.toString(),
                            chatId = chatIdStr,
                            lastMessageText = savedText,
                            lastMessageClientId = serverIdStr,
                            name = recipient.name
                        )
                    )
                )
            }
            chatDao.updateChatPreview(
                chatId = chatIdStr,
                lastMessage = savedText,
                lastMessageId = serverIdStr
            )
        }
    }

    suspend fun addUnreadMessage(
        context: Context,
        newMessage: NewMessage
    ) {
        withContext(Dispatchers.IO) {
            val db = DatabaseProvider.getDatabase(context)
            val messageDao = db.messageDao()
            val chatDao = db.chatDao()
            val serverIdStr = newMessage.id.toString()

            if (messageDao.isMessageExistsByServerId(serverIdStr)) {
                return@withContext
            }

            val message = Message(
                clientId = UUID.randomUUID().toString(),
                chatId = newMessage.chatId.toString(),
                isSent = true,
                senderId = newMessage.senderId.toString(),
                serverId = serverIdStr,
                text = newMessage.text
            )
            messageDao.insertMessages(listOf(message))
            Logger.getGlobal().log(Level.INFO, "3")

            if (!chatDao.isChatExists(newMessage.chatId.toString())) {
                SignalRService.getNewOrUpdatedChats(arrayOf(newMessage.chatId))
            } else {
                chatDao.updateChatPreview(message.chatId, message.text, message.serverId)
            }
        }
    }

    suspend fun addOrUpdateChats(
        context: Context,
        chats: Array<NewOrUpdatedPrivateChat>
    ) {
        withContext(Dispatchers.IO) {
            if (chats.isEmpty()) return@withContext

            val db = DatabaseProvider.getDatabase(context)
            val chatDao = db.chatDao()
            val messageDao = db.messageDao()

            chatDao.insertChatsIgnore(
                chats.map { chat ->
                    val last = chat.newMessages.maxByOrNull { it.id }
                    PrivateChat(
                        userId = chat.user.id.toString(),
                        chatId = chat.chatId.toString(),
                        name = chat.user.name,
                        lastMessageText = last?.text ?: "",
                        lastMessageClientId = last?.id?.toString() ?: ""
                    )
                }
            )

            chats.forEach { chat ->
                val last = chat.newMessages.maxByOrNull { it.id }
                if (last != null) {
                    chatDao.updateChatPreview(
                        chatId = chat.chatId.toString(),
                        lastMessage = last.text,
                        lastMessageId = last.id.toString()
                    )
                }

                val messages = chat.newMessages
                    .filter { unread -> !messageDao.isMessageExistsByServerId(unread.id.toString()) }
                    .map { unread ->
                        Message(
                            clientId = UUID.randomUUID().toString(),
                            chatId = unread.chatId.toString(),
                            isSent = true,
                            senderId = unread.senderId.toString(),
                            serverId = unread.id.toString(),
                            text = unread.text
                        )
                    }
                if (messages.isNotEmpty()) {
                    messageDao.insertMessages(messages)
                }
            }
        }
    }

    suspend fun checkAndUpdateChats(
        context: Context,
        chats: Array<ChatWithLastMessage>
    ) {
        withContext(Dispatchers.IO) {
            if (chats.isEmpty()) {
                return@withContext
            }
            val chatDao = DatabaseProvider.getDatabase(context).chatDao()
            val chatsToAddOrUpdate = mutableListOf<UUID>()
            chats.forEach { chat ->
                if (!chatDao.isLastMessageEqual(
                        chat.chatId.toString(),
                        chat.lastMessageId.toString()
                    )
                ) {
                    chatsToAddOrUpdate.add(chat.chatId)
                }
            }
            SignalRService.getNewOrUpdatedChats(chatsToAddOrUpdate.toTypedArray())
            Logger.getGlobal().log(Level.INFO, "5")
        }
    }

    fun getPrivateChatOrNull(
        context: Context,
        userId: UUID
    ): Flow<PrivateChatInfo?> {
        val chatDao = DatabaseProvider.getDatabase(context).chatDao()
        val messageDao = DatabaseProvider.getDatabase(context).messageDao()
        return chatDao.getPrivateChatByUserId(userId.toString())
            .map { c ->
                c?.let { privateChat ->
                    val lastMessage = chatDao.lastMessageId(c.chatId)
                    val lastMessageSenderId = messageDao.getSenderId(lastMessage)
                    PrivateChatInfo(
                        chatId = privateChat.chatId.takeIf { it.isNotBlank() }?.let { UUID.fromString(it) },
                        name = privateChat.name,
                        lastMessageText = privateChat.lastMessageText,
                        userId = UUID.fromString(privateChat.userId),
                        lastMessageSenderName = if (lastMessageSenderId == AuthManager.getUserId(context).toString()) "Вы" else c.name
                    )
                }
            }
            .flowOn(Dispatchers.IO)
    }

    fun getChats(
        context: Context,
    ): Flow<List<PrivateChatInfo>> {
        val chatDao = DatabaseProvider.getDatabase(context).chatDao()
        val messageDao = DatabaseProvider.getDatabase(context).messageDao()
        return chatDao.getAllChatsFlow()
            .map { chats ->
                chats.map { chat ->
                    val lastMessage = chatDao.lastMessageId(chat.chatId)
                    val lastMessageSenderId = messageDao.getSenderId(lastMessage)
                    PrivateChatInfo(
                        chatId = chat.chatId.takeIf { it.isNotBlank() }?.let { UUID.fromString(it) },
                        name = chat.name,
                        lastMessageText = chat.lastMessageText,
                        userId = UUID.fromString(chat.userId),
                        lastMessageSenderName = if (lastMessageSenderId == AuthManager.getUserId(context).toString()) "Вы" else chat.name
                    )
                }
            }
            .flowOn(Dispatchers.IO)
    }

    fun getMessages(
        context: Context,
        chat: PrivateChatInfo
    ): Flow<List<MessageInfo>> {
        val messageDao = DatabaseProvider.getDatabase(context).messageDao()
        return messageDao.getMessagesFlowForChat(chat.chatId.toString())
            .map { messages ->
                val id = AuthManager.getUserId(context)
                val name = AuthManager.getName(context)
                messages.map { m ->
                    val senderId = UUID.fromString(m.senderId)
                    val isSentByMe = senderId == id
                        MessageInfo(
                        clientMessageId = UUID.fromString(m.clientId),
                        chatId = chat.chatId,
                        isSent = m.isSent,
                        isSentByMe = isSentByMe,
                        messageId = UUID.fromString(m.clientId),
                        senderName = if (isSentByMe) name else chat.name,
                        text = m.text,
                    )
                }
            }
            .flowOn(Dispatchers.IO)
    }
}