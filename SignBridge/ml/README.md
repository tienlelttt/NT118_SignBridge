# Mô hình nhận dạng Ngôn ngữ Ký hiệu Việt Nam (VSL)

Pipeline: video → **MediaPipe** (Hand Landmarker 2 tay + Pose Landmarker lite, đúng 2 file `.task` trong
`app/src/main/assets`) → chuỗi 53 điểm khớp/khung → **Conv1D + Transformer** (TensorFlow) → **TFLite** chạy trên điện thoại.

| File | Việc |
|---|---|
| `vsl/extract_landmarks.py` | Video → `.npy` (T × 53 × 3). Gán tay trái/phải theo cổ tay Pose; x nhân W/H để giữ tỉ lệ khung |
| `vsl/vsl_common.py` | Cắt khung trống, lấy mẫu lại 64 khung, tăng cường dữ liệu, lớp `Preprocess` (chuẩn hoá trong đồ thị), kiến trúc mô hình |
| `vsl/train.py` | Huấn luyện, đánh giá theo giao thức **signer-independent**, few-shot, xuất `vsl_model.tflite` + `vsl_labels.txt` + `vsl_refs.bin` |

Java phía app làm **y hệt** các bước không nằm trong đồ thị (`VslLandmarks`: dựng hàng, gán tay, cắt, lấy mẫu lại),
được kiểm bằng `VslPreprocessParityTest` với dữ liệu mẫu do `train.py` xuất ra.

## Dữ liệu

**VieSign-10K** (Zenodo 10.5281/zenodo.23610105, giấy phép **CC BY 4.0**): 7.664 video có nhãn, 1.182 lớp, 57 người ký;
benchmark **VieSign-SI447** chia theo người ký (train 25 / val 13 / test 12 người). Video gốc lấy từ YouTube và Từ điển
QIPEDC: app **chỉ chứa trọng số mô hình và toạ độ khung xương**, không phân phối lại video.

Trích dẫn bắt buộc (CC BY): *Cap Pham Dinh Thang. VieSign-10K: A Vietnamese Isolated Sign Language Dataset with Original
and Signer-Independent Benchmark Splits. Zenodo, 2026.*

**VSL400** (Zenodo 10.5281/zenodo.17943574, giấy phép **CC BY 4.0**; dùng bản sao Kaggle
`nguyenanfms/vsl-vietnamese-sign-language-v2`): lấy 2.348 video của 170 từ trùng VieSign (7 người ký), trích landmark
bằng `kaggle/vsl400_extract.py` rồi thêm vào tập huấn luyện (`--extra`). Test người ký lạ VieSign giữ nguyên.

## Chạy lại

```bash
python -m venv .venv-ml && .venv-ml/Scripts/pip install "tensorflow==2.21.*" mediapipe opencv-python-headless numpy scikit-learn
# 1. Trích landmark (~1,5 video/giây trên CPU 8 nhân, tự bỏ qua video đã xử lý nên chạy lại được)
python -I -X utf8 vsl/extract_landmarks.py <VieSign10K/video_raw> <lm_dir> --ids <VieSign10K/ISLR_447_all_rows.csv>
# 2. Đánh giá chuẩn (chọn epoch theo val, báo cáo test người ký lạ)
python -I -X utf8 vsl/train.py --data <lm_dir> --meta <VieSign10K> --mode bench
# 3. Đo "dạy ký hiệu mới" bằng embedding (lớp chưa từng học)
python -I -X utf8 vsl/train.py --data <lm_dir> --meta <VieSign10K> --mode fewshot
# 4. Mô hình phát hành: train trên người ký nhóm train+val, kiểm tra trên test, xuất asset cho app
python -I -X utf8 vsl/train.py --data <lm_dir> --meta <VieSign10K> --mode final --epochs <epoch tốt nhất của bench>
```

Kết quả từng lần chạy nằm ở `vsl/out/report_*.json` (không commit) và được tóm tắt trong `docs/KE_HOACH_PHAT_TRIEN.md`.

## Mở rộng từ vựng

