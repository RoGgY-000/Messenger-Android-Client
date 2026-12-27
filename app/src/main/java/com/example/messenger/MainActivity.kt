package com.example.messenger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.messenger.screens.PrivateChatScreen
import com.example.messenger.screens.MainScreen
import com.example.messenger.screens.SignInScreen
import com.example.messenger.screens.SignUpScreen
import com.example.messenger.storage.ChatManager
import com.example.messenger.storage.authDataStore
import com.example.messenger.ui.theme.MessengerTheme
import com.example.messenger.web.api.SignalRService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MessengerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    val context = LocalContext.current

                    LaunchedEffect(Unit) {
                        SignalRService.startConnect(
                            context = context.applicationContext,
                            onSuccess = {
                                navController.navigate(Screen.Main.name) {
                                    popUpTo(Screen.Splash.name) { inclusive = true }
                                }
                            },
                            onFail = {
                                navController.navigate(Screen.SignIn.name) {
                                    popUpTo(Screen.Splash.name) { inclusive = true }
                                }
                            }
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Screen.Splash.name
                    ) {
                        composable(route = Screen.Splash.name) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                        composable(route = Screen.PrivateChat.name) {
                            val user = ChatManager.currentPrivateChatUser
                            if (user != null) {
                                PrivateChatScreen(user = user, navController = navController)
                            }
                        }
                        composable(route = Screen.Main.name) {
                            MainScreen(navController)
                        }
                        composable(route = Screen.SignIn.name) {
                            SignInScreen(navController)
                        }
                        composable(route = Screen.SignUp.name) {
                            SignUpScreen(navController)
                        }
                    }
                }
            }
        }
    }
}

enum class Screen {
    Splash,
    PrivateChat,
    Main,
    SignIn,
    SignUp
}