package com.signbridge.data;

import java.util.ArrayList;
import java.util.List;

/** Các đối tượng dữ liệu nhỏ. */
public final class Models {
    private Models() {}

    public static class QuickCard {
        public long id;
        public String text, category, emoji;
        public boolean isDefault;
    }

    public static class Conversation {
        /** Mã tài liệu Firestore. */
        public String id;
        public String title, summary, preview;
        public long createdAt;
        public int messageCount;
        public final List<Message> messages = new ArrayList<>();
    }

    public static class Message {
        public long id;
        /** true = người khiếm thính (ký hiệu/gõ chữ → chữ + giọng), false = người nghe (giọng nói/gõ chữ → chữ + ký hiệu). */
        public boolean fromDeaf;
        public String text;
        public long time;

        public Message() {}

        public Message(boolean fromDeaf, String text) {
            this.fromDeaf = fromDeaf;
            this.text = text;
            this.time = System.currentTimeMillis();
        }
    }
}
