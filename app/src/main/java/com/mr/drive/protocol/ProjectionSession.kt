package com.mr.drive.protocol

import android.os.SystemClock
import com.mr.drive.core.ConnectionHub
import com.mr.drive.core.Diag
import com.mr.drive.core.LinkState
import com.mr.drive.media.audio.AudioPlayer
import com.mr.drive.media.decoder.VideoDecoder
import com.mr.drive.settings.DriveSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import kotlin.concurrent.thread

class ProjectionSession(
    private val transport: ByteTransport,
    val mode: Mode,
    private val settings: DriveSettings,
    private val scope: CoroutineScope,
    private val name: String,
    private val onClosed: (() -> Unit)? = null
) {
    enum class Mode { AAP, DONGLE }

    @Volatile private var closed = false
    private var heartbeat: Job? = null
    private val writer = Executors.newSingleThreadExecutor { r -> Thread(r, "mr-session-tx") }
    private var packets = 0L
    private var bytes = 0L

    fun start() {
        ConnectionHub.update {
            it.copy(state = LinkState.NEGOTIATING, transport = transport.label, device = name,
                detail = "Opening $mode session", packets = 0, bytes = 0)
        }
        thread(name = "mr-session-rx", priority = Thread.MAX_PRIORITY) {
            try {
                if (mode == Mode.DONGLE) runDongle() else runAap()
            } catch (e: Exception) {
                if (!closed) Diag.log("SESSION", "ended: ${e.message}")
            } finally {
                shutdown("Session ended")
            }
        }
    }

    fun stop(reason: String) = shutdown(reason)

    @Synchronized
    private fun shutdown(reason: String) {
        if (closed) return
        closed = true
        heartbeat?.cancel()
        runCatching { transport.close() }
        writer.shutdownNow()
        VideoDecoder.stop()
        AudioPlayer.release()
        SessionManager.onEnded(this)
        onClosed?.invoke()
        ConnectionHub.reset(reason)
    }

    private fun send(b: ByteArray) {
        if (closed) return
        runCatching {
            writer.execute {
                try { transport.write(b, 0, b.size) }
                catch (e: Exception) { stop("write failed: ${e.message}") }
            }
        }
    }

    fun sendTouch(action: Int, x: Float, y: Float) {
        if (mode == Mode.DONGLE) send(DongleFrame.touch(action, x, y))
    }

    private fun flushStats(force: Boolean, last: LongArray) {
        val now = SystemClock.elapsedRealtime()
        if (!force && now - last[0] < 500) return
        val elapsed = (now - last[0]).coerceAtLeast(1)
        val fps = (VideoDecoder.takeFrameCount() * 1000L / elapsed).toInt()
        last[0] = now
        ConnectionHub.update { it.copy(packets = packets, bytes = bytes, fps = fps) }
    }

    // ---------------- Carlinkit-style dongle ----------------
    private fun runDongle() {
        val w = if (settings.resolution.w > 0) settings.resolution.w else 1920
        val h = if (settings.resolution.h > 0) settings.resolution.h else 1080
        send(DongleFrame.open(w, h, settings.fps))
        heartbeat = scope.launch(Dispatchers.IO) {
            while (isActive) { delay(2000); send(DongleFrame.encode(DongleFrame.HEARTBEAT)) }
        }
        val last = longArrayOf(SystemClock.elapsedRealtime())
        var gotVideo = false
        while (!closed) {
            val m = DongleFrame.read(transport)
            packets++; bytes += m.payload.size + 16
            when (m.type) {
                DongleFrame.VIDEO -> gotVideo = handleVideo(m.payload, gotVideo)
                DongleFrame.AUDIO -> handleAudio(m.payload)
                DongleFrame.UNPLUGGED -> { Diag.log("DONGLE", "phone unplugged"); return }
                DongleFrame.HEARTBEAT -> {}
                else -> Diag.log("DONGLE", "msg type ${m.type} len ${m.payload.size}")
            }
            flushStats(false, last)
        }
    }

    private fun handleVideo(p: ByteArray, started: Boolean): Boolean {
        if (p.size <= 20) return started
        val bb = ByteBuffer.wrap(p).order(ByteOrder.LITTLE_ENDIAN)
        val w = bb.getInt(0); val h = bb.getInt(4)
        if (w !in 1..4096 || h !in 1..4096) return started
        if (!started) {
            ConnectionHub.update { it.copy(state = LinkState.STREAMING, codec = "H.264 ${w}x$h", detail = "Streaming") }
            if (!VideoDecoder.awaitSurface(3000) || !VideoDecoder.start(w, h)) throw IOException("decoder surface unavailable")
        }
        VideoDecoder.feed(p, 20, p.size - 20, SystemClock.elapsedRealtimeNanos() / 1000)
        return true
    }

    private fun handleAudio(p: ByteArray) {
        if (p.size <= 12) return
        val type = ByteBuffer.wrap(p).order(ByteOrder.LITTLE_ENDIAN).getInt(0)
        val (rate, ch) = when (type) { 3 -> 8000 to 1; 5 -> 16000 to 1; 4 -> 48000 to 2; else -> 44100 to 2 }
        AudioPlayer.write(rate, ch, p, 12, p.size - 12)
    }

    // ---------------- Android Auto (plaintext version exchange only) ----------------
    private fun runAap() {
        val req = ByteBuffer.allocate(6).putShort(1).putShort(1).putShort(1).array() // VERSION_REQUEST 1.1
        AapFrame.encode(0, AapFrame.CONTROL, req).forEach { send(it) }
        val last = longArrayOf(SystemClock.elapsedRealtime())
        while (!closed) {
            val f = AapFrame.read(transport)
            packets++; bytes += f.payload.size + 4
            if (f.channel == 0 && f.payload.size >= 2) {
                val type = ((f.payload[0].toInt() and 0xFF) shl 8) or (f.payload[1].toInt() and 0xFF)
                if (type == 2 && f.payload.size >= 8) {
                    val bb = ByteBuffer.wrap(f.payload)
                    bb.short
                    val major = bb.short.toInt(); val minor = bb.short.toInt(); val status = bb.short.toInt()
                    Diag.log("AAP", "version response $major.$minor status=$status")
                    ConnectionHub.update {
                        it.copy(codec = "AAP $major.$minor",
                            detail = "AAP version negotiated; TLS + service discovery not implemented in this build")
                    }
                }
            }
            flushStats(false, last)
        }
    }
}
