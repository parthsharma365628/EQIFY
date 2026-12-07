# Batch 10: plan

Chosen 2026-12-07. Target: **0.5.6-beta** (versionCode 12). Plan only until built.
Build after Batch 9 (sound per app) is compiled, tested and committed: both bump the
version and edit `STATUS.md`/`AI.md`.

| # | Feature | Effort |
|---|---|---|
| A | Export as GraphicEQ (for Wavelet, Equalizer APO and others) | S |

## What exists already

- `GraphicEqImporter.convert(text)` reads one `GraphicEQ: f g; f g; …` line. It
  interpolates in log frequency at `EqProfileManager.BAND_CENTERS_HZ`
  (60, 170, 310, 600, 1k, 3k, 6k, 12k), so an export made at those points reads back
  exactly.
- `EqProfileManager.combineGains(tone, correction, bass)`: the same sum the EQ applies
  before loudness and protection, clamped to ±12 dB.
- The share sheet `ShareProfileDialog` (`screens/EqScreen.kt`) is used by the EQ screen
  and by `HeadphonesScreen` (correction-only shares). `ShareDraft` already holds the
  tone, correction, bass and the include toggles. "Save file" writes EQify JSON through
  `ProfileShareIo.writeJsonFile` and a `CreateDocument("application/json")` launcher.

## The problem

Corrections and presets can only leave EQify as EQify JSON, a code or a QR. People who
also use Wavelet (Android) or Equalizer APO (Windows) can't take their sound with them.

## Shared paths and how features stay apart

1. **Gain chain:** read-only. The export sums tone + correction + bass with
   `combineGains`, the same as the EQ. Loudness, level match and protection are left
   out: they depend on volume and the device.
2. **Share sheet:** one new optional action. `ShareProfileDialog` gets
   `onSaveGraphicEq: (() -> Unit)? = null` as its **last** parameter, so its signature
   stays compatible ("keep this signature stable" comment). The button shows only when
   it isn't null.
3. **Backup, settings, outside surfaces:** none. No new setting.

## A. Export as GraphicEQ

- **What the user sees:** in the share sheet (EQ screen and Headphones screen), a new
  action **"Save GraphicEQ"** next to "Save file". It opens Android's save dialog with
  the name `<name> GraphicEQ.txt`. The file contains what the sheet shows, with the
  include toggles respected:
  - EQ screen: tone + correction (if "Include headphone correction" is ticked) + bass
    (if ticked).
  - Headphones screen (correction only): just the correction.

  A note under the curve, only in the sheet: "GraphicEQ works in Wavelet, Equalizer APO
  and other AutoEQ apps. It has EQify's 8 points, so it's close, not exact. If it
  distorts there, lower that app's preamp."
- **How it works:**
  - **New pure file `GraphicEqExporter.kt`:**
    ```kotlin
    object GraphicEqExporter {
        /** One line: 20 Hz and 20 kHz repeat the edge bands so other apps don't slope off. */
        fun encode(gains: FloatArray): String
    }
    ```
    Format: `GraphicEQ: 20 g0; 60 g0; 170 g1; 310 g2; 600 g3; 1000 g4; 3000 g5; 6000 g6; 12000 g7; 20000 g7`.
    Each gain is `String.format(Locale.ROOT, "%.1f", g)`, never the default locale (a
    German phone would write "1,5"). Use `BAND_CENTERS_HZ`, not hard-coded numbers.
    `require(gains.size == 8 && gains.all { it.isFinite() })`.
  - **`ShareDraft`:** add
    ```kotlin
    val graphicEqGains: FloatArray get() = EqProfileManager.combineGains(
        tone.toFloatArray(),
        (correction.takeIf { includeCorrection || correctionOnly }?.gains ?: emptyList()).toFloatArray(),
        bass.takeIf { includeBass } ?: 0f)
    val graphicEqFileName: String get() = <same cleaning as suggestedFileName> + " GraphicEQ.txt"
    ```
    Reuse the cleaning regex. Move it to a private function if needed; don't copy it.
  - **`ProfileShareIo.writeTextFile(context, uri, text)`:** the same pattern as
    `writeJsonFile` (`"wt"` mode, UTF-8, an error if the stream is null).
  - **EQ screen and Headphones screen view models:** `exportShareToGraphicEq(uri)`,
    shaped like `exportShareToFile`, with the message `Saved "<name>" as GraphicEQ.`
  - **Screens:** each adds a `CreateDocument("text/plain")` launcher next to its JSON one
    and passes `onSaveGraphicEq` to `ShareProfileDialog`.
