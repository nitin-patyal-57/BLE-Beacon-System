package com.example.beaconfinder.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.beaconfinder.MainActivity
import com.example.beaconfinder.R
import com.example.beaconfinder.model.Beacon
import com.example.beaconfinder.model.BeaconType
import com.example.beaconfinder.model.type
import com.example.beaconfinder.permissions.PermissionManager

class BeaconNotificationManager(private val context: Context) {

    companion object {
        const val CHANNEL_BEACON_DETECTION = "beacon_detection"
        const val CHANNEL_MONITORING_SERVICE = "monitoring_service"
        const val MONITORING_SERVICE_NOTIFICATION_ID = 1001
        private const val BEACON_DETECTED_BASE_ID = 2000
    }

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val detectionChannel = NotificationChannel(
            CHANNEL_BEACON_DETECTION,
            context.getString(R.string.notification_channel_beacon_detection),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_beacon_detection_desc)
        }

        val serviceChannel = NotificationChannel(
            CHANNEL_MONITORING_SERVICE,
            context.getString(R.string.notification_channel_monitoring_service),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notification_channel_monitoring_service_desc)
        }

        manager.createNotificationChannel(detectionChannel)
        manager.createNotificationChannel(serviceChannel)
    }

    fun buildForegroundServiceNotification(statusText: String): Notification {
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, CHANNEL_MONITORING_SERVICE)
            .setContentTitle("Beacon monitoring active")
            .setContentText(statusText)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    /** Fires exactly once per OUT_OF_RANGE -> in-range transition; never on every advertisement. */
    fun notifyBeaconReturned(savedBeaconId: String, name: String, beacon: Beacon) {
        if (!hasNotificationPermission()) return

        val typeLabel = when (beacon.type) {
            BeaconType.IBEACON -> "iBeacon"
            BeaconType.EDDYSTONE_UID -> "Eddystone UID"
            BeaconType.EDDYSTONE_URL -> "Eddystone URL"
            BeaconType.EDDYSTONE_TLM -> "Eddystone TLM"
        }

        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context, savedBeaconId.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_BEACON_DETECTION)
            .setContentTitle("Beacon Detected")
            .setContentText("$name beacon is nearby.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "$name ($typeLabel) is nearby. RSSI: ${beacon.rssi} dBm"
                )
            )
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify(BEACON_DETECTED_BASE_ID + savedBeaconId.hashCode(), notification)
        } catch (_: SecurityException) {
            // Notification permission was revoked between the check above and now - ignore.
        }
    }

    fun cancelServiceNotification() {
        NotificationManagerCompat.from(context).cancel(MONITORING_SERVICE_NOTIFICATION_ID)
    }

    private fun hasNotificationPermission(): Boolean =
        PermissionManager.hasNotificationPermission(context)
}
