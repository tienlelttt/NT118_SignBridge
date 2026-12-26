# Rà soát bảo mật SignBridge

Phạm vi: đối chiếu tĩnh mã snapshot hiện tại với BRD và ranh giới dữ liệu; không phải kiểm thử xâm nhập hay chứng nhận đã xử lý mọi vấn đề.

| Mục | Ghi nhận từ mã hiện tại | Trạng thái / chủ xử lý |
|---|---|---|
| N-01 | UserRepository.saveConversation ghi Firestore và trả mã hội thoại mà không theo dõi đầy đủ xác nhận đồng bộ; giao diện có thể báo lưu trước khi server chấp nhận | Còn mở — Tiền |
| N-02 | firestore.rules giới hạn số messages và các trường ngoài; chưa kiểm tra đầy đủ kiểu/độ dài từng phần tử messages | Còn mở — Tiền |
| N-08 | EmergencyActivity giữ bản trên máy trong SharedPreferences thường (bản đồng bộ nằm ở Firestore, rules chỉ cho chủ tài khoản đọc); nháp ở SQLite chưa được mã hóa ở cấp ứng dụng | Còn mở — Trang cho thẻ khẩn cấp, Tiền cho lớp dữ liệu chung |
| Phân quyền | Rules dùng uid để giới hạn dữ liệu users; rateLimits không mở cho client | Cần giữ test Emulator và thử Firebase thật |
| AI tùy chọn | Bật AI cần consent; server dựng prompt và giới hạn tần suất; App Check phụ thuộc cấu hình triển khai | Không nhận đã deploy Functions trên Spark |
| Sao lưu / nhật ký | Manifest có kiểm soát backup; khóa Nhật ký sử dụng xác thực Android | Cần thử thiết bị và vòng đời thực tế |
| Khóa API | Không đóng gói khóa cá nhân; key debug nhập trong cài đặt, secret máy chủ được cấu hình ngoài repo | Giữ kiểm tra file nhạy cảm trước push |

Không tự sửa N-01/N-02/N-08 trong lần nhập lịch sử. Thay đổi bảo mật tiếp theo cần diff thực, kiểm tra hồi quy và giao đúng chủ file. Mã hóa thẻ khẩn cấp cần kế hoạch chuyển dữ liệu cũ; không chỉ thay API đọc/ghi rồi coi đã hoàn tất.

Không dùng dữ liệu y tế hay nội dung hội thoại thật để làm fixture công khai. Camera không lưu video; đóng góp dữ liệu là tùy chọn, người dùng chủ động xuất và gửi file. Kết quả kiểm tra trên máy phát triển được ghi riêng trong KIEM_TRA_TICH_HOP.md; chưa thay thế kiểm tra thiết bị và backend thật.
