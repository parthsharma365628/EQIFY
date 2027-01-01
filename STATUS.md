# EQify status

The one place that says what's built and what's been checked on a device. Update it
with every release: `CLAUDE.md` asks for this after each implementation.
Last updated: 2027-01-01, **0.15.0-beta** (versionCode 30). The 0.15.0 rows were checked on the emulator (2027-01-01), which has no sound.

0.14.0 was clicked through in a simulated Android (Robolectric, versions 8 to 15): the real
screens and service, thousands of random taps, no crash. The widgets, tiles, automation commands,
backup round trip and song detection were tested there too. It has no sound, so nothing
below counts as device-validated because of it. Dialogs with a text field couldn't be tested there.

Design detail is in the feature plans; product goals are in `EQify_Android_PRD_v2.md`.

**Status values**
- **Device-validated:** run and checked on a real phone.
- **Emulator-checked:** run and checked on the Android emulator. Screens, permissions and song detection behave as on a phone; audio effects don't, so sound still needs a phone.
- **Built:** in a release build and covered by unit tests, but not yet checked on a device.
- **Prototype:** debug builds only.
- **Not started.**

"Built" is most of the table: device testing is the first item on the roadmap (PRD Section 10).

## Core sound

| Feature | Version | Status | Notes |
|---|---|---|---|
| Next favourite for Tasker | 0.15.0 | Emulator-checked | `NEXT_PRESET`, behind "Allow other apps". Ignored with "Allow other apps" off; with it on, each command moved to the next favourite. **Not device-tested.** |
| Favourites on the app icon | 0.15.0 | Emulator-checked | The first two favourites, on long-press (`PresetShortcutPublisher`). Android lists both shortcuts. Tapping one was not tested. **Not device-tested.** |
| Search presets | 0.15.0 | Emulator-checked | In the preset list, by name or description. "bass" left only the matching presets. **Not device-tested.** |
| Any sleep timer length | 0.15.0 | Emulator-checked | Sleep timer → Another length: 5 to 180 minutes. A 90-minute timer started. Not run to the end. **Not device-tested.** |
| Presets tile | 0.14.0 | Built | Quick Settings tile: tap for the next favourite (`PresetTileService`). **Unit-tested and run in a simulator; not device-tested.** |
| Duplicate a preset | 0.14.0 | Built | In every preset's three-dot menu. **Run in a simulator; not device-tested.** |
| Emulator fixes | 0.13.1 | Built | Save after renaming, backup messages on screen, honest merge message, widget previews. **Unit-tested and run in a simulator; not device-tested.** |
| New headphones play without another pair's correction | 0.13.0 | Built | Until a model is picked; the other pair's correction returns with it. **Unit-tested and run in a simulator; not device-tested.** |
| Compare with and without correction | 0.12.0 | Built | Headphones screen, at matched loudness; nothing is saved. **Run in a simulator; not device-tested.** |
| Preset descriptions | 0.12.0 | Built | A few words under each preset (`SoundLayers.plain`). **Unit-tested and run in a simulator.** |
| What's changing your sound | 0.11.0 | Built | First row under Settings → Sound: lists what is on, each with "Turn off" (`ActiveSound.kt`). **Unit-tested and run in a simulator; not device-tested.** |
| No headphones until chosen | 0.11.0 | Built | A new install no longer assumes a Sony model or its correction. **Run in a simulator; not device-tested.** |
| Overall tone | 0.10.0 | Built | Settings → Sound: warmer or brighter on top of every preset (`ToneTilt.kt`), neutral by default. **Unit-tested and run in a simulator; not device-tested.** |
| Mix two presets | 0.10.0 | Built | A "Mix" side in Compare presets: the halfway point, ready to save. **Unit-tested and run in a simulator; not device-tested.** |
| Favourites on Home | 0.10.0 | Built | Starred presets as buttons under Auto EQ; hidden with no stars. **Run in a simulator; not device-tested.** |
| Indian music genres | 0.9.0 | Built | Settings → Detection, off by default: automatic EQ also uses Bollywood, Punjabi, South Indian and Indian Classical (`IndianGenres.kt`). The presets are always in the lists. **Curves not tuned by ear. Unit-tested and run in a simulator; not device-tested.** |
| Gentle start | 0.9.0 | Built | Off by default: when headphones connect, volume above 50% drops to 50%. **Unit-tested and run in a simulator; not device-tested.** |
| Compare presets | 0.8.0 | Built | EQ screen menu: switch between the current sound and any preset at matched loudness. **Unit-tested and run in a simulator; not device-tested.** |
| Sleep countdown fix | 0.7.2 | Built | The notification, widget, tile and watch now count down each minute. Watch buttons are off, with a hint, while EQify isn't running on the phone. **Run in a simulator; the phone-to-watch link is not tested.** |
| Song detection reliability | 0.7.1 | Built | Picks up music that was already playing when EQify starts; ignores alerts and offers from music apps (`MediaNotificationRules.kt`); asks Android to reconnect if the listener is dropped. **Unit-tested and run in a simulator; not device-tested.** |
| Quick fixes | 0.7.0 | Built | EQ screen menu: seven plain complaints ("Too boomy", "Voices are too quiet"), each a small tone change. Unsaved until Save; Undo in the sheet. **Unit-tested and clicked through in a simulator; not device-tested.** |
| Headphone correction strength | 0.7.0 | Built | Headphones screen, on the selected headphone's card: 25–100%, for all headphones, default 100%. Shared profiles keep the full correction; GraphicEQ export uses the strength. Backed up. **Unit-tested and clicked through in a simulator; not device-tested.** |
| Night mode | 0.6.0 | Built | Settings → Sound: Off / Quiet hours / On. A compressor stage inside the Balanced processor that softens loud parts and lifts quiet ones; not configured while off. Off by default. Backed up. **Compiled and unit-tested; not device-tested.** |
| Hearing check | 0.6.0 | Built | Headphones → Add correction: 8 tones, a gentle curve saved as the custom correction "My hearing" (one for both ears). Not a medical test; the levels aren't saved. **Compiled and unit-tested; not device-tested.** |
| Check EQify | 0.5.9 | Built | Settings → Feedback → Check EQify: what works, what to fix, Copy report. Send feedback includes the same report. **Compiled and unit-tested; not device-tested.** |
| More music apps | 0.5.9 | Built | JioSaavn, Gaana, Amazon Music, SoundCloud, Deezer and TIDAL added to `AppSound.APPS` (genre detection and Sound per app). **Compiled and unit-tested; not device-tested.** |
| Undo | 0.5.7 | Built | EQ screen header, up to 10 steps: preset picks, slider drags (one per drag), Reset, "Use now". Memory only; changes from the widget, Tasker or auto-genre aren't recorded. Not device-tested. |
| Tune by ear | 0.5.8 | Built | EQ screen menu: 5 A-or-B choices (bass, treble, mids, then finer bass and treble), random A/B order, Match loudness on during the quiz. Result shown as unsaved changes; Save keeps it (a genre's curve, for customisable genres). One undo step. **Compiled and unit-tested; not device-tested.** |
| Export as GraphicEQ | 0.5.6 | Built | Share sheet (EQ and Headphones screens) → "Save GraphicEQ": one `GraphicEQ:` line for Wavelet, Equalizer APO and others. Tone + correction + bass (per the include ticks) via `combineGains`; no loudness, level match or protection. 8 points plus 20 Hz and 20 kHz edges, so close, not exact. **Compiled and unit-tested; not device-tested.** |
| Sound per app | 0.5.5 | Built | Settings → Sound → Sound per app: a preset per playing app (Spotify, YouTube Music, YouTube, Apple Music, JioSaavn, Gaana, Amazon Music, SoundCloud, Deezer, TIDAL, Pocket Casts, AntennaPod, Podcast Addict, Castbox and Audible). A device preset wins; manual changes win over both. Reuses the fixed-preset path. Backed up; follows preset rename and delete. **Compiled and unit-tested; not device-tested.** |
| Learn genre from your fixes | 0.5.4 | Built | `ArtistLearning.kt`: 2 or more agreeing per-track fixes for an artist (more than all other fixes combined) set that genre for their other songs. Home shows "Learned from your fixes". Reads the existing correction table; no schema change, no setting. A track's own fix still wins. **Compiled and unit-tested; not device-tested.** |
| Podcast and audiobook detection | 0.5.3 | Built | `SpokenAudio.kt`: podcast apps (Pocket Casts, AntennaPod, Podcast Addict, Castbox, Audible), playback speed, or a 30+ minute track with no music keyword. Uses the existing Podcast curve; skips Last.fm and iTunes. Speed and length read from the media session once per track. **Not device-tested; build and tests not run (no JDK on this machine at the time).** |
| Automatic genre detection | 0.1 | Device-validated (earlier path); **app-scoped coordinator emulator-checked** (2026-11-27, 0.5.0-beta debug, after the package rename) | Chain: user correction → local detector → optional Last.fm → iTunes. The Node backend step is **off in release builds** (no `https` URL configured). |
| Genre source and confidence display | 0.1 | Built | Heuristic confidence, not a probability. |
| Genre correction, recent tracks | 0.1 | Built | Room-backed; corrections can point at the user's own presets. |
| Customisable genre curves | 0.1 | Built | Users can edit each built-in genre's curve. |
| Genre strength | 0.2 | **Emulator-checked** (slider, 2026-11-27) | Scales only automatic genre EQ, globally or per device. The audible effect still needs a phone. |
| AutoEQ headphone correction (6,000+ profiles) | 0.1 | Device-validated | Static JSON on GitHub Pages; catalog cached, profiles downloaded on demand. |
| Headphone detection (Bluetooth, USB-C, wired) | 0.1 | Built | Remembers the choice per device; no correction on the speaker or "Not headphones" devices. |
| "No correction" choice for headphones | 0.5.1 | Built | Headphones screen row, Home auto-pick banner action and "Off" in the device sheet. Remembered per device as `NoCorrection`. Still counts as headphones for safe listening and Orbit. Not yet device-tested. |
| Custom correction import: GraphicEQ | 0.1 | Built | File or pasted autoeq.app table. |
| Custom correction import: ParametricEQ | 0.5 | Built | AutoEQ `ParametricEQ.txt`; RBJ biquads; each band takes the mean response over its frequency span. Preamp ignored (protection handles headroom). |
| Manual 8-band EQ, presets, A/B bypass | 0.1 | Device-validated | |
| Match loudness (A/B) | 0.5 | Built | EQ lowered by its mean boost while comparing; off when leaving the EQ screen. |
| Dialogue preset | 0.5 | Built | Built-in, not offered as a genre. |
| Preset favourites and reorder | 0.5 | Built | Follow renames and deletes; in backups. |
| Bass boost | 0.1 | Device-validated | Off / +3 / +6 / +9 dB. |
| Ease bass at high volume | 0.3 | Built | Above 60% volume, bass fades to half at full volume. Off by default. |
| Loudness compensation | 0.4 | Built | Below 50% volume, adds bass and treble. Off by default. Never overlaps bass easing (tested). |
| Output protection (Balanced limiter / Safe / Off) | 0.1 | Device-validated | Balanced needs Android 9+. |
| Smooth EQ transitions | 0.1 | Built | 250 ms ramp on genre and correction changes. |
| Stereo balance | 0.5 | Built | Needs Balanced protection; otherwise links to Android's own setting. |
| Per-device sound ("My devices") | 0.2 | Built | Each output can follow genre or use a preset, with its own bass and strength. |
| Remember volume per device | 0.5 | Built | Off by default; never above the volume limit. |
| Sound layers graph | 0.2 | Built | Tone, correction, bass and total, with a plain-language summary. |
| Live spectrum | 0.5 | Built | `Visualizer`; asks for "Record audio" only when you tap it. Reads EQify's output, never the microphone. 0.5.2: bars show the sound as played (-50 dB range) with a line for the EQ curve ("EQ off" when paused or bypassed); a small 12-bar pill in the Home top bar (Settings → Appearance → Mini spectrum on Home, on by default). Reads the EQ's session first, then session 0. Not yet device-tested. |
| Test sounds | 0.4 | Built | Low/mid/high, left only, right only, 20 Hz–20 kHz sweep. |
| Haptic slider ticks | 0.5 | Built | |

## Listening health

| Feature | Version | Status | Notes |
|---|---|---|---|
| Safe-listening reminders | 0.5 | Built | WHO–ITU H.870: 80 dB / 40 h a week (adults) or 75 dB (sensitive), 3 dB exchange rate, rolling 7 days, headphones only. **Estimated** from volume, not measured (Android's own sound-dose data has no app API). Reminders at each 100%. On by default. |
| Listening by day | 0.8.0 | Built | Settings → Safe listening: the last 7 days as bars (estimated). **Unit-tested and run in a simulator; not device-tested.** |
| Volume limit | 0.4 | Built | 50–90% of media volume. Off by default. |
| Quiet hours | 0.5.8 | Built | A nightly schedule (choices 9 pm–12 am to 6–9 am) that tightens the volume limit to 50%. Checked once a minute in the service; drops the volume when it starts, never raises it. Off by default. Backed up. **Compiled and unit-tested; not device-tested.** |
| Sleep timer | 0.4 / 0.9.0 | Built | 15–60 min or end of track; 30 s, 2 min or 5 min fade and "Add 10 min" (0.9.0, not device-tested), pause through audio focus, volume restored. |

## Controls outside the app

| Feature | Version | Status | Notes |
|---|---|---|---|
| Favourite-presets widget | 0.5.7 | Built | 4×1, first 3 favourites, the one in use highlighted. Taps use ACTION_SET_PRESET. Refreshes via ExternalStatus and when favourites change. Not device-tested. |
| Notification controls | 0.3 | Built | Pause/Resume, Bass cycle, Cancel sleep. |
| Quick-settings tiles | 0.1 / 0.5 | Built | EQ on/off (0.1), Bass and Sleep timer (0.5). |
| Home screen widget | 0.4 | Built | Status, Pause and Bass. |
| App-icon shortcuts | 0.4 | Built | Pause, Bass, Sleep in 30 min. |
| Tasker / automation | 0.4 | Built | Allowlisted broadcast commands. **Off by default.** |
| Wear OS remote | 0.5 | Built | Separate APK, same ID and signing key; sideloaded. |

## Insight, sharing and data

| Feature | Version | Status | Notes |
|---|---|---|---|
| Your week in sound | 0.2 | Built | Genres, top artists, time of day, shareable card. Counts detected songs. |
| "What changed" log | 0.5 | Built | In memory only; no song titles. |
| Profile sharing (code, file, QR, link) | 0.1 | Partly device-validated | QR scanning via Google's code scanner (no camera permission). |
| Automatic backup | 0.8.0 | Built | Weekly, when EQify opens, to a folder the user picks; keeps its newest 5. Off by default. Folder not in backups. **Unit-tested and run in a simulator; not device-tested.** |
| Backup and restore | 0.3 | Built | Replace or Merge, validated before applying, Undo. Never includes history, listening dose, device volumes or the automation switch. |

## App, release and quality

| Feature | Version | Status | Notes |
|---|---|---|---|
| What's new after an update | 0.12.0 | Built | One banner on Home, then a list; also in Settings → About (`WhatsNew.kt`). **Unit-tested and run in a simulator; not device-tested.** |
| Search in Settings | 0.11.0 | Built | Finds rows by name, description or other words, and scrolls to them. **Unit-tested and run in a simulator; not device-tested.** |
| Onboarding tour | 0.4 | **Emulator-checked** (2026-11-27) | Three pages, then the permission steps; replay from Settings. |
| Landscape and tablet layout | 0.4 | Built | Navigation rail at 600 dp+; side-by-side EQ in landscape. |
| Themes | 0.1 | Device-validated | |
| In-app update check | 0.2 | Built | Daily, against the public releases repo. |
| Crash reporting (Sentry) | 0.1 | Built | Opt-out, scrubbed. |
| Signed release builds, R8 | 0.1 | Done | `RELEASING.md`. |
| Orbit stereo-motion prototype | — | Prototype | Debug only (Shreyansh); a possible step toward spatial audio. |

## How to update

- **A new feature:** add a row with its version and status **Built**.
- **After testing on a phone:** change it to **Device-validated**, and add the device and date in Notes (for example, "Pixel 7, Android 15, 2026-12-02").
- **After testing on the emulator:** use **Emulator-checked** with the date. Audio features stay **Built** until heard on a phone.
- **Testing tip:** uninstall any old `com.example.eqify` build first. It keeps its own notification access and EQ, so two equalizers compete and the new app can't detect songs.
- **A problem found on a device:** keep it **Built**, note the problem, and link the issue.
