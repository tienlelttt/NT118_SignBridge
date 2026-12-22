# Huấn luyện lại mô hình từ VSL với VSL400 trên Kaggle (miễn phí)

Mục tiêu: thêm người ký VSL400 vào tập **huấn luyện** để mô hình nhận đúng hơn với người lạ. Tập **test** giữ nguyên là
12 người ký lạ của VieSign, nên kết quả so trực tiếp được với bản hiện tại (447 từ top-1 **58,2%**, 195 từ cốt lõi top-1 **62,2%**).

Mất khoảng: 15 phút thao tác + notebook A ~5–11 giờ CPU + notebook B ~6–10 giờ GPU (máy tự chạy, có thể tắt trình duyệt).

## 0. Trước khi bắt đầu

- **Giấy phép.** Bản Zenodo của VSL400 ghi CC BY 4.0 nhưng video phải ký *Data Usage Agreement*
  (https://zenodo.org/records/21366957). Bản sao trên Kaggle (`nguyenanfms/vsl-vietnamese-sign-language-v2`) không rõ đã kèm
  điều khoản đó chưa. Bạn tự đọc điều khoản và tự bấm đồng ý; đồ án phi thương mại, phải ghi công nguồn dữ liệu.
- **Tài khoản Kaggle** đã xác minh số điện thoại (cần để bật Internet và dùng GPU miễn phí, ~30 giờ GPU/tuần).

## 1. Tải gói SignBridge lên Kaggle (1 lần)

File: `D:\Projects\NT118\datasets\upload_kaggle_vsl400\signbridge-vsl.zip` (62 MB: code huấn luyện, 2 mô hình MediaPipe của app,
toạ độ khung xương VieSign; **không có video**).

Kaggle → **Datasets → New Dataset** → kéo thả file zip → tên `signbridge-vsl` → **Private** → Create.

## 2. Notebook A – trích landmark VSL400 (CPU)

1. Kaggle → **Code → New Notebook**.
2. **Add Input**: dataset VSL400 (`nguyenanfms/vsl-vietnamese-sign-language-v2`) và dataset `signbridge-vsl` vừa tạo.
3. **Settings**: Accelerator = *None*, **Internet = On** (để cài mediapipe).
4. Dán toàn bộ `SignBridge/ml/vsl/kaggle/vsl400_extract.py` vào một ô.
5. **Chạy thử (vài phút):** giữ `DRY_RUN = True` → *Run All*. Đọc các dòng in ra:
   - `Trường nhãn từ = 'gloss', trường người ký = '...'`: nếu sai, điền tay `GLOSS_KEY` / `SIGNER_KEY` ở đầu ô theo
     "Bản ghi mẫu" in ngay phía trên.
   - `Video khớp chú thích: N`: phải vào khoảng hai chục nghìn (chỉ góc trước, đã bỏ `online_sourced`).
   - `Trùng từ VieSign: … trong 447 từ kiểm định: … trong 195 từ cốt lõi: …`: số từ VSL400 giúp được trực tiếp.
     Nếu quá ít (vài chục), VSL400 khó cải thiện nhiều – cứ chạy B để có số liệu thật.
6. **Chạy thật:** sửa `DRY_RUN = False` → **Save Version → Save & Run All (Commit)**. Có thể đóng trình duyệt.
7. Nếu log báo *"Sắp hết giờ phiên"*: mở notebook → **Add Input → Your Work → output của chính notebook này** → Save Version
   lần nữa. Video đã trích được chép sang, chỉ làm phần còn lại.

Kết quả (tab Output): thư mục `v400_lm/` gồm `v400_<id>.npy`, `contrib.csv` (mọi từ), `contrib_known.csv`
(chỉ từ VieSign đã có – mặc định dùng cái này để danh sách nhãn của app không đổi).

## 3. Notebook B – huấn luyện (GPU)

1. **New Notebook** → **Add Input**: dataset `signbridge-vsl` + **output của notebook A** (Your Work).
2. **Settings**: Accelerator = **GPU T4 x2** (hoặc P100), Internet = Off.
3. Dán `SignBridge/ml/vsl/kaggle/vsl400_train.py` vào một ô → **Save Version → Save & Run All**.

Notebook tự làm:
1. Bench **không** VSL400 và bench **có** VSL400, cùng seed, cùng cách chia người ký → in bảng so sánh.
   (Bản có VSL400 được gấp đôi số bước cập nhật vì dữ liệu lớn hơn nhiều.)
2. Chỉ khi VSL400 tăng ≥ 1 điểm top-1 trên test người ký lạ (`MIN_GAIN`), hoặc top-1 không giảm và top-3 tăng ≥ 2 điểm (`MIN_GAIN_TOP3`, vì app cho chọn từ gợi ý), mới train bản phát hành 3 seed
   (`final_v400_s0..2`). Không đạt thì dừng và ghi rõ trong log – giữ mô hình hiện tại.
3. Nén kết quả vào `signbridge_v400.zip` (trọng số, báo cáo, `v400_summary.json`).

Muốn thử thêm cả từ mới của VSL400 (app sẽ có thêm nhãn "chưa kiểm định"): đổi `EXTRA_CSV = "contrib.csv"` rồi chạy lại.

## 4. Đưa mô hình mới vào app (trên máy)

Chỉ làm khi `v400_summary.json` có `final_members`.

1. Tải `signbridge_v400.zip` (output notebook B) → giải nén vào `SignBridge/ml/vsl/out/`.
2. Tải thư mục `v400_lm` (output notebook A) → `D:\Projects\NT118\datasets\v400_lm\` (cần để dựng đúng danh sách lớp và
   quỹ đạo mẫu khi xuất).
3. Ghép 3 mô hình + xuất TFLite (cùng phiên bản TF đã kiểm với LiteRT Android). Lệnh này **ghi đè** `vsl_model.tflite`,
   `vsl_labels.txt`, `vsl_refs.bin` trong `app/src/main/assets` – muốn quay lại bản cũ:
   `git checkout -- SignBridge/app/src/main/assets/vsl_*`.
   ```powershell
   cd D:\Projects\NT118\NT118_SignBrideLocal\SignBridge\ml\vsl
   D:\Projects\NT118\.venv-ml\Scripts\python -I -X utf8 train.py --data D:\Projects\NT118\datasets\viesign_lm --meta D:\Projects\NT118\datasets\viesign10k\VieSign10K --mode final --eval-only --members final_v400_s0,final_v400_s1,final_v400_s2 --extra D:\Projects\NT118\datasets\v400_lm --extra-csv contrib_known.csv --tag final_v400
   ```
4. So `out/report_final_v400.json` (`test_metrics.top1`, `core_test.top1`) với 58,2% / 62,2%. Xem bảng `auto_accept`:
   nếu ngưỡng 0.7 cho tỉ lệ đúng khác nhiều so với 91%, chỉnh `AUTO_ACCEPT` trong `TranslateFragment.java`.
5. Kiểm tra app: `./gradlew testDebugUnitTest assembleDebug` rồi thử trên máy ảo/điện thoại.
6. Ghi công: thêm VSL400 (CC BY 4.0, DOI 10.5281/zenodo.17943574) vào `ml/README.md`, mục "Thông tin" trong Cài đặt và
   `assets/privacy_vi.txt`; cập nhật số liệu thật trong `docs/KE_HOACH_PHAT_TRIEN.md`.

## Đã kiểm tra trên máy (20/12/2026)

- `vsl400_extract.py --selftest` đạt; chạy thật trên dữ liệu giả lập cấu trúc VSL400: tự dò đúng trường, bỏ góc trái và
  `online_sourced`, "Tàu hoả" (dấu kiểu cũ) khớp nhãn `tàu_hỏa`, landmark trùng khít bản VieSign trích từ cùng video.
- `vsl400_train.py` chạy trọn với 1 epoch (cả nhánh bench lẫn nhánh bản phát hành), tạo đủ báo cáo và file zip.
- **Chưa** chạy trên dữ liệu VSL400 thật: tên trường JSON thật có thể khác – lần chạy `DRY_RUN` ở bước 2.5 sẽ cho biết.
