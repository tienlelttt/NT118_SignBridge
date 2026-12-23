package com.signbridge.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Bàn tay duy nhất bị gán nhầm ô trái/phải không được làm mất ký hiệu. */
public class VslSlotVariantsTest {
    @Test
    public void oneHandIsTriedInBothSlots() {
        List<float[][]> seq = new ArrayList<>();
        for (int i = 0; i < 10; i++) seq.add(row(i == 3, i != 3, i)); // khung 3 nhảy nhầm sang ô trái
        List<List<float[][]>> v = VslLandmarks.slotVariants(seq);
        assertEquals(3, v.size());
        for (int i = 0; i < 10; i++) {
            assertTrue(Float.isNaN(v.get(0).get(i)[0][0]));
            assertEquals(i, v.get(0).get(i)[21][0], 0f);
            assertEquals(i, v.get(1).get(i)[0][0], 0f);
            assertTrue(Float.isNaN(v.get(1).get(i)[21][0]));
            assertEquals(99f, v.get(1).get(i)[42][0], 0f); // thân trên giữ nguyên
        }
        assertSame(seq, v.get(2));
        assertEquals(3f, seq.get(3)[0][0], 0f); // không sửa dữ liệu gốc
    }

    @Test
    public void twoHandedSignIsLeftAlone() {
        List<float[][]> seq = Arrays.asList(row(true, true, 1), row(true, true, 2), row(false, true, 3));
        List<List<float[][]>> v = VslLandmarks.slotVariants(seq);
        assertEquals(1, v.size());
        assertSame(seq, v.get(0));
    }

    private static float[][] row(boolean left, boolean right, float x) {
        float[][] r = new float[VslLandmarks.POINTS][3];
        for (int i = 0; i < r.length; i++) Arrays.fill(r[i], i >= 42 ? 99f : (i < 21 ? left : right) ? x : Float.NaN);
        return r;
    }
}
