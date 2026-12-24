package com.signbridge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
import java.util.Map;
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

    private static List<float[][]> readSegment(JSONArray raw) throws Exception {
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
        return VslLandmarks.trim(seq);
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
            VslClassifier.Result res = clf.classify(readSegment(o.getJSONArray("raw")), 3);
            totalMs += res.inferenceMs;
            if (res.top.get(0).label.equals(o.getString("label"))) agree++;
            else Log.w("VslModelDeviceTest", "khác: " + res.top.get(0).label + " vs " + o.getString("label"));
        }
        Log.i("VslModelDeviceTest", "khớp " + agree + "/" + cases.length() + ", trung bình "
                + totalMs / Math.max(1, cases.length()) + " ms");
        assertTrue("khớp " + agree + "/" + cases.length(), agree >= cases.length() - 1); // cho phép lệch fp16
    }

    @Test
    public void weakCustomMatchIsExcludedBeforeRanking() throws Exception {
        var inst = InstrumentationRegistry.getInstrumentation();
        JSONArray cases = new JSONArray(read(inst.getContext().getAssets().open("vsl_device_fixture.json")));
        List<float[][]> segment = readSegment(cases.getJSONObject(0).getJSONArray("raw"));
        try (VslClassifier clf = new VslClassifier(inst.getTargetContext())) {
            float[] prototype = VslClassifier.prototype(List.of(clf.classify(segment, 1).embedding));
            int anchor = 0;
            for (int i = 1; i < prototype.length; i++) {
                if (Math.abs(prototype[i]) > Math.abs(prototype[anchor])) anchor = i;
            }
            int axis = (anchor + 1) % prototype.length;
            float[] weak = prototype.clone();
            for (int i = 0; i < weak.length; i++) weak[i] *= .52f;
            // Thêm một thành phần vuông góc để độ tương đồng với dấu thật chỉ còn 0,52.
            float scale = (float) (Math.sqrt(1 - .52f * .52f) / Math.hypot(prototype[anchor], prototype[axis]));
            weak[anchor] += scale * prototype[axis];
            weak[axis] -= scale * prototype[anchor];

            clf.setCustom(Map.of("SOS", weak));
            assertFalse(clf.classify(segment, clf.labels().length + 1).top.stream().anyMatch(c -> c.custom));
            clf.setCustom(Map.of("SOS", prototype));
            assertTrue(clf.classify(segment, 3).top.stream().anyMatch(c -> c.custom && c.label.equals("SOS")));
        }
    }

    /** Dạy bằng một tay thì tay kia, hoặc bàn tay bị Pose gán nhầm ô, vẫn phải nhận ra. */
    @Test
    public void taughtSignIsRecognisedWithEitherHand() throws Exception {
        var inst = InstrumentationRegistry.getInstrumentation();
        JSONArray cases = new JSONArray(read(inst.getContext().getAssets().open("vsl_device_fixture.json")));
        int[] passed = new int[3];
        try (VslClassifier clf = new VslClassifier(inst.getTargetContext())) {
            for (int i = 0; i < cases.length(); i++) {
                List<float[][]> taught = readSegment(cases.getJSONObject(i).getJSONArray("raw"));
                int left = 0, right = 0;
                for (float[][] r : taught) {
                    if (!Float.isNaN(r[0][0])) left++;
                    if (!Float.isNaN(r[21][0])) right++;
                }
                int hidden = left > right ? 21 : 0; // mẫu có sẵn đều hai tay: che tay ít thấy hơn thành ký hiệu một tay
                for (float[][] r : taught) for (int k = 0; k < 21; k++) r[hidden + k] = new float[]{Float.NaN, Float.NaN, Float.NaN};
                clf.setCustom(Map.of("SOS", VslClassifier.prototype(List.of(clf.classify(taught, 1).embedding))));
                List<float[][]> otherHand = new ArrayList<>(), wrongSlot = new ArrayList<>();
                for (float[][] r : taught) {
                    otherHand.add(swapSides(r, true));
                    wrongSlot.add(swapSides(r, false));
                }
                List<List<float[][]>> signed = List.of(taught, otherHand, wrongSlot);
                for (int k = 0; k < 3; k++) if (clf.classify(signed.get(k), 1).scoreOf("SOS") >= .7f) passed[k]++;
            }
        }
        String summary = "cùng tay " + passed[0] + ", tay kia " + passed[1] + ", nhầm ô " + passed[2] + " trên " + cases.length();
        android.util.Log.d("VslSign", summary);
        assertEquals(summary, cases.length(), passed[0]);
        assertEquals(summary, cases.length(), passed[2]);
        assertTrue(summary, passed[1] >= cases.length() * .9f);
    }

    /** Đổi ô tay trái/phải; {@code mirror} = lật cả người (làm bằng tay kia thật). */
    private static float[][] swapSides(float[][] row, boolean mirror) {
        int[] pose = {0, 2, 1, 4, 3, 6, 5, 8, 7, 10, 9};
        float[][] out = new float[row.length][];
        for (int i = 0; i < row.length; i++) {
            out[i] = row[i < 42 ? (i + 21) % 42 : mirror ? 42 + pose[i - 42] : i].clone();
            if (mirror) out[i][0] = 1 - out[i][0];
        }
        return out;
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
