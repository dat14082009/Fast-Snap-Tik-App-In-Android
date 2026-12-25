# Fast Snap Tik - architecture

An Android app (Kotlin, Jetpack Compose) that downloads TikTok and Douyin videos and photo posts without the
watermark. This document explains the folder structure and the logic flow. Everything under `app/src/main/java/com/stone/tiktoksave/`.

![Logic flow](architecture-flow.png)

The picture above is generated from [`architecture-flow.dot`](architecture-flow.dot)
(`dot -Tpng -Gdpi=110 docs/architecture-flow.dot -o docs/architecture-flow.png`, needs Graphviz). An SVG version is next to it.

## Folder map

```
CLAUDE.md                   Working notes for AI sessions: the whole project in one page (read first)
tiktoksave/
|- App.kt                    Application class + AppContainer (creates and shares the components below)
|- IntentKeys.kt             Intent extra keys shared by the UI and the download layer
|
|- extractor/                WHAT is in a link: turns a TikTok/Douyin link into a VideoInfo
|  |- Extractor.kt           The Extractor interface, VideoInfo/MediaFormat/ImageItem and ExtractorException
|  |- ErrorInfo.kt           ExtractorException as plain data (kind, site, detail) so the UI can translate it
|  |- LinkParser.kt          Finds the link inside share text, detects the platform, reads the video id
|  |- ExportOptions.kt       Turns a VideoInfo into choices (720p, 1080p, max, extract audio, photos, selections, live clips) + the background plan
|  |- RoutingExtractor.kt    Chooses TikTok or Douyin by domain, logs every extraction
|  |- FallbackExtractor.kt   Tries the main extractor first, then the backup one
|  |- tiktok/                TikTok only
|  |  |- TikTokWebViewExtractor.kt   Main path: hidden WebView (a real browser)
|  |  |- TikTokHttpExtractor.kt      Backup path: plain OkHttp request
|  |  |- TikTokPageParser.kt         Reads the JSON embedded in a TikTok page (shared by both paths)
|  |  \- TikTokSnapshot.kt           What the WebView hands back, and how it is judged
|  |- douyin/                Douyin only (independent of TikTok, so fixing one never breaks the other)
|  |  |- DouyinWebViewExtractor.kt   Hidden WebView: embedded data, <video> source, network sniffing
|  |  \- DouyinParsing.kt            Pure parsers/helpers for the Douyin data
|  \- web/                   Helpers shared by both platforms
|     |- HttpSupport.kt      Suspend OkHttp calls, in-memory cookie jar, user agents
|     \- WebViewSupport.kt   WebView setup (user agent, cookies)
|
|- i18n/                     Language support (no dependency on the rest of the app)
|  |- AppLanguage.kt        The two UI languages (Tiếng Việt, English) + LanguagePolicy (first-launch rule)
|  \- LocaleSupport.kt      Wraps a Context so its resources use the app language, not the system one
|
|- download/                 HOW a file is fetched and saved
|  |- DownloadScheduler.kt   Queues a download with WorkManager (url + option id) and exposes progress
|  |- DownloadWorker.kt      The foreground worker: extract again, decide, download, record, notify
|  |- MediaStoreSaver.kt     Saves to Download/TikTokSave (video, audio, live clips) or Pictures/TikTokSave (photos); also a cache download and a local-file save for audio extraction
|  |- AudioExtractor.kt      Copies the AAC track of a video into an .m4a file (MediaExtractor + MediaMuxer, no re-encoding)
|  |- AudioSupport.kt        Pure rules for it: which codecs can be copied, which track is the audio
|  |- DownloadError.kt       DownloadException with a machine-readable kind (English message for logs)
|  |- DownloadMessages.kt    Turns errors into text in the app language (used by the worker and the UI)
|  |- ImageFormats.kt        Detects image formats and decides whether to keep or convert to JPEG
|  \- Notifications.kt       Progress, done, failed, and "open the app" notifications
|
|- data/                     Stored state
|  |- Settings.kt            DataStore: theme, share mode, language, advanced effects, log switch, last seen version
|  |- ThemeChoice.kt         WHITE and BLACK (the removed Yellow-white key maps to WHITE)
|  |- ShareMode.kt           The three share modes + ShareFlow (pure decision logic)
|  |- History.kt             Room database of finished downloads
|  \- PosterCache.kt         Keeps poster images so History still works after the CDN link expires
|
|- log/                      AppLog (in-memory + file log, secrets removed), LogFile, Changelog parser
|
\- ui/                       Screens (Jetpack Compose)
   |- MainActivity.kt, ShareReceiverActivity.kt, VerifyActivity.kt   The three entry activities
   |- MainViewModel.kt       State of the Home screen: input, extraction, options, download progress
   |- AppNavigation.kt       Which screen is shown (Home, Settings and its sub-screens)
   |- Actions.kt             Open / share a downloaded file, plus duration and size formatting
   |- Texts.kt               Turns option ids, statuses, themes and log levels into text in the app language
   |- components/            Shared widgets (dialogs, headers) and LocalizedContent, which applies the language
   |- screens/               Home, Settings, Share prompt setting, Language, History, Log, Updates, Verify
   |- effects/               Advanced effects: BlobGeometry (pure numbers of the 4 colour blobs), LiquidBackground, GlassCard,
   |                         LoadingModel (pure numbers of the loading orbit, its light and dark looks, comet tails, intro and the gooey filter), LoadingOrbit (the animation in five layers), FallingModel (pure numbers of the falling wings / comet streaks) and FallingParticles (their drawing),
   |                         LocalAdvancedEffects (the setting), system-animation and status-bar helpers
   \- theme/                 Colours and the two themes (White, Black)
```

