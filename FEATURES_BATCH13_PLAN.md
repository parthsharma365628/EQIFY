# Batch 13: plan

Chosen 2026-12-31. Target: **0.5.9-beta** (versionCode 15). Plan only until built.

| # | Feature | Effort |
|---|---|---|
| A | **Check EQify**: a screen that says what works and what to fix | S |
| B | **More music apps**: JioSaavn, Gaana, Amazon Music, SoundCloud, Deezer, TIDAL | S |

Why these two: 0.5.1 to 0.5.8 have never run on a phone. A makes that testing quicker, and
turns "it doesn't work" from a tester into a useful report. B is the cheapest way to make
EQify work for more people. Neither one changes the sound.

## Before starting

- Best done first: sections 0 to 9 of `DEVICE_TEST_CHECKLIST.md`. A and B are safe to build before that.
- `.\scripts\build.ps1 test` passes on the current tree.
- **Package names:** all six were checked on Google Play on 2026-12-31.

## Shared paths and how features stay apart

1. **Supported apps:** `AppSound.APPS` stays the one list. The listener and Sound per app already
   read it; B makes the on-screen wording read it too. A never keeps its own list.
2. **Gain chain, media volume, `EqState`:** neither feature writes to them. A only reads.
3. **Backup:** no new settings, so no new keys.
4. **Outside surfaces:** no change.
5. **`SettingsScreen.kt`:** A adds one row in the Feedback group and extends `feedbackTemplate()`.
   B doesn't touch this file.

## A. Check EQify

- **What the user sees:** Settings → Feedback → **"Check EQify"**, subtitle "See what's working and
  what to fix". A sheet lists the checks below, each with a tick or a warning, one plain sentence,
  and a **Fix** button where Android has a screen for it. At the bottom: **Copy report**.
- **Checks, in this order:**

  | Check | Good | Warning | Fix |
  |---|---|---|---|
  | EQ is on | "EQify is on." | "EQify is paused." | Turn on |
  | Not comparing | hidden | "You're hearing the original sound, without EQ." | Switch back to EQ |
  | Equalizer attached (`EqEngine.isEqualizerAttached`) | "Connected to your phone's sound." | "Couldn't connect. Another equalizer app may be in use." | none |
  | Song detection (`isNotificationServiceEnabled`) | "Can see which song is playing." | "Notification access is off, so EQify can't tell the genre." | Notification access settings |
  | Song heard (`NowPlayingState.observation`) | "Heard a song from Spotify." | "No song heard yet. Play one in a supported app." | none |
  | Output protection (`limiterDiagnosticStatus`) | "Balanced protection is running." | the wording Settings already uses for Safe | none |
  | Battery (`PowerManager.isIgnoringBatteryOptimizations`) | "Android won't stop EQify to save battery." | "Android may stop EQify in the background." | Battery optimisation list |
  | Old test build | hidden | "An old EQify build is also installed. Uninstall it, or the two will compete." | App info for `com.example.eqify` |

- **How it works:** pure `HealthCheck.kt`: `data class Facts(...)`, `data class Item(title, detail, ok, fix)`,
  `fun items(f: Facts): List<Item>` and `fun report(f: Facts, versionLines: List<String>): String`.
  `screens/HealthCheckSheet.kt` gathers `Facts` and draws the list with `EqSheet` and `SettingRow`.
  Gather them again on resume, so a fix shows as soon as the user comes back.
- **Send feedback** adds the same report below the version lines, so the user sees it before sending.
- **Edge cases:**
  - The old-build check needs `<queries><package android:name="com.example.eqify"/></queries>` in the
    manifest. That is the old **app ID**, not a component: rule 7 (never rename shipped components) is unaffected.
  - Open the battery list with `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`. Don't request the direct
    exemption: it needs an extra permission that Play restricts.
  - "Turn on" uses the same function as the Home switch.
