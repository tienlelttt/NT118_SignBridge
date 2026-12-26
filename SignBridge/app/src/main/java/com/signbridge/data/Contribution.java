package com.signbridge.data;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.net.Uri;

import androidx.core.content.FileProvider;
import androidx.preference.PreferenceManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.GZIPOutputStream;

/**
 * Đóng góp dữ liệu để cải thiện nhận dạng (chỉ khi người dùng bật trong Cài đặt): lưu toạ độ khung xương của ký hiệu
 * khi luyện tập (nhãn = từ đang luyện) và khi dạy ký hiệu mới, KHÔNG lưu hình ảnh. Xuất ra .json.gz để gửi nhóm phát
 * triển; ml/vsl/import_contrib.py nạp vào tập huấn luyện. Mỗi lượt cài có một mã ẩn danh ngẫu nhiên (không gắn tài khoản)
 * để tách người ký khi đánh giá.
 */
public final class Contribution {
    public static final String PREF = "contribute_data";
    public static final int FORMAT = 1;

    public interface SampleVisitor {
        void visit(String label, String source, long time, float[][][] seq) throws IOException;
    }

    private Contribution() {}

    public static boolean enabled(Context c) {
        return PreferenceManager.getDefaultSharedPreferences(c).getBoolean(PREF, false);
    }

    /** Mã ẩn danh của lượt cài này (tạo mới nếu chưa có). */
    public static String contributorId(Context c) {
        android.content.SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(c);
        String id = p.getString("contributor_id", null);
        if (id == null) {
            id = UUID.randomUUID().toString().substring(0, 12);
            p.edit().putString("contributor_id", id).apply();
        }
        return id;
    }

    /** Ghi một mẫu nếu người dùng đã đồng ý đóng góp. */
    public static void record(Context c, String label, String source, List<float[][]> segment) {
        if (!enabled(c) || segment == null || segment.isEmpty() || label == null || label.trim().isEmpty()) return;
        DbHelper.get(c).addContribution(label.trim(), source, segment);
    }

    /** Người nhận điền sẵn: các tài khoản quản trị web (xem: npm run admin -- list). Đổi quản trị thì sửa ở đây. */
    private static final String[] ADMIN_EMAILS = {
            "thanhnhi113456@gmail.com", "24521769@gm.uit.edu.vn", "24521817@gm.uit.edu.vn"};

    /** Xuất toàn bộ mẫu ra cache/contrib/*.json.gz và trả về Intent soạn email cho quản trị, đính kèm file. */
    public static Intent exportIntent(Context c) throws IOException {
        File dir = new File(c.getCacheDir(), "contrib");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("Không tạo được thư mục xuất");
        String id = contributorId(c);
        File f = new File(dir, "signbridge_" + id + "_" + System.currentTimeMillis() + ".json.gz");
        try (Writer w = new OutputStreamWriter(new GZIPOutputStream(new FileOutputStream(f)), StandardCharsets.UTF_8)) {
            writeJson(w, id, visitor -> DbHelper.get(c).forEachContribution(visitor));
        }
        Uri uri = FileProvider.getUriForFile(c, c.getPackageName() + ".files", f);
        Intent mail = new Intent(Intent.ACTION_SEND).setType("message/rfc822")
                .putExtra(Intent.EXTRA_EMAIL, ADMIN_EMAILS)
                .putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_SUBJECT, "Dữ liệu ký hiệu SignBridge")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        // Chỉ ứng dụng email: mỗi app mở được mailto: là một lựa chọn (setSelector làm bảng chọn trống).
        List<Intent> apps = new ArrayList<>();
        for (ResolveInfo r : c.getPackageManager().queryIntentActivities(
                new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")), 0))
            apps.add(new Intent(mail).setPackage(r.activityInfo.packageName));
        if (apps.isEmpty()) throw new ActivityNotFoundException("Không có ứng dụng email");
        Intent chooser = Intent.createChooser(apps.remove(0), "Gửi cho quản trị qua email");
        return chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, apps.toArray(new Intent[0]));
    }

    public interface Source {
        void forEach(SampleVisitor v) throws IOException;
    }

    /** Định dạng (FORMAT 1): {"format":1,"contributor":id,"samples":[{"label","source","time","frames":[[[x,y,z],...]]}]}; NaN → null. */
    static void writeJson(Writer w, String contributor, Source src) throws IOException {
        w.write("{\"format\":" + FORMAT + ",\"contributor\":\"" + escape(contributor) + "\",\"samples\":[");
        boolean[] first = {true};
        src.forEach((label, source, time, seq) -> {
            if (!first[0]) w.write(',');
            first[0] = false;
            w.write("{\"label\":\"" + escape(label) + "\",\"source\":\"" + escape(source) + "\",\"time\":" + time
                    + ",\"frames\":[");
            for (int t = 0; t < seq.length; t++) {
                if (t > 0) w.write(',');
                w.write('[');
                for (int p = 0; p < seq[t].length; p++) {
                    if (p > 0) w.write(',');
                    w.write('[');
                    for (int k = 0; k < 3; k++) {
                        if (k > 0) w.write(',');
                        float v = seq[t][p][k];
                        w.write(Float.isNaN(v) ? "null" : String.format(Locale.ROOT, "%.5f", v));
                    }
                    w.write(']');
                }
                w.write(']');
            }
            w.write("]}");
        });
        w.write("]}");
    }

    private static String escape(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch == '"' || ch == '\\') b.append('\\').append(ch);
            else if (ch < 0x20) b.append(String.format(Locale.ROOT, "\\u%04x", (int) ch));
            else b.append(ch);
        }
        return b.toString();
    }
}
