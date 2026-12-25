# CLAUDE.md - working notes for Fast Snap Tik

Read this first in every session. It is a summary of the whole project; read the code only where a task needs it.
Keep it accurate: when a change alters structure, versions, rules or open items, update this file in the same change.

## What the app is

Fast Snap Tik (package `com.stone.tiktoksave`, owner: Stone) downloads TikTok and Douyin videos and photo posts
without the watermark, for personal use. Kotlin + Jetpack Compose, minSdk 29, target/compile SDK 35.
Current version: **2.0.0 (versionCode 19)**. The root `README.md` and `README-vn.md` are the public GitHub pages. Every app change bumps versionCode by 1 and versionName
(X.Y.Z: X = major, goes up when Y passes 9 and Y returns to 0; Y = new feature, Z returns to 0; Z = fixes and small additions), and adds an entry to BOTH `app/src/main/assets/changelog.md` (Vietnamese)
and `changelog.en.md` (English), with the same versions and the same number of items.

## Working rules (from Stone)

0. Session start: read this file (CLAUDE.md) before any tool call, plan or code change. Session end: before the final
   reply, update this file for anything that changed (structure, versions, rules, decisions, open items) and add a line
   to the Session log. If nothing changed, still add the Session log line. Never end a session without this update.
1. Spec first. No code until Stone says "bắt đầu" (start). Clarify ambiguous terms before building.
2. While a task is in progress: work and talk in English (code, comments, logs, backend text, notes).
   When the task is finished, report to Stone in Vietnamese. Stone writes Vietnamese; match his language in chat.
3. Concise, professional, no emoji.
4. UI text is Vietnamese or English through `strings.xml` (default Vietnamese). Backend text is English only.
5. Small, scoped edits to existing code; state the file and what changes. Avoid regressions in shared themes.
6. Self-check after every change, and loop until clean: JUnit, syntax, type-check, project check (see Commands).
7. Save a work-in-progress zip to outputs after each module, because the sandbox can reset mid-task.
8. The zip is named after the version: `IdeaByStone-<versionName>.zip` (for example `IdeaByStone-1.5.1.zip`).
   Never deliver a zip named only `IdeaByStone.zip`. Work-in-progress zips use the suffix `-wip` and are removed before delivery.
