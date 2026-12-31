package com.liteplane.eqify

/** Pure rules about when the headphone correction must be skipped. */
object CorrectionRules {
    /**
     * True when the EQ must not apply a headphone correction: the phone speaker is
     * playing, or the user marked this device "Not headphones". Only while
     * auto-detection is on. [DeviceChoice.NoCorrection] never suppresses: those are
     * headphones (safe listening and Orbit still apply), they just use no correction.
     */
    fun isSuppressed(autoDetect: Boolean, kind: AudioOutputKind?, choice: DeviceChoice?): Boolean =
        autoDetect && kind != null && (kind == AudioOutputKind.SPEAKER || choice == DeviceChoice.NotHeadphones)

    /**
     * The other device that [selection] belongs to, or null (FEATURES_BATCH22_PLAN.md A). Headphones
     * EQify doesn't know yet must not play with another pair's correction. [knownKeys] are devices
     * seen before; their names are part of the key.
     */
    fun ownerElsewhere(selection: HeadphoneCorrectionSelection, currentKey: String,
                       choices: Map<String, DeviceChoice>, knownKeys: Collection<String>): String? {
        val asChoice = when (selection) {
            is HeadphoneCorrectionSelection.Dataset -> DeviceChoice.Dataset(selection.name)
            is HeadphoneCorrectionSelection.Custom -> DeviceChoice.Custom(selection.profileId)
            HeadphoneCorrectionSelection.None -> return null
        }
        choices.entries.firstOrNull { it.key != currentKey && it.value == asChoice }?.let { return it.key }
        if (selection !is HeadphoneCorrectionSelection.Dataset) return null
        return knownKeys.firstOrNull { key ->
            key != currentKey && key !in choices && ':' in key &&
                HeadphoneMatcher.match(key.substringAfter(':'), listOf(selection.name)) is HeadphoneMatcher.Result.Confident
        }
    }
}
