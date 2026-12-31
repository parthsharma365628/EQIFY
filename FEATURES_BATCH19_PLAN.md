# Batch 19: plan

Chosen 2026-12-31. Target: **0.10.0-beta** (versionCode 23). Anything that changes the sound starts neutral.

| # | Feature | Effort |
|---|---|---|
| A | Overall tone | S |
| B | Favourites on Home | S |
| C | Mix two presets | S |

## Before starting

- Earlier batches are not device-tested. The user asked to keep building anyway.
- Before this, liking a bit more treble everywhere meant editing every preset.

## Shared paths and how features stay apart

1. **Gain chain:** overall tone shares the loudness step. `EqState.extraLayer` is loudness compensation plus overall tone, and both EQ paths read it. At neutral the output is the same as before. Protection still comes last.
2. **Sliders and presets:** overall tone is never part of the slider values, saved presets or shared profiles.
3. **Home's loudness note** reads `appliedLoudness`, so it doesn't mention overall tone.
4. **Preset changes from Home** use the same service command as the presets widget.
5. **Mix** is a third side of Compare presets, so it uses the same preview, level match and undo.
6. **Backup:** `tone_tilt`.

## A. Overall tone

- **What the user sees:** Settings → Sound → Overall tone, from Warmer 5 to Brighter 5. Neutral by default.
- **How it works:** `ToneTilt.kt` (pure). Up to 4 dB more at one end and 4 dB less at the other. The eight bands add up to zero.
- **Sound layers** says when it is part of the total.

## B. Favourites on Home

- **What the user sees:** starred presets as a row of buttons under Auto EQ. Without any stars, Home looks the same as before.

## C. Mix two presets

- **What the user sees:** Compare presets gets a "Mix" choice between the two. "Use the mix" puts it on the sliders, ready to save. Undo works.
- **How it works:** the halfway point of each band, in 0.5 dB steps.

## Privacy

Nothing new leaves the phone. No new permission.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-31 | Planner | Built as 0.10.0-beta. 327 unit tests pass. All three were run with the real service in a simulated Android, overall tone through both EQ paths. Not yet heard on a phone. | — |
