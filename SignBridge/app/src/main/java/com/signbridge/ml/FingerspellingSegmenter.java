package com.signbridge.ml;

import java.util.ArrayList;
import java.util.List;

/**
 * Mỗi chữ được chốt khi hạ tay (khỏi khung, hoặc thấp hẳn xuống mà vẫn trong khung);
 * không chốt A sớm khi người dùng đang ra cả chữ Â/Ă.
 */
public final class FingerspellingSegmenter {
    private final List<float[][]> frames = new ArrayList<>();
    /** Cổ tay thấp hơn vị trí cao nhất ngần này lần lòng bàn tay = đã hạ tay; giơ lên lại ngần kia = chữ mới. */
    private static final float LOWERED = 1.6f, RAISED = .8f;
    private static final int LOWERED_MS = 250;
    private long start, missingSince = -1, loweredSince = -1;
    private int loweredFrom;
    private float top, rest, palm; // palm: lòng bàn tay dài nhất đã thấy (chĩa tay vào camera thì trông ngắn đi)
    private boolean waitingForRelease, tooShort;

    public List<float[][]> feed(float[][] row, long now) {
        tooShort = false;
        float[][] hand = FingerspellingFeatures.primary(row);
        if (hand == null) {
            if (missingSince < 0) missingSince = now;
            if (now - missingSince >= 350) {
                waitingForRelease = false;
                if (!frames.isEmpty()) {
                    List<float[][]> result = finish();
                    waitingForRelease = false;
                    return result;
                }
            }
            return null;
        }
        missingSince = -1;
        float wrist = hand[0][1], size = (float) Math.hypot(hand[9][0] - hand[0][0], hand[9][1] - hand[0][1]);
        if (waitingForRelease) {
            rest = Math.max(rest, wrist);
            if (rest - wrist < RAISED * palm) return null;
            waitingForRelease = false;
        }
        if (frames.isEmpty()) { start = now; top = wrist; palm = 0; loweredSince = -1; }
        palm = Math.max(palm, size);
        top = Math.min(top, wrist);
        if (wrist - top < LOWERED * palm) loweredSince = -1;
        else if (loweredSince < 0) { loweredSince = now; loweredFrom = frames.size(); }
        frames.add(hand);
        rest = wrist;
        if (loweredSince >= 0 && now - loweredSince >= LOWERED_MS) {
            frames.subList(loweredFrom, frames.size()).clear();
            return finish();
        }
        if (now - start >= 8000 || frames.size() >= 120) return finish();
        return null;
    }

    public List<float[][]> finish() {
        tooShort = frames.size() == 2; // 1 khung thoáng thấy tay là nhiễu, không báo lỗi
        List<float[][]> result = frames.size() >= 3 ? new ArrayList<>(frames) : null;
        frames.clear();
        waitingForRelease = true;
        return result;
    }
    public boolean wasTooShort() { return tooShort; }
    public boolean inProgress() { return !frames.isEmpty(); }
    public float progress() { return Math.min(1f, frames.size() / 6f); }
    public void reset() { frames.clear(); waitingForRelease = false; missingSince = -1; tooShort = false; }
}
