package com.signbridge.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

public class LearningTest {
    private static final LocalDate D = LocalDate.of(2026, 11, 1);

    private static Map<LocalDate, Integer> days(int... pts) {
        Map<LocalDate, Integer> m = new HashMap<>();
        for (int i = 0; i < pts.length; i++) if (pts[i] >= 0) m.put(D.plusDays(i), pts[i]);
        return m;
    }

    @Test
    public void streakCountsConsecutiveMetDaysAndTodayPendingDoesNotBreak() {
        Learning.Streak s = Learning.streak(days(10, 12, 10, 3), new HashMap<>(), 10, D.plusDays(3));
        assertEquals(3, s.current);
        assertFalse(s.metToday);
        s = Learning.streak(days(10, 12, 10, 11), new HashMap<>(), 10, D.plusDays(3));
        assertEquals(4, s.current);
        assertTrue(s.metToday);
    }

    @Test
    public void missedDayWithoutFreezeResets() {
        Learning.Streak s = Learning.streak(days(10, 10, -1, 10), new HashMap<>(), 10, D.plusDays(3));
        assertEquals(1, s.current);
        assertEquals(2, s.best);
    }

    @Test
    public void sevenDayRunEarnsFreezeThatCoversOneMissedDay() {
        // 7 ngày đạt -> 1 thẻ; ngày 8 bỏ -> dùng thẻ; ngày 9 đạt -> chuỗi 8
        Learning.Streak s = Learning.streak(days(10, 10, 10, 10, 10, 10, 10, -1, 10), new HashMap<>(), 10,
                D.plusDays(8));
        assertEquals(8, s.current);
        assertEquals(0, s.freezes);
        assertEquals(D.plusDays(7), s.frozen.get(0));
    }

    @Test
    public void freezesAreCapped() {
        int[] p = new int[30];
        java.util.Arrays.fill(p, 10);
        assertEquals(Learning.MAX_FREEZES, Learning.streak(days(p), new HashMap<>(), 10, D.plusDays(29)).freezes);
    }

    @Test
    public void goalRecordedForTheDayIsUsed() {
        Map<LocalDate, Integer> goals = new HashMap<>();
        goals.put(D, 5);
        Learning.Streak s = Learning.streak(days(6), goals, 20, D);
        assertTrue(s.metToday);
        assertEquals(1, s.current);
    }

    @Test
    public void futureDatedActivityIsIgnored() { // người dùng chỉnh lùi đồng hồ
        Learning.Streak s = Learning.streak(days(10, 10), new HashMap<>(), 10, D.minusDays(1));
        assertEquals(0, s.current);
    }

    @Test
    public void leitnerMovesUpOnCorrectAndResetsOnWrong() {
        Learning.Card c = new Learning.Card();
        c = Learning.review(c, true, D);
        assertEquals(2, c.box);
        assertEquals(D.plusDays(2), c.due);
        c = Learning.review(c, true, D);
        c = Learning.review(c, true, D);
        c = Learning.review(c, true, D);
        c = Learning.review(c, true, D);
        assertEquals(Learning.MAX_BOX, c.box);
        assertEquals(D.plusDays(15), c.due);
        c = Learning.review(c, false, D);
        assertEquals(1, c.box);
        assertEquals(D.plusDays(1), c.due);
        assertFalse(Learning.isDue(c, D));
        assertTrue(Learning.isDue(c, D.plusDays(1)));
    }
}
