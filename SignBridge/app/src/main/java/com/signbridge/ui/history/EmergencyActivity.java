package com.signbridge.ui.history;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.preference.PreferenceManager;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.signbridge.R;
import com.signbridge.data.Account;
import com.signbridge.data.UserRepository;
import com.signbridge.databinding.ActivityEmergencyBinding;
import com.signbridge.databinding.ItemEmergencyRowBinding;
import com.signbridge.speech.Speaker;
import com.signbridge.ui.account.AuthGate;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Thẻ thông tin khẩn cấp: xem toàn màn hình (cho nhân viên y tế) hoặc chỉnh sửa. */
public class EmergencyActivity extends AppCompatActivity {
    private static final String EXTRA_EDIT = "edit";
    // key | nhãn | kiểu nhập
    private static final Object[][] FIELDS = {
            {"em_name", "Họ và tên", InputType.TYPE_TEXT_FLAG_CAP_WORDS},
            {"em_birth", "Năm sinh", InputType.TYPE_CLASS_NUMBER},
            {"em_blood", "Nhóm máu", InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS},
            {"em_allergy", "Dị ứng", InputType.TYPE_TEXT_FLAG_CAP_SENTENCES},
            {"em_condition", "Bệnh nền / thuốc đang dùng", InputType.TYPE_TEXT_FLAG_CAP_SENTENCES},
            {"em_contact_name", "Người liên hệ khẩn cấp", InputType.TYPE_TEXT_FLAG_CAP_WORDS},
            {"em_contact_phone", "Số điện thoại người liên hệ", InputType.TYPE_CLASS_PHONE},
            {"em_note", "Ghi chú thêm", InputType.TYPE_TEXT_FLAG_CAP_SENTENCES},
    };
    /** Có khóa này = bản trên máy chưa được máy chủ xác nhận. */
    static final String PENDING = "pending_sync";
    private static final int PHONE = 6; // vị trí của em_contact_phone trong FIELDS

    private ActivityEmergencyBinding b;
    private String shownUid; // tài khoản của dữ liệu đang hiện trên màn
    private Map<String, Object> shown; // dữ liệu đang hiện, để biết ô nào người dùng đã sửa
    private final TextInputEditText[] inputs = new TextInputEditText[FIELDS.length];

