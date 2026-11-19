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
    }}
