package com.signbridge;

import static org.junit.Assert.*;

import android.graphics.Bitmap;
import android.util.Log;

import androidx.camera.core.ImageInfo;
import androidx.camera.core.ImageProxy;
import androidx.camera.view.PreviewView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.signbridge.ml.HandTracker;
import com.signbridge.ml.VslLandmarks;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** MediaPipe thật, ảnh đen kiểm soát được: không dùng webcam, ảnh cá nhân hoặc dữ liệu tài khoản. */
@RunWith(AndroidJUnit4.class)
public class HandTrackerPipelineDeviceTest {
    @Test
    public void previewPrecedesPoseAndEveryFrameIsReleased() throws Exception {
        var inst = InstrumentationRegistry.getInstrumentation();
        final int count = 5;
        CountDownLatch finished = new CountDownLatch(count), drained = new CountDownLatch(1);
        List<String> events = new ArrayList<>();
        List<HandTracker.Result> results = new ArrayList<>();
        List<Bitmap> inputs = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        AtomicInteger releases = new AtomicInteger();
        HandTracker[] tracker = new HandTracker[1];
        inst.runOnMainSync(() -> tracker[0] = new HandTracker(inst.getTargetContext(),
                () -> { throw new UnsupportedOperationException("Không bind camera trong test"); },
                new PreviewView(inst.getTargetContext()), new HandTracker.Listener() {
                    public void onHandPreview(HandTracker.Result r) { events.add("preview"); }
                    public void onHandResult(HandTracker.Result r) {
                        events.add("pose"); results.add(r); finished.countDown();
                    }
                    public void onTrackerError(String message) {
                        errors.add(message);
                        while (finished.getCount() > 0) finished.countDown();
                    }
                }));
        Method analyze = HandTracker.class.getDeclaredMethod("analyze", ImageProxy.class);
        analyze.setAccessible(true);
        Field worker = HandTracker.class.getDeclaredField("executor");
        worker.setAccessible(true);
        ExecutorService executor = (ExecutorService) worker.get(tracker[0]);
        ImageInfo info = (ImageInfo) Proxy.newProxyInstance(ImageInfo.class.getClassLoader(),
                new Class[]{ImageInfo.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getRotationDegrees")) return 0;
                    throw new UnsupportedOperationException(method.getName());
                });
        try {
            for (int i = 0; i < count; i++) {
                ImageProxy image = (ImageProxy) Proxy.newProxyInstance(ImageProxy.class.getClassLoader(),
                        new Class[]{ImageProxy.class}, (proxy, method, args) -> {
                            switch (method.getName()) {
                                case "toBitmap":
                                    Bitmap buffer = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888);
                                    // Ảnh immutable + xoay 0°: createBitmap dùng lại chính ảnh này.
                                    // Kiểm tra nhánh native giữ cùng Bitmap với đầu vào, không phải bản thô riêng.
                                    Bitmap bitmap = buffer.copy(Bitmap.Config.ARGB_8888, false);
                                    buffer.recycle();
                                    inputs.add(bitmap);
                                    return bitmap;
                                case "getImageInfo": return info;
                                case "close": releases.incrementAndGet(); return null;
                                default: throw new UnsupportedOperationException(method.getName());
                            }
                        });
                tracker[0].runInBackground(() -> {
                    try { analyze.invoke(tracker[0], image); }
                    catch (Exception e) { throw new RuntimeException(e); }
                });
            }
            assertTrue("Pipeline timeout", finished.await(30, TimeUnit.SECONDS));
            tracker[0].runInBackground(drained::countDown);
            assertTrue(drained.await(5, TimeUnit.SECONDS));
            assertTrue(errors.toString(), errors.isEmpty());
            assertEquals(count, releases.get());
            assertEquals(count * 2, events.size());
            long handMs = 0, fullMs = 0;
            for (int i = 0; i < count; i++) {
                assertEquals("preview", events.get(i * 2));
                assertEquals("pose", events.get(i * 2 + 1));
                assertFalse(results.get(i).hasHand);
                assertEquals(VslLandmarks.POINTS, results.get(i).vslRow.length);
                assertTrue(results.get(i).handInferenceMs <= results.get(i).inferenceMs);
                assertFalse("Không recycle ảnh native đang có thể giữ", inputs.get(i).isRecycled());
                handMs += results.get(i).handInferenceMs;
                fullMs += results.get(i).inferenceMs;
            }
            Log.i("HandTrackerPipelineTest", "hand=" + handMs / count + "ms, full=" + fullMs / count + "ms");
        } finally {
            inst.runOnMainSync(() -> { tracker[0].close(); tracker[0].close(); });
            assertTrue("Native tasks chưa đóng", executor.awaitTermination(15, TimeUnit.SECONDS));
        }
    }
}
