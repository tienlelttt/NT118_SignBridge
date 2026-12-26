[← Mục lục](README.md)

## 5. Mô hình dữ liệu

### 5.1. Tổng quan lưu trữ

**Bảng 5.1: Các kho dữ liệu**

| Kho | Vị trí | Phạm vi | Nội dung |
|---|---|---|---|
| SQLite `signbridge.db` (phiên bản 4) | Thiết bị | Không gắn tài khoản | Từ điển, câu nhanh, nháp hội thoại, ký hiệu tự dạy, tần suất từ, mẫu đóng góp, metadata |
| SQLite `pending_conversations` | Thiết bị | Gắn `uid` đăng nhập | Bản chụp nội dung, mã hội thoại, tên, thời điểm tạo, ID nháp cuối và trạng thái thất bại |
| SharedPreferences | Thiết bị | Không gắn tài khoản, trừ thẻ khẩn cấp (tệp `emergency_<uid>`) | Cài đặt, đồng ý AI, bản trên máy của thẻ khẩn cấp (`em_*`), mã đóng góp ẩn danh |
| Cloud Firestore | Máy chủ, có đệm trên máy | Gắn `uid` | Hồ sơ học tập, hội thoại, điểm theo ngày, tiến độ từng ký hiệu, thẻ khẩn cấp |
| Firestore `rateLimits` | Máy chủ | Chỉ Admin SDK | Bộ đếm giới hạn tần suất AI |
| Tệp nội bộ `files/fingerspelling_personal.bin` | Thiết bị | Không gắn tài khoản | Đặc trưng của các lượt đánh vần đã xác nhận, tối đa ba mẫu mỗi chữ |
| Assets | Gói ứng dụng | Chỉ đọc | `vsl_model.tflite`, `vsl_labels.txt`, `vsl_refs.bin`, `hand_landmarker.task`, `pose_landmarker_lite.task`, `fingerspelling_model.bin`, `privacy_vi.txt` |

### 5.2. Từ điển dữ liệu SQLite

**Bảng 5.2: Bảng `signs` – Từ điển VSL**

| Trường | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | INTEGER | PK, AUTOINCREMENT | Khóa nội bộ |
| code | TEXT | NOT NULL, UNIQUE | Nhãn của mô hình, mã ổn định |
| phrase | TEXT | NOT NULL | Từ hiển thị, viết hoa chữ đầu |
| topic | TEXT | NOT NULL | Chủ đề suy ra từ nhãn (`Topics.of`) |
| keywords | TEXT | Có thể rỗng | Từ khóa, đồng nghĩa phân tách bằng dấu phẩy |
| verified | INTEGER | NOT NULL, mặc định 0 | 1 = đã kiểm định trên người ký lạ |
| favorite | INTEGER | NOT NULL, mặc định 0 | 1 = yêu thích |

**Bảng 5.3: Bảng `quick_cards` – Câu nhanh**

| Trường | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | INTEGER | PK, AUTOINCREMENT | Khóa |
| text | TEXT | NOT NULL; 1–200 ký tự (kiểm tra ở giao diện) | Nội dung câu |
| category | TEXT | NOT NULL | Một trong 5 nhóm của `Topics.CARDS` |
| emoji | TEXT | Có thể rỗng; mặc định giao diện "💬" | Biểu tượng |
| is_default | INTEGER | NOT NULL, mặc định 0 | 1 = thẻ mặc định, khôi phục được |

**Bảng 5.4: Bảng `draft_messages` – Nháp hội thoại**

Nháp thuộc thiết bị. Khi lưu vào Nhật ký, ứng dụng tạo bản chụp có mã hội thoại riêng trong `pending_conversations`. WorkManager đợi có mạng và xác nhận lưu theo mã này. SQLite dọn nháp đến ID cuối của lần lưu sau khi máy chủ xác nhận và giữ các câu mới hơn.

| Trường | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | INTEGER | PK, AUTOINCREMENT | Thứ tự câu |
| from_deaf | INTEGER | NOT NULL | 1 = người khiếm thính, 0 = người nghe |
| text | TEXT | NOT NULL | Nội dung |
| time | INTEGER | NOT NULL | Thời điểm (epoch ms) |

