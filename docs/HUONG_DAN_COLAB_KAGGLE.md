# Hướng dẫn: thêm dữ liệu Multi-VSL và train trên Colab + Kaggle (miễn phí)

File cần dùng đã gom sẵn ở `D:\Projects\NT118\datasets\upload_colab_kaggle\`:
`signbridge-vsl.zip` (62 MB: khung xương VieSign + code + 2 mô hình MediaPipe), `multivsl_landmarks.ipynb`, `kaggle_train.py`.

## Phần A – Colab: trích khung xương Multi-VSL (~8 giờ, có thể 2–3 phiên)

1. Vào <https://drive.google.com>, tạo thư mục **`SignBridge`** trong *Drive của tôi*, kéo thả `signbridge-vsl.zip` vào đó.
2. Mở thư mục video Multi-VSL: <https://drive.google.com/drive/folders/1yUU1m2hy_CjaXDDoR_6i9Y3T1XL2pD4C>
   → nút ⋮ cạnh tên thư mục → **Sắp xếp → Thêm lối tắt** → chọn *Drive của tôi* → **Thêm**.
3. Vào <https://colab.research.google.com> → **Tệp → Tải sổ tay lên** → chọn `multivsl_landmarks.ipynb`.
4. **Thời gian chạy → Chạy tất cả** → cho phép truy cập Google Drive khi được hỏi.
5. Để tab mở. Khi phiên bị ngắt (Colab miễn phí ~ vài giờ/phiên): mở lại sổ tay, **Chạy tất cả** lần nữa – video đã xử
   lý được bỏ qua. Lặp đến khi ô cuối in `Xong: .../mvsl_lm.zip`.
6. Tải `Drive/SignBridge/mvsl_lm.zip` về, giải nén vào `D:\Projects\NT118\datasets\mvsl_lm\`, rồi chuyển cho thành viên phụ trách mô hình.

## Phần B – Xử lý trên máy phát triển (vài phút)

Gán tên từ cho các lớp Multi-VSL (`map_multivsl.py`), đóng gói `mvsl_lm.zip` có file nhãn đã gán cho Kaggle.

## Phần C – Kaggle: train GPU (~3–5 giờ, chạy nền, không cần để mở tab)

1. Đăng ký/đăng nhập <https://www.kaggle.com>, **xác minh số điện thoại** (Settings → Phone verification, bắt buộc để dùng GPU).
2. **Datasets → New Dataset** → upload `signbridge-vsl.zip`, đặt tên `signbridge-vsl`, để **Private** → Create.
   Làm tương tự với `mvsl_lm.zip` (tên `signbridge-mvsl`).
3. **Code → New Notebook** → **Add Input** → thêm cả 2 dataset trên.
4. Cột phải: **Accelerator = GPU T4 x2** (hoặc P100), **Internet = Off**.
5. Xóa ô mẫu, dán toàn bộ nội dung `kaggle_train.py` vào 1 ô → **Save Version → Save & Run All (Commit)**.
   Kaggle tự chạy nền tối đa 12 giờ, có thể tắt máy.
6. Khi version chạy xong: tab **Output** → tải `signbridge_weights.zip` về, giải nén vào
   `D:\Projects\NT118\NT118_SignBrideLocal\SignBridge\ml\vsl\out\`, rồi chuyển cho thành viên phụ trách mô hình.

## Phần D – Xử lý trên máy phát triển

Ghép các mô hình, xuất TFLite bằng đúng phiên bản TF đã kiểm với Android, chạy test trên emulator, cập nhật số liệu, push.

> Giấy phép: Multi-VSL không ghi giấy phép (repo Etdihatthoc/Multi-VSL_WACV_2025). SignBridge **không phát hành thương mại**
> (đồ án/nghiên cứu, phi lợi nhuận) nên dùng cho mục đích này, kèm trích dẫn bài báo WACV 2025 trong README và báo cáo.
> Nếu sau này đổi sang thương mại: xin phép nhóm tác giả hoặc train lại không có Multi-VSL.
