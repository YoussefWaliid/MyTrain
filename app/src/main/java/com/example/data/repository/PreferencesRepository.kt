package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.TextSizeScale
import com.example.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "qitari_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TEXT_SIZE = stringPreferencesKey("text_size")
        val AUTO_SELECT_NEAREST = booleanPreferencesKey("auto_select_nearest")
        val DEFAULT_LEAD_MINUTES = intPreferencesKey("default_lead_minutes")
        val ARRIVAL_MINUTES_BEFORE = intPreferencesKey("arrival_minutes_before")
        val BACKGROUND_ARRIVAL_ALERT = booleanPreferencesKey("background_arrival_alert")
        val RATIONALE_DISMISSED = booleanPreferencesKey("rationale_dismissed")
        val CUSTOM_TIMETABLE_URL = stringPreferencesKey("custom_timetable_url")
        val LAST_NEAREST_STATION_ID = stringPreferencesKey("last_nearest_station_id")
        val GITHUB_REPO_SLUG = stringPreferencesKey("github_repo_slug")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            language = prefs[Keys.LANGUAGE]?.let { code ->
                AppLanguage.entries.firstOrNull { it.code == code }
            } ?: AppLanguage.AR,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                AppThemeMode.entries.firstOrNull { it.name == name }
            } ?: AppThemeMode.AUTO,
            textSizeScale = prefs[Keys.TEXT_SIZE]?.let { name ->
                TextSizeScale.entries.firstOrNull { it.name == name }
            } ?: TextSizeScale.NORMAL,
            autoSelectNearestOnLaunch = prefs[Keys.AUTO_SELECT_NEAREST] ?: true,
            defaultLeadMinutes = prefs[Keys.DEFAULT_LEAD_MINUTES] ?: 15,
            arrivalAlertMinutesBefore = prefs[Keys.ARRIVAL_MINUTES_BEFORE] ?: 3,
            backgroundArrivalAlertEnabled = prefs[Keys.BACKGROUND_ARRIVAL_ALERT] ?: false,
            locationRationaleDismissed = prefs[Keys.RATIONALE_DISMISSED] ?: false,
            customTimetableUrl = prefs[Keys.CUSTOM_TIMETABLE_URL] ?: "",
            githubRepoSlug = prefs[Keys.GITHUB_REPO_SLUG]?.ifBlank { BuildConfig.GITHUB_REPO }
                ?: BuildConfig.GITHUB_REPO
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setTextSizeScale(scale: TextSizeScale) {
        context.dataStore.edit { it[Keys.TEXT_SIZE] = scale.name }
    }

    suspend fun setAutoSelectNearest(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SELECT_NEAREST] = enabled }
    }

    suspend fun setDefaultLeadMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_LEAD_MINUTES] = minutes }
    }

    suspend fun setArrivalMinutesBefore(minutes: Int) {
        context.dataStore.edit { it[Keys.ARRIVAL_MINUTES_BEFORE] = minutes }
    }

    suspend fun setBackgroundArrivalAlert(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKGROUND_ARRIVAL_ALERT] = enabled }
    }

    suspend fun setLocationRationaleDismissed(dismissed: Boolean) {
        context.dataStore.edit { it[Keys.RATIONALE_DISMISSED] = dismissed }
    }

    suspend fun setCustomTimetableUrl(url: String) {
        context.dataStore.edit { it[Keys.CUSTOM_TIMETABLE_URL] = url.trim() }
    }

    suspend fun setGithubRepoSlug(slug: String) {
        context.dataStore.edit { it[Keys.GITHUB_REPO_SLUG] = slug.trim() }
    }

    suspend fun setLastNearestStationId(stationId: String) {
        context.dataStore.edit { it[Keys.LAST_NEAREST_STATION_ID] = stationId }
    }

    suspend fun getLastNearestStationIdSync(): String? {
        return context.dataStore.data.first()[Keys.LAST_NEAREST_STATION_ID]
    }
}
