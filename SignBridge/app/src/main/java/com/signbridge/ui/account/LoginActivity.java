package com.signbridge.ui.account;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.signbridge.R;
import com.signbridge.data.Account;
import com.signbridge.databinding.ActivityLoginBinding;
import com.signbridge.ui.PrivacyActivity;

/** Đăng nhập / tạo tài khoản bằng email + mật khẩu, quên mật khẩu. Kiểm tra dữ liệu nhập trước khi gửi. */
public class LoginActivity extends AppCompatActivity {
    /** Thao tác đang chờ đăng nhập (vd. lưu hội thoại), chạy ngay khi đăng nhập thành công. */
    @Nullable
    static Runnable pendingAction;
    private ActivityLoginBinding b;
    private boolean signUp;

    public static Intent intent(Context c) {
        return new Intent(c, LoginActivity.class);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        b.toolbar.setNavigationOnClickListener(v -> finish());
        b.modeGroup.addOnButtonCheckedListener((g, id, checked) -> {
            if (checked) setMode(id == R.id.btnModeSignUp);
        });
        b.btnSubmit.setOnClickListener(v -> submit());
        b.etPassword.setOnEditorActionListener((v, a, e) -> {
            submit();
            return true;
        });
        b.btnForgot.setOnClickListener(v -> forgot());
        b.tvPrivacy.setOnClickListener(v -> startActivity(new Intent(this, PrivacyActivity.class)));
        setMode(false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isFinishing() && !Account.isSignedIn()) pendingAction = null;
    }

    private void setMode(boolean up) {
        signUp = up;
        b.tilName.setVisibility(up ? View.VISIBLE : View.GONE);
        b.cbTerms.setVisibility(up ? View.VISIBLE : View.GONE);
        b.tvPrivacy.setVisibility(up ? View.VISIBLE : View.GONE);
        b.btnForgot.setVisibility(up ? View.GONE : View.VISIBLE);
        b.btnSubmit.setText(up ? "Tạo tài khoản" : "Đăng nhập");
        b.tilName.setError(null);
        b.tilEmail.setError(null);
        b.tilPassword.setError(null);
    }

    private String text(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString();
    }

    private void submit() {
        String name = text(b.etName), email = text(b.etEmail), pass = text(b.etPassword);
        String eName = signUp ? Account.validateName(name) : null;
        String eEmail = Account.validateEmail(email);
        String ePass = signUp ? Account.validatePassword(pass) : (pass.isEmpty() ? "Nhập mật khẩu" : null);
        b.tilName.setError(eName);
        b.tilEmail.setError(eEmail);
        b.tilPassword.setError(ePass);
        if (eName != null || eEmail != null || ePass != null) return;
        if (signUp && !b.cbTerms.isChecked()) {
            Toast.makeText(this, "Hãy đọc và đồng ý Chính sách quyền riêng tư", Toast.LENGTH_LONG).show();
            return;
        }
        busy(true);
        Task<?> t = signUp ? Account.signUp(name, email, pass) : Account.signIn(email, pass);
        t.addOnCompleteListener(this, r -> {
            busy(false);
            if (!r.isSuccessful()) {
                b.tilPassword.setError(Account.errorText(r.getException()));
                return;
            }
            Toast.makeText(this, "Xin chào " + Account.displayName() + "!", Toast.LENGTH_SHORT).show();
            Runnable next = pendingAction;
            pendingAction = null;
            setResult(RESULT_OK);
            finish();
            if (next != null) next.run();
        });
    }

    private void forgot() {
        String email = text(b.etEmail);
        String err = Account.validateEmail(email);
        if (err != null) {
            b.tilEmail.setError(err);
            return;
        }
        busy(true);
        Account.resetPassword(email).addOnCompleteListener(this, r -> {
            busy(false);
            // Không tiết lộ email có tài khoản hay không
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Kiểm tra hộp thư")
                    .setMessage("Nếu " + email.trim() + " đã đăng ký, bạn sẽ nhận được email đặt lại mật khẩu.")
                    .setPositiveButton("Đã hiểu", null)
                    .show();
        });
    }

    private void busy(boolean on) {
        b.progress.setVisibility(on ? View.VISIBLE : View.GONE);
        b.btnSubmit.setEnabled(!on);
        b.btnForgot.setEnabled(!on);
    }
}
