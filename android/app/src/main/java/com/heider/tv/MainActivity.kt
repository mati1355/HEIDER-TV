package com.heider.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import com.heider.tv.data.local.AppDatabase
import com.heider.tv.data.local.ChannelEntity
import com.heider.tv.data.local.SessionManager
import com.heider.tv.data.remote.AuthApi
import com.heider.tv.data.remote.AuthBody
import com.heider.tv.data.remote.M3uParser
import com.heider.tv.ui.home.HomeScreen
import com.heider.tv.ui.login.LoginScreen
import com.heider.tv.ui.player.PlayerScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = AppDatabase.getInstance(this)
        val dao = db.channelDao()
        val sessionManager = SessionManager(this)
        val authApi = AuthApi.create(BuildConfig.AUTH_BASE_URL)
        val httpClient = OkHttpClient()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val scope = rememberCoroutineScope()
                val session by sessionManager.sessionFlow.collectAsState(initial = null)
                val channels by dao.getAllChannels().collectAsState(initial = emptyList())

                var errorMessage by remember { mutableStateOf<String?>(null) }
                var isLoading by remember { mutableStateOf(false) }
                var activeChannel by remember { mutableStateOf<ChannelEntity?>(null) }

                fun syncDefaultChannels() {
                    scope.launch(Dispatchers.IO) {
                        try {
                            val req = Request.Builder()
                                .url("https://iptv-org.github.io/iptv/index.m3u")
                                .build()
                            httpClient.newCall(req).execute().use { resp ->
                                val body = resp.body?.string().orEmpty()
                                if (body.isNotBlank()) {
                                    val parsed = M3uParser.parse(body)
                                    dao.insertAll(parsed)
                                }
                            }
                        } catch (_: Exception) {
                        }
                    }
                }

                when {
                    session == null -> Unit
                    !session!!.isLoggedIn -> {
                        LoginScreen(
                            errorMessage = errorMessage,
                            isLoading = isLoading,
                            onLogin = { user, pass ->
                                scope.launch {
                                    isLoading = true
                                    errorMessage = null
                                    try {
                                        val res = withContext(Dispatchers.IO) {
                                            authApi.login(AuthBody(user, pass))
                                        }
                                        if (res.isSuccessful && res.body() != null) {
                                            val b = res.body()!!
                                            sessionManager.saveSession(b.access_token, b.username, b.is_admin)
                                            syncDefaultChannels()
                                        } else {
                                            errorMessage = "Usuario o contraseña incorrectos"
                                        }
                                    } catch (e: Exception) {
                                        errorMessage = "Error de conexión con el servidor de autenticación"
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            },
                            onRegister = { user, pass ->
                                scope.launch {
                                    isLoading = true
                                    errorMessage = null
                                    try {
                                        val res = withContext(Dispatchers.IO) {
                                            authApi.register(AuthBody(user, pass))
                                        }
                                        errorMessage = if (res.isSuccessful) {
                                            "Cuenta creada. Ahora inicia sesión."
                                        } else {
                                            "No se pudo crear la cuenta (verifica usuario y mínimo 8 caracteres)"
                                        }
                                    } catch (e: Exception) {
                                        errorMessage = "Error de conexión con el servidor"
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            },
                            onRecoverClick = {
                                errorMessage = "Solicita tu código de recuperación al administrador."
                            }
                        )
                    }
                    activeChannel != null -> {
                        val currentIndex = channels.indexOfFirst { it.streamUrl == activeChannel?.streamUrl }
                        PlayerScreen(
                            streamUrl = activeChannel!!.streamUrl,
                            onNextChannel = {
                                if (channels.isNotEmpty()) {
                                    val next = (currentIndex + 1) % channels.size
                                    activeChannel = channels[next]
                                }
                            },
                            onPreviousChannel = {
                                if (channels.isNotEmpty()) {
                                    val prev = if (currentIndex - 1 < 0) channels.lastIndex else currentIndex - 1
                                    activeChannel = channels[prev]
                                }
                            },
                            onBack = { activeChannel = null }
                        )
                    }
                    else -> {
                        HomeScreen(
                            username = session!!.username,
                            channels = channels,
                            onChannelClick = { ch ->
                                activeChannel = ch
                                scope.launch(Dispatchers.IO) {
                                    dao.markWatched(ch.streamUrl, System.currentTimeMillis())
                                }
                            },
                            onToggleFavorite = { ch ->
                                scope.launch(Dispatchers.IO) {
                                    dao.setFavorite(ch.streamUrl, !ch.isFavorite)
                                }
                            },
                            onSyncChannels = { syncDefaultChannels() },
                            onLogout = {
                                scope.launch { sessionManager.clearSession() }
                            }
                        )
                    }
                }
            }
        }
    }
}
