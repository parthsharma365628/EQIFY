package com.liteplane.eqify

import org.junit.Assert.*
import org.junit.Test

class ToneUndoTest {
    @Test fun popsNewestFirstThenNull() {
        val s = UndoStack<Int>()
        listOf(1, 2, 3).forEach { s.push(it) }
        assertEquals(listOf(3, 2, 1), listOf(s.pop(), s.pop(), s.pop()))
        assertNull(s.pop())
    }

    @Test fun dropsOldestPastCapacity() {
        val s = UndoStack<Int>(10)
        (1..12).forEach { s.push(it) }
        assertEquals(10, s.size)
        val all = generateSequence { s.pop() }.toList()
        assertEquals((12 downTo 3).toList(), all)
    }

    @Test fun startsNewEdit() {
        assertTrue(ToneUndo.startsNewEdit(1000, null))
        assertFalse(ToneUndo.startsNewEdit(1100, 1000))
        assertTrue(ToneUndo.startsNewEdit(1501, 1000))
        assertFalse(ToneUndo.startsNewEdit(1500, 1000))
    }
}
