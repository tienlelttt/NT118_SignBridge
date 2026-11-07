package com.signbridge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.signbridge.data.DbHelper;
import com.signbridge.data.SignEntry;
import com.signbridge.ml.VslClassifier;
import com.signbridge.ml.VslLandmarks;
import com.signbridge.ml.VslReferences;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Chạy trên thiết bị/emulator: mô hình VSL qua LiteRT Android + tiền xử lý Java phải cho cùng nhãn với TFLite
 * Python trên chuỗi landmark thật của người ký lạ (tập test). Kiểm tra luôn từ điển và quỹ đạo mẫu khớp mô hình.
 */
@RunWith(AndroidJUnit4.class)
public class VslModelDeviceTest {
    private static String read(InputStream in) {
        try (Scanner s = new Scanner(in, StandardCharsets.UTF_8.name()).useDelimiter("\\A")) {
            return s.next();
        }
    }

    @Test
    public void javaPipelineMatchesPythonTflite() throws Exception {
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Context test = InstrumentationRegistry.getInstrumentation().getContext();
        VslClassifier clf = new VslClassifier(app);
        JSONArray cases = new JSONArray(read(test.getAssets().open("vsl_device_fixture.json")));
        int agree = 0;
        long totalMs = 0;
        for (int c = 0; c < cases.length(); c++) {
            JSONObject o = cases.getJSONObject(c);
            JSONArray raw = o.getJSONArray("raw");
            List<float[][]> seq = new ArrayList<>();
            for (int t = 0; t < raw.length(); t++) {
                JSONArray f = raw.getJSONArray(t);
                float[][] r = new float[VslLandmarks.POINTS][3];
                for (int p = 0; p < VslLandmarks.POINTS; p++)
                    for (int k = 0; k < 3; k++) {
                        float v = (float) f.getJSONArray(p).getDouble(k);
                        r[p][k] = v == -999f ? Float.NaN : v;
                    }
                seq.add(r);
            }
            VslClassifier.Result res = clf.classify(VslLandmarks.trim(seq), 3);
            totalMs += res.inferenceMs;
            if (res.top.get(0).label.equals(o.getString("label"))) agree++;
            else Log.w("VslModelDeviceTest", "khác: " + res.top.get(0).label + " vs " + o.getString("label"));
        }
        Log.i("VslModelDeviceTest", "khớp " + agree + "/" + cases.length() + ", trung bình "
                + totalMs / Math.max(1, cases.length()) + " ms");
        assertTrue("khớp " + agree + "/" + cases.length(), agree >= cases.length() - 1); // cho phép lệch fp16
    }

    @Test
    public void dictionaryAndReferencesCoverEveryModelLabel() throws Exception {
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        VslClassifier clf = new VslClassifier(app);
        List<SignEntry> all = DbHelper.get(app).getAllSigns();
        assertEquals(clf.labels().length, all.size());
        VslReferences refs = VslReferences.get(app);
        for (String l : clf.labels()) assertNotNull("thiếu quỹ đạo mẫu: " + l, refs.get(l));
    }
}
