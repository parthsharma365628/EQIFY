package com.liteplane.eqify

/** Batch 15 B: how much of the headphone correction is used. Pure; unit-tested. */
object CorrectionStrength {
    const val DEFAULT = 1f
    const val MIN = 0.25f
    const val MAX = 1f
    const val STEP = 0.05f

    /** Clamps to 25–100% on 5% steps; invalid values become [DEFAULT]. */
    fun normalise(value: Float?): Float {
        if (value == null || !value.isFinite()) return DEFAULT
        return Math.round(value.coerceIn(MIN, MAX) / STEP) * STEP
    }

    fun apply(correction: FloatArray, strength: Float): FloatArray {
        val s = normalise(strength)
        return FloatArray(correction.size) { correction[it] * s }
    }

    fun percent(strength: Float): Int = Math.round(normalise(strength) * 100)
}
