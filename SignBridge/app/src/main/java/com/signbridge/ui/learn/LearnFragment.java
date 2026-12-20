package com.signbridge.ui.learn;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.signbridge.R;
import com.signbridge.data.Account;
import com.signbridge.data.DbHelper;
import com.signbridge.data.Learning;
import com.signbridge.data.SignEntry;
import com.signbridge.data.SignMatcher;
import com.signbridge.data.Topics;
import com.signbridge.data.UserRepository;
import com.signbridge.databinding.FragmentLearnBinding;
import com.signbridge.databinding.ItemSignBinding;
import com.signbridge.ui.Chips;
import com.signbridge.ui.account.LoginActivity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tab Từ điển & Học: thẻ tiến độ (chạm → chuỗi ngày, mục tiêu, nhắc học, huy hiệu), ôn tập (không có gì đến hạn
 * thì làm quiz), luyện camera, dạy ký hiệu mới (nút +); từ điển VSL tra theo chủ đề, tìm có/không dấu, yêu thích.
 */
public class LearnFragment extends Fragment {
    private static final String ALL = "Tất cả", FAV = "★ Yêu thích";
    private FragmentLearnBinding b;
    private DbHelper db;
    private List<SignEntry> all = new ArrayList<>();
    private final List<SignEntry> shown = new ArrayList<>();
    private String topic = ALL;
    private final Adapter adapter = new Adapter();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        b = FragmentLearnBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        db = DbHelper.get(requireContext());
        b.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.recycler.setAdapter(adapter);
        com.signbridge.ui.Motion.listEnter(b.recycler);
        List<String> chips = new ArrayList<>();
        chips.add(ALL);
        chips.add(FAV);
        Collections.addAll(chips, Topics.DICTIONARY);
        for (String t : chips) {
            Chip c = Chips.filter(b.chipTopics, t);
            c.setChecked(t.equals(ALL));
            c.setOnCheckedChangeListener((v, checked) -> {
                if (checked) {
                    topic = t;
                    filter();
                }
            });
            b.chipTopics.addView(c);
        }
        b.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) {}
            @Override public void afterTextChanged(Editable s) { filter(); }
        });
        b.btnLogin.setOnClickListener(v -> startActivity(LoginActivity.intent(requireContext())));
        b.btnReview.setOnClickListener(v -> startReview());
        b.btnPractice.setOnClickListener(v -> startPractice());
        b.cardProgress.setOnClickListener(v -> startActivity(new Intent(requireContext(), ProgressActivity.class)));
        b.btnTeach.setOnClickListener(v -> startActivity(new Intent(requireContext(), TeachSignActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        all = db.getAllSigns();
        filter();
        b.cardLogin.setVisibility(Account.isSignedIn() ? View.GONE : View.VISIBLE);
        renderStats(LearnTracker.cached());
        LearnTracker.refresh().addOnSuccessListener(p -> {
            if (b != null) renderStats(p);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }

    private void renderStats(@Nullable UserRepository.Progress p) {
        if (b == null) return;
        LocalDate today = LocalDate.now();
        int goal = p != null ? p.goal : Learning.DEFAULT_GOAL;
        int pts = p != null ? p.todayPoints(today) : 0;
        Learning.Streak s = p != null ? p.streak(today) : new Learning.Streak();
        int mastered = p != null ? p.mastered() : 0;
        b.tvStatStreak.setText("🔥 " + s.current);
        b.tvStatToday.setText("Hôm nay " + pts + "/" + goal + " điểm · " + mastered + " ký hiệu đã thuộc");
        b.cardProgress.setContentDescription("Tiến độ học: chuỗi " + s.current + " ngày, hôm nay " + pts + " trên "
                + goal + " điểm, " + mastered + " ký hiệu đã thuộc. Chạm để xem mục tiêu, nhắc học và huy hiệu.");
        b.goalBar.setProgressCompat(Math.min(100, pts * 100 / Math.max(1, goal)), true);
        int due = p != null ? p.due(today).size() : 0;
        b.btnReview.setText(due > 0 ? "Ôn tập (" + due + ")" : "Quiz");
        b.btnReview.setIconResource(due > 0 ? R.drawable.ic_replay : R.drawable.ic_quiz);
    }

    /** Ôn các ký hiệu đến hạn (Leitner); chưa có thì quiz ngẫu nhiên. */
    private void startReview() {
        UserRepository.Progress p = LearnTracker.cached();
        if (p == null || p.due(LocalDate.now()).isEmpty()) {
            startActivity(QuizActivity.intent(requireContext(), false));
            return;
        }
        startActivity(QuizActivity.intent(requireContext(), true));
    }

    /** Luyện camera: ưu tiên ký hiệu đã kiểm định có điểm luyện thấp nhất (chưa luyện = thấp nhất). */
    private void startPractice() {
        SignEntry pick = null;
        int worst = Integer.MAX_VALUE;
        List<SignEntry> candidates = new ArrayList<>();
        for (SignEntry e : all) if (e.verified) candidates.add(e);
        Collections.shuffle(candidates);
        for (SignEntry e : candidates) {
            int best = LearnTracker.best(e.code);
            if (best < worst) {
                worst = best;
                pick = e;
            }
        }
        if (pick != null) startActivity(PracticeActivity.intent(requireContext(), pick.id));
    }

    private void filter() {
        if (b == null) return;
        String q = b.etSearch.getText() == null ? "" : SignMatcher.fold(b.etSearch.getText().toString().trim());
        shown.clear();
        for (SignEntry e : all) {
            if (topic.equals(FAV) && !e.favorite) continue;
            if (!topic.equals(ALL) && !topic.equals(FAV) && !e.topic.equals(topic)) continue;
            if (!q.isEmpty() && !SignMatcher.fold(e.phrase + " " + e.keywords).contains(q)) continue;
            shown.add(e);
        }
        adapter.notifyDataSetChanged();
        b.tvEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
        b.tvEmpty.setText(topic.equals(FAV) && q.isEmpty() ? "Chưa có ký hiệu yêu thích – nhấn ☆ để lưu"
                : !topic.equals(ALL) ? "Không có trong chủ đề \"" + topic + "\" – chọn \"Tất cả\" để tìm rộng hơn"
                : "Không tìm thấy ký hiệu phù hợp – bạn có thể tự dạy ký hiệu mới (nút Dạy)");
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.Holder> {
        class Holder extends RecyclerView.ViewHolder {
            final ItemSignBinding v;

            Holder(ItemSignBinding v) {
                super(v.getRoot());
                this.v = v;
            }
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new Holder(ItemSignBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int pos) {
            SignEntry e = shown.get(pos);
            h.v.tvPhrase.setText(e.phrase);
            int best = LearnTracker.best(e.code);
            h.v.tvMeta.setText(e.topic + (best >= 0 ? " · luyện tốt nhất " + best + "/100" : ""));
            h.v.tvBadge.setText(e.verified ? "● Đã kiểm định trên người ký lạ" : "○ Chưa đủ dữ liệu kiểm định");
            h.v.tvBadge.setTextColor(ContextCompat.getColor(requireContext(),
                    e.verified ? R.color.sb_secondary : R.color.sb_on_surface_variant));
            h.v.thumbBg.setCardBackgroundColor(ContextCompat.getColor(requireContext(), Topics.colors(e.topic)[0]));
            h.v.thumb.setThumbnail(e.code);
            h.v.btnFav.setImageResource(e.favorite ? R.drawable.ic_star : R.drawable.ic_star_border);
            h.v.btnFav.setContentDescription(e.favorite ? "Bỏ yêu thích " + e.phrase : "Yêu thích " + e.phrase);
            h.v.btnFav.setOnClickListener(v -> {
                e.favorite = !e.favorite;
                db.setFavorite(e.id, e.favorite);
                if (topic.equals(FAV)) filter();
                else notifyItemChanged(h.getBindingAdapterPosition());
            });
            h.v.card.setOnClickListener(v -> startActivity(SignDetailActivity.intent(requireContext(), e.id)));
        }

        @Override
        public int getItemCount() {
            return shown.size();
        }
    }
}