Dependency rules (checked automatically by `dev-tests/check_project.py`):

- `ui` may use everything below it; `download` uses `data`, `extractor` and `log` (never `ui`); `data` and `extractor` do not use `ui` or `download`.
- `i18n` imports nothing from the project, so any layer can use it.
- `extractor` (including `tiktok`, `douyin`, `web`) never imports `ui`, `download`, `data` or `i18n`; it only uses `log`.
- `extractor/tiktok` and `extractor/douyin` never import each other.
- `log` imports nothing from the project.
- `App.kt` is the composition root: it is the one place that wires the components together.

## The flow in words

1. **Entry.** The user either pastes a link in the app, or shares one from TikTok/Douyin.
   `ShareReceiverActivity` asks `ShareFlow.next(savedMode)` what to do:
   - never chosen -> ask once (Background or Open app) and save the answer as the default;
   - "Ask again" -> ask on every share, save nothing;
   - a saved default -> run it: *Open app* hands the link to `MainActivity` (pasted and processed at once),
     *Background* queues a download of the best video.
2. **Extraction.** `RoutingExtractor` finds the link in the text (`LinkParser`) and picks the platform by domain.
   - **TikTok:** `FallbackExtractor` runs `TikTokWebViewExtractor` first. Only if it is blocked, cannot read the page,
     or hits a verification does `TikTokHttpExtractor` run. If verification was needed, that error is kept so the
     UI can offer the Verify button.
   - **Douyin:** `DouyinWebViewExtractor` alone.
   - The result is a `VideoInfo`: video streams plus optional audio, or a list of photos. A photo can carry a short clip
     (`ImageItem.clipUrls`, an animated photo), and a photo post can also carry a video or music.
3. **Choices.** `ExportOptions.build` turns the `VideoInfo` into the options on screen.
4. **Failures.** Every problem is an `ExtractorException`. The Home screen shows an error card, plus a button when
   verification is needed (opens `VerifyActivity`, a visible WebView whose cookies the hidden extractor then reuses)
   or when the page could not be read (opens the page so the user can see what the site shows).
5. **Download.** `DownloadScheduler` queues a `DownloadWorker` (a foreground service) with the link and an option id.
   The worker extracts **again** so the CDN link is fresh, then:
   - for a background share on a photo post, `ExportOptions.backgroundPlan` decides: a post that has its own
     video downloads that video; otherwise one photo is downloaded automatically; several photos produce a notification that opens the app with the link already processed;
   - audio is not downloaded as a file: the cheapest video stream goes to the cache, `AudioExtractor` copies its AAC track
     to `.m4a`, and the cache files are deleted (the music URL is the fallback);
   - a photo selection (`images_1_3`) or a live clip (`clip_N`) is handled like any other option id;
   - otherwise `MediaStoreSaver` saves the file, the poster is cached, the result is stored in History and a
     notification says done or failed.

## Languages

The UI has exactly two languages: Vietnamese (the default, `res/values/strings.xml`) and English
(`res/values-en/strings.xml`). Backend code (extraction, download, log) is written in English and never contains
user-visible sentences: it throws `ExtractorException` / `DownloadException` with an English message for the log and a
machine-readable kind, and `DownloadMessages` / `ui/Texts.kt` turn the kind into text in the chosen language.

- First launch: `LanguagePolicy.resolve` follows the system language when it is Vietnamese, otherwise English, and the
  result is saved. After that the stored choice always wins.
- Switching in Settings > Language applies at once, without a restart: `LocalizedContent` (used by `ThemedContent`, which
  every activity uses) gives the whole UI a Context whose resources use that language. Notifications and toasts use
  `AppContainer.localizedContext()`, and notification channels are renamed when the language changes.
- The update history exists in both languages: `assets/changelog.md` and `assets/changelog.en.md`.
- Tests keep the two string files and the two changelogs in step (same names, same placeholders, nothing left untranslated).

## Where to look when something breaks

| Symptom | Look at |
|---|---|
| A link in share text is not recognised, or has extra characters | `extractor/LinkParser.kt` (`cleanUrl`) |
| TikTok stopped working (page structure changed) | `extractor/tiktok/TikTokPageParser.kt`, then `TikTokWebViewExtractor.kt` |
| Douyin stopped working | `extractor/douyin/DouyinParsing.kt`, then `DouyinWebViewExtractor.kt` |
| Wrong quality options, or a missing 720p/1080p | `extractor/ExportOptions.kt` |
| Download fails or the file is empty | `download/MediaStoreSaver.kt`, `download/DownloadWorker.kt` |
| Share menu behaves unexpectedly | `data/ShareMode.kt` (`ShareFlow`), `ui/ShareReceiverActivity.kt` |
| A setting is not remembered | `data/Settings.kt` |
| Anything else that needs context | the in-app Log screen (Settings > Log) |

## Tests and checks

| Command | What it does |
|---|---|
| `./gradlew test` | Runs the JUnit tests in `app/src/test/java` (also run by CI). |
| `bash dev-tests/run.sh` | The same JUnit tests with only `kotlinc` and JUnit jars (no Android SDK needed). |
| `bash dev-tests/typecheck.sh` | Type-checks the extractor sources with the real Kotlin compiler against Android stubs. |
| `bash dev-tests/syntax.sh` | Parses every Kotlin file and fails on syntax errors. |
| `python3 dev-tests/strings_tool.py` (import `add`) | Adds a string to BOTH `values/strings.xml` and `values-en/strings.xml` at once, with correct escaping. |
| `python3 dev-tests/check_project.py <previous build.gradle.kts>` | Checks imports (including missing ones), Manifest, XML, version bump and build setup. |
