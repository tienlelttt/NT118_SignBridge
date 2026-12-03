# TÀI LIỆU PHÂN TÍCH NGHIỆP VỤ VÀ ĐẶC TẢ YÊU CẦU (BRD/SRS)

**Hệ thống:** SignBridge – Ứng dụng phiên dịch Ngôn ngữ Ký hiệu Việt Nam hai chiều trên Android

| Thuộc tính | Giá trị |
|---|---|
| Phiên bản tài liệu | 1.0 |
| Ngày lập | 19/11/2026 |
| Phiên bản ứng dụng được phân tích | `versionName 1.1.0`, nhánh `feature/vsl-production` |
| Môn học | NT118 – Lập trình ứng dụng trên thiết bị di động |
| Nhóm thực hiện | Thùy Trang, Tiền Lê |
| Cơ sở phân tích | Mã nguồn `SignBridge/app`, `firebase/`, `SignBridge/ml/`, tài liệu trong `docs/` |

**Quy ước:** Tài liệu chỉ mô tả hành vi đã có trong mã nguồn tại thời điểm lập. Những điểm còn bỏ ngỏ hoặc chưa hoàn thiện được ghi riêng ở Mục 6. Các tham chiếu dạng `Lớp.HẰNG_SỐ` trỏ tới mã nguồn Java trong `SignBridge/app/src/main/java/com/signbridge/`.

## Mục lục

