package com.mr.drive.permissions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

object PermissionManager {
    /** Permission groups relevant for the running API level (28-35). */
    fun groups(): List<Pair<String, List<String>>> = buildList {
        if (Build.VERSION.SDK_INT >= 31) add("Bluetooth" to listOf(
            Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_ADVERTISE))
        add("Wi-Fi & Location" to buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.NEARBY_WIFI_DEVICES)
        })
        add("Microphone" to listOf(Manifest.permission.RECORD_AUDIO))
        if (Build.VERSION.SDK_INT >= 33) add("Notifications" to listOf(Manifest.permission.POST_NOTIFICATIONS))
    }

    fun missing(ctx: Context): List<String> = groups().flatMap { it.second }.filter {
        ContextCompat.checkSelfPermission(ctx, it) != PackageManager.PERMISSION_GRANTED
    }

    fun overlayGranted(ctx: Context) = Settings.canDrawOverlays(ctx)

    fun overlayIntent(ctx: Context) =
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))
}
