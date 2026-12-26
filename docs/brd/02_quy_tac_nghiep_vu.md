[← Mục lục](README.md)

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
| BR-16 | Hai ký hiệu giống nhau liền kề chỉ lấy một lần. | `SignMatcher.match` |
| BR-17 | Phần câu đã có ký hiệu được tô đậm và gạch chân trong phụ đề để người khiếm thính biết phần nào cần đọc chữ. | `SignMatcher.coverage`, `TranslateFragment.highlightSigns` |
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
| BR-27 | Sau khi xác thực lại, client ghi dấu khóa theo UID ở `accountDeletions`, xóa `conversations`, `daily`, `signs`, `lessons` và `emergency` theo trang tối đa 400 tài liệu, rồi xóa hồ sơ và tài khoản Auth. Nếu thao tác bị gián đoạn, lần tiếp theo xác thực lại và dọn dữ liệu còn tồn tại. | `Account.deleteAccount`, yêu cầu UC18 |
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
| BR-35 | Bắt đầu hội thoại mới phải xác nhận. Bản chụp của lần lưu giữ riêng trong SQLite, nên vẫn có thể mở và thử lại. Sau khi máy chủ xác nhận, chỉ các câu thuộc bản nháp của lần lưu được dọn. | `TranslateFragment.clearConversation`, yêu cầu UC03 |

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
| BR-42 | Gọi điện dùng `ACTION_DIAL` (người dùng bấm gọi); nhắn tin mở app SMS với nội dung soạn sẵn kèm thông tin thẻ và vị trí hiện tại (chờ tối đa 8 giây; không có vị trí vẫn mở). Màn hình ghi rõ tin gửi cho ai. Chưa có số người thân: nút gọi và nhắn tin được ẩn, thay bằng lời nhắc thêm số. | `EmergencyActivity.showView` |
| BR-43 | Thông tin thẻ khẩn cấp cần đăng nhập và lưu riêng cho từng tài khoản: một bản trên máy để xem khi mất mạng, một bản trên Firestore để dùng lại ở máy khác. Thẻ không bao giờ được gửi tới AI. Nút gọi 115/114/113 không cần đăng nhập. | `EmergencyActivity.card`, `UserRepository.saveCard`, `firestore.rules` (emergency), hộp đồng ý AI trong `SettingsActivity` |
| BR-43a | Bấm Lưu thì ghi trên máy trước và đánh dấu chờ đồng bộ; máy chủ xác nhận xong mới bỏ dấu. Còn dấu chờ thì đẩy bản trên máy lên, không thì tải bản máy chủ về khi mở ứng dụng hoặc mở thẻ. Bản tải về không ghi đè phần người dùng vừa sửa. Hai máy cùng sửa thì lần ghi tới máy chủ sau cùng được giữ. Thẻ điền từ phiên bản cũ chỉ lên máy chủ khi người dùng bấm Lưu lại. | `EmergencyActivity.sync`, `applyRemote` |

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
| BR-55 | Tên ký hiệu tự dạy bắt buộc, tối đa 40 ký tự. Mỗi ký hiệu cần 5 mẫu. Dạy lại cùng tên (không phân biệt hoa thường) thì thay mẫu cũ và thay cả ký hiệu có sẵn. | `TeachSignActivity.SAMPLES` |
| BR-56 | Mẫu có độ tương đồng cosine < 0,5 so với trung bình các mẫu trước bị từ chối và yêu cầu ra dấu lại. | `TeachSignActivity.MIN_CONSISTENCY` |
| BR-57 | Điểm ký hiệu tự dạy quy từ cosine: 0,40 → 0; 0,65 → 0,70 (ngưỡng tự nhận); từ khoảng 0,76 trở lên → 1. | `VslClassifier.customScore` |
| BR-58 | Đóng góp dữ liệu tắt mặc định. Khi bật, chỉ lưu tọa độ khung xương (không lưu ảnh) từ bài luyện (khi ký hiệu mẫu nằm trong top-3) và từ lúc dạy ký hiệu. | `Contribution.record`, `PracticeActivity.onSign` |
| BR-59 | File xuất là `.json.gz` gắn mã ẩn danh ngẫu nhiên 12 ký tự theo lượt cài, không gắn tài khoản; app soạn sẵn email cho quản trị viên, người dùng tự bấm gửi. | `Contribution.exportIntent` |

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

### 2.9. Đánh vần chữ cái

| Mã | Quy tắc | Nguồn |
|---|---|---|
| BR-66 | Chế độ Đánh vần xử lý từng chữ trong bảng 29 chữ cái tiếng Việt trên thiết bị. Người dùng ra dấu trọn chữ rồi hạ tay (ra khỏi khung, hoặc thấp hẳn xuống dù vẫn trong khung) hoặc bấm **Chốt chữ**. | `FingerspellingSegmenter`, `FingerspellingClassifier.ALPHABET` |
| BR-67 | Bộ phân loại kết hợp mạng Conv1D với so khớp DTW trên mẫu chuẩn và mẫu cá nhân. Ngưỡng xác suất quyết định tự nhận hay kèm gợi ý sửa; ngưỡng khoảng cách quyết định yêu cầu thử lại. | `FingerspellingClassifier.classify` |
| BR-68 | Chữ được nối liền trong ô ghép từ. Người dùng có thể sửa, thêm dấu thanh cho nguyên âm, xóa chữ cuối và bấm **Thêm từ** để đưa từ vào dải từ của câu. | `FingerspellingComposer`, `TranslateFragment` |
| BR-69 | Khi người dùng xác nhận hoặc sửa thành chữ đúng từ một đoạn camera có đặc trưng, ứng dụng giữ tối đa ba mẫu gần nhất cho mỗi chữ trong bộ nhớ riêng của app. Xóa ngay chữ vừa xác nhận có thể hoàn tác mẫu tương ứng; **Mẫu → Xóa mẫu của tôi** xóa toàn bộ mẫu cá nhân. | `SignSession.learnSpelling`, `forgetSpelling`, `clearPersonalSpelling` |

---

[← Mục lục](README.md)
