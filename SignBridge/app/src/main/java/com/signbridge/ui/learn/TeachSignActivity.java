package com.signbridge.ui.learn;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.signbridge.R;
import com.signbridge.data.DbHelper;
import com.signbridge.databinding.ActivityTeachBinding;
import com.signbridge.ml.HandTracker;
import com.signbridge.ml.SignSession;
import com.signbridge.ml.VslClassifier;
import com.signbridge.ui.AppSettings;

import java.util.ArrayList;
import java.util.List;

/**
 * Dạy app một ký hiệu mới (few-shot): ra dấu 5 lần, lưu embedding trung bình làm nguyên mẫu. Lấp chỗ trống từ vựng
 * (xin chào, cảm ơn, tên riêng, biến thể vùng miền) mà không cần huấn luyện lại mô hình. Lưu trên máy, không cần tài khoản.
 */
public class TeachSignActivity extends AppCompatActivity implements SignSession.Listener {
    static final int SAMPLES = 5;
    /** Mẫu quá khác các mẫu trước (cosine thấp) thường là ra dấu nhầm: yêu cầu làm lại. */
    static final float MIN_CONSISTENCY = 0.5f;
    private ActivityTeachBinding b;
    private SignSession session;
    private DbHelper db;
    private final List<float[]> samples = new ArrayList<>();
    private String phrase;
    private boolean recording;

    private final ActivityResultLauncher<String> cameraPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startCamera();
                else {
                    Toast.makeText(this, "Cần quyền camera để dạy ký hiệu", Toast.LENGTH_LONG).show();
                    if (!shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) AppSettings.open(this);
                    finish();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityTeachBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        db = DbHelper.get(this);
        b.toolbar.setNavigationOnClickListener(v -> finish());
        com.signbridge.ui.Dialogs.clearErrorOnType(b.tilPhrase);
        b.btnFlip.setOnClickListener(v -> {
            if (session != null) session.switchCamera();
        });
        b.btnStart.setOnClickListener(v -> toggle());
        renderCustom();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
            startCamera();
        else cameraPermission.launch(Manifest.permission.CAMERA);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (session != null) session.close();
    }

    private void startCamera() {
        session = new SignSession(this, this, b.previewView, 3, this);
    }

    private void toggle() {
        if (recording) {
            recording = false;
            samples.clear();
            b.btnStart.setText("Bắt đầu ghi 5 mẫu");
            b.tvStatus.setText("Đã hủy");
            b.samplesBar.setProgressCompat(0, true);
            return;
        }
        String p = b.etPhrase.getText() == null ? "" : b.etPhrase.getText().toString().trim();
        if (p.isEmpty()) {
            b.tilPhrase.setError("Nhập từ cần dạy");
            return;
        }
        if (p.length() > 40) {
            b.tilPhrase.setError("Tối đa 40 ký tự");
            return;
        }
        b.tilPhrase.setError(null);
        phrase = p;
        samples.clear();
        recording = true;
        if (session != null) session.resetSegment();
        b.btnStart.setText("Hủy");
        b.tvStatus.setText("Ra dấu \"" + phrase + "\" – mẫu 1/" + SAMPLES + ", hạ tay khi xong");
    }

    @Override
    public void onFrame(HandTracker.Result r, float progress) {
        b.overlay.setResult(r, progress > 0);
    }

    @Override
    public void onSign(VslClassifier.Result res) {
        if (!recording) return;
        float[] sample = res.embedding;
        if (!samples.isEmpty()) {
            float[] taught = VslClassifier.prototype(samples);
            sample = res.closest(taught);
            float cos = VslClassifier.cosine(taught, sample);
            if (cos < MIN_CONSISTENCY) {
                b.tvStatus.setText("Mẫu này khác các mẫu trước – hãy ra dấu lại giống lần trước");
                return;
            }
        }
        samples.add(sample);
        com.signbridge.data.Contribution.record(this, phrase, "teach", res.segment);
        b.getRoot().performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        b.samplesBar.setProgressCompat(samples.size(), true);
        if (samples.size() < SAMPLES) {
            b.tvStatus.setText("Tốt! Mẫu " + (samples.size() + 1) + "/" + SAMPLES);
            return;
        }
        for (float[] s : samples) db.addCustomSample(phrase, s);
        SignSession.reloadCustom(this);
        recording = false;
        b.btnStart.setText("Bắt đầu ghi 5 mẫu");
        b.tvStatus.setText("Đã dạy \"" + phrase + "\" ✓");
        b.etPhrase.setText("");
        b.samplesBar.setProgressCompat(0, true);
        renderCustom();
    }

    private void renderCustom() {
        b.chipCustom.removeAllViews();
        List<String> phrases = new ArrayList<>(db.getCustomSamples().keySet());
        b.tvEmpty.setVisibility(phrases.isEmpty() ? View.VISIBLE : View.GONE);
        for (String p : phrases) {
            Chip c = new Chip(this);
            c.setText(p);
            c.setCloseIconVisible(true);
            c.setCloseIconContentDescription("Xóa ký hiệu " + p);
            c.setOnCloseIconClickListener(v -> new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_SB_Dialog_Danger)
                    .setTitle("Xóa ký hiệu \"" + p + "\"?")
                    .setMessage("App sẽ không nhận ra ký hiệu tự dạy này nữa.")
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Xóa", (d, w) -> {
                        db.deleteCustomSign(p);
                        SignSession.reloadCustom(this);
                        renderCustom();
                    })
                    .show());
            b.chipCustom.addView(c);
        }
    }

    @Override
    public void onSessionError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        b.tvStatus.setText(message);
    }
}
