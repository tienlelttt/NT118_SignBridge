package com.signbridge.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import com.signbridge.ui.Motion;

/** Nền chuyển sắc động của màn mở đầu: quầng sáng trôi chậm, màu hòa dần theo trang đang vuốt. */
public class AuroraView extends View {
    /** Mỗi trang: đỉnh, đáy (luôn đậm để chữ trắng phía dưới dễ đọc), quầng 1, quầng 2. */
    private static final int[][] PAGES = {
            {0xFF2563EB, 0xFF14276B, 0xFF38BDF8, 0xFF7C93FF},
            {0xFF0B78C2, 0xFF10305F, 0xFF5EEAD4, 0xFF60A5FA},
            {0xFF3F51D9, 0xFF1C2160, 0xFFFB9A5C, 0xFF60A5FA}};

    private final Paint base = new Paint(), glowA = new Paint(), glowB = new Paint();
    private final ValueAnimator drift = ValueAnimator.ofFloat(0f, (float) (2 * Math.PI));
    private float page;

    public AuroraView(Context c, @Nullable AttributeSet a) {
        super(c, a);
        drift.setDuration(16000);
        drift.setRepeatCount(ValueAnimator.INFINITE);
        drift.setInterpolator(new LinearInterpolator());
        drift.addUpdateListener(v -> invalidate());
    }

    /** @param page vị trí trang có phần lẻ khi đang vuốt, vd. 0.5 = giữa trang 1 và 2. */
    public void setPage(float page) {
        this.page = page;
        shade();
        invalidate();
    }

    private void shade() {
        if (getHeight() == 0) return;
        base.setShader(new LinearGradient(0, 0, 0, getHeight(), color(0), color(1), Shader.TileMode.CLAMP));
        glowA.setShader(glow(color(2), 0xB0));
        glowB.setShader(glow(color(3), 0x90));
    }

    private int color(int i) {
        int from = Math.max(0, Math.min(PAGES.length - 1, (int) page)), to = Math.min(PAGES.length - 1, from + 1);
        return ColorUtils.blendARGB(PAGES[from][i], PAGES[to][i], Math.max(0f, Math.min(1f, page - from)));
    }

    /** Quầng bán kính 1 quanh gốc tọa độ; phóng và dời bằng canvas nên không phải tạo lại mỗi khung hình. */
    private static RadialGradient glow(int color, int alpha) {
        return new RadialGradient(0, 0, 1, ColorUtils.setAlphaComponent(color, alpha),
                ColorUtils.setAlphaComponent(color, 0), Shader.TileMode.CLAMP);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        shade();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), t = drift.isRunning() ? (float) drift.getAnimatedValue() : 0f;
        c.drawRect(0, 0, w, h, base);
        blob(c, glowA, w * (0.15f + 0.12f * (float) Math.sin(t) + 0.3f * page), h * (0.14f + 0.04f * (float) Math.cos(t)), w * 0.85f);
        blob(c, glowB, w * (0.95f - 0.1f * (float) Math.cos(t) - 0.3f * page), h * (0.4f + 0.05f * (float) Math.sin(t)), w * 0.8f);
    }

    private static void blob(Canvas c, Paint p, float x, float y, float r) {
        c.save();
        c.translate(x, y);
        c.scale(r, r);
        c.drawCircle(0, 0, 1, p);
        c.restore();
    }

    @Override
    public void onVisibilityAggregated(boolean visible) {
        super.onVisibilityAggregated(visible);
        if (visible && Motion.enabled(getContext())) drift.start();
        else drift.cancel();
    }
}
