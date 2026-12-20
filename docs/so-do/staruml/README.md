# Dựng sơ đồ bằng StarUML

`docs/so-do/SignBridge.mdj` là file StarUML chứa 69 sơ đồ SignBridge: kiến trúc, triển khai, 6 sơ đồ Use Case, 25 sơ đồ hoạt động,
24 sơ đồ tuần tự, 5 sơ đồ lớp, 6 sơ đồ trạng thái và mô hình quan hệ.
Mở bằng StarUML để xem hoặc sửa trực tiếp, rồi xuất ảnh bằng **File > Export Diagram As > PNG** vào `docs/hinh/brd/`.
Ảnh StarUML có nền trong suốt; trước khi chèn vào báo cáo cần đổ nền trắng (bước 4 bên dưới).

Riêng ERD ký hiệu Chen (`05_erd.png`) vẽ bằng PlantUML trong `docs/so-do/05_du_lieu.puml`.

## Dựng lại toàn bộ từ nội dung gốc

Nội dung luồng lấy từ `03_hoat_dong.puml` và `04_tuan_tu.puml`; bố cục Use Case đặt tay trong `uc_layout.py`,
các sơ đồ còn lại (kiến trúc, triển khai, lớp, trạng thái, mô hình quan hệ) trong `other_layout.py`.

1. Chép thư mục `extension/` vào `%APPDATA%\StarUML\extensions\user\signbridge-diagrams`, khởi động lại StarUML một lần.
2. Tạo `base.mdj` cạnh `run.ps1`: trong StarUML chọn **File > New From Template > UMLMinimal**, lưu thành `base.mdj`
   (template này có sẵn stereotype boundary/control/entity kèm biểu tượng).
3. Sinh spec và dựng:

```powershell
python gen_spec.py ..\ spec.json "$PWD\SignBridge.mdj"
```

```powershell
powershell -ExecutionPolicy Bypass -File run.ps1 -Spec "$PWD\spec.json" -Mdj "$PWD\SignBridge.mdj" -ImgDir "$PWD\img"
```

StarUML phải có license, nếu không ảnh xuất ra có chữ "UNREGISTERED".

4. Đổ nền trắng (ảnh StarUML có nền trong suốt) và thu nhỏ rồi chép vào `docs/hinh/brd/`:

```powershell
python nen_trang.py img ..\..\hinh\brd
```
