package com.liteplane.eqify

/** Batch 12 Q: a nightly volume limit. Pure; unit-tested. */
object QuietHours {
    const val DEFAULT_START = 23
    const val DEFAULT_END = 7
    const val CAP = VolumeCap.MIN
    val START_CHOICES = listOf(21, 22, 23, 0)
    val END_CHOICES = listOf(6, 7, 8, 9)

    /** Stored as a float (the backup codec has no int type); anything odd falls back. */
    fun normaliseHour(value: Float?, default: Int): Int {
        val h = value?.takeIf { it.isFinite() }?.toInt() ?: return default
        return if (h in 0..23) h else default
    }

    /** Hours run [start, end), across midnight when start > end. start == end means never. */
    fun isQuiet(hour: Int, start: Int, end: Int): Boolean = when {
        start == end -> false
        start < end -> hour in start until end
        else -> hour >= start || hour < end
    }

    /** The limit to enforce: the user's own, tightened to [CAP] during quiet hours. */
    fun effectiveCap(capOn: Boolean, cap: Float, quiet: Boolean): Pair<Boolean, Float> =
        if (!quiet) capOn to cap else true to (if (capOn) minOf(cap, CAP) else CAP)

    /** "11 pm", "12 am", "7 am". */
    fun label(hour: Int): String = when (hour) {
        0 -> "12 am"; 12 -> "12 pm"
        in 1..11 -> "$hour am"
        else -> "${hour - 12} pm"
    }
}
