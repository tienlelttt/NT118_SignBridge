[← Mục lục](README.md)

## 3. Yêu cầu chức năng (tiếp)

### 3.4. Sơ đồ Use Case

Các sơ đồ trong mục 3.4 đến 3.5 được vẽ bằng StarUML (file nguồn `docs/so-do/SignBridge.mdj`). Quy ước: đường liền không mũi tên là liên kết giữa actor và Use Case; mũi tên tam giác rỗng là quan hệ tổng quát hóa giữa hai actor; mũi tên nét đứt `<<include>>` đi từ Use Case gốc tới phần luôn được thực hiện; mũi tên nét đứt `<<extend>>` đi từ phần chỉ xảy ra khi có điều kiện về Use Case gốc.

#### 3.4.1. Sơ đồ Use Case tổng quát

![Sơ đồ Use Case tổng quát](../hinh/brd/02_uc_tong_quat.png)

*Hình 3.1: Sơ đồ Use Case tổng quát*

Ứng dụng chỉ có một actor chính là Người dùng: người khiếm thính, người nghe hay người đang học ký hiệu đều dùng cùng một bộ chức năng trên cùng thiết bị, nên không tách vai. Actor đặt giữa sơ đồ, nối tới 18 Use Case cấp cao; các chức năng gắn với máy chủ (lưu và quản lý hội thoại, thành tích, đăng xuất, xóa tài khoản) có tiền điều kiện là đã đăng nhập, ghi trong bảng đặc tả thay vì tách thành actor riêng. Sơ đồ tổng quát nối Gemini với ca tóm tắt. Gemini cũng có thể ghép câu và trích ký hiệu trong hai chiều phiên dịch; Quên mật khẩu và Tóm tắt là hai Use Case mở rộng (extend). Nhân viên y tế không được vẽ vì họ chỉ đọc màn hình người dùng đưa ra, không thao tác với hệ thống.

#### 3.4.2. Sơ đồ Use Case chi tiết

![Sơ đồ Use Case chi tiết phân hệ Phiên dịch](../hinh/brd/02_uc_phien_dich.png)

*Hình 3.2: Sơ đồ Use Case chi tiết phân hệ Phiên dịch*

Phiên dịch ký hiệu sang chữ dùng nhận dạng qua camera. Chọn ứng viên, ghép câu bằng AI, đọc to và đánh vần là các phần mở rộng có điều kiện. Gõ chữ là cách nhập thay thế. Ở chiều lời nói sang chữ, người nghe nói qua micro hoặc gõ chữ. Hệ thống hiển thị phụ đề và tô đậm phần đã có ký hiệu.

![Sơ đồ Use Case chi tiết phân hệ Câu nhanh và Khẩn cấp](../hinh/brd/02_uc_cau_nhanh.png)

*Hình 3.3: Sơ đồ Use Case chi tiết phân hệ Câu nhanh và Khẩn cấp*

Quản lý thẻ câu nhanh được mở rộng bởi thêm, sửa, xóa, khôi phục thẻ mặc định và xem danh sách thẻ; sửa và xóa đều bao gồm bước xem danh sách để chọn thẻ, còn lọc theo nhóm là phần mở rộng của xem danh sách. Dùng thẻ câu nhanh bao gồm chọn thẻ trong danh sách và phóng to kèm phát loa. Gọi trợ giúp khẩn cấp luôn bao gồm hiển thị thẻ toàn màn hình, và bốn nút gọi 115/114/113, gọi người thân, nhắn tin người thân, đọc to là các phần mở rộng.

![Sơ đồ Use Case chi tiết phân hệ Từ điển và Học](../hinh/brd/02_uc_hoc.png)

*Hình 3.4: Sơ đồ Use Case chi tiết phân hệ Từ điển và Học*

Tra cứu từ điển được mở rộng bởi lọc theo chủ đề, tìm không dấu và xem chi tiết ký hiệu; từ màn chi tiết, người học có thể đánh dấu yêu thích, xem chậm 0.5x hoặc chuyển sang luyện tập với camera. Luyện tập luôn bao gồm chấm điểm bằng mô hình; lưu tiến độ học là phần mở rộng của cả luyện tập và quiz vì chỉ xảy ra khi đã đăng nhập. Ôn tập ký hiệu đến hạn mở rộng quiz, đặt mục tiêu ngày mở rộng xem thành tích, xóa ký hiệu đã dạy mở rộng dạy ký hiệu riêng.

![Sơ đồ Use Case chi tiết phân hệ Tài khoản và Nhật ký](../hinh/brd/02_uc_tai_khoan.png)

*Hình 3.5: Sơ đồ Use Case chi tiết phân hệ Tài khoản và Nhật ký*

