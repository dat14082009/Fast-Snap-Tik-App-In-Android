# Lịch sử phiên bản

Quy ước: mỗi lần sửa bất kỳ thứ gì trong app đều phải nâng `versionCode` (cộng 1) và `versionName`
trong `app/build.gradle.kts`, rồi ghi một mục ở đây (file này nằm trong `assets` để màn "Tổng quan cập nhật" đọc trực tiếp). Sửa lỗi thì tăng số cuối, thêm tính năng thì
tăng số giữa. Android chỉ cài đè lên bản cũ khi `versionCode` mới lớn hơn `versionCode` đang cài.

## 2.0.0 (versionCode 19)

- Đổi cách đánh số phiên bản X.Y.Z: X là phiên bản lớn; Y là tính năng mới, và khi Y đạt 10 thì X tăng lên 1 còn Y về 0;
  Z là vá lỗi và tính năng bổ sung nhỏ. Bản này là 2.0.0 (trước đây ghi là 1.10.0).

- Hiệu ứng trang trí rơi khi đang tải (bật "Hiệu ứng nâng cao"): theme Trắng có 51 cánh chim vàng, theme Đen có 30 vệt
  sao băng, rơi chéo xuống bên phải theo góc -30 độ, mờ dần vào và mờ dần ra.
- Các mảnh rơi phủ rộng bằng chiều ngang màn hình, nằm phía sau các bóng; mờ đi khi tải xong và không hiện khi hoạt ảnh
  của hệ thống bị tắt.
- Chỉ vẽ trong lúc tải, không làm vẽ lại cả màn hình ở mỗi khung hình. Hiệu năng chưa được đo trên máy thật.
- Thêm 9 kiểm thử: đường rơi, độ mờ, số lượng, khoảng giá trị và hình cánh chim theo tài liệu thiết kế.

## 1.9.0 (versionCode 17)

- Đuôi sao chổi: mỗi bóng đã qua giai đoạn của nó để lại một vệt phía sau, dài hơn khi bóng quay nhanh (tối đa 188),
  mờ dần và mảnh dần về cuối. Bóng đang là nhãn (giai đoạn hiện tại) không có đuôi. Kiểu tối có thêm ánh neon quanh đuôi.
- Hiệu ứng hòa tan: lõi và các bóng chảy vào nhau như chất lỏng khi tách khỏi lõi lúc bắt đầu và khi cuộn vào lõi lúc
  xong. Cần Android 12 trở lên; máy Android 10 và 11 vẫn có các bóng nhưng không dính vào nhau.
- Lúc bắt đầu tải, các bóng rời lõi lần lượt từng bóng một thay vì có sẵn trên vòng quay. Quầng sáng và chữ nằm ngoài
  lớp hòa tan để không bị nhòe.
- Thêm 12 kiểm thử: độ dài và hình dạng đuôi so với công thức thiết kế, giới hạn độ dài đuôi, thứ tự các bóng rời lõi,
  số liệu và điều kiện phiên bản của bộ lọc hòa tan.

## 1.8.0 (versionCode 16)

- Hoạt ảnh loading có hai kiểu theo theme. Theme Trắng (kiểu sáng): lõi và bóng chưa tới màu xám, bóng đổ mềm, lõi
  chuyển từ xám sang vàng khi tải xong. Theme Đen (kiểu tối): lõi trắng có quầng sáng, bóng chưa tới màu xám nhạt, mỗi
  bóng phát sáng neon theo màu riêng.
- Số phần trăm trong lõi luôn đọc được ở cả hai kiểu, kể cả khi lõi chuyển vàng (độ tương phản đo được từ 4,5:1 trở lên).
- Quầng sáng và bóng đổ vẽ bằng các lớp mờ dần xếp chồng, không cần làm mờ thật, nên chạy được trên mọi phiên bản
  Android. Chưa làm các hiệu ứng trang trí (cánh chim rơi ở kiểu sáng, vệt sao băng ở kiểu tối).
