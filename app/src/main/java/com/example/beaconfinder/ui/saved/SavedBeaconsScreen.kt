package com.example.beaconfinder.ui.saved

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.beaconfinder.model.SavedBeacon
import com.example.beaconfinder.repository.BeaconRepository
import com.example.beaconfinder.ui.common.ProximityBadge
import com.example.beaconfinder.ui.common.SimpleViewModelFactory
import com.example.beaconfinder.utils.Proximity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedBeaconsScreen(repository: BeaconRepository, onOpenMonitor: () -> Unit) {
    val viewModel: SavedBeaconsViewModel = viewModel(
        factory = SimpleViewModelFactory { SavedBeaconsViewModel(repository) }
    )
    val savedBeacons by viewModel.savedBeacons.collectAsState()
    val monitorStates by viewModel.monitorStates.collectAsState()
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { TopAppBar(title = { Text("Saved Beacons") }) }) { padding ->
        if (savedBeacons.isEmpty()) {
            Box(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No saved beacons yet. Save one from the Beacon Finder screen.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(savedBeacons, key = { it.id }) { saved ->
                    val proximity = monitorStates[saved.id]?.proximity ?: Proximity.OUT_OF_RANGE
                    SavedBeaconCard(
                        saved = saved,
                        proximity = proximity,
                        onDelete = { pendingDeleteId = saved.id },
                        onMonitor = onOpenMonitor
                    )
                }
            }
        }
    }

    pendingDeleteId?.let { id ->
        val name = savedBeacons.firstOrNull { it.id == id }?.name ?: "this beacon"
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Delete Beacon") },
            text = { Text("Remove \"$name\" from your saved beacons? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(id)
                    pendingDeleteId = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteId = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SavedBeaconCard(
    saved: SavedBeacon,
    proximity: Proximity,
    onDelete: () -> Unit,
    onMonitor: () -> Unit
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(saved.name, style = MaterialTheme.typography.titleMedium)
                    Text(saved.type.name.replace('_', ' '), style = MaterialTheme.typography.bodyMedium)
                }
                ProximityBadge(proximity)
            }
            if (saved.major != null || saved.minor != null) {
                Spacer(Modifier.height(4.dp))
                Text("Major: ${saved.major ?: "-"}   Minor: ${saved.minor ?: "-"}", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onMonitor, modifier = Modifier.weight(1f)) { Text("MONITOR") }
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) { Text("DELETE") }
            }
        }
    }
}
