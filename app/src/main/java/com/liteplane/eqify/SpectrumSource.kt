package com.liteplane.eqify

import android.media.audiofx.Visualizer
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The only owner of the spectrum [Visualizer] (FEATURES_BATCH6_PLAN.md). The Home pill and the
 * full sheet both read through [run]; the mutex means a second reader waits until the first has
 * released, so there are never two Visualizers. Needs RECORD_AUDIO, which only the user's tap asks for.
 * Tries the EQ's own audio session first, then session 0 (the global output mix).
 */
internal object SpectrumSource {
    private const val TAG = "Spectrum"
    private val lock = Mutex()

    /**
     * Calls [onBars] every [frameMs] with [bars] smoothed bars (0..1) until cancelled, and
     * [onStatus] with false when no Visualizer could be opened (true when one is working).
     * Follows the EQ's session: when it changes the old Visualizer is released and a new one opened.
     */
    suspend fun run(frameMs: Long, bars: Int, onBars: (FloatArray) -> Unit, onStatus: (Boolean) -> Unit) {
        lock.withLock {
            EqEngine.sessionId.collectLatest { session ->
                val visualizer = withContext(Dispatchers.Default) { open(session) }
                onStatus(visualizer != null)
                if (visualizer == null) return@collectLatest
                try {
                    val fft = ByteArray(visualizer.captureSize)
                    val rate = visualizer.samplingRate
                    val fall = 0.08f * frameMs / 33f
                    var current = FloatArray(bars)
                    while (true) {
                        if (visualizer.getFft(fft) == Visualizer.SUCCESS) {
                            current = SpectrumBars.smooth(current, SpectrumBars.fromFft(fft, rate, bars), fall)
                            onBars(current)
                        }
                        delay(frameMs)
                    }
                } finally {
                    runCatching { visualizer.enabled = false }
                    runCatching { visualizer.release() }
                }
            }
        }
    }

    private fun open(session: Int): Visualizer? {
        if (session != 0) create(session)?.let { Log.d(TAG, "Using the EQ's session $session"); return it }
        return create(0)?.also { Log.d(TAG, "Using session 0 (global output mix)") }
    }

    private fun create(session: Int): Visualizer? = runCatching {
        Visualizer(session).apply {
            captureSize = Visualizer.getCaptureSizeRange()[1]
            scalingMode = Visualizer.SCALING_MODE_AS_PLAYED
            enabled = true
        }
    }.onFailure { Log.w(TAG, "Visualizer($session) unavailable", it) }.getOrNull()
}
