package com.signbridge;

import android.app.Application;
import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.PreferenceManager;

import com.signbridge.data.Cloud;
import com.signbridge.ui.learn.Reminders;

public class SignBridgeApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        applyTheme(this);
        Cloud.init(this);
        Reminders.createChannel(this);
        Reminders.schedule(this);
    }

    public static void applyTheme(Context c) {
        String t = PreferenceManager.getDefaultSharedPreferences(c).getString("theme", "system");
        AppCompatDelegate.setDefaultNightMode("light".equals(t) ? AppCompatDelegate.MODE_NIGHT_NO
                : "dark".equals(t) ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }
}
