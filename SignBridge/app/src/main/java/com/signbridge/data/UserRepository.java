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
import com.signbridge.data.Models.Conversation;
import com.signbridge.data.Models.Message;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dữ liệu của người dùng đã đăng nhập trên Firestore (có bộ nhớ đệm offline: ghi khi mất mạng sẽ tự đồng bộ sau).
 * Cấu trúc: users/{uid} (hồ sơ, mục tiêu, bộ đếm) · conversations/{id} · daily/{yyyy-MM-dd} · signs/{mã ký hiệu}.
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
        d.put("createdAt", System.currentTimeMillis());
        d.put("messages", list);
        d.put("summary", null);
        DocumentReference ref = col("conversations").document();
        ref.set(d); // ghi vào bộ đệm ngay, đồng bộ khi có mạng: không chờ máy chủ
        return Tasks.forResult(ref.getId());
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

    // ---------------- Tiến độ học ----------------

    public static class Progress {
        public int goal = Learning.DEFAULT_GOAL, practicePasses, perfectQuizzes, quizBest = -1;
        public final Map<LocalDate, Integer> points = new HashMap<>(), goals = new HashMap<>();
        public final Map<String, SignProgress> signs = new HashMap<>();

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
    }}
