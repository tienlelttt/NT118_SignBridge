[← Mục lục](README.md)

## 3. Yêu cầu chức năng

### 3.1. Danh sách yêu cầu chức năng

**Bảng 3.1: Danh sách yêu cầu chức năng**

| Mã | Tên tính năng | Mô tả ngắn | Trạng thái |
|---|---|---|---|
| FR-01 | Nhận dạng ký hiệu qua camera | Camera trước/sau, vẽ khung xương lên ảnh, thanh tiến độ khi đang ra dấu | Đã có; ngưỡng chưa chỉnh trên máy thật |
| FR-02 | Tự nhận từ và gợi ý 3 ứng viên | Áp dụng BR-05, BR-06; chip "Không phải" để bỏ | Đã có |
| FR-03 | Ghép câu và đọc to | Ghép offline hoặc bằng AI, hiển thị chữ lớn, tự đọc TTS | Đã có |
| FR-04 | Gõ chữ để đọc to | Gõ câu để hiển thị và đọc to | Đã có |
| FR-05 | Nhận dạng giọng nói | Nghe một lần hoặc phụ đề liên tục, hiện chữ ngay khi đang nói | Đã có |
| FR-06 | Gõ chữ trả lời | Gõ câu tối đa 300 ký tự thay cho nói | Đã có |
| FR-07 | Tô đậm từ có ký hiệu | Tô đậm phần phụ đề đã có ký hiệu trong từ điển | Đã có; chưa báo riêng từ ngoài từ điển |
| FR-08 | Chế độ chia đôi màn hình | Xoay nửa trên 180° cho người ngồi đối diện | Đã có |
| FR-09 | Thanh gợi ý từ | 8 từ dùng nhiều nhất, bổ sung bằng từ mặc định | Đã có |
| FR-10 | Nháp hội thoại chống mất | Khôi phục nội dung khi mở lại ứng dụng | Đã có |
| FR-11 | Lưu hội thoại vào Nhật ký | Cần đăng nhập, đặt tên hội thoại. Có trạng thái đồng bộ và bản có thể khôi phục khi lỗi | Đã triển khai qua hàng đợi cục bộ và WorkManager |
| FR-12 | Câu nhanh | Lọc nhóm, phóng to chữ và phát loa, thêm/sửa/xóa/khôi phục | Đã có; còn lỗi cắt emoji ghép (theo kế hoạch) |
| FR-13 | Thẻ khẩn cấp | Nhập, xem toàn màn hình, đọc to, gọi 113/114/115, gọi/nhắn người thân; đồng bộ theo tài khoản, xem được khi mất mạng | Đã có |
| FR-14 | Lối tắt màn hình chính | Lối tắt "Khẩn cấp" và "Phiên dịch" khi nhấn giữ biểu tượng | Đã có |
| FR-15 | Từ điển VSL | Lọc chủ đề, yêu thích, tìm không dấu, nhãn đã kiểm định | Đã có |
| FR-16 | Chi tiết ký hiệu | Hình động 1x/0.5x, phát lại, đọc to tên ký hiệu | Đã có |
| FR-17 | Luyện tập với camera | Chấm điểm 0–100, phản hồi theo kết quả, tối đa 3 lượt | Đã có |
| FR-18 | Quiz | 10 câu nhiều lựa chọn, ghi kỷ lục | Đã có |
| FR-19 | Ôn tập ngắt quãng | Ôn ký hiệu đến hạn theo Leitner; chưa có thì quiz ngẫu nhiên | Đã có |
| FR-20 | Mục tiêu, chuỗi ngày học, huy hiệu | Màn Thành tích có bản đồ nhiệt, chọn mục tiêu | Đã có |
| FR-21 | Nhắc học hằng ngày | Thông báo vào giờ chọn bằng WorkManager | Đã có; cần thử thêm trường hợp đổi múi giờ |
| FR-22 | Dạy ký hiệu riêng | 5 mẫu, nhận dạng ngay, xóa ký hiệu đã dạy | Đã có; chưa có đổi tên |
| FR-23 | Đăng ký, đăng nhập, quên mật khẩu, đăng xuất | Firebase Auth email/mật khẩu | Đã có; chưa nối project Firebase thật |
| FR-24 | Xóa tài khoản | Xóa dữ liệu dưới `users/{uid}` và tài khoản Auth | Đã triển khai xác thực lại và tiếp tục xóa; cần triển khai Firestore Rules đi kèm |
| FR-25 | Nhật ký hội thoại | Danh sách, xem chi tiết, chia sẻ dạng văn bản, xóa | Đã có |
| FR-26 | Tóm tắt hội thoại bằng AI | 3–5 gạch đầu dòng, nêu rõ lời dặn, lịch hẹn, liều thuốc | Đã có |
| FR-27 | Khóa Nhật ký | Xác thực sinh trắc học hoặc mã PIN khi mở tab Nhật ký | Đã có |
| FR-28 | Cài đặt | AI, giọng đọc (tốc độ, cao độ), nhắc học, tự ghép câu, giao diện sáng/tối, kiểm tra kết nối AI | Đã có; chưa có xóa toàn bộ lịch sử |
| FR-29 | Đóng góp dữ liệu | Bật/tắt, xuất file, xóa mẫu đã lưu | Đã có |
| FR-30 | Chính sách quyền riêng tư | Hiển thị nội dung `privacy_vi.txt` | Đã có; cần bổ sung ghi công VSL400 |
| FR-31 | Đánh vần chữ cái | Nhận dạng 29 chữ cái VSL bằng camera, xác nhận hoặc sửa chữ, thêm dấu thanh, ghép từ và quản lý mẫu cá nhân trên máy | Có trong mã; cần nghiệm thu trên thiết bị thật |

### 3.2. User Story và Acceptance Criteria

#### 3.2.1. US-01: Nói với người nghe bằng ký hiệu (FR-01, FR-02, FR-03)

*Là người khiếm thính, tôi muốn ra dấu trước camera và để điện thoại đọc to câu của tôi, để người nghe hiểu mà không cần biết ký hiệu.*

**Bảng 3.2: Acceptance Criteria của US-01**

