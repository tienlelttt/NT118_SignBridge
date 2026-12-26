[← Mục lục](README.md)

## 1. Tổng quan dự án

### 1.1. Mục tiêu và bài toán nghiệp vụ

#### 1.1.1. Bài toán

Người khiếm thính sử dụng Ngôn ngữ Ký hiệu Việt Nam (VSL) gặp khó khăn khi giao tiếp với người nghe không biết ký hiệu, đặc biệt trong các tình huống thiết yếu như khám bệnh, mua bán, học tập và tình huống khẩn cấp. Phiên dịch viên ký hiệu không phải lúc nào cũng có mặt, còn việc viết ra giấy chậm và không tự nhiên.

#### 1.1.2. Mục tiêu

SignBridge biến một chiếc điện thoại Android thành cầu nối giao tiếp hai chiều giữa người khiếm thính và người nghe:

| Mã | Mục tiêu nghiệp vụ | Cách hệ thống đáp ứng |
|---|---|---|
| G-01 | Người khiếm thính nói được với người nghe | Nhận dạng ký hiệu VSL qua camera, ghép thành câu, hiển thị chữ lớn và đọc to bằng giọng tiếng Việt |
| G-02 | Người nghe nói được với người khiếm thính | Nhận dạng giọng nói tiếng Việt thành phụ đề, tô đậm phần đã có ký hiệu |
| G-03 | Giữ các luồng phiên dịch chính khi mất mạng | Camera, đánh vần, nhập chữ và khớp ký hiệu chạy trên máy. Nhận giọng nói offline phụ thuộc dịch vụ và gói tiếng Việt của thiết bị. Tóm tắt AI cần mạng |
| G-04 | Hỗ trợ tình huống khẩn cấp | Thẻ câu nhanh, thẻ y tế khẩn cấp, gọi 113/114/115, nhắn tin người thân |
| G-05 | Giúp người dùng học VSL | Từ điển, luyện tập có chấm điểm bằng camera, quiz, ôn tập ngắt quãng, chuỗi ngày học |
| G-06 | Tôn trọng quyền riêng tư | Không lưu ảnh camera. Tài khoản là tùy chọn. Nháp và mẫu đánh vần cá nhân nằm trên máy. Hội thoại và thẻ khẩn cấp chỉ được đồng bộ theo tài khoản khi người dùng chủ động bấm Lưu. |

### 1.2. Phạm vi hệ thống

#### 1.2.1. Trong phạm vi (In-Scope)

**Bảng 1.1: Các phân hệ trong phạm vi**

| Phân hệ | Chức năng chính | Cần đăng nhập |
|---|---|---|
| Phiên dịch | Ký hiệu theo từ/cụm từ hoặc đánh vần 29 chữ cái → chữ/giọng nói; giọng nói/chữ gõ → phụ đề; chế độ chia đôi màn hình xoay 180°; nháp hội thoại chống mất | Không (lưu vào Nhật ký thì cần) |
| Câu nhanh | Thẻ câu theo nhóm, phóng to và phát loa; thêm/sửa/xóa/khôi phục thẻ; nút SOS mở thẻ khẩn cấp | Không |
| Từ điển và Học | Từ điển VSL theo chủ đề, tìm không dấu, yêu thích; xem hình động 1x/0.5x; luyện camera chấm điểm; quiz; ôn tập Leitner; mục tiêu ngày, chuỗi ngày học, huy hiệu, nhắc học; dạy ký hiệu riêng | Xem và luyện thì không; lưu tiến độ thì cần |
| Nhật ký và Hồ sơ | Tài khoản; thẻ y tế khẩn cấp; hội thoại đã lưu, chia sẻ, xóa, tóm tắt AI; cài đặt; khóa Nhật ký bằng sinh trắc học | Lịch sử hội thoại và thông tin thẻ khẩn cấp cần |
| Backend | Firebase Auth (email/mật khẩu), Cloud Firestore (dữ liệu người dùng), Cloud Functions `aiTask` (proxy Gemini có App Check và giới hạn tần suất) | Tùy chức năng |
| Huấn luyện mô hình | Pipeline Python ngoài ứng dụng: trích landmark, huấn luyện, ghép mô hình, xuất TFLite | Không áp dụng |

#### 1.2.2. Ngoài phạm vi và giới hạn hiện tại (Out-of-Scope)

**Bảng 1.2: Ngoài phạm vi và giới hạn**

