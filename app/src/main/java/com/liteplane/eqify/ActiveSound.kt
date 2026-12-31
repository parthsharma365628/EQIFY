package com.liteplane.eqify

/**
 * "What's changing your sound" (FEATURES_BATCH20_PLAN.md B): everything on top of the genre or
 * preset, in one list. Pure; unit-tested.
 */
object ActiveSound {
    data class Facts(
        val eqOn: Boolean,
        val preset: String,
        val bassDb: Float,
        val toneTilt: Float,
        val correctionActive: Boolean,
        val loudnessCompensation: Boolean,
        val nightMode: NightModeSetting,
        /** False when the phone or the protection mode can't run night mode and balance. */
        val balancedRunning: Boolean,
        val balance: Float,
        val forceMono: Boolean,
        /** Null when the limit is off. */
        val volumeLimit: Float?,
        val quietHours: Boolean
    )

    /** What "Turn off" does. Null in [Item.off] means there is nothing to turn off from here. */
    enum class Off { BASS, TONE, LOUDNESS, NIGHT, BALANCE, MONO, VOLUME_LIMIT, QUIET_HOURS }

    /** "Turn all off" leaves the volume limits alone: they protect hearing, they don't colour the sound. */
    val EXTRAS = listOf(Off.BASS, Off.TONE, Off.LOUDNESS, Off.NIGHT, Off.BALANCE, Off.MONO)
    fun extras(items: List<Item>): List<Off> = items.mapNotNull { it.off }.filter { it in EXTRAS }

    data class Item(val title: String, val detail: String, val off: Off?)

    fun items(f: Facts): List<Item> = buildList {
        if (f.eqOn) {
            add(Item("Preset", f.preset.ifBlank { "Flat" }, null))
            if (f.correctionActive) add(Item("Headphone correction", "Change it on the Headphones screen", null))
            if (f.bassDb > 0f) add(Item("Bass boost", "+${Math.round(f.bassDb)} dB", Off.BASS))
            if (ToneTilt.normalise(f.toneTilt) != 0f) add(Item("Overall tone", ToneTilt.label(f.toneTilt), Off.TONE))
            if (f.loudnessCompensation) add(Item("Loudness compensation", "Adds bass and treble below half volume", Off.LOUDNESS))
            if (f.balancedRunning && f.nightMode != NightModeSetting.OFF &&
                (f.nightMode == NightModeSetting.ON || f.quietHours)
            ) add(Item("Night mode", if (f.nightMode == NightModeSetting.ON) "Evens out loud and quiet parts"
                else "Evens out loud and quiet parts in quiet hours", Off.NIGHT))
            if (f.balancedRunning && StereoBalance.normalise(f.balance) != 0f)
                add(Item("Stereo balance", StereoBalance.label(f.balance), Off.BALANCE))
        }
        if (f.forceMono) add(Item("Force mono", "Left and right play the same", Off.MONO))
        if (f.volumeLimit != null) add(Item("Volume limit", "Up to ${Math.round(f.volumeLimit * 100)}%", Off.VOLUME_LIMIT))
        if (f.quietHours) add(Item("Quiet hours", "Volume up to 50% on your schedule", Off.QUIET_HOURS))
    }

    /** The row's one-line summary: only things the user could turn off count. */
    fun summary(items: List<Item>): String = when (val n = items.count { it.off != null }) {
        0 -> "Only your preset and headphone correction"
        1 -> items.first { it.off != null }.title + " is on"
        else -> "$n things are on"
    }
}
