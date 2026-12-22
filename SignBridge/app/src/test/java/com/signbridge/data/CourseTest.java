package com.signbridge.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class CourseTest {

    /** Bài học chỉ được dùng ký hiệu mô hình có (có hình động mẫu); đổi nhãn mô hình mà quên sửa lộ trình sẽ lỗi ở đây. */
    @Test
    public void everyCodeExistsInModelLabels() throws Exception {
        Set<String> labels = new HashSet<>();
        for (String line : Files.readAllLines(Paths.get("src/main/assets/vsl_labels.txt"), StandardCharsets.UTF_8))
            if (!line.trim().isEmpty()) labels.add(line.split("\t")[0].trim());
        Set<String> ids = new HashSet<>();
        for (Course.Level lv : Course.LEVELS) {
            assertTrue(ids.add(lv.testId()));
            for (Course.Lesson l : lv.lessons) {
                assertTrue("trùng mã bài " + l.id, ids.add(l.id));
                assertEquals(l.codes.size(), new HashSet<>(l.codes).size());
                if (!l.alphabet) assertTrue(l.id + " cần ≥4 ký hiệu cho 4 đáp án", l.codes.size() >= 4);
                for (String c : l.codes) assertTrue(l.id + ": thiếu \"" + c + "\"", labels.contains(c));
                for (Course.Sentence s : l.sentences)
                    for (String c : s.codes) assertTrue(l.id + " câu: thiếu \"" + c + "\"", labels.contains(c));
            }
        }
    }

    @Test
    public void passNeedsEightyPercent() {
        assertTrue(Course.passed(8, 10));
        assertFalse(Course.passed(7, 10));
        assertTrue(Course.passed(10, 12));
        assertFalse(Course.passed(9, 12));
        assertFalse(Course.passed(0, 0));
    }

    @Test
    public void nextSkipsDoneLessonsAndLevelTestCompletesWholeLevel() {
        Map<String, Integer> best = new HashMap<>();
        assertEquals("1-1", Course.next(best).id);
        best.put("1-1", 90);
        best.put("1-2", 70); // chưa đạt
        assertEquals("1-2", Course.next(best).id);
        best.put("1-2", 80);
        assertEquals("1-4", Course.next(best).id); // bài chữ cái không chặn lộ trình
        assertFalse(Course.levelDone(Course.LEVELS.get(0), best));
        best.put("1-test", 85);
        assertTrue(Course.levelDone(Course.LEVELS.get(0), best));
        assertEquals("2-1", Course.next(best).id);
        best.put("2-test", 100);
        best.put("3-test", 80);
        assertNull(Course.next(best));
    }

    @Test
    public void afterWalksAcrossLevels() {
        Course.Level first = Course.LEVELS.get(0);
        Course.Lesson last = first.lessons.get(first.lessons.size() - 1);
        assertEquals("2-1", Course.after(last).id);
        assertNull(Course.after(Course.lesson("3-5")));
    }
}
