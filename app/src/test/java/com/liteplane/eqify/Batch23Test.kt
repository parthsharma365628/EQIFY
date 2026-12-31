package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Batch23Test {
    private val all = listOf("Rock", "Jazz", "Pop", "Mine")

    @Test fun tileGoesThroughFavouritesAndRound() {
        val favourites = listOf("Jazz", "Mine", "Deleted")
        assertEquals("Jazz", PresetWidgetLogic.next(favourites, all, "Rock"))
        assertEquals("Mine", PresetWidgetLogic.next(favourites, all, "jazz"))
        assertEquals("Jazz", PresetWidgetLogic.next(favourites, all, "Mine"))
        assertEquals("Jazz", PresetWidgetLogic.next(listOf("Jazz"), all, "Jazz"))
        assertNull(PresetWidgetLogic.next(listOf("Deleted"), all, "Rock"))
    }

    @Test fun silenceAndQuietHoursAreNotRemembered() {
        assertTrue(DeviceVolumes.worthRemembering(0.4f, false))
        assertFalse(DeviceVolumes.worthRemembering(0f, false))
        assertFalse(DeviceVolumes.worthRemembering(0.4f, true))
    }

    @Test fun copyOfABuiltInGetsAFreeName() {
        assertEquals("Rock (2)", PresetNameRules.uniqueName("Rock", emptyList()))
        assertEquals("Rock (3)", PresetNameRules.uniqueName("Rock", listOf("Rock (2)")))
    }
}
