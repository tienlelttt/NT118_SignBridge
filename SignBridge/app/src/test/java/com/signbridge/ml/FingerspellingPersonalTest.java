package com.signbridge.ml;

import static org.junit.Assert.*;
import org.junit.Test;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class FingerspellingPersonalTest {
    private static FingerspellingClassifier model() throws IOException {
        return new FingerspellingClassifier(new FileInputStream("src/main/assets/fingerspelling_model.bin"));
    }

    /** Một "bàn tay" giả, cố định theo seed, không giống mẫu QIPEDC nào. */
    private static List<float[][]> hand(long seed) {
        Random random = new Random(seed);
        float[][] base = new float[21][3];
        for (float[] p : base) { p[0] = .4f + random.nextFloat() * .3f; p[1] = .3f + random.nextFloat() * .3f; p[2] = random.nextFloat() * .05f; }
        List<float[][]> frames = new ArrayList<>();
        for (int t = 0; t < 12; t++) {
            float[][] f = new float[21][3];
            for (int i = 0; i < 21; i++) for (int k = 0; k < 3; k++) f[i][k] = base[i][k] + (k == 1 ? t * .002f : 0);
            frames.add(f);
        }
        return frames;
    }

    @Test public void confirmedSampleIsRecognisedAutomaticallyNextTime() throws Exception {
        FingerspellingClassifier classifier = model();
        FingerspellingClassifier.Result first = classifier.classify(hand(7));
        assertFalse(first.automatic && first.top.get(0).letter.equals("b"));
        classifier.addPersonal("b", first.features);
        FingerspellingClassifier.Result again = classifier.classify(hand(7));
        assertEquals("b", again.top.get(0).letter);
        assertTrue(again.automatic);
    }

    @Test public void keepsNewestSamplesPerLetterAndSurvivesSaveLoad() throws Exception {
        FingerspellingClassifier classifier = model();
        for (int i = 0; i < FingerspellingClassifier.PERSONAL_PER_LETTER + 2; i++)
            classifier.addPersonal("ư", classifier.classify(hand(i)).features);
        classifier.addPersonal("a", classifier.classify(hand(99)).features);
        assertEquals(FingerspellingClassifier.PERSONAL_PER_LETTER + 1, classifier.personalCount());

        ByteArrayOutputStream saved = new ByteArrayOutputStream();
        classifier.writePersonal(saved);
        FingerspellingClassifier reloaded = model();
        reloaded.readPersonal(new ByteArrayInputStream(saved.toByteArray()));
        assertEquals(classifier.personalCount(), reloaded.personalCount());
        assertEquals("a", reloaded.classify(hand(99)).top.get(0).letter);
        // Mẫu cũ nhất (seed 0) đã bị bỏ, mẫu mới nhất vẫn còn.
        assertEquals(0f, reloaded.classify(hand(FingerspellingClassifier.PERSONAL_PER_LETTER + 1)).top.get(0).distance, 1e-6f);

        reloaded.clearPersonal();
        assertEquals(0, reloaded.personalCount());
    }

    @Test public void corruptPersonalFileAddsNothing() throws Exception {
        FingerspellingClassifier classifier = model();
        try {
            classifier.readPersonal(new ByteArrayInputStream(new byte[]{'F', 'S', 'P', '1', 0, 0, 0, 1, 0, 0}));
            fail("phải báo lỗi");
        } catch (IOException expected) {
            assertEquals(0, classifier.personalCount());
        }
        try {
            classifier.addPersonal("f", new float[FingerspellingFeatures.FRAMES][FingerspellingFeatures.SIZE]);
            fail("f không thuộc bảng chữ cái VSL");
        } catch (IllegalArgumentException expected) {
            assertEquals(0, classifier.personalCount());
        }
    }

    @Test public void removingAConfirmedSampleForgetsItOnly() throws Exception {
        FingerspellingClassifier classifier = model();
        FingerspellingClassifier.Result wrong = classifier.classify(hand(3));
        classifier.addPersonal("o", wrong.features);
        classifier.addPersonal("o", classifier.classify(hand(4)).features);
        assertTrue(classifier.removePersonal("o", wrong.features));
        assertEquals(1, classifier.personalCount());
        List<FingerspellingClassifier.Candidate> top = classifier.classify(hand(3)).top;
        assertTrue("mẫu đã quên không còn khớp tuyệt đối", top.isEmpty() || top.get(0).distance > 1e-6f);
        assertFalse(classifier.removePersonal("o", wrong.features));
    }
}
