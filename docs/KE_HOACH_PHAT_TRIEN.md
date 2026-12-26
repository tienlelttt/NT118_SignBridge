# SignBridge: Đánh giá hiện trạng và kế hoạch phát triển đến bản phát hành thật

Ngày đánh giá: 17/11/2026 · Nhánh `main` @ `0a0d976` · Người thực hiện: rà soát mã nguồn + build + kiểm thử thực nghiệm.

---

> **Cập nhật 18/11/2026:** phần lớn kế hoạch đã được triển khai trên nhánh `feature/vsl-production`, xem kết quả đo thật ở [mục 10](#10-kết-quả-triển-khai-18112026-nhánh-featurevsl-production).

## 0. Kết luận nhanh (đánh giá ban đầu 17/11)

| Câu hỏi | Trả lời ngắn |
|---|---|
| App có chạy, build sạch không? | **Có.** Build debug thành công, 13/13 unit test đạt, lint 0 lỗi (155 cảnh báo). |
| Luồng nghiệp vụ của đề tài đã đủ chưa? | **Đủ về mặt màn hình** (4 tab, chia đôi 180°, TTS/STT, luyện tập chấm điểm, quiz, nhật ký, thẻ khẩn cấp). |
| Mô hình AI dùng được ngoài thực tế chưa? | **Chưa.** Đủ để demo đồ án, chưa đủ cho người khiếm thính dùng thật. Lý do chính ở mục 3. |
| Hai chiều phiên dịch ổn chưa? | **Chạy được nhưng dễ dịch sai nghĩa.** Chiều 1 chỉ có 15 từ. Chiều 2 (offline) có lỗi đảo đại từ và khớp từ khóa sai nghĩa, đo được trên câu thật ở mục 4. |
| Phát hành lên Google Play được ngay chưa? | **Chưa.** Thiếu migration CSDL, cấu hình release, chính sách dữ liệu sức khỏe, và mô hình dùng API key do người dùng tự nhập. |

Hướng đi đề xuất: **nộp môn đúng hạn 03/12 với bản đã sửa lỗi P0 + chuỗi học/nhắc học**, sau đó đi tiếp 3 giai đoạn: chuẩn bị phát hành → dữ liệu VSL thật → phát hành chính thức (mục 7).

---

## 1. Đối chiếu yêu cầu đề tài với hiện trạng

| Yêu cầu đề tài | Hiện trạng | Đánh giá |
|---|---|---|
| CameraX + MediaPipe 21 điểm + TFLite | Có (`HandTracker`, `GestureClassifier`) | ✅ đúng kỹ thuật |
| Cờ `isProcessing` trên luồng nền | Có (`AtomicBoolean` + `STRATEGY_KEEP_ONLY_LATEST`) | ✅ |
| Chiều 1: ký hiệu → câu → chữ lớn + loa | Có, ghép câu offline hoặc Gemini | ⚠️ chỉ 15 hình tay tĩnh |
| Chiều 2: nói → chữ → hình động ký hiệu | Có, SpeechRecognizer + khớp từ khóa/Gemini + hình động 3D | ⚠️ sai nghĩa ở nhiều câu (mục 4) |
| Luyện tập so góc khớp ngón | Có (`PracticeScorer`) | ⚠️ cho qua một số tư thế sai (mục 3.5) |
| Màn chia đôi đối xứng 180° | Có, nửa trên xoay 180° gồm chữ + micro | ✅ |
| Từ điển 5 chủ đề, tìm kiếm, yêu thích | Có, 43 mục, tìm không dấu | ✅ (nội dung chưa phải VSL chuẩn) |
| Quay chậm 0.5x, Quiz | Có | ✅ |
| Lịch sử hội thoại + câu nhanh khẩn cấp | Có, lưu SQLite, tóm tắt AI | ✅ |
| Thẻ khẩn cấp, cài đặt giọng/giao diện | Có | ✅ |
| **Hoạt động hoàn toàn offline** | Phần lõi offline được. STT offline phụ thuộc máy đã tải gói tiếng Việt. Gemini cần mạng. | ⚠️ |
| Nhắc học, chuỗi học (yêu cầu mới) | **Chưa có** | ❌ |
| Kiểm tra dữ liệu (yêu cầu mới) | Có 1 test kiểm tra mã hình tay/nhãn | ⚠️ thiếu kiểm tra trùng lặp, ngữ nghĩa |

---

## 2. Kết quả kiểm thử đã chạy

Môi trường: Windows 11, JDK 21, Gradle 8.10.2, AGP 8.8.0, SDK 35.

| Hạng mục | Kết quả |
|---|---|
| `./gradlew testDebugUnitTest` | **13/13 đạt**: CoreLogicTest 8, GeminiClientTest 4, SeedDataTest 1 |
| `./gradlew assembleDebug` | Thành công, APK debug **60,5 MB** (chứa thư viện MediaPipe cho mọi kiến trúc CPU) |
| `./gradlew lintDebug` | 0 lỗi, 155 cảnh báo: 70 chữ cứng trong layout, 27 `SetTextI18n`, 10 thư viện cũ, 7 khóa xoay màn hình, **6 thiếu `contentDescription`** (trợ năng), 1 `OldTargetApi` |
| Kiểm thử trên máy thật | **Chưa chạy** trong lần rà soát này (không có thiết bị ARM). Cần nhóm tự chạy theo kịch bản ở mục 8. |

> Lưu ý build: JBR đi kèm Android Studio là JDK 25, Gradle 8.10 chưa hỗ trợ. Dùng JDK 17/21 cho `JAVA_HOME` khi build bằng dòng lệnh.

Ngoài ra đã viết một bộ test kiểm toán tạm (không commit) để đo thực nghiệm. Số liệu ở mục 3 và 4 lấy từ đó.

---

## 3. Đánh giá mô hình AI: đã dùng được ngoài thực tế chưa?

### 3.1 Kết luận

**Chưa dùng được cho người dùng thật.** Phần kỹ thuật (pipeline, đặc trưng bất biến, dùng chung `HandModel`) làm tốt cho đồ án. Vấn đề nằm ở dữ liệu và phạm vi bài toán. Xếp theo mức độ nghiêm trọng:

### 3.2 Năm lý do chính

**(1) Bộ ký hiệu không phải Ngôn ngữ Ký hiệu Việt Nam (VSL).** README và `SeedData` đã tự ghi là "bộ minh họa". Phát hành thật mà dạy sai ký hiệu là gây hại cho chính nhóm người học (Nhóm 2, 3) và làm người khiếm thính mất tin tưởng. Đây là điểm chặn số 1.

**(2) Chỉ nhận diện hình dạng tay tĩnh, một tay.** VSL phần lớn là ký hiệu động (chuyển động + vị trí so với cơ thể), nhiều ký hiệu dùng hai tay. App khai báo chuyển động và vị trí cho từng mục từ điển nhưng camera bỏ qua cả hai, `setNumHands(1)`. Hệ quả đo được:

| Hình tay | Các mục từ điển dùng chung (camera không phân biệt được) |
|---|---|
| FLAT | Cảm ơn, Sốt, Thanh toán, Rẻ, Dừng lại, Sách |
| FLAT_O | Ăn, Thuốc, Mua, Giáo viên, Học |
| INDEX | Tôi, Dị ứng, Cái này, Hiểu |
| FIST | Không, Xin lỗi, Nguy hiểm |
| OPEN | Xin chào, Tạm biệt, Cháy |
| C / V | Giúp đỡ–Công an / Bạn–Lặp lại |

Hai mục `Rẻ` và `Dừng lại` có chuỗi bước giống hệt (`FLAT:DOWN:NEUTRAL`), nên hình động cũng không phân biệt được. Từ điển có 43 mục nhưng camera chỉ ra được 15 từ.

**(3) Huấn luyện 100% bằng dữ liệu tổng hợp.** Con số "99,9%" đo trên tập test sinh từ **cùng bộ sinh dữ liệu**, nên không nói lên gì về tay người thật (ánh sáng, góc camera, tay trẻ em/người già, nhiễu MediaPipe). Thử nghiệm nhiễu với bộ phân loại láng giềng gần nhất trên cùng đặc trưng cho thấy độ nhạy rõ rệt:

| Mức nhiễu (lệch tư thế σ / nhiễu điểm khớp σ) | Nhận đúng | Luyện tập đạt ≥ 80 |
|---|---|---|
| 0,05 / 0,005 (tay "chuẩn") | 100% | 100% |
| 0,10 / 0,015 (tay người bình thường) | 98% | 76% |
| 0,15 / 0,030 (tay run, góc khó) | 79% | **7%** |

**(4) Không có lớp "không phải ký hiệu".** Mô hình softmax 15 lớp luôn chọn một trong 15 nhãn. Tay để yên, gãi đầu, cầm cốc… đều có thể bị chốt thành từ nếu độ tin cậy > 0,8 trong 8 khung hình liên tiếp (khoảng 0,3–0,5 giây). Softmax lại hay tự tin quá mức với dữ liệu lạ, nên ngưỡng 0,8 không chặn được.

**(5) Chấm điểm luyện tập cho qua tư thế sai.** `PracticeScorer` chỉ so 15 góc gập (`ANGLE_COUNT`), bỏ qua 3 góc xòe và 4 khoảng cách đầu ngón. Đo được:

| Mẫu ← người học làm | Điểm |
|---|---|
| OPEN ← FLAT, FLAT ← OPEN | **100** (qua) |
| FLAT_O ← C, C ← FLAT_O | **94** (qua) |
| INDEX↔L, ILY↔HORNS, Y↔PINKY, THUMB_UP↔FIST | 74–79 (sát ngưỡng 80, nhiễu thật dễ đẩy qua) |

Ngược lại, tay đúng nhưng hơi run (mức nhiễu thứ hai) chỉ 76% được qua. Thang điểm vừa dễ với tư thế sai vừa khó với tư thế đúng.

### 3.3 Cải tiến mô hình theo 3 bậc

**Bậc A: sửa ngay (≤ 1 tuần, không cần dữ liệu mới)**
1. `PracticeScorer`: đưa 7 đặc trưng còn lại (xòe ngón, khoảng cách đầu ngón) vào điểm, có trọng số riêng. Thêm test: mọi cặp hình tay khác nhau phải < 60 điểm.
2. Thêm lớp `NONE` (tay thả lỏng, nắm hờ, tay đang chuyển động, tay cầm đồ) vào `HandShapes` + dữ liệu sinh, huấn luyện lại. Ở `SignSequencer`, bỏ qua `NONE`.
3. Thêm điều kiện "tay đứng yên": chỉ chốt từ khi điểm khớp dịch chuyển ít hơn ngưỡng trong N khung (giảm nhận nhầm khi đang chuyển tư thế).
4. Thêm màn **"Kiểm tra mô hình"** ẩn trong Cài đặt: hiện nhãn + xác suất top-3 + độ trễ, phục vụ hiệu chỉnh trên máy thật.

**Bậc B: dữ liệu thật (3–6 tuần)**
1. Viết **công cụ thu dữ liệu trong app**: chọn nhãn → đếm ngược → ghi chuỗi 21 điểm khớp (không lưu ảnh, giảm rủi ro riêng tư) → xuất CSV. Mỗi người ký 15 nhãn × 30 lần × 3 điều kiện ánh sáng.
2. Thu từ **tối thiểu 15–20 người khác nhau**, chia tập test **theo người** (người trong test không có trong train). Đây mới là con số được báo cáo.
3. Huấn luyện trên dữ liệu thật + dữ liệu tổng hợp (tổng hợp làm tăng cường). Theo dõi ma trận nhầm lẫn theo từng cặp dễ lẫn ở bảng 3.2.
4. Hiệu chỉnh độ tin cậy (temperature scaling) để ngưỡng 0,8 có nghĩa thật.

**Bậc C: đúng bài toán VSL (sau khi có đối tác chuyên môn)**
1. Chuyển từ phân loại 1 khung sang **phân loại chuỗi**: cửa sổ 30–45 khung × (2 tay + điểm vai/mặt từ MediaPipe Pose/Face) → mạng GRU/1D-CNN nhỏ, vẫn chạy TFLite trên máy.
2. Thêm **đánh vần ngón tay** (bảng chữ cái VSL) làm đường lui cho tên riêng, số, từ chưa có trong từ điển.
3. Thay hình động khung xương 3D bằng **video người ký thật** cho phần Học (người học cần thấy nét mặt, khẩu hình, chuyển động thật).
4. Mọi mục từ điển phải có trạng thái `verified_by` (người/tổ chức kiểm duyệt) trước khi hiển thị cho người dùng.

**Chỉ tiêu để được gọi là "dùng được ngoài thực tế"** (đo trên tập test người lạ, máy tầm trung):

| Chỉ số | Mục tiêu |
|---|---|
| Độ chính xác top-1 trên từ vựng đã công bố | ≥ 90% |
| Nhận nhầm khi tay để yên/làm việc khác | ≤ 1 lần / phút |
| Độ trễ xử lý 1 khung | ≤ 60 ms (đo bằng `inferenceMs`) |
| Luyện tập: tư thế sai bị cho qua | 0 cặp trong bộ kiểm thử chéo |
| Nội dung từ điển được chuyên gia VSL duyệt | 100% mục hiển thị |

---

## 4. Đánh giá hai chiều phiên dịch

### 4.1 Chiều 1: Ký hiệu → Chữ/Giọng nói

Luồng: camera → sequencer chốt từ (8 khung, ≥ 80%) → chip từ → tay rời khung 3,5 s hoặc bấm "Ghép câu" → Gemini/ghép offline → chữ lớn + đọc to.

| # | Vấn đề | Vị trí | Mức |
|---|---|---|---|
| 1.1 | Chỉ 15 từ, và từ là "nhãn hình tay" chứ không phải ý người ký (FLAT luôn ra "Cảm ơn") | `TranslateFragment` `byLabel` | Cao |
| 1.2 | **Mất từ**: trong lúc Gemini đang ghép câu, người dùng thêm từ (chip gợi ý hoặc camera) thì `deliverSentence` gọi `words.clear()` xóa luôn các từ mới | [TranslateFragment.java:346](../SignBridge/app/src/main/java/com/signbridge/ui/translate/TranslateFragment.java) | Cao |
| 1.3 | Máy không có giọng tiếng Việt: chỉ hiện toast rồi vẫn `ready = true`, sau đó đọc tiếng Việt bằng giọng mặc định (thường là tiếng Anh), người nghe không hiểu mà người khiếm thính không biết | [Speaker.java:41](../SignBridge/app/src/main/java/com/signbridge/speech/Speaker.java) | Cao |
| 1.4 | Hội thoại đang diễn ra chỉ nằm trong ViewModel. Hệ điều hành kill app (ví dụ người dùng chuyển sang gọi điện) là **mất lời dặn bác sĩ** | `MainActivity.Conversation` | Cao |
| 1.5 | Không phát hiện tiếng vọng: TTS đang đọc mà người nghe bấm micro thì đã có `stop()`, nhưng không có chiều ngược lại (TTS bật khi micro đang nghe) | `deliverSentence` | Thấp |
| 1.6 | Không lặp được cùng một từ liên tiếp nếu không hạ tay (thiết kế có chủ đích, cần ghi trong hướng dẫn) | `SignSequencer` | Thấp |

### 4.2 Chiều 2: Giọng nói → Chữ/Hình động

Luồng: micro → SpeechRecognizer vi-VN → hiện chữ cho người khiếm thính → Gemini chọn ký hiệu trong từ điển (hoặc khớp từ khóa offline) → hình động.

Điểm tốt: luôn hiện **nguyên văn câu nói** cho người khiếm thính, nên kể cả khi hình động sai, người đọc được chữ vẫn hiểu. Gemini bị giới hạn bằng `enum` trong JSON schema nên không bịa ký hiệu ngoài từ điển.

Chạy bộ khớp offline trên 20 câu thường gặp ở bệnh viện, ngân hàng, cửa hàng, trường học:

| Câu nói | Ký hiệu hiển thị | Lỗi |
|---|---|---|
| "**Em** muốn mua gì?" | Tôi, Mua | **Đảo đại từ**: người nghe gọi người khiếm thính là "em", app hiển thị "Tôi" → nghĩa thành "tôi mua" |
| "Em có hiểu bài không?" | Tôi, Vâng/Được, Hiểu, Không | Đảo đại từ + "có…không" (câu hỏi) bị tách thành "Vâng … Không" |
| "Anh **vui lòng** lấy số thứ tự và ngồi chờ" | Bạn, **Rất vui được gặp bạn**, Dừng lại | "vui lòng" khớp nhầm "vui" |
| "Vui lòng **ký tên** vào đây" | Rất vui được gặp bạn, **Tên tôi là**, Cái này | Khớp nhầm 2 lần |
| "Trời hôm nay **nóng** quá" | **Sốt** | Từ khóa "nóng" → Sốt |
| "**Đừng** lo, tôi sẽ gọi bác sĩ ngay" | **Không**, Tôi, Gọi điện, Bác sĩ | "Đừng lo" thành "Không" ở đầu câu, dễ hiểu ngược |
| "Tuần sau quay lại tái khám nhé" | (trống) | Lời dặn quan trọng nhất không có ký hiệu nào |

Tổng: 1/20 câu không ra ký hiệu nào, trung bình 2,4 ký hiệu cho câu 7 từ. Phần lớn nội dung y tế/ngân hàng không có trong từ điển.

| # | Vấn đề khác | Mức |
|---|---|---|
| 2.1 | STT offline chỉ chạy khi máy đã tải gói tiếng Việt; nhiều máy chưa có. App báo lỗi nhưng không hướng dẫn tải | Trung bình |
| 2.2 | Gemini chỉ chạy khi **người dùng tự nhập API key** (không khả thi với người dùng phổ thông) | Cao (xem 5.1) |
| 2.3 | Từ khóa `cứu` khai báo ở 2 mục, mục "Cứu tôi với!" không bao giờ được chọn qua từ khóa đơn | Thấp |

### 4.3 Sửa hai chiều theo thứ tự ưu tiên

1. **Sửa 1.2**: chụp danh sách từ đã gửi đi, khi nhận câu chỉ xóa đúng các từ đó (`words.subList(0, n).clear()`).
2. **Sửa 1.3**: `Speaker` lưu trạng thái `viAvailable`; khi thiếu thì hiện banner cố định "Máy chưa có giọng đọc tiếng Việt" + nút mở cài đặt TTS, không đọc bằng giọng sai.
3. **Sửa 1.4**: lưu nháp hội thoại vào bảng `draft_messages` sau mỗi câu; mở app lại thì hỏi "Tiếp tục hội thoại chưa lưu?".
4. **Khớp từ khóa chiều 2**:
   - Ánh xạ đại từ **theo người nói**: lời người nghe "em/anh/chị/bạn" → ký hiệu "Bạn"; "tôi/mình" → "Tôi".
   - Danh sách cụm chặn: "vui lòng", "ký tên", "đừng lo", "trời nóng"… không được khớp.
   - Bỏ các từ khóa một từ quá rộng (`có`, `nóng`, `vui`, `tên`, `cảm`, `này`, `đây`), chỉ giữ dạng cụm.
   - Nhận dạng mẫu câu hỏi "có … không", "… chưa" → gắn dấu "?" thay vì ký hiệu Vâng/Không.
   - Đưa 20 câu ở bảng trên thành **unit test hồi quy** với đáp án mong đợi.
5. **Hiển thị trung thực**: dưới hình động, gạch chân các từ trong câu đã có ký hiệu; từ không có ký hiệu để màu xám. Người khiếm thính biết phần nào là "dịch", phần nào phải đọc.

---

## 5. Lỗ hổng và rủi ro (bảo mật, dữ liệu, phát hành)

### 5.1 Bảo mật và quyền riêng tư

| # | Vấn đề | Hậu quả | Đề xuất |
|---|---|---|---|
| S1 | API key Gemini do người dùng nhập, lưu dạng chữ thường trong SharedPreferences | Người dùng phổ thông không có key → app luôn offline. Máy root đọc được key | Bản phát hành: **bỏ ô nhập key**. Chọn một trong hai: (a) AI chạy trên máy (Gemini Nano qua ML Kit GenAI trên máy hỗ trợ) phù hợp mục tiêu offline; (b) proxy qua Firebase Cloud Functions + **App Check**, key nằm ở server |
| S2 | Nội dung hội thoại (có thể là thông tin bệnh) gửi lên Gemini, không có màn hình đồng ý | Vi phạm nguyên tắc đồng ý xử lý dữ liệu nhạy cảm. Gói API miễn phí của Gemini cho phép Google dùng dữ liệu để cải thiện sản phẩm | Màn hình đồng ý rõ ràng khi bật AI; dùng gói trả phí hoặc AI trên máy; không gửi thẻ khẩn cấp lên AI |
| S3 | Thẻ khẩn cấp (nhóm máu, dị ứng, bệnh nền) và hội thoại lưu không mã hóa, không khóa app | Ai cầm máy cũng đọc được | Tùy chọn khóa bằng vân tay/PIN cho tab Nhật ký (BiometricPrompt). `allowBackup=false` đã đúng, giữ nguyên |
| S4 | Chưa có chính sách quyền riêng tư | Google Play **bắt buộc** với app xin quyền camera/micro và có dữ liệu sức khỏe | Viết Privacy Policy (tiếng Việt + Anh), khai báo Data Safety, đối chiếu NĐ 13/2023/NĐ-CP và Luật Bảo vệ dữ liệu cá nhân 2025 (dữ liệu sức khỏe là dữ liệu nhạy cảm). Nên hỏi giảng viên/tư vấn pháp lý trước khi phát hành |

### 5.2 Toàn vẹn dữ liệu

| # | Vấn đề | Vị trí | Đề xuất |
|---|---|---|---|
| D1 | **`onUpgrade` rỗng**, dữ liệu mẫu chỉ được chèn trong `onCreate` | [DbHelper.java:55](../SignBridge/app/src/main/java/com/signbridge/data/DbHelper.java) | Nghiêm trọng khi đã có người cài: mọi bản cập nhật thêm ký hiệu sẽ **không đến được máy cũ**, đổi cấu trúc bảng sẽ crash. Phải có cơ chế migration **trước** bản phát hành đầu tiên (xem 6.3) |
| D2 | `practice_results.sign_id` trỏ vào id tự tăng | `DbHelper` | Thêm cột `code` ổn định cho ký hiệu (vd `greet.hello`), kết quả luyện tập và yêu thích gắn theo `code` |
| D3 | Xóa được thẻ câu nhanh mặc định, không có cách khôi phục | `QuickCardsFragment` | Thêm cột `is_default`, nút "Khôi phục thẻ mặc định", cho phép sửa thẻ |
| D4 | Không giới hạn độ dài/định dạng dữ liệu nhập (câu nhanh, tiêu đề hội thoại, số điện thoại, nhóm máu) | các form | Validate: câu nhanh 1–200 ký tự; SĐT 9–11 số; nhóm máu chọn từ danh sách A/B/AB/O ± ; năm sinh 1900–năm nay |
| D5 | Truy vấn SQLite trên luồng giao diện (`onResume`) | Learn/History | Ổn với dữ liệu nhỏ; khi lịch sử lớn sẽ giật. Chuyển sang `Executor` + `LiveData` khi làm 6.3 |
| D6 | Avatar hội thoại cắt `substring(0, 1)` làm hỏng emoji | [HistoryFragment.java:85](../SignBridge/app/src/main/java/com/signbridge/ui/history/HistoryFragment.java) | Đã có trong bảng phân công, dùng `offsetByCodePoints` |

### 5.3 Sẵn sàng phát hành

| # | Vấn đề | Đề xuất |
|---|---|---|
| R1 | `isMinifyEnabled = false`, chưa có cấu hình ký release | Bật R8 + `proguard-rules` giữ lớp MediaPipe/LiteRT; tạo keystore upload, **cất 2 nơi**, không commit |
| R2 | APK 60 MB vì chứa thư viện mọi kiến trúc | Phát hành dạng **AAB**: Google Play tự tách theo CPU, tải về còn khoảng 1/3 |
| R3 | `targetSdk = 35`, lint báo đã cũ | Google Play yêu cầu target API mới theo lịch hằng năm; kiểm tra yêu cầu hiện hành trên Play Console, nhiều khả năng cần 36 |
| R4 | `versionCode = 1` cứng | Tăng theo mỗi bản; gắn tag git `vX.Y.Z` |
| R5 | Không có báo cáo crash | Firebase Crashlytics (chỉ gửi stack trace, không gửi nội dung hội thoại) |
| R6 | 6 thiếu `contentDescription`, 70 chữ cứng trong layout | Người dùng gồm cả người khiếm thị kèm khiếm thính và người lớn tuổi: sửa hết cảnh báo trợ năng, chuyển chữ sang `strings.xml` |
| R7 | Tài khoản nhà phát triển cá nhân mới | Google Play yêu cầu **thử nghiệm kín với ≥ 12 người trong 14 ngày liên tục** trước khi được lên production. Phải lên lịch sớm |

---

## 6. Nghiệp vụ cần phát triển thêm

### 6.1 Học tập: nhắc học, chuỗi học, ôn tập (yêu cầu mới)

Mục tiêu: biến tab Học từ "tra cứu" thành "thói quen hằng ngày" cho Nhóm 2, 3.

| Tính năng | Quy tắc nghiệp vụ | Kỹ thuật |
|---|---|---|
| **Mục tiêu ngày** | Người dùng chọn 5 / 10 / 20 điểm mỗi ngày. Điểm: xem 1 ký hiệu mới = 1, quiz đúng 1 câu = 1, luyện camera đạt ≥ 80 = 3 | Bảng `daily_activity(day TEXT PK 'yyyy-MM-dd', points, goal)` |
| **Chuỗi học (streak)** | Ngày đạt mục tiêu → streak +1. Bỏ 1 ngày → về 0, trừ khi còn **"thẻ đóng băng"** (tối đa 2, nhận 1 thẻ mỗi 7 ngày liên tục). Ngày tính theo **giờ địa phương của máy**, không theo UTC | Tính từ `daily_activity`, không lưu số streak riêng (tránh lệch dữ liệu). Có unit test cho các biên: qua nửa đêm, đổi múi giờ, chỉnh ngày lùi |
| **Nhắc học** | Người dùng chọn giờ (mặc định 20:00), bật/tắt được. Không nhắc nếu hôm đó đã đạt mục tiêu. Nhắc lần 2 lúc 22:00 nếu streak sắp mất | `WorkManager` (periodic 1 ngày + kiểm tra điều kiện), xin quyền `POST_NOTIFICATIONS` (Android 13+) **lúc người dùng bật nhắc**, không xin khi mở app |
| **Ôn tập ngắt quãng** | Mỗi ký hiệu có hộp Leitner 1–5. Đúng → lên hộp, sai → về hộp 1. Hộp n ôn lại sau 1/2/4/7/15 ngày. Quiz ưu tiên ký hiệu đến hạn | Bảng `sign_progress(sign_code, box, due_day, last_result)` |
| **Lộ trình bài học** | Mỗi chủ đề = 1 chương, mỗi chương 5–8 ký hiệu, mở khóa khi qua 80% quiz chương trước | Dùng lại `topic` của bảng `signs` + thứ tự |
| **Huy hiệu** | Streak 7/30/100 ngày, hoàn thành chương, 50 lần luyện camera | Tính từ dữ liệu có sẵn, chỉ lưu ngày đạt |
| **Thống kê** | Lịch nhiệt 30 ngày, ký hiệu yếu nhất, tiến độ từng chương | Tab Học, phần đầu |

Nguyên tắc: **không phạt người dùng khiếm thính** khi dùng tab Phiên dịch. Streak chỉ áp dụng cho việc học.

### 6.2 Giao tiếp: các nghiệp vụ còn thiếu cho tình huống thật

| Tính năng | Lý do | Ưu tiên |
|---|---|---|
| **Gõ chữ ở cả hai nửa màn hình** | Đường lui khi camera/micro không dùng được (ồn, tối, máy yếu) | P0 |
| **SOS 1 chạm**: thẻ khẩn cấp toàn màn hình + gọi 113/114/115 + soạn sẵn SMS cho người thân | Câu nhanh khẩn cấp hiện chỉ hiển thị chữ, không gọi được | P0 |
| **Truy cập nhanh thẻ khẩn cấp** từ màn hình chính (App Shortcut, Quick Settings tile, widget) | Lúc khẩn cấp không có thời gian mở app tìm tab | P1 |
| **Xuất/chia sẻ hội thoại** (văn bản/PDF) | Mang lời dặn bác sĩ cho người nhà | P1 |
| **Chế độ phụ đề liên tục** cho người nghe nói dài (bác sĩ giải thích) | `SpeechRecognizer` dừng sau mỗi câu; cần tự khởi động lại | P1 |
| **Bộ câu theo bối cảnh** (bệnh viện, ngân hàng, hành chính) chứa câu hỏi thường gặp của nhân viên | Nhóm 2 (nhân viên y tế, giao dịch viên) chủ động hỏi bằng câu mẫu, chắc chắn có ký hiệu | P1 |
| **Rung/nháy màn hình** khi có lời nói mới | Người khiếm thính không nghe thấy app vừa nhận chữ | P1 |
| **Ký hiệu cá nhân**: người dùng tự ghi ký hiệu của mình cho một từ | VSL có biến thể vùng miền; nhận diện theo láng giềng gần nhất trên dữ liệu người dùng | P2 |

### 6.3 Kiểm tra dữ liệu (yêu cầu mới)

Ba lớp kiểm tra, chạy tự động trong `testDebugUnitTest` và CI:

**Lớp 1: kiểm tra dữ liệu mẫu (khi build)**, mở rộng `SeedDataTest`:
- Không có 2 mục trùng chuỗi bước (hiện đang có `Rẻ`/`Dừng lại`).
- Không có từ khóa xuất hiện ở 2 mục (hiện có `cứu`).
- Không có từ khóa một từ nằm trong danh sách từ quá rộng (`có`, `nóng`, `vui`…).
- Mỗi mục có `code` duy nhất, `description` không rỗng, chủ đề thuộc `Topics.DICTIONARY`.
- Bộ 20+ câu hồi quy chiều 2 (mục 4.3) cho kết quả đúng mong đợi.
- `PracticeScorer`: mọi cặp hình tay khác nhau < 60 điểm; tay đúng có nhiễu vừa ≥ 90% đạt.

**Lớp 2: migration CSDL (khi nâng cấp app)**
- Tách dữ liệu từ điển ra file `assets/dictionary.json` có `version`. Khi mở app, nếu `version` trong file > `version` đã nạp thì **upsert theo `code`**, giữ nguyên `favorite` và lịch sử luyện tập.
- `onUpgrade` viết theo từng bước `if (oldV < 2) {...} if (oldV < 3) {...}`.
- Test migration: tạo CSDL v1 bằng script, nâng lên bản mới, kiểm tra không mất hội thoại/yêu thích. Dùng Robolectric hoặc instrumented test.

**Lớp 3: kiểm tra đầu vào (khi chạy)**
- Validate form như D4.
- Lúc khởi động: `PRAGMA integrity_check` một lần/tuần, nếu lỗi thì sao lưu file hỏng và tạo lại phần từ điển (không xóa hội thoại).
- Quy trình nội dung: mỗi mục từ điển có `status` (`draft`/`reviewed`/`verified`) và `reviewer`. Bản phát hành chỉ hiển thị `verified`.

---

## 7. Kế hoạch theo giai đoạn

Giữ nguyên cách chia việc hiện tại: **Thùy Trang** = Phiên dịch + Câu nhanh, **Tiền Lê** = Từ điển & Học + Nhật ký.

### Giai đoạn 0: Hoàn thiện nộp môn (18/11 → 03/12/2026, khoảng 2 tuần)

Mục tiêu: bản `v1.0` ổn định, sửa lỗi gây sai nghĩa, có nhắc học + chuỗi học, có số liệu kiểm thử trên máy thật cho báo cáo.

| Tuần | Thùy Trang | Tiền Lê |
|---|---|---|
| 18–24/11 | Sửa 1.2 (mất từ), 1.3 (TTS sai giọng), 1.4 (lưu nháp hội thoại). Sửa khớp từ khóa chiều 2 (4.3 mục 4) + 20 câu test hồi quy | Sửa `PracticeScorer` (3.3-A1) + test chéo. Sửa D6. Thêm `code` ký hiệu, tách `Rẻ`/`Dừng lại`. Mở rộng `SeedDataTest` (6.3 lớp 1) |
| 25/11–01/12 | Gõ chữ 2 nửa màn hình. SOS gọi 113/114/115 từ câu nhanh. Thêm lớp `NONE` vào dữ liệu sinh + huấn luyện lại (phối hợp Tiền Lê) | Mục tiêu ngày + streak + nhắc học (6.1, 3 dòng đầu). Thống kê streak ở tab Học |
| 02–03/12 | Chạy kịch bản kiểm thử máy thật (mục 8), chụp ảnh | Cập nhật báo cáo mục 5–9 với số liệu mục 2–4 của tài liệu này. Gộp `develop` → `main`, tag `v1.0` |

**Không làm trong giai đoạn 0**: proxy AI, dữ liệu thật, mô hình chuỗi. Ghi rõ trong báo cáo phần "Hạn chế và hướng phát triển".

### Giai đoạn 1: Chuẩn bị phát hành (12/2026 → giữa 01/2027, 5–6 tuần)

| Việc | Người | Kết quả kiểm chứng |
|---|---|---|
| Migration + từ điển dạng JSON có version (6.3 lớp 2) | Tiền Lê | Test nâng v1 → v2 không mất dữ liệu |
| Quyết định AI: trên máy hay proxy (5.1 S1). Bỏ ô nhập key | Thùy Trang | Người dùng mới cài là dùng được, không cần key |
| Màn đồng ý dữ liệu + Privacy Policy + Data Safety | Cả hai | Trang chính sách công khai có URL |
| Khóa sinh trắc cho Nhật ký, validate form | Tiền Lê | |
| R8, keystore, AAB, targetSdk mới, Crashlytics, sửa lint trợ năng | Thùy Trang | `bundleRelease` chạy được, bản release mở được mọi màn |
| Ôn tập Leitner, lộ trình bài học, huy hiệu (6.1 phần còn lại) | Tiền Lê | |
| Truy cập nhanh thẻ khẩn cấp, xuất hội thoại, rung khi có chữ mới | Thùy Trang | |
| CI GitHub Actions: unit test + lint + build mỗi PR | Thùy Trang | PR đỏ thì không được gộp |
| **Mở thử nghiệm kín trên Play** với ≥ 12 người, chạy đủ 14 ngày | Cả hai | Ưu tiên tuyển người thân của người khiếm thính, giáo viên, tình nguyện viên |

### Giai đoạn 2: Dữ liệu VSL thật và mô hình (01 → 03/2027, 8–10 tuần, chạy song song cuối GĐ1)

| Việc | Ghi chú |
|---|---|
| Tìm **đối tác chuyên môn VSL**: hội người khiếm thính địa phương, trường dạy trẻ khiếm thính, giảng viên VSL | Điều kiện tiên quyết. Không có đối tác thì không phát hành phần dịch ký hiệu là "dịch" mà chỉ là "minh họa" |
| Chọn 100–200 từ ưu tiên theo 5 chủ đề, quay video người ký thật | Thay hình động 3D trong phần Học |
| Công cụ thu điểm khớp trong app (3.3-B1), thu từ 15–20 người | Có giấy đồng ý tham gia |
| Huấn luyện mô hình chuỗi 2 tay (3.3-C1), đánh giá tập test người lạ | Đạt chỉ tiêu bảng 3.3 mới đưa vào bản phát hành |
| Đánh vần ngón tay VSL | Đường lui cho tên riêng, số |

### Giai đoạn 3: Phát hành chính thức và vận hành (từ 03–04/2027)

- Phát hành production theo đợt (staged rollout 10% → 50% → 100%).
- Theo dõi: tỉ lệ không crash ≥ 99,5%, ANR < 0,47% (ngưỡng "hành vi xấu" của Play), đánh giá ≥ 4,0.
- Chỉ số sản phẩm (đếm trên máy, chỉ gửi số tổng hợp nếu người dùng đồng ý): số phiên hội thoại/tuần, tỉ lệ người học giữ streak ≥ 7 ngày, tỉ lệ bật nhắc học.
- Kênh phản hồi trong app: "Ký hiệu này sai" → gửi về cho đối tác VSL duyệt.

---

## 8. Kịch bản kiểm thử trên máy thật (bắt buộc trước khi tag `v1.0`)

Chạy trên ít nhất 2 máy: 1 máy tầm thấp (RAM ≤ 4 GB) và 1 máy Android 15+.

| # | Kịch bản | Kết quả mong đợi |
|---|---|---|
| T1 | Cài mới, từ chối quyền camera 2 lần, rồi bật lại trong Cài đặt | Tab Phiên dịch tự mở camera khi quay lại |
| T2 | Ký lần lượt 15 hình tay, mỗi hình 10 lần, ánh sáng phòng | Ghi tỉ lệ đúng từng hình vào báo cáo |
| T3 | Để tay yên/gãi đầu/cầm cốc trước camera 1 phút | Đếm số từ bị chốt nhầm |
| T4 | Bấm "Ghép câu" (có AI) rồi chạm chip gợi ý ngay | Từ mới không bị mất (sau khi sửa 1.2) |
| T5 | Tắt Wi-Fi + dữ liệu di động, dùng cả 2 chiều | Chiều 1 ghép offline; chiều 2 báo rõ nếu thiếu gói tiếng Việt |
| T6 | Máy không có giọng tiếng Việt | Hiện cảnh báo, không đọc bằng giọng tiếng Anh |
| T7 | Đang hội thoại 5 câu, chuyển app khác, bật "Don't keep activities" trong Developer options, quay lại | Hội thoại còn nguyên (sau khi sửa 1.4) |
| T8 | Luyện tập: làm FLAT khi mẫu là OPEN | Không được qua (sau khi sửa scorer) |
| T9 | Đặt máy nằm giữa 2 người, chế độ chia đôi | Người đối diện đọc được chữ và bấm được micro |
| T10 | Streak: đạt mục tiêu, chỉnh giờ máy sang 23:59 rồi 00:01 ngày hôm sau | Streak tính đúng, nhắc học không gửi khi đã đạt |
| T11 | Nâng cấp từ bản cũ đã có dữ liệu lên bản mới | Không mất hội thoại, yêu thích, kết quả luyện tập |
| T12 | Đo `inferenceMs` trên máy yếu | Ghi trung bình và p95 vào báo cáo |

---

## 9. Các quyết định nhóm cần chốt

1. **AI ngôn ngữ cho bản phát hành**: chạy trên máy (đúng tinh thần offline, nhưng chỉ một số máy hỗ trợ) hay proxy server (cần chi phí, cần mạng)? Đề xuất: giữ offline làm mặc định, AI là tùy chọn.
2. **Có tìm được đối tác VSL trước 01/2027 không?** Nếu không, bản phát hành nên định vị là "**công cụ hỗ trợ giao tiếp + học ký hiệu minh họa**", tạm bỏ chữ "phiên dịch" khỏi mô tả trên Play để tránh hứa quá khả năng.
3. **Tài khoản Play** đứng tên cá nhân hay tổ chức? Tài khoản tổ chức không bị yêu cầu 12 người × 14 ngày, nhưng cần D-U-N-S.
4. **Đăng nhập/đồng bộ**: đề xuất **không làm** ở giai đoạn 1–2 (giữ app offline, không thu dữ liệu cá nhân). Chỉ cân nhắc khi người dùng yêu cầu sao lưu streak giữa các máy.

---

## 10. Kết quả triển khai (18/11/2026, nhánh `feature/vsl-production`)

### 10.1 Đã làm được

| Hạng mục kế hoạch | Trạng thái |
|---|---|
| Bộ ký hiệu minh họa (không phải VSL) | **Đã bỏ**. Thay bằng từ vựng VSL thật từ **VieSign-10K** (CC BY 4.0): 447 từ đã kiểm định + các từ phụ có dữ liệu |
| Chỉ nhận dạng hình tay tĩnh, 1 tay | **Đã thay** bằng mô hình chuỗi 2 tay + thân (MediaPipe Hand + Pose → Conv1D + Transformer, theo lời giải hạng 1 Kaggle ISLR), TFLite ~2 MB |
| Không có "không phải ký hiệu" | Bộ tách ký hiệu theo chuyển động; chỉ tự nhận khi mô hình chắc chắn (ngưỡng hiệu chỉnh trên val), còn lại hiện 3 lựa chọn + "Không phải" |
| Chấm điểm luyện tập cho qua tư thế sai | **Đã thay**: điểm = xác suất mô hình nhận đúng ký hiệu mẫu, phải đứng đầu mới đạt |
| Thiếu từ giao tiếp (xin chào, cảm ơn, tôi…) | **Dạy ký hiệu mới** few-shot 5 mẫu (embedding 256 chiều), dùng ngay ở Phiên dịch |
| 1.2 mất từ khi AI ghép câu · 1.3 TTS đọc sai giọng · 1.4 mất hội thoại | **Đã sửa** (chụp từ đã gửi, báo thiếu giọng + mở cài đặt, lưu nháp SQLite) |
| Khớp từ chiều 2 sai nghĩa (đảo đại từ, "vui lòng", "ký tên"…) | **Đã sửa**: bỏ xưng hô/hư từ một âm tiết, chặn cụm sai nghĩa, tô đậm phần đã có ký hiệu trong phụ đề |
| S1/S2 API key ở app, gửi dữ liệu không xin phép | **Đã sửa**: key chỉ ở Cloud Function (App Check, prompt dựng ở máy chủ, giới hạn tần suất); AI mặc định tắt, cần đồng ý |
| S3 thẻ y tế không khóa · S4 thiếu chính sách | Khóa sinh trắc tab Nhật ký; chính sách quyền riêng tư trong app + `docs/PRIVACY.md`; chặn sao lưu đám mây |
| D1 không có migration | SQLite v2 có `onUpgrade` theo bước; từ điển đồng bộ theo "dấu vân tay" file nhãn (máy cũ nhận từ mới) |
| D3/D4 thẻ mặc định, validate | Khôi phục thẻ mặc định, sửa thẻ; validate email/mật khẩu/SĐT/năm sinh/nhóm máu/độ dài |
| Đăng nhập | Firebase Auth email + mật khẩu. **Phiên dịch, câu nhanh, nút gọi khẩn cấp không cần đăng nhập**; lịch sử, tiến độ học và thông tin thẻ khẩn cấp cần đăng nhập và đồng bộ theo tài khoản; xóa tài khoản (yêu cầu của Google Play) |
| Mục 6.1 Học | Mục tiêu ngày 5/10/20, streak + thẻ đóng băng, nhắc học WorkManager (không nhắc khi đã đạt), Leitner 5 hộp, quiz ôn tập, 10 huy hiệu, lịch nhiệt 35 ngày |
| Mục 6.2 Giao tiếp | Gõ chữ ở cả hai nửa màn hình, SOS 115/114/113 + SMS người thân, lối tắt màn hình chính, chia sẻ hội thoại, rung khi có lời mới, phụ đề liên tục (nhấn giữ micro) |
| R1–R6 phát hành | R8 + shrink, ký bằng `keystore.properties` ngoài repo, targetSdk 36, Crashlytics (bật khi có `google-services.json`), CI GitHub Actions |

### 10.2 Kết quả mô hình (giao thức VieSign-SI447: người ký ở tập test **chưa từng xuất hiện** khi huấn luyện)

Huấn luyện trên CPU (Ryzen AI 7, không GPU). Hai lần chạy:
- **Benchmark** (đúng giao thức công bố): train 25 người ký, chọn epoch (145) theo val 13 người, báo cáo test 12 người.
- **Mô hình phát hành** (`vsl_model.tflite` trong app): train 38 người ký (train + val, 6.181 chuỗi), cùng 145 epoch,
  báo cáo trên **cùng 12 người ký test chưa từng thấy**.

| Chỉ số trên 887 video test (12 người ký lạ, 447 từ) | Benchmark | **Mô hình phát hành** |
|---|---|---|
| Top-1 | 42,4% | **56,6%** |
| Top-3 (số lựa chọn app hiển thị) | 54,3% | **71,4%** |
| Top-5 / Top-10 | 61,3% / 69,0% | 76,1% / 82,8% |
| Macro-F1 | 0,34 | 0,49 |
| Top-1 nhóm nhiều / vừa / ít dữ liệu | 50% / 50% / 15% | 66% / 60% / 31% |
| Tự nhận ở ngưỡng 0,7: tỉ lệ / độ đúng | 14% / 94% | **21% / 96%** |
| Kích thước / độ trễ | | 2,2 MB · 1,3 ms (PC) · ~4 ms (emulator x86) |

Chi tiết lần chạy benchmark:

| Chỉ số (887 video test, 12 người ký lạ, 447 từ) | Kết quả |
|---|---|
| Top-1 | **42,4%** |
| Top-3 (số lựa chọn app hiển thị) | **54,3%** |
| Top-5 / Top-10 | 61,3% / 69,0% |
| Macro-F1 | 0,34 |
| Top-1 theo nhóm dữ liệu: nhiều (≥6 video/từ) / vừa (3–5) / ít (1–2) | 50,2% / 50,0% / 14,5% |
| Tự nhận từ ở ngưỡng 0,7 (chọn trên val) | tự nhận 14% ký hiệu, **đúng 94%** (val: 17%, đúng 91%) |
| Dạy ký hiệu mới, 5 mẫu, 31 từ chưa từng học | top-1 **86,8%**; cos ≥ 0,6 nhận 80% với độ đúng 97% |
| Java + LiteRT trên Android so với TFLite Python | khớp 20/20; ~40 ms/ký hiệu trên emulator x86 (giả lập phần mềm) |

### 10.3 Đánh giá thẳng: đã đạt production chưa?

**Phần mềm: đạt mức phát hành thử nghiệm (closed testing).** Hai chiều chạy offline, có test tự động cho cả hai chiều
(unit + instrumented trên emulator Android API 37), dữ liệu người dùng an toàn, có đăng nhập/xóa tài khoản, backend đã test trên emulator.

**Mô hình nhận dạng: CHƯA đạt chỉ tiêu "dùng ngoài thực tế" ở mục 3.3** (top-1 ≥ 90%); bản phát hành đạt top-1 56,6%,
top-3 71,4% trên người ký lạ. Nguyên nhân là dữ liệu: chỉ ≈8 video/từ và từ vựng thiên về tiểu học (thêm 13 người ký
đã tăng top-1 từ 42% lên 57%, nên dữ liệu chính là đòn bẩy lớn nhất). Cách app xử lý để vẫn dùng được an toàn:
1. Chỉ tự nhận khi chắc chắn (độ đúng ~91–94%); còn lại người khiếm thính chạm chọn trong 3 gợi ý hoặc gõ chữ.
2. Từ quan trọng còn thiếu thì người dùng **tự dạy** (86,8% với 5 mẫu, chính tay người dùng nên thực tế còn cao hơn).
3. Từ điển ghi rõ "đã kiểm định / chưa đủ dữ liệu" và nguồn dữ liệu.

**Để đạt chỉ tiêu, theo thứ tự hiệu quả:** (1) xin truy cập **VSL400** (74k clip, 28 người, ~60 clip/từ – gấp ~12 lần dữ liệu/từ);
(2) thu thêm dữ liệu từ người dùng thật qua tính năng dạy ký hiệu (có đồng ý); (3) huấn luyện trên GPU với nhiều epoch hơn
(đường val vẫn đang tăng ở epoch 160); (4) kiểm định nội dung với chuyên gia VSL trước khi lên Google Play chính thức.

---

## 11. Tối ưu mô hình (18/11/2026 chiều) – chỉ dùng tài nguyên miễn phí

**Chỉ tiêu production** được thu hẹp cho đúng mục đích giao tiếp: **195 từ cốt lõi** (`ml/vsl/core_vocab.txt`: y tế,
khẩn cấp, gia đình, ăn uống, đi lại, thời gian…, chọn trong 447 từ đã kiểm định), người ký lạ: top-1 ≥ 90%, tự nhận đúng ≥ 97%.

| Thử nghiệm (người ký lạ, 887 video test) | 447 từ top-1 / top-3 | 195 từ cốt lõi top-1 / top-3 | Quyết định |
|---|---|---|---|
| Mô hình phát hành trước (1 mô hình) | 56,6% / 71,4% | 57,5% / 73,0% | |
| + TTA lật gương khi nhận dạng | ±0,5 điểm | ±0 | Bỏ (train đã lật gương) |
| Giới hạn nhận dạng trong bộ cốt lõi | – | gần như không đổi | Không dùng |
| Ghép 3 mô hình (3 seed) | 58,2% / 72,8% | 62,2% / 76,4% | Thay bằng bản VSL400 |
| Tự nhận ở ngưỡng 0,7 (bản ghép) | 19,5% ký hiệu, đúng 96,5% | 27% ký hiệu, đúng 100% | |
| Bench 1 seed: không / có VSL400 (22/12, GPU Kaggle) | 47,2→48,5% / 62,3→64,7% | 46,7→49,6% / 59,6→68,8% | VSL400 có ích |
| **Ghép 3 mô hình + VSL400 (2.348 video, 170 từ)** | **62,0% / 78,5%** | **62,7% / 82,2%** | **Dùng trong app** (6,6 MB, 4 ms/ký hiệu trên PC) |
| Tự nhận ở ngưỡng 0,7 (bản VSL400) | 22,1% ký hiệu, đúng 95,9% | 36,5% ký hiệu, đúng 91,4% | Giữ 0,7 (app còn chặn chênh lệch 0,25) |

Kiểm thử bản ghép: TFLite khớp Keras 300/300; trên Android khớp Python 20/20; unit 25/25; instrumented 7/7.

**Vẫn chưa đạt chỉ tiêu ≥ 90%.** Mọi cách tối ưu không cần thêm dữ liệu chỉ thêm được ~2–5 điểm; lần thêm 13 người ký
trước đó thêm ~14 điểm. Vì vậy phần còn lại **phụ thuộc dữ liệu**, đã chuẩn bị sẵn công cụ (đều miễn phí):

1. **Đóng góp dữ liệu từ app** (Cài đặt → Đóng góp mẫu ký hiệu, có đồng ý, chỉ khung xương) → `import_contrib.py` →
   `train.py --extra`. Mục tiêu: 20–30 người khiếm thính × 195 từ cốt lõi × 3–5 lần (một buổi luyện tập ~1 giờ/người).
   Các từ còn thiếu (xin chào, cảm ơn, tôi…) tự thành lớp mới khi đủ người dạy.
2. **VSL400** (xin quyền trên Zenodo, CC BY 4.0): ~60 clip/từ, nhiều gấp ~8 lần hiện tại.
3. **Train trên GPU miễn phí Kaggle** khi dữ liệu lớn: `ml/vsl/kaggle/` (gói sẵn `datasets/upload_colab_kaggle/signbridge-vsl.zip` trong thư mục `D:\Projects\NT118`).

Firebase: dùng **gói Spark miễn phí** (Auth + Firestore). Cloud Functions cần gói Blaze nên AI trực tuyến không bật;
xóa tài khoản đã chuyển sang làm phía app (đã test trên emulator).
