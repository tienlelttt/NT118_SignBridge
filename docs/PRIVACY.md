# CHÍNH SÁCH QUYỀN RIÊNG TƯ – SIGNBRIDGE
Cập nhật: 27/12/2026

1. Dữ liệu xử lý ngay trên điện thoại (không gửi đi)
• Hình ảnh camera: chỉ dùng để nhận dạng ký hiệu tay ngay trên máy (MediaPipe + TensorFlow Lite). Ứng dụng không lưu, không ghi hình và không gửi hình ảnh đi đâu.
• Âm thanh micro: được chuyển thành chữ bởi dịch vụ nhận dạng giọng nói của hệ điều hành Android (có thể dùng máy chủ của Google tùy thiết lập máy). SignBridge không lưu bản ghi âm.
• Vị trí: chỉ lấy khi bạn bấm nhắn tin cho người thân trong thẻ khẩn cấp và đã cho phép. Vị trí được điền vào tin nhắn để bạn tự bấm gửi; SignBridge không lưu và không gửi lên máy chủ.
• Câu nhanh tự tạo, ký hiệu tự dạy, hội thoại đang diễn ra (bản nháp): chỉ lưu trên máy này.
• Mẫu đánh vần từ lần bạn xác nhận chữ: chỉ lưu đặc trưng chuyển động trong bộ nhớ riêng của ứng dụng. Có thể xóa trong **Phiên dịch → Đánh vần → Mẫu → Xóa mẫu của tôi**.

2. Dữ liệu lưu trên máy chủ (chỉ khi bạn đăng nhập)
• Tài khoản: Firebase Authentication lưu email và tên hiển thị. Nếu đăng ký bằng email, Firebase quản lý mật khẩu. Nếu đăng nhập bằng Google, Firebase dùng thông tin xác thực từ Google cùng email và tên hiển thị để đăng nhập vào SignBridge. SignBridge không truy cập mật khẩu Google hoặc hộp thư Gmail.
• Hội thoại bạn chủ động bấm "Lưu" và bản tóm tắt AI của hội thoại đó.
• Thẻ thông tin khẩn cấp (họ tên, năm sinh, nhóm máu, dị ứng, bệnh nền, người liên hệ, ghi chú): khi bạn bấm "Lưu" trong thẻ, app lưu một bản trên máy để xem được lúc mất mạng và một bản theo tài khoản để dùng lại trên máy khác. Thẻ điền từ phiên bản cũ vẫn chỉ nằm trên máy cho tới khi bạn bấm "Lưu" lại. Muốn xóa thông tin, hãy để trống các ô rồi bấm "Lưu". Xóa tài khoản thì bản trên máy chủ và bản trên máy đang dùng đều bị xóa.
• Tiến độ học: điểm theo ngày, chuỗi ngày học, kết quả ôn tập từng ký hiệu, điểm quiz/luyện tập.
Dữ liệu được lưu trên Google Cloud Firestore, mã hóa khi truyền và khi lưu trữ. Người dùng khác không đọc được dữ liệu của bạn.

2b. Nhóm phát triển xem được gì
Quản trị viên SignBridge dùng một trang quản trị nội bộ để hỗ trợ tài khoản và cải thiện ứng dụng. Trang này cho thấy:
• Email, tên hiển thị, cách đăng nhập, ngày tạo tài khoản và lần hoạt động gần nhất.
• Tiến độ học: điểm theo ngày, điểm từng bài, kết quả từng ký hiệu; số lượng và thời điểm các hội thoại đã lưu.
• Số liệu tổng hợp của mọi người dùng, dùng để biết bài nào khó và nên làm thêm nội dung gì. Số liệu xuất ra để phân tích chỉ có mã tài khoản, không kèm email và tên.
Quản trị viên có thể đổi tên, đặt lại mật khẩu, khóa hoặc xóa tài khoản, nhưng không xem được mật khẩu của bạn. Trang quản trị không hiển thị nội dung hội thoại và thẻ khẩn cấp. Người quản lý máy chủ có quyền kỹ thuật với toàn bộ dữ liệu lưu trên đó; nhóm phát triển không mở nội dung hội thoại và thẻ khẩn cấp, trừ khi bạn yêu cầu hỗ trợ hoặc pháp luật bắt buộc.

3. AI trực tuyến (tùy chọn, tắt mặc định cho tới khi bạn đồng ý)
Khi bạn bật và đồng ý, nội dung cần xử lý (danh sách từ ký hiệu, câu vừa nói, hoặc hội thoại cần tóm tắt) được gửi tới máy chủ của SignBridge rồi tới Google Gemini để ghép câu, chọn ký hiệu hoặc tóm tắt. Thẻ khẩn cấp không bao giờ được gửi tới AI. Khi tắt AI, ứng dụng ghép câu và khớp ký hiệu trên máy. Nhận giọng nói phụ thuộc dịch vụ và gói tiếng Việt trên thiết bị. Tóm tắt hội thoại cần AI trực tuyến.

