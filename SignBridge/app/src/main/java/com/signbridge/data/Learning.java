package com.signbridge.data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Quy tắc nghiệp vụ học tập (không phụ thuộc Android/Firebase để kiểm thử được):
 * điểm mỗi hoạt động, chuỗi ngày học (streak) có thẻ đóng băng, ôn tập ngắt quãng Leitner, huy hiệu.
 * Ngày luôn là ngày theo giờ địa phương của máy (LocalDate.now()), không phải UTC.
 */
public final class Learning {
    public static final int POINTS_NEW_SIGN = 1, POINTS_QUIZ_CORRECT = 1, POINTS_PRACTICE_PASS = 3, POINTS_REVIEW = 1;
    public static final int[] GOALS = {5, 10, 20};
    public static final int DEFAULT_GOAL = 10;
    public static final int MAX_FREEZES = 2, FREEZE_EVERY = 7;
    /** Khoảng ôn lại (ngày) của hộp Leitner 1..5. */
    static final int[] INTERVALS = {1, 2, 4, 7, 15};
    public static final int MAX_BOX = INTERVALS.length;

    private Learning() {}

    // ---------------- Chuỗi ngày học ----------------

    public static class Streak {
        public int current, best, freezes;
        public boolean metToday;
        /** Các ngày được thẻ đóng băng giữ chuỗi. */
        public final List<LocalDate> frozen = new ArrayList<>();
    }

    /**
     * @param points điểm theo ngày (chỉ những ngày có hoạt động)
     * @param goals  mục tiêu đã đặt theo ngày (thiếu thì dùng defaultGoal)
     */
    public static Streak streak(Map<LocalDate, Integer> points, Map<LocalDate, Integer> goals, int defaultGoal,
                                LocalDate today) {
        Streak s = new Streak();
        LocalDate first = null;
        for (LocalDate d : points.keySet()) if (first == null || d.isBefore(first)) first = d;
        if (first == null || first.isAfter(today)) return s;
        int run = 0;
        for (LocalDate d = first; !d.isAfter(today); d = d.plusDays(1)) {
            Integer p = points.get(d);
            Integer g = goals.get(d);
            boolean met = p != null && p >= (g != null ? g : defaultGoal);
            if (met) {
                s.current++;
                run++;
                if (run % FREEZE_EVERY == 0 && s.freezes < MAX_FREEZES) s.freezes++;
            } else if (d.equals(today)) {
                break; // hôm nay chưa xong: chuỗi vẫn còn, chưa tính
            } else if (s.current > 0 && s.freezes > 0) {
                s.freezes--;
                s.frozen.add(d);
                run = 0;
            } else {
                s.current = 0;
                run = 0;
            }
            s.best = Math.max(s.best, s.current);
        }
        Integer pt = points.get(today);
        Integer gt = goals.get(today);
        s.metToday = pt != null && pt >= (gt != null ? gt : defaultGoal);
        return s;
    }

    // ---------------- Ôn tập ngắt quãng (Leitner) ----------------

    public static class Card {
        public int box = 1;
        public LocalDate due;
    }

    /** Đúng: lên hộp, ôn lại xa hơn. Sai: về hộp 1, ôn lại ngày mai. */
    public static Card review(Card c, boolean correct, LocalDate today) {
        Card n = new Card();
        n.box = correct ? Math.min(MAX_BOX, c.box + 1) : 1;
        n.due = today.plusDays(INTERVALS[n.box - 1]);
        return n;
    }

    public static boolean isDue(Card c, LocalDate today) {
        return c.due == null || !c.due.isAfter(today);
    }

    /** Ký hiệu được coi là "đã thuộc" khi lên tới hộp 3 (đã nhớ qua ít nhất 2 lần ôn cách ngày). */
    public static boolean mastered(Card c) {
        return c.box >= 3;
    }

    // ---------------- Huy hiệu ----------------

    public static class Badge {
        public final String emoji, title, detail;
        public final boolean earned;

        Badge(String emoji, String title, String detail, boolean earned) {
            this.emoji = emoji;
            this.title = title;
            this.detail = detail;
            this.earned = earned;
        }
    }

    public static List<Badge> badges(int bestStreak, int mastered, int practicePasses, int perfectQuizzes) {
        List<Badge> b = new ArrayList<>();
        b.add(new Badge("🔥", "Khởi động", "Học 3 ngày liên tiếp", bestStreak >= 3));
        b.add(new Badge("📅", "Một tuần bền bỉ", "Học 7 ngày liên tiếp", bestStreak >= 7));
        b.add(new Badge("🏅", "Một tháng kiên trì", "Học 30 ngày liên tiếp", bestStreak >= 30));
        b.add(new Badge("💯", "Trăm ngày", "Học 100 ngày liên tiếp", bestStreak >= 100));
        b.add(new Badge("🌱", "Mười ký hiệu", "Thuộc 10 ký hiệu", mastered >= 10));
        b.add(new Badge("🌳", "Năm mươi ký hiệu", "Thuộc 50 ký hiệu", mastered >= 50));
        b.add(new Badge("📚", "Hai trăm ký hiệu", "Thuộc 200 ký hiệu", mastered >= 200));
        b.add(new Badge("📷", "Lần đầu trước camera", "Đạt 1 bài luyện camera", practicePasses >= 1));
        b.add(new Badge("🎯", "Tay vững", "Đạt 50 bài luyện camera", practicePasses >= 50));
        b.add(new Badge("🧠", "Quiz hoàn hảo", "Đúng 10/10 một lượt quiz", perfectQuizzes >= 1));
        return b;
    }
}
