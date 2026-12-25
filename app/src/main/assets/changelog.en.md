# Version history

Rule: every change to the app must raise `versionCode` (add 1) and `versionName` in `app/build.gradle.kts`, then add an
entry here (this file lives in `assets` so the "Update overview" screen reads it directly; a Vietnamese copy is in
`changelog.md` and the two must stay in sync). A fix raises the last number, a new feature raises the middle number.
Android only installs over an older version when the new `versionCode` is greater than the installed one.

## 2.0.0 (versionCode 19)

- Version numbers now follow X.Y.Z: X is the major version; Y is a new feature, and when Y reaches 10, X goes up by 1 and Y
  returns to 0; Z is for fixes and small additional features. This release is 2.0.0 (it was previously named 1.10.0).

- Falling decorations while downloading (with "Advanced effects" on): 51 golden wings on the White theme and 30 comet
  streaks on the Black theme, falling down to the right at a -30 degree angle, fading in and out.
- The pieces cover the width of the screen, behind the balls; they fade away when the download is done and are not shown
  when system animations are off.
- They are only drawn while downloading and do not recompose the whole screen on every frame. Performance has not been
  measured on a real phone.
- Added 9 tests: the fall path, the fade, the counts, the value ranges and the wing shape against the design documents.

## 1.9.0 (versionCode 17)

- Comet tails: every ball that has passed its step leaves a streak behind it, longer when the ball is faster (at most
  188), fading and thinning towards the end. The ball that is currently a label (the current step) has no tail. The
  dark look adds a neon glow around the tail.
- Liquid merge: the core and the balls flow into each other like liquid when they split off the core at the start and when
  they spiral into the core at the end. It needs Android 12 or newer; Android 10 and 11 still show the balls but they do
  not stick together.
- At the start of a download the balls leave the core one after another instead of already being on the rings. The halos
  and the text stay outside the liquid layer so they are not smeared.
- Added 12 tests: the length and shape of the tail against the design formulas, the longest tail, the order in which the
  balls leave the core, and the numbers and the version condition of the liquid filter.

## 1.8.0 (versionCode 16)

- The loading animation now has two looks, chosen by the theme. White theme (light look): a grey core and grey balls
  that have not started, soft shadows, and a core that turns from grey to gold when the download is done. Black theme
  (dark look): a white core with a halo, pale grey balls that have not started, and a neon glow in each ball's own colour.
- The percent in the core is always readable in both looks, even when the core turns gold (measured contrast of 4.5:1 or
  more).
- Glows and shadows are drawn as stacked fading layers instead of a real blur, so they work on every Android version.
  The decorative effects (falling wings in the light look, comet streaks in the dark look) are not done yet.
- Added 5 tests: the colours and the neon flag of both looks against the design documents, picking the look from the
  theme brightness, text readability on the core, and the shape of the halo.

## 1.7.0 (versionCode 15)

- New loading animation while downloading, turned on with the "Advanced effects" switch: a white core in the middle and
  5 coloured balls on two counter-rotating rings. Each ball is a real stage of the app (Preparing, Fetching, Downloading,
  Processing, Done): stages already passed are coloured, the current stage turns into a label, and the real download
  percent shows in the core.
- When the download finishes, the balls spiral into the core and disappear after about two seconds.
- With "Advanced effects" off the progress bar stays as before; when system animations are off the balls stay still. On
  a light background the balls that have not started use a darker grey, and the label uses dark or white text depending
  on the contrast, so it is always readable.
- Added 15 tests: ball positions and motion against the design formulas, the morph into a label, progress by real
  stage, and contrast.

## 1.6.1 (versionCode 14)

- Fixed a build error with KSP 2 and Room: the `deleteById` function of the History DAO now returns the number of
  deleted rows instead of nothing, which avoids the "unexpected jvm signature V" error. Deleting from History works as
  before.
- Added a test that stops the error from coming back: it fails if a suspend function in a DAO has no return type.

## 1.6.0 (versionCode 13)

- Added an "Advanced effects" switch at the end of Settings. On: the About screen gets an animated colour background
  (four soft colour blobs, each with its own cycle so the pattern never repeats the same way) and a frosted-glass
  card. Off: the plain About screen as before.
- Removed the Yellow-white theme; only White and Black remain. Users of Yellow-white are moved to White automatically.
- The effects respect the Android setting that turns animations off: when system animations are off, the background
  stays still.
- Added 13 tests: the blob geometry against the design numbers, the soft fade at the edges, text readability on the
  glass card, and moving the old theme to White.

## 1.5.1 (versionCode 12)

- Added a copyright watermark at the end of every Kotlin source file of the app (owner: Stone; author: Claude). It is
  a comment only: no change to the logic, and no effect on how videos are extracted and downloaded.
- Added a test that makes sure every new source file carries the watermark.

## 1.5.0 (versionCode 11)

- Recognizes animated (live) photos in Douyin photo posts: a photo that comes with a short clip is marked "Live" and
  gets a "Download live photo" button that saves the clip as MP4. This data shape has not been verified against a real
  post; if it is not recognized, the log line of the post says how many animated photos and whether a video were found.
- Choose some photos to download: a checkbox on every photo, "Select all" and "Clear selection" buttons, and a
  "Download selected" button. In-app only; the background mode keeps its earlier rules.
