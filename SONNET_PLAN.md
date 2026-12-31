# Sonnet build plan: 0.5.8-beta (Batch 12)

Written 2026-12-11 by the planning session, against HEAD `f88f53a` (Batch 11, 0.5.7-beta,
280 tests passing). The previous plan is in git history at that commit.
Follow the steps in order. **If the code doesn't match what a step says, stop and report.
Don't guess.** Line numbers are approximate (`~`).

## What's in and why

The user can't test on a phone until after exams. So this batch takes only ideas whose
audio path is already proven and whose new logic is pure and unit-tested.

| | Feature | Effort | Decision |
|---|---|---|---|
| Q | **Quiet hours** | S | **In.** A schedule for the existing volume limit. No new audio code. |
| T | **Tune by ear** ("Which sounds better?") | M | **In.** 5 A-or-B choices adjust the current tone. Previews use the existing manual path and Match loudness; saving uses the existing Save. |
| | Night compressor | S | Out for now: changes DynamicsProcessing, needs a phone to tune. |
| | Hearing test | M–L | Out for now: needs calibration on real headphones. |
| | Hindi translations | M | Out for now: moves every string, large diff, needs a native check. |
| | Finish Orbit | M–L | Out: needs listening tests. |

Q and T touch different files, except `STATUS.md`, `AI.md` and the version files (Step 7).

## Rules (from CLAUDE.md, the ones this touches)

- **One media-volume receiver** (rule 2): Q adds itself to the monitor's "needed" condition in
  `observeBatch2Settings`; it registers nothing.
- **Gain chain unchanged.** T previews with `EqState.applyManualAdjustment` and
  `EqState.setLevelMatchActive`, the same as moving sliders and the Match loudness switch.
- **New settings** (rule 6): Q's keys go in `UserPreferencesRepository` and `BackupCodec.SETTINGS`.
  T has no stored state.
- **Automatic first:** Q is off by default. T is a menu item, never shown unasked.
- Preference flows use `pref { }`; `combine` takes at most 5 flows (nest them).
- Pure logic in its own file, with a JVM test. Don't commit. Report at the end.

---

## Q. Quiet hours

**What the user sees:** Settings → Sound, under "Volume limit": a switch **"Quiet hours"**,
subtitle "From 11 pm to 7 am, media volume can't go above 50%" (using the chosen hours), or,
when off, "Limit volume at night, on a schedule". When on, two rows of choices: **Starts**
9 pm / 10 pm / 11 pm / 12 am, and **Ends** 6 am / 7 am / 8 am / 9 am. Defaults: 11 pm and 7 am.

**Behaviour:** during quiet hours the volume limit is 50% (`VolumeCap.MIN`), or the user's own
limit if that's lower. When quiet hours start and the volume is above 50%, it drops to 50% (the
existing clamp does this, with its change-log line and toast). When they end, nothing is raised;
the user's own limit applies again.

### Q1. Pure logic: `QuietHours.kt` (+ test)

New file `app/src/main/java/com/liteplane/eqify/QuietHours.kt`:

```kotlin
package com.liteplane.eqify

/** Batch 12 Q: a nightly volume limit. Pure; unit-tested. */
object QuietHours {
    const val DEFAULT_START = 23
    const val DEFAULT_END = 7
    const val CAP = VolumeCap.MIN
    val START_CHOICES = listOf(21, 22, 23, 0)
    val END_CHOICES = listOf(6, 7, 8, 9)

    /** Stored as a float (the backup codec has no int type); anything odd falls back. */
    fun normaliseHour(value: Float?, default: Int): Int {
        val h = value?.takeIf { it.isFinite() }?.toInt() ?: return default
        return if (h in 0..23) h else default
    }

    /** Hours run [start, end), across midnight when start > end. start == end means never. */
    fun isQuiet(hour: Int, start: Int, end: Int): Boolean = when {
        start == end -> false
        start < end -> hour in start until end
        else -> hour >= start || hour < end
    }

    /** The limit to enforce: the user's own, tightened to [CAP] during quiet hours. */
    fun effectiveCap(capOn: Boolean, cap: Float, quiet: Boolean): Pair<Boolean, Float> =
        if (!quiet) capOn to cap else true to (if (capOn) minOf(cap, CAP) else CAP)

    /** "11 pm", "12 am", "7 am". */
    fun label(hour: Int): String = when (hour) {
        0 -> "12 am"; 12 -> "12 pm"
        in 1..11 -> "$hour am"
        else -> "${hour - 12} pm"
    }
}
```

