package com.signbridge.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import com.google.android.material.chip.Chip;
import com.signbridge.R;

/** Tạo chip đúng style Material 3 từ layout. */
public final class Chips {
    private Chips() {}

    public static Chip filter(ViewGroup parent, String text) {
        Chip c = (Chip) LayoutInflater.from(parent.getContext()).inflate(R.layout.chip_filter, parent, false);
        c.setText(text);
        return c;
    }

    public static Chip suggestion(ViewGroup parent, String text) {
        Chip c = (Chip) LayoutInflater.from(parent.getContext()).inflate(R.layout.chip_suggest, parent, false);
        c.setText(text);
        return c;
    }
}
