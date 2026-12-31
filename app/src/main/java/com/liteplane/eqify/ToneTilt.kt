package com.liteplane.eqify

/**
 * Overall tone (FEATURES_BATCH19_PLAN.md A): one warm-to-bright setting on top of every
 * preset and genre, for people who always want a bit more or less treble. Pure; unit-tested.
 */
object ToneTilt {
    const val MAX = 5f
    private const val DB_PER_STEP = 0.8f

    /** Per step towards bright: bass down, treble up. Averages zero, so it isn't simply louder. */
    private val SHAPE = floatArrayOf(-1f, -0.8f, -0.5f, -0.2f, 0.2f, 0.5f, 0.8f, 1f)
    val ZERO: List<Float> = List(8) { 0f }

    fun normalise(value: Float?): Float =
        if (value == null || !value.isFinite()) 0f else Math.round(value).toFloat().coerceIn(-MAX, MAX)

    fun curve(value: Float): List<Float> = normalise(value).let { v ->
        if (v == 0f) ZERO else SHAPE.map { it * v * DB_PER_STEP }
    }

    fun label(value: Float): String {
        val v = normalise(value).toInt()
        return when { v == 0 -> "Neutral"; v < 0 -> "Warmer ${-v}"; else -> "Brighter $v" }
    }
}