Quản lý tài khoản được mở rộng bởi đăng ký, đăng nhập, đăng xuất và xóa tài khoản; quên mật khẩu là phần mở rộng của đăng nhập. Quản lý hội thoại đã lưu được mở rộng bởi lưu hội thoại (từ màn Phiên dịch) và xem chi tiết hội thoại; chia sẻ, tóm tắt bằng AI và xóa hội thoại đều thực hiện trên màn chi tiết nên là phần mở rộng của xem chi tiết.

![Sơ đồ Use Case chi tiết Cài đặt ứng dụng](../hinh/brd/02_uc_cai_dat.png)

*Hình 3.6: Sơ đồ Use Case chi tiết Cài đặt ứng dụng*

Cài đặt ứng dụng gom các tùy chọn: nhắc học, AI trực tuyến, giọng đọc và giao diện, khóa Nhật ký, đóng góp dữ liệu. Bật nhắc học bao gồm xin quyền thông báo (Android 13 trở lên), bật AI bao gồm đồng ý điều khoản gửi dữ liệu, khóa Nhật ký bao gồm xác thực sinh trắc học. Xuất và xóa dữ liệu đóng góp là phần mở rộng của đóng góp dữ liệu.

### 3.5. Sơ đồ hoạt động và sơ đồ tuần tự

Sơ đồ hoạt động (vẽ bằng StarUML) chia ba làn: tác nhân, hệ thống và nơi lưu dữ liệu hoặc dịch vụ ngoài; hộp chữ in hoa là bảng hoặc collection được đọc, ghi. Sơ đồ tuần tự theo mô hình Boundary – Control – Entity: Boundary là màn hình Android, Control là lớp xử lý và Entity là nơi lưu dữ liệu. UC03 và UC18 dùng vai trò ở mức thiết kế mục tiêu. Các sơ đồ mô tả chức năng đã có dùng tên lớp và phương thức khi phù hợp.

#### 3.5.1. UC01 – Phiên dịch ký hiệu sang chữ

![Sơ đồ hoạt động UC01 – Phiên dịch ký hiệu sang chữ](../hinh/brd/03_hd_uc01.png)

*Hình 3.7: Sơ đồ hoạt động UC01 – Phiên dịch ký hiệu sang chữ*

Luồng từ/cụm từ nạp mô hình và ký hiệu tự dạy, rồi xử lý từng đoạn ký hiệu. Câu được ghép bằng AI hoặc trên máy, ghi vào nháp và hiển thị chữ lớn. Đọc tự động phụ thuộc cài đặt giọng đọc. Luồng đánh vần dùng sơ đồ UC24.

![Sơ đồ tuần tự UC01 – Phiên dịch ký hiệu sang chữ](../hinh/brd/04_sd_uc01.png)

*Hình 3.8: Sơ đồ tuần tự UC01 – Phiên dịch ký hiệu sang chữ*

`TranslateFragment` khởi tạo `SignSession`, đối tượng này nạp `VslClassifier` một lần và dùng lại cho mọi ký hiệu. Trong khung `loop`, mỗi lần hạ tay sinh một lời gọi `classify` và khung `alt` tách hai trường hợp tự nhận và chờ người dùng chọn. Bước ghép câu dùng `GeminiClient` khi AI sẵn sàng, ngược lại xử lý ngay trong `TranslateFragment`; kết quả cuối cùng được ghi vào bảng nháp trước khi hiển thị.

#### 3.5.2. UC02 – Phiên dịch lời nói sang chữ

![Sơ đồ hoạt động UC02 – Phiên dịch lời nói sang chữ](../hinh/brd/03_hd_uc02.png)

*Hình 3.9: Sơ đồ hoạt động UC02 – Phiên dịch lời nói sang chữ*

Người dùng có hai cách nhập: nói qua dịch vụ nhận dạng giọng nói của Android hoặc gõ chữ; hai nhánh gộp lại ở bước ghi câu vào hội thoại. Nhánh nói có điểm dừng sớm khi nhận dạng thất bại, kèm thông báo cách khắc phục. Việc chọn ký hiệu ưu tiên AI nhưng luôn có bộ khớp offline dự phòng, và khi không khớp ký hiệu nào người khiếm thính vẫn đọc được phụ đề.

![Sơ đồ tuần tự UC02 – Phiên dịch lời nói sang chữ](../hinh/brd/04_sd_uc02.png)

*Hình 3.10: Sơ đồ tuần tự UC02 – Phiên dịch lời nói sang chữ*

