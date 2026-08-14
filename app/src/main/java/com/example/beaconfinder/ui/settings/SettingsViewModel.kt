package com.example.beaconfinder.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.beaconfinder.repository.AppSettings
import com.example.beaconfinder.repository.SettingsRepository
import com.example.beaconfinder.repository.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val settingsRepository: SettingsRepository) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setNotificationsEnabled(enabled: Boolean) =
        viewModelScope.launch { settingsRepository.setNotificationsEnabled(enabled) }

    fun setBackgroundMonitoringEnabled(enabled: Boolean) =
        viewModelScope.launch { settingsRepository.setBackgroundMonitoringEnabled(enabled) }

    fun setThresholds(veryNear: Int, near: Int, far: Int) =
        viewModelScope.launch { settingsRepository.setThresholds(veryNear, near, far) }

    fun setOutOfRangeTimeout(seconds: Int) =
        viewModelScope.launch { settingsRepository.setOutOfRangeTimeoutSeconds(seconds) }

    fun setSmoothingAlpha(alpha: Float) =
        viewModelScope.launch { settingsRepository.setSmoothingAlpha(alpha) }

    fun setThemeMode(mode: ThemeMode) =
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
}
