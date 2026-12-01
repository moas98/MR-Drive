package com.mr.drive.protocol

import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Framing used by Carlinkit/AutoKit-class CarPlay/Android Auto USB adapters
 * (community reverse-engineered): 16-byte LE header {magic, length, type, ~type}.
 */
object DongleFrame {
    const val MAGIC = 0x55AA55AA
    const val OPEN = 1
    const val PLUGGED = 2
    const val PHASE = 3
    const val UNPLUGGED = 4
    const val TOUCH = 5
    const val VIDEO = 6
    const val AUDIO = 7
    const val COMMAND = 8
    const val HEARTBEAT = 0xAA
    private const val MAX_LEN = 4 * 1024 * 1024

    class Message(val type: Int, val payload: ByteArray)

    fun encode(type: Int, payload: ByteArray = ByteArray(0)): ByteArray {
        val b = ByteBuffer.allocate(16 + payload.size).order(ByteOrder.LITTLE_ENDIAN)
        b.putInt(MAGIC).putInt(payload.size).putInt(type).putInt(type.inv())
        b.put(payload)
        return b.array()
    }

    fun open(width: Int, height: Int, fps: Int): ByteArray {
        val b = ByteBuffer.allocate(28).order(ByteOrder.LITTLE_ENDIAN)
        b.putInt(width).putInt(height).putInt(fps).putInt(5).putInt(49152).putInt(2).putInt(2)
        return encode(OPEN, b.array())
    }

    fun touch(action: Int, x: Float, y: Float): ByteArray {
        val b = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
        b.putInt(action).putInt((x.coerceIn(0f, 1f) * 10000).toInt()).putInt((y.coerceIn(0f, 1f) * 10000).toInt()).putInt(0)
        return encode(TOUCH, b.array())
    }

    fun read(t: ByteTransport): Message {
        val h = ByteArray(16)
        t.readFully(h, 16)
        val bb = ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN)
        val magic = bb.int; val len = bb.int; val type = bb.int; val chk = bb.int
        if (magic != MAGIC) throw IOException("bad magic ${Integer.toHexString(magic)}")
        if (chk != type.inv()) throw IOException("bad type check")
        if (len < 0 || len > MAX_LEN) throw IOException("bad length $len")
        val p = ByteArray(len)
        t.readFully(p, len)
        return Message(type, p)
    }
}
