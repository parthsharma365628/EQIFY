package com.liteplane.eqify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TasteQuizTest {
    private val flat = List(8) { 0f }
    private val bass = TasteQuiz.STEPS[0]

    @Test fun shiftedMovesOnlyTheStepsBands() {
        assertEquals(listOf(3f, 3f, 0f, 0f, 0f, 0f, 0f, 0f), TasteQuiz.shifted(flat, bass, 1))
    }

    @Test fun shiftedClamps() {
        assertEquals(12f, TasteQuiz.shifted(List(8) { 11f }, bass, 1)[0], 0f)
        assertEquals(-12f, TasteQuiz.shifted(List(8) { -11f }, bass, -1)[0], 0f)
    }

    @Test fun candidatesSwapAAndB() {
        val (a, b) = TasteQuiz.candidates(flat, bass, true)
        assertEquals(b to a, TasteQuiz.candidates(flat, bass, false))
    }

    @Test fun answers() {
        listOf(true, false).forEach { aIsMore ->
            val (a, b) = TasteQuiz.candidates(flat, bass, aIsMore)
            assertEquals(a, TasteQuiz.answer(flat, bass, aIsMore, TasteQuiz.Choice.A))
            assertEquals(b, TasteQuiz.answer(flat, bass, aIsMore, TasteQuiz.Choice.B))
            assertEquals(flat, TasteQuiz.answer(flat, bass, aIsMore, TasteQuiz.Choice.SAME))
        }
    }

    @Test fun fiveMoreAnswers() {
        val result = TasteQuiz.STEPS.fold(flat) { tone, step -> TasteQuiz.answer(tone, step, true, TasteQuiz.Choice.A) }
        assertEquals(listOf(4.5f, 4.5f, 0f, 2f, 2f, 2f, 4.5f, 4.5f), result)
    }

    @Test fun stepsStayInRange() {
        assertEquals(5, TasteQuiz.STEPS.size)
        assertTrue(TasteQuiz.STEPS.all { it.bands.first >= 0 && it.bands.last <= 7 })
    }
}
