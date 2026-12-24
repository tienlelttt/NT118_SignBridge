package com.signbridge.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;

public class BuiltinSignsTest {
    @Test
    public void readsLabelAndEmbedding() throws Exception {
        Map<String, float[]> m = SignSession.readBuiltin(new StringReader("SOS" + "\t0.5".repeat(VslClassifier.EMB) + "\n\n"));
        assertEquals(1, m.size());
        assertEquals(0.5f, m.get("SOS")[VslClassifier.EMB - 1], 0f);
        assertThrows(IllegalArgumentException.class, () -> SignSession.readBuiltin(new StringReader("SOS\t0.5\n")));
    }

    @Test
    public void shippedAssetIsValid() throws Exception {
        try (Reader r = Files.newBufferedReader(Paths.get("src/main/assets/builtin_signs.tsv"), StandardCharsets.UTF_8)) {
            SignSession.readBuiltin(r);
        }
    }
}