New test `app/src/test/java/com/liteplane/eqify/QuietHoursTest.kt`:
- `isQuiet` across midnight (23 → 7): 23 yes, 2 yes, 6 yes, 7 no, 12 no, 22 no.
- `isQuiet` same day (0 → 6): 0 yes, 5 yes, 6 no. `start == end` → never.
- `effectiveCap`: not quiet → unchanged (both on and off); quiet with the cap off → (true, 0.5);
  quiet with the user cap 0.7 → (true, 0.5); quiet with the user cap 0.5 → (true, 0.5).
- `normaliseHour`: null, NaN, -1, 24 → default; 22.0f → 22.
- `label`: 0, 7, 12, 21, 23.

### Q2. Preferences and backup

`UserPreferencesRepository.kt`, next to the volume cap keys (~line 115):
- Keys: `QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")`,
  `QUIET_HOURS_START = floatPreferencesKey("quiet_hours_start")`,
  `QUIET_HOURS_END = floatPreferencesKey("quiet_hours_end")`.
- Flows and setters next to `volumeCapEnabled` (~line 247), with `pref { }`:
  `quietHoursEnabled` (default false), `quietHoursStart` / `quietHoursEnd` as `Int` through
  `QuietHours.normaliseHour(it[key], QuietHours.DEFAULT_START / DEFAULT_END)`. The setters store
  `hour.toFloat()`.

`BackupCodec.kt` `SETTINGS` (~line 62), after `volume_cap_level`: the three keys
(`BOOLEAN`, `FLOAT`, `FLOAT`). Check how restored FLOAT values are validated; the read-side
`normaliseHour` already covers bad values. If backup tests list every key, add these there.

### Q3. Service

`EqProcessingService.kt`:
1. Fields next to `volumeCapEnabled` / `volumeCapLevel` (~line 83):
   `private var userCapEnabled = false`, `private var userCapLevel = VolumeCap.DEFAULT`,
   `private var quietNow = false`.
2. Helper:
   ```kotlin
   /** volumeCapEnabled/volumeCapLevel are what every clamp reads; quiet hours tighten them. */
   private fun applyEffectiveCap() {
       val (on, level) = QuietHours.effectiveCap(userCapEnabled, userCapLevel, quietNow)
       volumeCapEnabled = on
       volumeCapLevel = level
   }
   ```
   The three existing readers (`refreshMediaVolume` ~line 256, device-volume restore ~line 301,
   fade restore ~line 483) stay unchanged: they now get the effective values.
3. In `observeBatch2Settings` (~line 358): set `userCapEnabled = capOn`, `userCapLevel = cap`
   instead of writing `volumeCapEnabled` / `volumeCapLevel` directly, then call
   `applyEffectiveCap()` before `refreshMediaVolume()`.
