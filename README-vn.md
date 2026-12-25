<div align="right">
  🌐 <a href="README.md">English</a> | <strong>Tiếng Việt</strong>
</div>
<h1>Fast Snap Tik ✨</h1>

📱 Ứng dụng Android tải video và bài ảnh TikTok, Douyin không dấu chìm. Chỉ dùng cho mục đích cá nhân. **Chủ sở hữu:** Stone.

## ⚙️ Cách hoạt động

App không xử lý hình ảnh để xóa logo. App mở trang của bài đăng, đọc dữ liệu nhúng trong trang, lấy đường dẫn gốc không logo trên CDN rồi tải thẳng về máy.

1. **🔗 Xử lý link:** nhận link TikTok (`vt.tiktok.com`, `vm.tiktok.com`, `tiktok.com`) và Douyin (`v.douyin.com`, `www.douyin.com`, `iesdouyin.com`). App tìm link trong văn bản chia sẻ (kể cả tiếng Trung), bỏ tham số theo dõi và mã dính liền, theo dõi chuyển hướng và lấy ID video. `RoutingExtractor` chọn nền tảng theo tên miền.
2. **🕵️ Lấy dữ liệu:** với TikTok, thử **WebView ẩn** trước (là trình duyệt thật nên ít bị chặn), **OkHttp** làm dự phòng. Douyin chỉ dùng WebView ẩn. App đọc tiêu đề, tác giả, poster, thời lượng, các luồng video và âm thanh.
3. **📥 Tải về:** `DownloadWorker` chạy như dịch vụ tiền cảnh, có thông báo tiến trình. Video và âm thanh lưu vào `Download/TikTokSave`, ảnh vào `Pictures/TikTokSave`, đều qua MediaStore nên không cần quyền lưu trữ rộng.

## 🏗️ Cấu trúc

| Package | Vai trò |
| ----- | ----- |
| 📦 `extractor` | Interface `Extractor`; `RoutingExtractor` (TikTok hay Douyin theo tên miền); `LinkParser`; `ExportOptions` (tùy chọn chất lượng, âm thanh, ảnh và ảnh động). `extractor/tiktok`: `TikTokWebViewExtractor` (chính), `TikTokHttpExtractor` (OkHttp dự phòng), `TikTokPageParser`. `extractor/douyin`: `DouyinWebViewExtractor` và `DouyinParsing`. `extractor/web`: phần HTTP và WebView dùng chung. |
| ⬇️ `download` | Worker WorkManager, lưu MediaStore, xử lý định dạng ảnh, tách âm thanh (`AudioExtractor`), thông báo có nút Hủy. |
| 💾 `data` | DataStore (theme, chế độ chia sẻ, ngôn ngữ, công tắc hiệu ứng, công tắc log), Room (Lịch sử), cache poster. |
| 🌐 `i18n` | Tiếng Việt (mặc định) và tiếng Anh. Lần đầu mở app theo ngôn ngữ hệ thống, có thể đổi trong Cài đặt. |
| 🎨 `ui` | Compose + Material 3, hai theme (Trắng, Đen) dùng chung một bảng màu (`ui/theme/Tokens.kt`). Hiệu ứng nền ở `ui/effects`. |
| 📝 `log` | Nhật ký trong app (đã xóa thông tin nhạy cảm), ghi lỗi sự cố, lịch sử cập nhật. |

**📊 Thông số:** min API 29 (Android 10), target và compile API 35, Kotlin 2.3.10, Android Gradle Plugin 9.2.1, Gradle 9.4.1, Jetpack Compose (BOM 2026.04.01). Cần JDK 17 trở lên để build.

## 🚀 Sử dụng

- 📤 Chia sẻ video hoặc bài ảnh từ TikTok, Douyin rồi chọn app này.
- 🛠️ Lần chia sẻ đầu tiên app hỏi cách xử lý link. Có thể đổi sau trong **Cài đặt > Hỏi Chia Sẻ Link**, hoặc nhấn giữ biểu tượng bánh răng ở màn chính:
  - **Mở App** (chế độ A): mở app và tự dán link.
  - **Tải nền** (chế độ B): tải MP4 chất lượng cao nhất, có thông báo tiến trình.
  - **Hỏi lại**: hỏi mỗi lần, không lưu lựa chọn.
- 🎛️ **Cài đặt** gồm: About, Theme, History, Log, Tổng quan cập nhật, Hỏi Chia Sẻ Link, Ngôn ngữ và công tắc **Hiệu ứng nâng cao**.
- 🎵 **Tách âm thanh (M4A)** sao chép luồng âm thanh của video sang file `.m4a`, không mã hóa lại. Mọi video đều dùng được.
- 🖼️ **Bài ảnh** có ô chọn cho từng ảnh, nút Chọn tất cả, Bỏ chọn và **Tải các ảnh đã chọn**.
- 🎞️ **Ảnh động** (Douyin): ảnh có clip ngắn đi kèm có nút **Tải ảnh động**, lưu clip dạng MP4.

## 📥 Hướng dẫn cài đặt

