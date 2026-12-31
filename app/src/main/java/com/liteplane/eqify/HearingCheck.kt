package com.liteplane.eqify

import kotlin.math.abs
import kotlin.math.roundToInt

/** Batch 14 B: a gentle correction curve from 8 tones. Not a medical test. Pure; unit-tested. */
object HearingCheck {
    /** Normal hearing threshold at each EQ band, dB SPL (ISO 226:2003, interpolated). */
    val NORMAL_DB = listOf(38.5f, 17.0f, 8.8f, 3.3f, 2.4f, -5.8f, 4.2f, 12.5f)
    private const val REFERENCE = 4                 // 1 kHz
    /** Band indices in the order they are played: 1k, 3k, 6k, 12k, 600, 310, 170, 60 Hz. */
    val ORDER = listOf(4, 5, 6, 7, 3, 2, 1, 0)

    const val MIN_LEVEL_DB = -80f
    const val START_LEVEL_DB = -50f
    enum class VolumeHint { OK, TURN_UP, TURN_DOWN }
    /** From the 1 kHz answer: is there room for the other tones? The 60 Hz one needs about 36 dB more. */
    fun volumeHint(referenceLevelDb: Float): VolumeHint = when {
        referenceLevelDb > -46f -> VolumeHint.TURN_UP
        referenceLevelDb < -75f -> VolumeHint.TURN_DOWN
        else -> VolumeHint.OK
    }
    fun maxLevelDb(band: Int): Float = if (band >= REFERENCE) -20f else -10f

    /** [levelsDb] is the quietest level heard at each band, in band order. */
    fun gains(levelsDb: List<Float>): List<Float> {
        if (levelsDb.size != NORMAL_DB.size || levelsDb.any { !it.isFinite() }) return List(NORMAL_DB.size) { 0f }
        return List(NORMAL_DB.size) { b ->
            val difference = (levelsDb[b] - levelsDb[REFERENCE]) - (NORMAL_DB[b] - NORMAL_DB[REFERENCE])
            if (abs(difference) <= 5f) 0f else {
                // Low tones are limited more, because room noise hides them.
                val gain = (difference * 0.4f).coerceIn(-3f, if (b <= 1) 3f else 6f)
                // Not heard at the loudest level: the real difference is bigger, so never cut.
                val floor = if (levelsDb[b] >= maxLevelDb(b)) 0f else -3f
                (gain.coerceAtLeast(floor) * 2).roundToInt() / 2f
            }
        }
    }

    fun summary(gains: List<Float>): String {
        // Each area is named once, by its biggest change.
        val changes = listOf("lows" to 0..1, "mids" to 2..4, "highs" to 5..7)
            .map { (name, bands) -> name to bands.map { gains.getOrElse(it) { 0f } }.maxBy { abs(it) } }
        fun areas(match: (Float) -> Boolean): String {
            val names = changes.filter { match(it.second) }.map { it.first }
            return if (names.size < 3) names.joinToString(" and ") else "lows, mids and highs"
        }
        val lifted = areas { it > 0f }
        val softened = areas { it < 0f }
        return when {
            lifted.isEmpty() && softened.isEmpty() -> "Your hearing is even. No correction needed."
            softened.isEmpty() -> "Lifts the $lifted a little."
            lifted.isEmpty() -> "Softens the $softened a little."
            else -> "Lifts the $lifted and softens the $softened a little."
        }
    }
}