4. Same function, new collector (rule 2: no new receiver):
   ```kotlin
   serviceScope.launch {
       combine(repository.quietHoursEnabled, repository.quietHoursStart, repository.quietHoursEnd) { on, s, e -> Triple(on, s, e) }
           .collectLatest { (on, start, end) ->
               quietOn = on
               setVolumeMonitor(/* same expression as above */)
               while (true) {
                   val quiet = on && QuietHours.isQuiet(java.time.LocalTime.now().hour, start, end)
                   if (quiet != quietNow) { quietNow = quiet; applyEffectiveCap(); refreshMediaVolume() }
                   if (!on) break
                   delay(60_000)   // checking once a minute follows clock and time-zone changes too
               }
           }
   }
   ```
   - Add a field `private var quietOn = false`, and add `|| quietOn` to the monitor's "needed"
     expression in **both** places it's computed (the existing collector and this one). Better:
     move the expression into one small `private fun updateVolumeMonitor()` that both call, using
     fields (store `bass`, `loud`, `safe`, `devVol` in fields if they aren't already). Check
     `setVolumeMonitor`'s current call sites first; if there are others, stop and report.
   - Import `collectLatest` and `delay` if missing. `minSdk` is 26, so `LocalTime` is fine.
5. Nothing else in the service changes.

### Q4. Settings UI

`SettingsViewModel.kt` (~line 264): expose the three flows and setters, like `volumeCapEnabled`.

`SettingsScreen.kt`, right after the volume limit's `SegmentedToggle` block (~line 334), before
its `RowDivider()`:
```kotlin
RowDivider()
SwitchRow(
    title = "Quiet hours",
    subtitle = if (quietEnabled) "From ${QuietHours.label(quietStart)} to ${QuietHours.label(quietEnd)}, media volume can't go above 50%"
        else "Limit volume at night, on a schedule",
    checked = quietEnabled, onCheckedChange = vm::setQuietHoursEnabled, icon = EqIcons.Bedtime
)
if (quietEnabled) {
    // "Starts" and "Ends" labels, then a SegmentedToggle each, with the same modifier as the volume limit's
    SegmentedToggle(options = QuietHours.START_CHOICES, selected = quietStart, onSelect = vm::setQuietHoursStart, label = { QuietHours.label(it) }, ...)
    SegmentedToggle(options = QuietHours.END_CHOICES, selected = quietEnd, onSelect = vm::setQuietHoursEnd, label = { QuietHours.label(it) }, ...)
}
```
- Collect the three flows next to `volumeCapEnabled` (~line 66).
- Put a small caption `Text` ("Starts" / "Ends", the muted style used elsewhere in the screen)
  above each toggle. If the screen has no such caption style, put the words in the label lambda
  instead ("Starts 11 pm" is too long; then use a 2-line `SettingRow` subtitle). Keep it simple.
- If a restored backup holds an hour that isn't one of the choices (e.g. 1 am), the toggle shows
  nothing selected. That's acceptable; don't add choices.

---

## T. Tune by ear

**What the user sees:** EQ screen overflow menu → **"Tune by ear"**. A sheet:
- Title "Tune by ear", subtitle "Step 2 of 5". One line: "Play some music. Listen to A, then B,
  and pick the one you like." If nothing is playing (`NowPlayingState.observation.value == null`),
  the line says "Play some music first, then come back." and the buttons still work.
- Two large toggle buttons **A** and **B**: tapping one plays that version now (the selected one is
  highlighted). A is selected when a step opens.
- Three actions: **"I prefer A"**, **"I prefer B"**, **"No difference"**. **Cancel** in the sheet
  actions.
- After step 5: the sheet closes, the sliders show the result as unsaved changes, and a snackbar or
  the existing message line says "Tap Save to keep it for every <Genre> song" (customisable built-in
  genre) or "Tap Save to keep it" (anything else).
- Match loudness is on during the quiz, so the louder version doesn't win just for being louder. It
  returns to what it was afterwards.

**The 5 steps** (bands: 0 = 60 Hz, 1 = 170 Hz, 3–5 = 600 Hz–3 kHz, 6–7 = 6–12 kHz):
1. Bass ±3 dB (bands 0–1)
2. Treble ±3 dB (bands 6–7)
3. Mids ±2 dB (bands 3–5)
4. Bass ±1.5 dB
5. Treble ±1.5 dB

Each step compares "more" with "less" around the current result. Which of A and B is "more" is
random for each step, so the label gives nothing away. "No difference" keeps the current result.

### T1. Pure logic: `TasteQuiz.kt` (+ test)

New file `app/src/main/java/com/liteplane/eqify/TasteQuiz.kt`:

```kotlin
package com.liteplane.eqify

/** Batch 12 T: five A-or-B choices that nudge the tone. Pure; unit-tested. */
object TasteQuiz {
    data class Step(val bands: IntRange, val deltaDb: Float)
    enum class Choice { A, B, SAME }

    val STEPS = listOf(Step(0..1, 3f), Step(6..7, 3f), Step(3..5, 2f), Step(0..1, 1.5f), Step(6..7, 1.5f))

    /** The tone with this step's bands moved up (sign +1) or down (-1), kept within ±12 dB. */
    fun shifted(base: List<Float>, step: Step, sign: Int): List<Float> =
        base.mapIndexed { i, g -> if (i in step.bands) (g + sign * step.deltaDb).coerceIn(-12f, 12f) else g }

    /** A and B for a step. When [aIsMore] is false, A is the "less" version. */
    fun candidates(base: List<Float>, step: Step, aIsMore: Boolean): Pair<List<Float>, List<Float>> {
        val more = shifted(base, step, +1); val less = shifted(base, step, -1)
        return if (aIsMore) more to less else less to more
    }

    fun answer(base: List<Float>, step: Step, aIsMore: Boolean, choice: Choice): List<Float> {
        val (a, b) = candidates(base, step, aIsMore)
        return when (choice) { Choice.A -> a; Choice.B -> b; Choice.SAME -> base }
    }
}
```

New test `app/src/test/java/com/liteplane/eqify/TasteQuizTest.kt`:
- `shifted` moves only the step's bands; the other bands stay unchanged.
- Clamping: a band at +11 with +3 → +12; at -11 with -3 → -12.
- `candidates` with `aIsMore` true and false swap A and B.
- `answer`: A, B and SAME, for both `aIsMore` values.
- Five "more" answers from flat: bass bands +4.5, treble bands +4.5, mids +2, the 310 Hz band 0.
- `STEPS` has 5 entries, and every band index is in 0..7.

### T2. View model (`EqScreenViewModel` in `screens/EqScreen.kt`)

Batch 11 added `rememberForUndo()` and `undo()`. Reuse them: the quiz is one undo step.

```kotlin
// ── Tune by ear (Batch 12 T) ──────────────────────────────────────
data class QuizUi(val stepIndex: Int, val aIsMore: Boolean, val playingA: Boolean)
private val _quiz = MutableStateFlow<QuizUi?>(null)
val quiz: StateFlow<QuizUi?> = _quiz.asStateFlow()
private var quizTone: List<Float> = emptyList()
private var levelMatchBefore = false

fun startQuiz() {
    rememberForUndo()
    quizTone = _bands.value
    levelMatchBefore = EqState.levelMatchActive.value
    EqState.setLevelMatchActive(true)
    _quiz.value = QuizUi(0, kotlin.random.Random.nextBoolean(), playingA = true)
    playQuizCandidate()
}

fun playQuiz(a: Boolean) { _quiz.value = _quiz.value?.copy(playingA = a); playQuizCandidate() }

fun answerQuiz(choice: TasteQuiz.Choice) {
    val q = _quiz.value ?: return
    quizTone = TasteQuiz.answer(quizTone, TasteQuiz.STEPS[q.stepIndex], q.aIsMore, choice)
    if (q.stepIndex + 1 < TasteQuiz.STEPS.size) {
        _quiz.value = QuizUi(q.stepIndex + 1, kotlin.random.Random.nextBoolean(), playingA = true)
        playQuizCandidate()
    } else finishQuiz()
}

fun cancelQuiz() {
    if (_quiz.value == null) return
    _quiz.value = null
    EqState.setLevelMatchActive(levelMatchBefore)
    undo()   // back to the state before the quiz
}

private fun playQuizCandidate() {
    val q = _quiz.value ?: return
    val (a, b) = TasteQuiz.candidates(quizTone, TasteQuiz.STEPS[q.stepIndex], q.aIsMore)
    EqState.applyManualAdjustment((if (q.playingA) a else b).toFloatArray(), _activePreset.value)
}

private fun finishQuiz() {
    _quiz.value = null
    EqState.setLevelMatchActive(levelMatchBefore)
    if (isDefaultPreset(_activePreset.value) && !GenreCurveOverrides.isCustomisable(_activePreset.value)) {
        _activePreset.value = "Custom"   // same rule as updateBand
    }
    _bands.value = quizTone
    _hasUnsavedChanges.value = true
    EqState.applyManualAdjustment(quizTone.toFloatArray(), _activePreset.value)
    // then show the message (see T3)
}
```

- Check `isDefaultPreset` is reachable from the view model. It's at ~line 724 in the screen
  composable; if it isn't in the view model, use `EqProfileManager.defaultProfiles.containsKey(name)`
  inline, as it does.
- `_bands` is not updated during previews, so the sliders don't give away which one is "more".
  Undo stays correct because `startQuiz` takes the snapshot first.
- For the end message, use the EQ screen's existing transient message mechanism (the one
  `exportShareToGraphicEq` uses for `Saved "<name>" as GraphicEQ.`). Text: if
  `GenreCurveOverrides.isCustomisable(_activePreset.value)` → `Tap Save to keep it for every ${_activePreset.value} song`,
  else `Tap Save to keep it`.
