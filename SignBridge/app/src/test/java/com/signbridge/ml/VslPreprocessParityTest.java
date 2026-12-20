package com.signbridge.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.junit.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Tiền xử lý phía app (cắt khung trống + lấy mẫu lại 64 khung) phải cho ĐÚNG tensor mà Python đã dùng khi huấn luyện.
 * Dữ liệu mẫu (chuỗi thật từ tập test) do ml/vsl/train.py --mode final xuất ra.
 */
public class VslPreprocessParityTest {
    private static final float MISSING = -999f;

    @Test
    public void javaTrimAndResampleMatchPython() throws Exception {
        InputStream in = getClass().getClassLoader().getResourceAsStream("vsl_preprocess_fixture.json");
        assertNotNull("Thiếu vsl_preprocess_fixture.json: chạy ml/vsl/train.py --mode final", in);
        String json;
        try (Scanner s = new Scanner(in, StandardCharsets.UTF_8.name()).useDelimiter("\\A")) {
            json = s.next();
        }
        JSONArray cases = new JSONArray(json);
        assertTrue(cases.length() > 0);
        for (int c = 0; c < cases.length(); c++) {
            List<float[][]> raw = rows(cases.getJSONObject(c).getJSONArray("raw"));
            List<float[][]> expected = rows(cases.getJSONObject(c).getJSONArray("expected"));
            assertTrue("mẫu thô phải có khung trống ở đầu để kiểm tra cắt", !VslLandmarks.hasHand(raw.get(0)));
            float[][][] got = VslLandmarks.resample(VslLandmarks.trim(raw));
            assertEquals(expected.size(), got.length);
            for (int t = 0; t < got.length; t++)
                for (int p = 0; p < VslLandmarks.POINTS; p++)
                    for (int k = 0; k < 3; k++) {
                        float e = expected.get(t)[p][k], g = got[t][p][k];
                        if (Float.isNaN(e)) assertTrue("case " + c + " t" + t + " p" + p, Float.isNaN(g));
                        else assertEquals("case " + c + " t" + t + " p" + p, e, g, 1e-4);
                    }
        }
    }

    private static List<float[][]> rows(JSONArray a) throws Exception {
        List<float[][]> out = new ArrayList<>();
        for (int t = 0; t < a.length(); t++) {
            JSONArray f = a.getJSONArray(t);
            float[][] r = new float[f.length()][3];
            for (int p = 0; p < f.length(); p++)
                for (int k = 0; k < 3; k++) {
                    float v = (float) f.getJSONArray(p).getDouble(k);
                    r[p][k] = v == MISSING ? Float.NaN : v;
                }
            out.add(r);
        }
        return out;
    }
}
