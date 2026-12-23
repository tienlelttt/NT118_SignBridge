# MediaPipe Tasks dùng JNI + protobuf lite: giữ nguyên tên lớp để thư viện native tìm được
-keep class com.google.mediapipe.** { *; }
-dontwarn com.google.mediapipe.**
# Flogger (bộ ghi log của MediaPipe) dò tên lớp trên ngăn xếp: bị đổi tên là MediaPipe không khởi động được ở bản release
-keep class com.google.common.flogger.** { *; }
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.protobuf.**
# LiteRT / TensorFlow Lite (JNI)
-keep class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.lite.**
# Firestore ánh xạ dữ liệu bằng phản xạ
-keepclassmembers class com.signbridge.data.** { public <fields>; public <init>(); }
# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
# Giữ số dòng để đọc báo lỗi Crashlytics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
