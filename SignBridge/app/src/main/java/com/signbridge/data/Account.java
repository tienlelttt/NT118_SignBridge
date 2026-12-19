package com.signbridge.data;

import android.content.Context;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.exceptions.ClearCredentialException;

import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.List;

/**
 * Tài khoản người dùng (Firebase Auth, email + mật khẩu hoặc Google). Không đăng nhập vẫn dùng được phiên dịch,
 * câu nhanh, thẻ khẩn cấp; chỉ lưu lịch sử hội thoại và tiến độ học khi đã đăng nhập.
 */
public final class Account {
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
        if (!Cloud.available()) return;
        FirebaseAuth.getInstance().signOut();
        Cloud.clearLocalCache();
        if (!Cloud.isEmulator()) { // quên tài khoản Google đã chọn để lần sau hiện lại bảng chọn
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
    }

    /**
     * Xóa toàn bộ dữ liệu trên máy chủ rồi xóa tài khoản (yêu cầu của Google Play với app có tạo tài khoản).
     * Chạy hoàn toàn phía app nên dùng được trên gói Firebase miễn phí (không cần Cloud Functions); rules cho
     * phép chủ sở hữu xóa. Đọc thẳng máy chủ (không bộ đệm) để không sót tài liệu.
     */
    public static Task<Void> deleteAccount() {
        FirebaseUser u = user();
        if (u == null) return Tasks.forException(new IllegalStateException("Chưa đăng nhập"));
        DocumentReference ref = FirebaseFirestore.getInstance().collection("users").document(u.getUid());
        List<Task<QuerySnapshot>> reads = new ArrayList<>();
        for (String sub : new String[]{"conversations", "daily", "signs"}) reads.add(ref.collection(sub).get(Source.SERVER));
        return Tasks.whenAllSuccess(reads).onSuccessTask(snaps -> {
            List<DocumentReference> docs = new ArrayList<>();
            for (Object o : snaps) for (DocumentSnapshot d : ((QuerySnapshot) o).getDocuments()) docs.add(d.getReference());
            docs.add(ref);
            List<Task<Void>> commits = new ArrayList<>();
            for (int i = 0; i < docs.size(); i += 450) { // giới hạn 500 thao tác mỗi batch
                WriteBatch b = FirebaseFirestore.getInstance().batch();
                for (DocumentReference d : docs.subList(i, Math.min(docs.size(), i + 450))) b.delete(d);
                commits.add(b.commit());
            }
            return Tasks.whenAll(commits);
        }).onSuccessTask(v -> u.delete()).addOnSuccessListener(v -> signOut());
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
            case "ERROR_WRONG_PASSWORD":
            case "ERROR_INVALID_CREDENTIAL":
            case "ERROR_USER_NOT_FOUND": return "Sai email hoặc mật khẩu";
            case "ERROR_EMAIL_ALREADY_IN_USE": return "Email này đã có tài khoản – hãy đăng nhập";
            case "ERROR_WEAK_PASSWORD": return "Mật khẩu quá yếu";
            case "ERROR_TOO_MANY_REQUESTS": return "Thử quá nhiều lần, hãy đợi ít phút";
            case "ERROR_USER_DISABLED": return "Tài khoản đã bị khóa";
            case "ERROR_REQUIRES_RECENT_LOGIN": return "Hãy đăng nhập lại rồi thử lại";
            default:
                return e instanceof com.google.firebase.FirebaseNetworkException
                        ? "Không có kết nối mạng" : "Có lỗi xảy ra, thử lại sau";
        }
    }
}
