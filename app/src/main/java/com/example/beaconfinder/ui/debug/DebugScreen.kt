package com.example.beaconfinder.ui.debug

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.beaconfinder.model.BleDevice
import com.example.beaconfinder.model.DetectedType
import com.example.beaconfinder.repository.BeaconRepository
import com.example.beaconfinder.ui.common.SimpleViewModelFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugScreen(repository: BeaconRepository, onBack: () -> Unit) {
    val viewModel: DebugViewModel = viewModel(factory = SimpleViewModelFactory { DebugViewModel(repository) })
    val devices by viewModel.allDevices.collectAsState()
    val clipboard = LocalClipboardManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Debug") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    TextButton(onClick = { viewModel.clear() }) { Text("CLEAR") }
                }
            )
        }
    ) { padding ->
        if (devices.isEmpty()) {
            Box(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No BLE advertisements captured yet. Start a scan from the Beacon Finder screen.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
            ) {
                items(devices, key = { it.address }) { device ->
                    DebugDeviceCard(
                        device = device,
                        onCopy = { clipboard.setText(AnnotatedString(debugText(device))) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DebugDeviceCard(device: BleDevice, onCopy: () -> Unit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(device.deviceName ?: "(no name)", style = MaterialTheme.typography.titleMedium)
            Text(device.address, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text("RSSI: ${device.rssi} dBm")
            Text("Detected Type: ${device.detectedType.label()}")
            device.advertisement.txPowerLevel?.let { Text("TX Power: $it dBm") }
            if (device.advertisement.serviceUuids.isNotEmpty()) {
                Text("Service UUIDs: ${device.advertisement.serviceUuids.joinToString()}")
            }
            if (device.advertisement.manufacturerData.isNotEmpty()) {
                Text("Manufacturer Data:")
                device.advertisement.manufacturerData.forEach { (id, bytes) ->
                    Text("  0x${"%04X".format(id)}: ${bytes.joinToString(" ") { "%02X".format(it) }}")
                }
            }
            if (device.advertisement.serviceData.isNotEmpty()) {
                Text("Service Data:")
                device.advertisement.serviceData.forEach { (uuid, bytes) ->
                    Text("  $uuid: ${bytes.joinToString(" ") { "%02X".format(it) }}")
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Raw Advertisement", style = MaterialTheme.typography.labelSmall)
            Text(device.advertisement.rawHex, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onCopy) { Text("COPY DEBUG DATA") }
        }
    }
}

private fun DetectedType.label(): String = when (this) {
    DetectedType.IBEACON -> "iBeacon"
    DetectedType.EDDYSTONE -> "Eddystone"
    DetectedType.UNKNOWN -> "Unknown"
}

private fun debugText(device: BleDevice): String = buildString {
    appendLine("Name: ${device.deviceName ?: "(no name)"}")
    appendLine("Address: ${device.address}")
    appendLine("RSSI: ${device.rssi} dBm")
    appendLine("Detected Type: ${device.detectedType.label()}")
    appendLine("Raw: ${device.advertisement.rawHex}")
}
