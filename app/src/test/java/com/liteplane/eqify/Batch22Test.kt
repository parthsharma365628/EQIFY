package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Batch22Test {
    private val sony = HeadphoneCorrectionSelection.Dataset("Sony WH-1000XM5")
    private fun owner(sel: HeadphoneCorrectionSelection, key: String, choices: Map<String, DeviceChoice> = emptyMap(),
                      known: List<String> = emptyList()) = CorrectionRules.ownerElsewhere(sel, key, choices, known)

    @Test fun rememberedForAnotherDevice() {
        val choices = mapOf("bluetooth:wh1000xm5" to DeviceChoice.Dataset("Sony WH-1000XM5"), "usb:dac" to DeviceChoice.Custom("a"))
        assertEquals("bluetooth:wh1000xm5", owner(sony, "wired", choices))
        assertEquals("usb:dac", owner(HeadphoneCorrectionSelection.Custom("a"), "wired", choices))
        assertNull("its own", owner(sony, "bluetooth:wh1000xm5", choices))
        assertNull(owner(HeadphoneCorrectionSelection.None, "wired", choices))
    }

    @Test fun recognisedByNameBefore() {
        assertEquals("bluetooth:wh1000xm5", owner(sony, "wired", known = listOf("speaker", "wired", "bluetooth:wh1000xm5")))
        // The user picked something else for that device, so the selection isn't its.
        assertNull(owner(sony, "wired", mapOf("bluetooth:wh1000xm5" to DeviceChoice.NoCorrection), listOf("bluetooth:wh1000xm5")))
    }

    @Test fun pickedByHandWithNoDeviceStays() {
        assertNull(owner(sony, "wired", known = listOf("speaker", "wired", "bluetooth:mycar")))
        assertNull(owner(HeadphoneCorrectionSelection.Custom("a"), "wired", known = listOf("bluetooth:a")))
    }

    @Test fun extrasLeaveVolumeLimitsOn() {
        val items = listOf(ActiveSound.Off.BASS, ActiveSound.Off.VOLUME_LIMIT, null, ActiveSound.Off.QUIET_HOURS, ActiveSound.Off.MONO)
            .map { ActiveSound.Item("x", "", it) }
        assertEquals(listOf(ActiveSound.Off.BASS, ActiveSound.Off.MONO), ActiveSound.extras(items))
    }
}
