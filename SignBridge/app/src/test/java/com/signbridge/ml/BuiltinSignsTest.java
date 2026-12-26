package com.signbridge.ml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import java.io.Reader;
import java.io.StringReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class BuiltinSignsTest {
    @Test
    public void readsLabelAndEmbedding() throws Exception {
        Map<String, float[]> m = SignSession.readBuiltin(new StringReader("SOS" + "\t0.5".repeat(VslClassifier.EMB) + "\n\n"));
        assertEquals(1, m.size());
        assertEquals(0.5f, m.get("SOS")[VslClassifier.EMB - 1], 0f);
        assertThrows(IllegalArgumentException.class, () -> SignSession.readBuiltin(new StringReader("SOS\t0.5\n")));
    }

    @Test
    public void taughtSignReplacesBuiltinIgnoringCase() {
        Map<String, float[]> m = new HashMap<>(Map.of("SOS", new float[]{1}, "nước", new float[]{2}));
        SignSession.override(m, "sos", new float[]{3});
        assertEquals(Set.of("sos", "nước"), m.keySet());
        assertEquals(3f, m.get("sos")[0], 0f);
    }

    /** Embedding phụ thuộc mô hình: đổi mô hình mà quên ghi lại builtin_signs.tsv thì SOS không còn nhận được. */
    @Test
    public void builtinSignsWereMadeWithTheShippedModel() throws Exception {
        byte[] sha = MessageDigest.getInstance("SHA-1")
                .digest(Files.readAllBytes(Paths.get("src/main/assets/vsl_model.tflite")));
        assertEquals("Mô hình đã đổi: chạy lại ml/vsl/add_builtin.py cho mọi ký hiệu có sẵn rồi mới sửa mã này",
                "1a0de6b193e101e38ea3a8d7f24627698c220c58", String.format("%040x", new BigInteger(1, sha)));
    }

    @Test
    public void shippedAssetIsValid() throws Exception {
        try (Reader r = Files.newBufferedReader(Paths.get("src/main/assets/builtin_signs.tsv"), StandardCharsets.UTF_8)) {
            SignSession.readBuiltin(r);
        }
    }
}
