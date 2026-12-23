package com.signbridge.data;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LectureTest {
    private static Lecture of(String title, String url) {
        return Lecture.of(title, null, null, url, null);
    }

    @Test
    public void onlyHttpsLecturesWithTitle() {
        assertNotNull(of("Chào hỏi", "https://youtu.be/abc"));
        assertNull(of("", "https://youtu.be/abc"));
        assertNull(of("Chào hỏi", null));
        assertNull(of("Chào hỏi", "http://example.com/a.mp4"));
        assertNull(of("Chào hỏi", "intent://evil"));
    }

    @Test
    public void mp4PlaysInAppOtherLinksOpenOutside() {
        assertTrue(of("a", "https://example.com/v/Bai1.MP4?t=1").isVideoFile());
        assertFalse(of("a", "https://www.youtube.com/watch?v=x.mp4").isVideoFile());
    }
}
