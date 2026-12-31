# AI.md

This file gives AI coding assistants durable context for working in the EQify repository. Explicit user instructions always take priority over this document.

## What this is

EQify is an Android equalizer that combines genre profiles, headphone-specific AutoEQ corrections, bass boost, and manual EQ adjustments. The Android client is written in Kotlin with Jetpack Compose. The app downloads headphone data from GitHub Pages; a small Node.js/Express backend retains headphone routes for tooling and provides the last step of the client's genre-detection fallback chain. Release builds call it only when an https `EQIFY_BASE_URL` is set, and the published betas set none. A Wear OS remote lives in the `wear/` module. Shared backend tooling converts the AutoEQ dataset into EQify's eight logical frequency bands.

The Android app supports API 26 and newer. `DynamicsProcessing.Limiter` is only available from API 28 (Android 9), so older or incompatible devices must use the Safe output-protection fallback.

## Repository

Representative tree (tracked files and important ignored directories; not every icon
or Gradle-generated file is shown):

```text
EQIFY/
├─ CLAUDE.md                     # Short rules, loaded automatically by Claude Code
├─ AI.md                         # Start here for architecture and guardrails
├─ STATUS.md                     # What's built and what's device-validated
├─ PLAN_TEMPLATE.md              # Template for FEATURES_BATCH<n>_PLAN.md
├─ scripts/build.ps1             # test / debug / release / verify / all
├─ EQify_Android_PRD_v2.md       # Product requirements and roadmap (v3.1)
├─ FEATURES_NEXT_PLAN.md, FEATURES_BATCH{2,3,4}_PLAN.md # Plans for 0.2–0.5, with correction logs
├─ FEATURE_*.md                  # Earlier feature plans (genre insights, import, sharing, …)
├─ GITHUB_PAGES_AUTOEQ.md        # Static export checkpoint and publishing steps
├─ CLOUDFLARE_AUTOEQ_MIGRATION.md # Deferred Worker + D1 migration plan
├─ UI_REDESIGN.md, DESIGN_REVIEW.md # Design decisions
├─ README.md, PRIVACY.md, RELEASING.md, LICENSE
├─ settings.gradle.kts, build.gradle.kts, gradle/, gradlew.bat
├─ app/
│  ├─ build.gradle.kts            # Android SDK, Compose, dependencies, BASE_URL, signing
│  └─ src/
│     ├─ main/AndroidManifest.xml # Activities, service, tiles, widget, receivers, permissions
│     ├─ main/res/xml/            # shortcuts, widget info, file provider paths
│     ├─ main/java/com/example/eqify/ # Only MediaListenerService and EqQuickSettingsTileService (see "Package name")
│     ├─ main/java/com/liteplane/eqify/
│     │  ├─ MainActivity.kt, EqifyApplication.kt, Onboarding.kt
│     │  ├─ EqEngine.kt, EqProcessingService.kt, EqState.kt, EqGainRamp.kt
│     │  ├─ OrbitPrototype.kt        # Debug-only stereo motion experiment
│     │  ├─ EqProcessingSnapshot.kt, OutputProtectionMode.kt, LimiterDiagnostics.kt
│     │  ├─ EqProfileManager.kt, UserPreferencesRepository.kt, GenreCurveOverrides.kt, GenreStrength.kt
│     │  ├─ DeviceProfiles.kt, DeviceSoundCoordinator.kt, SoundLayers.kt
│     │  ├─ VolumeBass.kt, VolumeFeatures.kt (cap, loudness), SleepTimer.kt (+ automation commands)
│     │  ├─ QuietHours.kt, TasteQuiz.kt, HealthCheck.kt
│     │  ├─ SpectrumSource.kt, Batch4Logic.kt (level match, balance, favourites, change log, safe listening, parametric import, spectrum)
│     │  ├─ Batch4Android.kt (status hub, safe-listening alerts, Bass and Sleep tiles)
│     │  ├─ BackupCodec.kt, NotificationControls.kt, ExternalControls.kt (shortcuts, Tasker)
│     │  ├─ EqifyWidget.kt, PresetWidget.kt, PresetWidgetLogic.kt, ToneUndo.kt, WearBridge.kt, UpdateChecker.kt, ListeningStats.kt
│     │  ├─ EqifyApi.kt, HeadphoneDataRepository.kt, HeadphoneEqDiskCache.kt
│     │  ├─ GraphicEqImporter.kt, CustomEqProfileRepository.kt, HeadphoneCorrectionSelection.kt
│     │  ├─ EqProfileCodec.kt, PresetNameRules.kt, BoundedTextReader.kt
│     │  ├─ ProfileQrCode.kt, ProfileShareIo.kt, ProfileQrScanner.kt, PendingProfileImport.kt
│     │  ├─ CrashReporting.kt, CrashScrubber.kt, NotificationAccessInfo.kt, NowPlayingState.kt
│     │  ├─ GenreCoordinator.kt, GenreHistoryRepository.kt, GenreChoice.kt, Localgenredetector.kt
│     │  ├─ HeadphoneDetector.kt, HeadphoneMatcher.kt, DeviceHeadphoneMemory.kt
│     │  ├─ HomeViewModel.kt, SettingsViewModel.kt, EqTestTonePlayer.kt (+ ToneGenerator)
│     │  ├─ screens/{Home,Eq,Headphones,Settings}Screen.kt, AppearanceSettings, DeviceSettings,
│     │  │   WeekInSound, HomeTools (sleep, test sound, changes), SpectrumSheet, HealthCheckSheet
│     │  ├─ ui/theme/{Theme,Palette,ThemeSettings,Type,Dimens,Contrast}.kt
│     │  └─ ui/components/{EqIcons,Containers,Controls,ToneCurve,LayeredCurve,Overlays,Motion,ComponentPreviews}.kt
│     ├─ test/java/com/liteplane/eqify/ # JVM unit tests (226)
│     └─ androidTest/java/com/liteplane/eqify/ # Device test
├─ wear/                          # Wear OS remote: WearMainActivity.kt (+ WearProtocol)
└─ eqify-backend/
   ├─ index.js                    # Express API and live dataset scanner
   ├─ lib/autoeq-converter.js     # Shared pure parser and 8-band formulas
   ├─ scripts/build-headphone-db.js # Offline static export generator
   ├─ test/{index,autoeq-converter}.test.js
   ├─ package.json, package-lock.json
   ├─ autoeq-results/             # Ignored, large raw data; often absent
   └─ generated/                  # Ignored static output; often absent
```

This is a file map, not an assertion that every ignored directory is present in
every clone. In particular, GitHub does not contain `autoeq-results/` or
`generated/`.

- `app/` - Android application.
- `wear/` - Wear OS remote; same application ID and signing key as `app/`.
- `app/src/main/java/com/liteplane/eqify/` - state, audio engine, services, API clients, persistence, and view models.
- `app/src/main/java/com/liteplane/eqify/screens/` - Jetpack Compose screens.
- `app/src/main/java/com/liteplane/eqify/ui/theme/` - Compose theme tokens.
- `eqify-backend/` - Express backend and backend tests.
- `eqify-backend/autoeq-results/` - large external AutoEQ dataset; do not commit it.
- `FEATURE_GENRE_INSIGHTS_AND_CORRECTION.md` - implemented local correction/history/mix semantics and device-validation checklist.
- `CLOUDFLARE_AUTOEQ_MIGRATION.md` - deferred, step-by-step plan for converting AutoEQ data and moving the API to Cloudflare Workers + D1.
- `GITHUB_PAGES_AUTOEQ.md` - offline eight-band export format, Pages deployment, and Android static-data integration.
- `EQify_Android_PRD_v2.md` - current product requirements and roadmap (v3.1). Feature status is in `STATUS.md`.
- `EQify_PRD.docx` - the original v1.0 PRD, when present. Read it as requirements only and do not modify it.

