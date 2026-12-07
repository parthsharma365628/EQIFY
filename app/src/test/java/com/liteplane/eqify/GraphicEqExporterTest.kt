package com.liteplane.eqify

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class GraphicEqExporterTest {
    private val mixed = floatArrayOf(-3f, 2.5f, 0f, 1f, -1.5f, 4f, 6f, -12f)

    @Test fun lineStartsAtTwentyHertzAndHasTenPairs() {
        val line = GraphicEqExporter.encode(mixed)
        assertTrue(line.startsWith("GraphicEQ: 20 "))
        assertEquals(10, line.removePrefix("GraphicEQ:").split(";").size)
        assertTrue(line.endsWith("20000 -12.0"))
    }

    @Test fun roundTripsThroughTheImporter() {
        val back = GraphicEqImporter.convert(GraphicEqExporter.encode(mixed)).gains
        assertArrayEquals(mixed, back, 0.11f)
    }

    @Test fun alwaysWritesDotsEvenOnAGermanPhone() {
        val saved = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            val line = GraphicEqExporter.encode(mixed)
            assertTrue(line.contains("170 2.5"))
            assertTrue(!line.contains(","))
        } finally {
            Locale.setDefault(saved)
        }
    }

    @Test fun wrongSizeOrNonFiniteThrows() {
        assertThrows { GraphicEqExporter.encode(FloatArray(7)) }
        assertThrows { GraphicEqExporter.encode(FloatArray(8) { if (it == 3) Float.NaN else 0f }) }
    }

    @Test fun shareDraftSumsToneCorrectionAndBass() {
        val correction = SharedCorrection(SharedCorrection.Kind.CUSTOM, "My cans", List(8) { 1f })
        val draft = ShareDraft("Mix", List(8) { 2f }, correction, 6f)
        val all = draft.graphicEqGains
        assertEquals(2f + 1f + 6f, all[0], 1e-4f)      // bass lands on band 1 in full
        assertEquals(2f + 1f, all[7], 1e-4f)           // and not at all on the top band
        val noCorrection = draft.copy(includeCorrection = false).graphicEqGains
        assertEquals(2f + 6f, noCorrection[0], 1e-4f)
        val noBass = draft.copy(includeBass = false).graphicEqGains
        assertEquals(2f + 1f, noBass[0], 1e-4f)
    }

    @Test fun correctionOnlyAlwaysIncludesTheCorrection() {
        val correction = SharedCorrection(SharedCorrection.Kind.CUSTOM, "My cans", List(8) { 1.5f })
        val draft = ShareDraft("My cans", List(8) { 0f }, correction, null, correctionOnly = true, includeCorrection = false)
        assertTrue(draft.graphicEqGains.all { it == 1.5f })
    }

    @Test fun fileNameIsCleanedLikeTheJsonName() {
        val draft = ShareDraft("Sony: WH/1000", List(8) { 0f }, null, null)
        assertEquals("Sony_ WH_1000 GraphicEQ.txt", draft.graphicEqFileName)
        assertEquals("Sony_ WH_1000.eqify.json", draft.suggestedFileName)
        assertEquals("profile GraphicEQ.txt", ShareDraft("   ", List(8) { 0f }, null, null).graphicEqFileName)
    }

    private fun assertThrows(block: () -> Unit) {
        try { block(); throw AssertionError("expected an exception") } catch (e: IllegalArgumentException) { }
    }
}
