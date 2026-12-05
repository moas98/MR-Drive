package com.mr.drive.connectivity.usb

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.mr.drive.core.ConnectionHub
import com.mr.drive.core.Diag
import com.mr.drive.core.LinkState
import com.mr.drive.protocol.ProjectionSession
import com.mr.drive.protocol.SessionManager
import com.mr.drive.settings.DriveSettings
import com.mr.drive.settings.Protocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

class UsbConnectionManager(
    private val ctx: Context,
    private val scope: CoroutineScope,
    private val settings: () -> DriveSettings
) {
    private enum class Kind { AOA, PHONE, APPLE, DONGLE }

    companion object {
        const val ACTION_PERM = "com.mr.drive.USB_PERMISSION"
        private const val VID_GOOGLE = 0x18D1
        private const val VID_APPLE = 0x05AC
        private const val VID_CARLINKIT = 0x1314
        private val PHONE_VENDORS = setOf(0x18D1, 0x04E8, 0x2717, 0x12D1, 0x22D9, 0x22B8, 0x054C, 0x1004, 0x0BB4)
    }

    private val usb = ctx.getSystemService(Context.USB_SERVICE) as UsbManager
    private val seen: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val connecting = AtomicBoolean(false)
    @Volatile private var activeName: String? = null
    private var registered = false

    private fun Intent.usbDevice(): UsbDevice? =
        if (Build.VERSION.SDK_INT >= 33) getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        else @Suppress("DEPRECATION") getParcelableExtra(UsbManager.EXTRA_DEVICE)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val d = i.usbDevice()
            when (i.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> d?.let { handle(it) }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> d?.let {
                    seen.remove(it.deviceName)
                    if (it.deviceName == activeName) SessionManager.stop("USB unplugged")
                }
                ACTION_PERM -> if (d != null) {
                    if (i.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) connect(d)
                    else Diag.log("USB", "permission denied for ${d.deviceName}")
                }
            }
        }
    }

    fun start() {
        if (!registered) {
            val f = IntentFilter().apply {
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
                addAction(ACTION_PERM)
            }
            ContextCompat.registerReceiver(ctx, receiver, f, ContextCompat.RECEIVER_NOT_EXPORTED)
            registered = true
        }
        rescan()
    }

    fun stop() {
        if (registered) { runCatching { ctx.unregisterReceiver(receiver) }; registered = false }
    }

    /** Called by the watchdog so a missed broadcast never leaves a plugged phone undetected. */
    fun rescan() {
        val st = ConnectionHub.state.value.state
        if (activeName != null || (st != LinkState.IDLE && st != LinkState.USB)) return
        usb.deviceList.values.forEach { handle(it) }
    }

    private fun classify(d: UsbDevice): Kind? = when {
        d.vendorId == VID_CARLINKIT -> Kind.DONGLE
        d.vendorId == VID_APPLE -> Kind.APPLE
        d.vendorId == VID_GOOGLE && d.productId in 0x2D00..0x2D05 -> Kind.AOA
        d.vendorId in PHONE_VENDORS -> Kind.PHONE
        else -> null
    }

    private fun handle(d: UsbDevice) {
        val kind = classify(d) ?: return
        val proto = settings().protocol
        if (proto == Protocol.CARPLAY && (kind == Kind.PHONE || kind == Kind.AOA)) {
            ConnectionHub.update { it.copy(state = LinkState.USB, detail = "You chose Apple CarPlay but an Android phone is plugged in. Change phone type.") }
            return
        }
        if (proto == Protocol.ANDROID_AUTO && kind == Kind.APPLE) {
            ConnectionHub.update { it.copy(state = LinkState.USB, detail = "You chose Android Auto but an iPhone is plugged in. Change phone type.") }
            return
        }
        if (!seen.add(d.deviceName)) return
        Diag.log("USB", "device ${d.deviceName} vid=%04X pid=%04X".format(d.vendorId, d.productId))
        ConnectionHub.update { it.copy(state = LinkState.USB, transport = "USB", device = d.productName ?: d.deviceName, detail = "USB device attached") }
        if (usb.hasPermission(d)) { connect(d); return }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val pi = PendingIntent.getBroadcast(ctx, 0, Intent(ACTION_PERM).setPackage(ctx.packageName), flags)
        usb.requestPermission(d, pi)
    }

    private fun connect(d: UsbDevice) {
        val kind = classify(d) ?: return
        scope.launch(Dispatchers.IO) {
            if (!connecting.compareAndSet(false, true)) return@launch
            try {
                val conn = usb.openDevice(d)
                if (conn == null) { Diag.log("USB", "openDevice failed"); seen.remove(d.deviceName); return@launch }
                when (kind) {
                    Kind.APPLE -> {
                        conn.close()
                        ConnectionHub.update { it.copy(state = LinkState.USB, device = "iPhone",
                            detail = "iPhone detected. Native CarPlay needs Apple MFi authentication; use a CarPlay USB adapter.") }
                    }
                    Kind.PHONE -> {
                        ConnectionHub.update { it.copy(state = LinkState.AOAP, detail = "Switching phone to accessory mode") }
                        val ok = AoapSwitcher.switch(conn)
                        conn.close()
                        if (!ok) ConnectionHub.reset("Phone does not support accessory mode")
                        else Diag.log("AOAP", "switch sent, waiting for re-enumeration")
                    }
                    Kind.AOA, Kind.DONGLE -> {
                        val t = openTransport(d, conn)
                        if (t == null) { conn.close(); seen.remove(d.deviceName); Diag.log("USB", "no bulk interface"); return@launch }
                        activeName = d.deviceName
                        val mode = if (kind == Kind.AOA) ProjectionSession.Mode.AAP else ProjectionSession.Mode.DONGLE
                        SessionManager.begin(ProjectionSession(t, mode, settings(), scope,
                            d.productName ?: "USB device") { activeName = null; seen.remove(d.deviceName) })
                    }
                }
            } catch (e: Exception) {
                Diag.log("USB", "connect error: ${e.message}")
                seen.remove(d.deviceName)
                ConnectionHub.reset("USB error")
            } finally { connecting.set(false) }
        }
    }

    private fun openTransport(d: UsbDevice, conn: android.hardware.usb.UsbDeviceConnection): UsbBulkTransport? {
        for (i in 0 until d.interfaceCount) {
            val itf = d.getInterface(i)
            var inE: UsbEndpoint? = null
            var outE: UsbEndpoint? = null
            for (e in 0 until itf.endpointCount) {
                val ep = itf.getEndpoint(e)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                    if (ep.direction == UsbConstants.USB_DIR_IN) inE = ep else outE = ep
                }
            }
            if (inE != null && outE != null && conn.claimInterface(itf, true))
                return UsbBulkTransport(conn, itf, inE, outE, "USB ${d.deviceName}")
        }
        return null
    }
}
