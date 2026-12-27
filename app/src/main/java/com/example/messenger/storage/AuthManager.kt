package com.example.messenger.storage

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.Lifecycle
import com.example.messenger.web.dto.AuthResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.util.TimeZone
import java.util.UUID
import kotlin.collections.get
import kotlin.time.Clock

val Context.authDataStore by preferencesDataStore("auth_prefs")

object AuthManager {

    private val accessToken = stringPreferencesKey("access_token")
    private val refreshToken = stringPreferencesKey("refresh_token")
    private val userId = stringPreferencesKey("user_id")
    private val usernamePref = stringPreferencesKey("username")
    private val expiresAt = stringPreferencesKey("expires_at")
    private val namePref = stringPreferencesKey("name")

    private var username: String = ""
    private var name: String = ""

    suspend fun saveAuthData(
        context: Context,
        authData: AuthResponse
    ) {
        username = authData.username
        name = authData.name
        context.authDataStore.edit { prefs ->
            prefs[accessToken] = authData.accessToken
            prefs[refreshToken] = authData.refreshToken
            prefs[userId] = authData.userId.toString()
            prefs[expiresAt] = authData.expiresAt
            prefs[namePref] = authData.name
            prefs[usernamePref] = authData.username
        }
    }

    suspend fun getAccessToken(
        context : Context
    ) : String? {
        val token = context.authDataStore.data.map { prefs -> prefs[accessToken] }.first()
        return token
    }

    suspend fun getRefreshToken(
        context: Context
    ) : String? {
        val token = context.authDataStore.data.map { prefs -> prefs[refreshToken] }.first()
        return token
    }

    suspend fun getUserId(
        context: Context
    ) : UUID? {
        val userId = context.authDataStore.data.map { prefs -> prefs[userId] }.first()
        return UUID.fromString(userId)
    }

    fun getUsername(
        context: Context
    ) : String {
        if (username.isNotBlank()) return username
        CoroutineScope(Dispatchers.IO).launch {
            username = context.authDataStore.data.map { prefs -> prefs[usernamePref] }.first() ?: ""
        }
        return username
    }

    suspend fun getName(
        context: Context
    ): String {
        if (name.isNotBlank()) return name
        name = context.authDataStore.data.map { prefs -> prefs[namePref] }.first() ?: ""
        return name
    }
}