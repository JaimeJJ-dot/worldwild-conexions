package com.worldwild.conexions.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

class UserPreferences(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.dataStore)

    companion object {
        private val NATIVE_LANGUAGE_KEY = stringPreferencesKey("native_language")
        private val DISPLAY_NAME_KEY = stringPreferencesKey("display_name")
    }

    val nativeLanguage: Flow<String?> = dataStore.data
        .map { preferences ->
            preferences[NATIVE_LANGUAGE_KEY]
        }

    val displayName: Flow<String> = dataStore.data
        .map { preferences ->
            preferences[DISPLAY_NAME_KEY] ?: ""
        }

    suspend fun setNativeLanguage(code: String) {
        dataStore.edit { preferences ->
            preferences[NATIVE_LANGUAGE_KEY] = code
        }
    }

    suspend fun setDisplayName(name: String) {
        dataStore.edit { preferences ->
            preferences[DISPLAY_NAME_KEY] = name
        }
    }
}
