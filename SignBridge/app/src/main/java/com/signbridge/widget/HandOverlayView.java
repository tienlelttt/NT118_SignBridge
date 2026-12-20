package com.signbridge.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.signbridge.R;
import com.signbridge.ml.HandTracker;

/** Vẽ khung xương các bàn tay lên trên khung xem trước camera (khớp tỉ lệ FILL_CENTER). */
public class HandOverlayView extends View {
    private static final int[][] LINKS = {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {0, 5}, {5, 6}, {6, 7}, {7, 8}, {5, 9},
            {9, 10}, {10, 11}, {11, 12}, {9, 13}, {13, 14}, {14, 15}, {15, 16}, {13, 17}, {0, 17}, {17, 18},
            {18, 19}, {19, 20}};
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG), dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private HandTracker.Result result;
    private boolean highlighted;

    public HandOverlayView(Context c, @Nullable AttributeSet a) {
        super(c, a);
        float d = getResources().getDisplayMetrics().density;
        line.setColor(Color.WHITE);
        line.setStrokeWidth(3.5f * d);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setAlpha(220);
        dot.setColor(ContextCompat.getColor(c, R.color.sb_secondary));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** @param highlight đổi màu điểm khớp khi đang ghi một ký hiệu */
    public void setResult(@Nullable HandTracker.Result r, boolean highlight) {
        HandTracker.Result visible = r != null && !r.hands.isEmpty() ? r : null;
        if (result == visible && (visible == null || highlighted == highlight)) return;
        result = visible;
        if (highlighted != highlight) {
            highlighted = highlight;
            dot.setColor(ContextCompat.getColor(getContext(), highlight ? R.color.sb_tertiary : R.color.sb_secondary));
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        HandTracker.Result r = result;
        if (r == null || r.hands.isEmpty()) return;
        float scale = Math.max(getWidth() / (float) r.imageWidth, getHeight() / (float) r.imageHeight);
        float ox = (getWidth() - r.imageWidth * scale) / 2f, oy = (getHeight() - r.imageHeight * scale) / 2f;
        float d = getResources().getDisplayMetrics().density;
        float w = r.imageWidth * scale, h = r.imageHeight * scale;
        for (float[][] p : r.hands) {
            for (int[] l : LINKS)
                c.drawLine(ox + p[l[0]][0] * w, oy + p[l[0]][1] * h, ox + p[l[1]][0] * w, oy + p[l[1]][1] * h, line);
            for (float[] q : p) c.drawCircle(ox + q[0] * w, oy + q[1] * h, 4.5f * d, dot);
        }
    }
}
