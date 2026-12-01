package com.mr.drive.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.mr.drive.MainActivity
import com.mr.drive.R
import com.mr.drive.connectivity.bluetooth.BluetoothLink
import com.mr.drive.connectivity.usb.UsbConnectionManager
import com.mr.drive.connectivity.wifi.WifiDirectManager
import com.mr.drive.connectivity.wifi.WifiLink
import com.mr.drive.core.ConnectionHub
import com.mr.drive.core.Diag
import com.mr.drive.core.LinkState
import com.mr.drive.protocol.SessionManager
import com.mr.drive.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ConnectionForegroundService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var usb: UsbConnectionManager? = null
    private var bt: BluetoothLink? = null
    private var wifi: WifiLink? = null
    private var p2p: WifiDirectManager? = null
    private var pill: FloatingPill? = null
    private var watchdog: Job? = null
    private var started = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("mr_drive", "MR-Drive connection", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, "mr_drive")
            .setSmallIcon(R.drawable.mr_drive_logo)
            .setContentTitle("MR-Drive")
            .setContentText("Waiting for your phone")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
            else startForeground(1, n)
        } catch (e: Exception) {
            Diag.log("SVC", "startForeground failed: ${e.message}")
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureStarted()
        if (SettingsRepository.get(this).state.value.floatingPill) {
            pill = (pill ?: FloatingPill(this)).also { it.show() }
        } else pill?.hide()
        return START_STICKY
    }

    private fun ensureStarted() {
        if (started) return
        started = true
        Diag.log("SVC", "service started")
        ConnectionHub.update { it.copy(serviceRunning = true) }
        val settings = { SettingsRepository.get(this).state.value }
        usb = UsbConnectionManager(this, scope).also { it.start() }
        wifi = WifiLink(scope, settings).also { it.start() }
        bt = BluetoothLink(this, scope).also { it.start() }
        p2p = WifiDirectManager(this).also { it.start() }
        // Watchdog: every 2 s re-arm listeners, rescan USB, and recover from error states.
        watchdog = scope.launch {
            while (isActive) {
                delay(2000)
                if (ConnectionHub.state.value.state == LinkState.ERROR) ConnectionHub.reset("Recovered from error")
                wifi?.ensureAlive()
                bt?.ensureAlive()
                usb?.rescan()
            }
        }
    }

    override fun onDestroy() {
        watchdog?.cancel()
        usb?.stop(); wifi?.stop(); bt?.stop(); p2p?.stop(); pill?.hide()
        SessionManager.stop("service stopped")
        ConnectionHub.update { it.copy(serviceRunning = false) }
        scope.cancel()
        super.onDestroy()
    }
}
