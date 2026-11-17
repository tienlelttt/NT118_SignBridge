package com.signbridge.ui.learn;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.signbridge.R;
import com.signbridge.data.DbHelper;
import com.signbridge.data.SignEntry;
import com.signbridge.databinding.ActivitySignDetailBinding;
import com.signbridge.speech.Speaker;

import java.util.Collections;

/** Chi tiết một ký hiệu VSL: động tác của người ký thật (quay chậm 0.5x), độ tin cậy nhận dạng, nút luyện tập. */
public class SignDetailActivity extends AppCompatActivity {
    private static final String EXTRA_ID = "id";
    private ActivitySignDetailBinding b;
    private SignEntry entry;
    private DbHelper db;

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
        LearnTracker.seen(this, entry.code);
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
