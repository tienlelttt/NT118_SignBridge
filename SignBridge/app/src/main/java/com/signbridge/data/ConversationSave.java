package com.signbridge.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.signbridge.data.Models.Message;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Stores the snapshot separately from the editable draft until Firestore confirms it. */
public final class ConversationSave extends Worker {
    private static final String UID = "uid";
    private static final String CID = "cid";

    public ConversationSave(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    public static final class Pending {
        public final String uid, id, title;
        public final boolean failed;
        final String payload;
        final long createdAt, throughId;

        Pending(String uid, String id, String title, long createdAt, long throughId, String payload, boolean failed) {
            this.uid = uid;
            this.id = id;
            this.title = title;
            this.createdAt = createdAt;
            this.throughId = throughId;
            this.payload = payload;
            this.failed = failed;
        }

        public List<Message> messages() throws JSONException {
            List<Message> list = new ArrayList<>();
            JSONArray data = new JSONArray(payload);
            for (int i = 0; i < data.length(); i++) {
                JSONObject row = data.getJSONObject(i);
                Message m = new Message(row.getBoolean("fromDeaf"), row.getString("text"));
                m.time = row.getLong("time");
                list.add(m);
            }
            return list;
        }

        /** Mã câu đầu của bản chụp. Bản chụp từ phiên bản cũ không ghi mã: trả 0 để dọn mọi câu tới throughId như trước. */
        long fromId() throws JSONException {
            return new JSONArray(payload).getJSONObject(0).optLong("id", 0);
        }
    }

    @Nullable
    public static Pending pending(Context context, String uid) {
        return DbHelper.get(context).pendingConversation(uid);
    }

    public static Pending start(Context context, String uid, String title, List<Message> draft) throws JSONException {
        if (draft.isEmpty()) throw new IllegalArgumentException("Chưa có nội dung hội thoại để lưu");
        JSONArray payload = new JSONArray();
        long throughId = 0;
        for (Message m : draft) {
            payload.put(new JSONObject().put("id", m.id).put("fromDeaf", m.fromDeaf).put("text", m.text).put("time", m.time));
            throughId = Math.max(throughId, m.id);
        }
        Pending pending = new Pending(uid, UUID.randomUUID().toString(), title, System.currentTimeMillis(),
                throughId, payload.toString(), false);
        DbHelper.get(context).insertPendingConversation(pending);
        enqueue(context, pending);
        return pending;
    }

    public static void retry(Context context, Pending pending) {
        if (!pending.uid.equals(Account.uid()) || Account.isDeletionPending(context, pending.uid)) return;
        DbHelper.get(context).setPendingFailed(pending, false);
        enqueue(context, pending);
    }

    public static void enqueue(Context context, Pending pending) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ConversationSave.class)
                .setInputData(new androidx.work.Data.Builder().putString(UID, pending.uid).putString(CID, pending.id).build())
                .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .addTag(tag(pending.uid))
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork("conversation:" + pending.id, ExistingWorkPolicy.KEEP, request);
    }

    public static LiveData<List<WorkInfo>> updates(Context context, String uid) {
        return WorkManager.getInstance(context).getWorkInfosByTagLiveData(tag(uid));
    }

    private static String tag(String uid) {
        return "conversation-saves:" + uid;
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        String uid = getInputData().getString(UID);
        if (uid == null || !uid.equals(Account.uid()) || Account.isDeletionPending(context, uid)) return Result.success();
        DbHelper db = DbHelper.get(context);
        Pending pending = db.pendingConversation(uid);
        if (pending == null || !pending.id.equals(getInputData().getString(CID)) || pending.failed) return Result.success();
        try {
            Map<String, Object> data = UserRepository.conversationData(pending.title, pending.createdAt, pending.messages());
            FirebaseFirestore firestore = FirebaseFirestore.getInstance();
            DocumentReference user = firestore.collection("users").document(uid);
            DocumentReference ref = user.collection("conversations").document(pending.id);
            DocumentReference deletion = firestore.collection(Account.DELETION_COLLECTION).document(uid);
            Tasks.await(firestore.runTransaction(transaction -> {
                if (!uid.equals(Account.uid()) || Account.isDeletionPending(context, uid)
                        || transaction.get(deletion).exists()) {
                    throw new FirebaseFirestoreException("Đang xóa tài khoản", FirebaseFirestoreException.Code.PERMISSION_DENIED);
                }
                // The same ID may already exist if the app stopped after Firestore committed.
                // Treat it as confirmed without replacing the summary or creating another document.
                if (!transaction.get(ref).exists()) transaction.set(ref, data);
                return null;
            }), 30, TimeUnit.SECONDS);
            db.completePendingConversation(pending);
            return Result.success();
        } catch (TimeoutException e) {
            return Result.retry();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.retry();
        } catch (ExecutionException e) {
            if (!uid.equals(Account.uid()) || Account.isDeletionPending(context, uid)) return Result.success();
            if (e.getCause() instanceof FirebaseFirestoreException) {
                switch (((FirebaseFirestoreException) e.getCause()).getCode()) {
                    case UNAVAILABLE:
                    case ABORTED:
                    case DEADLINE_EXCEEDED:
                    case RESOURCE_EXHAUSTED:
                        return Result.retry();
                    default:
                        break;
                }
            }
        } catch (JSONException e) {
            // Keep the persisted snapshot available when decoding fails.
        }
        db.setPendingFailed(pending, true);
        return Result.failure();
    }
}
