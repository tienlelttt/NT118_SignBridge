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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Pipeline on-device: CameraX → MediaPipe Hand Landmarker (2 tay × 21 điểm) + Pose Landmarker (thân trên)
 * → một hàng landmark VSL (xem {@link VslLandmarks}) cho bộ tách ký hiệu và mô hình chuỗi.
 * Mọi xử lý chạy trên một luồng nền; cờ isProcessing bỏ khung mới khi khung trước chưa xong để giao diện mượt.
 * Ảnh đưa vào MediaPipe được xoay đúng chiều và lật gương với camera trước (khớp khung xem trước);
 * hàng VSL được lật lại về ảnh KHÔNG gương giống dữ liệu huấn luyện.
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
        public long inferenceMs;
    }

    public interface Listener {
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
    private HandLandmarker hands;
    private PoseLandmarker pose;
    private ProcessCameraProvider provider;
    private long lastTs;

    public HandTracker(Context context, LifecycleOwner owner, PreviewView previewView, Listener listener) {
        this.context = context.getApplicationContext();
        this.owner = owner;
        this.previewView = previewView;
        this.listener = listener;
        previewView.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        executor.execute(this::initModels);
    }

    private void initModels() {
        try {
            hands = HandLandmarker.createFromOptions(context, HandLandmarker.HandLandmarkerOptions.builder()
                    .setBaseOptions(BaseOptions.builder().setModelAssetPath("hand_landmarker.task")
                            .setDelegate(Delegate.CPU).build())
                    .setRunningMode(RunningMode.VIDEO)
                    .setNumHands(2)
                    .setMinHandDetectionConfidence(0.5f)
                    .setMinHandPresenceConfidence(0.5f)
                    .setMinTrackingConfidence(0.5f)
                    .build());
            pose = PoseLandmarker.createFromOptions(context, PoseLandmarker.PoseLandmarkerOptions.builder()
                    .setBaseOptions(BaseOptions.builder().setModelAssetPath("pose_landmarker_lite.task")
                            .setDelegate(Delegate.CPU).build())
                    .setRunningMode(RunningMode.VIDEO)
                    .setNumPoses(1)
                    .build());
        } catch (Throwable e) { // UnsatisfiedLinkError trên CPU không hỗ trợ (vd. emulator x86_64)
            Log.e(TAG, "init", e);
            String msg = e instanceof LinkageError // lần đầu UnsatisfiedLinkError, các lần sau NoClassDefFoundError
                    ? "Thiết bị không hỗ trợ nhận dạng ký hiệu (cần điện thoại ARM)" : "Không tải được mô hình AI";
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
        if (closed || hands == null || pose == null || !isProcessing.compareAndSet(false, true)) {
            image.close();
            return;
        }
        try {
            long t0 = SystemClock.uptimeMillis();
            Bitmap raw = image.toBitmap();
            Matrix m = new Matrix();
            m.postRotate(image.getImageInfo().getRotationDegrees());
            boolean mirrored = front;
            if (mirrored) m.postScale(-1f, 1f); // khớp với khung xem trước camera trước (đã lật gương)
            Bitmap bmp = Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), raw.getHeight(), m, true);
            long ts = Math.max(lastTs + 1, t0);
            lastTs = ts;
            MPImage mp = new BitmapImageBuilder(bmp).build();
            HandLandmarkerResult hr = hands.detectForVideo(mp, ts);
            PoseLandmarkerResult pr = pose.detectForVideo(mp, ts);

            Result r = new Result();
            r.imageWidth = bmp.getWidth();
            r.imageHeight = bmp.getHeight();
            List<float[][]> unmirrored = new ArrayList<>();
            for (List<NormalizedLandmark> lm : hr.landmarks()) {
                float[][] view = new float[21][3], data = new float[21][3];
                for (int i = 0; i < 21; i++) {
                    NormalizedLandmark p = lm.get(i);
                    view[i][0] = p.x();
                    view[i][1] = p.y();
                    data[i][0] = mirrored ? 1f - p.x() : p.x();
                    data[i][1] = p.y();
                    data[i][2] = p.z();
                }
                r.hands.add(view);
                unmirrored.add(data);
            }
            float[][] pose33 = null;
            if (!pr.landmarks().isEmpty()) {
                List<NormalizedLandmark> lm = pr.landmarks().get(0);
                pose33 = new float[lm.size()][2];
                for (int i = 0; i < lm.size(); i++) {
                    pose33[i][0] = mirrored ? 1f - lm.get(i).x() : lm.get(i).x();
                    pose33[i][1] = lm.get(i).y();
                }
            }
            r.vslRow = VslLandmarks.row(unmirrored, pose33, bmp.getWidth() / (float) bmp.getHeight());
            r.hasHand = !unmirrored.isEmpty();
            r.inferenceMs = SystemClock.uptimeMillis() - t0;
            if (bmp != raw) bmp.recycle();
            if (!closed) ContextCompat.getMainExecutor(context).execute(() -> {
                if (!closed) listener.onHandResult(r);
            });
        } catch (Exception e) {
            Log.e(TAG, "analyze", e);
        } finally {
            image.close();
            isProcessing.set(false);
        }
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
        closed = true;
        if (provider != null) provider.unbindAll();
        executor.execute(() -> {
            if (hands != null) hands.close();
            if (pose != null) pose.close();
        });
        executor.shutdown();
    }
}
