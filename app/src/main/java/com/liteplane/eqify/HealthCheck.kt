package com.liteplane.eqify

/** "Check EQify" (FEATURES_BATCH13_PLAN.md A). Pure, so it is unit-tested. */
object HealthCheck {
    /** Never add song, artist or headphone names: [report] is built from this. */
    data class Facts(
        val eqOn: Boolean,
        val comparing: Boolean,
        val equalizerAttached: Boolean,
        val notificationAccess: Boolean,
        /** Label of the app the last song was heard from, or null. */
        val heardApp: String?,
        val balancedMode: Boolean,
        val limiter: LimiterDiagnosticState,
        val limiterText: String,
        val batteryUnrestricted: Boolean,
        val oldBuildInstalled: Boolean
    )

    enum class Fix(val label: String) {
        TURN_ON("Turn on"),
        END_COMPARE("Switch back to EQ"),
        NOTIFICATION_ACCESS("Fix"),
        BATTERY("Fix"),
        OLD_BUILD("Fix")
    }

    data class Item(val title: String, val detail: String, val ok: Boolean, val fix: Fix? = null)

    fun items(f: Facts): List<Item> {
        fun check(title: String, ok: Boolean, good: String, warning: String, fix: Fix? = null) =
            Item(title, if (ok) good else warning, ok, if (ok) null else fix)

        val limiterOk = !f.balancedMode ||
            (f.limiter != LimiterDiagnosticState.FAILED && f.limiter != LimiterDiagnosticState.UNSUPPORTED)
        val limiterRunning = f.balancedMode && f.limiter == LimiterDiagnosticState.ENABLED
        return listOfNotNull(
            check("EQ", f.eqOn, "EQify is on.", "EQify is paused.", Fix.TURN_ON),
            Item("Comparing", "You're hearing the original sound, without EQ.", false, Fix.END_COMPARE)
                .takeIf { f.comparing },
            check("Equalizer", f.equalizerAttached, "Connected to your phone's sound.",
                "Couldn't connect. Another equalizer app may be in use."),
            check("Song detection", f.notificationAccess, "Can see which song is playing.",
                "Notification access is off, so EQify can't tell the genre.", Fix.NOTIFICATION_ACCESS),
            check("Last song", f.heardApp != null, "Heard a song from ${f.heardApp}.",
                "No song heard yet. Play one in a supported app."),
            check("Output protection", limiterOk,
                if (limiterRunning) "Balanced protection is running." else f.limiterText, f.limiterText),
            check("Battery", f.batteryUnrestricted, "Android won't stop EQify to save battery.",
                "Android may stop EQify in the background.", Fix.BATTERY),
            Item("Old test build", "An old EQify build is also installed. Uninstall it, or the two will compete.",
                false, Fix.OLD_BUILD).takeIf { f.oldBuildInstalled }
        )
    }

    fun report(f: Facts, versionLines: List<String>): String =
        (versionLines + items(f).map { "${if (it.ok) "OK" else "Warning"} - ${it.title}: ${it.detail}" })
            .joinToString("\n")
}
