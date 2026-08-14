package com.example.beaconfinder.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.beaconfinder.utils.ProximityThresholds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "beacon_finder_settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val hasCompletedOnboarding: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val backgroundMonitoringEnabled: Boolean = false,
    val veryNearThreshold: Int = -55,
    val nearThreshold: Int = -70,
    val farThreshold: Int = -85,
    val outOfRangeTimeoutSeconds: Int = 30,
    val rssiSmoothingAlpha: Float = 0.25f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
) {
    val proximityThresholds: ProximityThresholds
        get() = ProximityThresholds(veryNearRssi = veryNearThreshold, nearRssi = nearThreshold, farRssi = farThreshold)
}

/**
 * Every configurable value from the Settings screen (thresholds, timeout,
 * smoothing, notification/background toggles, theme, onboarding flag)
 * lives here, backed by Jetpack DataStore so it survives process death.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val BACKGROUND_MONITORING = booleanPreferencesKey("background_monitoring")
        val VERY_NEAR = intPreferencesKey("very_near_threshold")
        val NEAR = intPreferencesKey("near_threshold")
        val FAR = intPreferencesKey("far_threshold")
        val TIMEOUT_SECONDS = intPreferencesKey("out_of_range_timeout_seconds")
        val SMOOTHING_ALPHA = floatPreferencesKey("rssi_smoothing_alpha")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_COMPLETE] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            backgroundMonitoringEnabled = prefs[Keys.BACKGROUND_MONITORING] ?: false,
            veryNearThreshold = prefs[Keys.VERY_NEAR] ?: -55,
            nearThreshold = prefs[Keys.NEAR] ?: -70,
            farThreshold = prefs[Keys.FAR] ?: -85,
            outOfRangeTimeoutSeconds = prefs[Keys.TIMEOUT_SECONDS] ?: 30,
            rssiSmoothingAlpha = prefs[Keys.SMOOTHING_ALPHA] ?: 0.25f,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM
        )
    }

    suspend fun setOnboardingComplete(complete: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = complete }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setBackgroundMonitoringEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKGROUND_MONITORING] = enabled }
    }

    suspend fun setThresholds(veryNear: Int, near: Int, far: Int) {
        context.dataStore.edit {
            it[Keys.VERY_NEAR] = veryNear
            it[Keys.NEAR] = near
            it[Keys.FAR] = far
        }
    }

    suspend fun setOutOfRangeTimeoutSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.TIMEOUT_SECONDS] = seconds }
    }

    suspend fun setSmoothingAlpha(alpha: Float) {
        context.dataStore.edit { it[Keys.SMOOTHING_ALPHA] = alpha }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }
}