| Mã | Loại | Given / When / Then |
|---|---|---|
| AC-01.1 | Happy Case | Cho camera đã được cấp quyền, khi tôi ra dấu một ký hiệu đã kiểm định rõ ràng (xác suất ≥ 0,70, hơn ứng viên hai ≥ 0,25) rồi hạ tay, thì từ đó được thêm vào dải từ, máy rung nhẹ và hiện phần trăm độ tin cậy. |
| AC-01.2 | Edge Case | Khi mô hình chưa chắc chắn, thì hiện tối đa 3 ứng viên có điểm ≥ 8% kèm chip "Không phải"; chạm ứng viên nào thì từ đó được thêm. |
| AC-01.3 | Edge Case | Khi không ứng viên nào đạt 8%, thì hiện "Chưa nhận ra – hãy ra dấu lại" và không thêm từ. |
| AC-01.4 | Happy Case | Khi tôi bấm "Ghép câu & đọc to" (hoặc hạ tay 3,5 giây khi bật tự ghép), thì câu hiển thị chữ lớn ở phần của người nghe và được đọc to nếu bật tự đọc. |
| AC-01.5 | Error Case | Khi AI bật nhưng gọi lỗi, thì hiện thông báo lỗi kèm "dùng chế độ offline" và vẫn hiển thị câu ghép offline. |
| AC-01.6 | Error Case | Khi thiết bị không hỗ trợ MediaPipe hoặc không tải được mô hình, thì hiện thông báo lỗi trên vùng camera; các chức năng gõ chữ vẫn dùng được. |
| AC-01.7 | Error Case | Khi chưa cấp quyền camera, thì ứng dụng xin quyền; bị từ chối hẳn thì hướng dẫn mở cài đặt ứng dụng. |

#### 3.2.2. US-02: Nghe người nói và xem ký hiệu (FR-05, FR-06, FR-07)

*Là người nghe, tôi muốn nói tiếng Việt để người khiếm thính đọc được phụ đề.*

**Bảng 3.3: Acceptance Criteria của US-02**

| Mã | Loại | Given / When / Then |
|---|---|---|
| AC-02.1 | Happy Case | Khi tôi nhấn micro và nói, thì chữ hiện dần ngay trong lúc nói; nói xong thì câu được ghi vào hội thoại, máy rung và phần đã có ký hiệu được tô đậm. |
| AC-02.2 | Happy Case | Phần câu đã có ký hiệu được tô đậm, gạch chân; phần còn lại giữ chữ thường. |
| AC-02.3 | Edge Case | Khi câu chỉ gồm hư từ hoặc xưng hô (ví dụ "em ơi"), thì phụ đề không tô đậm từ nào. |
| AC-02.4 | Error Case | Khi mất mạng và máy chưa có gói nhận dạng tiếng Việt offline, thì hiện "Chưa tải gói nhận dạng tiếng Việt offline – hãy bật mạng hoặc tải gói trong Cài đặt". |
| AC-02.5 | Error Case | Khi không nghe rõ, thì hiện "Không nghe rõ, hãy thử nói lại"; ở chế độ phụ đề liên tục thì tự nghe lại. |
| AC-02.6 | Edge Case | Khi AI trả về danh sách rỗng hoặc lỗi, thì dùng bộ khớp offline. |

#### 3.2.3. US-03: Lưu hội thoại (FR-10, FR-11, FR-25)

*Là người khiếm thính đi khám bệnh, tôi muốn lưu lại cuộc hội thoại để xem lại lời dặn của bác sĩ.*

**Bảng 3.4: Acceptance Criteria của US-03**

| Mã | Loại | Given / When / Then |
|---|---|---|
| AC-03.1 | Happy Case | **Mục tiêu.** Sau khi máy chủ xác nhận ghi, Nhật ký hiển thị hội thoại đã đồng bộ; mới khi đó có thể xóa bản nháp của lần lưu. |
| AC-03.2 | Edge Case | Khi hội thoại rỗng, thì hiện "Chưa có nội dung hội thoại để lưu". |
| AC-03.3 | Edge Case | Khi chưa đăng nhập, thì hiện hộp "Cần đăng nhập"; đăng nhập xong thì tự mở hộp đặt tên để lưu tiếp. |
| AC-03.4 | Edge Case | **Mục tiêu.** Khi mất mạng, thao tác lưu hiển thị **Chờ đồng bộ** và giữ bản có thể khôi phục sau khi mở lại app. Khi có mạng, máy chủ xác nhận thì đổi thành **Đã đồng bộ**. |
| AC-03.5 | Edge Case | Khi ứng dụng bị tắt giữa chừng, thì lần mở sau các câu đã nói vẫn còn trong nháp để lưu; màn hình bắt đầu trống, không hiện lại câu cũ. Câu cũ và câu mới được lưu thành hai hội thoại riêng. |
| AC-03.6 | Error Case | **Mục tiêu.** Khi máy chủ từ chối ghi, hiển thị **Lưu thất bại**, cho mở lại bản nháp và thử lại cùng lần lưu mà không tạo hội thoại trùng. |

#### 3.2.4. US-04: Thẻ khẩn cấp (FR-13)

*Là người khiếm thính, tôi muốn có thẻ y tế khẩn cấp và nút gọi cứu hộ để được giúp đỡ khi khó giao tiếp bằng lời.*

**Bảng 3.5: Acceptance Criteria của US-04**

| Mã | Loại | Given / When / Then |
|---|---|---|
| AC-04.1 | Happy Case | Khi tôi nhập thông tin hợp lệ và lưu, thì thẻ hiển thị dạng "Nhãn: giá trị" cho nhân viên y tế, kèm nút đọc to, gọi 115/114/113, gọi và nhắn người thân. |
| AC-04.2 | Error Case | Khi năm sinh, nhóm máu hoặc số điện thoại sai định dạng, thì trường đó báo lỗi cụ thể và không lưu. |
| AC-04.3 | Edge Case | Khi tôi để trống mọi trường, thì thẻ vẫn mở chế độ xem với nút gọi 115/114/113, kèm lời nhắc và nút "Điền". |
| AC-04.4 | Edge Case | Khi chưa có số người liên hệ, thì nút gọi và nhắn người thân được ẩn, thay bằng lời nhắc thêm số. |
| AC-04.5 | Happy Case | Khi tôi bấm nhắn tin, thì app SMS mở với nội dung khẩn cấp soạn sẵn kèm link vị trí (nếu tôi cho phép); tôi tự bấm gửi. |
| AC-04.6 | Edge Case | Khi tôi chưa đăng nhập, thì thẻ không hiện thông tin cá nhân, có nút "Đăng nhập" để điền; nút gọi 115/114/113 vẫn dùng được. |
| AC-04.7 | Happy Case | Khi tôi đã lưu thẻ và đăng nhập cùng tài khoản trên máy khác có mạng, thì thẻ hiện đúng thông tin đã lưu và vẫn xem được khi máy đó mất mạng sau này. |
| AC-04.8 | Edge Case | Khi tôi lưu thẻ lúc mất mạng, thì thẻ dùng được ngay trên máy, màn thẻ ghi "Đã lưu trên máy, chờ đồng bộ" và tự đồng bộ khi có mạng lại. |

#### 3.2.5. US-05: Luyện tập ký hiệu (FR-16, FR-17, FR-19, FR-20)

*Là người học VSL, tôi muốn xem động tác mẫu và được chấm điểm khi tự ra dấu.*

**Bảng 3.6: Acceptance Criteria của US-05**

