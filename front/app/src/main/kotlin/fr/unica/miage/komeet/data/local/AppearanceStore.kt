package fr.unica.miage.komeet.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class Appearance { LIGHT, DARK, SYSTEM }

private val Context.appearanceDataStore by preferencesDataStore(name = "meetme_appearance")

class AppearanceStore internal constructor(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.appearanceDataStore)

    private val appearanceKey = stringPreferencesKey("appearance")

    val appearance = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            Appearance.entries.firstOrNull { it.name == preferences[appearanceKey] } ?: Appearance.SYSTEM
        }

    suspend fun select(mode: Appearance) {
        dataStore.edit { it[appearanceKey] = mode.name }
    }
}
