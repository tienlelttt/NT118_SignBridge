package com.signbridge.ml;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Dựng một "hàng" landmark (53 điểm × xyz) cho mô hình VSL, giống hệt ml/vsl/extract_landmarks.py và vsl_common.py:
 * 0..20 tay trái người ký, 21..41 tay phải, 42..52 thân trên (Pose). Toạ độ theo ảnh KHÔNG lật gương,
 * y chia chiều cao, x và z nhân W/H. Điểm không thấy = NaN.
 */
public final class VslLandmarks {
    public static final int T = 64, POINTS = 53;
    /** Mũi, mắt T/P, miệng T/P, vai T/P, khuỷu T/P, cổ tay T/P trong 33 điểm Pose của MediaPipe. */
    public static final int[] POSE_IDX = {0, 2, 5, 9, 10, 11, 12, 13, 14, 15, 16};

    private VslLandmarks() {}

    /**
     * @param hands  mỗi tay 21×3 (x, y chuẩn hoá 0..1, z), ảnh không lật gương
     * @param pose33 33×2 (x, y) hoặc null
     * @param aspect W/H của ảnh đưa vào MediaPipe
     */
    public static float[][] row(List<float[][]> hands, @Nullable float[][] pose33, float aspect) {
        float[][] r = new float[POINTS][3];
        for (float[] p : r) java.util.Arrays.fill(p, Float.NaN);
        float[][] pose = null;
        if (pose33 != null) {
            pose = new float[POSE_IDX.length][3];
            for (int i = 0; i < POSE_IDX.length; i++) {
                pose[i][0] = pose33[POSE_IDX[i]][0];
                pose[i][1] = pose33[POSE_IDX[i]][1];
                r[42 + i][0] = pose[i][0];
                r[42 + i][1] = pose[i][1];
                r[42 + i][2] = 0f;
            }
        }
        float[][][] lr = assignHands(hands, pose);
        for (int h = 0; h < 2; h++) {
            if (lr[h] == null) continue;
            for (int i = 0; i < 21; i++) System.arraycopy(lr[h][i], 0, r[h * 21 + i], 0, 3);
        }
        for (int i = 0; i < POINTS; i++) {
            r[i][0] *= aspect;
            if (i < 42) r[i][2] *= aspect;
        }
        return r;
    }

    /** Gán tay trái/phải theo cổ tay Pose gần nhất; không có Pose thì theo vị trí ngang. @return {trái, phải} */
    static float[][][] assignHands(List<float[][]> hands, @Nullable float[][] pose11) {
        float[][][] out = new float[2][][];
        if (hands.isEmpty()) return out;
        if (pose11 != null) {
            float[] lw = pose11[9], rw = pose11[10];
            if (hands.size() == 1) {
                float[][] h = hands.get(0);
                out[dist(h[0], lw) <= dist(h[0], rw) ? 0 : 1] = h;
                return out;
            }
            float[][] a = hands.get(0), b = hands.get(1);
            boolean ab = dist(a[0], lw) + dist(b[0], rw) <= dist(b[0], lw) + dist(a[0], rw);
            out[0] = ab ? a : b;
            out[1] = ab ? b : a;
            return out;
        }
        // Ảnh không lật gương: tay phải người ký nằm bên trái ảnh
        if (hands.size() == 1) {
            float[][] h = hands.get(0);
            out[h[0][0] < 0.5f ? 1 : 0] = h;
            return out;
        }
        float[][] a = hands.get(0), b = hands.get(1);
        boolean aLeftInImage = a[0][0] <= b[0][0];
        out[1] = aLeftInImage ? a : b;
        out[0] = aLeftInImage ? b : a;
        return out;
    }

    private static float dist(float[] p, float[] q) {
        float dx = p[0] - q[0], dy = p[1] - q[1];
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    public static boolean hasHand(float[][] row) {
        return !Float.isNaN(row[0][0]) || !Float.isNaN(row[21][0]);
    }

    /**
     * Mô hình chuẩn hoá mọi toạ độ theo hai vai (vsl_common.Preprocess). Vai ở ngoài ảnh thì Pose chỉ đoán vị trí,
     * kết quả nhận dạng thành ngẫu nhiên: đoạn ký hiệu phải có vai trong khung ở ít nhất một nửa số khung có tay.
     */
    public static boolean shouldersInFrame(List<float[][]> seq) {
        int hand = 0, body = 0;
        for (float[][] r : seq) {
            if (!hasHand(r)) continue;
            hand++;
            if (inFrame(r[47]) && inFrame(r[48])) body++;
        }
        return hand > 0 && body * 2 >= hand;
    }

    private static boolean inFrame(float[] p) {
        return p[0] >= 0f && p[1] >= 0f && p[1] <= 0.98f; // NaN cũng trả về false
    }

    /** Bỏ các khung đầu/cuối không thấy bàn tay nào. */
    public static List<float[][]> trim(List<float[][]> seq) {
        int a = 0, b = seq.size() - 1;
        while (a <= b && !hasHand(seq.get(a))) a++;
        while (b >= a && !hasHand(seq.get(b))) b--;
        return a > b ? seq : new ArrayList<>(seq.subList(a, b + 1));
    }

    /**
     * Khi cổ tay của Pose lệch (ngồi sát camera, tay ngoài khung), assignHands có thể đặt bàn tay duy nhất nhầm ô
     * trái/phải và mô hình nhận sai hẳn. Ký hiệu một tay vì vậy được thử ở cả hai ô.
     * @return {gom về ô chiếm đa số, gom về ô còn lại, và đoạn gốc nếu ô bị đổi giữa chừng}; hai tay thì chỉ đoạn gốc
     */
    static List<List<float[][]>> slotVariants(List<float[][]> seq) {
        int left = 0, right = 0, both = 0;
        for (float[][] r : seq) {
            boolean l = !Float.isNaN(r[0][0]), rt = !Float.isNaN(r[21][0]);
            if (l && rt) both++;
            else if (l) left++;
            else if (rt) right++;
        }
        List<List<float[][]>> out = new ArrayList<>();
        if (both > .2f * (left + right + both)) {
            out.add(seq);
            return out;
        }
        int minority = left > right ? 21 : 0, majority = 21 - minority;
        List<float[][]> main = new ArrayList<>(), other = new ArrayList<>();
        for (float[][] r : seq) {
            boolean wrong = Float.isNaN(r[majority][0]) && !Float.isNaN(r[minority][0]);
            main.add(wrong ? swapHands(r) : r);
            other.add(wrong ? r : swapHands(r));
        }
        out.add(main);
        out.add(other);
        if (left > 0 && right > 0) out.add(seq);
        return out;
    }

    private static float[][] swapHands(float[][] row) {
        float[][] out = row.clone();
        System.arraycopy(row, 0, out, 21, 21);
        System.arraycopy(row, 21, out, 0, 21);
        return out;
    }

    /** Lấy mẫu lại về T khung theo chỉ số gần nhất: floor(i * n / T). */
    public static float[][][] resample(List<float[][]> seq) {
        float[][][] out = new float[T][][];
        int n = seq.size();
        for (int i = 0; i < T; i++) out[i] = seq.get((int) ((long) i * n / T));
        return out;
    }
}
