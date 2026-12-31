# Batch 22: plan

Chosen 2026-12-31. Target: **0.13.0-beta** (versionCode 27).

| # | Feature | Effort |
|---|---|---|
| A | New headphones don't get another pair's correction | S |
| B | Turn sound extras off, with Undo | S |
| C | Large-text and wording fixes | S |

## Before starting

- When headphones EQify didn't know connected, the last pair's correction stayed on until the user answered the question on Home.

## Shared paths and how features stay apart

1. **Headphone choice:** A uses the existing choices for each device. The old pair's choice is remembered before it is dropped, so it returns when that pair reconnects.
2. **`correctionSuppressed` is not used for A.** It also means "not headphones" for safe listening and Gentle start.
3. **B uses the same setters** as the settings themselves.
4. **Backup:** no new settings.

## A. New headphones

- **What the user sees:** the same question on Home, but no correction until they answer. What changed says so.
- **Edge cases:** a model picked by hand that belongs to no known device stays, as before.

## B. Turn sound extras off

- **What the user sees:** a button in What's changing your sound, when two or more extras are on. Undo is there until the list is closed.
- **Volume limit and Quiet hours stay on**, because they protect hearing.

## C. Fixes

- With large text, choices such as 70% were cut to "7…". The text now shrinks to fit.
- Home shows the name of an imported correction, not the last model that was picked.
- Settings search puts titles that start with the word first.
- The comparison on the Headphones screen says "With" and "Without".

## Privacy

Nothing new leaves the phone. No new permission.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-31 | Planner | Built as 0.13.0-beta. 341 unit tests pass. A and B were run with the real service in a simulated Android, C at 1.5 times text size on a 320 dp wide screen. Not yet checked on a phone. | — |
| 2026-12-31 | Planner | 0.13.1: fixed seven problems found by testing 0.11.1 on the Android emulator. Save stays after renaming a preset with unsaved changes; the "Tap Save" message goes away after Undo or Save; backup and clear messages sit above the Settings list, so they are on screen; the merge message counts only what was added; US spelling finds the licences; wording for one app; widget previews in the picker. 344 unit tests pass. | Emulator test |
