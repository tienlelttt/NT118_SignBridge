# Phân công SignBridge — repo nộp

Phân công này đã được chủ dự án duyệt, thay cho bảng chia nhánh cũ. Repo: https://github.com/tienlelttt/NT118_SignBridge. Mã ứng dụng tích hợp trên develop; main chỉ nhận bản cuối khi chủ dự án chốt.

| Thành viên | Frontend | Backend / xử lý |
|---|---|---|
| Thùy Trang (ThorBietBay001) | feature/translate-ui, feature/quickcards-ui: Phiên dịch, Câu nhanh, Khẩn cấp, Dạy ký hiệu | feature/hand-tracking, feature/speech-ai: MediaPipe, phân đoạn, suy luận, giọng nói, SignMatcher, hình động, Gemini client và Functions |
| Thanh Tiền (tienlelttt) | feature/learn-ui, feature/history-ui: Từ điển, Học, Tài khoản, Nhật ký, Cài đặt | feature/database, feature/model-training: SQLite, Auth, Firestore/rules, đồng bộ, pipeline Python và asset mô hình |

Mỗi người có 24 commit module frontend và 24 commit backend/xử lý trong lịch nhập mã được duyệt. Tính tài liệu, tích hợp, commit nền và README đã có: Trang 58, Tiền 59. Danh sách từng file/hunk nằm trong KE_HOACH_REPO_NOP.md; đây là cấu trúc nhập mã hiện có, không thay thế nhật ký tiến độ thực tế.

## Ranh giới file

- Trang: ml/ Java; speech/; ai/GeminiClient; SignMatcher; HandOverlayView; SignAnimationView; ui/translate; ui/cards; EmergencyActivity; TeachSignActivity; layout tương ứng; firebase/functions/index.js, prompts.js, package.json, package-lock.json, test/unit.test.js; test nhận dạng/giọng nói theo kế hoạch.
- Tiền: các lớp data còn lại; ui/learn trừ TeachSignActivity; ui/account; ui/history trừ EmergencyActivity; PrivacyActivity; HeatmapView; MainActivity và SignBridgeApp; firebase config/rules/indexes và test/emulator.test.js; SignBridge/ml trừ test_gemini.py; asset vsl_model/vsl_labels/vsl_refs; test dữ liệu/học/tài khoản theo kế hoạch.
- Ngoại lệ đã thống nhất: Trang nhập khung cấu hình dùng chung ở N01; các cập nhật cấu hình dùng chung tiếp theo do Tiền phụ trách qua feature/vsl-production và được người kia review. Không tạo thêm nhánh ngoài 12 nhánh đã chốt.
- docs dùng chung lịch sử nối tiếp: Trang viết kế hoạch kiểm thử, biên bản bảo mật và chương phiên dịch/kiểm thử; Tiền viết BRD/UML, tài liệu Git, tổng hợp báo cáo. Feature/vsl-production chứa CI, kiểm tra tích hợp của cả hai.

## Quy tắc làm việc

1. Nhánh module và docs mở PR vào develop. Người còn lại review; người có quyền có thể merge sau khi đáp ứng checks và review.
2. Giữ các nhánh sau merge. Không tự merge develop vào main; không push/force-push main.
3. Commit nhỏ, đúng thay đổi thực tế; không tạo lỗi giả, commit rỗng hoặc merge vòng để tăng số lượng. Không thêm dòng ghi công công cụ vào metadata/message.
4. Metadata lịch nhập 01/11–04/12 là ngoại lệ riêng đã được chủ dự án duyệt. Các công việc phát sinh tiếp theo dùng giờ thực tế. Thời gian kiểm tra, push và review luôn được ghi đúng lúc thực hiện.
5. Không commit google-services.json, khóa API, keystore, local.properties hoặc sản phẩm build. Gemini key cá nhân chỉ nhập trong app debug; release dùng đường gọi máy chủ khi được cấu hình.
6. Trước khi hoàn tất thay đổi Android, chạy `.\gradlew testDebugUnitTest assembleDebug` bằng JDK 21. Kết quả điện thoại thật chỉ được ghi sau khi đã thử thật.

## Việc còn cần kiểm chứng

Nhận dạng và ngưỡng trên điện thoại ARM thật; micro có/không có mạng; hiệu năng; đồng bộ qua Firebase thật khi nhận cấu hình từ Tiền; N-01/N-02/N-08 của BRD. Việc nhập lịch sử không tự xử lý các tồn đọng này.
