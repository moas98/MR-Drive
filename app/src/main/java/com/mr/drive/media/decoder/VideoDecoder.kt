package com.mr.drive.media.decoder

import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Build
import android.os.SystemClock
import android.view.Surface
import com.mr.drive.core.Diag
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/** Hardware H.264 decoder rendering straight to a Surface (zero-copy). */
object VideoDecoder {
    @Volatile private var surface: Surface? = null
    @Volatile private var codec: MediaCodec? = null
    @Volatile private var running = false
    private val frames = AtomicInteger(0)

    fun attachSurface(s: Surface?) {
        surface = s
        if (s == null) stop()
    }

    fun awaitSurface(timeoutMs: Long): Boolean {
        val end = SystemClock.elapsedRealtime() + timeoutMs
        while (surface == null) {
            if (SystemClock.elapsedRealtime() > end) return false
            Thread.sleep(20)
        }
        return true
    }

    @Synchronized
    fun start(w: Int, h: Int, mime: String = MediaFormat.MIMETYPE_VIDEO_AVC): Boolean {
        if (running) return true
        val s = surface ?: return false
        return try {
            val fmt = MediaFormat.createVideoFormat(mime, w, h)
            fmt.setInteger(MediaFormat.KEY_PRIORITY, 0) // real-time
            if (Build.VERSION.SDK_INT >= 30) fmt.setInteger(MediaFormat.KEY_LOW_LATENCY, 1)
            val c = MediaCodec.createDecoderByType(mime)
            c.configure(fmt, s, null, 0)
            c.start()
            codec = c
            running = true
            thread(name = "mr-video-drain", priority = Thread.MAX_PRIORITY) { drain(c) }
            Diag.log("VIDEO", "decoder started $mime ${w}x$h")
            true
        } catch (e: Exception) {
            Diag.log("VIDEO", "decoder start failed: ${e.message}")
            false
        }
    }

    /** Drops the frame if no input buffer is free within 10 ms: favours latency over completeness. */
    fun feed(data: ByteArray, off: Int, len: Int, ptsUs: Long) {
        val c = codec ?: return
        try {
            val i = c.dequeueInputBuffer(10_000)
            if (i < 0) return
            val buf = c.getInputBuffer(i) ?: return
            buf.clear()
            if (len > buf.capacity()) { c.queueInputBuffer(i, 0, 0, ptsUs, 0); return }
            buf.put(data, off, len)
            c.queueInputBuffer(i, 0, len, ptsUs, 0)
        } catch (e: Exception) {
            Diag.log("VIDEO", "feed error: ${e.message}")
        }
    }

    private fun drain(c: MediaCodec) {
        val info = MediaCodec.BufferInfo()
        while (running) {
            try {
                val i = c.dequeueOutputBuffer(info, 10_000)
                if (i >= 0) { c.releaseOutputBuffer(i, true); frames.incrementAndGet() }
            } catch (e: Exception) { break }
        }
    }

    fun takeFrameCount(): Int = frames.getAndSet(0)

    @Synchronized
    fun stop() {
        running = false
        val c = codec
        codec = null
        if (c != null) {
            runCatching { c.stop() }
            runCatching { c.release() }
        }
    }
}
