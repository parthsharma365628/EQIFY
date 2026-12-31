# Batch 23: plan

Chosen 2026-12-31. Target: **0.14.0-beta** (versionCode 29).

| # | Feature | Effort |
|---|---|---|
| A | Presets tile in Quick Settings | S |
| B | Duplicate a preset | S |
| C | Three bugs found by reading the code | S |

## Shared paths and how features stay apart

1. **Preset change:** A sends the same `ACTION_SET_PRESET` as the presets widget, so there is one way in from outside.
2. **Outside surfaces:** the tile refreshes from `ExternalStatus.refresh()`.
3. **Names:** B uses `PresetNameRules.uniqueName`, as import does.
4. **Backup:** no new settings.

## A. Presets tile

- **What the user sees:** a tile with the preset in use. Tapping it plays the next favourite, and goes round.
- **No favourites:** it says "Star presets first" and opens EQify.
- With Auto EQ on, the next song goes back to automatic, as with the widget.

## B. Duplicate a preset

- **What the user sees:** Duplicate in the three-dot menu of every preset. Copying Rock makes "Rock (2)", which can be renamed and changed.
- Nothing about the sound changes until the copy is picked.
- Built-in presets now have the same three-dot menu as your own; Share moved into it.

## C. Fixes

- **Remembered volume:** the night limit of Quiet hours, or the silence after a sleep timer, could be saved as a device's own volume.
- **Compare with and without:** going to another app while "Without" was picked left the headphone correction off. It now ends the comparison.

## Privacy

Nothing new leaves the phone. No new permission.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-31 | Planner | Built as 0.14.0-beta. 347 unit tests pass. A, B and the comparison fix were run in a simulated Android. Not yet checked on a phone. | — |
