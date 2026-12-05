# Batch 8: plan

Chosen 2026-12-06. Target: **0.5.4-beta** (versionCode 10). Plan only until built.
Build after Batch 7 (podcast detection) is compiled, tested and committed: both edit
`GenreCoordinator.process` and bump the version.

| # | Feature | Effort |
|---|---|---|
| A | Learn genre from your fixes, per artist | S |

## What exists already

- Per-track corrections: Room table `genre_correction`, key (`normalizedTitle`,
  `normalizedArtist`) from `TrackIdentity.of` (trim, collapse spaces, lowercase).
  `correctedGenre` is a genre name or a preset reference (`GenreChoice.preset(name)`).
- Renaming a preset retargets corrections; deleting one removes them
  (`GenreHistoryRepository.renamePresetReferences` / `removePresetReferences`).
- `GenreCoordinator.process`: correction → spoken check (Batch 7) → `resolve()`.
- `cleanArtist()` (private in `GenreCoordinator`): text before "•" or "·", trimmed.

## The problem

You fix "Song A" by Artist X to Rock, then "Song B" by Artist X to Rock, and the third
song by Artist X still gets the online guess. Every track needs its own fix.

## Shared paths and how features stay apart

1. **Genre decision:** `GenreCoordinator.process` stays the only place a genre is
   chosen. New order: track correction → **artist learned (new)** → spoken check →
   `resolve()`.
2. **Storage:** no new table, no Room migration, no schema version change. Learning
   reads the existing `genre_correction` rows.
3. **Gain chain, manual path, outside surfaces:** unchanged. A learned preset reference
   is applied by the existing code in `EqProcessingService` (it already handles
   preset-reference genres).
4. **Backup:** no new setting, no new key.

## A. Learn genre from your fixes, per artist

- **What the user sees:** after 2 fixes for the same artist that agree, other songs by
  that artist get that genre. Home shows the source **"Learned from your fixes"**,
  confidence "High". Fixing one of those songs to something else works as today: the
  track's own fix wins. No setting, no new screen.
- **Rule (pure, `ArtistLearning.kt`):**
  ```kotlin
  object ArtistLearning {
      const val MIN_FIXES = 2
      /** Text before "•" or "·", then TrackIdentity-style normalising. */
      fun artistKey(artist: String): String
      /** The genre most of this artist's fixes agree on, or null. */
      fun genreFor(artist: String, corrections: List<GenreCorrection>): String?
  }
  ```
  - Take corrections whose `artistKey(correction.artist)` equals `artistKey(artist)`.
    Use the stored display `artist`, not `normalizedArtist`, because the album part
    after "•" differs per track on some apps.
  - Count by `correctedGenre`. Return the top genre only if its count is at least
    `MIN_FIXES` **and** greater than all other genres combined. Otherwise null
    (mixed fixes mean the artist has no single sound).
  - An empty or blank key returns null.
- **Wiring:**
  - Move `cleanArtist` into `ArtistLearning` (as the first step of `artistKey`, or a
    public `clean()`), and use it from `GenreCoordinator` too. Don't keep two copies.
  - `GenreHistoryDao`: add `@Query("SELECT * FROM genre_correction") suspend fun allCorrections(): List<GenreCorrection>`.
    Corrections are made by hand, so the table is small and a full read is fine.
    Add a `shortcut: full table read per track, index on cleaned artist if fixes pass ~1000`
    comment.
  - `GenreHistoryRepository`: `suspend fun learnedGenre(artist: String): String? = ArtistLearning.genreFor(artist, dao.allCorrections())`.
  - `GenreCoordinator.process`: when there's no track correction, try
    `history.learnedGenre(obs.artist)` (same try/catch as the correction lookup:
    a failure logs and falls through to the rest of the chain). If not null, publish
    `Detected(genre, "Learned from your fixes", "High")`, skipping the spoken check
    and the network.
  - History: record with `manual = false`. It's a guess, not a fix of this track.
  - Re-detection after a new fix already happens (`setCorrection` bumps `revision`).
- **Edge cases:**
  - 1 fix: nothing learned.
  - Rock, Rock, Pop: Rock (2 > 1). Rock, Pop: null. Rock, Rock, Pop, Pop: null.
  - A fix to a deleted preset is already removed from the table, so it stops counting.
  - Collaborations ("A, B" or "A feat. B"): only an exact match on the cleaned artist
    text counts. Don't split names.
  - Artist blank: no learning.
  - "Clear history" clears corrections, so learning resets too (existing behaviour).
- **Privacy:** no change. Learned tracks make fewer network lookups. No `PRIVACY.md` edit.
- **Tests (JVM, `ArtistLearningTest.kt`):**
  - The 1-fix, 2-agree, majority, tie and blank cases above.
  - `artistKey("Coldplay • Parachutes") == artistKey("  coldplay ")`.
  - A preset reference (`GenreChoice.preset("Mine")`) is learned like a genre.
  - A different artist's fixes don't count.
- **Phone check:** fix 2 songs by one artist to the same genre. Play a third song by
  them and check that Home says "Learned from your fixes". Then fix that third song to
  something else and check that it keeps its own fix.

## Order

1. `ArtistLearning.kt` + `ArtistLearningTest.kt`. Move `cleanArtist` into it.
2. DAO `allCorrections`, repository `learnedGenre`.
3. `GenreCoordinator.process`: the learned step after the track correction.
4. `.\scripts\build.ps1 test`, then `.\scripts\build.ps1 debug`.
5. Docs: `STATUS.md` (new row: Learn genre from your fixes, Built), `AI.md` (the
   detection order now includes the artist step), version 0.5.4-beta / 10, a release
   note in `eqify-releases/release-notes/`, this plan's correction log.

## Defaults chosen (say if you disagree)

1. 2 agreeing fixes are enough.
2. Always on. No setting: it only acts on the user's own fixes.
3. It is placed above the spoken check, because the user's own fixes beat any guess.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-06 | Planning | Plan written. | Every song needs its own fix today. |
| 2026-12-06 | Claude | **Implemented as planned, not compiled or tested.** New: `ArtistLearning.kt` (`clean`, `artistKey`, `genreFor`), `ArtistLearningTest.kt` (9 tests). Changed: `GenreHistoryRepository` (`allCorrections` with the shortcut comment, `learnedGenre`), `GenreCoordinator` (learned step after the track correction; its private `cleanArtist` moved into `ArtistLearning.clean`), `STATUS.md`, `AI.md`. Version 0.5.4-beta (code 10).<br>Skipped by request: `build.ps1 test` and `debug` were not run for this batch. Batch 7 was built in Android Studio only.<br>Note: `artistKey` reuses `TrackIdentity.of` for the trim/lowercase step instead of adding a second copy. | Record the actual source state. |
