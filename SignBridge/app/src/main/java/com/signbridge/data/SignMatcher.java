package com.signbridge.data;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Chiều Nói/Gõ → Ký hiệu khi offline: tách câu thành từ, khớp tham lam cụm từ dài nhất với từ vựng VSL.
 * Từ một âm tiết thuộc nhóm hư từ/xưng hô bị bỏ qua (người nói gọi người khiếm thính là "em", "anh"... là
 * ngôi thứ hai, ra dấu "em" = em ruột sẽ sai nghĩa); cụm dài hơn chứa chúng ("em rể", "không hiểu") vẫn khớp.
 */
public class SignMatcher {
    private static final int MAX_WORDS = 5;
    static final Set<String> SKIP_SINGLE = new HashSet<>(Arrays.asList(
            "em", "anh", "chị", "bạn", "cháu", "con", "cô", "chú", "bác", "ông", "bà", "mình", "tớ", "cậu", "ạ", "à",
            "ơi", "nhé", "nha", "nhá", "có", "không", "chưa", "được", "là", "thì", "mà", "và", "của", "với", "cho",
            "này", "kia", "đó", "ấy", "những", "các", "một", "rồi", "đã", "đang", "sẽ", "cũng", "rất", "quá", "lắm",
            "vui", "lòng", "làm", "ơn", "hãy", "ở", "tại", "nào"));
    /** Cụm có nghĩa khác hẳn khi tách ra: không khớp phần nào trong cụm. */
    static final Set<String> BLOCK_PHRASES = new HashSet<>(Arrays.asList(
            "vui lòng", "ký tên", "kí tên", "đừng lo", "làm ơn", "xin mời", "có phải", "phải không", "được không",
            "đúng không", "có không"));
    private final Map<String, SignEntry> byKeyword = new HashMap<>();

    public SignMatcher(List<SignEntry> entries) {
        for (SignEntry e : entries) {
            put(e.phrase, e);
            if (e.keywords != null) for (String k : e.keywords.split(",")) put(k, e);
        }
    }

    private void put(String keyword, SignEntry e) {
        String k = String.join(" ", tokens(keyword));
        if (!k.isEmpty() && !byKeyword.containsKey(k)) byKeyword.put(k, e);
    }

    public List<SignEntry> match(String sentence) {
        List<String> t = tokens(sentence);
        List<SignEntry> out = new ArrayList<>();
        int i = 0;
        while (i < t.size()) {
            if (i + 1 < t.size() && BLOCK_PHRASES.contains(t.get(i) + " " + t.get(i + 1))) {
                i += 2;
                continue;
            }
            int matched = 0;
            for (int len = Math.min(MAX_WORDS, t.size() - i); len >= 1 && matched == 0; len--) {
                if (len == 1 && SKIP_SINGLE.contains(t.get(i))) break;
                SignEntry e = byKeyword.get(String.join(" ", t.subList(i, i + len)));
                if (e != null) {
                    if (out.isEmpty() || out.get(out.size() - 1) != e) out.add(e);
                    matched = len;
                }
            }
            i += Math.max(1, matched);
        }
        return out;
    }

    /** Các từ trong câu đã có ký hiệu (để tô đậm phần "được dịch" trong phụ đề). */
    public static boolean[] coverage(String sentence, List<SignEntry> matched) {
        List<String> t = tokens(sentence);
        boolean[] cov = new boolean[t.size()];
        for (SignEntry e : matched) {
            List<String> k = tokens(e.phrase);
            for (int i = 0; i + k.size() <= t.size(); i++)
                if (t.subList(i, i + k.size()).equals(k)) for (int j = 0; j < k.size(); j++) cov[i + j] = true;
        }
        return cov;
    }

    static List<String> tokens(String s) {
        List<String> list = new ArrayList<>();
        for (String w : s.toLowerCase(new Locale("vi")).split("[^\\p{L}\\p{N}]+")) if (!w.isEmpty()) list.add(w);
        return list;
    }

    /** "Cảm ơn" → "cam on" — để tìm kiếm không cần gõ dấu. */
    public static String fold(String s) {
        String n = Normalizer.normalize(s.toLowerCase(new Locale("vi")), Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}+", "").replace('đ', 'd');
    }
}
