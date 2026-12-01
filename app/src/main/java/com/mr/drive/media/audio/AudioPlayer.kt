package com.mr.drive.media.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.mr.drive.core.Diag

/** Low-latency PCM16 playback. Non-blocking writes: overflow is dropped rather than queued. */
object AudioPlayer {
    private var track: AudioTrack? = null
    private var rate = 0
    private var channels = 0

    @Synchronized
    fun write(sampleRate: Int, ch: Int, data: ByteArray, off: Int, len: Int) {
        if (track == null || sampleRate != rate || ch != channels) {
            releaseLocked()
            create(sampleRate, ch)
        }
        track?.write(data, off, len, AudioTrack.WRITE_NON_BLOCKING)
    }

    private fun create(sampleRate: Int, ch: Int) {
        try {
            val mask = if (ch == 1) AudioFormat.CHANNEL_OUT_MONO else AudioFormat.CHANNEL_OUT_STEREO
            val min = AudioTrack.getMinBufferSize(sampleRate, mask, AudioFormat.ENCODING_PCM_16BIT)
            val t = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate).setChannelMask(mask).build())
                .setBufferSizeInBytes(min * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
            t.play()
            track = t; rate = sampleRate; channels = ch
            Diag.log("AUDIO", "track ${sampleRate}Hz ch=$ch")
        } catch (e: Exception) {
            Diag.log("AUDIO", "create failed: ${e.message}")
        }
    }

    @Synchronized fun release() = releaseLocked()

    private fun releaseLocked() {
        track?.let { runCatching { it.stop() }; runCatching { it.release() } }
        track = null; rate = 0; channels = 0
    }
}