`SpeechInput` trả kết quả tạm thời qua `onPartial` để phụ đề hiện ngay khi người nghe còn đang nói, rồi trả câu cuối qua `onFinal` hoặc mã lỗi qua `onError`. Sau khi ghi nháp, khung `alt` chọn giữa `GeminiClient.extractSigns` và `SignMatcher.match`. Khi có ký hiệu khớp, `coverage` xác định đoạn được tô đậm trong phụ đề. Nếu nhập bằng bàn phím, hệ thống xử lý trực tiếp câu đã gõ.

#### 3.5.3. UC03 – Lưu hội thoại

![Sơ đồ hoạt động UC03 – Lưu hội thoại](../hinh/brd/03_hd_uc03.png)

*Hình 3.11: Sơ đồ hoạt động UC03 – Lưu hội thoại*

**Thiết kế mục tiêu.** Sau khi xác nhận tên, hệ thống giữ bản có thể khôi phục và ghi theo tài khoản. Yêu cầu chờ khi mất mạng. Nháp của lần lưu chỉ bị xóa sau khi máy chủ xác nhận; khi bị từ chối, người dùng có thể khôi phục và thử lại.

![Sơ đồ tuần tự UC03 – Lưu hội thoại](../hinh/brd/04_sd_uc03.png)

*Hình 3.12: Sơ đồ tuần tự UC03 – Lưu hội thoại*

**Thiết kế mục tiêu.** Mỗi lần lưu có một mã hội thoại dùng lại khi thử lại. Triển khai dùng SQLite và WorkManager. Xem tiêu chí AC-03.1–AC-03.6.

#### 3.5.4. UC04 – Dùng thẻ câu nhanh

![Sơ đồ hoạt động UC04 – Dùng thẻ câu nhanh](../hinh/brd/03_hd_uc04.png)

*Hình 3.13: Sơ đồ hoạt động UC04 – Dùng thẻ câu nhanh*

Danh sách thẻ được đọc từ `QUICK_CARDS` ngay khi mở tab. Bước lọc theo nhóm là tùy chọn và không làm thay đổi dữ liệu. Hộp chữ lớn vừa hiển thị vừa đọc to, và giọng đọc dừng khi người dùng đóng hộp.

![Sơ đồ tuần tự UC04 – Dùng thẻ câu nhanh](../hinh/brd/04_sd_uc04.png)

*Hình 3.14: Sơ đồ tuần tự UC04 – Dùng thẻ câu nhanh*

`QuickCardsFragment` lấy danh sách thẻ qua `DbHelper.getCards`. Khi chạm thẻ, `BigTextDialog` được mở và gọi `Speaker.speak`; khi đóng hộp, `Speaker.stop` được gọi để không còn tiếng đọc sót lại. Khung `opt` thể hiện bước lọc nhóm không bắt buộc.

#### 3.5.5. UC05 – Quản lý thẻ câu nhanh

![Sơ đồ hoạt động UC05 – Quản lý thẻ câu nhanh](../hinh/brd/03_hd_uc05.png)

*Hình 3.15: Sơ đồ hoạt động UC05 – Quản lý thẻ câu nhanh*

Sơ đồ tổng quát thể hiện bước chọn chức năng với bốn nhánh Thêm, Sửa, Xóa, Khôi phục, sau đó hệ thống chuyển sang chức năng tương ứng. Danh sách thẻ luôn được đọc từ `QUICK_CARDS` trước khi người dùng thao tác.

![Sơ đồ hoạt động UC05 – Sửa thẻ câu nhanh](../hinh/brd/03_hd_uc05_sua.png)

*Hình 3.16: Sơ đồ hoạt động UC05 – Sửa thẻ câu nhanh*

Luồng sửa thẻ lặp lại bước nhập cho đến khi nội dung hợp lệ: nếu nội dung rỗng hoặc dài hơn 200 ký tự, hệ thống báo lỗi và đưa người dùng về biểu mẫu. Khi hợp lệ, hệ thống ghi vào `QUICK_CARDS` rồi làm mới danh sách. Các luồng thêm và xóa có cùng cấu trúc, chỉ khác thao tác ghi vào bảng.

![Sơ đồ tuần tự UC05 – Sửa thẻ câu nhanh](../hinh/brd/04_sd_uc05.png)

*Hình 3.17: Sơ đồ tuần tự UC05 – Sửa thẻ câu nhanh*

Sơ đồ tuần tự minh họa luồng sửa thẻ, luồng tiêu biểu của Use Case. Việc kiểm tra hợp lệ diễn ra ngay trong `QuickCardsFragment`; khung `alt` tách trường hợp lỗi và trường hợp lưu. Khi hợp lệ, `DbHelper.updateCard` cập nhật bản ghi rồi `getCards` tải lại danh sách để hiển thị.

