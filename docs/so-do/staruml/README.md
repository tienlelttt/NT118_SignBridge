# Dựng sơ đồ bằng StarUML

`docs/so-do/SignBridge.mdj` là file StarUML chứa 53 sơ đồ: 6 sơ đồ Use Case, 24 sơ đồ hoạt động và 23 sơ đồ tuần tự.
Mở bằng StarUML để xem hoặc sửa trực tiếp, rồi xuất ảnh bằng **File > Export Diagram As > PNG** vào `docs/hinh/brd/`.

Các sơ đồ khác (kiến trúc, triển khai, sơ đồ lớp, trạng thái, ERD, mô hình quan hệ) vẽ bằng PlantUML trong `docs/so-do/*.puml`.

## Dựng lại toàn bộ từ nội dung gốc

Nội dung luồng lấy từ `03_hoat_dong.puml` và `04_tuan_tu.puml`; bố cục Use Case đặt tay trong `uc_layout.py`.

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
