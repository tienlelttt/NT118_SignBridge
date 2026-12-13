package com.signbridge.ui.translate;

import com.signbridge.ml.FingerspellingClassifier;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Ghép đúng chữ đã nhận, giữ nguyên Ă/Â/Đ/Ê/Ô/Ơ/Ư; dấu thanh do người dùng chọn rõ. */
public final class FingerspellingComposer {
    private String text = "";
    private static final String TONES = "\u0301\u0300\u0309\u0303\u0323";
    /** Hoàn tác cho các chữ được thêm kèm onUndo, cùng nội dung ô nháp ngay sau khi thêm chữ đó. */
    private final List<Runnable> undo = new ArrayList<>();
    private final List<String> undoText = new ArrayList<>();
    public String text() { return text; }
    public void setText(String value) {
        String normalized = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFC);
        // Sửa bằng bàn phím: các chữ đã chọn không còn đúng chỗ, bỏ hoàn tác để ← không quên nhầm mẫu.
        if (!normalized.equals(text)) { undo.clear(); undoText.clear(); }
        text = normalized;
    }
    public boolean append(String letter) { return append(letter, null); }
    /** @param onUndo chạy khi chính chữ này bị xóa bằng backspace lúc nó còn là chữ cuối và chưa bị sửa */
    public boolean append(String letter, Runnable onUndo) {
        String normalized = Normalizer.normalize(letter, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
        if (normalized.length() != 1 || FingerspellingClassifier.ALPHABET.indexOf(normalized) < 0 || text.length() >= 80) return false;
        text += normalized;
        if (onUndo != null) { undo.add(onUndo); undoText.add(text); }
        return true;
    }
    public void backspace() {
        if (text.isEmpty()) return;
        // Bản ghi không còn khớp phần đầu ô nháp (đã sửa bằng bàn phím/dấu thanh) thì bỏ, không hoàn tác nhầm.
        while (!undo.isEmpty() && !text.startsWith(undoText.get(undo.size() - 1))) forget();
        Runnable action = !undo.isEmpty() && undoText.get(undo.size() - 1).equals(text) ? undo.get(undo.size() - 1) : null;
        if (action != null) forget();
        text = text.substring(0, text.offsetByCodePoints(text.length(), -1));
        if (action != null) action.run();
    }
    public void clear() { text = ""; undo.clear(); undoText.clear(); }
    public String commit() { String word = text.trim().replaceAll("\\s+", " "); clear(); return word; }
    private void forget() { undo.remove(undo.size() - 1); undoText.remove(undoText.size() - 1); }
    public List<Integer> vowels() {
        List<Integer> positions = new ArrayList<>();
        for (int i = 0; i < text.length(); i++) {
            String base = Normalizer.normalize(text.substring(i, i + 1), Normalizer.Form.NFD).toLowerCase(Locale.ROOT);
            if (!base.isEmpty() && "aeiouy".indexOf(base.charAt(0)) >= 0) positions.add(i);
        }
        return positions;
    }
    /** tone = 0 bỏ dấu, 1 sắc, 2 huyền, 3 hỏi, 4 ngã, 5 nặng. */
    public boolean tone(int index, int tone) {
        if (tone < 0 || tone > 5 || !vowels().contains(index)) return false;
        String nfd = Normalizer.normalize(text.substring(index, index + 1), Normalizer.Form.NFD);
        StringBuilder base = new StringBuilder();
        for (char c : nfd.toCharArray()) if (TONES.indexOf(c) < 0) base.append(c);
        if (tone > 0) base.append(TONES.charAt(tone - 1));
        String replacement = Normalizer.normalize(base, Normalizer.Form.NFC);
        text = text.substring(0, index) + replacement + text.substring(index + 1);
        return true;
    }
}
