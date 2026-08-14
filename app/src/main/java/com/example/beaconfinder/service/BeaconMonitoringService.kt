package com.example.beaconfinder.service

import android.content.Intent
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.example.beaconfinder.BeaconFinderApp
import com.example.beaconfinder.notification.BeaconNotificationManager
import com.example.beaconfinder.permissions.PermissionManager
import kotlinx.coroutines.launch

/**
 * Keeps scanning for saved beacons while the app is backgrounded. Shares the
 * same [com.example.beaconfinder.bluetooth.BleScanner] /
 * [com.example.beaconfinder.repository.BeaconRepository] instances as the
 * foreground UI (via [BeaconFinderApp]), so there is only ever one active
 * BLE scan session running at a time.
 */
class BeaconMonitoringService : LifecycleService() {

    private val app by lazy { application as BeaconFinderApp }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        startForeground(
            BeaconNotificationManager.MONITORING_SERVICE_NOTIFICATION_ID,
            app.notificationManager.buildForegroundServiceNotification("Scanning for saved beacons\u2026")
        )

        val hasPermission = PermissionManager.hasScanPermission(this)
        app.beaconRepository.startScan(hasPermission)

        lifecycleScope.launch {
            app.beaconRepository.savedBeacons.collect { saved ->
                val text = if (saved.isEmpty()) {
                    "No saved beacons to monitor"
                } else {
                    "Monitoring ${saved.size} beacon${if (saved.size == 1) "" else "s"}"
                }
                startForeground(
                    BeaconNotificationManager.MONITORING_SERVICE_NOTIFICATION_ID,
                    app.notificationManager.buildForegroundServiceNotification(text)
                )
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        app.beaconRepository.stopScan()
        app.notificationManager.cancelServiceNotification()
        super.onDestroy()
    }
}
