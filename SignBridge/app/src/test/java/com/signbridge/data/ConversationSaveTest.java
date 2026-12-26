package com.signbridge.data;

import static org.junit.Assert.assertEquals;

import com.signbridge.MainActivity;
import com.signbridge.data.Models.Message;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** Lưu hội thoại không được gộp hoặc làm mất câu chưa lưu của lần mở app trước. */
public class ConversationSaveTest {
    private static MainActivity.Conversation conversation(long oldDraftEnd, long... ids) {
        MainActivity.Conversation c = new MainActivity.Conversation();
        c.oldDraftEnd = oldDraftEnd;
        for (long id : ids) {
            Message m = new Message(true, "Câu " + id);
            m.id = id;
            c.messages.add(m);
        }
        return c;
    }

    private static List<Long> ids(List<Message> messages) {
        List<Long> out = new ArrayList<>();
        for (Message m : messages) out.add(m.id);
        return out;
    }

    private static ConversationSave.Pending pending(String payload) {
        return new ConversationSave.Pending("u", "c", "Tên", 0, 9, payload, false);
    }

    @Test
    public void currentSentencesAreSavedWithoutOldDraft() {
        assertEquals(List.of(3L, 4L), ids(conversation(2, 1, 2, 3, 4).toSave()));
        assertEquals(List.of(1L, 2L), ids(conversation(0, 1, 2).toSave()));
    }

    @Test
    public void oldDraftIsSavedWhenNothingNewWasSaid() {
        assertEquals(List.of(1L, 2L), ids(conversation(2, 1, 2).toSave()));
    }

    @Test
    public void cleanupStartsAtFirstSavedSentence() throws Exception {
        assertEquals(3, pending("[{\"id\":3},{\"id\":4}]").fromId());
        assertEquals("bản chụp từ phiên bản cũ", 0, pending("[{\"text\":\"a\"}]").fromId());
    }
}
