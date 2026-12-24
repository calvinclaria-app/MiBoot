package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.migoatDataStore: DataStore<Preferences> by preferencesDataStore(name = "migoat_prefs")

class AppPreferences(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val FAVORITE_COMMANDS = stringSetPreferencesKey("favorite_commands")
        val COMMAND_HISTORY = stringPreferencesKey("command_history_pipe")
        val EXPECTED_HASH_INPUT = stringPreferencesKey("expected_hash_input")
    }

    val onboardingCompleted: Flow<Boolean> = context.migoatDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_DONE] ?: false
    }

    val favoriteCommands: Flow<Set<String>> = context.migoatDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_COMMANDS] ?: setOf(
            "getvar product",
            "getvar unlocked",
            "getvar current-slot",
            "getvar max-download-size"
        )
    }

    val commandHistory: Flow<List<String>> = context.migoatDataStore.data.map { prefs ->
        prefs[Keys.COMMAND_HISTORY]
            ?.split("\n")
            ?.filter { it.isNotBlank() }
            ?: emptyList()
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.migoatDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = done
        }
    }

    suspend fun toggleFavoriteCommand(command: String) {
        val normalized = command.trim()
        if (normalized.isEmpty()) return
        context.migoatDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_COMMANDS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(normalized)) {
                current.remove(normalized)
            }
            prefs[Keys.FAVORITE_COMMANDS] = current
        }
    }

    suspend fun recordCommandHistory(command: String, maxItems: Int = 30) {
        val normalized = command.trim()
        if (normalized.isEmpty()) return
        context.migoatDataStore.edit { prefs ->
            val current = prefs[Keys.COMMAND_HISTORY]
                ?.split("\n")
                ?.filter { it.isNotBlank() && it != normalized }
                ?: emptyList()
            val updated = (listOf(normalized) + current).take(maxItems)
            prefs[Keys.COMMAND_HISTORY] = updated.joinToString("\n")
        }
    }

    suspend fun clearHistory() {
        context.migoatDataStore.edit { prefs ->
            prefs.remove(Keys.COMMAND_HISTORY)
        }
    }
}