#### 3.5.6. UC06 – Cập nhật thẻ khẩn cấp

![Sơ đồ hoạt động UC06 – Cập nhật thẻ khẩn cấp](../hinh/brd/03_hd_uc06.png)

*Hình 3.18: Sơ đồ hoạt động UC06 – Cập nhật thẻ khẩn cấp*

Hệ thống kiểm tra đăng nhập trước; chưa đăng nhập thì hiện hộp "Cần đăng nhập", đăng nhập xong mới mở biểu mẫu. Thông tin hiện có được đọc từ `EMERGENCY_CARD` (các khóa `em_*` trong SharedPreferences riêng của tài khoản) để điền sẵn biểu mẫu. Vòng lặp kiểm tra đưa người dùng về bước nhập khi có trường không hợp lệ. Chỉ khi tất cả trường hợp lệ, hệ thống mới ghi trên máy, chuyển sang chế độ xem rồi đồng bộ lên tài khoản khi có mạng.

![Sơ đồ tuần tự UC06 – Cập nhật thẻ khẩn cấp](../hinh/brd/04_sd_uc06.png)

*Hình 3.19: Sơ đồ tuần tự UC06 – Cập nhật thẻ khẩn cấp*

`AuthGate.require` chỉ mở biểu mẫu khi đã đăng nhập; khung `opt` là nhánh chưa đăng nhập. `EmergencyActivity` vừa là giao diện vừa chứa hàm kiểm tra `validateField`. Khung `alt` tách trường hợp có lỗi và trường hợp lưu thành công. Dữ liệu được ghi vào bản `EMERGENCY_CARD` trên máy và đánh dấu chờ đồng bộ, sau đó `UserRepository.saveCard` ghi lên Firestore; máy chủ xác nhận thì bỏ dấu chờ. Mất mạng thì bước đồng bộ chạy lại khi có mạng.

#### 3.5.7. UC07 – Gọi trợ giúp khẩn cấp

![Sơ đồ hoạt động UC07 – Gọi trợ giúp khẩn cấp](../hinh/brd/03_hd_uc07.png)

*Hình 3.20: Sơ đồ hoạt động UC07 – Gọi trợ giúp khẩn cấp*

Nút gọi 115/114/113 luôn hiện. Đã đăng nhập và thẻ có thông tin thì hiện thêm nội dung thẻ; nếu không thì hiện nút "Đăng nhập" hoặc "Điền". Bốn thao tác được xử lý trong làn Hệ thống rồi gộp lại ở một bước chung của dịch vụ Android. Ứng dụng không tự gọi hay tự gửi tin: người dùng luôn là người bấm cuối cùng.

![Sơ đồ tuần tự UC07 – Gọi trợ giúp khẩn cấp](../hinh/brd/04_sd_uc07.png)

*Hình 3.21: Sơ đồ tuần tự UC07 – Gọi trợ giúp khẩn cấp*

`EmergencyActivity` đọc tóm tắt thẻ của tài khoản; khung `alt` đầu tách trường hợp chưa đăng nhập hoặc thẻ trống, khung `alt` sau dành cho các thao tác. Gọi điện dùng `ACTION_DIAL`, nhắn vị trí lấy vị trí hiện tại rồi dùng `ACTION_SENDTO` với nội dung soạn sẵn, đọc to dùng `Speaker`. Ứng dụng không xin quyền gọi điện hay gửi SMS vì người dùng tự xác nhận trong ứng dụng hệ thống.

#### 3.5.8. UC08 – Tra cứu từ điển

![Sơ đồ hoạt động UC08 – Tra cứu từ điển](../hinh/brd/03_hd_uc08.png)

*Hình 3.22: Sơ đồ hoạt động UC08 – Tra cứu từ điển*

Từ điển được đọc từ `SIGNS`, còn hình động lấy từ `SIGN_REFS` (tệp `vsl_refs.bin` trong assets). Bước lọc dùng chuỗi đã bỏ dấu nên người dùng gõ "cam on" vẫn tìm được "Cảm ơn". Hai thao tác thêm (xem chậm và yêu thích) là tùy chọn sau khi đã mở chi tiết.

![Sơ đồ tuần tự UC08 – Tra cứu từ điển](../hinh/brd/04_sd_uc08.png)

*Hình 3.23: Sơ đồ tuần tự UC08 – Tra cứu từ điển*

`LearnFragment` lấy toàn bộ từ điển qua `DbHelper.getAllSigns`, bỏ dấu từ khóa bằng `SignMatcher.fold` rồi tự lọc. `SignDetailActivity` đọc quỹ đạo mẫu để phát hình động. Khung `opt` thể hiện thao tác đánh dấu yêu thích ghi vào bảng `SIGNS`.

