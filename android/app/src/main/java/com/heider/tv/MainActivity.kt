package com.heider.tv

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import com.heider.tv.data.local.AppDatabase
import com.heider.tv.data.local.ChannelEntity
import com.heider.tv.data.local.SessionManager
import com.heider.tv.data.remote.M3uParser
import com.heider.tv.ui.home.HomeScreen
import com.heider.tv.ui.login.LoginScreen
import com.heider.tv.ui.player.PlayerScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest

class MainActivity : ComponentActivity() {

    private fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = AppDatabase.getInstance(this)
        val dao = db.channelDao()
        val sessionManager = SessionManager(this)
        val localUsers = getSharedPreferences("heider_tv_users", Context.MODE_PRIVATE)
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
                        val urls = listOf(
                            "https://iptv-org.github.io/iptv/countries/co.m3u",
                            "https://iptv-org.github.io/iptv/languages/spa.m3u"
                        )
                        for (url in urls) {
                            try {
                                val req = Request.Builder().url(url).build()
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
                }

                when {
                    session == null -> Unit
                    !session!!.isLoggedIn -> {
                        LoginScreen(
                            errorMessage = errorMessage,
                            isLoading = isLoading,
                            onLogin = { user, pass ->
                                val key = "u_${user.trim().lowercase()}"
                                val savedHash = localUsers.getString(key, null)
                                if (savedHash != null && savedHash == hashPassword(pass)) {
                                    errorMessage = null
                                    scope.launch {
                                        sessionManager.saveSession("local_session", user.trim(), true)
                                        syncDefaultChannels()
                                    }
                                } else {
                                    errorMessage = "Usuario o contraseña incorrectos. Si es tu primera vez, toca 'Crear cuenta'."
                                }
                            },
                            onRegister = { user, pass ->
                                val cleanUser = user.trim().lowercase()
                                when {
                                    cleanUser.length < 3 -> {
                                        errorMessage = "El usuario debe tener al menos 3 letras."
                                    }
                                    pass.length < 6 -> {
                                        errorMessage = "La contraseña debe tener al menos 6 caracteres."
                                    }
                                    localUsers.contains("u_$cleanUser") -> {
                                        errorMessage = "Ese usuario ya existe. Toca 'Iniciar sesión'."
                                    }
                                    else -> {
                                        localUsers.edit().putString("u_$cleanUser", hashPassword(pass)).apply()
                                        errorMessage = "Cuenta creada correctamente. Ahora toca 'Iniciar sesión'."
                                    }
                                }
                            },
                            onRecoverClick = {
                                errorMessage = "Para restablecer el acceso local, borra los datos de la app en Ajustes de Android."
                            }
                        )
                    }
                    activeChannel != null -> {
                        BackHandler {
                            activeChannel = null
                        }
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
