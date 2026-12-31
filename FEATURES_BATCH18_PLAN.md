# Batch 18: plan

Chosen 2026-12-31. Target: **0.9.0-beta** (versionCode 22). Anything that changes the sound or volume starts off.

| # | Feature | Effort |
|---|---|---|
| A | Indian music genres | S |
| B | Gentle start | S |
| C | Sleep timer: add 10 minutes, slower fades | S |

## Before starting

- Earlier batches are not device-tested. The user asked to keep building anyway.
- Until now, a Bollywood song EQify couldn't place got the Pop curve as a last resort.

## Shared paths and how features stay apart

1. **Genre lookup:** same order as before. The setting is passed into the local, Last.fm and iTunes steps. While it is off, every answer is the same as before.
2. **Presets:** the four new curves are ordinary built-ins, so they show in every preset list even with the setting off. A user preset with one of these names is renamed to "… (Custom)" on the first start, and favourites, devices, apps and song fixes follow the new name.
3. **Media volume:** Gentle start shares one function with Remember volume (`setConnectVolume`). The remembered volume is held down to 50%, and the volume limit still applies after that. The lowered volume isn't saved as the device's own.
4. **Backup:** `indian_genres`, `gentle_start`, `sleep_fade`.

## A. Indian music genres

- **What the user sees:** Settings → Detection → Indian music genres, off by default. Presets: Bollywood, Punjabi, South Indian, Indian Classical.
- **How it works:** `IndianGenres.kt` (pure): tags from Last.fm and iTunes, plus well-known artists for offline use. Indian tags win over broad ones like "pop".
- **Edge cases:** whole words only. A user's own fix for a song still wins.
- **The curves are a starting point.** Nobody has tuned them by listening yet. Users can edit them like any genre.

## B. Gentle start

- **What the user sees:** Settings → Sound → Gentle start, off by default. When headphones connect, volume above 50% drops to 50%. The user can raise it again.
- **Edge cases:** not for the phone speaker or devices marked "Not headphones", and not when EQify itself has just started.

## C. Sleep timer

- **What the user sees:** "Add 10 min" while counting down, and a fade of 30 seconds (as before), 2 or 5 minutes.
- **Edge cases:** at most 4 hours. A new fade length also applies to a running timer, from the next minute.

## Privacy

Nothing new leaves the phone. No new permission.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-31 | Planner | Built as 0.9.0-beta. 323 unit tests pass. All three were run with the real service in a simulated Android. iTunes and Last.fm can't be reached from there, so their answers for Indian songs are only unit-tested. Not yet checked on a phone. | — |