| Mã | Loại | Given / When / Then |
|---|---|---|
| AC-05.1 | Happy Case | Khi tôi ra dấu và mô hình xếp ký hiệu mẫu đứng đầu với điểm ≥ 60, thì hiện "Chính xác", cộng 3 điểm (nếu đã đăng nhập) và kết thúc bài. |
| AC-05.2 | Edge Case | Khi ký hiệu mẫu nằm trong top-3 nhưng không đứng đầu, thì hiện phản hồi "Gần đúng" và tên từ máy đang nhầm. |
| AC-05.3 | Edge Case | Sau 3 lượt chưa đạt, thì hiện "Chưa đạt" với điểm cao nhất (không vượt quá 59) và gợi ý xem lại ở tốc độ 0.5x. |
| AC-05.4 | Edge Case | Khi chưa đăng nhập, thì vẫn luyện được nhưng hiện một lần "tiến độ học lần này không được lưu". |
| AC-05.5 | Happy Case | Khi đã đăng nhập, thì kết quả cập nhật hộp Leitner, điểm tốt nhất của ký hiệu và chuỗi ngày học. |

#### 3.2.6. US-06: Dạy ký hiệu riêng (FR-22)

*Là người dùng, tôi muốn dạy ứng dụng một ký hiệu chưa có (tên riêng, biến thể vùng miền) mà không cần huấn luyện lại mô hình.*

**Bảng 3.7: Acceptance Criteria của US-06**

| Mã | Loại | Given / When / Then |
|---|---|---|
| AC-06.1 | Happy Case | Khi tôi nhập tên và ra dấu đủ 5 mẫu nhất quán, thì ký hiệu được lưu và nhận dạng được ngay trong màn Phiên dịch. |
| AC-06.2 | Error Case | Khi tên rỗng hoặc dài hơn 40 ký tự, thì báo lỗi tại ô nhập. |
| AC-06.3 | Edge Case | Khi một mẫu khác hẳn các mẫu trước (cosine < 0,5), thì mẫu bị bỏ và yêu cầu ra dấu lại. |
| AC-06.4 | Happy Case | Khi tôi xóa một ký hiệu đã dạy và xác nhận, thì ứng dụng không nhận ký hiệu đó nữa. |
| AC-06.5 | Edge Case | Khi tôi dạy lại một tên đã có (không phân biệt hoa thường, kể cả ký hiệu có sẵn như SOS), thì mẫu mới thay hẳn mẫu cũ. |

#### 3.2.7. US-07: Quản lý tài khoản (FR-23, FR-24)

*Là người dùng, tôi muốn tạo tài khoản để lưu lịch sử và tiến độ trên nhiều thiết bị, và có thể xóa tài khoản bất cứ lúc nào.*

**Bảng 3.8: Acceptance Criteria của US-07**

| Mã | Loại | Given / When / Then |
|---|---|---|
| AC-07.1 | Happy Case | Khi tôi nhập tên, email, mật khẩu hợp lệ và đồng ý điều khoản, thì tài khoản được tạo và tôi được đăng nhập. |
| AC-07.2 | Error Case | Khi email đã có tài khoản, thì hiện "Email này đã có tài khoản – hãy đăng nhập". |
| AC-07.3 | Error Case | Khi đăng nhập sai, thì hiện "Sai email hoặc mật khẩu"; thử quá nhiều lần thì hiện "Thử quá nhiều lần, hãy đợi ít phút". |
| AC-07.4 | Error Case | Khi không có mạng, thì hiện "Không có kết nối mạng". |
| AC-07.5 | Happy Case | **Mục tiêu.** Sau xác thực lại và xác nhận xóa, hồ sơ, hội thoại và tiến độ dưới `users/{uid}` cùng tài khoản Auth được xóa. Chỉ sau khi cả hai bước được xác nhận thì kết thúc phiên và báo hoàn tất. |
| AC-07.6 | Error Case | **Mục tiêu.** Khi phiên đăng nhập đã cũ, yêu cầu xác thực lại trước khi bắt đầu xóa dữ liệu. |
| AC-07.7 | Error Case | **Mục tiêu.** Hủy hoặc lỗi xác thực lại thì chưa bắt đầu xóa. Nếu mất mạng hoặc lỗi giữa chừng, báo **Xóa chưa hoàn tất** và cho tiếp tục phần còn lại sau khi kết nối lại và xác thực. |

#### 3.2.8. US-08 – Đánh vần tên riêng hoặc từ chưa có ký hiệu (FR-31)

| Mã | Loại | Given / When / Then |
|---|---|---|
| AC-08.1 | Happy Case | Trên thiết bị hỗ trợ camera, khi bật Đánh vần và ra dấu đủ rõ, chữ đủ ngưỡng được nối vào ô ghép từ. **Thêm từ** chuyển nội dung sang dải từ của câu. |
| AC-08.2 | Edge Case | Khi kết quả chưa chắc chắn, ứng dụng chờ chọn ứng viên, chọn **Chữ khác…** hoặc **Bỏ chữ này**. Nếu không nhận ra, người dùng có thể mở **Mẫu** và thử lại. |
| AC-08.3 | Happy Case | Người dùng sửa chữ, chọn nguyên âm và dấu thanh rồi thêm từ. Câu dùng luồng hiển thị và đọc theo cài đặt của UC01. |
| AC-08.4 | Edge Case | Mẫu từ lần xác nhận chữ được lưu trên máy, dùng lại khi mở app. **Mẫu → Xóa mẫu của tôi** xóa mẫu cá nhân và vẫn cho xem hướng dẫn 29 chữ. |

### 3.3. Đặc tả Use Case

Mỗi Use Case dưới đây khớp với một hình elip trong sơ đồ Use Case (mục 3.4) và có một cặp sơ đồ hoạt động, sơ đồ tuần tự ở mục 3.5.

**Bảng 3.9: UC01 – Phiên dịch ký hiệu sang chữ**

| Mục | Nội dung |
|---|---|
| Mã UC | UC01 |
| Tên UC | Phiên dịch ký hiệu sang chữ |
| Actor | Người dùng; Gemini qua `aiTask` (phụ, tùy chọn) |
| Mô tả | Người dùng ra dấu lần lượt các ký hiệu trước camera; hệ thống nhận dạng từng ký hiệu, ghép thành câu, hiển thị chữ lớn và đọc to cho người nghe. |
| Điều kiện tiên quyết | Đã cấp quyền camera; thiết bị ARM hỗ trợ MediaPipe; mô hình và nhãn nạp thành công. |
| Luồng chính | 1. Người dùng mở tab Phiên dịch; hệ thống bật camera, nạp mô hình và ký hiệu tự dạy. 2. Người dùng ra dấu rồi hạ tay; `VslSegmenter` cắt xong một đoạn. 3. `VslClassifier` trả về 3 ứng viên. 4. Ứng viên đầu thỏa BR-05; hệ thống thêm từ vào dải từ và ghi tần suất dùng. 5. Lặp bước 2–4 cho các ký hiệu tiếp theo. 6. Người dùng bấm "Ghép câu & đọc to" hoặc hạ tay 3,5 giây. 7. Hệ thống ghép câu (AI nếu sẵn sàng, ngược lại offline), hiển thị chữ lớn, ghi vào nháp và đọc to khi bật tự đọc. |
| Luồng ngoại lệ | 2a. Đoạn có dưới 8 khung có tay: bỏ qua. 4a. Không thỏa BR-05: hiện ứng viên ≥ 8% và chip "Không phải"; người dùng chạm chọn hoặc bỏ. 4b. Không ứng viên nào ≥ 8%: hiện "Chưa nhận ra – hãy ra dấu lại". 7a. AI lỗi hoặc trả rỗng: dùng câu ghép offline. E1. Thiết bị không hỗ trợ hoặc không nạp được mô hình: báo lỗi, người dùng chuyển sang gõ chữ. E2. Từ chối quyền camera: hướng dẫn mở cài đặt ứng dụng. |
| Hậu điều kiện | Câu mới nằm trong hội thoại hiện tại và bảng `draft_messages`; dải từ đã gửi được làm trống. |

