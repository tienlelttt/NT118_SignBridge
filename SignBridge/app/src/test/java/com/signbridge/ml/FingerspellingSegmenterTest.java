package com.signbridge.ml;

import static org.junit.Assert.*;
import org.junit.Test;
import java.util.Arrays;
import java.util.List;

public class FingerspellingSegmenterTest {
    private float[][] frame(boolean visible) {
        float[][] row = new float[53][3];
        for (float[] p : row) Arrays.fill(p, Float.NaN);
        if (visible) for (int p = 21; p < 42; p++) row[p] = new float[]{.3f + (p - 21) * .002f, .3f + (p - 21) * .003f, 0};
        return row;
    }
    @Test public void letterEndsOnReleaseAndSameLetterCanFollow() {
        FingerspellingSegmenter segmenter = new FingerspellingSegmenter();
        for (int i = 0; i < 4; i++) assertNull(segmenter.feed(frame(true), i * 150));
        assertNull(segmenter.feed(frame(false), 600));
        List<float[][]> first = segmenter.feed(frame(false), 1000);
        assertNotNull(first); assertEquals(4, first.size());
        assertFalse(segmenter.inProgress());
        for (int i = 0; i < 4; i++) assertNull(segmenter.feed(frame(true), 1200 + i * 150));
        assertNull(segmenter.feed(frame(false), 1800));
        assertNotNull(segmenter.feed(frame(false), 2200));
    }
    /** Điện thoại đặt xa: tay hạ xuống vẫn thấy trong khung. */
    @Test public void loweringTheHandInsideTheFrameEndsTheLetter() {
        FingerspellingSegmenter segmenter = new FingerspellingSegmenter();
        int completed = 0;
        for (int t = 0; t < 6000; t += 100) {
            float[][] row = frame(true);
            if (t % 2000 >= 1000) for (int p = 21; p < 42; p++) row[p][1] += .3f; // 1 giây ra chữ, 1 giây để tay thấp
            List<float[][]> letter = segmenter.feed(row, t);
            if (letter == null) continue;
            completed++;
            for (float[][] hand : letter) assertEquals("chỉ giữ khung đang ra chữ", .3f, hand[0][1], 1e-6f);
        }
        assertEquals(3, completed);
    }
    @Test public void longHoldDoesNotKeepTypingTheSameLetter() {
        FingerspellingSegmenter segmenter = new FingerspellingSegmenter();
        int completed = 0;
        for (int t = 0; t < 24000; t += 200) if (segmenter.feed(frame(true), t) != null) completed++;
        assertEquals(1, completed);
    }
    @Test public void tooShortCaptureIsRejected() {
        FingerspellingSegmenter segmenter = new FingerspellingSegmenter();
        segmenter.feed(frame(true), 0);
        segmenter.feed(frame(true), 50);
        segmenter.feed(frame(false), 100);
        assertNull(segmenter.feed(frame(false), 500));
        assertTrue(segmenter.wasTooShort());
        segmenter.feed(frame(false), 700);
        assertFalse(segmenter.wasTooShort());
    }
    @Test public void singleFlickerFrameIsIgnoredSilently() {
        FingerspellingSegmenter segmenter = new FingerspellingSegmenter();
        segmenter.feed(frame(true), 0);
        segmenter.feed(frame(false), 100);
        assertNull(segmenter.feed(frame(false), 500));
        assertFalse(segmenter.wasTooShort());
        assertFalse(segmenter.inProgress());
    }
}
