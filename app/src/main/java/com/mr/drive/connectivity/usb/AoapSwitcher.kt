package com.mr.drive.connectivity.usb

import android.hardware.usb.UsbDeviceConnection
import com.mr.drive.core.Diag

/** Android Open Accessory Protocol: switches a phone into accessory mode (it then re-enumerates as VID 18D1 / PID 2D00-2D05). */
object AoapSwitcher {
    private const val GET_PROTOCOL = 51
    private const val SEND_STRING = 52
    private const val START = 53
    private val strings = listOf("Android", "Android Auto", "Android Auto", "2.0.1", "https://developer.android.com/auto/", "HU-MRDRIVE")

    fun protocol(c: UsbDeviceConnection): Int {
        val b = ByteArray(2)
        val r = c.controlTransfer(0xC0, GET_PROTOCOL, 0, 0, b, 2, 2000)
        if (r < 2) return -1
        return ((b[1].toInt() and 0xFF) shl 8) or (b[0].toInt() and 0xFF)
    }

    fun switch(c: UsbDeviceConnection): Boolean {
        val v = protocol(c)
        Diag.log("AOAP", "protocol version $v")
        if (v < 1) return false
        strings.forEachIndexed { idx, s ->
            val bytes = s.toByteArray(Charsets.UTF_8) + 0
            if (c.controlTransfer(0x40, SEND_STRING, 0, idx, bytes, bytes.size, 2000) < 0) {
                Diag.log("AOAP", "send string $idx failed"); return false
            }
        }
        return c.controlTransfer(0x40, START, 0, 0, null, 0, 2000) >= 0
    }
}
