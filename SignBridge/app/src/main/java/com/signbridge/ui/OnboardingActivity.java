package com.signbridge.ui;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.signbridge.R;
import com.signbridge.data.DbHelper;
import com.signbridge.data.SignEntry;
import com.signbridge.databinding.ActivityOnboardingBinding;
import com.signbridge.databinding.OnboardingArtSignBinding;
import com.signbridge.databinding.PageOnboardingBinding;
import com.signbridge.widget.SignAnimationView;

import java.util.ArrayList;
import java.util.List;

/** Hướng dẫn 3 trang khi mở app lần đầu; xem lại trong Cài đặt. Đóng (kể cả Bỏ qua, nút Back) là đã xem. */
public class OnboardingActivity extends AppCompatActivity {
    public static final String PREF = "onboarded";
    private static final int[] ART = {R.layout.onboarding_art_split, R.layout.onboarding_art_sign, R.layout.onboarding_art_help};
    private static final int[] TITLES = {R.string.onboarding_t1, R.string.onboarding_t2, R.string.onboarding_t3};
    private static final int[] BODIES = {R.string.onboarding_b1, R.string.onboarding_b2, R.string.onboarding_b3};

    private ActivityOnboardingBinding b;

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
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(getWindow(), b.getRoot());
        bars.setAppearanceLightStatusBars(false); // nền luôn đậm ở cả hai chế độ sáng/tối
        bars.setAppearanceLightNavigationBars(false);
        for (int i = 0; i < ART.length; i++) {
            View dot = new View(this);
            dot.setBackgroundResource(R.drawable.bg_onboarding_dot);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(8), px(8));
            lp.setMarginEnd(px(8));
            b.dots.addView(dot, lp);
        }
        renderDots(0);
        b.pager.setAdapter(new Pages());
        b.pager.setPageTransformer(OnboardingActivity::parallax);
        b.pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageScrolled(int pos, float offset, int offsetPx) {
                b.aurora.setPage(pos + offset);
                renderDots(pos + offset);
            }

            @Override
            public void onPageSelected(int pos) {
                boolean last = pos == ART.length - 1;
                b.btnNext.setText(last ? R.string.onboarding_start : R.string.onboarding_next);
                b.btnSkip.setVisibility(last ? View.INVISIBLE : View.VISIBLE);
                b.dots.setContentDescription(getString(R.string.onboarding_step, pos + 1, ART.length));
            }
        });
        b.btnSkip.setOnClickListener(v -> finish());
        b.btnNext.setOnClickListener(v -> {
            int next = b.pager.getCurrentItem() + 1;
            if (next == ART.length) finish();
            else b.pager.setCurrentItem(next, Motion.enabled(this));
        });
    }

    @Override
    public void finish() {
        PreferenceManager.getDefaultSharedPreferences(this).edit().putBoolean(PREF, true).apply();
        super.finish();
    }

    private int px(float dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    /** Chấm của trang đang xem giãn thành vạch, chuyển dần theo ngón tay. */
    private void renderDots(float page) {
        for (int i = 0; i < b.dots.getChildCount(); i++) {
            View dot = b.dots.getChildAt(i);
            float on = Math.max(0f, 1f - Math.abs(page - i));
            dot.getLayoutParams().width = px(8 + 20 * on);
            dot.setAlpha(0.45f + 0.55f * on);
        }
        b.dots.requestLayout();
    }

    /** Vuốt trang: minh họa và chữ trôi lệch tốc độ nhau tạo chiều sâu. */
    private static void parallax(View page, float pos) {
        float p = Math.max(-1f, Math.min(1f, pos)), w = page.getWidth();
        View art = page.findViewById(R.id.art);
        art.setTranslationX(p * w * 0.25f);
        art.setScaleX(1f - 0.15f * Math.abs(p));
        art.setScaleY(1f - 0.15f * Math.abs(p));
        page.findViewById(R.id.tvTitle).setTranslationX(p * w * 0.1f);
        page.findViewById(R.id.tvBody).setTranslationX(p * w * 0.3f);
        page.setAlpha(1f - Math.abs(p));
    }

    private class Pages extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @Override
        public int getItemViewType(int pos) {
            return pos;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int pos) {
            PageOnboardingBinding v = PageOnboardingBinding.inflate(getLayoutInflater(), parent, false);
            v.tvTitle.setText(TITLES[pos]);
            v.tvBody.setText(BODIES[pos]);
            View art = LayoutInflater.from(parent.getContext()).inflate(ART[pos], v.art, false);
            v.art.addView(art);
            if (Motion.enabled(parent.getContext())) {
                ObjectAnimator bob = ObjectAnimator.ofFloat(art, View.TRANSLATION_Y, -px(5), px(5));
                bob.setDuration(2600);
                bob.setRepeatCount(ObjectAnimator.INFINITE);
                bob.setRepeatMode(ObjectAnimator.REVERSE);
                bob.start();
            }
            return new RecyclerView.ViewHolder(v.getRoot()) {};
        }

        @Override
        public void onViewAttachedToWindow(@NonNull RecyclerView.ViewHolder h) {
            if (h.getItemViewType() == 1) playDemo(OnboardingArtSignBinding.bind(h.itemView.findViewById(R.id.demoArt)));
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {}

        @Override
        public int getItemCount() {
            return ART.length;
        }
    }

    /** Ký hiệu thật trong từ điển, lặp lại; nhãn đổi theo từ đang ra dấu. */
    private void playDemo(OnboardingArtSignBinding art) {
        List<SignEntry> signs = new ArrayList<>();
        for (String code : new String[]{"chào", "bạn"}) {
            SignEntry e = DbHelper.get(this).getSignByCode(code);
            if (e != null) signs.add(e);
        }
        art.demoSign.setLoop(true);
        art.demoSign.setListener(new SignAnimationView.Listener() {
            @Override
            public void onEntryChanged(int i) {
                art.tvDemoSign.setText(signs.get(i).phrase);
            }

            @Override
            public void onFinished() {}
        });
        art.demoSign.play(signs);
    }
}
