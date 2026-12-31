package com.liteplane.eqify

/** Batch 12 T: five A-or-B choices that nudge the tone. Pure; unit-tested. */
object TasteQuiz {
    data class Step(val bands: IntRange, val deltaDb: Float)
    enum class Choice { A, B, SAME }

    val STEPS = listOf(Step(0..1, 3f), Step(6..7, 3f), Step(3..5, 2f), Step(0..1, 1.5f), Step(6..7, 1.5f))

    /** The tone with this step's bands moved up (sign +1) or down (-1), kept within ±12 dB. */
    fun shifted(base: List<Float>, step: Step, sign: Int): List<Float> =
        base.mapIndexed { i, g -> if (i in step.bands) (g + sign * step.deltaDb).coerceIn(-12f, 12f) else g }

    /** A and B for a step. When [aIsMore] is false, A is the "less" version. */
    fun candidates(base: List<Float>, step: Step, aIsMore: Boolean): Pair<List<Float>, List<Float>> {
        val more = shifted(base, step, +1); val less = shifted(base, step, -1)
        return if (aIsMore) more to less else less to more
    }

    fun answer(base: List<Float>, step: Step, aIsMore: Boolean, choice: Choice): List<Float> {
        val (a, b) = candidates(base, step, aIsMore)
        return when (choice) { Choice.A -> a; Choice.B -> b; Choice.SAME -> base }
    }
}
