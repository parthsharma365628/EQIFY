package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuietHoursTest {
    @Test fun quietAcrossMidnight() {
        listOf(23, 2, 6).forEach { assertTrue(QuietHours.isQuiet(it, 23, 7)) }
        listOf(7, 12, 22).forEach { assertFalse(QuietHours.isQuiet(it, 23, 7)) }
    }

    @Test fun quietSameDayAndEmpty() {
        assertTrue(QuietHours.isQuiet(0, 0, 6))
        assertTrue(QuietHours.isQuiet(5, 0, 6))
        assertFalse(QuietHours.isQuiet(6, 0, 6))
        (0..23).forEach { assertFalse(QuietHours.isQuiet(it, 7, 7)) }
    }

    @Test fun effectiveCapOnlyTightens() {
        assertEquals(true to 0.7f, QuietHours.effectiveCap(true, 0.7f, false))
        assertEquals(false to 0.7f, QuietHours.effectiveCap(false, 0.7f, false))
        assertEquals(true to 0.5f, QuietHours.effectiveCap(false, 0.7f, true))
        assertEquals(true to 0.5f, QuietHours.effectiveCap(true, 0.7f, true))
        assertEquals(true to 0.5f, QuietHours.effectiveCap(true, 0.5f, true))
    }

    @Test fun badHoursFallBack() {
        listOf(null, Float.NaN, -1f, 24f).forEach { assertEquals(23, QuietHours.normaliseHour(it, 23)) }
        assertEquals(22, QuietHours.normaliseHour(22f, 23))
    }

    @Test fun labels() {
        assertEquals(listOf("12 am", "7 am", "12 pm", "9 pm", "11 pm"),
            listOf(0, 7, 12, 21, 23).map(QuietHours::label))
    }
}