    /** Đang sửa từ thẻ thì Quay lại đưa về thẻ, không thoát màn. */
    private final OnBackPressedCallback backToView = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            showView();
        }
    };

    /** Lúc khẩn cấp không chờ lâu hơn mức này; đủ chính xác thì dừng sớm. */
    private static final long LOCATION_WAIT_MS = 8000;
    private static final float GOOD_ACCURACY_M = 50;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private CancellationSignal locating;
    private Location best;
    // Từ chối quyền vẫn nhắn được, chỉ là không kèm vị trí
    private final ActivityResultLauncher<String[]> locationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), granted -> locateThenSms());

    public static Intent intent(Context c, boolean edit) {
        return new Intent(c, EmergencyActivity.class).putExtra(EXTRA_EDIT, edit);
    }

    /** Tóm tắt nhiều dòng "Nhãn: giá trị" của các trường đã điền. */
    public static String summary(Context c) {
        return summary(c, true);
    }

    /** Thẻ lưu riêng cho từng tài khoản; chưa đăng nhập thì không có (null). */
    @Nullable
    private static SharedPreferences card(Context c) {
        String uid = Account.uid();
        if (uid == null) return null;
        SharedPreferences own = c.getSharedPreferences(Account.CARD_PREFS + uid, MODE_PRIVATE);
        moveSharedCard(PreferenceManager.getDefaultSharedPreferences(c), own);
        return own;
    }

    /** Bản cũ lưu chung cả máy: chuyển cho tài khoản đầu tiên mở thẻ rồi xóa bản chung. */
    static void moveSharedCard(SharedPreferences shared, SharedPreferences own) {
        SharedPreferences.Editor to = own.edit(), from = shared.edit();
        for (Object[] f : FIELDS) {
            String key = (String) f[0];
            if (!shared.contains(key)) continue;
            to.putString(key, shared.getString(key, ""));
            from.remove(key);
        }
        to.apply(); // ghi bản mới trước khi xóa bản cũ
        from.apply();
    }

    /**
     * Đồng bộ thẻ với tài khoản: còn bản chờ trên máy thì đẩy lên, không thì tải bản trên máy chủ về.
     * Thẻ điền từ bản app cũ (lúc đó chỉ lưu trên máy) không tự đẩy lên, chỉ lên khi người dùng bấm Lưu.
     */
    public static Task<Void> sync(Context c) {
        SharedPreferences own = card(c);
        if (own == null || Account.isDeletionPending(c, Account.uid())) return Tasks.forCanceled();
        Map<String, Object> local = fields(own);
        if (own.contains(PENDING)) return UserRepository.get().saveCard(local).addOnSuccessListener(v -> {
            if (local.equals(fields(own))) own.edit().remove(PENDING).apply(); // sửa tiếp trong lúc chờ thì vẫn còn chờ
        });
        return UserRepository.get().loadCard().onSuccessTask(remote -> {
            applyRemote(own, local, remote);
            return Tasks.forResult(null);
        });
    }

    /** Chép bản máy chủ về máy, trừ khi thẻ trên máy đã được sửa kể từ lúc bắt đầu tải. */
    static void applyRemote(SharedPreferences own, Map<String, Object> before, @Nullable Map<String, Object> remote) {
        if (remote == null || own.contains(PENDING) || !before.equals(fields(own))) return;
        SharedPreferences.Editor e = own.edit();
        for (Object[] f : FIELDS) {
            Object v = remote.get((String) f[0]);
            e.putString((String) f[0], v instanceof String ? (String) v : "");
        }
        e.apply();
    }

    static Map<String, Object> fields(SharedPreferences p) {
        Map<String, Object> m = new HashMap<>();
        for (Object[] f : FIELDS) m.put((String) f[0], p.getString((String) f[0], "").trim());
        return m;
    }

    private static String summary(Context c, boolean withContact) {
        SharedPreferences p = card(c);
        if (p == null) return "";
        StringBuilder sb = new StringBuilder();
        for (Object[] f : FIELDS) {
            if (!withContact && isContact(f)) continue;
            String v = p.getString((String) f[0], "").trim();
            if (v.isEmpty()) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(f[1]).append(": ").append(v);
        }
        return sb.toString();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityEmergencyBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        b.toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        getOnBackPressedDispatcher().addCallback(this, backToView);
        buildForm();
        // Thẻ trống vẫn mở chế độ xem: lúc khẩn cấp phải thấy ngay nút gọi 115/114/113
        if (getIntent().getBooleanExtra(EXTRA_EDIT, false) && Account.isSignedIn()) showEdit();
        else showView();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Vừa đăng nhập/đăng xuất ở màn khác rồi quay lại: hiện đúng thẻ của tài khoản
        if (!Objects.equals(shownUid, Account.uid())) showView();
        syncCard();
    }

    private void syncCard() {
        showPending();
        sync(this).addOnSuccessListener(this, v -> refresh());
    }

    private void showPending() {
        SharedPreferences p = card(this);
        b.toolbar.setSubtitle(p != null && p.contains(PENDING) ? "Đã lưu trên máy, chờ đồng bộ" : null);
    }

    /** Bản mới từ máy chủ vừa về: đang sửa thì chỉ điền những ô người dùng chưa đụng tới. */
    private void refresh() {
        showPending();
        SharedPreferences p = card(this);
        if (p == null || locating != null) return; // đang lấy vị trí để nhắn tin thì không vẽ lại màn
        Map<String, Object> now = fields(p);
        if (now.equals(shown)) return;
        if (b.editMode.getVisibility() != View.VISIBLE) {
            showView();
            return;
        }
        for (int i = 0; i < FIELDS.length; i++) {
            String key = (String) FIELDS[i][0];
            if (inputs[i].getText() != null && inputs[i].getText().toString().trim().equals(shown.get(key)))
                inputs[i].setText((String) now.get(key));
        }
        shown = now;
    }

    private String value(String key) {
        SharedPreferences p = card(this);
        return p == null ? "" : p.getString(key, "").trim();
    }

    private void buildForm() {
        int gap = (int) (10 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < FIELDS.length; i++) {
            TextInputLayout til = new TextInputLayout(this, null,
                    com.google.android.material.R.attr.textInputStyle);
            til.setHint((String) FIELDS[i][1]);
            TextInputEditText et = new TextInputEditText(til.getContext());
            int flags = (int) FIELDS[i][2];
            boolean numeric = flags == InputType.TYPE_CLASS_NUMBER || flags == InputType.TYPE_CLASS_PHONE;
            et.setInputType(numeric ? flags : InputType.TYPE_CLASS_TEXT | flags);
            til.addView(et);
            if (i == PHONE) til.setHelperText("Số này nhận tin nhắn khẩn cấp và vị trí của bạn");
            com.signbridge.ui.Dialogs.clearErrorOnType(til);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            b.form.addView(til, i + 1, lp); // con đầu tiên là lời giải thích
            inputs[i] = et;
        }
        b.btnSave.setOnClickListener(v -> {
            if (!validate()) return;
            SharedPreferences p = card(this);
            if (p == null) { // phiên đăng nhập hết giữa chừng: giữ nguyên chữ đang nhập
                Toast.makeText(this, "Hãy đăng nhập để lưu thẻ", Toast.LENGTH_LONG).show();
                return;
            }
            SharedPreferences.Editor e = p.edit();
            for (int i = 0; i < FIELDS.length; i++)
                e.putString((String) FIELDS[i][0], inputs[i].getText() == null ? "" : inputs[i].getText().toString().trim());
            e.putBoolean(PENDING, true).apply();
            Toast.makeText(this, "Đã lưu thẻ khẩn cấp", Toast.LENGTH_SHORT).show();
            showView();
            syncCard();
        });
    }

    /** Kiểm tra dữ liệu nhập: thông tin này được đọc cho nhân viên y tế nên phải đúng định dạng. */
    private boolean validate() {
        boolean ok = true;
        for (int i = 0; i < FIELDS.length; i++) {
            String v = inputs[i].getText() == null ? "" : inputs[i].getText().toString().trim();
            String err = validateField((String) FIELDS[i][0], v);
            ((TextInputLayout) b.form.getChildAt(i + 1)).setError(err);
            if (ok && err != null) inputs[i].requestFocus(); // cuộn tới ô sai đầu tiên
            ok &= err == null;
        }
        return ok;
    }

    /** @return thông báo lỗi hoặc null (trường trống luôn hợp lệ: người dùng có quyền không khai báo) */
    static String validateField(String key, String v) {
        if (v.isEmpty()) return null;
        if (v.length() > 200) return "Tối đa 200 ký tự";
        switch (key) {
            case "em_birth":
                int y;
                try {
                    y = Integer.parseInt(v);
                } catch (NumberFormatException e) {
                    return "Nhập năm sinh, ví dụ 1990";
                }
                return y < 1900 || y > java.time.Year.now().getValue() ? "Năm sinh không hợp lệ" : null;
            case "em_blood":
                return v.toUpperCase(java.util.Locale.ROOT).replace(" ", "").matches("(A|B|AB|O)[+-]?")
                        ? null : "Nhóm máu: A, B, AB hoặc O (có thể thêm + / -)";
            case "em_contact_phone":
                return v.replaceAll("[\\s.-]", "").matches("(\\+84|0)\\d{9,10}")
                        ? null : "Số điện thoại Việt Nam, ví dụ 0912345678";
            default:
                return null;
        }
    }

    private void dial(String number) {
        openApp(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)), "Máy này không có ứng dụng gọi điện");
    }

    /** Máy tính bảng không có SIM thường thiếu app gọi/nhắn tin: báo cho người dùng thay vì văng app. */
    private void openApp(Intent intent, String missing) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, missing, Toast.LENGTH_LONG).show();
        }
    }

    private void showEdit() {
        stopLocating(); // đang sửa thì đừng tự nhảy sang tin nhắn
        remember();
        for (int i = 0; i < FIELDS.length; i++) inputs[i].setText(value((String) FIELDS[i][0]));
        b.toolbar.setTitle("Sửa thẻ khẩn cấp");
        b.viewMode.setVisibility(View.GONE);
        b.editMode.setVisibility(View.VISIBLE);
    }

    private void remember() {
        shownUid = Account.uid();
        SharedPreferences p = card(this);
        shown = p == null ? null : fields(p);
    }

    private void editFromView() {
        showEdit();
        backToView.setEnabled(true);
    }

    private void showView() {
        backToView.setEnabled(false);
        remember();
        boolean signedIn = shownUid != null;
        String info = summary(this);
        b.toolbar.setTitle("Thẻ khẩn cấp");
        b.editMode.setVisibility(View.GONE);
        b.viewMode.setVisibility(View.VISIBLE);
        b.viewMode.post(() -> b.viewMode.scrollTo(0, 0));
        b.infoRows.removeAllViews();
        for (Object[] f : FIELDS) if (!isContact(f)) addRow((String) f[1], value((String) f[0]));
        String phone = value("em_contact_phone");
        String name = value("em_contact_name");
        boolean noPhone = phone.isEmpty();
        addRow("Người thân", name.isEmpty() || noPhone ? name + phone : name + "\n" + phone);
        b.tvInfo.setVisibility(info.isEmpty() ? View.VISIBLE : View.GONE);
        b.tvInfo.setText(signedIn ? R.string.emergency_empty : R.string.emergency_signed_out);
        b.btnEdit.setText(!signedIn ? "Đăng nhập" : info.isEmpty() ? "Điền" : "Sửa");
        b.btnEdit.setOnClickListener(v -> AuthGate.require(this,
                "Đăng nhập để lưu thông tin thẻ khẩn cấp cho tài khoản của bạn.", this::editFromView));
        b.btnSpeakInfo.setOnClickListener(v -> Speaker.get(this).speak(
                "Tôi là người khiếm thính. " + info.replace('\n', '.')));
        b.btn115.setOnClickListener(v -> dial("115"));
        b.btn114.setOnClickListener(v -> dial("114"));
        b.btn113.setOnClickListener(v -> dial("113"));
        b.contactActions.setVisibility(noPhone ? View.GONE : View.VISIBLE);
        b.tvSmsHint.setVisibility(info.isEmpty() ? View.GONE : View.VISIBLE);
        b.tvSmsHint.setText(noPhone ? R.string.emergency_sms_hint_no_phone : R.string.emergency_sms_hint);
        b.btnCall.setOnClickListener(v -> dial(phone));
        b.btnSms.setEnabled(true);
        b.btnSms.setText(R.string.emergency_sms);
        // Mở app nhắn tin với nội dung soạn sẵn: người dùng tự bấm gửi (không cần quyền SMS)
        b.btnSms.setOnClickListener(v -> {
            if (hasLocationPermission()) locateThenSms();
            else locationPermission.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        });
    }

    private void addRow(String label, String value) {
        if (value.isEmpty()) return;
        ItemEmergencyRowBinding row = ItemEmergencyRowBinding.inflate(getLayoutInflater(), b.infoRows, true);
        row.tvLabel.setText(label);
        row.tvValue.setText(value);
    }

    private static boolean isContact(Object[] field) {
        return ((String) field[0]).startsWith("em_contact_");
    }

    private boolean hasLocationPermission() { // người dùng có thể chỉ cho vị trí gần đúng
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    /** Lấy vị trí tốt nhất trong LOCATION_WAIT_MS rồi mở tin nhắn; không có vị trí thì vẫn mở. */
    @SuppressLint("MissingPermission") // đã kiểm tra bằng hasLocationPermission
    private void locateThenSms() {
        if (locating != null) return;
        LocationManager lm = getSystemService(LocationManager.class);
        List<String> providers = hasLocationPermission() ? lm.getProviders(true) : List.of();
        best = null;
        locating = new CancellationSignal();
        b.btnSms.setEnabled(false);
        b.btnSms.setText("Đang định vị…");
        int[] waiting = {0};
        for (String p : providers) {
            if (p.equals(LocationManager.PASSIVE_PROVIDER)) continue;
            try {
                keepBetter(lm.getLastKnownLocation(p));
                LocationManagerCompat.getCurrentLocation(lm, p, locating, ContextCompat.getMainExecutor(this), l -> {
                    if (locating == null) return;
                    keepBetter(l);
                    if (--waiting[0] == 0 || goodEnough(l)) openSms();
                });
                waiting[0]++;
            } catch (SecurityException ignored) { // Android cũ: GPS cần quyền chính xác, vẫn còn nguồn khác
            }
        }
        if (waiting[0] == 0 || goodEnough(best)) openSms();
        else handler.postDelayed(this::openSms, LOCATION_WAIT_MS);
    }

    private static boolean goodEnough(@Nullable Location l) {
        return l != null && ageMinutes(l) == 0 && l.getAccuracy() <= GOOD_ACCURACY_M;
    }

    private void keepBetter(@Nullable Location l) {
        if (l == null) return;
        // Vị trí mới luôn hơn vị trí cũ; cùng mới thì lấy cái chính xác hơn
        if (best == null || ageMinutes(l) < ageMinutes(best)
                || (ageMinutes(l) == ageMinutes(best) && l.getAccuracy() < best.getAccuracy())) best = l;
    }

    private static long ageMinutes(Location l) {
        return (SystemClock.elapsedRealtimeNanos() - l.getElapsedRealtimeNanos()) / 60_000_000_000L;
    }

    /** Dòng vị trí trong tin nhắn; vị trí cũ phải ghi rõ để người thân không đến nhầm chỗ. */
    static String locationLine(double lat, double lon, float accuracyM, long ageMinutes) {
        return String.format(Locale.ROOT, "Vị trí của tôi%s: https://maps.google.com/?q=%.5f,%.5f (sai số khoảng %d m)\n",
                ageMinutes >= 2 ? " " + ageMinutes + " phút trước" : "", lat, lon, Math.max(1, Math.round(accuracyM)));
    }

    private void stopLocating() {
        handler.removeCallbacksAndMessages(null);
        CancellationSignal c = locating;
        locating = null;
        if (c != null) c.cancel();
    }

    private void openSms() {
        if (locating == null) return;
        stopLocating();
        b.btnSms.setEnabled(true);
        b.btnSms.setText(R.string.emergency_sms);
        String where = best == null ? "" : locationLine(best.getLatitude(), best.getLongitude(), best.getAccuracy(), ageMinutes(best));
        if (best == null) Toast.makeText(this, "Không lấy được vị trí, hãy ghi thêm chỗ bạn đang ở", Toast.LENGTH_LONG).show();
        openApp(new Intent(Intent.ACTION_SENDTO,
                Uri.parse("smsto:" + value("em_contact_phone")))
                .putExtra("sms_body", "KHẨN CẤP: Tôi cần giúp đỡ. Tôi là người khiếm thính, không nghe được điện thoại. "
                        + "Hãy nhắn tin lại hoặc đến chỗ tôi.\n" + where + summary(this, false)), "Máy này không có ứng dụng nhắn tin");
    }

    @Override
    protected void onDestroy() {
        stopLocating();
        super.onDestroy();
    }
}
