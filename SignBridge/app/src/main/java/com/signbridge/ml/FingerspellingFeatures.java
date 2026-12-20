package com.signbridge.ml;

import java.util.ArrayList;
import java.util.List;

/** Đặc trưng bàn tay và quỹ đạo cho chữ cái; đồng nhất với tools/fingerspelling/train.py. */
public final class FingerspellingFeatures {
    public static final int FRAMES = 16, SIZE = 69;
    private FingerspellingFeatures() {}

    /** Chọn bàn tay đang ra dấu từ hàng VSL, tọa độ ảnh không gương, x/z đã nhân W/H. */
    public static float[][] primary(float[][] row) {
        int best = -1;
        float bestRank = -1;
        for (int start : new int[]{0, 21}) {
            if (row == null || row.length < start + 21 || Float.isNaN(row[start][0])) continue;
            boolean valid = true;
            for (int i = 0; i < 21; i++) for (float v : row[start + i]) valid &= Float.isFinite(v);
            if (!valid) continue;
            float dx = row[start + 9][0] - row[start][0], dy = row[start + 9][1] - row[start][1];
            float rank = (float) Math.sqrt(dx * dx + dy * dy) * Math.max(.1f, 1.5f - row[start][1]);
            if (rank > bestRank) { bestRank = rank; best = start; }
        }
        if (best < 0 || bestRank < 1e-5f) return null;
        float[][] hand = new float[21][3];
        for (int i = 0; i < 21; i++) System.arraycopy(row[best + i], 0, hand[i], 0, 3);
        return hand;
    }

    public static float[][] describe(List<float[][]> input) {
        if (input == null || input.size() < 3) throw new IllegalArgumentException("Cần ít nhất 3 khung có tay");
        List<float[][]> raw = new ArrayList<>(input);
        float lo = Float.POSITIVE_INFINITY, hi = Float.NEGATIVE_INFINITY;
        for (float[][] r : raw) { lo = Math.min(lo, r[0][1]); hi = Math.max(hi, r[0][1]); }
        if (hi - lo > .18f) {
            float cutoff = lo + .7f * (hi - lo);
            int a = -1, b = -1, active = 0;
            for (int i = 0; i < raw.size(); i++) if (raw.get(i)[0][1] <= cutoff) {
                if (a < 0) a = i;
                b = i; active++;
            }
            if (active >= 3) raw = raw.subList(a, b + 1);
        }
        float[][][] sampled = new float[FRAMES][21][3];
        float[] palm = new float[FRAMES], mean = new float[3];
        float scale = 0;
        for (int t = 0; t < FRAMES; t++) {
            float pos = t * (raw.size() - 1f) / (FRAMES - 1);
            int a = (int) pos, b = Math.min(a + 1, raw.size() - 1);
            float fraction = pos - a;
            for (int p = 0; p < 21; p++) for (int k = 0; k < 3; k++)
                sampled[t][p][k] = raw.get(a)[p][k] * (1 - fraction) + raw.get(b)[p][k] * fraction;
            float sum = 0;
            for (int k = 0; k < 3; k++) {
                float d = sampled[t][9][k] - sampled[t][0][k];
                sum += d * d; mean[k] += sampled[t][0][k] / FRAMES;
            }
            palm[t] = Math.max(1e-5f, (float) Math.sqrt(sum));
            scale += palm[t] / FRAMES;
        }
        scale = Math.max(1e-5f, scale);
        float[][] out = new float[FRAMES][SIZE];
        for (int t = 0; t < FRAMES; t++) {
            for (int p = 0; p < 21; p++) for (int k = 0; k < 3; k++)
                out[t][p * 3 + k] = (sampled[t][p][k] - sampled[t][0][k]) / palm[t] * (k == 2 ? .5f : 1f);
            for (int k = 0; k < 3; k++) {
                out[t][63 + k] = clip((sampled[t][0][k] - mean[k]) / scale * .2f, 2f);
                out[t][66 + k] = t == 0 ? 0 : clip((sampled[t][0][k] - sampled[t - 1][0][k]) / scale * .5f, 1.5f);
            }
        }
        return out;
    }

    private static float clip(float v, float limit) { return Math.max(-limit, Math.min(limit, v)); }
}
