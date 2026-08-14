package com.example.beaconfinder.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.beaconfinder.model.Beacon
import com.example.beaconfinder.model.EddystoneData
import com.example.beaconfinder.repository.BeaconRepository
import com.example.beaconfinder.ui.common.SimpleViewModelFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(beaconKey: String, repository: BeaconRepository, onBack: () -> Unit) {
    val viewModel: DetailsViewModel = viewModel(
        factory = SimpleViewModelFactory { DetailsViewModel(repository, beaconKey) }
    )
    val beacon by viewModel.beacon.collectAsState()
    var showSaveDialog by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Beacon Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { padding ->
        val current = beacon
        if (current == null) {
            Box(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("This beacon is no longer in range.")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            DetailRow("Beacon Type", detailsTypeLabel(current))
            current.deviceName?.let { DetailRow("Beacon Name", it) }
            DetailRow("RSSI", "${current.rssi} dBm")
            current.advertisement.txPowerLevel?.let { DetailRow("TX Power", "$it dBm") }

            when (current) {
                is Beacon.IBeacon -> {
                    DetailRow("UUID", current.data.uuid)
                    DetailRow("Major", current.data.major.toString())
                    DetailRow("Minor", current.data.minor.toString())
                }
                is Beacon.Eddystone -> when (val data = current.data) {
                    is EddystoneData.Uid -> {
                        DetailRow("Namespace", data.namespace)
                        DetailRow("Instance", data.instance)
                    }
                    is EddystoneData.Url -> DetailRow("URL", data.url)
                    is EddystoneData.Tlm -> {
                        DetailRow("Battery", "${data.batteryMillivolts} mV")
                        DetailRow("Temperature", "${data.temperatureCelsius} \u00B0C")
                        DetailRow("PDU Count", data.advertisingPduCount.toString())
                        DetailRow("Uptime", "${data.timeSinceBootSeconds} s")
                    }
                }
            }

            if (current.advertisement.serviceUuids.isNotEmpty()) {
                DetailRow("Service UUID", current.advertisement.serviceUuids.joinToString())
            }

            Spacer(Modifier.height(8.dp))
            Text("Raw Advertisement", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(current.advertisement.rawHex, style = MaterialTheme.typography.bodyMedium)

            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { showSaveDialog = true }, modifier = Modifier.weight(1f)) {
                    Text("SAVE BEACON")
                }
                OutlinedButton(
                    onClick = { clipboard.setText(AnnotatedString(current.advertisement.rawHex)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("COPY RAW DATA")
                }
            }
        }

        if (showSaveDialog) {
            SaveBeaconDialog(
                defaultName = current.deviceName ?: detailsTypeLabel(current),
                onDismiss = { showSaveDialog = false },
                onConfirm = { name ->
                    viewModel.save(name)
                    showSaveDialog = false
                    onBack()
                }
            )
        }
    }
}

@Composable
private fun SaveBeaconDialog(defaultName: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf(defaultName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Beacon") },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
        },
        confirmButton = { TextButton(onClick = { onConfirm(name) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 6.dp).fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

private fun detailsTypeLabel(beacon: Beacon): String = when (beacon) {
    is Beacon.IBeacon -> "iBeacon"
    is Beacon.Eddystone -> when (beacon.data) {
        is EddystoneData.Uid -> "Eddystone UID"
        is EddystoneData.Url -> "Eddystone URL"
        is EddystoneData.Tlm -> "Eddystone TLM"
    }
}
