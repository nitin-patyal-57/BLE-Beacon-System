package com.example.beaconfinder.ui.monitor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.beaconfinder.repository.BeaconRepository
import com.example.beaconfinder.repository.MonitorState
import com.example.beaconfinder.ui.common.ProximityBadge
import com.example.beaconfinder.ui.common.SimpleViewModelFactory
import com.example.beaconfinder.utils.Proximity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitorScreen(repository: BeaconRepository) {
    val viewModel: MonitorViewModel = viewModel(factory = SimpleViewModelFactory { MonitorViewModel(repository) })
    val monitorStates by viewModel.monitorStates.collectAsState()

    Scaffold(topBar = { TopAppBar(title = { Text("Beacon Monitor") }) }) { padding ->
        val states = monitorStates.values.sortedBy { it.savedBeacon.name }
        if (states.isEmpty()) {
            Box(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Save a beacon to start monitoring it here.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(states, key = { it.savedBeacon.id }) { state -> MonitorCard(state) }
            }
        }
    }
}

@Composable
private fun MonitorCard(state: MonitorState) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (state.proximity == Proximity.OUT_OF_RANGE) "\uD83D\uDD34" else "\uD83D\uDFE2",
                    modifier = Modifier.padding(end = 8.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(state.savedBeacon.name, style = MaterialTheme.typography.titleMedium)
                    Text(state.savedBeacon.type.name.replace('_', ' '), style = MaterialTheme.typography.bodyMedium)
                }
                ProximityBadge(state.proximity)
            }
            Spacer(Modifier.height(12.dp))
            state.savedBeacon.uuid?.let { MonitorRow("UUID", it) }
            if (state.savedBeacon.major != null) MonitorRow("Major", state.savedBeacon.major.toString())
            if (state.savedBeacon.minor != null) MonitorRow("Minor", state.savedBeacon.minor.toString())
            MonitorRow("Current RSSI", "${state.filteredRssi} dBm")
            MonitorRow("Average RSSI", "${state.averageRssi} dBm")
            if (state.strongestRssi != Int.MIN_VALUE) MonitorRow("Strongest RSSI", "${state.strongestRssi} dBm")
            MonitorRow("Detection Count", state.detectionCount.toString())
            MonitorRow("Last Seen", if (state.lastSeenMillis == 0L) "Never" else formatTime(state.lastSeenMillis))
        }
    }
}

@Composable
private fun MonitorRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formatTime(millis: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(millis))