## Running

Android, from the repository root on Windows:

```powershell
.\scripts\build.ps1 test      # or debug, release, verify, all
```

`scripts/build.ps1` sets `JAVA_HOME` (`D:\ANDROID\jbr`) and the Gradle socket folder (`D:\ANDROID\gradle-sock`); a socket folder under the user temp path fails on this machine. Run it outside the sandbox. Plain `.\gradlew.bat` works only with those two variables set.

The app is normally launched from Android Studio on an emulator or physical device. The default backend URL is `http://10.0.2.2:3000/`, which reaches the host computer from the Android emulator. A different URL can be supplied with the `EQIFY_BASE_URL` Gradle property; keep the trailing slash required by Retrofit.

Backend:

```powershell
Set-Location eqify-backend
npm install
npm start
npm test
```

The backend listens on `PORT`, defaulting to `3000`. `LASTFM_API_KEY` is optional. `index.js` loads `.env`, but the repository's current `.gitignore` does not exclude `.env`; prefer a process/session environment variable, or add an ignore rule in a separately reviewed configuration change before creating that file. Never commit API keys or other secrets.

On Windows PowerShell, `npm.ps1` may be blocked by execution policy; use
`npm.cmd install`, `npm.cmd start`, and `npm.cmd test` instead. The offline
converter itself requires only Node built-ins and can run without `npm install`.

The Gradle config uses `minSdk 26`, `targetSdk 36`, a configurable
`EQIFY_BASE_URL` with emulator default `http://10.0.2.2:3000/`, and
`EQIFY_HEADPHONE_DATA_BASE_URL` defaulting to the deployed GitHub Pages site.
A physical phone cannot use the emulator-only `10.0.2.2` address for the genre
fallback; it needs a reachable backend URL. Both Retrofit base URLs need a
trailing slash.

**Dependency alignment:** keep the Compose BOM (`gradle/libs.versions.toml`, `composeBom`) on the same Compose release that other libraries pull at runtime. `lifecycle-viewmodel-compose` 2.10 pulls Compose UI 1.9, and Compose's version-locked groups then upgrade all of Compose at runtime only. With an older BOM the app compiles against old signatures and crashes on device with `NoSuchMethodError` (seen with `FlowRow`, 2026-11-22; fixed by BOM 2025.08.00 = Compose 1.9.0). After any dependency change, compare `:app:dependencies` for `debugCompileClasspath` and `debugRuntimeClasspath`; they should match.

Run verification in proportion to the change and follow any current user instruction to skip builds or tests.

## Architecture

### Application lifetime and audio sessions

`EqifyApplication` owns application-lifetime receiver registration. `EqProcessingService` is the foreground service that keeps processing alive. Do not release `EqEngine` or unregister its global audio-session receiver merely because `MainActivity` is destroyed; doing that stops EQ when the UI closes.

`EqEngine` owns the Android `Equalizer` and `DynamicsProcessing` effects. It first tries the playback session announced by Android and falls back to session `0`. Both effects must remain attached to the same audio session. EQify has eight logical bands, but Android devices expose different hardware band counts, so `EqProfileManager.mapToDeviceBands` maps the logical curve to the device-reported center frequencies and level range.

### The two EQ update paths

`EqState` is the shared in-memory state. `EqProcessingService` deliberately uses two separate paths:

1. `observeAutoEqPipeline()` handles genre, selected headphone, presets, bass boost, enabled/bypass state, and persisted audio settings. It may download a selected static headphone profile from GitHub Pages.
2. `observeManualAdjustments()` handles slider movement immediately using the correction already cached in `EqState`; it must not wait for the network.

This separation is load-bearing. A slider movement must not update `baseToneGains` in a way that retriggers the automatic pipeline and overwrites the user's new value. Preserve the stale-emission checks around manual override state when editing either path.

### Gain composition

The normal logical curve is composed in this order through `EqProfileManager.combineGains`:

- tone or genre curve;
- headphone correction;
- bass boost.

Keep the eight-band ordering defined by `EqProfileManager.BAND_CENTERS_HZ`. Clamp and hardware mapping belong at the existing boundaries rather than in individual UI controls.

### Output protection

`OutputProtectionMode` has three user-facing modes:

- `BALANCED` - uses the Android 9+ linked-stereo `DynamicsProcessing.Limiter`, attached to the same audio session as the equalizer. Current parameters are threshold `-1 dB`, ratio `20:1`, attack `3 ms`, release `100 ms`, and post-gain `0 dB`.
- `SAFE` - uses EQify's compatible static gain scaling when the strongest band boost exceeds `+6 dB`.
- `OFF` - applies no output protection.

Balanced is the default on Android 9+ when the limiter initializes successfully. Safe is the default on Android 8/8.1 and the automatic fallback when limiter attachment or enablement fails. `LimiterDiagnosticStatus` is the source for availability, attachment, enabled, unsupported, and failure state. Keep the Settings explanation consistent with actual processing behavior.

Do not change limiter parameters based only on whether the difference is obvious at normal listening levels. An intentionally aggressive threshold was used temporarily to validate that the effect processed real audio, then restored to `-1 dB`.

### Orbit prototype

**Settings → Debug → Orbit prototype** enables a repeating 30-second stereo balance sweep. `OrbitSweep` follows a sine curve and attenuates one channel at a time by up to 6 dB. It starts centered, leans furthest right at 7.5 seconds, returns to center at 15 seconds, and leans furthest left at 22.5 seconds. The effect operates on the stereo mix. The prototype uses Android `DynamicsProcessing` directly.

This experiment requires a debug build on Android 9+, an active Balanced limiter, enabled EQ outside Original bypass, Force mono off, and a headphone-like output recognized by the existing detector. It waits for Android to report active music playback. The detector tracks connected outputs, so the route a specific player uses still needs device verification. Orbit is off by default and the request lives in memory for the service run.

`EqProcessingService` runs the observer independently of both EQ gain paths. `EqEngine` writes Orbit's input gains on the existing Balanced processor with an attachment epoch check. The sweep is timed with a monotonic clock and gain writes are serialized with session and limiter changes. The engine attempts to restore both channels to 0 dB on stop, bypass, device or session change, and control recovery. Keep limiter settings and headphone correction independent of the stereo sweep.

`OrbitSweepTest` checks the 30-second cycle and attenuation bounds. The debug build and all 160 JVM tests passed when the prototype was introduced. Confirm audible motion and neutral reset on a phone with headphones and a real playback app. Check the sweep during rapid toggle, bypass, disconnect, and session changes before expanding it beyond the debug menu.

### Persistence

`UserPreferencesRepository` is the DataStore boundary. Screens should write settings through their view models rather than directly mutating processing objects. `EqProcessingService` observes persisted settings and mirrors values needed by the immediate manual path into `EqState`.

