# Batch 20: plan

Chosen 2026-12-31. Target: **0.11.0-beta** (versionCode 24).

| # | Feature | Effort |
|---|---|---|
| A | Search in Settings | S |
| B | What's changing your sound | S |
| C | Bugs found on the emulator | S |

## Before starting

- 0.7.2 ran on an Android 16 emulator for about an hour with no crash. It found seven bugs, listed under C.
- Settings has grown to about 45 rows, and about ten of them can change the sound.

## Shared paths and how features stay apart

1. **Rows:** `SettingRow` adds itself to a `SettingsIndex` only inside Settings (`LocalSettingsIndex`). Other screens don't change.
2. **B only reads state.** "Turn off" calls the same setters as the setting itself. Bass goes through `DeviceSoundCoordinator.setBass`.
3. **EQ paths:** not touched.
4. **Backup:** no new settings.

## A. Search in Settings

- **What the user sees:** a search button at the top of Settings. Tapping a result scrolls to that setting.
- **How it works:** rows on the screen describe themselves, so a new setting is found without extra work. `SettingsSearch.SYNONYMS` holds other words, such as "treble" for Overall tone.
- **Edge cases:** rows that aren't shown can't be found. Back closes the search first. A screen reader doesn't read the hidden list.

## B. What's changing your sound

- **What the user sees:** the first row under Sound says how many things are on. It opens a list where each one can be turned off.
- **How it works:** `ActiveSound.kt` (pure). While EQify is paused, only mono and the volume limits are listed.

## C. Bugs found on the emulator

- Undo brought back the old name of a renamed or deleted preset. Saving then made a second preset.
- A new install showed "Sony WH-1000XM5", and would use its correction on headphones nobody had picked. Now nothing is chosen and no correction is used until the user picks a model or EQify recognises one. **People who never picked a model lose that wrong correction when they update.**
- The welcome tour told screen readers "Step 5 of 4".
- Your week in sound hid a new song for up to a minute.
- With an imported correction, the Headphones screen showed the previous model's name.
- "Found via Learned from your fixes", and two spellings of "favourites".

## Privacy

Nothing new leaves the phone. No new permission.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-31 | Planner | Built as 0.11.0-beta. 333 unit tests pass. A, B and the new-install fix were run in a simulated Android. Not yet checked on a phone. | — |
| 2026-12-31 | Planner | 0.11.1: the sleep timer holds audio focus for up to 8 seconds and checks whether the music stopped, instead of checking once after 1.5 seconds. On the Android 16 emulator YouTube Music needed about 2 seconds, so the volume stayed at 0. A timer shorter than its fade now ends on time. 334 unit tests pass. | Found on the emulator, and in a review of the code since 0.5.8. |
| 2026-12-31 | Planner | Added a GitHub build (`.github/workflows/build.yml`) that runs the unit tests and builds debug APKs for each pull request. It uses no secrets. | The emulator PC has no JDK. |
