package com.signbridge.ml;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** Camera selfie được lật để xem, nhưng tensor nhận dạng phải giữ đúng tay và khớp trái/phải của người ký. */
public class HandTrackerCoordinatesTest {
    @Test
    public void selfieAndRearPreviewKeepTheSameAnatomicalModelInput() {
        float[][] left = hand(0.78f, 0.2f), right = hand(0.38f, 0.84f);
        float[][] pose = pose();
        HandTracker.Result selfie = HandTracker.frameResult(Arrays.asList(right, left), pose, 640, 480, true);
        HandTracker.Result rear = HandTracker.frameResult(Arrays.asList(right, left), pose, 640, 480, false);

        // Thứ tự phát hiện tay không quyết định trái/phải; cổ tay Pose quyết định.
        float aspect = 640f / 480f;
        assertEquals(0.78f * aspect, selfie.vslRow[0][0], 1e-6f);
        assertEquals(0.38f * aspect, selfie.vslRow[21][0], 1e-6f);
        assertEquals(0.65f * aspect, selfie.vslRow[47][0], 1e-6f);
        assertEquals(0.4f * aspect, selfie.vslRow[48][0], 1e-6f);
        for (int i = 0; i < VslLandmarks.POINTS; i++)
            assertArrayEquals(rear.vslRow[i], selfie.vslRow[i], 0f);

        // Khung xương vẽ đè khớp ảnh selfie, dữ liệu cho mô hình vẫn ở hệ tọa độ gốc.
        assertEquals(0.62f, selfie.hands.get(0)[0][0], 1e-6f);
        assertEquals(0.38f, rear.hands.get(0)[0][0], 1e-6f);
        assertEquals(0.78f, left[0][0], 0f);
        assertEquals(0.65f, pose[11][0], 0f);
        selfie.hands.get(0)[0][0] = 0f;
        assertEquals(0.38f * aspect, selfie.vslRow[21][0], 1e-6f);
        assertEquals(0.38f, right[0][0], 0f);
    }

    @Test
    public void selfieDoesNotMoveASingleRightHandIntoTheLeftSlot() {
        float[][] right = hand(0.38f, 0.84f);
        HandTracker.Result result = HandTracker.frameResult(Collections.singletonList(right), pose(), 640, 480, true);
        assertTrue(result.hasHand);
        assertTrue(Float.isNaN(result.vslRow[0][0]));
        assertEquals(0.38f * 640 / 480, result.vslRow[21][0], 1e-6f);
        assertEquals(0.62f, result.hands.get(0)[0][0], 1e-6f);
    }

    @Test
    public void shouldersBelowTheFrameAreNotEnoughToRecogniseAWord() {
        float[][] low = pose();
        low[11] = new float[]{0.65f, 1.3f}; // webcam chỉ thấy mặt: Pose đoán vai ở dưới ảnh
        low[12] = new float[]{0.4f, 1.3f};
        float[][] seen = HandTracker.frameResult(Collections.singletonList(hand(0.4f, 0.6f)), pose(), 640, 480, true).vslRow;
        float[][] cut = HandTracker.frameResult(Collections.singletonList(hand(0.4f, 0.6f)), low, 640, 480, true).vslRow;
        float[][] noPose = HandTracker.frameResult(Collections.singletonList(hand(0.4f, 0.6f)), null, 640, 480, true).vslRow;
        assertTrue(VslLandmarks.shouldersInFrame(Arrays.asList(seen, seen, cut)));
        assertFalse(VslLandmarks.shouldersInFrame(Arrays.asList(seen, cut, cut)));
        assertFalse(VslLandmarks.shouldersInFrame(Arrays.asList(noPose, noPose)));
    }

    private static float[][] hand(float x, float y) {
        float[][] points = new float[21][3];
        for (int i = 0; i < points.length; i++) {
            points[i][0] = x + i * 0.001f;
            points[i][1] = y + i * 0.001f;
            points[i][2] = -i * 0.002f;
        }
        return points;
    }

    private static float[][] pose() {
        float[][] points = new float[33][2];
        for (float[] p : points) Arrays.fill(p, Float.NaN);
        points[11] = new float[]{0.65f, 0.5f};
        points[12] = new float[]{0.4f, 0.5f};
        points[15] = new float[]{0.78f, 0.2f};
        points[16] = new float[]{0.38f, 0.84f};
        return points;
    }
}