Every `UserPreferencesRepository` flow goes through `pref { }`, which adds `distinctUntilChanged()`: DataStore re-emits on any write, and without it an unrelated write (such as the processing snapshot below) restarts every collector. That caused a Pop/Rock genre feedback loop on 2026-11-22; keep new preference flows on `pref { }`. `EqProcessingSnapshot` is the compact persisted status for external controls. The processing service derives it from the master toggle, bypass state, active display profile, and `EqEngine.isEqualizerAttached`. The Quick Settings tile combines that snapshot with the process-local service-running flag so it does not claim that EQ is active after the service or app process has stopped.

Built-in genre curves (all except Flat) can be customised in the app. `UserPreferencesRepository.genreOverrides` stores the user's versions by built-in name (`GenreCurveOverrides.kt` codec; a curve equal to the default is removed). Every built-in lookup goes through `EqProfileManager.effectiveGains`/`resolveGenreGains(genre, overrides)`, so auto-genre, keyword-mapped genres, preset selection, startup restore and sharing all see the user's version, and the code defaults stay the fallback. Do not read `defaultProfiles[name]` directly for a curve that gets applied. See `FEATURE_CUSTOM_GENRE_CURVES.md`.

The former `limit_output_gain` Boolean is a migration-only preference. Existing `false` values migrate to Off; existing `true` or missing values migrate to Balanced on API 28+ and Safe on older Android versions. Do not remove migration handling without considering installed users.

### Media and headphone detection

`MediaListenerService` reads supported apps' media notifications and updates process-local `NowPlayingState`. It currently requires both title and artist, and deduplicates an unchanged pair. Notification-listener permission is user-controlled and must be handled gracefully when absent.

`GenreCoordinator`, not `EqProcessingService` or `HomeViewModel`, owns genre resolution at application scope. It checks the local Room correction first, then the artist step (`ArtistLearning.genreFor` over the existing correction rows: 2+ agreeing fixes and more than all others combined; source "Learned from your fixes"; it also skips the spoken check and the network), then the spoken check (`SpokenAudio.classify` on `PlaybackFacts` from the media session: podcast app, playback speed outside 0.95–1.05, or 30+ minutes with no music keyword). A spoken match publishes "Podcast" at once and never goes online. Otherwise it publishes an immediate `LocalGenreDetector` result (only when a keyword matched as a whole word; the "Pop" default is used only as the last resort) before optional Last.fm, iTunes, and `POST /api/v1/genre`. Its input flow is `distinctUntilChanged()`, so one accepted track is detected once. A correction may point at a built-in genre or at one of the user's presets, stored as `preset:<name>` in the same `correctedGenre` column (`GenreChoice.kt`). `EqProcessingService` resolves preset corrections from `UserPreferencesRepository.customPresetGains` (an unknown or deleted preset falls back to Flat). Renaming a preset retargets its corrections, and deleting one removes them (`GenreCoordinator.renamePreset`/`deletePreset`, called from `EqScreenViewModel`). Show values with `GenreChoice.label`/`shortLabel`, never raw. `EqProcessingService` only consumes `NowPlayingState.currentGenre`. The coordinator logs one final observation per accepted event while Auto-Genre is enabled; it cannot recover tracks missed when the process, notification listener, or Auto-Genre is inactive. See `FEATURE_GENRE_INSIGHTS_AND_CORRECTION.md` for semantics and limits.

`HeadphoneDetector` (an `AudioManager` audio-device callback, started in `EqifyApplication`) tracks the current output: Bluetooth, USB-C, wired or phone speaker. On a new output it applies a remembered per-device choice, auto-selects a confident `HeadphoneMatcher` match (with Undo), or asks via a Home banner. On the phone speaker, or a device marked "Not headphones", `HeadphoneDetector.correctionSuppressed` makes the EQ service apply no headphone correction without changing the saved selection. See `FEATURE_HEADPHONE_DETECTION.md`. `HeadphoneDataRepository` caches the GitHub Pages `index.json`, searches it locally, validates selected profile files, and returns eight gains. `HeadphoneEqDiskCache` caches selected gains on disk; the processing service also keeps them in memory. A download failure leaves the app usable with flat correction and exposes an error message. GraphicEQ file or pasted ten-row imports use `GraphicEqImporter` and a separate local `CustomEqProfileRepository`; selection is tagged (Dataset/Custom/None) in preferences and resolved by the service, never by writing gains directly from UI. Bluetooth auto-selection switches to Dataset. ParametricEQ import is not implemented.

### UI composition

`MainActivity` hosts the Compose navigation and starts the foreground processing service. The principal screens are:

- `HomeScreen` - current processing and playback overview.
- `EqScreen` - presets, manual sliders, bass, comparison bypass, profile saving/renaming, and test tone controls.
- `HeadphonesScreen` - headphone search and selection.
- `SettingsScreen` - persisted behavior, integrations, output protection, cache, and privacy information.

Use colour roles from `EqifyTheme.colors` (never hex values or `Color.White` in screens), the `EqifyTypography` roles, and `EqSpacing`/`EqifyShapes`; see `UI_REDESIGN.md`. Theme colours must be read outside `Canvas` draw lambdas (they are not composable). New palettes must pass `ThemeContrastTest`, including its component-pair test. Typography is Archivo (`ui/theme/Type.kt`); use `TextStyle.condensed()` for numbers and short data labels. Accent colour is reserved for what is currently shaping the sound; text actions are neutral. Home and Settings use full-width rows with hairlines, not cards. Use the user-facing glossary in `DESIGN_REVIEW.md` (preset, correction/imported correction, shared profile, song detection, favorites); section titles are sentence case and strings are sentences, not `A · B` fragments. Keep touch targets at least 48 dp, and let multi-item rows wrap (`FlowRow`) so text scaled up to 2× never overflows; `ComponentPreviews.kt` and the EQ screen have font-scale previews. Keep explanations close to unfamiliar audio controls, especially where a mode has compatibility limits or clipping risk.

### Kotlin file reference

Paths are relative to `app/src/main/java/com/liteplane/eqify/`. “Owns” means logic/state in that file, not necessarily durable storage.

