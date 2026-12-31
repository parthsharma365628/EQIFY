# Batch 14: plan

Chosen 2026-12-31. Target: **0.6.0-beta** (versionCode 16).

| # | Feature | Effort |
|---|---|---|
| A | **Night mode**: quieter loud parts, clearer quiet parts | M |
| B | **Hearing check**: a personal correction curve from 8 tones | M |

The user asked to keep building before the phone test. Both features change the sound, so both
are **off until the user turns them on**, and neither changes the effect chain for anyone else.

## Shared paths and how features stay apart

1. **Gain chain:** unchanged (tone → correction → bass → loudness → level match → protection).
   A is a separate stage inside the existing `DynamicsProcessing` effect, not a gain layer.
   B's result is an ordinary custom correction, so it uses the correction slot that exists.
2. **`DynamicsProcessing`:** `EqEngine` stays its only owner. The compressor stage is part of the
   configuration **only while night mode is on**. With it off, the configuration is exactly today's.
3. **Per-channel gain:** still written only by `EqEngine`. A re-attach already restores the balance.
4. **Media volume:** no new receiver. B reads the volume index directly, at the start and the end.
5. **Backup:** A adds `night_mode`. B adds nothing: custom corrections are already backed up.
6. **Quiet hours:** A reads the service's `quietNow`. It doesn't change the schedule.

## A. Night mode

- **What the user sees:** Settings → Sound, below Quiet hours: **"Night mode"**, "Softens loud parts and
  lifts quiet ones, for listening at low volume", with three choices: **Off / Quiet hours / On**. Off by default.
  - "Quiet hours" picked while Quiet hours is off: the subtitle says "Turn on Quiet hours to use this."
  - Output protection isn't Balanced, or the limiter isn't available: "Needs Balanced output protection."
  - The stage couldn't be added on this phone: "Not supported on this phone."
- **Pure logic, `NightMode.kt`:**
  - `enum class NightModeSetting { OFF, QUIET_HOURS, ON }`, with `fromStorage(value: String?)` (unknown → OFF)
    and `isActive(quietNow: Boolean)`.
  - Constants: threshold −32 dB, ratio 2.5, knee 6 dB, make-up gain +8 dB, attack 10 ms, release 250 ms.
  - `outputDb(inputDb: Float): Float`, the hard-knee curve, used only to test the constants.
- **`EqEngine`:**
  - `private var nightModeRequested = false`, `private val _nightModeActive = MutableStateFlow(false)` and its public flow,
    `private var nightModeUnsupported` exposed through a small flow as well.
  - `fun setNightMode(on: Boolean)`: return if unchanged; store it; if a processor is attached, call
    `attachLimiterToSession(currentSessionId)` again (use the id the current attachment really uses).
  - In `attachLimiterToSession`: when night mode is requested, pass `true, 1` for the MBC stage and
    `setMbcAllChannelsTo(Mbc(true, true, 1).apply { setBand(0, MbcBand(...)) })`, cutoff 20 kHz, noise gate
    at −90 dB and expander ratio 1 (so neither acts).
  - If building or enabling **with** the stage throws: log it, set unsupported, and attach once more **without** it. Protection must
    never be lost because of night mode. Don't loop: the retry never asks for the stage.
  - `nightModeActive` is true only when the stage is in the configuration and the effect is enabled.
- **Service:** collect the setting; call one small `updateNightMode()` there and where `quietNow` changes.
- **Setting:** key `night_mode` (string), `BackupCodec.SETTINGS` as `STRING`, bad values read as OFF.
- **Change log:** "Night mode on" and "Night mode off", only when it changes.
- **Tests:** storage values; `isActive` for all six combinations; `outputDb`: −50 dB rises, −6 dB falls, never decreases as
  the input rises, and 0 dB in stays below the limiter threshold.

## B. Hearing check

- **What the user sees:** Headphones → the add-correction menu → **"Hearing check"**. A sheet:
  1. Intro: "Find the sounds you hear less well, and EQify will lift them gently. Takes about 2 minutes. Wear your headphones,
     sit somewhere quiet, and set the volume to about half. **This isn't a medical test.** If you're worried about your hearing,
     see a doctor." Button **Start**.
  2. Eight steps, "Tone 3 of 8": a pulsing tone and a slider: "Move the slider until you can only just hear the tone."
     **Next** / **Back**, and **I can't hear it** (uses the loudest level).
  3. Result: the curve (reuse `ToneCurve`), one plain sentence, **Save and use** and **Discard**. It says it replaces the current
     headphone correction, because the tones were played through these headphones without one.
