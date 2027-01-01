package com.liteplane.eqify

import kotlin.math.roundToInt

// Pure logic for Batch 24 (FEATURES_BATCH24_PLAN.md).

/** The favourites offered on a long-press of the app icon. */
object PresetShortcuts {
    /** Launchers show about five, and three are fixed already. */
    const val MAX = 2

    fun choose(favourites: List<String>, available: Collection<String>): List<String> =
        PresetFavorites.present(favourites, available).take(MAX)
}

/** The search box in the preset list. */
object PresetSearch {
    /** Shorter lists fit on a screen or two and don't need a search box. */
    const val MIN_PRESETS = 9

    /** Every word typed must be in the name or in the words shown under it. */
    fun matches(query: String, name: String, description: String?): Boolean {
        val text = name + " " + description.orEmpty()
        return query.trim().split(Regex("\\s+")).all { text.contains(it, ignoreCase = true) }
    }
}

/** A sleep timer length picked on a slider, in steps of five minutes. */
object SleepLength {
    const val MIN = 5
    const val MAX = 180
    const val STEP = 5
    const val DEFAULT = 90

    fun snap(value: Float): Int = ((value / STEP).roundToInt() * STEP).coerceIn(MIN, MAX)
}