| File (lifecycle) | Purpose / responsibilities | Dependencies and invariants | Modify when |
| --- | --- | --- | --- |
| `EqifyApplication.kt` (Application) | Registers global receivers, starts genre coordinator, restores persisted EQ/preset/bass/headphone/listener state. | Engine, detector, preferences, genre history/coordinator; receivers and resolver outlive Activity. | Changing process startup or state restoration. |
| `MainActivity.kt` (Activity / Compose host) | Starts processing service; permissions and navigation; creates shared `HomeViewModel`. | Service, screens; preserve single-top/save-restore navigation; genre resolver is application-owned. | Changing entry, permissions, navigation. |
| `EqProcessingService.kt` (foreground Service) | Combines tone/genre, correction, bass, protection; owns auto/manual collectors, service-lifetime EQ ramp job, correction memory cache, notification and tile snapshot writes. | Runtime states, repositories, `EqProfileManager`, `EqEngine`; manual updates cancel ramp before instant write and must not lose to stale auto work. | Changing audio orchestration, transition classification, correction fallback, mono, notification. |
| `EqEngine.kt` (process singleton / audio effects) | Attaches/releases Equalizer and limiter; session selection, hardware gain application, final-target/applied-level tracking and attachment epoch. | `EqProfileManager`, limiter status, ramp controller; interim ramp writes must not replace restorable final target; do not release on Activity teardown. | Changing effect/session or device-band behavior. |
| `EqGainRamp.kt` (pure interpolation + service-owned controller) | Interpolates mapped millibel device levels over 250 ms and cancels/retargets one service-lifetime job. | Service supplies clock/scope and engine writer; delayed writes must never override manual input or cross attachment epochs. | Changing EQ transition timing/cancellation. |
| `EqState.kt` (process singleton / StateFlows) | Live EQ request/bypass, base tone, manual override/update, output, headphone correction/status, bass, service flag, protection. | UI/view models and service; tone-only and composed gains differ; copy arrays and preserve immediate manual path. | Changing shared processing state or override transitions. |
| `NowPlayingState.kt` (process singleton / StateFlows) | Current track/artist/genre, accepted observation token, selected headphone and listener state. | Media listener, genre coordinator, detector, service; track changes clear stale genre/manual override; not durable. | Changing live media/headphone propagation. |
| `EqProfileManager.kt` (pure singleton) | Eight bands, genre presets, genre labels, gain composition and device-band mapping. | Service, engine, VMs; preserve `[60,170,310,600,1000,3000,6000,12000]` Hz order. | Changing curves, genre mappings, arithmetic or interpolation. |
| `OutputProtectionMode.kt` (enum) | Balanced/Safe/Off values and parser. | Preferences, service, settings; preserve stored-value migration. | Changing mode identity/parsing. |
| `LimiterDiagnostics.kt` (status model) | Availability, attachment, enabled/unsupported/failure details. | Engine publishes, Settings reads; report actual effect state, not just intent. | Changing limiter diagnostics. |
| `EqProcessingSnapshot.kt` (persisted status model) | Processing status and compact tile snapshot. | Service writes through preferences, tile reads; requested enable is not actual activity. | Changing external status contract. |
| `EqQuickSettingsTileService.kt` (TileService) | Renders/toggles tile from persisted snapshot and live service flag. | Preferences, `EqState`, service; stale ACTIVE snapshot cannot prove service runs. | Changing tile action, label or lifecycle. |
| `UserPreferencesRepository.kt` (DataStore repository) | Durable settings, selected/favorite headphones, global custom tone presets, key and snapshot; migrations. | Application, service, VMs, tile; preserve legacy limiter and preset-name migrations; not downloaded-gain cache. | Changing preferences, preset CRUD or migration. |
| `EqifyApi.kt` (Retrofit contracts/clients) | Pages index/profile, Last.fm/iTunes and Node genre DTOs/endpoints. | Headphone repo, genre coordinator; keep JSON/base-URL contract; Android does not call Node headphone routes. | Changing network contracts/configuration. |
| `HeadphoneDataRepository.kt` (process singleton / Pages repository) | Caches Pages index, searches locally, validates/fetches one selected eight-gain profile. | Retrofit client, index file cache, screens/detector/service; do not download all profiles or accept malformed gains. | Changing catalog search, index cache or profile retrieval. |
| `HeadphoneEqDiskCache.kt` (process singleton / app-private cache) | Stores selected downloaded eight-gain corrections by name; load/save/count/clear. | Service and Settings; separate from index and favorites; clear must not erase choices. | Changing offline correction cache. |
| `GraphicEqImporter.kt` (pure converter) | Validates standalone GraphicEQ text or pasted ten-row table, log-frequency resamples to eight bands, reports ±12 dB limiting. | `EqProfileManager.BAND_CENTERS_HZ`; reject extra directives and malformed points rather than partially importing. | Changing file/table parsing or conversion math. |
| `CustomEqProfileRepository.kt` (app-private repository) | Atomically stores imported eight-band profiles, exposes list and CRUD. | Application, headphone/settings VMs, service; distinct from Pages cache and global tone presets. | Changing imported-profile schema or persistence. |
| `EqProfileCodec.kt` (pure codec) | Encodes/decodes shareable profiles: `EQIFY1:` + Base64-URL raw-Deflate JSON, or plain JSON files; strict validation with size/inflate caps. | Gson + `java.util` only (no `org.json`, so it is JVM-testable); `BAND_CENTERS_HZ`; never contains history or device data. | Changing the share format or its validation. |
| `GenreCurveOverrides.kt` (pure codec) | Validates, encodes and decodes the user's versions of built-in curves; Flat and unknown names are never stored. | `EqProfileManager`; used by `UserPreferencesRepository` and the resolver. | Changing which built-ins are customisable or the storage format. |
| `PresetNameRules.kt` (pure rules) | Reserved/duplicate checks and collision-free import names. | `EqProfileManager.defaultProfiles`; used by `EqScreen` and `saveNewCustomPreset`. | Changing tone-preset naming rules. |
| `ProfileQrCode.kt` (pure QR builder) | ZXing `core` module matrix for a profile code (M error correction, no margin). | Screens draw it black-on-white with `QUIET_ZONE_MODULES`; generation only, no camera. | Changing QR density or limits. |
| `ProfileShareIo.kt` (Android helpers) | Writes the `.eqify.json` file and builds the text share chooser. | Used by `EqScreen` and `HeadphonesScreen`; call file writes off the main thread. | Changing export wording or file output. |
| `ProfileQrScanner.kt` (Play services scanner) | Starts Google's code scanner and returns the QR text or a user-facing error. | No CAMERA permission (Play services owns the camera UI); devices without Play services get a fallback message. | Changing in-app scanning. |
| `CrashReporting.kt` (Sentry wrapper) | Starts/stops Sentry, stores the opt-out in SharedPreferences (it must be readable synchronously at startup), scrubs events/breadcrumbs, reports handled EQ failures once per category per process. | `BuildConfig.SENTRY_DSN` (blank = off); started first in `EqifyApplication.onCreate`; manifest `io.sentry.auto-init=false`. Never add song/artist/headphone data or user IDs to reports. | Changing crash reporting or what it sends. |
| `CrashScrubber.kt` (pure) | Redacts given secrets (case-insensitive, ≥3 chars) and URL query strings. | Used by `CrashReporting` `beforeSend`/`beforeBreadcrumb`. | Changing redaction rules. |
| `PendingProfileImport.kt` (process bridge) | Holds profile text from an `eqify://import` link or a "Share to EQify" intent until the EQ screen consumes it once. | `MainActivity` (`singleTask`, `onCreate`/`onNewIntent`) offers; `EqScreenViewModel`'s final `init` consumes it and opens the preview only. | Changing incoming link/share handling. |
| `BoundedTextReader.kt` (SAF helper) | Size-capped strict-UTF-8 read of a picked document. | GraphicEQ import (1 MiB) and profile import (64 KB); call off the main thread. | Changing picked-file reading limits. |
| `HeadphoneCorrectionSelection.kt` (selection model) | Tags active source as Dataset, Custom, or None. | DataStore and processing service; never treat a custom UUID as a Pages name. | Changing source-selection contract. |
| `HeadphoneDetector.kt` (process singleton, audio-device callback) | Current output (Bluetooth/USB/wired/speaker), detection prompts, remembered per-device choices, correction suppression on the speaker. | Preferences (`deviceChoices`, `headphoneAutoDetect`), catalog, `NowPlayingState`; never writes gains, only the tagged selection. | Changing headphone detection or output handling. |
| `HeadphoneMatcher.kt`, `DeviceHeadphoneMemory.kt` (pure) | Device name -> catalog model (Confident/Likely/None, minimum lengths); device key and choice codec. | JVM-tested; no Android types. | Changing matching or remembered-choice storage. |
| `MediaListenerService.kt` (NotificationListenerService) | Extracts/deduplicates supported players' track and artist. | `NowPlayingState`; user permission required; ignore incomplete notifications. | Changing supported players or metadata extraction. |
| `Localgenredetector.kt` (pure singleton) | Immediate ordered keyword/artist genre heuristic. | Genre coordinator; first match wins, Pop fallback; align with supported profiles. | Changing local genre rules. |
| `GenreCoordinator.kt` (application-scoped coordinator) | Resolves corrected/automatic genre, guards stale async work, logs one final observation per accepted track. | `NowPlayingState`, history, APIs, preferences; never query Room from the EQ service or log provisional results. | Changing genre priority, background lifecycle or observation logging. |
| `GenreHistoryRepository.kt` (Room repository + pure aggregation) | Stores observations/corrections, prunes at 16 days, exposes 14-day recent and 7-day mix with read-time corrections. | Coordinator, Home/Settings VMs; composite normalized track identity, local-only data, DataStore remains separate. | Changing history schema, retention, correction semantics or aggregation. |
| `HomeViewModel.kt` (Activity-scoped AndroidViewModel) | Exposes coordinator status and Room recent/mix flows; Home EQ/bass/test and correction actions. | Coordinator, history, preferences, test player; it no longer owns genre lookup. | Changing Home actions or presentation state. |
| `SettingsViewModel.kt` (screen AndroidViewModel) | Adapts persisted settings; syncs immediate state; separately clears downloaded corrections and genre history. | Preferences, runtime states, disk cache, coordinator; persist choices via repository. | Adding settings action or clear operation. |
| `EqTestTonePlayer.kt` (singleton / short-lived AudioTrack) | Generates test tones with overlap guard and cleanup. | Home VM; playback off main thread, always release audio resources. | Changing test playback. |
| `screens/HomeScreen.kt` (Compose screen) | Now Playing hero (genre/confidence chips, correction affordance), live output curve (reads `EqState.activeBandGains`; animation respects reduce-motion), Sound card (Auto EQ, headphone status, bass, test tone), genre-mix stacked bar, recent-tracks and correction sheets. | Home VM and runtime states; no second genre resolver; mix is track counts, not listening time. | Changing Home UI. |
| `screens/EqScreen.kt` (Compose screen + screen AndroidViewModel) | Preset picker sheet/CRUD/rename, `EqBandsPanel` (8 bipolar band tracks over a live `ToneCurve`), EQ ⇄ Original toggle, overflow menu; share/import sheets (`ShareProfileDialog` is also used by HeadphonesScreen). | `EqState`, profile manager, preferences; preserve immediate manual path; global tone presets differ from headphone corrections. | Changing EQ UI, presets or sliders. |
| `screens/HeadphonesScreen.kt` (Compose screen + screen AndroidViewModel) | Pinned catalog search; one list with selected-headphone card, Add-correction menu (GraphicEQ file/paste, named flat headphone), My custom profiles (select/share/rename/delete), favourites and results. | Headphone repo, custom store, preferences, runtime states; typed custom headphone names differ from imported gain profiles. | Changing headphone picker or import UI. |
| `screens/SettingsScreen.kt` (Compose screen) | Grouped settings (Appearance, Sound, Detection, Data & privacy, Feedback, About, Debug); output-protection, Last.fm and About-your-data sheets; permissions and clear actions. | Settings VM, limiter diagnostics; describe Safe fallback accurately. | Changing Settings UI/copy. |
| `ui/components/*.kt` (Compose component kit) | Shared cards, section headers, rows, chips, buttons, segmented toggle, value readout, status banner, empty state, tone curve, bottom sheet, confirm dialog, and `EqIcons` (Material Symbols vector drawables `res/drawable/ic_sym_*.xml`). | Built only on `EqifyTheme.colors`, `EqifyTypography`, `EqSpacing`; no processing state; previews in `ComponentPreviews.kt`. | Changing a shared UI element; prefer the kit over new ad-hoc composables. |
| `ui/theme/{Theme,Palette,ThemeSettings,Type,Dimens,Contrast}.kt` (Compose helpers) | `EqifyColors` roles and palettes (`LocalEqifyColors`, mapped to Material `ColorScheme`), type scale + `tabular()`, spacing/shapes, WCAG contrast math. | Screens read `EqifyTheme.colors`; keep behaviour out of theme files; palettes are data so themes swap without screen edits; the user's theme lives in `ThemeStore` (SharedPreferences, loaded in `EqifyApplication`, applied live in `MainActivity`). | Changing palettes or the visual system (icons live in `ui/components/EqIcons.kt`). |

