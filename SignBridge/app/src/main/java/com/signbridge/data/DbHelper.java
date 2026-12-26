package com.signbridge.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.signbridge.data.Models.Message;
import com.signbridge.data.ConversationSave.Pending;
import com.signbridge.data.Models.QuickCard;

import org.json.JSONException;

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
 * Phiên bản: 1 = bản đồ án đầu. 2 = từ vựng VSL. 3 = mẫu đóng góp. 4 = bản lưu hội thoại chờ đồng bộ. Mỗi lần đổi cấu trúc: tăng DB_VERSION,
 * thêm một khối "if (oldV < n)" trong onUpgrade, KHÔNG sửa khối cũ.
 */
public class DbHelper extends SQLiteOpenHelper {
    private static final String TAG = "DbHelper";
    private static final String DB_NAME = "signbridge.db";
    private static final int DB_VERSION = 4;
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
        createV4(db);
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
        if (oldV < 4) createV4(db);
    }

    private static void createV4(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE pending_conversations (uid TEXT PRIMARY KEY NOT NULL, cid TEXT NOT NULL,"
                + " title TEXT NOT NULL, created_at INTEGER NOT NULL, through_id INTEGER NOT NULL,"
                + " messages TEXT NOT NULL, failed INTEGER NOT NULL DEFAULT 0)");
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
        String version = labels.length() + ":" + labels.hashCode() + ":t" + Topics.VERSION;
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

    /** Ký hiệu camera nhận được (đã kiểm định) lên trước, rồi theo bảng chữ cái. */
    public List<SignEntry> getAllSigns() {
        List<SignEntry> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT " + SIGN_COLS + " FROM signs ORDER BY verified DESC, phrase COLLATE NOCASE",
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
    }

    // ---------------- Câu nhanh ----------------

    public List<QuickCard> getCards() {
        List<QuickCard> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, text, category, emoji, is_default FROM quick_cards ORDER BY id", null)) {
            while (c.moveToNext()) {
                QuickCard q = new QuickCard();
                q.id = c.getLong(0);
                q.text = c.getString(1);
                q.category = c.getString(2);
                q.emoji = c.getString(3);
                q.isDefault = c.getInt(4) == 1;
                list.add(q);
            }
        }
        return list;
    }

    public long addCard(String text, String category, String emoji) {
        ContentValues v = new ContentValues();
        v.put("text", text);
        v.put("category", category);
        v.put("emoji", emoji);
        return getWritableDatabase().insert("quick_cards", null, v);
    }

    public void updateCard(long id, String text, String category, String emoji) {
        ContentValues v = new ContentValues();
        v.put("text", text);
        v.put("category", category);
        v.put("emoji", emoji);
        getWritableDatabase().update("quick_cards", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteCard(long id) {
        getWritableDatabase().delete("quick_cards", "id=?", new String[]{String.valueOf(id)});
    }

    /** Hoàn tác xóa: giữ nguyên id nên thẻ về đúng chỗ cũ. */
    public void undoDeleteCard(QuickCard q) {
        ContentValues v = new ContentValues();
        v.put("id", q.id);
        v.put("text", q.text);
        v.put("category", q.category);
        v.put("emoji", q.emoji);
        v.put("is_default", q.isDefault ? 1 : 0);
        getWritableDatabase().insert("quick_cards", null, v);
    }

    /** Thêm lại các thẻ mặc định đã bị xóa (không đụng thẻ người dùng tự tạo). */
    public int restoreDefaultCards() {
        return SeedData.restoreMissingCards(getWritableDatabase());
    }

    // ---------------- Nháp hội thoại đang diễn ra (chống mất khi app bị tắt) ----------------

    public void addDraft(Message m) {
        ContentValues v = new ContentValues();
        v.put("from_deaf", m.fromDeaf ? 1 : 0);
        v.put("text", m.text);
        v.put("time", m.time);
        m.id = getWritableDatabase().insert("draft_messages", null, v);
    }

    public List<Message> getDraft() {
        List<Message> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id, from_deaf, text, time FROM draft_messages ORDER BY id",
                null)) {
            while (c.moveToNext()) {
                Message m = new Message();
                m.id = c.getLong(0);
                m.fromDeaf = c.getInt(1) == 1;
                m.text = c.getString(2);
                m.time = c.getLong(3);
                list.add(m);
            }
        }
        return list;
    }

    public void clearDraft() {
        getWritableDatabase().delete("draft_messages", null, null);
    }

    Pending pendingConversation(String uid) {
        try (Cursor c = getReadableDatabase().query("pending_conversations",
                new String[]{"cid", "title", "created_at", "through_id", "messages", "failed"}, "uid=?",
                new String[]{uid}, null, null, null)) {
            return c.moveToFirst() ? new Pending(uid, c.getString(0), c.getString(1), c.getLong(2), c.getLong(3),
                    c.getString(4), c.getInt(5) == 1) : null;
        }
    }

    void insertPendingConversation(Pending pending) {
        ContentValues v = new ContentValues();
        v.put("uid", pending.uid);
        v.put("cid", pending.id);
        v.put("title", pending.title);
        v.put("created_at", pending.createdAt);
        v.put("through_id", pending.throughId);
        v.put("messages", pending.payload);
        getWritableDatabase().insertOrThrow("pending_conversations", null, v);
    }

    void setPendingFailed(Pending pending, boolean failed) {
        ContentValues v = new ContentValues();
        v.put("failed", failed ? 1 : 0);
        getWritableDatabase().update("pending_conversations", v, "uid=? AND cid=?",
                new String[]{pending.uid, pending.id});
    }

    /** Chỉ dọn các câu nằm trong bản đã lưu: nháp lần trước chưa lưu và câu nói thêm sau đó đều còn. */
    void completePendingConversation(Pending pending) throws JSONException {
        long from = pending.fromId();
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (db.delete("pending_conversations", "uid=? AND cid=?", new String[]{pending.uid, pending.id}) == 1) {
                db.delete("draft_messages", "id BETWEEN ? AND ?",
                        new String[]{Long.toString(from), Long.toString(pending.throughId)});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    void discardPendingConversation(String uid) {
        getWritableDatabase().delete("pending_conversations", "uid=?", new String[]{uid});
    }

    // ---------------- Ký hiệu tự dạy (few-shot, lưu trên máy, không cần đăng nhập) ----------------

    public void addCustomSample(String phrase, float[] embedding) {
        ByteBuffer bb = ByteBuffer.allocate(embedding.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (float f : embedding) bb.putFloat(f);
        ContentValues v = new ContentValues();
        v.put("phrase", phrase);
        v.put("embedding", bb.array());
        v.put("created_at", System.currentTimeMillis());
        getWritableDatabase().insert("custom_signs", null, v);
    }

    /** @return cụm từ → các embedding mẫu */
    public Map<String, List<float[]>> getCustomSamples() {
        Map<String, List<float[]>> out = new LinkedHashMap<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT phrase, embedding FROM custom_signs ORDER BY phrase, id",
                null)) {
            while (c.moveToNext()) {
                ByteBuffer bb = ByteBuffer.wrap(c.getBlob(1)).order(ByteOrder.LITTLE_ENDIAN);
                float[] e = new float[bb.remaining() / 4];
                for (int i = 0; i < e.length; i++) e[i] = bb.getFloat();
                List<float[]> l = out.get(c.getString(0));
                if (l == null) out.put(c.getString(0), l = new ArrayList<>());
                l.add(e);
            }
        }
        return out;
    }

    /** Dạy lại một từ (không phân biệt hoa thường) thì thay hẳn mẫu cũ, không trộn hai lần dạy thành một nguyên mẫu. */
    public void replaceCustomSign(String phrase, List<float[]> samples) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (String old : getCustomSamples().keySet()) if (old.equalsIgnoreCase(phrase)) deleteCustomSign(old);
            for (float[] s : samples) addCustomSample(phrase, s);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void deleteCustomSign(String phrase) {
        getWritableDatabase().delete("custom_signs", "phrase=?", new String[]{phrase});
    }

    // ---------------- Tần suất dùng từ (thanh gợi ý) ----------------

    public void recordWordUse(String code) {
        // Không dùng UPSERT: SQLite trên Android 7-10 chưa hỗ trợ "ON CONFLICT DO UPDATE"
        SQLiteDatabase db = getWritableDatabase();
        long now = System.currentTimeMillis();
        db.execSQL("UPDATE word_usage SET count = count + 1, last_used = ? WHERE code = ?", new Object[]{now, code});
        db.execSQL("INSERT OR IGNORE INTO word_usage(code, count, last_used) VALUES(?, 1, ?)", new Object[]{code, now});
    }

    public List<String> topWords(int limit) {
        List<String> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT code FROM word_usage ORDER BY count DESC, last_used DESC LIMIT " + limit, null)) {
            while (c.moveToNext()) out.add(c.getString(0));
        }
        return out;
    }

    // ---------------- Dữ liệu đóng góp (chỉ khi người dùng bật, xem Contribution) ----------------

    public void addContribution(String label, String source, List<float[][]> segment) {
        int points = segment.get(0).length;
        ByteBuffer bb = ByteBuffer.allocate(segment.size() * points * 3 * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (float[][] row : segment) for (float[] p : row) for (int k = 0; k < 3; k++) bb.putFloat(p[k]);
        ContentValues v = new ContentValues();
        v.put("label", label);
        v.put("source", source);
        v.put("frames", segment.size());
        v.put("data", bb.array());
        v.put("created_at", System.currentTimeMillis());
        getWritableDatabase().insert("contrib_samples", null, v);
    }

    public int countContributions() {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM contrib_samples", null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    /** Duyệt từng mẫu: nhãn, nguồn, thời điểm, chuỗi khung (frames × điểm × 3). */
    public void forEachContribution(Contribution.SampleVisitor visitor) throws java.io.IOException {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT label, source, created_at, frames, data FROM contrib_samples ORDER BY id", null)) {
            while (c.moveToNext()) {
                int frames = c.getInt(3);
                ByteBuffer bb = ByteBuffer.wrap(c.getBlob(4)).order(ByteOrder.LITTLE_ENDIAN);
                int points = bb.remaining() / 4 / 3 / Math.max(1, frames);
                float[][][] seq = new float[frames][points][3];
                for (float[][] row : seq) for (float[] p : row) for (int k = 0; k < 3; k++) p[k] = bb.getFloat();
                visitor.visit(c.getString(0), c.getString(1), c.getLong(2), seq);
            }
        }
    }

    public void clearContributions() {
        getWritableDatabase().delete("contrib_samples", null, null);
    }
}
