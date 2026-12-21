package com.signbridge.ui.translate;

import static org.junit.Assert.*;
import org.junit.Test;

public class FingerspellingComposerTest {
    @Test public void spellsVietnameseWordsWithDistinctLetterModifiers() {
        FingerspellingComposer composer = new FingerspellingComposer();
        assertTrue(composer.append("T")); assertTrue(composer.append("Ô")); assertTrue(composer.append("I"));
        assertEquals("tôi", composer.commit());
        for (String letter : new String[]{"k", "h", "ô", "n", "g"}) composer.append(letter);
        assertEquals("không", composer.commit());
        assertTrue(composer.append("Đ")); assertTrue(composer.append("a\u0306"));
        assertEquals("đă", composer.text());
        assertFalse(composer.append("F"));
    }
    @Test public void explicitToneDoesNotRemoveCircumflexOrHorn() {
        FingerspellingComposer composer = new FingerspellingComposer();
        composer.setText("hiêu"); assertTrue(composer.tone(2, 3)); assertEquals("hiểu", composer.text());
        assertTrue(composer.tone(2, 0)); assertEquals("hiêu", composer.text());
        composer.setText("ban"); composer.tone(1, 5); assertEquals("bạn", composer.text());
        composer.setText("tư"); composer.tone(1, 2); assertEquals("từ", composer.text());
        assertFalse(composer.tone(0, 1));
    }
    @Test public void editsAndWordBoundariesDoNotAddSpacesBetweenLetters() {
        FingerspellingComposer composer = new FingerspellingComposer();
        composer.setText("nước"); composer.backspace(); assertEquals("nướ", composer.text());
        composer.clear(); composer.append("a"); composer.append("a"); assertEquals("aa", composer.commit());
        assertEquals("", composer.text());
    }
    @Test public void backspaceUndoesOnlyTheUnchangedLetterTheUserConfirmed() {
        FingerspellingComposer composer = new FingerspellingComposer();
        int[] undone = new int[1];
        composer.append("b", () -> undone[0]++);   // người dùng chọn B -> app học
        composer.append("a");                      // A tự nhận, không học
        composer.backspace(); assertEquals("b", composer.text()); assertEquals(0, undone[0]);
        composer.backspace(); assertEquals("", composer.text()); assertEquals(1, undone[0]);
        composer.backspace(); assertEquals(1, undone[0]);

        composer.append("a", () -> undone[0]++);
        composer.tone(0, 2);                        // đã sửa thành "à": không còn là chữ vừa học
        composer.backspace(); assertEquals(1, undone[0]);

        composer.append("o", () -> undone[0]++);
        composer.commit();                          // đã chốt từ: backspace sau đó không hoàn tác chữ cũ
        composer.setText("o"); composer.backspace(); assertEquals(1, undone[0]);

        composer.append("b", () -> undone[0]++);   // chọn B
        composer.setText("");                       // xóa bằng bàn phím
        composer.append("b");                       // B khác, tự nhận
        composer.backspace(); assertEquals("", composer.text()); assertEquals(1, undone[0]);
    }
}
