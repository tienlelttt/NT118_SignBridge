# Báo cáo đồ án NT118 — SignBridge

## 1. Bài toán và phạm vi

SignBridge là ứng dụng Android Java hỗ trợ giao tiếp hai chiều giữa người dùng Ngôn ngữ Ký hiệu Việt Nam và người nghe trên cùng một điện thoại. App có bốn tab: Phiên dịch, Câu nhanh, Từ điển và Học, Nhật ký và Hồ sơ. Màn hình chia đôi có thể xoay nửa trên 180 độ cho hai người đối diện.

Nhận dạng VSL và khớp từ cốt lõi chạy trên thiết bị. Nhận giọng nói phụ thuộc dịch vụ Android và gói tiếng Việt của máy; không cam kết micro luôn hoạt động khi mất mạng. Gemini là tùy chọn, tắt mặc định và cần đồng ý. Tài khoản, hội thoại đã lưu, tiến độ học và thẻ khẩn cấp dùng Firebase; phiên dịch, câu nhanh và nút gọi khẩn cấp không cần đăng nhập, còn thông tin thẻ khẩn cấp thì cần.

## 2. Kiến trúc và công nghệ

Android 7.0+ (minSdk 24), targetSdk 36, mã Java 17, Gradle 8.13; dòng lệnh build trên máy nhóm dùng JDK 21. CameraX thu khung hình; MediaPipe Hand/Pose trích 53 điểm; mô hình Conv1D + Transformer xử lý 64 khung bằng LiteRT. Đây là pipeline VSL chuỗi, thay cho mô hình minh họa 15 hình tay tĩnh trước đây.

SQLite lưu từ điển, câu nhanh, nháp, ký hiệu tự dạy và dữ liệu đóng góp; SharedPreferences lưu tùy chọn và bản trên máy của thẻ khẩn cấp theo từng tài khoản. Firebase Auth dùng email/mật khẩu; Firestore lưu dữ liệu theo uid, gồm cả thẻ khẩn cấp, và có đệm offline. Functions AI có App Check, giới hạn đầu vào và tần suất; không nhận đã triển khai Functions trên gói Spark.

## 3. Hai chiều phiên dịch

Ký hiệu → landmark → cắt đoạn → phân loại top-3 → tự nhận theo ngưỡng hoặc người dùng chọn → ghép câu → chữ lớn/TTS. Chiều ngược lại dùng giọng nói/chữ gõ → khớp cụm từ → phụ đề có tô đậm phần đã có ký hiệu. Mô hình chưa xử lý câu ký hiệu liên tục hoặc biểu cảm khuôn mặt. Xem chuong_phien_dich.md để có mô tả chi tiết.

## 4. Từ điển, Học và dữ liệu

Từ điển dựa trên 1.173 nhãn của mô hình, có 447 nhãn đánh dấu kiểm định. Người học có xem chậm, yêu thích, luyện camera, quiz, Leitner, mục tiêu ngày, streak và huy hiệu. Luyện được khi là khách; lưu tiến độ cần tài khoản. Custom sử dụng năm mẫu embedding trên máy, không huấn luyện lại.

Pipeline Python hỗ trợ trích landmark, đánh giá tách người ký, few-shot, ghép mô hình và xuất TFLite. Các bộ bổ sung và học chuyển giao là công cụ mở rộng; lần nhập mã này không thực hiện huấn luyện VSL400 mới.

## 5. Số liệu và giới hạn đánh giá

| Tập từ | Top-1 | Top-3 | Nguồn |
|---|---:|---:|---|
| 447 từ kiểm định | 62,0% | 78,5% | Ghép 3 mô hình huấn luyện thêm VSL400, test người ký lạ VieSign |
| 195 từ cốt lõi | 62,7% | 82,2% | Cùng báo cáo |

Không dùng số liệu 99,9% trên dữ liệu tổng hợp của bản minh họa cũ làm kết quả VSL. Không coi kết quả fixture TFLite là độ chính xác camera thực tế. Biên bản kiểm tra tự động và thời gian chạy thực ở docs/test/KIEM_TRA_TICH_HOP.md. Kiểm thử điện thoại thật, micro nhiều điều kiện mạng và hiệu năng còn chờ.

## 6. Kiểm thử và bảo mật

JVM kiểm tra nghiệp vụ, tiền xử lý và lỗi client; backend có unit và Emulator tests. Bài thử thiết bị phải ghi thiết bị/API/ABI, ánh sáng, mạng và kết quả thực. Các vấn đề N-01/N-02/N-08 về phản hồi đồng bộ, kiểm tra messages và lưu trữ dạng rõ vẫn được ghi nhận; xem chuong_kiem_thu_bao_mat.md và docs/test/BAO_MAT.md.

## 7. Giao diện và demo

![Câu nhanh](../docs/hinh/readme/01_cau_nhanh.png)

![Từ điển và Học](../docs/hinh/readme/02_tu_dien_hoc.png)

![Nhật ký](../docs/hinh/readme/04_nhat_ky.png)

Ảnh giao diện được kế thừa từ tài liệu nguồn, không thay thế biên bản chạy điện thoại thật. Demo nên thể hiện gõ chữ/giọng nói, ký hiệu, đường dự phòng offline, câu nhanh và trạng thái cần đăng nhập khi lưu. Không tự gọi số cứu hộ trong demo.

## 8. Phân công và quản lý mã nguồn

Trang phụ trách phiên dịch, giọng nói, camera, câu nhanh/khẩn cấp và phương pháp kiểm thử. Tiền phụ trách dữ liệu, mô hình, Học, Tài khoản/Nhật ký và tài liệu nghiệp vụ. Phân công file và lịch nhập mã được duyệt ở docs/PHAN_CONG.md và docs/KE_HOACH_REPO_NOP.md. Mã tích hợp vào develop; main chỉ nhận bản cuối khi được chốt.

## 9. Nguồn dữ liệu và cài đặt

VieSign-10K được ghi công theo CC BY 4.0 trong tài liệu ML và README. VSL400 (CC BY 4.0) được dùng thêm khi huấn luyện bản hiện tại: 2.348 video của 170 từ trùng VieSign; tập test người ký lạ VieSign giữ nguyên. App đóng gói trọng số và tọa độ, không đóng gói video người ký. Dự án phục vụ học tập, phi thương mại.

Mở SignBridge/ bằng Android Studio; giữ JDK 21 tại C:\Users\Admin\.jdks\jdk-21.0.13.1+2 cho Gradle. Cài emulator Pixel_9_Pro_API_36 bằng --abi arm64-v8a; đo hiệu năng trên điện thoại thật. Thiếu google-services.json thì dùng chức năng offline hoặc Firebase Emulator; xin cấu hình thật từ thành viên backend và không commit file này.
