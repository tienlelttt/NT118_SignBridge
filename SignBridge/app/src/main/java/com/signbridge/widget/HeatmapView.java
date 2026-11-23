package com.signbridge.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.signbridge.R;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Lịch nhiệt 5 tuần × 7 ngày: ô đậm dần theo tỉ lệ điểm/mục tiêu, viền cam = ngày dùng thẻ đóng băng. */
public class HeatmapView extends View {
    public static final int WEEKS = 5;
    private final Paint cell = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG),
            label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private Map<LocalDate, Float> ratio = new HashMap<>();
    private Set<LocalDate> frozen = java.util.Collections.emptySet();
    private LocalDate today = LocalDate.now();
    private final int base, empty;

    public HeatmapView(Context c, @Nullable AttributeSet a) {
        super(c, a);
        base = ContextCompat.getColor(c, R.color.sb_secondary);
        empty = ContextCompat.getColor(c, R.color.sb_container_high);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(2.5f * getResources().getDisplayMetrics().density);
        ring.setColor(ContextCompat.getColor(c, R.color.sb_tertiary));
        label.setColor(ContextCompat.getColor(c, R.color.sb_on_surface_variant));
        label.setTextAlign(Paint.Align.CENTER);
        label.setTextSize(11 * getResources().getDisplayMetrics().scaledDensity);
    }

    public void setData(Map<LocalDate, Float> ratio, Set<LocalDate> frozen, LocalDate today) {
        this.ratio = ratio;
        this.frozen = frozen;
        this.today = today;
        int learned = 0;
        for (float v : ratio.values()) if (v >= 1f) learned++;
        setContentDescription("Lịch học 35 ngày gần nhất: đạt mục tiêu " + learned + " ngày");
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        float size = width / 7f;
        setMeasuredDimension(width, (int) (size * WEEKS + label.getTextSize() * 1.8f));
    }

    @Override
    protected void onDraw(Canvas c) {
        float size = getWidth() / 7f, pad = size * 0.12f, corner = size * 0.22f;
        String[] dow = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
        for (int i = 0; i < 7; i++) c.drawText(dow[i], size * i + size / 2, label.getTextSize(), label);
        float top = label.getTextSize() * 1.6f;
        // Cột = thứ (T2..CN), hàng cuối = tuần này
        LocalDate monday = today.minusDays(today.getDayOfWeek().getValue() - 1).minusWeeks(WEEKS - 1);
        for (int w = 0; w < WEEKS; w++)
            for (int d = 0; d < 7; d++) {
                LocalDate day = monday.plusDays(w * 7L + d);
                if (day.isAfter(today)) continue;
                Float v = ratio.get(day);
                float t = v == null ? 0f : Math.min(1f, v);
                cell.setColor(t <= 0 ? empty : ColorUtils.blendARGB(empty, base, 0.25f + 0.75f * t));
                r.set(size * d + pad, top + size * w + pad, size * (d + 1) - pad, top + size * (w + 1) - pad);
                c.drawRoundRect(r, corner, corner, cell);
                if (frozen.contains(day) || day.equals(today)) {
                    ring.setColor(ContextCompat.getColor(getContext(), day.equals(today) ? R.color.sb_primary : R.color.sb_tertiary));
                    c.drawRoundRect(r, corner, corner, ring);
                }
            }
    }
}
