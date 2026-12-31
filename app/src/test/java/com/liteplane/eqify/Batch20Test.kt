package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Batch20Test {
    private val rows = listOf(
        SettingsSearch.Entry("Night mode", "Softens loud parts", "Sound"),
        SettingsSearch.Entry("Overall tone", "Warmer or brighter for every preset", "Sound"),
        SettingsSearch.Entry("Quiet hours", "Limit volume at night, on a schedule", "Sound"),
        SettingsSearch.Entry("Volume limit", "Set a maximum media volume", "Sound"),
        SettingsSearch.Entry("Version", null, "About")
    )
    private fun find(q: String) = SettingsSearch.find(q, rows).map { it.title }

    @Test fun titleMatchesComeFirst() {
        assertEquals(listOf("Night mode", "Quiet hours"), find("night"))
        assertEquals(listOf("Volume limit", "Quiet hours"), find("  VOLUME "))
        val more = listOf(SettingsSearch.Entry("Ease bass at high volume", null, "Sound")) + rows
        assertEquals("Volume limit", SettingsSearch.find("vol", more).first().title)
    }

    @Test fun findsByOtherWordsAndNeedsEveryWord() {
        assertEquals(listOf("Overall tone"), find("treb"))
        assertEquals(listOf("Night mode"), find("night movies"))
        assertEquals(listOf("Version"), find("about"))
        assertTrue(find("ight").isEmpty())
        assertTrue(find("").isEmpty())
        assertTrue(find(" - ").isEmpty())
    }

    private val plain = ActiveSound.Facts(true, "Rock", 0f, 0f, false, false, NightModeSetting.OFF, true, 0f, false, null, false)

    @Test fun plainSoundListsOnlyThePreset() {
        val items = ActiveSound.items(plain)
        assertEquals(listOf("Preset"), items.map { it.title })
        assertEquals("Only your preset and headphone correction", ActiveSound.summary(items))
    }

    @Test fun everythingOn() {
        val all = plain.copy(bassDb = 6f, toneTilt = -2f, correctionActive = true, loudnessCompensation = true,
            nightMode = NightModeSetting.ON, balance = 20f, forceMono = true, volumeLimit = 0.7f, quietHours = true)
        val items = ActiveSound.items(all)
        assertEquals(ActiveSound.Off.entries.toSet(), items.mapNotNull { it.off }.toSet())
        assertEquals("8 things are on", ActiveSound.summary(items))
        // Paused: only what works without the EQ.
        assertEquals(listOf(ActiveSound.Off.MONO, ActiveSound.Off.VOLUME_LIMIT, ActiveSound.Off.QUIET_HOURS),
            ActiveSound.items(all.copy(eqOn = false)).map { it.off })
        // Night mode and balance need the Balanced processor.
        val safe = ActiveSound.items(all.copy(balancedRunning = false)).map { it.off }
        assertFalse(ActiveSound.Off.NIGHT in safe || ActiveSound.Off.BALANCE in safe)
    }

    @Test fun nightModeInQuietHoursNeedsQuietHours() {
        val f = plain.copy(nightMode = NightModeSetting.QUIET_HOURS)
        assertEquals("Only your preset and headphone correction", ActiveSound.summary(ActiveSound.items(f)))
        assertEquals("2 things are on", ActiveSound.summary(ActiveSound.items(f.copy(quietHours = true))))
    }

    @Test fun undoFollowsRenamesAndDeletes() {
        val stack = UndoStack<ToneSnapshot>()
        stack.push(ToneSnapshot("Mine", listOf(1f), unsaved = false, manual = false))
        stack.push(ToneSnapshot("Rock", listOf(2f), unsaved = false, manual = true))
        stack.edit { ToneUndo.renamed(it, "Mine", "Ours") }
        assertEquals("Rock", stack.pop()!!.presetName)
        stack.edit { ToneUndo.deleted(it, "Ours") }
        assertEquals(ToneSnapshot("Custom", listOf(1f), unsaved = true, manual = true), stack.pop())
    }

    @Test fun aShortTimerIsNotLongerThanItsFade() {
        assertEquals(60_000L, SleepTimer.fadeLength(300_000L, 60_000L))
        assertEquals(30_000L, SleepTimer.fadeLength(30_000L, 30_000L))
        assertEquals(30_000L, SleepTimer.fadeLength(30_000L, 45_000L))
        assertEquals(SleepTimer.SHORT_FADE_MS, SleepTimer.fadeLength(300_000L, -20L))
    }
}
