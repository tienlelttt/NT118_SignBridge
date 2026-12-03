# Kế hoạch nhánh và commit cho repo nộp SignBridge

**KẾ HOẠCH ĐÃ ĐƯỢC CHỦ DỰ ÁN DUYỆT — áp dụng cho lịch sử nhập mã nguồn.**

Ngày lập: 04/12/2026, múi giờ Asia/Ho_Chi_Minh (+07:00).

## 1. Phạm vi và điều đã xác minh

- Repo đích: https://github.com/tienlelttt/NT118_SignBridge.git.
- `origin` đã đổi sang repo đích. Remote cũ được giữ tên `legacy`, trỏ tới https://github.com/tienlelttt/NT118_RoomMatch.git (đây là URL thực tế trước khi đổi, dù tài liệu còn nhắc NT118_SignBrideLocal).
- Đã đặt `remote.pushDefault=origin` riêng cho repo này. Kiểm tra `git push --dry-run` tới nhánh develop của repo đích thành công; đây là thử quyền truy cập, không tạo nhánh hay đẩy commit.
- Nguồn code: snapshot `feature/vsl-production@1ab8b3b` của repo local hiện tại. Nguồn này được giữ để đối chiếu; không chép nguyên đồ thị commit cũ vào repo nộp.
- Repo đích tại lúc kiểm tra chỉ có `main@90e251ecf61bbddfad02895ca256a6919e2be0a2`, chứa README và 7 ảnh liên quan.
- Author và Committer của commit README đang có: `TienLee <thanhnhi113456@gmail.com>`; AuthorDate và CommitDate đều `2026-11-05T10:00:00+07:00`.
- README ở repo đích giống byte với README trong nguồn code. Giữ nguyên object README trên main: cùng SHA, hai ngày giờ, message, tác giả và người tạo commit.
- Local đã có 12 tên nhánh ở mục 2; các nhánh đó hiện vẫn chứa lịch sử cũ và theo dõi `legacy/*`. Repo đích chưa được bổ sung 11 nhánh còn lại.

## 2. Đúng 12 nhánh, không thêm nhánh khác trên repo đích

| # | Nhánh | Vai trò / chủ phần việc |
|---|---|---|
| 1 | `main` | Giữ nguyên commit README, chưa nhận code |
| 2 | `develop` | Tích hợp tất cả module; không phải bản nộp cuối |
| 3 | `docs` | Tài liệu: cả hai, phân file ở bảng commit |
| 4 | `feature/database` | Tiền |
| 5 | `feature/hand-tracking` | Trang |
| 6 | `feature/history-ui` | Tiền |
| 7 | `feature/learn-ui` | Tiền |
| 8 | `feature/model-training` | Tiền |
| 9 | `feature/quickcards-ui` | Trang |
| 10 | `feature/speech-ai` | Trang |
| 11 | `feature/translate-ui` | Trang |
| 12 | `feature/vsl-production` | Kiểm tra tích hợp cuối: cả hai |

Ảnh người dùng có 10 nhánh; cộng `main` và `feature/vsl-production` đang có ở local thành 12 nhánh trong bảng. Duyệt kế hoạch này cũng là xác nhận hai tên bổ sung đó.

Luồng làm việc: `feature/* → develop`, `docs → develop`. Chỉ khi chủ dự án chốt bản cuối mới `develop → main`.

Không dùng `git push --all`, `--mirror` hoặc refspec có main. Không xóa nhánh sau merge vì người dùng yêu cầu duy trì đủ 12 nhánh. `legacy` không phải nơi nhận push của công việc này.

## 3. Danh tính và giới hạn thời gian

| Người | GitHub / tên cho commit mới | Author email | Committer email |
|---|---|---|---|
| Thùy Trang | ThorBietBay001 | trangthuy011006@gmail.com | trangthuy011006@gmail.com |
| Thanh Tiền | tienlelttt | thanhnhi113456@gmail.com | thanhnhi113456@gmail.com |

- Với commit mới, Author và Committer dùng cùng người ghi ở bảng; không đổi cấu hình Git toàn máy. Commit R01 đã tồn tại giữ tên TienLee và toàn bộ metadata cũ.
- Email phải được gắn với đúng tài khoản GitHub để giao diện hiển thị đúng tài khoản. Tên trong Git không tự thay thế việc liên kết email.
- Không thêm trailer đồng tác giả hay dòng ghi công công cụ vào message commit, merge, tag, PR. Nội dung chức năng Gemini/AI của sản phẩm vẫn được mô tả đúng.
- Theo yêu cầu mới của chủ dự án, các ngày giờ dưới đây là **metadata dự kiến khi nhập và tổ chức lại mã hiện có** trong khoảng 01/11–04/12/2026; chúng không phải nhật ký chứng minh công việc đã diễn ra vào những ngày đó. Đây là thay đổi so với quy tắc giờ thật ở tài liệu cũ, được chủ dự án duyệt để áp dụng cho lần nhập mã nguồn này.
- Thời điểm **push, mở PR, review và bấm merge trên GitHub** là thời gian máy chủ ghi nhận khi thao tác thực sự xảy ra; không thể đặt chúng thành các phiên push của tháng trước. Một người có thể push commit mang metadata của nhiều tác giả; tài khoản thực hiện push vẫn là tài khoản đăng nhập thực tế.
- Nếu chọn dựng merge commit local theo bảng để giữ metadata, đó là merge local rồi push develop; không được mô tả thành PR/review đã diễn ra trong quá khứ.
- Mỗi phiên module gồm 3 commit nội dung, cách khoảng 2 ngày; ngày hoàn tất module thêm một merge commit thành 4. Phần nền, README đã có và bước kế thừa lịch sử được liệt kê riêng.
- Mốc 04/12 trong bảng cũng là metadata đề xuất. Biên bản kiểm tra phải ghi riêng thời gian thực khi chạy test, dù metadata commit được tổ chức lại.
- Phân công này là đề xuất thay thế danh sách sở hữu file cũ khi được duyệt. Chủ dự án cần xác nhận phân bổ đóng góp phù hợp; bảng không tự chứng minh tác giả ban đầu của từng đoạn code.

