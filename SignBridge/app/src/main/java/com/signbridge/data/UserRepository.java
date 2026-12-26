package com.signbridge.data;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Source;
import com.signbridge.data.Models.Conversation;
import com.signbridge.data.Models.Message;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dữ liệu của người dùng đã đăng nhập trên Firestore (có bộ nhớ đệm offline: ghi khi mất mạng sẽ tự đồng bộ sau).
 * Cấu trúc: users/{uid} (hồ sơ, mục tiêu, bộ đếm) · conversations/{id} · daily/{yyyy-MM-dd} · signs/{mã ký hiệu}
 * · lessons/{mã bài, vd. 1-2 hoặc 1-test} (điểm % cao nhất) · emergency/card (thẻ khẩn cấp).
 * Ràng buộc dữ liệu được kiểm tra lại ở firebase/firestore.rules.
 */
public final class UserRepository {
    public static final int MAX_MESSAGES = 300, MAX_TEXT = 1000, MAX_TITLE = 80;
    private static UserRepository instance;

    public static synchronized UserRepository get() {
        if (instance == null) instance = new UserRepository();
        return instance;
    }

    private UserRepository() {}

    private DocumentReference user() {
        String uid = Account.uid();
        if (uid == null) throw new IllegalStateException("Chưa đăng nhập");
        return FirebaseFirestore.getInstance().collection("users").document(uid);
    }

    private CollectionReference col(String name) {
        return user().collection(name);
    }

    // ---------------- Hội thoại ----------------

    public Task<String> saveConversation(String title, List<Message> messages) {
        DocumentReference ref = col("conversations").document();
        return ref.set(conversationData(title, System.currentTimeMillis(), messages))
                .onSuccessTask(v -> Tasks.forResult(ref.getId()));
    }

    static Map<String, Object> conversationData(String title, long createdAt, List<Message> messages) {
        String t = title.trim().isEmpty() ? "Hội thoại" : title.trim();
        if (t.length() > MAX_TITLE) t = t.substring(0, MAX_TITLE);
        List<Map<String, Object>> list = new ArrayList<>();
        int start = Math.max(0, messages.size() - MAX_MESSAGES);
        for (Message m : messages.subList(start, messages.size())) {
            Map<String, Object> mm = new HashMap<>();
            mm.put("fromDeaf", m.fromDeaf);
            mm.put("text", m.text.length() > MAX_TEXT ? m.text.substring(0, MAX_TEXT) : m.text);
            mm.put("time", m.time);
            list.add(mm);
        }
        Map<String, Object> d = new HashMap<>();
        d.put("title", t);
        d.put("createdAt", createdAt);
        d.put("messages", list);
        d.put("summary", null);
        return d;
    }

    public Task<List<Conversation>> listConversations() {
        return col("conversations").orderBy("createdAt", Query.Direction.DESCENDING).limit(200).get()
                .continueWith(t -> {
                    List<Conversation> out = new ArrayList<>();
                    for (DocumentSnapshot d : t.getResult().getDocuments()) out.add(toConversation(d));
                    return out;
                });
    }

    public Task<Conversation> getConversation(String id) {
        return col("conversations").document(id).get().continueWith(t -> t.getResult().exists()
                ? toConversation(t.getResult()) : null);
    }

    @SuppressWarnings("unchecked")
    private static Conversation toConversation(DocumentSnapshot d) {
        Conversation c = new Conversation();
        c.id = d.getId();
        c.title = d.getString("title");
        c.summary = d.getString("summary");
        Long at = d.getLong("createdAt");
        c.createdAt = at != null ? at : 0;
        List<Map<String, Object>> list = (List<Map<String, Object>>) d.get("messages");
        if (list != null) for (Map<String, Object> mm : list) {
            Message m = new Message();
            m.fromDeaf = Boolean.TRUE.equals(mm.get("fromDeaf"));
            m.text = String.valueOf(mm.get("text"));
            m.time = mm.get("time") instanceof Number ? ((Number) mm.get("time")).longValue() : 0;
            c.messages.add(m);
        }
        c.messageCount = c.messages.size();
        c.preview = c.messages.isEmpty() ? "" : c.messages.get(0).text;
        return c;
    }

    public void updateSummary(String id, String summary) {
        col("conversations").document(id).update("summary", summary.length() > 2000 ? summary.substring(0, 2000) : summary);
    }

    public Task<Void> deleteConversation(String id) {
        return col("conversations").document(id).delete();
    }

    // ---------------- Thẻ khẩn cấp ----------------

    /** Ghi cả thẻ; xong khi máy chủ đã xác nhận. */
    public Task<Void> saveCard(Map<String, Object> fields) {
        return col("emergency").document("card").set(fields);
    }

    /** Thẻ trên máy chủ (không lấy bản đệm), null nếu tài khoản chưa đồng bộ thẻ lần nào. */
    public Task<Map<String, Object>> loadCard() {
        return col("emergency").document("card").get(Source.SERVER).continueWith(t -> t.getResult().getData());
    }

    // ---------------- Tiến độ học ----------------

    public static class Progress {
        public int goal = Learning.DEFAULT_GOAL, practicePasses, perfectQuizzes, quizBest = -1;
        public final Map<LocalDate, Integer> points = new HashMap<>(), goals = new HashMap<>();
        public final Map<String, SignProgress> signs = new HashMap<>();
        /** Điểm % cao nhất của từng bài / bài kiểm tra cấp trong lộ trình (Course). */
        public final Map<String, Integer> lessons = new HashMap<>();

        public Learning.Streak streak(LocalDate today) {
            return Learning.streak(points, goals, goal, today);
        }

        public int todayPoints(LocalDate today) {
            Integer p = points.get(today);
            return p != null ? p : 0;
        }

