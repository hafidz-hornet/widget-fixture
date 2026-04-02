package com.example.widgetfixture.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "team_selection")

class TeamSelectionRepository(private val context: Context) {
    private val selectedTeamIdKey = stringPreferencesKey("selected_team_id")
    private val apiKeyKey = stringPreferencesKey("football_data_api_key")
    private val lastTeamSelectionRequestAtKey = longPreferencesKey("last_team_selection_request_at")

    val selectedTeamId: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[selectedTeamIdKey]
    }

    val selectedTeam: Flow<Team?> = selectedTeamId.map { teamId ->
        TopTeams.findById(teamId)
    }

    val apiKey: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[apiKeyKey]
    }

    val lastTeamSelectionRequestAt: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[lastTeamSelectionRequestAtKey]
    }

    suspend fun saveSelectedTeam(teamId: String) {
        context.dataStore.edit { prefs ->
            prefs[selectedTeamIdKey] = teamId
        }
    }

    suspend fun saveApiKey(apiKey: String) {
        context.dataStore.edit { prefs ->
            prefs[apiKeyKey] = apiKey
        }
    }

    suspend fun saveLastTeamSelectionRequestAt(epochMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[lastTeamSelectionRequestAtKey] = epochMillis
        }
    }

    suspend fun clearSelection() {
        context.dataStore.edit { prefs ->
            prefs.remove(selectedTeamIdKey)
        }
    }
}
