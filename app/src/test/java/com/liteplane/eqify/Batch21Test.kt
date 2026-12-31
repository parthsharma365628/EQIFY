package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Batch21Test {
    @Test fun newInstallsHaveNothingNew() {
        assertEquals(26, WhatsNew.seen(null, 26, wasUpdated = false))
        assertTrue(WhatsNew.since(WhatsNew.seen(null, WhatsNew.ITEMS.first().versionCode, false)).isEmpty())
    }

    @Test fun updatesShowOnlyWhatIsNewer() {
        assertEquals(0, WhatsNew.seen(null, 26, wasUpdated = true))
        assertEquals(23, WhatsNew.seen(23, 26, wasUpdated = true))
        assertTrue(WhatsNew.since(23).all { it.versionCode > 23 })
        assertEquals(WhatsNew.MAX_SHOWN, WhatsNew.since(0).size)
        assertEquals("newest first", WhatsNew.ITEMS.sortedByDescending { it.versionCode }, WhatsNew.ITEMS)
        assertTrue("nothing from the future", WhatsNew.ITEMS.first().versionCode <= BuildConfig.VERSION_CODE)
    }

    @Test fun plainWords() {
        assertEquals("No change to the sound", SoundLayers.plain(List(8) { 0f }))
        assertEquals("Small changes", SoundLayers.plain(List(8) { 0.5f }))
        assertEquals("Much more bass, less mids", SoundLayers.plain(listOf(6f, 5f, -2f, -2f, -1f, -1f, 0f, 0f)))
        assertEquals("More treble", SoundLayers.plain(listOf(0f, 0f, 0f, 0f, 0f, 0f, 2f, 2f)))
        assertEquals("", SoundLayers.plain(listOf(1f)))
        // Every built-in gets words.
        EqProfileManager.defaultProfiles.forEach { (n, g) -> println("$n: ${SoundLayers.plain(g.toList())}"); assertTrue(n, SoundLayers.plain(g.toList()).isNotEmpty()) }
    }
}