- Automatic audio extraction: the "Audio" item is replaced by "Extract audio (M4A)", available whenever there is a
  video. The app downloads the lightest video stream and copies its AAC track into an .m4a file without re-encoding,
  so it is fast and keeps the quality. If the video has no usable audio, the separate music link is used (if the post
  has one).
- Photo posts that also carry a video or music: an extra "More from this post" section lets you download the video and
  the audio. In the background mode, a photo post that already has a video downloads that video.
- Added 20 tests for the option ids, photo selection, live photos, the audio source and the Douyin live photo reader.

## 1.4.1 (versionCode 10)

- Fixed a build error with KSP 2: turned on `room.generateKotlin` so Room generates Kotlin code, which avoids the
  "name clash ... have the same erasure" error on the suspend functions of the DAO.
- Added a "Common build errors" section to the README: JDK 17 or later, an Android SDK path without accented
  characters, and how to extract a new version cleanly so no old files are left behind.

## 1.4.0 (versionCode 9)

- Added a "Language" item in Settings with exactly two choices: Tiếng Việt and English. On the first launch the UI
  follows the system language (English when it is not Vietnamese) and the choice is remembered. Changing the language
  takes effect immediately, without a restart; notifications and the update history follow it too.
- All UI text moved into string resources. Error messages, download option labels and statuses are shown in the
  selected language.
- The code behind the screens (extraction, download, log) was rewritten in English: error messages, log lines and
  comments. New log lines are in English; older log lines are kept as they were.
- Added tests: the first-launch language policy, error mapping, and that the two string files (Vietnamese, English)
  and the two changelog files always match.

## 1.3.4 (versionCode 8)

- Fixed Douyin link detection: the extra code glued right after the link in share text (for example ":6pm q@E.hb ...")
  is dropped, so the link is no longer broken. Tests cover the real share text and the glued case.
- Reorganized the source by platform: extractor/tiktok, extractor/douyin, extractor/web. Renamed the extraction
  classes for clarity: TikTokWebViewExtractor, TikTokHttpExtractor, DouyinWebViewExtractor. No change in app behavior.
- Added docs/ARCHITECTURE.md (in English) with the logic flow diagram (docs/architecture-flow.png).

## 1.3.3 (versionCode 7)

- Upgraded the build tools: Android Gradle Plugin 9.2.1, Gradle 9.4.1, Kotlin and Compose compiler 2.3.10,
  KSP 2.3.10, Compose BOM 2026.04.01. Kotlin is built into AGP 9, so the
  `org.jetbrains.kotlin.android` plugin was removed.
- Not upgraded: Room, WorkManager, DataStore and lifecycle (kept at the current version), OkHttp 4 and Coil 2
  (the new versions are major releases with API changes and will be done separately).

## 1.3.2 (versionCode 6)

- Updated the build configuration: replaced `kotlinOptions` (deprecated since Kotlin 2.0) with `compilerOptions`; added
  memory settings friendly to low-RAM machines to the project (`-Xmx1280m`, Serial GC, at most 2 workers).
- Moved the tests to the Gradle standard (`app/src/test`, JUnit 4) with real assertions: `./gradlew test` works and
  CI runs the tests before building. Added a test that keeps the version in `build.gradle.kts` in line with the changelog.

## 1.3.1 (versionCode 5)

- Reduced the app icon size (from about 240 KB to 133 KB) with palette compression; the picture is unchanged.

## 1.3.0 (versionCode 4)

- Added the "Share link prompt" item in Settings: a "Choose how to share" row with three choices, "Ask again",
  "Background download" and "Open the app", with descriptions. On the first shared link the app asks once and remembers
  the choice as the default; choosing "Ask again" makes the app ask on every share. Long-pressing the gear still
  changes the mode as before.
- Photo posts in background mode: if the post has a single photo it is downloaded automatically; if it has several,
  a notification lets you open the app and choose (the link is already pasted and processed).
- The test suite was added to the project (dev-tests folder) so it is not lost when changing machines.

## 1.2.0 (versionCode 3)

- Renamed the app to "Fast Snap Tik" and replaced the icon (rounded frame, character).
- Added a "Log" item in Settings: records the extraction and download steps and errors to make problems easier to
  find. It has filtering by level (Error, Warning, Info), sharing, clearing and an on/off switch. Cookies, page content
  and tracking parameters in links are never recorded.
- The app records a crash when it stops unexpectedly, so it can be reviewed in the Log.
- Added an "Update overview" item in Settings: see the current version and the history of changes. After updating to
  a new version, the app shows the news once.

## 1.1.0 (versionCode 2)

- Download photos from TikTok and Douyin photo posts: one photo or all of them, saved to
  `Pictures/TikTokSave`. The original format is kept when Android can read it, otherwise it is converted to JPEG.
- When the link is a photo post, the video option buttons are replaced by photo download buttons. Share mode B
  (background download) downloads all photos when it meets a photo post.
- Added support for downloading Douyin videos (WebView, no signing algorithm).
- TikTok extraction uses a WebView first with OkHttp as the fallback; both the desktop page and the phone page
  (`webapp.reflow.video.detail`) can be read.
- Added the Verify screen and an "Open the page to see" button for when TikTok or Douyin asks for verification or the
  data cannot be read.
- Error messages include diagnostics (HTTP code, data key names, page address).
- The progress notification now says "Downloading".

## 1.0.0 (versionCode 1)

- First version: download TikTok videos without the watermark, with 720p/1080p/maximum options and audio, sharing from
  TikTok (modes A and B), 3 themes, download history.