1. Vào trang [Releases](../../releases) của kho lưu trữ này.
2. Tải file `.apk` mới nhất từ bản phát hành gần nhất.
3. Cài đặt như bình thường. Các bản build phải dùng cùng một khóa ký thì mới cài đè lên bản cũ được.

Muốn tự build: mở dự án bằng Android Studio với JDK 17 trở lên. Xem bảng lỗi build bên dưới.

## ⚠️ Khi app báo lỗi lấy dữ liệu

- 🛡️ **"TikTok yêu cầu xác minh"**: bấm **Xác minh với TikTok**, giải bước xác minh trên trang, chờ video hiện rồi bấm **Xong**. App tự thử lại và lưu cookie cho các lần sau.
- ❌ **"Không đọc được dữ liệu từ TikTok"**: bấm **Mở trang TikTok để xem** để xem TikTok đang hiển thị gì (captcha, đòi đăng nhập, video không khả dụng...). Thông báo liệt kê tên các khóa dữ liệu tìm thấy trên trang, để chẩn đoán. Trang điện thoại dùng `webapp.reflow.video.detail`, trang máy tính dùng `webapp.video-detail`; app đọc được cả hai.
- 📋 **Lỗi có chi tiết trong ngoặc vuông** (ví dụ `[WebView: ...; OkHttp: HTTP 403]`): sao chép cả dòng khi cần hỏi về lỗi.
- 🔄 **Nếu vẫn lỗi**: TikTok hoặc Douyin có thể đã đổi cấu trúc trang. Logic đọc dữ liệu TikTok nằm ở `extractor/tiktok/TikTokPageParser.kt`, của Douyin ở `extractor/douyin/DouyinParsing.kt`. Phần tải và giao diện không bị ảnh hưởng. Có thể thay bộ trích xuất trong `AppContainer`.

## 🛠️ Lỗi thường gặp khi build

| Thông báo | Nguyên nhân và cách xử lý |
|---|---|
| `Gradle requires JVM 17 or later to run` | Gradle đang chạy bằng Java cũ (thường là Java 8 đứng đầu `PATH` trên Windows). Đặt `JAVA_HOME` trỏ tới JDK 17 hoặc 21 (JDK đi kèm Android Studio là đủ), rồi chọn JDK đó ở Settings, Build Tools, Gradle, Gradle JDK. Kiểm tra bằng `java -version`. |
| `Unable to find package java.lang in platform classes` | Đường dẫn Android SDK có ký tự có dấu hoặc không phải ASCII nên `javac` đọc sai. Đặt SDK ở đường dẫn ASCII, hoặc tạo junction: `mklink /J C:\AndroidSDK "đường dẫn gốc"`, rồi ghi `sdk.dir=C\:\\AndroidSDK` vào `local.properties` (tệp này riêng cho từng máy, không có trong repo). |
| `name clash: ... have the same erasure` (Room) | Room mặc định tạo mã Java, xung đột với KSP 2 ở hàm `suspend`. Dự án đã bật `room.generateKotlin` trong `app/build.gradle.kts`; nếu lỗi quay lại, kiểm tra khối `ksp { }` còn nguyên. |
| `unexpected jvm signature V` (Room, KSP 2) | Hàm `suspend` trong DAO không trả về gì làm trình biên dịch Room bị lỗi khi dùng KSP 2. Cho nó trả về một giá trị, ví dụ `suspend fun deleteById(id: Long): Int` (số dòng đã xóa). Kiểm thử `DaoSignatureTest` sẽ báo lỗi nếu có hàm như vậy. |
| `Redeclaration` hoặc `Conflicting declarations` sau khi cập nhật | Đã giải nén bản mới đè lên thư mục cũ nên còn sót file. Xóa thư mục dự án cũ (giữ `local.properties` nếu cần) rồi giải nén bản mới vào thư mục trống. |
| Hết bộ nhớ khi build trên máy ít RAM | `gradle.properties` đã đặt `-Xmx1280m`, Serial GC và tối đa 2 worker. Đóng bớt ứng dụng khác khi build. |

## 📸 Bài ảnh và ảnh động

- 🖼️ Bài ảnh có nút **Tải tất cả**, ô chọn cho từng ảnh và nút **Tải** riêng cho từng ảnh.
- 🎞️ Ảnh động có thêm nút **Tải ảnh động**. Cấu trúc ảnh động của Douyin chưa được kiểm chứng với bài thật; nếu không nhận ra ảnh động, dòng log của bài sẽ ghi số ảnh động và có video hay không.
- 💾 Ảnh giữ định dạng gốc nếu Android đọc được (JPEG, PNG, WebP, GIF, BMP; HEIC từ Android 9; AVIF từ Android 12). Định dạng khác được chuyển sang JPEG.
- 🚫 Không bao giờ dùng địa chỉ ảnh có logo (`owner_watermark_image`, `download_url_list`...).
- 📦 **Chế độ tải nền:** bài có video riêng thì tải video đó. Một ảnh thì tự tải. Nhiều ảnh thì hiện thông báo để bạn mở app và chọn, nên không có gì được tải mà không có lựa chọn của bạn.
- 📝 Lịch sử ghi một mục cho mỗi lần tải: "N ảnh" khi tải tất cả, hoặc số ảnh đã chọn.

