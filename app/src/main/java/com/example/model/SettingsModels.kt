package com.example.model

enum class AppLanguage(val code: String) {
    AR("ar"),
    EN("en")
}

enum class AppThemeMode {
    LIGHT,
    DARK,
    AUTO
}

enum class TextSizeScale(val multiplier: Float) {
    SMALL(0.9f),
    NORMAL(1.0f),
    LARGE(1.15f)
}

data class UserPreferences(
    val language: AppLanguage = AppLanguage.AR,
    val themeMode: AppThemeMode = AppThemeMode.AUTO,
    val textSizeScale: TextSizeScale = TextSizeScale.NORMAL,
    val autoSelectNearestOnLaunch: Boolean = true,
    val defaultLeadMinutes: Int = 15,
    val arrivalAlertMinutesBefore: Int = 3,
    val backgroundArrivalAlertEnabled: Boolean = false,
    val locationRationaleDismissed: Boolean = false,
    val customTimetableUrl: String = "",
    val githubRepoSlug: String = ""
)

sealed interface LocationUiState {
    data object Idle : LocationUiState
    data object Loading : LocationUiState
    data class Available(
        val lat: Double,
        val lng: Double,
        val accuracyMeters: Float,
        val isPoorAccuracy: Boolean,
        val isApproximateOnly: Boolean = false
    ) : LocationUiState
    data object PermissionDenied : LocationUiState
    data object GpsDisabled : LocationUiState
    data class Error(val messageAr: String, val messageEn: String) : LocationUiState
}
