package com.mr.drive.connectivity.usb

import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.SystemClock
import com.mr.drive.core.Diag
import com.mr.drive.protocol.ByteTransport
import java.io.IOException

/**
 * USB bulk transport with recovery for the glitches real AOA links hit in practice: a single
 * stalled or zero-length transfer no longer kills the session. Only a confirmed unplug
 * (device missing from UsbManager's list) or exhausting the retry budget does.
 */
class UsbBulkTransport(
    private val usb: UsbManager,
    private val device: UsbDevice,
    private val conn: UsbDeviceConnection,
    private val iface: UsbInterface,
    private val inEp: UsbEndpoint,
    private val outEp: UsbEndpoint,
    override val label: String
) : ByteTransport {
    private val timeoutMs = 150
    private val maxRetries = 40 // ~6s of transient glitches tolerated before giving up

    private fun stillAttached(): Boolean = usb.deviceList.containsKey(device.deviceName)

    private fun clearHalt(ep: UsbEndpoint) {
        // Standard CLEAR_FEATURE(ENDPOINT_HALT) request; recovers a stalled bulk endpoint
        // without needing to reopen the whole device.
        runCatching { conn.controlTransfer(UsbConstants.USB_DIR_OUT or 0x02 /*recipient=endpoint*/, 1, 0, ep.address, null, 0, 1000) }
    }

    override fun read(buf: ByteArray, off: Int, len: Int): Int {
        var attempt = 0
        var staleStreak = 0
        while (true) {
            val t0 = SystemClock.elapsedRealtime()
            val n = conn.bulkTransfer(inEp, buf, off, minOf(len, 16384), timeoutMs)
            if (n > 0) return n
            if (n == 0) { continue } // zero-length packet or nothing ready yet: not an error
            // n < 0: could be a real timeout (expected, keep polling) or a genuine fault.
            val elapsed = SystemClock.elapsedRealtime() - t0
            if (elapsed >= timeoutMs - 5) continue // behaved like a normal timeout, just retry
            if (!stillAttached()) throw IOException("USB device unplugged")
            staleStreak++
            attempt++
            if (staleStreak >= 5) { clearHalt(inEp); staleStreak = 0 }
            if (attempt > maxRetries) throw IOException("USB read failed after $maxRetries retries (link may be unplugged)")
            Diag.log("USB", "transient read glitch, retry $attempt/$maxRetries")
            Thread.sleep(50)
        }
    }

    override fun write(buf: ByteArray, off: Int, len: Int) {
        var p = 0
        var attempt = 0
        while (p < len) {
            val n = conn.bulkTransfer(outEp, buf, off + p, minOf(len - p, 16384), 1000)
            if (n >= 0) { p += n; attempt = 0; continue }
            if (!stillAttached()) throw IOException("USB device unplugged")
            attempt++
            if (attempt > 10) throw IOException("USB write failed after retries")
            clearHalt(outEp)
            Thread.sleep(50)
        }
    }

    override fun close() {
        runCatching { conn.releaseInterface(iface) }
        runCatching { conn.close() }
    }
}