3b. Đóng góp dữ liệu ký hiệu (tùy chọn, tắt mặc định)
Nếu bạn bật "Đóng góp mẫu ký hiệu" trong Cài đặt, khi luyện tập hoặc dạy ký hiệu mới app lưu trên máy toạ độ khung xương bàn tay và thân (không có hình ảnh, không gắn tài khoản, chỉ kèm một mã ẩn danh ngẫu nhiên của lượt cài). Dữ liệu chỉ rời máy khi bạn tự bấm "Gửi dữ liệu đã đóng góp" và gửi email mà app soạn sẵn cho quản trị viên; người nhận sẽ thấy địa chỉ email bạn dùng để gửi. Nhóm phát triển dùng dữ liệu này để huấn luyện lại mô hình nhận dạng. Bạn có thể xóa dữ liệu trên máy bất cứ lúc nào; để xóa dữ liệu đã gửi, liên hệ nhóm phát triển kèm mã ẩn danh trong tên file.

3c. Video người thật (chỉ khi bạn bấm)
Khi bạn bấm "Xem video người thật (QIPEDC)" trong màn chi tiết ký hiệu, app gửi từ đang xem (ví dụ "giúp đỡ") tới Từ điển Ngôn ngữ Ký hiệu QIPEDC của Bộ Giáo dục và Đào tạo (qipedc.moet.gov.vn) để tìm video, rồi phát video trực tuyến từ máy chủ đó. Nếu QIPEDC chưa có từ này và bạn chọn tìm ở trang khác (tudienngonngukyhieu.com), app mở trang tìm kiếm của trang đó trong trình duyệt kèm từ đang xem; khi đó dữ liệu được xử lý theo chính sách của trang. App không gửi kèm tài khoản, hình ảnh camera hay thông tin cá nhân nào; như mọi trang web, các máy chủ này thấy địa chỉ IP của bạn. Video không được tải về hay lưu vào máy.

3d. Video bài giảng
Danh sách ở mục Học → Bài giảng được tải từ máy chủ SignBridge. Khi bạn mở một video, máy chủ chứa video đó (ví dụ YouTube) thấy địa chỉ IP của bạn và xử lý theo chính sách của họ. App không gửi kèm thông tin tài khoản SignBridge.

3e. Thông báo video mới và bản cập nhật
Để gửi thông báo, app dùng Firebase Cloud Messaging của Google. Dịch vụ này tạo một mã ngẫu nhiên cho lượt cài app trên máy bạn; SignBridge không gắn mã này với tài khoản và gửi cùng một nội dung cho mọi người. Bạn có thể tắt trong Cài đặt → Thông báo.

4. Không quảng cáo, không bán dữ liệu
SignBridge không hiển thị quảng cáo, không chia sẻ hay bán dữ liệu cá nhân cho bên thứ ba. Báo cáo lỗi (Firebase Crashlytics) chỉ chứa thông tin kỹ thuật về lỗi, không chứa nội dung hội thoại.

5. Quyền của bạn
• Xóa từng hội thoại trong Nhật ký.
• Xóa tài khoản và TOÀN BỘ dữ liệu trên máy chủ: Nhật ký → Tài khoản → Xóa tài khoản. Việc xóa không thể hoàn tác.
• Đăng xuất sẽ xóa dữ liệu tài khoản khỏi bộ nhớ đệm của máy này.

6. Trẻ em
Ứng dụng phục vụ mọi lứa tuổi học ngôn ngữ ký hiệu. Người dưới 16 tuổi cần có sự đồng ý của cha mẹ/người giám hộ trước khi tạo tài khoản.

7. Nguồn dữ liệu ký hiệu
Mô hình nhận dạng và hình động ký hiệu được xây dựng từ bộ dữ liệu VieSign-10K và VSL400 (giấy phép CC BY 4.0) dưới dạng toạ độ khung xương, không chứa hình ảnh người ký. Kết quả nhận dạng có thể sai; trong tình huống y tế/khẩn cấp hãy xác nhận lại bằng chữ viết.

8. Liên hệ
Nhóm phát triển SignBridge – Trường ĐH Công nghệ Thông tin, ĐHQG TP.HCM. Mọi yêu cầu về dữ liệu cá nhân xin gửi qua mục Liên hệ trên trang Google Play của ứng dụng.
