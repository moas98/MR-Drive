package com.mr.drive.connectivity.wifi

import com.mr.drive.core.ConnectionHub
import com.mr.drive.core.Diag
import com.mr.drive.core.LinkState
import com.mr.drive.protocol.ProjectionSession
import com.mr.drive.protocol.SessionManager
import com.mr.drive.protocol.SocketTransport
import com.mr.drive.settings.DriveSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket

/** TCP listener on the wireless Android Auto port. Works over SoftAP, Wi-Fi Direct or LAN. */
class WifiLink(private val context: android.content.Context, private val scope: CoroutineScope, private val settings: () -> DriveSettings) {
    companion object { const val PORT = 5288 }
    private var job: Job? = null
    @Volatile private var server: ServerSocket? = null

    fun ensureAlive() { if (job?.isActive != true) start() }

    fun start() {
        job = scope.launch(Dispatchers.IO) {
            while (isActive) {
                try {
                    val s = ServerSocket()
                    s.reuseAddress = true
                    s.bind(InetSocketAddress(PORT))
                    server = s
                    Diag.log("WIFI", "TCP :$PORT listening")
                    while (isActive) {
                        val c = s.accept()
                        c.tcpNoDelay = true
                        val host = c.inetAddress?.hostAddress ?: "phone"
                        Diag.log("WIFI", "phone connected $host")
                        ConnectionHub.update { it.copy(state = LinkState.WIFI, transport = "Wi-Fi TCP", device = host) }
                        SessionManager.begin(ProjectionSession(context, SocketTransport(c), ProjectionSession.Mode.AAP, settings(), scope, host))
                    }
                } catch (e: IOException) {
                    if (isActive) { Diag.log("WIFI", "listener error: ${e.message}"); delay(1000) }
                }
            }
        }
    }

    fun stop() { job?.cancel(); runCatching { server?.close() } }
}
