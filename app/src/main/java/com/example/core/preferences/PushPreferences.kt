package com.example.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class PushPreferences(private val context: Context) {

    private val permissionPromptedKey = booleanPreferencesKey("push_permission_prompted")

    suspend fun hasPromptedNotificationPermission(): Boolean =
        context.ajmeriPreferencesDataStore.data
            .map { prefs -> prefs[permissionPromptedKey] == true }
            .first()

    suspend fun markNotificationPermissionPrompted() {
        context.ajmeriPreferencesDataStore.edit { prefs ->
            prefs[permissionPromptedKey] = true
        }
    }
}
