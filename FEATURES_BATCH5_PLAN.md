# Batch 5: plan

Chosen 2026-12-03. Target: **0.5.1-beta** (versionCode 7). Plan only until built.

| # | Feature | Effort |
|---|---|---|
| A | "No correction" choice for headphones | S |

One small feature, so this is a patch release rather than a full batch.

## Before starting

- 0.5.0-beta is **not yet device-tested** (`STATUS.md`). This change is small and
  isolated, so it can be built now, but test both on the phone together.
- `.\scripts\build.ps1 test` passes on the current tree.
- Commit or stash the current working tree first, so this change is its own commit.

## The problem

The EQ already works with no correction (`HeadphoneCorrectionSelection.None` → flat
zeros in `EqProcessingService`). But the user has no clear way to choose it:

- The Headphones screen has no "No correction" option. `selectNoCorrection()` is only
  called when an imported correction is deleted.
- When headphones connect, `HeadphoneDetector` auto-selects a matching AutoEQ model.
  Undo only lasts while the Home banner is shown and is not remembered.
- The only remembered way out is **"Not headphones"**, which is wrong for headphones:
  it also stops safe-listening dose counting (`EqProcessingService` safe-listening
  loop) and blocks Orbit (`OrbitPrototype`), because both treat it as "not on
  headphones".

## Shared paths and how features stay apart

1. **Device memory (`DeviceChoice`, `DeviceHeadphoneMemory`):** add one new choice,
   `NoCorrection`. It means "these *are* headphones, but apply no correction".
   `NotHeadphones` keeps its meaning. Only `NotHeadphones` (and the speaker) may set
   `correctionSuppressed`. Safe listening and Orbit must keep treating `NoCorrection`
   devices as headphones.
2. **Gain chain:** unchanged. `None` already gives a flat correction layer. No new layer.
3. **Correction selection:** still one owner, `UserPreferencesRepository`
   (`headphone_correction_source` = `dataset` / `custom` / `none`). Reuse
   `selectNoCorrection()`; add nothing new to DataStore.
4. **Backup:** no new key. `headphone_correction_source` already accepts `"none"` and
   is in `BackupCodec.SETTINGS`. Device choices are device-specific and stay out of
   backups (unchanged).
5. **Outside surfaces:** the widget, tiles and watch don't show the correction. No
   `ExternalStatus` change. If the implementer finds one that does, call
   `ExternalStatus.refresh()` after selecting, per `CLAUDE.md` rule 5.

## A. "No correction" choice

- **What the user sees:**
  - Headphones screen: a new **"No correction"** row, directly under the selected
    headphone card, with a short subtitle: "Use the EQ without a headphone
    correction." It shows as selected when the selection is `None`. Tapping it turns
    correction off and remembers that for the connected device.
  - The selected-headphone card says **"No correction"** (not a headphone name) when
    the selection is `None`.
  - Home banner after an automatic pick ("Using the X correction for Y"): add a
    **"No correction"** action next to Undo. It turns correction off and remembers it
    for that device.
  - My devices → device sheet: the correction value reads **"Off"** for a
    `NoCorrection` device. The existing reset clears it back to automatic.
  - **Default unchanged:** automatic detection still picks a correction for new
    devices. Nothing changes for existing users.
