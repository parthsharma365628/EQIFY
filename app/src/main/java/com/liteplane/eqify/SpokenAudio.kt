package com.liteplane.eqify

/** What the media session says about the current playback (FEATURES_BATCH7_PLAN.md). Null = unknown. */
data class PlaybackFacts(val packageName: String? = null, val speed: Float? = null, val durationMs: Long? = null)

enum class SpokenReason(val label: String, val confidence: String) {
    APP("Podcast app", "High"), SPEED("Playback speed", "High"), LENGTH("Long episode", "Medium")
}

/** Spots podcasts and audiobooks without any online lookup. Pure, so it is unit-tested. */
object SpokenAudio {
    val PODCAST_APPS: Set<String> = setOf(
        "au.com.shiftyjelly.pocketcasts",       // Pocket Casts
        "de.danoeh.antennapod",                 // AntennaPod
        "com.bambuna.podcastaddict",            // Podcast Addict
        "fm.castbox.audiobook.radio.podcast",   // Castbox
        "com.audible.application"               // Audible
    )

    private const val LONG_EPISODE_MS = 30L * 60 * 1000

    /** [keywordGenre] is [LocalGenreDetector.match]'s answer. First matching rule wins. */
    fun classify(facts: PlaybackFacts, keywordGenre: String?): SpokenReason? {
        if (facts.packageName in PODCAST_APPS) return SpokenReason.APP
        val speed = facts.speed
        if (speed != null && speed > 0f && (speed < 0.95f || speed > 1.05f)) return SpokenReason.SPEED
        // A music keyword (Classical, EDM...) means a long piece of music, not a podcast.
        val duration = facts.durationMs
        if (duration != null && duration >= LONG_EPISODE_MS && (keywordGenre == null || keywordGenre == "Podcast"))
            return SpokenReason.LENGTH
        return null
    }
}
