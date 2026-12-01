package com.mr.drive.connectivity.wifi

import android.annotation.SuppressLint
import android.content.Context
import android.net.wifi.p2p.WifiP2pManager
import android.os.Looper
import com.mr.drive.core.Diag

/** Creates a Wi-Fi Direct group so the phone can join without infrastructure Wi-Fi. */
@SuppressLint("MissingPermission")
class WifiDirectManager(private val ctx: Context) {
    private val mgr = ctx.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private var channel: WifiP2pManager.Channel? = null

    fun start() {
        val m = mgr ?: run { Diag.log("P2P", "Wi-Fi Direct not supported"); return }
        try {
            val ch = m.initialize(ctx, Looper.getMainLooper(), null)
            channel = ch
            m.createGroup(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    Diag.log("P2P", "group created")
                    m.requestGroupInfo(ch) { g -> if (g != null) Diag.log("P2P", "SSID=${g.networkName}") }
                }
                override fun onFailure(reason: Int) { Diag.log("P2P", "createGroup failed code=$reason") }
            })
        } catch (e: SecurityException) {
            Diag.log("P2P", "missing permission: ${e.message}")
        } catch (e: Exception) {
            Diag.log("P2P", "error: ${e.message}")
        }
    }

    fun stop() {
        val ch = channel ?: return
        runCatching { mgr?.removeGroup(ch, null) }
        runCatching { ch.close() }
        channel = null
    }
}
