package com.mr.drive.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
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
import com.mr.drive.settings.Link
import com.mr.drive.settings.Protocol
import com.mr.drive.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ConnectionForegroundService : Service() {
    companion object { const val ACTION_CONNECT_NOW = "com.mr.drive.CONNECT_NOW" }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val repo by lazy { SettingsRepository.get(this) }
    private var usb: UsbConnectionManager? = null
    private var bt: BluetoothLink? = null
    private var wifi: WifiLink? = null
    private var p2p: WifiDirectManager? = null
    private var pill: FloatingPill? = null
    private var watchdog: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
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
            .setContentText("Ready for your phone")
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
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MRDrive:link").apply { acquire() }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureStarted()
        if (intent?.action == ACTION_CONNECT_NOW) scope.launch { restart("Connect now pressed") }
        if (repo.state.value.floatingPill) pill = (pill ?: FloatingPill(this)).also { it.show() } else pill?.hide()
        return START_STICKY
    }

    private fun ensureStarted() {
        if (started) return
        started = true
        Diag.log("SVC", "service started")
        ConnectionHub.update { it.copy(serviceRunning = true) }
        scope.launch { restart("service start") }
        // Re-arm discovery whenever the phone type or connection choice changes.
        scope.launch {
            repo.state.map { it.protocol to it.link }.distinctUntilChanged().drop(1).collect { restart("selection changed") }
        }
        // Watchdog: every 2 s re-arm listeners, rescan USB and recover from error states.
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

    @Synchronized
    private fun restart(reason: String) {
        Diag.log("SVC", "restart: $reason")
        SessionManager.stop(reason)
        usb?.stop(); wifi?.stop(); bt?.stop(); p2p?.stop()
        usb = null; wifi = null; bt = null; p2p = null
        ConnectionHub.reset("Searching for your phone")
        val s = repo.state.value
        when (s.link) {
            Link.USB -> usb = UsbConnectionManager(this, scope) { repo.state.value }.also { it.start() }
            Link.BLUETOOTH ->
                if (s.protocol != Protocol.CARPLAY) {
                    p2p = WifiDirectManager(this).also { it.start() }
                    wifi = WifiLink(this, scope) { repo.state.value }.also { it.start() }
                    bt = BluetoothLink(this, scope).also { it.start() }
                } else {
                    ConnectionHub.update { it.copy(detail = "Wireless CarPlay needs Apple MFi hardware. Choose USB with a CarPlay adapter.") }
                }
        }
    }

    override fun onDestroy() {
        watchdog?.cancel()
        usb?.stop(); wifi?.stop(); bt?.stop(); p2p?.stop(); pill?.hide()
        SessionManager.stop("service stopped")
        ConnectionHub.update { it.copy(serviceRunning = false) }
        runCatching { wakeLock?.release() }
        scope.cancel()
        super.onDestroy()
    }
}
