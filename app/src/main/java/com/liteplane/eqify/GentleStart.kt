package com.liteplane.eqify

/** Gentle start (FEATURES_BATCH18_PLAN.md B): no loud surprise when headphones connect. Pure; unit-tested. */
object GentleStart {
    const val LEVEL = 0.5f

    /**
     * The volume index to use after an output connects. [saved] is this device's remembered
     * volume, or null. With [gentle] on, the result is never above [LEVEL].
     */
    fun target(current: Int, saved: Int?, max: Int, gentle: Boolean): Int {
        val wanted = saved ?: current
        if (!gentle || max <= 0) return wanted
        return minOf(wanted, VolumeCap.capIndex(max, LEVEL))
    }
}
