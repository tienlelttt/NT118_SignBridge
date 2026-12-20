# TÀI LIỆU PHÂN TÍCH NGHIỆP VỤ VÀ ĐẶC TẢ YÊU CẦU (BRD/SRS)

**Hệ thống:** SignBridge – Ứng dụng phiên dịch Ngôn ngữ Ký hiệu Việt Nam hai chiều trên Android

| Thuộc tính | Giá trị |
|---|---|
| Phiên bản tài liệu | 1.1 |
| Ngày lập | 19/11/2026 |
| Phiên bản ứng dụng được phân tích | `versionName 1.1.0`, nhánh `develop`, commit `be0ac2c` |
| Môn học | NT118 – Lập trình ứng dụng trên thiết bị di động |
| Nhóm thực hiện | Thùy Trang, Tiền Lê |
| Cơ sở phân tích | Mã nguồn `SignBridge/app`, `firebase/`, `SignBridge/ml/`, tài liệu trong `docs/` |

**Quy ước:** Tài liệu đối chiếu với mã nguồn tại mốc trên. Các mục ghi **thiết kế mục tiêu** mô tả hành vi cần triển khai. Tình trạng hiện tại và các điểm còn mở được ghi ngay tại Use Case liên quan và ở Mục 6. Các tham chiếu dạng `Lớp.HẰNG_SỐ` trỏ tới mã nguồn Java trong `SignBridge/app/src/main/java/com/signbridge/`.

## Mục lục

| Phần | Nội dung |
|---|---|
| [1. Tổng quan dự án](01_tong_quan.md) | Tổng quan dự án, tác nhân, kiến trúc |
| [2. Quy tắc nghiệp vụ](02_quy_tac_nghiep_vu.md) | Quy tắc nghiệp vụ (BR) |
| [3. Yêu cầu chức năng](03_yeu_cau_chuc_nang.md) | Yêu cầu chức năng, User Story, đặc tả Use Case |
| [3.4. Sơ đồ Use Case](03_so_do_use_case_hoat_dong_tuan_tu.md) | Sơ đồ Use Case, hoạt động, tuần tự |
| [3.6. Sơ đồ lớp](03_so_do_lop_trang_thai.md) | Sơ đồ lớp, sơ đồ trạng thái |
| [4. Yêu cầu phi chức năng](04_yeu_cau_phi_chuc_nang.md) | Yêu cầu phi chức năng (NFR) |
| [5. Mô hình dữ liệu](05_mo_hinh_du_lieu.md) | Từ điển dữ liệu, ERD, mô hình quan hệ |
| [6. Đề xuất cải thiện và lưu ý](06_de_xuat_cai_thien.md) | Điểm còn bỏ ngỏ, lưu ý triển khai |

Ảnh sơ đồ nằm trong `docs/hinh/brd/`, file gốc StarUML là `docs/so-do/SignBridge.mdj`.
