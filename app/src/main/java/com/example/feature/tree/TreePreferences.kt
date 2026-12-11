package com.example.feature.tree

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.treePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ajmeri_tree_preferences",
)

data class SavedTreePreferences(
    val displayType: TreeDisplayType = TreeDisplayType.TREE,
    val viewMode: TreeViewMode = TreeViewMode.FULL,
    val orientation: TreeOrientation = TreeOrientation.HORIZONTAL,
)

class TreePreferences(private val context: Context) {

    private val displayTypeKey = stringPreferencesKey("tree_display_type")
    private val viewModeKey = stringPreferencesKey("tree_view_mode")
    private val orientationKey = stringPreferencesKey("tree_orientation")

    val preferencesFlow: Flow<SavedTreePreferences> = context.treePreferencesDataStore.data.map { prefs ->
        SavedTreePreferences(
            displayType = TreeDisplayType.fromKey(prefs[displayTypeKey]),
            viewMode = TreeViewMode.fromKey(prefs[viewModeKey]),
            orientation = TreeOrientation.fromKey(prefs[orientationKey]),
        )
    }

    suspend fun readCurrent(): SavedTreePreferences = preferencesFlow.first()

    suspend fun saveDisplayType(displayType: TreeDisplayType) {
        context.treePreferencesDataStore.edit { prefs ->
            prefs[displayTypeKey] = displayType.prefKey
        }
    }

    suspend fun saveViewMode(viewMode: TreeViewMode) {
        context.treePreferencesDataStore.edit { prefs ->
            prefs[viewModeKey] = viewMode.prefKey
        }
    }

    suspend fun saveOrientation(orientation: TreeOrientation) {
        context.treePreferencesDataStore.edit { prefs ->
            prefs[orientationKey] = orientation.prefKey
        }
    }
}