## 4. Tổng số commit dự kiến

| Loại | Trang | Tiền |
|---|---:|---:|
| Module frontend (2 nhánh × 12) | 24 | 24 |
| Backend/xử lý/ML (2 nhánh × 12) | 24 | 24 |
| Tài liệu trên docs | 3 | 3 |
| Kiểm tra tích hợp trên feature/vsl-production | 1 | 1 |
| Commit nền mới / README đã có | 1 | 1 |
| Merge vào develop | 5 | 6 |
| **Tổng sau tích hợp** | **58** | **59** |

Tổng duy nhất trên đồ thị hoàn chỉnh: **117 commit** (116 commit mới + 1 commit README đã có). Có **104 commit nội dung mới**, **1 commit nền mới**, **11 merge commit**. Đây là số dự kiến để duyệt; không tạo commit rỗng, sửa rồi hoàn tác hoặc merge không đưa thay đổi vào để đủ số. Nếu một hunk không tách được thành thay đổi có ý nghĩa, phải báo lại để điều chỉnh bảng và số lượng.

## 5. Quy ước đường dẫn và cách chia thay đổi

| Viết tắt | Đường dẫn từ gốc repo |
|---|---|
| J/ | SignBridge/app/src/main/java/com/signbridge/ |
| R/ | SignBridge/app/src/main/res/ |
| A/ | SignBridge/app/src/main/assets/ |
| T/ | SignBridge/app/src/test/java/com/signbridge/ |
| AT/ | SignBridge/app/src/androidTest/java/com/signbridge/ |

File không có dấu / ở đầu trong cùng một ô dùng cùng thư mục với file đầy đủ đứng ngay trước. Phần sau dấu : là vùng logic/hunk được chia, không phải tên file mới.

- Các hàng feat bên dưới là nhập các phần chức năng **đã có trong snapshot**, không nhận đã phát triển lại hoặc đã kiểm thử trên máy thật.
- Một file có thể chia thành nhiều commit theo vùng logic ghi trong bảng. Mỗi lần phải có diff mới thực tế; không stage nguyên file lặp lại. Dùng snapshot gốc để so sánh kết quả cuối.
- Vùng tiền xử lý Java/Python giữ nguyên kết quả và hợp đồng. Ba asset vsl_model/vsl_labels/vsl_refs phải khớp nhau. Không nhận đã có model VSL400 mới.
- Các layout/Activity phụ thuộc chéo chưa thể build độc lập ở mọi commit nhập code. Các mốc nhập module không được ghi giả rằng chúng đã build; chạy kiểm tra khi snapshot tích hợp đã đủ phụ thuộc.
- Thay đổi tài liệu mới/sửa tài liệu được ghi rõ trong các hàng T49–T52, L49–L51. Báo cáo hiện có mô tả mô hình cũ 15 hình tay nên cần cập nhật trước khi đưa vào repo nộp; không chép các kết quả cũ thành kết quả VSL hiện tại.
- Không đưa thư mục công cụ cục bộ, file build/APK/AAB, google-services.json, local.properties, keystore.properties, *.jks, khóa API, dữ liệu cá nhân vào commit. Cấu hình JDK/AVD đã có trên máy giữ nguyên.
- Các nhật ký bàn giao cũ docs/BAN_GIAO_PHIEN_MOI.md và docs/TIEN_DO_QUA_DEM.md giữ ở nguồn legacy để tra cứu; không tự đưa chúng vào lịch sử nhập mới vì chứa trạng thái máy cũ và mô tả quy trình đã thay đổi.

## 6. Commit nền, README giữ nguyên và các lần tích hợp

Cột người ở dưới đồng thời chỉ Author và Committer, trừ R01 giữ nguyên object cũ. Các merge M01–M10 dùng hai cha thực sự, nhập nhánh đã có thay đổi; không squash để giữ từng commit module.

