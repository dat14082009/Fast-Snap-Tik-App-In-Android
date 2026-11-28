# Fast Snap Tik

Ứng dụng Android tải video TikTok và Douyin không dấu chìm. Chỉ dùng cho mục đích cá nhân, chủ sở hữu: Stone.

## Cách hoạt động

App không xử lý hình ảnh để xóa logo. App mở trang video TikTok, đọc dữ liệu nhúng trong trang, lấy đường link video gốc không logo trên CDN rồi tải thẳng về máy.

1. Nhận link TikTok (kể cả `vt.tiktok.com`, `vm.tiktok.com`) hoặc Douyin (`v.douyin.com`, `www.douyin.com`, `iesdouyin.com`), tách URL khỏi văn bản chia sẻ (kể cả văn bản tiếng Trung), bỏ tham số theo dõi, theo dõi redirect, lấy video ID. `RoutingExtractor` chọn đường xử lý theo tên miền.
2. `Extractor` lấy tiêu đề, tác giả, poster, thời lượng, các luồng video và luồng âm thanh. Thử **WebView ẩn** trước (là trình duyệt thật nên ít bị TikTok chặn), nếu thất bại thì dùng **OkHttp** làm dự phòng.
3. `DownloadWorker` tải về `Download/TikTokSave` bằng MediaStore (không cần quyền lưu trữ), kèm cookie và User-Agent của WebView khi tải từ CDN.

## Cấu trúc

| Package | Vai trò |
|---|---|
| `extractor` | Lõi: `Extractor`, `RoutingExtractor` (chọn TikTok/Douyin theo tên miền), `FallbackExtractor`, `LinkParser`, `ExportOptions`. Thư mục con: `tiktok/` (`TikTokWebViewExtractor` chính, `TikTokHttpExtractor` dự phòng, `TikTokPageParser`, `TikTokSnapshot`), `douyin/` (`DouyinWebViewExtractor`, `DouyinParsing`), `web/` (`HttpSupport`, `WebViewSupport` dùng chung) |
| `download` | WorkManager, lưu MediaStore, thông báo tiến trình (có nút Hủy) |
| `data` | DataStore (theme, chế độ chia sẻ), Room (History), cache poster |
| `ui` | Compose + Material 3, 2 theme (Trắng, Đen) dùng chung một bảng token (`ui/theme/Tokens.kt`); hiệu ứng nền ở `ui/effects/` |

Thông số: min API 29, target/compile API 35, Kotlin 2.3.10 (tích hợp sẵn trong AGP 9.2.1), Gradle 9.4.1. Cần JDK 17 trở lên để build (JDK 21 của Android Studio là đủ). Phiên bản hiện tại và lịch sử: xem `app/src/main/assets/changelog.md` (cũng hiện trong app ở Cài đặt, Tổng quan cập nhật).

## Sử dụng

- Chia sẻ video từ TikTok, chọn app này.
- Lần chia sẻ đầu tiên hiện hộp thoại chọn chế độ: **A** mở app và tự dán link, tự bấm Gỡ dấu chìm; **B** tải ngầm MP4 chất lượng cao nhất kèm thông báo tiến trình.
- Đổi chế độ sau này: nhấn giữ biểu tượng bánh răng ở màn chính.
- Cài đặt có 7 mục: About, Theme, History, Log, Tổng quan cập nhật, Hỏi Chia Sẻ Link, Ngôn ngữ, và công tắc "Hiệu ứng nâng cao".
- Âm thanh lưu đúng định dạng gốc của nguồn (mp3 hoặc m4a).

## Build APK

**Cách 1: GitHub Actions.** Tạo repository, đẩy toàn bộ project lên (cần cả thư mục ẩn `.github`). Vào tab Actions, chạy "Build APK", tải artifact `fast-snap-tik-apk`.

**Cách 2: Android Studio.** File, Open, chọn thư mục project, chờ Gradle sync, rồi Build, Build APK(s). Tệp nằm ở `app/build/outputs/apk/debug/app-debug.apk`.

