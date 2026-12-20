package com.signbridge;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModel;
import androidx.preference.PreferenceManager;

import com.signbridge.data.DbHelper;
import com.signbridge.data.Models.Message;
import com.signbridge.data.SignEntry;
import com.signbridge.databinding.ActivityMainBinding;
import com.signbridge.ui.OnboardingActivity;
import com.signbridge.ui.cards.QuickCardsFragment;
import com.signbridge.ui.history.EmergencyActivity;
import com.signbridge.ui.history.HistoryFragment;
import com.signbridge.ui.learn.LearnFragment;
import com.signbridge.ui.translate.TranslateFragment;

import java.util.ArrayList;
import java.util.List;

/** Màn hình chính với thanh điều hướng 4 tab: Phiên dịch, Câu nhanh, Từ điển & Học, Nhật ký. */
public class MainActivity extends AppCompatActivity {
    public static final String ACTION_EMERGENCY = "com.signbridge.EMERGENCY";
    public static final String ACTION_TRANSLATE = "com.signbridge.TRANSLATE";
    public static final String EXTRA_TAB = "tab";
    private ActivityMainBinding b;
    /** Đã mở khóa Nhật ký trong lần mở app này (khóa sinh trắc học bật trong Cài đặt). */
    private boolean historyUnlocked;

    /**
     * Hội thoại đang diễn ra ở tab Phiên dịch. Nằm trong ViewModel vì fragment bị tạo lại mỗi lần đổi tab, và
     * được ghi nháp vào SQLite sau mỗi câu để không mất khi hệ điều hành tắt app (vd. đang khám bệnh thì nghe điện).
     */
    public static class Conversation extends ViewModel {
        public final List<Message> messages = new ArrayList<>();
        public final List<SignEntry> words = new ArrayList<>();
        private boolean restored;

        public void restoreDraft(DbHelper db) {
            if (restored) return;
            restored = true;
            if (messages.isEmpty()) messages.addAll(db.getDraft());
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        b.bottomNav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_history && needsUnlock()) {
                unlockHistory();
                return false;
            }
            show(item.getItemId());
            return true;
        });
        if (savedInstanceState == null) {
            show(R.id.nav_translate);
            handleIntent(getIntent());
        }
        if (savedInstanceState == null && OnboardingActivity.needed(this)) startActivity(OnboardingActivity.intent(this));
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    /** Lối tắt trên màn hình chính (giữ biểu tượng app) và thông báo nhắc học. */
    private void handleIntent(Intent i) {
        if (i == null) return;
        if (ACTION_EMERGENCY.equals(i.getAction())) startActivity(EmergencyActivity.intent(this, false));
        else if (ACTION_TRANSLATE.equals(i.getAction())) b.bottomNav.setSelectedItemId(R.id.nav_translate);
        else if ("learn".equals(i.getStringExtra(EXTRA_TAB))) b.bottomNav.setSelectedItemId(R.id.nav_learn);
    }

    private boolean needsUnlock() {
        return !historyUnlocked && PreferenceManager.getDefaultSharedPreferences(this).getBoolean("lock_history", false)
                && BiometricManager.from(this).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS;
    }

    static final int AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK
            | BiometricManager.Authenticators.DEVICE_CREDENTIAL;

    private void unlockHistory() {
        new BiometricPrompt(this, ContextCompat.getMainExecutor(this), new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                historyUnlocked = true;
                b.bottomNav.setSelectedItemId(R.id.nav_history);
            }
        }).authenticate(new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Mở Nhật ký")
                .setSubtitle("Xác thực để xem hội thoại đã lưu và thẻ khẩn cấp")
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build());
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Quay lại app khi đang ở Nhật ký đã khóa: che lại bằng tab Phiên dịch, mở lại phải xác thực
        if (b.bottomNav.getSelectedItemId() == R.id.nav_history && needsUnlock())
            b.bottomNav.setSelectedItemId(R.id.nav_translate);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations()) historyUnlocked = false; // rời app là khóa lại
    }

    private void show(int id) {
        Fragment f;
        if (id == R.id.nav_cards) f = new QuickCardsFragment();
        else if (id == R.id.nav_learn) f = new LearnFragment();
        else if (id == R.id.nav_history) f = new HistoryFragment();
        else f = new TranslateFragment();
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(R.animator.sb_tab_enter, R.animator.sb_tab_exit)
                .replace(R.id.container, f)
                .commit();
    }
}