| ID | Người | Nhánh | Ngày giờ (+07:00) | Commit / nội dung |
|---|---|---|---|---|
| N01 | Trang | `develop` | 2026-11-01 07:42 | `chore(project): tạo khung dự án Android SignBridge` — .gitattributes; .gitignore; SignBridge/.gitignore; SignBridge/*.kts; gradle.properties; gradlew*; gradle/**; app/build.gradle.kts; app/proguard-rules.pro; AndroidManifest.xml; R/values/**; R/values-night/**; R/drawable/**; R/mipmap*/**; R/menu/bottom_nav.xml; R/layout/activity_main.xml; R/xml/data_extraction_rules.xml; file_paths.xml; shortcuts.xml; J/ui/AppSettings.java; J/ui/Dialogs.java |
| R01 | Tiền | `main` | 2026-11-05 10:00 | `docs: README giới thiệu dự án SignBridge` — Commit 90e251ecf61bbddfad02895ca256a6919e2be0a2 ĐÃ CÓ, giữ nguyên toàn bộ object |
| M00 | Tiền | `develop` | 2026-11-05 11:05 | `merge: kế thừa README từ main vào develop` — Hai cha: develop và main@90e251e; không thay đổi main |
| M01 | Tiền | `develop` | 2026-11-07 20:15 | `merge: tích hợp feature/database vào develop` — feature/database |
| M02 | Trang | `develop` | 2026-11-07 21:05 | `merge: tích hợp feature/hand-tracking vào develop` — feature/hand-tracking |
| M03 | Tiền | `develop` | 2026-11-15 21:35 | `merge: tích hợp feature/model-training vào develop` — feature/model-training |
| M04 | Trang | `develop` | 2026-11-15 22:12 | `merge: tích hợp feature/speech-ai vào develop` — feature/speech-ai |
| M05 | Tiền | `develop` | 2026-11-23 20:18 | `merge: tích hợp feature/learn-ui vào develop` — feature/learn-ui |
| M06 | Trang | `develop` | 2026-11-23 21:05 | `merge: tích hợp feature/translate-ui vào develop` — feature/translate-ui |
| M07 | Tiền | `develop` | 2026-12-01 20:16 | `merge: tích hợp feature/history-ui vào develop` — feature/history-ui |
| M08 | Trang | `develop` | 2026-12-01 21:08 | `merge: tích hợp feature/quickcards-ui vào develop` — feature/quickcards-ui |
| M09 | Trang | `develop` | 2026-12-03 21:12 | `merge: tích hợp tài liệu từ docs vào develop` — docs |
| M10 | Tiền | `develop` | 2026-12-04 16:11 | `merge: tích hợp feature/vsl-production vào develop` — feature/vsl-production |

### Vì sao develop có điểm bắt đầu riêng ngày 01/11

Main đang có commit gốc ngày 05/11 và phải giữ nguyên. Đề xuất dựng lịch sử develop riêng từ N01 ngày 01/11, sau đó **kế thừa main vào develop** bằng merge M00 ngày 05/11 (hai gốc lịch sử, chỉ thực hiện sau khi duyệt). Nhờ vậy main không bị viết lại, README giữ đúng SHA/ngày giờ, và develop cuối cùng vẫn có main hiện tại làm tổ tiên để chốt bản cuối sau này. Các nhánh module đầu tiên tách từ N01; các cặp nhánh tiếp theo tách từ develop sau đợt tích hợp trước. Không để ngày commit con sớm hơn cha trong lịch tái dựng.

## 7. Danh sách 96 commit theo module

### feature/hand-tracking — Trang — Backend/xử lý trên thiết bị

Author và Committer: ThorBietBay001 <trangthuy011006@gmail.com>.

| ID | Ngày giờ (+07:00) | Commit | File/phần thay đổi |
|---|---|---|---|
| T01 | 2026-11-01 08:12 | `feat(camera): đóng gói mô hình theo dõi tay và thân` | A/hand_landmarker.task; A/pose_landmarker_lite.task |
| T02 | 2026-11-01 08:37 | `feat(camera): thiết lập CameraX và phân tích khung hình` | J/ml/HandTracker.java: khởi tạo camera, ImageAnalysis |
| T03 | 2026-11-01 09:03 | `feat(camera): trả kết quả hai tay và thân trên` | J/ml/HandTracker.java: callback landmark, đóng tài nguyên |
| T04 | 2026-11-03 21:07 | `feat(ml): dựng hàng landmark theo cổ tay và tỉ lệ ảnh` | J/ml/VslLandmarks.java: row, gán tay |
| T05 | 2026-11-03 21:36 | `feat(ml): cắt khung trống và lấy mẫu chuỗi 64 khung` | J/ml/VslLandmarks.java: trim, resample |
| T06 | 2026-11-03 22:02 | `feat(ml): tách đoạn ký hiệu theo mất tay và chuyển động` | J/ml/VslSegmenter.java |
| T07 | 2026-11-05 12:09 | `feat(ml): phân loại ký hiệu và chọn ứng viên top-3` | J/ml/VslClassifier.java: nạp mô hình, classify, nhãn kiểm định |
| T08 | 2026-11-05 12:34 | `feat(ml): so khớp embedding của ký hiệu tự dạy` | J/ml/VslClassifier.java: customScore, cosine; J/ml/VslReferences.java |
| T09 | 2026-11-05 13:02 | `feat(camera): điều phối phiên nhận dạng ký hiệu` | J/ml/SignSession.java |
| T10 | 2026-11-07 16:14 | `feat(camera): vẽ khung xương và trạng thái nhận dạng` | J/widget/HandOverlayView.java |
| T11 | 2026-11-07 16:41 | `test(ml): đối chiếu tiền xử lý Java với dữ liệu Python` | T/ml/VslPreprocessParityTest.java; SignBridge/app/src/test/resources/vsl_preprocess_fixture.json |
| T12 | 2026-11-07 17:08 | `test(android): thêm dữ liệu đối chiếu mô hình trên thiết bị` | AT/VslModelDeviceTest.java; SignBridge/app/src/androidTest/assets/vsl_device_fixture.json |