#### 3.5.9. UC09 – Luyện tập với camera

![Sơ đồ hoạt động UC09 – Luyện tập với camera](../hinh/brd/03_hd_uc09.png)

*Hình 3.24: Sơ đồ hoạt động UC09 – Luyện tập với camera*

Động tác mẫu được đọc từ `SIGN_REFS` trước khi bật camera. Vòng lặp chấm điểm kết thúc khi người học đạt hoặc hết 3 lượt, và mỗi lượt chưa đạt đều có phản hồi cụ thể. Kết quả chỉ được ghi vào `SIGN_PROGRESS` khi người học đã đăng nhập.

![Sơ đồ tuần tự UC09 – Luyện tập với camera](../hinh/brd/04_sd_uc09.png)

*Hình 3.25: Sơ đồ tuần tự UC09 – Luyện tập với camera*

Cùng một `VslClassifier` vừa dùng để phiên dịch vừa dùng để chấm điểm, nên điểm luyện tập phản ánh đúng khả năng nhận dạng thực tế. Khung `loop` giới hạn 3 lượt, khung `alt` bên trong tách trường hợp đạt và chưa đạt. Sau vòng lặp, `LearnTracker.review` ghi tiến độ vào `SIGN_PROGRESS` và `DAILY`, hoặc báo không lưu khi chưa đăng nhập.

#### 3.5.10. UC10 – Làm quiz và ôn tập

![Sơ đồ hoạt động UC10 – Làm quiz và ôn tập](../hinh/brd/03_hd_uc10.png)

*Hình 3.26: Sơ đồ hoạt động UC10 – Làm quiz và ôn tập*

Nguồn câu hỏi phụ thuộc dữ liệu trong `SIGN_PROGRESS`: có ký hiệu đến hạn thì ôn tập, không có thì làm quiz trên ký hiệu đã kiểm định. Mỗi vòng lặp là một câu hỏi và luôn cập nhật hộp ôn tập. Kỷ lục quiz được ghi vào `USERS` sau khi kết thúc.

![Sơ đồ tuần tự UC10 – Làm quiz và ôn tập](../hinh/brd/04_sd_uc10.png)

*Hình 3.27: Sơ đồ tuần tự UC10 – Làm quiz và ôn tập*

`QuizActivity.start` dựng danh sách câu hỏi từ từ điển và tiến độ trong bộ đệm của `LearnTracker`. Mỗi câu hỏi trong khung `loop` gọi `LearnTracker.review` với điểm luyện tập -1 để chỉ cập nhật hộp Leitner. Khung `opt` cuối cùng chỉ chạy với quiz, vì ôn tập không tính kỷ lục.

#### 3.5.11. UC11 – Dạy ký hiệu riêng

![Sơ đồ hoạt động UC11 – Dạy ký hiệu riêng](../hinh/brd/03_hd_uc11.png)

*Hình 3.28: Sơ đồ hoạt động UC11 – Dạy ký hiệu riêng*

Tên ký hiệu được kiểm tra trước khi ghi mẫu. Vòng lặp chỉ dừng khi đủ 5 mẫu nhất quán: mẫu khác hẳn các mẫu trước bị loại và người dùng phải ra dấu lại. Kết quả được ghi vào `CUSTOM_SIGNS` và áp dụng ngay cho bộ nhận dạng.

![Sơ đồ tuần tự UC11 – Dạy ký hiệu riêng](../hinh/brd/04_sd_uc11.png)

*Hình 3.29: Sơ đồ tuần tự UC11 – Dạy ký hiệu riêng*

Mỗi mẫu đi qua `SignSession` và `VslClassifier` để lấy embedding 256 chiều, rồi được so với nguyên mẫu bằng `cosine`. Khung `alt` bên trong vòng lặp quyết định nhận hay loại mẫu. Sau khi `DbHelper.addCustomSample` lưu đủ 5 mẫu, `reloadCustom` cập nhật bộ nhận dạng.

#### 3.5.12. UC12 – Xem thành tích và đặt mục tiêu

![Sơ đồ hoạt động UC12 – Xem thành tích và đặt mục tiêu](../hinh/brd/03_hd_uc12.png)

*Hình 3.30: Sơ đồ hoạt động UC12 – Xem thành tích và đặt mục tiêu*

Tiến độ được đọc từ `USERS` và `DAILY` (400 ngày gần nhất) rồi tính toán ngay trên máy. Bước đổi mục tiêu là tùy chọn và ghi lại vào `USERS`. Các quy tắc tính chuỗi ngày và thẻ đóng băng nằm trong lớp `Learning`, độc lập với giao diện.

