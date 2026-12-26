package com.signbridge;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModel;
import androidx.preference.PreferenceManager;

import com.google.android.material.transition.MaterialSharedAxis;
import com.signbridge.data.DbHelper;
import com.signbridge.data.Models.Message;
import com.signbridge.data.SignEntry;
import com.signbridge.databinding.ActivityMainBinding;
import com.signbridge.ui.Motion;
import com.signbridge.ui.OnboardingActivity;
import com.signbridge.ui.cards.QuickCardsFragment;
import com.signbridge.ui.history.EmergencyActivity;
import com.signbridge.ui.history.HistoryFragment;
import com.signbridge.ui.learn.LearnFragment;
import com.signbridge.ui.translate.TranslateFragment;

import java.util.ArrayList;
import java.util.List;

/** Màn hình chính với thanh điều hướng 4 tab nổi trên kính mờ: Phiên dịch, Câu nhanh, Học, Nhật ký. */
public class MainActivity extends AppCompatActivity {
    public static final String ACTION_EMERGENCY = "com.signbridge.EMERGENCY";
    public static final String ACTION_TRANSLATE = "com.signbridge.TRANSLATE";
    public static final String EXTRA_TAB = "tab";
    private ActivityMainBinding b;
    /** Đã mở khóa Nhật ký trong lần mở app này (khóa sinh trắc học bật trong Cài đặt). */
    private boolean historyUnlocked;
    /** Chiều cao đáy màn bị thanh tab nổi che. */
    private int navSpace;

    /**
     * Hội thoại đang diễn ra ở tab Phiên dịch. Nằm trong ViewModel vì fragment bị tạo lại mỗi lần đổi tab, và
     * được ghi nháp vào SQLite sau mỗi câu để không mất khi hệ điều hành tắt app (vd. đang khám bệnh thì nghe điện).
     */
    public static class Conversation extends ViewModel {
        public final List<Message> messages = new ArrayList<>();
        public final List<SignEntry> words = new ArrayList<>();
        /** Câu có id tới mốc này là của lần mở app trước: giữ trong nháp để lưu, không hiện lại trên màn hình. */
        public long oldDraftEnd;
        /** Câu có id tới mốc này đã được bấm xóa khỏi màn hình, nhưng vẫn thuộc hội thoại. */
        public long hiddenEnd;
        private boolean restored;

        public void restoreDraft(DbHelper db) {
            if (restored) return;
            restored = true;
            if (messages.isEmpty()) messages.addAll(db.getDraft());
            if (!messages.isEmpty()) oldDraftEnd = messages.get(messages.size() - 1).id;
        }

        /** Câu của lần mở này. Chưa có câu nào thì trả nháp lần trước, để hai cuộc hội thoại không bị gộp làm một. */
        public List<Message> toSave() {
            List<Message> current = new ArrayList<>();
            for (Message m : messages) if (m.id > oldDraftEnd) current.add(m);
            return current.isEmpty() ? new ArrayList<>(messages) : current;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        b.navBar.setClipToOutline(true);
        b.navGlass.setSource(b.container);
        ViewCompat.setOnApplyWindowInsetsListener(b.root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            int gap = getResources().getDimensionPixelSize(R.dimen.nav_gap);
            b.container.setPadding(bars.left, bars.top, bars.right, 0);
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) b.navBar.getLayoutParams();
            lp.bottomMargin = Math.max(bars.bottom, gap);
            b.navBar.setLayoutParams(lp);
            navSpace = lp.bottomMargin + lp.height + gap;
            Fragment f = getSupportFragmentManager().findFragmentById(R.id.container);
            if (f != null && f.getView() != null) padForNav(f.getView());
            return WindowInsetsCompat.CONSUMED;
        });
        getSupportFragmentManager().registerFragmentLifecycleCallbacks(new FragmentManager.FragmentLifecycleCallbacks() {
            @Override
            public void onFragmentViewCreated(@NonNull FragmentManager fm, @NonNull Fragment f, @NonNull View v, Bundle state) {
                padForNav(v);
                b.navGlass.invalidate();
            }

            @Override
            public void onFragmentViewDestroyed(@NonNull FragmentManager fm, @NonNull Fragment f) {
                b.navGlass.invalidate();
            }
        }, false);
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

    /** Lối tắt trên màn hình chính (giữ biểu tượng app) và các thông báo. */
    private void handleIntent(Intent i) {
        if (i == null) return;
        if (ACTION_EMERGENCY.equals(i.getAction())) startActivity(EmergencyActivity.intent(this, false));
        else if (ACTION_TRANSLATE.equals(i.getAction())) b.bottomNav.setSelectedItemId(R.id.nav_translate);
        else if ("learn".equals(i.getStringExtra(EXTRA_TAB))) b.bottomNav.setSelectedItemId(R.id.nav_learn);
        else if ("lecture".equals(i.getStringExtra(EXTRA_TAB))) {
            b.bottomNav.setSelectedItemId(R.id.nav_learn);
            getSupportFragmentManager().executePendingTransactions();
            Fragment f = getSupportFragmentManager().findFragmentById(R.id.container);
            if (f instanceof LearnFragment) ((LearnFragment) f).showLectures();
        }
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
        EmergencyActivity.sync(this); // tải sẵn thẻ về máy: lúc khẩn cấp có thể không có mạng
        // Quay lại app khi đang ở Nhật ký đã khóa: che lại bằng tab Phiên dịch, mở lại phải xác thực
        if (b.bottomNav.getSelectedItemId() == R.id.nav_history && needsUnlock())
            b.bottomNav.setSelectedItemId(R.id.nav_translate);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations()) historyUnlocked = false; // rời app là khóa lại
    }

    /** Vùng cuộn (hoặc cả tab) gắn tag "navPad" trong layout được chừa đáy để mục cuối không nằm dưới thanh tab. */
    private void padForNav(View tab) {
        View v = tab.findViewWithTag("navPad");
        v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), navSpace);
    }

    private static int position(Fragment f) {
        return f instanceof QuickCardsFragment ? 1 : f instanceof LearnFragment ? 2 : f instanceof HistoryFragment ? 3 : 0;
    }

    private void show(int id) {
        Fragment f;
        if (id == R.id.nav_cards) f = new QuickCardsFragment();
        else if (id == R.id.nav_learn) f = new LearnFragment();
        else if (id == R.id.nav_history) f = new HistoryFragment();
        else f = new TranslateFragment();
        Fragment old = getSupportFragmentManager().findFragmentById(R.id.container);
        if (old != null && position(f) == position(old)) return; // chạm lại tab đang mở: giữ nguyên, không tạo lại camera
        // Đổi tab: trượt theo hướng của tab trên thanh + mờ chéo
        if (old != null && Motion.enabled(this)) {
            boolean forward = position(f) > position(old);
            old.setExitTransition(new MaterialSharedAxis(MaterialSharedAxis.X, forward));
            f.setEnterTransition(new MaterialSharedAxis(MaterialSharedAxis.X, forward));
        }
        getSupportFragmentManager().beginTransaction().replace(R.id.container, f).commit();
    }
}
