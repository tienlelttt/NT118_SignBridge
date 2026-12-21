package com.signbridge.ml;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class VslSegmenterTest {
    @Test
    public void shortSignReportsMissingDataOnceInsteadOfSilentlyDisappearing() {
        VslSegmenter segmenter = new VslSegmenter();
        for (int i = 0; i < 4; i++) assertNull(segmenter.feed(frame(true), i * 40L));
        assertNull(segmenter.feed(frame(false), 160));
        assertNull(segmenter.feed(frame(false), 400));
        assertTrue(segmenter.wasTooShort());
        assertFalse(segmenter.inProgress());
        assertNull(segmenter.feed(frame(false), 440));
        assertFalse(segmenter.wasTooShort());
    }

    @Test
    public void completeSignIsStillAcceptedAndEmptyTailTrimmed() {
        VslSegmenter segmenter = new VslSegmenter();
        for (int i = 0; i < VslSegmenter.MIN_FRAMES; i++) assertNull(segmenter.feed(frame(true), i * 40L));
        assertNull(segmenter.feed(frame(false), 320));
        assertNull(segmenter.feed(frame(false), 520));
        List<float[][]> result = segmenter.feed(frame(false), 560);
        assertNotNull(result);
        assertEquals(VslSegmenter.MIN_FRAMES, result.size());
        assertFalse(segmenter.wasTooShort());
    }

    @Test
    public void slowCameraClosesAfterTwoMissingFramesButToleratesOneMiss() {
        VslSegmenter segmenter = new VslSegmenter();
        for (int i = 0; i < VslSegmenter.MIN_FRAMES; i++) segmenter.feed(frame(true), i * 400L);
        assertNull(segmenter.feed(frame(false), 3200));
        assertTrue(segmenter.inProgress());
        assertNull(segmenter.feed(frame(true), 3600));
        assertNull(segmenter.feed(frame(false), 4000));
        assertEquals(VslSegmenter.MIN_FRAMES + 2, segmenter.feed(frame(false), 4400).size());
    }

    @Test
    public void briefHandFlickerIsIgnoredSilently() {
        VslSegmenter segmenter = new VslSegmenter();
        segmenter.feed(frame(true), 0);
        assertNull(segmenter.feed(frame(false), 50));
        assertNull(segmenter.feed(frame(false), 300));
        assertFalse(segmenter.wasTooShort());
        assertFalse(segmenter.inProgress());
    }

    @Test
    public void cancellingDoesNotReportARejectedAttempt() {
        VslSegmenter segmenter = new VslSegmenter();
        segmenter.feed(frame(true), 0);
        segmenter.reset();
        assertFalse(segmenter.wasTooShort());
        assertFalse(segmenter.inProgress());
    }

    @Test
    public void handRestingInViewIsNeverASign() {
        VslSegmenter segmenter = new VslSegmenter();
        for (int i = 0; i < 200; i++) {
            assertNull(segmenter.feed(still(0.4f), i * 66L));
            assertFalse(segmenter.inProgress());
            assertFalse(segmenter.wasTooShort());
        }
        assertNull(segmenter.feed(frame(false), 200 * 66L));
        assertNull(segmenter.feed(frame(false), 201 * 66L + 300));
        assertFalse(segmenter.wasTooShort());
    }

    @Test
    public void restBeforeSignIsCutToAShortPreRoll() {
        VslSegmenter segmenter = new VslSegmenter();
        long t = 0;
        for (int i = 0; i < 30; i++, t += 66) segmenter.feed(still(0.4f), t);
        for (int i = 0; i < 12; i++, t += 66) assertNull(segmenter.feed(frame(true), t));
        assertTrue(segmenter.inProgress());
        assertNull(segmenter.feed(frame(false), t));
        List<float[][]> sign = segmenter.feed(frame(false), t + 300);
        assertNotNull(sign);
        assertTrue("chỉ giữ vài khung đứng yên trước khi ra dấu: " + sign.size(), sign.size() <= 12 + VslSegmenter.PRE_ROLL);
    }

    private float x = 0.2f;

    /** Khung có tay: mỗi lần gọi tay dịch sang phải như đang ra dấu. */
    private float[][] frame(boolean hand) {
        if (!hand) return still(Float.NaN);
        x += 0.05f;
        return still(x);
    }

    private static float[][] still(float x) {
        float[][] row = new float[VslLandmarks.POINTS][3];
        for (float[] p : row) Arrays.fill(p, Float.NaN);
        if (!Float.isNaN(x)) for (int i = 21; i < 42; i++) row[i] = new float[]{x, 0.5f, 0f};
        return row;
    }
}
