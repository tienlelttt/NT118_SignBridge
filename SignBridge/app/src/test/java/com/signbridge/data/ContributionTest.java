package com.signbridge.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.StringWriter;

/** File xuất từ app phải đúng định dạng mà ml/vsl/import_contrib.py đọc (NaN -> null, nhãn có dấu/ký tự đặc biệt). */
public class ContributionTest {
    @Test
    public void exportJsonMatchesImporterFormat() throws Exception {
        float[][][] seq = new float[2][53][3];
        seq[0][0][0] = Float.NaN;
        seq[1][52][2] = 0.123456f;
        StringWriter w = new StringWriter();
        Contribution.writeJson(w, "ab\"12", v -> {
            v.visit("Xin chào \"bạn\"", "teach", 7L, seq);
            v.visit("bác sĩ", "practice", 8L, seq);
        });
        JSONObject o = new JSONObject(w.toString());
        assertEquals(Contribution.FORMAT, o.getInt("format"));
        assertEquals("ab\"12", o.getString("contributor"));
        JSONArray s = o.getJSONArray("samples");
        assertEquals(2, s.length());
        assertEquals("Xin chào \"bạn\"", s.getJSONObject(0).getString("label"));
        JSONArray frames = s.getJSONObject(0).getJSONArray("frames");
        assertEquals(2, frames.length());
        assertEquals(53, frames.getJSONArray(0).length());
        assertTrue(frames.getJSONArray(0).getJSONArray(0).isNull(0));
        assertEquals(0.12346, frames.getJSONArray(1).getJSONArray(52).getDouble(2), 1e-5);
    }
}
