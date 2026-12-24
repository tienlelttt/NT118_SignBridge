package com.signbridge.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;

/**
 * Hàng nút của hộp thoại, thay cho ButtonBarLayout (nhãn tiếng Việt dài làm nút xếp dọc lệch phải).
 * Hai nút chính/phụ chia đôi hàng nếu nhãn vừa; không vừa thì mỗi nút một hàng, nút chính trên cùng.
 * Nút thứ ba luôn nằm riêng một hàng cuối.
 */
public class DialogActions extends ViewGroup {
    private final int gap = Math.round(4 * getResources().getDisplayMetrics().density);
    private boolean split;

    public DialogActions(Context c, @Nullable AttributeSet a) {
        super(c, a);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        View main = findViewById(android.R.id.button1), side = findViewById(android.R.id.button2);
        int width = MeasureSpec.getSize(widthSpec), inner = width - getPaddingLeft() - getPaddingRight();
        int half = (inner - 2 * gap) / 2, any = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        split = main.getVisibility() != GONE && side.getVisibility() != GONE;
        if (split) {
            main.measure(any, any);
            side.measure(any, any);
            split = Math.max(main.getMeasuredWidth(), side.getMeasuredWidth()) <= half;
        }
        int height = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            boolean paired = split && (v == main || v == side);
            v.measure(MeasureSpec.makeMeasureSpec(paired ? half : inner, MeasureSpec.EXACTLY), any);
            if (!(paired && v == side)) height += (height > 0 ? gap : 0) + v.getMeasuredHeight();
        }
        height += getPaddingTop() + getPaddingBottom();
        // AlertDialogLayout chừa chỗ cho hàng nút theo chiều cao tối thiểu (như ButtonBarLayout): thiếu thì danh sách dài đẩy mất nút
        if (getMinimumHeight() != height) setMinimumHeight(height);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int left = getPaddingLeft(), y = getPaddingTop();
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            // Nút chính (con đầu tiên) đứng bên phải, nút phụ ngay sau nó đứng bên trái cùng hàng
            int x = split && v.getId() == android.R.id.button1 ? left + v.getMeasuredWidth() + 2 * gap : left;
            v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
            if (!(split && v.getId() == android.R.id.button1)) y += v.getMeasuredHeight() + gap;
        }
    }
}
