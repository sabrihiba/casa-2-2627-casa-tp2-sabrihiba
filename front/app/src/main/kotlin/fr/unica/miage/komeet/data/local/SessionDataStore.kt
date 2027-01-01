package fr.unica.miage.komeet.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import fr.unica.miage.komeet.data.remote.dto.UserDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "komeet_session")

data class LocalSession(val token: String?, val expired: Boolean)

class SessionDataStore internal constructor(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.dataStore)

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    companion object {
        private val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        private val KEY_EXPIRED = booleanPreferencesKey("session_expired")
        private val KEY_USER_DATA = stringPreferencesKey("user_data")
    }

    val session: Flow<LocalSession> = dataStore.data.map { preferences ->
        LocalSession(preferences[KEY_ACCESS_TOKEN], preferences[KEY_EXPIRED] == true)
    }

    val accessTokenFlow: Flow<String?> = session.map { it.token }

    val currentUserFlow: Flow<UserDto?> = dataStore.data.map { preferences ->
        preferences[KEY_USER_DATA]?.let { userJson ->
            try {
                json.decodeFromString<UserDto>(userJson)
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun saveSession(token: String, user: UserDto) {
        dataStore.edit { preferences ->
            preferences.remove(KEY_EXPIRED)
            preferences[KEY_ACCESS_TOKEN] = token
            preferences[KEY_USER_DATA] = json.encodeToString(user)
        }
    }

    suspend fun clearSession() {
        dataStore.edit { preferences ->
            preferences.remove(KEY_EXPIRED)
            preferences.remove(KEY_ACCESS_TOKEN)
            preferences.remove(KEY_USER_DATA)
        }
    }

    suspend fun expireIfCurrent(requestToken: String) {
        dataStore.edit { preferences ->
            if (preferences[KEY_ACCESS_TOKEN] == requestToken) {
                preferences.remove(KEY_ACCESS_TOKEN)
                preferences.remove(KEY_USER_DATA)
                preferences[KEY_EXPIRED] = true
            }
        }
    }

    suspend fun getAccessToken(): String? {
        return accessTokenFlow.firstOrNull()
    }
}