APK được ký bằng khóa debug, đủ để cài cho cá nhân và bạn bè (cần bật cài từ nguồn không xác định).

## Lỗi thường gặp khi build

| Thông báo | Nguyên nhân và cách xử lý |
|---|---|
| `Gradle requires JVM 17 or later to run` | Gradle đang chạy bằng Java cũ (thường là Java 8 đứng đầu `PATH` trên Windows). Đặt `JAVA_HOME` trỏ tới JDK 17 hoặc 21 (JDK đi kèm Android Studio là đủ), và trong Android Studio chọn đúng JDK ở Settings, Build Tools, Gradle, Gradle JDK. Kiểm tra bằng `java -version`. |
| `Unable to find package java.lang in platform classes` | Đường dẫn Android SDK có ký tự có dấu hoặc không phải ASCII (ví dụ `F:\Dữ liệu app\...`) nên `javac` đọc sai đường dẫn. Đặt SDK ở đường dẫn ASCII, hoặc tạo junction: `mklink /J C:\AndroidSDK "đường dẫn gốc"` rồi ghi `sdk.dir=C\:\\AndroidSDK` vào `local.properties` (tệp này riêng cho từng máy, không nằm trong repo). |
| `name clash: ... have the same erasure` (Room, `HistoryDao_Impl`) | Room mặc định tạo mã Java, xung đột với KSP 2 ở các hàm `suspend`. Từ 1.4.1 dự án đã bật `room.generateKotlin` trong `app/build.gradle.kts`; nếu gặp lại, kiểm tra khối `ksp { }` còn nguyên. |
| Lỗi khai báo trùng (`Redeclaration`, `Conflicting declarations`) sau khi cập nhật | Giải nén bản mới đè lên thư mục cũ nên còn sót các tệp đã bị di chuyển hoặc đổi tên. Xóa thư mục dự án cũ (giữ lại `local.properties` nếu cần) rồi giải nén bản mới vào thư mục trống. |
| Build hết bộ nhớ trên máy ít RAM | `gradle.properties` đã đặt `-Xmx1280m`, Serial GC và tối đa 2 worker; đóng bớt ứng dụng khác khi build. |

## Khi app báo lỗi lấy dữ liệu

- **"TikTok yêu cầu xác minh"**: bấm nút **Xác minh với TikTok**, giải bước xác minh trong trang hiện ra, chờ video hiện rồi bấm **Xong**. App tự thử lại. Cookie được lưu cho các lần sau.
- **"Không đọc được dữ liệu từ TikTok"**: bấm nút **Mở trang TikTok để xem** để thấy TikTok đang hiển thị gì (captcha, đòi đăng nhập, video không khả dụng...). Thông báo lỗi liệt kê tên các khóa dữ liệu mà trang trả về, dùng để chẩn đoán. Trang dành cho điện thoại dùng khóa `webapp.reflow.video.detail`, trang máy tính dùng `webapp.video-detail`; app đọc được cả hai.
- **Thông báo có chi tiết trong ngoặc vuông** (ví dụ `[WebView: ...; OkHttp: HTTP 403]`): gửi nguyên dòng này khi cần chẩn đoán.
- **Nếu vẫn không đọc được**: TikTok có thể đã đổi cấu trúc trang. Logic đọc dữ liệu nằm trong `extractor/tiktok/TikTokPageParser.kt`; cách tải trang nằm trong `extractor/tiktok/TikTokWebViewExtractor.kt` và `TikTokHttpExtractor.kt`. UI và phần tải không bị ảnh hưởng. Có thể thay bằng implementation khác tại `AppContainer.extractor`.

## Lưu ý

Tải video có thể vi phạm điều khoản của TikTok và quyền tác giả của người đăng. Hãy tôn trọng quyền tác giả.

## Douyin

