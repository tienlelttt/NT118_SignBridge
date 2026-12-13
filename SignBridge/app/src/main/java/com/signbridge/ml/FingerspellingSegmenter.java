package com.signbridge.ml;

import java.util.ArrayList;
import java.util.List;

/** Mỗi chữ được chốt khi hạ tay khỏi khung; không chốt A sớm khi người dùng đang ra cả chữ Â/Ă. */
public final class FingerspellingSegmenter {
    private final List<float[][]> frames = new ArrayList<>();
    private long start, missingSince = -1;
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
        if (waitingForRelease) return null;
        if (frames.isEmpty()) start = now;
        frames.add(hand);
        if (now - start >= 8000 || frames.size() >= 120) {
            waitingForRelease = true;
            return finish();
        }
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