**Bảng 5.5: Bảng `custom_signs` – Ký hiệu tự dạy**

| Trường | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | INTEGER | PK, AUTOINCREMENT | Khóa |
| phrase | TEXT | NOT NULL, có chỉ mục `idx_custom_phrase`; tối đa 40 ký tự (giao diện) | Tên ký hiệu; nhiều dòng cùng tên = nhiều mẫu |
| embedding | BLOB | NOT NULL | 256 số float32 little-endian |
| created_at | INTEGER | NOT NULL | Thời điểm tạo (epoch ms) |

**Bảng 5.6: Bảng `word_usage` – Tần suất dùng từ**

| Trường | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| code | TEXT | PK | Mã ký hiệu (tham chiếu logic tới `signs.code`) |
| count | INTEGER | NOT NULL, mặc định 0 | Số lần dùng |
| last_used | INTEGER | NOT NULL, mặc định 0 | Lần dùng gần nhất (epoch ms) |

**Bảng 5.7: Bảng `contrib_samples` – Mẫu đóng góp**

| Trường | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| id | INTEGER | PK, AUTOINCREMENT | Khóa |
| label | TEXT | NOT NULL | Nhãn (mã ký hiệu hoặc tên tự dạy) |
| source | TEXT | NOT NULL | `practice` hoặc `teach` |
| frames | INTEGER | NOT NULL | Số khung |
| data | BLOB | NOT NULL | frames × điểm × 3 số float32; NaN = không thấy |
| created_at | INTEGER | NOT NULL | Thời điểm ghi (epoch ms) |

**Bảng 5.8: Bảng `meta` – Metadata**

| Trường | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| key | TEXT | PK | Tên khóa (hiện dùng `dict_version`) |
| value | TEXT | Có thể rỗng | Giá trị |

### 5.3. Từ điển dữ liệu Firestore

**Bảng 5.9: Tài liệu `users/{uid}` – Hồ sơ học tập**

| Trường | Kiểu | Ràng buộc (rules) | Mô tả |
|---|---|---|---|
| uid (mã tài liệu) | string | = `request.auth.uid` | Khóa, trùng uid Firebase Auth |
| goal | int | thuộc {5, 10, 20} | Mục tiêu điểm mỗi ngày |
| practicePasses | int | 0–1.000.000 | Số bài luyện camera đạt |
| perfectQuizzes | int | 0–1.000.000 | Số lượt quiz 10/10 |
| quizBest | int | -1–10 | Kỷ lục quiz; -1 = chưa có |

**Dấu khóa xóa tài khoản.** Firestore giữ `accountDeletions/{uid}` với duy nhất trường `requested = true`. Dấu khóa được giữ sau khi xóa tài khoản để token đã cấp trên thiết bị khác không thể tạo lại dữ liệu người dùng. Tài liệu chỉ có UID trong đường dẫn, không chứa hồ sơ, hội thoại, tiến độ hoặc thẻ khẩn cấp. Trên máy lưu trạng thái yêu cầu theo UID để hiển thị **Tiếp tục xóa**.

**Bảng 5.10: Tài liệu `users/{uid}/conversations/{cid}` – Hội thoại**

| Trường | Kiểu | Ràng buộc (rules) | Mô tả |
|---|---|---|---|
| cid (mã tài liệu) | string | Tự sinh | Khóa |
| title | string | 1–80 ký tự | Tên hội thoại |
| createdAt | int | Bắt buộc | Thời điểm lưu (epoch ms) |
| messages | list | 1–300 phần tử | Mỗi phần tử: `fromDeaf` (bool), `text` (string, client cắt 1.000 ký tự), `time` (int) |
| summary | string hoặc null | null khi tạo; ≤ 2.000 ký tự khi cập nhật | Tóm tắt AI; trường duy nhất được cập nhật |

**Bảng 5.11: Tài liệu `users/{uid}/daily/{day}` – Điểm theo ngày**

| Trường | Kiểu | Ràng buộc (rules) | Mô tả |
|---|---|---|---|
| day (mã tài liệu) | string | Định dạng `yyyy-MM-dd`, trùng trường `day` | Ngày theo giờ máy |
| day | string | = mã tài liệu | Dùng để truy vấn khoảng ngày |
| points | int | 0–10.000 | Tổng điểm trong ngày |
| goal | int | thuộc {5, 10, 20} | Mục tiêu áp dụng cho ngày đó |

