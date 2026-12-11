package com.example.core.preferences

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal val Context.ajmeriPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ajmeri_community_preferences",
)

enum class AppLanguage(val code: String) {
    GUJARATI("gu"),
    ENGLISH("en"),
    ;

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: GUJARATI
    }
}

class LanguagePreferences(private val context: Context) {

    private val languageKey = stringPreferencesKey("selected_language")

    val selectedLanguage: Flow<AppLanguage> = context.ajmeriPreferencesDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[languageKey])
    }

    suspend fun saveLanguage(language: AppLanguage) {
        context.ajmeriPreferencesDataStore.edit { prefs ->
            prefs[languageKey] = language.code
        }
    }
}

class LanguageViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = LanguagePreferences(application.applicationContext)

    val language: StateFlow<AppLanguage> = preferences.selectedLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppLanguage.GUJARATI,
    )

    fun setLanguage(newLanguage: AppLanguage) {
        viewModelScope.launch {
            preferences.saveLanguage(newLanguage)
        }
    }
}
