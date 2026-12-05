package com.liteplane.eqify

/**
 * Learns a genre for an artist from the user's own per-track fixes (FEATURES_BATCH8_PLAN.md).
 * Pure, so it is unit-tested; the data comes from the existing `genre_correction` rows.
 */
object ArtistLearning {
    /** Agreeing fixes needed before other songs by the artist get that genre. */
    const val MIN_FIXES = 2

    /** The artist text before "•" or "·" (some apps add the album), trimmed. */
    fun clean(artist: String): String = artist.substringBefore("•").substringBefore("·").trim()

    /** [clean], then the same trim / collapse spaces / lowercase as [TrackIdentity]. Never split on "feat." or ",". */
    fun artistKey(artist: String): String = TrackIdentity.of("", clean(artist)).artist

    /**
     * The genre most of this artist's fixes agree on, or null. Needs [MIN_FIXES] fixes and more
     * than all the other genres combined. Matches on the stored display artist, not `normalizedArtist`,
     * because the album part after "•" differs per track.
     */
    fun genreFor(artist: String, corrections: List<GenreCorrection>): String? {
        val key = artistKey(artist)
        if (key.isEmpty()) return null
        val counts = corrections.filter { artistKey(it.artist) == key }
            .groupingBy { it.correctedGenre }.eachCount()
        val top = counts.maxByOrNull { it.value } ?: return null
        val others = counts.values.sum() - top.value
        return top.key.takeIf { top.value >= MIN_FIXES && top.value > others }
    }
}