- Dùng WebView ẩn, không có thuật toán ký (`X-Bogus`/`a_bogus`) trong app.
- Luồng không logo là `play_addr`; `download_addr` (có logo) không bao giờ được dùng. URL `/playwm/` được đổi thành `/play/`.
- Cấu trúc dữ liệu của Douyin thay đổi thường xuyên và phần này chưa được kiểm chứng với Douyin thật. Khi lỗi, thông báo liệt kê nguồn dữ liệu tìm thấy và tên khóa gốc; nút **Mở trang Douyin để xem** cho thấy Douyin đang hiển thị gì.
- Nếu Douyin đòi xác minh, nút **Xác minh với Douyin** mở trang để bạn giải bước đó một lần.

## Bài đăng dạng ảnh

- Khi link là bài ảnh (TikTok `/photo/`, Douyin `/note/`), các nút cấu hình video được thay bằng **Tải tất cả** và danh sách từng ảnh, mỗi ảnh có nút **Tải** riêng.
- Ảnh lưu vào `Pictures/TikTokSave`. Định dạng gốc được giữ nếu Android đọc được (JPEG, PNG, WebP, GIF, BMP; HEIC từ Android 9; AVIF từ Android 12), nếu không thì chuyển sang JPEG.
- Ảnh có watermark (`owner_watermark_image`, `download_url_list`...) không bao giờ được dùng.
- Chế độ chia sẻ B (tải ngầm) gặp bài ảnh thì tải tất cả ảnh. Lịch sử ghi một mục cho mỗi lần tải ("N ảnh" khi tải tất cả, nút Mở sẽ mở ảnh đầu tiên).

## Quy ước phiên bản

Mỗi lần sửa bất kỳ thứ gì phải nâng `versionCode` (cộng 1) và `versionName` trong `app/build.gradle.kts` và ghi vào `app/src/main/assets/changelog.md`, để Android luôn nhận ra đây là phiên bản mới và cài đè được lên bản cũ.

## Log

- Cài đặt, Log: ghi lại các bước trích xuất, tải và lỗi (mã HTTP, nguồn dữ liệu tìm thấy, tên khóa, thời gian, thiết bị). Lọc theo mức, chia sẻ dạng văn bản, xóa, bật/tắt.
- Tối đa 500 dòng, lưu trong tệp `app-log.jsonl` của app, dòng cũ tự bị xóa.
- Không ghi cookie, nội dung trang, hay phần tham số sau dấu `?` của link. Khi app bị dừng bất ngờ, sự cố được ghi lại để xem ở lần mở sau.
- Khi báo lỗi, bấm Chia sẻ trong màn Log rồi gửi nguyên nội dung.

## Icon

Icon lấy từ `design/icon-source.png`. Các tệp `drawable-*/ic_launcher_foreground.png` được tạo từ ảnh này (khung đặt vừa vùng nhìn thấy 72dp, nền xanh đậm `#212E59` ở `values/colors.xml`).

## Hỏi Chia Sẻ Link

- Cài đặt, Hỏi Chia Sẻ Link, dòng "Chọn cách chia sẻ": **Hỏi lại** (hỏi ở mọi lần chia sẻ), **Tải nền** hoặc **Mở App**.
- Lần đầu chia sẻ link, app hỏi một lần và lưu lựa chọn làm mặc định. Nhấn giữ bánh răng ở màn chính vẫn đổi chế độ như trước.
- Chế độ **Tải nền** với bài ảnh: một ảnh thì tự tải xuống; nhiều ảnh thì hiện thông báo, chạm để mở app (link đã được dán và xử lý) rồi chọn ảnh hoặc tải tất cả.

## Kiểm thử

