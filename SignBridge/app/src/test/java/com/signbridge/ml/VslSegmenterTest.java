package com.signbridge.ml;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class VslSegmenterTest {
    @Test
    public void shortSignReportsMissingDataOnceInsteadOfSilentlyDisappearing() {
        VslSegmenter segmenter = new VslSegmenter();
        for (int i = 0; i < 4; i++) assertNull(segmenter.feed(frame(true)));
        for (int i = 0; i < VslSegmenter.END_MISSING; i++) assertNull(segmenter.feed(frame(false)));
        assertTrue(segmenter.wasTooShort());
        assertFalse(segmenter.inProgress());
        assertNull(segmenter.feed(frame(false)));
        assertFalse(segmenter.wasTooShort());
    }

    @Test
    public void completeSignIsStillAcceptedAndEmptyTailTrimmed() {
        VslSegmenter segmenter = new VslSegmenter();
        for (int i = 0; i < VslSegmenter.MIN_FRAMES; i++) assertNull(segmenter.feed(frame(true)));
        List<float[][]> result = null;
        for (int i = 0; i < VslSegmenter.END_MISSING; i++) result = segmenter.feed(frame(false));
        assertNotNull(result);
        assertEquals(VslSegmenter.MIN_FRAMES, result.size());
        assertFalse(segmenter.wasTooShort());
    }

    @Test
    public void briefHandFlickerIsIgnoredSilently() {
        VslSegmenter segmenter = new VslSegmenter();
        segmenter.feed(frame(true));
        for (int i = 0; i < VslSegmenter.END_MISSING; i++) assertNull(segmenter.feed(frame(false)));
        assertFalse(segmenter.wasTooShort());
        assertFalse(segmenter.inProgress());
    }

    @Test
    public void cancellingDoesNotReportARejectedAttempt() {
        VslSegmenter segmenter = new VslSegmenter();
        segmenter.feed(frame(true));
        segmenter.reset();
        assertFalse(segmenter.wasTooShort());
        assertFalse(segmenter.inProgress());
    }

    private static float[][] frame(boolean hand) {
        float[][] row = new float[VslLandmarks.POINTS][3];
        for (float[] p : row) Arrays.fill(p, Float.NaN);
        if (hand) for (int i = 21; i < 42; i++) row[i] = new float[]{0.4f, 0.5f, 0f};
        return row;
    }
}
