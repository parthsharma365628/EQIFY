package com.liteplane.eqify

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/** The pulsing tone of the hearing check: one second, looped, with its level set on the track. */
class HearingTonePlayer {
    private var track: AudioTrack? = null

    fun start(hz: Int, levelDb: Float) {
        stop()
        try {
            val samples = samples(hz.toDouble())
            val t = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                        .setSampleRate(ToneGenerator.SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * Float.SIZE_BYTES)
                .build()
            track = t
            t.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)
            setLevel(levelDb)
            t.setLoopPoints(0, samples.size, -1)
            t.play()
        } catch (e: Exception) {
            android.util.Log.w("HearingTonePlayer", "Tone playback failed", e)
            stop()
        }
    }

    /** [levelDb] is in dB below full scale. */
    fun setLevel(levelDb: Float) {
        track?.setVolume(10f.pow(levelDb / 20f))
    }

    fun stop() {
        val t = track ?: return
        track = null
        runCatching { t.stop() }
        runCatching { t.release() }
    }

    companion object {
        private const val TONE_SECONDS = 0.6
        private const val FADE_SECONDS = 0.03

        /** 0.6 s of tone with 30 ms fades, then 0.4 s of silence. Pure; unit-tested. */
        fun samples(hz: Double, sampleRate: Int = ToneGenerator.SAMPLE_RATE): FloatArray {
            val out = FloatArray(sampleRate)
            val length = (sampleRate * TONE_SECONDS).toInt()
            for (i in 0 until length) {
                val fade = (minOf(i, length - 1 - i) / (sampleRate * FADE_SECONDS)).coerceAtMost(1.0)
                out[i] = (sin(2 * PI * hz * i / sampleRate) * fade).toFloat()
            }
            return out
        }
    }
}
