package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.RoyalRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.royalPurpleDataStore by preferencesDataStore(name = "royal_purple_prefs")

data class UserPreferencesSnapshot(
    val isDarkTheme: Boolean = false,
    val royalRole: RoyalRole = RoyalRole.ABOGADO_SENIOR,
    val activeWorkspaceId: String = "ws-general",
    val selectedAgentId: String = "ag-legislacion",
    val selectedLanguageMode: String = "es-PY"
)

class UserPreferencesManager(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val ROYAL_ROLE = stringPreferencesKey("royal_role")
        val ACTIVE_WORKSPACE_ID = stringPreferencesKey("active_workspace_id")
        val SELECTED_AGENT_ID = stringPreferencesKey("selected_agent_id")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
    }

    val preferencesFlow: Flow<UserPreferencesSnapshot> = context.royalPurpleDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val roleName = prefs[Keys.ROYAL_ROLE]
            val role = runCatching {
                if (roleName != null) RoyalRole.valueOf(roleName) else RoyalRole.ABOGADO_SENIOR
            }.getOrDefault(RoyalRole.ABOGADO_SENIOR)
            UserPreferencesSnapshot(
                isDarkTheme = prefs[Keys.DARK_THEME] ?: false,
                royalRole = role,
                activeWorkspaceId = prefs[Keys.ACTIVE_WORKSPACE_ID] ?: "ws-general",
                selectedAgentId = prefs[Keys.SELECTED_AGENT_ID] ?: "ag-legislacion",
                selectedLanguageMode = prefs[Keys.LANGUAGE_MODE] ?: "es-PY"
            )
        }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.royalPurpleDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setRoyalRole(role: RoyalRole) {
        context.royalPurpleDataStore.edit { it[Keys.ROYAL_ROLE] = role.name }
    }

    suspend fun setActiveWorkspaceId(workspaceId: String) {
        context.royalPurpleDataStore.edit { it[Keys.ACTIVE_WORKSPACE_ID] = workspaceId }
    }

    suspend fun setSelectedAgentId(agentId: String) {
        context.royalPurpleDataStore.edit { it[Keys.SELECTED_AGENT_ID] = agentId }
    }

    suspend fun setSelectedLanguageMode(mode: String) {
        context.royalPurpleDataStore.edit { it[Keys.LANGUAGE_MODE] = mode }
    }
}
