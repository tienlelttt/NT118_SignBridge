# Kiểm thử và bảo mật

Kiểm thử chia ba mức: JVM cho nghiệp vụ/tiền xử lý/HTTP client; Emulator Suite cho backend; thiết bị Android cho camera, micro, vòng đời và hiệu năng. Kế hoạch chi tiết theo Acceptance Criteria nằm ở docs/test/KE_HOACH_KIEM_THU.md; kết quả chạy thực tế nằm ở docs/test/KIEM_TRA_TICH_HOP.md.

Kiểm tra build không chứng minh chất lượng nhận dạng trên người ký mới. Không dùng tốc độ emulator qua dịch ARM để báo cáo hiệu năng điện thoại. Thiết bị thử luồng được chỉ định là Pixel_9_Pro_API_36 với cài đặt --abi arm64-v8a; bài đo nhận dạng, micro có/không có mạng và độ trễ phải được thực hiện riêng trên điện thoại thật.

Tiến độ học, hội thoại đã lưu và thẻ y tế gắn với tài khoản Firebase; thẻ y tế có thêm một bản trên máy để xem khi mất mạng và chỉ chủ tài khoản đọc được. Dữ liệu câu nhanh, custom và nháp ở trên máy. AI tắt mặc định, cần đồng ý trước khi gửi nội dung xử lý. App không tự gửi SMS hay gọi số khẩn cấp; người dùng xác nhận trong ứng dụng hệ thống.

Các tồn đọng đáng chú ý vẫn gồm phản hồi khi đồng bộ hội thoại bị từ chối (N-01), kiểm tra từng phần tử messages trong rules (N-02) và bản trên máy của thẻ khẩn cấp và nháp lưu dạng rõ (N-08). Biên bản BAO_MAT.md ghi chủ xử lý và phạm vi kiểm tra. Lần tổ chức lịch sử không nhận đã sửa các tồn đọng này.

Không đưa google-services.json, API key, keystore, local.properties, APK/AAB hoặc dữ liệu người dùng vào repo. Giữ nguyên commit README và main theo quyết định chủ dự án; mã tích hợp nằm trên develop cho đến khi chốt bản cuối.
