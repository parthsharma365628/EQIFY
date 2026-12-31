package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class Batch14Test {
    private val flat = List(8) { 0f }

    @Test fun nightModeStorage() {
        NightModeSetting.entries.forEach { assertEquals(it, NightModeSetting.fromStorage(it.name)) }
        listOf(null, "", "loud").forEach { assertEquals(NightModeSetting.OFF, NightModeSetting.fromStorage(it)) }
        assertEquals("OFF", BackupCodec.normaliseSetting("night_mode", "loud"))
    }

    @Test fun nightModeActive() {
        assertEquals(listOf(false, false, false, true, true, true),
            NightModeSetting.entries.flatMap { listOf(it.isActive(false), it.isActive(true)) })
    }

    @Test fun nightModeCurve() {
        assertTrue(NightMode.outputDb(-50f) > -50f)
        assertTrue(NightMode.outputDb(-6f) < -6f)
        val out = (-90..0).map { NightMode.outputDb(it.toFloat()) }
        assertTrue(out.zipWithNext().all { (a, b) -> b >= a })
        assertTrue(NightMode.outputDb(0f) < -1f)
    }

    @Test fun normalHearingIsFlatAtAnyVolume() {
        listOf(-90f, -60f, -30f).forEach { offset ->
            assertEquals(flat, HearingCheck.gains(HearingCheck.NORMAL_DB.map { it + offset }))
        }
    }

    @Test fun highLossIsLiftedGently() {
        val levels = HearingCheck.NORMAL_DB.mapIndexed { b, n -> n - 60f + if (b >= 5) 20f else 0f }
        assertEquals(listOf(0f, 0f, 0f, 0f, 0f, 6f, 6f, 6f), HearingCheck.gains(levels))
        assertEquals("Lifts the highs a little.", HearingCheck.summary(HearingCheck.gains(levels)))
        assertEquals("Lifts the mids and highs and softens the lows a little.",
            HearingCheck.summary(listOf(-3f, -3f, -2.5f, 6f, 0f, 3.5f, 0f, -3f)))
        assertEquals("Your hearing is even. No correction needed.", HearingCheck.summary(flat))
    }

    @Test fun lowBandsStopAtThree() {
        val levels = HearingCheck.NORMAL_DB.mapIndexed { b, n -> n - 60f + if (b <= 1) 40f else 0f }
        assertEquals(listOf(3f, 3f), HearingCheck.gains(levels).take(2))
    }

    @Test fun unheardLowToneIsNeverCut() {
        val levels = HearingCheck.NORMAL_DB.map { it - 40f }.toMutableList().also { it[0] = HearingCheck.maxLevelDb(0) }
        assertEquals(0f, HearingCheck.gains(levels)[0])
    }

    @Test fun volumeHintKeepsEveryToneInReach() {
        assertEquals(HearingCheck.VolumeHint.TURN_UP, HearingCheck.volumeHint(HearingCheck.maxLevelDb(4)))
        assertEquals(HearingCheck.VolumeHint.TURN_DOWN, HearingCheck.volumeHint(HearingCheck.MIN_LEVEL_DB))
        listOf(-75f, -60f, -46f).forEach { ref ->
            assertEquals(HearingCheck.VolumeHint.OK, HearingCheck.volumeHint(ref))
            HearingCheck.NORMAL_DB.forEachIndexed { b, n ->
                assertTrue(ref + n - HearingCheck.NORMAL_DB[4] <= HearingCheck.maxLevelDb(b) + 0.5f)
            }
        }
    }

    @Test fun badInputIsFlat() {
        assertEquals(flat, HearingCheck.gains(listOf(1f)))
        assertEquals(flat, HearingCheck.gains(List(8) { if (it == 2) Float.NaN else -40f }))
    }

    @Test fun samplesStartAndEndSilentWithinPeak() {
        listOf(60.0, 1_000.0, 12_000.0).forEach { hz ->
            val s = HearingTonePlayer.samples(hz)
            assertEquals(0f, s.first(), 0f)
            assertEquals(0f, s.last(), 0f)
            assertTrue(s.all { abs(it) <= 1f })
        }
    }
}
