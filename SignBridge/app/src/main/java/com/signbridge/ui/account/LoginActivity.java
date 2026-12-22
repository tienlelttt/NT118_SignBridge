package com.signbridge.ui.account;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException;
import androidx.credentials.exceptions.GetCredentialUnsupportedException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.gms.tasks.Task;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.CircularProgressIndicatorSpec;
import com.google.android.material.progressindicator.IndeterminateDrawable;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.signbridge.R;
import com.signbridge.data.Account;
import com.signbridge.data.Cloud;
import com.signbridge.databinding.ActivityLoginBinding;
import com.signbridge.ui.Dialogs;
import com.signbridge.ui.PrivacyActivity;

/** Đăng nhập bằng email/mật khẩu hoặc Google, tạo tài khoản và đặt lại mật khẩu. */
public class LoginActivity extends AppCompatActivity {
    /** Thao tác đang chờ đăng nhập (vd. lưu hội thoại), chạy ngay khi đăng nhập thành công. */
    @Nullable
    static Runnable pendingAction;
    private ActivityLoginBinding b;
    private boolean signUp;
    /** Nút đang chạy (null = rảnh), kèm nhãn và biểu tượng gốc để trả lại. */
    @Nullable
    private MaterialButton busyButton;
    private CharSequence idleLabel;
    private Drawable idleIcon;
    @Nullable
    private CancellationSignal googleRequest;
    @Nullable
    private String deleteUid;
    private DeletionState deletionState;

    public static class DeletionState extends ViewModel {
        Task<Void> operation;
    }

    public static Intent intent(Context c) {
        return new Intent(c, LoginActivity.class);
    }

    public static Intent confirmDeletion(Context context, String uid) {
        return intent(context).putExtra("delete_uid", uid);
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
        b.btnGoogle.setOnClickListener(v -> confirmGoogleSignIn());
        b.tvPrivacy.setOnClickListener(v -> startActivity(new Intent(this, PrivacyActivity.class)));
        Dialogs.clearErrorOnType(b.tilName);
        Dialogs.clearErrorOnType(b.tilEmail);
        Dialogs.clearErrorOnType(b.tilPassword);
        b.cbTerms.setOnCheckedChangeListener((v, checked) -> showTermsError(false));
        setMode(false);
        deleteUid = getIntent().getStringExtra("delete_uid");
        if (deleteUid != null) setupDeletion();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Đăng nhập xong khi màn hình vừa bị tạo lại (xoay máy, đổi chế độ tối): không để người dùng kẹt ở form.
        if (deleteUid == null && Account.isSignedIn()) {
            finishSignIn();
            return;
        }
        if (deletionState != null && deletionState.operation != null) watchDeletion(deletionState.operation);
    }

    private void setupDeletion() {
        deletionState = new ViewModelProvider(this).get(DeletionState.class);
        FirebaseUser u = Account.user();
        if (u == null || !deleteUid.equals(u.getUid())) {
            if (deletionState.operation == null) finish();
            return;
        }
        boolean password = u.getProviderData().stream()
                .anyMatch(info -> EmailAuthProvider.PROVIDER_ID.equals(info.getProviderId()));
        boolean google = u.getProviderData().stream()
                .anyMatch(info -> GoogleAuthProvider.PROVIDER_ID.equals(info.getProviderId()));
        b.toolbar.setTitle("Xác thực để xóa tài khoản");
        b.modeGroup.setVisibility(View.GONE);
        b.btnForgot.setVisibility(View.GONE);
        b.etEmail.setText(u.getEmail());
        b.tilEmail.setEnabled(false);
        b.etPassword.setSaveEnabled(false);
        b.tilPassword.setVisibility(password ? View.VISIBLE : View.GONE);
        b.btnSubmit.setVisibility(password ? View.VISIBLE : View.GONE);
        b.btnSubmit.setText("Xác thực và xóa");
        b.btnGoogle.setVisibility(google ? View.VISIBLE : View.GONE);
        b.btnGoogle.setText("Xác thực bằng Google");
        b.btnGoogle.setOnClickListener(v -> {
            String clientId = googleClientId();
            if (clientId != null) requestGoogleCredential(clientId, false);
        });
    }