**Bảng 3.10: UC02 – Phiên dịch lời nói sang chữ**

| Mục | Nội dung |
|---|---|
| Mã UC | UC02 |
| Tên UC | Phiên dịch lời nói sang chữ |
| Actor | Người dùng; Android SpeechRecognizer; Gemini (tùy chọn) |
| Mô tả | Người dùng nói hoặc gõ tiếng Việt; hệ thống hiển thị phụ đề, tô đậm phần đã có ký hiệu. |
| Điều kiện tiên quyết | Đã cấp quyền micro (khi nói); máy có dịch vụ nhận dạng giọng nói. |
| Luồng chính | 1. Người dùng nhấn micro. 2. Hệ thống dừng giọng đọc đang phát và bắt đầu nghe. 3. Kết quả tạm thời hiện ngay ở phần của người khiếm thính. 4. Người dùng nói xong; hệ thống nhận câu cuối, ghi vào hội thoại và rung. 5. Hệ thống trích ký hiệu (AI nếu sẵn sàng, ngược lại `SignMatcher`). 6. Hệ thống hiển thị phụ đề, tô đậm phần câu có ký hiệu. |
| Luồng ngoại lệ | 1a. Người dùng chọn gõ chữ: nhập tối đa 300 ký tự, tiếp tục từ bước 4. 1b. Chưa có quyền micro: xin quyền. 4a. Không nghe rõ: báo lỗi; ở chế độ phụ đề liên tục thì tự nghe lại. 4b. Lỗi mạng hoặc thiếu gói offline: hướng dẫn tải gói hoặc bật mạng. 5a. AI lỗi hoặc rỗng: dùng `SignMatcher`. 6a. Không khớp ký hiệu nào: phụ đề không tô đậm. |
| Hậu điều kiện | Câu của người nghe được ghi vào hội thoại và bảng nháp. |

**Bảng 3.11: UC03 – Lưu hội thoại**

| Mục | Nội dung |
|---|---|
| Mã UC | UC03 |
| Tên UC | Lưu hội thoại |
| Actor | Người dùng; Firebase Auth; Cloud Firestore |
| Điều kiện tiên quyết | Có ít nhất một câu và bản ứng dụng có cấu hình Firebase. Cần đăng nhập để gửi yêu cầu lưu. |
| Hiện trạng | Bản chụp nằm trong SQLite và dùng một mã ổn định cho mỗi lần lưu. WorkManager đợi có mạng rồi dùng giao dịch ghi vào Firestore. Mỗi tài khoản có một lần lưu đang chờ hoặc thất bại. Khi thử lại, tài liệu đã tồn tại được xác nhận mà không tạo bản trùng. |
| Luồng chính – thiết kế mục tiêu | 1. Người dùng bấm Lưu, đăng nhập nếu cần và xác nhận tên. 2. Hệ thống lấy tối đa 300 câu gần nhất, mỗi câu tối đa 1.000 ký tự, tên tối đa 80 ký tự. 3. Giữ bản hội thoại có thể khôi phục, gửi yêu cầu ghi theo tài khoản và hiển thị **Chờ đồng bộ** khi chưa có xác nhận. 4. Khi máy chủ xác nhận, hiển thị **Đã đồng bộ** và xóa bản nháp tương ứng của lần lưu. |
| Ngoại lệ – thiết kế mục tiêu | Hội thoại rỗng thì báo không có nội dung. Hủy đăng nhập hoặc đặt tên thì giữ nháp. Mất mạng thì tiếp tục chờ. Máy chủ từ chối thì báo **Lưu thất bại**, giữ bản có thể khôi phục và cho thử lại cùng mã hội thoại để tránh tạo bản trùng. |
| Hậu điều kiện – thiết kế mục tiêu | Khi thành công, tài liệu mới có `summary = null` và xem được từ tài khoản. Khi đang chờ hoặc thất bại, hội thoại vẫn có thể khôi phục. |

**Bảng 3.12: UC04 – Dùng thẻ câu nhanh**

| Mục | Nội dung |
|---|---|
| Mã UC | UC04 |
| Tên UC | Dùng thẻ câu nhanh |
| Actor | Người dùng |
| Mô tả | Chọn một câu soạn sẵn, phóng to toàn màn hình và đọc to cho người nghe. |
| Điều kiện tiên quyết | Không bắt buộc đăng nhập. Có ít nhất một thẻ (20 thẻ mặc định có sẵn). |
| Luồng chính | 1. Người dùng mở tab Câu nhanh; hệ thống đọc `quick_cards` và hiển thị lưới thẻ theo màu nhóm. 2. Người dùng chạm một thẻ. 3. Hệ thống mở hộp chữ lớn toàn màn hình và đọc to nội dung. 4. Người dùng đóng hộp; hệ thống dừng giọng đọc. |
| Luồng ngoại lệ | 1a. Người dùng lọc theo nhóm (Khẩn cấp, Y tế, Đời sống, Mua sắm, Trường học): hệ thống chỉ hiện thẻ của nhóm đó. 3a. Máy chưa có giọng đọc tiếng Việt: hệ thống vẫn hiện chữ lớn. |
| Hậu điều kiện | Không thay đổi dữ liệu. |

**Bảng 3.13: UC05 – Quản lý thẻ câu nhanh**

| Mục | Nội dung |
|---|---|
| Mã UC | UC05 |
| Tên UC | Quản lý thẻ câu nhanh |
| Actor | Người dùng |
| Mô tả | Thêm, sửa, xóa thẻ câu nhanh hoặc khôi phục các thẻ mặc định đã xóa. |
| Điều kiện tiên quyết | Không bắt buộc đăng nhập. |
| Luồng chính | 1. Người dùng chọn thao tác trên tab Câu nhanh. 2. Thêm: bấm "Thêm câu", nhập nội dung, nhóm, biểu tượng rồi lưu. 3. Sửa: nhấn giữ thẻ, chỉnh rồi lưu. 4. Xóa: nhấn giữ thẻ, bấm "Xóa câu này"; có thể bấm "Hoàn tác" ngay sau đó. 5. Khôi phục: bấm biểu tượng khôi phục. 6. Hệ thống cập nhật `quick_cards` và tải lại danh sách. |
| Luồng ngoại lệ | 2a/3a. Nội dung rỗng hoặc quá 200 ký tự: báo lỗi tại ô nhập, không lưu. 2b. Biểu tượng để trống: dùng biểu tượng mặc định. 5a. Không có thẻ mặc định nào bị xóa: không thêm gì. |
| Hậu điều kiện | Bảng `quick_cards` phản ánh thay đổi; thẻ do người dùng tạo không bị ảnh hưởng bởi thao tác khôi phục. |

