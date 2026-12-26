# Backend SignBridge (Firebase)

App chạy **không cần backend**: phiên dịch 2 chiều, câu nhanh, nút gọi khẩn cấp, từ điển, luyện tập đều offline.
Backend chỉ dùng cho: đăng nhập, lưu lịch sử hội thoại + tiến độ học (Firestore), AI trực tuyến (proxy Gemini).

| Thành phần | Vai trò |
|---|---|
| `firestore.rules` | Mỗi người chỉ đọc/ghi `users/{uid}/**` của mình; kiểm tra kiểu + kích thước mọi trường |
| `functions/index.js` → `aiTask` | Proxy Gemini: app gửi *loại việc + dữ liệu*, prompt dựng ở máy chủ; App Check; giới hạn 60 lần/10 phút/người |
| `functions/index.js` → `deleteAccount` | Xóa toàn bộ `users/{uid}` rồi xóa tài khoản (Google Play bắt buộc) |
| `functions/prompts.js` | Kiểm tra đầu vào, dựng prompt, lọc kết quả (ký hiệu phải nằm trong từ vựng) |

## Chạy thử trên máy (không cần tài khoản)

Cần Node 22 và Java 17+. Khi build Android trên máy nhóm, dùng JDK 21 đã cấu hình; không thay cấu hình JDK/SDK toàn máy.

```bash
cd firebase/functions
npm ci
npm test                 # unit test prompt/validate
npm run test:emulator    # rules + functions trên Emulator (project demo-signbridge)
npx firebase emulators:start --project demo-signbridge   # để app debug trên Android Emulator kết nối (10.0.2.2)
```

App **bản debug** không có `google-services.json` sẽ tự nối Emulator; AI trên emulator trả câu giả cố định
(đặt biến môi trường `GEMINI_API_KEY` trước khi chạy emulator để gọi Gemini thật).

## Chỉ dùng gói miễn phí (Spark) – cấu hình hiện tại của dự án

Gói Spark **không cần thẻ thanh toán**: đủ cho Authentication (email/mật khẩu và Google) và Firestore (lưu lịch sử + tiến độ học,
hạn mức miễn phí 50k lượt đọc / 20k lượt ghi mỗi ngày). **Cloud Functions không chạy được trên Spark**, nên:
- `aiTask` (AI trực tuyến) và `deleteAccount` không deploy. App vẫn chạy đủ vì AI chỉ là tùy chọn, mặc định tắt.
- Xóa tài khoản: app tự xóa dữ liệu Firestore của người dùng rồi xóa tài khoản Auth (xem `Account.deleteAccount`).
- App Check: bật Play Integrity cho Firestore (miễn phí).

```bash
npx firebase deploy --only firestore:rules,firestore:indexes   # không cần Blaze
```

Bước 1–5 bên dưới vẫn áp dụng (bỏ phần nâng Blaze và bước 6 về Functions).

## Đưa lên máy chủ thật (chủ dự án làm, ~20 phút)

1. Tạo project tại <https://console.firebase.google.com> → nâng gói **Blaze** (Cloud Functions cần; dùng ít gần như 0đ,
   nên đặt cảnh báo ngân sách 5 USD trong Google Cloud Billing).
2. **Authentication** → bật *Email/Password*. Mục *Settings → User actions*: bật *Email enumeration protection*.
3. **Firestore** → tạo database, vùng `asia-southeast1` (Singapore), chế độ production.
   Bật TTL cho collection `rateLimits`, trường `expireAt` (Firestore → TTL policies).
4. **App Check** → đăng ký app Android với **Play Integrity** (cần SHA-256 của khóa ký phát hành, lấy trong Play Console
   → App integrity). Khi test bản debug với máy chủ thật: copy debug token in trong Logcat vào App Check → Manage debug tokens.
5. Thêm app Android `com.signbridge` (kèm SHA-1/SHA-256) → tải `google-services.json` → đặt vào `SignBridge/app/`
   (đã nằm trong `.gitignore`, KHÔNG commit). Gradle tự bật plugin Google Services + Crashlytics khi có file này.
6. Lấy Gemini API key (gói trả phí để dữ liệu người dùng không bị dùng huấn luyện) rồi deploy:

```bash
cd firebase
npx firebase login
npx firebase use --add            # chọn project vừa tạo
npx firebase functions:secrets:set GEMINI_API_KEY
npx firebase deploy --only firestore:rules,firestore:indexes,functions
```

7. Kiểm tra: app → Nhật ký → Cài đặt → bật AI → *Kiểm tra kết nối AI*; đăng ký tài khoản; lưu một hội thoại;
   xóa tài khoản và xác nhận `users/{uid}` biến mất trong Firestore.

### Bật đăng nhập bằng Google

Dự án SignBridge dùng Firebase Spark với ID `signbridge-f069d`. Dự án đã bật Email/Password và Google,
đăng ký `com.signbridge` với chứng chỉ debug trên máy phát triển, và áp dụng `firestore.rules` cho Firestore ở Singapore.

1. Trong Firebase Console, mở **Authentication → Sign-in method → Google**, bật nhà cung cấp và chọn email hỗ trợ dự án.
2. Trong **Project settings → Your apps → com.signbridge**, thêm SHA-1 và SHA-256 cho chứng chỉ ký từng bản dùng để đăng nhập.
   Chạy `gradlew.bat :app:signingReport` từ thư mục `SignBridge/` để xem fingerprint của bản debug hoặc bản ký cục bộ.
   Với bản cài từ Google Play, dùng fingerprint của chứng chỉ **App signing key** trong Play Console.
3. Tải lại `google-services.json` sau khi bật Google và đặt vào `SignBridge/app/` trước khi build. Plugin Google Services
   lấy OAuth Web client ID từ tệp này. Giữ tệp trong máy, ngoài Git.
4. Trên điện thoại có Dịch vụ Google Play hoặc AVD có Google Play, mở **Nhật ký → Đăng nhập → Đăng nhập bằng Google**.
   Xác nhận tài khoản xuất hiện trong Firebase Authentication, rồi đăng xuất và thử chọn lại tài khoản.

Bản debug dùng Firebase Emulator vẫn thử được email/mật khẩu. Đăng nhập Google cần dự án Firebase thật đã cấu hình.
Tham khảo [hướng dẫn Firebase Authentication cho Android](https://firebase.google.com/docs/auth/android/google-signin).

## Cấu trúc dữ liệu

```
users/{uid}                     goal (5|10|20), practicePasses, perfectQuizzes, quizBest
users/{uid}/conversations/{id}  title, createdAt, messages[{fromDeaf, text, time}] (≤300), summary
users/{uid}/daily/{yyyy-MM-dd}  day, points, goal          -> streak tính ở app (Learning.streak)
users/{uid}/signs/{mã ký hiệu}  box (1..5), due, seen, best -> ôn tập Leitner
users/{uid}/lessons/{mã bài}     best (0..100)                -> lộ trình học (vd. 1-2, 1-test)
users/{uid}/emergency/card      em_name, em_birth, em_blood, em_allergy, em_condition, em_contact_name, em_contact_phone, em_note (chữ, ≤200)
rateLimits/{u:uid | ip:x}       chỉ Admin SDK
```

Hội thoại đã lưu là bất biến (rules chỉ cho sửa `summary`). Thẻ khẩn cấp có bản trên máy để xem khi mất mạng
và đồng bộ vào `emergency/card`; không bao giờ gửi tới AI. Phải deploy rules mới trước khi phát hành app, nếu không
thẻ kẹt ở trạng thái "chờ đồng bộ" và bước xóa tài khoản bị từ chối.
