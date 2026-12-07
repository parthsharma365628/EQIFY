# Batch 9: plan

Chosen 2026-12-06. Target: **0.5.5-beta** (versionCode 11). Plan only until built.
Build after Batch 8 (artist learning) is compiled, tested and committed: both bump the
version and edit `STATUS.md`/`AI.md`.

| # | Feature | Effort |
|---|---|---|
| A | Sound per app | S |

## What exists already

- `com.example.eqify.MediaListenerService` passes `PlaybackFacts(packageName, …)` into
  `NowPlayingState.observation` (Batch 7). So the playing app's package is already known.
- Per-device sound: `DeviceProfiles.resolve` gives `EffectiveSound.devicePreset`. In
  `EqProcessingService`, `pipe.devicePreset != null` means "use this preset, no genre,
  no genre strength" (lines ~567, 682, 699, 718, 756). App presets reuse this path.
- Preset rename/delete follow-through: `UserPreferencesRepository` ~367/370 calls
  `DeviceProfiles.renamePreset/removePreset`.
- The device sheet (`screens/DeviceSettings.kt`) already has a preset picker.

## The problem

YouTube videos get a music genre (or the "Pop" default). Some users want Dialogue for
YouTube and genre-following for Spotify. Today the only fixed-preset option is per device.

## Shared paths and how features stay apart

1. **Precedence (one place, pure):** manual slider change → **device preset** → **app
   preset (new)** → automatic genre. The device wins because it describes hardware
   (car speakers, a phone speaker); the app describes content.
2. **Gain chain:** unchanged. The app preset goes into the existing `pipe.devicePreset`
   slot, so tone → correction → bass → loudness → level match → protection stays as is.
   Rename the pipe field to `fixedPreset` with a one-line comment ("device or app
   preset"). Don't rename `EffectiveSound.devicePreset`.
3. **Manual path:** untouched. It never reads the app preset.
4. **Genre detection:** untouched. `GenreCoordinator` still detects, so stats and recent
   tracks keep working; the detected genre just isn't applied while an app preset is set.
5. **Backup:** one new setting, `app_presets`. Back it up the way `device_profiles` is
   (the structured field in the backup data, ~lines 641/675), not as a plain
   `BackupCodec.SETTINGS` entry, if that's how device profiles go. Follow the existing
   pattern.
6. **Outside surfaces:** none change. They show the tone name, which already reflects the
   applied preset.

## A. Sound per app

- **What the user sees:** Settings → Sound → **"Sound per app"**. It lists the apps
  EQify listens to (Spotify, YouTube Music, YouTube, Apple Music, Pocket Casts,
  AntennaPod, Podcast Addict, Castbox, Audible). Each shows "Same as default" or a
  preset name. Tapping one opens the same preset picker the device sheet uses, with
  "Same as default" first. Every app starts at "Same as default".
  - While an app preset applies, Home's tone name shows the preset (existing display
    code), and the genre-strength slider hides (the existing `devicePreset == null` check
    must use the combined value; see Wiring).
  - Footnote under the list: "A preset set for a device (My devices) wins over this."
- **How it works:**
  - **New pure file `AppSound.kt`:**
    ```kotlin
    object AppSound {
        /** package → label, in list order. The listener's package list must stay a superset. */
        val APPS: List<Pair<String, String>>
        fun fixedPreset(devicePreset: String?, appPresets: Map<String, String>, packageName: String?): String?
            = devicePreset ?: packageName?.let(appPresets::get)
        fun encode(map: Map<String, String>): String          // "v1:" + URL-encoded pkg=preset|…
        fun decode(raw: String?): Map<String, String>          // malformed entries skipped, never thrown
        fun renamePreset(map: Map<String, String>, from: String, to: String): Map<String, String>
        fun removePreset(map: Map<String, String>, name: String): Map<String, String>
    }
    ```
    Copy the encode/decode style of `DeviceProfiles` (same `enc`/`dec`, same "v1:" prefix).
  - **`UserPreferencesRepository`:** key `APP_PRESETS = stringPreferencesKey("app_presets")`,
    `val appPresets = pref { AppSound.decode(it[Keys.APP_PRESETS]) }`,
    `suspend fun setAppPreset(pkg: String, preset: String?)` (null removes it). In the
    existing preset rename/delete functions (~367/370), also edit the app map.
  - **`EqProcessingService`** (~line 567): replace
    `DeviceSoundCoordinator.state.map { it.effective.autoGenre to it.effective.devicePreset }`
    with a `combine` of that flow, `repository.appPresets` and
    `NowPlayingState.observation.map { it?.facts?.packageName }.distinctUntilChanged()`,
    producing `autoGenre to fixedPreset`, where
    `fixedPreset = AppSound.fixedPreset(devicePreset, appPresets, pkg)` and
    `autoGenre = if (fixedPreset != null) false else effective.autoGenre`. Rename
    `devicePreset` → `fixedPreset` in `EqPipe`, `AutoToneState`, `AutoSnapshot` and their
    uses in this file. Nothing else in the gain code changes.
  - **Home genre-strength row** (`HomeScreen.kt:185`) and `EqScreen.kt:137`: they check
    `effective.devicePreset == null`. Leave them. **shortcut:** the strength row can
    still show while an app preset applies; it has no effect then. Fix it if users
    notice. Add this as a code comment at `HomeScreen.kt:185`.
  - **UI:** a new section in `SettingsScreen` (Sound group) opening a sheet that lists
    `AppSound.APPS`. Reuse the device sheet's preset picker composable. If it's private,
    make it `internal`; don't copy it.
