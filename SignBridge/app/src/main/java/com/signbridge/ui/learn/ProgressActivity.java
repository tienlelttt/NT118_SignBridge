package com.signbridge.ui.learn;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.signbridge.R;
import com.signbridge.data.Account;
import com.signbridge.data.Learning;
import com.signbridge.data.UserRepository;
import com.signbridge.databinding.ActivityProgressBinding;
import com.signbridge.ui.account.LoginActivity;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

/** Thành tích: chuỗi ngày học, thẻ đóng băng, mục tiêu ngày, lịch nhiệt 35 ngày, huy hiệu. */
public class ProgressActivity extends AppCompatActivity {
    private ActivityProgressBinding b;
    private boolean binding;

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
        b.tvStreak.setText("🔥 " + s.current);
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
            emoji.setText(badge.emoji);
            emoji.setTextSize(28);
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