**Bảng 5.12: Tài liệu `users/{uid}/signs/{code}` – Tiến độ từng ký hiệu**

| Trường | Kiểu | Ràng buộc (rules) | Mô tả |
|---|---|---|---|
| code (mã tài liệu) | string | ≤ 80 ký tự; ký tự `/`, khoảng trắng, `.#$[]` thay bằng `_` | Mã ký hiệu (tham chiếu logic tới `signs.code` trên máy) |
| box | int | 1–5, bắt buộc | Hộp Leitner |
| due | string | `yyyy-MM-dd`, bắt buộc | Ngày đến hạn ôn |
| seen | int | 0–1.000.000 | Số lần ôn |
| best | int | 0–100 | Điểm luyện camera tốt nhất |

**Bảng 5.13: Tài liệu `users/{uid}/emergency/card` – Thẻ khẩn cấp**

Mỗi tài khoản có đúng một tài liệu với mã cố định `card`. Chỉ chủ tài khoản đọc, ghi và xóa được.

| Trường | Kiểu | Ràng buộc (rules) | Mô tả |
|---|---|---|---|
| em_name | string | ≤ 200 ký tự, có thể rỗng | Họ và tên |
| em_birth | string | như trên | Năm sinh |
| em_blood | string | như trên | Nhóm máu |
| em_allergy | string | như trên | Dị ứng |
| em_condition | string | như trên | Bệnh nền, thuốc đang dùng |
| em_contact_name | string | như trên | Người liên hệ khẩn cấp |
| em_contact_phone | string | như trên | Số điện thoại người liên hệ |
| em_note | string | như trên | Ghi chú thêm |

**Bảng 5.14: Tài liệu `rateLimits/{key}` – Giới hạn tần suất**

| Trường | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| key (mã tài liệu) | string | `u:{uid}` hoặc `ip:{ip}`, tối đa 120 ký tự | Đối tượng bị giới hạn |
| start | int | Chỉ máy chủ ghi | Đầu cửa sổ 10 phút |
| count | int | Chỉ máy chủ ghi | Số lần gọi trong cửa sổ |
| expireAt | timestamp | Chỉ máy chủ ghi | Thời điểm hết hạn |

### 5.4. Dữ liệu cấu hình trên máy

**Bảng 5.15: Các khóa SharedPreferences chính**

| Khóa | Kiểu | Mặc định | Ý nghĩa |
|---|---|---|---|
| `split_mode` | boolean | false | Chia đôi màn hình Phiên dịch |
| `auto_finalize` | boolean | true | Tự ghép câu khi hạ tay |
| `auto_speak`, `tts_rate`, `tts_pitch` | boolean, string | true, 100, 100 | Giọng đọc |
| `ai_enabled`, `ai_consent` | boolean | false, false | Bật AI và đã đồng ý điều khoản |
| `gemini_key`, `gemini_model` | string | rỗng, `gemini-flash-lite-latest` | Chỉ dùng ở bản debug |
| `reminder_on`, `reminder_hour` | boolean, string | false, 20 | Nhắc học |
| `lock_history` | boolean | false | Khóa Nhật ký |
| `theme` | string | system | Chủ đề sáng/tối |
| `contribute_data`, `contributor_id` | boolean, string | false, sinh ngẫu nhiên | Đóng góp dữ liệu |
| `em_name`, `em_birth`, `em_blood`, `em_allergy`, `em_condition`, `em_contact_name`, `em_contact_phone`, `em_note` | string | rỗng | Bản trên máy của thẻ khẩn cấp, trong tệp riêng `emergency_<uid>` |
| `pending_sync` | boolean | không có | Trong tệp `emergency_<uid>`: có khóa này là thẻ đang chờ máy chủ xác nhận |

Mẫu đánh vần cá nhân ở bộ nhớ riêng của ứng dụng và dùng lại sau khi mở app. Người dùng xóa được các mẫu từ **Mẫu → Xóa mẫu của tôi** trong chế độ Đánh vần. Phần chữ đang ghép được giữ trong trạng thái màn hình Android. Các câu đã hoàn thành mới ghi vào `draft_messages`.

