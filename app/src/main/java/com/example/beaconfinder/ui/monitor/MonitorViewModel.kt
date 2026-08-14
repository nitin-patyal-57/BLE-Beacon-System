package com.example.beaconfinder.ui.monitor

import androidx.lifecycle.ViewModel
import com.example.beaconfinder.repository.BeaconRepository
import com.example.beaconfinder.repository.MonitorState
import kotlinx.coroutines.flow.StateFlow

class MonitorViewModel(repository: BeaconRepository) : ViewModel() {
    val monitorStates: StateFlow<Map<String, MonitorState>> = repository.monitorStates
}