- **Privacy:** the report has no song, artist or headphone names, only the app that was heard. Nothing is
  sent unless the user sends it. Add one line on this to `PRIVACY.md` in both repos.
- **Tests:** `HealthCheckTest`: all good; each warning alone; hidden rows stay hidden; the report never
  contains a song title or artist passed to `Facts` (keep them out of the type altogether).
  On a phone: turn off notification access, open the check, tap Fix, turn it on, come back: it's a tick.

## B. More music apps

- **What the user sees:** genre detection and Sound per app also work in JioSaavn, Gaana, Amazon Music,
  SoundCloud, Deezer and TIDAL. No new setting.
- **How it works:** add these to `AppSound.APPS`, after Apple Music:

  | App | Package to check |
  |---|---|
  | JioSaavn | `com.jio.media.jiobeats` |
  | Gaana | `com.gaana` |
  | Amazon Music | `com.amazon.mp3` |
  | SoundCloud | `com.soundcloud.android` |
  | Deezer | `deezer.android.app` |
  | TIDAL | `com.aspiro.tidal` |

- **Fix the wording too.** `NotificationAccessInfo.WHAT_EQIFY_DOES` and `PRIVACY.md` say EQify reads only
  Spotify, YouTube Music, YouTube and Apple Music. That has been wrong since 0.5.3 added five podcast apps.
  - In the app, build the sentence from `AppSound.APPS`, so it can't go out of date again.
  - In `PRIVACY.md` (both copies), list every app.
  - On Home, change "Play something in Spotify, YouTube Music, YouTube or Apple Music" to "Play something in
    Spotify, YouTube Music, JioSaavn or another supported app".
- **Edge cases:** the listener reads the notification's title and text as song and artist. An app that puts
  something else there (album, "Artist – Album", an advert) gives wrong genres. Drop any app that fails on a phone.
- **Privacy:** more apps are read, by the same rule: song title and artist only.
- **Tests:** package names are unique; the sentence names every app in `APPS`; existing `AppSoundTest` still passes.
  On a phone: one song in each app the user has. Home shows the right title and artist.

## Order

1. B (list and wording), then A (its "Heard a song from…" line uses B's labels).
2. Tests, `.\scripts\build.ps1 test` and `debug`.
3. Docs: `STATUS.md`, `AI.md`, `PRIVACY.md` in both repos, release note, version 0.5.9-beta.

## Defaults chosen (say if you disagree)

1. Check EQify only opens when tapped. It never pops up or notifies.
2. New apps are detected straight away, like the current ones.

## After this: Batch 14, once the phone checks are done

These change the sound, so they need the checklist finished first.

| Feature | Effort | Needs |
|---|---|---|
| **Night mode:** quiet parts louder and loud parts softer, can follow Quiet hours | M | Tuning by ear on a phone; it adds a compressor stage to the existing `DynamicsProcessing` |
| **Hearing check → personal curve** | L | Calibration on real headphones, and careful non-medical wording |
| **Hindi** | M | A native check of every string |

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-31 | Planner | All six package names checked on Google Play. | They open the right apps. |
| 2026-12-31 | Planner | `HealthCheckSheet` takes `notificationAccess`, `limiterText` (from `outputProtectionStatus`) and `onTurnOn` as parameters from `SettingsScreen`; those helpers stay private there. Protection counts as OK unless the limiter state is `FAILED` or `UNSUPPORTED` while the mode is Balanced. | One wording, no moved code. |
| 2026-12-31 | Planner | `SettingsScreen` already refreshes notification access on `ON_RESUME`. Hang the other refreshed facts (battery, old build) on the same kind of observer in the sheet. | No second mechanism. |
| 2026-12-31 | Planner | "Copy report" and `feedbackTemplate()` share one `report()`; the version lines move into it, not duplicated. | One text to keep right. |
| 2026-12-31 | Builder | Built as 0.5.9-beta. 296 tests pass and the debug build compiles. Not yet checked on a phone. | — |