- `cancelQuiz()` must also run if the screen leaves while a quiz is open: call it from the
  existing `DisposableEffect(Unit) { onDispose { ... } }` (~line 776) **before** the existing
  `setLevelMatchActive(false)`. The order matters: cancel restores, then the screen's own dispose
  switches level match off as it does today.

### T3. UI

In `EqScreen.kt`:
1. Overflow menu (~line 921), after "Reset to saved":
   `MenuItem("Tune by ear", EqIcons.Tune) { menuOpen = false; vm.startQuiz() }`.
2. `val quiz by vm.quiz.collectAsState()` with the other state lines (~line 716).
3. `quiz?.let { TuneByEarSheet(it, playing = NowPlayingState.observation.collectAsState().value != null, onPlay = vm::playQuiz, onAnswer = vm::answerQuiz, onCancel = vm::cancelQuiz) }`,
   next to the other sheets and dialogs (~line 845).
4. New private composable `TuneByEarSheet`, built from `EqSheet` (title, subtitle
   `"Step ${q.stepIndex + 1} of ${TasteQuiz.STEPS.size}"`, `onDismiss = onCancel`,
   `actions = { TextAction("Cancel", onCancel) }`), with:
   - the instruction line (two texts, playing or not);
   - a `Row` of two equal-width buttons "A" and "B". Use the selectable components the screen
     already has (for example the `PillChip` / `SegmentedToggle` style). The selected one shows it's
     playing: `SegmentedToggle(options = listOf(true, false), selected = q.playingA, onSelect = onPlay, label = { if (it) "A" else "B" })`
     is the smallest choice;
   - three buttons: `TonalButton("I prefer A")`, `TonalButton("I prefer B")`,
     `TextAction("No difference")`.
   - Content descriptions: the A/B toggle reads "Play version A" / "Play version B".
