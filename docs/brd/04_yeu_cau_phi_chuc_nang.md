[← Mục lục](README.md)

## 4. Yêu cầu phi chức năng

### 4.1. Bảo mật và xác thực

**Bảng 4.1: Yêu cầu bảo mật và xác thực**

| Mã | Yêu cầu | Hiện thực trong dự án |
|---|---|---|
| NFR-01 | Mỗi người dùng chỉ truy cập dữ liệu của chính mình | `firestore.rules`: `request.auth.uid == uid` cho mọi collection con của `users/{uid}` |
| NFR-02 | Máy chủ kiểm tra lại dữ liệu ghi từ client | Rules giới hạn tập khóa (`hasOnly`), kiểu, miền giá trị (mục tiêu 5/10/20, hộp 1–5, điểm 0–10.000, định dạng ngày) |
| NFR-03 | Khóa API không nằm trong ứng dụng phát hành | Khóa Gemini lưu bằng `defineSecret` ở Cloud Functions; khóa cá nhân chỉ dùng ở bản debug |
| NFR-04 | Chỉ ứng dụng hợp lệ gọi được Cloud Function | App Check Play Integrity ở bản release; `enforceAppCheck` trên `aiTask` và `deleteAccount` |
| NFR-05 | Chống lạm dụng chi phí AI và prompt injection | Prompt dựng phía máy chủ; chỉ 3 loại tác vụ; giới hạn kích thước; 60 lần/10 phút; kết quả `extract` lọc theo từ vựng |
| NFR-06 | Bảo vệ dữ liệu nhạy cảm trên máy | `allowBackup="false"`, `dataExtractionRules`; thẻ khẩn cấp và nháp không được sao lưu; khóa Nhật ký bằng sinh trắc học |
| NFR-07 | Máy dùng chung không lộ lịch sử | Đăng xuất xóa bộ nhớ đệm Firestore |
| NFR-08 | Quyền xóa dữ liệu của người dùng | Xóa tài khoản xóa toàn bộ dữ liệu máy chủ; xóa từng hội thoại; xóa dữ liệu đóng góp |
| NFR-09 | Không lưu hình ảnh người dùng | Chỉ xử lý landmark; dữ liệu đóng góp và ký hiệu tự dạy chỉ gồm tọa độ hoặc embedding |
| NFR-10 | Đồng ý rõ ràng trước khi gửi dữ liệu ra ngoài | AI tắt mặc định, có hộp đồng ý; đóng góp dữ liệu tắt mặc định và người dùng tự gửi file |

### 4.2. Hiệu năng

**Bảng 4.2: Yêu cầu hiệu năng**

| Mã | Yêu cầu | Hiện thực trong dự án |
|---|---|---|
| NFR-11 | Nhận dạng chạy thời gian thực trên điện thoại | Xử lý camera và suy luận trên luồng nền; LiteRT 2 luồng; mô hình 6,6 MB, nạp một lần và dùng chung |
| NFR-12 | Giao diện không bị chặn khi gọi mạng | Gọi Firebase và AI bất đồng bộ; callback trả về luồng giao diện |
| NFR-13 | Giới hạn thời gian chờ AI | Client: tổng 10 giây mỗi lần gọi REST; máy chủ: 12 giây mỗi lần gọi Gemini, hàm tối đa 30 giây |
| NFR-14 | Lưu dữ liệu không phụ thuộc mạng | Firestore offline persistence; `saveConversation` và cộng điểm không chờ máy chủ |
| NFR-15 | Đọc dữ liệu có giới hạn | Nhật ký 200 hội thoại; điểm ngày 400 ngày gần nhất |

### 4.3. Khả năng mở rộng và bảo trì

**Bảng 4.3: Yêu cầu khả năng mở rộng và bảo trì**

| Mã | Yêu cầu | Hiện thực trong dự án |
|---|---|---|
| NFR-16 | Cập nhật mô hình mà không mất dữ liệu người dùng | Từ điển đồng bộ theo dấu vân tay nhãn, giữ yêu thích (BR-10) |
| NFR-17 | Nâng cấp cơ sở dữ liệu an toàn | `DbHelper.onUpgrade` theo từng khối `if (oldV < n)`, không sửa khối cũ; hiện ở phiên bản 3 |
| NFR-18 | Mở rộng từ vựng không cần huấn luyện lại | Ký hiệu tự dạy bằng embedding (few-shot) |
| NFR-19 | Tách logic nghiệp vụ khỏi Android để kiểm thử | `Learning`, `SignMatcher`, `Account.validate*`, `EmergencyActivity.validateField` là hàm thuần, có unit test |
| NFR-20 | Tiền xử lý đồng nhất giữa huấn luyện và ứng dụng | `VslPreprocessParityTest` so khớp `VslLandmarks` (Java) với `vsl_common.py` |
| NFR-21 | Chạy được không cần Firebase thật | Bản debug tự nối Firebase Emulator; bản release thiếu cấu hình thì chạy offline |
| NFR-22 | Tương thích thiết bị cũ | `minSdk 24` (Android 7.0); tránh UPSERT vì SQLite trên Android 7–10 chưa hỗ trợ |

### 4.4. Giao diện và trải nghiệm người dùng

**Bảng 4.4: Yêu cầu giao diện và trải nghiệm**

| Mã | Yêu cầu | Hiện thực trong dự án |
|---|---|---|
| NFR-23 | Hai người dùng chung một thiết bị | Chia đôi màn hình, nửa trên xoay 180°; màn chính khóa hướng dọc |
| NFR-24 | Phản hồi không dựa vào âm thanh | Rung khi nhận từ và khi có lời mới; chữ lớn; tô đậm phần đã dịch |
| NFR-25 | Hỗ trợ chế độ sáng/tối | Chủ đề theo hệ thống, sáng hoặc tối; `values-night/colors.xml` |
| NFR-26 | Trợ năng | `contentDescription` cho nút và chip; còn cần bổ sung theo kế hoạch (Mục 6) |
| NFR-27 | Ngôn ngữ thân thiện | Thông báo lỗi tiếng Việt, nêu cách khắc phục |
| NFR-28 | Truy cập nhanh khi khẩn cấp | Nút SOS ở tab Câu nhanh; lối tắt màn hình chính |

### 4.5. Xử lý lỗi và độ tin cậy

**Bảng 4.5: Yêu cầu xử lý lỗi**

| Mã | Yêu cầu | Hiện thực trong dự án |
|---|---|---|
| NFR-29 | Mọi chức năng AI có đường dự phòng offline | Ghép câu offline, `SignMatcher`; lỗi AI không chặn luồng phiên dịch |
| NFR-30 | Lỗi cấu hình Firebase không làm sập phiên dịch | `Cloud.init` bắt `RuntimeException`; `AuthGate` báo không thể đăng nhập |
| NFR-31 | Không mất nội dung hội thoại khi ứng dụng bị tắt | Bảng `draft_messages` ghi từng câu ngay khi phát sinh |
| NFR-32 | Ứng dụng không sập khi thiếu tài nguyên mô hình | Lỗi đọc `vsl_labels.txt` hoặc `vsl_refs.bin` chỉ ghi log; lỗi nạp mô hình báo qua `onSessionError` |
| NFR-33 | Thông báo lỗi nhận dạng giọng nói cụ thể | `SpeechInput` ánh xạ từng mã lỗi sang hướng dẫn |
| NFR-34 | Quyền bị từ chối vĩnh viễn vẫn có lối khắc phục | `AppSettings.open` mở trang cài đặt ứng dụng |

---

[← Mục lục](README.md)
