package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Batch24Test {
    @Test fun nextPresetCommandNeedsNoExtra() {
        assertEquals(AutomationCommand.NextPreset, AutomationCommand.parse(AutomationCommand.NEXT_PRESET, emptyMap()))
        assertTrue(AutomationCommand.NEXT_PRESET in AutomationCommand.ACTIONS)
    }

    @Test fun shortcutsAreTheFirstTwoFavouritesThatStillExist() {
        val available = listOf("Flat", "Rock", "Jazz", "Mine")
        assertEquals(listOf("Mine", "Rock"), PresetShortcuts.choose(listOf("Gone", "Mine", "Rock", "Jazz"), available))
        assertEquals(emptyList<String>(), PresetShortcuts.choose(emptyList(), available))
    }

    @Test fun searchLooksAtNameAndDescription() {
        assertTrue(PresetSearch.matches("ro", "Rock", null))
        assertTrue(PresetSearch.matches("  more BASS ", "Hip Hop", "More bass"))
        assertTrue(PresetSearch.matches("", "Rock", null))
        assertFalse(PresetSearch.matches("rock bass", "Rock", "Brighter"))
    }

    @Test fun sleepLengthMovesInFiveMinuteStepsWithinLimits() {
        assertEquals(90, SleepLength.snap(91f))
        assertEquals(SleepLength.MIN, SleepLength.snap(0f))
        assertEquals(SleepLength.MAX, SleepLength.snap(999f))
        assertTrue(SleepTimer.isValidRequest(SleepLength.MAX))
    }
}
