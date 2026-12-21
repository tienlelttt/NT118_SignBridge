package com.signbridge.data;

import android.content.Context;
import android.util.Log;

import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.functions.FirebaseFunctions;
import com.signbridge.BuildConfig;

/**
 * Khởi tạo Firebase. Có google-services.json: dùng máy chủ thật. Không có: bản debug nối Firebase Emulator
 * (project demo-signbridge, máy tính chạy `firebase emulators:start` trong thư mục firebase/), bản release chạy
 * hoàn toàn offline (không đăng nhập được, phiên dịch vẫn dùng bình thường).
 */
public final class Cloud {
    public static final String REGION = "asia-southeast1";
    /** Địa chỉ máy tính nhìn từ Android Emulator. */
    private static final String EMULATOR_HOST = "10.0.2.2";
    private static boolean available, emulator;

    private Cloud() {}

    public static synchronized void init(Context c) {
        if (available) return;
        try {
            if (FirebaseApp.getApps(c).isEmpty()) {
                if (!BuildConfig.DEBUG) return;
                FirebaseApp.initializeApp(c, new FirebaseOptions.Builder()
                        .setProjectId("demo-signbridge")
                        .setApplicationId("1:000000000000:android:0000000000000000")
                        .setApiKey("demo-api-key")
                        .build());
                FirebaseAuth.getInstance().useEmulator(EMULATOR_HOST, 9099);
                FirebaseFirestore.getInstance().useEmulator(EMULATOR_HOST, 8080);
                FirebaseFunctions.getInstance(REGION).useEmulator(EMULATOR_HOST, 5001);
                emulator = true;
            }
            AppCheckSetup.install();
            available = true;
        } catch (RuntimeException e) { // cấu hình hỏng không được làm sập phần phiên dịch offline
            Log.e("Cloud", "Firebase init", e);
        }
    }

    /** Có máy chủ để đăng nhập/đồng bộ/AI trực tuyến hay không. */
    public static boolean available() {
        return available;
    }

    /** Xóa dữ liệu Firestore đã đệm trên máy. Sau terminate() phải cấu hình lại instance mới (emulator). */
    static Task<Void> clearLocalCache() {
        FirebaseFirestore old = FirebaseFirestore.getInstance();
        return old.terminate().onSuccessTask(v -> old.clearPersistence()).addOnCompleteListener(t -> {
            if (emulator) FirebaseFirestore.getInstance().useEmulator(EMULATOR_HOST, 8080);
        });
    }

    public static boolean isEmulator() {
        return emulator;
    }
}