    private void deleteWith(AuthCredential credential) {
        if (!deleteUid.equals(Account.uid())) {
            finish();
            return;
        }
        deletionState.operation = Account.deleteAccount(credential);
        watchDeletion(deletionState.operation);
    }

    private void watchDeletion(Task<Void> operation) {
        busy(b.btnSubmit.getVisibility() == View.VISIBLE ? b.btnSubmit : b.btnGoogle, "Đang xóa tài khoản…");
        operation.addOnCompleteListener(this, result -> {
            if (deletionState.operation != operation) return;
            deletionState.operation = null;
            idle();
            if (result.isSuccessful()) {
                Toast.makeText(this, "Đã xóa tài khoản", Toast.LENGTH_LONG).show();
                setResult(RESULT_OK);
                finish();
                return;
            }
            boolean started = Account.isDeletionPending(this, deleteUid);
            String status = started ? "Xóa chưa hoàn tất. Xác thực để tiếp tục. "
                    : "Chưa xác thực được tài khoản. ";
            String error = Account.errorText(result.getException());
            showMessage(status + error);
        });
    }

    @Override
    protected void onDestroy() {
        if (googleRequest != null) googleRequest.cancel();
        super.onDestroy();
        if (isFinishing() && !Account.isSignedIn()) pendingAction = null;
    }

    private void setMode(boolean up) {
        signUp = up;
        b.tilName.setVisibility(up ? View.VISIBLE : View.GONE);
        b.cardTerms.setVisibility(up ? View.VISIBLE : View.GONE);
        showTermsError(false);
        b.btnForgot.setVisibility(up ? View.GONE : View.VISIBLE);
        b.btnGoogle.setVisibility(up ? View.GONE : View.VISIBLE);
        b.btnSubmit.setText(up ? "Tạo tài khoản" : "Đăng nhập");
        b.tilName.setError(null);
        b.tilEmail.setError(null);
        b.tilPassword.setError(null);
        b.tilPassword.setHelperText(up ? "Tối thiểu 8 ký tự, có cả chữ và số" : null);
        b.tvMessage.setVisibility(View.GONE);
    }

    private String text(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString();
    }

    private void submit() {
        if (busyButton != null) return;
        String name = text(b.etName), email = text(b.etEmail), pass = text(b.etPassword);
        if (deleteUid != null) {
            if (pass.isEmpty()) b.tilPassword.setError("Nhập mật khẩu để xác thực");
            else deleteWith(EmailAuthProvider.getCredential(email, pass));
            return;
        }
        String eName = signUp ? Account.validateName(name) : null;
        String eEmail = Account.validateEmail(email);
        String ePass = signUp ? Account.validatePassword(pass) : (pass.isEmpty() ? "Nhập mật khẩu" : null);
        b.tilName.setError(eName);
        b.tilEmail.setError(eEmail);
        b.tilPassword.setError(ePass);
        if (eName != null || eEmail != null || ePass != null) {
            (eName != null ? b.etName : eEmail != null ? b.etEmail : b.etPassword).requestFocus();
            return;
        }
        if (signUp && !b.cbTerms.isChecked()) {
            showTermsError(true);
            return;
        }
        busy(b.btnSubmit, signUp ? "Đang tạo tài khoản…" : "Đang đăng nhập…");
        Task<?> t = signUp ? Account.signUp(name, email, pass) : Account.signIn(email, pass);
        t.addOnCompleteListener(this, r -> {
            idle();
            if (!r.isSuccessful()) {
                showMessage(Account.errorText(r.getException()));
                return;
            }
            finishSignIn();
        });
    }

    @Nullable
    @SuppressLint("DiscouragedApi") // Google Services only creates this resource for an OAuth web client.
    private String googleClientId() {
        int clientId = getResources().getIdentifier("default_web_client_id", "string", getPackageName());
        if (!Cloud.available() || Cloud.isEmulator() || clientId == 0 || getString(clientId).trim().isEmpty()) {
            showMessage(getString(R.string.google_sign_in_unavailable));
            return null;
        }
        return getString(clientId);
    }

