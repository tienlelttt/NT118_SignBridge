package com.signbridge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.signbridge.data.Account;
import com.signbridge.data.SignEntry;
import com.signbridge.data.SignMatcher;
import com.signbridge.data.Topics;
import com.signbridge.ml.VslLandmarks;
import com.signbridge.ml.VslSegmenter;
import com.signbridge.ui.translate.TranslateFragment;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class CoreLogicTest {

    private static float[][] row(boolean hand, float x) {
        List<float[][]> hands = new ArrayList<>();
        if (hand) {
            float[][] h = new float[21][3];
            for (float[] p : h) { p[0] = x; p[1] = 0.6f; }
            hands.add(h);
        }
        float[][] pose = new float[33][2];
        pose[11] = new float[]{0.6f, 0.4f};
        pose[12] = new float[]{0.4f, 0.4f};
        pose[15] = new float[]{0.6f, 0.7f};
        pose[16] = new float[]{0.4f, 0.7f};
        return VslLandmarks.row(hands, pose, 4f / 3f);
    }

    @Test
    public void segmenterEmitsOneSignWhenHandsDrop() {
        VslSegmenter s = new VslSegmenter();
        for (int i = 0; i < 5; i++) assertNull(s.feed(row(false, 0), i * 40L));
        List<float[][]> seg = null;
        for (int i = 0; i < 20; i++) assertNull(s.feed(row(true, 0.3f + i * 0.01f), (5 + i) * 40L));
        for (int i = 0; i < 10 && seg == null; i++) seg = s.feed(row(false, 0), (25 + i) * 40L);
        assertNotNull(seg);
        assertEquals(20, seg.size()); // đã cắt các khung không có tay ở cuối
        assertFalse(s.inProgress());
    }

    @Test
    public void segmenterIgnoresBriefHandFlicker() {
        VslSegmenter s = new VslSegmenter();
        for (int i = 0; i < 3; i++) s.feed(row(true, 0.3f), i * 40L);
        List<float[][]> seg = null;
        for (int i = 0; i < 10 && seg == null; i++) seg = s.feed(row(false, 0), (3 + i) * 40L);
        assertNull(seg); // < MIN_FRAMES: tay lướt qua khung hình không phải ký hiệu
    }

    @Test
    public void segmenterEndsWhenHandsHoldStillAfterSigning() {
        VslSegmenter s = new VslSegmenter();
        List<float[][]> seg = null;
        for (int i = 0; i < 12; i++) s.feed(row(true, 0.2f + i * 0.02f), i * 40L);
        for (int i = 0; i < 40 && seg == null; i++) seg = s.feed(row(true, 0.5f), (12 + i) * 40L);
        assertNotNull("tay để yên trong khung sau khi ra dấu vẫn phải kết thúc ký hiệu", seg);
    }

    @Test
    public void handAssignedToNearestPoseWristAndAspectApplied() {
        float[][] r = row(true, 0.62f); // gần cổ tay trái (pose 15 ở x=0.6)
        assertFalse(Float.isNaN(r[0][0]));
        assertTrue(Float.isNaN(r[21][0]));
        assertEquals(0.62f * 4f / 3f, r[0][0], 1e-5);
        assertEquals(0.6f, r[0][1], 1e-5);
    }

    @Test
    public void resampleUsesFloorIndex() {
        List<float[][]> seq = new ArrayList<>();
        for (int i = 0; i < 10; i++) seq.add(new float[][]{{i}});
        float[][][] r = VslLandmarks.resample(seq);
        assertEquals(VslLandmarks.T, r.length);
        assertEquals(0f, r[0][0][0], 0);
        assertEquals(9f, r[VslLandmarks.T - 1][0][0], 0);
        assertEquals(5f, r[32][0][0], 0); // floor(32 * 10 / 64)
    }

    private static SignEntry entry(String phrase) {
        SignEntry e = new SignEntry();
        e.code = phrase.toLowerCase();
        e.phrase = phrase;
        e.keywords = e.code;
        return e;
    }

    @Test
    public void matcherDropsAddressPronounsAndBlockedPhrases() {
        List<SignEntry> vocab = Arrays.asList(entry("Em"), entry("Em rể"), entry("Mua vé"), entry("Bác sĩ"),
                entry("Không hiểu"), entry("Hiểu"), entry("Vui chơi"), entry("Kí tên"), entry("Đau"), entry("Đi"));
        SignMatcher m = new SignMatcher(vocab);
        assertEquals(Collections.singletonList(vocab.get(2)), m.match("Em muốn mua vé không?"));
        assertEquals(Collections.singletonList(vocab.get(4)), m.match("Chị không hiểu à?"));
        assertEquals(Collections.singletonList(vocab.get(1)), m.match("Em rể của anh"));
        assertEquals(Collections.emptyList(), m.match("Vui lòng ký tên vào đây"));
        assertEquals(Arrays.asList(vocab.get(8), vocab.get(9), vocab.get(3)), m.match("Đau thì đi bác sĩ nhé"));
    }

    @Test
    public void coverageMarksSignedWords() {
        SignEntry bs = entry("Bác sĩ");
        boolean[] c = SignMatcher.coverage("Gặp bác sĩ ngay", Collections.singletonList(bs));
        assertTrue(Arrays.equals(new boolean[]{false, true, true, false}, c));
    }

    @Test
    public void foldRemovesVietnameseAccents() {
        assertEquals("cam on", SignMatcher.fold("Cảm ơn"));
        assertEquals("dau", SignMatcher.fold("Đau"));
    }

    @Test
    public void topicsClassifyVslLabels() {
        assertEquals(Topics.MEDICAL, Topics.of("bác sĩ"));
        assertEquals(Topics.EMERGENCY, Topics.of("cấp cứu"));
        assertEquals(Topics.EMERGENCY, Topics.of("xe cứu thương"));
        assertEquals(Topics.FAMILY, Topics.of("mẹ"));
        assertEquals(Topics.SCHOOL, Topics.of("bút chì"));
        assertEquals(Topics.ANIMALS, Topics.of("con mèo"));
        assertEquals(Topics.TRAVEL, Topics.of("máy bay"));
        assertEquals(Topics.BODY, Topics.of("bàn tay"));
        assertEquals(Topics.LETTERS, Topics.of("5"));
        assertEquals(Topics.LETTERS, Topics.of("ê"));
        assertEquals(Topics.OTHER, Topics.of("xyz"));
    }

    @Test
    public void localComposeCapitalisesAndPunctuates() {
        assertEquals("Bác sĩ giúp đỡ.", TranslateFragment.localCompose(Arrays.asList("bác sĩ", "giúp đỡ")));
    }

    @Test
    public void accountValidation() {
        assertNull(Account.validateEmail("a.b@uit.edu.vn"));
        assertNotNull(Account.validateEmail("abc"));
        assertNotNull(Account.validatePassword("12345678"));
        assertNotNull(Account.validatePassword("abc1"));
        assertNull(Account.validatePassword("matkhau123"));
        assertNotNull(Account.validateName(" "));
    }
}