**Bảng 3.14: UC06 – Cập nhật thẻ khẩn cấp**

| Mục | Nội dung |
|---|---|
| Mã UC | UC06 |
| Tên UC | Cập nhật thẻ khẩn cấp |
| Actor | Người dùng |
| Mô tả | Nhập hoặc sửa thông tin y tế khẩn cấp: họ tên, năm sinh, nhóm máu, dị ứng, bệnh nền, người liên hệ, số điện thoại, ghi chú. |
| Điều kiện tiên quyết | Đã đăng nhập. Dữ liệu lưu riêng cho từng tài khoản. |
| Luồng chính | 1. Người dùng bấm biểu tượng sửa trên thẻ khẩn cấp. 2. Hệ thống hiện biểu mẫu 8 trường với thông tin hiện có. 3. Người dùng nhập và bấm Lưu. 4. Hệ thống kiểm tra từng trường theo BR-38 đến BR-41. 5. Hệ thống lưu trên máy (SharedPreferences), báo đã lưu và chuyển sang chế độ xem. 6. Hệ thống đồng bộ thẻ lên Firestore theo tài khoản (BR-43a). |
| Luồng ngoại lệ | 1a. Chưa đăng nhập: hiện hộp "Cần đăng nhập"; đăng nhập xong thì mở biểu mẫu. 4a. Có trường sai định dạng: hiện lỗi dưới trường đó, không lưu. 4b. Trường để trống: luôn hợp lệ. 6a. Mất mạng hoặc máy chủ từ chối: thẻ vẫn dùng được trên máy, màn thẻ ghi "Đã lưu trên máy, chờ đồng bộ"; hệ thống thử lại ở lần mở ứng dụng hoặc mở thẻ sau. |
| Hậu điều kiện | Thẻ khẩn cấp được cập nhật trên máy và trên Firestore của tài khoản; không gửi tới AI. |

**Bảng 3.15: UC07 – Gọi trợ giúp khẩn cấp**

| Mục | Nội dung |
|---|---|
| Mã UC | UC07 |
| Tên UC | Gọi trợ giúp khẩn cấp |
| Actor | Người dùng; trình gọi điện và ứng dụng SMS của Android. Nhân viên y tế chỉ đọc thẻ trên màn hình |
| Mô tả | Hiển thị thẻ khẩn cấp toàn màn hình và liên hệ dịch vụ khẩn cấp hoặc người thân. |
| Điều kiện tiên quyết | Không bắt buộc đăng nhập. Muốn xem thông tin thẻ, gọi hoặc nhắn người thân thì phải đăng nhập và thẻ có số điện thoại. |
| Luồng chính | 1. Người dùng bấm SOS ở tab Câu nhanh hoặc lối tắt "Khẩn cấp". 2. Hệ thống hiển thị thẻ toàn màn hình. 3. Người dùng đưa thẻ cho nhân viên y tế hoặc chọn thao tác: gọi 115/114/113, gọi người thân, nhắn tin người thân, đọc to. 4. Hệ thống mở trình gọi điện, ứng dụng SMS với nội dung soạn sẵn, hoặc đọc to thông tin thẻ. |
| Luồng ngoại lệ | 2a. Chưa đăng nhập hoặc thẻ chưa có thông tin: vẫn hiện nút gọi 115/114/113, kèm nút "Đăng nhập" hoặc "Điền" (UC06). 3a. Chưa có số người thân: nút gọi và nhắn người thân được ẩn, thay bằng lời nhắc thêm số (UC06). |
| Hậu điều kiện | Thông tin thẻ và vị trí không được gửi cho người khác trừ khi người dùng tự bấm gọi hoặc gửi tin. |

**Bảng 3.16: UC08 – Tra cứu từ điển**

| Mục | Nội dung |
|---|---|
| Mã UC | UC08 |
| Tên UC | Tra cứu từ điển |
| Actor | Người dùng |
| Mô tả | Tìm ký hiệu theo chủ đề hoặc từ khóa, xem hình động người ký thật và đánh dấu yêu thích. |
| Điều kiện tiên quyết | Không bắt buộc đăng nhập. |
| Luồng chính | 1. Người dùng mở tab Từ điển & Học; hệ thống đọc bảng `signs`. 2. Người dùng chọn chủ đề hoặc gõ từ khóa có dấu hoặc không dấu. 3. Hệ thống bỏ dấu và lọc danh sách. 4. Người dùng chạm một ký hiệu. 5. Hệ thống mở chi tiết và phát hình động dựng từ quỹ đạo khung xương mẫu. |
| Luồng ngoại lệ | 3a. Không có kết quả: gợi ý chọn "Tất cả". 5a. Người dùng chọn tốc độ 0.5x: phát lại chậm. 5b. Người dùng bấm sao: cập nhật `signs.favorite`. 5c. Đã đăng nhập và lần đầu xem ký hiệu: đưa vào lịch ôn tập, cộng 1 điểm. |
| Hậu điều kiện | Trạng thái yêu thích được lưu trên máy; tiến độ học được cập nhật nếu đã đăng nhập. |

**Bảng 3.17: UC09 – Luyện tập với camera**

| Mục | Nội dung |
|---|---|
| Mã UC | UC09 |
| Tên UC | Luyện tập với camera |
| Actor | Người dùng; Cloud Firestore (khi đã đăng nhập) |
| Mô tả | Người dùng xem động tác mẫu rồi tự ra dấu; mô hình chấm điểm theo xác suất nhận đúng ký hiệu mẫu. |
| Điều kiện tiên quyết | Đã cấp quyền camera; ký hiệu có trong mô hình. |
| Luồng chính | 1. Người dùng bấm "Luyện tập với camera". 2. Hệ thống hiện động tác mẫu và bật camera. 3. Người dùng ra dấu rồi hạ tay. 4. Hệ thống tính điểm = xác suất của ký hiệu mẫu × 100. 5. Ký hiệu mẫu đứng đầu và điểm ≥ 60: báo "Chính xác". 6. Hệ thống cập nhật Leitner, điểm tốt nhất, cộng 3 điểm ngày và tăng số bài đạt. 7. Hệ thống hiện kết quả với lựa chọn "Xong" hoặc "Luyện lại". |
| Luồng ngoại lệ | 5a. Chưa đạt và còn lượt: phản hồi theo vị trí của ký hiệu mẫu, sang lượt tiếp. 5b. Hết 3 lượt: kết thúc chưa đạt, ghi Leitner "sai". 6a. Chưa đăng nhập: không ghi tiến độ, báo một lần. 6b. Bật đóng góp và ký hiệu mẫu trong top-3: lưu tọa độ khung xương vào `contrib_samples`. |
| Hậu điều kiện | Khi đã đăng nhập: `signs/{code}` có hộp và hạn ôn mới; `daily/{ngày}` được cộng điểm nếu đạt. |

