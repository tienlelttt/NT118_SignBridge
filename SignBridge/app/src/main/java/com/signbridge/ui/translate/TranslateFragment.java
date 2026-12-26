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
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.work.WorkInfo;
import androidx.preference.PreferenceManager;

import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.signbridge.MainActivity;
import com.signbridge.R;
import com.signbridge.ai.GeminiClient;
import com.signbridge.data.Account;
import com.signbridge.data.ConversationSave;
import com.signbridge.data.DbHelper;
import com.signbridge.data.Models.Message;
import com.signbridge.data.SignEntry;
import com.signbridge.data.SignMatcher;
import com.signbridge.data.UserRepository;
import com.signbridge.databinding.FragmentTranslateBinding;
import com.signbridge.ml.HandTracker;
import com.signbridge.ml.SignSession;
import com.signbridge.ml.VslClassifier;
import com.signbridge.ml.FingerspellingClassifier;
import com.signbridge.speech.Speaker;
import com.signbridge.speech.SpeechInput;
import com.signbridge.ui.AppSettings;
import com.signbridge.ui.Chips;
import com.signbridge.ui.Dialogs;
import com.signbridge.ui.OnboardingActivity;
import com.signbridge.ui.States;
import com.signbridge.ui.account.AuthGate;
import com.signbridge.ui.history.SettingsActivity;
import com.signbridge.widget.AlphabetGuideView;

import org.json.JSONException;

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
 * Chiều 2 (người nghe → người khiếm thính): nói (hoặc gõ) tiếng Việt → phụ đề, in đậm phần đã có ký hiệu VSL.
 * Hội thoại đang diễn ra được lưu nháp trên máy; lưu vào Nhật ký cần đăng nhập.
 */
public class TranslateFragment extends Fragment implements SignSession.Listener, SpeechInput.Listener {
    private static final String MIC_ON = "Đang nghe… nói tiếng Việt, chạm micro để dừng", MIC_OFF = "Nhấn micro và nói tiếng Việt";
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
    private LiveData<List<WorkInfo>> saveUpdates;
    private ConversationSave.Pending pendingSave;
    private GeminiClient ai;
    private SharedPreferences prefs;
    private List<SignEntry> words;
    private List<Message> messages;
    private MainActivity.Conversation conversation;
    private final Map<String, SignEntry> byCode = new HashMap<>();
    private SignMatcher matcher;
    private final Handler handler = new Handler(Looper.getMainLooper());
    /** Không tự ghép câu khi người dùng còn đang chọn từ vừa ra dấu (kết quả mô hình tới sau lúc hạ tay). */
    private final Runnable autoFinalize = () -> { if (this.candidates.isEmpty()) finalizeSentence(); };
    /** Phụ đề liên tục tạm dừng trong lúc đọc to (micro không thu lại giọng đọc), đọc xong thì nghe tiếp. */
    private final Runnable resumeCaptions = new Runnable() {
        @Override public void run() {
            if (b == null || !captioning) return;
            // Bộ nhận dạng trực tuyến có thể trả câu cuối muộn hơn nửa giây: chờ tiếp, bỏ qua là micro tắt hẳn mà nút vẫn báo đang nghe
            if (speech.isListening() || Speaker.get(requireContext()).isSpeaking()) handler.postDelayed(this, 300);
            else speech.start();
        }
    };
    private boolean signing, composing, captioning;
    private List<VslClassifier.Candidate> candidates = new ArrayList<>();
    private boolean spellingMode;
    private final FingerspellingComposer spelling = new FingerspellingComposer();
    private List<FingerspellingClassifier.Candidate> spellingCandidates = new ArrayList<>();
    private FingerspellingClassifier.Result spellingResult;
    /** Nội dung ô đánh vần ngay sau khi tự điền chữ đoán; khác đi (đã thêm chữ, dấu, từ) thì không sửa chữ đó nữa. */
    private String spellingGuessText;
    private int spellingDialogs;
    private boolean alphabetOffered;
    private boolean askedCamera;

    private final ActivityResultLauncher<String> cameraPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startCamera();
                else renderCameraState();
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
        conversation = new ViewModelProvider(requireActivity()).get(MainActivity.Conversation.class);
        conversation.restoreDraft(db);
        messages = conversation.messages;
        words = conversation.words;
        restoreLastLines();
        speech = new SpeechInput(requireContext(), this);

