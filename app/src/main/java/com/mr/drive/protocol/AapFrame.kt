package com.mr.drive.protocol

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Android Auto Protocol frame layer (channel, flags, 16-bit length, optional 32-bit total size
 * on the first fragment of a multi-frame message).
 */
object AapFrame {
    const val FIRST = 0x01
    const val LAST = 0x02
    const val CONTROL = 0x04
    const val ENCRYPTED = 0x08
    const val MAX_PAYLOAD = 0x4000

    class Frame(val channel: Int, val flags: Int, val payload: ByteArray, val totalSize: Int)

    fun encode(channel: Int, flags: Int, payload: ByteArray): List<ByteArray> {
        val base = flags and (FIRST or LAST).inv()
        if (payload.size <= MAX_PAYLOAD) return listOf(build(channel, base or FIRST or LAST, payload, 0, payload.size, payload.size))
        val out = ArrayList<ByteArray>()
        var off = 0
        while (off < payload.size) {
            val n = minOf(MAX_PAYLOAD, payload.size - off)
            var f = base
            if (off == 0) f = f or FIRST
            if (off + n >= payload.size) f = f or LAST
            out += build(channel, f, payload, off, n, payload.size)
            off += n
        }
        return out
    }

    private fun build(ch: Int, f: Int, p: ByteArray, off: Int, n: Int, total: Int): ByteArray {
        val ext = if ((f and FIRST) != 0 && (f and LAST) == 0) 4 else 0
        val b = ByteBuffer.allocate(4 + ext + n).order(ByteOrder.BIG_ENDIAN)
        b.put(ch.toByte()).put(f.toByte()).putShort(n.toShort())
        if (ext == 4) b.putInt(total)
        b.put(p, off, n)
        return b.array()
    }

    fun read(t: ByteTransport): Frame {
        val h = ByteArray(4)
        t.readFully(h, 4)
        val ch = h[0].toInt() and 0xFF
        val fl = h[1].toInt() and 0xFF
        val len = ((h[2].toInt() and 0xFF) shl 8) or (h[3].toInt() and 0xFF)
        var total = len
        if ((fl and FIRST) != 0 && (fl and LAST) == 0) {
            val e = ByteArray(4)
            t.readFully(e, 4)
            total = ByteBuffer.wrap(e).order(ByteOrder.BIG_ENDIAN).int
        }
        val p = ByteArray(len)
        t.readFully(p, len)
        return Frame(ch, fl, p, total)
    }
}