**Bảng 3.18: UC10 – Làm quiz và ôn tập**

| Mục | Nội dung |
|---|---|
| Mã UC | UC10 |
| Tên UC | Làm quiz và ôn tập |
| Actor | Người dùng; Cloud Firestore (khi đã đăng nhập) |
| Mô tả | Trả lời câu hỏi nhận biết ký hiệu qua hình động; chế độ ôn tập ưu tiên ký hiệu đến hạn theo Leitner. |
| Điều kiện tiên quyết | Từ điển có ít nhất 4 ký hiệu. |
| Luồng chính | 1. Người dùng chọn "Ôn tập" hoặc "Quiz". 2. Hệ thống tạo tối đa 10 câu hỏi (ôn tập: ký hiệu đến hạn; quiz: ký hiệu đã kiểm định). 3. Với mỗi câu, hệ thống phát hình động và hiện 4 lựa chọn, ưu tiên lựa chọn cùng chủ đề. 4. Người dùng chọn đáp án; hệ thống chấm, cộng điểm nếu đúng, cập nhật hộp Leitner. 5. Hết câu hỏi, hệ thống hiện kết quả. |
| Luồng ngoại lệ | 2a. Chưa đăng nhập hoặc không có ký hiệu đến hạn: chuyển sang quiz ngẫu nhiên và báo lý do. 5a. Là quiz (không phải ôn tập): cập nhật kỷ lục và số quiz hoàn hảo. |
| Hậu điều kiện | Hộp Leitner của các ký hiệu đã hỏi được cập nhật (khi đã đăng nhập). |

**Bảng 3.19: UC11 – Dạy ký hiệu riêng**

| Mục | Nội dung |
|---|---|
| Mã UC | UC11 |
| Tên UC | Dạy ký hiệu riêng |
| Actor | Người dùng |
| Mô tả | Thêm ký hiệu mới bằng 5 mẫu, lưu embedding trên máy, không cần huấn luyện lại mô hình. |
| Điều kiện tiên quyết | Đã cấp quyền camera; mô hình nạp thành công. |
| Luồng chính | 1. Người dùng mở màn Dạy và nhập tên ký hiệu. 2. Bấm "Bắt đầu ghi 5 mẫu". 3. Ra dấu một mẫu rồi hạ tay. 4. Hệ thống kiểm tra độ nhất quán với các mẫu trước và nhận mẫu. 5. Lặp đến đủ 5 mẫu. 6. Hệ thống lưu 5 embedding vào `custom_signs` và nạp lại nguyên mẫu cho bộ nhận dạng. |
| Luồng ngoại lệ | 1a. Tên rỗng hoặc dài hơn 40 ký tự: báo lỗi. 4a. Mẫu có cosine < 0,5: yêu cầu ra dấu lại, không tính mẫu. 2a. Người dùng bấm "Hủy" giữa chừng: bỏ các mẫu đã ghi. 6a. Người dùng xóa ký hiệu đã dạy: xóa các dòng tương ứng và nạp lại bộ nhận dạng. |
| Hậu điều kiện | Ký hiệu mới được nhận dạng ở mọi màn có camera. |

**Bảng 3.20: UC12 – Xem thành tích và đặt mục tiêu**

| Mục | Nội dung |
|---|---|
| Mã UC | UC12 |
| Tên UC | Xem thành tích và đặt mục tiêu |
| Actor | Người dùng (đã đăng nhập); Cloud Firestore |
| Mô tả | Xem chuỗi ngày học, thẻ đóng băng, bản đồ nhiệt, huy hiệu và đổi mục tiêu điểm mỗi ngày. |
| Điều kiện tiên quyết | Đã đăng nhập để có dữ liệu; khách chỉ thấy thẻ mời đăng nhập. |
| Luồng chính | 1. Người dùng bấm "Thành tích". 2. Hệ thống hiển thị dữ liệu đệm rồi tải lại tiến độ từ Firestore. 3. Hệ thống tính chuỗi ngày học, thẻ đóng băng, bản đồ nhiệt và huy hiệu. 4. Người dùng chọn mục tiêu 5, 10 hoặc 20 điểm. 5. Hệ thống lưu mục tiêu và hiển thị lại. |
| Luồng ngoại lệ | 1a. Chưa đăng nhập: hiện thẻ mời đăng nhập; chọn mục tiêu sẽ mở màn đăng nhập. |
| Hậu điều kiện | `users.goal` và `daily/{hôm nay}.goal` mang mục tiêu mới. |

**Bảng 3.21: UC13 – Cài đặt nhắc học**

| Mục | Nội dung |
|---|---|
| Mã UC | UC13 |
| Tên UC | Cài đặt nhắc học |
| Actor | Người dùng; WorkManager và hệ thống thông báo của Android |
| Mô tả | Bật nhắc học hằng ngày vào giờ đã chọn; không nhắc nếu hôm nay đã đạt mục tiêu. |
| Điều kiện tiên quyết | Thiết bị Android 8.0 trở lên để có kênh thông báo. |
| Luồng chính | 1. Người dùng bật "Nhắc học hằng ngày" và chọn giờ (mặc định 20:00). 2. Hệ thống lưu cài đặt và hẹn lần chạy kế tiếp bằng WorkManager. 3. Đến giờ, hệ thống kiểm tra điểm hôm nay. 4. Chưa đạt mục tiêu: hiển thị thông báo. 5. Hệ thống hẹn lần nhắc ngày hôm sau. |
| Luồng ngoại lệ | 1a. Android 13+ chưa có quyền thông báo: hỏi quyền. 3a. Nhắc học đã tắt: không làm gì. 4a. Đã đạt mục tiêu: bỏ qua lần nhắc. |
| Hậu điều kiện | Luôn có đúng một lần nhắc được hẹn khi tính năng còn bật. |

**Bảng 3.22: UC14 – Đăng ký**

