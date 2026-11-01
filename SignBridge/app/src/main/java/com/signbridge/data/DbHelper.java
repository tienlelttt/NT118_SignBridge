package com.signbridge.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.signbridge.data.Models.Message;
import com.signbridge.data.Models.QuickCard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * SQLite cục bộ (không cần đăng nhập): từ điển VSL, câu nhanh, nháp hội thoại đang diễn ra, ký hiệu tự dạy,
 * tần suất dùng từ (thanh gợi ý). Lịch sử hội thoại và tiến độ học của tài khoản nằm ở {@link UserRepository}.
 *
 * Phiên bản: 1 = bản đồ án đầu (ký hiệu minh họa). 2 = từ vựng VSL thật. 3 = mẫu dữ liệu đóng góp. Mỗi lần đổi cấu trúc: tăng DB_VERSION,
 * thêm một khối "if (oldV < n)" trong onUpgrade, KHÔNG sửa khối cũ.
 */
public class DbHelper extends SQLiteOpenHelper {
    private static final String TAG = "DbHelper";
    private static final String DB_NAME = "signbridge.db";
    private static final int DB_VERSION = 3;
    private static DbHelper instance;
    private final Context app;

    public static synchronized DbHelper get(Context c) {
        if (instance == null) instance = new DbHelper(c.getApplicationContext());
        return instance;
    }

    private DbHelper(Context c) {
        super(c, DB_NAME, null, DB_VERSION);
        app = c;
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE quick_cards (id INTEGER PRIMARY KEY AUTOINCREMENT, text TEXT NOT NULL,"
                + " category TEXT NOT NULL, emoji TEXT, is_default INTEGER NOT NULL DEFAULT 0)");
        SeedData.insertCards(db);
        createV2(db);
        createV3(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        if (oldV < 2) {
            // v1 chỉ có ở bản thử nghiệm nội bộ: ký hiệu minh họa (không phải VSL) và lịch sử chưa gắn tài khoản.
            db.execSQL("DROP TABLE IF EXISTS messages");
            db.execSQL("DROP TABLE IF EXISTS conversations");
            db.execSQL("DROP TABLE IF EXISTS practice_results");
            db.execSQL("DROP TABLE IF EXISTS signs");
            db.execSQL("ALTER TABLE quick_cards ADD COLUMN is_default INTEGER NOT NULL DEFAULT 0");
            SeedData.markDefaultCards(db);
            createV2(db);
        }
        if (oldV < 3) createV3(db);
    }

    /** Mẫu ký hiệu người dùng đồng ý đóng góp: chỉ toạ độ khung xương (float32, NaN = không thấy), không có ảnh. */
    private static void createV3(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE contrib_samples (id INTEGER PRIMARY KEY AUTOINCREMENT, label TEXT NOT NULL,"
                + " source TEXT NOT NULL, frames INTEGER NOT NULL, data BLOB NOT NULL, created_at INTEGER NOT NULL)");
    }

    private static void createV2(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE signs (id INTEGER PRIMARY KEY AUTOINCREMENT, code TEXT NOT NULL UNIQUE,"
                + " phrase TEXT NOT NULL, topic TEXT NOT NULL, keywords TEXT, verified INTEGER NOT NULL DEFAULT 0,"
                + " favorite INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT)");
        db.execSQL("CREATE TABLE draft_messages (id INTEGER PRIMARY KEY AUTOINCREMENT, from_deaf INTEGER NOT NULL,"
                + " text TEXT NOT NULL, time INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE custom_signs (id INTEGER PRIMARY KEY AUTOINCREMENT, phrase TEXT NOT NULL,"
                + " embedding BLOB NOT NULL, created_at INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_custom_phrase ON custom_signs(phrase)");
        db.execSQL("CREATE TABLE word_usage (code TEXT PRIMARY KEY, count INTEGER NOT NULL DEFAULT 0,"
                + " last_used INTEGER NOT NULL DEFAULT 0)");
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        syncDictionary(db);
    }

    private static final String SIGN_COLS = "id, code, phrase, topic, keywords, verified, favorite";}
