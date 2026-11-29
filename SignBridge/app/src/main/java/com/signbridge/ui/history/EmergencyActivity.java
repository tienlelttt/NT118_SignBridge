package com.signbridge.ui.history;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.signbridge.databinding.ActivityEmergencyBinding;
import com.signbridge.speech.Speaker;

/** Thẻ thông tin khẩn cấp: xem toàn màn hình (cho nhân viên y tế) hoặc chỉnh sửa. */
public class EmergencyActivity extends AppCompatActivity {
    private static final String EXTRA_EDIT = "edit";
    // key | nhãn | kiểu nhập
    private static final Object[][] FIELDS = {
            {"em_name", "Họ và tên", InputType.TYPE_TEXT_FLAG_CAP_WORDS},
            {"em_birth", "Năm sinh", InputType.TYPE_CLASS_NUMBER},
            {"em_blood", "Nhóm máu", InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS},
            {"em_allergy", "Dị ứng", InputType.TYPE_TEXT_FLAG_CAP_SENTENCES},
            {"em_condition", "Bệnh nền / thuốc đang dùng", InputType.TYPE_TEXT_FLAG_CAP_SENTENCES},
            {"em_contact_name", "Người liên hệ khẩn cấp", InputType.TYPE_TEXT_FLAG_CAP_WORDS},
            {"em_contact_phone", "Số điện thoại người liên hệ", InputType.TYPE_CLASS_PHONE},
            {"em_note", "Ghi chú thêm", InputType.TYPE_TEXT_FLAG_CAP_SENTENCES},
    };

    private ActivityEmergencyBinding b;
    private SharedPreferences prefs;
    private final TextInputEditText[] inputs = new TextInputEditText[FIELDS.length];

    /** Kiểm tra dữ liệu nhập: thông tin này được đọc cho nhân viên y tế nên phải đúng định dạng. */
    private boolean validate() {
        boolean ok = true;
        for (int i = 0; i < FIELDS.length; i++) {
            String v = inputs[i].getText() == null ? "" : inputs[i].getText().toString().trim();
            String err = validateField((String) FIELDS[i][0], v);
            ((TextInputLayout) b.form.getChildAt(i)).setError(err);
            ok &= err == null;
        }
        return ok;
    }

    /** @return thông báo lỗi hoặc null (trường trống luôn hợp lệ: người dùng có quyền không khai báo) */
    static String validateField(String key, String v) {
        if (v.isEmpty()) return null;
        if (v.length() > 200) return "Tối đa 200 ký tự";
        switch (key) {
            case "em_birth":
                int y;
                try {
                    y = Integer.parseInt(v);
                } catch (NumberFormatException e) {
                    return "Nhập năm sinh, ví dụ 1990";
                }
                return y < 1900 || y > java.time.Year.now().getValue() ? "Năm sinh không hợp lệ" : null;
            case "em_blood":
                return v.toUpperCase(java.util.Locale.ROOT).replace(" ", "").matches("(A|B|AB|O)[+-]?")
                        ? null : "Nhóm máu: A, B, AB hoặc O (có thể thêm + / -)";
            case "em_contact_phone":
                return v.replaceAll("[\\s.-]", "").matches("(\\+84|0)\\d{9,10}")
                        ? null : "Số điện thoại Việt Nam, ví dụ 0912345678";
            default:
                return null;
        }
    }}
