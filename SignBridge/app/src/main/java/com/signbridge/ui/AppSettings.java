package com.signbridge.ui;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;

/** Mở trang cài đặt của app — lối duy nhất để bật lại quyền khi Android đã ngừng hỏi (từ chối 2 lần). */
public final class AppSettings {
    private AppSettings() {}

    public static void open(Context c) {
        c.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", c.getPackageName(), null)));
    }
}
