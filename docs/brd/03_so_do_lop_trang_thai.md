[← Mục lục](README.md)

## 3. Yêu cầu chức năng (tiếp)

### 3.6. Sơ đồ lớp

![Sơ đồ lớp phân hệ Phiên dịch](../hinh/brd/06_lop_phien_dich.png)

*Hình 3.56: Sơ đồ lớp phân hệ Phiên dịch*

`TranslateFragment` là lớp biên duy nhất của phân hệ và phụ thuộc vào bốn lớp điều khiển: `SignSession` cho camera và nhận dạng, `SignMatcher` cho khớp chữ offline, `GeminiClient` cho AI và `SpeechInput` cho giọng nói. `SignSession` chứa một `VslClassifier` dùng chung cả ứng dụng (quan hệ hợp thành 1-1). Ở chế độ đánh vần (UC24), `SignSession` dùng `FingerspellingSegmenter` và bộ `FingerspellingClassifier` dùng chung. `TranslateFragment` dùng `FingerspellingComposer` để nối chữ, sửa dấu và chuyển thành từ. Mẫu cá nhân nằm trong tệp riêng của ứng dụng. Ba thực thể `WORD_USAGE`, `DRAFT_MESSAGES` và `CUSTOM_SIGNS` là bảng SQLite trên máy.

![Sơ đồ lớp phân hệ Câu nhanh và Khẩn cấp](../hinh/brd/06_lop_cau_nhanh.png)

*Hình 3.57: Sơ đồ lớp phân hệ Câu nhanh và Khẩn cấp*

`QuickCardsFragment` thao tác thẻ qua `DbHelper` và hiển thị thẻ phóng to bằng `BigTextDialog`, lớp này dùng `Speaker` để đọc to. `EmergencyActivity` đọc, ghi bản trên máy của `EMERGENCY_CARD` (các khóa `em_*` trong SharedPreferences riêng của từng tài khoản), tự kiểm tra dữ liệu bằng `validateField` và gọi `sync` để đồng bộ bản Firestore qua `UserRepository`. Mất mạng thì phân hệ vẫn dùng được với bản trên máy.

![Sơ đồ lớp phân hệ Từ điển và Học](../hinh/brd/06_lop_hoc.png)

*Hình 3.58: Sơ đồ lớp phân hệ Từ điển và Học*

`LearnFragment` là điểm vào, mở năm màn hình con: chi tiết ký hiệu, luyện tập, quiz, dạy ký hiệu và thành tích. Các màn có ghi tiến độ đều đi qua `LearnTracker`, lớp này dùng quy tắc thuần trong `Learning` (chuỗi ngày, Leitner, huy hiệu) và ghi vào `SIGN_PROGRESS`, `DAILY`. `Reminders` đọc tiến độ để quyết định có nhắc học hay không.

![Sơ đồ lớp phân hệ Tài khoản và Nhật ký](../hinh/brd/06_lop_tai_khoan.png)

*Hình 3.59: Sơ đồ lớp phân hệ Tài khoản và Nhật ký*

`Account` đóng gói Firebase Authentication, còn `UserRepository` đóng gói Firestore. `AuthGate` mở `LoginActivity` khi thao tác cần tài khoản. Một `AUTH_USER` có tối đa một hồ sơ `USERS`, và mỗi hồ sơ sở hữu nhiều `CONVERSATIONS` (quan hệ hợp thành 1-N).

![Sơ đồ lớp các thực thể](../hinh/brd/06_lop_thuc_the.png)

*Hình 3.60: Sơ đồ lớp các thực thể*

Sơ đồ gom toàn bộ thực thể dữ liệu của hệ thống. Phía Firestore, `USERS` sở hữu `CONVERSATIONS`, `DAILY`, `SIGN_PROGRESS` và tối đa một `EMERGENCY_CARD`; mỗi hội thoại chứa từ 1 đến 300 `MESSAGE`. Phía SQLite, `SIGN_PROGRESS` và `WORD_USAGE` liên kết logic với `SIGNS` qua mã ký hiệu; các bảng còn lại độc lập.

### 3.7. Sơ đồ trạng thái

![Sơ đồ trạng thái của đoạn ký hiệu](../hinh/brd/07_tt_doan_ky_hieu.png)

*Hình 3.61: Sơ đồ trạng thái của đoạn ký hiệu*

Bộ cắt đoạn `VslSegmenter` chờ tay xuất hiện rồi chuyển sang ghi. Đoạn kết thúc khi mất tay 6 khung, đủ 150 khung hoặc tay giữ yên 18 khung. Đoạn có dưới 8 khung có tay bị loại, còn lại được phân loại, rồi bộ cắt đoạn quay về trạng thái chờ.

![Sơ đồ trạng thái của từ ứng viên](../hinh/brd/07_tt_tu_ung_vien.png)

*Hình 3.62: Sơ đồ trạng thái của từ ứng viên*

Sau khi phân loại, ứng viên đầu được tự nhận nếu thỏa BR-05, chờ người dùng chọn nếu có ứng viên từ 8% trở lên, hoặc bị bỏ nếu không nhận ra. Từ trong dải từ có thể bị người dùng xóa trước khi ghép câu. Ghép câu là trạng thái kết thúc bình thường của một từ.

![Sơ đồ trạng thái của hội thoại](../hinh/brd/07_tt_hoi_thoai.png)

*Hình 3.63: Sơ đồ trạng thái của hội thoại*

**Thiết kế mục tiêu UC03.** Hội thoại chuyển từ nháp sang chờ đồng bộ. Khi máy chủ chấp nhận, hội thoại trở thành bản đã đồng bộ. Khi ghi thất bại, bản nháp có thể khôi phục và thử lại theo cùng mã hội thoại. Bản đã đồng bộ có thể được tóm tắt và xóa.

![Sơ đồ trạng thái hộp ôn tập Leitner](../hinh/brd/07_tt_leitner.png)

*Hình 3.64: Sơ đồ trạng thái hộp ôn tập Leitner*

Ký hiệu mới vào hộp 1 và được ôn ngày hôm sau. Mỗi lần trả lời đúng, ký hiệu lên một hộp với khoảng ôn 2, 4, 7 rồi 15 ngày; trả lời sai thì về hộp 1. Từ hộp 3 trở lên ký hiệu được tính là đã thuộc.

![Sơ đồ trạng thái tài khoản](../hinh/brd/07_tt_tai_khoan.png)

*Hình 3.65: Sơ đồ trạng thái tài khoản*

**Thiết kế mục tiêu UC18.** Tài khoản đã đăng nhập cần xác thực lại trước khi bắt đầu xóa. Lỗi trong bước xóa Firestore hoặc Auth chuyển sang trạng thái xóa chưa hoàn tất. Người dùng có thể xác thực để tiếp tục phần còn lại. Chỉ khi cả hai bước được xác nhận thì tài khoản chuyển sang trạng thái đã xóa.

![Sơ đồ trạng thái AI trực tuyến](../hinh/brd/07_tt_ai.png)

*Hình 3.66: Sơ đồ trạng thái AI trực tuyến*

AI mặc định tắt. Lần bật đầu tiên phải qua trạng thái chờ đồng ý. Khi đã bật, AI chỉ sẵn sàng lúc có mạng; mất mạng thì ứng dụng dùng thuật toán offline cho tới khi có mạng trở lại.

---

[← Mục lục](README.md)
