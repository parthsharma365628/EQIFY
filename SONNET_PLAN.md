# Sonnet build plan: 0.5.7-beta (Batch 11, cut down)

Written 2026-12-11 by the planning session. Checked against the code at HEAD `69d2baa`
(Batch 10). Design detail: [FEATURES_BATCH11_PLAN.md](FEATURES_BATCH11_PLAN.md).
Follow the steps in order. **If the code doesn't match what a step says, stop and report.
Don't guess.**

## What's in and what's out

| | Feature | Decision |
|---|---|---|
| 0 | Build and test Batches 7–10 | **In, first.** Batches 8–10 have never been compiled. |
| B | Undo the last EQ change | **In.** Small, pure core, no stored state. |
| C | Favourite-presets widget | **In.** Reuses `ACTION_SET_PRESET` and `ExternalStatus`. |
| A | Remember my sound for this artist | **Out.** Batch 8 artist learning already does it: fix 2 songs by an artist to "Your presets → X" in the "Wrong genre?" sheet, and their other songs get X. |

## Rules (from CLAUDE.md, the ones this touches)

- Don't touch the gain chain. B uses existing `EqState` setters; C sends the existing
  `ACTION_SET_PRESET`.
- Outside surfaces refresh only through `ExternalStatus.refresh()` (rule 5).
- Don't rename any manifest component (rule 7). Don't change `EqifyWidget`'s behaviour.
- No new setting, so no `UserPreferencesRepository` key and no `BackupCodec` entry.
- Pure logic in its own file with a JVM test (rule 8).
- Change only what this plan names. Don't commit. End by listing what you couldn't do or
  verify, plus commit titles and descriptions.

## Step 0. Build what's already there

1. In `EQIFY/`, `git status` must be clean apart from `.idea` and this plan's two files
   (`SONNET_PLAN.md`, `FEATURES_BATCH11_PLAN.md`). Otherwise stop and report.
2. **Outside the sandbox:** `.\scripts\build.ps1 test`. If it stalls for more than 5
   minutes, stop it and ask the user to run `testDebugUnitTest` in Android Studio and
   paste the output.
3. Fix compile errors and failing tests in the Batch 7–10 code. Use the smallest fix
   that matches that batch's plan. If a fix would change behaviour a plan describes,
   stop and report.