- **VSL400** (Zenodo 10.5281/zenodo.17943574, CC BY 4.0 + thỏa thuận sử dụng dữ liệu, 400 từ, 28 người ký, 74k clip):
  trích landmark góc trước và huấn luyện lại trên Kaggle bằng `vsl/kaggle/vsl400_extract.py` + `vsl/kaggle/vsl400_train.py`,
  hướng dẫn từng bước ở `docs/HUONG_DAN_VSL400_KAGGLE.md`.
- Người dùng tự dạy ký hiệu trong app (few-shot bằng embedding 256 chiều), không cần huấn luyện lại.
- Ký hiệu nhóm tự ghi (vd. SOS) thành ký hiệu có sẵn cho mọi máy: ghi 5 mẫu bằng màn Dạy ký hiệu, gửi file đóng góp rồi chạy
  `vsl/add_builtin.py SOS <file.json.gz>` (ghi vào `assets/builtin_signs.tsv`; đổi mô hình thì chạy lại).
- **Không dùng** các bộ không rõ giấy phép (SSTCN skeleton, Multi-VSL skeleton trên Hugging Face) cho bản phát hành.

## Tối ưu tới chuẩn dùng thực tế (chỉ dùng tài nguyên miễn phí)

**Chỉ tiêu production** đo trên **bộ 195 từ giao tiếp cốt lõi** (`vsl/core_vocab.txt`, chọn trong 447 từ đã kiểm định),
người ký lạ: top-1 ≥ 90%, tự nhận đúng ≥ 97%. `train.py` tự báo cáo `core_test` (và `auto_accept`) cho bộ này.

### 1. Thêm dữ liệu (đòn bẩy lớn nhất)
- **Dữ liệu đóng góp từ app:** Cài đặt → *Đóng góp mẫu ký hiệu* (có hộp thoại đồng ý). App lưu toạ độ khung xương
  khi luyện tập (nhãn = từ đang luyện, chỉ khi mô hình xếp từ đó trong top-3) và khi dạy ký hiệu mới. Gửi file
  `signbridge_<mã>_*.json.gz` qua *Gửi dữ liệu đã đóng góp*.
  ```bash
  python -I -X utf8 vsl/import_contrib.py <thư_mục_các_file.json.gz> <contrib_dir>
  python -I -X utf8 vsl/train.py ... --extra <contrib_dir>      # người đóng góp = người ký mới, chỉ dùng để train
  ```
  Từ mới (vd. "xin chào" được nhiều người dạy) tự trở thành lớp của mô hình ở lần train sau.
- **VSL400** (Zenodo, CC BY 4.0, cần xin quyền): trích landmark thư mục `front_view` bằng `extract_landmarks.py`.

### 2. Train nhiều hơn trên GPU miễn phí (Kaggle, ~30 giờ GPU/tuần, không cần thẻ)
```bash
python -I -X utf8 vsl/kaggle/make_bundle.py <lm_dir> <VieSign10K_dir> signbridge-vsl.zip [--extra <contrib_dir>]
```
Upload zip làm *Kaggle Dataset (Private)* → notebook mới, Accelerator GPU → dán `vsl/kaggle/kaggle_train.py` → Run All
(3 seed × 300 epoch, chọn epoch theo val, rồi train bản phát hành). Tải `signbridge_weights.zip` về `vsl/out/`, ghép và
xuất TFLite **trên máy** (đúng phiên bản TF đã kiểm với LiteRT Android):
```bash
python -I -X utf8 vsl/ensemble.py bench_s0 bench_s1 bench_s2          # xem ghép giúp được bao nhiêu
python -I -X utf8 vsl/train.py ... --mode final --eval-only --members final_s0,final_s1,final_s2 --tag final_ens
```

### 3. Đã thử, không dùng
- **TTA lật gương** khi suy luận: ±0,5 điểm (train đã tăng cường bằng lật gương) → bỏ để không tốn gấp đôi thời gian.
- **Giới hạn nhận dạng trong bộ cốt lõi:** top-1 57,5% so với 56,6% trên 447 từ → lỗi chủ yếu nằm giữa các từ cốt lõi với nhau.
