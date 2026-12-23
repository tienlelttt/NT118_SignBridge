package com.signbridge;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Map;

public class NewsTest {
    @Test
    public void updateOnlyForOlderInstalls() {
        Map<String, String> update = Map.of("kind", "update", "title", "Bản mới", "version", "3");
        assertTrue(News.relevant(update, 2));
        assertFalse(News.relevant(update, 3));
        assertFalse(News.relevant(Map.of("kind", "update", "title", "Bản mới"), 2));
    }

    @Test
    public void ignoresUnknownOrEmptyMessages() {
        assertTrue(News.relevant(Map.of("kind", "lecture", "title", "Video mới"), 2));
        assertFalse(News.relevant(Map.of("kind", "lecture"), 2));
        assertFalse(News.relevant(Map.of("kind", "khac", "title", "x"), 2));
    }
}
