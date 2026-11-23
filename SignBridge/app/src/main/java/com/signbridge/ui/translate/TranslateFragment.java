package com.signbridge.ui.translate;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.signbridge.MainActivity;
import com.signbridge.R;
import com.signbridge.ai.GeminiClient;
import com.signbridge.data.Account;
import com.signbridge.data.DbHelper;
import com.signbridge.data.Models.Message;
import com.signbridge.data.SignEntry;
import com.signbridge.data.SignMatcher;
import com.signbridge.data.UserRepository;
import com.signbridge.databinding.FragmentTranslateBinding;
import com.signbridge.ml.HandTracker;
import com.signbridge.ml.SignSession;
import com.signbridge.ml.VslClassifier;
import com.signbridge.speech.Speaker;
import com.signbridge.speech.SpeechInput;
import com.signbridge.ui.AppSettings;
import com.signbridge.ui.Chips;
import com.signbridge.ui.Dialogs;
import com.signbridge.ui.account.AuthGate;
import com.signbridge.ui.history.SettingsActivity;
import com.signbridge.widget.SignAnimationView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tab Phiên dịch: hội thoại hai chiều trên một điện thoại, không cần đăng nhập.
 * Chiều 1 (người khiếm thính → người nghe): ký hiệu VSL trước camera (hoặc gõ chữ) → từ → câu → chữ lớn + đọc to.
 * Chiều 2 (người nghe → người khiếm thính): nói (hoặc gõ) tiếng Việt → phụ đề + hình động ký hiệu VSL.
 * Hội thoại đang diễn ra được lưu nháp trên máy; lưu vào Nhật ký cần đăng nhập.
 */
public class TranslateFragment extends Fragment implements SignSession.Listener, SpeechInput.Listener {
    private static final long AUTO_FINALIZE_MS = 3500;
    /**
     * Tự nhận từ khi mô hình chắc chắn: xác suất ≥ AUTO_ACCEPT và hơn ứng viên thứ hai ≥ AUTO_MARGIN.
     * Chọn trên tập val người ký lạ (ml/vsl/out/report_bench.json): 0.7 → tự nhận 17% ký hiệu, đúng 91%;
     * còn lại hiện 3 lựa chọn (top-3 đúng 54%) để người dùng chạm.
     */
    static final float AUTO_ACCEPT = 0.7f, AUTO_MARGIN = 0.25f, MIN_CANDIDATE = 0.08f;
    /** Từ gợi ý mặc định khi chưa có lịch sử dùng: ưu tiên giao tiếp thiết yếu. */
    private static final List<String> DEFAULT_SUGGEST = Arrays.asList("giúp đỡ", "bác sĩ", "nhà vệ sinh", "nước",
            "hiểu", "không hiểu", "cấp cứu", "điện thoại", "đau", "mẹ", "bố");

    private FragmentTranslateBinding b;
    private SignSession session;
    private SpeechInput speech;
    private DbHelper db;
    private GeminiClient ai;
    private SharedPreferences prefs;
    private List<SignEntry> words;
    private List<Message> messages;
    private final Map<String, SignEntry> byCode = new HashMap<>();
    private SignMatcher matcher;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable autoFinalize = this::finalizeSentence;
    private boolean signing, composing, captioning;
    private List<SignEntry> animEntries = new ArrayList<>();
    private List<VslClassifier.Candidate> candidates = new ArrayList<>();