![Sơ đồ tuần tự UC12 – Xem thành tích và đặt mục tiêu](../hinh/brd/04_sd_uc12.png)

*Hình 3.31: Sơ đồ tuần tự UC12 – Xem thành tích và đặt mục tiêu*

`ProgressActivity` gọi `LearnTracker.refresh`, lớp này nhờ `UserRepository.loadProgress` đọc hồ sơ và điểm theo ngày. Hàm `render` tự tính các chỉ số hiển thị. Khung `opt` thể hiện thao tác đổi mục tiêu đi qua `LearnTracker.setGoal` và `UserRepository.setGoal`.

#### 3.5.13. UC13 – Cài đặt nhắc học

![Sơ đồ hoạt động UC13 – Cài đặt nhắc học](../hinh/brd/03_hd_uc13.png)

*Hình 3.32: Sơ đồ hoạt động UC13 – Cài đặt nhắc học*

Luồng gồm hai giai đoạn: người dùng bật nhắc học và hệ thống hẹn giờ; sau đó WorkManager tự chạy vào giờ đã chọn. Quyền thông báo chỉ được hỏi trên Android 13 trở lên. Mỗi lần chạy đều tự hẹn lần nhắc của ngày hôm sau.

![Sơ đồ tuần tự UC13 – Cài đặt nhắc học](../hinh/brd/04_sd_uc13.png)

*Hình 3.33: Sơ đồ tuần tự UC13 – Cài đặt nhắc học*

`SettingsActivity` gọi `Reminders.schedule`, lớp này đăng ký một công việc duy nhất với WorkManager. Dấu `...` tách thời điểm cài đặt và thời điểm đến giờ nhắc. Khi `doWork` chạy, khung `alt` quyết định có hiện thông báo hay không dựa trên điểm hôm nay.

#### 3.5.14. UC14 – Đăng ký

![Sơ đồ hoạt động UC14 – Đăng ký](../hinh/brd/03_hd_uc14.png)

*Hình 3.34: Sơ đồ hoạt động UC14 – Đăng ký*

Vòng lặp kiểm tra giữ người dùng ở biểu mẫu cho đến khi dữ liệu hợp lệ. Tài khoản được tạo trên `AUTH_USER` của Firebase. Email xác minh không chặn việc đăng nhập mà chỉ phục vụ khôi phục mật khẩu.

![Sơ đồ tuần tự UC14 – Đăng ký](../hinh/brd/04_sd_uc14.png)

*Hình 3.35: Sơ đồ tuần tự UC14 – Đăng ký*

`LoginActivity` dùng các hàm kiểm tra tĩnh của `Account` trước khi gọi `signUp`. Khung `alt` lồng nhau tách lỗi dữ liệu nhập và lỗi từ Firebase. Mọi lỗi từ Firebase đều đi qua `errorText` để đổi sang tiếng Việt.

#### 3.5.15. UC15 – Đăng nhập

![Sơ đồ hoạt động UC15 – Đăng nhập](../hinh/brd/03_hd_uc15.png)

*Hình 3.36: Sơ đồ hoạt động UC15 – Đăng nhập*

Biểu mẫu được kiểm tra ở phía máy trước khi gửi yêu cầu xác thực. Kết quả xác thực từ `AUTH_USER` quyết định báo lỗi hay tiếp tục. Thao tác đang chờ (ví dụ lưu hội thoại) được chạy tiếp ngay sau khi đăng nhập thành công.

![Sơ đồ tuần tự UC15 – Đăng nhập](../hinh/brd/04_sd_uc15.png)

*Hình 3.37: Sơ đồ tuần tự UC15 – Đăng nhập*

`LoginActivity` gọi `Account.signIn`, lớp này chuyển yêu cầu tới Firebase Authentication. Khi thành công, `pendingAction` do `AuthGate` để lại được thực thi. Khi thất bại, thông báo dùng chung cho sai email và sai mật khẩu để không lộ email nào có tài khoản.

#### 3.5.16. UC16 – Quên mật khẩu

![Sơ đồ hoạt động UC16 – Quên mật khẩu](../hinh/brd/03_hd_uc16.png)

*Hình 3.38: Sơ đồ hoạt động UC16 – Quên mật khẩu*

Luồng ngắn gồm một bước kiểm tra email và một yêu cầu gửi tới Firebase. Thông báo cuối cùng giống nhau dù email có tồn tại hay không. Đây là biện pháp chống dò tìm email đã đăng ký.

![Sơ đồ tuần tự UC16 – Quên mật khẩu](../hinh/brd/04_sd_uc16.png)

*Hình 3.39: Sơ đồ tuần tự UC16 – Quên mật khẩu*

