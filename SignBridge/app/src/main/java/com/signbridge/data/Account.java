package com.signbridge.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.exceptions.ClearCredentialException;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Source;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * Tài khoản người dùng (Firebase Auth, email + mật khẩu hoặc Google). Không đăng nhập vẫn dùng được phiên dịch,
 * câu nhanh, nút gọi khẩn cấp; lịch sử hội thoại, tiến độ học và thông tin thẻ khẩn cấp cần đăng nhập.
 */
public final class Account {
    /** Tệp SharedPreferences của thẻ khẩn cấp = tiền tố này + uid (bản trên máy, đồng bộ với Firestore). */
    public static final String CARD_PREFS = "emergency_";
    static final String DELETION_COLLECTION = "accountDeletions";
    private static final String DELETION_PREFS = "account_deletion";
    private static final String[] ACCOUNT_COLLECTIONS = {"conversations", "daily", "signs", "lessons", "emergency"};
    private static final int DELETE_PAGE_SIZE = 400;
    private static volatile boolean deleting;

    private Account() {}

    public static boolean isSignedIn() {
        return user() != null;
    }

    @Nullable
    public static FirebaseUser user() {
        return Cloud.available() ? FirebaseAuth.getInstance().getCurrentUser() : null;
    }

    @Nullable
    public static String uid() {
        FirebaseUser u = user();
        return u != null ? u.getUid() : null;
    }

    public static String displayName() {
        FirebaseUser u = user();
        if (u == null) return "";
        if (u.getDisplayName() != null && !u.getDisplayName().isEmpty()) return u.getDisplayName();
        String e = u.getEmail();
        return e != null && e.contains("@") ? e.substring(0, e.indexOf('@')) : "Bạn";
    }

    public static Task<AuthResult> signIn(String email, String password) {
        return FirebaseAuth.getInstance().signInWithEmailAndPassword(email.trim(), password);
    }

