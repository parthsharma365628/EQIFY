# Batch 21: plan

Chosen 2026-12-31. Target: **0.12.0-beta** (versionCode 26).

| # | Feature | Effort |
|---|---|---|
| A | What's new | S |
| B | Compare with and without the headphone correction | S |
| C | What each preset does, in words | S |

## Before starting

- Someone updating from 0.5.7 gets about 15 new things at once, and nothing in the app says so.

## Shared paths and how features stay apart

1. **Home banner:** the "EQify was updated" banner waits while the update banner shows, so there is never more than one.
2. **EQ paths:** B leaves the correction out where correction strength is applied (`EqState.correctionMuted`), so both EQ paths follow. Nothing is saved, and leaving the screen ends it. It uses Match loudness while comparing.
3. **C only reads curves.**
4. **Backup:** `whats_new_seen` belongs to one install, so it isn't backed up.

## A. What's new

- **What the user sees:** after an update, a banner on Home. It opens a list of the newest additions and where to find them, at most 10. Also in Settings → About.
- **Edge cases:** a new install doesn't show it. An update from a version before this feature shows the newest 10.

## B. Compare with and without

- **What the user sees:** Headphones screen, under Correction strength: "Compare with and without". Both sides play at the same loudness.

## C. What each preset does

- **What the user sees:** a few words under each preset in the list, such as "More bass, less mids".
- **How it works:** `SoundLayers.plain` (pure), from the curve, so edited and own presets get words too.

## Privacy

Nothing new leaves the phone. No new permission.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-31 | Planner | Built as 0.12.0-beta. 337 unit tests pass. All three were run in a simulated Android, B with the real service and an imported correction. Not yet checked on a phone. | — |