`LoginActivity.forgot` kiểm tra email bằng `Account.validateEmail` rồi gọi `Account.resetPassword`. Firebase tự gửi email đặt lại mật khẩu. Ứng dụng không phân biệt kết quả để không tiết lộ thông tin tài khoản.

#### 3.5.17. UC17 – Đăng xuất

![Sơ đồ hoạt động UC17 – Đăng xuất](../hinh/brd/03_hd_uc17.png)

*Hình 3.40: Sơ đồ hoạt động UC17 – Đăng xuất*

Đăng xuất không cần xác nhận vì không làm mất dữ liệu trên máy chủ. Sau khi kết thúc phiên ở Firebase, hệ thống xóa bộ đệm cục bộ. Nhờ vậy máy dùng chung không lộ lịch sử của người dùng trước.

![Sơ đồ tuần tự UC17 – Đăng xuất](../hinh/brd/04_sd_uc17.png)

*Hình 3.41: Sơ đồ tuần tự UC17 – Đăng xuất*

`HistoryFragment` gọi `Account.signOut`, lớp này kết thúc phiên rồi nhờ `Cloud.clearLocalCache` dừng và xóa dữ liệu đệm của Firestore. Sau đó giao diện vẽ lại khu vực tài khoản và danh sách hội thoại.

#### 3.5.18. UC18 – Xóa tài khoản

![Sơ đồ hoạt động UC18 – Xóa tài khoản](../hinh/brd/03_hd_uc18.png)

*Hình 3.42: Sơ đồ hoạt động UC18 – Xóa tài khoản*

**Thiết kế mục tiêu.** Người dùng xem phạm vi xóa, xác nhận và xác thực lại trước khi hệ thống xóa dữ liệu. Khi một bước lỗi, hệ thống báo xóa chưa hoàn tất và cho tiếp tục phần còn lại.

![Sơ đồ tuần tự UC18 – Xóa tài khoản](../hinh/brd/04_sd_uc18.png)

*Hình 3.43: Sơ đồ tuần tự UC18 – Xóa tài khoản*

**Thiết kế mục tiêu.** Firestore cần xác nhận xóa dữ liệu trước bước xóa Auth. Chỉ khi cả hai bước hoàn tất thì hệ thống kết thúc phiên và báo đã xóa. Triển khai thiết lập dấu khóa theo UID trước khi dọn từng trang dữ liệu. Trạng thái cục bộ cho phép người dùng xác thực và tiếp tục sau khi mở lại ứng dụng.

#### 3.5.19. UC19 – Quản lý hội thoại đã lưu

![Sơ đồ hoạt động UC19 – Quản lý hội thoại đã lưu](../hinh/brd/03_hd_uc19.png)

*Hình 3.44: Sơ đồ hoạt động UC19 – Quản lý hội thoại đã lưu*

Danh sách được đọc từ `CONVERSATIONS` theo thời gian tạo giảm dần. Sau khi mở chi tiết, ba thao tác được xử lý ở làn Hệ thống rồi gộp lại. Chỉ thao tác xóa thay đổi dữ liệu trong `CONVERSATIONS`.

![Sơ đồ tuần tự UC19 – Quản lý hội thoại đã lưu](../hinh/brd/04_sd_uc19.png)

*Hình 3.45: Sơ đồ tuần tự UC19 – Quản lý hội thoại đã lưu*

`HistoryFragment.load` gọi `UserRepository.listConversations`; khung `opt` đầu tiên tham chiếu sơ đồ khóa Nhật ký. `ConversationActivity` lấy chi tiết bằng `getConversation`. Khung `alt` cuối có ba nhánh, trong đó nhánh tóm tắt tham chiếu sang sơ đồ của UC20.

#### 3.5.20. UC20 – Tóm tắt hội thoại bằng AI

![Sơ đồ hoạt động UC20 – Tóm tắt hội thoại bằng AI](../hinh/brd/03_hd_uc20.png)

*Hình 3.46: Sơ đồ hoạt động UC20 – Tóm tắt hội thoại bằng AI*

Hệ thống kiểm tra điều kiện sẵn sàng trước khi gọi mạng. Máy chủ AI kiểm tra App Check, giới hạn dữ liệu và tần suất rồi mới gọi Gemini. Bản tóm tắt được hiển thị và lưu vào `CONVERSATIONS`, là trường duy nhất được phép cập nhật.

![Sơ đồ tuần tự UC20 – Tóm tắt hội thoại bằng AI](../hinh/brd/04_sd_uc20.png)

*Hình 3.47: Sơ đồ tuần tự UC20 – Tóm tắt hội thoại bằng AI*

