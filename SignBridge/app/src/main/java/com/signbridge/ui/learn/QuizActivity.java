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
import com.signbridge.data.Course;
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
 * Chế độ lộ trình: kiểm tra một bài (mọi ký hiệu + câu ghép của bài) hoặc kiểm tra cuối cấp (ngẫu nhiên trong cấp);
 * đạt Course.PASS_PERCENT thì ghi hoàn thành. Câu ghép: xem chuỗi ký hiệu, chọn nghĩa của cả câu.
 */
public class QuizActivity extends AppCompatActivity {
    public static final int QUESTIONS = 10;
    private static final String EXTRA_REVIEW = "review", EXTRA_COURSE = "course";
    private ActivityQuizBinding b;
    private List<SignEntry> pool;
    private final Map<String, SignEntry> byCode = new HashMap<>();
    private List<Question> questions;
    private int index, score;
    private boolean answered, review;
    /** Mã bài ("1-2") hoặc mã kiểm tra cấp ("1-test"); null = quiz/ôn tập tự do. */
    private String courseId;

    /** Một câu hỏi: xem chuỗi ký hiệu, chọn đáp án đúng trong options. sign = null với câu ghép (không vào Leitner). */
    private static final class Question {
        final List<SignEntry> play;
        final String answer;
        final List<String> options;
        final SignEntry sign;

        Question(List<SignEntry> play, String answer, List<String> options, SignEntry sign) {
            this.play = play;
            this.answer = answer;
            this.options = options;
            this.sign = sign;
        }
    }

    public static Intent intent(Context c, boolean review) {
        return new Intent(c, QuizActivity.class).putExtra(EXTRA_REVIEW, review);
    }

    /** Kiểm tra một bài (mã bài) hoặc cả cấp (Level.testId()). */
    public static Intent course(Context c, String id) {
        return new Intent(c, QuizActivity.class).putExtra(EXTRA_COURSE, id);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityQuizBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        review = getIntent().getBooleanExtra(EXTRA_REVIEW, false);
        courseId = getIntent().getStringExtra(EXTRA_COURSE);
        Course.Lesson lesson = courseId != null ? Course.lesson(courseId) : null;
        Course.Level level = courseId != null ? Course.level(courseId) : null;
        b.toolbar.setTitle(lesson != null ? "Kiểm tra: " + lesson.title
                : level != null ? "Kiểm tra cuối cấp " + level.number + " (" + level.band + ")"
                : review ? "Ôn tập" : "Quiz");
        b.toolbar.setNavigationOnClickListener(v -> finish());
        b.signAnim.setLoop(true);
        b.signAnim.setOnClickListener(v -> b.signAnim.restart());
        pool = DbHelper.get(this).getAllSigns();
        for (SignEntry e : pool) byCode.put(e.code, e);
        start();
    }

    private void start() {
        questions = courseId != null ? courseQuestions() : freeQuestions();
        b.progress.setMax(questions.size());
        index = 0;
        score = 0;
        if (questions.isEmpty()) {
            finish();
            return;
        }
        show();
    }

    /** Ôn các ký hiệu đến hạn, hoặc 10 ký hiệu ngẫu nhiên (ưu tiên camera nhận được). */
    private List<Question> freeQuestions() {
        List<SignEntry> signs = new ArrayList<>();
        if (review) {
            UserRepository.Progress p = LearnTracker.cached();
            Map<String, SignEntry> byId = new HashMap<>();
            for (SignEntry e : pool) byId.put(UserRepository.docId(e.code), e);
            if (p != null) for (String id : p.due(LocalDate.now())) if (byId.containsKey(id)) signs.add(byId.get(id));
        }
        if (signs.isEmpty()) {
            for (SignEntry e : pool) if (e.verified) signs.add(e);
            if (signs.size() < 4) signs = new ArrayList<>(pool);
        }
        Collections.shuffle(signs);
        List<Question> out = new ArrayList<>();
        for (SignEntry e : signs.subList(0, Math.min(QUESTIONS, signs.size()))) out.add(signQuestion(e, null));
        return out;
    }

    /** Bài: mọi ký hiệu + câu ghép của bài. Cấp: 15 ký hiệu ngẫu nhiên + tối đa 5 câu ghép của cả cấp. */
    private List<Question> courseQuestions() {
        Course.Lesson lesson = Course.lesson(courseId);
        Course.Level level = lesson != null ? lesson.level : Course.level(courseId);
        List<Question> out = new ArrayList<>();
        if (level == null) return out;
        List<SignEntry> scope = new ArrayList<>(); // đáp án nhiễu lấy trong phạm vi đang học trước
        for (String c : lesson != null ? lesson.codes : level.codes()) if (byCode.containsKey(c)) scope.add(byCode.get(c));
        List<SignEntry> asked = new ArrayList<>(scope);
        Collections.shuffle(asked);
        if (lesson == null) asked = asked.subList(0, Math.min(Course.LEVEL_TEST_SIGNS, asked.size()));
        for (SignEntry e : asked) out.add(signQuestion(e, scope));
        List<Course.Sentence> sentences = new ArrayList<>(lesson != null ? lesson.sentences : level.sentences());
        List<Course.Sentence> distract = new ArrayList<>(level.sentences());
        Collections.shuffle(sentences);
        if (lesson == null && sentences.size() > 5) sentences = sentences.subList(0, 5);
        for (Course.Sentence s : sentences) {
            List<SignEntry> seq = new ArrayList<>();
            for (String c : s.codes) if (byCode.containsKey(c)) seq.add(byCode.get(c));
            if (seq.size() != s.codes.size()) continue;
            List<String> opts = new ArrayList<>();
            opts.add(s.meaning);
            Collections.shuffle(distract);
            for (Course.Sentence o : distract) if (opts.size() < 4 && !opts.contains(o.meaning)) opts.add(o.meaning);
            Collections.shuffle(opts);
            out.add(new Question(seq, s.meaning, opts, null));
        }
        Collections.shuffle(out);
        return out;
    }

