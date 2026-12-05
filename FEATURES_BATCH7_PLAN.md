# Batch 7: plan

Chosen 2026-12-05. Target: **0.5.3-beta** (versionCode 9). Plan only until built.
Build after Batch 6 (spectrum) is committed: both bump the version and edit `STATUS.md`/`AI.md`.

| # | Feature | Effort |
|---|---|---|
| A | Podcast and audiobook detection | S |

## What exists already

- A **"Podcast" genre** with its own curve in `EqProfileManager.defaultProfiles`:
  `-3, -2, 0, +3, +5, +3, +1, 0` dB. It cuts the boomy low end of voices and lifts the
  speech range. **This is the preset podcasts will use.** Not "Dialogue": that one is
  tuned for films (voice over music and effects) and is not a genre.
- `LocalGenreDetector` maps the whole words "podcast", "audiobook", "spoken word",
  "comedy" and "talk" to Podcast.
- Per-track corrections ("wrong genre?") already win over any detection.

## Why it rarely works

- `com.example.eqify.MediaListenerService` reads only the notification's title and
  artist text, from 4 apps (Spotify, YouTube Music, YouTube, Apple Music).
- A Spotify episode looks like title "Episode 214: …", artist "The Daily". No keyword
  matches, so it gets a music genre (often the "Pop" default) from the online lookup.
- Dedicated podcast and audiobook apps aren't listened to at all.
- Small bug: the keyword "talk" turns songs titled "Talk" (Khalid, Hozier) into Podcast.

## Shared paths and how features stay apart

1. **Track info:** `MediaListenerService` stays the only writer of now-playing state.
   It passes the new playback facts through `NowPlayingState.updateSong(...)` into
   `TrackObservation`. New fields have defaults, so other callers don't change.
2. **Genre decision:** `GenreCoordinator.process` stays the only place a genre is
   chosen. Order: user correction → **spoken check (new)** → existing chain (local
   keywords → Last.fm → iTunes). When the spoken check says yes, the network lookups
   are skipped.
3. **Gain chain:** unchanged. "Podcast" is an existing genre; genre strength, correction,
   bass and protection apply as for any genre. The manual slider path is untouched.
4. **Backup:** no new setting, so no new key.
5. **Outside surfaces:** none change. They already show the genre name.
6. **Rule 7 (component names):** `com.example.eqify.MediaListenerService` keeps its name
   and package. Only its package list and metadata reading change.

## A. Podcast and audiobook detection

- **What the user sees:** while a podcast or audiobook plays, Home shows the genre
  "Podcast", with the source as one of:
  - "Podcast app": certain.
  - "Playback speed": certain enough.
  - "Long episode": a guess, shown as medium confidence.

  The Podcast curve applies automatically. If it's wrong, the existing "wrong genre?"
  correction fixes it and is remembered for that track. There's no new setting.
- **How it works:**
  - **New pure file `SpokenAudio.kt`:**
    ```kotlin
    data class PlaybackFacts(val packageName: String? = null, val speed: Float? = null, val durationMs: Long? = null)
    enum class SpokenReason(val label: String, val confidence: String) {
        APP("Podcast app", "High"), SPEED("Playback speed", "High"), LENGTH("Long episode", "Medium")
    }
    object SpokenAudio {
        val PODCAST_APPS: Set<String>
        fun classify(facts: PlaybackFacts, keywordGenre: String?): SpokenReason?
    }
    ```
    Rules, first match wins:
    1. `packageName in PODCAST_APPS` → `APP`.
    2. `speed` known, > 0, and outside 0.95–1.05 → `SPEED`. A speed of 0 (paused) or
       null means unknown.
    3. `durationMs >= 30 min` **and** `keywordGenre` is null or "Podcast" → `LENGTH`. A
       keyword match to a music genre (Classical, EDM…) means it's a long piece of
       music, not a podcast.
    4. Otherwise null.
  - **`PODCAST_APPS`:** `au.com.shiftyjelly.pocketcasts` (Pocket Casts),
    `de.danoeh.antennapod` (AntennaPod), `com.bambuna.podcastaddict` (Podcast Addict),
    `fm.castbox.audiobook.radio.podcast` (Castbox), `com.audible.application`
    (Audible). Check each package name on its Play Store page before shipping.
  - **`MediaListenerService`:**
    - Add `SpokenAudio.PODCAST_APPS` to `SUPPORTED_PACKAGES`.
    - In `onNotificationPosted`, read the media session token from
      `Notification.EXTRA_MEDIA_SESSION`, build a `MediaController`, and read
      `metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)` (0 → null) and
      `playbackState?.playbackSpeed`. Wrap everything in `runCatching`: a missing or
      odd session must never stop song detection.
    - Pass `PlaybackFacts(sbn.packageName, speed, duration)` to `NowPlayingState.updateSong`.
  - **`NowPlayingState`:** `updateSong(track, artist, facts: PlaybackFacts = PlaybackFacts())`
    and `TrackObservation(..., facts: PlaybackFacts = PlaybackFacts())`.
  - **`GenreCoordinator.process`:** after the correction lookup, when there's no
    correction:
    ```kotlin
    val keyword = LocalGenreDetector.match(obs.title, cleanArtist)
    SpokenAudio.classify(obs.facts, keyword)?.let { GenreUiState.Detected("Podcast", it.label, it.confidence) }
        ?: resolve(...)
    ```
    Reuse the existing artist cleaning (`substringBefore("•")…`). Don't duplicate it:
    move it to a small private function if needed. History recording stays the same.
  - **`LocalGenreDetector`:** remove the keyword `"talk"`. Keep the rest.
