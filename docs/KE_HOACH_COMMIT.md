# Kế hoạch commit SignBridge

Kế hoạch mới đã được chủ dự án duyệt: xem [KE_HOACH_REPO_NOP.md](KE_HOACH_REPO_NOP.md) để có đủ 117 dòng, nhánh, tác giả, thời gian metadata và file/hunk.

- Trang: 58 commit; Tiền: 59 commit, gồm commit README đã có. Mỗi người có 24 commit frontend và 24 commit backend/xử lý/ML, cộng tài liệu và tích hợp.
- Tích hợp vào develop, giữ 12 nhánh. Main giữ nguyên README cho đến khi chủ dự án chốt bản cuối.
- Lịch 01/11–04/12/2026 là metadata của đợt nhập mã hiện có được duyệt; không thay thời điểm push, PR, review hay kiểm tra thực tế.
- Không đưa nguyên đồ thị lịch sử legacy vào repo nộp; lưu bản sao để đối chiếu. Không tạo commit rỗng, thay đổi lặp/hoàn tác hoặc merge không có nội dung để đủ số.
- Kiểm tra mã Android/Firebase/ML cuối với snapshot nguồn; tiền xử lý và mô hình phải đồng nhất. Kiểm tra danh tính, ngày giờ, message, dữ liệu nhạy cảm và test/build trước khi push.

PHAN_CONG.md quy định chủ phần việc; QUY_TRINH_GIT.md quy định PR/review và tích hợp phát triển tiếp theo. Kết quả thực tế nằm ở docs/test/KIEM_TRA_TICH_HOP.md.
