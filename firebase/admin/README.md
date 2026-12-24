# Website quản trị SignBridge

Chạy trên máy của quản trị viên, chỉ nghe `127.0.0.1`. Chức năng:

- **Tổng quan**: số liệu chính, người hoạt động 30 ngày, cách đăng nhập, người dùng mới nhất.
- **Thống kê**: 7 ngày / 30 ngày / 12 tháng / từ khi phát hành (tính từ tài khoản đầu tiên): người hoạt động, đăng ký mới, tần suất, tính năng được dùng, so với kỳ trước.
- **Học tập**: điểm và tỉ lệ đạt theo bài, ký hiệu khó nhất, ký hiệu được học nhiều.
- **Bài giảng**: thêm, sửa, đăng/ẩn, xóa bài giảng video (collection `lectures`).
- **Xuất dữ liệu** (cuối trang Thống kê): 4 file CSV để phân tích, chỉ có UID, không kèm email và tên.
- **Thông báo**: gửi thông báo video mới hoặc bản cập nhật tới mọi máy đã cài app (Firebase Cloud Messaging, miễn phí).
- **Nhật ký**: ai đã làm gì, lúc nào. Không sửa hay xóa được từ website.
- **Người dùng**: thêm tài khoản email, tìm, lọc, xem chi tiết tiến độ, đổi tên và mật khẩu, khóa/mở khóa, xóa tài khoản kèm toàn bộ dữ liệu.

Không hiển thị nội dung hội thoại. Màu, logo và font Be Vietnam Pro dùng chung với app.
Không deploy máy chủ nào lên Firebase nên dùng được với gói Spark.

Cần Node 22+ và Java (cho Firestore Emulator).

```bash
cd firebase/functions && npm ci   # một lần: Firebase CLI dùng cho Emulator
cd ../admin && npm ci
```

## Chạy với Emulator (dữ liệu thử)

Cửa sổ 1:

```bash
cd firebase/functions
npx firebase emulators:start --project demo-signbridge --only auth,firestore
```

Cửa sổ 2:

```bash
cd firebase/admin
npm start                          # mở http://127.0.0.1:5055
```

Đăng nhập cần tài khoản quản trị. Emulator khởi động lại là mất, tạo lại bằng (mật khẩu tạm hiện trong cửa sổ):

```bash
cd firebase/admin
npm run admin -- add ban@example.com
```

Chưa có người dùng thì đăng ký một tài khoản từ app bản debug (Android Emulator tự nối Firebase Emulator).

## Chạy với project thật

1. Firebase Console → **Project settings → Service accounts → Generate new private key**.
2. Lưu file JSON **bên ngoài thư mục Git**. File này có toàn quyền trên project: không gửi qua chat, không commit;
   lộ thì thu hồi trong Google Cloud Console → IAM → Service Accounts → Keys.
3. Trong cửa sổ PowerShell mới:

```powershell
$env:GOOGLE_APPLICATION_CREDENTIALS = "D:\khoa\signbridge-admin.json"
cd firebase/admin
npm start
```

4. Lần đầu, trong cửa sổ khác (cũng đặt biến như trên), cấp quyền cho tài khoản của bạn:
   `npm run admin -- add email-cua-ban@gmail.com`. Tài khoản chỉ dùng Google sẽ được tạo mật khẩu tạm.
   Gỡ quyền: `npm run admin -- remove <email>`; xem danh sách: `npm run admin -- list`.

Server cần Web API key để kiểm tra mật khẩu: tự đọc từ `SignBridge/app/google-services.json`, hoặc đặt biến `FIREBASE_API_KEY`.
Góc trang hiện dòng chữ nhỏ **Project thật**; dùng Emulator thì hiện ô xanh **Dữ liệu thử (Emulator)**. Không đặt biến trên thì server luôn dùng Emulator. Cổng khác: đặt biến `PORT`.

## Kiểm thử

```bash
cd firebase/admin
npm test    # tự bật emulator; tắt emulator đang chạy trước đó
```

## Bài giảng video

- Gói Spark không có Cloud Storage nên website không nhận file video: tải video lên YouTube (chế độ không công khai)
  hoặc nơi lưu trữ khác rồi dán link https.
- Người học xem ở app: tab **Học → Bài giảng** (không cần đăng nhập). Link `.mp4` phát trong app, link khác mở bằng ứng dụng ngoài.
- Project thật cần deploy rules một lần: `npx firebase deploy --only firestore:rules`.

## Hạn mức miễn phí (Spark)

- Firestore cho 50.000 lượt đọc / 20.000 lượt ghi mỗi ngày, **app và web admin dùng chung**. Hết thì cả hai tạm không đọc được
  cho tới khoảng 14–15 giờ (giờ Việt Nam).
- Tổng quan, Thống kê, Học tập đọc toàn bộ dữ liệu học một lần rồi nhớ tạm 10 phút. Bấm **Tải số liệu mới** thì đọc lại;
  thêm/sửa/xóa cũng làm lần mở sau đọc lại. Trang Người dùng không tốn lượt đọc Firestore.
- Xem đã dùng bao nhiêu: Firebase Console → Firestore → Usage.

## Lưu ý

- Phiên đăng nhập kéo dài 8 giờ; tắt server là đăng xuất hết. Gỡ quyền hoặc khóa tài khoản quản trị có hiệu lực ngay.
- Ai lấy được file khóa service account thì không cần đăng nhập vẫn có toàn quyền: giữ file đó như mật khẩu.
- **Khóa** chặn đăng nhập mới ngay; máy đang đăng nhập sẵn vẫn đọc/ghi được tối đa khoảng 1 giờ (đến khi ID token hết hạn).
- **Xóa** giống app và Cloud Function `deleteAccount`: đánh dấu `accountDeletions/{uid}` (giữ lại vĩnh viễn để token cũ
  không ghi lại dữ liệu), xóa đệ quy `users/{uid}`, rồi xóa tài khoản Auth. Lỗi giữa chừng thì bấm xóa lại.
- Lịch sử đã lưu đệm trên điện thoại của người dùng bị xóa không được dọn từ xa.
