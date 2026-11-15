package com.signbridge.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.signbridge.R;
import com.signbridge.data.SignEntry;
import com.signbridge.ml.VslReferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Phát lại ký hiệu VSL từ quỹ đạo khung xương của người ký thật (2 bàn tay + vai, khuỷu, cổ tay + đầu),
 * nội suy mượt giữa các khung. Hỗ trợ phát chuỗi nhiều ký hiệu, lặp lại, quay chậm 0.5x, ảnh thu nhỏ.
 * Người xem nhìn người ký từ phía trước (không lật gương), giống như đang đứng đối diện.
 */
public class SignAnimationView extends View {
    public interface Listener {
        void onEntryChanged(int entryIndex);

        void onFinished();
    }

    private static final float SIGN_MS = 2200f, GAP_MS = 450f, HAND_ZOOM = 1.7f;
    private static final int[][] HAND_LINKS = {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {0, 5}, {5, 6}, {6, 7}, {7, 8}, {5, 9},
            {9, 10}, {10, 11}, {11, 12}, {9, 13}, {13, 14}, {14, 15}, {15, 16}, {13, 17}, {0, 17}, {17, 18},
            {18, 19}, {19, 20}};
    // Chỉ số trong 53 điểm: 42 mũi, 43/44 mắt, 45/46 miệng, 47/48 vai, 49/50 khuỷu, 51/52 cổ tay (trái/phải người ký)
    private static final int NOSE = 42, SH_L = 47, SH_R = 48, EL_L = 49, EL_R = 50, WR_L = 51, WR_R = 52;

    private final List<SignEntry> entries = new ArrayList<>();
    private final Paint bone = new Paint(Paint.ANTI_ALIAS_FLAG), joint = new Paint(Paint.ANTI_ALIAS_FLAG),
            body = new Paint(Paint.ANTI_ALIAS_FLAG), head = new Paint(Paint.ANTI_ALIAS_FLAG),
            text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float speed = 1f, virtualMs;
    private long lastFrame;
    private boolean loop, playing, thumbnail;
    private int currentEntry = -1;
    private String thumbCode;
    private Listener listener;

    public SignAnimationView(Context c) {
        this(c, null);
    }

