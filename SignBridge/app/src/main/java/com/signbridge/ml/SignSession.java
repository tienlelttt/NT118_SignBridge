package com.signbridge.ml;

import android.content.Context;
import android.util.Log;

import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import com.signbridge.data.DbHelper;

import java.io.IOException;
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
    }

    private static VslClassifier sharedClassifier;
    private final Context context;
    private final HandTracker tracker;
    private final VslSegmenter segmenter = new VslSegmenter();
    private final Listener listener;
    private final int topK;
    private volatile boolean closed;

    public SignSession(Context c, LifecycleOwner owner, PreviewView preview, int topK, Listener listener) {
        this.context = c.getApplicationContext();
        this.listener = listener;
        this.topK = topK;
        tracker = new HandTracker(c, owner, preview, this);
        tracker.runInBackground(() -> {
            try {
                classifier(context).setCustom(loadCustom(context));
            } catch (IOException e) {
                Log.e("SignSession", "model", e);
                post(() -> listener.onSessionError("Không tải được mô hình ký hiệu"));
            }
        });
        tracker.start();
    }

    /** Mô hình dùng chung cả app (nạp một lần, ~2 MB). */
    public static synchronized VslClassifier classifier(Context c) throws IOException {
        if (sharedClassifier == null) sharedClassifier = new VslClassifier(c.getApplicationContext());
        return sharedClassifier;
    }

    /** Nguyên mẫu (embedding trung bình) của các ký hiệu người dùng đã tự dạy. */
    public static Map<String, float[]> loadCustom(Context c) {
        Map<String, float[]> out = new HashMap<>();
        for (Map.Entry<String, List<float[]>> e : DbHelper.get(c).getCustomSamples().entrySet())
            out.put(e.getKey(), VslClassifier.prototype(e.getValue()));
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
        tracker.switchCamera();
    }

    /** Bỏ ký hiệu đang ra dở (vd. khi chuyển bước luyện tập). */
    public void resetSegment() {
        segmenter.reset();
    }

    @Override
    public void onHandResult(HandTracker.Result r) {
        if (closed) return;
        List<float[][]> seg = segmenter.feed(r.vslRow);
        listener.onFrame(r, segmenter.inProgress() ? Math.max(0.05f, segmenter.progress()) : 0f);
        if (seg == null) return;
        tracker.runInBackground(() -> {
            try {
                VslClassifier.Result res = classifier(context).classify(seg, topK);
                post(() -> {
                    if (!closed) listener.onSign(res);
                });
            } catch (Exception e) {
                Log.e("SignSession", "classify", e);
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
