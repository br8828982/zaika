package com.zaika.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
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
        val pickedLocation: PickedLocation? = null,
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
        val pickedLat = doublePreferencesKey("picked_lat")
        val pickedLng = doublePreferencesKey("picked_lng")
        val pickedTitle = stringPreferencesKey("picked_title")
        val pickedAddressLine = stringPreferencesKey("picked_address_line")
        val pickedArea = stringPreferencesKey("picked_area")
        val pickedCity = stringPreferencesKey("picked_city")
        val pickedState = stringPreferencesKey("picked_state")
        val pickedPin = stringPreferencesKey("picked_pin")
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
            recentSearches = p[Keys.recentSearches]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList(),
            pickedLocation = p[Keys.pickedTitle]?.let { title ->
                PickedLocation(
                    latitude = p[Keys.pickedLat],
                    longitude = p[Keys.pickedLng],
                    title = title,
                    addressLine = p[Keys.pickedAddressLine] ?: title,
                    area = p[Keys.pickedArea] ?: "",
                    city = p[Keys.pickedCity] ?: "",
                    state = p[Keys.pickedState] ?: "",
                    pinCode = p[Keys.pickedPin] ?: ""
                )
            }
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

    suspend fun setPickedLocation(location: PickedLocation) {
        context.dataStore.edit {
            if (location.latitude != null) it[Keys.pickedLat] = location.latitude
            else it.remove(Keys.pickedLat)
            if (location.longitude != null) it[Keys.pickedLng] = location.longitude
            else it.remove(Keys.pickedLng)
            it[Keys.pickedTitle] = location.title
            it[Keys.pickedAddressLine] = location.addressLine
            it[Keys.pickedArea] = location.area
            it[Keys.pickedCity] = location.city
            it[Keys.pickedState] = location.state
            it[Keys.pickedPin] = location.pinCode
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
