package com.signbridge.ml;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.SystemClock;
import android.util.Log;
import android.util.Size;

import androidx.annotation.Nullable;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.core.resolutionselector.AspectRatioStrategy;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.core.Delegate;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker;
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult;
import com.signbridge.BuildConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Pipeline on-device: CameraX → MediaPipe Hand Landmarker (2 tay × 21 điểm) + Pose Landmarker (thân trên)
 * → một hàng landmark VSL (xem {@link VslLandmarks}) cho bộ tách ký hiệu và mô hình chuỗi.
 * Mọi xử lý chạy trên một luồng nền; cờ isProcessing bỏ khung mới khi khung trước chưa xong để giao diện mượt.
 * Ảnh đưa vào MediaPipe chỉ xoay đúng chiều, KHÔNG lật gương, giống dữ liệu huấn luyện.
 * Chỉ tọa độ vẽ đè được lật với camera trước; giữ nguyên trái/phải của Pose và các tay cho mô hình VSL.
 */
public class HandTracker {
    private static final String TAG = "HandTracker";

    public static class Result {
        /** Điểm các bàn tay (x, y chuẩn hoá 0..1 theo ảnh đã xoay/lật khớp khung xem trước) để vẽ đè. */
        public final List<float[][]> hands = new ArrayList<>();
        public int imageWidth, imageHeight;
        /** Hàng 53×3 cho mô hình VSL (NaN = không thấy). */
        public float[][] vslRow;
        public boolean hasHand;
        /** Thời gian dò tay; khớp có thể vẽ ngay mà không chờ Pose. */
        public long handInferenceMs;
        public long timestampMs;
        public long inferenceMs;
    }

    public interface Listener {
        /** Khớp để vẽ ngay sau bước dò tay, trước bước Pose và phân đoạn. Gọi trên luồng chính. */
        default void onHandPreview(Result result) {}

        /** Gọi trên luồng chính cho MỌI khung đã xử lý (kể cả không thấy tay: hasHand = false). */
        void onHandResult(Result result);

        void onTrackerError(String message);
    }

    private final Context context;
    private final LifecycleOwner owner;
    private final PreviewView previewView;
    private final Listener listener;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final AtomicBoolean isProcessing = new AtomicBoolean(false);
    private volatile boolean front = true;
    private volatile boolean closed;
    private volatile boolean poseEnabled = true;
    // Dùng chung cả app: nạp ~13 MB mô hình một lần thay vì mỗi lần mở lại màn camera (đổi tab, luyện tập).
    private static final Object MODELS = new Object();
    private static volatile HandLandmarker hands;
    private static volatile PoseLandmarker pose;
    private static long lastTs; // MediaPipe VIDEO cần timestamp tăng dần trên cùng một instance
    private ProcessCameraProvider provider;
    private long lastWordHandAtMs = -1;
    private int debugFrames;
    private boolean frameErrorReported;

    public HandTracker(Context context, LifecycleOwner owner, PreviewView previewView, Listener listener) {
        this.context = context.getApplicationContext();
        this.owner = owner;
        this.previewView = previewView;
        this.listener = listener;
        previewView.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        executor.execute(this::initModels);
    }

    /** Nạp sẵn mô hình trên luồng nền lúc mở app để màn camera mở nhanh. */
    public static void warmUp(Context context) {
        try {
            ensureModels(context.getApplicationContext());
        } catch (Exception | LinkageError e) {
            Log.w(TAG, "warmUp", e); // màn camera sẽ thử lại và báo lỗi cho người dùng
        }
    }

    private static void ensureModels(Context context) {
        synchronized (MODELS) {
            if (hands == null) hands = HandLandmarker.createFromOptions(context, HandLandmarker.HandLandmarkerOptions.builder()
                    .setBaseOptions(BaseOptions.builder().setModelAssetPath("hand_landmarker.task")
                            .setDelegate(Delegate.CPU).build())
                    .setRunningMode(RunningMode.VIDEO)
                    .setNumHands(2)
                    .setMinHandDetectionConfidence(0.5f)
                    .setMinHandPresenceConfidence(0.5f)
                    .setMinTrackingConfidence(0.5f)
                    .build());
            if (pose == null) pose = PoseLandmarker.createFromOptions(context, PoseLandmarker.PoseLandmarkerOptions.builder()
                    .setBaseOptions(BaseOptions.builder().setModelAssetPath("pose_landmarker_lite.task")
                            .setDelegate(Delegate.CPU).build())
                    .setRunningMode(RunningMode.VIDEO)
                    .setNumPoses(1)
                    .build());
        }
    }

