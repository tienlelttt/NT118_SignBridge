# Biên bản kiểm tra bản tích hợp SignBridge

Thời điểm lập biên bản thực tế: 2026-12-05T00:08:17+07:00 (Asia/Ho_Chi_Minh). Ngày metadata commit của lịch nhập không phải thời gian chạy kiểm tra.

## Android

- Thư mục chạy: bản tích hợp cách ly, SignBridge/.
- JAVA_HOME của tiến trình: C:\Users\Admin\.jdks\jdk-21.0.13.1+2; không đổi cấu hình JDK toàn máy.
- Lệnh: `.\gradlew testDebugUnitTest assembleDebug`.
- Kết quả thực tế: **BUILD SUCCESSFUL in 1m 25s**, **49 actionable tasks: 49 executed**; thân test được chạy, không phải chỉ dùng kết quả UP-TO-DATE.
- XML JUnit: **25 test, 0 thất bại, 0 lỗi, 0 bỏ qua**.
- APK debug: app/build/outputs/apk/debug/app-debug.apk, 84098592 byte; không commit APK.
- SHA-256 APK: `607243b32b0d52b096764286943b5d13ae872363985302cdf348b965c775faa3`.
- Có cảnh báo API deprecated và một số thư viện native không được strip; Gradle vẫn hoàn tất. Không dùng kết quả này để kết luận tốc độ hay độ chính xác camera.

## Backend

- Lệnh: `npm test` trong firebase/functions của bản tích hợp.
- Kết quả thực tế: **3 test đạt, 0 thất bại**, dùng node --test test/unit.test.js.
- Node trên máy kiểm tra: v24.16.0; cấu hình triển khai/CI của project khai báo Node 22. Không thay Node toàn máy trong lần nhập mã này.
- Chưa chạy Firebase Emulator tests trong phiên này; bộ phụ thuộc Emulator chưa được cài ở bản cách ly. Không coi unit test prompt là xác nhận Firestore/Functions thật.

## Đối chiếu nguồn và Git

- Nội dung mã Android, test hiện có, pipeline ML, asset mô hình, code Firebase và lockfile giữ nguyên snapshot 1ab8b3b. Riêng gradlew được đặt mode 100755 để workflow Linux thực thi được; nội dung script không đổi.
- Tài liệu phân công/Git, kế hoạch kiểm thử, rà soát tĩnh và báo cáo được cập nhật theo kế hoạch đã duyệt; nội dung hướng dẫn cũ được điều chỉnh ở phần ghi rõ trong bảng commit.
- Main và object README 90e251ecf61bbddfad02895ca256a6919e2be0a2 giữ nguyên. Phép kiểm tra lịch sử, Author/Committer, số commit và danh sách nhánh được thực hiện riêng trước push.

## Chưa kiểm chứng trên thiết bị thật

Chưa thử nhận dạng 30 từ ở ba điều kiện ánh sáng, ngưỡng tự nhận, micro có/không có mạng, độ trễ và hiệu năng điện thoại. Chưa thử Firebase thật vì chưa có google-services.json từ thành viên backend. N-01/N-02/N-08 vẫn là tồn đọng, không nhận đã sửa.

## Dấu thời gian XML JUnit gốc

| Test suite | Timestamp ghi trong XML |
|---|---|
| com.signbridge.ai.GeminiClientTest | 2026-12-04T17:03:44.653Z |
| com.signbridge.CoreLogicTest | 2026-12-04T17:03:44.595Z |
| com.signbridge.data.ContributionTest | 2026-12-04T17:03:55.777Z |
| com.signbridge.data.LearningTest | 2026-12-04T17:03:55.817Z |
| com.signbridge.ml.VslPreprocessParityTest | 2026-12-04T17:03:55.828Z |
| com.signbridge.ui.history.EmergencyValidationTest | 2026-12-04T17:03:56.182Z |
