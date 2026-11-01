package com.signbridge.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

/** Thẻ câu nhanh mặc định. Từ điển ký hiệu được nạp từ vsl_labels.txt của mô hình (xem DbHelper.syncDictionary). */
final class SeedData {
    private SeedData() {}

    // text | category | emoji
    static final String[][] CARDS = {
            {"Tôi là người khiếm thính. Xin hãy nói chậm hoặc viết ra giấy.", Topics.EMERGENCY, "🧏"},
            {"Hãy gọi cấp cứu 115 giúp tôi!", Topics.EMERGENCY, "🚑"},
            {"Tôi cần giúp đỡ ngay!", Topics.EMERGENCY, "🆘"},
            {"Có cháy! Hãy gọi 114!", Topics.EMERGENCY, "🔥"},
            {"Hãy gọi công an 113 giúp tôi.", Topics.EMERGENCY, "🚓"},
            {"Tôi bị đau ở đây.", Topics.MEDICAL, "🤕"},
            {"Tôi bị dị ứng thuốc.", Topics.MEDICAL, "💊"},
            {"Tôi cần gặp bác sĩ.", Topics.MEDICAL, "🩺"},
            {"Tôi bị sốt và mệt.", Topics.MEDICAL, "🤒"},
            {"Xin hãy viết lời dặn ra giấy cho tôi.", Topics.MEDICAL, "📝"},
            {"Cảm ơn bạn rất nhiều!", Topics.DAILY, "🙏"},
            {"Xin lỗi, tôi không nghe được.", Topics.DAILY, "👂"},
            {"Nhà vệ sinh ở đâu?", Topics.DAILY, "🚻"},
            {"Làm ơn chờ tôi một chút.", Topics.DAILY, "⏳"},
            {"Cái này bao nhiêu tiền?", Topics.SHOPPING, "💵"},
            {"Tôi muốn thanh toán.", Topics.SHOPPING, "💳"},
            {"Cho tôi xem cái này.", Topics.SHOPPING, "🛍️"},
            {"Thầy/cô có thể nói chậm lại không ạ?", Topics.SCHOOL, "🗣️"},
            {"Em chưa hiểu, thầy/cô giải thích lại giúp em.", Topics.SCHOOL, "❓"},
            {"Em xin phép ra ngoài một chút.", Topics.SCHOOL, "🚪"},
    };

    static void insertCards(SQLiteDatabase db) {
        for (String[] c : CARDS) insertCard(db, c);
    }

    private static void insertCard(SQLiteDatabase db, String[] c) {
        ContentValues v = new ContentValues();
        v.put("text", c[0]);
        v.put("category", c[1]);
        v.put("emoji", c[2]);
        v.put("is_default", 1);
        db.insert("quick_cards", null, v);
    }

    static void markDefaultCards(SQLiteDatabase db) {
        for (String[] c : CARDS) db.execSQL("UPDATE quick_cards SET is_default = 1 WHERE text = ?", new Object[]{c[0]});
    }

    static int restoreMissingCards(SQLiteDatabase db) {
        int n = 0;
        for (String[] c : CARDS) {
            try (Cursor cur = db.rawQuery("SELECT 1 FROM quick_cards WHERE text = ?", new String[]{c[0]})) {
                if (cur.moveToFirst()) continue;
            }
            insertCard(db, c);
            n++;
        }
        return n;
    }
}
