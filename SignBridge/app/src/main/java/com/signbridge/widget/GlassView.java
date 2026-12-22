package com.signbridge.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;

import com.signbridge.R;

/**
 * Tấm kính mờ: vẽ lại phần của {@code source} nằm ngay phía sau, làm nhòe rồi phủ màu kính.
 * Bản ghi chỉ tham chiếu RenderNode của các view con nên khi danh sách cuộn, GPU tự cập nhật mà không cần vẽ lại ở đây.
 * Dưới Android 12 không có RenderEffect: dùng nền đặc thay cho nhòe để chữ trên kính vẫn dễ đọc.
 */
public class GlassView extends View {
    /** Làm nhòe trên bản thu nhỏ 4 lần mỗi chiều: nhìn không khác mà GPU đỡ việc khi cuộn. */
    private static final int SHRINK = 4;
    private final int[] here = new int[2], there = new int[2];
    private View source;
    private Object node; // RenderNode, kiểu Object vì minSdk 24 chưa có lớp này

    public GlassView(Context c, @Nullable AttributeSet a) {
        super(c, a);
    }

    /** @param source view nằm phía sau, không được chứa chính GlassView. */
    public void setSource(View source) {
        this.source = source;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(ContextCompat.getColor(getContext(), R.color.sb_surface));
        if (Build.VERSION.SDK_INT >= 31 && source != null && c.isHardwareAccelerated()) drawBlur(c);
        c.drawColor(ContextCompat.getColor(getContext(), R.color.glass_nav));
    }

    @RequiresApi(31)
    private void drawBlur(Canvas c) {
        RenderNode n = (RenderNode) node;
        if (n == null) {
            node = n = new RenderNode("glass");
            float r = 18 * getResources().getDisplayMetrics().density / SHRINK;
            n.setRenderEffect(RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP));
        }
        getLocationInWindow(here);
        source.getLocationInWindow(there);
        n.setPosition(0, 0, getWidth() / SHRINK + 1, getHeight() / SHRINK + 1);
        Canvas rec = n.beginRecording();
        try {
            rec.drawColor(ContextCompat.getColor(getContext(), R.color.sb_surface));
            rec.scale(1f / SHRINK, 1f / SHRINK);
            rec.translate(there[0] - here[0], there[1] - here[1]);
            source.draw(rec);
        } finally {
            n.endRecording();
        }
        c.save();
        c.scale(SHRINK, SHRINK);
        c.drawRenderNode(n);
        c.restore();
    }
}
