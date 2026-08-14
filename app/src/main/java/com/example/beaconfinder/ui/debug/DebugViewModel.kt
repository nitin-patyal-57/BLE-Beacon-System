package com.example.beaconfinder.ui.debug

import androidx.lifecycle.ViewModel
import com.example.beaconfinder.model.BleDevice
import com.example.beaconfinder.repository.BeaconRepository
import kotlinx.coroutines.flow.StateFlow

class DebugViewModel(private val repository: BeaconRepository) : ViewModel() {
    val allDevices: StateFlow<List<BleDevice>> = repository.allDevices

    fun clear() = repository.scanner.clearAll()
}
