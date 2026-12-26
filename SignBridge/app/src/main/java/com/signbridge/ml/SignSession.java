package com.signbridge.ml;

import android.content.Context;
import android.util.Log;

import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import com.signbridge.data.DbHelper;
import com.signbridge.BuildConfig;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Một phiên nhận dạng ký hiệu trước camera: HandTracker → VslSegmenter → VslClassifier (+ ký hiệu tự dạy).
 * Dùng chung cho Phiên dịch, Luyện tập và Dạy ký hiệu mới.
 */
public class SignSession implements HandTracker.Listener {
    public interface Listener {
        /** Mỗi khung: kết quả landmark + tiến độ ký hiệu đang ra dấu (0..1, 0 = chưa ra dấu). */
        void onFrame(HandTracker.Result frame, float signProgress);

        /** Một ký hiệu vừa ra dấu xong và đã được phân loại. */
        void onSign(VslClassifier.Result result);

        void onSessionError(String message);

        default void onSpellingResult(FingerspellingClassifier.Result result) {}
    }

    private static VslClassifier sharedClassifier;
    private static FingerspellingClassifier sharedSpelling;
    private final Context context;
    private final HandTracker tracker;
    private final VslSegmenter segmenter = new VslSegmenter();
    private final FingerspellingSegmenter spellingSegmenter = new FingerspellingSegmenter();
    private final Listener listener;
    private final int topK;
    private volatile boolean closed;
    private boolean spellingMode, awaitingSpelling, spellingPaused;
    private int modeGeneration;

    public SignSession(Context c, LifecycleOwner owner, PreviewView preview, int topK, Listener listener) {
        this.context = c.getApplicationContext();
        this.listener = listener;
        this.topK = topK;
        tracker = new HandTracker(c, owner, preview, this);
        tracker.runInBackground(() -> {
            try {
                classifier(context).setCustom(loadCustom(context));
            } catch (Exception e) {
                Log.e("SignSession", "model", e);
                post(() -> {
                    if (!closed) listener.onSessionError("Không tải được mô hình ký hiệu");
                });
            }
        });
        tracker.start();
    }

    /** Mô hình dùng chung cả app (nạp một lần, ~2 MB). */
    public static synchronized VslClassifier classifier(Context c) throws IOException {
        if (sharedClassifier == null) sharedClassifier = new VslClassifier(c.getApplicationContext());
        return sharedClassifier;
    }

    public static synchronized FingerspellingClassifier spellingClassifier(Context c) throws IOException {
        if (sharedSpelling == null) {
            sharedSpelling = new FingerspellingClassifier(c.getApplicationContext().getAssets().open(FingerspellingClassifier.ASSET));
            File file = personalFile(c);
            if (file.exists()) {
                try {
                    sharedSpelling.readPersonal(new FileInputStream(file));
                } catch (IOException e) {
                    Log.e("SignSession", "personal spelling", e);
                    if (!file.delete()) Log.w("SignSession", "không xóa được mẫu cá nhân hỏng");
                }
            }
        }
        return sharedSpelling;
    }

    /** Mẫu chữ cái của chính người dùng, chỉ lưu trong máy (bộ nhớ riêng của app), không gửi đi. */
    private static File personalFile(Context c) {
        return new File(c.getApplicationContext().getFilesDir(), "fingerspelling_personal.bin");
    }

    /** Người dùng xác nhận đoạn vừa ra dấu là chữ {@code letter}: lưu làm mẫu cá nhân cho lần sau. */
    public void learnSpelling(String letter, FingerspellingClassifier.Result result) {
        if (result == null || result.features == null) return;
        tracker.runInBackground(() -> {
            try {
                spellingClassifier(context).addPersonal(letter, result.features);
                savePersonal(context);
            } catch (Exception e) {
                Log.e("SignSession", "learn spelling", e);
            }
        });
    }

    /** Hoàn tác learnSpelling (cùng luồng nền nên luôn chạy sau lần học tương ứng). */
    public void forgetSpelling(String letter, FingerspellingClassifier.Result result) {
        if (result == null || result.features == null) return;
        tracker.runInBackground(() -> {
            try {
                if (spellingClassifier(context).removePersonal(letter, result.features)) savePersonal(context);
            } catch (Exception e) {
                Log.e("SignSession", "forget spelling", e);
            }
        });
    }

