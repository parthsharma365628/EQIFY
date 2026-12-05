package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpokenAudioTest {
    private val min = 60_000L

    @Test fun podcastAppGivesApp() {
        assertEquals(SpokenReason.APP, SpokenAudio.classify(PlaybackFacts("au.com.shiftyjelly.pocketcasts"), null))
        assertEquals(SpokenReason.APP, SpokenAudio.classify(PlaybackFacts("com.audible.application", 1f, 3 * min), "Pop"))
    }

    @Test fun fasterOrSlowerSpeedGivesSpeed() {
        assertEquals(SpokenReason.SPEED, SpokenAudio.classify(PlaybackFacts("com.spotify.music", 1.5f), null))
        assertEquals(SpokenReason.SPEED, SpokenAudio.classify(PlaybackFacts("com.spotify.music", 0.9f), null))
    }

    @Test fun pausedOrNormalSpeedOnAShortTrackGivesNothing() {
        assertNull(SpokenAudio.classify(PlaybackFacts("com.spotify.music", 0f, 3 * min), null))
        assertNull(SpokenAudio.classify(PlaybackFacts("com.spotify.music", 1f, 3 * min), null))
        assertNull(SpokenAudio.classify(PlaybackFacts("com.spotify.music", 1.04f, 3 * min), null))
    }

    @Test fun longEpisodeNeedsNoMusicKeyword() {
        assertEquals(SpokenReason.LENGTH, SpokenAudio.classify(PlaybackFacts("com.spotify.music", 1f, 45 * min), null))
        assertEquals(SpokenReason.LENGTH, SpokenAudio.classify(PlaybackFacts("com.spotify.music", 1f, 45 * min), "Podcast"))
        assertNull(SpokenAudio.classify(PlaybackFacts("com.spotify.music", 1f, 45 * min), "Classical"))
    }

    @Test fun thirtyMinutesIsTheThreshold() {
        assertEquals(SpokenReason.LENGTH, SpokenAudio.classify(PlaybackFacts(durationMs = 30 * min), null))
        assertNull(SpokenAudio.classify(PlaybackFacts(durationMs = 30 * min - 1), null))
    }

    @Test fun emptyFactsGiveNothing() {
        assertNull(SpokenAudio.classify(PlaybackFacts(), null))
    }

    @Test fun reasonsCarryTheLabelsHomeShows() {
        assertEquals("Podcast app", SpokenReason.APP.label)
        assertEquals("Medium", SpokenReason.LENGTH.confidence)
    }
}
