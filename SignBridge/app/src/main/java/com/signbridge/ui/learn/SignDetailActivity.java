package com.signbridge.ui.learn;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.signbridge.R;
import com.signbridge.data.DbHelper;
import com.signbridge.data.Qipedc;
import com.signbridge.data.SignEntry;
import com.signbridge.databinding.ActivitySignDetailBinding;
import com.signbridge.speech.Speaker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Chi tiết một ký hiệu VSL: động tác của người ký thật (quay chậm 0.5x), video người thật từ QIPEDC (phát trực
 * tuyến) hoặc liên kết tới tudienngonngukyhieu.com, độ tin cậy nhận dạng, nút luyện tập.
 */
public class SignDetailActivity extends AppCompatActivity {
    private static final String EXTRA_ID = "id";
    private ActivitySignDetailBinding b;
    private SignEntry entry;
    private DbHelper db;
    private List<Qipedc.Video> videos; // kết quả tra QIPEDC, giữ lại để chọn lại không phải tra lại

    public static Intent intent(Context c, long id) {
        return new Intent(c, SignDetailActivity.class).putExtra(EXTRA_ID, id);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivitySignDetailBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        db = DbHelper.get(this);
        entry = db.getSign(getIntent().getLongExtra(EXTRA_ID, -1));
        if (entry == null) {
            finish();
            return;
        }
        b.toolbar.setNavigationOnClickListener(v -> finish());
        b.toolbar.inflateMenu(R.menu.menu_favorite);
        updateFavIcon();
        b.toolbar.setOnMenuItemClickListener(item -> {
            entry.favorite = !entry.favorite;
            db.setFavorite(entry.id, entry.favorite);
            updateFavIcon();
            return true;
        });

        b.tvTopic.setText(entry.topic);
        b.tvPhrase.setText(entry.phrase);
        b.tvDescription.setText("Hình động được dựng lại từ khung xương (2 bàn tay, cánh tay, vai, đầu) của một người ký "
                + "Ngôn ngữ Ký hiệu Việt Nam thật. Hãy chú ý cả hình dạng bàn tay, hướng lòng bàn tay, vị trí so với "
                + "cơ thể và hướng chuyển động. Biểu cảm khuôn mặt không có trong hình động.");
        b.tvSteps.setText("Nguồn: bộ dữ liệu VieSign-10K (CC BY 4.0), video gốc từ Từ điển Ngôn ngữ Ký hiệu QIPEDC. "
                + "Ký hiệu có thể khác nhau theo vùng miền.");
        b.tvRecognizable.setVisibility(View.VISIBLE);
        b.tvRecognizable.setText(entry.verified ? "● Camera nhận diện được – đã kiểm định trên người ký lạ"
                : "○ Camera nhận diện được nhưng chưa đủ dữ liệu kiểm định – hãy xác nhận lại khi dùng");

        b.signAnim.setLoop(true);
        b.signAnim.play(Collections.singletonList(entry));
        b.tvCurrent.setText("Đang lặp lại · chạm để phát lại");
        b.signAnim.setOnClickListener(v -> b.signAnim.restart());
        b.speedGroup.addOnButtonCheckedListener((g, id, checked) -> {
            if (checked) b.signAnim.setSpeed(id == R.id.btnSpeedHalf ? 0.5f : 1f);
        });
        b.btnReplay.setOnClickListener(v -> b.signAnim.restart());
        b.btnSpeak.setOnClickListener(v -> Speaker.get(this).speak(entry.phrase));
        b.btnPractice.setOnClickListener(v -> startActivity(PracticeActivity.intent(this, entry.id)));
        b.btnRealVideo.setOnClickListener(v -> showRealVideo());
        b.videoReal.setOnPreparedListener(mp -> {
            videoButton(null);
            mp.setLooping(true);
            b.videoReal.start(); // cả khi quay lại màn hình: VideoView tự tải lại video nhưng không tự phát
        });
        b.videoReal.setOnErrorListener((mp, what, extra) -> {
            videoButton(null);
            b.videoReal.setVisibility(View.GONE);
            Toast.makeText(this, "Không phát được video. Hãy kiểm tra kết nối mạng rồi thử lại.", Toast.LENGTH_LONG).show();
            return true; // đã báo lỗi, không hiện hộp thoại mặc định
        });
        LearnTracker.seen(this, entry.code);
    }

