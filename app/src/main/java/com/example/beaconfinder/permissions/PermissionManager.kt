package com.example.beaconfinder.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Central place for "what permissions does this OS version need" logic, so
 * the rest of the app never has to special-case SDK levels itself.
 */
object PermissionManager {

    /** Permissions required to start a BLE scan on the current device. */
    fun requiredScanPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    /** Permission required to post notifications; empty before API 33 (granted by default there). */
    fun requiredNotificationPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyArray()
        }

    /** Everything the welcome flow should ask for up front. */
    fun allRequiredPermissions(): Array<String> =
        (requiredScanPermissions().toList() + requiredNotificationPermissions().toList())
            .distinct()
            .toTypedArray()

    fun hasScanPermission(context: Context): Boolean =
        requiredScanPermissions().all { hasPermission(context, it) }

    fun hasNotificationPermission(context: Context): Boolean =
        requiredNotificationPermissions().all { hasPermission(context, it) }

    fun hasAllRequiredPermissions(context: Context): Boolean =
        allRequiredPermissions().all { hasPermission(context, it) }

    private fun hasPermission(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
