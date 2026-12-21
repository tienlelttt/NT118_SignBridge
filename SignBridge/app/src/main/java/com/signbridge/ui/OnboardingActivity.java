package com.signbridge.ui;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

import com.google.android.material.color.MaterialColors;
import com.signbridge.R;
import com.signbridge.databinding.ActivityOnboardingBinding;

/** Hướng dẫn 3 bước khi mở app lần đầu; xem lại trong Cài đặt. Đóng (kể cả Bỏ qua, nút Back) là đã xem. */
public class OnboardingActivity extends AppCompatActivity {
    public static final String PREF = "onboarded";
    private static final int[] ICONS = {R.drawable.ic_split, R.drawable.ic_videocam, R.drawable.ic_bolt};
    private static final int[] TITLES = {R.string.onboarding_t1, R.string.onboarding_t2, R.string.onboarding_t3};
    private static final int[] BODIES = {R.string.onboarding_b1, R.string.onboarding_b2, R.string.onboarding_b3};

    private ActivityOnboardingBinding b;
    private int step;

    public static boolean needed(Context c) {
        return !PreferenceManager.getDefaultSharedPreferences(c).getBoolean(PREF, false);
    }

    public static Intent intent(Context c) {
        return new Intent(c, OnboardingActivity.class);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        if (savedInstanceState != null) step = savedInstanceState.getInt("step");
        int size = Math.round(8 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < ICONS.length; i++) {
            View dot = new View(this);
            dot.setBackgroundResource(R.drawable.bg_dot);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMarginStart(i == 0 ? 0 : size);
            b.dots.addView(dot, lp);
        }
        b.btnSkip.setOnClickListener(v -> finish());
        b.btnNext.setOnClickListener(v -> {
            if (step == ICONS.length - 1) finish();
            else render(step + 1);
        });
        render(step);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("step", step);
    }

    @Override
    public void finish() {
        PreferenceManager.getDefaultSharedPreferences(this).edit().putBoolean(PREF, true).apply();
        super.finish();
    }

    private void render(int to) {
        step = to;
        boolean last = step == ICONS.length - 1;
        b.icon.setImageResource(ICONS[step]);
        b.tvTitle.setText(TITLES[step]);
        b.tvBody.setText(BODIES[step]);
        b.btnNext.setText(last ? R.string.onboarding_start : R.string.onboarding_next);
        b.btnSkip.setVisibility(last ? View.INVISIBLE : View.VISIBLE);
        b.dots.setContentDescription(getString(R.string.onboarding_step, step + 1, ICONS.length));
        int on = MaterialColors.getColor(b.dots, androidx.appcompat.R.attr.colorPrimary);
        int off = MaterialColors.getColor(b.dots, com.google.android.material.R.attr.colorOutline);
        for (int i = 0; i < b.dots.getChildCount(); i++)
            b.dots.getChildAt(i).setBackgroundTintList(ColorStateList.valueOf(i == step ? on : off));
        b.tvTitle.setAlpha(0f);
        b.tvTitle.animate().alpha(1f).setDuration(200).start();
        b.tvBody.setAlpha(0f);
        b.tvBody.animate().alpha(1f).setDuration(200).start();
    }
}