| Mã | Nội dung | Căn cứ |
|---|---|---|
| OS-01 | Nền tảng iOS và web | Dự án chỉ có module Android (`SignBridge/app`) |
| OS-02 | Nhận dạng câu ký hiệu liên tục | Mô hình phân loại từng ký hiệu rời (`VslSegmenter` cắt theo lúc hạ tay hoặc giữ yên tay) |
| OS-03 | Biểu cảm khuôn mặt trong nhận dạng và hình động | Đầu vào chỉ gồm 2 bàn tay và 11 điểm thân trên (`VslLandmarks.POINTS = 53`) |
| OS-04 | Nhận dạng camera trên thiết bị x86 (máy ảo) | MediaPipe không có bản x86; ứng dụng báo "Thiết bị không hỗ trợ nhận dạng ký hiệu" |
| OS-05 | Đăng nhập bằng mạng xã hội, số điện thoại | `Account` chỉ dùng email và mật khẩu |
| OS-06 | Giao diện quản trị | Không có màn quản trị; quản lý qua Firebase Console |
| OS-07 | Gửi tin nhắn SMS tự động | Ứng dụng chỉ mở app nhắn tin soạn sẵn, người dùng tự bấm gửi (không xin quyền SMS) |
| OS-08 | Thương mại hóa, quảng cáo | Đồ án phi thương mại, chỉ dùng gói Firebase miễn phí |
| OS-09 | Đồng bộ câu nhanh, ký hiệu tự dạy lên máy chủ | Các dữ liệu này chỉ lưu trên máy |

### 1.3. Tác nhân và quyền hạn

**Bảng 1.3: Danh sách Actor**

| Mã | Actor | Mô tả | Quyền hạn |
|---|---|---|---|
| A-01 | Người dùng | Bất kỳ ai cầm máy: người khiếm thính ra dấu, người nghe nói hoặc gõ chữ, người học ký hiệu. Ứng dụng không phân vai, hai người dùng chung một thiết bị | Chưa đăng nhập: phiên dịch, câu nhanh, gọi 115/114/113, từ điển, luyện tập, quiz, dạy ký hiệu, cài đặt. Đã đăng nhập: thêm thông tin thẻ khẩn cấp, lưu/xem/xóa hội thoại, tóm tắt AI, lưu tiến độ học, đăng xuất, xóa tài khoản; chỉ đọc/ghi dữ liệu của chính mình |
| A-05 | Nhân viên y tế, người cứu hộ | Người liên quan: đọc thẻ khẩn cấp hiển thị toàn màn hình; không thao tác với hệ thống nên không vẽ trong sơ đồ Use Case | Chỉ xem trên thiết bị của người dùng |
| A-06 | Nhóm phát triển | Nhận file dữ liệu đóng góp do người dùng chủ động gửi; huấn luyện mô hình; quản trị Firebase | Ngoài ứng dụng |
| S-01 | Firebase Auth | Dịch vụ xác thực | Hệ thống ngoài |
| S-02 | Cloud Firestore | Cơ sở dữ liệu đám mây có bộ nhớ đệm offline | Hệ thống ngoài |
| S-03 | Cloud Functions (`aiTask`) | Proxy gọi Gemini, kiểm tra đầu vào, giới hạn tần suất | Hệ thống ngoài |
| S-04 | Google Gemini API | Ghép câu, trích ký hiệu và tóm tắt hội thoại qua `aiTask` | Hệ thống ngoài, tùy chọn |
| S-05 | Dịch vụ Android | SpeechRecognizer, TextToSpeech, BiometricPrompt, WorkManager, Dialer, SMS app | Hệ thống ngoài |

### 1.4. Kiến trúc tổng quan

![Sơ đồ kiến trúc tổng quan hệ thống](../hinh/brd/01_kien_truc.png)

*Hình 1.1: Sơ đồ kiến trúc tổng quan hệ thống*

Toàn bộ chuỗi nhận dạng ký hiệu (camera, trích landmark, cắt đoạn, phân loại) chạy trên thiết bị và chỉ đọc mô hình trong assets, nên chiều ký hiệu sang chữ hoạt động không cần mạng. SQLite giữ dữ liệu không gắn tài khoản như từ điển, câu nhanh, nháp hội thoại và ký hiệu tự dạy; SharedPreferences giữ cài đặt và bản trên máy của thẻ khẩn cấp (mỗi tài khoản một tệp riêng) để xem được khi mất mạng. Mẫu đánh vần cá nhân nằm trong tệp riêng của ứng dụng. Khi người dùng đăng nhập, lớp truy cập dữ liệu ghi lịch sử, tiến độ học và thẻ khẩn cấp lên Firestore qua bộ nhớ đệm offline. AI trực tuyến đi qua Cloud Function `aiTask` có App Check và giới hạn tần suất, khóa API chỉ nằm ở máy chủ.

![Sơ đồ triển khai](../hinh/brd/01_trien_khai.png)

*Hình 1.2: Sơ đồ triển khai*

Ứng dụng được cài trên điện thoại Android 7.0 trở lên dùng chip ARM, kèm mô hình VSL, MediaPipe và cơ sở dữ liệu SQLite. Authentication và Firestore chạy trên Google Cloud vùng asia-southeast1; Cloud Function `aiTask` chỉ chạy được khi project dùng gói Blaze, nên với gói Spark miễn phí AI trực tuyến chỉ thử được trên Firebase Emulator. Bản debug nối tới Emulator trên máy phát triển qua địa chỉ 10.0.2.2.

---

[← Mục lục](README.md)
