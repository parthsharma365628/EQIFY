package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetWidgetLogicTest {
    private val all = listOf("Flat", "Rock", "Jazz", "Pop", "Bass", "Vocal")
    private fun names(f: List<String>, active: String = "Flat") =
        PresetWidgetLogic.buttons(f, all, active).map { it.name }

    @Test fun noFavouritesNoButtons() = assertTrue(names(emptyList()).isEmpty())
    @Test fun twoInOrder() = assertEquals(listOf("Jazz", "Rock"), names(listOf("Jazz", "Rock")))
    @Test fun firstThree() = assertEquals(listOf("Flat", "Rock", "Jazz"), names(listOf("Flat", "Rock", "Jazz", "Pop", "Bass")))
    @Test fun missingSkipped() = assertEquals(listOf("Rock", "Jazz", "Pop"), names(listOf("Gone", "Rock", "Jazz", "Pop")))

    @Test fun activeIsCaseInsensitiveAndOnlyOne() {
        val b = PresetWidgetLogic.buttons(listOf("Rock", "Jazz"), all, "rock")
        assertEquals(listOf(true, false), b.map { it.active })
    }

    @Test fun customActiveMarksNone() =
        assertTrue(PresetWidgetLogic.buttons(listOf("Rock", "Jazz"), all, "Custom").none { it.active })
}