    private void initModels() {
        try {
            ensureModels(context);
        } catch (Exception | LinkageError e) {
            Log.e(TAG, "init", e);
            String msg = e instanceof LinkageError
                    ? "Không tải được thư viện nhận dạng ký hiệu" : "Không tải được mô hình AI";
            ContextCompat.getMainExecutor(context).execute(() -> {
                if (!closed) listener.onTrackerError(msg);
            });
        }
    }

    public void start() {
        ListenableFuture<ProcessCameraProvider> f = ProcessCameraProvider.getInstance(context);
        f.addListener(() -> {
            try {
                provider = f.get();
                bind();
            } catch (Exception e) {
                listener.onTrackerError("Không mở được camera");
            }
        }, ContextCompat.getMainExecutor(context));
    }

    public void switchCamera() {
        front = !front;
        if (provider != null) bind();
    }

    /** Chế độ đánh vần chỉ cần bàn tay; không chờ suy luận thân người trên từng khung. */
    public void setPoseEnabled(boolean enabled) { poseEnabled = enabled; }

    private void bind() {
        if (closed) return;
        ResolutionSelector previewRes = new ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY).build();
        ResolutionSelector analysisRes = new ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(new ResolutionStrategy(new Size(640, 480),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
                .build();
        Preview preview = new Preview.Builder().setResolutionSelector(previewRes).build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());
        ImageAnalysis analysis = new ImageAnalysis.Builder()
                .setResolutionSelector(analysisRes)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .setOutputImageRotationEnabled(true) // CameraX xoay bằng native, khỏi xoay Bitmap bằng Java mỗi khung
                .build();
        analysis.setAnalyzer(executor, this::analyze);
        CameraSelector selector = front ? CameraSelector.DEFAULT_FRONT_CAMERA : CameraSelector.DEFAULT_BACK_CAMERA;
        try {
            if (!provider.hasCamera(selector)) {
                front = !front;
                selector = front ? CameraSelector.DEFAULT_FRONT_CAMERA : CameraSelector.DEFAULT_BACK_CAMERA;
            }
            provider.unbindAll();
            provider.bindToLifecycle(owner, selector, preview, analysis);
        } catch (Exception e) {
            Log.e(TAG, "bind", e);
            listener.onTrackerError("Không mở được camera");
        }
    }

    private void analyze(ImageProxy image) {
        boolean usePose = poseEnabled;
        if (closed || hands == null || (usePose && pose == null) || !isProcessing.compareAndSet(false, true)) {
            image.close();
            return;
        }
        Bitmap raw = null, bmp = null;
        try {
            long t0 = SystemClock.uptimeMillis();
            raw = image.toBitmap();
            int rotation = image.getImageInfo().getRotationDegrees();
            boolean mirroredPreview = front;
            if (rotation == 0) bmp = raw;
            else {
                Matrix m = new Matrix();
                m.postRotate(rotation);
                bmp = Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), raw.getHeight(), m, false);
            }
            // Native graph có thể còn giữ packet ảnh. Không recycle Bitmap đã chuyển vào task.
            MPImage mp = new BitmapImageBuilder(bmp).build();
            HandLandmarkerResult hr;
            long ts;
            synchronized (MODELS) {
                ts = lastTs = Math.max(lastTs + 1, t0);
                hr = hands.detectForVideo(mp, ts);
            }