| Mục | Nội dung |
|---|---|
| Mã UC | UC14 |
| Tên UC | Đăng ký |
| Actor | Người dùng (chưa đăng nhập); Firebase Authentication |
| Mô tả | Tạo tài khoản bằng tên, email và mật khẩu để lưu lịch sử và tiến độ học. |
| Điều kiện tiên quyết | Bản ứng dụng có kết nối Firebase; có Internet. |
| Luồng chính | 1. Người dùng mở màn đăng nhập và chọn Đăng ký. 2. Nhập tên, email, mật khẩu và tích đồng ý điều khoản. 3. Hệ thống kiểm tra BR-20 đến BR-23. 4. Firebase tạo tài khoản; hệ thống gửi email xác minh và cập nhật tên hiển thị. 5. Hệ thống đóng màn hình và chạy tiếp thao tác đang chờ (nếu có). |
| Luồng ngoại lệ | 3a. Dữ liệu không hợp lệ hoặc chưa đồng ý: báo lỗi tại trường sai. 4a. Email đã có tài khoản, mất mạng hoặc lỗi khác: hiện thông báo tiếng Việt theo BR-24. |
| Hậu điều kiện | Người dùng đã đăng nhập; email xác minh đã được gửi. |

**Bảng 3.23: UC15 – Đăng nhập**

| Mục | Nội dung |
|---|---|
| Mã UC | UC15 |
| Tên UC | Đăng nhập |
| Actor | Người dùng (chưa đăng nhập); Firebase Authentication |
| Mô tả | Đăng nhập bằng email và mật khẩu. |
| Điều kiện tiên quyết | Đã có tài khoản; có Internet. |
| Luồng chính | 1. Người dùng nhập email và mật khẩu, bấm Đăng nhập. 2. Hệ thống kiểm tra email hợp lệ và mật khẩu không rỗng. 3. Firebase xác thực. 4. Hệ thống chạy tiếp thao tác đang chờ (nếu đến từ `AuthGate`) và đóng màn hình. |
| Luồng ngoại lệ | 2a. Dữ liệu không hợp lệ: báo lỗi tại trường sai. 3a. Sai thông tin: báo "Sai email hoặc mật khẩu". 3b. Thử quá nhiều lần: báo đợi ít phút. 3c. Mất mạng: báo không có kết nối. |
| Hậu điều kiện | `Account.isSignedIn()` trả về đúng. |

**Bảng 3.24: UC16 – Quên mật khẩu**

| Mục | Nội dung |
|---|---|
| Mã UC | UC16 |
| Tên UC | Quên mật khẩu |
| Actor | Người dùng (chưa đăng nhập); Firebase Authentication |
| Mô tả | Gửi email đặt lại mật khẩu. |
| Điều kiện tiên quyết | Có Internet. |
| Luồng chính | 1. Người dùng nhập email và bấm "Quên mật khẩu". 2. Hệ thống kiểm tra email hợp lệ. 3. Firebase gửi email đặt lại mật khẩu. 4. Hệ thống báo kiểm tra hộp thư. |
| Luồng ngoại lệ | 2a. Email không hợp lệ: báo lỗi tại ô email. 3a. Email chưa đăng ký: hệ thống vẫn hiện cùng thông báo. |
| Hậu điều kiện | Nếu email đã đăng ký, người dùng nhận được liên kết đặt lại mật khẩu. |

**Bảng 3.25: UC17 – Đăng xuất**

| Mục | Nội dung |
|---|---|
| Mã UC | UC17 |
| Tên UC | Đăng xuất |
| Actor | Người dùng (đã đăng nhập); Firebase Authentication |
| Mô tả | Kết thúc phiên đăng nhập và xóa dữ liệu đệm trên máy. |
| Điều kiện tiên quyết | Đã đăng nhập. |
| Luồng chính | 1. Người dùng bấm "Tài khoản" ở tab Nhật ký. 2. Hệ thống hiện menu tài khoản. 3. Người dùng chọn Đăng xuất. 4. Hệ thống kết thúc phiên, xóa bộ nhớ đệm Firestore và hiển thị trạng thái chưa đăng nhập. |
| Luồng ngoại lệ | Không có. |
| Hậu điều kiện | Không còn dữ liệu hội thoại hay tiến độ của tài khoản trong bộ đệm trên máy. |

**Bảng 3.26: UC18 – Xóa tài khoản**

| Mục | Nội dung |
|---|---|
| Mã UC | UC18 |
| Tên UC | Xóa tài khoản |
| Actor | Người dùng; Firebase Authentication; Cloud Firestore |
| Điều kiện tiên quyết | Đã đăng nhập và có Internet. |
| Hiện trạng | Client xác thực lại, lưu trạng thái theo UID và ghi dấu khóa theo UID ở `accountDeletions`. Firestore Rules chặn các phiên còn token tạo lại dữ liệu, kể cả sau khi đã xóa hồ sơ và tài khoản. Client dọn từng trang dữ liệu từ máy chủ rồi xóa hồ sơ và Auth. Người dùng có thể mở lại luồng để dọn các tài liệu còn tồn tại. |
| Luồng chính – thiết kế mục tiêu | 1. Hiển thị phạm vi xóa và yêu cầu xác nhận. 2. Xác thực lại trước thao tác xóa đầu tiên. 3. Xóa hội thoại, điểm theo ngày, tiến độ từng ký hiệu, tiến độ bài học, thẻ khẩn cấp và hồ sơ dưới `users/{uid}`. 4. Sau khi xác nhận xóa dữ liệu, xóa tài khoản Auth. 5. Sau khi cả hai bước hoàn tất, kết thúc phiên, dọn bộ nhớ đệm Firestore trên máy và thông báo kết quả. |
| Ngoại lệ – thiết kế mục tiêu | Hủy hoặc không xác thực lại được thì dừng trước khi xóa. Nếu một lô hoặc bước Auth lỗi, báo **Xóa chưa hoàn tất** và cho người dùng tiếp tục phần còn lại sau khi kết nối lại và xác thực. Lần thử lại phải chấp nhận dữ liệu đã xóa ở lần trước. |
| Hậu điều kiện – thiết kế mục tiêu | Hoàn tất khi không còn dữ liệu người dùng dưới `users/{uid}` và tài khoản Auth đã bị xóa. Thẻ khẩn cấp của tài khoản trên máy bị xóa theo. Dữ liệu riêng của thiết bị như nháp, câu nhanh và mẫu đánh vần có vòng đời lưu trữ riêng. |

**Bảng 3.27: UC19 – Quản lý hội thoại đã lưu**

| Mục | Nội dung |
|---|---|
| Mã UC | UC19 |
| Tên UC | Quản lý hội thoại đã lưu |
| Actor | Người dùng (đã đăng nhập); Cloud Firestore |
| Mô tả | Xem danh sách, xem chi tiết, chia sẻ dạng văn bản và xóa hội thoại đã lưu. |
| Điều kiện tiên quyết | Đã đăng nhập. |
| Luồng chính | 1. Người dùng mở tab Nhật ký. 2. Hệ thống tải tối đa 200 hội thoại mới nhất. 3. Người dùng chạm một hội thoại. 4. Hệ thống hiện chi tiết và bản tóm tắt (nếu có). 5. Người dùng chọn Chia sẻ, Xóa hoặc Tóm tắt. |
| Luồng ngoại lệ | 1a. Đã bật khóa Nhật ký: thực hiện UC22 trước. 5a. Xóa: hỏi xác nhận rồi xóa tài liệu. 5b. Tóm tắt: thực hiện UC20. |
| Hậu điều kiện | Hội thoại bị xóa (nếu chọn xóa) không còn trong danh sách. |

