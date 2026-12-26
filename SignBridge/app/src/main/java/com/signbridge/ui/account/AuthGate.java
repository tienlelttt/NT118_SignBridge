package com.signbridge.ui.account;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.signbridge.data.Account;
import com.signbridge.data.Cloud;

/**
 * Chặn các thao tác cần tài khoản (lưu lịch sử, lưu tiến độ học): đã đăng nhập thì chạy ngay, chưa thì giải thích
 * lý do và mở màn đăng nhập; đăng nhập xong tự chạy tiếp thao tác đang dở.
 */
public final class AuthGate {
    private AuthGate() {}

    public static void require(Fragment f, String reason, Runnable action) {
        if (Account.isSignedIn()) {
            action.run();
            return;
        }
        show(f.requireActivity(), reason, action);
    }

    public static void require(FragmentActivity a, String reason, Runnable action) {
        if (Account.isSignedIn()) {
            action.run();
            return;
        }
        show(a, reason, action);
    }

    private static void show(FragmentActivity a, String reason, Runnable action) {
        if (!Cloud.available()) {
            new MaterialAlertDialogBuilder(a)
                    .setTitle("Chưa thể đăng nhập")
                    .setMessage("Bản này chưa kết nối máy chủ tài khoản. Phiên dịch, câu nhanh và nút gọi khẩn cấp vẫn "
                            + "dùng được khi không đăng nhập.")
                    .setPositiveButton("Đã hiểu", null)
                    .show();
            return;
        }
        new MaterialAlertDialogBuilder(a)
                .setTitle("Cần đăng nhập")
                .setMessage(reason)
                .setNegativeButton("Để sau", null)
                .setPositiveButton("Đăng nhập", (d, w) -> {
                    LoginActivity.pendingAction = action;
                    a.startActivity(LoginActivity.intent(a));
                })
                .show();
    }
}
