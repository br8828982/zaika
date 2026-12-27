package com.zaika.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "zaika_prefs")

/** Persisted app settings + session. Tokens live only on this device. */
class Store(private val context: Context) {

    data class Prefs(
        val serverUrl: String = ApiFactory.DEFAULT_SERVER_URL,
        val accessToken: String? = null,
        val refreshToken: String? = null,
        val userName: String? = null,
        val userMobile: String? = null,
        val userRole: String? = null,
        val vegMode: Boolean = false,
        val darkTheme: Boolean = true,
        val recentSearches: List<String> = emptyList()
    )

    private object Keys {
        val serverUrl = stringPreferencesKey("server_url")
        val accessToken = stringPreferencesKey("access_token")
        val refreshToken = stringPreferencesKey("refresh_token")
        val userName = stringPreferencesKey("user_name")
        val userMobile = stringPreferencesKey("user_mobile")
        val userRole = stringPreferencesKey("user_role")
        val vegMode = booleanPreferencesKey("veg_mode")
        val darkTheme = booleanPreferencesKey("dark_theme")
        val recentSearches = stringPreferencesKey("recent_searches")
    }

    val prefs: Flow<Prefs> = context.dataStore.data.map { p ->
        Prefs(
            serverUrl = p[Keys.serverUrl] ?: ApiFactory.DEFAULT_SERVER_URL,
            accessToken = p[Keys.accessToken],
            refreshToken = p[Keys.refreshToken],
            userName = p[Keys.userName],
            userMobile = p[Keys.userMobile],
            userRole = p[Keys.userRole],
            vegMode = p[Keys.vegMode] ?: false,
            darkTheme = p[Keys.darkTheme] ?: true,
            recentSearches = p[Keys.recentSearches]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()
        )
    }

    suspend fun setServerUrl(url: String) {
        context.dataStore.edit { it[Keys.serverUrl] = url.trim() }
    }

    suspend fun saveSession(accessToken: String, refreshToken: String, user: UserDto) {
        context.dataStore.edit {
            it[Keys.accessToken] = accessToken
            it[Keys.refreshToken] = refreshToken
            it[Keys.userName] = user.name ?: ""
            it[Keys.userMobile] = user.mobile ?: ""
            it[Keys.userRole] = user.role
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit {
            it.remove(Keys.accessToken)
            it.remove(Keys.refreshToken)
            it.remove(Keys.userName)
            it.remove(Keys.userMobile)
            it.remove(Keys.userRole)
        }
    }

    suspend fun setVegMode(value: Boolean) {
        context.dataStore.edit { it[Keys.vegMode] = value }
    }

    suspend fun setDarkTheme(value: Boolean) {
        context.dataStore.edit { it[Keys.darkTheme] = value }
    }

    suspend fun addRecentSearch(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        context.dataStore.edit { p ->
            val current = (p[Keys.recentSearches]?.split("\n")?.filter { it.isNotBlank() }
                ?: emptyList()).toMutableList()
            current.remove(q)
            current.add(0, q)
            p[Keys.recentSearches] = current.take(10).joinToString("\n")
        }
    }

    suspend fun clearRecentSearches() {
        context.dataStore.edit { it.remove(Keys.recentSearches) }
    }
}
