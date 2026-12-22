package com.signbridge.ui;

import android.graphics.drawable.Drawable;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.appcompat.content.res.AppCompatResources;

import com.signbridge.R;

import java.util.HashMap;
import java.util.Map;

/**
 * Vẽ icon Lucide thay cho emoji đã lưu (thẻ Câu nhanh, huy hiệu). Dữ liệu trong DB giữ nguyên emoji;
 * emoji người dùng tự gõ mà không có trong bảng thì vẫn hiện dạng chữ.
 */
public final class EmojiIcons {
    private EmojiIcons() {}

    private static final Map<String, Integer> MAP = new HashMap<>();

    static {
        String[] emoji = {"🧏", "🚑", "🆘", "🔥", "🚓", "🤕", "💊", "🩺", "🤒", "📝", "🙏", "👂", "🚻", "⏳",
                "💵", "💳", "🛍", "🗣", "❓", "🚪", "💬", "📅", "🏅", "💯", "🌱", "🌳", "📚", "📷", "🎯", "🧠", "🤟"};
        int[] icon = {R.drawable.ic_ear_off, R.drawable.ic_ambulance, R.drawable.ic_siren, R.drawable.ic_flame,
                R.drawable.ic_police, R.drawable.ic_bandage, R.drawable.ic_pill, R.drawable.ic_stethoscope,
                R.drawable.ic_thermometer, R.drawable.ic_notebook_pen, R.drawable.ic_heart_handshake, R.drawable.ic_ear,
                R.drawable.ic_toilet, R.drawable.ic_hourglass, R.drawable.ic_banknote, R.drawable.ic_credit_card,
                R.drawable.ic_shopping_bag, R.drawable.ic_speech, R.drawable.ic_help, R.drawable.ic_door_open,
                R.drawable.ic_chat, R.drawable.ic_calendar_check, R.drawable.ic_medal, R.drawable.ic_trophy,
                R.drawable.ic_sprout, R.drawable.ic_tree, R.drawable.ic_library, R.drawable.ic_camera,
                R.drawable.ic_target, R.drawable.ic_quiz, R.drawable.ic_hand};
        if (emoji.length != icon.length) throw new AssertionError("EmojiIcons: emoji/icon lengths differ");
        for (int i = 0; i < emoji.length; i++) MAP.put(emoji[i], icon[i]);
    }

    /** Icon cho emoji, 0 nếu không có. Bỏ ký tự chọn biến thể U+FE0F ("🛍️" == "🛍"). */
    @DrawableRes
    public static int of(String emoji) {
        if (emoji == null) return 0;
        Integer res = MAP.get(emoji.replace("\uFE0F", "").trim());
        return res == null ? 0 : res;
    }

    /** Hiện icon (sizeDp, tô màu color) ở đầu TextView; emoji lạ thì hiện nguyên chữ. */
    public static void show(TextView tv, String emoji, int sizeDp, @ColorInt int color) {
        int res = of(emoji);
        Drawable d = res == 0 ? null : AppCompatResources.getDrawable(tv.getContext(), res);
        if (d == null) {
            tv.setCompoundDrawablesRelative(null, null, null, null);
            tv.setText(emoji);
            return;
        }
        d = d.mutate();
        int px = Math.round(sizeDp * tv.getResources().getDisplayMetrics().density);
        d.setBounds(0, 0, px, px);
        d.setTint(color);
        tv.setText(null);
        tv.setCompoundDrawablesRelative(d, null, null, null);
    }
}