`GeminiClient` gọi Cloud Function `aiTask` với tác vụ `summarize`; prompt được dựng ở máy chủ. Khung `alt` tách trường hợp bị từ chối (vượt tần suất, dữ liệu không hợp lệ) và trường hợp gọi Gemini. Kết quả được ghi bằng `UserRepository.updateSummary`.

#### 3.5.21. UC21 – Bật AI trực tuyến

![Sơ đồ hoạt động UC21 – Bật AI trực tuyến](../hinh/brd/03_hd_uc21.png)

*Hình 3.48: Sơ đồ hoạt động UC21 – Bật AI trực tuyến*

Sự đồng ý được hỏi một lần và lưu trong `AI_CONSENT`; lần sau người dùng bật lại không cần hỏi. Nếu người dùng từ chối, AI giữ trạng thái tắt. Mọi chức năng phiên dịch vẫn chạy offline khi AI tắt.

![Sơ đồ tuần tự UC21 – Bật AI trực tuyến](../hinh/brd/04_sd_uc21.png)

*Hình 3.49: Sơ đồ tuần tự UC21 – Bật AI trực tuyến*

`SettingsActivity` hỏi `GeminiClient.hasConsent` trước khi bật. Khung `alt` lồng nhau thể hiện hộp đồng ý và hai lựa chọn của người dùng. Cả hai cờ được lưu trong thực thể `PREFERENCES` trên máy.

#### 3.5.22. UC22 – Khóa Nhật ký

![Sơ đồ hoạt động UC22 – Khóa Nhật ký](../hinh/brd/03_hd_uc22.png)

*Hình 3.50: Sơ đồ hoạt động UC22 – Khóa Nhật ký*

Hệ thống chỉ hỏi xác thực khi khóa đã bật. Hộp xác thực do Android cung cấp, ứng dụng không xử lý vân tay hay mã PIN. Khi người dùng rời ứng dụng, trạng thái mở khóa bị đặt lại.

![Sơ đồ tuần tự UC22 – Khóa Nhật ký](../hinh/brd/04_sd_uc22.png)

*Hình 3.51: Sơ đồ tuần tự UC22 – Khóa Nhật ký*

`MainActivity.needsUnlock` đọc `lock_history` và kiểm tra khả năng xác thực của thiết bị. `BiometricPrompt` trả kết quả qua `onAuthenticationSucceeded`. Khung `alt` tách trường hợp thành công và trường hợp hủy hoặc thất bại.

#### 3.5.23. UC23 – Đóng góp dữ liệu

![Sơ đồ hoạt động UC23 – Đóng góp dữ liệu](../hinh/brd/03_hd_uc23.png)

*Hình 3.52: Sơ đồ hoạt động UC23 – Đóng góp dữ liệu*

Số mẫu được đọc từ `CONTRIB_SAMPLES` để hiển thị. Ba chức năng (bật hoặc tắt, gửi, xóa) được xử lý trong làn Hệ thống rồi cập nhật lại số mẫu. Ứng dụng soạn sẵn email cho quản trị viên kèm file; người dùng tự bấm gửi, ứng dụng không tự tải lên.

![Sơ đồ tuần tự UC23 – Đóng góp dữ liệu](../hinh/brd/04_sd_uc23.png)

*Hình 3.53: Sơ đồ tuần tự UC23 – Đóng góp dữ liệu*

`SettingsActivity` lấy số mẫu qua `DbHelper.countContributions`. Nhánh gửi dữ liệu gọi `Contribution.exportIntent`, lớp này duyệt từng mẫu và ghi file nén. Nhánh xóa gọi `DbHelper.clearContributions` sau khi người dùng xác nhận.

#### 3.5.24. UC24 – Đánh vần chữ cái

![Sơ đồ hoạt động UC24 – Đánh vần chữ cái](../hinh/brd/03_hd_uc24.png)

*Hình 3.54: Sơ đồ hoạt động UC24 – Đánh vần chữ cái*

Hệ thống xử lý từng chữ và phân biệt tự nhận, yêu cầu xác nhận và yêu cầu thử lại. Người dùng sửa chữ hoặc thêm dấu nếu cần, rồi đưa từ vào dải từ của câu.

![Sơ đồ tuần tự UC24 – Đánh vần chữ cái](../hinh/brd/04_sd_uc24.png)

*Hình 3.55: Sơ đồ tuần tự UC24 – Đánh vần chữ cái*

`SignSession` dùng `FingerspellingClassifier` để phân loại đoạn đã cắt. Khi người dùng xác nhận chữ gắn với một đoạn camera, app lưu đặc trưng của đoạn đó vào tệp mẫu cá nhân trên thiết bị.

---

[← Mục lục](README.md)
