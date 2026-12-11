package com.example.core.preferences

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class AppThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    ;

    fun resolveDarkTheme(systemIsDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemIsDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: SYSTEM
    }
}

class ThemePreferences(private val context: Context) {

    private val themeModeKey = stringPreferencesKey("theme_mode")

    val selectedThemeMode: Flow<AppThemeMode> = context.ajmeriPreferencesDataStore.data.map { prefs ->
        AppThemeMode.fromCode(prefs[themeModeKey])
    }

    suspend fun readInitialThemeMode(): AppThemeMode = selectedThemeMode.first()

    suspend fun saveThemeMode(mode: AppThemeMode) {
        context.ajmeriPreferencesDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.code
        }
    }
}

class ThemeViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = ThemePreferences(application.applicationContext)

    private val _themeMode = MutableStateFlow<AppThemeMode?>(null)
    val themeMode: StateFlow<AppThemeMode?> = _themeMode.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.selectedThemeMode.collect { savedMode ->
                _themeMode.value = savedMode
            }
        }
    }

    fun setThemeMode(newMode: AppThemeMode) {
        _themeMode.value = newMode
        viewModelScope.launch {
            preferences.saveThemeMode(newMode)
        }
    }
}
