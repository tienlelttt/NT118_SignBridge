package com.signbridge.ui.learn;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.signbridge.R;
import com.signbridge.data.DbHelper;
import com.signbridge.data.Learning;
import com.signbridge.data.SignEntry;
import com.signbridge.data.UserRepository;
import com.signbridge.databinding.ActivityQuizBinding;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Quiz trắc nghiệm: xem động tác ký hiệu của người ký thật, chọn nghĩa đúng trong 4 đáp án.
 * Chế độ ôn tập: hỏi các ký hiệu đến hạn theo Leitner; mỗi câu trả lời cập nhật lịch ôn (khi đã đăng nhập).
 * Đáp án nhiễu ưu tiên cùng chủ đề để câu hỏi không quá dễ.
 */
public class QuizActivity extends AppCompatActivity {
    public static final int QUESTIONS = 10;
    private static final String EXTRA_REVIEW = "review";
    private ActivityQuizBinding b;
    private List<SignEntry> pool;
    private List<SignEntry> questions;
    private int index, score;
    private boolean answered, review;

    public static Intent intent(Context c, boolean review) {
        return new Intent(c, QuizActivity.class).putExtra(EXTRA_REVIEW, review);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityQuizBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        review = getIntent().getBooleanExtra(EXTRA_REVIEW, false);
        b.toolbar.setTitle(review ? "Ôn tập" : "Quiz");
        b.toolbar.setNavigationOnClickListener(v -> finish());
        b.signAnim.setLoop(true);
        b.signAnim.setOnClickListener(v -> b.signAnim.restart());
        pool = DbHelper.get(this).getAllSigns();
        start();
    }

    private void start() {
        questions = new ArrayList<>();
        if (review) {
            UserRepository.Progress p = LearnTracker.cached();
            Map<String, SignEntry> byId = new HashMap<>();
            for (SignEntry e : pool) byId.put(UserRepository.docId(e.code), e);
            if (p != null) for (String id : p.due(LocalDate.now())) if (byId.containsKey(id)) questions.add(byId.get(id));
        }
        if (questions.isEmpty()) {
            for (SignEntry e : pool) if (e.verified) questions.add(e);
            if (questions.size() < 4) questions = new ArrayList<>(pool);
        }
        Collections.shuffle(questions);
        questions = new ArrayList<>(questions.subList(0, Math.min(QUESTIONS, questions.size())));
        b.progress.setMax(questions.size());
        index = 0;
        score = 0;
        if (questions.isEmpty()) {
            finish();
            return;
        }
        show();
    }

    private void show() {
        answered = false;
        SignEntry q = questions.get(index);
        b.progress.setProgressCompat(index, true);
        b.tvQuestion.setText("Câu " + (index + 1) + "/" + questions.size() + " · Ký hiệu này nghĩa là gì?");
        b.tvScore.setText(score + " điểm");
        b.signAnim.play(Collections.singletonList(q));

        List<SignEntry> opts = new ArrayList<>();
        opts.add(q);
        List<SignEntry> same = new ArrayList<>(), other = new ArrayList<>();
        for (SignEntry o : pool) if (o.id != q.id) (o.topic.equals(q.topic) ? same : other).add(o);
        Collections.shuffle(same);
        Collections.shuffle(other);
        for (SignEntry o : same) if (opts.size() < 3) opts.add(o);
        for (SignEntry o : other) if (opts.size() < 4) opts.add(o);
        Collections.shuffle(opts);
        b.options.removeAllViews();
        int gap = (int) (8 * getResources().getDisplayMetrics().density);
        for (SignEntry o : opts) {
            MaterialButton btn = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btn.setText(o.phrase);
            btn.setTextSize(17);
            btn.setMinHeight((int) (54 * getResources().getDisplayMetrics().density));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = gap;
            btn.setOnClickListener(v -> answer(btn, q, o == q));
            btn.setTag(o == q);
            b.options.addView(btn, lp);
        }
    }

    private void answer(MaterialButton chosen, SignEntry q, boolean correct) {
        if (answered) return;
        answered = true;
        if (correct) {
            score++;
            LearnTracker.award(this, Learning.POINTS_QUIZ_CORRECT);
        }
        LearnTracker.review(this, q.code, correct, -1);
        for (int i = 0; i < b.options.getChildCount(); i++) {
            MaterialButton btn = (MaterialButton) b.options.getChildAt(i);
            boolean isRight = (boolean) btn.getTag();
            if (isRight || btn == chosen) {
                int bg = isRight ? R.color.sb_secondary_container : R.color.sb_error_container;
                int fg = isRight ? R.color.sb_on_secondary_container : R.color.sb_on_error_container;
                btn.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, bg)));
                btn.setTextColor(ContextCompat.getColor(this, fg));
                btn.setText((isRight ? "✓ " : "✗ ") + btn.getText());
            }
        }
        b.tvScore.setText(score + " điểm");
        b.options.postDelayed(() -> {
            if (isFinishing()) return;
            if (++index < questions.size()) show();
            else finishQuiz();
        }, correct ? 900 : 1800);
    }

    private void finishQuiz() {
        b.progress.setProgressCompat(questions.size(), true);
        UserRepository.Progress p = LearnTracker.cached();
        boolean record = p != null && score > p.quizBest && !review;
        if (!review) LearnTracker.quizFinished(this, score, questions.size());
        new MaterialAlertDialogBuilder(this)
                .setTitle(record ? "Kỷ lục mới! 🏆" : review ? "Ôn tập xong" : "Kết thúc quiz")
                .setMessage("Bạn trả lời đúng " + score + "/" + questions.size() + " câu."
                        + (review ? "\nKý hiệu trả lời sai sẽ được hỏi lại vào ngày mai." : ""))
                .setCancelable(false)
                .setNegativeButton("Thoát", (d, w) -> finish())
                .setPositiveButton(review ? "Ôn tiếp" : "Chơi lại", (d, w) -> start())
                .show();
    }
}
