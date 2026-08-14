package com.example.beaconfinder.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.beaconfinder.permissions.PermissionManager
import com.example.beaconfinder.repository.BeaconRepository
import com.example.beaconfinder.repository.SettingsRepository
import com.example.beaconfinder.repository.ThemeMode
import com.example.beaconfinder.service.BeaconMonitoringService
import com.example.beaconfinder.ui.common.SimpleViewModelFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsRepository: SettingsRepository,
    repository: BeaconRepository,
    onOpenDebug: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: SettingsViewModel = viewModel(
        factory = SimpleViewModelFactory { SettingsViewModel(settingsRepository) }
    )
    val settings by viewModel.settings.collectAsState()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setBackgroundMonitoringEnabled(true)
            startMonitoringService(context)
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Settings") }) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            SectionHeader("Bluetooth")
            Text(
                "Beacon Finder uses BLE scanning to detect iBeacon and Eddystone " +
                    "advertisements. No internet connection is required.",
                style = MaterialTheme.typography.bodyMedium
            )

            SectionHeader("Notifications")
            SettingsSwitchRow(
                label = "Beacon Notifications",
                checked = settings.notificationsEnabled,
                onCheckedChange = { viewModel.setNotificationsEnabled(it) }
            )

            SectionHeader("Background Monitoring")
            SettingsSwitchRow(
                label = "Background Monitoring",
                checked = settings.backgroundMonitoringEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        val needsNotificationPermission =
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !PermissionManager.hasNotificationPermission(context)
                        if (needsNotificationPermission) {
                            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.setBackgroundMonitoringEnabled(true)
                            startMonitoringService(context)
                        }
                    } else {
                        viewModel.setBackgroundMonitoringEnabled(false)
                        stopMonitoringService(context)
                    }
                }
            )
            Text(
                "When enabled, Beacon Finder keeps scanning for your saved beacons in a " +
                    "foreground service, even while the app is in the background.",
                style = MaterialTheme.typography.bodyMedium
            )

            SectionHeader("Beacon Detection / RSSI")
            ThresholdSlider(
                label = "Very Near Threshold",
                value = settings.veryNearThreshold,
                range = -80..-30,
                onValueChange = { viewModel.setThresholds(it, settings.nearThreshold, settings.farThreshold) }
            )
            ThresholdSlider(
                label = "Near Threshold",
                value = settings.nearThreshold,
                range = -90..-40,
                onValueChange = { viewModel.setThresholds(settings.veryNearThreshold, it, settings.farThreshold) }
            )
            ThresholdSlider(
                label = "Far Threshold",
                value = settings.farThreshold,
                range = -100..-50,
                onValueChange = { viewModel.setThresholds(settings.veryNearThreshold, settings.nearThreshold, it) }
            )
            ThresholdSlider(
                label = "Out-of-Range Timeout (seconds)",
                value = settings.outOfRangeTimeoutSeconds,
                range = 5..120,
                onValueChange = { viewModel.setOutOfRangeTimeout(it) }
            )
            ThresholdSlider(
                label = "RSSI Smoothing (%)",
                value = (settings.rssiSmoothingAlpha * 100).toInt(),
                range = 5..100,
                onValueChange = { viewModel.setSmoothingAlpha(it / 100f) }
            )

            SectionHeader("Appearance")
            Row(verticalAlignment = Alignment.CenterVertically) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        label = { Text(mode.name) },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }

            SectionHeader("Storage")
            OutlinedButton(onClick = { repository.clearHistoryAsync() }) {
                Text("CLEAR SCAN HISTORY")
            }

            SectionHeader("Advanced")
            OutlinedButton(onClick = onOpenDebug) { Text("OPEN DEBUG VIEWER") }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ThresholdSlider(label: String, value: Int, range: IntRange, onValueChange: (Int) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text("$label: $value", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat()
        )
    }
}

private fun startMonitoringService(context: Context) {
    val intent = Intent(context, BeaconMonitoringService::class.java)
    ContextCompat.startForegroundService(context, intent)
}

private fun stopMonitoringService(context: Context) {
    context.stopService(Intent(context, BeaconMonitoringService::class.java))
}
