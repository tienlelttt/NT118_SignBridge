package com.signbridge.ui.learn;

import android.content.Context;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.signbridge.data.Account;
import com.signbridge.data.Learning;
import com.signbridge.data.UserRepository;
import com.signbridge.data.UserRepository.Progress;
import com.signbridge.data.UserRepository.SignProgress;

import java.time.LocalDate;

/**
 * Ghi nhận hoạt động học: chỉ lưu khi đã đăng nhập (yêu cầu nghiệp vụ). Chưa đăng nhập vẫn học được bình thường,
 * app nhắc một lần mỗi phiên rằng tiến độ không được lưu. Giữ bản sao tiến độ trong bộ nhớ để giao diện cập nhật
 * ngay (Firestore ghi offline được, đồng bộ sau).
 */
public final class LearnTracker {
    @Nullable
    private static Progress cache;
    private static String cacheUid;
    private static boolean warned;

    private LearnTracker() {}

    /** Đọc lại tiến độ của tài khoản hiện tại (null nếu chưa đăng nhập). */
    public static Task<Progress> refresh() {
        String uid = Account.uid();
        if (uid == null) {
            cache = null;
            return Tasks.forResult(null);
        }
        return UserRepository.get().loadProgress().addOnSuccessListener(p -> {
            cache = p;
            cacheUid = uid;
        });
    }

    @Nullable
    public static Progress cached() {
        String uid = Account.uid();
        return uid != null && uid.equals(cacheUid) ? cache : null;
    }

    public static int goal() {
        Progress p = cached();
        return p != null ? p.goal : Learning.DEFAULT_GOAL;
    }

    private static boolean canSave(Context c) {
        if (Account.isSignedIn()) return true;
        if (!warned) {
            warned = true;
            Toast.makeText(c, "Chưa đăng nhập: tiến độ học lần này không được lưu", Toast.LENGTH_LONG).show();
        }
        return false;
    }

    public static void award(Context c, int points) {
        if (!canSave(c)) return;
        UserRepository.get().addPoints(points, goal());
        Progress p = cached();
        if (p != null) p.points.merge(LocalDate.now(), points, Integer::sum);
    }

    /** Lần đầu mở xem một ký hiệu: đưa vào lịch ôn tập và +1 điểm. */
    public static void seen(Context c, String code) {
        Progress p = cached();
        if (!Account.isSignedIn() || p == null || p.signs.containsKey(UserRepository.docId(code))) return;
        UserRepository.get().markSeen(code);
        SignProgress s = new SignProgress();
        s.due = LocalDate.now().plusDays(1).toString();
        p.signs.put(UserRepository.docId(code), s);
        award(c, Learning.POINTS_NEW_SIGN);
    }

    /** Kết quả một lần ôn (quiz hoặc luyện camera); practiceScore = -1 nếu không phải luyện camera. */
    public static void review(Context c, String code, boolean correct, int practiceScore) {
        if (!canSave(c)) return;
        Progress p = cached();
        String id = UserRepository.docId(code);
        SignProgress cur = p != null ? p.signs.get(id) : null;
        UserRepository.get().recordReview(code, cur, correct, practiceScore);
        if (p != null) {
            Learning.Card next = Learning.review(cur != null ? cur.card() : new Learning.Card(), correct, LocalDate.now());
            SignProgress s = cur != null ? cur : new SignProgress();
            s.box = next.box;
            s.due = next.due.toString();
            if (practiceScore > s.best) s.best = practiceScore;
            p.signs.put(id, s);
        }
    }

    public static void practicePassed(Context c) {
        if (!Account.isSignedIn()) return;
        UserRepository.get().incrementCounter("practicePasses");
        Progress p = cached();
        if (p != null) p.practicePasses++;
    }

    public static void quizFinished(Context c, int score, int total) {
        if (!Account.isSignedIn()) return;
        Progress p = cached();
        if (score == total && total >= 10) {
            UserRepository.get().incrementCounter("perfectQuizzes");
            if (p != null) p.perfectQuizzes++;
        }
        if (p == null || score > p.quizBest) {
            UserRepository.get().setQuizBest(score);
            if (p != null) p.quizBest = score;
        }
    }

    /** Kết quả bài kiểm tra của một bài hoặc của cả cấp trong lộ trình; chỉ ghi khi cao hơn điểm cũ. */
    public static void lessonResult(Context c, String lessonId, int percent) {
        if (!canSave(c)) return;
        Progress p = cached();
        Integer old = p != null ? p.lessons.get(lessonId) : null;
        if (old != null && old >= percent) return;
        UserRepository.get().setLessonBest(lessonId, percent);
        if (p != null) p.lessons.put(lessonId, percent);
    }

    /** Điểm % cao nhất từng bài (rỗng nếu chưa đăng nhập). */
    public static java.util.Map<String, Integer> lessons() {
        Progress p = cached();
        return p != null ? p.lessons : java.util.Collections.emptyMap();
    }

    public static void setGoal(int goal) {
        if (!Account.isSignedIn()) return;
        UserRepository.get().setGoal(goal);
        Progress p = cached();
        if (p != null) {
            p.goal = goal;
            p.goals.put(LocalDate.now(), goal);
        }
    }

    /** Điểm luyện tập tốt nhất của một ký hiệu (-1 nếu chưa luyện hoặc chưa đăng nhập). */
    public static int best(String code) {
        Progress p = cached();
        SignProgress s = p != null ? p.signs.get(UserRepository.docId(code)) : null;
        return s != null ? s.best : -1;
    }
}
