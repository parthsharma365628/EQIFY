package com.liteplane.eqify

import java.util.Locale

/** Writes EQify's 8 band gains as one `GraphicEQ:` line for Wavelet, Equalizer APO and others (FEATURES_BATCH10_PLAN.md). */
object GraphicEqExporter {
    private const val LOW_EDGE_HZ = 20
    private const val HIGH_EDGE_HZ = 20_000

    /** One line. 20 Hz and 20 kHz repeat the edge bands so other apps don't slope off. */
    fun encode(gains: FloatArray): String {
        val hz = EqProfileManager.BAND_CENTERS_HZ
        require(gains.size == hz.size && gains.all { it.isFinite() }) { "Need ${hz.size} finite band gains." }
        val points = listOf(LOW_EDGE_HZ to gains.first()) +
            hz.indices.map { hz[it] to gains[it] } +
            listOf(HIGH_EDGE_HZ to gains.last())
        // Locale.ROOT: a German phone must write "1.5", not "1,5".
        return "GraphicEQ: " + points.joinToString("; ") { (f, g) -> "$f ${String.format(Locale.ROOT, "%.1f", g)}" }
    }
}
