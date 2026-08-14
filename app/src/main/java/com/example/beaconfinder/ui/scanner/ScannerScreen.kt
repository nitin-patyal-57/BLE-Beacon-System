package com.example.beaconfinder.ui.scanner

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.beaconfinder.bluetooth.ScannerState
import com.example.beaconfinder.model.Beacon
import com.example.beaconfinder.model.EddystoneData
import com.example.beaconfinder.permissions.PermissionManager
import com.example.beaconfinder.repository.BeaconRepository
import com.example.beaconfinder.repository.SettingsRepository
import com.example.beaconfinder.ui.common.BeaconTypeIcon
import com.example.beaconfinder.ui.common.ProximityBadge
import com.example.beaconfinder.ui.common.SimpleViewModelFactory
import com.example.beaconfinder.utils.Proximity
import com.example.beaconfinder.utils.ProximityUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    repository: BeaconRepository,
    settingsRepository: SettingsRepository,
    onBeaconClick: (String) -> Unit,
    onOpenDebug: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: ScannerViewModel = viewModel(
        factory = SimpleViewModelFactory { ScannerViewModel(repository, settingsRepository) }
    )

    val scannerState by viewModel.scannerState.collectAsState()
    val beacons by viewModel.recognizedBeacons.collectAsState()
    val thresholds by viewModel.thresholds.collectAsState()

    var hasScanPermission by remember { mutableStateOf(PermissionManager.hasScanPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasScanPermission = results.values.all { it }
        if (hasScanPermission) viewModel.startScan(true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Beacon Finder") },
                actions = {
                    IconButton(onClick = onOpenDebug) {
                        Icon(Icons.Filled.BugReport, contentDescription = "Debug")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            StatusRow(scannerState = scannerState)

            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    modifier = Modifier.weight(1f),
                    enabled = scannerState != ScannerState.SCANNING,
                    onClick = {
                        if (!hasScanPermission) {
                            permissionLauncher.launch(PermissionManager.requiredScanPermissions())
                        } else {
                            viewModel.startScan(true)
                        }
                    }
                ) { Text("START SCAN") }

                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    enabled = scannerState == ScannerState.SCANNING,
                    onClick = { viewModel.stopScan() }
                ) { Text("STOP SCAN") }
            }

            Spacer(Modifier.height(16.dp))
            Text("Beacons Found: ${beacons.size}", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            when {
                scannerState == ScannerState.BLUETOOTH_DISABLED ->
                    InlineMessage("Bluetooth is disabled. Enable Bluetooth to scan for beacons.")
                scannerState == ScannerState.BLUETOOTH_UNSUPPORTED ->
                    InlineMessage("This device does not support Bluetooth Low Energy.")
                scannerState == ScannerState.PERMISSION_DENIED ->
                    InlineMessage("Bluetooth permission is required to scan for beacons.")
                scannerState == ScannerState.SCAN_FAILED ->
                    InlineMessage("Scanning failed to start. Try again.")
                beacons.isEmpty() ->
                    InlineMessage("No BLE beacons found nearby.")
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(beacons, key = { it.identityKey }) { beacon ->
                            BeaconCard(
                                beacon = beacon,
                                proximity = ProximityUtils.classify(beacon.rssi, thresholds),
                                onClick = { onBeaconClick(beacon.identityKey) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusRow(scannerState: ScannerState) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column {
            Text("Bluetooth", style = MaterialTheme.typography.labelSmall)
            Text(
                if (scannerState == ScannerState.BLUETOOTH_DISABLED) "DISABLED" else "CONNECTED",
                style = MaterialTheme.typography.bodyLarge
            )
        }
        Column {
            Text("Scanner", style = MaterialTheme.typography.labelSmall)
            Text(
                if (scannerState == ScannerState.SCANNING) "SCANNING" else "NOT SCANNING",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun InlineMessage(message: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun BeaconCard(beacon: Beacon, proximity: Proximity, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            BeaconTypeIcon(beacon = beacon, modifier = Modifier.height(36.dp).width(36.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(beaconTitle(beacon), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(beaconSubtitle(beacon), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(2.dp))
                Text("RSSI: ${beacon.rssi} dBm", style = MaterialTheme.typography.bodyMedium)
            }
            ProximityBadge(proximity)
        }
    }
}

private fun beaconTitle(beacon: Beacon): String = when (beacon) {
    is Beacon.IBeacon -> beacon.deviceName?.takeIf { it.isNotBlank() } ?: "iBeacon"
    is Beacon.Eddystone -> when (beacon.data) {
        is EddystoneData.Url -> "Eddystone URL"
        is EddystoneData.Uid -> "Eddystone UID"
        is EddystoneData.Tlm -> "Eddystone TLM"
    }
}

private fun beaconSubtitle(beacon: Beacon): String = when (beacon) {
    is Beacon.IBeacon -> "UUID ${beacon.data.uuid}\nMajor ${beacon.data.major}  Minor ${beacon.data.minor}"
    is Beacon.Eddystone -> when (val data = beacon.data) {
        is EddystoneData.Uid -> "Namespace ${data.namespace}\nInstance ${data.instance}"
        is EddystoneData.Url -> data.url
        is EddystoneData.Tlm -> "Battery ${data.batteryMillivolts} mV  Temp ${data.temperatureCelsius}\u00B0C"
    }
}
