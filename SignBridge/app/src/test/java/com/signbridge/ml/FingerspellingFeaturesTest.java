package com.signbridge.ml;

import static org.junit.Assert.*;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class FingerspellingFeaturesTest {
    private JSONArray fixtures() throws Exception { return fixtures("fingerspelling_preprocess_fixture.json"); }
    private JSONArray fixtures(String name) throws Exception {
        InputStream in = getClass().getClassLoader().getResourceAsStream(name);
        assertNotNull(in);
        try (Scanner scanner = new Scanner(in, StandardCharsets.UTF_8.name()).useDelimiter("\\A")) {
            return new JSONArray(scanner.next());
        }
    }
    private List<float[][]> rows(JSONArray frames) throws Exception {
        List<float[][]> raw = new ArrayList<>();
        for (int t = 0; t < frames.length(); t++) {
            float[][] hand = new float[21][3];
            for (int p = 0; p < 21; p++) for (int k = 0; k < 3; k++)
                hand[p][k] = (float) frames.getJSONArray(t).getJSONArray(p).getDouble(k);
            raw.add(hand);
        }
        return raw;
    }
    @Test public void preprocessingMatchesPythonOnRealVideoLandmarks() throws Exception {
        JSONArray cases = fixtures();
        for (int c = 0; c < cases.length(); c++) {
            JSONObject sample = cases.getJSONObject(c);
            float[][] actual = FingerspellingFeatures.describe(rows(sample.getJSONArray("raw")));
            JSONArray expected = sample.getJSONArray("expected");
            for (int t = 0; t < actual.length; t++) for (int k = 0; k < actual[t].length; k++)
                assertEquals("case " + c + " t" + t + " k" + k, expected.getJSONArray(t).getDouble(k), actual[t][k], 5e-4);
        }
    }
    @Test public void exportedModelCoversAll29AndReadsReferenceSequences() throws Exception {
        FingerspellingClassifier classifier = new FingerspellingClassifier(new FileInputStream("src/main/assets/fingerspelling_model.bin"));
        assertEquals(29, FingerspellingClassifier.ALPHABET.length());
        for (char letter : FingerspellingClassifier.ALPHABET.toCharArray()) assertNotNull(classifier.guide(String.valueOf(letter)));
        JSONArray cases = fixtures();
        for (int c = 0; c < cases.length(); c++) {
            JSONObject sample = cases.getJSONObject(c);
            FingerspellingClassifier.Result result = classifier.classify(rows(sample.getJSONArray("raw")));
            assertEquals(sample.getString("label"), result.top.get(0).letter);
        }
    }
    @Test public void networkMatchesPython() throws Exception {
        FingerspellingClassifier classifier = new FingerspellingClassifier(new FileInputStream("src/main/assets/fingerspelling_model.bin"));
        JSONArray cases = fixtures("fingerspelling_net_fixture.json");
        assertTrue(cases.length() > 0);
        for (int c = 0; c < cases.length(); c++) {
            JSONObject sample = cases.getJSONObject(c);
            float[] actual = classifier.probabilities(FingerspellingFeatures.describe(rows(sample.getJSONArray("raw"))));
            for (int i = 0; i < actual.length; i++)
                assertEquals("case " + c + " " + i, sample.getJSONArray("net").getDouble(i), actual[i], 1e-3);
            assertEquals(sample.getString("label"), classifier.classify(rows(sample.getJSONArray("raw"))).top.get(0).letter);
        }
    }
}
