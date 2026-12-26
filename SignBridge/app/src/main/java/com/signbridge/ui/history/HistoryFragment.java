package com.signbridge.ui.history;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseUser;
import com.signbridge.R;
import com.signbridge.ui.States;
import com.signbridge.data.Account;
import com.signbridge.data.Models.Conversation;
import com.signbridge.data.UserRepository;
import com.signbridge.databinding.FragmentHistoryBinding;
import com.signbridge.databinding.ItemConversationBinding;
import com.signbridge.ui.account.LoginActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Tab Nhật ký & Hồ sơ: tài khoản, thẻ khẩn cấp (luôn trên máy), cài đặt, hội thoại đã lưu (cần đăng nhập). */
public class HistoryFragment extends Fragment {
    private FragmentHistoryBinding b;
    private List<Conversation> items = new ArrayList<>();
    private final Adapter adapter = new Adapter();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        b = FragmentHistoryBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        b.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.recycler.setAdapter(adapter);
        com.signbridge.ui.Motion.listEnter(b.recycler);
        b.btnEditEmergency.setOnClickListener(v -> startActivity(EmergencyActivity.intent(requireContext(), true)));
        b.btnShowEmergency.setOnClickListener(v -> startActivity(EmergencyActivity.intent(requireContext(), false)));
        b.btnSettings.setOnClickListener(v -> startActivity(new Intent(requireContext(), SettingsActivity.class)));
        b.btnAccount.setOnClickListener(v -> {
            if (Account.isSignedIn()) accountMenu();
            else startActivity(LoginActivity.intent(requireContext()));
        });
    }

    /** onStart chứ không phải onResume: onResume chỉ tới sau khi hiệu ứng đổi tab chạy xong, chữ sẽ hiện trễ. */
    @Override
    public void onStart() {
        super.onStart();
        renderAccount();
        load();
        EmergencyActivity.sync(requireContext()).addOnSuccessListener(requireActivity(), v -> {
            if (b != null) renderAccount();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }

    private void renderAccount() {
        FirebaseUser u = Account.user();
        String name = Account.displayName();
        // Thẻ đi theo tài khoản nên phải vẽ lại cả khi đăng xuất
        String summary = EmergencyActivity.summary(requireContext());
        b.tvEmergency.setText(!summary.isEmpty() ? summary : u == null
                ? "Đăng nhập để lưu và xem thông tin thẻ khẩn cấp của bạn."
                : "Chưa có thông tin. Chạm biểu tượng bút để thêm họ tên, nhóm máu, dị ứng và người liên hệ khẩn cấp.");
        b.tvAccountAvatar.setText(u == null ? "?" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(Locale.getDefault()));
        b.tvAccountName.setText(u == null ? "Chưa đăng nhập" : name);
        boolean pending = u != null && Account.isDeletionPending(requireContext(), u.getUid());
        b.tvAccountSub.setText(u == null ? "Đăng nhập để lưu lịch sử hội thoại và tiến độ học"
                : pending ? "Xóa tài khoản chưa hoàn tất" : u.getEmail());
        b.btnAccount.setText(u == null ? "Đăng nhập" : pending ? "Tiếp tục xóa" : "Tài khoản");
    }

    private void load() {
        if (!Account.isSignedIn()) {
            items = new ArrayList<>();
            adapter.notifyDataSetChanged();
            States.message(b.state, R.drawable.ic_chat, "Lịch sử hội thoại chỉ được lưu khi bạn đăng nhập.\nPhiên dịch vẫn dùng bình thường khi chưa đăng nhập.");
            return;
        }
        if (items.isEmpty()) States.loading(b.state, "Đang tải hội thoại…");
        UserRepository.get().listConversations().addOnCompleteListener(t -> {
            if (b == null || !Account.isSignedIn()) return;
            if (!t.isSuccessful()) {
                if (items.isEmpty()) States.error(b.state, "Chưa tải được hội thoại đã lưu.\nKiểm tra kết nối mạng rồi thử lại.", this::load);
                else Toast.makeText(requireContext(), "Không cập nhật được lịch sử", Toast.LENGTH_SHORT).show();
                return;
            }
            items = t.getResult();
            adapter.notifyDataSetChanged();
            if (items.isEmpty()) States.message(b.state, R.drawable.ic_chat,
                    "Chưa có hội thoại nào.\nNhấn biểu tượng lưu ở tab Phiên dịch để giữ lại những cuộc trò chuyện quan trọng.");
            else b.state.getRoot().setVisibility(View.GONE);
        });
    }

    private void accountMenu() {
        String uid = Account.uid();
        if (uid == null) return;
        if (Account.isDeletionPending(requireContext(), uid)) {
            startActivity(LoginActivity.confirmDeletion(requireContext(), uid));
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(Account.displayName())
                .setItems(new String[]{"Đăng xuất", "Xóa tài khoản và toàn bộ dữ liệu"}, (d, which) -> {
                    if (which == 0) {
                        Account.signOut();
                        renderAccount();
                        load();
                    } else confirmDelete();
                })
                .setNegativeButton("Đóng", null)
                .show();
    }

    private void confirmDelete() {
        String uid = Account.uid();
        if (uid == null) return;
        new MaterialAlertDialogBuilder(requireContext(), R.style.ThemeOverlay_SB_Dialog_Danger)
                .setTitle("Xóa tài khoản?")
                .setMessage("Hội thoại đã lưu, điểm theo ngày, tiến độ học, thẻ khẩn cấp và tài khoản sẽ bị xóa vĩnh viễn. "
                        + "Nháp đang mở và câu nhanh vẫn lưu trên máy.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Tiếp tục xác thực", (d, w) ->
                        startActivity(LoginActivity.confirmDeletion(requireContext(), uid)))
                .show();
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.Holder> {
        private final SimpleDateFormat fmt = new SimpleDateFormat("HH:mm · dd/MM/yyyy", Locale.getDefault());

        class Holder extends RecyclerView.ViewHolder {
            final ItemConversationBinding v;

            Holder(ItemConversationBinding v) {
                super(v.getRoot());
                this.v = v;
            }
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new Holder(ItemConversationBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int pos) {
            Conversation c = items.get(pos);
            // Cắt theo code point: tiêu đề bắt đầu bằng emoji không bị vỡ ký tự
            h.v.tvAvatar.setText(c.title.isEmpty() ? "?"
                    : c.title.substring(0, c.title.offsetByCodePoints(0, 1)).toUpperCase(Locale.getDefault()));
            h.v.tvTitle.setText(c.title);
            h.v.tvPreview.setText(c.summary != null ? c.summary.replace('\n', ' ') : c.preview);
            h.v.tvMeta.setText(fmt.format(new Date(c.createdAt)) + " · " + c.messageCount + " câu"
                    + (c.summary != null ? " · đã tóm tắt AI" : ""));
            h.v.card.setOnClickListener(v -> startActivity(ConversationActivity.intent(requireContext(), c.id)));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }
}
