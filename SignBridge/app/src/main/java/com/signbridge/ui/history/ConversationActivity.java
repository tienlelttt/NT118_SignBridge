package com.signbridge.ui.history;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.signbridge.R;
import com.signbridge.ui.States;
import com.signbridge.ai.GeminiClient;
import com.signbridge.data.Models.Conversation;
import com.signbridge.data.Models.Message;
import com.signbridge.data.UserRepository;
import com.signbridge.databinding.ActivityConversationBinding;
import com.signbridge.databinding.ItemMessageBinding;
import com.signbridge.speech.Speaker;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Xem lại hội thoại đã lưu dạng bong bóng chat: chạm để đọc to, tóm tắt AI, chia sẻ cho người nhà, xóa. */
public class ConversationActivity extends AppCompatActivity {
    private static final String EXTRA_ID = "id";
    private ActivityConversationBinding b;
    private String id;
    private Conversation conv;
    private final List<Message> messages = new ArrayList<>();
    private final Adapter adapter = new Adapter();

    public static Intent intent(Context c, String id) {
        return new Intent(c, ConversationActivity.class).putExtra(EXTRA_ID, id);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityConversationBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        id = getIntent().getStringExtra(EXTRA_ID);
        if (id == null) {
            finish();
            return;
        }
        b.toolbar.setNavigationOnClickListener(v -> finish());
        b.toolbar.getMenu().add(0, 1, 0, "Chia sẻ").setIcon(R.drawable.ic_chat)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        b.toolbar.getMenu().add(0, 2, 1, "Xóa").setIcon(R.drawable.ic_delete)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        b.toolbar.setOnMenuItemClickListener(item -> {
            if (conv == null) return true;
            if (item.getItemId() == 1) share();
            else confirmDelete();
            return true;
        });
        b.btnSummarize.setOnClickListener(v -> summarize());
        b.recycler.setLayoutManager(new LinearLayoutManager(this));
        b.recycler.setAdapter(adapter);
        com.signbridge.ui.Motion.listEnter(b.recycler);
        load();
    }

    private void load() {
        States.loading(b.state, "Đang mở hội thoại…");
        b.btnSummarize.setVisibility(View.GONE); // chưa có nội dung để tóm tắt
        UserRepository.get().getConversation(id).addOnCompleteListener(this, t -> {
            if (!t.isSuccessful()) {
                States.error(b.state, "Chưa mở được hội thoại.\nKiểm tra kết nối mạng rồi thử lại.", this::load);
                return;
            }
            conv = t.getResult();
            if (conv == null) {
                States.message(b.state, R.drawable.ic_chat, "Hội thoại này không còn trong tài khoản của bạn.");
                return;
            }
            b.state.getRoot().setVisibility(View.GONE);
            b.btnSummarize.setVisibility(View.VISIBLE);
            b.toolbar.setTitle(conv.title);
            messages.addAll(conv.messages);
            adapter.notifyDataSetChanged();
            if (conv.summary != null) {
                b.tvSummary.setText(conv.summary);
                b.btnSummarize.setText("Tạo lại");
            }
        });
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_SB_Dialog_Danger)
                .setTitle("Xóa hội thoại này?")
                .setMessage("Hội thoại sẽ bị xóa vĩnh viễn khỏi tài khoản của bạn.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (d, w) -> {
                    UserRepository.get().deleteConversation(id);
                    finish();
                })
                .show();
    }

    /** Chia sẻ dạng văn bản (vd. gửi lời dặn bác sĩ cho người nhà qua Zalo/Messenger). */
    private void share() {
        SimpleDateFormat f = new SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.getDefault());
        StringBuilder sb = new StringBuilder(conv.title).append(" – ").append(f.format(new Date(conv.createdAt))).append("\n\n");
        if (conv.summary != null) sb.append("Tóm tắt:\n").append(conv.summary).append("\n\n");
        for (Message m : messages)
            sb.append(m.fromDeaf ? "Người khiếm thính: " : "Người nghe: ").append(m.text).append('\n');
        sb.append("\n(Ghi lại bằng SignBridge – nội dung dịch tự động có thể chưa chính xác)");
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, conv.title).putExtra(Intent.EXTRA_TEXT, sb.toString()), "Chia sẻ hội thoại"));
    }

    private void summarize() {
        GeminiClient ai = GeminiClient.get(this);
        if (!ai.isReady()) {
            Toast.makeText(this, !ai.isOnline() ? "Cần kết nối Internet để dùng AI"
                    : "Hãy bật AI trực tuyến và đồng ý điều khoản trong Cài đặt", Toast.LENGTH_LONG).show();
            return;
        }
        b.progress.setVisibility(View.VISIBLE);
        b.btnSummarize.setEnabled(false);
        b.btnSummarize.setText("Đang tóm tắt…");
        ai.summarize(messages, new GeminiClient.ResultCallback<String>() {
            @Override
            public void onResult(String s) {
                if (isFinishing()) return;
                UserRepository.get().updateSummary(id, s);
                conv.summary = s;
                b.tvSummary.setText(s);
                done();
            }

            @Override
            public void onError(String m) {
                if (isFinishing()) return;
                Toast.makeText(ConversationActivity.this, m, Toast.LENGTH_LONG).show();
                done();
            }

            private void done() {
                b.progress.setVisibility(View.GONE);
                b.btnSummarize.setEnabled(true);
                b.btnSummarize.setText(conv.summary == null ? "Tạo tóm tắt" : "Tạo lại");
            }
        });
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.Holder> {
        private final SimpleDateFormat fmt = new SimpleDateFormat("HH:mm", Locale.getDefault());

        class Holder extends RecyclerView.ViewHolder {
            final ItemMessageBinding v;

            Holder(ItemMessageBinding v) {
                super(v.getRoot());
                this.v = v;
            }
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new Holder(ItemMessageBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int pos) {
            Message m = messages.get(pos);
            Context c = h.itemView.getContext();
            h.v.row.setGravity(m.fromDeaf ? Gravity.START : Gravity.END);
            h.v.tvWho.setText((m.fromDeaf ? "Người khiếm thính" : "Người nghe") + " · " + fmt.format(new Date(m.time)));
            h.v.tvText.setText(m.text);
            h.v.tvText.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(c,
                    m.fromDeaf ? R.color.sb_primary_container : R.color.sb_secondary_container)));
            h.v.tvText.setTextColor(ContextCompat.getColor(c,
                    m.fromDeaf ? R.color.sb_on_primary_container : R.color.sb_on_secondary_container));
            h.v.tvText.setOnClickListener(v -> Speaker.get(c).speak(m.text));
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }
    }
}