### State ownership

| State | Owner / lifetime | Consumers |
| --- | --- | --- |
| Preferences, selected/favorite headphone, custom **tone** presets | `UserPreferencesRepository` / durable | View models, service, detector, tile |
| Live EQ request, override, computed gains/correction | `EqState` / process | Service, screens, tile |
| Track event, resolved genre, detected headphone | `NowPlayingState` / process | Coordinator, service, screens |
| Corrections and 16-day observation log | `GenreHistoryRepository` / local Room database | Coordinator, Home/Settings VMs |
| Genre lookup and final event logging | `GenreCoordinator` / application process | Home VM, `NowPlayingState` |
| Actual Equalizer/limiter attachment and diagnostics | `EqEngine` / audio session | Service, Settings |
| Processing collectors, correction memory cache, notification | `EqProcessingService` / service | Engine, runtime state, preferences |
| Pages index vs selected correction cache | `HeadphoneDataRepository` vs `HeadphoneEqDiskCache` / local files | Search/detector vs service/Settings |
| Imported profiles vs active source | `CustomEqProfileRepository` / local JSON; `UserPreferencesRepository` / DataStore | Headphone/Settings VMs and processing service |
| Screen interaction | Screen ViewModels / navigation or Activity | Compose screens |
| Last tile-visible processing snapshot | `EqProcessingSnapshot` in DataStore / durable | Tile; cross-check live service flag |

### Where to make a change

