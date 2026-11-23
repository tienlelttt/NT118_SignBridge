package com.signbridge.ui.learn;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.tasks.Tasks;
import com.signbridge.MainActivity;
import com.signbridge.R;
import com.signbridge.data.Account;
import com.signbridge.data.Cloud;
import com.signbridge.data.UserRepository;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.TimeUnit;

/**
 * Nhắc học hằng ngày vào giờ người dùng chọn (mặc định 20:00). Không nhắc nếu hôm nay đã đạt mục tiêu.
 * Dùng WorkManager một lần/ngày rồi tự hẹn lại ngày hôm sau (sống sót qua khởi động lại máy, tiết kiệm pin).
 */
public final class Reminders {
    static final String CHANNEL = "learn_reminder", WORK = "learn_reminder";
    private static final int NOTIF_ID = 2001;

    private Reminders() {}

    public static void createChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Nhắc học ký hiệu", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("Nhắc bạn học mỗi ngày để giữ chuỗi ngày học");
        c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }

    public static boolean enabled(Context c) {
        return PreferenceManager.getDefaultSharedPreferences(c).getBoolean("reminder_on", false);
    }

    public static int hour(Context c) {
        try {
            return Integer.parseInt(PreferenceManager.getDefaultSharedPreferences(c).getString("reminder_hour", "20"));
        } catch (NumberFormatException e) {
            return 20;
        }
    }

    /** Hẹn (hoặc hủy) lần nhắc kế tiếp theo cài đặt hiện tại. */
    public static void schedule(Context c) {
        WorkManager wm = WorkManager.getInstance(c);
        if (!enabled(c)) {
            wm.cancelUniqueWork(WORK);
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next = LocalDate.now().atTime(LocalTime.of(hour(c), 0));
        if (!next.isAfter(now)) next = next.plusDays(1);
        long delay = Duration.between(now, next).toMillis();
        wm.enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, new OneTimeWorkRequest.Builder(Work.class)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS).build());
    }

    public static class Work extends Worker {
        public Work(@NonNull Context c, @NonNull WorkerParameters p) {
            super(c, p);
        }

        @NonNull
        @Override
        public Result doWork() {
            Context c = getApplicationContext();
            try {
                String text = "Dành 5 phút học vài ký hiệu mới hôm nay nhé!";
                Cloud.init(c);
                if (Account.isSignedIn()) {
                    UserRepository.Progress p = Tasks.await(UserRepository.get().loadProgress(), 20, TimeUnit.SECONDS);
                    LocalDate today = LocalDate.now();
                    if (p.todayPoints(today) >= p.goal) return Result.success(); // đã học đủ: không làm phiền
                    int streak = p.streak(today).current;
                    int due = p.due(today).size();
                    text = streak > 0 ? "🔥 Giữ chuỗi " + streak + " ngày học! Còn " + (p.goal - p.todayPoints(today))
                            + " điểm để đạt mục tiêu hôm nay." : "Hôm nay bạn chưa học ký hiệu nào.";
                    if (due > 0) text += " Có " + due + " ký hiệu cần ôn.";
                }
                showNotification(c, text);
                return Result.success();
            } catch (Exception e) {
                showNotification(c, "Dành 5 phút học vài ký hiệu mới hôm nay nhé!");
                return Result.success();
            } finally {
                schedule(c); // hẹn lần kế tiếp
            }
        }
    }

    static void showNotification(Context c, String text) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class)
                        .putExtra(MainActivity.EXTRA_TAB, "learn").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationManagerCompat.from(c).notify(NOTIF_ID, new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_school)
                .setContentTitle("SignBridge – đến giờ học rồi")
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
    }
}