- **Edge cases:**
  - The sum goes past ±12 dB: clamped by `combineGains`, as the EQ does.
  - Built-in preset: it still exports; the existing "built-in" banner is fine.
  - The correction isn't downloaded yet: `correction` is already null in the draft
    (`correctionForShare`), so only tone + bass are exported. That's correct.
  - The user cancels the save dialog: the launcher returns null; do nothing.
- **Privacy:** no change. The file goes only where the user saves it. It holds EQ values
  only.
- **Tests (JVM):**
  - `GraphicEqExporterTest`: the line starts with `GraphicEQ: 20 `; it has 10 pairs;
    a round trip through `GraphicEqImporter.convert` gives the same 8 gains (to 0.1 dB)
    for a mixed curve like `-3, 2.5, 0, 1, -1.5, 4, 6, -12`; with
    `Locale.setDefault(Locale.GERMANY)` it still writes dots (restore the locale in
    `finally`); a wrong size throws.
  - `ShareDraft.graphicEqGains`: unticking correction drops it; unticking bass drops it;
    `correctionOnly` always includes the correction.
- **Phone check:** export a preset with correction, open the file and read the line.
  Import it back through Headphones → Import GraphicEQ: the curve matches. If you have
  Wavelet, import it there.

## Order

1. `GraphicEqExporter.kt` + test.
2. `ShareDraft.graphicEqGains` / `graphicEqFileName` + test; `ProfileShareIo.writeTextFile`.
3. View model export functions, launchers, the optional dialog parameter, the note.
4. `.\scripts\build.ps1 test`, then `.\scripts\build.ps1 debug`.
5. Docs: `STATUS.md` (new row: Export as GraphicEQ, Built), `AI.md` (the export sums
   tone + correction + bass only), version 0.5.6-beta / 12, a release note, this plan's
   correction log.

## Defaults chosen (say if you disagree)

1. Only GraphicEQ: Wavelet, Equalizer APO, Peace and others read it. No ParametricEQ
   export (8 bands don't map to filters honestly).
2. Bass is included when ticked, because it's part of the sound the user hears.
   Loudness and protection are never included.
3. A file save only; no "share as text" for GraphicEQ.

---

## Correction log

| Date | Who | Change | Why |
|---|---|---|---|
| 2026-12-07 | Planning | Plan written. | Sound could only leave EQify in EQify's own formats. |
| 2026-12-07 | Claude | **Implemented as planned, not compiled or tested.** New: `GraphicEqExporter.kt`, `GraphicEqExporterTest.kt` (7 tests, including the `ShareDraft` ones). Changed: `ShareDraft` (`graphicEqGains`, `graphicEqFileName`; the name cleaning is now one private `cleanName` shared with `suggestedFileName`), `ProfileShareIo.writeTextFile`, `EqScreenViewModel` and `HeadphonesViewModel` (`exportShareToGraphicEq`), both screens (`CreateDocument("text/plain")` launcher), `ShareProfileDialog` (last parameter `onSaveGraphicEq`, "Save GraphicEQ" action, the note), `STATUS.md`, `AI.md`. Version 0.5.6-beta (code 12).<br>Not run: `build.ps1 test` and `debug`. The ShareDraft tests live in `GraphicEqExporterTest.kt`. | Record the actual source state. |
