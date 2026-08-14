package com.example.beaconfinder.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.beaconfinder.model.Beacon
import com.example.beaconfinder.model.EddystoneData

@Composable
fun BeaconTypeIcon(beacon: Beacon, modifier: Modifier = Modifier) {
    val icon = when (beacon) {
        is Beacon.IBeacon -> Icons.Filled.Sensors
        is Beacon.Eddystone -> when (beacon.data) {
            is EddystoneData.Url -> Icons.Filled.Language
            else -> Icons.Filled.Sensors
        }
    }
    Icon(icon, contentDescription = null, modifier = modifier, tint = MaterialTheme.colorScheme.primary)
}