    private final ActivityResultLauncher<String> cameraPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startCamera();
                else if (b != null) b.tvDetect.setText(deniedForever(Manifest.permission.CAMERA)
                        ? "Cần quyền camera – chạm để mở Cài đặt" : "Cần quyền camera – chạm để cấp");
            });
    private final ActivityResultLauncher<String> micPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startListening();
                else if (b != null && deniedForever(Manifest.permission.RECORD_AUDIO))
                    Snackbar.make(b.getRoot(), "Cần quyền micro để nhận dạng giọng nói", Snackbar.LENGTH_LONG)
                            .setAction("Mở Cài đặt", v -> AppSettings.open(requireContext())).show();
                else toast("Cần quyền micro để nhận dạng giọng nói");
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        b = FragmentTranslateBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        db = DbHelper.get(requireContext());
        ai = GeminiClient.get(requireContext());
        prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
        List<SignEntry> all = db.getAllSigns();
        matcher = new SignMatcher(all);
        for (SignEntry e : all) byCode.put(e.code, e);
        MainActivity.Conversation vm = new ViewModelProvider(requireActivity()).get(MainActivity.Conversation.class);
        vm.restoreDraft(db);
        messages = vm.messages;
        words = vm.words;
        restoreLastLines();
        speech = new SpeechInput(requireContext(), this);

        applyMode();
        b.btnMode.setOnClickListener(v -> {
            prefs.edit().putBoolean("split_mode", !prefs.getBoolean("split_mode", true)).apply();
            applyMode();
            toast(prefs.getBoolean("split_mode", true)
                    ? "Chế độ chia đôi: đặt điện thoại nằm giữa hai người" : "Chế độ cầm tay");
        });
        b.btnSave.setOnClickListener(v -> saveConversation());
        b.btnNew.setOnClickListener(v -> newConversation());
        b.chipAi.setOnClickListener(v -> startActivity(new Intent(requireContext(), SettingsActivity.class)));
        b.fabMic.setOnClickListener(v -> toggleMic());
        b.fabMic.setOnLongClickListener(v -> {
            captioning = !captioning;
            speech.setContinuous(captioning);
            toast(captioning ? "Phụ đề liên tục: bật (bấm micro để dừng)" : "Phụ đề liên tục: tắt");
            if (captioning && !speech.isListening()) toggleMic();
            return true;
        });
        b.btnReplay.setOnClickListener(v -> Speaker.get(requireContext()).speak(b.tvForHearing.getText().toString()));
        b.btnTypeHearing.setOnClickListener(v -> Dialogs.input(requireContext(), "Người nghe gõ chữ",
                "Câu muốn nói với người khiếm thính", "", 300, text -> onHearingText(text, true)));
        b.btnTypeDeaf.setOnClickListener(v -> Dialogs.input(requireContext(), "Gõ chữ để đọc to",
                "Câu muốn nói với người nghe", "", 300, this::deliverSentence));
        b.btnFlip.setOnClickListener(v -> {
            if (session != null) session.switchCamera();
        });
        b.btnBackspace.setOnClickListener(v -> {
            if (!words.isEmpty()) words.remove(words.size() - 1);
            renderWords();
        });
        b.btnClear.setOnClickListener(v -> {
            words.clear();
            candidates.clear();
            renderWords();
        });
        b.btnDone.setOnClickListener(v -> finalizeSentence());
        b.detectBadge.setOnClickListener(v -> {
            if (hasPermission(Manifest.permission.CAMERA)) return;
            if (deniedForever(Manifest.permission.CAMERA)) AppSettings.open(requireContext());
            else cameraPermission.launch(Manifest.permission.CAMERA);
        });
        b.cardAnim.setOnClickListener(v -> b.signAnim.restart());
        b.signAnim.setListener(new SignAnimationView.Listener() {
            @Override
            public void onEntryChanged(int i) {
                if (b != null && i < animEntries.size()) b.tvAnimWord.setText(animEntries.get(i).phrase);
            }

            @Override
            public void onFinished() {
            }
        });
        renderWords();
        if (!hasPermission(Manifest.permission.CAMERA)) cameraPermission.launch(Manifest.permission.CAMERA);
    }

    @Override
    public void onResume() {
        super.onResume();
        updateAiChip();
        if (hasPermission(Manifest.permission.CAMERA)) startCamera(); // cả khi vừa bật quyền trong Cài đặt rồi quay lại
        if (Speaker.get(requireContext()).state() == Speaker.State.NO_VIETNAMESE && b != null)
            Snackbar.make(b.getRoot(), "Máy chưa có giọng đọc tiếng Việt: người nghe sẽ không nghe được lời dịch",
                    Snackbar.LENGTH_INDEFINITE).setAction("Cài đặt", v -> Speaker.openTtsSettings(requireContext())).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        if (session != null) session.close();
        session = null;
        speech.destroy();
        b = null;
    }

    private boolean hasPermission(String p) {
        return ContextCompat.checkSelfPermission(requireContext(), p) == PackageManager.PERMISSION_GRANTED;
    }

    /** Sau một lần từ chối mà Android không còn muốn giải thích nữa = đã ngừng hỏi; chỉ còn cách mở Cài đặt. */
    private boolean deniedForever(String permission) {
        return !shouldShowRequestPermissionRationale(permission);
    }

    private void startCamera() {
        if (session != null || b == null) return;
        session = new SignSession(requireContext(), getViewLifecycleOwner(), b.previewView, 3, this);
        b.tvDetect.setText("Ra dấu trước camera");
    }

    /** Hiện lại câu cuối của mỗi bên sau khi đổi tab / màn hình bị tạo lại / mở lại app (nháp). */
    private void restoreLastLines() {
        for (Message m : messages) {
            if (m.fromDeaf) {
                b.tvForHearing.setText(m.text);
            } else {
                b.tvForDeaf.setText(m.text);
                b.tvForDeaf.setVisibility(View.VISIBLE);
            }
        }
    }

    private void applyMode() {
        boolean split = prefs.getBoolean("split_mode", true);
        b.cardHearing.setRotation(split ? 180f : 0f);
        b.tvHearingLabel.setText(split ? "NGƯỜI NGHE (PHÍA ĐỐI DIỆN) · LỜI NGƯỜI KHIẾM THÍNH"
                : "NGƯỜI NGHE · LỜI NGƯỜI KHIẾM THÍNH");
    }

    private void updateAiChip() {
        boolean ready = ai.isReady();
        b.chipAi.setText(ready ? "AI trực tuyến" : "Offline");
        b.chipAi.setChipIconResource(ready ? R.drawable.ic_cloud_done : R.drawable.ic_cloud_off);
        b.chipAi.setChipIconTint(ContextCompat.getColorStateList(requireContext(),
                ready ? R.color.sb_secondary : R.color.sb_on_surface_variant));
    }

    private void addMessage(Message m) {
        messages.add(m);
        db.addDraft(m);
    }

    // ---------------- Chiều 1: Ký hiệu → Chữ/Giọng nói ----------------

    @Override
    public void onFrame(HandTracker.Result r, float progress) {
        if (b == null) return;
        b.overlay.setResult(r, progress > 0);
        b.stability.setProgressCompat(Math.round(progress * 100), true);
        if (progress > 0) {
            if (!signing) {
                signing = true;
                handler.removeCallbacks(autoFinalize);
            }
            b.tvDetect.setText("Đang ghi ký hiệu…");
        } else if (!r.hasHand) {
            b.tvDetect.setText("Ra dấu trước camera");
            if (signing) {
                signing = false;
                if (prefs.getBoolean("auto_finalize", true) && !words.isEmpty() && candidates.isEmpty())
                    handler.postDelayed(autoFinalize, AUTO_FINALIZE_MS);
            }
        }
    }

    @Override
    public void onSign(VslClassifier.Result res) {
        if (b == null || res.top.isEmpty()) return;
        VslClassifier.Candidate top = res.top.get(0);
        float second = res.top.size() > 1 ? res.top.get(1).score : 0f;
        boolean sure = (top.verified || top.custom) && top.score >= AUTO_ACCEPT && top.score - second >= AUTO_MARGIN;
        if (sure) {
            accept(top.label, top.custom);
            b.tvDetect.setText(entryFor(top.label, top.custom).phrase + "  " + Math.round(top.score * 100) + "%");
            return;
        }
        candidates = new ArrayList<>();
        for (VslClassifier.Candidate c : res.top) if (c.score >= MIN_CANDIDATE) candidates.add(c);
        b.tvDetect.setText(candidates.isEmpty() ? "Chưa nhận ra – hãy ra dấu lại" : "Chọn từ bạn vừa ra dấu");
        renderWords();
    }

    private SignEntry entryFor(String label, boolean custom) {
        SignEntry e = custom ? null : byCode.get(label);
        if (e == null) {
            e = new SignEntry();
            e.code = label;
            e.phrase = label;
            e.custom = true;
        }
        return e;
    }

    private void accept(String label, boolean custom) {
        SignEntry e = entryFor(label, custom);
        words.add(e);
        if (!custom) db.recordWordUse(e.code);
        candidates.clear();
        b.getRoot().performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        renderWords();
    }

    @Override
    public void onSessionError(String message) {
        toast(message);
        if (b != null) b.tvDetect.setText(message);
    }

    private void renderWords() {
        if (b == null) return;
        b.chipWords.removeAllViews();
        for (int i = 0; i < words.size(); i++) {
            int index = i;
            Chip c = new Chip(requireContext());
            c.setText(words.get(i).phrase);
            c.setTextSize(16);
            c.setCloseIconVisible(true);
            c.setCloseIconContentDescription("Xóa " + words.get(i).phrase);
            c.setChipBackgroundColorResource(R.color.sb_primary_container);
            c.setTextColor(ContextCompat.getColor(requireContext(), R.color.sb_on_primary_container));
            c.setOnCloseIconClickListener(v -> {
                if (index < words.size()) words.remove(index);
                renderWords();
            });
            b.chipWords.addView(c);
        }
        b.tvWordsHint.setVisibility(words.isEmpty() ? View.VISIBLE : View.GONE);
        b.btnDone.setEnabled(!words.isEmpty() && !composing);

        b.chipSuggest.removeAllViews();
        if (!candidates.isEmpty()) {
            b.tvSuggestLabel.setText("Bạn vừa ra dấu từ nào?");
            for (VslClassifier.Candidate cand : candidates) {
                SignEntry e = entryFor(cand.label, cand.custom);
                Chip c = Chips.suggestion(b.chipSuggest, e.phrase + " · " + Math.round(cand.score * 100) + "%");
                c.setOnClickListener(v -> accept(cand.label, cand.custom));
                b.chipSuggest.addView(c);
            }
            Chip none = Chips.suggestion(b.chipSuggest, "Không phải");
            none.setOnClickListener(v -> {
                candidates.clear();
                renderWords();
            });
            b.chipSuggest.addView(none);
        } else {
            b.tvSuggestLabel.setText("Gợi ý từ (chạm để thêm)");
            List<String> codes = new ArrayList<>(db.topWords(8));
            for (String d : DEFAULT_SUGGEST) if (codes.size() < 8 && !codes.contains(d)) codes.add(d);
            for (String code : codes) {
                SignEntry e = byCode.get(code);
                if (e == null) continue;
                Chip c = Chips.suggestion(b.chipSuggest, e.phrase);
                c.setOnClickListener(v -> {
                    handler.removeCallbacks(autoFinalize);
                    accept(e.code, false);
                });
                b.chipSuggest.addView(c);
            }
        }
        b.chipWords.post(() -> {
            if (b != null) ((View) b.chipWords.getParent()).scrollTo(b.chipWords.getWidth(), 0);
        });
    }

    private void finalizeSentence() {
        handler.removeCallbacks(autoFinalize);
        if (b == null || words.isEmpty() || composing) return;
        // Chụp đúng các từ đang gửi đi: từ người dùng thêm trong lúc AI ghép câu không bị xóa mất
        List<SignEntry> sent = new ArrayList<>(words);
        List<String> glosses = new ArrayList<>();
        for (SignEntry e : sent) glosses.add(e.phrase);
        if (ai.isReady()) {
            composing = true;
            b.btnDone.setEnabled(false);
            b.btnDone.setText("AI đang ghép câu…");
            ai.composeSentence(glosses, new GeminiClient.ResultCallback<String>() {
                @Override
                public void onResult(String s) {
                    finish(s.isEmpty() ? localCompose(glosses) : s);
                }

                @Override
                public void onError(String m) {
                    toast(m + " – dùng chế độ offline");
                    finish(localCompose(glosses));
                }

                private void finish(String sentence) {
                    composing = false;
                    for (SignEntry e : sent) words.remove(e);
                    if (b != null) b.btnDone.setText("Ghép câu & đọc to");
                    deliverSentence(sentence);
                }
            });
        } else {
            words.removeAll(sent);
            deliverSentence(localCompose(glosses));
        }
    }

    /** Ghép câu offline: nối các từ, viết hoa chữ đầu và thêm dấu câu. */
    public static String localCompose(List<String> glosses) {
        StringBuilder sb = new StringBuilder();
        for (String g : glosses) {
            String w = g.contains(" / ") ? g.substring(0, g.indexOf(" / ")) : g;
            if (sb.length() > 0) sb.append(' ').append(w.toLowerCase(new Locale("vi")));
            else sb.append(w.isEmpty() ? w : w.substring(0, 1).toUpperCase(new Locale("vi")) + w.substring(1));
        }
        String s = sb.toString().replaceAll("\\s*([?!.])\\s*", "$1 ").trim();
        return s.matches(".*[?!.]$") ? s : s + ".";
    }

    /** Lời người khiếm thính (từ ký hiệu hoặc gõ chữ) → chữ lớn cho người nghe + đọc to. */
    private void deliverSentence(String sentence) {
        if (b == null || sentence.trim().isEmpty()) return;
        b.tvForHearing.setText(sentence);
        b.tvForHearing.setAlpha(0f);
        b.tvForHearing.animate().alpha(1f).setDuration(300).start();
        addMessage(new Message(true, sentence));
        renderWords();
        if (Speaker.autoSpeak(requireContext())) {
            if (speech.isListening()) speech.stop(); // không để micro thu lại chính giọng đọc
            Speaker.get(requireContext()).speak(sentence);
        }
    }

    // ---------------- Chiều 2: Giọng nói/chữ gõ → Chữ/Ký hiệu ----------------

    private void toggleMic() {
        if (speech.isListening() || captioning) {
            captioning = false;
            speech.setContinuous(false);
            speech.stop();
            onListening(false);
            return;
        }
        if (hasPermission(Manifest.permission.RECORD_AUDIO)) startListening();
        else micPermission.launch(Manifest.permission.RECORD_AUDIO);
    }

    private void startListening() {
        Speaker.get(requireContext()).stop();
        speech.start();
    }

    @Override
    public void onListening(boolean listening) {
        if (b == null) return;
        b.fabMic.setIconResource(listening || captioning ? R.drawable.ic_stop : R.drawable.ic_mic);
        b.fabMic.setContentDescription(listening || captioning ? "Dừng nghe" : "Nói");
        if (listening) b.tvSpeechStatus.setText(captioning ? "Phụ đề liên tục… nói tiếng Việt" : "Đang nghe… hãy nói tiếng Việt");
        else {
            b.fabMic.setScaleX(1f);
            b.fabMic.setScaleY(1f);
        }
    }

    @Override
    public void onPartial(String text) {
        if (b == null) return;
        b.tvSpeechStatus.setText(text);
        b.tvForDeaf.setText(text); // người khiếm thính đọc được ngay khi người nghe đang nói
        b.tvForDeaf.setVisibility(View.VISIBLE);
    }

    @Override
    public void onFinal(String text) {
        onHearingText(text, false);
    }

    /** Lời người nghe (nói hoặc gõ) → phụ đề cho người khiếm thính + hình động ký hiệu VSL. */
    private void onHearingText(String text, boolean typed) {
        if (b == null) return;
        b.tvSpeechStatus.setText((typed ? "Đã gõ: “" : "“") + text + "”");
        b.tvForDeaf.setText(text);
        b.tvForDeaf.setVisibility(View.VISIBLE);
        b.tvForDeaf.setAlpha(0.3f);
        b.tvForDeaf.animate().alpha(1f).setDuration(350).start();
        b.getRoot().performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); // người khiếm thính "cảm" được có lời mới
        addMessage(new Message(false, text));
        if (ai.isReady()) {
            List<String> vocab = new ArrayList<>(byCode.keySet());
            ai.extractSigns(text, vocab, new GeminiClient.ResultCallback<List<String>>() {
                @Override
                public void onResult(List<String> codes) {
                    List<SignEntry> list = new ArrayList<>();
                    for (String c : codes) if (byCode.containsKey(c)) list.add(byCode.get(c));
                    playSigns(text, list.isEmpty() ? matcher.match(text) : list);
                }

                @Override
                public void onError(String m) {
                    playSigns(text, matcher.match(text));
                }
            });
        } else {
            playSigns(text, matcher.match(text));
        }
    }

    private void playSigns(String text, List<SignEntry> list) {
        if (b == null) return;
        // Tô đậm + gạch chân phần câu đã có ký hiệu, để người khiếm thính biết phần nào cần đọc chữ
        boolean[] cov = SignMatcher.coverage(text, list);
        SpannableStringBuilder sb = new SpannableStringBuilder();
        String[] parts = text.split("(?<=[^\\p{L}\\p{N}])|(?=[^\\p{L}\\p{N}])");
        int w = 0;
        for (String p : parts) {
            int start = sb.length();
            sb.append(p);
            if (!p.isEmpty() && p.matches("[\\p{L}\\p{N}]+")) {
                if (w < cov.length && cov[w]) {
                    sb.setSpan(new UnderlineSpan(), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.setSpan(new StyleSpan(Typeface.BOLD_ITALIC), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                w++;
            }
        }
        b.tvForDeaf.setText(sb);
        animEntries = list;
        if (list.isEmpty()) {
            b.cardAnim.setVisibility(View.GONE);
            return;
        }
        b.cardAnim.setVisibility(View.VISIBLE);
        b.tvAnimWord.setText(list.get(0).phrase);
        b.signAnim.play(list);
    }

    @Override
    public void onError(String message) {
        if (b != null) b.tvSpeechStatus.setText(message);
    }

    @Override
    public void onLevel(float rmsDb) {
        if (b == null) return;
        float s = 1f + Math.max(0f, Math.min(10f, rmsDb)) / 40f;
        b.fabMic.setScaleX(s);
        b.fabMic.setScaleY(s);
    }

    // ---------------- Lưu / bắt đầu hội thoại ----------------

    private void saveConversation() {
        if (messages.isEmpty()) {
            Snackbar.make(b.getRoot(), "Chưa có nội dung hội thoại để lưu", Snackbar.LENGTH_SHORT).show();
            return;
        }
        AuthGate.require(this, "Đăng nhập để lưu hội thoại vào Nhật ký (ví dụ lời dặn của bác sĩ) và xem lại trên "
                + "mọi thiết bị. Phiên dịch vẫn dùng bình thường khi chưa đăng nhập.", () -> {
            String def = "Hội thoại " + new SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()).format(new Date());
            Dialogs.input(requireContext(), "Lưu hội thoại (" + messages.size() + " câu)", "Tên hội thoại", def,
                    UserRepository.MAX_TITLE, title -> {
                        UserRepository.get().saveConversation(title, new ArrayList<>(messages));
                        clearConversation();
                        if (b != null) Snackbar.make(b.getRoot(), "Đã lưu vào Nhật ký", Snackbar.LENGTH_SHORT).show();
                    });
        });
    }

    private void newConversation() {
        if (messages.isEmpty() && words.isEmpty()) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Bắt đầu hội thoại mới?")
                .setMessage(Account.isSignedIn() ? "Nội dung chưa lưu sẽ bị xóa." : "Nội dung hiện tại sẽ bị xóa (chưa đăng nhập nên không lưu được).")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa & bắt đầu", (d, w) -> clearConversation())
                .show();
    }

    private void clearConversation() {
        messages.clear();
        words.clear();
        candidates.clear();
        db.clearDraft();
        if (b == null) return;
        b.tvForHearing.setText("Lời của người khiếm thính sẽ hiện ở đây bằng chữ lớn và được đọc to.");
        b.tvForDeaf.setVisibility(View.GONE);
        b.cardAnim.setVisibility(View.GONE);
        b.tvSpeechStatus.setText("Nhấn micro và nói tiếng Việt");
        renderWords();
    }

    private void toast(String m) {
        if (getContext() != null) Toast.makeText(getContext(), m, Toast.LENGTH_SHORT).show();
    }
}
