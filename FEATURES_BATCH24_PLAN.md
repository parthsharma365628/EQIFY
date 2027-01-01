# Batch 24: plan

Chosen 2027-01-01. Target: **0.15.0-beta** (versionCode 30).

| # | Feature | Effort |
|---|---|---|
| A | "Next favourite" command for Tasker | S |
| B | Favourite presets on the app icon | S |
| C | Search in the preset list | S |
| D | Any sleep timer length | S |

## Before starting

- The previous batch is **not** device-tested. The owner asked to keep building anyway.

## Shared paths and how features stay apart

1. **Preset change:** A and B end in the service's `applyPresetByName`, as the widget and tile do.
2. **Automation:** A obeys the same "Allow other apps" switch. B uses the non-exported `ShortcutActivity`.
3. **Sleep timer:** D calls the existing start with another number of minutes (already limited to 1-240).
4. **Backup:** no new settings.

## A. Next favourite

`com.liteplane.eqify.action.NEXT_PRESET`, no extra. Without favourites it does nothing.

## B. App-icon shortcuts

The first two favourites that still exist. Launchers show about five shortcuts and three are fixed.

## C. Preset search

Shown with nine or more presets. Every word must be in the name or its description.

## D. Another length

A slider from 5 to 180 minutes, in steps of 5, under the fixed choices.

## Privacy

Nothing new leaves the phone. No new permission.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2027-01-01 | Claude | Built as 0.15.0-beta. Not yet checked on a phone. | — |
