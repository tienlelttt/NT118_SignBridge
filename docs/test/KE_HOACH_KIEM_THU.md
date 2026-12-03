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
| AC-03.1–03.5 | Lưu hội thoại khi đăng nhập/chưa đăng nhập, mất mạng, tắt app khi đang có nháp | Chặn lưu theo quyền, khôi phục nháp; ghi rõ trạng thái chờ đồng bộ | Cả hai |
| AC-04.1–04.5 | Thẻ rỗng, trường sai, chưa có người thân, mở gọi/SMS | Không tự gọi/gửi SMS; xác nhận và xử lý dữ liệu theo BRD | Trang |
| AC-05.1–05.5 | Luyện camera, đủ/không đủ điểm, 3 lượt, khách và thành viên | Chấm đúng tiêu chí; tiến độ chỉ lưu khi có tài khoản | Tiền |
| AC-06.1–06.4 | Dạy đủ 5 mẫu, mẫu thiếu nhất quán, xóa và ký lại | Mẫu không hợp lệ bị từ chối; danh sách custom được nạp lại | Trang |
| AC-07.1–07.6 | Đăng ký, lỗi mạng/mật khẩu/email, xóa tài khoản | Thông báo đúng; dữ liệu chỉ thuộc uid của người dùng | Tiền |

Thử thêm sáng/tối, cỡ chữ lớn, TalkBack, xoay/chế độ chia đôi, rời màn hình khi micro/TTS đang chạy, thu hồi quyền. Tiền thử Học/Tài khoản/Nhật ký và backend; Trang tổng hợp phần Phiên dịch/Câu nhanh/Khẩn cấp/Dạy ký hiệu.

Emulator được phép dùng là Pixel_9_Pro_API_36. Cài APK bằng `adb install -r -g --abi arm64-v8a app\build\outputs\apk\debug\app-debug.apk`; không dùng Medium Phone có snapshot hỏng. Camera qua dịch ARM chỉ hỗ trợ kiểm tra luồng, không dùng số đo emulator để kết luận hiệu năng hoặc độ chính xác trên máy thật.

## Ghi nhận kết quả

Mỗi biên bản ghi thiết bị/API/ABI, phiên bản code, điều kiện mạng/ánh sáng, bước tái hiện, kết quả thực tế và thời gian chạy thực. Không ghi đạt khi chưa chạy. Các bài kiểm thử điện thoại thật và Firebase thật hiện còn chờ thực hiện/cấu hình; xem biên bản tích hợp để biết phần tự động đã chạy.
