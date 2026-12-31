package com.liteplane.eqify

/** Batch 15 A: plain complaints about the sound, each a small tone change. Pure; unit-tested. */
enum class QuickFix(val title: String, val effect: String, private vararg val deltaDb: Float) {
    //                                                                     60   170   310   600    1k    3k    6k   12k
    BOOMY("Too boomy", "Less bass",                                       -2f,  -2f,  -1f,   0f,   0f,   0f,   0f,   0f),
    THIN("Not enough bass", "More bass",                                   2f,   2f,   0f,   0f,   0f,   0f,   0f,   0f),
    MUFFLED("Muffled", "Less low-mid, more clarity",                       0f,   0f,  -1.5f, -1.5f, 0f,  1f,   1f,   0f),
    QUIET_VOICES("Voices are too quiet", "More of the voice range",        0f,   0f,   0f,   1f,   2f,   2f,   0f,   0f),
    HARSH("Harsh or tiring", "Softer upper range",                         0f,   0f,   0f,   0f,   0f,  -2f,  -2f,   0f),
    HISSY("Too much hiss", "Less treble",                                  0f,   0f,   0f,   0f,   0f,   0f,  -1.5f, -2f),
    DULL("Dull", "More treble",                                            0f,   0f,   0f,   0f,   0f,   0f,   1.5f,  2f);

    /** [tone] with this fix added, kept within ±12 dB. */
    fun apply(tone: List<Float>): List<Float> =
        tone.mapIndexed { i, g -> (g + deltaDb.getOrElse(i) { 0f }).coerceIn(-12f, 12f) }
}