    /** Đáp án nhiễu: trong phạm vi bài/cấp trước, rồi cùng chủ đề, rồi bất kỳ. */
    private Question signQuestion(SignEntry q, List<SignEntry> scope) {
        List<String> opts = new ArrayList<>();
        opts.add(q.phrase);
        List<SignEntry> near = new ArrayList<>(), same = new ArrayList<>(), other = new ArrayList<>();
        if (scope != null) for (SignEntry o : scope) if (o.id != q.id) near.add(o);
        for (SignEntry o : pool) if (o.id != q.id) (o.topic.equals(q.topic) ? same : other).add(o);
        Collections.shuffle(near);
        Collections.shuffle(same);
        Collections.shuffle(other);
        for (SignEntry o : near) if (opts.size() < 4 && !opts.contains(o.phrase)) opts.add(o.phrase);
        for (SignEntry o : same) if (opts.size() < 3 && !opts.contains(o.phrase)) opts.add(o.phrase);
        for (SignEntry o : other) if (opts.size() < 4 && !opts.contains(o.phrase)) opts.add(o.phrase);
        Collections.shuffle(opts);
        return new Question(Collections.singletonList(q), q.phrase, opts, q);
    }

    private void show() {
        answered = false;
        Question q = questions.get(index);
        b.progress.setProgressCompat(index, true);
        b.tvQuestion.setText("Câu " + (index + 1) + "/" + questions.size());
        b.tvPrompt.setText(q.sign != null ? "Ký hiệu này có nghĩa là gì?" : "Chuỗi ký hiệu này nói gì?");
        b.tvScore.setText(score + " điểm");
        b.signAnim.play(q.play);
        b.options.removeAllViews();
        int gap = (int) (8 * getResources().getDisplayMetrics().density);
        for (String o : q.options) {
            MaterialButton btn = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btn.setText(o);
            btn.setTextSize(17);
            btn.setMinHeight((int) (54 * getResources().getDisplayMetrics().density));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = gap;
            btn.setOnClickListener(v -> answer(btn, q, o.equals(q.answer)));
            btn.setTag(o.equals(q.answer));
            b.options.addView(btn, lp);
        }
    }

    private void answer(MaterialButton chosen, Question q, boolean correct) {
        if (answered) return;
        answered = true;
        if (correct) {
            score++;
            LearnTracker.award(this, Learning.POINTS_QUIZ_CORRECT);
        }
        if (q.sign != null) LearnTracker.review(this, q.sign.code, correct, -1);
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
        }, correct ? 900 : q.sign != null ? 1800 : 2600);
    }

    private void finishQuiz() {
        b.progress.setProgressCompat(questions.size(), true);
        if (courseId != null) {
            finishCourse();
            return;
        }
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

    private void finishCourse() {
        int total = questions.size(), pct = Course.percent(score, total);
        boolean pass = Course.passed(score, total);
        LearnTracker.lessonResult(this, courseId, pct);
        Course.Lesson lesson = Course.lesson(courseId);
        Course.Level level = lesson != null ? lesson.level : Course.level(courseId);
        Course.Lesson next = lesson != null ? Course.after(lesson)
                : level.number < Course.LEVELS.size() ? Course.LEVELS.get(level.number).lessons.get(0) : null;
        String msg = "Đúng " + score + "/" + total + " câu (" + pct + "%).\n" + (pass
                ? (lesson != null ? "Bạn đã hoàn thành bài này. " : "Bạn đã qua cấp " + level.number + " (" + level.band + ")! ")
                + (next != null ? "Tiếp theo: " + next.title + "." : "Bạn đã đi hết lộ trình 🎉")
                : "Cần " + Course.PASS_PERCENT + "% để qua. Xem lại các ký hiệu trả lời sai rồi làm lại nhé.");
        MaterialAlertDialogBuilder d = new MaterialAlertDialogBuilder(this)
                .setTitle(pass ? (pct == 100 ? "Xuất sắc! 🏆" : "Đạt! 🎉") : "Chưa đạt")
                .setMessage(msg)
                .setCancelable(false)
                .setNegativeButton("Về lộ trình", (x, w) -> finish())
                .setPositiveButton("Làm lại", (x, w) -> start());
        if (pass && next != null) d.setPositiveButton("Học tiếp", (x, w) -> {
            startActivity(next.alphabet ? com.signbridge.ui.translate.AlphabetActivity.intent(this)
                    : LessonActivity.intent(this, next.id));
            finish();
        }).setNeutralButton("Làm lại", (x, w) -> start());
        d.show();
    }
}
