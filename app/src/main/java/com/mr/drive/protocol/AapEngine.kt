package com.mr.drive.protocol

import android.os.SystemClock
import com.mr.drive.core.ConnectionHub
import com.mr.drive.core.Diag
import com.mr.drive.core.LinkState
import com.mr.drive.media.audio.AudioPlayer
import com.mr.drive.media.decoder.VideoDecoder
import com.mr.drive.settings.DriveSettings
import com.mr.drive.settings.Resolution
import java.io.ByteArrayOutputStream
import java.io.IOException

private object AapCh { const val CONTROL = 0; const val INPUT = 1; const val SENSOR = 2; const val VIDEO = 3; const val MEDIA_AUDIO = 4; const val SPEECH_AUDIO = 5; const val SYSTEM_AUDIO = 6 }

private object AapMsg {
    const val VERSION_REQUEST = 0x0001; const val VERSION_RESPONSE = 0x0002; const val SSL_HANDSHAKE = 0x0003
    const val AUTH_COMPLETE = 0x0004; const val SD_REQUEST = 0x0005; const val SD_RESPONSE = 0x0006
    const val CH_OPEN_REQUEST = 0x0007; const val CH_OPEN_RESPONSE = 0x0008
    const val PING_REQUEST = 0x000b; const val PING_RESPONSE = 0x000c
    const val NAV_FOCUS_REQUEST = 0x000d; const val NAV_FOCUS_RESPONSE = 0x000e
    const val SHUTDOWN_REQUEST = 0x000f; const val SHUTDOWN_RESPONSE = 0x0010
    const val VOICE_SESSION = 0x0011; const val AUDIO_FOCUS_REQUEST = 0x0012; const val AUDIO_FOCUS_RESPONSE = 0x0013
    const val MEDIA_TS = 0x0000; const val MEDIA = 0x0001
    const val SETUP_REQUEST = 0x8000; const val START = 0x8001; const val STOP = 0x8002; const val SETUP_RESPONSE = 0x8003
    const val ACK = 0x8004; const val VIDEO_FOCUS_REQUEST = 0x8007; const val VIDEO_FOCUS_INDICATION = 0x8008
    const val INPUT_EVENT = 0x8001; const val BINDING_REQUEST = 0x8002; const val BINDING_RESPONSE = 0x8003
    const val SENSOR_START_REQUEST = 0x8001; const val SENSOR_START_RESPONSE = 0x8002; const val SENSOR_EVENT = 0x8003
}

/**
 * Android Auto head-unit engine: version exchange, TLS, service discovery, channel setup,
 * H.264 video, PCM audio, sensors and touch input. Message ids and field numbers follow the
 * public protocol definitions. UNTESTED on real phones: use the Diagnostics log to iterate.
 */
