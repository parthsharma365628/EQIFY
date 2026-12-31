package com.liteplane.eqify

/** Batch 14 A: quieter loud parts and clearer quiet parts. Pure; unit-tested. */
enum class NightModeSetting {
    OFF, QUIET_HOURS, ON;

    fun isActive(quietNow: Boolean): Boolean = this == ON || (this == QUIET_HOURS && quietNow)

    companion object {
        fun fromStorage(value: String?): NightModeSetting = entries.firstOrNull { it.name == value } ?: OFF
    }
}

object NightMode {
    const val THRESHOLD_DB = -32f
    const val RATIO = 2.5f
    const val KNEE_DB = 6f
    const val MAKEUP_DB = 8f
    const val ATTACK_MS = 10f
    const val RELEASE_MS = 250f

    /** The hard-knee curve, used only to test the constants. */
    fun outputDb(inputDb: Float): Float = MAKEUP_DB +
        if (inputDb <= THRESHOLD_DB) inputDb else THRESHOLD_DB + (inputDb - THRESHOLD_DB) / RATIO
}