### feature/database — Tiền — Backend/dữ liệu và Firebase

Author và Committer: tienlelttt <thanhnhi113456@gmail.com>.

| ID | Ngày giờ (+07:00) | Commit | File/phần thay đổi |
|---|---|---|---|
| L01 | 2026-11-01 13:18 | `feat(data): bổ sung cấu trúc dữ liệu và chủ đề VSL` | J/data/Models.java; J/data/SignEntry.java; J/data/Topics.java; J/data/SeedData.java |
| L02 | 2026-11-01 13:46 | `feat(data): tạo lược đồ SQLite và nâng phiên bản an toàn` | J/data/DbHelper.java: constructor, onCreate, onUpgrade |
| L03 | 2026-11-01 14:11 | `feat(data): đồng bộ từ điển theo phiên bản nhãn` | J/data/DbHelper.java: syncDictionary, tìm kiếm, yêu thích |
| L04 | 2026-11-03 09:18 | `feat(data): lưu câu nhanh, nháp và mẫu ký hiệu riêng` | J/data/DbHelper.java: quick_cards, draft_messages, custom_signs, word_usage, contrib_samples |
| L05 | 2026-11-03 09:46 | `feat(data): xuất và xóa dữ liệu đóng góp ẩn danh` | J/data/Contribution.java; T/data/ContributionTest.java |
| L06 | 2026-11-03 10:12 | `feat(firebase): khởi tạo cloud và cấu hình emulator` | J/data/Cloud.java; SignBridge/app/src/debug/**; SignBridge/app/src/release/**; firebase/.firebaserc; firebase/firebase.json |
| L07 | 2026-11-05 19:12 | `feat(firebase): giới hạn truy cập dữ liệu theo tài khoản` | firebase/firestore.rules; firebase/firestore.indexes.json; firebase/functions/test/emulator.test.js |
| L08 | 2026-11-05 19:38 | `feat(account): kiểm tra thông tin và xác thực email mật khẩu` | J/data/Account.java: validate, signUp, signIn, resetPassword |
| L09 | 2026-11-05 20:04 | `feat(account): đăng xuất và xóa dữ liệu tài khoản` | J/data/Account.java: signOut, deleteAccount, errorText |
| L10 | 2026-11-07 08:03 | `feat(data): lưu và truy vấn hội thoại qua Firestore` | J/data/UserRepository.java: conversations |
| L11 | 2026-11-07 08:28 | `feat(data): đồng bộ mục tiêu và tiến độ học` | J/data/UserRepository.java: users, daily, signs |
| L12 | 2026-11-07 08:56 | `test(android): kiểm tra luồng tài khoản và đồng bộ dữ liệu` | AT/AccountDataFlowTest.java |

### feature/speech-ai — Trang — Backend/giọng nói và Functions AI

Author và Committer: ThorBietBay001 <trangthuy011006@gmail.com>.

| ID | Ngày giờ (+07:00) | Commit | File/phần thay đổi |
|---|---|---|---|
| T13 | 2026-11-09 09:06 | `feat(speech): đọc văn bản bằng giọng tiếng Việt` | J/speech/Speaker.java |
| T14 | 2026-11-09 09:32 | `feat(speech): nhận giọng nói và trả phụ đề tạm thời` | J/speech/SpeechInput.java: onPartial, onFinal, bắt đầu nghe |
| T15 | 2026-11-09 10:01 | `feat(speech): nghe liên tục và xử lý vòng đời micro` | J/speech/SpeechInput.java: restart, stop, destroy, lỗi mạng/quyền |
| T16 | 2026-11-11 23:06 | `feat(data): khớp cụm từ tiếng Việt với từ vựng ký hiệu` | J/data/SignMatcher.java |
| T17 | 2026-11-11 23:28 | `feat(sign): phát hình động từ quỹ đạo khung xương` | J/widget/SignAnimationView.java |
| T18 | 2026-11-11 23:51 | `feat(ai): gọi dịch vụ ghép câu và trích ký hiệu` | J/ai/GeminiClient.java |
| T19 | 2026-11-13 13:05 | `chore(firebase): khai báo gói Functions và phụ thuộc Node` | firebase/functions/package.json; firebase/functions/package-lock.json |
| T20 | 2026-11-13 13:32 | `feat(firebase): kiểm tra dữ liệu và dựng prompt tác vụ` | firebase/functions/prompts.js |
| T21 | 2026-11-13 14:02 | `feat(firebase): bổ sung proxy AI và kiểm soát truy cập` | firebase/functions/index.js: aiTask, App Check, rate limit, deleteAccount |
| T22 | 2026-11-15 20:13 | `test(ai): kiểm tra lỗi và dự phòng của Gemini client` | T/ai/GeminiClientTest.java |
| T23 | 2026-11-15 20:42 | `test(firebase): kiểm tra đầu vào và kết quả tác vụ AI` | firebase/functions/test/unit.test.js |
| T24 | 2026-11-15 21:06 | `test(speech): kiểm tra luồng phiên dịch hai chiều` | AT/TwoWayFlowTest.java; SignBridge/ml/test_gemini.py |

### feature/model-training — Tiền — Backend/pipeline ML và asset

Author và Committer: tienlelttt <thanhnhi113456@gmail.com>.

| ID | Ngày giờ (+07:00) | Commit | File/phần thay đổi |
|---|---|---|---|
| L13 | 2026-11-09 22:01 | `feat(ml): trích landmark tay và thân từ video` | SignBridge/ml/vsl/extract_landmarks.py |
| L14 | 2026-11-09 22:34 | `feat(ml): chuẩn hóa và tăng cường dữ liệu chuỗi` | SignBridge/ml/vsl/vsl_common.py: Preprocess, đọc dữ liệu, augmentation |
| L15 | 2026-11-09 23:05 | `feat(ml): khai báo mô hình Conv1D kết hợp Transformer` | SignBridge/ml/vsl/vsl_common.py: kiến trúc mô hình |
| L16 | 2026-11-11 12:08 | `feat(ml): chia người ký và đánh giá mô hình chuẩn` | SignBridge/ml/vsl/train.py: bench, phân chia train/val/test |
| L17 | 2026-11-11 12:35 | `feat(ml): đánh giá ký hiệu mới bằng few-shot` | SignBridge/ml/vsl/train.py: fewshot, embedding |
| L18 | 2026-11-11 13:01 | `feat(ml): xuất mô hình và dữ liệu tham chiếu cho Android` | SignBridge/ml/vsl/train.py: final, export, fixture |
| L19 | 2026-11-13 07:48 | `feat(ml): ghép mô hình và định nghĩa từ vựng cốt lõi` | SignBridge/ml/vsl/ensemble.py; SignBridge/ml/vsl/core_vocab.txt |
| L20 | 2026-11-13 08:15 | `feat(ml): nhập dữ liệu đóng góp và dữ liệu bổ sung` | SignBridge/ml/vsl/import_contrib.py; import_multivsl.py; map_multivsl.py |
| L21 | 2026-11-13 08:44 | `feat(ml): đóng gói pipeline huấn luyện trên Kaggle` | SignBridge/ml/vsl/kaggle/make_bundle.py; kaggle_train.py |
| L22 | 2026-11-15 15:07 | `feat(ml): bổ sung pipeline học chuyển giao ASL` | SignBridge/ml/vsl/asl_convert.py; pretrain_asl.py; kaggle/kaggle_asl.py |
| L23 | 2026-11-15 15:38 | `docs(ml): hướng dẫn chạy pipeline Kaggle và Colab` | SignBridge/ml/README.md; SignBridge/ml/vsl/colab/multivsl_landmarks.ipynb; docs/HUONG_DAN_COLAB_KAGGLE.md |
| L24 | 2026-11-15 16:02 | `feat(model): đóng gói mô hình VSL và nhãn tham chiếu` | A/vsl_model.tflite; A/vsl_labels.txt; A/vsl_refs.bin |

### feature/translate-ui — Trang — Frontend/Phiên dịch

Author và Committer: ThorBietBay001 <trangthuy011006@gmail.com>.

| ID | Ngày giờ (+07:00) | Commit | File/phần thay đổi |
|---|---|---|---|
| T25 | 2026-11-17 08:11 | `feat(translate): dựng bố cục hội thoại hai chiều` | R/layout/fragment_translate.xml: hai vùng hội thoại |
| T26 | 2026-11-17 08:36 | `feat(translate): bố trí camera và điều khiển nhập câu` | R/layout/fragment_translate.xml: camera, micro, nhập chữ, nút điều khiển |
| T27 | 2026-11-17 09:02 | `feat(translate): bố trí chế độ đối thoại chia đôi` | R/layout/fragment_translate.xml: vùng xoay, phụ đề và câu đọc |
| T28 | 2026-11-19 12:13 | `feat(translate): tạo chip gợi ý và thao tác với từ` | R/layout/chip_suggest.xml; J/ui/Chips.java |
| T29 | 2026-11-19 12:39 | `feat(translate): nối vòng đời màn hình với camera` | J/ui/translate/TranslateFragment.java: onCreateView, onResume, onPause, camera |
| T30 | 2026-11-19 13:06 | `feat(translate): hiển thị ứng viên và độ tin cậy` | J/ui/translate/TranslateFragment.java: onSign, ứng viên top-3 |
| T31 | 2026-11-21 22:06 | `feat(translate): quản lý dải từ và gợi ý thường dùng` | J/ui/translate/TranslateFragment.java: thêm/xóa từ, word_usage |
| T32 | 2026-11-21 22:34 | `feat(translate): ghép câu và đọc to kết quả` | J/ui/translate/TranslateFragment.java: localCompose, finalizeSentence, deliverSentence |
| T33 | 2026-11-21 23:03 | `feat(translate): chuyển lời nói và chữ gõ sang ký hiệu` | J/ui/translate/TranslateFragment.java: onHearingText, playSigns, coverage |
| T34 | 2026-11-23 16:09 | `feat(translate): hiển thị phụ đề liên tục và chế độ chia đôi` | J/ui/translate/TranslateFragment.java: nghe liên tục, split_mode |
| T35 | 2026-11-23 16:36 | `feat(translate): khôi phục nháp và lưu hội thoại` | J/ui/translate/TranslateFragment.java: addMessage, loadDraft, saveConversation |
| T36 | 2026-11-23 17:02 | `feat(translate): hoàn thiện thao tác câu và phản hồi giao diện` | J/ui/translate/TranslateFragment.java: hội thoại mới, quyền, rung, trạng thái offline |

### feature/learn-ui — Tiền — Frontend/Từ điển và Học

Author và Committer: tienlelttt <thanhnhi113456@gmail.com>.

| ID | Ngày giờ (+07:00) | Commit | File/phần thay đổi |
|---|---|---|---|
| L25 | 2026-11-17 19:16 | `feat(learn): dựng danh sách từ điển và bộ lọc` | R/layout/fragment_learn.xml; item_sign.xml; chip_filter.xml; R/menu/menu_favorite.xml |
| L26 | 2026-11-17 19:43 | `feat(learn): tìm ký hiệu theo chủ đề và từ khóa` | J/ui/learn/LearnFragment.java |
| L27 | 2026-11-17 20:09 | `feat(learn): hiển thị chi tiết và tốc độ phát ký hiệu` | J/ui/learn/SignDetailActivity.java; R/layout/activity_sign_detail.xml |
| L28 | 2026-11-19 23:05 | `feat(learn): luyện tập camera và phản hồi điểm số` | J/ui/learn/PracticeActivity.java; R/layout/activity_practice.xml |
| L29 | 2026-11-19 23:29 | `feat(learn): làm quiz và ôn tập ký hiệu` | J/ui/learn/QuizActivity.java; R/layout/activity_quiz.xml |
| L30 | 2026-11-19 23:50 | `feat(learn): tính mục tiêu ngày và chuỗi học` | J/data/Learning.java: goals, points, streak, freeze |
| L31 | 2026-11-21 10:07 | `feat(learn): tính hộp ôn tập và huy hiệu` | J/data/Learning.java: Leitner, badges, mastered |
| L32 | 2026-11-21 10:34 | `test(learn): kiểm tra điểm, chuỗi học và lịch ôn tập` | T/data/LearningTest.java |
| L33 | 2026-11-21 11:02 | `feat(learn): nối hoạt động học với tài khoản` | J/ui/learn/LearnTracker.java |
| L34 | 2026-11-23 07:52 | `feat(learn): hiển thị thành tích và chọn mục tiêu` | J/ui/learn/ProgressActivity.java; R/layout/activity_progress.xml |
| L35 | 2026-11-23 08:19 | `feat(learn): vẽ bản đồ nhiệt hoạt động học` | J/widget/HeatmapView.java |
| L36 | 2026-11-23 08:45 | `feat(learn): nhắc học theo giờ người dùng chọn` | J/ui/learn/Reminders.java |

### feature/quickcards-ui — Trang — Frontend/Câu nhanh, Khẩn cấp và Dạy ký hiệu

Author và Committer: ThorBietBay001 <trangthuy011006@gmail.com>.

| ID | Ngày giờ (+07:00) | Commit | File/phần thay đổi |
|---|---|---|---|
| T37 | 2026-11-25 09:14 | `feat(cards): dựng danh sách và giao diện thẻ câu nhanh` | R/layout/fragment_quick_cards.xml; R/layout/item_quick_card.xml |
| T38 | 2026-11-25 09:42 | `feat(cards): hiển thị và lọc thẻ theo nhóm` | J/ui/cards/QuickCardsFragment.java: danh sách, bộ lọc |
| T39 | 2026-11-25 10:09 | `feat(cards): thêm sửa và xóa thẻ câu nhanh` | J/ui/cards/QuickCardsFragment.java: showCardDialog, CRUD; R/layout/dialog_add_card.xml |
| T40 | 2026-11-27 23:03 | `feat(cards): khôi phục thẻ mặc định đã xóa` | J/ui/cards/QuickCardsFragment.java: restoreDefaults và xác nhận |
| T41 | 2026-11-27 23:26 | `feat(cards): phóng to câu và phát giọng đọc` | J/ui/cards/BigTextDialog.java; R/layout/dialog_big_text.xml |
| T42 | 2026-11-27 23:49 | `feat(emergency): dựng biểu mẫu và thẻ y tế` | R/layout/activity_emergency.xml |
| T43 | 2026-11-29 12:08 | `feat(emergency): kiểm tra thông tin thẻ khẩn cấp` | J/ui/history/EmergencyActivity.java: validateField; T/ui/history/EmergencyValidationTest.java |
| T44 | 2026-11-29 12:35 | `feat(emergency): lưu và đọc thông tin khẩn cấp trên máy` | J/ui/history/EmergencyActivity.java: biểu mẫu, lưu, summary, TTS |
| T45 | 2026-11-29 13:02 | `feat(emergency): mở gọi điện và nhắn tin người thân` | J/ui/history/EmergencyActivity.java: ACTION_DIAL, ACTION_SENDTO |
| T46 | 2026-12-01 18:12 | `feat(teach): dựng giao diện ghi mẫu ký hiệu riêng` | R/layout/activity_teach.xml |
| T47 | 2026-12-01 18:39 | `feat(teach): ghi năm mẫu và kiểm tra độ nhất quán` | J/ui/learn/TeachSignActivity.java: capture, consistency, save |
| T48 | 2026-12-01 19:05 | `feat(teach): quản lý danh sách ký hiệu đã dạy` | J/ui/learn/TeachSignActivity.java: danh sách, xác nhận xóa, vòng đời camera |

### feature/history-ui — Tiền — Frontend/Tài khoản, Nhật ký và Cài đặt

Author và Committer: tienlelttt <thanhnhi113456@gmail.com>.

| ID | Ngày giờ (+07:00) | Commit | File/phần thay đổi |
|---|---|---|---|
| L37 | 2026-11-25 13:11 | `feat(account): dựng biểu mẫu đăng nhập và đăng ký` | R/layout/activity_login.xml |
| L38 | 2026-11-25 13:39 | `feat(account): xử lý đăng nhập đăng ký và quên mật khẩu` | J/ui/account/LoginActivity.java |
| L39 | 2026-11-25 14:08 | `feat(account): yêu cầu đăng nhập cho thao tác lưu` | J/ui/account/AuthGate.java |
| L40 | 2026-11-27 08:16 | `feat(history): dựng danh sách hội thoại và hồ sơ` | R/layout/fragment_history.xml; R/layout/item_conversation.xml |
| L41 | 2026-11-27 08:43 | `feat(history): tải nhật ký và hiển thị trạng thái tài khoản` | J/ui/history/HistoryFragment.java |
| L42 | 2026-11-27 09:12 | `feat(history): dựng màn chi tiết hội thoại` | R/layout/activity_conversation.xml; R/layout/item_message.xml |
| L43 | 2026-11-29 20:11 | `feat(history): xem chia sẻ xóa và tóm tắt hội thoại` | J/ui/history/ConversationActivity.java |
| L44 | 2026-11-29 20:37 | `feat(settings): dựng màn cài đặt và tùy chọn` | R/layout/activity_settings.xml; R/xml/preferences.xml |
| L45 | 2026-11-29 21:04 | `feat(settings): cấu hình giọng đọc và AI tùy chọn` | J/ui/history/SettingsActivity.java: AI consent, key debug, TTS, theme |
| L46 | 2026-12-01 07:48 | `feat(settings): quản lý khóa nhật ký và dữ liệu đóng góp` | J/ui/history/SettingsActivity.java: biometric, reminders, export/clear contributions |
| L47 | 2026-12-01 08:15 | `feat(privacy): hiển thị chính sách dữ liệu của ứng dụng` | J/ui/PrivacyActivity.java; R/layout/activity_privacy.xml; A/privacy_vi.txt; docs/PRIVACY.md |
| L48 | 2026-12-01 08:42 | `feat(app): nối điều hướng và khởi tạo các phân hệ` | J/MainActivity.java; J/SignBridgeApp.java |

## 8. Tài liệu và kiểm tra tích hợp — 8 commit nội dung

| ID | Người (Author = Committer) | Nhánh | Ngày giờ (+07:00) | Commit | File/phần thay đổi |
|---|---|---|---|---|---|
| T49 | Trang | `docs` | 2026-12-03 08:12 | `docs(test): lập kịch bản kiểm thử phiên dịch và khẩn cấp` | docs/test/KE_HOACH_KIEM_THU.md (mới; kịch bản, không ghi đã test máy thật) |
| T50 | Trang | `docs` | 2026-12-03 08:31 | `docs(security): ghi nhận phạm vi và tồn đọng bảo mật` | docs/test/BAO_MAT.md (mới; đối chiếu N-01, N-02, N-08; không nhận đã sửa) |
| T51 | Trang | `docs` | 2026-12-03 08:53 | `docs(bao-cao): trình bày phiên dịch và phương pháp kiểm thử` | BaoCao/chuong_phien_dich.md; BaoCao/chuong_kiem_thu_bao_mat.md (mới) |
| L49 | Tiền | `docs` | 2026-12-03 19:08 | `docs(ba): bổ sung đặc tả và sơ đồ UML SignBridge` | docs/BRD_SRS.md; docs/so-do/**; docs/hinh/brd/** (chỉ phần chưa có trong main) |
| L50 | Tiền | `docs` | 2026-12-03 19:34 | `docs(git): thống nhất phân công nhánh và quy trình develop` | docs/PHAN_CONG.md; docs/QUY_TRINH_GIT.md; docs/KE_HOACH_COMMIT.md; docs/KE_HOACH_REPO_NOP.md |
| L51 | Tiền | `docs` | 2026-12-03 20:01 | `docs(bao-cao): đồng bộ báo cáo với mô hình VSL hiện tại` | BaoCao/BaoCao_SignBridge.md; BaoCao/hinh/**; docs/KE_HOACH_PHAT_TRIEN.md; firebase/README.md; NT118 - MOBILE.md; Project Evaluation.pptx.pdf |
| L52 | Tiền | `feature/vsl-production` | 2026-12-04 14:12 | `ci: kiểm thử Android và backend khi tích hợp` | .github/workflows/ci.yml; T/CoreLogicTest.java |
| T52 | Trang | `feature/vsl-production` | 2026-12-04 15:04 | `docs(test): ghi kết quả kiểm tra bản tích hợp` | docs/test/KIEM_TRA_TICH_HOP.md (mới; ghi giờ chạy kiểm tra thực tế, trạng thái máy thật chưa test) |

Docs tách từ develop sau M08; hai người sửa các file khác nhau theo bảng và dùng chung một lịch sử docs được nối tiếp, không hai lịch sử docs cạnh tranh. Feature/vsl-production tách từ develop sau M09; L52 trước T52, sau đó M10 nhập vào develop.

## 9. Trình tự thực hiện sau khi được duyệt

1. Tạo bản sao lưu Git bundle và lưu đầu nhánh hiện tại, remote/upstream, object README. Giữ nguyên working tree đang dùng và thư mục công cụ cục bộ chưa theo dõi; không reset hoặc clean working tree của người dùng.
2. Chuẩn bị lịch sử nhập trong thư mục cách ly ở workspace. Dựng develop và 8 nhánh module theo bảng. Chỉ nhập hunk/file từ snapshot nguồn, trừ các thay đổi tài liệu đã ghi rõ.
3. Nhập nguyên main@90e251e qua M00; không amend, rebase, đổi tác giả hoặc thời gian của R01. Không đưa các commit ghi công bổ sung từ lịch sử legacy vào đồ thị mới.
4. Tạo docs và feature/vsl-production ở đúng mốc phụ thuộc. Đủ 12 tên nhánh theo danh sách; không tạo thêm tên remote có tiền tố công cụ.
5. So sánh kết quả Android/Firebase/ML với snapshot nguồn; mọi khác biệt chức năng phải được báo để duyệt, không tự thêm tính năng hoặc tự sửa các tồn đọng N-01/N-02/N-08 chỉ để có commit.
6. Rà toàn bộ Author/Committer, email, ngày giờ, message, danh sách file nhạy cảm; so main và README trước/sau. Đếm commit duy nhất theo người bằng toàn bộ các ref dự kiến push, không đếm lặp commit xuất hiện ở nhiều nhánh.
7. Đặt JAVA_HOME cho tiến trình về C:\Users\Admin\.jdks\jdk-21.0.13.1+2 và chạy .\gradlew testDebugUnitTest assembleDebug trong SignBridge/. Ghi chính xác task đã chạy/UP-TO-DATE và kết quả. Kiểm tra backend theo thay đổi thật và khả năng chạy Emulator; không nhận test điện thoại thật khi chưa làm.
8. Kiểm tra quyền push của tài khoản đăng nhập; kiểm tra repo đích không có thay đổi ngoài dự kiến kể từ 90e251e. Nếu có người đã tạo nhánh hoặc đổi main, dừng phần ghi đè và báo xung đột trước khi làm.
9. Push whitelist 11 nhánh ngoài main, có thể chia nhóm 3–4 commit nếu khả thi và có ích; thời gian push là giờ thật. Repo đích ban đầu chưa có các nhánh này nên kế hoạch hiện tại không cần force-push. Không dùng mirror hoặc push main.
10. Giữ các nhánh sau merge; develop là nơi chứa toàn bộ app. Main vẫn chính xác 90e251e. Chỉ gộp develop vào main khi người dùng chốt riêng.

## 10. Ý kiến về tự push và tự merge

- Người thực hiện có thể push nhánh của mình nếu có quyền write. Có thể tự bấm merge PR khi đủ quyền và đáp ứng rules; không thể tự approve chính PR của mình. Khuyến nghị hai người review chéo, người làm có thể bấm merge sau khi người kia duyệt.
- Chọn Create a merge commit / merge --no-ff để giữ các commit module và có thêm một commit tích hợp thật. Không squash nếu mục tiêu giữ chi tiết các commit. Rebase and merge có thể đổi Committer và SHA nên không phù hợp nếu cần giữ nguyên các trường metadata đã duyệt.
- Một lần tích hợp mới chỉ tạo một merge commit. Merge lại nhánh không có thay đổi mới sẽ không tạo thêm commit; không tạo vòng merge chỉ để tăng số.
- Có hai cách khác nhau: merge bằng PR trên GitHub sẽ mang thời điểm thực của lần merge; dựng merge local theo metadata trong bảng rồi push develop không tạo lịch sử review/PR quá khứ. Kế hoạch số lượng trên dùng cách dựng local. Nếu chọn toàn bộ merge bằng PR, giữ ngày merge thực và cập nhật bảng cho đúng.

Nguồn tham khảo: [GitHub — Merging a pull request](https://docs.github.com/en/pull-requests/how-tos/merge-and-close-pull-requests/merging-a-pull-request), [GitHub — Reviewing proposed changes](https://docs.github.com/en/pull-requests/how-tos/review-pull-requests/reviewing-proposed-changes-in-a-pull-request), [GitHub — Commit email addresses](https://docs.github.com/en/account-and-profile/concepts/email-addresses).

## 11. Phê duyệt và kết quả thực hiện

Chủ dự án đã duyệt phân công mới, 58/59 commit, 12 nhánh và lịch metadata 01/11–04/12; cho phép push các nhánh ngoài main và tích hợp vào develop. Main và object README được giữ nguyên. Kết quả kiểm tra thực tế được ghi ở docs/test/KIEM_TRA_TICH_HOP.md sau khi chạy trên bản tích hợp. Metadata của lịch nhập không thay thế thời điểm kiểm tra, push hay review thực tế.