- Thêm 5 kiểm thử: màu và cờ neon của hai kiểu theo đúng tài liệu thiết kế, chọn kiểu theo độ sáng của theme, độ rõ của chữ
  trên lõi và hình dạng của quầng sáng.

## 1.7.0 (versionCode 15)

- Hoạt ảnh loading mới khi tải xuống, bật bằng công tắc "Hiệu ứng nâng cao": một lõi trắng ở giữa và 5 bóng màu chạy trên
  hai vòng quay ngược chiều. Mỗi bóng là một giai đoạn thật của app (Chuẩn bị, Lấy dữ liệu, Đang tải, Xử lý, Hoàn tất):
  giai đoạn đã qua có màu, giai đoạn hiện tại biến thành nhãn, và phần trăm tải thật hiện trong lõi.
- Khi tải xong, các bóng cuộn vào lõi rồi biến mất sau khoảng hai giây.
- Tắt "Hiệu ứng nâng cao" thì giữ thanh tiến trình như trước; tắt hoạt ảnh của hệ thống thì các bóng đứng yên. Trên nền
  sáng, bóng chưa tới dùng màu xám đậm hơn, và nhãn dùng chữ tối hoặc trắng tùy độ tương phản để luôn đọc được.
- Thêm 15 kiểm thử: vị trí và chuyển động của các bóng theo công thức thiết kế, biến hình thành nhãn, tiến trình theo
  giai đoạn thật, và độ tương phản.

## 1.6.1 (versionCode 14)

- Sửa lỗi build với KSP 2 và Room: hàm `deleteById` của DAO Lịch sử nay trả về số dòng đã xóa thay vì không trả gì,
  tránh lỗi "unexpected jvm signature V". Hành vi xóa trong Lịch sử không đổi.
- Thêm kiểm thử chặn lỗi quay lại: báo lỗi nếu có hàm suspend trong DAO không có kiểu trả về.

## 1.6.0 (versionCode 13)

- Thêm công tắc "Hiệu ứng nâng cao" ở cuối Cài đặt. Bật: màn Giới thiệu có nền khối màu chuyển động (4 khối màu mềm, mỗi
  khối một chu kỳ riêng nên không bao giờ lặp lại giống nhau) và thẻ kính mờ. Tắt: màn Giới thiệu đơn giản như trước.
- Xóa theme Vàng-trắng, chỉ còn Trắng và Đen. Người đang dùng Vàng-trắng được tự chuyển sang Trắng.
- Hiệu ứng tôn trọng cài đặt tắt hoạt ảnh của hệ thống Android: khi hoạt ảnh hệ thống tắt, nền đứng yên.
- Thêm 13 kiểm thử: hình học các khối màu theo đúng số liệu thiết kế, độ mờ dần ở mép, độ rõ chữ trên thẻ kính, và việc
  chuyển theme cũ sang Trắng.

## 1.5.1 (versionCode 12)

- Thêm watermark bản quyền ở cuối mọi tệp mã Kotlin của app (chủ sở hữu: Stone; người viết: Claude). Đây chỉ là
  chú thích, không thay đổi logic, không ảnh hưởng đến cách trích xuất và tải video.
- Thêm kiểm thử bảo đảm mọi tệp mã mới đều có watermark.

## 1.5.0 (versionCode 11)

- Nhận diện ảnh động (live photo) trong bài đăng Douyin: mỗi ảnh có clip ngắn đi kèm được đánh dấu "Ảnh động" và có
  nút "Tải ảnh động" để lưu clip dạng MP4. Cấu trúc dữ liệu này chưa kiểm chứng với bài đăng thật; nếu không nhận ra,
  dòng log của bài đăng cho biết có bao nhiêu ảnh động và có video hay không.
- Chọn một số ảnh để tải: ô chọn ở từng ảnh, nút "Chọn tất cả" và "Bỏ chọn", nút "Tải các ảnh đã chọn". Chỉ dùng
  trong app; chế độ tải nền giữ nguyên quy tắc cũ.
