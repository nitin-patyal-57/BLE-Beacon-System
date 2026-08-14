package com.example.beaconfinder.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.beaconfinder.model.SavedBeacon
import com.example.beaconfinder.repository.BeaconRepository
import com.example.beaconfinder.repository.MonitorState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SavedBeaconsViewModel(private val repository: BeaconRepository) : ViewModel() {

    val savedBeacons: StateFlow<List<SavedBeacon>> = repository.savedBeacons
    val monitorStates: StateFlow<Map<String, MonitorState>> = repository.monitorStates

    fun delete(id: String) {
        viewModelScope.launch { repository.deleteSavedBeacon(id) }
    }
}
