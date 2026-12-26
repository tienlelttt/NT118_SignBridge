<p align="center">
  <img src="docs/hinh/readme/uit_logo.png" width="454" alt="Trường Đại học Công nghệ Thông tin - ĐHQG TP.HCM">
</p>

<div align="center">

# SignBridge

**Ứng dụng phiên dịch Ngôn ngữ Ký hiệu Việt Nam hai chiều trên Android**

<img src="https://img.shields.io/badge/NT118-SIGNBRIDGE-8B5A2B?style=for-the-badge" alt="NT118"> <img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android"> <img src="https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java"> <img src="https://img.shields.io/badge/Firebase-Spark-DD2C00?style=for-the-badge&logo=firebase&logoColor=white" alt="Firebase"><br>
<img src="https://img.shields.io/badge/MediaPipe-Hand%20%2B%20Pose-0097A7?style=for-the-badge&logo=google&logoColor=white" alt="MediaPipe"> <img src="https://img.shields.io/badge/LiteRT-on--device-FF6F00?style=for-the-badge&logo=tensorflow&logoColor=white" alt="LiteRT"> <img src="https://img.shields.io/badge/Gemini-t%C3%B9y%20ch%E1%BB%8Dn-8E75B2?style=for-the-badge&logo=googlegemini&logoColor=white" alt="Gemini">

</div>

**Đề tài:** Ứng dụng phiên dịch Ngôn ngữ Ký hiệu hai chiều thời gian thực<br>
**Môn học:** NT118 - Lập trình ứng dụng trên thiết bị di động, Trường Đại học Công nghệ Thông tin, ĐHQG TP.HCM<br>
**Nền tảng:** Android 7.0 trở lên (minSdk 24, targetSdk 36), Java 17, Firebase gói Spark<br>
**Tính chất:** Đồ án học tập, phi thương mại

---

## Mục lục