- Tách âm thanh tự động: mục "Âm thanh" được thay bằng "Tách âm thanh (M4A)", luôn dùng được khi có video. App tải
  luồng video nhẹ nhất rồi sao chép luồng AAC sang tệp .m4a, không mã hóa lại nên nhanh và giữ nguyên chất lượng. Nếu
  video không có âm thanh dùng được thì app dùng liên kết nhạc riêng (nếu bài đăng có).
- Bài đăng ảnh có kèm video hoặc nhạc: hiện thêm mục "Tải khác từ bài đăng này" để tải video và âm thanh. Ở chế độ tải
  nền, bài đăng ảnh có sẵn video sẽ tải video đó.
- Thêm 20 kiểm thử cho mã tùy chọn, chọn ảnh, ảnh động, luồng âm thanh và cách đọc ảnh động của Douyin.

## 1.4.1 (versionCode 10)

- Sửa lỗi build với KSP 2: bật `room.generateKotlin` để Room tạo mã Kotlin, tránh lỗi "name clash ... have the same
  erasure" ở các hàm suspend của DAO.
- Thêm mục "Lỗi thường gặp khi build" vào README: JDK 17 trở lên, đường dẫn Android SDK không có ký tự có dấu,
  và cách giải nén sạch khi cập nhật để không còn file cũ.

## 1.4.0 (versionCode 9)

- Thêm mục "Ngôn ngữ" trong Cài đặt với đúng hai lựa chọn: Tiếng Việt và English. Lần đầu mở app, giao diện theo
  ngôn ngữ hệ thống (nếu không phải tiếng Việt thì dùng English) và được ghi nhớ. Đổi ngôn ngữ có hiệu lực ngay,
  không cần khởi động lại; thông báo và lịch sử cập nhật cũng đổi theo.
- Toàn bộ chữ trong giao diện được chuyển sang tài nguyên chuỗi. Thông báo lỗi, nhãn tùy chọn tải và trạng thái
  được dịch theo ngôn ngữ đang chọn.
- Mã nguồn phía sau (trích xuất, tải, log) được viết lại bằng tiếng Anh: thông báo lỗi, nhật ký và chú thích.
  Dòng log mới sẽ bằng tiếng Anh, còn log cũ giữ nguyên.
- Thêm kiểm thử: chính sách ngôn ngữ lần đầu mở app, ánh xạ lỗi, và việc hai file chuỗi (Việt, Anh) cũng như
  hai file changelog luôn khớp nhau.

## 1.3.4 (versionCode 8)

- Sửa nhận diện link Douyin: bỏ phần mã thừa dính liền sau link trong đoạn văn bản chia sẻ (ví dụ ":6pm q@E.hb ..."),
  tránh làm link bị hỏng. Có kiểm thử cho đúng đoạn chia sẻ thật và cho trường hợp dính liền.
- Sắp xếp lại mã nguồn theo nền tảng: extractor/tiktok, extractor/douyin, extractor/web. Đổi tên các lớp trích xuất cho
  dễ hiểu: TikTokWebViewExtractor, TikTokHttpExtractor, DouyinWebViewExtractor. Không thay đổi hành vi của app.
- Thêm tài liệu docs/ARCHITECTURE.md (tiếng Anh) kèm sơ đồ luồng hoạt động (docs/architecture-flow.png).

## 1.3.3 (versionCode 7)

- Nâng công cụ build: Android Gradle Plugin 9.2.1, Gradle 9.4.1, Kotlin và Compose compiler 2.3.10,
  KSP 2.3.10, Compose BOM 2026.04.01. Kotlin được tích hợp sẵn trong AGP 9 nên đã bỏ plugin
  `org.jetbrains.kotlin.android`.
- Chưa nâng: Room, WorkManager, DataStore và lifecycle (giữ phiên bản hiện tại), OkHttp 4 và Coil 2
  (phiên bản mới là bản lớn có thay đổi API, sẽ làm riêng).

## 1.3.2 (versionCode 6)

