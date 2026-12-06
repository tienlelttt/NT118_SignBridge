> **TÀI LIỆU LỊCH SỬ.** Khôi phục từ NT118_SignBrideLocal tại df2be31. Nội dung mô tả phiên làm việc cũ; môi trường, phân công và chỉ dẫn Git trong bản này không thay thế PHAN_CONG.md và QUY_TRINH_GIT.md hiện tại.

# Bàn giao cho phiên làm việc mới (19/11/2026)

**Mục tiêu:** tăng độ chính xác nhận dạng VSL của SignBridge bằng dữ liệu **VSL400** (cùng ngôn ngữ, nhãn là từ tiếng Việt),
chạy trên **Kaggle miễn phí**, rồi đưa mô hình mới vào app.

## Đọc trước
- `docs/TIEN_DO_QUA_DEM.md` (mục "Dữ liệu mới (19/11)"), `SignBridge/ml/README.md`, `docs/KE_HOACH_PHAT_TRIEN.md` mục 10–11.
- Nhánh git: `feature/vsl-production`.

## Ràng buộc của người dùng
- Phi thương mại, **chỉ dùng gói miễn phí**, ưu tiên Kaggle/Colab. Hạn nộp đồ án **11/12/2026**.
- Được dùng Chrome của người dùng (Chrome, đã đăng nhập Google + Kaggle). Người dùng tự bấm chấp nhận điều khoản/cấp quyền.
- `file_upload` của Chrome tối đa 10 MB/lần: file lớn phải tách phần (mẫu ghép phần: `ml/vsl/kaggle/kaggle_asl.py`).
  Drive cần chặn hộp thoại chọn file bằng JS (ghi đè `HTMLInputElement.prototype.click` cho input file) rồi upload vào input đó.

## Môi trường máy
- Python: `D:\Projects\NT118\.venv-ml\Scripts\python -I -X utf8` (TF 2.21, mediapipe 1.2.3, pandas, pyarrow, gdown).
- Gradle: `JAVA_HOME=C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot`, `ANDROID_HOME=C:/Users/Tien Le/AppData/Local/Android/Sdk`,
  `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:/gtmp`, chạy ngoài sandbox. Không `taskkill` toàn bộ python.

## Hiện trạng mô hình
Ghép 3 seed (`ml/vsl/out/final*.weights.h5`), test người ký lạ VieSign: 447 từ top-1 58,2% / top-3 72,8%;
195 từ cốt lõi top-1 62,2% / top-3 76,4%. Asset app: `vsl_model.tflite` (6,6 MB), `vsl_labels.txt`, `vsl_refs.bin`.

## Việc còn lại
1. **Nguồn:** https://www.kaggle.com/datasets/nguyenanfms/vsl-vietnamese-sign-language-v2 (CC BY 4.0).
   Dùng `raw/raw/VSL400/Part_1..7/split_k/front_view/*.mp4` + `front_view.json` (xem cấu trúc: gloss, người ký).
   KHÔNG dùng keypoint có sẵn (crop 224, Holistic, nội suy) và KHÔNG dùng `online_sourced` (có thể trùng nguồn với VieSign → rò rỉ test).
   Bản sao khác: https://www.kaggle.com/datasets/bowboochua9/vsl400.
2. **Dataset Kaggle riêng tư** chứa code (`ml/vsl/*.py`, `core_vocab.txt`) + 2 file `.task` (app assets) + gói landmark VieSign
   (`D:\Projects\NT118\datasets\upload_colab_kaggle\parts\*.part01..07`, md5 sau ghép `3e36bcfce6c17a890f29b6a1e8593344`,
   hoặc dựng lại bằng `ml/vsl/kaggle/make_bundle.py`).
3. **Notebook Kaggle A (CPU)**: trích landmark ~24,7k video front_view bằng `extract_landmarks.process` (`VSL_MODELS` trỏ tới
   thư mục .task, stride 2) → `.npy` + `contrib.csv` (ID_video, Meaning = gloss chữ thường nối "_" như nhãn VieSign,
   Signer = `v400_<id>`, source). Giới hạn 12 giờ/lần: lưu output làm dataset để chạy nối. Thống kê số từ khớp 447 / 195 cốt lõi.
4. **Notebook Kaggle B (GPU)**: `train.py --extra <vsl400_lm>` (người ký VSL400 chỉ vào TRAIN; test vẫn là 12 người ký lạ VieSign).
   Chạy `bench` cùng seed để so baseline 42,4%, rồi `final` 3 seed với `--no-export`. Tùy chọn `--init` từ ASL
   (`kaggle/kaggle_asl.py`, cần người dùng chấp nhận luật cuộc thi asl-signs). Tính epoch theo số mẫu để vừa 12 giờ.
