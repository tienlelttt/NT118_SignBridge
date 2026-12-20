package com.signbridge.ui.cards;

import android.app.Dialog;
import android.content.Context;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.signbridge.R;
import com.signbridge.databinding.DialogBigTextBinding;
import com.signbridge.speech.Speaker;
import com.signbridge.ui.EmojiIcons;

/** Hiển thị một câu toàn màn hình với chữ rất lớn, phát loa và xoay 180° cho người đối diện. */
public final class BigTextDialog {
    private BigTextDialog() {}

    public static void show(Context c, String emoji, String text, int bgColorRes, int fgColorRes) {
        Dialog d = new Dialog(c, R.style.Theme_SignBridge);
        DialogBigTextBinding b = DialogBigTextBinding.inflate(d.getLayoutInflater());
        int bg = ContextCompat.getColor(c, bgColorRes), fg = ContextCompat.getColor(c, fgColorRes);
        b.root.setBackgroundColor(bg);
        EmojiIcons.show(b.tvEmoji, emoji, 72, fg);
        b.tvEmoji.setVisibility(emoji == null || emoji.isEmpty() ? View.GONE : View.VISIBLE);
        b.tvBig.setText(text);
        b.tvBig.setTextColor(fg);
        b.btnSpeak.setOnClickListener(v -> Speaker.get(c).speak(text));
        b.btnRotate.setOnClickListener(v -> b.content.animate().rotation(b.content.getRotation() == 0f ? 180f : 0f)
                .setDuration(300).start());
        b.btnClose.setOnClickListener(v -> d.dismiss());
        d.setContentView(b.getRoot());
        d.setOnDismissListener(x -> Speaker.get(c).stop());
        if (d.getWindow() != null) d.getWindow().setStatusBarColor(bg);
        d.show();
        Speaker.get(c).speak(text);
    }
}