- **Edge cases:**
  - The app stops: the observation stays until the notification goes, so the preset
    stays. It's the same as genre today.
  - The listener is off or there's no package: no app preset, genre as today.
  - An app preset points at a deleted preset: removed by `removePreset`, back to "Same
    as default".
  - A built-in preset name (Dialogue, Rock): the existing fixed-preset code already
    resolves built-in, customised built-in and user presets, else Flat.
  - Manual slider change: wins as today.
- **Privacy:** no change. The package name never leaves the phone and isn't logged in
  history.
- **Tests (JVM, `AppSoundTest.kt`):**
  - `fixedPreset`: device preset wins; app preset applies when there's no device
    preset; unknown package or null package gives null.
  - Round trip `encode`/`decode`, including names with `|`, `=` and `,`; malformed input
    gives an empty map.
  - `renamePreset`/`removePreset`.
  - Every `APPS` package is in the listener's package list. If `SUPPORTED_PACKAGES` is
    private, move the list into `AppSound` (or `SpokenAudio`) and have the listener use
    it, so there's one source. Keep the listener's class name and package (rule 7).
  - The backup round trip includes `app_presets`.
- **Phone check:** set YouTube to Dialogue. Play a YouTube video and check that Home
  shows Dialogue. Switch to Spotify and check that it follows genre. Set the phone
  speaker device to a preset and play YouTube: the device preset wins.

## Order

1. `AppSound.kt` + `AppSoundTest.kt` (move the package list if needed).
2. Preference key, flow, setter, rename/delete follow-through, backup.
3. `EqProcessingService`: combined fixed preset, field rename.
4. UI: Settings row and sheet.
5. `.\scripts\build.ps1 test`, then `.\scripts\build.ps1 debug`.
6. Docs: `STATUS.md` (new row: Sound per app, Built), `AI.md` (precedence: manual →
   device → app → genre; app presets reuse the fixed-preset slot), version 0.5.5-beta /
   11, a release note, this plan's correction log.

## Defaults chosen (say if you disagree)

1. The device preset wins over the app preset.
2. Only presets, no per-app bass or strength. Add them later if asked.
3. Only the apps EQify already listens to are listed, so no new permission and no
   `<queries>` manifest entry.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-06 | Planning | Plan written. | Only devices could have a fixed preset; YouTube got music genres. |
| 2026-12-06 | Claude | **Implemented as planned, not compiled or tested.** New: `AppSound.kt`, `AppSoundTest.kt` (8 tests), `screens/AppSoundSheet.kt`. Changed: `UserPreferencesRepository` (`app_presets`, `appPresets`, `setAppPreset`, rename/delete follow-through, backup read/write), `BackupCodec` (`appPresets` field: write, parse, merge, isEmpty), `EqProcessingService` (device + app + package combined into `fixedPreset`; `devicePreset` renamed in this file only), `MediaListenerService` (listens to `AppSound.APPS`), `DeviceSettings` (preset chips extracted into `internal PresetChips`, used by both sheets), `SettingsScreen`/`SettingsViewModel`, `HomeScreen` (shortcut comment), `STATUS.md`, `AI.md`. Version 0.5.5-beta (code 11).<br>Differences: the "preset picker" was an inline chip row, not a composable, so I extracted it as `PresetChips` rather than copying it. `AppSound` has its own private `enc`/`dec` (3 lines; `DeviceProfiles`' are private). The backup test is a `BackupCodec.build`/`parse` round trip, because device profiles go through the structured field, not `SETTINGS`.<br>Not run: `build.ps1 test` and `debug`. | Record the actual source state. |