4. `.\scripts\build.ps1 debug` (merges the manifest and resources, which unit tests
   don't).
5. Note each fix in one line (file: what was wrong). They become their own commit
   (see the end).

## Step 1. B: Undo, pure part

New file `app/src/main/java/com/liteplane/eqify/ToneUndo.kt`:

```kotlin
package com.liteplane.eqify

/** Batch 11 B: one EQ-screen state to go back to. Lists, not arrays, so equals works in tests. */
data class ToneSnapshot(val presetName: String, val gains: List<Float>, val unsaved: Boolean, val manual: Boolean)

/** Last-in, first-out, oldest dropped past [capacity]. Memory only. */
class UndoStack<T>(private val capacity: Int = 10) {
    private val items = ArrayDeque<T>()
    val size: Int get() = items.size
    fun push(item: T) { items.addLast(item); if (items.size > capacity) items.removeFirst() }
    fun pop(): T? = items.removeLastOrNull()
}

object ToneUndo {
    /** Slider changes closer together than this are one edit (one drag). */
    const val EDIT_GAP_MS = 500L
    fun startsNewEdit(nowMs: Long, lastChangeMs: Long?): Boolean =
        lastChangeMs == null || nowMs - lastChangeMs > EDIT_GAP_MS
}
```

New test `app/src/test/java/com/liteplane/eqify/ToneUndoTest.kt` (JUnit 4, like
`Batch4Test.kt`):
- push 3, pop 3: they come back newest first; a 4th pop is null.
- push 12 with capacity 10: size is 10 and the two oldest are gone.
- `startsNewEdit`: null → true; 100 ms later → false; 501 ms later → true; exactly
  500 ms → false.

## Step 2. B: Undo in the EQ view model

File: `app/src/main/java/com/liteplane/eqify/screens/EqScreen.kt`, class
`EqScreenViewModel` (~line 105).

1. Fields, next to `_hasUnsavedChanges` (~line 185):
   ```kotlin
   // shortcut: undo covers EQ-screen edits only; widget, Tasker and auto-genre changes aren't recorded. Record them in EqState if users ask.
   private val undoStack = UndoStack<ToneSnapshot>()
   private var lastBandChangeMs: Long? = null
   private val _canUndo = MutableStateFlow(false)
   val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
   ```
2. Helper:
   ```kotlin
   private fun rememberForUndo() {
       val manual = EqState.manualOverrideActive.value
       val gains = if (manual) EqState.baseToneGains.value else EqState.activeToneGains.value
       undoStack.push(ToneSnapshot(_activePreset.value, gains.toList(), _hasUnsavedChanges.value, manual))
       _canUndo.value = true
   }
   ```
   It reads gains the same way `updateBand` does (~line 259).
3. Call `rememberForUndo()` as the **first line** of:
   - `selectPreset` (~line 227)
   - `resetCurrentPreset` (~line 275)
   - `applyUnsavedTone` (~line 659)
4. In `updateBand` (~line 256), after the `isFinite` check:
   ```kotlin
   val now = android.os.SystemClock.elapsedRealtime()
   if (ToneUndo.startsNewEdit(now, lastBandChangeMs)) rememberForUndo()
   lastBandChangeMs = now
   ```
   This makes one snapshot per drag, without changing the slider composable. The precise
   dialog and the accessibility `setProgress` path also go through `updateBand`, so
   they're covered too.
5. `undo()`:
   ```kotlin
   fun undo() {
       val s = undoStack.pop() ?: return
       _canUndo.value = undoStack.size > 0
       presetSelectionJob?.cancel()
       lastBandChangeMs = null
       val gains = s.gains.toFloatArray()
       _activePreset.value = s.presetName
       _bands.value = s.gains
       _hasUnsavedChanges.value = s.unsaved
       when {
           !s.manual -> EqState.restorePreset(s.presetName, gains)   // back to automatic
           s.unsaved -> EqState.applyManualAdjustment(gains, s.presetName)
           else -> EqState.applyManualPreset(s.presetName, gains)
       }
   }
   ```
   Check that `restorePreset`, `applyManualAdjustment` and `applyManualPreset` in
   `EqState.kt` (~lines 164–203) still have these signatures. `undo()` must not call
   `rememberForUndo()`.
6. UI: in the EQ header row (~line 864, `Row` with the "Equalizer" title), before the
   Save button:
   ```kotlin
   val canUndo by vm.canUndo.collectAsState()
   if (canUndo) TextAction("Undo", onClick = { vm.undo() })
   ```
   Put the `collectAsState` with the other `collectAsState` lines near ~line 716, not
   inside the `Row`. No icon and no new drawable: `TextAction`'s icon is optional.

## Step 3. C: widget, pure part

New file `app/src/main/java/com/liteplane/eqify/PresetWidgetLogic.kt`:

```kotlin
package com.liteplane.eqify

/** Batch 11 C: which preset buttons the widget shows. Pure; unit-tested. */
object PresetWidgetLogic {
    const val MAX_BUTTONS = 3
    data class Button(val name: String, val active: Boolean)

    fun buttons(favourites: List<String>, available: Collection<String>, active: String): List<Button> =
        PresetFavorites.present(favourites, available).take(MAX_BUTTONS)
            .map { Button(it, it.equals(active, ignoreCase = true)) }
}
```

`PresetFavorites.present` is in `Batch4Logic.kt`. Reuse it; don't copy it. Labels are the
names as they are: built-in preset names are already display names, and the EQ screen's
Favourites list shows them raw.

New test `app/src/test/java/com/liteplane/eqify/PresetWidgetLogicTest.kt`:
- 0 favourites → empty.
- 2 favourites → 2 buttons, in favourite order.
- 5 favourites → the first 3.
- A favourite missing from `available` is skipped, and the next one takes its place.
- "rock" active marks "Rock" (case-insensitive), and only that one.
- "Custom" active → none marked.

## Step 4. C: resources

1. `res/layout/widget_presets.xml`: the same root as `widget_eqify.xml` (horizontal
   `LinearLayout`, `@drawable/widget_background`, `gravity="center_vertical"`, 12dp
   padding), id `widget_presets_root`. Children:
   - `TextView` `widget_preset_empty`: width 0dp, weight 1, `@color/widget_text_muted`,
     13sp, `maxLines="2"`, `ellipsize="end"`, text "Star presets in EQify to show them here".
   - Three `TextView`s, `widget_preset_0`, `widget_preset_1` and `widget_preset_2`:
     width 0dp, weight 1, height 40dp, `layout_marginStart="8dp"` on `_1` and `_2`,
     `@drawable/widget_button`, `gravity="center"`, `maxLines="1"`, `ellipsize="end"`,
     13sp, `@color/widget_text`, padding start and end 12dp, `visibility="gone"`.
2. `res/drawable/widget_button_active.xml`: copy `widget_button.xml`, with colour
   `@color/widget_button_active`.
3. `res/values/widget_colors.xml` and `res/values-night/widget_colors.xml`: add
   `widget_button_active` (the app's accent from `ui/theme`, light and dark) and
   `widget_text_on_active`. Text on the active button needs contrast of at least 4.5:1.
   If `ThemeContrastTest.kt` checks colours from a simple list, add this pair there.
4. `res/xml/widget_presets_info.xml`: copy `widget_eqify_info.xml`. Change
   `initialLayout` to `@layout/widget_presets`, `minWidth` to `250dp`,
   `targetCellWidth` to `4`, and `description` to `@string/widget_presets_description`.
5. `res/values/strings.xml`: `widget_presets_description` = "Your first 3 favourite
   presets, one tap to apply".

## Step 5. C: `PresetWidget.kt`

New file next to `EqifyWidget.kt`. Copy its structure: `AppWidgetProvider`, `onUpdate`
with `goAsync()`, a companion with `TAG`, `scope`, `refresh(context)` (returns early
when no widget exists, using `ComponentName(app, PresetWidget::class.java)`), and a
suspend `render`, with the same try/catch logging.

`render(context, manager, ids)`:
1. Get `repository` the same way `EqifyWidget.render` does.
2. `favourites = repository.favoritePresets.first()`
3. `available = EqProfileManager.defaultProfiles.keys + repository.customPresetNames.first()`.
   This is the same list as `EqScreenViewModel.allPresetNames` (~line 123).
4. `active = repository.processingSnapshot.first().activeProfile`. This is the source
   `EqifyWidget` uses, so it's right when the service is stopped too.
5. `buttons = PresetWidgetLogic.buttons(favourites, available, active)`
6. `RemoteViews(context.packageName, R.layout.widget_presets)`:
   - **No buttons:** show `widget_preset_empty`, hide the 3 buttons. Tapping the root
     opens `MainActivity`: copy `EqifyWidget`'s `getActivity` intent and flags, with
     request code **110**.
   - **Otherwise:** hide the empty text. For each `i` in 0..2, with
     `id = listOf(R.id.widget_preset_0, R.id.widget_preset_1, R.id.widget_preset_2)[i]`:
     - No button `i`: `setViewVisibility(id, View.GONE)`.
     - Otherwise: visible; `setTextViewText(id, name)`;
       `setInt(id, "setBackgroundResource", if (active) R.drawable.widget_button_active else R.drawable.widget_button)`;
       `setTextColor(id, ContextCompat.getColor(context, if (active) R.color.widget_text_on_active else R.color.widget_text))`;
       `setContentDescription(id, if (active) "$name, in use" else "Use $name")`;
       `setOnClickPendingIntent(id, PendingIntent.getForegroundService(context, 100 + i, Intent(context, EqProcessingService::class.java).setAction(EqProcessingService.ACTION_SET_PRESET).putExtra(EqProcessingService.EXTRA_NAME, name), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))`.
   - Request codes 100–102 and 110 don't clash with `EqifyWidget`'s 10–12. They must
     differ per button, or Android merges the intents.
7. `manager.updateAppWidget(ids, views)`

Don't change `EqProcessingService.applyPresetByName`. It already matches names
case-insensitively, calls `EqState.applyManualPreset` and saves the last preset.

## Step 6. C: manifest

In `app/src/main/AndroidManifest.xml`, right after the `.EqifyWidget` receiver (~line
169), add a `.PresetWidget` receiver with the same shape:
`android:exported="false"` (as `EqifyWidget` has), `android:label="EQify presets"`, the
`android.appwidget.action.APPWIDGET_UPDATE` filter, and `android.appwidget.provider`
metadata pointing at `@xml/widget_presets_info`. Touch nothing else.

## Step 7. C: refresh hooks

1. `Batch4Android.kt`, `ExternalStatus.refresh`: add `PresetWidget.refresh(context)` right
   after `EqifyWidget.refresh(context)`.
2. **Active highlight: no code needed.** `EqProcessingService.observeProcessingSnapshot`
   (~line 224) already calls `ExternalStatus.refresh` whenever `EqState.activePresetName`
   changes. That covers picks from the app, the widget and Tasker.
3. **Favourites change.** Nothing refreshes widgets on preference changes today. Add:
   - In `EqProcessingService`, next to the `EqState.bassBoostLevel` collector (~line 412):
     ```kotlin
     // The presets widget shows favourites: star, reorder, rename, delete and restore all change them.
     serviceScope.launch {
         repository.favoritePresets.distinctUntilChanged().collect { ExternalStatus.refresh(this@EqProcessingService) }
     }
     ```
     Use the `repository` that function already has in scope, or get it the same way the
     surrounding code does. Import `distinctUntilChanged` if it's missing.
   - In `EqScreenViewModel.toggleFavorite` and `moveFavorite` (~lines 113–116), after
     `editFavoritePresets`, inside the same `launch`:
     `ExternalStatus.refresh(getApplication())`. This covers a stopped service. Above
     `toggleFavorite`, add:
     `// shortcut: rename, delete and restore refresh the widget only while the service runs; add a repository-level hook if users see stale buttons.`

## Step 8. Build and test

1. Outside the sandbox: `.\scripts\build.ps1 test`, then `.\scripts\build.ps1 debug`.
   The same stall rule as Step 0 applies.
2. Fix what fails in the B and C code. Report the pass and fail counts.
3. Don't claim any device check. List these for the user:
   - **Undo:** pick a preset, drag a slider, and tap Reset. Undo three times, and each
     step comes back. Once it's back to automatic, the genre EQ resumes.
   - **Widget:** add "EQify presets" and star 2 presets. Tap one: the EQ screen shows
     it, and its button is highlighted. Unstar one in the app: the widget drops it.
     Pause EQ, then tap a button: the service starts and the preset applies.

## Step 9. Docs and version

1. `STATUS.md`:
   - "Core sound" table, a new top row: `| Undo | 0.5.7 | Built | EQ screen header, up to 10 steps: preset picks, slider drags (one per drag), Reset, "Use now". Memory only; changes from the widget, Tasker or auto-genre aren't recorded. Not device-tested. |`
   - "Controls outside the app" table: `| Favourite-presets widget | 0.5.7 | Built | 4×1, first 3 favourites, the one in use highlighted. Taps use ACTION_SET_PRESET. Refreshes via ExternalStatus and when favourites change. Not device-tested. |`
   - The "Last updated" line: 2026-12-?? (the actual date), **0.5.7-beta** (versionCode 13).
   - If Step 0 built and tested Batches 7–10, remove their "Not compiled or tested"
     wording, but keep "not device-tested".
2. `AI.md`:
   - In the file tree (~line 48), add `PresetWidget.kt`, `PresetWidgetLogic.kt` and
     `ToneUndo.kt`.
   - Line ~290 says "no home-screen widget exists". That's stale: say both widgets
     exist.
   - Widget rules (~lines 386–390): `PresetWidget` uses request codes 100–102 and 110,
     and it refreshes from `ExternalStatus.refresh` and the favourites collector in the
     service.
   - Status hub (~line 413): add `PresetWidget` to the list of surfaces.
   - One rule: "Undo lives in `EqScreenViewModel` and records only EQ-screen edits. A new
     EQ-screen action that changes the tone calls `rememberForUndo()` first."
3. `app/build.gradle.kts` **and** `wear/build.gradle.kts`: `versionCode = 13`,
   `versionName = "0.5.7-beta"`.
4. `../eqify-releases/release-notes/v0.5.7-beta.md`, in the style of
   `v0.5.6-beta.md` (title line, the install paragraph with `EQify-0.5.7-beta.apk`,
   "New", "Feedback"). Title: `EQify 0.5.7 beta: undo and a presets widget.` New:
   - **Undo.** The Equalizer screen has an Undo button. It goes back up to 10 changes:
     preset picks, slider moves and Reset.
   - **Presets widget.** A home-screen widget with your first 3 favourite presets. Tap
     one to use it; the one in use is highlighted. Star presets on the Equalizer screen
     to choose them.
   - If Step 0 fixed something users would notice, add a "Fixed" list.
5. `PRIVACY.md`: no change. Nothing new is stored, and nothing leaves the phone.
6. `FEATURES_BATCH11_PLAN.md` correction log: one row per Step 0 fix and per deviation
   from this plan.

## Finish

Report:
- Each Step 0 fix (file: what was wrong).
- The test pass and fail counts, and whether `debug` built.
- Anything skipped, or anything where the code differed from this plan.
- Two commit messages (the user commits). Each ends with
  `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`:
  1. Only if Step 0 changed code: `Fix the Batch 7–10 build`, listing the fixes.
  2. `Add Undo and a favourite-presets widget (0.5.7-beta)`, covering B, C, the docs,
     the version, and that A was dropped and why.
- The release note in `eqify-releases` is a separate, uncommitted change there.