## 🎨 Theme và hiệu ứng

- 🌗 Hai theme: **Trắng** và **Đen**. Chưa chọn thì theo hệ thống. Theme Vàng-trắng đã bị xóa; ai đang dùng sẽ tự chuyển sang Trắng.
- ✨ **Hiệu ứng nâng cao** (mặc định bật): màn Giới thiệu có nền chuyển động gồm 4 khối màu mềm và thẻ kính mờ. Tắt thì màn Giới thiệu đơn giản.
- ⏳ **Hoạt ảnh loading** (khi bật Hiệu ứng nâng cao; kiểu sáng cho theme Trắng, kiểu tối cho theme Đen): lúc đang tải, một lõi trắng được bao quanh bởi 5 bóng màu chạy trên hai vòng quay ngược chiều. Mỗi bóng là một giai đoạn thật (Chuẩn bị, Lấy dữ liệu, Đang tải, Xử lý, Hoàn tất): giai đoạn đã xong có màu, giai đoạn hiện tại biến thành nhãn, và phần trăm tải thật hiện trong lõi. Tải xong thì các bóng cuộn vào lõi. Kiểu sáng có lõi xám chuyển sang vàng khi xong và bóng đổ mềm; kiểu tối có lõi trắng phát sáng và mỗi bóng phát sáng neon theo màu riêng. Tắt hiệu ứng thì hiện thanh tiến trình đơn giản.
- ☄️ Mỗi bước đã xong để lại **đuôi sao chổi** phía sau bóng (dài hơn khi nhanh hơn). Lúc bắt đầu các bóng rời lõi lần lượt, và lõi cùng các bóng **hòa vào nhau như chất lỏng** khi tách ra hoặc cuộn vào. Hiệu ứng hòa tan cần **Android 12 trở lên**; trên Android 10 và 11 các bóng vẫn rời nhau.
- 🪶 Lúc đang tải, **cánh chim vàng** (theme Trắng, 51 cánh) hoặc **vệt sao băng** (theme Đen, 30 vệt) rơi chéo khắp màn hình phía sau các bóng, rồi mờ đi khi tải xong.
- 🔋 Nếu hoạt ảnh của Android đã tắt, nền và các bóng đứng yên và không có gì rơi.

## 🛑 Lưu ý

Tải video có thể vi phạm điều khoản dịch vụ của TikTok, Douyin và luật bản quyền. Hãy tôn trọng quyền sở hữu trí tuệ của người tạo nội dung.

## 📌 Ghi chú về Douyin

- 👻 Dùng WebView ẩn, không có thuật toán ký phía client.
- 🔗 Luồng không logo là `play_addr`. `download_addr` (có logo) không bao giờ được dùng, địa chỉ `/playwm/` được đổi thành `/play/`.
- 🧩 Cấu trúc dữ liệu của Douyin thay đổi thường xuyên. Khi lỗi, nhật ký liệt kê nguồn dữ liệu tìm thấy và tên khóa. Nút **Mở trang Douyin để xem** cho biết Douyin đang trả về gì.
- 🛡️ Nếu Douyin đòi xác minh, nút **Xác minh với Douyin** mở trình duyệt trong app để hoàn tất một lần.

## 📜 Nhật ký và lịch sử

- 📋 **Cài đặt > Log** giữ 1000 dòng gần nhất (các bước trích xuất, tải, lỗi, sự cố). Cookie và tham số theo dõi được xóa trước khi lưu. Có thể lọc theo mức, chia sẻ, xóa, hoặc tắt ghi log.
- 🕘 **Cài đặt > History** liệt kê các lần tải xong. Xóa một mục không xóa file đã tải.

## 🏷️ Phiên bản và changelog

🔄 Mỗi lần sửa mã hoặc cấu hình của app, tăng `versionCode` lên 1 và cập nhật `versionName` trong `app/build.gradle.kts`. Lịch sử phiên bản nằm ở `app/src/main/assets/changelog.md` (tiếng Việt) và `app/src/main/assets/changelog.en.md` (tiếng Anh), app hiển thị trong **Cài đặt > Tổng quan cập nhật**. Android chỉ cài đè bản mới khi `versionCode` cao hơn bản đang cài.

Tên phiên bản có dạng **X.Y.Z**: **X** là phiên bản lớn, tăng 1 khi Y đạt 10 (khi đó Y về 0); **Y** tăng 1 khi có tính năng mới (Z về 0); **Z** tăng 1 khi vá lỗi và thêm tính năng bổ sung nhỏ.

## 🧭 Cập nhật lớn

🔁 Mỗi lần cập nhật lớn (có tính năng mới hoặc thay đổi người dùng nhìn thấy) đều cập nhật README này và [README.md](README.md) trong cùng bản phát hành, để hai bản luôn khớp nhau.
