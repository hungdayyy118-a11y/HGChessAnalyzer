# HG Chess Analyzer 1.0

Ứng dụng Android **native** (Kotlin + Jetpack Compose + Material 3) phân tích cờ vua bằng **Stockfish chạy local (ARM64, UCI)**. Không WebView, không API ngoài, không xin quyền nào, dùng được offline.

## Trạng thái thật của dự án

Mã nguồn được viết trong môi trường **không có Gradle/Android SDK/mạng**, nên **CHƯA được biên dịch hay chạy thử**.
Có thể còn lỗi biên dịch nhỏ cần sửa khi build lần đầu — gửi log lỗi để sửa tiếp.
Các bước kiểm thử 1–8 trong đề bài (khởi động, bàn cờ, Stockfish, phân tích, PGN, chuyển màn hình) **chưa được xác nhận trên thiết bị**.

## Build APK (khuyến nghị: GitHub Actions — Termux không có aapt2 cho ARM)

1. Tạo repo GitHub, đẩy toàn bộ thư mục này lên nhánh `main` (từ Termux: `git init && git add . && git commit -m init && git remote add origin ... && git push -u origin main`).
2. Vào tab **Actions → Build APK** (tự chạy khi push, hoặc bấm *Run workflow*).
3. Workflow sẽ: tải Stockfish ARM64 (`scripts/fetch_stockfish.sh`) → chạy unit test → `gradle assembleDebug`.
4. Tải artifact **HGChessAnalyzer-debug-apk** ở cuối trang run, giải nén, cài `app-debug.apk` (bật "cài từ nguồn không rõ").

Unit test (`ChessTest`) kiểm tra luật cờ bằng perft (nhập thành, bắt tốt qua đường, phong cấp), PGN, phân tích dòng `info` của UCI và phân loại nước đi. Bước test đặt `continue-on-error` để lỗi test không chặn việc tạo APK.

## Build cục bộ
```
bash scripts/fetch_stockfish.sh      # đặt libstockfish.so vào app/src/main/jniLibs/arm64-v8a/
gradle wrapper --gradle-version 8.9  # tạo gradlew + gradle-wrapper.jar (chưa có sẵn trong zip)
./gradlew assembleDebug
```
Yêu cầu JDK 17, Android SDK 35.

## Cách Stockfish được tích hợp
Binary chính thức `stockfish-android-armv8` được đổi tên thành `libstockfish.so` trong `jniLibs/arm64-v8a`, cài đặt cùng APK (`useLegacyPackaging = true`) rồi chạy như tiến trình con từ `nativeLibraryDir` (`engine/Engine.kt`), giao tiếp UCI qua stdin/stdout. Nếu thiếu binary (ví dụ thiết bị không phải ARM64), app báo lỗi rõ ràng thay vì crash.
Stockfish là GPLv3 → app này cần giữ giấy phép tương thích GPLv3 nếu phát hành.
Script thử tag `sf_17.1`, rồi `sf_17`, cuối cùng biên dịch từ mã nguồn bằng NDK; tên asset/tag chưa được kiểm chứng trực tiếp.

## Tính năng đã triển khai (theo mã nguồn)
- Home, Analysis, Game Review, History, Settings; dark theme xanh đen + tím/cyan; 3 chủ đề; Việt/Anh; splash + icon adaptive.
- Bàn cờ Canvas: chạm chọn/đi quân, nước hợp lệ, ô vừa đi, hiệu ứng trượt quân, ô chiếu, lật bàn, phong cấp có hộp chọn, âm thanh tổng hợp.
- Luật cờ qua `chesslib` (chiếu, chiếu hết, hòa, nhập thành, bắt tốt qua đường, phong cấp).
- Stockfish MultiPV 2: điểm, nước tốt nhất, biến chính, thanh đánh giá, mũi tên Best Move.
- Phân loại 9 loại nước đi bằng so sánh vị trí trước/sau (win% kiểu Lichess); Accuracy mỗi bên; biểu đồ toàn ván (chạm để nhảy); khoảnh khắc quyết định.
- PGN: nhập (dán/chọn file), xuất (chia sẻ/lưu file/sao chép, kèm `[%eval]`); FEN: nhập/sao chép; lịch sử lưu offline.

## Hạn chế đã biết
- **Book**: chỉ ~50 dòng khai cuộc nhúng sẵn, không phải toàn bộ ECO.
- **Brilliant/Great**: heuristic (hy sinh vật chất ≥3 điểm mà thế cờ vẫn tốt; nước duy nhất tốt hơn nước thứ hai ≥12% win). Không đồng nhất với Chess.com.
- **Position Setup**: nhập bằng FEN, chưa có trình chỉnh sửa quân trên bàn cờ.
- PGN nhiều ván: chỉ mở ván đầu; biến phân trong PGN bị bỏ qua.
- Hòa do lặp thế chỉ nhận ra khi đi trong app; phân tích engine không xét lặp thế.
- Quân cờ dùng ký tự Unicode (♔…♟); thiết bị thiếu font ký hiệu cờ sẽ hiện ô vuông.
- Chỉ debug APK, chưa có ký release.