1. [Giới thiệu đồ án](#1-giới-thiệu-đồ-án)
2. [Ảnh giao diện](#2-ảnh-giao-diện)
3. [Chức năng chính](#3-chức-năng-chính)
4. [Kiến trúc hệ thống](#4-kiến-trúc-hệ-thống)
5. [Mô hình nhận dạng ký hiệu](#5-mô-hình-nhận-dạng-ký-hiệu)
6. [Công nghệ và công cụ sử dụng](#6-công-nghệ-và-công-cụ-sử-dụng)
7. [Cây thư mục](#7-cây-thư-mục)
8. [Yêu cầu môi trường](#8-yêu-cầu-môi-trường)
9. [Hướng dẫn cài đặt và chạy dự án](#9-hướng-dẫn-cài-đặt-và-chạy-dự-án)
10. [Kiểm thử](#10-kiểm-thử)
11. [Lỗi thường gặp](#11-lỗi-thường-gặp)
12. [Dữ liệu và ghi công](#12-dữ-liệu-và-ghi-công)
13. [Thành viên nhóm và phân công](#13-thành-viên-nhóm-và-phân-công)

---

## 1. Giới thiệu đồ án

Người khiếm thính dùng Ngôn ngữ Ký hiệu Việt Nam (VSL) thường khó trao đổi với người không biết ký hiệu, nhất là ở
bệnh viện, cửa hàng, trường học hoặc khi gặp sự cố. SignBridge đặt một chiếc điện thoại giữa hai người và phiên dịch
theo cả hai chiều. Phần nhận dạng ký hiệu chạy hoàn toàn trên máy, không cần Internet và không bắt buộc tài khoản.

| Chiều | Đầu vào | Xử lý | Đầu ra |
|---|---|---|---|
| Người khiếm thính sang người nghe | Ra dấu VSL trước camera hoặc gõ chữ | MediaPipe theo dõi hai bàn tay và thân trên, tách từng ký hiệu, mô hình chuỗi phân loại rồi ghép thành câu | Chữ cỡ lớn và giọng đọc tiếng Việt |
| Người nghe sang người khiếm thính | Nói tiếng Việt (một lần hoặc phụ đề liên tục) hoặc gõ chữ | Nhận dạng giọng nói, khớp cụm từ với từ vựng VSL, lược bỏ hư từ và đại từ xưng hô | Phụ đề có tô đậm phần đã có ký hiệu |

Mặc định là chế độ cầm tay: camera lớn ở trên, chữ ở dưới. Ở chế độ chia đôi màn hình, nửa trên xoay 180° để hai người ngồi đối diện dùng chung một điện thoại đặt trên bàn.

Một số điểm chính của đồ án:

- Mô hình nhận dạng 1.173 lớp ký hiệu, nặng 6,6 MB, suy luận trên máy bằng LiteRT.
- Người dùng tự dạy ứng dụng ký hiệu mới bằng 5 lần ra dấu, không cần huấn luyện lại.
- Phân hệ học có chấm điểm qua camera, quiz, ôn tập ngắt quãng và chuỗi ngày học.
- AI trực tuyến (Google Gemini) chỉ là tùy chọn, tắt mặc định và cần người dùng đồng ý.

## 2. Ảnh giao diện

| Câu nhanh | Từ điển và Học | Chi tiết ký hiệu |
|:---:|:---:|:---:|
| <img src="docs/hinh/readme/01_cau_nhanh.png" width="240" alt="Câu nhanh"> | <img src="docs/hinh/readme/02_tu_dien_hoc.png" width="240" alt="Từ điển và Học"> | <img src="docs/hinh/readme/03_chi_tiet_ky_hieu.png" width="240" alt="Chi tiết ký hiệu"> |
| Thẻ câu theo nhóm, chạm để phóng to và phát loa; nút SOS mở thẻ khẩn cấp | Chuỗi ngày học, điểm trong ngày, ôn tập, luyện camera, quiz, dạy ký hiệu mới | Hình động dựng từ khung xương người ký VSL, xem ở tốc độ 1x hoặc 0.5x |

| Nhật ký và Hồ sơ | Chế độ tối |
|:---:|:---:|
| <img src="docs/hinh/readme/04_nhat_ky.png" width="240" alt="Nhật ký và Hồ sơ"> | <img src="docs/hinh/readme/05_che_do_toi.png" width="240" alt="Chế độ tối"> |
| Tài khoản, thẻ y tế khẩn cấp, hội thoại đã lưu, cài đặt | Giao diện sáng hoặc tối theo hệ thống hay theo lựa chọn |

Ảnh chụp trên Android Emulator từ bản build hiện tại. Màn hình Phiên dịch bằng camera chỉ chạy trên điện thoại ARM
(xem [mục 11](#11-lỗi-thường-gặp)).

## 3. Chức năng chính

Ứng dụng gồm 4 tab:

| Tab | Chức năng | Cần đăng nhập |
|---|---|---|
| Phiên dịch | Nhận dạng ký hiệu qua camera: tự nhận từ khi mô hình đủ chắc chắn, đưa tối đa 3 gợi ý khi chưa chắc; đánh vần 29 chữ cái bằng camera; ghép câu và đọc to theo cài đặt; chuyển giọng nói hoặc chữ gõ thành phụ đề; gợi ý từ theo thói quen; lưu nháp khi ứng dụng bị tắt | Không (lưu vào Nhật ký thì cần) |
| Câu nhanh | Thẻ câu theo nhóm Khẩn cấp, Y tế, Đời sống, Mua sắm, Trường học; phóng to và phát loa; thêm, sửa, xóa, khôi phục thẻ mặc định; nút SOS | Không |
| Từ điển và Học | Từ điển VSL theo chủ đề, tìm kiếm không dấu, danh sách yêu thích; luyện tập chấm điểm bằng camera; quiz 10 câu; ôn tập ngắt quãng theo hộp Leitner; mục tiêu ngày, chuỗi ngày học, huy hiệu, nhắc học; dạy ký hiệu mới bằng 5 mẫu | Học được ngay; lưu tiến độ cần đăng nhập |
| Nhật ký và Hồ sơ | Đăng ký, đăng nhập, xóa tài khoản; thẻ y tế khẩn cấp (đồng bộ theo tài khoản, xem được khi mất mạng) với nút gọi 115, 114, 113 và nhắn tin người thân; xem, chia sẻ, tóm tắt hội thoại đã lưu; khóa Nhật ký bằng sinh trắc học; cài đặt | Lịch sử hội thoại và thông tin thẻ khẩn cấp cần đăng nhập; nút gọi thì không |

Khi không có mạng hoặc người dùng chưa đồng ý dùng AI, việc ghép câu và chọn ký hiệu chạy trên máy. Micro offline phụ thuộc dịch vụ nhận dạng và gói tiếng Việt của thiết bị. Tóm tắt hội thoại cần AI trực tuyến.

- **Đánh vần tên riêng hoặc từ mới.** Trong tab Phiên dịch, chọn **Đánh vần**, ra dấu từng chữ rồi hạ tay hoặc bấm **Chốt chữ**. Chọn chữ đúng nếu có gợi ý, dùng **Dấu** để thêm dấu thanh rồi bấm **Thêm từ**. Mẫu cá nhân từ lượt xác nhận được lưu trên máy và có thể xóa trong **Mẫu**.
- **Lưu hội thoại.** Ứng dụng giữ bản nháp khi **Chờ đồng bộ** và chỉ dọn các câu của lần lưu sau khi Firestore xác nhận. Khi **Lưu thất bại**, chạm trạng thái để mở lại bản nháp và thử lại. Mỗi tài khoản xử lý một lần lưu đang chờ hoặc thất bại tại một thời điểm.
- **Xóa tài khoản.** Xác thực lại bằng phương thức đăng nhập của tài khoản trước khi xóa. Nếu dừng giữa chừng, vào **Nhật ký → Tiếp tục xóa** rồi xác thực để tiếp tục phần còn lại. Máy chủ cần áp dụng bản `firebase/firestore.rules` kèm theo để khóa ghi trong khi xóa.

Xem [BRD/SRS](docs/BRD_SRS.md) và [sơ đồ luồng](docs/brd/03_so_do_use_case_hoat_dong_tuan_tu.md).

## 4. Kiến trúc hệ thống

<p align="center">
  <img src="docs/hinh/brd/01_kien_truc.png" width="900" alt="Sơ đồ kiến trúc tổng quan">
</p>

| Tầng | Thành phần | Vai trò |
|---|---|---|
| Thiết bị | CameraX, MediaPipe, LiteRT | Thu hình, trích điểm mốc tay và thân, phân loại ký hiệu ngay trên máy |
| Thiết bị | SQLite, SharedPreferences, bộ nhớ riêng ứng dụng | Từ điển, thẻ câu, bản trên máy của thẻ y tế, nháp, ký hiệu tự dạy, mẫu đánh vần và cài đặt |
| Đám mây | Firebase Authentication, Cloud Firestore | Tài khoản, lịch sử hội thoại, tiến độ học và thẻ y tế khẩn cấp, đồng bộ giữa các máy |
| Đám mây (tùy chọn) | Cloud Function `aiTask`, Google Gemini | Ghép câu tự nhiên, chọn ký hiệu sát nghĩa, tóm tắt hội thoại |

## 5. Mô hình nhận dạng ký hiệu

| Thành phần | Mô tả |
|---|---|
| Đầu vào | 64 khung hình, mỗi khung 53 điểm (21 điểm mỗi bàn tay, 11 điểm thân trên) với tọa độ (x, y, z), chuẩn hóa theo vai |
| Kiến trúc | Conv1D kết hợp Transformer, theo hướng lời giải hạng nhất cuộc thi Google Isolated Sign Language Recognition |
| Đầu ra | Xác suất 1.173 lớp và vector embedding 256 chiều dùng cho ký hiệu tự dạy |
| Kích thước | 6,6 MB (ghép 3 mô hình) |
| Ngưỡng tự nhận | Xác suất từ 0,70 trở lên và cách ứng viên thứ hai ít nhất 0,25, chỉ áp dụng cho lớp đã kiểm định |

Kết quả đánh giá trên người ký không có trong tập huấn luyện:

| Tập từ | Top-1 | Top-3 |
|---|---:|---:|
| 447 từ đã kiểm định | 65,5% | 82,9% |
| 195 từ giao tiếp cốt lõi | 65,9% | 85,6% |

Đo chéo trên 887 video của 12 người ký: học tiếp với nửa số người ký rồi chấm nửa còn lại, ghép 2 mô hình (cùng cách đo, bản trước đạt 61,2% / 77,9% và 61,7% / 81,4%). Bản trong ứng dụng ghép 3 mô hình và học tiếp với cả 12 người ký, nên không còn người ký lạ nào để chấm riêng nó. Script: `SignBridge/ml/vsl/kaggle/finetune.py`.

Với ký hiệu tự dạy, ứng dụng lưu embedding của 5 lần ra dấu và so khớp theo độ tương đồng, nên không cần huấn luyện lại.

Đánh vần dùng bộ phân loại riêng: ba mạng Conv1D nhỏ kết hợp so khớp DTW với mẫu 29 chữ cái, đóng gói trong `fingerspelling_model.bin`. Trên 146 đoạn chữ của 6 người ký bị giấu khỏi huấn luyện: Top-1 82%, Top-3 95% (đoạn đã cắt sẵn, chưa đo trên camera điện thoại). Cách huấn luyện: `tools/fingerspelling/SOURCE.txt`.

## 6. Công nghệ và công cụ sử dụng

### 6.1. Ứng dụng Android

| Hạng mục | Công nghệ |
|---|---|
| Ngôn ngữ và build | Java 17, Gradle 8.13, Android Gradle Plugin 8.13 |
| Giao diện | AndroidX AppCompat, Material Components 1.13, RecyclerView, ConstraintLayout, ViewBinding |
| Camera | CameraX 1.4 |
| Lưu trữ cục bộ | SQLite (`SQLiteOpenHelper`), SharedPreferences, AndroidX Preference |
| Tác vụ nền | WorkManager (nhắc học hằng ngày) |
| Bảo mật | AndroidX Biometric, Firebase App Check (Play Integrity) |
| Giọng nói | Android SpeechRecognizer, TextToSpeech |

### 6.2. Trí tuệ nhân tạo

| Hạng mục | Công nghệ |
|---|---|
| Theo dõi tay và thân | MediaPipe Tasks Vision 0.10 (Hand Landmarker, Pose Landmarker Lite) |
| Suy luận trên máy | LiteRT 1.4 (TensorFlow Lite) |
| Huấn luyện | Python, TensorFlow 2, pandas, pyarrow trên Kaggle và Google Colab gói miễn phí |
| Mô hình ngôn ngữ (tùy chọn) | Google Gemini `gemini-flash-lite-latest`, dự phòng `gemini-flash-latest` |

### 6.3. Backend

| Thành phần | Vai trò |
|---|---|
| Firebase Authentication | Đăng ký, đăng nhập bằng email và mật khẩu hoặc [Tài khoản Google](firebase/README.md#bật-đăng-nhập-bằng-google) |
| Cloud Firestore | Lưu lịch sử hội thoại, tiến độ học và thẻ y tế khẩn cấp, có bộ nhớ đệm offline; `firestore.rules` kiểm tra quyền, kiểu và kích thước dữ liệu |
| Cloud Functions (Node.js 22) | `aiTask`: proxy tới Gemini, dựng prompt phía máy chủ, kiểm tra App Check, giới hạn 60 lượt mỗi 10 phút |
| Firebase Emulator Suite | Chạy toàn bộ backend trên máy khi phát triển và kiểm thử |

### 6.4. Công cụ phát triển

| Công cụ | Mục đích |
|---|---|
| Android Studio | Phát triển, chạy và gỡ lỗi ứng dụng |
| GitHub Actions | Unit test, lint, build APK và kiểm thử backend ở mỗi lần push |
| Firebase CLI | Chạy Emulator, triển khai rules |
| Kaggle, Google Colab | Trích landmark và huấn luyện mô hình |

## 7. Cây thư mục

```text
NT118_SignBrideLocal/
├── SignBridge/                     # Dự án Android (Gradle)
│   ├── app/src/main/java/com/signbridge/
│   │   ├── ml/                     # HandTracker, VslSegmenter, VslClassifier, SignSession
│   │   ├── data/                   # DbHelper (SQLite), Learning, Account, UserRepository, SignMatcher
│   │   ├── ui/                     # translate, cards, learn, history, account
│   │   ├── speech/                 # Speaker (TTS), SpeechInput (STT)
│   │   ├── ai/                     # GeminiClient
│   │   └── widget/                 # HandOverlayView, SignAnimationView, HeatmapView
│   ├── app/src/main/assets/        # Mô hình TFLite, nhãn, quỹ đạo ký hiệu mẫu, mô hình MediaPipe
│   ├── app/src/test/               # Unit test chạy trên JVM
│   ├── app/src/androidTest/        # Kiểm thử trên thiết bị
│   └── ml/                         # Pipeline Python: trích landmark, huấn luyện, xuất TFLite
├── firebase/                       # firestore.rules, Cloud Functions, kiểm thử trên Emulator
├── docs/                           # Đặc tả yêu cầu, chính sách quyền riêng tư, hình minh họa
└── BaoCao/                         # Báo cáo đồ án
```

## 8. Yêu cầu môi trường

| Thành phần | Phiên bản |
|---|---|
| JDK | 17 hoặc 21 |
| Android Studio | Bản có Android Gradle Plugin 8.13 |
| Android SDK | Platform 36 |
| Thiết bị chạy | Android 7.0 trở lên; nhận dạng bằng camera hỗ trợ điện thoại ARM và máy ảo Android x86_64 có nguồn camera |
| Node.js | 22 (chỉ khi chạy backend) |
| Python | 3.10 trở lên (chỉ khi huấn luyện lại mô hình) |

## 9. Hướng dẫn cài đặt và chạy dự án

### 9.1. Clone repository

```powershell
git clone https://github.com/tienlelttt/NT118_SignBridge.git
cd NT118_SignBridge
```

### 9.2. Build và chạy ứng dụng

Mở thư mục `SignBridge/` bằng Android Studio, đợi Gradle sync xong rồi chạy cấu hình `app`. Hoặc build bằng dòng lệnh:

```powershell
cd SignBridge
.\gradlew assembleDebug
```

APK nằm tại `SignBridge/app/build/outputs/apk/debug/app-debug.apk`.

### 9.3. Chạy backend trên máy (tùy chọn)

Bản debug không có `google-services.json` sẽ tự kết nối Firebase Emulator tại `10.0.2.2`. Để dùng đăng nhập, Nhật ký và
đồng bộ tiến độ học khi phát triển:

```powershell
cd firebase/functions
npm ci
npx firebase emulators:start --project demo-signbridge
```

Không commit `google-services.json`
lên repository.

### 9.4. Bật AI trực tuyến (tùy chọn)

Trong ứng dụng, vào **Nhật ký và Hồ sơ → Cài đặt**, bật mục AI và xác nhận đồng ý. Cloud Functions chỉ chạy trên
Firebase Emulator hoặc gói Blaze, nên với gói Spark hãy thử chức năng này qua Emulator.

## 10. Kiểm thử

| Loại | Lệnh | Thư mục |
|---|---|---|
| Unit test Android | `.\gradlew testDebugUnitTest` | `SignBridge/` |
| Kiểm thử trên thiết bị | `.\gradlew connectedDebugAndroidTest` | `SignBridge/` |
| Unit test backend | `npm test` | `firebase/functions/` |
| Rules và Functions trên Emulator | `npm run test:emulator` | `firebase/functions/` |

GitHub Actions chạy unit test, lint, build APK debug và bundle
release cùng toàn bộ kiểm thử backend ở mỗi lần push.

## 11. Lỗi thường gặp

| Hiện tượng | Nguyên nhân | Cách xử lý |
|---|---|---|
| "Không tải được thư viện nhận dạng ký hiệu" | APK cũ hoặc thiếu thư viện MediaPipe cho ABI của thiết bị | Build lại và bấm Run trong Android Studio để tự chọn ABI. Máy ảo x86_64 dùng thư viện x86_64 trong APK mới |
| Gradle báo lỗi phiên bản Java | Android Studio dùng JDK quá mới (ví dụ JDK 25) | Đặt Gradle JDK hoặc `JAVA_HOME` về JDK 17 hay 21 |
| "Chưa thể đăng nhập" | Bản build không có cấu hình Firebase và Emulator chưa chạy | Chạy Firebase Emulator ([mục 9.3](#93-chạy-backend-trên-máy-tùy-chọn)) hoặc thêm `google-services.json` |
| "Chưa tải gói nhận dạng tiếng Việt offline" | Mất mạng và máy chưa có gói giọng nói tiếng Việt | Bật mạng hoặc tải gói tiếng Việt trong cài đặt giọng nói của Android |
| Firebase Emulator hoặc Gradle dừng với "Unable to establish loopback connection" | Tên tài khoản Windows có dấu cách nên thư mục TEMP bị rút gọn thành dạng `TENTK~1`, Java 21 không tạo được socket ở đó | Tạo thư mục có đường dẫn ngắn rồi đặt biến trong cùng cửa sổ PowerShell: `mkdir C:\gtmp -Force; $env:JAVA_TOOL_OPTIONS="-Djdk.net.unixdomain.tmpdir=C:/gtmp"` |
| AI không phản hồi | Chưa bật hoặc chưa đồng ý dùng AI; gói Spark không chạy Cloud Functions | Bật trong Cài đặt; khi phát triển dùng Firebase Emulator |

## 12. Dữ liệu và ghi công

SignBridge là đồ án phi thương mại, phục vụ học tập, nghiên cứu và hỗ trợ cộng đồng người khiếm thính.

| Nguồn | Mục đích sử dụng | Giấy phép |
|---|---|---|
| VieSign-10K, Cap Pham Dinh Thang, Zenodo 2026 (video gốc từ YouTube và Từ điển Ngôn ngữ Ký hiệu QIPEDC) | Huấn luyện, đánh giá mô hình và dựng hình động ký hiệu | CC BY 4.0 |
| Multi-VSL, Dinh et al., "Sign Language Recognition: A Large-Scale Multi-View Dataset and Comprehensive Evaluation", WACV 2025 | Học chuyển giao khi huấn luyện | Chỉ dùng phi thương mại |
| VSL400, Zenodo DOI 10.5281/zenodo.17943574 (bản sao Kaggle `nguyenanfms/vsl-vietnamese-sign-language-v2`) | Thêm 2.348 video của 170 từ trùng VieSign (7 người ký) vào tập huấn luyện | CC BY 4.0 |

Ứng dụng chỉ đóng gói trọng số mô hình và tọa độ khung xương, không chứa video hay hình ảnh người ký.

## 13. Thành viên nhóm và phân công

| STT | Họ và tên | GitHub | Vai trò |
|:---:|---|---|---|
| 1 | Thùy Trang | [thuytranghihi](https://github.com/thuytranghihi) | Phiên dịch hai chiều, Câu nhanh và Khẩn cấp, kiểm thử và bảo mật |
| 2 | Tiền Lê | [tienlelttt](https://github.com/tienlelttt) | Phân tích nghiệp vụ, huấn luyện mô hình, Học, Tài khoản và Backend, Nhật ký |

Nhóm chia việc theo phân hệ: mỗi người phụ trách trọn một phần của ứng dụng, từ giao diện tới xử lý, và tự kiểm thử
phần của mình. Hai người duyệt chéo mã nguồn của nhau trước khi gộp vào nhánh chính.

### Thùy Trang

| Hạng mục | Công việc |
|---|---|
| Phiên dịch ký hiệu sang lời nói | Theo dõi tay và thân bằng MediaPipe, tách ký hiệu (`VslSegmenter`), phân loại (`VslClassifier`), ghép câu; ký thử bộ từ cốt lõi trên máy thật ở nhiều điều kiện ánh sáng để chỉnh ngưỡng tự nhận |
| Phiên dịch lời nói sang chữ | Nhận dạng giọng nói tiếng Việt, khớp cụm từ với từ vựng VSL (`SignMatcher`), tô đậm phần đã có ký hiệu trong phụ đề, xử lý khi mất mạng và từ chưa có trong từ điển |
| Câu nhanh và Khẩn cấp | Thẻ câu theo nhóm, phóng to và phát loa, nút SOS, thẻ y tế khẩn cấp; mã hóa dữ liệu cục bộ là hạng mục còn mở |
| Dạy ký hiệu mới | Màn hình ghi 5 mẫu, cảnh báo khi mẫu kém, đổi tên và xóa ký hiệu đã dạy |
| Kiểm thử và bảo mật | Lập kế hoạch kiểm thử chung từ tiêu chí chấp nhận trong đặc tả, rà soát bảo mật, kiểm thử trên thiết bị thật |
| Báo cáo và trình bày | Chương Phiên dịch hai chiều, AI chạy trên máy, Kiểm thử và bảo mật; quay video demo |

### Tiền Lê

| Hạng mục | Công việc |
|---|---|
| Phân tích nghiệp vụ | Khảo sát nhu cầu, viết tài liệu BRD/SRS: quy tắc nghiệp vụ, Use Case, sơ đồ hoạt động và tuần tự, sơ đồ lớp, ERD, tiêu chí chấp nhận làm căn cứ kiểm thử |
| Dữ liệu và huấn luyện mô hình | Trích landmark từ VieSign-10K, huấn luyện mô hình Conv1D + Transformer trên Kaggle và Colab, đánh giá trên người ký mới, xuất mô hình LiteRT |
| Phân hệ Học | Từ điển, luyện tập chấm điểm bằng camera, quiz, ôn tập ngắt quãng, mục tiêu ngày, chuỗi ngày học, huy hiệu và nhắc học |
| Tài khoản và Backend | Firebase Authentication, Cloud Firestore và `firestore.rules`, Cloud Function `aiTask`, kiểm thử trên Firebase Emulator, đồng bộ giữa các máy |
| Nhật ký và Cài đặt | Hội thoại đã lưu, chia sẻ và tóm tắt, khóa sinh trắc học, xuất và xóa dữ liệu, chính sách quyền riêng tư |
| Quản lý mã nguồn và tài liệu | Cấu hình dự án và các file dùng chung, duyệt và gộp mã nguồn, CI trên GitHub Actions, README |
| Báo cáo | Chương Phân tích nghiệp vụ, Dữ liệu và huấn luyện, Học, Backend và quyền riêng tư |
