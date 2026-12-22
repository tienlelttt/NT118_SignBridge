package com.signbridge.ui;

import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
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

    /** Gõ lại là lỗi cũ biến mất: không để ô đã sửa đúng vẫn đỏ. */
    public static void clearErrorOnType(TextInputLayout til) {
        til.getEditText().addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (til.isErrorEnabled()) til.setErrorEnabled(false); // thu luôn khoảng trống của dòng lỗi
            }
        });
    }

    public static void input(Context c, String title, String hint, String initial, int maxLen, OnText cb) {
        TextInputLayout til = new TextInputLayout(c, null, com.google.android.material.R.attr.textInputStyle);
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
        clearErrorOnType(til);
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
