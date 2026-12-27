package com.example.messenger.web.api

import com.example.messenger.dto.UserInfo
import com.example.messenger.web.dto.AuthResponse
import com.example.messenger.web.dto.SendMessageResponse
import com.example.messenger.web.dto.SendMessageToUserRequest
import com.example.messenger.web.dto.NewMessage
import com.example.messenger.web.dto.SignInRequest
import com.example.messenger.web.dto.SignUpRequest
import retrofit2.Response
import retrofit2.http.POST
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path

interface MessengerApiService {

    @GET("api/chat/unread")
    suspend fun getUnread ( @Header("authorization") token: String) : Response<List<NewMessage>>

    @POST("api/auth/refresh")
    suspend fun refresh( @Header("authorization") token: String, @Body refreshToken: String) : Response<AuthResponse>

    @GET("api/auth/users/search/{username}")
    suspend fun search( @Header("authorization") token: String, @Path("username") username: String) : Response<List<UserInfo>>

    @POST("api/auth/signin")
    suspend fun signIn( @Body request: SignInRequest) : Response<AuthResponse>

    @POST("api/auth/signup")
    suspend fun signUp( @Body request: SignUpRequest) : Response<AuthResponse>

    @POST("api/chat/send_message_to_user")
    suspend fun sendMessageToUser( @Header("authorization") token: String, @Body request: SendMessageToUserRequest) : Response<SendMessageResponse>
}