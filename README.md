<div align="right">
  🌐 <strong>English</strong> | <a href="README-vn.md">Tiếng Việt</a>
</div>
<h1>Fast Snap Tik ✨</h1>

📱 An Android application for downloading TikTok and Douyin videos and photo posts without watermarks. Intended for personal use only. **Owner:** Stone.

## ⚙️ How It Works

The app does not process video frames to remove watermarks. It opens the post's page, reads the data embedded in the page, takes the original watermark-free CDN address, and downloads it directly to your device.

1. **🔗 Link parsing:** accepts TikTok links (`vt.tiktok.com`, `vm.tiktok.com`, `tiktok.com`) and Douyin links (`v.douyin.com`, `www.douyin.com`, `iesdouyin.com`). It finds the link inside shared text, including Chinese text, drops tracking parameters and glued codes, follows redirects and reads the video ID. `RoutingExtractor` picks the platform by domain.
2. **🕵️ Data extraction:** for TikTok, a **hidden WebView** (a real browser, less likely to be blocked) is tried first, and **OkHttp** is the fallback. Douyin uses the hidden WebView alone. The app reads the title, author, poster, duration, video streams and audio.
3. **📥 Downloading:** `DownloadWorker` runs as a foreground service with a progress notification. Videos and audio go to `Download/TikTokSave`, photos to `Pictures/TikTokSave`, both through MediaStore, so no broad storage permission is needed.

## 🏗️ Architecture & Structure

| Package | Role |
| ----- | ----- |
| 📦 `extractor` | `Extractor` interface; `RoutingExtractor` (TikTok or Douyin by domain); `LinkParser`; `ExportOptions` (quality, audio, photo and live-photo options). `extractor/tiktok`: `TikTokWebViewExtractor` (main), `TikTokHttpExtractor` (OkHttp fallback), `TikTokPageParser`. `extractor/douyin`: `DouyinWebViewExtractor` and `DouyinParsing`. `extractor/web`: shared HTTP and WebView helpers. |
| ⬇️ `download` | WorkManager worker, MediaStore saving, photo format handling, audio extraction (`AudioExtractor`), notifications with a Cancel action. |
| 💾 `data` | DataStore (theme, share mode, language, effects switch, log switch), Room (History), poster cache. |
| 🌐 `i18n` | Vietnamese (default) and English. The language follows the system on first launch and can be changed in Settings. |
| 🎨 `ui` | Jetpack Compose + Material 3, two themes (White, Black) sharing one colour table (`ui/theme/Tokens.kt`). Background effects in `ui/effects`. |
| 📝 `log` | In-app log (secrets removed), crash logging, update history. |

**📊 Specifications:** min API 29 (Android 10), target and compile API 35, Kotlin 2.3.10, Android Gradle Plugin 9.2.1, Gradle 9.4.1, Jetpack Compose (BOM 2026.04.01). The build needs JDK 17 or newer.

## 🚀 Usage

* 📤 Share a video or photo post from TikTok or Douyin and select this app.
* 🛠️ The first share asks how to handle the link. You can change it later in **Settings > Share link prompt**, or by long-pressing the gear icon on the main screen:
  * **Open the app** (mode A): opens the app and pastes the link.
  * **Background download** (mode B): downloads the best MP4 with progress notifications.
  * **Ask again**: asks every time and remembers nothing.
* 🎛️ **Settings** contains: About, Theme, History, Log, Update overview, Share link prompt, Language, and the **Advanced effects** switch.
* 🎵 **Extract audio (M4A)** copies the audio track of the video into an `.m4a` file without re-encoding. It is available for every video.
* 🖼️ **Photo posts** show a checkbox for each photo, Select all, Clear selection, and **Download selected**.
* 🎞️ **Animated (live) photos** (Douyin): photos that come with a short clip get a **Download live photo** button that saves the clip as MP4.

## 📥 Installation

1. Go to the [Releases](../../releases) page of this repository.
2. Download the latest `.apk` file from the newest release.
3. Install it as usual. Each new build must be signed with the same key to install over an older one.

To build it yourself, open the project in Android Studio with JDK 17 or newer. See the troubleshooting table below.

## ⚠️ Troubleshooting Extraction Errors

* 🛡️ **"TikTok requires verification"**: tap **Verify with TikTok**, solve the captcha or verification on the page, wait for the video to appear, then tap **Done**. The app retries automatically and keeps the cookies for later requests.
* ❌ **"Failed to read data from TikTok"**: tap **Open the TikTok page to see** to view what TikTok is showing (captcha, login prompt, unavailable video...). The error lists the data key names found on the page, for diagnosis. Mobile pages use `webapp.reflow.video.detail` and desktop pages use `webapp.video-detail`; both are supported.
* 📋 **Errors with bracketed details** (for example `[WebView: ...; OkHttp: HTTP 403]`): copy the whole text when asking for help.
* 🔄 **If it still fails**: TikTok or Douyin may have changed their page structure. The parsing logic is in `extractor/tiktok/TikTokPageParser.kt` (TikTok) and `extractor/douyin/DouyinParsing.kt` (Douyin). The download code and the UI are not affected. The extractor can be replaced in `AppContainer`.

## 🛠️ Common build errors

