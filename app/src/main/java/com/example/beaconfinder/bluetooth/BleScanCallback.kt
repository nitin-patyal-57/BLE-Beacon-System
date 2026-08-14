package com.example.beaconfinder.bluetooth

import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult

/**
 * Thin adapter from Android's [ScanCallback] to a plain listener interface,
 * so [BleScanner] doesn't need to extend a framework class directly.
 */
class BleScanCallback(private val listener: Listener) : ScanCallback() {

    interface Listener {
        fun onResult(result: ScanResult)
        fun onBatchResults(results: List<ScanResult>)
        fun onScanFailed(errorCode: Int)
    }

    override fun onScanResult(callbackType: Int, result: ScanResult) {
        listener.onResult(result)
    }

    override fun onBatchScanResults(results: MutableList<ScanResult>) {
        listener.onBatchResults(results)
    }

    override fun onScanFailed(errorCode: Int) {
        listener.onScanFailed(errorCode)
    }
}
