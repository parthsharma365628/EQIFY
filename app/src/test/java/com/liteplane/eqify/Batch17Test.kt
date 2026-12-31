package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Batch17Test {
    @Test fun dailyHasSevenDaysOldestFirst() {
        val today = LocalDate.of(2026, 12, 31)
        val days = SafeListening.daily(mapOf(today to 0.2, today.minusDays(6) to 0.1, today.minusDays(7) to 0.9), today)
        assertEquals(7, days.size)
        assertEquals(today.minusDays(6) to 0.1, days.first())
        assertEquals(today to 0.2, days.last())
        assertEquals(SafeListening.weekly(mapOf(today to 0.2, today.minusDays(6) to 0.1), today), days.sumOf { it.second }, 1e-9)
    }

    @Test fun backupIsDueWeekly() {
        val now = 1_800_000_000_000L
        assertTrue(AutoBackupRules.isDue(now, 0L))
        assertFalse(AutoBackupRules.isDue(now, now - AutoBackupRules.INTERVAL_MS + 1))
        assertTrue(AutoBackupRules.isDue(now, now - AutoBackupRules.INTERVAL_MS))
        assertTrue("clock moved back", AutoBackupRules.isDue(now, now + 1))
    }

    @Test fun onlyOldAutomaticBackupsAreDeleted() {
        val mine = (1..7).map { AutoBackupRules.fileName("2026-12-0$it") }
        val others = listOf("EQify-backup-2026-01-01.json", "photo.jpg", "EQify-auto-backup-notes.json",
            "my EQify-auto-backup-2020-01-01.json", "EQify-auto-backup-2020-01-01.json.bak")
        assertEquals(listOf(mine[1], mine[0]), AutoBackupRules.toDelete(others + mine))
        assertEquals(emptyList<String>(), AutoBackupRules.toDelete(others + mine.take(AutoBackupRules.KEEP)))
    }

    @Test fun sameDayCopiesCountAsNewer() {
        val day = "EQify-auto-backup-2026-12-01"
        val names = listOf("$day.json", "$day (1).json", "$day (2).json", "$day (3).json", "$day (4).json", "$day (10).json")
        assertEquals(listOf("$day.json"), AutoBackupRules.toDelete(names))
    }
}