9. Watermark: every app Kotlin source file (main and test) ends with a comment block
   `// Owner: Stone` / `// Author: Claude (Anthropic)`, framed by dashed lines. It is a comment only and must never change
   logic. `WatermarkTest` fails the build if a file lacks it. Add it to every new Kotlin file (the owner's rule, 2026-11).
10. Major update: when a release adds a feature or changes something the user can see (a new setting, a new flow, a new
   format or platform support), update `README.md` (English) and `README-vn.md` (Vietnamese) in the same change. The two
   must keep the same sections and the same facts. Both are published on GitHub. Bug fixes alone do not need it.

## Build environment (Stone's machine)

- Windows, Android Studio. Build with **JDK 21** (`C:/Users/admin/.jdks/jbr-21.0.11`). Gradle needs JDK 17+;
  a Java 8 first on PATH breaks it, so JAVA_HOME must point to a 17+ JDK.
- Android SDK lives on a path with Vietnamese characters; it is reached through the ASCII junction `C:\AndroidSDK`
  set in the (per-machine, not committed) `local.properties`.
- Machine has little free RAM: `gradle.properties` uses `-Xmx1280m`, Serial GC, 2 workers, Kotlin daemon 768 MB.
- Extract every new zip into an EMPTY folder. Overwriting an old folder leaves moved files behind and causes
  "Redeclaration" errors (happened in 1.4.0).

## Tech stack (exact)

| Part | Version |
|---|---|
| Android Gradle Plugin | 9.2.1 (Kotlin is built in; `org.jetbrains.kotlin.android` must NOT be applied) |
| Gradle wrapper | 9.4.1 |
| Kotlin, Compose compiler plugin, KSP | 2.3.10 |
| Compose BOM | 2026.04.01 |
| Room | 2.6.1 (with `ksp { arg("room.generateKotlin", "true") }` - required under KSP 2) |
| WorkManager | 2.9.1 |
| DataStore preferences | 1.1.1 |
| OkHttp | 4.12.0 |
| Coil (compose) | 2.7.0 |
| activity-compose | 1.9.3, lifecycle 2.8.7 |
| JDK for Gradle | 17+ (build runs on 21) |

Not upgraded on purpose: Room, WorkManager, DataStore, lifecycle, OkHttp (5.x is a major with API changes), Coil
(3.x changes package names: coil.compose -> coil3.compose). Do these as separate, tested tasks. The sandbox cannot
reach Google Maven or services.gradle.org, so versions cannot be verified there; verify on the real machine.

## Layout (`app/src/main/java/com/stone/tiktoksave`)

- `App.kt` - Application + `AppContainer` (the single place that creates shared components; composition root).
- `IntentKeys.kt` - intent extra keys shared by UI and download layer.
- `extractor/` - WHAT is in a link. Core: `Extractor.kt` (interface, VideoInfo/MediaFormat/ImageItem, ExtractorException),
  `ErrorInfo.kt` (exception as data: kind/site/detail), `LinkParser.kt` (finds link in share text, platform by exact domain,
  cuts glued codes like ":6pm"), `RoutingExtractor.kt` (TikTok or Douyin by domain), `FallbackExtractor.kt` (primary then
  secondary), `ExportOptions.kt` (720p/1080p/max/extract-audio, photo options, selection ids `images_1_3`, live clip ids
  `clip_N`, `backgroundPlan`). `ImageItem.clipUrls` = the short video of an animated (live) photo (Douyin only).
  - `tiktok/`: `TikTokWebViewExtractor` (main, hidden WebView), `TikTokHttpExtractor` (OkHttp backup),
    `TikTokPageParser` (reads embedded JSON), `TikTokSnapshot` (what the WebView returns and how it is judged).
  - `douyin/`: `DouyinWebViewExtractor` (hidden WebView: RENDER_DATA / _ROUTER_DATA, <video>, network sniffing),
    `DouyinParsing` (pure parsers).
  - `web/`: `HttpSupport` (suspend OkHttp, cookie jar, user agents), `WebViewSupport` (WebView setup).
- `download/` - HOW a file is saved. `DownloadScheduler` (WorkManager enqueue), `DownloadWorker` (foreground worker:
  extracts AGAIN for a fresh CDN link, decides, downloads, records, notifies), `MediaStoreSaver` (MediaStore:
  Download/TikTokSave for video, audio and live clips; Pictures/TikTokSave for photos; also `downloadToCache` and
  `saveLocalFile`), `AudioExtractor` (copies the AAC track to .m4a with MediaExtractor+MediaMuxer, no re-encoding),
  `AudioSupport` (pure rules), `ImageFormats`, `Notifications`,
  `DownloadError` (`DownloadException` with a kind), `DownloadMessages` (kind -> localized text).
- `data/` - `Settings.kt` (DataStore: theme, share mode, language, advanced effects, log switch, last seen version),
  `ThemeChoice.kt` (WHITE, BLACK; stored "yellow_white" maps to WHITE), `ShareMode.kt`
  (A = open app, B = background, ASK = ask each time; `ShareFlow` decides), `History.kt` (Room), `PosterCache.kt`.
- `i18n/` - `AppLanguage` (VI, EN) + `LanguagePolicy` (first launch: system Vietnamese -> VI, else EN; stored choice wins),
  `LocaleSupport` (ContextWrapper with localized resources).
- `log/` - `AppLog` (in-memory + file, redacts cookies/query strings), `LogFile` (app-log.jsonl, ~1000 lines),
  `Changelog` (parser for changelog assets).
- `ui/` - `MainActivity` (mode A entry), `ShareReceiverActivity` (Share menu target, transparent), `VerifyActivity`
  (visible WebView for verification, shares cookies), `MainViewModel` (Home state), `AppNavigation` (screen switch),
  `Actions` (open/share file, formatters), `Texts` (option/status/theme/level -> text), `components/` (dialogs,
  `LocalizedContent`), `screens/` (Home, Settings, ShareSettings, Language, History, Log, Updates, Verify), `theme/`
  (White and Black only), `effects/` (`BlobGeometry` pure spec numbers, `LiquidBackground`, `GlassCard`, `LoadingModel` pure numbers of the
  loading orbit, `LoadingOrbit`, `LocalAdvancedEffects`).

Resources: `res/values/strings.xml` (Vietnamese, default) and `res/values-en/strings.xml` (English). Same names,
same `%1$s`/`%1$d` placeholders, nothing left untranslated. Add strings with `dev-tests/strings_tool.py` (writes both).

## Main flows

- **Share (mode A/B/ASK):** `ShareReceiverActivity` -> `ShareFlow.next(saved)`: never chosen -> ask once and save;
  "Ask again" -> ask every time, save nothing; saved A -> open MainActivity with the link; saved B -> enqueue download.
  Long-press on the gear on Home changes the mode.
- **Paste/extract:** `MainViewModel.extract()` -> `RoutingExtractor` -> platform extractor -> `VideoInfo` ->
  `ExportOptions.build` -> options on Home.
- **Download:** `DownloadScheduler.enqueue(url, optionId)` -> `DownloadWorker` (re-extracts) -> `MediaStoreSaver` ->
  History + poster cache -> notification. Background share on a photo post: 1 photo -> download; several -> notification
  that opens the app with the link (`IntentKeys.SHARED_URL`). Android blocks apps from opening themselves from background.
- **Audio / live photo / selection:** Audio option = download the cheapest video to cache, copy its AAC track to .m4a, delete
  temp files; fallback to the separate music URL. A live clip is an MP4 option `clip_N`. A photo selection is the dynamic
  id `images_1_3` (in-app only). A photo post that also has a video/music shows extra options; background mode downloads
  that video.
- **Failures:** `ExtractorException` -> `ErrorInfo` -> `Texts`/`DownloadMessages` -> message in app language.
  Verification needed -> button opens VerifyActivity. Page unreadable -> button "open the page to see".
- **Effects:** the "Advanced effects" switch (Settings, last row, default on) is provided to the whole UI through
  `LocalAdvancedEffects`. On: About screen = liquid mesh background (4 blobs, Screen blend, fade-out built into the
  gradient instead of the CSS 84px blur) + glass card (fill 40% for text contrast). Off: plain About. System animation
  scale 0 freezes the background. Design source: Setting_Theme.md (About), loading and light/dark specs for later phases.
- **Loading animation (1.7.0):** with Advanced effects on, a running download shows `LoadingOrbit` (core + 5 balls on two
  counter-rotating rings, one ball per real stage: Preparing, Fetching, Downloading, Processing, Done) instead of the bar,
  real download percent in the core; on completion the balls converge for ~2s. Simplified from the spec: no comet tails,
  neon glow, gooey merge or pill morph decorations (level 1). Spec has 6 steps; the app has 5 real stages.
  Two looks (1.8.0), picked by theme brightness (`LoadingModel.lookFor`): LIGHT (White theme: grey `#94A3B8` core and
  idle balls, soft shadows, core turns gold `#EAB308` when done) and DARK (Black theme: white core with halo, `#E2E8F0`
  idle balls, neon glow in each ball's colour). Halos are stacked fading rounded rects (no blur). Not done: the decorative
  rain (51 golden wings / 30 comet streaks) of the specs.
  1.9.0 (option A): `LoadingOrbit` is four layers: comet tails (`LoadingModel.tail`, length = speed x 22.5, max 188),
  halos, the shapes with the gooey RenderEffect (blur 10.5dp + alpha 26a-11, API 31+ only, 420dp layer), and the text.
  Balls split off the core one after another at the start (`introProgress`, not on the finished screen). Everything
  here is unverified on a device.
  2.0.0 (was named 1.10.0; option B): the bottom layer draws falling decorations (`FallingModel` numbers, `FallingParticles` drawing):
  51 golden wings (White theme) / 30 comet streaks (Black theme), -30 degrees, only while downloading, a field as wide
  as the screen (640dp high); off when system animations are off.
- **Language:** Settings > Language switches at once: `LocalizedContent` (used by `ThemedContent`, which every activity
  uses) gives a localized Context; notification channels are renamed when language changes.

## Invariants (checked by tests/scripts; keep them)

- Dependency direction: `ui` -> `download`/`data`/`extractor`/`i18n`; `download` never imports `ui`; `extractor` only uses
  `log`; `extractor/tiktok` and `extractor/douyin` never import each other; `i18n` and `log` import nothing from the project.
- Backend strings are English. No Vietnamese in extractor/download/log messages (a unit test enforces it for exceptions).
- Every `R.string.x` used exists in both files; every defined string is used; placeholders match; no raw apostrophes.
- Changelog files have identical versions and item counts; the newest entry equals build.gradle.kts version.
- A suspend DAO function must return a value (Int/Long/...), never Unit: Room + KSP 2 crashes with "unexpected jvm signature V"
  (`DaoSignatureTest` enforces it). Room with KSP needs `room.generateKotlin`; a type may not be declared in two files of the same package.

## Commands (run from project root)

| Command | Purpose |
|---|---|
| `./gradlew test` (or Android Studio) | Unit tests, same as CI (`testDebugUnitTest`). Needs Android SDK. |
| `bash dev-tests/run.sh` | The same 131 JUnit tests with only kotlinc + JUnit jars (sandbox/no SDK). |
| `bash dev-tests/syntax.sh` | Parses all Kotlin main and test sources. |
| `bash dev-tests/typecheck.sh` | Type-checks the extractor tree; errors must match `typecheck-expected.txt` (Android stub limits only). |
| `python3 dev-tests/check_project.py <previous build.gradle.kts>` | Imports, missing imports, architecture rules, manifest, XML, version bump, build setup, duplicate declarations. |
| `python3 dev-tests/strings_tool.py` (import `add`) | Adds a string to both language files. |

Sandbox helper dependencies (Linux only): kotlinc 2.0.21, junit4 + hamcrest, android-23 stub, android-json, coroutines 1.0.1.

## Session log

Newest first. One line per session: date, what changed, what is still open.

- 2026-11-24 (clarified): question 4 = delete the Yellow-white theme. "Giao diện cũ" = "Không hiệu ứng" (same thing).
  Effect setting structure still open (switch vs menu); asked Stone.
- 2026-11-24 (decisions): approach B (Compose port); progress by real stages, 5 rings; "Gỡ dấu chìm" and "Xuất" merged into
  real stages; remove results screen; remove Yellow-white theme; effects switch + menu (Nâng cao / Giao diện cũ / Không hiệu ứng)
  and a reduce-motion option. Spec only; waiting for "bắt đầu" and confirmation of two points.
- 2026-11-28 (decision): fix A (deleteById returns Int) goes into 1.6.1 after Stone says "bắt đầu". Option C (upgrade Room)
  is deferred to version 1.7.0. Loading animation (phase 2) explained; not started.
- 2026-12-03 (named 1.10.0 then, now 2.0.0, code 18/19; option B): falling wings / comet streaks. The sandbox reset in the middle and the first
  version of option B was lost and rewritten (rule 7: save a WIP zip right after writing a module, not only at the end).
  Open: device check of all effects, performance, the loading-not-showing bug (Stone wants it after all phases - all
  animation phases are now done, so it is next), Room upgrade.
- 2026-12-02 (1.9.0, code 17, option A): comet tails, gooey merge (Android 12+) and the core-split intro. Stone asked to
  postpone the loading-not-showing bug (step 3 of the switch test) until all phases are done. Not done: option B (falling
  wings / comet rain), Room upgrade. Open: real-device check of all effects, performance of the blur layer.
- 2026-12-01 (1.8.0, code 16, phase 3 of 3): light and dark looks of the loading animation from the two specs (colours,
  halo, gold core, neon). Sandbox was reset again and restored from the 1.7.0 zip. Open: look and performance on a real
  phone; the decorative rain is not done; Room upgrade still deferred.
- 2026-11-28 (1.7.0, code 15, phase 2 of 3): loading animation level 1 (see Main flows). Phase 3 still to do: light/dark
  variants of the loading screen from the specs; level 2/3 extras (comet tails, neon, gooey, decorative rain) only if Stone
  asks. Room upgrade still deferred. Open: look and performance on a real phone.
- 2026-11-28 (1.6.1, code 14): fix for the reported build error: HistoryDao.deleteById returns Int; DaoSignatureTest added;
  both READMEs got the new build-error row. Room upgrade stays deferred (to 1.7.0 only if Stone asks).
- 2026-11-28 (next phase asked): Stone said "tiếp tục giai đoạn tiếp theo" without "bắt đầu". Open before coding: animation level
  (1 rings+real progress, 2 +comet tail/neon, 3 +pill morph/decor) not answered. Default proposed: 1.6.1 fix first, then level 1.
- 2026-11-28 (docs): README.md and README-vn.md added to the repository, updated to the 1.6.0 facts (2 themes, 8 settings
  items, Kotlin 2.3.10, AGP 9.2.1, Gradle 9.4.1, changelog location, photo and audio behaviour). Rule 10 added: major
  updates must change both READMEs. No version change (documentation only).
- 2026-11-28: build error reported on 1.6.0: Room 2.6.1 + KSP 2.3.10 fails with "unexpected jvm signature V" on the only
  Unit-returning suspend @Query, HistoryDao.deleteById (a known KSP2 bug with suspend functions returning Unit). Analysis only,
  no code changed. Proposed 1.6.1: deleteById returns Int + a test that forbids Unit-returning suspend DAO methods. Waiting for
  "bắt đầu". Later, separately: upgrade Room (2.8.5 is the stable version listed by Google; compatibility with KSP 2.3.10 unverified).
- 2026-11-24 (1.6.0, code 13, phase 1 of 3): effects switch, About screen with liquid background and glass card, Yellow-white
  removed (migrated to White), 88 tests. Not done yet: phase 2 (loading screen with 5 rings on the real download stages,
  hidden when effects are off) and phase 3 (Light/Dark variants from the specs). Open: look and performance on a real
  phone (only a Python preview was checked); Stone's note "ghi chú ở dưới" never arrived.
- 2026-11-24: analysis only. Stone uploaded loading, light/dark and About-screen animation specs. Feasibility and options
  written, no code changed. Open: Stone's decisions (approach, theme mapping, real vs timed progress, reduce-motion).
- 2026-11-23 (freeze): logic and code locked at 1.5.1 (code 12). No further changes. Open items, unchanged: first Gradle
  build on the owner's machine; device checks of live photo, audio extraction, photo selection; Compose screens not compiled.
- 2026-11-23: watermark rule (rule 9) added and applied to 63 Kotlin files. Verified comment-only: stripping the block
  gives back the original code byte for byte. Version 1.5.1 (code 12). 75 tests. Watermark added to new file
  WatermarkTest.kt too (64 app Kotlin files in total).
- 2026-11-22: rule 8 added (zip named after the version). Delivered zip renamed to IdeaByStone-1.5.0.zip. No code change.
- 2026-11-21 (1.5.0, code 11): live photo detection and clip download (Douyin), photo selection in the app, automatic
  .m4a audio extraction replacing the Audio option, extra video/audio options for photo posts, background plan prefers an
  existing video. 74 tests. Added `org.json` as a test dependency. Open: verify on device (live photo shape, audio copy);
  Compose changes in HomeScreen PhotoSection not compiled by Gradle yet.
- 2026-11-21 (spec): Stone asked for live photos, photo selection and audio extraction; decisions: m4a, MP4 clips, in-app
  selection only, no sample links available.
- 2026-11-21: CLAUDE.md created. Added rule 0 (read at start, update at end). Version unchanged (1.4.1, code 10).
  Open: first real Gradle build of 1.4.0 and 1.4.1 on Stone's machine; Compose screens not compiled yet.

## Known limits and open items

- Nothing has been compiled by Gradle in the sandbox; Stone builds in Android Studio. Report build errors back with the log.
- Compose screens (Home, Settings, History, Log, Updates, Verify, Language, ShareSettings) were checked by reading and
  by the project checks only, not by the Compose compiler. Most likely place for a compile error.
- Not verified on a real device: TikTok/Douyin page structures change often; the extractors are the most fragile part.
  Specifically unverified (1.5.0): the Douyin live photo JSON shape (`images[].video`), `AudioExtractor` on a real MP4,
  and whether TikTok photo posts expose a slideshow video. The log line "photo post with N photos, M animated" helps.
- Chinese share text is handled by taking the first ASCII URL; Douyin share text was tested with the real sample.
- Old log lines stay in Vietnamese; new ones are English.
- Possible future work, each as its own task: upgrade Room/WorkManager/DataStore/lifecycle; OkHttp 5; Coil 3;
  a release APK workflow (needs a separate signing key; the current build uses the debug key).
- Google Play: not planned. Personal distribution only. TikTok/Douyin terms and copyright apply to users.

## Decisions to keep

- Share prompt setting is "Share link prompt" in Settings (modes: Ask again / Background download / Open the app).
  "Ask again" never saves a choice. First share asks once and saves.
- Photo posts in background mode: a post with its own video downloads the video; otherwise one photo downloads; several
  photos open the app (no blind bulk download).
- Audio is always extracted as .m4a (AAC copy); no MP3 (needs an encoder). Live clips are saved as MP4, not GIF.
- Live clips go to Download/TikTokSave (not Movies) to reuse the existing saver path.
- Douyin and TikTok paths are independent so fixing one never breaks the other.
- Build keeps the debug signing key so Stone can install over the old build on his own phone (same key required).
- `dev-tests/` and `docs/ARCHITECTURE.md` exist so tests and the design survive a sandbox reset.
