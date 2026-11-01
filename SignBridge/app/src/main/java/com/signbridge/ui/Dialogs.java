package com.signbridge.ui;

import android.content.Context;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.FrameLayout;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Hộp thoại nhập chữ theo style Material 3 của app: có bộ đếm ký tự, không cho lưu chuỗi rỗng. */
public final class Dialogs {
    public interface OnText {
        void onText(String text);
    }

    private Dialogs() {}

    public static void input(Context c, String title, String hint, String initial, int maxLen, OnText cb) {
        TextInputLayout til = new TextInputLayout(c, null, com.google.android.material.R.attr.textInputOutlinedStyle);
        til.setHint(hint);
        til.setCounterEnabled(true);
        til.setCounterMaxLength(maxLen);
        TextInputEditText et = new TextInputEditText(til.getContext());
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setMaxLines(4);
        et.setText(initial);
        et.setSelectAllOnFocus(true);
        et.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(maxLen)});
        til.addView(et);
        int pad = (int) (20 * c.getResources().getDisplayMetrics().density);
        FrameLayout box = new FrameLayout(c);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(til);
        AlertDialog d = new MaterialAlertDialogBuilder(c)
                .setTitle(title)
                .setView(box)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xong", null)
                .create();
        d.setOnShowListener(x -> {
            et.requestFocus();
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String t = et.getText() == null ? "" : et.getText().toString().trim();
                if (t.isEmpty()) {
                    til.setError("Không được để trống");
                    return;
                }
                d.dismiss();
                cb.onText(t);
            });
        });
        if (d.getWindow() != null) d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        d.show();
    }
}