    public static synchronized void clearPersonalSpelling(Context c) throws IOException {
        spellingClassifier(c).clearPersonal();
        File file = personalFile(c);
        if (file.exists() && !file.delete()) throw new IOException("Không xóa được mẫu cá nhân");
    }

    private static synchronized void savePersonal(Context c) throws IOException {
        File file = personalFile(c), tmp = new File(file.getPath() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            spellingClassifier(c).writePersonal(out);
        }
        if (!tmp.renameTo(file)) throw new IOException("Không lưu được mẫu cá nhân");
    }

    public void setSpellingMode(boolean enabled) {
        spellingMode = enabled;
        modeGeneration++;
        awaitingSpelling = false;
        spellingPaused = false;
        segmenter.reset(); spellingSegmenter.reset();
        tracker.setPoseEnabled(!enabled);
    }

    public boolean isAwaitingSpelling() { return awaitingSpelling; }
    public void continueSpelling() { awaitingSpelling = false; }
    public void setSpellingPaused(boolean paused) { spellingPaused = paused; spellingSegmenter.reset(); }
    public void finishSpellingLetter() {
        if (closed || !spellingMode || awaitingSpelling) return;
        List<float[][]> captured = spellingSegmenter.finish();
        if (captured == null && !spellingSegmenter.wasTooShort())
            listener.onSessionError("Chưa thấy tay đang ra dấu để chốt. Hãy giơ tay vào khung rồi bấm lại.");
        else submitSpelling(captured);
    }

    /** Nguyên mẫu của ký hiệu nhóm ghi sẵn (builtin_signs.tsv) và ký hiệu người dùng tự dạy; trùng tên thì ưu tiên tự dạy. */
    public static Map<String, float[]> loadCustom(Context c) {
        Map<String, float[]> out = new HashMap<>();
        try (Reader r = new InputStreamReader(c.getAssets().open("builtin_signs.tsv"), StandardCharsets.UTF_8)) {
            out = readBuiltin(r);
        } catch (IOException | IllegalArgumentException e) {
            Log.e("SignSession", "builtin_signs.tsv", e);
        }
        for (Map.Entry<String, List<float[]>> e : DbHelper.get(c).getCustomSamples().entrySet())
            override(out, e.getKey(), VslClassifier.prototype(e.getValue()));
        return out;
    }

    /** Tự dạy "sos" cũng thay "SOS" có sẵn, không để hai nhãn cùng tranh một ký hiệu. */
    static void override(Map<String, float[]> signs, String label, float[] prototype) {
        signs.keySet().removeIf(label::equalsIgnoreCase);
        signs.put(label, prototype);
    }

    /** Mỗi dòng: nhãn, rồi EMB số thực, cách nhau bằng tab (sinh bởi ml/vsl/add_builtin.py). */
    static Map<String, float[]> readBuiltin(Reader in) throws IOException {
        Map<String, float[]> out = new HashMap<>();
        BufferedReader r = new BufferedReader(in);
        for (String line; (line = r.readLine()) != null; ) {
            if (line.trim().isEmpty()) continue;
            String[] p = line.split("\t");
            if (p.length != VslClassifier.EMB + 1) throw new IllegalArgumentException("sai số chiều: " + p[0]);
            float[] e = new float[VslClassifier.EMB];
            for (int i = 0; i < e.length; i++) e[i] = Float.parseFloat(p[i + 1]);
            out.put(p[0], e);
        }
        return out;
    }

    /** Gọi sau khi dạy/xóa ký hiệu tự dạy để bộ nhận dạng cập nhật ngay. */
    public static void reloadCustom(Context c) {
        new Thread(() -> {
            try {
                classifier(c).setCustom(loadCustom(c));
            } catch (IOException ignored) {
            }
        }).start();
    }

    public void switchCamera() {
        resetSegment();
        tracker.switchCamera();
    }

    /** Bỏ ký hiệu đang ra dở (vd. khi chuyển bước luyện tập). */
    public void resetSegment() {
        modeGeneration++; // kết quả phân loại đang chạy của đoạn cũ bị bỏ, không thêm chữ sau khi Xóa
        awaitingSpelling = false;
        segmenter.reset();
        spellingSegmenter.reset();
    }