- Kiểm thử JUnit 4 nằm ở `app/src/test/java`. Chạy bằng `./gradlew test`; CI cũng chạy `testDebugUnitTest` trước khi build APK.
- Có kiểm thử đảm bảo phiên bản trong `app/build.gradle.kts` luôn khớp với mục mới nhất của changelog, nên quên nâng phiên bản sẽ làm build thất bại.
- Khi không có Gradle hoặc Android SDK, `bash dev-tests/run.sh` chạy cùng bộ kiểm thử bằng `kotlinc` và JUnit.
- `dev-tests/strings_tool.py` thêm một chuỗi vào cả hai tệp ngôn ngữ cùng lúc (đúng cách thoát ký tự).
- `dev-tests/typecheck.sh` kiểm tra kiểu phần `extractor` bằng trình biên dịch Kotlin thật (với stub Android); `dev-tests/syntax.sh` kiểm tra cú pháp toàn bộ mã Kotlin; `python3 dev-tests/check_project.py` đối chiếu import, Manifest, phiên bản và cấu hình build.

## Cấu trúc và sơ đồ logic

Xem [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) (tiếng Anh): sơ đồ cấu trúc thư mục, sơ đồ luồng hoạt động
(`docs/architecture-flow.png`) và bảng "gặp lỗi thì xem tệp nào".

## Ngôn ngữ

- Cài đặt, Ngôn ngữ: đúng hai lựa chọn **Tiếng Việt** và **English**. Đổi có hiệu lực ngay, không cần khởi động lại.
- Lần đầu mở app: theo ngôn ngữ hệ thống (nếu không phải tiếng Việt thì dùng English) và được lưu lại. Người đang dùng
  bản cũ trên máy đặt ngôn ngữ khác tiếng Việt sẽ thấy giao diện tiếng Anh sau khi cập nhật; có thể đổi lại trong Cài đặt.
- Chuỗi giao diện nằm ở `res/values/strings.xml` (Việt) và `res/values-en/strings.xml` (Anh); lịch sử cập nhật ở
  `assets/changelog.md` và `assets/changelog.en.md`. Kiểm thử đảm bảo các cặp tệp này luôn khớp nhau.
- Mã phía sau (trích xuất, tải, log) viết bằng tiếng Anh; chỉ giao diện và thông báo được dịch.

## Ảnh động, chọn ảnh và tách âm thanh

- **Ảnh động (live photo):** với bài đăng Douyin, ảnh nào có clip ngắn đi kèm được đánh dấu "Ảnh động" và có thêm nút
  "Tải ảnh động" (lưu MP4 vào `Download/TikTokSave`). Cấu trúc dữ liệu chưa kiểm chứng với bài thật; nếu không thấy ảnh
  động, mở Cài đặt, Log và xem dòng "photo post with ... animated".
- **Chọn ảnh:** trong bài đăng ảnh, tick từng ảnh (hoặc "Chọn tất cả") rồi bấm "Tải các ảnh đã chọn". Chỉ dùng trong app.
- **Tách âm thanh:** "Tách âm thanh (M4A)" tải luồng video nhẹ nhất vào bộ nhớ đệm rồi sao chép luồng AAC sang `.m4a`
  (không mã hóa lại), sau đó xóa tệp tạm. Nếu video không có âm thanh dùng được, app tải liên kết nhạc riêng (nếu có).
- **Bài đăng ảnh có video/nhạc:** hiện mục "Tải khác từ bài đăng này". Chế độ tải nền với bài ảnh có sẵn video sẽ tải video.

## Hiệu ứng nâng cao

- Công tắc ở cuối Cài đặt (mặc định bật). Bật: màn About có nền chuyển động gồm 4 khối màu mềm (tím, xanh dương, xanh
  đậm, xanh ngọc, mỗi khối một chu kỳ 18 đến 25 giây) trộn kiểu Screen, và thẻ kính trắng mờ. Tắt: màn About đơn giản.
- Khi hệ thống Android tắt hoạt ảnh, nền đứng yên.
- Theme chỉ còn Trắng và Đen. Người từng chọn Vàng-trắng tự chuyển sang Trắng.
- Chưa có bản chụp màn hình thật: hình dạng và màu được kiểm bằng số liệu thiết kế, cần đối chiếu bằng mắt trên máy.

