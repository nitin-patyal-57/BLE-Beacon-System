package com.example.beaconfinder

import android.app.Application
import com.example.beaconfinder.bluetooth.BleScanner
import com.example.beaconfinder.notification.BeaconNotificationManager
import com.example.beaconfinder.repository.BeaconRepository
import com.example.beaconfinder.repository.SettingsRepository

/**
 * Simple hand-rolled service locator (no DI framework) so the same
 * [BleScanner] / [BeaconRepository] instances are shared between the
 * foreground UI and the background monitoring service.
 */
class BeaconFinderApp : Application() {

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val notificationManager: BeaconNotificationManager by lazy { BeaconNotificationManager(this) }
    val bleScanner: BleScanner by lazy { BleScanner(this) }

    val beaconRepository: BeaconRepository by lazy {
        BeaconRepository(
            context = this,
            scanner = bleScanner,
            settingsRepository = settingsRepository,
            notificationManager = notificationManager
        )
    }
}