- Cập nhật cấu hình build: thay `kotlinOptions` (đã lỗi thời từ Kotlin 2.0) bằng `compilerOptions`; đưa cấu hình
  bộ nhớ Gradle thân thiện với máy ít RAM vào dự án (`-Xmx1280m`, Serial GC, tối đa 2 worker).
- Chuyển kiểm thử sang chuẩn Gradle (`app/src/test`, JUnit 4) với assertion thật sự: `./gradlew test` chạy được và
  CI chạy kiểm thử trước khi build. Có thêm kiểm thử đảm bảo phiên bản trong `build.gradle.kts` luôn khớp với changelog.

## 1.3.1 (versionCode 5)

- Giảm dung lượng icon ứng dụng (từ khoảng 240 KB xuống 133 KB) bằng cách nén bảng màu; hình hiển thị không đổi.

## 1.3.0 (versionCode 4)

- Thêm mục "Hỏi Chia Sẻ Link" trong Cài đặt: dòng "Chọn cách chia sẻ" với ba lựa chọn "Hỏi lại",
  "Tải nền" và "Mở App", kèm mô tả. Lần đầu chia sẻ link, app hỏi một lần và nhớ lựa chọn làm mặc định;
  chọn "Hỏi lại" thì app hỏi ở mọi lần chia sẻ. Nhấn giữ bánh răng vẫn đổi chế độ như trước.
- Bài ảnh ở chế độ tải nền: nếu bài chỉ có một ảnh thì tự tải xuống; nếu có nhiều ảnh thì hiện thông báo
  để bạn mở app chọn ảnh (link đã được dán và xử lý sẵn).
- Bộ kiểm thử được đưa vào dự án (thư mục dev-tests) để không bị mất khi đổi máy.

## 1.2.0 (versionCode 3)

- Đổi tên ứng dụng thành "Fast Snap Tik" và thay icon mới (khung bo góc, nhân vật).
- Thêm mục "Log" trong Cài đặt: ghi lại các bước trích xuất, tải và lỗi để dễ tìm nguyên nhân.
  Có lọc theo mức (Lỗi, Cảnh báo, Thông tin), chia sẻ, xóa và công tắc bật/tắt. Cookie, nội dung
  trang và tham số theo dõi trong link không bao giờ được ghi.
- App tự ghi lại sự cố khi bị dừng bất ngờ để xem lại trong Log.
- Thêm mục "Tổng quan cập nhật" trong Cài đặt: xem phiên bản đang dùng và lịch sử thay đổi.
  Sau khi cập nhật lên phiên bản mới, app hiện một lần thông báo những điểm mới.

## 1.1.0 (versionCode 2)

- Tải ảnh từ bài đăng dạng ảnh của TikTok và Douyin: tải từng ảnh hoặc tải tất cả, lưu vào
  `Pictures/TikTokSave`. Giữ nguyên định dạng gốc nếu Android đọc được, nếu không thì chuyển sang JPEG.
- Khi link là bài ảnh, các nút cấu hình video được thay bằng nút tải ảnh. Chế độ chia sẻ B (tải ngầm)
  gặp bài ảnh thì tải tất cả ảnh.
- Hỗ trợ tải video Douyin (WebView, không có thuật toán ký).
- Trích xuất TikTok bằng WebView trước, OkHttp dự phòng; đọc được cả trang máy tính và trang điện thoại
  (`webapp.reflow.video.detail`).
- Màn Xác minh và nút "Mở trang để xem" khi TikTok hoặc Douyin đòi xác minh hoặc không đọc được dữ liệu.
- Thông báo lỗi kèm chẩn đoán (mã HTTP, tên khóa dữ liệu, địa chỉ trang).
- Thông báo tiến trình đổi thành "Đang tải video".

## 1.0.0 (versionCode 1)

- Bản đầu tiên: tải video TikTok không dấu chìm, tùy chọn 720p/1080p/tối đa và âm thanh,
  chia sẻ từ TikTok (chế độ A và B), 3 giao diện, lịch sử tải.
