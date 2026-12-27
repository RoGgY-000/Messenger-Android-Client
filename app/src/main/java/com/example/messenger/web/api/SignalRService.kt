package com.example.messenger.web.api

import android.content.Context
import com.example.messenger.storage.AuthManager
import com.example.messenger.storage.ChatManager
import com.example.messenger.web.dto.ChatWithLastMessage
import com.example.messenger.web.dto.NewOrUpdatedPrivateChat
import com.example.messenger.web.dto.NewMessage
import com.microsoft.signalr.HubConnection
import com.microsoft.signalr.HubConnectionBuilder
import com.microsoft.signalr.TransportEnum
import io.reactivex.rxjava3.core.Single
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Protocol
import java.util.UUID

object SignalRService {

    private var hubConnection: HubConnection? = null

    private val serviceScope = CoroutineScope(Dispatchers.IO)

    fun getNewOrUpdatedChats(
        chats: Array<UUID>
    ) {
        val connection = hubConnection ?: return

        connection.send(
            "GetUnreadMessagesAndMembersForChats",
            chats
        )
    }

    suspend fun startConnect(
        context: Context,
        onSuccess: () -> Unit,
        onFail: () -> Unit
    ) {
        if (hubConnection != null) return

        var token = AuthManager.getAccessToken(context) ?: ""
        if (token.isBlank()) {
            withContext(Dispatchers.Main) { onFail() }
            return
        }
        if (MessengerApi.refresh(context, token) {}) {
            token = AuthManager.getAccessToken(context) ?: ""
        }

        hubConnection = HubConnectionBuilder.create("https://4s6nvj-95-67-240-18.a.2na.am/hubs/chat")
            .withAccessTokenProvider(Single.just(token))
            .build()

        val connection = hubConnection ?: return

        mapMethods(context, connection)

        try {
            withContext(Dispatchers.IO) {
                connection.start().blockingAwait()
            }
            hubConnection = connection
            withContext(Dispatchers.Main) {
                onSuccess()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            hubConnection = null
            withContext(Dispatchers.Main) {
                onFail()
            }
        }
    }

    private fun mapMethods(
        context: Context,
        connection: HubConnection
    ) {
        connection.on(
            "ReceiveMessage",
            { newMessage ->
                serviceScope.launch {
                    ChatManager.addUnreadMessage(context, newMessage)
                }
            },
            NewMessage::class.java
        )

        connection.on(
            "ReceiveChatsWithLastMessage",
            { chats ->
                serviceScope.launch {
                    ChatManager.checkAndUpdateChats(context, chats)
                }
            },
            Array<ChatWithLastMessage>::class.java
        )

        connection.on(
            "ReceiveUnreadMessagesAndMembersForChats",
            { chats ->
                serviceScope.launch {
                    ChatManager.addOrUpdateChats(context, chats)
                }
            },
            Array<NewOrUpdatedPrivateChat>::class.java
        )
    }
}