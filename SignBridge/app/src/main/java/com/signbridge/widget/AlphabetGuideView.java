package com.signbridge.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;
import androidx.core.content.ContextCompat;
import com.signbridge.R;

/** Hướng dẫn bàn tay của từng chữ từ quỹ đạo QIPEDC đã chuẩn hóa, không dùng hình tay tổng hợp. */
public final class AlphabetGuideView extends View {
    private static final int[][] LINKS = {{0,1},{1,2},{2,3},{3,4},{0,5},{5,6},{6,7},{7,8},
            {5,9},{9,10},{10,11},{11,12},{9,13},{13,14},{14,15},{15,16},{13,17},
            {0,17},{17,18},{18,19},{19,20}};
    private final float[][] features;
    private final Paint bone = new Paint(Paint.ANTI_ALIAS_FLAG), joint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final long started = SystemClock.uptimeMillis();
    private float minX = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY;
    private float minY = Float.POSITIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
    public AlphabetGuideView(Context context, float[][] features) {
        super(context);
        this.features = features;
        bone.setColor(ContextCompat.getColor(context, R.color.sb_primary));
        bone.setStrokeCap(Paint.Cap.ROUND);
        joint.setColor(ContextCompat.getColor(context, R.color.sb_secondary));
        if (features != null) for (float[] frame : features) for (int i = 0; i < 21; i++) {
            float x = frame[i * 3] + frame[63] / .2f, y = frame[i * 3 + 1] + frame[64] / .2f;
            minX = Math.min(minX, x); maxX = Math.max(maxX, x);
            minY = Math.min(minY, y); maxY = Math.max(maxY, y);
        }
        setContentDescription("Động tác mẫu của chữ cái");
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (features == null) return;
        float phase = Math.min(1f, ((SystemClock.uptimeMillis() - started) % 4200) / 3600f) * (features.length - 1);
        int a = (int) phase, b = Math.min(a + 1, features.length - 1);
        float f = phase - a;
        float unit = Math.min(getWidth() * .82f / Math.max(.2f, maxX - minX), getHeight() * .82f / Math.max(.2f, maxY - minY));
        float cx = getWidth() / 2f - (minX + maxX) * unit / 2, cy = getHeight() / 2f - (minY + maxY) * unit / 2;
        float[][] points = new float[21][2];
        for (int i = 0; i < 21; i++) for (int k = 0; k < 2; k++) {
            float x = features[a][i * 3 + k] + features[a][63 + k] / .2f;
            float y = features[b][i * 3 + k] + features[b][63 + k] / .2f;
            points[i][k] = (k == 0 ? cx : cy) + (x + (y - x) * f) * unit;
        }
        float density = getResources().getDisplayMetrics().density;
        bone.setStrokeWidth(3 * density);
        for (int[] edge : LINKS) canvas.drawLine(points[edge[0]][0], points[edge[0]][1], points[edge[1]][0], points[edge[1]][1], bone);
        for (float[] point : points) canvas.drawCircle(point[0], point[1], 4 * density, joint);
        if (isAttachedToWindow()) postInvalidateOnAnimation();
    }
}