            List<float[][]> modelHands = new ArrayList<>();
            for (List<NormalizedLandmark> lm : hr.landmarks()) {
                float[][] data = new float[21][3];
                for (int i = 0; i < 21; i++) {
                    NormalizedLandmark p = lm.get(i);
                    data[i][0] = p.x();
                    data[i][1] = p.y();
                    data[i][2] = p.z();
                }
                modelHands.add(data);
            }
            Result r = frameResult(modelHands, null, bmp.getWidth(), bmp.getHeight(), mirroredPreview);
            r.timestampMs = t0;
            r.handInferenceMs = SystemClock.uptimeMillis() - t0;
            ContextCompat.getMainExecutor(context).execute(() -> {
                if (!closed) listener.onHandPreview(r);
            });

            if (usePose && r.hasHand) lastWordHandAtMs = t0;
            // Giữ Pose khi tay mất dấu thoáng qua giữa một ký hiệu, bỏ qua khi đang chờ ra dấu.
            if (usePose && lastWordHandAtMs >= 0 && t0 - lastWordHandAtMs <= VslSegmenter.END_MISSING_MS) {
                PoseLandmarkerResult pr;
                synchronized (MODELS) {
                    pr = pose.detectForVideo(mp, ts);
                }
                if (!pr.landmarks().isEmpty()) {
                    List<NormalizedLandmark> lm = pr.landmarks().get(0);
                    float[][] pose33 = new float[lm.size()][2];
                    for (int i = 0; i < lm.size(); i++) {
                        pose33[i][0] = lm.get(i).x();
                        pose33[i][1] = lm.get(i).y();
                    }
                    r.vslRow = VslLandmarks.row(modelHands, pose33, bmp.getWidth() / (float) bmp.getHeight());
                }
            }
            r.inferenceMs = SystemClock.uptimeMillis() - t0;
            if (BuildConfig.DEBUG && ++debugFrames % 30 == 0) {
                Log.d(TAG, "mode=" + (usePose ? "words" : "spelling") + " hand=" + r.hasHand
                        + " handMs=" + r.handInferenceMs + " totalMs=" + r.inferenceMs);
            }
            frameErrorReported = false;
            if (!closed) ContextCompat.getMainExecutor(context).execute(() -> {
                if (!closed) listener.onHandResult(r);
            });
        } catch (Exception e) {
            Log.e(TAG, "analyze", e);
            if (!frameErrorReported) {
                frameErrorReported = true;
                ContextCompat.getMainExecutor(context).execute(() -> {
                    if (!closed) listener.onTrackerError("Không xử lý được ảnh camera. Hãy mở lại camera.");
                });
            }
        } finally {
            // Bản thô riêng biệt chưa được đưa vào MediaPipe có thể giải phóng ngay.
            if (raw != null && raw != bmp && !raw.isRecycled()) raw.recycle();
            image.close();
            isProcessing.set(false);
        }
    }

    /**
     * Landmark từ ảnh không gương: chỉ bản sao dùng vẽ đè được lật theo khung xem trước.
     * Không lật ảnh trước Pose rồi chỉ đảo x: cách đó giữ sai danh tính các khớp trái/phải khi đưa vào mô hình.
     */
    static Result frameResult(List<float[][]> modelHands, @Nullable float[][] pose33,
                              int width, int height, boolean mirroredPreview) {
        Result r = new Result();
        r.imageWidth = width;
        r.imageHeight = height;
        r.vslRow = VslLandmarks.row(modelHands, pose33, width / (float) height);
        r.hasHand = !modelHands.isEmpty();
        for (float[][] data : modelHands) {
            float[][] view = new float[data.length][3];
            for (int i = 0; i < data.length; i++) {
                view[i][0] = mirroredPreview ? 1f - data[i][0] : data[i][0];
                view[i][1] = data[i][1];
                view[i][2] = data[i][2];
            }
            r.hands.add(view);
        }
        return r;
    }

    /** Chạy một tác vụ nặng (vd. mô hình VSL) trên cùng luồng nền với MediaPipe, không chặn giao diện. */
    public void runInBackground(Runnable r) {
        if (closed) return;
        try {
            executor.execute(r);
        } catch (java.util.concurrent.RejectedExecutionException ignored) { // vừa đóng màn hình: bỏ qua
        }
    }

    public void close() {
        if (closed) return;
        closed = true;
        if (provider != null) provider.unbindAll();
        executor.shutdown(); // mô hình dùng chung giữ lại cho lần mở camera sau

    }
}