    @Override
    public void onHandPreview(HandTracker.Result r) {
        if (!closed && !spellingMode) listener.onFrame(r, progress());
    }

    @Override
    public void onHandResult(HandTracker.Result r) {
        if (closed) return;
        if (spellingMode) {
            List<float[][]> captured = awaitingSpelling || spellingPaused ? null : spellingSegmenter.feed(r.vslRow, r.timestampMs);
            listener.onFrame(r, progress());
            if (captured != null) submitSpelling(captured);
            else if (!awaitingSpelling && !spellingPaused && spellingSegmenter.wasTooShort())
                listener.onSessionError("Chữ vừa ra dấu quá ngắn. Hãy ra trọn động tác rồi hạ tay.");
            return;
        }
        List<float[][]> seg = segmenter.feed(r.vslRow, r.timestampMs);
        listener.onFrame(r, progress());
        if (seg == null) {
            if (segmenter.wasTooShort())
                listener.onSessionError("Camera chưa ghi đủ động tác. Hãy thử ra dấu chậm hơn.");
            return;
        }
        if (!VslLandmarks.shouldersInFrame(seg)) {
            listener.onSessionError("Camera chưa thấy hai vai. Hãy lùi ra xa để thấy cả đầu, vai và ngực rồi ra dấu lại.");
            return;
        }
        final int generation = modeGeneration;
        tracker.runInBackground(() -> {
            try {
                VslClassifier.Result res = classifier(context).classify(seg, topK);
                if (BuildConfig.DEBUG) {
                    int left = 0, right = 0;
                    for (float[][] row : seg) {
                        if (!Float.isNaN(row[0][0])) left++;
                        if (!Float.isNaN(row[21][0])) right++;
                    }
                    StringBuilder summary = new StringBuilder("frames=" + seg.size() + " left=" + left + " right=" + right);
                    for (VslClassifier.Candidate c : res.top) summary.append(' ').append(c.label).append(':').append(c.score);
                    Log.d("VslSign", summary.toString());
                }
                post(() -> {
                    if (!closed && !spellingMode && generation == modeGeneration) listener.onSign(res);
                });
            } catch (Exception e) {
                Log.e("SignSession", "classify", e);
                post(() -> {
                    if (!closed && !spellingMode && generation == modeGeneration)
                        listener.onSessionError("Không nhận dạng được ký hiệu. Hãy thử lại.");
                });
            }
        });
    }

    private float progress() {
        if (spellingMode) return spellingSegmenter.inProgress() ? Math.max(.05f, spellingSegmenter.progress()) : 0;
        return segmenter.inProgress() ? Math.max(.05f, segmenter.progress()) : 0;
    }

    private void submitSpelling(List<float[][]> captured) {
        if (BuildConfig.DEBUG) Log.d("Fingerspelling", "segment frames=" + (captured == null ? 0 : captured.size())
                + " tooShort=" + spellingSegmenter.wasTooShort());
        if (captured == null) {
            if (spellingSegmenter.wasTooShort()) listener.onSessionError("Chưa ghi đủ động tác của chữ.");
            return;
        }
        awaitingSpelling = true;
        final int generation = modeGeneration;
        tracker.runInBackground(() -> {
            try {
                FingerspellingClassifier.Result result = spellingClassifier(context).classify(captured);
                if (BuildConfig.DEBUG) {
                    StringBuilder summary = new StringBuilder("auto=" + result.automatic);
                    for (FingerspellingClassifier.Candidate c : result.top)
                        summary.append(' ').append(c.letter).append(':').append(c.distance);
                    Log.d("Fingerspelling", summary.toString());
                }
                post(() -> {
                    if (!closed && spellingMode && generation == modeGeneration) listener.onSpellingResult(result);
                });
            } catch (Exception e) {
                Log.e("SignSession", "spelling", e);
                post(() -> {
                    if (!closed && generation == modeGeneration) {
                        awaitingSpelling = false;
                        listener.onSessionError("Không nhận dạng được chữ. Hãy thử lại.");
                    }
                });
            }
        });
    }

    @Override
    public void onTrackerError(String message) {
        listener.onSessionError(message);
    }

    private void post(Runnable r) {
        ContextCompat.getMainExecutor(context).execute(r);
    }

    public void close() {
        closed = true;
        tracker.close();
    }
}