5. No new icons, colours or strings files.

---

## Step 5. Build and test

1. Outside the sandbox: `.\scripts\build.ps1 test`, then `.\scripts\build.ps1 debug`.
   If the script stalls for more than 5 minutes, stop it and ask the user to run
   `testDebugUnitTest` in Android Studio.
2. Fix what fails in Q's and T's code. Report the pass and fail counts (expect 280 plus the new
   tests).
3. Don't claim a device check. List these checks for the user:
   - **Q:** set quiet hours to start this hour (or change the phone clock). Within a minute the
     volume drops to 50%, and it can't be raised above that. Turn the switch off, and the normal
     limit applies again.
   - **T:** with music playing, open Tune by ear. A and B sound different and about equally loud.
     Finish the 5 steps, then Save. On a genre preset, the next song of that genre uses it.
     Cancel halfway: the sound is back to how it was.

## Step 6. Not in this batch

Don't add: custom quiet-hours times beyond the 4+4 choices, a quiet-hours EQ curve, more quiz
steps, a quiz for headphone correction, or a quiz history. Each would be an option nobody has
asked for yet.

## Step 7. Docs and version

1. `STATUS.md`:
   - "Listening health" table: `| Quiet hours | 0.5.8 | Built | A nightly schedule (choices 9 pm–12 am to 6–9 am) that tightens the volume limit to 50%. Checked once a minute in the service; drops the volume when it starts, never raises it. Off by default. Backed up. Not device-tested. |`
   - "Core sound" table: `| Tune by ear | 0.5.8 | Built | EQ screen menu: 5 A-or-B choices (bass, treble, mids, then finer bass and treble), random A/B order, Match loudness on during the quiz. Result shown as unsaved changes; Save keeps it (a genre's curve, for customisable genres). One undo step. Not device-tested. |`
   - The "Last updated" line: the actual date and **0.5.8-beta** (versionCode 14).
