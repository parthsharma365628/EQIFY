package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthCheckTest {
    private val good = HealthCheck.Facts(
        eqOn = true, comparing = false, equalizerAttached = true, notificationAccess = true,
        heardApp = "Spotify", balancedMode = true, limiter = LimiterDiagnosticState.ENABLED,
        limiterText = "Limiter active", batteryUnrestricted = true, oldBuildInstalled = false
    )

    private fun warnings(f: HealthCheck.Facts) = HealthCheck.items(f).filterNot { it.ok }.map { it.title }

    @Test fun allGoodHasNoWarningsOrFixesAndHidesTheHiddenRows() {
        val items = HealthCheck.items(good)
        assertTrue(items.all { it.ok && it.fix == null })
        assertEquals(listOf("EQ", "Equalizer", "Song detection", "Last song", "Output protection", "Battery"),
            items.map { it.title })
        assertEquals("Heard a song from Spotify.", items[3].detail)
        assertEquals("Balanced protection is running.", items[4].detail)
    }

    @Test fun eachWarningAlone() {
        assertEquals(listOf("EQ"), warnings(good.copy(eqOn = false)))
        assertEquals(listOf("Comparing"), warnings(good.copy(comparing = true)))
        assertEquals(listOf("Equalizer"), warnings(good.copy(equalizerAttached = false)))
        assertEquals(listOf("Song detection"), warnings(good.copy(notificationAccess = false)))
        assertEquals(listOf("Last song"), warnings(good.copy(heardApp = null)))
        assertEquals(listOf("Output protection"), warnings(good.copy(limiter = LimiterDiagnosticState.FAILED)))
        assertEquals(listOf("Battery"), warnings(good.copy(batteryUnrestricted = false)))
        assertEquals(listOf("Old test build"), warnings(good.copy(oldBuildInstalled = true)))
    }

    @Test fun protectionOutsideBalancedIsNotAWarningAndUsesTheSettingsWording() {
        val f = good.copy(balancedMode = false, limiter = LimiterDiagnosticState.UNSUPPORTED,
            limiterText = "No output protection")
        assertTrue(warnings(f).isEmpty())
        assertEquals("No output protection", HealthCheck.items(f).first { it.title == "Output protection" }.detail)
    }

    @Test fun reportHasTheVersionLinesAndEveryCheck() {
        val report = HealthCheck.report(good.copy(eqOn = false), listOf("EQify 1", "Phone: x"))
        assertTrue(report.startsWith("EQify 1\nPhone: x\n"))
        assertTrue("Warning - EQ: EQify is paused." in report)
        assertTrue("Heard a song from Spotify." in report)
        assertFalse("Old test build" in report)
    }
}
