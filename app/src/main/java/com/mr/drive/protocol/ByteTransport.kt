package com.mr.drive.protocol

import java.io.Closeable
import java.io.EOFException
import java.net.Socket

/** Byte pipe abstraction shared by USB bulk endpoints and TCP sockets. */
interface ByteTransport : Closeable {
    val label: String
    fun read(buf: ByteArray, off: Int, len: Int): Int
    fun write(buf: ByteArray, off: Int, len: Int)
}

fun ByteTransport.readFully(buf: ByteArray, len: Int) {
    var p = 0
    while (p < len) p += read(buf, p, len - p)
}

class SocketTransport(private val s: Socket) : ByteTransport {
    override val label = "TCP ${s.inetAddress?.hostAddress}:${s.port}"
    private val input = s.getInputStream()
    private val output = s.getOutputStream()
    override fun read(buf: ByteArray, off: Int, len: Int): Int {
        val n = input.read(buf, off, len)
        if (n < 0) throw EOFException("peer closed")
        return n
    }
    override fun write(buf: ByteArray, off: Int, len: Int) { output.write(buf, off, len); output.flush() }
    override fun close() { runCatching { s.close() } }
}
