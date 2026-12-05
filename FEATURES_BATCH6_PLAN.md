# Batch 6: plan

Chosen 2026-12-03. Target: **0.5.2-beta** (versionCode 8). Plan only until built.
Build after Batch 5 ("No correction") is committed: this batch touches `HomeScreen.kt` too.

| # | Feature | Effort |
|---|---|---|
| A | Spectrum shows the EQ's effect | S |
| B | Mini spectrum in the Home top bar | S |

## What the user reported (phone test, 2026-12-03)

- The live spectrum works, but moving the EQ makes no visible difference.
- It is hidden in a sheet ("Live spectrum" row on Home), which makes it useless.
  It should be small and always visible in a corner, as discreet as a phone's
  status pill. **Do not build a "Dynamic Island" or any overlay outside the app.**

## Why the EQ has no visible effect (from the code)

`screens/SpectrumSheet.kt` and `SpectrumBars` in `Batch4Logic.kt`:

1. **`SCALING_MODE_NORMALIZED`.** Android scales every capture to full volume, so any
   overall boost or cut from the EQ is undone before we draw it.
2. **The scale hides small changes.** Each bar maps -70 dB…0 dB to 0…1. A ±6 dB EQ
   change moves a bar by under 9% of its height, on top of music that jumps by more
   than that every frame.
3. **Possibly the wrong tap point.** It uses `Visualizer(0)` (the global output mix),
   while the EQ is attached to the player's own audio session (`EqEngine.attachToSession`).
   On some phones the global mix is captured before per-session effects. Must be
   checked on the phone.

## Shared paths and how features stay apart

1. **One `Visualizer` at a time.** Only one owner creates it: a new small class,
   `SpectrumSource` (Android side), used by both the mini view and the sheet. The
   mini view pauses while the sheet is open, so there are never two `Visualizer`s.
2. **Gain chain:** unchanged. The spectrum only reads `EqState.activeBandGains`
   (to draw the curve) and the audio. It never writes gains.
3. **Audio session:** read-only. `EqEngine` exposes its current session id as a
   read-only `StateFlow<Int>` (it already has `currentSessionId`). Nothing else
   about `EqEngine` changes.
4. **Backup:** one new setting, `mini_spectrum` (Boolean, default `true`). Add it to
   `UserPreferencesRepository` with `pref { }` and to `BackupCodec.SETTINGS`.
5. **Outside surfaces:** none. No widget, tile or watch change.
6. **Permission:** still `RECORD_AUDIO`, still asked only when the user taps the
   spectrum. Never at app start.

## A. Spectrum shows the EQ's effect

- **What the user sees:** in the full spectrum sheet, the bars plus a thin line over
  them showing the EQ curve that is active right now (tone + correction + bass, the
  same values as `EqState.activeBandGains`). Moving a slider moves the line at once,
  and the bars follow the sound. Change the note under the graph to: "Bars: the
  sound after EQify. Line: your EQ."
- **How it works:**
  - `SpectrumBars` (pure): use `SCALING_MODE_AS_PLAYED` and a narrower range, -50 dB
    to 0 dB, so a 6 dB change is about 12% of a bar.
  - Add a pure `SpectrumBars.curvePoints(gains: FloatArray, bars: Int): FloatArray`,
    which maps the 8 EQ bands (their centre frequencies are already defined for the
    EQ) onto the bars' log frequency axis, interpolating in log frequency. The output
    is in dB, ±12. The line is drawn with 0 dB at mid-height.
  - `SpectrumSource`: try `Visualizer(sessionId)` with the EQ's current session first.
    If that fails or the session is 0, fall back to `Visualizer(0)`. When the session
    changes, release the old one and open the new one.
- **Edge cases:** EQ paused or bypassed: draw the line flat, labelled "EQ off". No
  music: bars at rest, line still shown. `Visualizer` refused: keep the existing
  warning, and still draw the line.
- **Privacy:** no change. Nothing is saved or sent; the microphone is never used.
- **Tests (JVM):** `curvePoints`: a flat EQ gives all zeros; a +6 dB band-1 boost
  peaks near 60 Hz and is about 0 above 1 kHz; the output length equals `bars`.
  `fromFft`: a -6 dB input reads lower than a 0 dB input by about 12% of the range.
