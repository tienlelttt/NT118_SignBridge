package com.signbridge;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.signbridge.data.Cloud;

import java.util.Map;

/**
 * Thông báo quản trị viên gửi từ website (firebase/admin): video mới, bản cập nhật. Mọi máy bật thông báo cùng theo dõi
 * một chủ đề FCM nên không cần lưu mã máy lên máy chủ. Dữ liệu: kind (lecture | update), title, body, version.
 */
public final class News extends FirebaseMessagingService {
    public static final String PREF = "news_on";
    private static final String CHANNEL = "news", TOPIC = "news";
    private static final int NOTIF_LECTURE = 2002, NOTIF_UPDATE = 2003;

    public static void createChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Video mới và bản cập nhật", NotificationManager.IMPORTANCE_DEFAULT);
        c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }

    public static boolean enabled(Context c) {
        return PreferenceManager.getDefaultSharedPreferences(c).getBoolean(PREF, true);
    }

    /** Theo dõi hoặc thôi theo dõi chủ đề; mất mạng thì FCM tự làm lại sau. Emulator không có FCM. */
    public static void sync(boolean on) {
        if (!Cloud.available() || Cloud.isEmulator()) return;
        FirebaseMessaging fcm = FirebaseMessaging.getInstance();
        fcm.setAutoInitEnabled(on);
        if (on) fcm.subscribeToTopic(TOPIC);
        else fcm.unsubscribeFromTopic(TOPIC);
    }

    public static boolean permissionMissing(Context c) {
        return Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED;
    }

    /** true đúng một lần, nếu đang bật thông báo mà Android 13+ chưa cho phép. */
    public static boolean shouldAskPermission(Context c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        if (!enabled(c) || !permissionMissing(c) || prefs.getBoolean("news_asked", false)) return false;
        prefs.edit().putBoolean("news_asked", true).apply();
        return true;
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        show(this, message.getData());
    }

    /** Bỏ qua loại lạ (bản app cũ nhận loại mới) và bản cập nhật mà máy đã có. */
    static boolean relevant(Map<String, String> d, int installedVersion) {
        String title = d.get("title");
        if (title == null || title.isEmpty()) return false;
        if ("lecture".equals(d.get("kind"))) return true;
        if (!"update".equals(d.get("kind"))) return false;
        try {
            return Integer.parseInt(String.valueOf(d.get("version"))) > installedVersion;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @SuppressLint("MissingPermission") // permissionMissing đã kiểm tra, lint không nhìn xuyên qua hàm
    static void show(Context c, Map<String, String> d) {
        if (!enabled(c) || permissionMissing(c) || !relevant(d, BuildConfig.VERSION_CODE)) return;
        boolean update = "update".equals(d.get("kind"));
        int id = update ? NOTIF_UPDATE : NOTIF_LECTURE;
        Intent target = update
                ? new Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=" + BuildConfig.APPLICATION_ID))
                : new Intent(c, MainActivity.class).putExtra(MainActivity.EXTRA_TAB, "lecture").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        // Mã yêu cầu riêng để không ghi đè PendingIntent của thông báo nhắc học
        PendingIntent open = PendingIntent.getActivity(c, id, target, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationManagerCompat.from(c).notify(id, new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(update ? R.drawable.ic_hand : R.drawable.ic_videocam)
                .setContentTitle(d.get("title"))
                .setContentText(d.get("body"))
                .setStyle(new NotificationCompat.BigTextStyle().bigText(d.get("body")))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
    }
}
