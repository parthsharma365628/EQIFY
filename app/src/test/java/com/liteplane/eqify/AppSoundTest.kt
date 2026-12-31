package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSoundTest {
    private val yt = "com.google.android.youtube"

    @Test fun devicePresetWinsOverAppPreset() {
        assertEquals("Rock", AppSound.fixedPreset("Rock", mapOf(yt to "Dialogue"), yt))
    }

    @Test fun appPresetAppliesWithoutADevicePreset() {
        assertEquals("Dialogue", AppSound.fixedPreset(null, mapOf(yt to "Dialogue"), yt))
    }

    @Test fun unknownOrMissingPackageGivesNull() {
        assertNull(AppSound.fixedPreset(null, mapOf(yt to "Dialogue"), "com.spotify.music"))
        assertNull(AppSound.fixedPreset(null, mapOf(yt to "Dialogue"), null))
    }

    @Test fun encodeDecodeRoundTripsAwkwardNames() {
        val map = mapOf(yt to "My | mix = loud, v2", "com.spotify.music" to "Dialogue")
        assertEquals(map, AppSound.decode(AppSound.encode(map)))
        assertEquals(emptyMap<String, String>(), AppSound.decode(AppSound.encode(emptyMap())))
    }

    @Test fun malformedInputGivesAnEmptyMapOrSkipsTheBadEntry() {
        assertEquals(emptyMap<String, String>(), AppSound.decode(null))
        assertEquals(emptyMap<String, String>(), AppSound.decode(""))
        assertEquals(emptyMap<String, String>(), AppSound.decode("garbage"))
        assertEquals(emptyMap<String, String>(), AppSound.decode("v1:%ZZ=%ZZ|nope|="))
        assertEquals(mapOf(yt to "Rock"), AppSound.decode("v1:nope|${yt}=Rock|%=x"))
    }

    @Test fun renameAndRemoveFollowThePreset() {
        val map = mapOf(yt to "Mine", "com.spotify.music" to "Rock")
        assertEquals(mapOf(yt to "Mine 2", "com.spotify.music" to "Rock"), AppSound.renamePreset(map, "Mine", "Mine 2"))
        assertEquals(mapOf("com.spotify.music" to "Rock"), AppSound.removePreset(map, "Mine"))
    }

    @Test fun everyListedAppIsOneTheListenerKnows() {
        val packages = AppSound.APPS.map { it.first }
        assertEquals(packages.size, packages.toSet().size)
        assertTrue(packages.containsAll(SpokenAudio.PODCAST_APPS))
        assertTrue("com.spotify.music" in packages)
    }

    @Test fun notificationAccessSentenceNamesEveryApp() {
        AppSound.APPS.forEach { (_, label) -> assertTrue(label, label in NotificationAccessInfo.WHAT_EQIFY_DOES) }
    }

    @Test fun backupRoundTripKeepsAppPresets() {
        val data = BackupData(appPresets = mapOf(yt to "Dialogue"))
        val text = BackupCodec.build(data, "0.5.5-beta", 0L)
        val back = (BackupCodec.parse(text) as BackupCodec.Result.Ok).data
        assertEquals(mapOf(yt to "Dialogue"), back.appPresets)
    }
}