- **Phone check:** with music playing, move the 60 Hz slider from 0 to +9 dB. The line
  rises at once, and the left bars rise visibly. If the bars still don't move, note
  which `Visualizer` session was used (log line) in this plan's correction log.

## B. Mini spectrum in the Home top bar

- **What the user sees:** a small pill (about 56 × 20 dp, 12 thin bars, accent colour)
  in the Home top bar, next to the sleep and settings icons. It moves with the music
  while Home is on screen. Tapping it opens the full spectrum sheet. It's not a popup
  or an overlay: it sits in the app's own top bar.
  - Before the permission is given: the pill shows 12 short, still bars, and a tap
    opens the sheet, which asks for the permission as today.
  - Settings → Display: **"Mini spectrum on Home"**, on by default.
  - Remove the "Live spectrum" row from Home; the pill replaces it.
- **How it works:**
  - `MiniSpectrum` composable in `screens/SpectrumSheet.kt`, using `SpectrumSource`.
    12 bars = `SpectrumBars` with `BARS` taken as a parameter (keep 32 for the sheet).
  - It runs only while Home is on screen **and** the app is in the foreground
    (`LifecycleResumeEffect` or a lifecycle check). It releases the `Visualizer` when
    either stops, so there's no battery drain in the background.
  - Update the mini view at 15 frames per second (`delay(66)`); the sheet stays at 30.
  - Hide the pill completely when the setting is off.
- **Edge cases:** permission granted but `Visualizer` refused: the pill shows still
  bars; the sheet explains why. Landscape and tablet: same pill in the top bar.
  TalkBack: content description "Live spectrum. Opens a larger view."
- **Privacy:** same as A. Update `PRIVACY.md` (both copies) only if the wording
  "only while this screen is open" is there: it becomes "only while the Home screen
  or the spectrum view is open".
- **Tests (JVM):** `fromFft` with a 12-bar count returns 12 values in 0..1. The
  setting's default is `true`, and it's in `BackupCodec.SETTINGS`.
- **Phone check:** the pill moves with music; leave the app and come back (it stops
  and restarts); open the sheet (pill pauses, sheet works); turn the setting off
  (pill gone).

## Order

1. A's pure parts in `Batch4Logic.kt` (scaling range, `curvePoints`, bar count) + tests.
2. `EqEngine` read-only session flow; `SpectrumSource`.
3. A: curve line and new note in the sheet.
4. B: setting + backup entry, `MiniSpectrum`, top bar, remove the Home row.
5. `.\scripts\build.ps1 test`, then `.\scripts\build.ps1 debug`.
6. Docs: `STATUS.md` (Live spectrum row: note the curve and the mini view), `AI.md`
   (one `Visualizer` owner; the mini spectrum runs only while Home is resumed), version
   0.5.2-beta / 8, release note in `eqify-releases/release-notes/`, this plan's log.

## Defaults chosen (say if you disagree)

1. The pill sits in Home's top bar only, not on every screen.
2. It's on by default, but needs a tap to grant the permission, so nothing is asked
   unprompted.
3. The EQ curve line is the honest way to show the EQ. The bars alone can't show a few
   dB clearly on real music.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-03 | Planning | Plan written. | Phone test: EQ not visible on the spectrum; spectrum hidden in a sheet. |
| 2026-12-03 | Claude | **Implemented as planned.** New: `SpectrumSource.kt`. Changed: `Batch4Logic.kt` (`SpectrumBars`: -50 dB floor, bar count parameter, `curvePoints`, `barCentreHz`), `EqEngine` (read-only `sessionId`), `SpectrumSheet.kt` (curve line, `MiniSpectrum`), `HomeScreen`/`HomeViewModel`, `SettingsScreen`/`SettingsViewModel`, `UserPreferencesRepository`, `BackupCodec`, `PRIVACY.md` (both copies). Tests: 239 pass, debug build OK. Version 0.5.2-beta (code 8).<br>Differences: the Settings switch is in the **Appearance** group (there is no "Display" group). The "setting defaults to true" test is not a JVM test (the default lives in a DataStore lambda); the backup entry is tested.<br>Not verified: which `Visualizer` session works on the phone (see the log line `Spectrum: Using ...`). | Record the actual source state. |