**Bảng 3.28: UC20 – Tóm tắt hội thoại bằng AI**

| Mục | Nội dung |
|---|---|
| Mã UC | UC20 |
| Tên UC | Tóm tắt hội thoại bằng AI |
| Actor | Người dùng (đã đăng nhập); Cloud Functions `aiTask`; Google Gemini; Cloud Firestore |
| Mô tả | Tạo bản tóm tắt 3–5 gạch đầu dòng, nêu rõ lời dặn, lịch hẹn, liều thuốc, số tiền hoặc việc cần làm. |
| Điều kiện tiên quyết | Đã đăng nhập; đã bật AI và đồng ý điều khoản; có Internet; `aiTask` đã được triển khai (Emulator hoặc gói Blaze). |
| Luồng chính | 1. Người dùng bấm Tóm tắt. 2. Hệ thống gửi tin nhắn tới `aiTask` với tác vụ `summarize`. 3. Máy chủ kiểm tra App Check, giới hạn đầu vào và tần suất. 4. Máy chủ dựng prompt, gọi Gemini, lọc phần trả lời. 5. Ứng dụng hiển thị bản tóm tắt và cập nhật trường `summary`. |
| Luồng ngoại lệ | 1a. AI chưa sẵn sàng: báo cần Internet hoặc cần bật AI. 3a. Vượt 60 lần/10 phút: báo dùng AI quá nhiều. 3b. Dữ liệu vượt giới hạn: lỗi `invalid-argument`. 4a. Gemini không phản hồi: báo AI tạm thời không phản hồi. |
| Hậu điều kiện | Tài liệu hội thoại có `summary` mới; nội dung tin nhắn không đổi. |

**Bảng 3.29: UC21 – Bật AI trực tuyến**

| Mục | Nội dung |
|---|---|
| Mã UC | UC21 |
| Tên UC | Bật AI trực tuyến |
| Actor | Người dùng |
| Mô tả | Bật AI để ghép câu, chọn ký hiệu và tóm tắt hội thoại, sau khi đồng ý điều khoản gửi dữ liệu. |
| Điều kiện tiên quyết | Không bắt buộc đăng nhập. |
| Luồng chính | 1. Người dùng bật "Dùng AI khi có Internet" trong Cài đặt. 2. Lần đầu bật, hệ thống hiện hộp nêu rõ dữ liệu được gửi (thẻ khẩn cấp không bao giờ được gửi). 3. Người dùng chọn "Đồng ý & bật". 4. Hệ thống lưu sự đồng ý và bật AI. |
| Luồng ngoại lệ | 2a. Đã đồng ý trước đó: bật ngay. 3a. Người dùng chọn Không: giữ AI tắt. 4a. Người dùng bấm "Kiểm tra kết nối AI": hệ thống gọi thử và hiện kết quả. |
| Hậu điều kiện | `ai_consent` và `ai_enabled` đều là `true`. |

**Bảng 3.30: UC22 – Khóa Nhật ký**

| Mục | Nội dung |
|---|---|
| Mã UC | UC22 |
| Tên UC | Khóa Nhật ký |
| Actor | Người dùng; BiometricPrompt của Android |
| Mô tả | Yêu cầu xác thực sinh trắc học hoặc mã PIN trước khi mở tab Nhật ký. |
| Điều kiện tiên quyết | Thiết bị có sinh trắc học hoặc khóa màn hình. |
| Luồng chính | 1. Người dùng bật "Khóa Nhật ký" trong Cài đặt. 2. Khi mở tab Nhật ký, hệ thống hiện hộp xác thực. 3. Người dùng xác thực thành công. 4. Hệ thống hiển thị Nhật ký. 5. Rời ứng dụng thì khóa lại. |
| Luồng ngoại lệ | 1a. Thiết bị không có khóa màn hình: báo cần đặt khóa trước, giữ công tắc tắt. 3a. Xác thực thất bại hoặc hủy: giữ ở tab Phiên dịch. |
| Hậu điều kiện | Nhật ký chỉ hiện sau khi xác thực trong phiên hiện tại. |

**Bảng 3.31: UC23 – Đóng góp dữ liệu**

| Mục | Nội dung |
|---|---|
| Mã UC | UC23 |
| Tên UC | Đóng góp dữ liệu |
| Actor | Người dùng |
| Mô tả | Bật lưu tọa độ khung xương khi luyện tập và dạy ký hiệu, xuất file để gửi nhóm phát triển, hoặc xóa dữ liệu đã lưu. |
| Điều kiện tiên quyết | Không bắt buộc đăng nhập. |
| Luồng chính | 1. Người dùng mở mục Đóng góp dữ liệu; hệ thống hiện số mẫu đã lưu. 2. Người dùng bật đóng góp. 3. Từ đó UC09 và UC11 lưu tọa độ khung xương vào `contrib_samples`. 4. Người dùng bấm "Gửi dữ liệu"; hệ thống xuất file `.json.gz` kèm mã ẩn danh và mở email soạn sẵn cho quản trị viên. |
| Luồng ngoại lệ | 4a. Chưa có mẫu: nút gửi bị vô hiệu. 4b. Người dùng chọn Xóa và xác nhận: xóa toàn bộ mẫu. |
| Hậu điều kiện | File xuất không chứa hình ảnh và không gắn tài khoản. |

**Bảng 3.32: UC24 – Đánh vần chữ cái**

| Mục | Nội dung |
|---|---|
| Mã UC | UC24 |
| Tên UC | Đánh vần chữ cái |
| Actor | Người dùng |
| Điều kiện tiên quyết | Thiết bị hỗ trợ camera và đã cấp quyền. |
| Luồng chính | 1. Chọn Đánh vần trong tab Phiên dịch. 2. Ra dấu một chữ rồi hạ tay hoặc bấm **Chốt chữ**. 3. Hệ thống tách đoạn và phân loại. 4. Chữ đủ ngưỡng được nối tự động. Nếu cần xác nhận, người dùng chọn chữ đúng và app lưu mẫu từ đoạn vừa ghi. 5. Người dùng có thể sửa chữ, thêm dấu thanh, rồi bấm **Thêm từ** để chuyển từ sang dải từ. |
| Ngoại lệ | Nếu chưa đủ khung hoặc chưa nhận ra chữ, người dùng có thể xem **Mẫu** và thử lại. Khi có gợi ý, có thể chọn **Chữ khác…** hoặc bỏ chữ. Nếu camera không dùng được, nhập chữ là phương án thay thế. |
| Hậu điều kiện | Từ đã ghép được đưa vào luồng tạo câu của UC01. Mẫu cá nhân nằm trong bộ nhớ riêng của app và có thể xóa từ mục **Mẫu**. |

---

[← Mục lục](README.md)
