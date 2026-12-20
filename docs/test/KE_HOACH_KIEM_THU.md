# Kế hoạch kiểm thử SignBridge

Phạm vi: snapshot VSL hiện tại và bản tích hợp develop. Đây là kịch bản kiểm tra; không coi việc liệt kê ca là kết quả đã chạy.

## Tự động trên máy phát triển

| Nhóm | Lệnh / điểm kiểm tra | Tiêu chí |
|---|---|---|
| Android JVM | `.\gradlew testDebugUnitTest assembleDebug` trong SignBridge, JAVA_HOME là JDK 21 | Test không thất bại, APK debug được tạo; ghi rõ UP-TO-DATE nếu dùng cache |
| Tiền xử lý | VslPreprocessParityTest và fixture | Java khớp dữ liệu chuẩn Python |
| Nghiệp vụ | CoreLogicTest, LearningTest, ContributionTest, EmergencyValidationTest | Khớp quy tắc tách đoạn, ghép từ, tài khoản, học và dữ liệu |
| Gemini client | GeminiClientTest | Xử lý lỗi và dự phòng đúng theo test hiện có |
| Backend | npm test trong firebase/functions | Các ca validate/prompt chạy đạt |
| Backend Emulator | npm run test:emulator khi đủ môi trường | Rules và Functions đáp ứng kịch bản kiểm thử hiện có; không thay bằng kết quả server thật |

## Kiểm thử thủ công và thiết bị

| Căn cứ BRD | Kịch bản | Kết quả mong đợi | Người phụ trách |
|---|---|---|---|
| AC-01.1–01.3 | Ký 30 từ cốt lõi, mỗi từ nhiều lần ở 3 điều kiện ánh sáng trên điện thoại thật | Lưu nhãn/top-3/độ tin cậy, số khung, từ được tự nhận; không tự chỉnh ngưỡng khi chưa có số liệu | Trang |
| AC-01.4–01.7 | Ghép câu, AI lỗi, từ chối camera và cấp lại quyền | Có câu offline và thông báo khắc phục; gõ chữ vẫn hoạt động | Trang |
| AC-02.1–02.6 | Micro một lần/liên tục, mạng bật/tắt, có/không có gói tiếng Việt, câu dài và từ lạ | Phụ đề đúng luồng; khớp được thì phát ký hiệu; lỗi có hướng dẫn | Trang |
| AC-03.1–03.6 | Tài khoản có/không đăng nhập, mất mạng rồi mở lại app, máy chủ chấp nhận hoặc từ chối ghi, thử lại | **Thiết kế mục tiêu.** Quan sát trạng thái chờ/đã đồng bộ/lỗi; bản nháp khôi phục được khi cần và thử lại không tạo bản trùng | Cả hai |
| AC-04.1–04.5 | Thẻ rỗng, trường sai, chưa có người thân, mở gọi/SMS | Không tự gọi/gửi SMS; xác nhận và xử lý dữ liệu theo BRD | Trang |
| AC-05.1–05.5 | Luyện camera, đủ/không đủ điểm, 3 lượt, khách và thành viên | Chấm đúng tiêu chí; tiến độ chỉ lưu khi có tài khoản | Tiền |
| AC-06.1–06.4 | Dạy đủ 5 mẫu, mẫu thiếu nhất quán, xóa và ký lại | Mẫu không hợp lệ bị từ chối; danh sách custom được nạp lại | Trang |
| AC-07.1–07.7 | Đăng ký, hủy xác thực lại, phiên cũ, mất mạng giữa lô, lỗi Auth sau khi đã xóa Firestore, tiếp tục xóa | **Thiết kế mục tiêu UC18.** Hủy xác thực thì dữ liệu còn nguyên; lỗi giữa chừng báo chưa hoàn tất; kết thúc khi Firestore và Auth đều xác nhận | Tiền |
| AC-08.1–08.4 | Thử chữ đủ ngưỡng, chưa chắc và không nhận ra, thêm dấu và ghép từ, mở lại app rồi xóa mẫu cá nhân | Đúng nhánh nhận hoặc chọn chữ. Mẫu chỉ lưu trên máy, được nạp lại và có thể xóa mà vẫn xem được 29 mẫu hướng dẫn | Cả hai |
| NFR-11 | Đo thời gian từ khi kết thúc đoạn ký hiệu đến lúc ứng viên hoặc từ hiện trên màn hình, 30 từ ở 3 điều kiện ánh sáng trên điện thoại ARM | p95 ≤ 500 ms là ngưỡng đề xuất. Ghi phiên bản, thiết bị và số mẫu hợp lệ | Trang |

Thử thêm sáng/tối, cỡ chữ lớn, TalkBack, xoay/chế độ chia đôi, rời màn hình khi micro/TTS đang chạy, thu hồi quyền. Tiền thử Học/Tài khoản/Nhật ký và backend; Trang tổng hợp phần Phiên dịch/Câu nhanh/Khẩn cấp/Dạy ký hiệu.

Emulator dùng cho kế hoạch này là Pixel_9_Pro_API_36. Bấm Run trong Android Studio hoặc cài APK bằng `adb install -r -g app\build\outputs\apk\debug\app-debug.apk` để Android tự chọn ABI. Nếu AVD có snapshot lỗi, hãy Cold Boot. Đo hiệu năng và độ chính xác trên điện thoại thật trước khi kết luận cho thiết bị người dùng.

## Ghi nhận kết quả

Mỗi biên bản ghi thiết bị/API/ABI, phiên bản code, điều kiện mạng/ánh sáng, bước tái hiện, kết quả thực tế và thời gian chạy thực. Không ghi đạt khi chưa chạy. Các bài kiểm thử điện thoại thật và Firebase thật hiện còn chờ thực hiện/cấu hình; xem biên bản tích hợp để biết phần tự động đã chạy.
