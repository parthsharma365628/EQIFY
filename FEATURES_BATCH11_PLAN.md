# Batch 11: plan

Chosen 2026-12-08. Target: **0.5.7-beta** (versionCode 13). Plan only until built.
Build after Batch 10 (GraphicEQ export) is committed: all three features here touch
`EqScreen.kt`, which Batch 10 changed too.

| # | Feature | Effort |
|---|---|---|
| A | Remember my sound for this artist | S |
| B | Undo the last EQ change | S |
| C | Favourite-presets widget | S |

## What exists already

- **Preset references as genres:** a genre value made by `GenreChoice.preset(name)` makes
  `EqProcessingService` use that user preset's curve (`correctedPreset` path, ~line 677).
  Renaming a preset retargets those values; deleting one removes them.
- **Track corrections and artist learning** in `GenreCoordinator.process`: track
  correction → artist learned (Batch 8) → spoken check → `resolve()`.
  `ArtistLearning.artistKey(artist)` normalises an artist name.
- **String-map codec:** `AppSound.encode/decode` (Batch 9) store a `Map<String, String>`
  as `"v1:"` plus URL-encoded `key=value|…`.
- **Manual tone:** `EqState.applyManualPreset(name, gains)` / `applyManualAdjustment(gains)`
  set `manualOverrideActive`; `EqState.clearManualOverride()` returns to automatic.
  `tonePresetName`, `baseToneGains`.
- **Presets from outside the app:** `EqProcessingService.ACTION_SET_PRESET` with
  `EXTRA_NAME` → `applyPresetByName` (the same steps as the EQ screen).
- **Widgets and status:** `EqifyWidget` (RemoteViews, no library). Every outside surface
  refreshes from `ExternalStatus.refresh()` (`Batch4Android.kt`). Favourites:
  `repository.favoritePresets` (ordered).

## Shared paths and how features stay apart

1. **`GenreCoordinator.process`** (A only). New step after the track correction:
   track correction → **artist sound (A)** → artist learned → spoken → `resolve()`.
2. **`EqScreen.kt` / its view model** (A and B). A adds one chip. B adds one top-bar
   action and snapshot calls. They touch different composables. Build A, then B, in
   one session.
3. **Gain chain:** unchanged by all three. A reuses the preset-reference path, B calls
   existing `EqState` setters, and C sends the existing `ACTION_SET_PRESET`.
4. **Precedence after A:** manual → device preset → app preset → track correction →
   **artist sound** → artist learned → spoken → online genre. Device and app presets
   already win, because `fixedPreset` is checked before the genre in
   `EqProcessingService`.
5. **Backup:** A adds `artist_presets` (back it up like `app_presets`). B has no stored
   state (memory only). C has no setting.
6. **Outside surfaces:** C is a new widget. It refreshes from `ExternalStatus.refresh()`
   (rule 5). The existing widget doesn't change.
7. **Manifest:** C adds a new receiver, `com.liteplane.eqify.PresetWidget`. No shipped
   component is renamed (rule 7).

## A. Remember my sound for this artist

- **What the user sees:**
  - On the EQ screen, while a song is playing and the sliders have been moved (manual
    override on), a chip appears: **"Use this sound for <Artist>"**.
  - Tapping it opens a small dialog with the name prefilled as "<Artist> sound"
    (editable) and Save / Cancel.
  - Save creates a normal user preset with that name and the current curve, and links
    the artist to it. From then on, every song by that artist uses it automatically.
    Home shows the source **"Your sound for this artist"**.
  - **To stop:** in the existing "wrong genre?" sheet, when the current track uses an
    artist sound, a row: **"Stop using <preset> for <Artist>"**. Deleting the preset
    also stops it.
