> **TÀI LIỆU LỊCH SỬ.** Khôi phục từ NT118_SignBrideLocal tại df2be31. Nội dung mô tả phiên làm việc cũ; môi trường, phân công và chỉ dẫn Git trong bản này không thay thế PHAN_CONG.md và QUY_TRINH_GIT.md hiện tại.

# Tiến độ làm qua đêm (18/11/2026), nhánh `feature/vsl-production`

File này là "bộ nhớ" để phiên làm việc tự tiếp tục khi bị gián đoạn. Cập nhật sau mỗi bước.

## Yêu cầu của chủ dự án (đã chốt)
- Production thật: AI VSL thật, phiên dịch 2 chiều (ký hiệu → chữ + giọng nói, giọng nói/chữ → chữ + ký hiệu), nghiệp vụ mục 6 trong `KE_HOACH_PHAT_TRIEN.md`, UI theo style chung (Material 3, màu `sb_*`, card bo 20dp).
- Phiên dịch + câu nhanh + thẻ khẩn cấp: **không cần đăng nhập**. Lưu lịch sử hội thoại và tiến độ học (streak, ôn tập, điểm luyện, quiz): **cần đăng nhập** (Firebase Auth + Firestore).
- Backend Firebase: viết sẵn + test bằng Emulator Suite (project `demo-signbridge`), KHÔNG deploy (chưa có tài khoản/Blaze).
- Không có điện thoại thật: test UI trên emulator AVD `Medium_Phone_API_37.0`, test mô hình bằng TFLite trên PC.
- Git: commit lên `feature/vsl-production`, push origin, không merge.

