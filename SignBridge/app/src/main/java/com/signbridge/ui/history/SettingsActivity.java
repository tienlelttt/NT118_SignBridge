package com.signbridge.ui.history;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.signbridge.BuildConfig;
import com.signbridge.News;
import com.signbridge.R;
import com.signbridge.SignBridgeApp;
import com.signbridge.ai.GeminiClient;
import com.signbridge.databinding.ActivitySettingsBinding;
import com.signbridge.speech.Speaker;
import com.signbridge.ui.PrivacyActivity;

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
        private final ActivityResultLauncher<String> notifPermission =
                registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                    if (!granted) Toast.makeText(requireContext(),
                            "Hãy cho phép SignBridge gửi thông báo trong Cài đặt của điện thoại", Toast.LENGTH_LONG).show();
                });

        private void setupContribution() {
            com.signbridge.data.DbHelper db = com.signbridge.data.DbHelper.get(requireContext());
            Preference export = findPreference("export_contrib"), clear = findPreference("clear_contrib");
            Runnable refresh = () -> {
                int n = db.countContributions();
                if (export != null) {
                    export.setSummary(n == 0 ? "Chưa có mẫu nào" : n + " mẫu · gửi file .json.gz qua email cho quản trị");
                    export.setEnabled(n > 0);
                }
                if (clear != null) clear.setEnabled(n > 0);
            };
            refresh.run();
            SwitchPreferenceCompat on = findPreference(com.signbridge.data.Contribution.PREF);
            if (on != null) on.setOnPreferenceChangeListener((p, v) -> {
                if (!(Boolean) v) return true;
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Đóng góp mẫu ký hiệu?")
                        .setMessage("Khi luyện tập hoặc dạy ký hiệu mới, app lưu toạ độ khung xương bàn tay và thân "
                                + "(không lưu hình ảnh, không gắn tài khoản, chỉ có mã ẩn danh của máy). Dữ liệu chỉ rời "
                                + "máy khi bạn bấm \"Gửi dữ liệu\". Nhóm phát triển dùng để huấn luyện lại mô hình "
                                + "nhận dạng. Bạn có thể xóa bất cứ lúc nào.")
                        .setNegativeButton("Không", null)
                        .setPositiveButton("Đồng ý", (d, w) -> on.setChecked(true))
                        .show();
                return false;
            });
            if (export != null) export.setOnPreferenceClickListener(p -> {
                try {
                    startActivity(com.signbridge.data.Contribution.exportIntent(requireContext()));
                } catch (java.io.IOException e) {
                    Toast.makeText(requireContext(), "Không xuất được dữ liệu", Toast.LENGTH_LONG).show();
                } catch (android.content.ActivityNotFoundException e) {
                    Toast.makeText(requireContext(), "Máy chưa có ứng dụng email", Toast.LENGTH_LONG).show();
                }
                return true;
            });
            if (clear != null) clear.setOnPreferenceClickListener(p -> {
                new MaterialAlertDialogBuilder(requireContext(), R.style.ThemeOverlay_SB_Dialog_Danger)
                        .setTitle("Xóa dữ liệu đóng góp?")
                        .setMessage("Xóa vĩnh viễn " + db.countContributions() + " mẫu trên máy này (file đã gửi đi không bị ảnh hưởng).")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Xóa", (d, w) -> {
                            db.clearContributions();
                            refresh.run();
                        })
                        .show();
                return true;
            });
        }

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

            SwitchPreferenceCompat lock = findPreference("lock_history");
            if (lock != null) lock.setOnPreferenceChangeListener((p, v) -> {
                if (!(Boolean) v) return true;
                int can = BiometricManager.from(requireContext()).canAuthenticate(
                        BiometricManager.Authenticators.BIOMETRIC_WEAK | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
                if (can != BiometricManager.BIOMETRIC_SUCCESS) {
                    Toast.makeText(requireContext(), "Hãy đặt khóa màn hình (vân tay hoặc mã PIN) cho điện thoại trước",
                            Toast.LENGTH_LONG).show();
                    return false;
                }
                return true;
            });

            SwitchPreferenceCompat news = findPreference(News.PREF);
            if (news != null) news.setOnPreferenceChangeListener((p, v) -> {
                News.sync((Boolean) v);
                if ((Boolean) v && News.permissionMissing(requireContext()))
                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
                return true;
            });

            setupContribution();

            Preference theme = findPreference("theme");
            if (theme != null) theme.setOnPreferenceChangeListener((p, v) -> {
                p.getSharedPreferences().edit().putString("theme", (String) v).apply();
                SignBridgeApp.applyTheme(requireContext());
                return true;
            });
            Preference onboarding = findPreference("onboarding");
            if (onboarding != null) onboarding.setOnPreferenceClickListener(p -> {
                startActivity(com.signbridge.ui.OnboardingActivity.intent(requireContext()));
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
