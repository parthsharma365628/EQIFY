package com.liteplane.eqify

/** Finds a setting by what people call it (FEATURES_BATCH20_PLAN.md A). Pure; unit-tested. */
object SettingsSearch {
    data class Entry(val title: String, val subtitle: String?, val group: String)

    /**
     * Other words for a setting. The rows describe themselves, so this only holds words that are
     * neither in the title nor the subtitle. A key must be the exact row title.
     */
    val SYNONYMS: Map<String, String> = mapOf(
        "Theme and colours" to "dark light mode colors accent appearance black amoled oled wallpaper",
        "Mini spectrum on Home" to "visualizer visualiser bars",
        "Auto EQ" to "equalizer equaliser turn off pause",
        "Smooth EQ transitions" to "fade",
        "Output protection" to "clipping distortion crackle limiter loud",
        "Ease bass at high volume" to "distortion boom",
        "Loudness compensation" to "low volume quiet thin",
        "Volume limit" to "max kids child safe",
        "Quiet hours" to "night bedtime schedule sleep",
        "Night mode" to "compressor dynamic range movies whisper sleep",
        "Overall tone" to "treble bass warm bright tilt",
        "Stereo balance" to "left right ear pan hearing",
        "Sound per app" to "spotify youtube different preset",
        "Remember volume per device" to "bluetooth speaker car",
        "Gentle start" to "loud blast connect bluetooth ears",
        "Slider ticks" to "vibration haptics haptic vibrate",
        "Force mono" to "one ear earbud hearing stereo",
        "Song detection" to "notification access permission music apps spotify",
        "Auto-genre detection" to "automatic",
        "Indian music genres" to "hindi tamil telugu desi",
        "Last.fm API key" to "lastfm",
        "Listening allowance" to "hearing health who dose loud",
        "Listening by day" to "hearing health week history",
        "Allow other apps to control EQify" to "tasker automation",
        "Back up settings" to "backup export save",
        "Restore from backup" to "import",
        "Automatic backup" to "back up",
        "About your data" to "privacy internet",
        "Check EQify" to "problem not working help broken battery",
        "Send feedback" to "bug report contact support help",
        "What's new" to "changes features release notes",
        "Check for updates" to "new version",
        "Open-source licences" to "license licenses legal",
        "Show the tour again" to "help tutorial onboarding intro"
    )

    /** Every word typed must start a word in the entry. A title that starts with it comes first, then other titles. */
    fun find(query: String, entries: List<Entry>): List<Entry> {
        val words = split(query)
        if (words.isEmpty()) return emptyList()
        fun hits(text: String) = split(text).let { have -> words.all { w -> have.any { it.startsWith(w) } } }
        return entries.filter { hits(listOf(it.title, it.subtitle.orEmpty(), it.group, SYNONYMS[it.title].orEmpty()).joinToString(" ")) }
            .sortedBy {
                when {
                    split(it.title).first().startsWith(words.first()) && hits(it.title) -> 0
                    hits(it.title) -> 1
                    hits(it.title + " " + SYNONYMS[it.title].orEmpty()) -> 2
                    else -> 3
                }
            }
    }

    private fun split(text: String) = text.lowercase().split(Regex("[^\\p{L}\\p{M}\\p{N}]+")).filter { it.isNotEmpty() }
}