### 5.5. Mô hình thực thể – mối kết hợp (ERD)

![Mô hình thực thể – mối kết hợp](../hinh/brd/05_erd.png)

*Hình 5.1: Mô hình thực thể – mối kết hợp (ký hiệu Chen)*

Mô hình mức khái niệm gồm 14 thực thể và 10 mối kết hợp, thuộc tính khóa được gạch chân và bản số ghi theo dạng (tối thiểu, tối đa). Mỗi TAIKHOAN có tối đa một HOSOHOCTAP, tối đa một THEKHANCAP và sở hữu nhiều HOITHOAI, DIEMNGAY, TIENDOKYHIEU; TINNHAN và DIEMNGAY là thực thể yếu (khung đôi), chỉ tồn tại gắn với hội thoại hoặc tài khoản sở hữu. TIENDOKYHIEU và TANSUATTU gắn với KYHIEU qua mã ký hiệu, còn một KYHIEUTUDAY gồm ít nhất 5 MAUKYHIEU. Mỗi MAUDONGGOP ghi ở màn Luyện tập lấy mẫu cho đúng một KYHIEU (LAYMAU, bản số (0,1) vì mẫu từ màn Dạy ký hiệu không gắn với ký hiệu có sẵn). THECAUNHANH và TINNHANNHAP chỉ lưu trên máy của một người dùng, mỗi thực thể được đọc trọn bởi màn hình riêng nên không cần mối kết hợp với tài khoản.

### 5.6. Mô hình dữ liệu quan hệ

![Mô hình dữ liệu quan hệ](../hinh/brd/05_quan_he.png)

*Hình 5.2: Mô hình dữ liệu quan hệ*

Mô hình mức vật lý chia hai kho: Cloud Firestore cho dữ liệu gắn tài khoản và SQLite cho dữ liệu trên máy, mỗi bảng ghi rõ khóa chính, khóa ngoại và kiểu dữ liệu. Ba collection `CONVERSATIONS`, `DAILY`, `SIGN_PROGRESS` quan hệ 1-N với `USERS` qua đường dẫn `users/{uid}`; `EMERGENCY_CARD` quan hệ 1-1 với `USERS` (mã tài liệu cố định `card`) và có thêm một bản trong SharedPreferences để xem khi mất mạng; `RATE_LIMITS` dùng khóa `u:{uid}` nên mỗi tài khoản có tối đa một bộ đếm (khách chưa đăng nhập dùng khóa `ip:...`). Phía SQLite, `SIGNS.code` là khóa logic: `SIGN_PROGRESS.code`, `WORD_USAGE.code` và `CONTRIB_SAMPLES.label` (mẫu ghi ở màn Luyện tập) đều tham chiếu tới nó. Lược đồ không khai báo `FOREIGN KEY` vì hai kho nằm ở hai nơi khác nhau, còn SQLite chỉ phục vụ một người dùng trên một máy.

Bốn bảng `CUSTOM_SIGNS`, `QUICK_CARDS`, `DRAFT_MESSAGES`, `META` đứng riêng có chủ ý, không phải thiếu liên kết. Mỗi bảng được truy vấn độc lập theo đúng nhu cầu của màn hình dùng nó, không cần phép nối: `SELECT * FROM quick_cards WHERE category = ?`, `SELECT phrase, embedding FROM custom_signs ORDER BY phrase`, `SELECT id, from_deaf, text, time FROM draft_messages ORDER BY id`, `SELECT value FROM meta WHERE key = ?`. Các bảng cục bộ thuộc thiết bị và không có cột `uid`. Khi lưu, ứng dụng lấy tối đa 300 câu gần nhất từ hội thoại để tạo mảng `messages` của tài liệu `CONVERSATIONS`. Xóa tài khoản theo UC18 tác động đến hồ sơ và các collection con dưới `users/{uid}` cùng tài khoản Auth. Bản nháp và dữ liệu thiết bị có vòng đời riêng. Mẫu ghi ở màn Dạy ký hiệu lưu `CONTRIB_SAMPLES.label` bằng `CUSTOM_SIGNS.phrase`, là cột không duy nhất nên được ghi chú thay vì vẽ thành quan hệ.

---

[← Mục lục](README.md)
