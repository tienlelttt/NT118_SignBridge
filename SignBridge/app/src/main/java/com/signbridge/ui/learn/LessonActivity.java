package com.signbridge.ui.learn;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.signbridge.data.Course;
import com.signbridge.data.DbHelper;
import com.signbridge.data.SignEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Một bài trong lộ trình: (1) học từng ký hiệu như thẻ ghi nhớ, (2) xem các ký hiệu ghép thành câu,
 * (3) làm bài kiểm tra (đạt ≥ 80% là xong bài), (4) thực hành trước camera các ký hiệu camera nhận được.
 */
public class LessonActivity extends AppCompatActivity {
    private static final String EXTRA_ID = "lesson";
    private com.signbridge.databinding.ActivityLessonBinding b;
    private Course.Lesson lesson;
    private final List<SignEntry> words = new ArrayList<>();
    private int index;
    private boolean slow;

    public static Intent intent(Context c, String lessonId) {
        return new Intent(c, LessonActivity.class).putExtra(EXTRA_ID, lessonId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = com.signbridge.databinding.ActivityLessonBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        lesson = Course.lesson(getIntent().getStringExtra(EXTRA_ID));
        if (lesson == null) {
            finish();
            return;
        }
        DbHelper db = DbHelper.get(this);
        for (String code : lesson.codes) {
            SignEntry e = db.getSignByCode(code);
            if (e != null) words.add(e); // mô hình mới bỏ nhãn: bỏ qua thay vì lỗi
        }
        if (words.isEmpty()) {
            finish();
            return;
        }
        if (savedInstanceState != null) index = Math.min(savedInstanceState.getInt("index"), words.size() - 1);
        b.toolbar.setTitle("Bài " + lesson.id.replace('-', '.') + " · " + lesson.title);
        b.toolbar.setSubtitle("Cấp " + lesson.level.number + " · " + lesson.level.name + " (" + lesson.level.band + ")");
        b.toolbar.setNavigationOnClickListener(v -> finish());
        b.tvGoal.setText("🎯 Sau bài này bạn có thể: " + lesson.goal.toLowerCase(new java.util.Locale("vi")) + ".");
        b.tvTip.setText(lesson.tip);
        b.wordProgress.setMax(words.size());

        b.signAnim.setLoop(true);
        b.signAnim.setOnClickListener(v -> b.signAnim.restart());
        b.btnPrev.setOnClickListener(v -> showWord(index - 1));
        b.btnNext.setOnClickListener(v -> {
            if (index < words.size() - 1) showWord(index + 1);
            else startQuiz();
        });
        b.btnSlow.setOnClickListener(v -> {
            slow = !slow;
            b.signAnim.setSpeed(slow ? 0.5f : 1f);
            b.btnSlow.setText(slow ? "0.5x" : "1x");
            b.btnSlow.setContentDescription(slow ? "Đang phát chậm, chạm để phát bình thường" : "Phát chậm 0.5x");
        });
        b.btnSlow.setContentDescription("Phát chậm 0.5x");
        b.btnDetail.setOnClickListener(v -> startActivity(SignDetailActivity.intent(this, words.get(index).id)));
        b.btnQuiz.setText("3. Kiểm tra bài (" + (words.size() + lesson.sentences.size()) + " câu)");
        b.btnQuiz.setOnClickListener(v -> startQuiz());
        b.btnCamera.setOnClickListener(v -> pickPractice());
        buildSentences();
        showWord(index);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (lesson == null) return;
        Integer best = LearnTracker.lessons().get(lesson.id);
        boolean done = Course.done(lesson, LearnTracker.lessons());
        b.tvStatus.setText(done ? "✓ Đã hoàn thành bài này" + (best != null ? " · điểm cao nhất " + best + "%" : " (qua bài kiểm tra cấp)")
                : best != null ? "Điểm cao nhất " + best + "% – cần " + Course.PASS_PERCENT + "% để hoàn thành bài"
                : "Học hết từ vựng rồi làm bài kiểm tra, đạt " + Course.PASS_PERCENT + "% là hoàn thành bài.");
        boolean anyCamera = false;
        for (SignEntry e : words) anyCamera |= e.verified;
        b.btnCamera.setEnabled(anyCamera);
        if (!anyCamera) b.btnCamera.setText("4. Thực hành camera (bài này chưa có ký hiệu camera nhận được)");
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("index", index);
    }

    private void showWord(int i) {
        index = Math.max(0, Math.min(words.size() - 1, i));
        SignEntry e = words.get(index);
        b.signAnim.play(Collections.singletonList(e));
        b.tvCurrent.setText(e.phrase);
        b.signAnim.setContentDescription("Hình động ký hiệu " + e.phrase + ", chạm để phát lại");
        b.tvCount.setText((index + 1) + "/" + words.size());
        b.wordProgress.setProgressCompat(index + 1, true);
        b.btnPrev.setEnabled(index > 0);
        b.btnNext.setText(index < words.size() - 1 ? "Tiếp" : "Kiểm tra");
        LearnTracker.seen(this, e.code);
    }

    private void buildSentences() {
        boolean has = !lesson.sentences.isEmpty();
        b.tvSentencesTitle.setVisibility(has ? android.view.View.VISIBLE : android.view.View.GONE);
        b.tvSentencesHint.setVisibility(has ? android.view.View.VISIBLE : android.view.View.GONE);
        DbHelper db = DbHelper.get(this);
        int gap = (int) (8 * getResources().getDisplayMetrics().density);
        for (Course.Sentence s : lesson.sentences) {
            List<SignEntry> seq = new ArrayList<>();
            StringBuilder gloss = new StringBuilder();
            for (String code : s.codes) {
                SignEntry e = db.getSignByCode(code);
                if (e == null) continue;
                seq.add(e);
                gloss.append(gloss.length() > 0 ? " – " : "").append(e.phrase.toUpperCase(new java.util.Locale("vi")));
            }
            if (seq.isEmpty()) continue;
            MaterialButton btn = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btn.setAllCaps(false);
            btn.setText(s.meaning + "\n" + gloss);
            btn.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            btn.setOnClickListener(v -> {
                b.signAnim.play(seq);
                b.tvCurrent.setText(s.meaning);
                b.signAnim.setContentDescription("Chuỗi ký hiệu: " + gloss + ". Nghĩa: " + s.meaning);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = gap;
            b.sentences.addView(btn, lp);
        }
    }

    private void startQuiz() {
        startActivity(QuizActivity.course(this, lesson.id));
    }

    /** Chọn một ký hiệu camera nhận được trong bài; ký hiệu điểm luyện thấp nhất (chưa luyện) xếp đầu. */
    private void pickPractice() {
        List<SignEntry> cam = new ArrayList<>();
        for (SignEntry e : words) if (e.verified) cam.add(e);
        cam.sort((x, y) -> Integer.compare(LearnTracker.best(x.code), LearnTracker.best(y.code)));
        String[] names = new String[cam.size()];
        for (int i = 0; i < cam.size(); i++) {
            int best = LearnTracker.best(cam.get(i).code);
            names[i] = cam.get(i).phrase + (best >= 0 ? "  ·  tốt nhất " + best + "/100" : "  ·  chưa luyện");
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Luyện ký hiệu nào?")
                .setItems(names, (d, i) -> startActivity(PracticeActivity.intent(this, cam.get(i).id)))
                .setNegativeButton("Đóng", null)
                .show();
    }
}
