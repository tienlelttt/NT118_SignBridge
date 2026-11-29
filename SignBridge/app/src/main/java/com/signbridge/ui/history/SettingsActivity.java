package com.signbridge.ui.history;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.core.content.ContextCompat;
import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.signbridge.BuildConfig;
import com.signbridge.R;
import com.signbridge.SignBridgeApp;
import com.signbridge.ai.GeminiClient;
import com.signbridge.databinding.ActivitySettingsBinding;
import com.signbridge.speech.Speaker;
import com.signbridge.ui.PrivacyActivity;
import com.signbridge.ui.learn.Reminders;

/** Cài đặt: nhắc học, AI trực tuyến (cần đồng ý), giọng đọc, nhận diện, khóa Nhật ký, giao diện, quyền riêng tư. */
public class SettingsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivitySettingsBinding b = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        b.toolbar.setNavigationOnClickListener(v -> finish());
        if (savedInstanceState == null)
            getSupportFragmentManager().beginTransaction().replace(R.id.settingsContainer, new Prefs()).commit();
    }

    public static class Prefs extends PreferenceFragmentCompat {
        private final ActivityResultLauncher<String> notifPermission = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    SwitchPreferenceCompat p = findPreference("reminder_on");
                    if (!granted && p != null) {
                        p.setChecked(false);
                        Toast.makeText(requireContext(), "Cần quyền thông báo để nhắc học", Toast.LENGTH_LONG).show();
                    }
                    Reminders.schedule(requireContext());
                });

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            setPreferencesFromResource(R.xml.preferences, rootKey);
            GeminiClient ai = GeminiClient.get(requireContext());

            // Key cá nhân chỉ dùng khi phát triển; bản phát hành gọi AI qua máy chủ (key nằm ở máy chủ)
            PreferenceCategory cat = findPreference("cat_ai");
            if (!BuildConfig.DEBUG && cat != null) {
                Preference k = findPreference("gemini_key"), m = findPreference("gemini_model");
                if (k != null) cat.removePreference(k);
                if (m != null) cat.removePreference(m);
            }
            EditTextPreference key = findPreference("gemini_key");
            if (key != null) {
                key.setOnBindEditTextListener(et -> et.setInputType(
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD));
                key.setSummaryProvider(p -> {
                    String v = ((EditTextPreference) p).getText();
                    return v == null || v.isEmpty() ? "Để trống: dùng máy chủ SignBridge"
                            : "Đã nhập (•••• " + v.substring(Math.max(0, v.length() - 4)) + ")";
                });
            }
            SwitchPreferenceCompat aiOn = findPreference("ai_enabled");
            if (aiOn != null) aiOn.setOnPreferenceChangeListener((p, v) -> {
                if (!(Boolean) v || ai.hasConsent()) return true;
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Bật AI trực tuyến?")
                        .setMessage("Khi bật, các từ ký hiệu bạn ra dấu, câu người nghe nói và hội thoại bạn chọn tóm tắt "
                                + "sẽ được gửi tới máy chủ SignBridge và Google Gemini để xử lý. Thẻ khẩn cấp không bao giờ "
                                + "được gửi. Bạn có thể tắt bất cứ lúc nào; khi tắt, phiên dịch vẫn chạy offline.")
                        .setNegativeButton("Không", null)
                        .setNeutralButton("Chính sách", (d, w) -> startActivity(new Intent(requireContext(), PrivacyActivity.class)))
                        .setPositiveButton("Đồng ý & bật", (d, w) -> {
                            ai.setConsent(true);
                            aiOn.setChecked(true);
                        })
                        .show();
                return false;
            });
            Preference test = findPreference("test_ai");
            if (test != null) test.setOnPreferenceClickListener(p -> {
                p.setSummary("Đang kiểm tra…");
                ai.ping(new GeminiClient.ResultCallback<String>() {
                    @Override
                    public void onResult(String r) {
                        p.setSummary("✓ Kết nối thành công – AI phản hồi: " + r);
                    }

                    @Override
                    public void onError(String m) {
                        p.setSummary("✗ " + m);
                    }
                });
                return true;
            });

            Preference voice = findPreference("test_voice");
            if (voice != null) voice.setOnPreferenceClickListener(p -> {
                if (!Speaker.get(requireContext()).speak("Xin chào, tôi là SignBridge. Rất vui được giúp bạn giao tiếp."))
                    Speaker.openTtsSettings(requireContext());
                return true;
            });

            SwitchPreferenceCompat reminder = findPreference("reminder_on");
            if (reminder != null) reminder.setOnPreferenceChangeListener((p, v) -> {
                if ((Boolean) v && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(requireContext(),
                        Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
                }
                p.getPreferenceManager().getSharedPreferences().edit().putBoolean("reminder_on", (Boolean) v).apply();
                Reminders.schedule(requireContext());
                return true;
            });
            Preference hour = findPreference("reminder_hour");
            if (hour != null) hour.setOnPreferenceChangeListener((p, v) -> {
                p.getSharedPreferences().edit().putString("reminder_hour", (String) v).apply();
                Reminders.schedule(requireContext());
                return true;
            });

            Preference theme = findPreference("theme");
            if (theme != null) theme.setOnPreferenceChangeListener((p, v) -> {
                p.getSharedPreferences().edit().putString("theme", (String) v).apply();
                SignBridgeApp.applyTheme(requireContext());
                return true;
            });
            Preference privacy = findPreference("privacy");
            if (privacy != null) privacy.setOnPreferenceClickListener(p -> {
                startActivity(new Intent(requireContext(), PrivacyActivity.class));
                return true;
            });
            Preference about = findPreference("about");
            if (about != null) about.setTitle("SignBridge " + BuildConfig.VERSION_NAME);
        }
    }
}
