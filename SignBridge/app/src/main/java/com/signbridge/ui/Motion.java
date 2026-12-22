package com.signbridge.ui;

import android.animation.ValueAnimator;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.view.animation.AnimationUtils;

import androidx.recyclerview.widget.RecyclerView;

import com.signbridge.R;

/** Chuyển động dùng chung. Animator/stateListAnimator đã tự theo thang hiệu ứng của máy; chỉ animation kiểu cũ cần kiểm tra ở đây. */
public final class Motion {
    private Motion() {}

    /** false khi người dùng bật "Xóa hiệu ứng động" (thang animator = 0). */
    public static boolean enabled(Context c) {
        if (Build.VERSION.SDK_INT >= 26) return ValueAnimator.areAnimatorsEnabled();
        return Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f;
    }

    /** Mở màn chi tiết bung ra từ chính thẻ vừa chạm; hệ thống tắt hiệu ứng thì tự bỏ qua. */
    public static void openFrom(View card, Intent i) {
        card.getContext().startActivity(i,
                ActivityOptions.makeClipRevealAnimation(card, 0, 0, card.getWidth(), card.getHeight()).toBundle());
    }

    /** Các mục danh sách hiện so le nhẹ ở lần nạp đầu. */
    public static void listEnter(RecyclerView rv) {
        if (enabled(rv.getContext()))
            rv.setLayoutAnimation(AnimationUtils.loadLayoutAnimation(rv.getContext(), R.anim.sb_list_enter));
    }
}