2. `AI.md`:
   - File tree: add `QuietHours.kt` and `TasteQuiz.kt`.
   - Volume rules: "`volumeCapEnabled`/`volumeCapLevel` in the service are the **effective**
     limit (user limit tightened by quiet hours via `QuietHours.effectiveCap`). Set
     `userCapEnabled`/`userCapLevel` instead, then `applyEffectiveCap()`."
   - EQ screen: "Tune by ear previews with `applyManualAdjustment` without touching `_bands`; it
     takes one undo snapshot at the start, and Cancel is `undo()`."
3. `app/build.gradle.kts` **and** `wear/build.gradle.kts`: `versionCode = 14`,
   `versionName = "0.5.8-beta"`.
4. `../eqify-releases/release-notes/v0.5.8-beta.md`, in the style of `v0.5.7-beta.md`. Title:
   `EQify 0.5.8 beta: quiet hours and tune by ear.` New:
   - **Quiet hours.** Settings → Sound: at night, media volume can't go above 50%. Pick when it
     starts and ends. Off until you turn it on.
   - **Tune by ear.** Equalizer → ⋮ → Tune by ear. Pick A or B five times, and EQify adjusts the
     bass, mids and treble to what you liked. Tap Save to keep it.
5. `PRIVACY.md`: no change (nothing leaves the phone). If it lists what a backup holds, add
   "quiet hours" to both copies.
6. Add a "Correction log" table at the end of this file: one row per change from this plan.

## Finish

Report:
- The test pass and fail counts, and whether `debug` built.
- Anything skipped, or anything where the code differed from this plan.
- One commit message (the user commits, or commits on their go-ahead):
  `Add quiet hours and tune by ear (0.5.8-beta)`, covering Q, T, docs and version, and ending with
  `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`.
- The release note in `eqify-releases` is a separate, uncommitted change there.

---

## Correction log (planner review, 2026-12-31)

These override the steps above. Checked against `f88f53a`.

| # | Step | Change | Why |
|---|---|---|---|
| 1 | T2 | Declare `_quiz`, `quiz`, `quizTone`, `quizPreset`, `quizStart` and `levelMatchBefore` **above** the `init` block. | `init` starts collectors at once on the main thread. They read `_quiz`, which would still be null if declared below. |
| 2 | T2 | In `init`, both existing collectors (`activePresetName`, `activeToneGains`) skip while `_quiz.value != null`. | `applyManualAdjustment` sets `baseToneGains` to the same gains, so today's guard lets previews through and the sliders would move and give the answer away. |
| 3 | T2 | `startQuiz` stores `quizPreset = _activePreset.value`; previews and `finishQuiz` use it, not `_activePreset.value`. | A song change mid-quiz can change the active preset. The quiz tunes the one it started on. |
| 4 | T2 | New collector in `init`: when `EqState.manualOverrideActive` becomes false while a quiz is open, call `playQuizCandidate()`. | `NowPlayingState.updateSong` clears the manual override on every song change, so the A or B being played would silently turn into the genre's sound. |
| 5 | T2 | `startQuiz` takes the tone the way `updateBand` does (`baseToneGains` when manual, else `activeToneGains`), cancels `presetSelectionJob`, and sets `lastBandChangeMs = null`. | `_bands` can lag; a pending preset load would overwrite the preview. |
| 6 | T2 | If `!EqState.isEqEnabled.value`: set `_shareMessage` to "Turn EQify on first, then tune by ear." and return. Otherwise `EqState.setBypassed(false)`. | With the EQ off or on "Original", A and B sound the same. |
| 7 | T2 | In `finishQuiz`, if the result equals `quizStart`, restore like `cancelQuiz` and say "No changes. Your sound stays as it was." | Five "No difference" answers must not leave unsaved changes. |
| 8 | T3 | The toggle's labels are "Play A" and "Play B"; no separate content descriptions. | `SegmentedToggle` has no parameter for them, and the visible label says the same. |
| 9 | Q3 | `combine(...).collectLatest` as planned; put the monitor expression in `updateVolumeMonitor()` fed by fields. `setVolumeMonitor` has one other-than-definition call site that turns it on (~372); an `onDestroy` call that turns it off, if there is one, stays. | Checked. |
