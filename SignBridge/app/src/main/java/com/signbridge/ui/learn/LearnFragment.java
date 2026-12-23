package com.signbridge.ui.learn;

import android.Manifest;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.MediaController;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.signbridge.R;
import com.google.android.material.color.MaterialColors;
import com.signbridge.data.Account;
import com.signbridge.data.Cloud;
import com.signbridge.data.Course;
import com.signbridge.data.DbHelper;
import com.signbridge.data.Learning;
import com.signbridge.News;
import com.signbridge.data.Lecture;
import com.signbridge.data.SignEntry;
import com.signbridge.data.SignMatcher;
import com.signbridge.data.Topics;
import com.signbridge.data.UserRepository;
import com.signbridge.databinding.FragmentLearnBinding;
import com.signbridge.databinding.ItemLessonBinding;
import com.signbridge.databinding.ItemLevelBinding;
import com.signbridge.databinding.ItemSignBinding;
import com.signbridge.ui.Chips;
import com.signbridge.ui.Motion;
import com.signbridge.ui.account.LoginActivity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Tab Học: thẻ tiến độ (chạm → chuỗi ngày, mục tiêu, nhắc học, huy hiệu), ôn tập (không có gì đến hạn
 * thì làm quiz), luyện camera, dạy ký hiệu mới (nút +). Ba chế độ: Lộ trình (bài học theo cấp độ, Course),
 * Từ điển (tra theo chủ đề, tìm có/không dấu, yêu thích) và Bài giảng (video do quản trị viên đăng).
 */