1. [Tổng quan dự án](#1-tổng-quan-dự-án)
2. [Quy tắc nghiệp vụ](#2-quy-tắc-nghiệp-vụ)
3. [Yêu cầu chức năng](#3-yêu-cầu-chức-năng)
4. [Yêu cầu phi chức năng](#4-yêu-cầu-phi-chức-năng)
5. [Mô hình dữ liệu](#5-mô-hình-dữ-liệu)
6. [Đề xuất cải thiện và lưu ý](#6-đề-xuất-cải-thiện-và-lưu-ý)

---

## 1. Tổng quan dự án

### 1.1. Mục tiêu và bài toán nghiệp vụ

#### 1.1.1. Bài toán

Người khiếm thính sử dụng Ngôn ngữ Ký hiệu Việt Nam (VSL) gặp khó khăn khi giao tiếp với người nghe không biết ký hiệu, đặc biệt trong các tình huống thiết yếu như khám bệnh, mua bán, học tập và tình huống khẩn cấp. Phiên dịch viên ký hiệu không phải lúc nào cũng có mặt, còn việc viết ra giấy chậm và không tự nhiên.

#### 1.1.2. Mục tiêu

SignBridge biến một chiếc điện thoại Android thành cầu nối giao tiếp hai chiều giữa người khiếm thính và người nghe:

| Mã | Mục tiêu nghiệp vụ | Cách hệ thống đáp ứng |
|---|---|---|
| G-01 | Người khiếm thính nói được với người nghe | Nhận dạng ký hiệu VSL qua camera, ghép thành câu, hiển thị chữ lớn và đọc to bằng giọng tiếng Việt |
| G-02 | Người nghe nói được với người khiếm thính | Nhận dạng giọng nói tiếng Việt thành phụ đề và hình động ký hiệu dựng từ khung xương người ký thật |
| G-03 | Dùng được ở mọi nơi, kể cả không có mạng | Mô hình nhận dạng chạy hoàn toàn trên máy; AI trực tuyến chỉ là tùy chọn |
| G-04 | Hỗ trợ tình huống khẩn cấp | Thẻ câu nhanh, thẻ y tế khẩn cấp, gọi 113/114/115, nhắn tin người thân |
| G-05 | Giúp người dùng học VSL | Từ điển, luyện tập có chấm điểm bằng camera, quiz, ôn tập ngắt quãng, chuỗi ngày học |
| G-06 | Tôn trọng quyền riêng tư | Không lưu ảnh, không bắt buộc tài khoản, dữ liệu nhạy cảm chỉ nằm trên máy |

### 1.2. Phạm vi hệ thống

#### 1.2.1. Trong phạm vi (In-Scope)

**Bảng 1.1: Các phân hệ trong phạm vi**

| Phân hệ | Chức năng chính | Cần đăng nhập |
|---|---|---|
| Phiên dịch | Ký hiệu → chữ/giọng nói; giọng nói/chữ gõ → phụ đề + hình động ký hiệu; chế độ chia đôi màn hình xoay 180°; nháp hội thoại chống mất | Không (lưu vào Nhật ký thì cần) |
| Câu nhanh | Thẻ câu theo nhóm, phóng to và phát loa; thêm/sửa/xóa/khôi phục thẻ; nút SOS mở thẻ khẩn cấp | Không |
| Từ điển và Học | Từ điển VSL theo chủ đề, tìm không dấu, yêu thích; xem hình động 1x/0.5x; luyện camera chấm điểm; quiz; ôn tập Leitner; mục tiêu ngày, chuỗi ngày học, huy hiệu, nhắc học; dạy ký hiệu riêng | Xem và luyện thì không; lưu tiến độ thì cần |
| Nhật ký và Hồ sơ | Tài khoản; thẻ y tế khẩn cấp; hội thoại đã lưu, chia sẻ, xóa, tóm tắt AI; cài đặt; khóa Nhật ký bằng sinh trắc học | Lịch sử hội thoại cần |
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
| OS-09 | Đồng bộ thẻ khẩn cấp, câu nhanh, ký hiệu tự dạy lên máy chủ | Các dữ liệu này chỉ lưu trên máy |

### 1.3. Tác nhân và quyền hạn

**Bảng 1.3: Danh sách Actor**

| Mã | Actor | Mô tả | Quyền hạn |
|---|---|---|---|
| A-01 | Người khiếm thính | Người dùng chính, ra dấu VSL trước camera hoặc gõ chữ | Toàn bộ chức năng không cần tài khoản |
| A-02 | Người nghe | Người đối diện, nói hoặc gõ tiếng Việt trên cùng thiết bị | Dùng chiều nghe → ký hiệu trong màn Phiên dịch |
| A-03 | Khách | Người dùng chưa đăng nhập (A-01 hoặc A-02) | Phiên dịch, câu nhanh, thẻ khẩn cấp, từ điển, luyện tập, quiz, dạy ký hiệu; không lưu lịch sử và tiến độ |
| A-04 | Thành viên | Người dùng đã đăng nhập Firebase Auth | Quyền của Khách, thêm lưu/xem/xóa hội thoại, tóm tắt AI, lưu tiến độ học, xóa tài khoản; chỉ đọc/ghi dữ liệu của chính mình |
| A-05 | Nhân viên y tế, người cứu hộ | Người liên quan: đọc thẻ khẩn cấp hiển thị toàn màn hình; không thao tác với hệ thống nên không vẽ trong sơ đồ Use Case | Chỉ xem trên thiết bị của người khiếm thính |
| A-06 | Nhóm phát triển | Nhận file dữ liệu đóng góp do người dùng chủ động gửi; huấn luyện mô hình; quản trị Firebase | Ngoài ứng dụng |
| S-01 | Firebase Auth | Dịch vụ xác thực | Hệ thống ngoài |
| S-02 | Cloud Firestore | Cơ sở dữ liệu đám mây có bộ nhớ đệm offline | Hệ thống ngoài |
| S-03 | Cloud Functions (`aiTask`) | Proxy gọi Gemini, kiểm tra đầu vào, giới hạn tần suất | Hệ thống ngoài |
| S-04 | Google Gemini API | Mô hình ngôn ngữ ghép câu, trích ký hiệu, tóm tắt | Hệ thống ngoài |
| S-05 | Dịch vụ Android | SpeechRecognizer, TextToSpeech, BiometricPrompt, WorkManager, Dialer, SMS app | Hệ thống ngoài |

### 1.4. Kiến trúc tổng quan

![Sơ đồ kiến trúc tổng quan hệ thống](hinh/brd/01_kien_truc.png)

*Hình 1.1: Sơ đồ kiến trúc tổng quan hệ thống*

Toàn bộ chuỗi nhận dạng ký hiệu (camera, trích landmark, cắt đoạn, phân loại) chạy trên thiết bị và chỉ đọc mô hình trong assets, nên chiều ký hiệu sang chữ hoạt động không cần mạng. SQLite giữ dữ liệu không gắn tài khoản như từ điển, câu nhanh, nháp hội thoại và ký hiệu tự dạy; SharedPreferences giữ cài đặt và thẻ khẩn cấp. Khi người dùng đăng nhập, lớp truy cập dữ liệu ghi lịch sử và tiến độ học lên Firestore qua bộ nhớ đệm offline. AI trực tuyến đi qua Cloud Function `aiTask` có App Check và giới hạn tần suất, khóa API chỉ nằm ở máy chủ.

![Sơ đồ triển khai](hinh/brd/01_trien_khai.png)

*Hình 1.2: Sơ đồ triển khai*

Ứng dụng được cài trên điện thoại Android 7.0 trở lên dùng chip ARM, kèm mô hình VSL, MediaPipe và cơ sở dữ liệu SQLite. Authentication và Firestore chạy trên Google Cloud vùng asia-southeast1; Cloud Function `aiTask` chỉ chạy được khi project dùng gói Blaze, nên với gói Spark miễn phí AI trực tuyến chỉ thử được trên Firebase Emulator. Bản debug nối tới Emulator trên máy phát triển qua địa chỉ 10.0.2.2.

---

## 2. Quy tắc nghiệp vụ

### 2.1. Nhận dạng ký hiệu

**Bảng 2.1: Quy tắc nhận dạng ký hiệu**

| Mã | Quy tắc | Nguồn |
|---|---|---|
| BR-01 | Mỗi khung hình được chuẩn hóa thành 53 điểm (21 điểm mỗi bàn tay, 11 điểm thân trên) × (x, y, z); đầu vào mô hình là 64 khung (lấy mẫu lại từ đoạn ký hiệu). | `VslLandmarks.T`, `POINTS`, `POSE_IDX` |
| BR-02 | Một đoạn ký hiệu bắt đầu khi tay xuất hiện và kết thúc khi mất tay liên tiếp 6 khung, hoặc đạt 150 khung, hoặc tay giữ yên 18 khung sau khi đã có ít nhất 26 khung có tay. Đoạn có dưới 8 khung có tay bị loại. | `VslSegmenter.MIN_FRAMES = 8`, `MAX_FRAMES = 150`, `END_MISSING = 6`, `STILL_FRAMES = 18` |
| BR-03 | Tay được coi là "đứng yên" khi cổ tay dịch chuyển dưới 0,006 chiều cao ảnh mỗi khung. | `VslSegmenter.STILL_EPS` |
| BR-04 | Mỗi lần phân loại trả về tối đa 3 ứng viên khác nhau (không phân biệt hoa thường). | `new SignSession(..., 3, ...)` |
| BR-05 | Ứng dụng tự nhận từ khi và chỉ khi: ứng viên đầu là lớp đã kiểm định trên người ký lạ hoặc ký hiệu tự dạy, xác suất ≥ 0,70 và hơn ứng viên thứ hai ≥ 0,25. | `TranslateFragment.AUTO_ACCEPT`, `AUTO_MARGIN` |
| BR-06 | Nếu không đủ điều kiện BR-05, chỉ các ứng viên có điểm ≥ 0,08 được đưa ra để người dùng chạm chọn; không còn ứng viên nào thì báo "Chưa nhận ra – hãy ra dấu lại". | `TranslateFragment.MIN_CANDIDATE` |
| BR-07 | Khi bật "Tự ghép câu khi hạ tay", câu được ghép sau 3,5 giây kể từ lúc hạ tay, nếu đã có từ và không còn ứng viên chờ chọn. | `TranslateFragment.AUTO_FINALIZE_MS`, khóa `auto_finalize` |
| BR-08 | Mô hình có 1.173 nhãn, trong đó 447 nhãn được đánh dấu đã kiểm định (cột thứ hai trong `vsl_labels.txt` bằng 1). Chỉ nhãn đã kiểm định được tự nhận theo BR-05. | `assets/vsl_labels.txt`, `VslClassifier.isVerified` |
| BR-09 | Số lớp của `vsl_labels.txt` phải khớp số đầu ra của mô hình; không khớp thì không nạp mô hình. | `VslClassifier` constructor |
| BR-10 | Từ điển trên máy đồng bộ theo "dấu vân tay" của `vsl_labels.txt`: thêm mã mới, cập nhật mã cũ (giữ yêu thích), xóa mã không còn trong mô hình. | `DbHelper.syncDictionary` |

### 2.2. Ghép câu và chiều nghe → ký hiệu

**Bảng 2.2: Quy tắc ghép câu và khớp ký hiệu**

| Mã | Quy tắc | Nguồn |
|---|---|---|
| BR-11 | Ghép câu offline: nối các từ, viết hoa chữ đầu, chuẩn hóa dấu câu, thêm dấu chấm nếu câu chưa có dấu kết thúc. | `TranslateFragment.localCompose` |
| BR-12 | Khi AI sẵn sàng, câu được ghép bằng Gemini; nếu lỗi hoặc trả về rỗng thì dùng BR-11 và báo "dùng chế độ offline". Các từ người dùng thêm trong lúc AI đang ghép không bị xóa. | `TranslateFragment.finalizeSentence` |
| BR-13 | Khớp chữ → ký hiệu offline theo cách tham lam, ưu tiên cụm dài nhất (tối đa 5 từ). | `SignMatcher.MAX_WORDS` |
| BR-14 | Từ đơn thuộc nhóm hư từ và xưng hô (em, anh, chị, bạn, có, không, của, ...) bị bỏ qua; cụm dài hơn chứa chúng vẫn được khớp (ví dụ "không hiểu"). | `SignMatcher.SKIP_SINGLE` |
| BR-15 | Các cụm có nghĩa khác khi tách rời (vui lòng, làm ơn, xin mời, phải không, được không, ...) không được khớp phần nào. | `SignMatcher.BLOCK_PHRASES` |
| BR-16 | Hai ký hiệu giống nhau liền kề chỉ phát một lần. | `SignMatcher.match` |
| BR-17 | Phần câu đã có ký hiệu được tô đậm và gạch chân trong phụ đề để người khiếm thính biết phần nào cần đọc chữ. | `SignMatcher.coverage`, `TranslateFragment.playSigns` |
| BR-18 | Khi AI sẵn sàng, ký hiệu được trích bằng Gemini nhưng chỉ chấp nhận mã nằm trong từ vựng (tối đa 8); kết quả rỗng hoặc lỗi thì dùng BR-13. | `functions/prompts.js` (`extract`), `TranslateFragment.onHearingText` |
| BR-19 | Khi đọc to câu, micro đang nghe được tắt để không thu lại chính giọng đọc. | `TranslateFragment.deliverSentence` |

### 2.3. Tài khoản và phân quyền

**Bảng 2.3: Quy tắc tài khoản và phân quyền**

| Mã | Quy tắc | Nguồn |
|---|---|---|
| BR-20 | Email bắt buộc, tối đa 254 ký tự, đúng dạng `x@y.zz`. | `Account.validateEmail` |
| BR-21 | Mật khẩu khi đăng ký dài 8–128 ký tự, có ít nhất một chữ cái và một chữ số. | `Account.validatePassword` |
| BR-22 | Tên hiển thị bắt buộc, tối đa 40 ký tự. | `Account.validateName` |
| BR-23 | Đăng ký phải tích đồng ý điều khoản. Email xác minh được gửi nhưng không chặn đăng nhập. | `LoginActivity`, `Account.signUp` |
| BR-24 | Lỗi Firebase Auth được đổi sang thông báo tiếng Việt; sai email và sai mật khẩu dùng chung một thông báo "Sai email hoặc mật khẩu". | `Account.errorText` |
| BR-25 | Thao tác cần tài khoản đi qua `AuthGate`: chưa đăng nhập thì giải thích lý do, mở màn đăng nhập và tự chạy tiếp thao tác sau khi đăng nhập thành công. Bản không có máy chủ thì báo không thể đăng nhập. | `AuthGate.require` |
| BR-26 | Đăng xuất xóa bộ nhớ đệm Firestore trên máy. | `Account.signOut`, `Cloud.clearLocalCache` |
| BR-27 | Xóa tài khoản xóa mọi tài liệu `conversations`, `daily`, `signs` và tài liệu `users/{uid}` (theo lô tối đa 450 thao tác) rồi mới xóa tài khoản Auth. | `Account.deleteAccount` |
| BR-28 | Firestore chỉ cho phép người dùng đọc/ghi dữ liệu dưới `users/{uid}` của chính mình; `rateLimits` cấm mọi truy cập từ client. | `firestore.rules` |
| BR-29 | Khóa Nhật ký chỉ bật được khi thiết bị có sinh trắc học hoặc khóa màn hình; rời ứng dụng là khóa lại. | `SettingsActivity`, `MainActivity.needsUnlock` |

### 2.4. Hội thoại

**Bảng 2.4: Quy tắc hội thoại**

| Mã | Quy tắc | Nguồn |
|---|---|---|
| BR-30 | Mỗi câu của hai bên được ghi ngay vào bảng nháp SQLite để không mất khi ứng dụng bị tắt. | `TranslateFragment.addMessage`, `DbHelper.addDraft` |
| BR-31 | Không lưu hội thoại rỗng. Tên mặc định "Hội thoại HH:mm dd/MM"; tên rỗng thành "Hội thoại"; tối đa 80 ký tự. | `TranslateFragment.saveConversation`, `UserRepository.MAX_TITLE` |
| BR-32 | Một hội thoại lưu tối đa 300 câu gần nhất, mỗi câu tối đa 1.000 ký tự. | `UserRepository.MAX_MESSAGES`, `MAX_TEXT` |
| BR-33 | Nội dung hội thoại đã lưu là bất biến; chỉ trường `summary` (tối đa 2.000 ký tự) được cập nhật. | `firestore.rules` (conversations) |
| BR-34 | Danh sách Nhật ký hiển thị tối đa 200 hội thoại mới nhất. | `UserRepository.listConversations` |
| BR-35 | Bắt đầu hội thoại mới phải xác nhận; nội dung chưa lưu bị xóa. | `TranslateFragment.newConversation` |

### 2.5. Câu nhanh và thẻ khẩn cấp

**Bảng 2.5: Quy tắc câu nhanh và thẻ khẩn cấp**

| Mã | Quy tắc | Nguồn |
|---|---|---|
| BR-36 | Nội dung thẻ câu nhanh bắt buộc, tối đa 200 ký tự; biểu tượng để trống thì dùng "💬". | `QuickCardsFragment.showCardDialog` |
| BR-37 | Nhóm thẻ: Khẩn cấp, Y tế, Đời sống, Mua sắm, Trường học. Ứng dụng có 20 thẻ mặc định; "Khôi phục" chỉ thêm lại thẻ mặc định đã xóa, không đụng thẻ người dùng tự tạo. | `Topics.CARDS`, `SeedData` |
| BR-38 | Mọi trường của thẻ khẩn cấp đều không bắt buộc; mỗi trường tối đa 200 ký tự. | `EmergencyActivity.validateField` |
| BR-39 | Năm sinh là số trong khoảng 1900 đến năm hiện tại. | như trên |
| BR-40 | Nhóm máu thuộc A, B, AB, O, có thể kèm + hoặc -. | như trên |
| BR-41 | Số điện thoại người liên hệ là số Việt Nam dạng `0xxxxxxxxx` hoặc `+84xxxxxxxxx` (9–10 chữ số sau đầu số), cho phép dấu cách, dấu chấm, gạch ngang. | như trên |
| BR-42 | Gọi điện dùng `ACTION_DIAL` (người dùng bấm gọi); nhắn tin mở app SMS với nội dung soạn sẵn kèm thông tin thẻ. Nút gọi/nhắn người thân bị vô hiệu khi chưa có số. | `EmergencyActivity.showView` |
| BR-43 | Thẻ khẩn cấp không bao giờ được gửi tới AI hay máy chủ. | Hộp đồng ý AI trong `SettingsActivity` |

### 2.6. Học tập

**Bảng 2.6: Quy tắc học tập**

| Mã | Quy tắc | Nguồn |
|---|---|---|
| BR-44 | Điểm: xem ký hiệu mới +1, trả lời quiz đúng +1, đạt bài luyện camera +3. | `Learning.POINTS_*` |
| BR-45 | Mục tiêu ngày chỉ nhận 5, 10 hoặc 20 điểm; mặc định 10. | `Learning.GOALS`, `firestore.rules` |
| BR-46 | Một ngày được tính vào chuỗi khi điểm ngày đó ≥ mục tiêu của ngày đó. Ngày tính theo giờ địa phương của máy. | `Learning.streak` |
| BR-47 | Cứ 7 ngày đạt liên tiếp được 1 thẻ đóng băng, giữ tối đa 2 thẻ; ngày lỡ được thẻ giữ chuỗi. Hôm nay chưa đạt thì chuỗi chưa bị ngắt. | `Learning.FREEZE_EVERY`, `MAX_FREEZES` |
| BR-48 | Ôn tập Leitner 5 hộp, khoảng ôn 1, 2, 4, 7, 15 ngày. Đúng thì lên một hộp, sai thì về hộp 1. Ký hiệu ở hộp ≥ 3 được coi là "đã thuộc". | `Learning.INTERVALS`, `review`, `mastered` |
| BR-49 | Lần đầu xem một ký hiệu (khi đã đăng nhập) đưa ký hiệu vào hộp 1, hạn ôn ngày mai. | `LearnTracker.seen`, `UserRepository.markSeen` |
| BR-50 | Luyện camera: tối đa 3 lượt; đạt khi mô hình xếp ký hiệu mẫu ở vị trí đầu và điểm ≥ 60/100. | `PracticeActivity.PASS`, `ATTEMPTS` |
| BR-51 | Quiz gồm 10 câu. Quiz hoàn hảo là 10/10. Chế độ ôn tập không cập nhật kỷ lục quiz. | `QuizActivity.QUESTIONS`, `LearnTracker.quizFinished` |
| BR-52 | Mười huy hiệu theo chuỗi dài nhất (3, 7, 30, 100 ngày), số ký hiệu đã thuộc (10, 50, 200), số bài luyện đạt (1, 50) và quiz hoàn hảo. | `Learning.badges` |
| BR-53 | Chưa đăng nhập thì tiến độ không được lưu; ứng dụng báo một lần mỗi phiên. | `LearnTracker.canSave` |
| BR-54 | Nhắc học mặc định 20:00, chỉ khi người dùng bật; không nhắc nếu hôm nay đã đạt mục tiêu. Android 13+ xin quyền thông báo khi bật. | `Reminders`, `SettingsActivity` |

### 2.7. Ký hiệu tự dạy và đóng góp dữ liệu

**Bảng 2.7: Quy tắc ký hiệu tự dạy và đóng góp dữ liệu**

| Mã | Quy tắc | Nguồn |
|---|---|---|
| BR-55 | Tên ký hiệu tự dạy bắt buộc, tối đa 40 ký tự. Mỗi ký hiệu cần 5 mẫu. | `TeachSignActivity.SAMPLES` |
| BR-56 | Mẫu có độ tương đồng cosine < 0,5 so với trung bình các mẫu trước bị từ chối và yêu cầu ra dấu lại. | `TeachSignActivity.MIN_CONSISTENCY` |
| BR-57 | Điểm ký hiệu tự dạy quy từ cosine: 0,40 → 0; 0,65 → 0,70 (ngưỡng tự nhận); từ khoảng 0,76 trở lên → 1. | `VslClassifier.customScore` |
| BR-58 | Đóng góp dữ liệu tắt mặc định. Khi bật, chỉ lưu tọa độ khung xương (không lưu ảnh) từ bài luyện (khi ký hiệu mẫu nằm trong top-3) và từ lúc dạy ký hiệu. | `Contribution.record`, `PracticeActivity.onSign` |
| BR-59 | File xuất là `.json.gz` gắn mã ẩn danh ngẫu nhiên 12 ký tự theo lượt cài, không gắn tài khoản; người dùng tự chọn kênh gửi. | `Contribution.exportIntent` |

### 2.8. AI trực tuyến

**Bảng 2.8: Quy tắc AI trực tuyến**

| Mã | Quy tắc | Nguồn |
|---|---|---|
| BR-60 | AI chỉ chạy khi đồng thời: đã bật, đã đồng ý điều khoản gửi dữ liệu, có đường gọi (máy chủ, hoặc khóa cá nhân ở bản debug) và có Internet. | `GeminiClient.isReady` |
| BR-61 | Bật AI lần đầu phải qua hộp đồng ý nêu rõ dữ liệu được gửi. | `SettingsActivity` (`ai_enabled`) |
| BR-62 | Cloud Function chỉ nhận 3 loại tác vụ `compose`, `extract`, `summarize`; prompt được dựng phía máy chủ. | `functions/prompts.js` |
| BR-63 | Giới hạn đầu vào: tối đa 20 gloss × 60 ký tự; câu 500 ký tự; từ vựng 1.500 mục; 300 tin nhắn × 1.000 ký tự. | `prompts.js` `LIMITS` |
| BR-64 | Mỗi người dùng (theo uid, hoặc IP khi chưa đăng nhập) gọi tối đa 60 lần trong 10 phút. | `functions/index.js` `RATE` |
| BR-65 | Cloud Function yêu cầu App Check (trừ trên emulator); thử lần lượt `gemini-flash-lite-latest` rồi `gemini-flash-latest` khi gặp lỗi 404/429/500/503. | `functions/index.js` |

---

## 3. Yêu cầu chức năng

### 3.1. Danh sách yêu cầu chức năng

**Bảng 3.1: Danh sách yêu cầu chức năng**

| Mã | Tên tính năng | Mô tả ngắn | Trạng thái |
|---|---|---|---|
| FR-01 | Nhận dạng ký hiệu qua camera | Camera trước/sau, vẽ khung xương lên ảnh, thanh tiến độ khi đang ra dấu | Đã có; ngưỡng chưa chỉnh trên máy thật |
| FR-02 | Tự nhận từ và gợi ý 3 ứng viên | Áp dụng BR-05, BR-06; chip "Không phải" để bỏ | Đã có |
| FR-03 | Ghép câu và đọc to | Ghép offline hoặc bằng AI, hiển thị chữ lớn, tự đọc TTS | Đã có |
| FR-04 | Người khiếm thính gõ chữ | Gõ câu để hiển thị và đọc to | Đã có |
| FR-05 | Nhận dạng giọng nói | Nghe một lần hoặc phụ đề liên tục, hiện chữ ngay khi đang nói | Đã có |
| FR-06 | Người nghe gõ chữ | Gõ câu tối đa 300 ký tự thay cho nói | Đã có |
| FR-07 | Chữ → hình động ký hiệu | Phát chuỗi hình động khung xương, tô đậm phần đã có ký hiệu | Đã có; chưa báo riêng từ ngoài từ điển |
| FR-08 | Chế độ chia đôi màn hình | Xoay nửa trên 180° cho người ngồi đối diện | Đã có |
| FR-09 | Thanh gợi ý từ | 8 từ dùng nhiều nhất, bổ sung bằng từ mặc định | Đã có |
| FR-10 | Nháp hội thoại chống mất | Khôi phục nội dung khi mở lại ứng dụng | Đã có |
| FR-11 | Lưu hội thoại vào Nhật ký | Cần đăng nhập, đặt tên hội thoại | Đã có |
| FR-12 | Câu nhanh | Lọc nhóm, phóng to chữ và phát loa, thêm/sửa/xóa/khôi phục | Đã có; còn lỗi cắt emoji ghép (theo kế hoạch) |
| FR-13 | Thẻ khẩn cấp | Nhập, xem toàn màn hình, đọc to, gọi 113/114/115, gọi/nhắn người thân | Đã có |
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
| FR-24 | Xóa tài khoản | Xóa toàn bộ dữ liệu máy chủ rồi xóa tài khoản | Đã có |
| FR-25 | Nhật ký hội thoại | Danh sách, xem chi tiết, chia sẻ dạng văn bản, xóa | Đã có |
| FR-26 | Tóm tắt hội thoại bằng AI | 3–5 gạch đầu dòng, nêu rõ lời dặn, lịch hẹn, liều thuốc | Đã có |
| FR-27 | Khóa Nhật ký | Xác thực sinh trắc học hoặc mã PIN khi mở tab Nhật ký | Đã có |
| FR-28 | Cài đặt | AI, giọng đọc (tốc độ, cao độ), nhắc học, tự ghép câu, giao diện sáng/tối, kiểm tra kết nối AI | Đã có; chưa có xóa toàn bộ lịch sử |
| FR-29 | Đóng góp dữ liệu | Bật/tắt, xuất file, xóa mẫu đã lưu | Đã có |
| FR-30 | Chính sách quyền riêng tư | Hiển thị nội dung `privacy_vi.txt` | Đã có; cần bổ sung ghi công VSL400 |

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

*Là người nghe, tôi muốn nói tiếng Việt để người khiếm thính đọc được phụ đề và xem hình động ký hiệu.*

**Bảng 3.3: Acceptance Criteria của US-02**

| Mã | Loại | Given / When / Then |
|---|---|---|
| AC-02.1 | Happy Case | Khi tôi nhấn micro và nói, thì chữ hiện dần ngay trong lúc nói; nói xong thì câu được ghi vào hội thoại, máy rung và hình động các ký hiệu khớp được phát. |
| AC-02.2 | Happy Case | Phần câu đã có ký hiệu được tô đậm, gạch chân; phần còn lại giữ chữ thường. |
| AC-02.3 | Edge Case | Khi câu chỉ gồm hư từ hoặc xưng hô (ví dụ "em ơi"), thì không phát ký hiệu nào và ẩn khung hình động. |
| AC-02.4 | Error Case | Khi mất mạng và máy chưa có gói nhận dạng tiếng Việt offline, thì hiện "Chưa tải gói nhận dạng tiếng Việt offline – hãy bật mạng hoặc tải gói trong Cài đặt". |
| AC-02.5 | Error Case | Khi không nghe rõ, thì hiện "Không nghe rõ, hãy thử nói lại"; ở chế độ phụ đề liên tục thì tự nghe lại. |
| AC-02.6 | Edge Case | Khi AI trả về danh sách rỗng hoặc lỗi, thì dùng bộ khớp offline. |

#### 3.2.3. US-03: Lưu hội thoại (FR-10, FR-11, FR-25)

*Là người khiếm thính đi khám bệnh, tôi muốn lưu lại cuộc hội thoại để xem lại lời dặn của bác sĩ.*

**Bảng 3.4: Acceptance Criteria của US-03**

| Mã | Loại | Given / When / Then |
|---|---|---|
| AC-03.1 | Happy Case | Cho tôi đã đăng nhập và hội thoại có ít nhất một câu, khi tôi bấm lưu và xác nhận tên, thì hội thoại xuất hiện trong Nhật ký và màn Phiên dịch được làm trống. |
| AC-03.2 | Edge Case | Khi hội thoại rỗng, thì hiện "Chưa có nội dung hội thoại để lưu". |
| AC-03.3 | Edge Case | Khi chưa đăng nhập, thì hiện hộp "Cần đăng nhập"; đăng nhập xong thì tự mở hộp đặt tên để lưu tiếp. |
| AC-03.4 | Edge Case | Khi đang mất mạng, thì hội thoại vẫn được lưu vào bộ nhớ đệm và tự đồng bộ khi có mạng. |
| AC-03.5 | Edge Case | Khi ứng dụng bị tắt giữa chừng, thì lần mở sau các câu đã nói được khôi phục từ nháp. |

#### 3.2.4. US-04: Thẻ khẩn cấp (FR-13)

*Là người khiếm thính, tôi muốn có thẻ y tế khẩn cấp và nút gọi cứu hộ để được giúp đỡ khi không thể nói.*

**Bảng 3.5: Acceptance Criteria của US-04**

| Mã | Loại | Given / When / Then |
|---|---|---|
| AC-04.1 | Happy Case | Khi tôi nhập thông tin hợp lệ và lưu, thì thẻ hiển thị dạng "Nhãn: giá trị" cho nhân viên y tế, kèm nút đọc to, gọi 115/114/113, gọi và nhắn người thân. |
| AC-04.2 | Error Case | Khi năm sinh, nhóm máu hoặc số điện thoại sai định dạng, thì trường đó báo lỗi cụ thể và không lưu. |
| AC-04.3 | Edge Case | Khi tôi để trống mọi trường, thì thẻ mở thẳng chế độ sửa. |
| AC-04.4 | Edge Case | Khi chưa có số người liên hệ, thì nút gọi và nhắn người thân bị vô hiệu. |
| AC-04.5 | Happy Case | Khi tôi bấm nhắn tin, thì app SMS mở với nội dung khẩn cấp soạn sẵn; tôi tự bấm gửi. |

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

#### 3.2.7. US-07: Quản lý tài khoản (FR-23, FR-24)

*Là người dùng, tôi muốn tạo tài khoản để lưu lịch sử và tiến độ trên nhiều thiết bị, và có thể xóa tài khoản bất cứ lúc nào.*

**Bảng 3.8: Acceptance Criteria của US-07**

| Mã | Loại | Given / When / Then |
|---|---|---|
| AC-07.1 | Happy Case | Khi tôi nhập tên, email, mật khẩu hợp lệ và đồng ý điều khoản, thì tài khoản được tạo và tôi được đăng nhập. |
| AC-07.2 | Error Case | Khi email đã có tài khoản, thì hiện "Email này đã có tài khoản – hãy đăng nhập". |
| AC-07.3 | Error Case | Khi đăng nhập sai, thì hiện "Sai email hoặc mật khẩu"; thử quá nhiều lần thì hiện "Thử quá nhiều lần, hãy đợi ít phút". |
| AC-07.4 | Error Case | Khi không có mạng, thì hiện "Không có kết nối mạng". |
| AC-07.5 | Happy Case | Khi tôi chọn xóa tài khoản và xác nhận, thì mọi dữ liệu trên máy chủ bị xóa, tài khoản bị xóa và tôi được đăng xuất. |
| AC-07.6 | Error Case | Khi phiên đăng nhập đã cũ, thì việc xóa thất bại với thông báo "Hãy đăng nhập lại rồi thử lại". |

### 3.3. Đặc tả Use Case

Mỗi Use Case dưới đây khớp với một hình elip trong sơ đồ Use Case (mục 3.4) và có một cặp sơ đồ hoạt động, sơ đồ tuần tự ở mục 3.5.

**Bảng 3.9: UC01 – Phiên dịch ký hiệu sang chữ**

| Mục | Nội dung |
|---|---|
| Mã UC | UC01 |
| Tên UC | Phiên dịch ký hiệu sang chữ |
| Actor | Người khiếm thính (chính); Người nghe (nhận kết quả); Gemini qua `aiTask` (phụ, tùy chọn) |
| Mô tả | Người khiếm thính ra dấu lần lượt các ký hiệu trước camera; hệ thống nhận dạng từng ký hiệu, ghép thành câu, hiển thị chữ lớn và đọc to cho người nghe. |
| Điều kiện tiên quyết | Đã cấp quyền camera; thiết bị ARM hỗ trợ MediaPipe; mô hình và nhãn nạp thành công. |
| Luồng chính | 1. Người dùng mở tab Phiên dịch; hệ thống bật camera, nạp mô hình và ký hiệu tự dạy. 2. Người dùng ra dấu rồi hạ tay; `VslSegmenter` cắt xong một đoạn. 3. `VslClassifier` trả về 3 ứng viên. 4. Ứng viên đầu thỏa BR-05; hệ thống thêm từ vào dải từ và ghi tần suất dùng. 5. Lặp bước 2–4 cho các ký hiệu tiếp theo. 6. Người dùng bấm "Ghép câu & đọc to" hoặc hạ tay 3,5 giây. 7. Hệ thống ghép câu (AI nếu sẵn sàng, ngược lại offline), hiển thị chữ lớn, ghi vào nháp và đọc to. |
| Luồng ngoại lệ | 2a. Đoạn có dưới 8 khung có tay: bỏ qua. 4a. Không thỏa BR-05: hiện ứng viên ≥ 8% và chip "Không phải"; người dùng chạm chọn hoặc bỏ. 4b. Không ứng viên nào ≥ 8%: hiện "Chưa nhận ra – hãy ra dấu lại". 7a. AI lỗi hoặc trả rỗng: dùng câu ghép offline. E1. Thiết bị không hỗ trợ hoặc không nạp được mô hình: báo lỗi, người dùng chuyển sang gõ chữ. E2. Từ chối quyền camera: hướng dẫn mở cài đặt ứng dụng. |
| Hậu điều kiện | Câu mới nằm trong hội thoại hiện tại và bảng `draft_messages`; dải từ đã gửi được làm trống. |

**Bảng 3.10: UC02 – Phiên dịch lời nói sang ký hiệu**

| Mục | Nội dung |
|---|---|
| Mã UC | UC02 |
| Tên UC | Phiên dịch lời nói sang ký hiệu |
| Actor | Người nghe (chính); Người khiếm thính (nhận kết quả); Android SpeechRecognizer; Gemini (tùy chọn) |
| Mô tả | Người nghe nói hoặc gõ tiếng Việt; hệ thống hiển thị phụ đề và phát hình động các ký hiệu tương ứng. |
| Điều kiện tiên quyết | Đã cấp quyền micro (khi nói); máy có dịch vụ nhận dạng giọng nói. |
| Luồng chính | 1. Người nghe nhấn micro. 2. Hệ thống dừng giọng đọc đang phát và bắt đầu nghe. 3. Kết quả tạm thời hiện ngay ở phần của người khiếm thính. 4. Người nghe nói xong; hệ thống nhận câu cuối, ghi vào hội thoại và rung. 5. Hệ thống trích ký hiệu (AI nếu sẵn sàng, ngược lại `SignMatcher`). 6. Hệ thống tô đậm phần câu có ký hiệu và phát chuỗi hình động. |
| Luồng ngoại lệ | 1a. Người nghe chọn gõ chữ: nhập tối đa 300 ký tự, tiếp tục từ bước 4. 1b. Chưa có quyền micro: xin quyền. 4a. Không nghe rõ: báo lỗi; ở chế độ phụ đề liên tục thì tự nghe lại. 4b. Lỗi mạng hoặc thiếu gói offline: hướng dẫn tải gói hoặc bật mạng. 5a. AI lỗi hoặc rỗng: dùng `SignMatcher`. 6a. Không khớp ký hiệu nào: chỉ hiện phụ đề. |
| Hậu điều kiện | Câu của người nghe được ghi vào hội thoại và bảng nháp. |

**Bảng 3.11: UC03 – Lưu hội thoại**

| Mục | Nội dung |
|---|---|
| Mã UC | UC03 |
| Tên UC | Lưu hội thoại |
| Actor | Thành viên; Firebase Auth; Cloud Firestore |
| Mô tả | Lưu toàn bộ câu của hội thoại hiện tại lên tài khoản để xem lại trên mọi thiết bị. |
| Điều kiện tiên quyết | Hội thoại có ít nhất một câu; bản ứng dụng có kết nối Firebase (hoặc Emulator ở bản debug). |
| Luồng chính | 1. Người dùng bấm biểu tượng Lưu. 2. `AuthGate` xác nhận đã đăng nhập. 3. Hệ thống hiện hộp đặt tên với tên mặc định. 4. Người dùng xác nhận. 5. `UserRepository` cắt về 300 câu gần nhất, mỗi câu tối đa 1.000 ký tự, tên tối đa 80 ký tự và ghi tài liệu mới vào `users/{uid}/conversations`. 6. Hệ thống xóa nháp, làm trống màn hình và báo "Đã lưu vào Nhật ký". |
| Luồng ngoại lệ | 1a. Hội thoại rỗng: báo không có nội dung. 2a. Chưa đăng nhập: hiện lý do và thực hiện UC15; đăng nhập thành công thì tiếp tục bước 3, hủy thì kết thúc. 2b. Bản không có máy chủ: báo không thể đăng nhập. 5a. Mất mạng: ghi vào bộ nhớ đệm, tự đồng bộ khi có mạng. |
| Hậu điều kiện | Tài liệu hội thoại tồn tại với `summary = null`; bảng `draft_messages` rỗng. |

**Bảng 3.12: UC04 – Dùng thẻ câu nhanh**

| Mục | Nội dung |
|---|---|
| Mã UC | UC04 |
| Tên UC | Dùng thẻ câu nhanh |
| Actor | Người khiếm thính |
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
| Actor | Người khiếm thính |
| Mô tả | Thêm, sửa, xóa thẻ câu nhanh hoặc khôi phục các thẻ mặc định đã xóa. |
| Điều kiện tiên quyết | Không bắt buộc đăng nhập. |
| Luồng chính | 1. Người dùng chọn thao tác trên tab Câu nhanh. 2. Thêm: bấm "Thêm câu", nhập nội dung, nhóm, biểu tượng rồi lưu. 3. Sửa: nhấn giữ thẻ, chọn Sửa, chỉnh rồi lưu. 4. Xóa: nhấn giữ thẻ, chọn Xóa và xác nhận. 5. Khôi phục: bấm biểu tượng khôi phục. 6. Hệ thống cập nhật `quick_cards` và tải lại danh sách. |
| Luồng ngoại lệ | 2a/3a. Nội dung rỗng hoặc quá 200 ký tự: báo lỗi tại ô nhập, không lưu. 2b. Biểu tượng để trống: dùng biểu tượng mặc định. 5a. Không có thẻ mặc định nào bị xóa: không thêm gì. |
| Hậu điều kiện | Bảng `quick_cards` phản ánh thay đổi; thẻ do người dùng tạo không bị ảnh hưởng bởi thao tác khôi phục. |

**Bảng 3.14: UC06 – Cập nhật thẻ khẩn cấp**

| Mục | Nội dung |
|---|---|
| Mã UC | UC06 |
| Tên UC | Cập nhật thẻ khẩn cấp |
| Actor | Người khiếm thính |
| Mô tả | Nhập hoặc sửa thông tin y tế khẩn cấp: họ tên, năm sinh, nhóm máu, dị ứng, bệnh nền, người liên hệ, số điện thoại, ghi chú. |
| Điều kiện tiên quyết | Không bắt buộc đăng nhập. Dữ liệu chỉ lưu trên máy. |
| Luồng chính | 1. Người dùng bấm biểu tượng sửa trên thẻ khẩn cấp. 2. Hệ thống hiện biểu mẫu 8 trường với thông tin hiện có. 3. Người dùng nhập và bấm Lưu. 4. Hệ thống kiểm tra từng trường theo BR-38 đến BR-41. 5. Hệ thống lưu vào SharedPreferences, báo đã lưu và chuyển sang chế độ xem. |
| Luồng ngoại lệ | 4a. Có trường sai định dạng: hiện lỗi dưới trường đó, không lưu. 4b. Trường để trống: luôn hợp lệ. |
| Hậu điều kiện | Thẻ khẩn cấp được cập nhật trên máy; không gửi lên máy chủ hay AI. |

**Bảng 3.15: UC07 – Gọi trợ giúp khẩn cấp**

| Mục | Nội dung |
|---|---|
| Mã UC | UC07 |
| Tên UC | Gọi trợ giúp khẩn cấp |
| Actor | Người khiếm thính (Khách); trình gọi điện và ứng dụng SMS của Android. Nhân viên y tế chỉ đọc thẻ trên màn hình |
| Mô tả | Hiển thị thẻ khẩn cấp toàn màn hình và liên hệ dịch vụ khẩn cấp hoặc người thân. |
| Điều kiện tiên quyết | Không bắt buộc đăng nhập. Muốn gọi hoặc nhắn người thân thì thẻ phải có số điện thoại. |
| Luồng chính | 1. Người dùng bấm SOS ở tab Câu nhanh hoặc lối tắt "Khẩn cấp". 2. Hệ thống hiển thị thẻ toàn màn hình. 3. Người dùng đưa thẻ cho nhân viên y tế hoặc chọn thao tác: gọi 115/114/113, gọi người thân, nhắn tin người thân, đọc to. 4. Hệ thống mở trình gọi điện, ứng dụng SMS với nội dung soạn sẵn, hoặc đọc to thông tin thẻ. |
| Luồng ngoại lệ | 2a. Thẻ chưa có thông tin: mở chế độ sửa (UC06). 3a. Chưa có số người thân: nút gọi và nhắn người thân bị vô hiệu. |
| Hậu điều kiện | Không có dữ liệu nào rời khỏi máy trừ khi người dùng tự bấm gọi hoặc gửi tin. |

**Bảng 3.16: UC08 – Tra cứu từ điển**

| Mục | Nội dung |
|---|---|
| Mã UC | UC08 |
| Tên UC | Tra cứu từ điển |
| Actor | Người khiếm thính (Khách hoặc Thành viên) |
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
| Actor | Người học (Khách hoặc Thành viên); Cloud Firestore (khi đã đăng nhập) |
| Mô tả | Người học xem động tác mẫu rồi tự ra dấu; mô hình chấm điểm theo xác suất nhận đúng ký hiệu mẫu. |
| Điều kiện tiên quyết | Đã cấp quyền camera; ký hiệu có trong mô hình. |
| Luồng chính | 1. Người học bấm "Luyện tập với camera". 2. Hệ thống hiện động tác mẫu và bật camera. 3. Người học ra dấu rồi hạ tay. 4. Hệ thống tính điểm = xác suất của ký hiệu mẫu × 100. 5. Ký hiệu mẫu đứng đầu và điểm ≥ 60: báo "Chính xác". 6. Hệ thống cập nhật Leitner, điểm tốt nhất, cộng 3 điểm ngày và tăng số bài đạt. 7. Hệ thống hiện kết quả với lựa chọn "Xong" hoặc "Luyện lại". |
| Luồng ngoại lệ | 5a. Chưa đạt và còn lượt: phản hồi theo vị trí của ký hiệu mẫu, sang lượt tiếp. 5b. Hết 3 lượt: kết thúc chưa đạt, ghi Leitner "sai". 6a. Chưa đăng nhập: không ghi tiến độ, báo một lần. 6b. Bật đóng góp và ký hiệu mẫu trong top-3: lưu tọa độ khung xương vào `contrib_samples`. |
| Hậu điều kiện | Khi đã đăng nhập: `signs/{code}` có hộp và hạn ôn mới; `daily/{ngày}` được cộng điểm nếu đạt. |

**Bảng 3.18: UC10 – Làm quiz và ôn tập**

| Mục | Nội dung |
|---|---|
| Mã UC | UC10 |
| Tên UC | Làm quiz và ôn tập |
| Actor | Người học (Khách hoặc Thành viên); Cloud Firestore (khi đã đăng nhập) |
| Mô tả | Trả lời câu hỏi nhận biết ký hiệu qua hình động; chế độ ôn tập ưu tiên ký hiệu đến hạn theo Leitner. |
| Điều kiện tiên quyết | Từ điển có ít nhất 4 ký hiệu. |
| Luồng chính | 1. Người học chọn "Ôn tập" hoặc "Quiz". 2. Hệ thống tạo tối đa 10 câu hỏi (ôn tập: ký hiệu đến hạn; quiz: ký hiệu đã kiểm định). 3. Với mỗi câu, hệ thống phát hình động và hiện 4 lựa chọn, ưu tiên lựa chọn cùng chủ đề. 4. Người học chọn đáp án; hệ thống chấm, cộng điểm nếu đúng, cập nhật hộp Leitner. 5. Hết câu hỏi, hệ thống hiện kết quả. |
| Luồng ngoại lệ | 2a. Chưa đăng nhập hoặc không có ký hiệu đến hạn: chuyển sang quiz ngẫu nhiên và báo lý do. 5a. Là quiz (không phải ôn tập): cập nhật kỷ lục và số quiz hoàn hảo. |
| Hậu điều kiện | Hộp Leitner của các ký hiệu đã hỏi được cập nhật (khi đã đăng nhập). |

**Bảng 3.19: UC11 – Dạy ký hiệu riêng**

| Mục | Nội dung |
|---|---|
| Mã UC | UC11 |
| Tên UC | Dạy ký hiệu riêng |
| Actor | Người dùng (Khách hoặc Thành viên) |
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
| Actor | Thành viên; Cloud Firestore |
| Mô tả | Xem chuỗi ngày học, thẻ đóng băng, bản đồ nhiệt, huy hiệu và đổi mục tiêu điểm mỗi ngày. |
| Điều kiện tiên quyết | Đã đăng nhập để có dữ liệu; khách chỉ thấy thẻ mời đăng nhập. |
| Luồng chính | 1. Thành viên bấm "Thành tích". 2. Hệ thống hiển thị dữ liệu đệm rồi tải lại tiến độ từ Firestore. 3. Hệ thống tính chuỗi ngày học, thẻ đóng băng, bản đồ nhiệt và huy hiệu. 4. Thành viên chọn mục tiêu 5, 10 hoặc 20 điểm. 5. Hệ thống lưu mục tiêu và hiển thị lại. |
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
| Actor | Khách; Firebase Authentication |
| Mô tả | Tạo tài khoản bằng tên, email và mật khẩu để lưu lịch sử và tiến độ học. |
| Điều kiện tiên quyết | Bản ứng dụng có kết nối Firebase; có Internet. |
| Luồng chính | 1. Khách mở màn đăng nhập và chọn Đăng ký. 2. Nhập tên, email, mật khẩu và tích đồng ý điều khoản. 3. Hệ thống kiểm tra BR-20 đến BR-23. 4. Firebase tạo tài khoản; hệ thống gửi email xác minh và cập nhật tên hiển thị. 5. Hệ thống đóng màn hình và chạy tiếp thao tác đang chờ (nếu có). |
| Luồng ngoại lệ | 3a. Dữ liệu không hợp lệ hoặc chưa đồng ý: báo lỗi tại trường sai. 4a. Email đã có tài khoản, mất mạng hoặc lỗi khác: hiện thông báo tiếng Việt theo BR-24. |
| Hậu điều kiện | Người dùng đã đăng nhập; email xác minh đã được gửi. |

**Bảng 3.23: UC15 – Đăng nhập**

| Mục | Nội dung |
|---|---|
| Mã UC | UC15 |
| Tên UC | Đăng nhập |
| Actor | Khách; Firebase Authentication |
| Mô tả | Đăng nhập bằng email và mật khẩu. |
| Điều kiện tiên quyết | Đã có tài khoản; có Internet. |
| Luồng chính | 1. Khách nhập email và mật khẩu, bấm Đăng nhập. 2. Hệ thống kiểm tra email hợp lệ và mật khẩu không rỗng. 3. Firebase xác thực. 4. Hệ thống chạy tiếp thao tác đang chờ (nếu đến từ `AuthGate`) và đóng màn hình. |
| Luồng ngoại lệ | 2a. Dữ liệu không hợp lệ: báo lỗi tại trường sai. 3a. Sai thông tin: báo "Sai email hoặc mật khẩu". 3b. Thử quá nhiều lần: báo đợi ít phút. 3c. Mất mạng: báo không có kết nối. |
| Hậu điều kiện | `Account.isSignedIn()` trả về đúng. |

**Bảng 3.24: UC16 – Quên mật khẩu**

| Mục | Nội dung |
|---|---|
| Mã UC | UC16 |
| Tên UC | Quên mật khẩu |
| Actor | Khách; Firebase Authentication |
| Mô tả | Gửi email đặt lại mật khẩu. |
| Điều kiện tiên quyết | Có Internet. |
| Luồng chính | 1. Khách nhập email và bấm "Quên mật khẩu". 2. Hệ thống kiểm tra email hợp lệ. 3. Firebase gửi email đặt lại mật khẩu. 4. Hệ thống báo kiểm tra hộp thư. |
| Luồng ngoại lệ | 2a. Email không hợp lệ: báo lỗi tại ô email. 3a. Email chưa đăng ký: hệ thống vẫn hiện cùng thông báo. |
| Hậu điều kiện | Nếu email đã đăng ký, người dùng nhận được liên kết đặt lại mật khẩu. |

**Bảng 3.25: UC17 – Đăng xuất**

| Mục | Nội dung |
|---|---|
| Mã UC | UC17 |
| Tên UC | Đăng xuất |
| Actor | Thành viên; Firebase Authentication |
| Mô tả | Kết thúc phiên đăng nhập và xóa dữ liệu đệm trên máy. |
| Điều kiện tiên quyết | Đã đăng nhập. |
| Luồng chính | 1. Thành viên bấm "Tài khoản" ở tab Nhật ký. 2. Hệ thống hiện menu tài khoản. 3. Thành viên chọn Đăng xuất. 4. Hệ thống kết thúc phiên, xóa bộ nhớ đệm Firestore và hiển thị trạng thái chưa đăng nhập. |
| Luồng ngoại lệ | Không có. |
| Hậu điều kiện | Không còn dữ liệu hội thoại hay tiến độ của tài khoản trong bộ đệm trên máy. |

**Bảng 3.26: UC18 – Xóa tài khoản**

| Mục | Nội dung |
|---|---|
| Mã UC | UC18 |
| Tên UC | Xóa tài khoản |
| Actor | Thành viên; Firebase Authentication; Cloud Firestore |
| Mô tả | Xóa vĩnh viễn toàn bộ dữ liệu trên máy chủ và tài khoản. |
| Điều kiện tiên quyết | Đã đăng nhập; có Internet. |
| Luồng chính | 1. Thành viên chọn "Xóa tài khoản và toàn bộ dữ liệu". 2. Hệ thống cảnh báo xóa vĩnh viễn. 3. Thành viên xác nhận. 4. Hệ thống đọc trực tiếp từ máy chủ các tài liệu con, xóa theo lô, xóa `users/{uid}`, rồi xóa tài khoản Authentication. 5. Hệ thống đăng xuất và báo đã xóa. |
| Luồng ngoại lệ | 3a. Thành viên hủy: kết thúc. 4a. Phiên đăng nhập cũ hoặc mất mạng: báo "Chưa xóa được" kèm lý do. |
| Hậu điều kiện | Không còn dữ liệu dưới `users/{uid}`; thẻ khẩn cấp và câu nhanh trên máy vẫn giữ nguyên. |

**Bảng 3.27: UC19 – Quản lý hội thoại đã lưu**

| Mục | Nội dung |
|---|---|
| Mã UC | UC19 |
| Tên UC | Quản lý hội thoại đã lưu |
| Actor | Thành viên; Cloud Firestore |
| Mô tả | Xem danh sách, xem chi tiết, chia sẻ dạng văn bản và xóa hội thoại đã lưu. |
| Điều kiện tiên quyết | Đã đăng nhập. |
| Luồng chính | 1. Thành viên mở tab Nhật ký. 2. Hệ thống tải tối đa 200 hội thoại mới nhất. 3. Thành viên chạm một hội thoại. 4. Hệ thống hiện chi tiết và bản tóm tắt (nếu có). 5. Thành viên chọn Chia sẻ, Xóa hoặc Tóm tắt. |
| Luồng ngoại lệ | 1a. Đã bật khóa Nhật ký: thực hiện UC22 trước. 5a. Xóa: hỏi xác nhận rồi xóa tài liệu. 5b. Tóm tắt: thực hiện UC20. |
| Hậu điều kiện | Hội thoại bị xóa (nếu chọn xóa) không còn trong danh sách. |

**Bảng 3.28: UC20 – Tóm tắt hội thoại bằng AI**

| Mục | Nội dung |
|---|---|
| Mã UC | UC20 |
| Tên UC | Tóm tắt hội thoại bằng AI |
| Actor | Thành viên; Cloud Functions `aiTask`; Google Gemini; Cloud Firestore |
| Mô tả | Tạo bản tóm tắt 3–5 gạch đầu dòng, nêu rõ lời dặn, lịch hẹn, liều thuốc, số tiền hoặc việc cần làm. |
| Điều kiện tiên quyết | Đã đăng nhập; đã bật AI và đồng ý điều khoản; có Internet; `aiTask` đã được triển khai (Emulator hoặc gói Blaze). |
| Luồng chính | 1. Thành viên bấm Tóm tắt. 2. Hệ thống gửi tin nhắn tới `aiTask` với tác vụ `summarize`. 3. Máy chủ kiểm tra App Check, giới hạn đầu vào và tần suất. 4. Máy chủ dựng prompt, gọi Gemini, lọc phần trả lời. 5. Ứng dụng hiển thị bản tóm tắt và cập nhật trường `summary`. |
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
| Luồng chính | 1. Người dùng mở mục Đóng góp dữ liệu; hệ thống hiện số mẫu đã lưu. 2. Người dùng bật đóng góp. 3. Từ đó UC09 và UC11 lưu tọa độ khung xương vào `contrib_samples`. 4. Người dùng bấm "Gửi dữ liệu"; hệ thống xuất file `.json.gz` kèm mã ẩn danh và mở hộp chia sẻ. |
| Luồng ngoại lệ | 4a. Chưa có mẫu: nút gửi bị vô hiệu. 4b. Người dùng chọn Xóa và xác nhận: xóa toàn bộ mẫu. |
| Hậu điều kiện | File xuất không chứa hình ảnh và không gắn tài khoản. |

### 3.4. Sơ đồ Use Case

Các sơ đồ trong mục 3.4 đến 3.5 được vẽ bằng StarUML (file nguồn `docs/so-do/SignBridge.mdj`). Quy ước: đường liền không mũi tên là liên kết giữa actor và Use Case; mũi tên tam giác rỗng là quan hệ tổng quát hóa giữa hai actor; mũi tên nét đứt `<<include>>` đi từ Use Case gốc tới phần luôn được thực hiện; mũi tên nét đứt `<<extend>>` đi từ phần chỉ xảy ra khi có điều kiện về Use Case gốc.

#### 3.4.1. Sơ đồ Use Case tổng quát

![Sơ đồ Use Case tổng quát](hinh/brd/02_uc_tong_quat.png)

*Hình 3.1: Sơ đồ Use Case tổng quát*

Hệ thống có bốn actor. Khách là người dùng chưa đăng nhập (thường là người khiếm thính) và dùng được toàn bộ chức năng phiên dịch, câu nhanh, khẩn cấp, từ điển, luyện tập và cài đặt. Thành viên kế thừa mọi quyền của Khách (mũi tên tổng quát hóa), có thêm các chức năng gắn với dữ liệu trên máy chủ: lưu và quản lý hội thoại, xem thành tích học tập, đăng xuất, xóa tài khoản. Người nghe chỉ tham gia chiều lời nói sang ký hiệu, còn Dịch vụ AI (Gemini) là actor phụ, chỉ được gọi khi tóm tắt hội thoại. Nhân viên y tế không được vẽ vì họ chỉ đọc màn hình người dùng đưa ra, không thao tác với hệ thống.

#### 3.4.2. Sơ đồ Use Case chi tiết

![Sơ đồ Use Case chi tiết phân hệ Phiên dịch](hinh/brd/02_uc_phien_dich.png)

*Hình 3.2: Sơ đồ Use Case chi tiết phân hệ Phiên dịch*

Phiên dịch ký hiệu sang chữ luôn bao gồm nhận dạng ký hiệu qua camera và đọc to câu; chọn ứng viên chỉ xảy ra khi mô hình chưa chắc chắn, ghép câu bằng AI chỉ xảy ra khi AI sẵn sàng, gõ chữ là cách nhập thay thế, nên ba phần này là extend. Phiên dịch lời nói sang ký hiệu luôn bao gồm nhận dạng giọng nói và phát hình động ký hiệu; phụ đề liên tục, người nghe gõ chữ và trích ký hiệu bằng AI là các phần mở rộng có điều kiện.

![Sơ đồ Use Case chi tiết phân hệ Câu nhanh và Khẩn cấp](hinh/brd/02_uc_cau_nhanh.png)

*Hình 3.3: Sơ đồ Use Case chi tiết phân hệ Câu nhanh và Khẩn cấp*

Quản lý thẻ câu nhanh được mở rộng bởi thêm, sửa, xóa, khôi phục thẻ mặc định và xem danh sách thẻ; sửa và xóa đều bao gồm bước xem danh sách để chọn thẻ, còn lọc theo nhóm là phần mở rộng của xem danh sách. Dùng thẻ câu nhanh bao gồm chọn thẻ trong danh sách và phóng to kèm phát loa. Gọi trợ giúp khẩn cấp luôn bao gồm hiển thị thẻ toàn màn hình, và bốn nút gọi 115/114/113, gọi người thân, nhắn tin người thân, đọc to là các phần mở rộng.

![Sơ đồ Use Case chi tiết phân hệ Từ điển và Học](hinh/brd/02_uc_hoc.png)

*Hình 3.4: Sơ đồ Use Case chi tiết phân hệ Từ điển và Học*

Tra cứu từ điển được mở rộng bởi lọc theo chủ đề, tìm không dấu và xem chi tiết ký hiệu; từ màn chi tiết, người học có thể đánh dấu yêu thích, xem chậm 0.5x hoặc chuyển sang luyện tập với camera. Luyện tập luôn bao gồm chấm điểm bằng mô hình; lưu tiến độ học là phần mở rộng của cả luyện tập và quiz vì chỉ xảy ra khi đã đăng nhập. Ôn tập ký hiệu đến hạn mở rộng quiz, đặt mục tiêu ngày mở rộng xem thành tích, xóa ký hiệu đã dạy mở rộng dạy ký hiệu riêng.

![Sơ đồ Use Case chi tiết phân hệ Tài khoản và Nhật ký](hinh/brd/02_uc_tai_khoan.png)

*Hình 3.5: Sơ đồ Use Case chi tiết phân hệ Tài khoản và Nhật ký*

Quản lý tài khoản được mở rộng bởi đăng ký, đăng nhập, đăng xuất và xóa tài khoản; quên mật khẩu là phần mở rộng của đăng nhập. Quản lý hội thoại đã lưu được mở rộng bởi lưu hội thoại (từ màn Phiên dịch) và xem chi tiết hội thoại; chia sẻ, tóm tắt bằng AI và xóa hội thoại đều thực hiện trên màn chi tiết nên là phần mở rộng của xem chi tiết.

![Sơ đồ Use Case chi tiết Cài đặt ứng dụng](hinh/brd/02_uc_cai_dat.png)

*Hình 3.6: Sơ đồ Use Case chi tiết Cài đặt ứng dụng*

Cài đặt ứng dụng gom các tùy chọn: nhắc học, AI trực tuyến, giọng đọc và giao diện, khóa Nhật ký, đóng góp dữ liệu. Bật nhắc học bao gồm xin quyền thông báo (Android 13 trở lên), bật AI bao gồm đồng ý điều khoản gửi dữ liệu, khóa Nhật ký bao gồm xác thực sinh trắc học. Xuất và xóa dữ liệu đóng góp là phần mở rộng của đóng góp dữ liệu.

### 3.5. Sơ đồ hoạt động và sơ đồ tuần tự

Sơ đồ hoạt động (vẽ bằng StarUML) chia ba làn: tác nhân, hệ thống và nơi lưu dữ liệu hoặc dịch vụ ngoài; hộp chữ in hoa là bảng hoặc collection được đọc, ghi. Sơ đồ tuần tự theo mô hình Boundary – Control – Entity: Boundary là màn hình Android, Control là lớp xử lý, Entity là bảng dữ liệu; tên lớp và phương thức lấy từ mã nguồn.

#### 3.5.1. UC01 – Phiên dịch ký hiệu sang chữ

![Sơ đồ hoạt động UC01 – Phiên dịch ký hiệu sang chữ](hinh/brd/03_hd_uc01.png)

*Hình 3.7: Sơ đồ hoạt động UC01 – Phiên dịch ký hiệu sang chữ*

Luồng bắt đầu ở làn Hệ thống: ứng dụng nạp ký hiệu tự dạy từ `CUSTOM_SIGNS` cùng mô hình, và dừng ngay nếu thiết bị không hỗ trợ nhận dạng. Mỗi vòng lặp xử lý một ký hiệu: hệ thống tự thêm từ khi đủ ngưỡng, ngược lại người khiếm thính chạm chọn trong 3 ứng viên; mọi từ được chấp nhận đều cập nhật `WORD_USAGE`. Khi hết ký hiệu, câu được ghép bằng AI hoặc offline, hiển thị chữ lớn, đọc to và ghi vào `DRAFT_MESSAGES`.

![Sơ đồ tuần tự UC01 – Phiên dịch ký hiệu sang chữ](hinh/brd/04_sd_uc01.png)

*Hình 3.8: Sơ đồ tuần tự UC01 – Phiên dịch ký hiệu sang chữ*

`TranslateFragment` khởi tạo `SignSession`, đối tượng này nạp `VslClassifier` một lần và dùng lại cho mọi ký hiệu. Trong khung `loop`, mỗi lần hạ tay sinh một lời gọi `classify` và khung `alt` tách hai trường hợp tự nhận và chờ người dùng chọn. Bước ghép câu dùng `GeminiClient` khi AI sẵn sàng, ngược lại xử lý ngay trong `TranslateFragment`; kết quả cuối cùng được ghi vào bảng nháp trước khi hiển thị.

#### 3.5.2. UC02 – Phiên dịch lời nói sang ký hiệu

![Sơ đồ hoạt động UC02 – Phiên dịch lời nói sang ký hiệu](hinh/brd/03_hd_uc02.png)

*Hình 3.9: Sơ đồ hoạt động UC02 – Phiên dịch lời nói sang ký hiệu*

Người nghe có hai cách nhập: nói qua dịch vụ nhận dạng giọng nói của Android hoặc gõ chữ; hai nhánh gộp lại ở bước ghi câu vào hội thoại. Nhánh nói có điểm dừng sớm khi nhận dạng thất bại, kèm thông báo cách khắc phục. Việc chọn ký hiệu ưu tiên AI nhưng luôn có bộ khớp offline dự phòng, và khi không khớp ký hiệu nào người khiếm thính vẫn đọc được phụ đề.

![Sơ đồ tuần tự UC02 – Phiên dịch lời nói sang ký hiệu](hinh/brd/04_sd_uc02.png)

*Hình 3.10: Sơ đồ tuần tự UC02 – Phiên dịch lời nói sang ký hiệu*

`SpeechInput` trả kết quả tạm thời qua `onPartial` để phụ đề hiện ngay khi người nghe còn đang nói, rồi trả câu cuối qua `onFinal` hoặc mã lỗi qua `onError`. Sau khi ghi nháp, khung `alt` chọn giữa `GeminiClient.extractSigns` và `SignMatcher.match`. Lời gọi `coverage` cuối cùng xác định từ nào được tô đậm trước khi phát hình động.

#### 3.5.3. UC03 – Lưu hội thoại

![Sơ đồ hoạt động UC03 – Lưu hội thoại](hinh/brd/03_hd_uc03.png)

*Hình 3.11: Sơ đồ hoạt động UC03 – Lưu hội thoại*

Luồng có hai điểm kiểm tra: hội thoại phải có nội dung, và người dùng phải đăng nhập (nếu chưa thì chuyển sang Use Case Đăng nhập rồi quay lại). Sau khi đặt tên, hệ thống chuẩn hóa nội dung theo giới hạn dữ liệu và ghi vào `CONVERSATIONS`. Nháp trong `DRAFT_MESSAGES` chỉ bị xóa sau khi hội thoại đã được ghi.

![Sơ đồ tuần tự UC03 – Lưu hội thoại](hinh/brd/04_sd_uc03.png)

*Hình 3.12: Sơ đồ tuần tự UC03 – Lưu hội thoại*

`AuthGate.require` giữ thao tác lưu đang chờ; khung `opt` chứa tham chiếu `ref` tới sơ đồ đăng nhập, giống cách tách luồng con trong UML. `UserRepository` tự cắt dữ liệu rồi ghi vào bộ đệm Firestore và trả mã hội thoại ngay, không chờ máy chủ. Cuối cùng `TranslateFragment` gọi `clearDraft` và báo kết quả.

#### 3.5.4. UC04 – Dùng thẻ câu nhanh

![Sơ đồ hoạt động UC04 – Dùng thẻ câu nhanh](hinh/brd/03_hd_uc04.png)

*Hình 3.13: Sơ đồ hoạt động UC04 – Dùng thẻ câu nhanh*

Danh sách thẻ được đọc từ `QUICK_CARDS` ngay khi mở tab. Bước lọc theo nhóm là tùy chọn và không làm thay đổi dữ liệu. Hộp chữ lớn vừa hiển thị vừa đọc to, và giọng đọc dừng khi người dùng đóng hộp.

![Sơ đồ tuần tự UC04 – Dùng thẻ câu nhanh](hinh/brd/04_sd_uc04.png)

*Hình 3.14: Sơ đồ tuần tự UC04 – Dùng thẻ câu nhanh*

`QuickCardsFragment` lấy danh sách thẻ qua `DbHelper.getCards`. Khi chạm thẻ, `BigTextDialog` được mở và gọi `Speaker.speak`; khi đóng hộp, `Speaker.stop` được gọi để không còn tiếng đọc sót lại. Khung `opt` thể hiện bước lọc nhóm không bắt buộc.

#### 3.5.5. UC05 – Quản lý thẻ câu nhanh

![Sơ đồ hoạt động UC05 – Quản lý thẻ câu nhanh](hinh/brd/03_hd_uc05.png)

*Hình 3.15: Sơ đồ hoạt động UC05 – Quản lý thẻ câu nhanh*

Sơ đồ tổng quát thể hiện bước chọn chức năng với bốn nhánh Thêm, Sửa, Xóa, Khôi phục, sau đó hệ thống chuyển sang chức năng tương ứng. Danh sách thẻ luôn được đọc từ `QUICK_CARDS` trước khi người dùng thao tác.

![Sơ đồ hoạt động UC05 – Sửa thẻ câu nhanh](hinh/brd/03_hd_uc05_sua.png)

*Hình 3.16: Sơ đồ hoạt động UC05 – Sửa thẻ câu nhanh*

Luồng sửa thẻ lặp lại bước nhập cho đến khi nội dung hợp lệ: nếu nội dung rỗng hoặc dài hơn 200 ký tự, hệ thống báo lỗi và đưa người dùng về biểu mẫu. Khi hợp lệ, hệ thống ghi vào `QUICK_CARDS` rồi làm mới danh sách. Các luồng thêm và xóa có cùng cấu trúc, chỉ khác thao tác ghi vào bảng.

![Sơ đồ tuần tự UC05 – Sửa thẻ câu nhanh](hinh/brd/04_sd_uc05.png)

*Hình 3.17: Sơ đồ tuần tự UC05 – Sửa thẻ câu nhanh*

Sơ đồ tuần tự minh họa luồng sửa thẻ, luồng tiêu biểu của Use Case. Việc kiểm tra hợp lệ diễn ra ngay trong `QuickCardsFragment`; khung `alt` tách trường hợp lỗi và trường hợp lưu. Khi hợp lệ, `DbHelper.updateCard` cập nhật bản ghi rồi `getCards` tải lại danh sách để hiển thị.

#### 3.5.6. UC06 – Cập nhật thẻ khẩn cấp

![Sơ đồ hoạt động UC06 – Cập nhật thẻ khẩn cấp](hinh/brd/03_hd_uc06.png)

*Hình 3.18: Sơ đồ hoạt động UC06 – Cập nhật thẻ khẩn cấp*

Thông tin hiện có được đọc từ `EMERGENCY_CARD` (các khóa `em_*` trong SharedPreferences) để điền sẵn biểu mẫu. Vòng lặp kiểm tra đưa người dùng về bước nhập khi có trường không hợp lệ. Chỉ khi tất cả trường hợp lệ, hệ thống mới ghi và chuyển sang chế độ xem.

![Sơ đồ tuần tự UC06 – Cập nhật thẻ khẩn cấp](hinh/brd/04_sd_uc06.png)

*Hình 3.19: Sơ đồ tuần tự UC06 – Cập nhật thẻ khẩn cấp*

`EmergencyActivity` vừa là giao diện vừa chứa hàm kiểm tra `validateField`, nên luồng không cần lớp điều khiển riêng. Khung `alt` tách trường hợp có lỗi và trường hợp lưu thành công. Dữ liệu được ghi thẳng vào thực thể `EMERGENCY_CARD` trên máy.

#### 3.5.7. UC07 – Gọi trợ giúp khẩn cấp

![Sơ đồ hoạt động UC07 – Gọi trợ giúp khẩn cấp](hinh/brd/03_hd_uc07.png)

*Hình 3.20: Sơ đồ hoạt động UC07 – Gọi trợ giúp khẩn cấp*

Luồng kiểm tra thẻ có thông tin trước khi hiển thị; nếu trống thì chuyển sang chế độ sửa. Bốn thao tác được xử lý trong làn Hệ thống rồi gộp lại ở một bước chung của dịch vụ Android. Ứng dụng không tự gọi hay tự gửi tin: người dùng luôn là người bấm cuối cùng.

![Sơ đồ tuần tự UC07 – Gọi trợ giúp khẩn cấp](hinh/brd/04_sd_uc07.png)

*Hình 3.21: Sơ đồ tuần tự UC07 – Gọi trợ giúp khẩn cấp*

`EmergencyActivity` đọc tóm tắt thẻ rồi dùng khung `alt` cho bốn thao tác. Gọi điện dùng `ACTION_DIAL`, nhắn tin dùng `ACTION_SENDTO` với nội dung soạn sẵn, đọc to dùng `Speaker`. Ứng dụng không xin quyền gọi điện hay gửi SMS vì người dùng tự xác nhận trong ứng dụng hệ thống.

#### 3.5.8. UC08 – Tra cứu từ điển

![Sơ đồ hoạt động UC08 – Tra cứu từ điển](hinh/brd/03_hd_uc08.png)

*Hình 3.22: Sơ đồ hoạt động UC08 – Tra cứu từ điển*

Từ điển được đọc từ `SIGNS`, còn hình động lấy từ `SIGN_REFS` (tệp `vsl_refs.bin` trong assets). Bước lọc dùng chuỗi đã bỏ dấu nên người dùng gõ "cam on" vẫn tìm được "Cảm ơn". Hai thao tác thêm (xem chậm và yêu thích) là tùy chọn sau khi đã mở chi tiết.

![Sơ đồ tuần tự UC08 – Tra cứu từ điển](hinh/brd/04_sd_uc08.png)

*Hình 3.23: Sơ đồ tuần tự UC08 – Tra cứu từ điển*

`LearnFragment` lấy toàn bộ từ điển qua `DbHelper.getAllSigns`, bỏ dấu từ khóa bằng `SignMatcher.fold` rồi tự lọc. `SignDetailActivity` đọc quỹ đạo mẫu để phát hình động. Khung `opt` thể hiện thao tác đánh dấu yêu thích ghi vào bảng `SIGNS`.

#### 3.5.9. UC09 – Luyện tập với camera

![Sơ đồ hoạt động UC09 – Luyện tập với camera](hinh/brd/03_hd_uc09.png)

*Hình 3.24: Sơ đồ hoạt động UC09 – Luyện tập với camera*

Động tác mẫu được đọc từ `SIGN_REFS` trước khi bật camera. Vòng lặp chấm điểm kết thúc khi người học đạt hoặc hết 3 lượt, và mỗi lượt chưa đạt đều có phản hồi cụ thể. Kết quả chỉ được ghi vào `SIGN_PROGRESS` khi người học đã đăng nhập.

![Sơ đồ tuần tự UC09 – Luyện tập với camera](hinh/brd/04_sd_uc09.png)

*Hình 3.25: Sơ đồ tuần tự UC09 – Luyện tập với camera*

Cùng một `VslClassifier` vừa dùng để phiên dịch vừa dùng để chấm điểm, nên điểm luyện tập phản ánh đúng khả năng nhận dạng thực tế. Khung `loop` giới hạn 3 lượt, khung `alt` bên trong tách trường hợp đạt và chưa đạt. Sau vòng lặp, `LearnTracker.review` ghi tiến độ vào `SIGN_PROGRESS` và `DAILY`, hoặc báo không lưu khi chưa đăng nhập.

#### 3.5.10. UC10 – Làm quiz và ôn tập

![Sơ đồ hoạt động UC10 – Làm quiz và ôn tập](hinh/brd/03_hd_uc10.png)

*Hình 3.26: Sơ đồ hoạt động UC10 – Làm quiz và ôn tập*

Nguồn câu hỏi phụ thuộc dữ liệu trong `SIGN_PROGRESS`: có ký hiệu đến hạn thì ôn tập, không có thì làm quiz trên ký hiệu đã kiểm định. Mỗi vòng lặp là một câu hỏi và luôn cập nhật hộp ôn tập. Kỷ lục quiz được ghi vào `USERS` sau khi kết thúc.

![Sơ đồ tuần tự UC10 – Làm quiz và ôn tập](hinh/brd/04_sd_uc10.png)

*Hình 3.27: Sơ đồ tuần tự UC10 – Làm quiz và ôn tập*

`QuizActivity.start` dựng danh sách câu hỏi từ từ điển và tiến độ trong bộ đệm của `LearnTracker`. Mỗi câu hỏi trong khung `loop` gọi `LearnTracker.review` với điểm luyện tập -1 để chỉ cập nhật hộp Leitner. Khung `opt` cuối cùng chỉ chạy với quiz, vì ôn tập không tính kỷ lục.

#### 3.5.11. UC11 – Dạy ký hiệu riêng

![Sơ đồ hoạt động UC11 – Dạy ký hiệu riêng](hinh/brd/03_hd_uc11.png)

*Hình 3.28: Sơ đồ hoạt động UC11 – Dạy ký hiệu riêng*

Tên ký hiệu được kiểm tra trước khi ghi mẫu. Vòng lặp chỉ dừng khi đủ 5 mẫu nhất quán: mẫu khác hẳn các mẫu trước bị loại và người dùng phải ra dấu lại. Kết quả được ghi vào `CUSTOM_SIGNS` và áp dụng ngay cho bộ nhận dạng.

![Sơ đồ tuần tự UC11 – Dạy ký hiệu riêng](hinh/brd/04_sd_uc11.png)

*Hình 3.29: Sơ đồ tuần tự UC11 – Dạy ký hiệu riêng*

Mỗi mẫu đi qua `SignSession` và `VslClassifier` để lấy embedding 256 chiều, rồi được so với nguyên mẫu bằng `cosine`. Khung `alt` bên trong vòng lặp quyết định nhận hay loại mẫu. Sau khi `DbHelper.addCustomSample` lưu đủ 5 mẫu, `reloadCustom` cập nhật bộ nhận dạng.

#### 3.5.12. UC12 – Xem thành tích và đặt mục tiêu

![Sơ đồ hoạt động UC12 – Xem thành tích và đặt mục tiêu](hinh/brd/03_hd_uc12.png)

*Hình 3.30: Sơ đồ hoạt động UC12 – Xem thành tích và đặt mục tiêu*

Tiến độ được đọc từ `USERS` và `DAILY` (400 ngày gần nhất) rồi tính toán ngay trên máy. Bước đổi mục tiêu là tùy chọn và ghi lại vào `USERS`. Các quy tắc tính chuỗi ngày và thẻ đóng băng nằm trong lớp `Learning`, độc lập với giao diện.

![Sơ đồ tuần tự UC12 – Xem thành tích và đặt mục tiêu](hinh/brd/04_sd_uc12.png)

*Hình 3.31: Sơ đồ tuần tự UC12 – Xem thành tích và đặt mục tiêu*

`ProgressActivity` gọi `LearnTracker.refresh`, lớp này nhờ `UserRepository.loadProgress` đọc hồ sơ và điểm theo ngày. Hàm `render` tự tính các chỉ số hiển thị. Khung `opt` thể hiện thao tác đổi mục tiêu đi qua `LearnTracker.setGoal` và `UserRepository.setGoal`.

#### 3.5.13. UC13 – Cài đặt nhắc học

![Sơ đồ hoạt động UC13 – Cài đặt nhắc học](hinh/brd/03_hd_uc13.png)

*Hình 3.32: Sơ đồ hoạt động UC13 – Cài đặt nhắc học*

Luồng gồm hai giai đoạn: người dùng bật nhắc học và hệ thống hẹn giờ; sau đó WorkManager tự chạy vào giờ đã chọn. Quyền thông báo chỉ được hỏi trên Android 13 trở lên. Mỗi lần chạy đều tự hẹn lần nhắc của ngày hôm sau.

![Sơ đồ tuần tự UC13 – Cài đặt nhắc học](hinh/brd/04_sd_uc13.png)

*Hình 3.33: Sơ đồ tuần tự UC13 – Cài đặt nhắc học*

`SettingsActivity` gọi `Reminders.schedule`, lớp này đăng ký một công việc duy nhất với WorkManager. Dấu `...` tách thời điểm cài đặt và thời điểm đến giờ nhắc. Khi `doWork` chạy, khung `alt` quyết định có hiện thông báo hay không dựa trên điểm hôm nay.

#### 3.5.14. UC14 – Đăng ký

![Sơ đồ hoạt động UC14 – Đăng ký](hinh/brd/03_hd_uc14.png)

*Hình 3.34: Sơ đồ hoạt động UC14 – Đăng ký*

Vòng lặp kiểm tra giữ người dùng ở biểu mẫu cho đến khi dữ liệu hợp lệ. Tài khoản được tạo trên `AUTH_USER` của Firebase. Email xác minh không chặn việc đăng nhập mà chỉ phục vụ khôi phục mật khẩu.

![Sơ đồ tuần tự UC14 – Đăng ký](hinh/brd/04_sd_uc14.png)

*Hình 3.35: Sơ đồ tuần tự UC14 – Đăng ký*

`LoginActivity` dùng các hàm kiểm tra tĩnh của `Account` trước khi gọi `signUp`. Khung `alt` lồng nhau tách lỗi dữ liệu nhập và lỗi từ Firebase. Mọi lỗi từ Firebase đều đi qua `errorText` để đổi sang tiếng Việt.

#### 3.5.15. UC15 – Đăng nhập

![Sơ đồ hoạt động UC15 – Đăng nhập](hinh/brd/03_hd_uc15.png)

*Hình 3.36: Sơ đồ hoạt động UC15 – Đăng nhập*

Biểu mẫu được kiểm tra ở phía máy trước khi gửi yêu cầu xác thực. Kết quả xác thực từ `AUTH_USER` quyết định báo lỗi hay tiếp tục. Thao tác đang chờ (ví dụ lưu hội thoại) được chạy tiếp ngay sau khi đăng nhập thành công.

![Sơ đồ tuần tự UC15 – Đăng nhập](hinh/brd/04_sd_uc15.png)

*Hình 3.37: Sơ đồ tuần tự UC15 – Đăng nhập*

`LoginActivity` gọi `Account.signIn`, lớp này chuyển yêu cầu tới Firebase Authentication. Khi thành công, `pendingAction` do `AuthGate` để lại được thực thi. Khi thất bại, thông báo dùng chung cho sai email và sai mật khẩu để không lộ email nào có tài khoản.

#### 3.5.16. UC16 – Quên mật khẩu

![Sơ đồ hoạt động UC16 – Quên mật khẩu](hinh/brd/03_hd_uc16.png)

*Hình 3.38: Sơ đồ hoạt động UC16 – Quên mật khẩu*

Luồng ngắn gồm một bước kiểm tra email và một yêu cầu gửi tới Firebase. Thông báo cuối cùng giống nhau dù email có tồn tại hay không. Đây là biện pháp chống dò tìm email đã đăng ký.

![Sơ đồ tuần tự UC16 – Quên mật khẩu](hinh/brd/04_sd_uc16.png)

*Hình 3.39: Sơ đồ tuần tự UC16 – Quên mật khẩu*

`LoginActivity.forgot` kiểm tra email bằng `Account.validateEmail` rồi gọi `Account.resetPassword`. Firebase tự gửi email đặt lại mật khẩu. Ứng dụng không phân biệt kết quả để không tiết lộ thông tin tài khoản.

#### 3.5.17. UC17 – Đăng xuất

![Sơ đồ hoạt động UC17 – Đăng xuất](hinh/brd/03_hd_uc17.png)

*Hình 3.40: Sơ đồ hoạt động UC17 – Đăng xuất*

Đăng xuất không cần xác nhận vì không làm mất dữ liệu trên máy chủ. Sau khi kết thúc phiên ở Firebase, hệ thống xóa bộ đệm cục bộ. Nhờ vậy máy dùng chung không lộ lịch sử của người dùng trước.

![Sơ đồ tuần tự UC17 – Đăng xuất](hinh/brd/04_sd_uc17.png)

*Hình 3.41: Sơ đồ tuần tự UC17 – Đăng xuất*

`HistoryFragment` gọi `Account.signOut`, lớp này kết thúc phiên rồi nhờ `Cloud.clearLocalCache` dừng và xóa dữ liệu đệm của Firestore. Sau đó giao diện vẽ lại khu vực tài khoản và danh sách hội thoại.

#### 3.5.18. UC18 – Xóa tài khoản

![Sơ đồ hoạt động UC18 – Xóa tài khoản](hinh/brd/03_hd_uc18.png)

*Hình 3.42: Sơ đồ hoạt động UC18 – Xóa tài khoản*

Luồng có bước xác nhận vì thao tác không thể hoàn tác. Dữ liệu học tập và hội thoại trong `USERS` bị xóa trước, tài khoản `AUTH_USER` bị xóa sau. Nếu một bước thất bại, người dùng nhận được lý do cụ thể.

![Sơ đồ tuần tự UC18 – Xóa tài khoản](hinh/brd/04_sd_uc18.png)

*Hình 3.43: Sơ đồ tuần tự UC18 – Xóa tài khoản*

`Account.deleteAccount` đọc thẳng từ máy chủ để không bỏ sót tài liệu chưa có trong bộ đệm, rồi xóa theo lô tối đa 450 thao tác. Khung `alt` tách kết quả xóa tài khoản Authentication thành công và thất bại. Cách xóa phía client này chạy được trên gói Firebase miễn phí.

#### 3.5.19. UC19 – Quản lý hội thoại đã lưu

![Sơ đồ hoạt động UC19 – Quản lý hội thoại đã lưu](hinh/brd/03_hd_uc19.png)

*Hình 3.44: Sơ đồ hoạt động UC19 – Quản lý hội thoại đã lưu*

Danh sách được đọc từ `CONVERSATIONS` theo thời gian tạo giảm dần. Sau khi mở chi tiết, ba thao tác được xử lý ở làn Hệ thống rồi gộp lại. Chỉ thao tác xóa thay đổi dữ liệu trong `CONVERSATIONS`.

![Sơ đồ tuần tự UC19 – Quản lý hội thoại đã lưu](hinh/brd/04_sd_uc19.png)

*Hình 3.45: Sơ đồ tuần tự UC19 – Quản lý hội thoại đã lưu*

`HistoryFragment.load` gọi `UserRepository.listConversations`; khung `opt` đầu tiên tham chiếu sơ đồ khóa Nhật ký. `ConversationActivity` lấy chi tiết bằng `getConversation`. Khung `alt` cuối có ba nhánh, trong đó nhánh tóm tắt tham chiếu sang sơ đồ của UC20.

#### 3.5.20. UC20 – Tóm tắt hội thoại bằng AI

![Sơ đồ hoạt động UC20 – Tóm tắt hội thoại bằng AI](hinh/brd/03_hd_uc20.png)

*Hình 3.46: Sơ đồ hoạt động UC20 – Tóm tắt hội thoại bằng AI*

Hệ thống kiểm tra điều kiện sẵn sàng trước khi gọi mạng. Máy chủ AI kiểm tra App Check, giới hạn dữ liệu và tần suất rồi mới gọi Gemini. Bản tóm tắt được hiển thị và lưu vào `CONVERSATIONS`, là trường duy nhất được phép cập nhật.

![Sơ đồ tuần tự UC20 – Tóm tắt hội thoại bằng AI](hinh/brd/04_sd_uc20.png)

*Hình 3.47: Sơ đồ tuần tự UC20 – Tóm tắt hội thoại bằng AI*

`GeminiClient` gọi Cloud Function `aiTask` với tác vụ `summarize`; prompt được dựng ở máy chủ. Khung `alt` tách trường hợp bị từ chối (vượt tần suất, dữ liệu không hợp lệ) và trường hợp gọi Gemini. Kết quả được ghi bằng `UserRepository.updateSummary`.

#### 3.5.21. UC21 – Bật AI trực tuyến

![Sơ đồ hoạt động UC21 – Bật AI trực tuyến](hinh/brd/03_hd_uc21.png)

*Hình 3.48: Sơ đồ hoạt động UC21 – Bật AI trực tuyến*

Sự đồng ý được hỏi một lần và lưu trong `AI_CONSENT`; lần sau người dùng bật lại không cần hỏi. Nếu người dùng từ chối, AI giữ trạng thái tắt. Mọi chức năng phiên dịch vẫn chạy offline khi AI tắt.

![Sơ đồ tuần tự UC21 – Bật AI trực tuyến](hinh/brd/04_sd_uc21.png)

*Hình 3.49: Sơ đồ tuần tự UC21 – Bật AI trực tuyến*

`SettingsActivity` hỏi `GeminiClient.hasConsent` trước khi bật. Khung `alt` lồng nhau thể hiện hộp đồng ý và hai lựa chọn của người dùng. Cả hai cờ được lưu trong thực thể `PREFERENCES` trên máy.

#### 3.5.22. UC22 – Khóa Nhật ký

![Sơ đồ hoạt động UC22 – Khóa Nhật ký](hinh/brd/03_hd_uc22.png)

*Hình 3.50: Sơ đồ hoạt động UC22 – Khóa Nhật ký*

Hệ thống chỉ hỏi xác thực khi khóa đã bật. Hộp xác thực do Android cung cấp, ứng dụng không xử lý vân tay hay mã PIN. Khi người dùng rời ứng dụng, trạng thái mở khóa bị đặt lại.

![Sơ đồ tuần tự UC22 – Khóa Nhật ký](hinh/brd/04_sd_uc22.png)

*Hình 3.51: Sơ đồ tuần tự UC22 – Khóa Nhật ký*

`MainActivity.needsUnlock` đọc `lock_history` và kiểm tra khả năng xác thực của thiết bị. `BiometricPrompt` trả kết quả qua `onAuthenticationSucceeded`. Khung `alt` tách trường hợp thành công và trường hợp hủy hoặc thất bại.

#### 3.5.23. UC23 – Đóng góp dữ liệu

![Sơ đồ hoạt động UC23 – Đóng góp dữ liệu](hinh/brd/03_hd_uc23.png)

*Hình 3.52: Sơ đồ hoạt động UC23 – Đóng góp dữ liệu*

Số mẫu được đọc từ `CONTRIB_SAMPLES` để hiển thị. Ba chức năng (bật hoặc tắt, gửi, xóa) được xử lý trong làn Hệ thống rồi cập nhật lại số mẫu. Người dùng tự chọn kênh gửi file, ứng dụng không tự tải lên.

![Sơ đồ tuần tự UC23 – Đóng góp dữ liệu](hinh/brd/04_sd_uc23.png)

*Hình 3.53: Sơ đồ tuần tự UC23 – Đóng góp dữ liệu*

`SettingsActivity` lấy số mẫu qua `DbHelper.countContributions`. Nhánh gửi dữ liệu gọi `Contribution.exportIntent`, lớp này duyệt từng mẫu và ghi file nén. Nhánh xóa gọi `DbHelper.clearContributions` sau khi người dùng xác nhận.

### 3.6. Sơ đồ lớp

![Sơ đồ lớp phân hệ Phiên dịch](hinh/brd/06_lop_phien_dich.png)

*Hình 3.54: Sơ đồ lớp phân hệ Phiên dịch*

`TranslateFragment` là lớp biên duy nhất của phân hệ và phụ thuộc vào bốn lớp điều khiển: `SignSession` cho camera và nhận dạng, `SignMatcher` cho khớp chữ offline, `GeminiClient` cho AI và `SpeechInput` cho giọng nói. `SignSession` chứa một `VslClassifier` dùng chung cả ứng dụng (quan hệ hợp thành 1-1). Ba thực thể `WORD_USAGE`, `DRAFT_MESSAGES` và `CUSTOM_SIGNS` là bảng SQLite trên máy.

![Sơ đồ lớp phân hệ Câu nhanh và Khẩn cấp](hinh/brd/06_lop_cau_nhanh.png)

*Hình 3.55: Sơ đồ lớp phân hệ Câu nhanh và Khẩn cấp*

`QuickCardsFragment` thao tác thẻ qua `DbHelper` và hiển thị thẻ phóng to bằng `BigTextDialog`, lớp này dùng `Speaker` để đọc to. `EmergencyActivity` đọc, ghi trực tiếp thực thể `EMERGENCY_CARD` (các khóa `em_*` trong SharedPreferences) và tự kiểm tra dữ liệu bằng `validateField`. Không lớp nào của phân hệ cần kết nối mạng.

![Sơ đồ lớp phân hệ Từ điển và Học](hinh/brd/06_lop_hoc.png)

*Hình 3.56: Sơ đồ lớp phân hệ Từ điển và Học*

`LearnFragment` là điểm vào, mở năm màn hình con: chi tiết ký hiệu, luyện tập, quiz, dạy ký hiệu và thành tích. Các màn có ghi tiến độ đều đi qua `LearnTracker`, lớp này dùng quy tắc thuần trong `Learning` (chuỗi ngày, Leitner, huy hiệu) và ghi vào `SIGN_PROGRESS`, `DAILY`. `Reminders` đọc tiến độ để quyết định có nhắc học hay không.

![Sơ đồ lớp phân hệ Tài khoản và Nhật ký](hinh/brd/06_lop_tai_khoan.png)

*Hình 3.57: Sơ đồ lớp phân hệ Tài khoản và Nhật ký*

`Account` đóng gói Firebase Authentication, còn `UserRepository` đóng gói Firestore. `AuthGate` mở `LoginActivity` khi thao tác cần tài khoản. Một `AUTH_USER` có tối đa một hồ sơ `USERS`, và mỗi hồ sơ sở hữu nhiều `CONVERSATIONS` (quan hệ hợp thành 1-N).

![Sơ đồ lớp các thực thể](hinh/brd/06_lop_thuc_the.png)

*Hình 3.58: Sơ đồ lớp các thực thể*

Sơ đồ gom toàn bộ thực thể dữ liệu của hệ thống. Phía Firestore, `USERS` sở hữu `CONVERSATIONS`, `DAILY` và `SIGN_PROGRESS`; mỗi hội thoại chứa từ 1 đến 300 `MESSAGE`. Phía SQLite, `SIGN_PROGRESS` và `WORD_USAGE` liên kết logic với `SIGNS` qua mã ký hiệu; các bảng còn lại độc lập.

### 3.7. Sơ đồ trạng thái

![Sơ đồ trạng thái của đoạn ký hiệu](hinh/brd/07_tt_doan_ky_hieu.png)

*Hình 3.59: Sơ đồ trạng thái của đoạn ký hiệu*

Bộ cắt đoạn `VslSegmenter` chờ tay xuất hiện rồi chuyển sang ghi. Đoạn kết thúc khi mất tay 6 khung, đủ 150 khung hoặc tay giữ yên 18 khung. Đoạn có dưới 8 khung có tay bị loại, còn lại được phân loại, rồi bộ cắt đoạn quay về trạng thái chờ.

![Sơ đồ trạng thái của từ ứng viên](hinh/brd/07_tt_tu_ung_vien.png)

*Hình 3.60: Sơ đồ trạng thái của từ ứng viên*

Sau khi phân loại, ứng viên đầu được tự nhận nếu thỏa BR-05, chờ người dùng chọn nếu có ứng viên từ 8% trở lên, hoặc bị bỏ nếu không nhận ra. Từ trong dải từ có thể bị người dùng xóa trước khi ghép câu. Ghép câu là trạng thái kết thúc bình thường của một từ.

![Sơ đồ trạng thái của hội thoại](hinh/brd/07_tt_hoi_thoai.png)

*Hình 3.61: Sơ đồ trạng thái của hội thoại*

Hội thoại bắt đầu ở dạng nháp trên máy và bị bỏ nếu người dùng bắt đầu hội thoại mới. Khi lưu, hội thoại chờ đồng bộ rồi được Firestore chấp nhận hoặc bị rules từ chối. Hội thoại đã đồng bộ có thể được tóm tắt nhiều lần và có thể bị xóa.

![Sơ đồ trạng thái hộp ôn tập Leitner](hinh/brd/07_tt_leitner.png)

*Hình 3.62: Sơ đồ trạng thái hộp ôn tập Leitner*

Ký hiệu mới vào hộp 1 và được ôn ngày hôm sau. Mỗi lần trả lời đúng, ký hiệu lên một hộp với khoảng ôn 2, 4, 7 rồi 15 ngày; trả lời sai thì về hộp 1. Từ hộp 3 trở lên ký hiệu được tính là đã thuộc.

![Sơ đồ trạng thái tài khoản](hinh/brd/07_tt_tai_khoan.png)

*Hình 3.63: Sơ đồ trạng thái tài khoản*

Người dùng bắt đầu là khách và chuyển sang đã đăng nhập sau khi đăng ký hoặc đăng nhập. Xóa tài khoản đi qua trạng thái đang xóa; nếu lỗi thì quay về đã đăng nhập, nếu thành công thì đăng xuất về khách.

![Sơ đồ trạng thái AI trực tuyến](hinh/brd/07_tt_ai.png)

*Hình 3.64: Sơ đồ trạng thái AI trực tuyến*

AI mặc định tắt. Lần bật đầu tiên phải qua trạng thái chờ đồng ý. Khi đã bật, AI chỉ sẵn sàng lúc có mạng; mất mạng thì ứng dụng dùng thuật toán offline cho tới khi có mạng trở lại.

---

## 4. Yêu cầu phi chức năng

### 4.1. Bảo mật và xác thực

**Bảng 4.1: Yêu cầu bảo mật và xác thực**

| Mã | Yêu cầu | Hiện thực trong dự án |
|---|---|---|
| NFR-01 | Mỗi người dùng chỉ truy cập dữ liệu của chính mình | `firestore.rules`: `request.auth.uid == uid` cho mọi collection con của `users/{uid}` |
| NFR-02 | Máy chủ kiểm tra lại dữ liệu ghi từ client | Rules giới hạn tập khóa (`hasOnly`), kiểu, miền giá trị (mục tiêu 5/10/20, hộp 1–5, điểm 0–10.000, định dạng ngày) |
| NFR-03 | Khóa API không nằm trong ứng dụng phát hành | Khóa Gemini lưu bằng `defineSecret` ở Cloud Functions; khóa cá nhân chỉ dùng ở bản debug |
| NFR-04 | Chỉ ứng dụng hợp lệ gọi được Cloud Function | App Check Play Integrity ở bản release; `enforceAppCheck` trên `aiTask` và `deleteAccount` |
| NFR-05 | Chống lạm dụng chi phí AI và prompt injection | Prompt dựng phía máy chủ; chỉ 3 loại tác vụ; giới hạn kích thước; 60 lần/10 phút; kết quả `extract` lọc theo từ vựng |
| NFR-06 | Bảo vệ dữ liệu nhạy cảm trên máy | `allowBackup="false"`, `dataExtractionRules`; thẻ khẩn cấp và nháp không được sao lưu; khóa Nhật ký bằng sinh trắc học |
| NFR-07 | Máy dùng chung không lộ lịch sử | Đăng xuất xóa bộ nhớ đệm Firestore |
| NFR-08 | Quyền xóa dữ liệu của người dùng | Xóa tài khoản xóa toàn bộ dữ liệu máy chủ; xóa từng hội thoại; xóa dữ liệu đóng góp |
| NFR-09 | Không lưu hình ảnh người dùng | Chỉ xử lý landmark; dữ liệu đóng góp và ký hiệu tự dạy chỉ gồm tọa độ hoặc embedding |
| NFR-10 | Đồng ý rõ ràng trước khi gửi dữ liệu ra ngoài | AI tắt mặc định, có hộp đồng ý; đóng góp dữ liệu tắt mặc định và người dùng tự gửi file |

### 4.2. Hiệu năng

**Bảng 4.2: Yêu cầu hiệu năng**

| Mã | Yêu cầu | Hiện thực trong dự án |
|---|---|---|
| NFR-11 | Nhận dạng chạy thời gian thực trên điện thoại | Xử lý camera và suy luận trên luồng nền; LiteRT 2 luồng; mô hình 6,6 MB, nạp một lần và dùng chung |
| NFR-12 | Giao diện không bị chặn khi gọi mạng | Gọi Firebase và AI bất đồng bộ; callback trả về luồng giao diện |
| NFR-13 | Giới hạn thời gian chờ AI | Client: tổng 10 giây mỗi lần gọi REST; máy chủ: 12 giây mỗi lần gọi Gemini, hàm tối đa 30 giây |
| NFR-14 | Lưu dữ liệu không phụ thuộc mạng | Firestore offline persistence; `saveConversation` và cộng điểm không chờ máy chủ |
| NFR-15 | Đọc dữ liệu có giới hạn | Nhật ký 200 hội thoại; điểm ngày 400 ngày gần nhất |

### 4.3. Khả năng mở rộng và bảo trì

**Bảng 4.3: Yêu cầu khả năng mở rộng và bảo trì**

| Mã | Yêu cầu | Hiện thực trong dự án |
|---|---|---|
| NFR-16 | Cập nhật mô hình mà không mất dữ liệu người dùng | Từ điển đồng bộ theo dấu vân tay nhãn, giữ yêu thích (BR-10) |
| NFR-17 | Nâng cấp cơ sở dữ liệu an toàn | `DbHelper.onUpgrade` theo từng khối `if (oldV < n)`, không sửa khối cũ; hiện ở phiên bản 3 |
| NFR-18 | Mở rộng từ vựng không cần huấn luyện lại | Ký hiệu tự dạy bằng embedding (few-shot) |
| NFR-19 | Tách logic nghiệp vụ khỏi Android để kiểm thử | `Learning`, `SignMatcher`, `Account.validate*`, `EmergencyActivity.validateField` là hàm thuần, có unit test |
| NFR-20 | Tiền xử lý đồng nhất giữa huấn luyện và ứng dụng | `VslPreprocessParityTest` so khớp `VslLandmarks` (Java) với `vsl_common.py` |
| NFR-21 | Chạy được không cần Firebase thật | Bản debug tự nối Firebase Emulator; bản release thiếu cấu hình thì chạy offline |
| NFR-22 | Tương thích thiết bị cũ | `minSdk 24` (Android 7.0); tránh UPSERT vì SQLite trên Android 7–10 chưa hỗ trợ |

### 4.4. Giao diện và trải nghiệm người dùng

**Bảng 4.4: Yêu cầu giao diện và trải nghiệm**

| Mã | Yêu cầu | Hiện thực trong dự án |
|---|---|---|
| NFR-23 | Hai người dùng chung một thiết bị | Chia đôi màn hình, nửa trên xoay 180°; màn chính khóa hướng dọc |
| NFR-24 | Phản hồi không dựa vào âm thanh | Rung khi nhận từ và khi có lời mới; chữ lớn; tô đậm phần đã dịch |
| NFR-25 | Hỗ trợ chế độ sáng/tối | Chủ đề theo hệ thống, sáng hoặc tối; `values-night/colors.xml` |
| NFR-26 | Trợ năng | `contentDescription` cho nút và chip; còn cần bổ sung theo kế hoạch (Mục 6) |
| NFR-27 | Ngôn ngữ thân thiện | Thông báo lỗi tiếng Việt, nêu cách khắc phục |
| NFR-28 | Truy cập nhanh khi khẩn cấp | Nút SOS ở tab Câu nhanh; lối tắt màn hình chính |

### 4.5. Xử lý lỗi và độ tin cậy

**Bảng 4.5: Yêu cầu xử lý lỗi**

| Mã | Yêu cầu | Hiện thực trong dự án |
|---|---|---|
| NFR-29 | Mọi chức năng AI có đường dự phòng offline | Ghép câu offline, `SignMatcher`; lỗi AI không chặn luồng phiên dịch |
| NFR-30 | Lỗi cấu hình Firebase không làm sập phiên dịch | `Cloud.init` bắt `RuntimeException`; `AuthGate` báo không thể đăng nhập |
| NFR-31 | Không mất nội dung hội thoại khi ứng dụng bị tắt | Bảng `draft_messages` ghi từng câu ngay khi phát sinh |
| NFR-32 | Ứng dụng không sập khi thiếu tài nguyên mô hình | Lỗi đọc `vsl_labels.txt` hoặc `vsl_refs.bin` chỉ ghi log; lỗi nạp mô hình báo qua `onSessionError` |
| NFR-33 | Thông báo lỗi nhận dạng giọng nói cụ thể | `SpeechInput` ánh xạ từng mã lỗi sang hướng dẫn |
| NFR-34 | Quyền bị từ chối vĩnh viễn vẫn có lối khắc phục | `AppSettings.open` mở trang cài đặt ứng dụng |

---

## 5. Mô hình dữ liệu

### 5.1. Tổng quan lưu trữ

**Bảng 5.1: Các kho dữ liệu**

| Kho | Vị trí | Phạm vi | Nội dung |
|---|---|---|---|
| SQLite `signbridge.db` (phiên bản 3) | Thiết bị | Không gắn tài khoản | Từ điển, câu nhanh, nháp hội thoại, ký hiệu tự dạy, tần suất từ, mẫu đóng góp, metadata |
| SharedPreferences | Thiết bị | Không gắn tài khoản | Cài đặt, đồng ý AI, thẻ khẩn cấp (`em_*`), mã đóng góp ẩn danh |
| Cloud Firestore | Máy chủ, có đệm trên máy | Gắn `uid` | Hồ sơ học tập, hội thoại, điểm theo ngày, tiến độ từng ký hiệu |
| Firestore `rateLimits` | Máy chủ | Chỉ Admin SDK | Bộ đếm giới hạn tần suất AI |
| Assets | Gói ứng dụng | Chỉ đọc | `vsl_model.tflite`, `vsl_labels.txt`, `vsl_refs.bin`, `hand_landmarker.task`, `pose_landmarker_lite.task`, `privacy_vi.txt` |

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

**Bảng 5.13: Tài liệu `rateLimits/{key}` – Giới hạn tần suất**

| Trường | Kiểu | Ràng buộc | Mô tả |
|---|---|---|---|
| key (mã tài liệu) | string | `u:{uid}` hoặc `ip:{ip}`, tối đa 120 ký tự | Đối tượng bị giới hạn |
| start | int | Chỉ máy chủ ghi | Đầu cửa sổ 10 phút |
| count | int | Chỉ máy chủ ghi | Số lần gọi trong cửa sổ |
| expireAt | timestamp | Chỉ máy chủ ghi | Thời điểm hết hạn |

### 5.4. Dữ liệu cấu hình trên máy

**Bảng 5.14: Các khóa SharedPreferences chính**

| Khóa | Kiểu | Mặc định | Ý nghĩa |
|---|---|---|---|
| `split_mode` | boolean | true | Chia đôi màn hình Phiên dịch |
| `auto_finalize` | boolean | true | Tự ghép câu khi hạ tay |
| `auto_speak`, `tts_rate`, `tts_pitch` | boolean, string | true, 100, 100 | Giọng đọc |
| `ai_enabled`, `ai_consent` | boolean | false, false | Bật AI và đã đồng ý điều khoản |
| `gemini_key`, `gemini_model` | string | rỗng, `gemini-flash-lite-latest` | Chỉ dùng ở bản debug |
| `reminder_on`, `reminder_hour` | boolean, string | false, 20 | Nhắc học |
| `lock_history` | boolean | false | Khóa Nhật ký |
| `theme` | string | system | Chủ đề sáng/tối |
| `contribute_data`, `contributor_id` | boolean, string | false, sinh ngẫu nhiên | Đóng góp dữ liệu |
| `em_name`, `em_birth`, `em_blood`, `em_allergy`, `em_condition`, `em_contact_name`, `em_contact_phone`, `em_note` | string | rỗng | Thẻ khẩn cấp |

### 5.5. Mô hình thực thể – mối kết hợp (ERD)

![Mô hình thực thể – mối kết hợp](hinh/brd/05_erd.png)

*Hình 5.1: Mô hình thực thể – mối kết hợp (ký hiệu Chen)*

Mô hình mức khái niệm gồm 14 thực thể và 8 mối kết hợp, thuộc tính khóa được gạch chân và bản số ghi theo dạng (tối thiểu, tối đa). Mỗi TAIKHOAN có tối đa một HOSOHOCTAP và sở hữu nhiều HOITHOAI, DIEMNGAY, TIENDOKYHIEU; TINNHAN và DIEMNGAY là thực thể yếu (khung đôi), chỉ tồn tại gắn với hội thoại hoặc tài khoản sở hữu. TIENDOKYHIEU và TANSUATTU gắn với KYHIEU qua mã ký hiệu, còn một KYHIEUTUDAY gồm ít nhất 5 MAUKYHIEU. Các thực thể THECAUNHANH, TINNHANNHAP, MAUDONGGOP và THEKHANCAP chỉ lưu trên máy, không có mối kết hợp với tài khoản.

### 5.6. Mô hình dữ liệu quan hệ

![Mô hình dữ liệu quan hệ](hinh/brd/05_quan_he.png)

*Hình 5.2: Mô hình dữ liệu quan hệ*

Mô hình mức vật lý chia hai kho: Cloud Firestore cho dữ liệu gắn tài khoản và SQLite cho dữ liệu trên máy, mỗi bảng ghi rõ khóa chính, khóa ngoại và kiểu dữ liệu. Ba collection `CONVERSATIONS`, `DAILY`, `SIGN_PROGRESS` quan hệ 1-N với `USERS` qua đường dẫn `users/{uid}`. SQLite bật `foreign_keys` nhưng lược đồ không khai báo khóa ngoại, nên các đường nét đứt từ `SIGNS` là quan hệ logic qua cột `code`.

---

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
