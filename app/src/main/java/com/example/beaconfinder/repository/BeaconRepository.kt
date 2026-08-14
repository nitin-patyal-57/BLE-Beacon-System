package com.example.beaconfinder.repository

import android.content.Context
import com.example.beaconfinder.bluetooth.BleScanner
import com.example.beaconfinder.bluetooth.ScannerState
import com.example.beaconfinder.data.AppDatabase
import com.example.beaconfinder.model.Beacon
import com.example.beaconfinder.model.BeaconType
import com.example.beaconfinder.model.EddystoneData
import com.example.beaconfinder.model.SavedBeacon
import com.example.beaconfinder.model.ScanHistoryEntry
import com.example.beaconfinder.model.type
import com.example.beaconfinder.notification.BeaconNotificationManager
import com.example.beaconfinder.utils.BeaconStateMachine
import com.example.beaconfinder.utils.Proximity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class MonitorState(
    val savedBeacon: SavedBeacon,
    val liveBeacon: Beacon?,
    val proximity: Proximity,
    val filteredRssi: Int,
    val averageRssi: Int,
    val strongestRssi: Int,
    val detectionCount: Int,
    val lastSeenMillis: Long
)

/**
 * Application-wide coordination point: owns the shared [BleScanner], applies
 * per-beacon RSSI smoothing / proximity classification via [BeaconStateMachine],
 * persists saved beacons and scan history, and fires notifications exactly
 * once per OUT_OF_RANGE -> in-range transition. Used by both the foreground
 * UI ViewModels and `BeaconMonitoringService`.
 */
