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

    public static Intent intent(Context c, boolean edit) {
        return new Intent(c, EmergencyActivity.class).putExtra(EXTRA_EDIT, edit);
    }

    /** Tóm tắt nhiều dòng "Nhãn: giá trị" của các trường đã điền. */
    public static String summary(Context c) {
        SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(c);
        StringBuilder sb = new StringBuilder();
        for (Object[] f : FIELDS) {
            String v = p.getString((String) f[0], "").trim();
            if (v.isEmpty()) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(f[1]).append(": ").append(v);
        }
        return sb.toString();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityEmergencyBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        prefs = PreferenceManager.getDefaultSharedPreferences(this);
        b.toolbar.setNavigationOnClickListener(v -> finish());
        buildForm();
        if (getIntent().getBooleanExtra(EXTRA_EDIT, false) || summary(this).isEmpty()) showEdit();
        else showView();
    }

    private void buildForm() {
        int gap = (int) (10 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < FIELDS.length; i++) {
            TextInputLayout til = new TextInputLayout(this, null,
                    com.google.android.material.R.attr.textInputStyle);
            til.setHint((String) FIELDS[i][1]);
            TextInputEditText et = new TextInputEditText(til.getContext());
            int flags = (int) FIELDS[i][2];
            boolean numeric = flags == InputType.TYPE_CLASS_NUMBER || flags == InputType.TYPE_CLASS_PHONE;
            et.setInputType(numeric ? flags : InputType.TYPE_CLASS_TEXT | flags);
            et.setText(prefs.getString((String) FIELDS[i][0], ""));
            til.addView(et);
            com.signbridge.ui.Dialogs.clearErrorOnType(til);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            b.form.addView(til, i, lp);
            inputs[i] = et;
        }
        b.btnSave.setOnClickListener(v -> {
            if (!validate()) return;
            SharedPreferences.Editor e = prefs.edit();
            for (int i = 0; i < FIELDS.length; i++)
                e.putString((String) FIELDS[i][0], inputs[i].getText() == null ? "" : inputs[i].getText().toString().trim());
            e.apply();
            Toast.makeText(this, "Đã lưu thẻ khẩn cấp", Toast.LENGTH_SHORT).show();
            showView();
        });
    }

    /** Kiểm tra dữ liệu nhập: thông tin này được đọc cho nhân viên y tế nên phải đúng định dạng. */
    private boolean validate() {
        boolean ok = true;
        for (int i = 0; i < FIELDS.length; i++) {
            String v = inputs[i].getText() == null ? "" : inputs[i].getText().toString().trim();
            String err = validateField((String) FIELDS[i][0], v);
            ((TextInputLayout) b.form.getChildAt(i)).setError(err);
            if (ok && err != null) inputs[i].requestFocus(); // cuộn tới ô sai đầu tiên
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
    }

    private void dial(String number) {
        startActivity(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)));
    }

    private void showEdit() {
        b.toolbar.setTitle("Sửa thẻ khẩn cấp");
        b.viewMode.setVisibility(View.GONE);
        b.editMode.setVisibility(View.VISIBLE);
    }

    private void showView() {
        String info = summary(this);
        b.toolbar.setTitle("Thẻ khẩn cấp");
        b.editMode.setVisibility(View.GONE);
        b.viewMode.setVisibility(View.VISIBLE);
        b.tvInfo.setText(info);
        String phone = prefs.getString("em_contact_phone", "").trim();
        b.btnCall.setEnabled(!phone.isEmpty());
        b.btnCall.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))));
        b.btnSpeakInfo.setOnClickListener(v -> Speaker.get(this).speak(
                "Tôi là người khiếm thính. " + info.replace('\n', '.')));
        b.btn115.setOnClickListener(v -> dial("115"));
        b.btn114.setOnClickListener(v -> dial("114"));
        b.btn113.setOnClickListener(v -> dial("113"));
        b.btnSms.setEnabled(!phone.isEmpty());
        // Mở app nhắn tin với nội dung soạn sẵn: người dùng tự bấm gửi (không cần quyền SMS)
        b.btnSms.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + phone))
                .putExtra("sms_body", "KHẨN CẤP: Tôi cần giúp đỡ. Tôi là người khiếm thính, không gọi điện được. "
                        + "Hãy nhắn tin lại hoặc đến chỗ tôi.\n" + info)));
    }
}
