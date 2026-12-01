package com.mr.drive.connectivity.usb

import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.os.SystemClock
import com.mr.drive.protocol.ByteTransport
import java.io.IOException

class UsbBulkTransport(
    private val conn: UsbDeviceConnection,
    private val iface: UsbInterface,
    private val inEp: UsbEndpoint,
    private val outEp: UsbEndpoint,
    override val label: String
) : ByteTransport {
    private val timeoutMs = 100

    override fun read(buf: ByteArray, off: Int, len: Int): Int {
        while (true) {
            val t0 = SystemClock.elapsedRealtime()
            val n = conn.bulkTransfer(inEp, buf, off, minOf(len, 16384), timeoutMs)
            if (n > 0) return n
            if (n == 0) continue
            // -1 returned much faster than the timeout means a real error (unplug), not a timeout.
            if (SystemClock.elapsedRealtime() - t0 < timeoutMs / 2) throw IOException("USB read failed (device gone?)")
        }
    }

    override fun write(buf: ByteArray, off: Int, len: Int) {
        var p = 0
        while (p < len) {
            val n = conn.bulkTransfer(outEp, buf, off + p, minOf(len - p, 16384), 1000)
            if (n < 0) throw IOException("USB write failed")
            p += n
        }
    }

    override fun close() {
        runCatching { conn.releaseInterface(iface) }
        runCatching { conn.close() }
    }
}