- **How it works:**
  - `DeviceHeadphoneMemory.kt`: add `data object NoCorrection : DeviceChoice`.
    Encode as `"off"`; decode `"off"` → `NoCorrection`. Older app versions skip the
    unknown value (decode already skips unknown values), so downgrades are safe.
  - `HeadphoneDetector.onNewOutput`: a remembered `NoCorrection` calls
    `repository.selectNoCorrection()` and returns. It must **not** set
    `correctionSuppressed` (leave the `combine` in `start()` checking only
    `NotHeadphones` and the speaker).
  - Add `HeadphoneDetector.useNoCorrection(output)`, mirroring `markNotHeadphones`:
    clears the prompt, calls `selectNoCorrection()`, and remembers `NoCorrection` for
    that device.
  - `HeadphonesViewModel.selectNoCorrection()`: sets `pendingDatasetSelection = false`
    (so "Done" doesn't put back a dataset), calls `repository.selectNoCorrection()`
    and `HeadphoneDetector.rememberForCurrentOutput(DeviceChoice.NoCorrection)`.
  - Every `when` over `DeviceChoice` gets a `NoCorrection` branch. Known places:
    `HeadphoneDetector` (onNewOutput, undo is over the selection so unaffected),
    `DeviceProfiles.kt:87` (summary: add "no correction"), `DeviceSettings.kt`
    (`correctionValue` → "Off"), and `DeviceHeadphoneMemory.encode`. The compiler will
    flag any missed exhaustive `when`.
  - `OrbitPrototype` and the safe-listening loop: **no change**. They compare against
    `NotHeadphones` only, which is the behaviour we want.
- **Edge cases:**
  - Phone speaker: selecting "No correction" sets the global selection only.
    `rememberForCurrentOutput` already does nothing without a headphone output.
  - Auto-detect switched off: the global selection applies as today, so "No
    correction" just works.
  - Picking a headphone model or an imported correction later replaces the remembered
    `NoCorrection` for that device (existing `rememberForCurrentOutput` paths).
  - Deleting an imported correction still falls back to `None` (unchanged).
- **Privacy:** nothing new leaves the phone. No new permission.
- **Tests (JVM):**
  - `DeviceHeadphoneMemoryTest`: `NoCorrection` round-trips through encode/decode, and
    a map mixing all four choice types round-trips.
  - Extract the suppression rule in `HeadphoneDetector.start()` into a pure function,
    for example `CorrectionRules.isSuppressed(autoDetect, kind, choice)`, and test:
    speaker → true; `NotHeadphones` → true; `NoCorrection` → false; auto-detect
    off → false.
  - Existing tests must still pass (`DeviceProfilesTest`, `Batch2Test`).
- **Phone check:**
  - Connect known headphones → auto-pick appears → tap "No correction" → sound changes
    to plain EQ. Disconnect and reconnect: still no correction, and no new prompt.
  - Headphones screen: "No correction" row is selected; the card says "No correction";
    press Done, and correction stays off.
  - Safe-listening dose still counts while on those headphones.
  - Pick a model again: correction comes back and is remembered.

## Order

1. `DeviceChoice.NoCorrection` + encode/decode + tests.
2. The pure suppression rule + tests; wire it into `HeadphoneDetector.start()`.
3. Detector: remembered `NoCorrection`, `useNoCorrection()`.
4. UI: Headphones screen row and card text, Home banner action, device sheet label.
5. `.\scripts\build.ps1 test`, then `.\scripts\build.ps1 debug`.
6. Docs: `STATUS.md` (new row, Built), `AI.md` (the NoCorrection vs NotHeadphones
   rule), `FEATURE_HEADPHONE_DETECTION.md` (one paragraph), version bump to
   0.5.1-beta / 7, release note in `eqify-releases/release-notes/`.

## Defaults chosen (say if you disagree)

1. **Per-device and global in one control.** Tapping "No correction" turns it off now
   and remembers it for the connected device. There is no separate global switch, so
   there's less to explain.
2. Automatic detection stays on by default. "No correction" is opt-in.
3. The Home banner gets the extra action because that's the moment the user notices
   the auto-pick.

---

## Hand-off prompt for the implementing model

Paste this into a new session (Sonnet recommended; Haiku is likely to miss the
exhaustive `when` branches and the UI wiring):

> Implement Feature A in `EQIFY/FEATURES_BATCH5_PLAN.md` exactly as written. Read
> `EQIFY/CLAUDE.md` first and follow its rules. Do the steps in the plan's "Order"
> section. Don't change anything the plan doesn't name; if something in the code
> contradicts the plan, stop and tell me instead of guessing. Run
> `.\scripts\build.ps1 test` outside the sandbox after the code steps and fix any
> failures. Update the docs listed in step 6 and add a line to this plan's
> correction log. Don't commit. When done, give me a commit title and description
> ending with the attribution line, and list anything you couldn't do or verify.

**Done means:** the build passes, all old and new tests pass, the four UI places in
"What the user sees" exist, and `NoCorrection` devices still count for safe listening.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-03 | Planning | Plan written. | User asked for a way to use the EQ without headphone correction. |
| 2026-12-03 | Claude | **Feature A implemented as planned.** New: `CorrectionRules.kt`. Changed: `DeviceHeadphoneMemory`, `HeadphoneDetector`, `DeviceProfiles`, `DeviceSettings`, `HomeScreen`, `HeadphonesScreen`. Tests: 233 pass, debug build OK. Version 0.5.1-beta (code 7). Not device-tested. | Record the actual source state. |
