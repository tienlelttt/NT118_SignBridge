# Đồng bộ tài liệu từ repo phát triển

- Nguồn: NT118_SignBrideLocal, feature/vsl-production tại `df2be318c423425c97a63ce58e0e488ae1752391`.
- Đích: nhánh docs, tích hợp fast-forward vào develop của NT118_SignBridge. Không merge vào main.
- Thời điểm kiểm tra thực tế: 2026-12-06T12:13:12+07:00; các commit của lần cập nhật này dùng ngày giờ thật.

## Bộ tài liệu đã đồng bộ

Đủ 106 đường dẫn docs từ nguồn. BRD tách theo chương trong docs/brd/; docs/BRD_SRS.md chuyển thành mục lục dẫn tới bộ chương để giữ liên kết cũ. Bộ StarUML có 67 sơ đồ; 68 ảnh PNG gồm cả ERD Chen được sao chép đúng byte từ nguồn và kiểm tra CRC. Các script, nguồn PlantUML còn dùng và README dựng lại sơ đồ được cập nhật cùng bộ.

Hai nhật ký phiên làm việc cũ (bàn giao và tiến độ qua đêm) đã được gỡ ngày 23/12/2026 vì hết giá trị sử dụng; nội dung vẫn xem được trong lịch sử Git. Các dòng ghi công công cụ được bỏ khỏi bản nhập theo quy tắc repo nộp.

## Các tài liệu riêng của repo nộp được giữ

PHAN_CONG.md, QUY_TRINH_GIT.md và KE_HOACH_COMMIT.md giữ quy trình develop, danh tính, phân công và lịch nhập mã đã được chủ dự án duyệt. HUONG_DAN_COLAB_KAGGLE.md giữ nội dung kỹ thuật nguồn với cách diễn đạt dành cho thành viên nhóm. Các kế hoạch/biên bản kiểm thử, báo cáo và KE_HOACH_REPO_NOP.md của repo nộp vẫn được giữ; không chép đè bằng phiên bản lịch sử.

## Phân chia đợt cập nhật

- Tiền: 1 commit cho các chương BRD, mục lục, mô hình StarUML, ERD/lớp/trạng thái/Use Case và công cụ dựng.
- Trang: 1 commit cho ảnh hoạt động/tuần tự, nhật ký bàn giao và biên bản đối chiếu đồng bộ này.
- Fast-forward vào develop giữ nguyên hai commit nội dung, không phát sinh merge commit làm lệch số commit của đợt cập nhật.

## Kiểm tra

- Bộ BRD và nguồn/ảnh sơ đồ khớp nguồn; không thiếu đường dẫn docs nào của nguồn. Các khác biệt có chủ đích về tài liệu vận hành và nhãn lịch sử được liệt kê ở trên.
- Kiểm tra đường dẫn file liên kết trong Markdown: không có liên kết file bị thiếu.
- Toàn bộ file ngoài docs/, gồm SignBridge/, firebase/, .github/, README.md và BaoCao/, giữ nguyên nội dung và mode so với `5cf63df16a5df83f47f4cdcd8a5d25fefed04c92`.
- `main` giữ nguyên `90e251ecf61bbddfad02895ca256a6919e2be0a2`.
- Lệnh `.\gradlew testDebugUnitTest assembleDebug` với JDK 21: BUILD SUCCESSFUL; 49 tác vụ UP-TO-DATE, báo cáo hiện có 25 test và không có lỗi/thất bại. Lần kiểm tra này không chạy lại thân test do cache hợp lệ.
