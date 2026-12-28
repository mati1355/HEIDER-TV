package com.heider.tv.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "heider_tv_session")

data class UserSession(
    val token: String = "",
    val username: String = "",
    val isAdmin: Boolean = false
) {
    val isLoggedIn: Boolean get() = token.isNotBlank()
}

class SessionManager(private val context: Context) {
    private val TOKEN_KEY = stringPreferencesKey("jwt_token")
    private val USER_KEY = stringPreferencesKey("username")
    private val ADMIN_KEY = booleanPreferencesKey("is_admin")

    val sessionFlow: Flow<UserSession> = context.dataStore.data.map { prefs ->
        UserSession(
            token = prefs[TOKEN_KEY].orEmpty(),
            username = prefs[USER_KEY].orEmpty(),
            isAdmin = prefs[ADMIN_KEY] ?: false
        )
    }

    suspend fun saveSession(token: String, username: String, isAdmin: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[TOKEN_KEY] = token
            prefs[USER_KEY] = username
            prefs[ADMIN_KEY] = isAdmin
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { it.clear() }
    }
}