5. **Trên máy:** tải trọng số về `ml/vsl/out`, ghép + xuất TFLite:
   `train.py ... --mode final --eval-only --members <tags> --extra <vsl400_lm> --tag final_v400`. Chỉnh `TranslateFragment.AUTO_ACCEPT`
   nếu bảng `auto_accept` thay đổi.
6. **Test:** `./gradlew testDebugUnitTest assembleDebug assembleDebugAndroidTest`; AVD `Medium_Phone_API_37.0` headless + Firebase emulator
   (`firebase/functions/node_modules/.bin/firebase emulators:start --project demo-signbridge --only auth,firestore`);
   `adb shell am instrument -w -r com.signbridge.test/androidx.test.runner.AndroidJUnitRunner` → kỳ vọng 7/7 (mô hình 20/20).
7. Cập nhật `docs/KE_HOACH_PHAT_TRIEN.md` mục 12 (số liệu thật, ghi công VSL400 CC BY 4.0), README, `assets/privacy_vi.txt` mục 7; commit + push.

**Xong khi:** mô hình mới có số liệu test người ký lạ so rõ với 58,2% / 62,2%, đã vào app, test thiết bị đạt, đã push.

## Chia việc 2 người và repo nộp (cập nhật 19/11)
- **Phân công:** xem `docs/PHAN_CONG.md` (Thùy Trang: phiên dịch 2 chiều trên thiết bị + câu nhanh/khẩn cấp;
  Tiền Lê: huấn luyện mô hình + học + tài khoản/backend + nhật ký). Mỗi người 4 nhánh `trang/*`, `tien/*` tách từ `main`.
  Việc VSL400 ở trên thuộc nhánh `tien/vsl400-model`.
- **Repo dev (riêng nhóm):** https://github.com/tienlelttt/NT118_SignBrideLocal. `main` có 5 commit của thuytranghihi (16–17/11),
  `feature/vsl-production` đi trước 13 commit (17–19/11) và cả 13 commit đó còn dòng `dòng ghi công bổ sung` cần bỏ
  trước khi gộp vào `main` (sửa nội dung message, giữ nguyên ngày và tác giả; hỏi người dùng trước khi force-push).
- **Repo nộp thầy:** https://github.com/tienlelttt/NT118_SignBridge.git (đang trống). Đẩy lịch sử thật của `main` từ repo dev
  sang (remote `submit`), không tạo lịch sử giả. Luôn hỏi người dùng trước khi push lên repo này.
- **Luật commit của người dùng (bắt buộc):** KHÔNG thêm `dòng ghi công bổ sung` hay "dòng ghi công công cụ" vào
  commit/PR. Tác giả là người thật sự commit. Không lùi ngày commit (người dùng muốn lịch sử bắt đầu 05/10 nhưng code thật
  bắt đầu 16/11: đã từ chối làm giả ngày; giai đoạn trước 16/11 ghi trong báo cáo bằng tài liệu có ngày thật).

## Prompt dán vào phiên chat mới
```
Dự án SignBridge (NT118), repo D:\Projects\NT118\NT118_SignBrideLocal, nhánh feature/vsl-production.
Đọc trước: docs/BAN_GIAO_PHIEN_MOI.md, docs/PHAN_CONG.md, docs/KE_HOACH_COMMIT.md.
Luật bắt buộc:
- Commit/PR không có "dòng ghi công bổ sung" hay "dòng ghi công công cụ"; tác giả là người commit; không lùi ngày commit.
- KHÔNG chép lịch sử cũ của repo dev sang repo nộp https://github.com/tienlelttt/NT118_SignBridge.git; mã nền đầu tiên
  trên repo nộp do tôi quyết định sau. Hỏi tôi trước mọi lần push lên repo nộp.
- Mỗi nhánh chỉ sửa file trong danh sách "Được sửa" của KE_HOACH_COMMIT.md; file dùng chung đi qua tien/shared;
  chuỗi mới vào res/values/strings_<phân_hệ>.xml, không sửa strings.xml gốc.
- Chỉ dùng gói miễn phí (Kaggle/Colab), phi thương mại, hạn nộp 11/12/2026.
Làm từ từ từng nhánh, bắt đầu theo thứ tự gộp trong KE_HOACH_COMMIT.md. Việc đầu tiên: <ghi nhánh muốn làm>.
```
