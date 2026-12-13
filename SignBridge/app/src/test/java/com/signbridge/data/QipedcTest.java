package com.signbridge.data;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Chọn video QIPEDC: máy chủ tìm chuỗi con không dấu nên kết quả lẫn nhiều từ khác, app phải lọc đúng từ. */
public class QipedcTest {
    // Rút gọn từ phản hồi thật của POST /dictionary/getAll (14/12/2026)
    private static final String BO = "{\"data\":["
            + "{\"word\":\"Ba chân bốn cẳng\",\"_word\":\"ba chan bon cang\",\"_id\":\"W00065\"},"
            + "{\"word\":\"bò\",\"_word\":\"bo\",\"_id\":\"W00288\"},"
            + "{\"word\":\"bố\",\"_word\":\"bo\",\"_id\":\"W00325\"},"
            + "{\"word\":\"bố mẹ\",\"_word\":\"bo me\",\"_id\":\"W00326\"},"
            + "{\"word\":\"bố (cha)\",\"_word\":\"bo (cha)\",\"_id\":\"W09999\"},"
            + "{\"word\":\"bố\",\"_word\":\"bo\",\"_id\":\"../evil?x=\"}]}";
    private static final String GIUP_DO = "{\"data\":["
            + "{\"word\":\"giúp đỡ\",\"_word\":\"giup do\",\"_id\":\"W01497B\"},"
            + "{\"word\":\"giúp đỡ\",\"_word\":\"giup do\",\"_id\":\"W01497N\"},"
            + "{\"word\":\"giúp đỡ\",\"_word\":\"giup do\",\"_id\":\"W01497T\"}]}";
    private static final String NOTES = "{\"data\":["
            + "{\"word\":\"con lợn (con heo)\",\"_word\":\"con lon (con heo)\",\"_id\":\"W02001\"},"
            + "{\"word\":\"con lợn rừng\",\"_word\":\"con lon rung\",\"_id\":\"W02002\"},"
            + "{\"word\":\"trẻ con/con nít\",\"_word\":\"tre con/con nit\",\"_id\":\"W02003\"}]}";

    /** Mã video, thêm "~" nếu chỉ khớp sau khi bỏ chú thích. */
    private static List<String> ids(List<Qipedc.Video> videos) {
        List<String> out = new ArrayList<>();
        for (Qipedc.Video v : videos) out.add(v.id + (v.exact ? "" : "~"));
        return out;
    }

    @Test
    public void keepsExactWordIgnoringCaseAndUnsafeIds() throws Exception {
        // phrase trong app viết hoa chữ đầu (DbHelper.phraseOf), từ trên QIPEDC viết thường; có mục đúng thì bỏ "bố (cha)"
        assertEquals(Collections.singletonList("W00325"), ids(Qipedc.matches(BO, "Bố")));
        assertEquals(Arrays.asList("W01497B", "W01497N", "W01497T"), ids(Qipedc.matches(GIUP_DO, "Giúp đỡ")));
        assertEquals(Collections.emptyList(), ids(Qipedc.matches("{\"data\":[]}", "Bác sĩ")));
    }

    @Test
    public void withoutExactWordFallsBackToWordsWithNotes() throws Exception {
        assertEquals(Collections.singletonList("W02001~"), ids(Qipedc.matches(NOTES, "Con lợn")));
        assertEquals(Collections.singletonList("W02003~"), ids(Qipedc.matches(NOTES, "Trẻ con")));
        assertEquals("con lợn (con heo)", Qipedc.matches(NOTES, "Con lợn").get(0).word); // hiện cho người học kiểm nghĩa
    }

    @Test
    public void queryIsLowercaseWithoutDiacritics() {
        assertEquals("giup do", Qipedc.unaccent(" Giúp đỡ "));
        assertEquals("dien thoai", Qipedc.unaccent("Điện thoại"));
    }
}