- **Edge cases:**
  - The speed changes mid-episode: not re-checked. Detection runs when the track
    changes (the listener de-duplicates by title and artist). Add a
    `shortcut: speed read at track start only; re-check on PlaybackState change if users ask`
    comment.
  - Music played in a podcast app (rare): gets Podcast. The user corrects it once per
    track.
  - A 45-minute DJ mix with no keyword: "Long episode" guess. The user corrects it once,
    and the correction is remembered.
  - YouTube podcasts: no reliable signal beyond length. Rule 3 covers long ones only.
  - Auto-genre off, or a device using a fixed preset: unchanged, since the genre isn't
    used.
- **Privacy:** less leaves the phone. Spoken tracks skip Last.fm and iTunes. Update
  `PRIVACY.md` (both copies, kept identical) with one sentence: "Podcasts and
  audiobooks EQify recognises are never looked up online." Reading the media session
  needs no new permission (notification access already covers it).
- **Tests (JVM, `SpokenAudioTest.kt`):**
  - A podcast app gives APP. Spotify at speed 1.5 gives SPEED. Speed 0 or 1.0 with a
    3-minute track gives null.
  - 45 minutes with no keyword gives LENGTH. 45 minutes with keyword "Classical" gives
    null. 45 minutes with keyword "Podcast" gives LENGTH.
  - Empty `PlaybackFacts` gives null.
  - `LocalGenreDetectorTest`: "Talk" by Khalid is not Podcast; "My Podcast Ep 3" still is.
- **Phone check:**
  - Spotify podcast at 1× (does length work?) and at 1.5× (does speed work?).
  - Pocket Casts or AntennaPod if installed.
  - A normal song still gets its music genre.
  - Check Logcat for the speed and duration the listener read, and write what Spotify
    really reports into this plan's correction log.

## Order

1. `SpokenAudio.kt` + `SpokenAudioTest.kt`; remove "talk" + its test.
2. `PlaybackFacts` through `NowPlayingState` (defaults keep callers compiling).
3. `MediaListenerService`: package list, media session read, log line.
4. `GenreCoordinator`: the spoken check before `resolve`.
5. `.\scripts\build.ps1 test`, then `.\scripts\build.ps1 debug`.
6. Docs: `STATUS.md` (new row: Podcast detection, Built), `AI.md` (detection order now
   includes the spoken check; spoken tracks never go online), `PRIVACY.md` in both
   repos, version 0.5.3-beta / 9, release note in `eqify-releases/release-notes/`,
   this plan's correction log.

## Defaults chosen (say if you disagree)

1. Uses the existing Podcast curve; no new preset.
2. No setting. Corrections handle mistakes.
3. The length threshold is 30 minutes, and only when no music keyword matches.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-05 | Planning | Plan written. | Podcasts get music genres today; only keyword matching existed. |
| 2026-12-05 | Claude | **Implemented as planned, not compiled or tested.** New: `SpokenAudio.kt`, `SpokenAudioTest.kt`. Changed: `LocalGenreDetector` ("talk" removed, test added), `NowPlayingState` (`PlaybackFacts` with defaults), `MediaListenerService` (podcast apps, `readFacts`, log line), `GenreCoordinator` (spoken check before `resolve`; artist cleaning moved to `cleanArtist`), `PRIVACY.md` (both copies), `STATUS.md`, `AI.md`. Version 0.5.3-beta (code 9).<br>Not verified: the JDK at `D:\ANDROID\jbr` no longer exists, so `build.ps1 test` and `debug` could not run. Package names of the five podcast apps not checked on Play Store. What Spotify reports for speed and duration: still to read from Logcat. | Record the actual source state. |