        public int mastered() {
            int n = 0;
            for (SignProgress s : signs.values()) if (Learning.mastered(s.card())) n++;
            return n;
        }

        public List<String> due(LocalDate today) {
            List<String> out = new ArrayList<>();
            for (Map.Entry<String, SignProgress> e : signs.entrySet())
                if (Learning.isDue(e.getValue().card(), today)) out.add(e.getKey());
            return out;
        }
    }

    public static class SignProgress {
        public int box = 1, best = -1, seen;
        public String due;

        public Learning.Card card() {
            Learning.Card c = new Learning.Card();
            c.box = box;
            c.due = due != null ? LocalDate.parse(due) : null;
            return c;
        }
    }

    /** Đọc toàn bộ tiến độ (vài trăm tài liệu nhỏ, đọc từ bộ đệm khi offline). */
    public Task<Progress> loadProgress() {
        Task<DocumentSnapshot> profile = user().get();
        Task<com.google.firebase.firestore.QuerySnapshot> daily = col("daily")
                .whereGreaterThanOrEqualTo("day", LocalDate.now().minusDays(400).toString()).get();
        Task<com.google.firebase.firestore.QuerySnapshot> signs = col("signs").get();
        Task<com.google.firebase.firestore.QuerySnapshot> lessons = col("lessons").get();
        return Tasks.whenAllComplete(profile, daily, signs, lessons).continueWith(x -> {
            Progress p = new Progress();
            if (profile.isSuccessful() && profile.getResult().exists()) {
                DocumentSnapshot d = profile.getResult();
                p.goal = intOf(d.getLong("goal"), Learning.DEFAULT_GOAL);
                p.practicePasses = intOf(d.getLong("practicePasses"), 0);
                p.perfectQuizzes = intOf(d.getLong("perfectQuizzes"), 0);
                p.quizBest = intOf(d.getLong("quizBest"), -1);
            }
            if (daily.isSuccessful()) for (DocumentSnapshot d : daily.getResult()) {
                LocalDate day = LocalDate.parse(d.getId());
                p.points.put(day, intOf(d.getLong("points"), 0));
                if (d.getLong("goal") != null) p.goals.put(day, intOf(d.getLong("goal"), p.goal));
            }
            if (signs.isSuccessful()) for (DocumentSnapshot d : signs.getResult()) {
                SignProgress s = new SignProgress();
                s.box = intOf(d.getLong("box"), 1);
                s.best = intOf(d.getLong("best"), -1);
                s.seen = intOf(d.getLong("seen"), 0);
                s.due = d.getString("due");
                p.signs.put(d.getId(), s);
            }
            if (lessons.isSuccessful()) for (DocumentSnapshot d : lessons.getResult())
                p.lessons.put(d.getId(), intOf(d.getLong("best"), 0));
            if (!profile.isSuccessful() && !daily.isSuccessful()) throw profile.getException();
            return p;
        });
    }

    private static int intOf(Long v, int def) {
        return v != null ? v.intValue() : def;
    }

    /** Cộng điểm hôm nay (ghi offline được: không dùng transaction). */
    public void addPoints(int points, int goal) {
        Map<String, Object> d = new HashMap<>();
        String day = LocalDate.now().toString();
        d.put("day", day);
        d.put("points", FieldValue.increment(points));
        d.put("goal", goal);
        col("daily").document(day).set(d, SetOptions.merge());
    }

    public void setGoal(int goal) {
        Map<String, Object> d = new HashMap<>();
        d.put("goal", goal);
        user().set(d, SetOptions.merge());
        Map<String, Object> today = new HashMap<>();
        String day = LocalDate.now().toString();
        today.put("day", day);
        today.put("goal", goal);
        col("daily").document(day).set(today, SetOptions.merge());
    }

    /** Ghi kết quả một lần ôn (quiz/luyện tập) theo Leitner. */
    public void recordReview(String code, SignProgress current, boolean correct, int practiceScore) {
        Learning.Card next = Learning.review(current != null ? current.card() : new Learning.Card(), correct,
                LocalDate.now());
        Map<String, Object> d = new HashMap<>();
        d.put("box", next.box);
        d.put("due", next.due.toString());
        d.put("seen", FieldValue.increment(1));
        if (practiceScore >= 0 && (current == null || practiceScore > current.best)) d.put("best", practiceScore);
        col("signs").document(docId(code)).set(d, SetOptions.merge());
    }

    /** Lần đầu xem một ký hiệu: thêm vào bộ ôn tập (hộp 1, ôn ngày mai). */
    public void markSeen(String code) {
        Map<String, Object> d = new HashMap<>();
        d.put("box", 1);
        d.put("due", LocalDate.now().plusDays(1).toString());
        d.put("seen", 1);
        col("signs").document(docId(code)).set(d);
    }

    /** Lưu điểm % cao nhất của một bài (gọi khi điểm mới cao hơn). */
    public void setLessonBest(String lessonId, int percent) {
        Map<String, Object> d = new HashMap<>();
        d.put("best", Math.max(0, Math.min(100, percent)));
        col("lessons").document(lessonId).set(d);
    }

    public void incrementCounter(String field) {
        Map<String, Object> d = new HashMap<>();
        d.put(field, FieldValue.increment(1));
        user().set(d, SetOptions.merge());
    }

    public void setQuizBest(int score) {
        Map<String, Object> d = new HashMap<>();
        d.put("quizBest", score);
        user().set(d, SetOptions.merge());
    }

    /** Mã tài liệu Firestore không được chứa '/': nhãn ký hiệu được thay khoảng trắng và ký tự lạ. */
    public static String docId(String code) {
        return code.trim().replaceAll("[/\\s.#$\\[\\]]+", "_");
    }
}
