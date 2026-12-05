package com.mr.drive.connectivity.bluetooth

import com.mr.drive.connectivity.wifi.WifiInfoHolder
import com.mr.drive.connectivity.wifi.WifiLink
import com.mr.drive.core.Diag
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer

/**
 * Wireless Android Auto Bluetooth bootstrap: head unit tells the phone which Wi-Fi network and
 * TCP port to use. Message layout (u16 length, u16 id, protobuf payload) is written from
 * community documentation and is UNVERIFIED against real phones.
 */
object WirelessSetup {
    private object Pb {
        private fun varint(v: Long): ByteArray {
            val o = ByteArrayOutputStream()
            var x = v
            while (x >= 0x80) { o.write(((x and 0x7F) or 0x80).toInt()); x = x ushr 7 }
            o.write(x.toInt())
            return o.toByteArray()
        }
        private fun tag(field: Int, wire: Int) = varint(((field shl 3) or wire).toLong())
        fun int(field: Int, v: Int): ByteArray = tag(field, 0) + varint(v.toLong())
        fun str(field: Int, s: String): ByteArray {
            val b = s.toByteArray(Charsets.UTF_8)
            return tag(field, 2) + varint(b.size.toLong()) + b
        }
    }

    private fun send(out: OutputStream, id: Int, payload: ByteArray) {
        val b = ByteBuffer.allocate(4 + payload.size)
        b.putShort(payload.size.toShort()).putShort(id.toShort()).put(payload)
        out.write(b.array()); out.flush()
    }

    /** Blocks until the phone closes the Bluetooth link (throws). */
    fun run(inp: InputStream, out: OutputStream) {
        val d = DataInputStream(inp)
        val w = WifiInfoHolder
        send(out, 1, Pb.str(1, w.ip) + Pb.int(2, WifiLink.PORT))
        Diag.log("BT", "sent start request ${w.ip}:${WifiLink.PORT}")
        while (true) {
            val len = d.readUnsignedShort()
            val id = d.readUnsignedShort()
            val payload = ByteArray(len)
            d.readFully(payload)
            Diag.log("BT", "rx msg id=$id len=$len")
            if (id == 2) {
                send(out, 3, Pb.str(1, w.ssid) + Pb.str(2, w.key) + Pb.str(3, w.bssid) + Pb.int(4, 8) + Pb.int(5, 1))
                Diag.log("BT", "sent Wi-Fi info ssid=${w.ssid}")
            }
        }
    }
}
