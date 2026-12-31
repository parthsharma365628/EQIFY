# Batch 15: plan

Chosen 2026-12-31. Target: **0.7.0-beta** (versionCode 18).

| # | Feature | Effort |
|---|---|---|
| A | Quick fixes: say what's wrong, EQify adjusts the tone | S |
| B | Headphone correction strength | S |

## Before starting

- Batches 12 to 14 are built but not device-tested. The user asked to keep building; both features here are small and leave the gain chain's order alone.

## Shared paths and how features stay apart

1. **Tone:** Quick fixes edit the tone through `EqState.applyManualAdjustment`, like a slider. They share the "keep as unsaved" step with Tune by ear.
2. **Gain chain:** the correction is scaled where path A resolves it, before `combineGains`. `EqState.currentHeadphoneCorrection` holds the scaled values, so the manual path, Sound layers and the curves follow without changes and without the network.
3. **Sharing:** a shared profile carries the correction at full strength (`EqState.fullHeadphoneCorrection`), because it is stored under the headphone's name. GraphicEQ export uses the strength, because it exports the sound as heard.
4. **Backup:** `correction_strength`. Quick fixes store nothing.
5. **Outside surfaces:** none.

## A. Quick fixes

- **What the user sees:** EQ screen menu → Quick fixes. Seven plain complaints, such as "Too boomy" or "Voices are too quiet". Each tap changes the tone a little; tap again for more. Undo is in the sheet. Closing leaves unsaved changes, as with a slider.
- **How it works:** `QuickFix.kt` (pure): each fix is 8 band changes, kept within ±12 dB.
- **Edge cases:** at the limit a tap changes nothing, says so, and adds no undo step. EQ off: a message instead of the sheet. Comparing with Original: opening the sheet returns to EQ.
- **Tests:** sizes, limits, each fix moves the right way, opposite fixes.

## B. Headphone correction strength

- **What the user sees:** Headphones screen, on the selected headphone's card, only while a correction is active. 25% to 100%, default 100%. One value for all headphones. For no correction at all, there is already "No correction".
- **How it works:** `CorrectionStrength.kt` (pure); a new flow joined with `correctionSuppressed` in path A. The existing ramp covers the change.
- **Edge cases:** saved only when the finger lifts, so dragging doesn't rerun the pipeline. Invalid values become 100%.
- **Tests:** steps, limits, scaling, backup, export at strength.

## Privacy

Nothing new leaves the phone. No new permission.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-31 | Planner | Built as 0.7.0-beta. 311 unit tests pass. Clicked through in a simulated Android. Not yet checked on a phone. | — |
