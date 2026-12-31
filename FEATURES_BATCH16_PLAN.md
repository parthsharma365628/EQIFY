# Batch 16: plan

Chosen 2026-12-31. Target: **0.7.1-beta** (versionCode 19). Reliability and accessibility only: nothing here changes the sound, so earlier sound features stay easy to test.

| # | Feature | Effort |
|---|---|---|
| A | More reliable song detection | S |
| B | Screen reader fixes | S |
| C | Simulated tests of widgets, tiles, automation and backup | S |

## Shared paths and how features stay apart

1. **Song detection:** only `MediaListenerService` changes. It still reports through `NowPlayingState.updateSong`, so genre, learning and Sound per app are untouched.
2. **Gain chain, backup, outside surfaces:** no changes.

## A. Song detection

- Music already playing when EQify connects is read from the current notifications. With several players, a playing one wins, then the newest.
- Only player notifications count: a media session, the transport category or a media style. Before, any alert from a supported app counted as a song, which also dropped manual settings.
- When Android drops the listener, EQify asks to be reconnected.
- **Risk:** a music app whose player has none of the three signs would no longer be detected. Media controls need a session, so this is unlikely; the checklist covers it.

## B. Screen readers

- "Pure black" and "Match loudness" are one labelled switch each.
- The theme preview is read as "Preview of the theme" instead of as unnamed controls that do nothing.

## C. Simulated tests

Robolectric, Android 8, 12, 14 and 15, with the real service. Kept outside the repository because they need extra downloads. No fault found in the widgets, tiles, automation or backup.

## D. Release build and lint

- Both shrunk release builds (phone and watch) compile.
- Sentry 7.14.0 → 7.22.6: its old native library wasn't aligned for phones with 16 KB memory pages. No new permissions. Crash capture itself still needs a device check.
- Lint has no errors now. The 15 "needs API 28" reports were false alarms: the effect is only created on Android 9+.

## E. Sleep countdown and watch (0.7.2)

- `SleepTimer.State.Counting` carries the minutes left. It used to publish an equal value each minute, which a StateFlow drops, so the countdown outside the app stayed at its first number. The timer itself always ended on time.
- The phone tells the watch whether EQify is running. If not, the watch buttons are off and it says to open EQify on the phone.
- A status the phone couldn't store is sent again with the next change.

## Privacy

EQify now ignores more notifications than before. Nothing new leaves the phone.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-31 | Planner | Added section E, built as 0.7.2-beta (versionCode 20). | Found while checking the watch app. |
| 2026-12-31 | Planner | Added section D after the first commit. | The cloud work so far had only built debug versions. |
| 2026-12-31 | Planner | Built as 0.7.1-beta. 313 unit tests pass. Not yet checked on a phone. | — |