| Message | Cause and fix |
|---|---|
| `Gradle requires JVM 17 or later to run` | Gradle is running on an old Java (often Java 8 first on Windows `PATH`). Point `JAVA_HOME` to JDK 17 or 21 (the JDK bundled with Android Studio is enough) and choose it under Settings, Build Tools, Gradle, Gradle JDK. Check with `java -version`. |
| `Unable to find package java.lang in platform classes` | The Android SDK path has accented or non-ASCII characters, so `javac` reads a broken path. Put the SDK in an ASCII path, or create a junction: `mklink /J C:\AndroidSDK "original path"`, then set `sdk.dir=C\:\\AndroidSDK` in `local.properties` (this file is per machine and not in the repository). |
| `name clash: ... have the same erasure` (Room) | Room generates Java code by default, which clashes with KSP 2 for `suspend` functions. The project enables `room.generateKotlin` in `app/build.gradle.kts`; if the error comes back, check that the `ksp { }` block is still there. |
| `unexpected jvm signature V` (Room, KSP 2) | A DAO `suspend` function that returns nothing crashes the Room compiler under KSP 2. Make it return a value, for example `suspend fun deleteById(id: Long): Int` (rows deleted). A unit test (`DaoSignatureTest`) now fails if one is added. |
| `Redeclaration` or `Conflicting declarations` after an update | A new version was extracted over an old folder, leaving moved files behind. Delete the old project folder (keep `local.properties` if needed) and extract the new version into an empty folder. |
| Out of memory on a low-RAM machine | `gradle.properties` already sets `-Xmx1280m`, Serial GC and at most 2 workers. Close other applications while building. |

## 📸 Photo posts and animated photos

* 🖼️ A photo post shows **Download all**, a checkbox for each photo, and an individual **Download** button for each photo.
* 🎞️ Animated photos get an extra **Download live photo** button. The live-photo structure of Douyin is not verified against real posts yet; if an animated photo is not recognized, the log line of the post says how many animated photos and whether a video was found.
* 💾 Images keep their original format when Android can read it (JPEG, PNG, WebP, GIF, BMP; HEIC from Android 9; AVIF from Android 12). Other formats are converted to JPEG.
* 🚫 Watermarked image addresses (`owner_watermark_image`, `download_url_list` and similar) are never used.
* 📦 **Background mode:** if the post has its own video, that video is downloaded. A single photo is downloaded automatically. For several photos, a notification asks you to open the app and choose, so nothing is downloaded without your choice.
* 📝 History keeps one entry per download: "N photos" when downloading all, or the photo count for a selection.

## 🎨 Themes and effects

* 🌗 Two themes: **White** and **Black**. Without a choice, the app follows the system. The former Yellow-white theme was removed; anyone who used it is moved to White.
* ✨ **Advanced effects** (on by default): the About screen gets an animated background of four soft colour blobs and a frosted glass card. Off gives the plain About screen.
* ⏳ **Loading animation** (with Advanced effects on; light look on the White theme, dark look on the Black theme): while a download runs, a white core is surrounded by 5 coloured balls on two counter-rotating rings. Each ball is a real stage (Preparing, Fetching, Downloading, Processing, Done): finished stages are coloured, the current one turns into a label, and the real download percent shows in the core. When the download is done, the balls spiral into the core. The light look has a grey core that turns gold when done and soft shadows; the dark look has a white glowing core and a neon glow in each ball's colour. With effects off, the plain progress bar is shown.
* ☄️ Each finished step leaves a **comet tail** behind its ball (longer when faster). The balls split off the core one after another at the start, and the core and balls **merge like liquid** when they split or spiral back in. The liquid merge needs **Android 12 or newer**; on Android 10 and 11 the balls stay separate.
* 🪶 While a download runs, **golden wings** (White theme, 51 of them) or **comet streaks** (Black theme, 30) fall diagonally across the screen behind the balls and fade away when it is done.
* 🔋 If Android's animations are turned off, the background and the balls stay still, and nothing falls.

## 🛑 Disclaimer

Downloading videos may violate TikTok's and Douyin's terms of service and copyright law. Please respect the intellectual property of content creators.

## 📌 Douyin notes

* 👻 Uses a hidden WebView, without any client-side signing algorithm.
* 🔗 The watermark-free stream is `play_addr`. `download_addr` (with watermark) is never used, and `/playwm/` addresses are rewritten to `/play/`.
* 🧩 Douyin's data structure changes often. If an error happens, the log lists the detected data sources and key names. The **Open the Douyin page to see** button shows what Douyin is serving.
* 🛡️ If Douyin asks for verification, the **Verify with Douyin** button opens an in-app browser to complete it once.

## 📜 Logs and history

* 📋 **Settings > Log** keeps the last 1000 lines (extraction and download steps, errors, crashes). Cookies and tracking parameters are removed before saving. You can filter by level, share, clear, or turn logging off.
* 🕘 **Settings > History** lists finished downloads. Removing an entry never deletes the downloaded file.

## 🏷️ Versioning and changelog

🔄 Every change to the app's code or configuration increases `versionCode` by 1 and updates `versionName` in `app/build.gradle.kts`.

Version names have the form **X.Y.Z**: **X** is the major version and goes up by 1 when Y reaches 10 (then Y returns to 0); **Y** goes up by 1 for a new feature (Z returns to 0); **Z** goes up by 1 for fixes and small additional features. The version history is in `app/src/main/assets/changelog.md` (Vietnamese) and `app/src/main/assets/changelog.en.md` (English), and the app shows it in **Settings > Update overview**. Android only installs an update over an older build when `versionCode` is higher.

## 🧭 Major updates

🔁 Each major update (a new feature or a change users can see) also updates this README and [README-vn.md](README-vn.md) in the same release, so the two stay in sync.