    public SignAnimationView(Context c, @Nullable AttributeSet a) {
        super(c, a);
        bone.setColor(ContextCompat.getColor(c, R.color.hand_bone));
        bone.setStyle(Paint.Style.STROKE);
        bone.setStrokeCap(Paint.Cap.ROUND);
        joint.setColor(ContextCompat.getColor(c, R.color.hand_joint));
        body.setColor(ContextCompat.getColor(c, R.color.avatar));
        body.setStyle(Paint.Style.STROKE);
        body.setStrokeCap(Paint.Cap.ROUND);
        head.setColor(ContextCompat.getColor(c, R.color.avatar));
        text.setColor(ContextCompat.getColor(c, R.color.sb_on_surface_variant));
        text.setTextAlign(Paint.Align.CENTER);
        setContentDescription("Hình động ký hiệu");
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setLoop(boolean loop) {
        this.loop = loop;
    }

    /** Ảnh thu nhỏ: vẽ tĩnh khung giữa của ký hiệu. */
    public void setThumbnail(String code) {
        thumbnail = true;
        thumbCode = code;
        playing = false;
        invalidate();
    }

    public void setSpeed(float s) {
        speed = s;
    }

    public void play(List<SignEntry> list) {
        thumbnail = false;
        entries.clear();
        entries.addAll(list);
        restart();
        StringBuilder sb = new StringBuilder("Hình động ký hiệu:");
        for (SignEntry e : list) sb.append(' ').append(e.phrase);
        setContentDescription(sb);
    }

    public void restart() {
        virtualMs = 0;
        currentEntry = -1;
        playing = !entries.isEmpty();
        lastFrame = SystemClock.uptimeMillis();
        invalidate();
    }

    public void stop() {
        playing = false;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        playing = false;
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        VslReferences refs = VslReferences.get(getContext());
        if (thumbnail) {
            float[][][] seq = refs.get(thumbCode);
            if (seq != null) drawFrame(c, seq, seq.length / 2f, true);
            return;
        }
        if (entries.isEmpty()) return;
        long now = SystemClock.uptimeMillis();
        if (playing) virtualMs += (now - lastFrame) * speed;
        lastFrame = now;
        float per = SIGN_MS + GAP_MS;
        int idx = (int) (virtualMs / per);
        if (idx >= entries.size()) {
            if (loop) {
                virtualMs %= per * entries.size();
                idx = (int) (virtualMs / per);
            } else {
                idx = entries.size() - 1;
                virtualMs = per * entries.size() - 1;
                if (playing) {
                    playing = false;
                    if (listener != null) post(listener::onFinished);
                }
            }
        }
        if (idx != currentEntry) {
            currentEntry = idx;
            if (listener != null) {
                int i = idx;
                post(() -> listener.onEntryChanged(i));
            }
        }
        SignEntry e = entries.get(idx);
        float local = virtualMs - idx * per;
        float[][][] seq = refs.get(e.code);
        if (seq == null) {
            text.setTextSize(Math.min(getWidth(), getHeight()) / 9f);
            c.drawText(e.custom ? "Ký hiệu tự dạy" : e.phrase, getWidth() / 2f, getHeight() / 2f, text);
        } else {
            float pos = Math.min(1f, local / SIGN_MS) * (seq.length - 1);
            drawFrame(c, seq, pos, false);
        }
        if (playing) postInvalidateOnAnimation();
    }

    /** Vẽ một khung (nội suy tuyến tính giữa hai khung kề nhau, bỏ qua điểm không thấy). */
    private void drawFrame(Canvas c, float[][][] seq, float pos, boolean small) {
        int a = (int) Math.floor(pos), b = Math.min(seq.length - 1, a + 1);
        float t = pos - a;
        float[][] p = new float[seq[0].length][2];
        for (int i = 0; i < p.length; i++) {
            float[] pa = seq[a][i], pb = seq[b][i];
            if (Float.isNaN(pa[0])) { p[i][0] = pb[0]; p[i][1] = pb[1]; }
            else if (Float.isNaN(pb[0])) { p[i][0] = pa[0]; p[i][1] = pa[1]; }
            else { p[i][0] = pa[0] + (pb[0] - pa[0]) * t; p[i][1] = pa[1] + (pb[1] - pa[1]) * t; }
        }
        // Khung nhìn: 1 đơn vị (bề rộng vai) ≈ 28% chiều rộng; vai ở 42% chiều cao
        float w = getWidth(), h = getHeight();
        float unit = Math.min(w * 0.28f, h * 0.24f), cx = w / 2f, cy = h * 0.42f;
        if (small) { // ảnh thu nhỏ: phóng vừa khít vùng hai bàn tay để nhìn rõ hình dạng tay
            float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
            for (int i = 0; i < 42; i++) {
                if (!ok(p[i])) continue;
                minX = Math.min(minX, p[i][0]);
                maxX = Math.max(maxX, p[i][0]);
                minY = Math.min(minY, p[i][1]);
                maxY = Math.max(maxY, p[i][1]);
            }
            if (minX <= maxX) {
                float span = Math.max(Math.max(maxX - minX, maxY - minY), 0.3f);
                unit = Math.min(w, h) * 0.8f / span;
                cx = w / 2f - (minX + maxX) / 2f * unit;
                cy = h / 2f - (minY + maxY) / 2f * unit;
            }
        }
        float d = getResources().getDisplayMetrics().density;
        float stroke = Math.max(small ? 1.5f * d : 2.5f * d, unit * 0.06f);
        body.setStrokeWidth(stroke * 2.2f);
        bone.setStrokeWidth(stroke);
        if (!small && ok(p[NOSE])) c.drawCircle(cx + p[NOSE][0] * unit, cy + p[NOSE][1] * unit, unit * 0.32f, head);
        if (!small) {
            line(c, p, SH_L, SH_R, unit, cx, cy, body);
            line(c, p, SH_L, EL_L, unit, cx, cy, body);
            line(c, p, EL_L, WR_L, unit, cx, cy, body);
            line(c, p, SH_R, EL_R, unit, cx, cy, body);
            line(c, p, EL_R, WR_R, unit, cx, cy, body);
        }
        if (!small) for (int hand = 0; hand < 2; hand++) { // phóng to bàn tay quanh cổ tay để thấy rõ ngón
            int o = hand * 21;
            if (!ok(p[o])) continue;
            for (int i = 1; i < 21; i++)
                if (ok(p[o + i])) {
                    p[o + i][0] = p[o][0] + (p[o + i][0] - p[o][0]) * HAND_ZOOM;
                    p[o + i][1] = p[o][1] + (p[o + i][1] - p[o][1]) * HAND_ZOOM;
                }
        }
        for (int hand = 0; hand < 2; hand++) {
            int o = hand * 21;
            if (!ok(p[o])) continue;
            for (int[] l : HAND_LINKS) line(c, p, o + l[0], o + l[1], unit, cx, cy, bone);
            for (int i = 0; i < 21; i++)
                if (ok(p[o + i]))
                    c.drawCircle(cx + p[o + i][0] * unit, cy + p[o + i][1] * unit, stroke * 0.9f, joint);
        }
    }

    private static boolean ok(float[] q) {
        return !Float.isNaN(q[0]) && !Float.isNaN(q[1]);
    }

    private static void line(Canvas c, float[][] p, int i, int j, float unit, float cx, float cy, Paint paint) {
        if (!ok(p[i]) || !ok(p[j])) return;
        c.drawLine(cx + p[i][0] * unit, cy + p[i][1] * unit, cx + p[j][0] * unit, cy + p[j][1] * unit, paint);
    }
}
