package com.signbridge.ui.learn;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.signbridge.R;
import com.signbridge.data.DbHelper;
import com.signbridge.data.Learning;
import com.signbridge.data.SignEntry;
import com.signbridge.databinding.ActivityPracticeBinding;
import com.signbridge.ml.HandTracker;
import com.signbridge.ml.SignSession;
import com.signbridge.ml.VslClassifier;
import com.signbridge.ui.AppSettings;

import java.util.Collections;

/**
 * Luyện tập tương tác: xem động tác mẫu của người ký thật, ra dấu trước camera; mô hình VSL chấm điểm theo xác suất
 * nhận đúng ký hiệu mẫu và cho biết máy hiểu thành từ gì. Tối đa 3 lượt, lấy điểm cao nhất; đạt khi ≥ PASS và
 * mô hình xếp ký hiệu mẫu ở vị trí đầu.
 */
public class PracticeActivity extends AppCompatActivity implements SignSession.Listener {
    private static final String EXTRA_ID = "id";
    static final int PASS = 60, ATTEMPTS = 3;

    private ActivityPracticeBinding b;
    private SignSession session;
    private SignEntry entry;
    private int attempt, best;
    private boolean done;

    private final ActivityResultLauncher<String> cameraPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startCamera();
                else if (!shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) { // Android đã ngừng hỏi
                    new MaterialAlertDialogBuilder(this)
                            .setTitle("Cần quyền camera")
                            .setMessage("Hãy bật quyền Camera cho SignBridge trong Cài đặt để luyện tập.")
                            .setCancelable(false)
                            .setNegativeButton("Đóng", (d, w) -> finish())
                            .setPositiveButton("Mở Cài đặt", (d, w) -> {
                                AppSettings.open(this);
                                finish();
                            })
                            .show();
                } else {
                    Toast.makeText(this, "Cần quyền camera để luyện tập", Toast.LENGTH_LONG).show();
                    finish();
                }
            });

    public static Intent intent(Context c, long signId) {
        return new Intent(c, PracticeActivity.class).putExtra(EXTRA_ID, signId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityPracticeBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        entry = DbHelper.get(this).getSign(getIntent().getLongExtra(EXTRA_ID, -1));
        if (entry == null) {
            finish();
            return;
        }
        b.toolbar.setTitle("Luyện: " + entry.phrase);
        b.toolbar.setNavigationOnClickListener(v -> finish());
        b.signAnim.setLoop(true);
        b.signAnim.setSpeed(0.75f);
        b.signAnim.play(Collections.singletonList(entry));
        b.btnFlip.setOnClickListener(v -> {
            if (session != null) session.switchCamera();
        });
        showScore(0);
        updateStep();
        b.tvFeedback.setText("Xem động tác mẫu ở góc phải, rồi ra dấu trước camera. Hạ tay xuống khi ra dấu xong.");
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

    private void updateStep() {
        b.tvStep.setText("Lượt " + Math.min(attempt + 1, ATTEMPTS) + "/" + ATTEMPTS);
    }

    @Override
    public void onFrame(HandTracker.Result r, float progress) {
        if (done) return;
        b.overlay.setResult(r, progress > 0);
        if (progress > 0) b.tvModel.setText("Đang ghi…");
    }

    @Override
    public void onSign(VslClassifier.Result res) {
        if (done || res.top.isEmpty()) return;
        int score = Math.round(res.scoreOf(entry.code) * 100);
        VslClassifier.Candidate top = res.top.get(0);
        boolean first = top.label.equals(entry.code);
        attempt++;
        best = Math.max(best, first ? score : Math.min(score, PASS - 1));
        showScore(score);
        b.tvModel.setText(res.inferenceMs + " ms");
        int rank = -1;
        for (int i = 0; i < res.top.size(); i++) if (res.top.get(i).label.equals(entry.code)) rank = i;
        // Đóng góp dữ liệu (nếu bật): chỉ lấy lượt mô hình xếp từ mẫu trong top-3 để tránh nhãn sai (ra dấu nhầm từ)
        if (rank >= 0) com.signbridge.data.Contribution.record(this, entry.code, "practice", res.segment);
        if (first && score >= PASS) {
            b.tvFeedback.setText("✓ Chính xác! Máy nhận ra \"" + entry.phrase + "\" (" + score + "%)");
            finishPractice(true);
            return;
        }
        String heard = top.label;
        b.tvFeedback.setText(rank == 0 ? "Gần đúng – làm rõ hơn hình dạng tay và chuyển động (" + score + "%)"
                : rank > 0 ? "Gần đúng – máy còn nhầm với \"" + heard + "\". Xem lại mẫu ở tốc độ chậm."
                : "Máy hiểu thành \"" + heard + "\". Xem kỹ hướng lòng bàn tay và vị trí tay rồi thử lại.");
        if (attempt >= ATTEMPTS) finishPractice(false);
        else updateStep();
    }

    private void finishPractice(boolean pass) {
        done = true;
        b.getRoot().performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        int finalScore = pass ? Math.max(best, PASS) : best;
        LearnTracker.review(this, entry.code, pass, finalScore);
        if (pass) {
            LearnTracker.award(this, Learning.POINTS_PRACTICE_PASS);
            LearnTracker.practicePassed(this);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(pass ? "Hoàn thành \"" + entry.phrase + "\"" : "Chưa đạt \"" + entry.phrase + "\"")
                .setMessage("Điểm cao nhất: " + finalScore + "/100\n" + (pass ? (finalScore >= 85 ? "Xuất sắc! 🎉" : "Làm tốt lắm! 👍")
                        : "Xem lại động tác mẫu ở tốc độ 0.5x rồi luyện lại nhé."))
                .setCancelable(false)
                .setNegativeButton("Xong", (d, w) -> finish())
                .setPositiveButton("Luyện lại", (d, w) -> {
                    attempt = 0;
                    best = 0;
                    done = false;
                    session.resetSegment();
                    showScore(0);
                    updateStep();
                })
                .show();
    }

    private void showScore(int score) {
        b.tvScore.setText(String.valueOf(score));
        b.scoreBar.setProgressCompat(score, true);
        int color = score >= PASS ? R.color.sb_secondary : score >= 30 ? R.color.sb_tertiary : R.color.sb_error;
        b.scoreBar.setIndicatorColor(ContextCompat.getColor(this, color));
        b.tvScore.setTextColor(ContextCompat.getColor(this, color));
    }

    @Override
    public void onSessionError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
