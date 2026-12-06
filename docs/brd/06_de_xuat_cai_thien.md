[← Mục lục](README.md)

## 6. Đề xuất cải thiện và lưu ý

### 6.1. Điểm còn bỏ ngỏ trong mã nguồn

**Bảng 6.1: Các điểm còn bỏ ngỏ**

| Mã | Vấn đề | Ảnh hưởng | Đề xuất |
|---|---|---|---|
| N-01 | `saveConversation` trả về thành công ngay sau khi ghi vào bộ đệm, không theo dõi kết quả đồng bộ | Nếu máy chủ từ chối (ví dụ vi phạm rules), hội thoại biến mất khỏi Nhật ký mà người dùng không được báo | Lắng nghe kết quả `set()` và báo lỗi khi đồng bộ thất bại |
| N-02 | `firestore.rules` chỉ kiểm tra số phần tử `messages`, không kiểm tra kiểu và độ dài từng phần tử | Client bị sửa đổi có thể ghi phần tử sai kiểu hoặc chuỗi rất dài (vẫn bị giới hạn 1 MiB/tài liệu) | Bổ sung kiểm tra phần tử, hoặc giới hạn tổng kích thước |
| N-03 | Có hai cách xóa tài khoản: Cloud Function `deleteAccount` và `Account.deleteAccount` phía client; ứng dụng chỉ dùng cách phía client | Hàm máy chủ không được dùng; khi thêm collection mới phải sửa cả hai nơi | Vì gói Spark không chạy Cloud Functions, giữ cách phía client và ghi chú hàm máy chủ chỉ dành cho gói Blaze; mỗi collection mới phải được thêm vào `Account.deleteAccount` |
| N-04 | Hằng số `Learning.POINTS_REVIEW` khai báo nhưng không được dùng | Không có điểm riêng cho lượt ôn tập | Dùng hoặc xóa hằng số |
| N-05 | Chưa có chức năng xóa toàn bộ lịch sử hội thoại; `DbHelper` chưa có hàm tương ứng | Người dùng phải xóa từng hội thoại | Thực hiện theo nhánh `tien/history-settings` |
| N-06 | Chưa đổi tên được ký hiệu tự dạy | Phải xóa và dạy lại | Thực hiện theo nhánh `trang/custom-signs` |
| N-07 | Ngưỡng `AUTO_ACCEPT`, `AUTO_MARGIN` và tham số `VslSegmenter` chưa được đo trên điện thoại thật | Có thể tự nhận sai hoặc cắt đoạn chưa hợp lý | Đo 30 từ cốt lõi, 3 điều kiện ánh sáng theo nhánh `trang/sign-to-text-device` |
| N-08 | Thẻ khẩn cấp và nháp hội thoại lưu dạng rõ trên máy | Máy đã root hoặc bị trích xuất có thể đọc được | Cân nhắc `EncryptedSharedPreferences` cho thẻ khẩn cấp |
| N-09 | Chính sách TTL cho `rateLimits.expireAt` phải bật thủ công trên Firebase Console (đã ghi trong `firebase/README.md`), không nằm trong cấu hình deploy | Quên bật thì tài liệu đếm tích lũy theo thời gian | Đưa bước bật TTL vào danh sách kiểm tra khi triển khai |
| N-10 | Tiến độ học không được lưu khi chưa đăng nhập | Người dùng mất kết quả của các buổi học trước khi tạo tài khoản | Cân nhắc lưu tạm trên máy rồi gộp khi đăng nhập |
| N-11 | Chiều nghe → ký hiệu chưa thông báo riêng các từ không có trong từ điển | Người khiếm thính chỉ thấy phần không tô đậm | Thực hiện theo nhánh `trang/text-speech-to-sign` |
| N-12 | Chuỗi giao diện còn viết trực tiếp trong mã Java | Khó dịch và khó kiểm tra trợ năng | Tách sang `strings_<phân_hệ>.xml` theo kế hoạch commit |

### 6.2. Lưu ý khi triển khai và đánh giá

**Bảng 6.2: Lưu ý triển khai**

| Mã | Lưu ý |
|---|---|
| L-01 | Nhận dạng camera chỉ kiểm thử được trên điện thoại ARM; máy ảo x86 dùng được các chức năng còn lại. |
| L-02 | Bản release cần `google-services.json` của project Firebase thật; thiếu tệp này thì đăng nhập, Nhật ký và AI không hoạt động (phiên dịch vẫn chạy). Trên gói Spark miễn phí chỉ deploy được Auth và Firestore; `aiTask` và `deleteAccount` cần gói Blaze, nên AI trực tuyến chỉ thử được trên Firebase Emulator hoặc bằng khóa cá nhân ở bản debug. |
| L-03 | Số liệu độ chính xác hiện tại (447 từ: top-1 58,2%, top-3 72,8%; 195 từ cốt lõi: top-1 62,2%, top-3 76,4%) đo trên người ký lạ của VieSign-10K; sẽ được cập nhật sau khi huấn luyện lại với VSL400. |
| L-04 | Dữ liệu huấn luyện dùng VieSign-10K và VSL400 (CC BY 4.0) cùng Multi-VSL (chỉ phi thương mại); mọi tài liệu phát hành cần ghi công nguồn dữ liệu. |

---

[← Mục lục](README.md)