- **How it works:**
  - **Storage:** `UserPreferencesRepository` key
    `ARTIST_PRESETS = stringPreferencesKey("artist_presets")`, a map from
    `ArtistLearning.artistKey(artist)` to the preset name, stored with the
    `AppSound.encode/decode` codec (reuse it; if it's private, move it to a small shared
    `StringMapCodec` object and have `AppSound` call it).
    `val artistPresets = pref { … }`. Add rename/delete follow-through next to the
    device and app ones. Back it up like `app_presets`.
  - **`GenreCoordinator`:**
    - `setArtistPreset(artist, presetName: String?)`: under `mutationLock`, the same
      shape as `setCorrection` (pending flag, write, `revision += 1`).
    - In `process`, after the track-correction lookup, when there's no track
      correction: read `artistPresets.first()[artistKey(obs.artist)]`, inside the same
      try/catch pattern. If found, publish
      `Detected(GenreChoice.preset(name), "Your sound for this artist", "User selected")`
      and record history with `manual = true`.
  - **EQ screen:** the chip shows when `manualOverrideActive` is true and
    `NowPlayingState.observation` has a non-blank artist. Save calls the existing
    create-preset code with the current tone gains, then
    `genreCoordinator.setArtistPreset(artist, name)`, then
    `EqState.clearManualOverride()`, so the automatic path takes over with the same
    curve and there's no audible jump. If the name is taken, show the existing
    "name exists" error.
- **Edge cases:**
  - A device or app preset is set: it wins (existing order). The artist sound applies
    on other devices and apps.
  - A track correction for one song by that artist: the track correction wins.
  - Collaborations: an exact match on `artistKey` only, as in Batch 8.
  - Genre detection off (`auto` false): not applied, the same as track corrections.
  - The preset is renamed or deleted: the map follows or drops the entry.
- **Tests (JVM):** the codec round trip for `artist_presets` (reuse or extend the
  `AppSound` codec test); `renamePreset`/`removePreset` on the artist map; the backup
  round trip includes `artist_presets`.

## B. Undo the last EQ change

- **What the user sees:** an **Undo** icon in the EQ screen's top bar, enabled when
  there's something to undo. Each tap steps back one change, up to 10. It covers
  picking a preset, a finished slider drag, and Reset. Content description: "Undo last
  EQ change". The history is in memory only and is cleared when the app process ends.
- **How it works:**
  - **New pure class in a new file `ToneUndo.kt`:**
    ```kotlin
    data class ToneSnapshot(val presetName: String, val gains: List<Float>, val manual: Boolean)
    class UndoStack<T>(private val max: Int = 10) {
        fun push(item: T)          // drops the oldest past max; ignores an item equal to the top
        fun pop(): T?
        val canUndo: Boolean
    }
    ```
  - **The EQ screen view model** owns one `UndoStack<ToneSnapshot>` and a
    `StateFlow<Boolean>` for `canUndo`. It pushes the **current** state
    (`EqState.tonePresetName`, `baseToneGains`, `manualOverrideActive`) right before:
    - a preset pick,
    - the start of a slider drag (once per drag, not per move),
    - Reset.
  - `undo()`: pop. If `manual` is false → `EqState.clearManualOverride()` (back to
    automatic). Otherwise `EqState.applyManualPreset(name, gains)`, or
    `applyManualAdjustment(gains, name)` when the name is "Custom". Also update the
    last-preset preference the same way a preset pick does.
- **Edge cases:**
  - Changes from the widget, Tasker or the notification aren't recorded. Add a
    `shortcut: undo covers EQ-screen changes only, move the stack into EqState if users ask`
    comment.
  - Undo during A/B compare: undo turns compare off first, the same as a preset pick
    does.
  - Bass, correction and genre fixes are not covered.
- **Tests (JVM, `ToneUndoTest.kt`):** push/pop order; max 10 drops the oldest; a
  duplicate top is ignored; pop on empty returns null; `canUndo`.

## C. Favourite-presets widget

- **What the user sees:** a second home-screen widget, **"EQify presets"** (4×1), with
  up to 3 buttons: the first 3 favourite presets, in the user's order. The active one is
  highlighted (accent background). Tapping one applies it, exactly as picking it on the
  EQ screen does. With no favourites, it shows one line, "Star presets in EQify to show
  them here", and opens the app's EQ screen on tap.
- **How it works:**
  - New `PresetWidget : AppWidgetProvider` (`PresetWidget.kt`), the same structure as
    `EqifyWidget`: RemoteViews, `refresh(context)`, a suspend `render`.
  - New layout `res/layout/widget_presets.xml` (3 `TextView` buttons plus the empty text)
    and `res/xml/widget_presets_info.xml` (copy `widget_eqify_info.xml`'s values,
    except the size and the preview label).
  - Each button: `PendingIntent.getForegroundService(context, requestCode = 100 + i,
    Intent(context, EqProcessingService::class.java).setAction(ACTION_SET_PRESET).putExtra(EXTRA_NAME, name),
    FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE)`. Distinct request codes, or Android merges
    the intents.
  - Highlight: compare with `EqState.activePresetName` (or the snapshot `EqifyWidget`
    already reads; use the same source).
  - Register in `AndroidManifest.xml` next to `EqifyWidget` (`exported="true"`,
    `APPWIDGET_UPDATE` filter, metadata).
  - `ExternalStatus.refresh()` also calls `PresetWidget.refresh(context)`. Also refresh
    when favourites change: find where `EqifyWidget.refresh` is triggered by preference
    changes and add the favourites flow there.
  - Display names: built-in presets use `EqProfileManager.displayNameForGenre` or the
    same label the EQ screen shows.
  - Pure part for a test: `PresetWidgetLogic.buttons(favourites: List<String>, active: String): List<Pair<String, Boolean>>`,
    which takes the first 3 and marks the active one.