    /** Chỉ khi người dùng bấm mới gửi từ đang xem tới QIPEDC, tra trên luồng nền; video phát trực tuyến, không lưu vào máy. */
    private void showRealVideo() {
        if (videos != null) {
            pickVideo();
            return;
        }
        videoButton("Đang tìm trên QIPEDC…");
        String phrase = entry.phrase;
        new Thread(() -> {
            List<Qipedc.Video> found;
            try {
                found = Qipedc.findVideos(phrase);
            } catch (Exception e) { // mất mạng, QIPEDC không phản hồi, hoặc Wi-Fi chặn trả về trang lạ
                found = null;
            }
            List<Qipedc.Video> result = found;
            runOnUiThread(() -> onVideos(result));
        }).start();
    }

    private void onVideos(List<Qipedc.Video> found) {
        if (isDestroyed()) return;
        videoButton(null);
        if (found == null) {
            // Toast từ Android 12 chỉ hiện 2 dòng: giữ câu ngắn
            Toast.makeText(this, "Không có mạng hoặc QIPEDC không phản hồi. Hãy kiểm tra Internet.", Toast.LENGTH_LONG).show();
            return;
        }
        videos = found;
        pickVideo();
    }

    /** Một video đúng từ thì phát luôn; còn lại để người học chọn vùng miền / đúng nghĩa, hoặc tìm ở từ điển khác. */
    private void pickVideo() {
        boolean exact = !videos.isEmpty() && videos.get(0).exact;
        if (exact && videos.size() == 1) {
            play(videos.get(0).id);
            return;
        }
        List<String> names = new ArrayList<>();
        for (int i = 0; i < videos.size(); i++) names.add(videoName(videos.get(i), i));
        if (!exact) names.add("Tìm ở tudienngonngukyhieu.com (mở trình duyệt)");
        new MaterialAlertDialogBuilder(this)
                .setTitle(exact ? "Chọn cách ra dấu" : videos.isEmpty() ? "QIPEDC chưa có từ này" : "Chọn đúng nghĩa")
                .setItems(names.toArray(new String[0]), (d, i) -> {
                    if (i < videos.size()) play(videos.get(i).id);
                    else openOtherDictionary();
                }).show();
    }

    /** Video của tudienngonngukyhieu.com giữ bản quyền: chỉ mở trang tìm kiếm trong trình duyệt, không phát trong app. */
    private void openOtherDictionary() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://tudienngonngukyhieu.com/tu-ngu?keyword=" + Uri.encode(entry.phrase))));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Máy chưa có trình duyệt để mở trang này", Toast.LENGTH_LONG).show();
        }
    }

    /** @param busy việc đang chờ mạng, hoặc null khi xong */
    private void videoButton(@Nullable String busy) {
        b.btnRealVideo.setEnabled(busy == null);
        if (busy == null) b.btnRealVideo.setText(R.string.watch_real_video);
        else b.btnRealVideo.setText(busy);
    }

    private void play(String id) {
        videoButton("Đang tải video…");
        b.videoReal.setVisibility(View.VISIBLE);
        b.videoReal.setVideoURI(Uri.parse(Qipedc.videoUrl(id))); // tự phát khi tải xong (OnPreparedListener)
        // khung video nằm sát mép dưới, nút Luyện tập che mất phần tay: cuộn cho thấy trọn khung
        b.videoReal.post(() -> b.videoReal.requestRectangleOnScreen(
                new Rect(0, 0, b.videoReal.getWidth(), b.videoReal.getHeight())));
    }

    /** Mã QIPEDC kết thúc bằng B/N/T là biến thể Bắc/Nam/Trung; mã khác (vd. "rửa mặt": D0413, W02887) là cách riêng. */
    private static String videoName(Qipedc.Video v, int i) {
        char last = v.id.charAt(v.id.length() - 1);
        String region = last == 'B' ? "Miền Bắc" : last == 'N' ? "Miền Nam" : last == 'T' ? "Miền Trung" : null;
        // khớp nhờ bỏ chú thích: hiện nguyên từ QIPEDC để người học tự kiểm nghĩa, vd. "anh (nước anh)" không phải anh trai
        if (!v.exact) return "QIPEDC: " + v.word + (region == null ? "" : " – " + region);
        return region != null ? region : "Cách " + (i + 1);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (entry == null) return;
        int best = LearnTracker.best(entry.code);
        b.tvBest.setText(best < 0 ? "Bạn chưa luyện ký hiệu này" : "Điểm luyện tập cao nhất: " + best + "/100");
    }

    private void updateFavIcon() {
        b.toolbar.getMenu().findItem(R.id.action_fav)
                .setIcon(entry.favorite ? R.drawable.ic_star : R.drawable.ic_star_border);
    }
}