## Môi trường
- Gradle: `JAVA_HOME=C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot`, `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:/gtmp`, chạy ngoài sandbox.
- Python ML: `D:\Projects\NT118\.venv-ml\Scripts\python -I -X utf8` (TF 2.21, MediaPipe 1.2.3).
- Dữ liệu: `D:\Projects\NT118\datasets\viesign10k\VieSign10K\` (đã giải nén, md5 khớp), landmark -> `D:\Projects\NT118\datasets\viesign_lm` (stride 2 = 15 fps, log `C:/gtmp/extract.log`, chạy lại tự bỏ file đã có).
- Không dùng taskkill toàn bộ python (bị chặn): dừng bằng TaskStop theo task id.

## Các bước
- [x] 1. Trích landmark 7.664 video
- [x] 2. Train `bench` -> `fewshot` -> `final --epochs <best>`; xuất `vsl_model.tflite`, `vsl_labels.txt`, `vsl_refs.bin`, fixture test; chỉnh ngưỡng AUTO_ACCEPT (TranslateFragment) + CUSTOM_MIN (VslClassifier) theo báo cáo
- [x] 3. Chiều 1: HandTracker 2 tay + Pose, VslSegmenter, SignSession, top-3 chip
- [x] 4. Chiều 2 + Từ điển/Luyện tập/Quiz theo VSL, DB v2 + đồng bộ từ điển theo version
- [x] 5. Đăng nhập + UserRepository Firestore; chặn lưu lịch sử/tiến độ khi chưa đăng nhập; xóa tài khoản
- [x] 6. Học: mục tiêu ngày, streak + thẻ đóng băng, nhắc học, Leitner, huy hiệu, lịch nhiệt
- [x] 7. Giao tiếp: gõ chữ 2 nửa, SOS, shortcut, chia sẻ, rung, lưu nháp, dạy ký hiệu, phụ đề liên tục
- [x] 8. Bảo mật: đồng ý AI, khóa sinh trắc, validate form, sửa P0
- [x] 9. Backend `firebase/` + test emulator
- [x] 10. Release: R8/AAB/targetSdk 36/CI đã cấu hình; còn chạy `bundleRelease` + lint
- [x] 11. Test emulator end-to-end (app + Firebase emulator), cập nhật README/KE_HOACH, commit + push

## Nhật ký
- 00:15 tạo nhánh, viết `ml/vsl/*`, `VslLandmarks`, `VslSegmenter`, `VslClassifier`.
- 00:30 backend xong: 3 unit + 2 emulator test đạt.
- 00:50 Android viết lại xong, `testDebugUnitTest` 23/23, commit `ae49ad9`.
- 00:55 trích landmark chạy lại với stride 2, 12 tiến trình. Thêm CI, firebase/README, ml/README, VslPreprocessParityTest (chờ fixture).
- 01:30 Trích landmark XONG 7.664/7.664, 0 lỗi. Test thiết bị (emulator API 37): VslModelDeviceTest 2/2 (Java+LiteRT khớp TFLite Python 20/20, ~40 ms), TwoWayFlowTest 4/4. Firebase emulator (auth/firestore) + AVD đang chạy. Sửa ảnh thu nhỏ (phóng vào bàn tay) + phóng tay 1.7x trong hình động, a11y icon.
- 01:31 ĐANG TRAIN nền: `bash /c/gtmp/scripts/run_train.sh` (bench 160 epoch -> fewshot -> final). Log: C:/gtmp/train_bench.log, train_fewshot.log, train_final.log ("DONE" ở cuối = xong). Asset hiện tại trong app là mô hình THỬ 1 epoch.

## VIỆC TIẾP THEO (khi tự thức dậy)
1. Nếu train_final.log có DONE: đọc ml/vsl/out/report_*.json; chỉnh AUTO_ACCEPT (TranslateFragment) theo `auto_accept_val` trong report_bench (chọn ngưỡng có đúng_khi_tự_nhận >= 0.9), CUSTOM_MIN (VslClassifier) theo report_fewshot.
2. `./gradlew testDebugUnitTest lintDebug assembleDebug bundleRelease assembleDebugAndroidTest`; cài lên emulator-5554, chạy `am instrument` (VslModelDeviceTest + TwoWayFlowTest).
3. Ghi số liệu thật vào docs/KE_HOACH_PHAT_TRIEN.md (mục mới "10. Kết quả triển khai"), README.
4. Commit + push nhánh feature/vsl-production. Xóa cron, báo cáo người dùng.
- 02:20 bench xong (best epoch 145, test top-1 42,4% / top-3 54,3%), fewshot xong (5-shot 86,8%). AUTO_ACCEPT=0.7, COS_AUTO=0.65 (chọn trên val). Số liệu ghi vào KE_HOACH mục 10.
- 02:35 Sửa 2 lỗi chỉ lộ trên thiết bị: Crashlytics làm hỏng init Firebase khi chưa có google-services.json (giờ chỉ thêm khi có), debug chặn HTTP tới emulator (thêm network_security_config chỉ cho debug). AccountDataFlowTest đạt trên Firebase emulator. lintDebug 0 lỗi, bundleRelease (R8) thành công 40 MB. local.properties bỏ, dùng ANDROID_HOME.
- 02:40 final XONG: người ký lạ top-1 56,6% / top-3 71,4% / tự nhận 21% đúng 96%; TFLite 300/300. Asset thật đã vào app (1.173 từ, 447 kiểm định). Unit 25/25, instrumented 7/7 (mô hình 20/20, 2 chiều 4/4, tài khoản 1/1). Sửa empty-state đè ô tìm kiếm. Số liệu vào KE_HOACH mục 10 + README.
- [x] TẤT CẢ BƯỚC XONG. Việc còn lại cần chủ dự án: xin VSL400, tạo Firebase + deploy (firebase/README.md), thử camera trên điện thoại ARM thật.

## Tối ưu mô hình (18/11 chiều) – yêu cầu: KHÔNG dùng gói trả phí
- Đã đo: TTA lật gương ±0,5 điểm (bỏ); giới hạn bộ 195 từ cốt lõi không tăng nhiều; ghép 3 mô hình (bench) +2,5 điểm top-1 (447 từ), +4,0 (cốt lõi).
- Đã làm: công cụ đóng góp dữ liệu trong app (Cài đặt), `import_contrib.py`, `train.py --extra/--members/--tag/--eval-only/--no-export`, `ensemble.py`, gói Kaggle (`ml/vsl/kaggle/`, gói ZIP tại `D:\Projects\NT118\datasets\upload_colab_kaggle\signbridge-vsl.zip`), xóa tài khoản phía app (gói Firebase Spark).
- 13:30 ĐANG CHẠY TÁCH RỜI: `/c/gtmp/scripts/run_final_ens.sh` (train final_s1, final_s2 rồi ghép final,final_s1,final_s2 -> xuất asset). Log `C:/gtmp/train_final_ens.log` có DONE = xong.
- VIỆC TIẾP: khi DONE → đọc out/report_final_ens.json → chỉnh AUTO_ACCEPT nếu cần → build, unit test, cài emulator, chạy instrumented test (cần khởi động AVD + Firebase emulator) → ghi số liệu KE_HOACH mục 11 → commit + push.
- 14:46 XONG: bản ghép 3 mô hình (447 từ 58,2%/72,8%; cốt lõi 62,2%/76,4%; tự nhận 0,7 cốt lõi đúng 100%) đã vào app. Unit 25/25, instrumented 7/7 (20/20, 6 ms). Số liệu ở KE_HOACH mục 11.

## Dữ liệu mới (19/11) – CHUYỂN SANG PHIÊN MỚI
- Multi-VSL: link công khai chỉ là "Videos_demo" 1.000 video (352 góc trước) → KHÔNG dùng (không đáng). Notebook Colab `ml/vsl/colab/` giữ lại nhưng không chạy.
- Drive của người dùng đã có `SignBridge/signbridge-vsl.zip.part01..07` (gói VieSign + code cũ, md5 ghép 3e36bcfce6c17a890f29b6a1e8593344).
- ASL pretrain (Google asl-signs, CC BY 4.0): code xong + selftest: `asl_convert.py`, `pretrain_asl.py`, `train.py --init`, `kaggle/kaggle_asl.py`. Người dùng cần bấm "Late Submission → I Understand and Accept" ở kaggle.com/competitions/asl-signs/rules (chưa xác nhận đã bấm).
- **ƯU TIÊN MỚI: VSL400 trên Kaggle** (cùng ngôn ngữ, nhãn là từ tiếng Việt):
  - https://www.kaggle.com/datasets/nguyenanfms/vsl-vietnamese-sign-language-v2 (CC BY 4.0, 472 gloss; `raw/raw/VSL400/Part_1..7/split_k/front_view/*.mp4` + `front_view.json` nhãn/người ký; KHÔNG dùng keypoint có sẵn vì crop 224 + Holistic + nội suy; KHÔNG dùng online_sourced vì có thể trùng nguồn với VieSign)
  - https://www.kaggle.com/datasets/bowboochua9/vsl400 (bản sao cùng VSL400, license ghi Unknown)
- VIỆC TIẾP: notebook Kaggle (CPU 4 nhân) trích landmark ~24,7k video front_view bằng extract_landmarks.py (VSL_MODELS, stride 2), đọc front_view.json → csv (ID_video, Meaning=gloss chuẩn hoá "_" , Signer) → train.py --extra; giữ nguyên test VieSign (người ký lạ) để so sánh; train trên Kaggle GPU; tải trọng số → ghép, xuất TFLite trên máy, test emulator (Java+LiteRT 20/20), cập nhật KE_HOACH mục 12, push.
