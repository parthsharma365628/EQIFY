package com.liteplane.eqify

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Batch15Test {
    private val flat = List(8) { 0f }

    @Test fun quickFixesMoveTheRightWay() {
        QuickFix.entries.forEach { assertEquals(it.name, 8, it.apply(flat).size); assertTrue(it.name, it.apply(flat) != flat) }
        assertTrue(QuickFix.BOOMY.apply(flat).take(3).all { it < 0f })
        assertTrue(QuickFix.HARSH.apply(flat).slice(5..6).all { it < 0f })
        assertTrue(QuickFix.QUIET_VOICES.apply(flat).slice(3..5).all { it > 0f })
        assertEquals(flat, QuickFix.DULL.apply(QuickFix.HISSY.apply(flat)))
    }

    @Test fun quickFixesStayInRange() {
        QuickFix.entries.forEach { fix ->
            var tone = flat
            repeat(20) { tone = fix.apply(tone) }
            assertTrue(tone.all { it in -12f..12f })
            assertEquals("no change at the limit", tone, fix.apply(tone))
        }
    }

    @Test fun strengthIsClampedToSteps() {
        assertEquals(1f, CorrectionStrength.normalise(null), 0f)
        assertEquals(1f, CorrectionStrength.normalise(Float.NaN), 0f)
        assertEquals(1f, CorrectionStrength.normalise(3f), 0f)
        assertEquals(0.25f, CorrectionStrength.normalise(0f), 1e-6f)
        assertEquals(60, CorrectionStrength.percent(0.61f))
        assertEquals(0.25f, BackupCodec.normaliseSetting("correction_strength", 0f) as Float, 1e-6f)
        assertTrue("correction_strength" in BackupCodec.SETTINGS)
    }

    @Test fun strengthScalesTheCorrection() {
        val c = floatArrayOf(4f, -8f, 0f, 1f, 2f, -2f, 6f, -12f)
        assertArrayEquals(c, CorrectionStrength.apply(c, 1f), 0f)
        assertArrayEquals(floatArrayOf(2f, -4f, 0f, .5f, 1f, -1f, 3f, -6f), CorrectionStrength.apply(c, .5f), 1e-5f)
    }

    @Test fun sharingKeepsFullStrengthButExportUsesIt() {
        val gains = List(8) { 4f }
        val draft = ShareDraft("x", flat, SharedCorrection(SharedCorrection.Kind.DATASET, "Hp", gains), null,
            correctionStrength = .5f)
        assertEquals(gains, draft.profile.correction!!.gains)
        assertArrayEquals(FloatArray(8) { 2f }, draft.graphicEqGains, 1e-5f)
    }
}
