package com.liteplane.eqify

import java.net.URLDecoder
import java.net.URLEncoder

/** A fixed preset per playing app (FEATURES_BATCH9_PLAN.md). Pure, so it is unit-tested. */
object AppSound {
    private const val PREFIX = "v1:"

    /**
     * Package → label, in list order. This is the one list: [com.example.eqify.MediaListenerService]
     * listens to exactly these packages. The podcast packages must match [SpokenAudio.PODCAST_APPS] (tested).
     */
    val APPS: List<Pair<String, String>> = listOf(
        "com.spotify.music" to "Spotify",
        "com.google.android.apps.youtube.music" to "YouTube Music",
        "com.google.android.youtube" to "YouTube",
        "com.apple.android.music" to "Apple Music",
        "com.jio.media.jiobeats" to "JioSaavn",
        "com.gaana" to "Gaana",
        "com.amazon.mp3" to "Amazon Music",
        "com.soundcloud.android" to "SoundCloud",
        "deezer.android.app" to "Deezer",
        "com.aspiro.tidal" to "TIDAL",
        "au.com.shiftyjelly.pocketcasts" to "Pocket Casts",
        "de.danoeh.antennapod" to "AntennaPod",
        "com.bambuna.podcastaddict" to "Podcast Addict",
        "fm.castbox.audiobook.radio.podcast" to "Castbox",
        "com.audible.application" to "Audible"
    )

    /** Precedence below the manual path: a device preset wins, then the app's preset, else null (follow genre). */
    fun fixedPreset(devicePreset: String?, appPresets: Map<String, String>, packageName: String?): String? =
        devicePreset ?: packageName?.let(appPresets::get)

    fun renamePreset(map: Map<String, String>, from: String, to: String): Map<String, String> =
        map.mapValues { (_, preset) -> if (preset == from) to else preset }

    /** A deleted preset falls back to "same as default". */
    fun removePreset(map: Map<String, String>, name: String): Map<String, String> =
        map.filterValues { it != name }

    // v1:pkg=preset|… ; both parts URL-encoded.
    fun encode(map: Map<String, String>): String = PREFIX + map.entries
        .filter { it.key.isNotBlank() && it.value.isNotBlank() }
        .joinToString("|") { (pkg, preset) -> enc(pkg) + "=" + enc(preset) }

    /** Malformed entries are skipped, never thrown. */
    fun decode(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank() || !raw.startsWith(PREFIX)) return emptyMap()
        val body = raw.removePrefix(PREFIX)
        if (body.isEmpty()) return emptyMap()
        return body.split("|").mapNotNull { entry ->
            val kv = entry.split("=", limit = 2)
            if (kv.size != 2) return@mapNotNull null
            val pkg = dec(kv[0])?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val preset = dec(kv[1])?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            pkg to preset
        }.toMap()
    }

    private fun enc(s: String) = URLEncoder.encode(s, Charsets.UTF_8.name())
    private fun dec(s: String) = runCatching { URLDecoder.decode(s, Charsets.UTF_8.name()) }.getOrNull()
}
