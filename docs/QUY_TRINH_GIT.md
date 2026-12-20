# Quy trình Git của SignBridge

Repo nộp: https://github.com/tienlelttt/NT118_SignBridge.

## Nhánh và luồng tích hợp

`feature/* → develop` và `docs → develop`. `develop → main` chỉ khi chủ dự án xác nhận bản cuối. Main hiện giữ nguyên commit README 90e251ecf61bbddfad02895ca256a6919e2be0a2.

Giữ đúng 12 nhánh: main, develop, docs, feature/database, feature/hand-tracking, feature/history-ui, feature/learn-ui, feature/model-training, feature/quickcards-ui, feature/speech-ai, feature/translate-ui, feature/vsl-production.

## Một vòng làm việc

1. Fetch origin, chọn đúng nhánh được giao và lấy develop mới nhất khi bắt đầu đợt công việc.
2. Chỉ sửa file/phần được giao trong PHAN_CONG.md và KE_HOACH_REPO_NOP.md. File dùng chung cần thống nhất chủ phần thay đổi.
3. Tạo commit theo thay đổi có ý nghĩa: feat, fix, perf, refactor, test, docs, chore. Chỉ dùng fix khi có lỗi tái hiện; perf cần số đo trước/sau.
4. Chạy kiểm tra phù hợp. Android dùng JDK 21 và `.\gradlew testDebugUnitTest assembleDebug` trong SignBridge. Backend dùng npm test, và test:emulator khi có môi trường Emulator.
5. Push vào đúng nhánh trên origin, mở PR có base develop; mô tả thay đổi, cách kiểm tra và giới hạn còn lại.
6. Người kia review. Người làm có thể tự bấm merge khi đủ quyền và quy định repo cho phép; không thể tự approve PR của chính mình.
7. Chọn Create a merge commit để giữ commit module; không squash lịch nhập đã duyệt. Giữ nhánh sau merge.

## Metadata và lịch nhập

Lịch nhập mã hiện có được chủ dự án duyệt riêng: 58 commit của Trang, 59 của Tiền, ngày metadata 01/11–04/12/2026. Bảng cụ thể nằm ở KE_HOACH_REPO_NOP.md. Các merge local trong bảng có hai cha và đưa thay đổi thật vào develop. Chúng không phải bằng chứng đã mở PR hay được review vào các ngày metadata. Thời điểm push, PR, review thực tế do GitHub ghi nhận.

Commit README gốc giữ nguyên object, AuthorDate và CommitDate 05/11/2026 10:00 +07:00. Không rewrite main. Ngoài lần nhập lịch sử được duyệt này, commit mới dùng giờ thật.

## Danh tính và dữ liệu riêng

Trang dùng ThorBietBay001 / trangthuy011006@gmail.com; Tiền dùng tienlelttt / thanhnhi113456@gmail.com. Commit mới có Author và Committer theo đúng phần việc đã được giao. Email phải được liên kết với đúng tài khoản GitHub. Không thêm trailer ghi công công cụ; không chia sẻ token hoặc đổi cấu hình Git toàn máy.

Không commit google-services.json, API key, keystore.properties, *.jks, local.properties, build/, APK/AAB, dữ liệu người dùng hoặc thông tin xác thực. Remote legacy chỉ giữ để tham chiếu; mọi push của dự án nộp đi tới origin. Không dùng push --all/--mirror; không đưa main vào lệnh push khi chưa được chốt bản cuối.
