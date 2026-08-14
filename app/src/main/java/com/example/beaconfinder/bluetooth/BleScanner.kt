package com.example.beaconfinder.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import com.example.beaconfinder.model.Beacon
import com.example.beaconfinder.model.BleDevice
import com.example.beaconfinder.model.DetectedType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ScannerState {
    IDLE,
    SCANNING,
    BLUETOOTH_DISABLED,
    BLUETOOTH_UNSUPPORTED,
    PERMISSION_DENIED,
    SCAN_FAILED
}

/**
 * Owns the single [android.bluetooth.le.BluetoothLeScanner] session for the
 * whole app. Both the foreground UI and `BeaconMonitoringService` share this
 * one instance (via `BeaconFinderApp`) rather than each running their own
 * scan, so there is never more than one active BLE scan at a time.
 *
 * This does NOT simply surface every Bluetooth device: [recognizedBeacons]
 * only ever contains advertisements that parsed as a valid iBeacon or
 * Eddystone frame. [allDevices] carries everything, for Debug only.
 */
class BleScanner(context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.applicationContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _state = MutableStateFlow(ScannerState.IDLE)
    val state: StateFlow<ScannerState> = _state.asStateFlow()

    private val _allDevices = MutableStateFlow<List<BleDevice>>(emptyList())
    val allDevices: StateFlow<List<BleDevice>> = _allDevices.asStateFlow()

    private val _recognizedBeacons = MutableStateFlow<List<Beacon>>(emptyList())
    val recognizedBeacons: StateFlow<List<Beacon>> = _recognizedBeacons.asStateFlow()

    private var callback: BleScanCallback? = null
    private var scanning = false

    fun isBluetoothSupported(): Boolean = adapter != null
    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true
    fun isScanning(): Boolean = scanning

    @SuppressLint("MissingPermission")
    fun start(hasPermission: Boolean) {
        if (scanning) return

        if (!isBluetoothSupported()) {
            _state.value = ScannerState.BLUETOOTH_UNSUPPORTED
            return
        }
        if (!isBluetoothEnabled()) {
            _state.value = ScannerState.BLUETOOTH_DISABLED
            return
        }
        if (!hasPermission) {
            _state.value = ScannerState.PERMISSION_DENIED
            return
        }

        val leScanner = adapter?.bluetoothLeScanner
        if (leScanner == null) {
            _state.value = ScannerState.SCAN_FAILED
            return
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        val cb = BleScanCallback(object : BleScanCallback.Listener {
            override fun onResult(result: ScanResult) = handleResult(result)
            override fun onBatchResults(results: List<ScanResult>) = results.forEach(::handleResult)
            override fun onScanFailed(errorCode: Int) {
                scanning = false
                _state.value = ScannerState.SCAN_FAILED
            }
        })
        callback = cb

        try {
            leScanner.startScan(null, settings, cb)
            scanning = true
            _state.value = ScannerState.SCANNING
        } catch (_: SecurityException) {
            _state.value = ScannerState.PERMISSION_DENIED
        }
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        if (!scanning) return
        try {
            adapter?.bluetoothLeScanner?.stopScan(callback)
        } catch (_: SecurityException) {
            // Permission was revoked mid-scan - nothing more we can do.
        } finally {
            scanning = false
            callback = null
            if (_state.value == ScannerState.SCANNING) _state.value = ScannerState.IDLE
        }
    }

    fun clearAll() {
        _allDevices.value = emptyList()
        _recognizedBeacons.value = emptyList()
    }

    private fun handleResult(result: ScanResult) {
        val address = result.device?.address ?: return
        val now = System.currentTimeMillis()
        val advertisement = BleAdvertisementParser.parse(result.scanRecord)

        val iBeaconData = IBeaconParser.parse(advertisement)
        val eddystoneData = if (iBeaconData == null) EddystoneParser.parse(advertisement) else null

        val detectedType = when {
            iBeaconData != null -> DetectedType.IBEACON
            eddystoneData != null -> DetectedType.EDDYSTONE
            else -> DetectedType.UNKNOWN
        }

        val debugDevice = BleDevice(
            address = address,
            deviceName = advertisement.deviceName,
            rssi = result.rssi,
            lastSeenMillis = now,
            advertisement = advertisement,
            detectedType = detectedType
        )
        _allDevices.value = (_allDevices.value.filterNot { it.address == address } + debugDevice)
            .sortedByDescending { it.lastSeenMillis }
            .take(200)

        val beacon: Beacon = when {
            iBeaconData != null -> Beacon.IBeacon(
                address = address,
                deviceName = advertisement.deviceName,
                rssi = result.rssi,
                lastSeenMillis = now,
                advertisement = advertisement,
                data = iBeaconData
            )
            eddystoneData != null -> Beacon.Eddystone(
                address = address,
                deviceName = advertisement.deviceName,
                rssi = result.rssi,
                lastSeenMillis = now,
                advertisement = advertisement,
                data = eddystoneData
            )
            else -> return
        }

        val updated = _recognizedBeacons.value.associateBy { it.identityKey }.toMutableMap()
        updated[beacon.identityKey] = beacon
        _recognizedBeacons.value = updated.values.sortedByDescending { it.rssi }
    }
}
