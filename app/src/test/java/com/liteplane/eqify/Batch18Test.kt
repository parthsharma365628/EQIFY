package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Batch18Test {
    @Test fun indianGenresOnlyWhenTurnedOn() {
        listOf("Bollywood", "punjabi", "Indian Classical").forEach {
            assertNull(it, EqProfileManager.supportedProfileForGenres(listOf(it)))
        }
        assertEquals("Pop", EqProfileManager.supportedProfileForGenres(listOf("bollywood", "pop")))
        assertNull(LocalGenreDetector.match("Tum Hi Ho", "Arijit Singh"))
        assertEquals("Bollywood", LocalGenreDetector.match("Tum Hi Ho", "Arijit Singh", indian = true))
    }

    @Test fun indianTagsWinWhenOn() {
        fun tag(vararg t: String) = EqProfileManager.supportedProfileForGenres(t.toList(), indian = true)
        assertEquals("Bollywood", tag("pop", "bollywood"))
        assertEquals("Punjabi", tag("Punjabi Pop"))
        assertEquals("South Indian", tag("Tamil"))
        assertEquals("Indian Classical", tag("Devotional & Spiritual"))
        assertEquals("Indian Classical", tag("Indian Classical"))
        assertEquals("Rock", tag("Alternative"))
    }

    @Test fun indianArtists() {
        fun m(t: String, a: String) = LocalGenreDetector.match(t, a, indian = true)
        assertEquals("Punjabi", m("295", "Sidhu Moose Wala"))
        assertEquals("South Indian", m("Hukum", "Anirudh Ravichander"))
        assertEquals("Bollywood", m("Jai Ho", "A.R. Rahman"))
        assertEquals("Indian Classical", m("Raga Jog", "Unknown"))
        assertEquals("Rock", m("Thunderstruck", "AC/DC"))
        assertNull("whole words only", m("Desire", "Tablature"))
    }

    @Test fun indianCurvesAreOrdinaryPresets() {
        IndianGenres.NAMES.forEach {
            assertTrue(it, GenreCurveOverrides.isCustomisable(it))
            assertTrue(it, it in EqProfileManager.correctionGenres)
            assertTrue(it, GenreCurveOverrides.isValidCurve(EqProfileManager.defaultProfiles[it]!!.toList()))
        }
    }

    @Test fun gentleStartOnlyLowers() {
        assertEquals(14, GentleStart.target(14, null, 15, gentle = false))
        assertEquals(7, GentleStart.target(14, null, 15, gentle = true))
        assertEquals(3, GentleStart.target(3, null, 15, gentle = true))
        assertEquals("remembered volume is held down too", 7, GentleStart.target(3, 12, 15, gentle = true))
        assertEquals(12, GentleStart.target(3, 12, 15, gentle = false))
    }

    @Test fun addingTimeToTheSleepTimer() {
        val min = 60_000L
        val now = 1_000_000L
        assertEquals(now + 15 * min, SleepTimer.extended(SleepTimer.State.Counting(now + 5 * min, 15), now))
        assertEquals("4-hour limit", now + 240 * min, SleepTimer.extended(SleepTimer.State.Counting(now + 235 * min, 240), now))
        assertNull(SleepTimer.extended(SleepTimer.State.Counting(now + 240 * min, 240), now))
        assertNull(SleepTimer.extended(SleepTimer.State.Off, now))
        assertNull(SleepTimer.extended(SleepTimer.State.Fading, now))
        assertEquals(SleepFade.SHORT, SleepFade.fromStorage("nope"))
        assertEquals("SHORT", BackupCodec.normaliseSetting("sleep_fade", "nope"))
    }
}
