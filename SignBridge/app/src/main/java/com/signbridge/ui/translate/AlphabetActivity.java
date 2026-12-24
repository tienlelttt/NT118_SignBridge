package com.signbridge.ui.translate;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.signbridge.R;
import com.signbridge.databinding.ActivityAlphabetBinding;
import com.signbridge.ml.FingerspellingClassifier;
import com.signbridge.ml.HandTracker;
import com.signbridge.ml.SignSession;
import com.signbridge.ml.VslClassifier;
import com.signbridge.ui.AppSettings;
import com.signbridge.widget.AlphabetGuideView;

import java.io.IOException;
import java.util.Locale;

/**
 * Luyện bảng chữ cái: người dùng ra dấu lần lượt 29 chữ, mỗi lượt được lưu thành mẫu cá nhân (trên máy).
 * Bộ huấn luyện chỉ có 192 đoạn chữ của ít người ký (vài chữ 2–3 mẫu) nên mẫu của chính người dùng là cách
 * tăng độ chính xác nhanh nhất mà không cần huấn luyện lại.
 */
public class AlphabetActivity extends AppCompatActivity implements SignSession.Listener {
    private static final String ALPHABET = FingerspellingClassifier.ALPHABET;

    private ActivityAlphabetBinding b;
    private SignSession session;
    private int index;

    private final ActivityResultLauncher<String> cameraPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startCamera();
                else {
                    Toast.makeText(this, "Cần quyền camera để luyện chữ cái", Toast.LENGTH_LONG).show();
                    if (!shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) AppSettings.open(this);
                    finish();
                }
            });

    public static Intent intent(Context c) {
        return new Intent(c, AlphabetActivity.class);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityAlphabetBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        if (savedInstanceState != null) index = savedInstanceState.getInt("index");
        b.toolbar.setNavigationOnClickListener(v -> finish());
        b.btnFlip.setOnClickListener(v -> { if (session != null) session.switchCamera(); });
        b.btnPrev.setOnClickListener(v -> go(index - 1));
        b.btnSkip.setOnClickListener(v -> go(index + 1));
        b.btnCapture.setOnClickListener(v -> { if (session != null) session.finishSpellingLetter(); });
        go(index);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
            startCamera();
        else cameraPermission.launch(Manifest.permission.CAMERA);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("index", index);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (session != null) session.close();
    }

    private void startCamera() {
        session = new SignSession(this, this, b.previewView, 3, this);
        session.setSpellingMode(true);
    }

    private String letter() {
        return String.valueOf(ALPHABET.charAt(index));
    }

    private void go(int to) {
        if (to >= ALPHABET.length()) {
            Toast.makeText(this, getString(R.string.alphabet_done, practised()), Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        index = Math.max(0, to);
        b.btnPrev.setEnabled(index > 0);
        b.tvLetter.setText(letter().toUpperCase(Locale.ROOT));
        b.progress.setProgressCompat(index, true);
        b.tvFeedback.setText(R.string.alphabet_hint);
        b.guideHolder.removeAllViews();
        try {
            float[][] guide = SignSession.spellingClassifier(this).guide(letter());
            b.guideHolder.addView(new AlphabetGuideView(this, guide),
                    new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } catch (IOException ignored) { // thiếu mô hình: vẫn luyện được, chỉ không có hình mẫu
        }
        updateStep();
        if (session != null) { session.resetSegment(); session.continueSpelling(); }
    }

    private void updateStep() {
        int saved = 0;
        try {
            saved = SignSession.spellingClassifier(this).personalCount(letter());
        } catch (IOException ignored) {
        }
        b.tvStep.setText(getString(R.string.alphabet_step, index + 1, ALPHABET.length(), saved));
    }

    /** Số chữ đã có ít nhất một mẫu cá nhân. */
    private int practised() {
        int n = 0;
        try {
            FingerspellingClassifier c = SignSession.spellingClassifier(this);
            for (int i = 0; i < ALPHABET.length(); i++) if (c.personalCount(String.valueOf(ALPHABET.charAt(i))) > 0) n++;
        } catch (IOException ignored) {
        }
        return n;
    }

    @Override
    public void onFrame(HandTracker.Result r, float progress) {
        b.overlay.setResult(r, progress > 0);
        int status = session != null && session.isAwaitingSpelling() ? R.string.spelling_reading
                : progress > 0 ? R.string.spelling_recording : R.string.spelling_ready;
        b.tvStatus.setText(status);
    }

    @Override
    public void onSpellingResult(FingerspellingClassifier.Result result) {
        String target = letter();
        String guess = result.top.isEmpty() ? null : result.top.get(0).letter;
        session.learnSpelling(target, result);
        b.tvFeedback.setText(target.equals(guess)
                ? getString(R.string.alphabet_saved_right, target.toUpperCase(Locale.ROOT))
                : getString(R.string.alphabet_saved_wrong, guess == null ? "không rõ" : guess.toUpperCase(Locale.ROOT)));
        b.getRoot().performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        session.continueSpelling();
        // learnSpelling chạy trên luồng nền: cập nhật số mẫu sau khi lưu xong
        b.getRoot().postDelayed(() -> { if (!isFinishing()) updateStep(); }, 300);
    }

    @Override
    public void onSign(VslClassifier.Result result) {
    }

    @Override
    public void onSessionError(String message) {
        b.tvFeedback.setText(message);
    }
}
