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

    // ---------------- Từ điển VSL (đồng bộ theo phiên bản file nhãn của mô hình) ----------------

    /**
     * Mỗi bản cập nhật app có thể kèm mô hình/nhãn mới. So "dấu vân tay" của vsl_labels.txt với lần nạp trước:
     * khác thì upsert theo mã (giữ yêu thích), xóa mã không còn trong mô hình. Nhờ vậy máy đã cài vẫn nhận từ mới.
     */
    private void syncDictionary(SQLiteDatabase db) {
        String labels;
        try {
            labels = readAsset("vsl_labels.txt");
        } catch (IOException e) {
            Log.e(TAG, "Không đọc được vsl_labels.txt", e);
            return;
        }
        String version = labels.length() + ":" + labels.hashCode();
        if (version.equals(meta(db, "dict_version"))) return;
        Map<String, Boolean> codes = new LinkedHashMap<>();
        for (String line : labels.split("\n")) {
            String[] p = line.trim().split("\t");
            if (p.length == 0 || p[0].trim().isEmpty()) continue;
            codes.put(p[0].trim(), p.length > 1 && p[1].trim().equals("1"));
        }
        db.beginTransaction();
        try {
            Set<String> existing = new HashSet<>();
            try (Cursor c = db.rawQuery("SELECT code FROM signs", null)) {
                while (c.moveToNext()) existing.add(c.getString(0));
            }
            for (Map.Entry<String, Boolean> e : codes.entrySet()) {
                ContentValues v = new ContentValues();
                v.put("phrase", phraseOf(e.getKey()));
                v.put("topic", Topics.of(e.getKey()));
                v.put("keywords", e.getKey());
                v.put("verified", e.getValue() ? 1 : 0);
                if (existing.remove(e.getKey())) db.update("signs", v, "code=?", new String[]{e.getKey()});
                else {
                    v.put("code", e.getKey());
                    db.insert("signs", null, v);
                }
            }
            for (String gone : existing) db.delete("signs", "code=?", new String[]{gone});
            ContentValues m = new ContentValues();
            m.put("key", "dict_version");
            m.put("value", version);
            db.insertWithOnConflict("meta", null, m, SQLiteDatabase.CONFLICT_REPLACE);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** "bác sĩ" → "Bác sĩ" */
    static String phraseOf(String code) {
        return code.isEmpty() ? code : code.substring(0, 1).toUpperCase(new java.util.Locale("vi")) + code.substring(1);
    }

    private String readAsset(String name) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(app.getAssets().open(name),
                StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) sb.append(line).append('\n');
        }
        return sb.toString();
    }

    private static String meta(SQLiteDatabase db, String key) {
        try (Cursor c = db.rawQuery("SELECT value FROM meta WHERE key=?", new String[]{key})) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    private static final String SIGN_COLS = "id, code, phrase, topic, keywords, verified, favorite";

    public List<SignEntry> getAllSigns() {
        List<SignEntry> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT " + SIGN_COLS + " FROM signs ORDER BY phrase COLLATE NOCASE",
                null)) {
            while (c.moveToNext()) list.add(readSign(c));
        }
        return list;
    }

    public SignEntry getSign(long id) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT " + SIGN_COLS + " FROM signs WHERE id=?",
                new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? readSign(c) : null;
        }
    }

    public SignEntry getSignByCode(String code) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT " + SIGN_COLS + " FROM signs WHERE code=?",
                new String[]{code})) {
            return c.moveToFirst() ? readSign(c) : null;
        }
    }

    private static SignEntry readSign(Cursor c) {
        SignEntry e = new SignEntry();
        e.id = c.getLong(0);
        e.code = c.getString(1);
        e.phrase = c.getString(2);
        e.topic = c.getString(3);
        e.keywords = c.getString(4);
        e.verified = c.getInt(5) == 1;
        e.favorite = c.getInt(6) == 1;
        return e;
    }

    public void setFavorite(long id, boolean fav) {
        ContentValues v = new ContentValues();
        v.put("favorite", fav ? 1 : 0);
        getWritableDatabase().update("signs", v, "id=?", new String[]{String.valueOf(id)});
    }}
