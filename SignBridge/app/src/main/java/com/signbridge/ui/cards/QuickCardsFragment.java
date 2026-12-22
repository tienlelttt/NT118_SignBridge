package com.signbridge.ui.cards;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.signbridge.data.DbHelper;
import com.signbridge.data.Models.QuickCard;
import com.signbridge.data.Topics;
import com.signbridge.databinding.DialogAddCardBinding;
import com.signbridge.databinding.FragmentQuickCardsBinding;
import com.signbridge.databinding.ItemQuickCardBinding;
import com.signbridge.ui.Chips;
import com.signbridge.ui.EmojiIcons;

import java.util.ArrayList;
import java.util.List;

/** Tab Câu nhanh: bảng thẻ giao tiếp khẩn cấp & đời sống, chạm 1 lần để phát loa + phóng to chữ. */
public class QuickCardsFragment extends Fragment {
    private static final String ALL = "Tất cả";
    private FragmentQuickCardsBinding b;
    private DbHelper db;
    private final List<QuickCard> shown = new ArrayList<>();
    private String category = ALL;
    private final Adapter adapter = new Adapter();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        b = FragmentQuickCardsBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        db = DbHelper.get(requireContext());
        b.recycler.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        b.recycler.setAdapter(adapter);
        com.signbridge.ui.Motion.listEnter(b.recycler);
        List<String> cats = new ArrayList<>();
        cats.add(ALL);
        for (String c : Topics.CARDS) cats.add(c);
        for (String c : cats) {
            Chip chip = Chips.filter(b.chipCategories, c);
            chip.setChecked(c.equals(ALL));
            chip.setOnCheckedChangeListener((v, checked) -> {
                if (checked) {
                    category = c;
                    reload();
                }
            });
            b.chipCategories.addView(chip);
        }
        b.fabAdd.setOnClickListener(v -> showCardDialog(null));
        b.cardSos.setOnClickListener(v -> startActivity(com.signbridge.ui.history.EmergencyActivity.intent(requireContext(), false)));
        b.btnRestore.setOnClickListener(v -> {
            int n = db.restoreDefaultCards();
            reload();
            android.widget.Toast.makeText(requireContext(), n == 0 ? "Các thẻ mặc định vẫn còn đủ"
                    : "Đã khôi phục " + n + " thẻ mặc định", android.widget.Toast.LENGTH_SHORT).show();
        });
        b.recycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 8) b.fabAdd.shrink();
                else if (dy < -8) b.fabAdd.extend();
            }
        });
        reload();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }

    private void reload() {
        shown.clear();
        for (QuickCard q : db.getCards()) if (category.equals(ALL) || q.category.equals(category)) shown.add(q);
        adapter.notifyDataSetChanged();
    }

    /** Thêm (card = null) hoặc sửa một thẻ. Câu bắt buộc 1–200 ký tự. */
    private void showCardDialog(@Nullable QuickCard card) {
        DialogAddCardBinding d = DialogAddCardBinding.inflate(getLayoutInflater());
        String selected = card != null ? card.category : category.equals(ALL) ? Topics.DAILY : category;
        for (String c : Topics.CARDS) {
            Chip chip = Chips.filter(d.chipGroup, c);
            chip.setChecked(c.equals(selected));
            d.chipGroup.addView(chip);
        }
        if (card != null) {
            d.etText.setText(card.text);
            d.etEmoji.setText(card.emoji);
        }
        androidx.appcompat.app.AlertDialog dlg = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(card == null ? "Thêm câu nhanh" : "Sửa câu nhanh")
                .setView(d.getRoot())
                .setNegativeButton("Hủy", null)
                .setPositiveButton(card == null ? "Thêm" : "Lưu", null)
                .create();
        dlg.setOnShowListener(x -> dlg.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String text = d.etText.getText() == null ? "" : d.etText.getText().toString().trim();
            if (text.isEmpty() || text.length() > 200) {
                d.etText.setError(text.isEmpty() ? "Nhập nội dung câu" : "Tối đa 200 ký tự");
                return;
            }
            Chip checked = d.chipGroup.findViewById(d.chipGroup.getCheckedChipId());
            String cat = checked != null ? checked.getText().toString() : Topics.DAILY;
            String emoji = d.etEmoji.getText() == null ? "" : d.etEmoji.getText().toString().trim();
            if (card == null) db.addCard(text, cat, emoji.isEmpty() ? "💬" : emoji);
            else db.updateCard(card.id, text, cat, emoji.isEmpty() ? "💬" : emoji);
            dlg.dismiss();
            reload();
        }));
        dlg.show();
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.Holder> {
        class Holder extends RecyclerView.ViewHolder {
            final ItemQuickCardBinding v;

            Holder(ItemQuickCardBinding v) {
                super(v.getRoot());
                this.v = v;
            }
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new Holder(ItemQuickCardBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int pos) {
            QuickCard q = shown.get(pos);
            int[] col = Topics.colors(q.category);
            int fg = ContextCompat.getColor(requireContext(), col[1]);
            h.v.card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), col[0]));
            EmojiIcons.show(h.v.tvEmoji, q.emoji, 32, fg);
            h.v.tvText.setText(q.text);
            h.v.tvText.setTextColor(fg);
            h.v.tvCategory.setText(q.category);
            h.v.tvCategory.setTextColor(fg);
            h.v.card.setOnClickListener(v -> BigTextDialog.show(requireContext(), q.emoji, q.text, col[0], col[1]));
            h.v.card.setOnLongClickListener(v -> {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(q.text)
                        .setItems(new String[]{"Sửa", "Xóa"}, (d, which) -> {
                            if (which == 0) showCardDialog(q);
                            else new MaterialAlertDialogBuilder(requireContext())
                                    .setTitle("Xóa thẻ này?")
                                    .setMessage(q.isDefault ? "Có thể khôi phục lại bằng nút ↻ ở đầu trang." : q.text)
                                    .setNegativeButton("Hủy", null)
                                    .setPositiveButton("Xóa", (d2, w) -> {
                                        db.deleteCard(q.id);
                                        reload();
                                    })
                                    .show();
                        })
                        .show();
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return shown.size();
        }
    }
}
