package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Batch19Test {
    @Test fun tiltIsNeutralByDefaultAndAveragesZero() {
        assertEquals(List(8) { 0f }, ToneTilt.curve(0f))
        assertEquals(0f, ToneTilt.normalise(null), 0f)
        assertEquals(0f, ToneTilt.normalise(Float.NaN), 0f)
        listOf(-5f, -2f, 3f, 5f).forEach { assertEquals(0.0, ToneTilt.curve(it).sum().toDouble(), 1e-4) }
    }

    @Test fun tiltDirectionAndLimits() {
        val warm = ToneTilt.curve(-5f)
        val bright = ToneTilt.curve(99f)
        assertEquals(4f, warm.first(), 1e-4f)
        assertEquals(-4f, warm.last(), 1e-4f)
        assertEquals(4f, bright.last(), 1e-4f)
        assertTrue(bright.zipWithNext().all { (a, b) -> a < b })
        assertEquals("Warmer 2", ToneTilt.label(-2f))
        assertEquals("Brighter 3", ToneTilt.label(3.2f))
        assertEquals("Neutral", ToneTilt.label(0f))
    }

    @Test fun tiltAndLoudnessShareOneLayer() {
        EqState.setToneTilt(2f)
        assertEquals(ToneTilt.curve(2f), EqState.extraLayer.value)
        assertEquals("the Home note is about loudness only", 0f, LoudnessCompensation.peak(EqState.appliedLoudness.value), 0f)
        EqState.setToneTilt(0f)
        assertEquals(LoudnessCompensation.ZERO, EqState.extraLayer.value)
        assertEquals(5f, BackupCodec.normaliseSetting("tone_tilt", 40f))
    }

    @Test fun mixIsHalfway() {
        assertEquals(listOf(1f, -1.5f, 0f), EqProfileManager.mix(listOf(2f, -4f, 3f), listOf(0f, 1f, -3f)))
        val rock = EqProfileManager.defaultProfiles["Rock"]!!.toList()
        assertEquals(rock, EqProfileManager.mix(rock, rock))
    }
}
