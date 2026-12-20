package com.signbridge.ui.learn;

import static org.junit.Assert.assertEquals;

import com.signbridge.data.SignEntry;
import com.signbridge.data.Topics;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DictionaryOrderTest {
    private static SignEntry e(String phrase, String topic) {
        SignEntry s = new SignEntry();
        s.phrase = phrase;
        s.topic = topic;
        return s;
    }

    private static List<String> sorted(SignEntry... in) {
        List<SignEntry> l = new ArrayList<>(Arrays.asList(in));
        l.sort(DictionaryOrder.comparator());
        List<String> out = new ArrayList<>();
        for (SignEntry s : l) out.add(s.phrase);
        return out;
    }

    @Test
    public void groupsByTopicThenVietnameseAlphabet() {
        assertEquals(Arrays.asList("Chào", "Hiểu", "Bố", "Mẹ", "Khác lạ"), sorted(
                e("Mẹ", Topics.FAMILY), e("Khác lạ", Topics.OTHER), e("Hiểu", Topics.COMMUNICATION),
                e("Bố", Topics.FAMILY), e("Chào", Topics.COMMUNICATION)));
        // Ă, Đ theo bảng chữ cái tiếng Việt, không bị đẩy xuống cuối
        assertEquals(Arrays.asList("An", "Ăn", "Dưa", "Đá", "Em"), sorted(
                e("Em", Topics.FOOD), e("Đá", Topics.FOOD), e("Ăn", Topics.FOOD), e("Dưa", Topics.FOOD),
                e("An", Topics.FOOD)));
    }

    @Test
    public void numbersByValueBeforeLetters() {
        assertEquals(Arrays.asList("2", "5", "12", "10 000", "A", "Ê"), sorted(
                e("Ê", Topics.LETTERS), e("12", Topics.LETTERS), e("A", Topics.LETTERS), e("10 000", Topics.LETTERS),
                e("2", Topics.LETTERS), e("5", Topics.LETTERS)));
    }
}
