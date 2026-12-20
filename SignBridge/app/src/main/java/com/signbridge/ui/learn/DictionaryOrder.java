package com.signbridge.ui.learn;

import com.signbridge.data.SignEntry;
import com.signbridge.data.Topics;

import java.text.Collator;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Thứ tự hiển thị từ điển: theo chủ đề (thứ tự chip Topics.DICTIONARY), trong chủ đề theo bảng chữ cái tiếng Việt
 * (a ă â b … đ … ơ … ư, không phân biệt hoa thường); số đứng trước chữ và so theo giá trị ("2" trước "12").
 */
final class DictionaryOrder {
    private static final List<String> TOPICS = Arrays.asList(Topics.DICTIONARY);

    private DictionaryOrder() {}

    static Comparator<SignEntry> comparator() {
        Collator vi = Collator.getInstance(new Locale("vi", "VN"));
        vi.setStrength(Collator.SECONDARY); // bỏ qua hoa/thường, vẫn phân biệt dấu
        return (a, b) -> {
            int t = Integer.compare(topicIndex(a.topic), topicIndex(b.topic));
            if (t != 0) return t;
            Long na = number(a.phrase), nb = number(b.phrase);
            if (na != null || nb != null) {
                if (na == null) return 1;
                if (nb == null) return -1;
                return Long.compare(na, nb);
            }
            return vi.compare(a.phrase, b.phrase);
        };
    }

    private static int topicIndex(String topic) {
        int i = TOPICS.indexOf(topic);
        return i >= 0 ? i : TOPICS.size();
    }

    /** "10 000" → 10000; không phải số → null. */
    private static Long number(String phrase) {
        String d = phrase.replace(" ", "");
        return !d.isEmpty() && d.length() < 18 && d.chars().allMatch(Character::isDigit) ? Long.valueOf(d) : null;
    }
}
