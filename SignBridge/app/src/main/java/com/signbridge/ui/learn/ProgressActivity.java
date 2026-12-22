package com.signbridge.ui.learn;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import com.google.android.material.card.MaterialCardView;
import com.signbridge.R;
import com.signbridge.data.Account;
import com.signbridge.data.Learning;
import com.signbridge.data.UserRepository;
import com.signbridge.databinding.ActivityProgressBinding;
import com.signbridge.ui.EmojiIcons;
import com.signbridge.ui.account.LoginActivity;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

/** Tiến độ học: chuỗi ngày học, thẻ đóng băng, mục tiêu ngày, nhắc học, lịch nhiệt 35 ngày, huy hiệu. */
public class ProgressActivity extends AppCompatActivity {
    private ActivityProgressBinding b;
    private boolean binding;
    private final ActivityResultLauncher<String> notifPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    setReminder(false);
                    Toast.makeText(this, "Cần quyền thông báo để nhắc học", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityProgressBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        b.toolbar.setNavigationOnClickListener(v -> finish());
        b.btnLogin.setOnClickListener(v -> startActivity(LoginActivity.intent(this)));
        b.goalGroup.addOnButtonCheckedListener((g, id, checked) -> {
            if (!checked || binding) return;
            int goal = id == R.id.goal5 ? 5 : id == R.id.goal20 ? 20 : 10;
            if (!Account.isSignedIn()) {
                startActivity(LoginActivity.intent(this));
                return;
            }
            LearnTracker.setGoal(goal);
            render(LearnTracker.cached());
        });
        renderReminder();
        b.switchReminder.setOnCheckedChangeListener((v, on) -> {
            if (binding) return;
            setReminder(on);
            if (on && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        });
        b.rowReminderHour.setOnClickListener(v -> pickHour());
    }

    private void setReminder(boolean on) {
        PreferenceManager.getDefaultSharedPreferences(this).edit().putBoolean("reminder_on", on).apply();
        Reminders.schedule(this);
        renderReminder();
    }

    private void pickHour() {
        String[] labels = getResources().getStringArray(R.array.reminder_hour_entries);
        String[] values = getResources().getStringArray(R.array.reminder_hour_values);
        int current = java.util.Arrays.asList(values).indexOf(String.valueOf(Reminders.hour(this)));
        new MaterialAlertDialogBuilder(this)
                .setTitle("Giờ nhắc")
                .setSingleChoiceItems(labels, current, (d, which) -> {
                    PreferenceManager.getDefaultSharedPreferences(this).edit()
                            .putString("reminder_hour", values[which]).apply();
                    Reminders.schedule(this);
                    renderReminder();
                    d.dismiss();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void renderReminder() {
        boolean on = Reminders.enabled(this);
        binding = true;
        b.switchReminder.setChecked(on);
        binding = false;
        b.tvReminderHour.setText(String.format(java.util.Locale.ROOT, "%02d:00", Reminders.hour(this)));
        b.rowReminderHour.setEnabled(on);
        b.rowReminderHour.setAlpha(on ? 1f : 0.4f);
    }

    @Override
    protected void onResume() {
        super.onResume();
        b.cardLogin.setVisibility(Account.isSignedIn() ? View.GONE : View.VISIBLE);
        render(LearnTracker.cached());
        LearnTracker.refresh().addOnSuccessListener(this::render);
    }

    private void render(@Nullable UserRepository.Progress p) {
        if (isFinishing()) return;
        LocalDate today = LocalDate.now();
        Learning.Streak s = p != null ? p.streak(today) : new Learning.Streak();
        int goal = p != null ? p.goal : Learning.DEFAULT_GOAL;
        b.tvStreak.setText(String.valueOf(s.current));
        b.tvStreakDetail.setText((s.metToday ? "Hôm nay đã đạt mục tiêu ✓" : "Hôm nay còn "
                + Math.max(0, goal - (p != null ? p.todayPoints(today) : 0)) + " điểm nữa")
                + "\nKỷ lục: " + s.best + " ngày\nThẻ đóng băng: " + s.freezes + "/" + Learning.MAX_FREEZES
                + " (nhận 1 thẻ sau mỗi " + Learning.FREEZE_EVERY + " ngày liên tiếp)");
        binding = true;
        b.goalGroup.check(goal == 5 ? R.id.goal5 : goal == 20 ? R.id.goal20 : R.id.goal10);
        binding = false;

        Map<LocalDate, Float> ratio = new HashMap<>();
        if (p != null) for (Map.Entry<LocalDate, Integer> e : p.points.entrySet()) {
            Integer g = p.goals.get(e.getKey());
            ratio.put(e.getKey(), e.getValue() / (float) (g != null ? g : goal));
        }
        b.heatmap.setData(ratio, new HashSet<>(s.frozen), today);

        b.badges.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (Learning.Badge badge : Learning.badges(s.best, p != null ? p.mastered() : 0,
                p != null ? p.practicePasses : 0, p != null ? p.perfectQuizzes : 0)) {
            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = (int) (8 * d);
            if (badge.earned) card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.sb_secondary_container));
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding((int) (14 * d), (int) (12 * d), (int) (14 * d), (int) (12 * d));
            TextView emoji = new TextView(this);
            EmojiIcons.show(emoji, badge.emoji, 28, ContextCompat.getColor(this, badge.earned
                    ? R.color.sb_on_secondary_container : R.color.sb_on_surface_variant));
            emoji.setAlpha(badge.earned ? 1f : 0.35f);
            TextView text = new TextView(this);
            text.setText(badge.title + "\n" + badge.detail + (badge.earned ? " · Đã đạt ✓" : ""));
            text.setTextColor(ContextCompat.getColor(this, badge.earned ? R.color.sb_on_secondary_container
                    : R.color.sb_on_surface_variant));
            text.setPadding((int) (14 * d), 0, 0, 0);
            row.addView(emoji);
            row.addView(text);
            card.addView(row);
            card.setContentDescription(badge.title + ", " + badge.detail + (badge.earned ? ", đã đạt" : ", chưa đạt"));
            b.badges.addView(card, lp);
        }
    }
}
