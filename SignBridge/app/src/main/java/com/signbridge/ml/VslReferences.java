package com.signbridge.ml;

import android.content.Context;
import android.util.Log;

import androidx.annotation.Nullable;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Quỹ đạo ký hiệu mẫu của người ký VSL thật (assets/vsl_refs.bin, sinh bởi ml/vsl/train.py --mode final):
 * mỗi nhãn một chuỗi FRAMES khung × 53 điểm (x, y) đã chuẩn hoá theo vai (tâm = giữa hai vai, 1 đơn vị = bề rộng vai).
 * Định dạng: "VSLR", int version, int số nhãn, int FRAMES, int POINTS, rồi từng nhãn: int độ dài tên UTF-8, tên,
 * FRAMES×POINTS×2 byte int8 (giá trị×32, -128 = không thấy). Ít hơn 1/10 dung lượng video và không chứa ảnh người.
 */
public final class VslReferences {
    private static final String TAG = "VslReferences";
    private static VslReferences instance;
    private final Map<String, float[][][]> byLabel = new HashMap<>();
    public final int frames;

    public static synchronized VslReferences get(Context c) {
        if (instance == null) instance = new VslReferences(c.getApplicationContext());
        return instance;
    }

    private VslReferences(Context c) {
        int f = 0;
        try (InputStream in = c.getAssets().open("vsl_refs.bin"); DataInputStream d = new DataInputStream(in)) {
            byte[] magic = new byte[4];
            d.readFully(magic);
            if (!"VSLR".equals(new String(magic, "US-ASCII"))) throw new IOException("sai định dạng");
            d.readInt();
            int n = d.readInt();
            f = d.readInt();
            int points = d.readInt();
            byte[] buf = new byte[f * points * 2];
            for (int k = 0; k < n; k++) {
                byte[] name = new byte[d.readInt()];
                d.readFully(name);
                d.readFully(buf);
                float[][][] seq = new float[f][points][2];
                int i = 0;
                for (int t = 0; t < f; t++)
                    for (int p = 0; p < points; p++)
                        for (int a = 0; a < 2; a++, i++) seq[t][p][a] = buf[i] == -128 ? Float.NaN : buf[i] / 32f;
                byLabel.put(new String(name, "UTF-8"), seq);
            }
        } catch (IOException e) {
            Log.e(TAG, "Không đọc được vsl_refs.bin", e);
        }
        frames = f;
    }

    @Nullable
    public float[][][] get(String label) {
        return label == null ? null : byLabel.get(label);
    }
}
