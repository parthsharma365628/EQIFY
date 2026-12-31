# Batch 17: plan

Chosen 2026-12-31. Target: **0.8.0-beta** (versionCode 21). Nothing here changes the sound on its own.

| # | Feature | Effort |
|---|---|---|
| A | Compare two presets | S |
| B | Listening by day | S |
| C | Automatic weekly backup | S |

## Before starting

- Earlier batches are not device-tested. The user asked to keep building anyway.

## Shared paths and how features stay apart

1. **Tone:** comparing previews through `EqState.applyManualAdjustment`, like Tune by ear. While either runs (`previewing`), the sliders and preset name don't follow. Only one can be open, since both are sheets.
2. **Level match:** switched on while comparing, then put back as it was.
3. **Backup:** the backup folder belongs to this phone, so its three keys are not in `BackupCodec.SETTINGS`.
4. **Outside surfaces:** none.

## A. Compare presets

- **What the user sees:** EQ screen menu → Compare presets. Pick another preset, switch between the two at the same loudness, then keep the current one or use the other. Closing keeps the current one.
- **Edge cases:** a song change keeps the one being heard. Unsaved changes are compared as they are, and come back afterwards. Leaving the screen ends it. EQ off: a message instead.

## B. Listening by day

- **What the user sees:** Settings → Safe listening → Listening by day: the last 7 days as bars, marked as estimated. Uses the day totals already stored.
- **Tests:** `SafeListening.daily`.

## C. Automatic backup

- **What the user sees:** Settings → Backup & restore → Automatic backup. Off by default. Turning it on asks for a folder. A failed backup says so and asks to choose the folder again.
- **How it works:** `AutoBackup.kt`. When EQify opens and a week has passed, it writes a new file with the same contents as a manual backup. It keeps its newest 5 and deletes only files with its own name pattern.
- **Edge cases:** never overwrites a file, so a new install can't replace an older backup made the same day. A half-written file is removed. Nothing is written if imported corrections can't be read. Runs only when EQify is opened, not in the background.
- **Tests:** when it is due, and which files may be deleted.

## Privacy

The backup goes to the folder the user picks, and nowhere else. `PRIVACY.md` updated in both repos. No new permission.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-31 | Planner | Built as 0.8.0-beta. 317 unit tests pass. All three were run in a simulated Android, the backup against a test folder. Not yet checked on a phone. | — |