- **Order:** 1 kHz first (it's the reference), then 3k, 6k, 12k, 600, 310, 170 and 60 Hz.
- **Pure logic, `HearingCheck.kt`:**
  - Normal threshold for each band, dB SPL, interpolated from ISO 226:2003 at 60, 170, 310, 600, 1k, 3k, 6k and 12k Hz:
    `38.5, 17.0, 8.8, 3.3, 2.4, -5.8, 4.2, 12.5`.
  - `gains(levelsDb: List<Float>): List<Float>`: the difference from normal, relative to 1 kHz:
    `(level[b] − level[1k]) − (normal[b] − normal[1k])`. Differences within ±5 dB count as 0. Otherwise multiply by 0.4, and limit to −3…+6 dB;
    60 and 170 Hz to +3 dB, because room noise hides low tones. Round to 0.5 dB.
  - Bad input (wrong size, not finite) → all zero.
  - `summary(gains)`: "Lifts the highs a little." and similar; all zero → "Your hearing is even. No correction needed." (then no Save button).
- **Playback, `HearingTonePlayer.kt`:** one looping `AudioTrack` (static, float PCM, `USAGE_MEDIA`), one second long: 0.6 s tone with 30 ms fades, 0.4 s silence.
  Build the samples in a pure, tested function. Level through `track.setVolume`, from −80 to −10 dBFS (−20 dBFS from 1 kHz up).
  Start each tone at a quiet middle level (−50).
- **During the check:** ask for transient audio focus, so music pauses; `EqState.setBypassed(true)`, so the tones play flat. Put both back when
  the sheet closes for any reason (`onDispose`). Losing focus stops the tone and closes the check.
- **Volume changed during the check** (index differs at the end): don't show a result. Say "The volume changed, so the result wouldn't be right." and offer to start again.
- **Not on headphones** (phone speaker): the intro says "Connect headphones first", and Start is disabled.
- **Saving:** `customEqProfiles.importProfile("My hearing", …)`, then the existing `selectCustomProfile(id)`. Respect how existing imports handle duplicate names.
- **Privacy:** only the final curve is saved, never the levels. One line in `PRIVACY.md`: it stays on the phone, and is in a backup only as a correction curve.
- **Tests:** normal hearing → all zero whatever the volume; a 20 dB high-tone loss → +6 at most and lows at 0; low bands never above +3; bad input → zero;
  samples start and end at 0 and never exceed the peak.

## Order

1. A, then B. 2. Tests and debug build. 3. Docs: `STATUS.md`, `AI.md`, `README.md` only if it lists features, `PRIVACY.md`,
   `DEVICE_TEST_CHECKLIST.md` (sections 12 and 13, title range to 0.6.0), release note `v0.6.0-beta.md`, versions.

## Defaults chosen (say if you disagree)

1. Night mode is off, and needs Balanced protection rather than turning it on by itself.
2. The hearing check has one curve for both ears: EQify's equalizer can't treat each ear differently.
3. Boosts are deliberately small (40% of the difference, +6 dB at most).

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-31 | Builder | Unplugging the headphones during the tones goes back to the intro. | So a tone never moves to the speaker. |
| 2026-12-31 | Builder | A device marked "Not headphones" also disables Start. | Same rule safe listening uses. |
| 2026-12-31 | Builder | `README.md` not changed. | It doesn't list features. |
| 2026-12-31 | Planner | The check closes when the app goes to the background. | The tone would keep looping and the EQ stay bypassed. |
| 2026-12-31 | Planner | After the 1 kHz tone, the check asks for a higher or lower volume if the other tones wouldn't fit the range. A tone not heard at its loudest level is never cut. | At a low volume the 60 Hz tone can't be reached, which would have turned bass down by mistake. |
| 2026-12-31 | Planner | Turning night mode on again clears "Not supported" and tries once more. | One temporary failure shouldn't last until the app restarts. |
| 2026-12-31 | Planner | 0.6.1: the hearing result names each area once, by its biggest change. | It could say it lifts and softens the same area. |
| 2026-12-31 | Planner | 0.6.1: fixes to older screens found in the same check: one tick only in a device's Sound choices, and no broken words with large text on a small screen. | Found by clicking through a simulated Android. |
