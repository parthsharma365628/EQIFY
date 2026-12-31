package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Problems found on the emulator in 0.11.1. */
class Batch22FixesTest {
    @Test fun aLateRunDoesNotBringBackARenamedPresetsName() {
        val gains = FloatArray(8) { 1f }
        EqState.applyManualAdjustment(gains, "Gamma")
        EqState.renamePreset("Gamma", "Delta")
        EqState.applyComputedOutput("Gamma", gains, gains)
        assertEquals("Delta", EqState.activePresetName.value)
        EqState.clearManualOverride()
        EqState.applyComputedOutput("Rock", gains, gains)
        assertEquals("Rock", EqState.activePresetName.value)
        EqState.restorePreset("Flat", FloatArray(8))
    }

    @Test fun mergeMessageCountsOnlyWhatIsNew() {
        val g = List(8) { 1f }
        val mine = BackupData(customPresets = listOf("A" to g), settings = mapOf("haptics" to true))
        val file = BackupData(customPresets = listOf("A" to g, "B" to g), settings = mapOf("haptics" to false))
        assertEquals("1 preset", BackupCodec.added(mine, BackupCodec.merge(mine, file)).summary())
        assertTrue(BackupCodec.added(mine, BackupCodec.merge(mine, mine)).isEmpty)
        val starred = file.copy(customPresets = emptyList(), favoritePresets = listOf("Rock"))
        assertEquals("1 favourite", BackupCodec.added(mine, BackupCodec.merge(mine, starred)).summary())
    }

    @Test fun usSpellingFindsLicences() {
        val rows = listOf(SettingsSearch.Entry("Open-source licences", null, "About"))
        assertEquals(1, SettingsSearch.find("licenses", rows).size)
    }
}
