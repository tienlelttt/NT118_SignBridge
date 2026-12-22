package com.signbridge.ui;

import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import com.signbridge.databinding.ViewStateBinding;

/** Ba trạng thái của một vùng nội dung chưa có gì để hiện: đang tải, trống, lỗi kèm nút Thử lại. */
public final class States {
    private States() {}

    public static void loading(ViewStateBinding v, String text) {
        show(v, 0, text, null, null);
    }

    public static void message(ViewStateBinding v, @DrawableRes int icon, String text) {
        show(v, icon, text, null, null);
    }

    public static void error(ViewStateBinding v, String text, Runnable retry) {
        show(v, com.signbridge.R.drawable.ic_cloud_off, text, "Thử lại", retry);
    }

    public static void action(ViewStateBinding v, @DrawableRes int icon, String text, String label, Runnable action) {
        show(v, icon, text, label, action);
    }

    private static void show(ViewStateBinding v, @DrawableRes int icon, String text,
                             @Nullable String label, @Nullable Runnable action) {
        v.getRoot().setVisibility(View.VISIBLE);
        v.stateSpinner.setVisibility(icon == 0 ? View.VISIBLE : View.GONE);
        v.stateIconBox.setVisibility(icon == 0 ? View.GONE : View.VISIBLE);
        v.stateIcon.setImageResource(icon);
        v.stateText.setText(text);
        v.stateButton.setText(label);
        v.stateButton.setVisibility(action == null ? View.GONE : View.VISIBLE);
        v.stateButton.setOnClickListener(action == null ? null : x -> action.run());
    }
}