        b.cardsScroll.addOnLayoutChangeListener((v, l, t, r, bottom, ol, ot, or, ob) -> v.post(this::fitCards));
        applyMode();
        b.btnMode.setOnClickListener(v -> {
            prefs.edit().putBoolean("split_mode", !splitMode()).apply();
            applyMode();
            toast(splitMode()
                    ? "Chế độ chia đôi: đặt điện thoại nằm giữa hai người" : "Chế độ cầm tay");
        });
        b.btnSave.setOnClickListener(v -> saveConversation());
        b.tvSaveStatus.setOnClickListener(v -> saveConversation());
        b.btnNew.setOnClickListener(v -> newConversation());
        b.chipAi.setOnClickListener(v -> startActivity(new Intent(requireContext(), SettingsActivity.class)));
        b.btnClearLines.setOnClickListener(v -> {
            if (!messages.isEmpty()) conversation.hiddenEnd = messages.get(messages.size() - 1).id;
            clearLines();
        });
        b.fabMic.setOnClickListener(v -> toggleMic());
        b.btnReplay.setOnClickListener(v -> {
            CharSequence said = b.tvForHearing.getText();
            if (TextUtils.equals(said, getText(R.string.translate_hearing_hint))) toast("Chưa có câu nào để đọc lại");
            else Speaker.get(requireContext()).speak(said.toString());
        });
        b.btnTypeHearing.setOnClickListener(v -> Dialogs.input(requireContext(), "Người nghe gõ chữ",
                "Câu muốn nói với người khiếm thính", "", 300, text -> onHearingText(text, true)));
        b.btnTypeDeaf.setOnClickListener(v -> Dialogs.input(requireContext(), "Gõ chữ để đọc to",
                "Câu muốn nói với người nghe", "", 300, this::deliverSentence));
        b.btnFlip.setOnClickListener(v -> {
            if (session != null) session.switchCamera();
        });
        b.btnBackspace.setOnClickListener(v -> {
            if (spellingMode && !spelling.text().isEmpty()) {
                spelling.backspace(); updateSpellingDraft(); return;
            }
            if (!words.isEmpty()) words.remove(words.size() - 1);
            renderWords();
        });
        b.btnClear.setOnClickListener(v -> {
            words.clear();
            candidates.clear();
            spelling.clear(); spellingCandidates.clear(); updateSpellingDraft();
            if (session != null) { session.resetSegment(); session.continueSpelling(); }
            renderWords();
        });
        b.btnDone.setOnClickListener(v -> finalizeSentence());
        setupSpelling(state);
        renderWords();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("spelling_mode", spellingMode);
        out.putString("spelling_draft", spelling.text());
    }

    @Override
    public void onResume() {
        super.onResume();
        observeSaves();
        updateAiChip();
        renderCameraState();
        if (hasPermission(Manifest.permission.CAMERA)) startCamera(); // cả khi vừa bật quyền trong Cài đặt rồi quay lại
        else if (!askedCamera && !OnboardingActivity.needed(requireContext())) { // hỏi sau màn hướng dẫn, một lần mỗi lần mở
            askedCamera = true;
            cameraPermission.launch(Manifest.permission.CAMERA);
        }
        if (Speaker.get(requireContext()).state() == Speaker.State.NO_VIETNAMESE && b != null)
            Snackbar.make(b.getRoot(), "Máy chưa có giọng đọc tiếng Việt: người nghe sẽ không nghe được lời dịch",
                    Snackbar.LENGTH_INDEFINITE).setAction("Cài đặt", v -> Speaker.openTtsSettings(requireContext())).show();
    }

    /** Rời app thì tắt micro: nghe liên tục không được chạy ngầm. */
    @Override
    public void onStop() {
        super.onStop();
        if (captioning || speech.isListening()) {
            stopCaptions();
            speech.stop();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        if (session != null) session.close();
        session = null;
        speech.destroy();
        saveUpdates = null;
        pendingSave = null;
        b = null;
    }

    private boolean hasPermission(String p) {
        return ContextCompat.checkSelfPermission(requireContext(), p) == PackageManager.PERMISSION_GRANTED;
    }

    /** Sau một lần từ chối mà Android không còn muốn giải thích nữa = đã ngừng hỏi; chỉ còn cách mở Cài đặt. */
    private boolean deniedForever(String permission) {
        return !shouldShowRequestPermissionRationale(permission);
    }

    /** Chưa có quyền camera: nói rõ và cho nút bật, thay vì khung đen với dòng "Ra dấu trước camera". */
    private void renderCameraState() {
        if (b == null) return;
        boolean on = hasPermission(Manifest.permission.CAMERA);
        b.cardCamera.setCardBackgroundColor(on ? ContextCompat.getColor(requireContext(), R.color.camera_bg)
                : com.google.android.material.color.MaterialColors.getColor(b.cardCamera, com.google.android.material.R.attr.colorSurfaceContainerHigh));
        b.cameraOff.setVisibility(on ? View.GONE : View.VISIBLE);
        b.detectBadge.setVisibility(on ? View.VISIBLE : View.GONE);
        b.btnFlip.setVisibility(on ? View.VISIBLE : View.GONE);
        if (!on) States.action(b.cameraState, R.drawable.ic_videocam, "Cần quyền camera để nhận diện ký hiệu.\nHình ảnh chỉ xử lý trên máy.",
                "Bật camera", () -> {
                    if (deniedForever(Manifest.permission.CAMERA)) AppSettings.open(requireContext());
                    else cameraPermission.launch(Manifest.permission.CAMERA);
                });
    }

    private void startCamera() {
        if (session != null || b == null) return;
        renderCameraState();
        session = new SignSession(requireContext(), getViewLifecycleOwner(), b.previewView, 3, this);
        session.setSpellingMode(spellingMode);
        b.tvDetect.setText("Ra dấu trước camera");
    }

    private void setupSpelling(@Nullable Bundle state) {
        if (state != null) {
            spellingMode = state.getBoolean("spelling_mode", false);
            spelling.setText(state.getString("spelling_draft", ""));
        }
        b.etSpelling.setText(spelling.text());
        b.etSpelling.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            public void afterTextChanged(Editable value) {
                spelling.setText(value.toString());
                updateActions();
            }
        });
        b.recognitionModeGroup.addOnButtonCheckedListener((group, id, checked) -> {
            if (checked) setSpellingMode(id == R.id.btnSpellingMode);
        });
        b.recognitionModeGroup.check(spellingMode ? R.id.btnSpellingMode : R.id.btnWordsMode);
        b.btnCaptureLetter.setOnClickListener(v -> { if (session != null) session.finishSpellingLetter(); });
        b.btnSpellingWord.setOnClickListener(v -> commitSpellingWord());
        b.btnSpellingTone.setOnClickListener(v -> chooseSpellingTone());
        b.btnAlphabetGuide.setOnClickListener(v -> chooseAlphabetGuide());
        setSpellingMode(spellingMode);
    }

    private void setSpellingMode(boolean enabled) {
        spellingMode = enabled;
        handler.removeCallbacks(autoFinalize);
        signing = false;
        candidates.clear(); spellingCandidates.clear();
        b.spellingPanel.setVisibility(enabled ? View.VISIBLE : View.GONE);
        applyMode();
        b.btnBackspace.setContentDescription(enabled ? getString(R.string.spelling_backspace) : "Xóa từ cuối");
        if (enabled) offerAlphabet();
        if (session != null) session.setSpellingMode(enabled);
        b.tvDetect.setText(enabled ? getText(R.string.spelling_ready) : "Ra dấu trước camera");
        updateSpellingDraft();
        renderWords();
    }

    /** Lần đầu đánh vần mà chưa có mẫu cá nhân: mời luyện bảng chữ cái (bộ mẫu gốc rất ít). */
    private void offerAlphabet() {
        if (alphabetOffered) return;
        alphabetOffered = true;
        try {
            if (SignSession.spellingClassifier(requireContext()).personalCount() > 0) return;
        } catch (java.io.IOException e) {
            return;
        }
        Snackbar.make(b.getRoot(), R.string.alphabet_offer, 8000)
                .setAction(R.string.alphabet_start, v -> startActivity(AlphabetActivity.intent(requireContext()))).show();
    }

    private void updateSpellingDraft() {
        if (b == null) return;
        if (!spelling.text().contentEquals(b.etSpelling.getText() == null ? "" : b.etSpelling.getText())) {
            b.etSpelling.setText(spelling.text());
            b.etSpelling.setSelection(b.etSpelling.length());
        }
        updateActions();
    }

    private void commitSpellingWord() {
        String word = spelling.commit();
        updateSpellingDraft();
        if (!word.isEmpty()) accept(word, true);
    }

    private void acceptSpellingLetter(String letter) { acceptSpellingLetter(letter, null); }

    /** @param learnFrom khác null khi người dùng tự chọn chữ: lưu làm mẫu cá nhân, xóa chữ bằng ← thì quên mẫu đó. */
    private void acceptSpellingLetter(String letter, @Nullable FingerspellingClassifier.Result learnFrom) {
        Runnable forget = learnFrom == null ? null : () -> { if (session != null) session.forgetSpelling(letter, learnFrom); };
        if (!spelling.append(letter, forget)) toast("Bấm Thêm từ trước khi tiếp tục đánh vần");
        else if (learnFrom != null && session != null) session.learnSpelling(letter, learnFrom);
        spellingCandidates.clear();
        if (session != null) session.continueSpelling();
        updateSpellingDraft(); renderWords();
        b.getRoot().performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
    }

    private void chooseSpellingTone() {
        List<Integer> vowels = spelling.vowels();
        if (vowels.isEmpty()) { toast(getString(R.string.spelling_no_vowel)); return; }
        String[] names = new String[vowels.size()];
        for (int i = 0; i < names.length; i++) {
            int at = vowels.get(i);
            names[i] = spelling.text().substring(at, at + 1) + " · vị trí " + (at + 1);
        }
        showSpellingDialog(new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.spelling_tone_vowel)
                .setItems(names, (dialog, index) -> showSpellingDialog(new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.spelling_tone_mark)
                        .setItems(new String[]{"Không dấu thanh", "Sắc", "Huyền", "Hỏi", "Ngã", "Nặng"}, (d, tone) -> {
                            spelling.tone(vowels.get(index), tone); updateSpellingDraft();
                        }))));
    }

    private void showSpellingDialog(MaterialAlertDialogBuilder builder) {
        spellingDialogs++;
        if (session != null) session.setSpellingPaused(true);
        androidx.appcompat.app.AlertDialog dialog = builder.create();
        dialog.setOnDismissListener(d -> {
            spellingDialogs = Math.max(0, spellingDialogs - 1);
            if (spellingDialogs == 0 && session != null) session.setSpellingPaused(false);
        });
        dialog.show();
    }

    private void chooseAlphabetGuide() {
        String[] letters = new String[29];
        for (int i = 0; i < letters.length; i++) letters[i] = String.valueOf(FingerspellingClassifier.ALPHABET.charAt(i)).toUpperCase(Locale.ROOT);
        int personal;
        try {
            personal = SignSession.spellingClassifier(requireContext()).personalCount();
        } catch (java.io.IOException e) { personal = 0; }
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.spelling_choose_guide)
                .setPositiveButton(R.string.alphabet_title, (d, w) -> startActivity(AlphabetActivity.intent(requireContext())));
        if (personal > 0) builder.setNeutralButton(getString(R.string.spelling_clear_personal, personal), (d, w) -> {
            try {
                SignSession.clearPersonalSpelling(requireContext());
                toast(getString(R.string.spelling_personal_cleared));
            } catch (java.io.IOException e) { toast(e.getMessage()); }
        });
        showSpellingDialog(builder
                .setItems(letters, (dialog, index) -> {
                    try {
                        float[][] guide = SignSession.spellingClassifier(requireContext()).guide(
                                String.valueOf(FingerspellingClassifier.ALPHABET.charAt(index)));
                        LinearLayout panel = new LinearLayout(requireContext()); panel.setOrientation(LinearLayout.VERTICAL);
                        int padding = Math.round(16 * getResources().getDisplayMetrics().density);
                        panel.setPadding(padding, padding, padding, padding);
                        AlphabetGuideView animation = new AlphabetGuideView(requireContext(), guide);
                        panel.addView(animation, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, padding * 18));
                        TextView source = new TextView(requireContext()); source.setText(R.string.spelling_guide_source); panel.addView(source);
                        showSpellingDialog(new MaterialAlertDialogBuilder(requireContext()).setTitle(letters[index]).setView(panel)
                                .setPositiveButton("Đóng", null));
                    } catch (java.io.IOException e) { toast("Không tải được mẫu chữ cái"); }
                }));
    }

    /** Hiện lại câu cuối của mỗi bên sau khi đổi tab / màn hình bị tạo lại. Câu của lần mở app trước thì không. */
    private void restoreLastLines() {
        for (Message m : messages) {
            if (m.id <= Math.max(conversation.oldDraftEnd, conversation.hiddenEnd)) continue;
            b.btnClearLines.setVisibility(View.VISIBLE);
            if (m.fromDeaf) {
                b.tvForHearing.setText(m.text);
            } else {
                b.tvForDeaf.setText(m.text);
                b.tvForDeaf.setVisibility(View.VISIBLE);
            }
        }
    }

    /** Đưa hai phía về trống để nói câu khác. */
    private void clearLines() {
        b.tvForHearing.setText(R.string.translate_hearing_hint);
        b.tvForDeaf.setVisibility(View.GONE);
        b.tvSpeechStatus.setText(captioning ? MIC_ON : MIC_OFF);
        b.btnClearLines.setVisibility(View.GONE);
    }

    private boolean splitMode() {
        return prefs.getBoolean("split_mode", false);
    }

    /** Cầm tay: camera lớn ở trên, chữ ở dưới. Chia đôi: thẻ người nghe ở nửa trên, xoay về phía người đối diện. */
    private void applyMode() {
        boolean split = splitMode();
        b.cardHearing.setRotation(split ? 180f : 0f);
        LinearLayout.LayoutParams size = (LinearLayout.LayoutParams) b.cardHearing.getLayoutParams();
        size.weight = !split ? .6f : spellingMode ? .55f : .85f;
        b.tvForHearing.setTextSize(split ? 28 : 22); // thẻ cầm tay thấp hơn: đủ hai dòng, câu dài thì cuộn
        b.cardHearing.setLayoutParams(size);
        int at = split ? 0 : b.cardsColumn.getChildCount() - 1;
        if (b.cardsColumn.indexOfChild(b.cardHearing) != at) { // chỉ dời thẻ chữ, không đụng khung camera đang chạy
            b.cardsColumn.removeView(b.cardHearing);
            b.cardsColumn.addView(b.cardHearing, at);
        }
    }

    /** Hai thẻ lấp đầy chỗ trống, nhưng không thấp hơn mức còn đọc và bấm được (khi đó trang cuộn). */
    private void fitCards() {
        if (b == null) return;
        int height = Math.max(b.cardsScroll.getHeight(), getResources().getDimensionPixelSize(R.dimen.translate_cards_min));
        ViewGroup.LayoutParams lp = b.cardsColumn.getLayoutParams();
        if (lp.height == height) return;
        lp.height = height;
        b.cardsColumn.setLayoutParams(lp);
    }

    /** Chỉ hiện nút khi bấm vào có tác dụng, để màn hình bớt rối. */
    private void updateActions() {
        boolean draft = spellingMode && !spelling.text().trim().isEmpty(), any = !words.isEmpty() || draft;
        b.btnSpellingWord.setVisibility(draft ? View.VISIBLE : View.GONE);
        b.btnSpellingTone.setVisibility(draft ? View.VISIBLE : View.GONE);
        b.btnBackspace.setVisibility(any ? View.VISIBLE : View.GONE);
        b.btnClear.setVisibility(any ? View.VISIBLE : View.GONE);
        b.btnDone.setEnabled(any && !composing);
    }

    private void updateAiChip() {
        boolean ready = ai.isReady();
        b.chipAi.setText(ready ? "AI" : "Offline");
        b.chipAi.setContentDescription(ready ? "AI trực tuyến, mở Cài đặt" : "Đang chạy offline, mở Cài đặt");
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
        int percent = Math.round(progress * 100);
        if (b.stability.getProgress() != percent) b.stability.setProgressCompat(percent, true);
        if (spellingMode) {
            CharSequence status = getText(session != null && session.isAwaitingSpelling()
                    ? (spellingCandidates.isEmpty() ? R.string.spelling_reading : R.string.spelling_choose)
                    : progress > 0 ? R.string.spelling_recording : R.string.spelling_ready);
            if (!TextUtils.equals(b.tvDetect.getText(), status)) b.tvDetect.setText(status);
            return;
        }
        if (progress > 0) {
            if (!signing) {
                signing = true;
                handler.removeCallbacks(autoFinalize);
            }
            if (!TextUtils.equals(b.tvDetect.getText(), "Đang ghi ký hiệu…")) b.tvDetect.setText("Đang ghi ký hiệu…");
        } else if (progress == 0 && signing) { // hạ tay hoặc để tay yên trong khung
            signing = false;
            b.tvDetect.setText("Ra dấu trước camera");
            scheduleAutoFinalize();
        }
    }

    private void scheduleAutoFinalize() {
        handler.removeCallbacks(autoFinalize);
        if (prefs.getBoolean("auto_finalize", true) && !words.isEmpty()) handler.postDelayed(autoFinalize, AUTO_FINALIZE_MS);
    }

    @Override
    public void onSign(VslClassifier.Result res) {
        if (b == null || spellingMode || res.top.isEmpty()) return;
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
        if (candidates.isEmpty()) b.tvDetect.setText(R.string.word_sign_unknown);
        else b.tvDetect.setText("Chọn từ bạn vừa ra dấu");
        renderWords();
    }

    @Override
    public void onSpellingResult(FingerspellingClassifier.Result result) {
        if (b == null || !spellingMode) return;
        if (result.top.isEmpty()) {
            if (session != null) session.continueSpelling();
            toast(getString(R.string.spelling_unknown));
            b.tvDetect.setText(R.string.spelling_unknown);
        } else if (result.automatic) acceptSpellingLetter(result.top.get(0).letter);
        else {
            // Tự điền chữ khả dĩ nhất để đánh vần liền mạch; chỉ khi sai mới phải chạm chữ đúng (lượt đó được học).
            String guess = result.top.get(0).letter, before = spelling.text();
            acceptSpellingLetter(guess);
            if (!spelling.text().equals(before)) {
                spellingGuessText = spelling.text();
                spellingCandidates = new ArrayList<>(result.top.subList(1, result.top.size()));
                spellingResult = result;
            }
        }
        renderWords();
    }

    /** Thay chữ vừa tự điền bằng chữ người dùng chọn ({@code letter} null = bỏ chữ đó). */
    private void fixSpellingGuess(@Nullable String letter, FingerspellingClassifier.Result source) {
        boolean current = spelling.text().equals(spellingGuessText);
        spellingCandidates.clear();
        spellingGuessText = null;
        if (!current) { renderWords(); return; }
        spelling.backspace();
        if (letter != null) acceptSpellingLetter(letter, source);
        else { updateSpellingDraft(); renderWords(); }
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
        b.tvWordsHint.setVisibility(words.isEmpty() && !spellingMode ? View.VISIBLE : View.GONE);
        updateActions();

        b.chipSuggest.removeAllViews();
        if (spellingMode) {
            b.tvSuggestLabel.setText(R.string.spelling_fix);
            b.tvSuggestLabel.setVisibility(spellingCandidates.isEmpty() ? View.GONE : View.VISIBLE);
            FingerspellingClassifier.Result source = spellingResult;
            for (FingerspellingClassifier.Candidate candidate : spellingCandidates) {
                Chip chip = Chips.suggestion(b.chipSuggest, candidate.letter.toUpperCase(Locale.ROOT));
                chip.setOnClickListener(v -> fixSpellingGuess(candidate.letter, source));
                b.chipSuggest.addView(chip);
            }
            if (!spellingCandidates.isEmpty()) {
                // Gợi ý không có chữ đúng: chọn trong đủ 29 chữ, thay vì phải chọn một chữ sai (sẽ bị học sai).
                Chip other = Chips.suggestion(b.chipSuggest, getString(R.string.spelling_other));
                other.setOnClickListener(v -> {
                    String[] letters = new String[FingerspellingClassifier.ALPHABET.length()];
                    for (int i = 0; i < letters.length; i++)
                        letters[i] = String.valueOf(FingerspellingClassifier.ALPHABET.charAt(i)).toUpperCase(Locale.ROOT);
                    showSpellingDialog(new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.spelling_other_title)
                            .setItems(letters, (d, index) -> {
                                fixSpellingGuess(String.valueOf(FingerspellingClassifier.ALPHABET.charAt(index)), source);
                            }));
                });
                b.chipSuggest.addView(other);
                Chip skip = Chips.suggestion(b.chipSuggest, getString(R.string.spelling_skip));
                skip.setOnClickListener(v -> fixSpellingGuess(null, source));
                b.chipSuggest.addView(skip);
            }
            return;
        }
        b.tvSuggestLabel.setVisibility(View.VISIBLE);
        if (!candidates.isEmpty()) {
            b.tvSuggestLabel.setText("Bạn vừa ra dấu từ nào?");
            for (VslClassifier.Candidate cand : candidates) {
                SignEntry e = entryFor(cand.label, cand.custom);
                Chip c = Chips.suggestion(b.chipSuggest, e.phrase + " · " + Math.round(cand.score * 100) + "%");
                c.setOnClickListener(v -> {
                    accept(cand.label, cand.custom);
                    if (!signing) scheduleAutoFinalize();
                });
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
        if (b == null || composing) return;
        if (spellingMode && !spelling.text().trim().isEmpty()) commitSpellingWord();
        if (words.isEmpty()) return;
        // Chụp đúng các từ đang gửi đi: từ người dùng thêm trong lúc AI ghép câu không bị xóa mất
        List<SignEntry> sent = new ArrayList<>(words);
        List<String> glosses = new ArrayList<>();
        for (SignEntry e : sent) glosses.add(e.phrase);
        if (ai.isReady() && !spellingMode) {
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
                    if (b == null) return; // đã sang tab khác: giữ nguyên các từ để ghép lại khi quay về
                    for (SignEntry e : sent) words.remove(e);
                    b.btnDone.setText("Ghép câu & đọc to");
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
        b.btnClearLines.setVisibility(View.VISIBLE);
        b.tvForHearing.setText(sentence);
        b.tvForHearing.setAlpha(0f);
        b.tvForHearing.animate().alpha(1f).setDuration(300).start();
        addMessage(new Message(true, sentence));
        renderWords();
        if (Speaker.autoSpeak(requireContext())) {
            if (speech.isListening() || captioning) speech.stop(); // không để micro thu lại chính giọng đọc
            Speaker.get(requireContext()).speak(sentence);
            if (captioning) handler.postDelayed(resumeCaptions, 500);
        }
    }

    // ---------------- Chiều 2: Giọng nói/chữ gõ → Chữ/Ký hiệu ----------------

    private void toggleMic() {
        if (speech.isListening() || captioning) {
            stopCaptions();
            speech.stop();
            return;
        }
        if (hasPermission(Manifest.permission.RECORD_AUDIO)) startListening();
        else micPermission.launch(Manifest.permission.RECORD_AUDIO);
    }

    /** Chạm micro một lần: nghe liên tục, câu nào xong hiện câu đó, tới khi chạm lại để dừng. */
    private void startListening() {
        captioning = true;
        speech.setContinuous(true);
        Speaker.get(requireContext()).stop();
        speech.start();
    }

    private void stopCaptions() {
        captioning = false;
        speech.setContinuous(false);
        handler.removeCallbacks(resumeCaptions);
        onListening(false);
    }

    @Override
    public void onListening(boolean listening) {
        if (b == null) return;
        b.fabMic.setIconResource(listening || captioning ? R.drawable.ic_stop : R.drawable.ic_mic);
        b.fabMic.setContentDescription(listening || captioning ? "Dừng nghe" : "Nói");
        if (listening) b.tvSpeechStatus.setText(MIC_ON);
        else {
            if (!captioning && TextUtils.equals(b.tvSpeechStatus.getText(), MIC_ON)) b.tvSpeechStatus.setText(MIC_OFF);
            b.fabMic.setScaleX(1f);
            b.fabMic.setScaleY(1f);
        }
    }

    @Override
    public void onPartial(String text) {
        if (b == null) return;
        b.btnClearLines.setVisibility(View.VISIBLE);
        b.tvSpeechStatus.setText(text);
        b.tvForDeaf.setText(text); // người khiếm thính đọc được ngay khi người nghe đang nói
        b.tvForDeaf.setVisibility(View.VISIBLE);
    }

    @Override
    public void onFinal(String text) {
        onHearingText(text, false);
    }

    /** Lời người nghe (nói hoặc gõ) → phụ đề cho người khiếm thính, in đậm phần đã có ký hiệu VSL. */
    private void onHearingText(String text, boolean typed) {
        if (b == null) return;
        b.btnClearLines.setVisibility(View.VISIBLE);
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
                    highlightSigns(text, list.isEmpty() ? matcher.match(text) : list);
                }

                @Override
                public void onError(String m) {
                    highlightSigns(text, matcher.match(text));
                }
            });
        } else {
            highlightSigns(text, matcher.match(text));
        }
    }

    private void highlightSigns(String text, List<SignEntry> list) {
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
    }

    /** SpeechInput đã tự nghe lại sau im lặng/nhiễu; tới đây là lỗi thật nên dừng hẳn để nút micro đúng trạng thái. */
    @Override
    public void onError(String message) {
        stopCaptions();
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

    private void observeSaves() {
        if (saveUpdates != null) saveUpdates.removeObservers(getViewLifecycleOwner());
        String uid = Account.uid();
        pendingSave = uid == null ? null : ConversationSave.pending(requireContext(), uid);
        renderSaveStatus();
        refreshSavedDraft();
        if (uid == null) return;
        if (pendingSave != null && !pendingSave.failed && !Account.isDeletionPending(requireContext(), uid)) {
            ConversationSave.enqueue(requireContext(), pendingSave);
        }
        saveUpdates = ConversationSave.updates(requireContext(), uid);
        saveUpdates.observe(getViewLifecycleOwner(), jobs -> {
            if (b == null || !uid.equals(Account.uid())) return;
            ConversationSave.Pending previous = pendingSave;
            pendingSave = ConversationSave.pending(requireContext(), uid);
            if (previous != null && pendingSave == null) {
                refreshSavedDraft();
                b.tvSaveStatus.setVisibility(View.VISIBLE);
                b.tvSaveStatus.setText("Đã đồng bộ hội thoại");
            } else {
                renderSaveStatus();
            }
        });
    }

    private void renderSaveStatus() {
        b.tvSaveStatus.setVisibility(pendingSave == null ? View.GONE : View.VISIBLE);
        if (pendingSave != null) {
            b.tvSaveStatus.setText(pendingSave.failed ? "Lưu thất bại · Chạm để mở bản nháp và thử lại"
                    : "Chờ đồng bộ · Chạm để xem bản nháp");
        }
    }

    private void refreshSavedDraft() {
        List<Message> draft = db.getDraft();
        if (messages.size() == draft.size() && (draft.isEmpty()
                || messages.get(0).id == draft.get(0).id)) return;
        messages.clear();
        messages.addAll(draft);
        clearLines();
        restoreLastLines();
    }

    private void showPendingSave(ConversationSave.Pending pending) {
        StringBuilder preview = new StringBuilder();
        try {
            for (Message message : pending.messages()) {
                if (preview.length() > 0) preview.append('\n');
                preview.append(message.text);
            }
        } catch (JSONException e) {
            toast("Chưa mở được bản nháp");
            return;
        }
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle((pending.failed ? "Lưu thất bại · " : "Chờ đồng bộ · ") + pending.title)
                .setMessage(preview)
                .setNegativeButton("Đóng", null);
        if (pending.failed) dialog.setPositiveButton("Thử lại", (d, w) -> {
            ConversationSave.retry(requireContext(), pending);
            observeSaves();
        });
        androidx.appcompat.app.AlertDialog shown = dialog.show();
        TextView draft = shown.findViewById(android.R.id.message);
        if (draft != null) draft.setTextIsSelectable(true);
    }

    private void saveConversation() {
        if (pendingSave != null) {
            showPendingSave(pendingSave);
            return;
        }
        if (messages.isEmpty()) {
            Snackbar.make(b.getRoot(), "Chưa có nội dung hội thoại để lưu", Snackbar.LENGTH_SHORT).show();
            return;
        }
        AuthGate.require(this, "Đăng nhập để lưu hội thoại vào Nhật ký và xem lại trên những thiết bị khác.", () -> {
            if (b == null) return;
            observeSaves();
            if (pendingSave != null) {
                showPendingSave(pendingSave);
                return;
            }
            String uid = Account.uid();
            if (uid == null || Account.isDeletionPending(requireContext(), uid)) {
                toast("Không thể lưu hội thoại khi tài khoản đang được xóa");
                return;
            }
            List<Message> batch = conversation.toSave();
            if (batch.isEmpty()) return;
            Message last = batch.get(batch.size() - 1);
            String def = "Hội thoại " + new SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()).format(new Date(last.time));
            Dialogs.input(requireContext(), (last.id > conversation.oldDraftEnd ? "Lưu hội thoại (" : "Lưu hội thoại lần trước (")
                            + batch.size() + " câu)", "Tên hội thoại", def,
                    UserRepository.MAX_TITLE, title -> {
                        if (b == null || !uid.equals(Account.uid()) || messages.isEmpty()) return;
                        try {
                            pendingSave = ConversationSave.start(requireContext(), uid, title, batch);
                            renderSaveStatus();
                        } catch (JSONException | android.database.SQLException e) {
                            toast("Lưu thất bại · Nội dung vẫn còn trong nháp");
                        }
                    });
        });
    }

    private void newConversation() {
        if (messages.isEmpty() && words.isEmpty() && spelling.text().isEmpty()) return;
        new MaterialAlertDialogBuilder(requireContext(), R.style.ThemeOverlay_SB_Dialog_Danger)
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
        spellingCandidates.clear(); spelling.clear(); updateSpellingDraft();
        if (session != null) { session.resetSegment(); session.continueSpelling(); }
        db.clearDraft();
        if (b == null) return;
        clearLines();
        renderWords();
    }

    private void toast(String m) {
        if (getContext() != null) Toast.makeText(getContext(), m, Toast.LENGTH_SHORT).show();
    }
}
