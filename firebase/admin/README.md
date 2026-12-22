# Website quản trị SignBridge

Chạy trên máy của quản trị viên, chỉ nghe `127.0.0.1`. Chức năng:

- **Tổng quan**: số liệu chính, người hoạt động 30 ngày, cách đăng nhập, người dùng mới nhất.
- **Thống kê**: 7 ngày / 30 ngày / 12 tháng: người hoạt động, đăng ký mới, tần suất, tính năng được dùng, so với kỳ trước.
- **Học tập**: điểm và tỉ lệ đạt theo bài, ký hiệu khó nhất, ký hiệu được học nhiều.
- **Bài giảng**: thêm, sửa, đăng/ẩn, xóa bài giảng video (collection `lectures`).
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

Trang hiện dải đỏ **PROJECT THẬT**. Không đặt biến trên thì server luôn dùng Emulator. Cổng khác: đặt biến `PORT`.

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

## Lưu ý

- Ai dùng được máy này khi server đang chạy đều có quyền quản trị: trang không có đăng nhập. Xong việc thì tắt (Ctrl+C).
- **Khóa** chặn đăng nhập mới ngay; máy đang đăng nhập sẵn vẫn đọc/ghi được tối đa khoảng 1 giờ (đến khi ID token hết hạn).
- **Xóa** giống app và Cloud Function `deleteAccount`: đánh dấu `accountDeletions/{uid}` (giữ lại vĩnh viễn để token cũ
  không ghi lại dữ liệu), xóa đệ quy `users/{uid}`, rồi xóa tài khoản Auth. Lỗi giữa chừng thì bấm xóa lại.
- Lịch sử đã lưu đệm trên điện thoại của người dùng bị xóa không được dọn từ xa.
