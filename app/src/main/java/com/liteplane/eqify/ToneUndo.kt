package com.liteplane.eqify

/** Batch 11 B: one EQ-screen state to go back to. Lists, not arrays, so equals works in tests. */
data class ToneSnapshot(val presetName: String, val gains: List<Float>, val unsaved: Boolean, val manual: Boolean)

/** Last-in, first-out, oldest dropped past [capacity]. Memory only. */
class UndoStack<T>(private val capacity: Int = 10) {
    private val items = ArrayDeque<T>()
    val size: Int get() = items.size
    fun push(item: T) { items.addLast(item); if (items.size > capacity) items.removeFirst() }
    fun edit(change: (T) -> T) { items.indices.forEach { items[it] = change(items[it]) } }
    fun pop(): T? = items.removeLastOrNull()
}

object ToneUndo {
    /** Undo must not bring back a name that no longer exists. A deleted preset's sound stays, as unsaved changes. */
    fun renamed(s: ToneSnapshot, old: String, new: String) = if (s.presetName == old) s.copy(presetName = new) else s
    fun deleted(s: ToneSnapshot, name: String) = if (s.presetName == name) s.copy(presetName = "Custom", unsaved = true, manual = true) else s

    /** Slider changes closer together than this are one edit (one drag). */
    const val EDIT_GAP_MS = 500L
    fun startsNewEdit(nowMs: Long, lastChangeMs: Long?): Boolean =
        lastChangeMs == null || nowMs - lastChangeMs > EDIT_GAP_MS
}