- **Edge cases:**
  - A favourite preset is deleted: favourites already follow deletes, so the widget
    updates on refresh.
  - The service isn't running: `getForegroundService` starts it, the same as the bass
    button on the existing widget.
  - Long names: `ellipsize="end"`, `maxLines="1"`.
- **Tests (JVM):** `PresetWidgetLogic.buttons` with 0, 2 and 5 favourites, and active
  marking (case-insensitive).

## Privacy

No change. The artist map stays on the phone and is included only in the user's own
backup file. Add "and your artist sounds" to `PRIVACY.md` only if it lists what a backup
contains (both copies, kept identical).

## Order

1. B: `ToneUndo.kt` + test, view model snapshots, top-bar action.
2. A: the codec reuse, preference + backup + rename/delete, coordinator step, the chip
   and dialog, the "Stop using" row + tests.
3. C: `PresetWidgetLogic` + test, `PresetWidget`, layout, info XML, manifest, refresh
   hooks.
4. `.\scripts\build.ps1 test` (or Android Studio `testDebugUnitTest` if the script
   stalls), then a debug build.
5. Docs: `STATUS.md` (3 new rows, Built), `AI.md` (precedence with the artist sound;
   `PresetWidget` refreshes via `ExternalStatus`; undo is EQ-screen only), version
   0.5.7-beta / 13, a release note, this plan's correction log.

## Defaults chosen (say if you disagree)

1. An artist sound is saved as a normal preset, so it can be edited, renamed, shared
   and exported like any other.
2. Undo goes back up to 10 steps, EQ screen only, memory only.
3. The widget shows 3 favourites; no per-widget configuration screen.

---

## Build steps

The step-by-step build is in [SONNET_PLAN.md](SONNET_PLAN.md) (2026-12-11): build check, B, C, docs. A is dropped (see the correction log).

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-08 | Planning | Plan written. | User chose features 1, 5 and 6 from the idea list. |
| 2026-12-11 | Planning | **A dropped.** | Artist learning (Batch 8) already counts preset fixes: fix 2 songs by an artist to "Your presets → X" and the artist gets X. A only saved one step. |
| 2026-12-11 | Planning | Added Step 0: build and test Batches 7–10 before new code. | They were never compiled; errors would mix with B's and C's. |
| 2026-12-11 | Planning | B: a new edit starts when the last slider change was over 500 ms ago, not at drag start. | No drag-start callback reaches the view model; this needs no slider changes and covers the precise dialog and accessibility too. |
| 2026-12-11 | Planning | B: Undo is a text action in the EQ header, not a new icon. | `TextAction` exists; no new drawable. |
| 2026-12-11 | Planning | C: `PresetWidgetLogic.buttons` takes `available` and reuses `PresetFavorites.present`. | Hides deleted presets without new code. |
| 2026-12-11 | Planning | C: receiver is `exported="false"`, not `true`. | Matches the working `EqifyWidget`. |
| 2026-12-11 | Planning | C: favourites refresh from a service collector + the EQ view model. | The preference hook the plan assumed doesn't exist. |
| 2026-12-11 | Planning | C: highlight refresh needs no new code. | `observeProcessingSnapshot` already refreshes on `activePresetName`. |
| 2026-12-11 | Planning | C: no `displayNameForGenre` for labels. | Built-in preset names are already display names. |
| 2026-12-11 | Sonnet | Step 0: no fixes needed; Batches 7–10 compiled and passed (271 tests). | — |
| 2026-12-11 | Sonnet | No deviations from SONNET_PLAN.md. STATUS.md also drops "Not compiled or tested" for the 0.5.4–0.5.6 rows. | Step 9. |
