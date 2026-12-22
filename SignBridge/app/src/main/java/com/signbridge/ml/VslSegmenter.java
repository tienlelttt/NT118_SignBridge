package com.signbridge.ml;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Tách luồng khung hình liên tục thành từng ký hiệu (giống clip trong dữ liệu huấn luyện: bắt đầu khi tay
 * xuất hiện, kết thúc khi tay hạ xuống/ra khỏi khung, hoặc tay đứng yên đủ lâu sau khi đã ra dấu).
 */
public class VslSegmenter {
    static final int MIN_FRAMES = 8, MAX_FRAMES = 150, STILL_FRAMES = 18;
    static final long END_MISSING_MS = 250;
    /** Ngưỡng "đứng yên": dịch chuyển cổ tay mỗi khung, tính theo chiều cao ảnh. */
    static final float STILL_EPS = 0.006f;
    /**
     * Tay để yên trong khung (đặt trên bàn, một tay cầm máy) không phải ký hiệu: chỉ bắt đầu ghi khi cổ tay/đầu ngón
     * dịch quá MOVE_START so với khung cũ nhất trong PRE_ROLL khung gần nhất. Dữ liệu huấn luyện bắt đầu lúc tay
     * xuất hiện và chuyển động, nên đoạn đứng yên phía trước làm mô hình nhận sai.
     */
    static final float MOVE_START = 0.04f;
    static final int PRE_ROLL = 6;
    private static final int[] WRISTS = {0, 21}, MOTION_POINTS = {0, 4, 8, 12, 21, 25, 29, 33};

    private final List<float[][]> buf = new ArrayList<>();
    private int missing, still, active;
    private long lastHandAtMs;
    private float[][] prev;
    private boolean tooShort, moving;

    /** @return chuỗi khung của một ký hiệu vừa hoàn tất (đã cắt khung trống), hoặc null */
    @Nullable
    public List<float[][]> feed(float[][] row, long timestampMs) {
        tooShort = false;
        boolean hand = VslLandmarks.hasHand(row);
        if (buf.isEmpty() && !hand) return null;
        buf.add(row);
        if (hand) {
            missing = 0;
            lastHandAtMs = timestampMs;
            active++;
            still = prev != null && moved(prev, row, WRISTS) < STILL_EPS ? still + 1 : 0;
            prev = row;
            if (!moving) {
                while (buf.size() > PRE_ROLL) if (VslLandmarks.hasHand(buf.remove(0))) active--;
                float[][] first = null;
                for (float[][] f : buf) if (VslLandmarks.hasHand(f)) { first = f; break; }
                moving = first != row && moved(first, row, MOTION_POINTS) >= MOVE_START;
            }
        } else {
            missing++;
        }
        if (!moving) { // chưa ra dấu: tay rời khung thì bỏ lượt, không báo lỗi, không phân loại
            if (missing >= 2 && timestampMs - lastHandAtMs >= END_MISSING_MS) reset();
            return null;
        }
        // Dựa vào thời gian camera thay vì chờ thêm nhiều khung ở thiết bị có FPS thấp.
        // Hai khung trống liên tiếp giúp bỏ qua một lần dò hụt tay.
        boolean end = (missing >= 2 && timestampMs - lastHandAtMs >= END_MISSING_MS) || buf.size() >= MAX_FRAMES
                || (active >= MIN_FRAMES + STILL_FRAMES && still >= STILL_FRAMES);
        if (!end) return null;
        List<float[][]> seg = VslLandmarks.trim(buf);
        if (still >= STILL_FRAMES && missing == 0) seg = seg.subList(0, seg.size() - STILL_FRAMES / 2);
        boolean ok = active >= MIN_FRAMES;
        boolean report = !ok && active >= MIN_FRAMES / 2; // vài khung thoáng thấy tay là nhiễu, không báo lỗi
        reset();
        tooShort = report;
        return ok ? new ArrayList<>(seg) : null;
    }

    /** Lần feed vừa rồi kết thúc một lượt nhưng chưa thu đủ dữ liệu; chỉ báo một lần cho lượt đó. */
    public boolean wasTooShort() {
        return tooShort;
    }

    /** Đang có ký hiệu dở dang (để giao diện hiện "đang ghi"); tay để yên trong khung không tính. */
    public boolean inProgress() {
        return moving;
    }

    public float progress() {
        return Math.min(1f, active / (float) (MIN_FRAMES * 3));
    }

    public void reset() {
        buf.clear();
        missing = still = active = 0;
        prev = null;
        tooShort = moving = false;
    }

    private static float moved(float[][] a, float[][] b, int[] points) {
        float m = 0;
        for (int w : points) {
            if (Float.isNaN(a[w][0]) || Float.isNaN(b[w][0])) continue;
            m = Math.max(m, Math.abs(a[w][0] - b[w][0]) + Math.abs(a[w][1] - b[w][1]));
        }
        return m;
    }
}