    public static Task<AuthResult> signInWithGoogle(String idToken) {
        return FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(idToken, null));
    }

    public static Task<Void> signUp(String name, String email, String password) {
        return FirebaseAuth.getInstance().createUserWithEmailAndPassword(email.trim(), password)
                .onSuccessTask(r -> {
                    FirebaseUser u = r.getUser();
                    if (u == null) throw new IllegalStateException("Không tạo được tài khoản");
                    u.sendEmailVerification(); // không chặn đăng nhập: chỉ dùng để khôi phục mật khẩu
                    return u.updateProfile(new UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build());
                });
    }

    public static Task<Void> resetPassword(String email) {
        return FirebaseAuth.getInstance().sendPasswordResetEmail(email.trim());
    }

    /** Đăng xuất và xóa bộ nhớ đệm Firestore của tài khoản khỏi máy (máy dùng chung không lộ lịch sử). */
    public static void signOut() {
        if (!Cloud.available() || deleting) return;
        finishSignOut();
    }

    private static Task<Void> finishSignOut() {
        FirebaseAuth.getInstance().signOut();
        Task<Void> cache = Cloud.clearLocalCache();
        if (!Cloud.isEmulator()) {
            Context context = FirebaseApp.getInstance().getApplicationContext();
            CredentialManager.create(context).clearCredentialStateAsync(
                    new ClearCredentialStateRequest(), null, ContextCompat.getMainExecutor(context),
                    new CredentialManagerCallback<Void, ClearCredentialException>() {
                        @Override public void onResult(Void ignored) {}

                        @Override public void onError(ClearCredentialException error) {
                            Log.w("Account", "Không xóa được trạng thái Credential Manager: "
                                    + error.getClass().getSimpleName());
                        }
                    });
        }
        return cache;
    }

    public static boolean isDeletionPending(Context context, String uid) {
        return deletionPrefs(context).getBoolean(uid, false);
    }

    private static SharedPreferences deletionPrefs(Context context) {
        return context.getSharedPreferences(DELETION_PREFS, Context.MODE_PRIVATE);
    }

    /** Reauthenticate on every attempt, then remove the data that still exists. */
    public static synchronized Task<Void> deleteAccount(AuthCredential credential) {
        FirebaseUser account = user();
        if (account == null || deleting) {
            return Tasks.forException(new IllegalStateException("Không thể bắt đầu xóa tài khoản"));
        }
        deleting = true;
        String uid = account.getUid();
        Context context = FirebaseApp.getInstance().getApplicationContext();
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        DocumentReference profile = firestore.collection("users").document(uid);
        return account.reauthenticate(credential)
                .onSuccessTask(v -> {
                    if (!uid.equals(uid())) throw new IllegalStateException("Tài khoản đã thay đổi");
                    if (!deletionPrefs(context).edit().putBoolean(uid, true).commit()) {
                        throw new IllegalStateException("Không thể lưu trạng thái xóa trên máy");
                    }
                    // Retain the gate after Auth deletion so another device with an old token cannot recreate data.
                    return Tasks.withTimeout(firestore.runTransaction(transaction -> {
                        requireAccount(uid);
                        transaction.set(firestore.collection(DELETION_COLLECTION).document(uid),
                                Collections.singletonMap("requested", true));
                        return null;
                    }), 30, TimeUnit.SECONDS);
                })
                .onSuccessTask(v -> {
                    Task<Void> sweep = Tasks.forResult(null);
                    for (String collection : ACCOUNT_COLLECTIONS) {
                        sweep = sweep.onSuccessTask(ignored -> deletePage(firestore, profile, collection, uid));
                    }
                    return sweep;
                })
                .onSuccessTask(v -> Tasks.withTimeout(firestore.runTransaction(transaction -> {
                    requireAccount(uid);
                    transaction.delete(profile);
                    return null;
                }), 30, TimeUnit.SECONDS))
                .onSuccessTask(v -> {
                    requireAccount(uid);
                    return account.delete().continueWithTask(result -> {
                        Exception failure = result.getException();
                        if (result.isSuccessful() || failure instanceof FirebaseAuthInvalidUserException
                                && "ERROR_USER_NOT_FOUND".equals(((FirebaseAuthInvalidUserException) failure).getErrorCode())) {
                            return Tasks.forResult(null);
                        }
                        return Tasks.forException(failure != null ? failure : new java.util.concurrent.CancellationException());
                    });
                })
                .onSuccessTask(v -> {
                    DbHelper.get(context).discardPendingConversation(uid);
                    context.getSharedPreferences(CARD_PREFS + uid, Context.MODE_PRIVATE).edit().clear().commit(); // thông tin y tế: ghi ngay xuống đĩa, app bị tắt cũng không còn sót
                    deletionPrefs(context).edit().remove(uid).apply();
                    // Firebase Auth may already have cleared the deleted user.
                    return finishSignOut();
                })
                .addOnCompleteListener(task -> deleting = false);
    }

    private static Task<Void> deletePage(FirebaseFirestore firestore, DocumentReference profile,
                                         String collection, String uid) {
        requireAccount(uid);
        Task<QuerySnapshot> read = profile.collection(collection).limit(DELETE_PAGE_SIZE).get(Source.SERVER);
        return Tasks.withTimeout(read, 30, TimeUnit.SECONDS).onSuccessTask(page -> {
            if (page.isEmpty()) return Tasks.forResult(null);
            return Tasks.withTimeout(firestore.runTransaction(transaction -> {
                requireAccount(uid);
                page.forEach(document -> transaction.delete(document.getReference()));
                return null;
            }), 30, TimeUnit.SECONDS).onSuccessTask(v -> deletePage(firestore, profile, collection, uid));
        });
    }

    private static void requireAccount(String expectedUid) {
        if (!expectedUid.equals(uid())) throw new IllegalStateException("Tài khoản đã thay đổi");
    }

    // ---------------- Kiểm tra dữ liệu nhập ----------------

    /** @return thông báo lỗi hoặc null nếu hợp lệ */
    @Nullable
    public static String validateEmail(String email) {
        String e = email == null ? "" : email.trim();
        if (e.isEmpty()) return "Nhập email";
        if (e.length() > 254 || !e.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}")) return "Email không hợp lệ";
        return null;
    }

    @Nullable
    public static String validatePassword(String p) {
        if (p == null || p.length() < 8) return "Mật khẩu tối thiểu 8 ký tự";
        if (p.length() > 128) return "Mật khẩu quá dài";
        if (!p.matches(".*[A-Za-z].*") || !p.matches(".*\\d.*")) return "Mật khẩu cần có cả chữ và số";
        return null;
    }

    @Nullable
    public static String validateName(String n) {
        String s = n == null ? "" : n.trim();
        if (s.isEmpty()) return "Nhập tên hiển thị";
        if (s.length() > 40) return "Tên tối đa 40 ký tự";
        return null;
    }

    /** Đổi lỗi Firebase sang tiếng Việt dễ hiểu. */
    public static String errorText(Exception e) {
        String code = e instanceof FirebaseAuthException ? ((FirebaseAuthException) e).getErrorCode() : "";
        switch (code) {
            case "ERROR_INVALID_EMAIL": return "Email không hợp lệ";
            case "ERROR_USER_MISMATCH": return "Hãy xác thực bằng đúng tài khoản cần xóa";
            case "ERROR_WRONG_PASSWORD":
            case "ERROR_INVALID_CREDENTIAL":
            case "ERROR_USER_NOT_FOUND": return "Sai email hoặc mật khẩu";
            case "ERROR_EMAIL_ALREADY_IN_USE": return "Email này đã có tài khoản – hãy đăng nhập";
            case "ERROR_WEAK_PASSWORD": return "Mật khẩu quá yếu";
            case "ERROR_TOO_MANY_REQUESTS": return "Thử quá nhiều lần, hãy đợi ít phút";
            case "ERROR_USER_DISABLED": return "Tài khoản đã bị khóa";
            case "ERROR_REQUIRES_RECENT_LOGIN": return "Hãy đăng nhập lại rồi thử lại";
            default:
                return e instanceof com.google.firebase.FirebaseNetworkException || e instanceof java.util.concurrent.TimeoutException
                        ? "Kiểm tra kết nối mạng rồi thử lại" : "Có lỗi xảy ra, thử lại sau";
        }
    }
}
