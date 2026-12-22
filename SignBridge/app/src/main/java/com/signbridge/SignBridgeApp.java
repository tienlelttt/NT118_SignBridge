package com.signbridge;

import android.app.Application;
import android.content.Context;
import android.util.Log;

import androidx.camera.lifecycle.ProcessCameraProvider;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.PreferenceManager;

import com.signbridge.data.Cloud;
import com.signbridge.ml.HandTracker;
import com.signbridge.ml.SignSession;
import com.signbridge.ui.learn.Reminders;

public class SignBridgeApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        applyTheme(this);
        Cloud.init(this);
        Reminders.createChannel(this);
        Reminders.schedule(this);
        News.createChannel(this);
        News.sync(News.enabled(this));
        // Màn đầu tiên là camera: khởi tạo CameraX và nạp mô hình song song với lúc dựng giao diện.
        ProcessCameraProvider.getInstance(this);
        new Thread(() -> {
            HandTracker.warmUp(this);
            try {
                SignSession.classifier(this);
            } catch (Exception e) {
                Log.w("SignBridgeApp", "warm classifier", e);
            }
        }, "model-warmup").start();
    }

    public static void applyTheme(Context c) {
        String t = PreferenceManager.getDefaultSharedPreferences(c).getString("theme", "system");
        AppCompatDelegate.setDefaultNightMode("light".equals(t) ? AppCompatDelegate.MODE_NIGHT_NO
                : "dark".equals(t) ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }
}
