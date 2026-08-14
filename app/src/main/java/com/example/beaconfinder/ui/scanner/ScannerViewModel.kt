package com.example.beaconfinder.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.beaconfinder.bluetooth.ScannerState
import com.example.beaconfinder.model.Beacon
import com.example.beaconfinder.repository.BeaconRepository
import com.example.beaconfinder.repository.SettingsRepository
import com.example.beaconfinder.utils.ProximityThresholds
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ScannerViewModel(
    private val repository: BeaconRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val scannerState: StateFlow<ScannerState> = repository.scannerState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScannerState.IDLE)

    val recognizedBeacons: StateFlow<List<Beacon>> = repository.recognizedBeacons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val thresholds: StateFlow<ProximityThresholds> = settingsRepository.settings
        .map { it.proximityThresholds }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProximityThresholds())

    fun startScan(hasPermission: Boolean) = repository.startScan(hasPermission)
    fun stopScan() = repository.stopScan()
}
