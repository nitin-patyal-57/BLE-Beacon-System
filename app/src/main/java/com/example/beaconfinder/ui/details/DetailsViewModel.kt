package com.example.beaconfinder.ui.details

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.beaconfinder.model.Beacon
import com.example.beaconfinder.repository.BeaconRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetailsViewModel(
    private val repository: BeaconRepository,
    private val beaconKey: String
) : ViewModel() {

    val beacon: StateFlow<Beacon?> = repository.recognizedBeacons
        .map { list -> list.firstOrNull { it.identityKey == beaconKey } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var saved = mutableStateOf(false)
        private set

    fun save(name: String) {
        val current = beacon.value ?: return
        viewModelScope.launch {
            repository.saveBeacon(current, name.ifBlank { "My Beacon" })
            saved.value = true
        }
    }
}