class BeaconRepository(
    context: Context,
    val scanner: BleScanner,
    private val settingsRepository: SettingsRepository,
    private val notificationManager: BeaconNotificationManager
) {
    private val appContext = context.applicationContext
    private val savedBeaconDao = AppDatabase.getInstance(appContext).savedBeaconDao()
    private val scanHistoryDao = AppDatabase.getInstance(appContext).scanHistoryDao()

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val scannerState: StateFlow<ScannerState> = scanner.state
    val recognizedBeacons: StateFlow<List<Beacon>> = scanner.recognizedBeacons
    val allDevices = scanner.allDevices

    val savedBeacons: StateFlow<List<SavedBeacon>> = savedBeaconDao.observeAll()
        .stateIn(repositoryScope, SharingStarted.Eagerly, emptyList())

    val scanHistory: StateFlow<List<ScanHistoryEntry>> = scanHistoryDao.observeRecent()
        .stateIn(repositoryScope, SharingStarted.Eagerly, emptyList())

    private val stateMachines = mutableMapOf<String, BeaconStateMachine>()
    private var latestSettings: AppSettings = AppSettings()

    private val _monitorStates = MutableStateFlow<Map<String, MonitorState>>(emptyMap())
    val monitorStates: StateFlow<Map<String, MonitorState>> = _monitorStates.asStateFlow()

    init {
        repositoryScope.launch {
            combine(
                savedBeaconDao.observeAll(),
                scanner.recognizedBeacons,
                settingsRepository.settings
            ) { saved, live, settings -> Triple(saved, live, settings) }
                .collect { (saved, live, settings) -> processMonitoring(saved, live, settings) }
        }

        // Periodic sweep so a beacon still ages out to OUT_OF_RANGE even when
        // it simply stops advertising (no new sighting to trigger a re-check).
        repositoryScope.launch {
            while (true) {
                delay(3_000)
                sweepTimeouts()
            }
        }
    }

    private suspend fun processMonitoring(saved: List<SavedBeacon>, live: List<Beacon>, settings: AppSettings) {
        latestSettings = settings
        val liveByKey = live.associateBy { it.identityKey }
        val now = System.currentTimeMillis()
        val updated = mutableMapOf<String, MonitorState>()

        for (savedBeacon in saved) {
            val machine = stateMachines.getOrPut(savedBeacon.id) {
                BeaconStateMachine(settings.rssiSmoothingAlpha.toDouble())
            }
            machine.setSmoothingAlpha(settings.rssiSmoothingAlpha.toDouble())

            val matched = liveByKey[savedBeacon.identityKey]
            val transition = if (matched != null) {
                machine.onAdvertisement(matched.rssi, now, settings.proximityThresholds).also { t ->
                    if (t.shouldNotify && settings.notificationsEnabled) {
                        notificationManager.notifyBeaconReturned(savedBeacon.id, savedBeacon.name, matched)
                    }
                    recordHistory(savedBeacon, matched)
                }
            } else {
                machine.snapshot()
            }

            updated[savedBeacon.id] = MonitorState(
                savedBeacon = savedBeacon,
                liveBeacon = matched,
                proximity = transition.proximity,
                filteredRssi = transition.filteredRssi,
                averageRssi = transition.averageRssi,
                strongestRssi = transition.strongestRssi,
                detectionCount = machine.detectionCountValue(),
                lastSeenMillis = machine.lastSeenMillis
            )
        }
        _monitorStates.value = updated
    }

    private fun sweepTimeouts() {
        val timeoutMillis = latestSettings.outOfRangeTimeoutSeconds * 1000L
        val now = System.currentTimeMillis()
        val current = _monitorStates.value.toMutableMap()
        var changed = false

        for ((id, machine) in stateMachines) {
            val transition = machine.checkTimeout(now, timeoutMillis) ?: continue
            val existing = current[id] ?: continue
            current[id] = existing.copy(liveBeacon = null, proximity = transition.proximity, filteredRssi = transition.filteredRssi)
            changed = true
        }
        if (changed) _monitorStates.value = current
    }

    private suspend fun recordHistory(savedBeacon: SavedBeacon, beacon: Beacon) {
        scanHistoryDao.insert(
            ScanHistoryEntry(
                timestamp = System.currentTimeMillis(),
                beaconName = savedBeacon.name,
                beaconType = savedBeacon.type,
                rssi = beacon.rssi,
                uuid = savedBeacon.uuid,
                major = savedBeacon.major,
                minor = savedBeacon.minor
            )
        )
    }

    fun startScan(hasPermission: Boolean) = scanner.start(hasPermission)
    fun stopScan() = scanner.stop()

    suspend fun saveBeacon(beacon: Beacon, name: String) {
        val entity = when (beacon) {
            is Beacon.IBeacon -> SavedBeacon(
                id = UUID.randomUUID().toString(),
                name = name,
                type = BeaconType.IBEACON,
                uuid = beacon.data.uuid,
                major = beacon.data.major,
                minor = beacon.data.minor,
                manufacturerDataHex = beacon.advertisement.rawHex,
                createdAt = System.currentTimeMillis()
            )
            is Beacon.Eddystone -> {
                val data = beacon.data
                SavedBeacon(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    type = beacon.type,
                    namespace = (data as? EddystoneData.Uid)?.namespace,
                    instance = (data as? EddystoneData.Uid)?.instance,
                    url = (data as? EddystoneData.Url)?.url,
                    deviceAddress = if (data is EddystoneData.Tlm) beacon.address else null,
                    manufacturerDataHex = beacon.advertisement.rawHex,
                    createdAt = System.currentTimeMillis()
                )
            }
        }
        savedBeaconDao.insert(entity)
    }

    suspend fun deleteSavedBeacon(id: String) {
        savedBeaconDao.deleteById(id)
        stateMachines.remove(id)
        _monitorStates.value = _monitorStates.value - id
    }

    suspend fun clearScanHistory() = scanHistoryDao.clear()

    /** Fire-and-forget wrapper for callers (Compose click handlers) that can't call suspend functions directly. */
    fun clearHistoryAsync() {
        repositoryScope.launch { clearScanHistory() }
    }
}