    private void confirmGoogleSignIn() {
        String clientId = googleClientId();
        if (clientId == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.sign_in_with_google)
                .setMessage(R.string.google_sign_in_consent)
                .setNegativeButton(R.string.google_sign_in_cancel, null)
                .setNeutralButton(R.string.google_sign_in_privacy,
                        (d, w) -> startActivity(new Intent(this, PrivacyActivity.class)))
                .setPositiveButton(R.string.google_sign_in_continue, (d, w) -> requestGoogleCredential(clientId, false))
                .show();
    }

    /**
     * @param addAccount false: chỉ chọn trong các tài khoản đã có trên máy, bảng chọn hiện ngay trên app.
     *                   true: cho phép Google mở màn thêm tài khoản, toàn màn hình và không có nút quay lại,
     *                   nên chỉ dùng sau khi {@link #offerAddAccount} đã báo trước.
     */
    private void requestGoogleCredential(String clientId, boolean addAccount) {
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(addAccount ? new GetSignInWithGoogleOption.Builder(clientId).build()
                        : new GetGoogleIdOption.Builder().setServerClientId(clientId)
                                .setFilterByAuthorizedAccounts(false).build())
                .build();
        busy(b.btnGoogle, "Đang mở Google…");
        googleRequest = new CancellationSignal();
        CredentialManager.create(this).getCredentialAsync(this, request, googleRequest, ContextCompat.getMainExecutor(this),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        if (isFinishing() || isDestroyed()) return;
                        googleRequest = null;
                        authenticateGoogle(response.getCredential());
                    }

                    @Override
                    public void onError(GetCredentialException error) {
                        if (isFinishing() || isDestroyed()) return;
                        googleRequest = null;
                        if (error instanceof GetCredentialCancellationException) {
                            idle();
                            if (addAccount) showMessage(getString(R.string.google_sign_in_not_added));
                        } else if (error instanceof NoCredentialException && !addAccount) {
                            idle();
                            offerAddAccount(clientId);
                        } else if (error instanceof NoCredentialException) {
                            googleSignInFailed(R.string.google_sign_in_no_credential);
                        } else if (error instanceof GetCredentialProviderConfigurationException
                                || error instanceof GetCredentialUnsupportedException) {
                            googleSignInFailed(R.string.google_sign_in_provider_error);
                        } else {
                            googleSignInFailed(R.string.google_sign_in_error);
                        }
                    }
                });
    }

    /** Máy chưa có tài khoản Google: báo trước màn của Google và cách quay về, kèm lối dùng email. */
    private void offerAddAccount(String clientId) {
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.google_no_account_title)
                .setMessage(R.string.google_no_account_message)
                .setPositiveButton(R.string.google_no_account_add, (d, w) -> requestGoogleCredential(clientId, true));
        if (deleteUid != null) dialog.setNegativeButton(R.string.google_sign_in_cancel, null);
        else dialog.setNegativeButton(R.string.google_no_account_email, (d, w) -> b.etEmail.requestFocus());
        dialog.show();
    }

    private void authenticateGoogle(Credential credential) {
        if (!(credential instanceof CustomCredential)
                || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
            googleSignInFailed(R.string.google_sign_in_error);
            return;
        }
        String idToken;
        try {
            idToken = parseGoogleIdToken(credential);
        } catch (GoogleIdTokenParsingException | IllegalArgumentException e) {
            googleSignInFailed(R.string.google_sign_in_error);
            return;
        }
        if (deleteUid != null) {
            deleteWith(GoogleAuthProvider.getCredential(idToken, null));
            return;
        }
        Account.signInWithGoogle(idToken).addOnCompleteListener(r -> {
            if (isFinishing() || isDestroyed()) return;
            if (r.isSuccessful()) {
                idle();
                finishSignIn();
            } else if (r.getException() instanceof FirebaseAuthUserCollisionException) {
                googleSignInFailed(R.string.google_sign_in_existing_account);
            } else if (r.getException() instanceof FirebaseNetworkException) {
                googleSignInFailed(R.string.google_sign_in_network_error);
            } else {
                googleSignInFailed(R.string.google_sign_in_error);
            }
        });
    }

    private String parseGoogleIdToken(Credential credential) throws GoogleIdTokenParsingException {
        return GoogleIdTokenCredential.createFrom(credential.getData()).getIdToken();
    }

    private void googleSignInFailed(int message) {
        idle();
        showMessage(getString(message));
    }

    private void finishSignIn() {
        Toast.makeText(this, "Xin chào " + Account.displayName() + "!", Toast.LENGTH_SHORT).show();
        Runnable next = pendingAction;
        pendingAction = null;
        setResult(RESULT_OK);
        finish();
        if (next != null) next.run();
    }

    private void forgot() {
        String email = text(b.etEmail);
        String err = Account.validateEmail(email);
        if (err != null) {
            b.tilEmail.setError(err);
            return;
        }
        busy(b.btnForgot, "Đang gửi…");
        Account.resetPassword(email).addOnCompleteListener(this, r -> {
            idle();
            Exception error = r.getException();
            // Mất mạng, thử quá nhiều lần…: email chưa được gửi. Riêng "không có tài khoản" thì không tiết lộ.
            if (error != null && !(error instanceof FirebaseAuthInvalidUserException)) {
                showMessage(Account.errorText(error));
                return;
            }
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Kiểm tra hộp thư")
                    .setMessage("Nếu " + email.trim() + " đã đăng ký, bạn sẽ nhận được email đặt lại mật khẩu.")
                    .setPositiveButton("Đã hiểu", null)
                    .show();
        });
    }

    /** Đang chờ máy chủ/Google: vòng xoay nằm ngay trong nút vừa bấm, phần còn lại của form tạm khóa. */
    private void busy(MaterialButton active, String label) {
        if (busyButton != null) idle();
        busyButton = active;
        idleLabel = active.getText();
        idleIcon = active.getIcon();
        CircularProgressIndicatorSpec spinner = new CircularProgressIndicatorSpec(this, null);
        float dp = getResources().getDisplayMetrics().density;
        spinner.indicatorSize = Math.round(16 * dp);
        spinner.trackThickness = Math.round(2 * dp);
        spinner.indicatorColors = new int[]{active.getCurrentTextColor()};
        active.setText(label);
        active.setIcon(IndeterminateDrawable.createCircularDrawable(this, spinner));
        active.setClickable(false);
        b.tvMessage.setVisibility(View.GONE);
        setFormEnabled(false);
        ViewCompat.setStateDescription(active, label);
    }

    private void idle() {
        if (busyButton == null) return;
        busyButton.setText(idleLabel);
        busyButton.setIcon(idleIcon);
        busyButton.setClickable(true);
        ViewCompat.setStateDescription(busyButton, null);
        busyButton = null;
        setFormEnabled(true);
    }

    private void setFormEnabled(boolean on) {
        for (View v : new View[]{b.btnSubmit, b.btnGoogle, b.btnForgot, b.btnModeSignIn, b.btnModeSignUp,
                b.tilName, b.tilPassword, b.cbTerms})
            v.setEnabled(on || v == busyButton);
        b.btnGoogle.setAlpha(b.btnGoogle.isEnabled() ? 1f : 0.4f); // màu chữ và logo cố định theo Google, không tự nhạt đi
        b.tilEmail.setEnabled(on && deleteUid == null); // xác thực để xóa: email cố định
    }

    private void showTermsError(boolean on) {
        b.cbTerms.setErrorShown(on);
        b.tvTermsError.setVisibility(on ? View.VISIBLE : View.GONE);
        b.cardTerms.setStrokeColor(on ? MaterialColors.getColor(b.cardTerms, androidx.appcompat.R.attr.colorError)
                : ContextCompat.getColor(this, R.color.glass_stroke));
        if (on) b.cardTerms.post(() -> b.cardTerms.requestRectangleOnScreen(
                new Rect(0, 0, b.cardTerms.getWidth(), b.cardTerms.getHeight())));
    }

    /** Báo lỗi ngay trong form thay vì Toast: Toast tự tắt và Android 12+ cắt còn 2 dòng. */
    private void showMessage(String text) {
        b.tvMessage.setText(text);
        b.tvMessage.setVisibility(View.VISIBLE);
        b.tvMessage.post(() -> b.tvMessage.requestRectangleOnScreen(
                new Rect(0, 0, b.tvMessage.getWidth(), b.tvMessage.getHeight())));
    }
}