public class LearnFragment extends Fragment {
    private static final String ALL = "Tất cả", FAV = "★ Yêu thích";
    private FragmentLearnBinding b;
    private DbHelper db;
    private List<SignEntry> all = new ArrayList<>();
    /** Dòng đang hiện: String = tiêu đề nhóm chủ đề, SignEntry = ký hiệu. */
    private final List<Object> shown = new ArrayList<>();
    private String topic = ALL;
    private final Adapter adapter = new Adapter();
    private final CourseAdapter courseAdapter = new CourseAdapter();
    private final LectureAdapter lectureAdapter = new LectureAdapter();
    /** Id nút đang chọn trong modeGroup. */
    private int mode = R.id.btnModeCourse;
    private Dialog player;
    private final ActivityResultLauncher<String> notifPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {});

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        b = FragmentLearnBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        db = DbHelper.get(requireContext());
        b.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.recycler.setAdapter(courseAdapter);
        Motion.listEnter(b.recycler);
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
        b.cardProgress.setOnClickListener(v -> Motion.openFrom(v, new Intent(requireContext(), ProgressActivity.class)));
        b.btnTeach.setOnClickListener(v -> startActivity(new Intent(requireContext(), TeachSignActivity.class)));
        b.modeGroup.check(mode);
        b.modeGroup.addOnButtonCheckedListener((g, id, checked) -> {
            if (!checked) return;
            setMode(id);
            // Hỏi đúng lúc người dùng quan tâm tới bài giảng, và chỉ hỏi một lần
            if (id == R.id.btnModeLecture && News.shouldAskPermission(requireContext()))
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        });
        setMode(mode);
    }

    /** Mở thẳng Bài giảng (từ thông báo video mới); gọi được cả khi giao diện chưa dựng xong. */
    public void showLectures() {
        mode = R.id.btnModeLecture;
        if (b != null) b.modeGroup.check(mode);
    }

    private void setMode(int id) {
        mode = id;
        boolean dictionary = id == R.id.btnModeDict;
        b.searchBox.setVisibility(dictionary ? View.VISIBLE : View.GONE);
        b.chipScroll.setVisibility(dictionary ? View.VISIBLE : View.GONE);
        RecyclerView.Adapter<?> wanted = dictionary ? adapter : id == R.id.btnModeCourse ? courseAdapter : lectureAdapter;
        if (b.recycler.getAdapter() != wanted) b.recycler.setAdapter(wanted);
        showEmpty(null, null);
        if (dictionary) filter();
        else if (id == R.id.btnModeCourse) courseAdapter.rebuild();
        else loadLectures();
    }

    /** text = null thì ẩn; retry != null thì chạm vào chữ để thử lại. */
    private void showEmpty(@Nullable String text, @Nullable Runnable retry) {
        b.tvEmpty.setVisibility(text == null ? View.GONE : View.VISIBLE);
        b.tvEmpty.setText(text);
        b.tvEmpty.setOnClickListener(retry == null ? null : v -> retry.run());
        b.tvEmpty.setClickable(retry != null);
    }

    /** Đọc lại mỗi lần mở để thấy bài vừa đăng; mất mạng thì Firestore trả bản đã đệm. */
    private void loadLectures() {
        if (!Cloud.available()) {
            showEmpty("Bản cài này chưa kết nối máy chủ nên chưa có bài giảng", null);
            return;
        }
        if (lectureAdapter.items.isEmpty()) showEmpty("Đang tải bài giảng…", null);
        Lecture.published().addOnCompleteListener(task -> {
            if (b == null || mode != R.id.btnModeLecture) return;
            if (task.isSuccessful()) {
                lectureAdapter.show(task.getResult());
                showEmpty(task.getResult().isEmpty() ? "Chưa có bài giảng nào" : null, null);
            } else {
                lectureAdapter.show(Collections.emptyList());
                showEmpty("Không tải được bài giảng. Kiểm tra mạng rồi chạm vào đây để thử lại.", this::loadLectures);
            }
        });
    }

    private void play(Lecture lecture) {
        Uri uri = Uri.parse(lecture.videoUrl);
        if (!lecture.isVideoFile()) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, uri));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(requireContext(), "Máy không có ứng dụng mở được link này", Toast.LENGTH_LONG).show();
            }
            return;
        }
        Context c = requireContext();
        Dialog dialog = new Dialog(c, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout box = new FrameLayout(c);
        VideoView video = new VideoView(c);
        box.addView(video, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
        dialog.setContentView(box);
        MediaController controls = new MediaController(c);
        controls.setAnchorView(box);
        video.setMediaController(controls);
        video.setContentDescription("Video bài giảng " + lecture.title);
        video.setOnPreparedListener(mp -> video.start());
        video.setOnErrorListener((mp, what, extra) -> {
            Toast.makeText(c, "Không phát được video. Hãy kiểm tra kết nối mạng rồi thử lại.", Toast.LENGTH_LONG).show();
            dialog.dismiss();
            return true;
        });
        video.setVideoURI(uri);
        player = dialog;
        dialog.show();
    }

    private static String lessonLabel(String lessonId) {
        for (Course.Level lv : Course.LEVELS) {
            if (lv.testId().equals(lessonId)) return "Kiểm tra cấp " + lv.number;
            for (Course.Lesson l : lv.lessons) if (l.id.equals(lessonId)) return "Bài " + l.id + " · " + l.title;
        }
        return "Bài học thêm";
    }

    /** onStart chứ không phải onResume: onResume chỉ tới sau khi hiệu ứng đổi tab chạy xong, chữ sẽ hiện trễ. */
    @Override
    public void onStart() {
        super.onStart();
        all = db.getAllSigns();
        all.sort(DictionaryOrder.comparator());
        filter();
        b.cardLogin.setVisibility(Account.isSignedIn() ? View.GONE : View.VISIBLE);
        renderStats(LearnTracker.cached());
        courseAdapter.rebuild();
        if (mode == R.id.btnModeLecture) loadLectures();
        LearnTracker.refresh().addOnSuccessListener(p -> {
            if (b == null) return;
            renderStats(p);
            courseAdapter.rebuild();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (player != null) player.dismiss();
        player = null;
        b = null;
    }

    private void renderStats(@Nullable UserRepository.Progress p) {
        if (b == null) return;
        LocalDate today = LocalDate.now();
        int goal = p != null ? p.goal : Learning.DEFAULT_GOAL;
        int pts = p != null ? p.todayPoints(today) : 0;
        Learning.Streak s = p != null ? p.streak(today) : new Learning.Streak();
        int mastered = p != null ? p.mastered() : 0;
        b.tvStatStreak.setText(s.current > 0 ? "Chuỗi " + s.current + " ngày" : "Bắt đầu chuỗi ngày học");
        b.tvStatToday.setText("Hôm nay " + pts + "/" + goal + " điểm · đã thuộc " + mastered);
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
        if (b == null || mode != R.id.btnModeDict) return;
        String q = b.etSearch.getText() == null ? "" : SignMatcher.fold(b.etSearch.getText().toString().trim());
        shown.clear();
        boolean mixed = topic.equals(ALL) || topic.equals(FAV); // nhiều chủ đề: chèn tiêu đề nhóm
        Map<String, Integer> counts = new java.util.HashMap<>();
        List<SignEntry> match = new ArrayList<>();
        for (SignEntry e : all) {
            if (topic.equals(FAV) && !e.favorite) continue;
            if (!mixed && !e.topic.equals(topic)) continue;
            if (!q.isEmpty() && !SignMatcher.fold(e.phrase + " " + e.keywords).contains(q)) continue;
            match.add(e);
            counts.merge(e.topic, 1, Integer::sum);
        }
        String group = null;
        for (SignEntry e : match) {
            if (mixed && !e.topic.equals(group)) {
                group = e.topic;
                shown.add(group + " · " + counts.get(group));
            }
            shown.add(e);
        }
        adapter.notifyDataSetChanged();
        b.tvEmpty.setVisibility(match.isEmpty() ? View.VISIBLE : View.GONE);
        b.tvEmpty.setText(topic.equals(FAV) && q.isEmpty() ? "Chưa có ký hiệu yêu thích – nhấn ☆ để lưu"
                : !topic.equals(ALL) ? "Không có trong chủ đề \"" + topic + "\" – chọn \"Tất cả\" để tìm rộng hơn"
                : "Không tìm thấy ký hiệu phù hợp – bạn có thể tự dạy ký hiệu mới (nút Dạy)");
    }

    private class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private static final int HEADER = 0, SIGN = 1;

        class Holder extends RecyclerView.ViewHolder {
            final ItemSignBinding v;

            Holder(ItemSignBinding v) {
                super(v.getRoot());
                this.v = v;
            }
        }

        @Override
        public int getItemViewType(int pos) {
            return shown.get(pos) instanceof String ? HEADER : SIGN;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            if (type == SIGN) return new Holder(ItemSignBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
            android.widget.TextView t = new android.widget.TextView(parent.getContext());
            t.setTextAppearance(R.style.TextAppearance_SB_Section);
            int px = (int) (8 * getResources().getDisplayMetrics().density);
            t.setPadding(px, px * 2, px, px / 2);
            androidx.core.view.ViewCompat.setAccessibilityHeading(t, true);
            t.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return new RecyclerView.ViewHolder(t) {};
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
            if (!(holder instanceof Holder)) {
                ((android.widget.TextView) holder.itemView).setText((String) shown.get(pos));
                return;
            }
            Holder h = (Holder) holder;
            SignEntry e = (SignEntry) shown.get(pos);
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
            h.v.card.setOnClickListener(v -> Motion.openFrom(v, SignDetailActivity.intent(requireContext(), e.id)));
        }

        @Override
        public int getItemCount() {
            return shown.size();
        }
    }

    private class LectureAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        final List<Lecture> items = new ArrayList<>();

        void show(List<Lecture> lectures) {
            items.clear();
            items.addAll(lectures);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new RecyclerView.ViewHolder(
                    ItemLessonBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false).getRoot()) {};
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
            Lecture l = items.get(pos);
            ItemLessonBinding v = ItemLessonBinding.bind(h.itemView);
            v.tvTitle.setText(l.title);
            v.tvGoal.setText(l.description);
            v.tvGoal.setVisibility(l.description.isEmpty() ? View.GONE : View.VISIBLE);
            String status = lessonLabel(l.lessonId) + (l.isVideoFile() ? "" : " · mở ngoài app");
            v.tvStatus.setText(status);
            v.tvStatus.setTextColor(MaterialColors.getColor(v.tvStatus, androidx.appcompat.R.attr.colorPrimary));
            int fg = MaterialColors.getColor(v.badge, com.google.android.material.R.attr.colorOnPrimaryContainer);
            v.badge.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    MaterialColors.getColor(v.badge, com.google.android.material.R.attr.colorPrimaryContainer)));
            v.tvBadge.setVisibility(View.GONE);
            v.ivBadge.setVisibility(View.VISIBLE);
            v.ivBadge.setImageResource(R.drawable.ic_videocam);
            v.ivBadge.setImageTintList(android.content.res.ColorStateList.valueOf(fg));
            v.card.setContentDescription("Xem video " + l.title + ". " + l.description + ". " + status);
            v.card.setOnClickListener(x -> play(l));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    /** Lộ trình: tiêu đề cấp (tiến độ) → các bài → kiểm tra cuối cấp. Bài nên học tiếp được tô nổi. */
    private class CourseAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private static final int LEVEL = 0, LESSON = 1, TEST = 2;
        private final List<Object> rows = new ArrayList<>();
        private Map<String, Integer> best = Collections.emptyMap();
        private Course.Lesson next;

        void rebuild() {
            best = LearnTracker.lessons();
            next = Course.next(best);
            rows.clear();
            for (Course.Level lv : Course.LEVELS) {
                rows.add(lv);
                rows.addAll(lv.lessons);
                rows.add(lv.testId());
            }
            notifyDataSetChanged();
        }

        @Override
        public int getItemViewType(int pos) {
            Object o = rows.get(pos);
            return o instanceof Course.Level ? LEVEL : o instanceof Course.Lesson ? LESSON : TEST;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            LayoutInflater inf = LayoutInflater.from(parent.getContext());
            View v = type == LEVEL ? ItemLevelBinding.inflate(inf, parent, false).getRoot()
                    : ItemLessonBinding.inflate(inf, parent, false).getRoot();
            return new RecyclerView.ViewHolder(v) {};
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
            Object o = rows.get(pos);
            if (o instanceof Course.Level) {
                Course.Level lv = (Course.Level) o;
                ItemLevelBinding v = ItemLevelBinding.bind(h.itemView);
                int[] c = Course.count(lv, best);
                v.tvLevel.setText("Cấp " + lv.number + " · " + lv.name + " (" + lv.band + ")"
                        + (Course.levelDone(lv, best) ? "  ✓" : ""));
                v.tvLevelGoal.setText(lv.goal + " · " + c[0] + "/" + c[1] + " bài");
                v.levelBar.setMax(c[1]);
                v.levelBar.setProgressCompat(c[0], false);
                return;
            }
            ItemLessonBinding v = ItemLessonBinding.bind(h.itemView);
            boolean done, isNext;
            String status;
            int icon; // 0 = hiện chữ trong huy hiệu tròn
            if (o instanceof Course.Lesson) {
                Course.Lesson l = (Course.Lesson) o;
                done = !l.alphabet && Course.done(l, best);
                isNext = l == next;
                Integer pct = best.get(l.id);
                icon = done ? R.drawable.ic_check : 0;
                v.tvBadge.setText(l.alphabet ? "A" : l.id.substring(l.id.indexOf('-') + 1));
                v.tvTitle.setText(l.title);
                v.tvGoal.setText(l.goal);
                status = l.alphabet ? "Luyện chữ cái với camera · tùy chọn"
                        : done ? "Hoàn thành" + (pct != null ? " · " + pct + "%" : "")
                        : isNext ? "Học tiếp · " + l.codes.size() + " ký hiệu"
                        : l.codes.size() + " ký hiệu" + (pct != null ? " · lần trước " + pct + "%" : "");
                v.card.setOnClickListener(x -> {
                    if (l.alphabet) startActivity(com.signbridge.ui.translate.AlphabetActivity.intent(requireContext()));
                    else Motion.openFrom(x, LessonActivity.intent(requireContext(), l.id));
                });
            } else {
                String id = (String) o;
                Course.Level lv = Course.level(id);
                Integer pct = best.get(id);
                done = pct != null && pct >= Course.PASS_PERCENT;
                isNext = false;
                icon = done ? R.drawable.ic_check : R.drawable.ic_quiz;
                v.tvTitle.setText("Kiểm tra cuối cấp " + lv.number);
                v.tvGoal.setText("Đạt " + Course.PASS_PERCENT + "% là qua cả cấp – đã biết rồi thì làm luôn để học vượt");
                status = done ? "Đã qua · " + pct + "%" : pct != null ? "Lần trước " + pct + "%" : "Chưa làm";
                v.card.setOnClickListener(x -> startActivity(QuizActivity.course(requireContext(), id)));
            }
            v.tvStatus.setText(status);
            int bgAttr = done ? com.google.android.material.R.attr.colorSecondaryContainer
                    : isNext ? androidx.appcompat.R.attr.colorPrimary
                    : com.google.android.material.R.attr.colorSurfaceContainerHigh;
            int fgAttr = done ? com.google.android.material.R.attr.colorOnSecondaryContainer
                    : isNext ? com.google.android.material.R.attr.colorOnPrimary
                    : com.google.android.material.R.attr.colorOnSurfaceVariant;
            int fg = MaterialColors.getColor(v.badge, fgAttr);
            v.badge.setBackgroundTintList(android.content.res.ColorStateList.valueOf(MaterialColors.getColor(v.badge, bgAttr)));
            v.tvBadge.setTextColor(fg);
            v.tvBadge.setVisibility(icon == 0 ? View.VISIBLE : View.GONE);
            v.ivBadge.setVisibility(icon == 0 ? View.GONE : View.VISIBLE);
            if (icon != 0) {
                v.ivBadge.setImageResource(icon);
                v.ivBadge.setImageTintList(android.content.res.ColorStateList.valueOf(fg));
            }
            v.tvStatus.setTextColor(MaterialColors.getColor(v.tvStatus, done ? com.google.android.material.R.attr.colorSecondary
                    : isNext ? androidx.appcompat.R.attr.colorPrimary : com.google.android.material.R.attr.colorOnSurfaceVariant));
            v.card.setContentDescription(v.tvTitle.getText() + ". " + v.tvGoal.getText() + ". " + status);
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }
    }
}
