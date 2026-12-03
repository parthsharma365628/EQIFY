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
}