| Concern | Source of truth / edit location | Important dependency |
| --- | --- | --- |
| Audio effect/session attachment | `EqEngine.kt` | Application-lifetime audio-session receiver; limiter must share session |
| Composed EQ output | `EqProfileManager.kt`, `EqProcessingService.kt` | Preserve separate automatic and immediate manual paths |
| EQ transition smoothing | `EqGainRamp.kt`, `EqProcessingService.kt`, `EqEngine.kt`, `UserPreferencesRepository.kt`, `screens/SettingsScreen.kt` | Only genre/correction changes ramp; manual, bypass, protection and controls snap; device listening validation pending |
| Orbit prototype | `OrbitPrototype.kt`, `EqProcessingService.kt`, `EqEngine.kt`, `screens/SettingsScreen.kt` | Debug only. Shares the Balanced processor, with separate per-channel gains and session cleanup. |
| Runtime UI state | `EqState.kt`, `NowPlayingState.kt` | In-memory state is not durable across process death |
| Genre resolution and correction | `GenreCoordinator.kt`, `GenreHistoryRepository.kt`, `Localgenredetector.kt` | Correction first, then learned artist genre (`ArtistLearning.kt`), then spoken check (`SpokenAudio.kt`, offline) → local → optional Last.fm → iTunes → EQify backend; application-scoped |
| Recent tracks / weekly mix | `GenreHistoryRepository.kt`, `screens/HomeScreen.kt` | 14-day distinct recents, 7-day observation counts, 16-day retention; not listening duration |
| Durable preferences/presets | `UserPreferencesRepository.kt` | Preferences DataStore, plus legacy output-protection migration |
| Headphone lookup/correction | `HeadphonesScreen.kt`, `HeadphoneDataRepository.kt`, `EqifyApi.kt`, `EqProcessingService.kt`, `HeadphoneEqDiskCache.kt` | Pages index is cached; only selected gains are downloaded; failure uses favorites/flat correction or cached gains |
| GraphicEQ import and selection | `GraphicEqImporter.kt`, `CustomEqProfileRepository.kt`, `HeadphoneCorrectionSelection.kt`, `UserPreferencesRepository.kt`, `screens/HeadphonesScreen.kt`, `EqProcessingService.kt` | Imported gains stay local; service owns automatic correction resolution; ParametricEQ remains planned |
| Crash reporting | `CrashReporting.kt`, `CrashScrubber.kt`, `EqifyApplication.kt`, `SettingsViewModel.kt`, `screens/SettingsScreen.kt`, `app/build.gradle.kts` (`EQIFY_SENTRY_DSN`), `FEATURE_CRASH_REPORTING.md` | DSN lives in `~/.gradle/gradle.properties`, never in Git; opt-out applies immediately; debug-only test items |
| Profile sharing (code/file/QR export, QR scan, eqify:// links, import preview) | `EqProfileCodec.kt`, `PresetNameRules.kt`, `ProfileQrCode.kt`, `ProfileShareIo.kt`, `ProfileQrScanner.kt`, `PendingProfileImport.kt`, `MainActivity.kt`, `AndroidManifest.xml`, `screens/EqScreen.kt`, `screens/HeadphonesScreen.kt`, `UserPreferencesRepository.saveNewCustomPreset`, `FEATURE_PROFILE_SHARING.md` | Import never overwrites presets, applies only via `selectPreset`/`EqState` and the tagged correction selection, and stores shared corrections as `graphic_eq` (the custom store rejects other formats) |
| Quick Settings control | `EqQuickSettingsTileService.kt`, `EqProcessingSnapshot.kt` | Snapshot in DataStore plus live service-running flag; two home-screen widgets exist (`EqifyWidget`, `PresetWidget`) |
| Settings and output protection | `SettingsScreen.kt`, `SettingsViewModel.kt`, `OutputProtectionMode.kt` | Balanced falls back to Safe on unsupported/failed limiter |
| Backend API | `eqify-backend/index.js` | Keep JSON responses compatible with Retrofit |
| Offline static export | `eqify-backend/lib/autoeq-converter.js`, `scripts/build-headphone-db.js` | Does not by itself change Android networking |

## Backend

`eqify-backend/index.js` is the backend entry point. Its public routes are:

- `GET /api/headphones` - searches and deduplicates AutoEQ headphone entries.
- `GET /api/eq/:headphoneName` - parses a parametric AutoEQ file and returns the nearest eight logical bands.
- `POST /api/v1/genre` - detects genre using cache, Last.fm, iTunes metadata, keyword rules, and a default fallback.
- `GET /api/cache/stats` - reports the in-memory genre cache state, including cached artist names; treat it as a local diagnostic endpoint and do not expose it unchanged in a public deployment.

AutoEQ parsing and band conversion happen in backend/offline tooling. Android consumes only the converted static index and selected profile; do not copy the full dataset into the app or commit it to Git.

Backend input layout is `autoeq-results/<source>/<type>/<model>/<model>
ParametricEQ.txt`. The server sorts candidates by model, source, type and keeps
the first case-insensitive model match. The same shared converter is used by
`index.js` and the offline exporter. Target frequencies, in order, are
`[60, 170, 310, 600, 1000, 3000, 6000, 12000]` Hz; output is rounded to
0.1 dB and clamped to `[-12, 12]` dB.

`GET /api/headphones?search=` returns at most 50 `{name,type}` objects; lookup
is case-insensitive substring matching. `GET /api/eq/:headphoneName` returns
`{headphone,bands:[{frequencyHz,gainDb},...]}` or 404. `POST /api/v1/genre`
accepts `{track,artist}` and returns `{genre,source}`. `GET /api/cache/stats`
is a diagnostic endpoint. The headphone routes remain available to backend
tools but Android no longer calls them; `EqifyApi.kt` defines the active genre
and static Pages models.

### Data-hosting status (do not confuse plans with deployed infrastructure)

- The original EQIFY code repository is
  `https://github.com/parthsharma365628/EQIFY`. The converter/tooling commit
  `fe3310f` is on `main` as of 2026-09-16; inspect Git before relying on this
  historical checkpoint.
- `https://github.com/parthsharma365628/eqify-data` is the separate published
  static-data repository. GitHub Pages serves it from `main` and `/(root)` at
  `https://parthsharma365628.github.io/eqify-data/`; publication commit was
  `5e84681` on 2026-09-25.
- The published export was regenerated from AutoEq commit
  `7ae0f56d53074872b028649617a22bbb4232feb7`, contains 6,028 profiles, and has
  checksum
  `ed32807426fdeba7866b88b31205c4f1f5961cfb465a9bc1fca3ba30de40b1cc`.
  Its ignored local build path is
  `eqify-backend/generated/pages-autoeq-7ae0f56d5307/` and may not exist in
  another clone.
- GitHub Pages Android client integration is implemented. No Cloudflare Worker,
  D1 database, or import has been implemented. The Node API remains configured
  for the final genre-resolution fallback, not headphone lookup.

## 0.2.0 features (FEATURES_NEXT_PLAN.md)

- **Update check:** `UpdateChecker.kt`
  - Pure `AppVersion` and `UpdateRules`, plus the network call using OkHttp 3 and Gson `JsonParser()`.
  - At most daily, release builds only, via `EqifyApplication.checkForUpdatesIfDue()` (also called from `MainActivity.onResume`).
  - Reads the public `eqify-releases` repo, pre-releases included. The last seen release is stored, so the Home banner survives restarts. Dismissing hides that tag only.
- **Genre strength:** `GenreStrength.kt`
  - Scales only the automatic genre tone in `EqProcessingService`, never manual presets, a device preset, correction or bass.
  - `EqState.activeToneGains` stays the unscaled curve; only the output is scaled.
- **Sound layers:** `SoundLayers.kt` (pure layers and plain-language summary) and `ui/components/LayeredCurve.kt`. Used on the Headphones card, in EQ overflow → Show sound layers, and in the device sheet.
- **GraphicEQ export (0.5.6):** `GraphicEqExporter.kt` (pure, `Locale.ROOT`) writes `ShareDraft.graphicEqGains`, which is tone + correction + bass summed by `EqProfileManager.combineGains` and nothing else (never loudness, level match or protection). `ShareProfileDialog`'s new last parameter `onSaveGraphicEq` shows the action only when set. Reads back through `GraphicEqImporter`.
- **Sound per app (0.5.5):** `AppSound.kt`. Precedence: manual change, then the device preset, then the app preset, then genre. `AppSound.fixedPreset` feeds the same `fixedPreset` slot in `EqProcessingService` (renamed from `devicePreset` inside that file only; `EffectiveSound.devicePreset` keeps its name). `AppSound.APPS` is the one package list the listener uses. Stored as `app_presets` (`v1:` codec), backed up as the `appPresets` field like device profiles, and followed through preset rename and delete.
- **Check EQify (0.5.9):** `HealthCheck.kt` (pure) and `screens/HealthCheckSheet.kt`. It only reads (its one fix that writes is ending A/B compare). The sheet and Send feedback share `HealthCheck.report`; never put song, artist or headphone names in `Facts`.
- **Per-device sound:** `DeviceProfiles.kt` (model, codec, resolver), `DeviceSoundCoordinator.kt` and `screens/DeviceSettings.kt`.
  - The coordinator owns the effective bass (`EqState.bassBoostLevel`) and publishes effective auto-genre, device preset and strength to the EQ service.
  - Precedence: manual change this session, then the device setting, then the default. A device with its own Sound setting ends a manual override when it connects.
  - Stored under `device_profiles`. `device_headphone_choices` is unchanged.
  - Preset rename and delete follow through. Route bass and strength writes through the coordinator, never `EqState.setBassBoost` directly.
- **Listening stats:** `ListeningStats.kt` (pure; counts detected songs, never listening time) and `screens/WeekInSound.kt`.
  - The share card is captured with a graphics layer and shared via the `FileProvider` (`${applicationId}.fileprovider`, `cache/shared/` only).

## 0.3.0 features (FEATURES_BATCH2_PLAN.md)

- **Volume-aware bass:** `VolumeBass.kt` (pure curve).
  - `EqState.appliedBassBoost` is the bass actually applied. It equals `bassBoostLevel` unless the setting is on and media volume is above 60%. Both EQ paths and the Sound layers sheet use the applied value. Home shows "Eased to …".
  - `EqProcessingService` registers a `VOLUME_CHANGED_ACTION` receiver only while the setting is on, and re-reads volume when the output changes.
- **Notification bass button:** `NotificationControls.kt`, `ACTION_CYCLE_BASS`. It goes through `DeviceSoundCoordinator.setBass`. Setting `notification_bass_button`, default on.
- **Backup and restore:** `BackupCodec.kt` (pure: build, parse and validate, merge), `UserPreferencesRepository.exportBackupData`/`applyBackupData`, `CustomEqProfileRepository.replaceAll`, and `SettingsViewModel` (preview, Replace/Merge, Undo).
  - Only keys in `BackupCodec.SETTINGS` are carried. **Add any new user setting there.**
  - Never carried: history, update state, crash reporting, the Last.fm key, EQ on/off, song detection, theme.

## 0.4.0 features (FEATURES_BATCH3_PLAN.md)

- **One media-volume reader:** `EqProcessingService.refreshMediaVolume`, with its receiver registered while any of volume-aware bass, loudness, the volume cap or quiet hours is on (also safe listening and per-device volume).
  - `volumeCapEnabled`/`volumeCapLevel` in the service are the **effective** limit (user limit tightened by quiet hours via `QuietHours.effectiveCap`). Set `userCapEnabled`/`userCapLevel` instead, then `applyEffectiveCap()`.
  - It clamps to the cap, then sets `EqState.mediaVolumeFraction`.
  - `EqState` derives `appliedBassBoost` and `appliedLoudness` from it.
  - **Never add a second volume receiver.**
- **Gain chain:** tone → correction → applied bass → `LoudnessCompensation.add` → protection, in **both** EQ paths. `AutoSnapshot.requiresSnap` includes loudness.
  - `LoudnessCompensation` (below 50%) and `VolumeBass` (above 60%) must never overlap. A test pins this.
- **Volume cap:** `VolumeCap` (pure) clamps the media volume through `AudioManager`, not the limiter. The limiter is Balanced-only and shared with Orbit.
- **Sleep timer:** `SleepTimer` (state and pure helpers), run by the service.
  - The fade lowers the media volume with `EqState.setVolumeFeaturesFrozen(true)`, so loudness can't rise as it fades.
  - It pauses through an audio-focus request, then restores the volume under the cap.
- **Test sounds:** `ToneGenerator` (pure, stereo) and `EqTestTonePlayer.play(TestTone)`. Left/right tests set `OrbitPrototype.holdForTest`.
- **Outside controls:** all go through service actions.
  - The widget (`EqifyWidget`, RemoteViews) uses `getForegroundService` PendingIntents.
  - Shortcuts (`ShortcutActivity`, `res/xml/shortcuts.xml`) start the service while briefly in the foreground.
  - `AutomationReceiver` (exported) only acts when `automation_enabled` is on, and only for `AutomationCommand`'s allowlist. It sends to the running service, or saves the setting for next start.
  - Bass is always routed through `DeviceSoundCoordinator.setBass`.
- **Widget refresh:** the service calls `EqifyWidget.refresh` on snapshot, bass and sleep changes, and when it stops.
- **Presets widget:** `PresetWidget` uses request codes 100–102 and 110 (`EqifyWidget` uses 10–12). It refreshes from `ExternalStatus.refresh` and from a favourites collector in the service.
- **Undo** lives in `EqScreenViewModel` and records only EQ-screen edits. A new EQ-screen action that changes the tone calls `rememberForUndo()` first.
- **Tune by ear** previews with `applyManualAdjustment` without touching `_bands`; it takes one undo snapshot at the start, and Cancel is `undo()`.
- **Tour:** `PermissionWalkthrough` in `MainActivity` (6 steps: 3 tour pages, then the permission steps). The `eqify_onboarding/permissions_explained` flag is unchanged. `Onboarding.show()` replays it from Settings → About.
- **Layout:** the activity handles rotation and resizing itself (`configChanges`), so it isn't recreated and the old portrait lock is gone.
  - A `NavigationRail` is used at 600 dp and wider.
  - Content is capped at 840 dp.
  - `EqScreen` goes side by side in short landscape windows.

## Package name

- Code lives in `com.liteplane.eqify`, matching the application ID. The Wear app is in `com.liteplane.eqify.wear`.
- **Two classes stay in `com.example.eqify` on purpose:** `MediaListenerService` and `EqQuickSettingsTileService`, both under `app/src/main/java/com/example/eqify/`.
  - Android ties notification access and an added quick-settings tile to the full class name.
  - Moving them would silently undo both for people on an earlier build.
  - Don't rename them, and don't rename other manifest components that have shipped.

## 0.5.0 features (FEATURES_BATCH4_PLAN.md)

- **Pure logic** lives in `Batch4Logic.kt`:
  - `LevelMatch`, `StereoBalance`, `PresetFavorites`, `ChangeLog` (in memory), `DeviceVolumes`
  - `SafeListening` (WHO H.870 dose estimate, 7-day buckets)
  - `ParametricEqImporter` (RBJ biquads, band = mean response over its log span)
  - `SpectrumBars`
- **Android side** lives in `Batch4Android.kt`: `ExternalStatus`, `SafeListeningAlerts`, `BassTileService`, `SleepTileService`.
- **Status hub:** call `ExternalStatus.refresh(context)`, never the widget, tiles or watch directly. It updates both widgets, both tiles and `WearBridge.publishStatus`.
- **Per-channel input gain:** `EqEngine` is the only writer and always writes balance + Orbit. `resetOrbitGains` returns to the balance.
- **Gain chain:** tone → correction → bass → loudness → level match (only while `EqState.levelMatchActive`) → protection, in both paths.
- **Media volume:** one receiver, registered when any of bass easing, loudness, cap, safe listening or device-volume memory is on.
  - Device volume isn't saved during a fade, a cap clamp, or the 2.5 s after a restore.
  - A restore goes through `VolumeCap.limit`.
- **Safe listening:** the service ticks once a second while music plays on a headphone-type output, and writes once a minute (`addListeningDose`). It alerts at each 100% step (`safe_listening_alerted`).
  - The dose is never backed up.
  - Android's own CSD has no app API.
- **Presets:**
  - "Dialogue" is a built-in, but not a genre (kept out of `correctionGenres`).
  - Backups rename presets that now have reserved names.
  - `favorite_presets` follows renames and deletes inside the repository.
- **Spectrum:** `SpectrumSource` is the only owner of the `Visualizer` (a mutex means never two). It tries the EQ's session (`EqEngine.sessionId`, read-only) first, then session 0, and logs which. Needs `RECORD_AUDIO`, asked only on the user's tap. The Home `MiniSpectrum` pill runs only while Home is resumed and the sheet is closed; the sheet draws the EQ curve from `EqState.activeBandGains` and never writes gains.
- **Wear:** the `:wear` module (`WearMainActivity`, `WearProtocol`).
  - The phone side is `WearBridge` and `WearCommandService`.
  - Commands act only while the EQ service runs.
  - Keep `applicationId` and signing identical across both modules.

## 0.6.0 features (FEATURES_BATCH14_PLAN.md)

- **Night mode:** `NightMode.kt` (pure) holds the setting and the compressor constants. `EqEngine.setNightMode` re-attaches the processor with an MBC stage; with night mode off the `DynamicsProcessing` configuration has no such stage. It only works with Balanced protection.
  - If the stage fails to build or enable, `EqEngine` marks it unsupported and attaches without it. Never let it cost the limiter.
  - It is not a gain layer: the gain chain is unchanged.
- **Hearing check:** `HearingCheck.kt` (pure curve), `HearingTonePlayer.kt` and `screens/HearingCheckSheet.kt`. While it runs, the EQ is bypassed and audio focus is held; both are restored in `onDispose`. Only the final curve is saved, as an ordinary custom correction.

## 0.7.0 features (FEATURES_BATCH15_PLAN.md)

- **Quick fixes:** `QuickFix.kt` (pure) and `QuickFixSheet` in `EqScreen.kt`. Fixes edit the tone like a slider does (`applyAsUnsaved`, shared with Tune by ear), one undo step each.
- **Correction strength:** `CorrectionStrength.kt` (pure). Path A scales the correction once, before `combineGains`. `EqState.currentHeadphoneCorrection` holds the scaled values: never scale it again. Use `EqState.fullHeadphoneCorrection` only for sharing.

## 0.7.1 (FEATURES_BATCH16_PLAN.md)

- **Song detection:** `MediaListenerService` accepts only player notifications (`MediaNotificationRules.isPlayer`). Never go back to checking the package alone: the same apps post alerts and offers.
- **Accessibility:** a switch row is one element: `toggleable` on the row and `onCheckedChange = null` on the `Switch` (or use `SwitchRow`).

## Release builds

See `RELEASING.md`. Release builds:
- use the app ID `com.liteplane.eqify` (the namespace stays `com.liteplane.eqify`)
- are signed from `EQIFY_KEYSTORE_*` Gradle properties
- block cleartext traffic (via the `usesCleartextTraffic` manifest placeholder)
- call the genre backend only when `EQIFY_BASE_URL` is https (`BuildConfig.GENRE_BACKEND_ENABLED`)
- are shrunk by R8 with `-dontobfuscate`

Gson-mapped models in `EqifyApi.kt` are kept in `proguard-rules.pro`; add a keep rule for any new reflection-mapped class. `androidx.fragment` is pinned because Play services pulls 1.0.0, which fails release lint. `PRIVACY.md` is the user-facing privacy policy; update it when data leaving the phone changes.

## Tests and diagnostics

- Android unit tests are in `app/src/test/`.
- Android instrumentation tests are in `app/src/androidTest/`.
- Backend tests are in `eqify-backend/test/` and run with Node's built-in test runner.
- Audio processing diagnostics use the `EqEngine` and `EqProcessingService` Logcat tags.
- Limiter diagnostics report whether it is available, attached, enabled, unsupported, or failed, plus the audio session ID.

Audio effects vary by Android version, manufacturer, playback app, and session routing. A successful build is not proof of correct audio behavior; session attachment and audible A/B testing on the target device remain important.

## Conventions and guardrails

- Inspect the branch, remote, working tree, and relevant files before changing code.
- Preserve existing behavior and implement only what the user requests; do not add unrelated PRD features.
- Treat existing uncommitted changes as user work unless their origin is known.
- Keep manual slider updates independent from slow network work.
- Preserve application-lifetime audio receiver and foreground-service behavior.
- Do not modify `EQify_PRD.docx`.
- Do not commit `.idea` state, `local.properties`, build outputs, `.env` files, secrets, `node_modules`, or the large AutoEQ dataset.
- Keep backend URLs and secrets configurable rather than embedding a developer's LAN address or credentials.
- Update this file when a structural invariant or major workflow changes; avoid filling it with transient task status.

## NoCorrection vs NotHeadphones

- DeviceChoice.NotHeadphones means the output is not headphones. Correction is suppressed, and safe listening and Orbit skip it.
- DeviceChoice.NoCorrection (stored as `off`) means these are headphones but apply no correction. It calls `selectNoCorrection()` and never sets `correctionSuppressed`, so safe listening and Orbit still count it.
- The suppression rule lives in `CorrectionRules.isSuppressed` (pure, tested). Keep both choices separate.

## 0.7.2 to 0.13.0

- A StateFlow drops a value equal to the last one. State that must refresh outside surfaces over time needs a field that changes, like `SleepTimer.State.Counting.left`.
- Tone previews (Tune by ear, Compare presets) go through `EqScreenViewModel.previewing`; add any new preview there, so the sliders and preset name don't follow it.
- Adding a built-in preset: `migrateLegacyCustomPresets` renames a user preset with the same name, and everything that points at it. Genres only for the Indian setting belong in `IndianGenres.NAMES`, which automatic detection skips while the setting is off.
- Settings search: rows built on `SettingRow` are found by themselves. Give any other kind of settings row `Modifier.findable(title)`. A key in `SettingsSearch.SYNONYMS` must be the exact row title.
- A new feature that changes the sound or volume gets an entry in `ActiveSound`.
- The selected headphone is blank until one is chosen. Never use a real model as a default.
- The sleep timer keeps audio focus until `isMusicActive` is false or `PAUSE_WAIT_MS` passes. Players can take seconds to stop.
- A feature users can see gets a `WhatsNew.ITEMS` entry with its versionCode, newest first.
- Simulator tests: `AndroidViewModel` keeps the first test's `Application` for the whole run. A test that needs app-level stores in a view model must run on its own.
- `CorrectionRules.ownerElsewhere` decides whether the selected correction belongs to another device. Remember that device's choice before dropping it.
- `SegmentedToggle` shrinks its text to fit, so keep labels short.
- Undo snapshots hold preset names, so a rename or delete must also update `undoStack`.
- `EqState.extraLayer` (loudness compensation plus overall tone) is the layer both EQ paths add after bass. A new always-on tone layer belongs there. Never put it in the slider values.
- `setConnectVolume` in the service is the one place that sets volume when an output connects.
- `AutoBackupRules.toDelete` is the only thing that picks files to delete in the user's folder. Keep its name pattern strict.
- Lint has no errors for phone or watch; run `lintDebug` before a release and keep it that way.
