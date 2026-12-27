package com.example.messenger.web.api

import android.content.Context
import com.example.messenger.dto.UserInfo
import com.example.messenger.storage.AuthManager
import com.example.messenger.web.dto.SendMessageResponse
import com.example.messenger.web.dto.SendMessageToUserRequest
import com.example.messenger.web.dto.SignInRequest
import com.example.messenger.web.dto.SignUpRequest
import com.example.messenger.web.dto.ValidationErrorResponse
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.UUID

object MessengerApi {

    private val retrofit by lazy {
        Retrofit.Builder()
            .baseUrl("https://4s6nvj-95-67-240-18.a.2na.am")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private val api by lazy {
        retrofit.create(MessengerApiService::class.java)
    }

    suspend fun search(
        context: Context,
        username: String,
        onSuccess: (List<UserInfo>) -> Unit,
        onFail: (errorMessage: String) -> Unit
    ) {
        val token = AuthManager.getAccessToken(context) ?: ""
        send(
            context = context,
            token = token,
            onSuccess = { users ->
                onSuccess(users)
            },
            onFail = { error ->
                onFail(error)
            }
        ) { accessToken ->
            api.search(accessToken, username)
        }
    }

    suspend fun sendMessageToUser(
        coroutineScope: CoroutineScope,
        context: Context,
        clientMessageId: UUID,
        recipientId: UUID,
        text: String,
        onSuccess: (SendMessageResponse) -> Unit,
        onFail: (String) -> Unit
    ) {
        val senderId = AuthManager.getUserId(context) ?: throw Exception("UserId not found")
        val token = AuthManager.getAccessToken(context) ?: ""
        send(
            context = context,
            token = token,
            onSuccess = { message ->
                coroutineScope.launch {
                    onSuccess(message)
                }
            },
            onFail = { errorMessage ->
                onFail(errorMessage)
            }
        ) { accessToken ->
            api.sendMessageToUser(
                token = accessToken,
                request = SendMessageToUserRequest(
                    clientMessageId = clientMessageId,
                    recipientId = recipientId,
                    senderId = senderId,
                    text = text
                )
            )
        }
    }

    suspend fun signIn(
        coroutineScope: CoroutineScope,
        context: Context,
        username: String,
        password: String,
        onSuccess: () -> Unit,
        onFail: (errorMessage: String) -> Unit
    ) {
        send(
            context = context,
            token = "",
            onSuccess = {
                coroutineScope.launch {
                    AuthManager.saveAuthData(context, it)
                    onSuccess()
                }
            },
            onFail = onFail
        ) { _ ->
            api.signIn(SignInRequest(username, password))
        }
    }

    suspend fun signUp(
        coroutineScope: CoroutineScope,
        context: Context,
        name: String,
        username: String,
        password: String,
        email: String,
        phoneNumber: String,
        onSuccess: () -> Unit,
        onFail: (errorMessage: String) -> Unit
    ) {
        send(
            context = context,
            token = "",
            onSuccess = {
                coroutineScope.launch {
                    AuthManager.saveAuthData(context, it)
                    onSuccess()
                }
            },
            onFail = onFail
        ) { _ ->
            api.signUp(SignUpRequest(name, username, password, email, phoneNumber))
        }
    }

    suspend fun refresh(
        context: Context,
        token: String,
        onFail: (errorMessage: String) -> Unit
    ) : Boolean {
        val refreshToken = AuthManager.getRefreshToken(context) ?: ""
        if (refreshToken.isBlank()) {
            withContext(Dispatchers.Main) {
                onFail("Unable to authorize")
            }
            return false
        }
        val refreshResponse =
            try {
                api.refresh("Bearer $token", refreshToken)
            }
            catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    e.printStackTrace()
                    onFail("Server is not available.")
                }
                return false
            }
        return if (refreshResponse.isSuccessful && refreshResponse.body() != null) {
            AuthManager.saveAuthData(context, refreshResponse.body()!!)
            true
        }
        else {
            withContext(Dispatchers.Main) {
                onFail("Unable to refresh")
            }
            false
        }
    }

    private suspend fun<R> send(
        context: Context,
        token: String,
        onSuccess: (R) -> Unit,
        onFail: (errorMessage: String) -> Unit,
        request: suspend (String) -> Response<R>
    ) {
        val response: Response<R> =
            try {
                request("Bearer $token")
            }
            catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    e.printStackTrace()
                    onFail("Server is not available.")
                }
                return
            }
        if (response.isSuccessful) {
            withContext(Dispatchers.Main) {
                onSuccess((response.body()!!))
            }
        }
        else {
            try {
                if (response.code() == 400) {
                    val error: ValidationErrorResponse = Gson().fromJson(
                        response.errorBody()?.string(),
                        ValidationErrorResponse::class.java
                    )
                    withContext(Dispatchers.Main) {
                        onFail(
                            error.errors?.values?.flatten()?.joinToString("\n")
                                ?: "Validation error"
                        )
                    }
                } else if (response.code() == 401) {
                    sendWithRefresh(context, token, onSuccess, onFail, request)
                } else {
                    withContext(Dispatchers.Main) {
                        onFail(response.errorBody()?.string() ?: "Unknown error")
                    }
                }
            }
            catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    e.printStackTrace()
                    onFail("Unknown error.")
                }
                return
            }
        }
    }

    private suspend fun<R> sendWithRefresh(
        context: Context,
        token: String,
        onSuccess: (R) -> Unit,
        onFail: (String) -> Unit,
        request: suspend (String) -> Response<R>
    ) {
        withContext(Dispatchers.IO) {
            val refreshed = refresh(context, token, onFail)
            if (!refreshed) {
                return@withContext
            }
            val newToken = AuthManager.getAccessToken(context)
            val response: Response<R> =
                try {
                    request("Bearer $newToken")
                } catch (e: Exception) {
                    e.printStackTrace()
                    withContext(Dispatchers.Main) {
                        onFail("Server is not available.")
                    }
                    return@withContext
                }
            if (response.isSuccessful) {
                withContext(Dispatchers.Main) {
                    onSuccess((response.body()!!))
                }
            } else {
                withContext(Dispatchers.Main) {
                    onFail(response.errorBody()?.string() ?: "Unknown error after refresh")
                }
            }
        }
    }
}