class AapEngine(
    context: android.content.Context,
    private val t: ByteTransport,
    settings: DriveSettings,
    private val sendRaw: (ByteArray) -> Unit,
    private val closed: () -> Boolean,
    private val onPacket: (Int) -> Unit
) {
    private val tls = AapTls(context)
    private val partial = HashMap<Int, ByteArrayOutputStream>()
    private val sessions = HashMap<Int, Int>()
    private var authSent = false
    @Volatile private var versionOk = false
    private var videoStarted = false
    @Volatile private var inputReady = false
    private val hd = settings.resolution == Resolution.HD
    private val vw = if (hd) 1280 else 1920
    private val vh = if (hd) 720 else 1080
    private val resEnum = if (hd) 2 else 3
    private val fpsEnum = if (settings.fps >= 60) 2 else 1
    private val dpi = settings.dpi.coerceIn(120, 400)

    private fun msg(type: Int, body: ByteArray = ByteArray(0)): ByteArray {
        val b = ByteArray(2 + body.size)
        b[0] = (type shr 8).toByte(); b[1] = type.toByte()
        System.arraycopy(body, 0, b, 2, body.size)
        return b
    }

    @Synchronized
    private fun sendFrame(ch: Int, extraFlags: Int, enc: Boolean, message: ByteArray) {
        val payload = if (enc) tls.encrypt(message) else message
        val flags = extraFlags or (if (enc) AapFrame.ENCRYPTED else 0)
        AapFrame.encode(ch, flags, payload).forEach { sendRaw(it) }
    }

    fun run() {
        Diag.log("AAP", "sending version request")
        sendFrame(AapCh.CONTROL, 0, false, msg(AapMsg.VERSION_REQUEST, byteArrayOf(0, 1, 0, 1)))
        try {
            while (!closed()) {
                val f = AapFrame.read(t)
                onPacket(f.payload.size + 4)
                handleFrame(f)
            }
        } catch (e: Exception) {
            if (versionOk && !tls.done && !closed())
                throw IOException("TLS / security check rejected by phone (Android Auto error 7): ${e.message}")
            throw e
        }
    }

    private fun handleFrame(f: AapFrame.Frame) {
        val enc = (f.flags and AapFrame.ENCRYPTED) != 0
        val data = if (enc) {
            if (!tls.done) throw IOException("encrypted frame before TLS finished")
            tls.decrypt(f.payload)
        } else f.payload
        val first = (f.flags and AapFrame.FIRST) != 0
        val last = (f.flags and AapFrame.LAST) != 0
        val full: ByteArray
        if (first && last) {
            full = data
        } else {
            val buf = if (first) ByteArrayOutputStream().also { partial[f.channel] = it } else (partial[f.channel] ?: return)
            buf.write(data)
            if (!last) return
            partial.remove(f.channel)
            full = buf.toByteArray()
        }
        if (full.size < 2) return
        val type = ((full[0].toInt() and 0xFF) shl 8) or (full[1].toInt() and 0xFF)
        val body = full.copyOfRange(2, full.size)
        if (f.channel == AapCh.CONTROL) control(type, body, enc) else channel(f.channel, type, body, enc)
    }

    // ---------------- control channel ----------------
    private fun control(type: Int, body: ByteArray, enc: Boolean) {
        when (type) {
            AapMsg.VERSION_RESPONSE -> {
                if (body.size < 6) throw IOException("short version response")
                val major = ((body[0].toInt() and 0xFF) shl 8) or (body[1].toInt() and 0xFF)
                val minor = ((body[2].toInt() and 0xFF) shl 8) or (body[3].toInt() and 0xFF)
                val status = ((body[4].toInt() and 0xFF) shl 8) or (body[5].toInt() and 0xFF)
                Diag.log("AAP", "version $major.$minor status=0x%04X".format(status))
                if (status == 0xFFFF) throw IOException("phone rejected protocol version")
                versionOk = true
                ConnectionHub.update { it.copy(codec = "AAP $major.$minor", detail = "Securing connection (TLS)") }
                val out = try { tls.start() } catch (e: Exception) { throw IOException("TLS init failed: ${e.message}") }
                sendFrame(AapCh.CONTROL, 0, false, msg(AapMsg.SSL_HANDSHAKE, out))
            }
            AapMsg.SSL_HANDSHAKE -> {
                val out = try { tls.onHandshakeData(body) } catch (e: Exception) { throw IOException("TLS handshake failed: ${e.message}") }
                if (out.isNotEmpty()) sendFrame(AapCh.CONTROL, 0, false, msg(AapMsg.SSL_HANDSHAKE, out))
                if (tls.done && !authSent) {
                    authSent = true
                    Diag.log("AAP", "TLS handshake complete")
                    sendFrame(AapCh.CONTROL, 0, false, msg(AapMsg.AUTH_COMPLETE, PbWriter().varint(1, 0).toByteArray()))
                    ConnectionHub.update { it.copy(detail = "Secure link up, waiting for phone") }
                }
            }
            AapMsg.SD_REQUEST -> {
                val r = PbReader(body)
                Diag.log("AAP", "service discovery from ${r.string(4)} / ${r.string(5)}")
                sendFrame(AapCh.CONTROL, 0, enc, msg(AapMsg.SD_RESPONSE, serviceDiscovery()))
            }
            AapMsg.PING_REQUEST -> {
                val ts = PbReader(body).long(1)
                sendFrame(AapCh.CONTROL, 0, enc, msg(AapMsg.PING_RESPONSE, PbWriter().varint(1, ts).toByteArray()))
            }
            AapMsg.AUDIO_FOCUS_REQUEST -> {
                val state = when (PbReader(body).long(1).toInt()) { 1 -> 1; 2 -> 2; 3 -> 1; 4 -> 3; else -> 0 }
                sendFrame(AapCh.CONTROL, 0, enc, msg(AapMsg.AUDIO_FOCUS_RESPONSE, PbWriter().varint(1, state).toByteArray()))
            }
            AapMsg.NAV_FOCUS_REQUEST ->
                sendFrame(AapCh.CONTROL, 0, enc, msg(AapMsg.NAV_FOCUS_RESPONSE, PbWriter().varint(1, 2).toByteArray()))
            AapMsg.SHUTDOWN_REQUEST -> {
                sendFrame(AapCh.CONTROL, 0, enc, msg(AapMsg.SHUTDOWN_RESPONSE))
                throw IOException("phone ended Android Auto")
            }
            else -> Diag.log("AAP", "control msg 0x%04X len=%d".format(type, body.size))
        }
    }

    private fun serviceDiscovery(): ByteArray = PbWriter().apply {
        // Sensor channel: driving status + night mode
        msg(1) {
            varint(1, AapCh.SENSOR)
            msg(2) { msg(1) { varint(1, 13) }; msg(1) { varint(1, 10) } }
        }
        // Video channel (H.264)
        msg(1) {
            varint(1, AapCh.VIDEO)
            msg(3) {
                varint(1, 3)
                msg(4) { varint(1, resEnum); varint(2, fpsEnum); varint(3, 0); varint(4, 0); varint(5, dpi) }
            }
        }
        // Touch input
        msg(1) {
            varint(1, AapCh.INPUT)
            msg(4) { msg(2) { varint(1, vw); varint(2, vh) } }
        }
        // Audio sinks: media (48 kHz stereo), speech and system (16 kHz mono)
        msg(1) { varint(1, AapCh.MEDIA_AUDIO); msg(3) { varint(1, 1); varint(2, 3); msg(3) { varint(1, 48000); varint(2, 16); varint(3, 2) } } }
        msg(1) { varint(1, AapCh.SPEECH_AUDIO); msg(3) { varint(1, 1); varint(2, 1); msg(3) { varint(1, 16000); varint(2, 16); varint(3, 1) } } }
        msg(1) { varint(1, AapCh.SYSTEM_AUDIO); msg(3) { varint(1, 1); varint(2, 2); msg(3) { varint(1, 16000); varint(2, 16); varint(3, 1) } } }
        str(2, "MR-Drive"); str(3, "Song Pro DM-i"); str(4, "2025"); str(5, "MR000001")
        bool(6, true)
        str(7, "MR"); str(8, "MR-Drive"); str(9, "1"); str(10, "1.0.0")
        bool(11, false)
    }.toByteArray()

    // ---------------- other channels ----------------
    private fun channel(ch: Int, type: Int, body: ByteArray, enc: Boolean) {
        if (type == AapMsg.CH_OPEN_REQUEST) {
            Diag.log("AAP", "open channel $ch")
            sendFrame(ch, AapFrame.CONTROL, true, msg(AapMsg.CH_OPEN_RESPONSE, PbWriter().varint(1, 0).toByteArray()))
            return
        }
        when (ch) {
            AapCh.INPUT -> if (type == AapMsg.BINDING_REQUEST) {
                sendFrame(ch, 0, true, msg(AapMsg.BINDING_RESPONSE, PbWriter().varint(1, 0).toByteArray()))
                inputReady = true
                Diag.log("AAP", "input bound")
            }
            AapCh.SENSOR -> if (type == AapMsg.SENSOR_START_REQUEST) {
                val sensor = PbReader(body).long(1).toInt()
                sendFrame(ch, 0, true, msg(AapMsg.SENSOR_START_RESPONSE, PbWriter().varint(1, 0).toByteArray()))
                val ev = when (sensor) {
                    13 -> PbWriter().msg(13) { varint(1, 0) }          // driving status: unrestricted
                    10 -> PbWriter().msg(10) { bool(1, false) }        // night mode off
                    else -> null
                }
                if (ev != null) sendFrame(ch, 0, true, msg(AapMsg.SENSOR_EVENT, ev.toByteArray()))
            }
            AapCh.VIDEO, AapCh.MEDIA_AUDIO, AapCh.SPEECH_AUDIO, AapCh.SYSTEM_AUDIO -> av(ch, type, body)
            else -> Diag.log("AAP", "ch $ch msg 0x%04X".format(type))
        }
    }

    private fun focus() = PbWriter().varint(1, 1).bool(2, true).toByteArray()

    private fun av(ch: Int, type: Int, body: ByteArray) {
        when (type) {
            AapMsg.SETUP_REQUEST -> {
                sendFrame(ch, 0, true, msg(AapMsg.SETUP_RESPONSE, PbWriter().varint(1, 2).varint(2, 10).varint(3, 0).toByteArray()))
                if (ch == AapCh.VIDEO) sendFrame(ch, 0, true, msg(AapMsg.VIDEO_FOCUS_INDICATION, focus()))
            }
            AapMsg.START -> { sessions[ch] = PbReader(body).long(1).toInt(); Diag.log("AAP", "stream start ch=$ch") }
            AapMsg.STOP -> Diag.log("AAP", "stream stop ch=$ch")
            AapMsg.VIDEO_FOCUS_REQUEST -> sendFrame(ch, 0, true, msg(AapMsg.VIDEO_FOCUS_INDICATION, focus()))
            AapMsg.MEDIA_TS, AapMsg.MEDIA -> media(ch, type, body)
            else -> Diag.log("AAP", "av ch=$ch msg 0x%04X".format(type))
        }
    }

    private fun media(ch: Int, type: Int, body: ByteArray) {
        val off = if (type == AapMsg.MEDIA_TS) 8 else 0
        if (body.size > off) {
            if (ch == AapCh.VIDEO) {
                if (!videoStarted) {
                    videoStarted = true
                    ConnectionHub.update { it.copy(state = LinkState.STREAMING, codec = "H.264 ${vw}x$vh", detail = "Android Auto streaming") }
                    if (!VideoDecoder.awaitSurface(3000) || !VideoDecoder.start(vw, vh)) throw IOException("decoder surface unavailable")
                }
                VideoDecoder.feed(body, off, body.size - off, SystemClock.elapsedRealtimeNanos() / 1000)
            } else {
                val rate = if (ch == AapCh.MEDIA_AUDIO) 48000 else 16000
                val chn = if (ch == AapCh.MEDIA_AUDIO) 2 else 1
                AudioPlayer.write(rate, chn, body, off, body.size - off)
            }
        }
        val session = sessions[ch] ?: 0
        sendFrame(ch, 0, true, msg(AapMsg.ACK, PbWriter().varint(1, session).varint(2, 1).toByteArray()))
    }

    /** action: 14 = down, 15 = move, 16 = up (UI codes). x and y are 0..1. */
    fun sendTouch(action: Int, x: Float, y: Float) {
        if (!inputReady || !tls.done) return
        val act = when (action) { 14 -> 0; 15 -> 2; 16 -> 1; else -> return }
        val ev = PbWriter().apply {
            varint(1, SystemClock.elapsedRealtimeNanos())
            msg(3) {
                msg(1) { varint(1, (x.coerceIn(0f, 1f) * (vw - 1)).toInt()); varint(2, (y.coerceIn(0f, 1f) * (vh - 1)).toInt()); varint(3, 0) }
                varint(3, act)
            }
        }
        try { sendFrame(AapCh.INPUT, 0, true, msg(AapMsg.INPUT_EVENT, ev.toByteArray())) } catch (e: Exception) { Diag.log("AAP", "touch send failed: ${e.message}") }
    }
}
