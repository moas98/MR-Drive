package com.mr.drive.protocol

import java.io.ByteArrayOutputStream

/** Minimal protobuf encoder (varint, bool, string, bytes, nested message). */
class PbWriter {
    private val o = ByteArrayOutputStream()

    private fun varintRaw(v: Long) {
        var x = v
        while (true) {
            if ((x and 0x7FL.inv()) == 0L) { o.write(x.toInt()); return }
            o.write(((x and 0x7F) or 0x80).toInt())
            x = x ushr 7
        }
    }
    private fun tag(field: Int, wire: Int) = varintRaw(((field shl 3) or wire).toLong())

    fun varint(field: Int, v: Long): PbWriter { tag(field, 0); varintRaw(v); return this }
    fun varint(field: Int, v: Int): PbWriter = varint(field, v.toLong())
    fun bool(field: Int, b: Boolean): PbWriter = varint(field, if (b) 1L else 0L)
    fun bytes(field: Int, b: ByteArray): PbWriter { tag(field, 2); varintRaw(b.size.toLong()); o.write(b); return this }
    fun str(field: Int, s: String): PbWriter = bytes(field, s.toByteArray(Charsets.UTF_8))
    fun msg(field: Int, build: PbWriter.() -> Unit): PbWriter = bytes(field, PbWriter().apply(build).toByteArray())
    fun toByteArray(): ByteArray = o.toByteArray()
}

/** Minimal protobuf reader: keeps the last value of each top-level field. */
class PbReader(b: ByteArray) {
    private val map = HashMap<Int, Any>()

    init {
        var i = 0
        fun varint(): Long {
            var r = 0L
            var s = 0
            while (i < b.size) {
                val x = b[i++].toInt() and 0xFF
                r = r or ((x and 0x7F).toLong() shl s)
                if ((x and 0x80) == 0) return r
                s += 7
            }
            return r
        }
        while (i < b.size) {
            val tag = varint().toInt()
            val f = tag ushr 3
            when (tag and 7) {
                0 -> map[f] = varint()
                1 -> i += 8
                2 -> {
                    val n = varint().toInt()
                    if (n < 0 || i + n > b.size) break
                    map[f] = b.copyOfRange(i, i + n)
                    i += n
                }
                5 -> i += 4
                else -> break
            }
        }
    }

    fun long(f: Int, def: Long = 0L): Long = (map[f] as? Long) ?: def
    fun bytes(f: Int): ByteArray? = map[f] as? ByteArray
    fun string(f: Int): String = bytes(f)?.toString(Charsets.UTF_8) ?: ""
}
