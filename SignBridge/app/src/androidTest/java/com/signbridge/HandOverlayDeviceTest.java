package com.signbridge;

import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.ViewGroup;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.filters.SdkSuppress;

import com.signbridge.ml.HandTracker;
import com.signbridge.widget.HandOverlayView;

import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Kiểm tra Canvas Android thật vẽ cả đường nối, không chỉ các chấm khớp. */
@RunWith(AndroidJUnit4.class)
public class HandOverlayDeviceTest {
    @Test
    @SdkSuppress(minSdkVersion = 29)
    public void drawsBonesInHardwareAcceleratedWindow() throws Exception {
        Instrumentation inst = InstrumentationRegistry.getInstrumentation();
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(inst.getTargetContext()).edit()
                .putBoolean(com.signbridge.ui.OnboardingActivity.PREF, true).commit(); // bỏ màn hướng dẫn lần đầu
        Activity activity = inst.startActivitySync(new Intent(inst.getTargetContext(), MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        HandOverlayView[] view = new HandOverlayView[1];
        int[] location = new int[2];
        CountDownLatch drawn = new CountDownLatch(1);
        ViewGroup root = (ViewGroup) activity.getWindow().getDecorView();
        inst.runOnMainSync(() -> {
            view[0] = new HandOverlayView(activity, null);
            view[0].setBackgroundColor(Color.BLACK);
            view[0].layout(100, 100, 500, 500);
            HandTracker.Result result = new HandTracker.Result();
            result.imageWidth = result.imageHeight = 400;
            float[][] hand = new float[21][3];
            for (int i = 0; i < hand.length; i++) {
                hand[i][0] = 0.15f + (i % 5) * 0.15f;
                hand[i][1] = 0.15f + (i / 5) * 0.15f;
            }
            result.hands.add(hand);
            view[0].setResult(result, true);
            root.getOverlay().add(view[0]);
            root.getViewTreeObserver().registerFrameCommitCallback(drawn::countDown);
            view[0].invalidate();
        });
        Bitmap screenshot = null;
        try {
            assertTrue("Cửa sổ chưa commit khung vẽ", drawn.await(10, TimeUnit.SECONDS));
            screenshot = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
            CountDownLatch copied = new CountDownLatch(1);
            AtomicInteger copyResult = new AtomicInteger(-1);
            Bitmap destination = screenshot;
            inst.runOnMainSync(() -> {
                view[0].getLocationInWindow(location);
                PixelCopy.request(activity.getWindow(), destination,
                        result -> { copyResult.set(result); copied.countDown(); }, new Handler(Looper.getMainLooper()));
            });
            assertTrue("PixelCopy timeout", copied.await(10, TimeUnit.SECONDS));
            org.junit.Assert.assertEquals(PixelCopy.SUCCESS, copyResult.get());
            int background = screenshot.getPixel(location[0] + 20, location[1] + 20);
            int pixel = screenshot.getPixel(location[0] + 90, location[1] + 60);
            assertTrue("Lớp kiểm tra chưa hiển thị: " + Integer.toHexString(background),
                    Color.red(background) < 10 && Color.green(background) < 10 && Color.blue(background) < 10);
            assertTrue("Không vẽ được đường nối trên cửa sổ: " + Integer.toHexString(pixel),
                    Color.red(pixel) > 150 && Color.green(pixel) > 150 && Color.blue(pixel) > 150);
        } finally {
            if (screenshot != null) screenshot.recycle();
            inst.runOnMainSync(() -> { root.getOverlay().remove(view[0]); activity.finish(); });
        }
    }

    @Test
    public void drawsBonesBetweenJointsOnAndroidCanvas() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            HandOverlayView view = new HandOverlayView(
                    InstrumentationRegistry.getInstrumentation().getTargetContext(), null);
            HandTracker.Result result = new HandTracker.Result();
            result.imageWidth = result.imageHeight = 400;
            float[][] hand = new float[21][3];
            for (int i = 0; i < hand.length; i++) {
                hand[i][0] = 0.15f + (i % 5) * 0.15f;
                hand[i][1] = 0.15f + (i / 5) * 0.15f;
            }
            result.hands.add(hand);
            view.layout(0, 0, 400, 400);
            view.setResult(result, true);
            Bitmap image = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(image);
            canvas.drawColor(Color.BLACK);
            view.draw(canvas);
            // Cạnh 0 -> 1, giữa hai chấm: phải có nét trắng.
            int pixel = image.getPixel(90, 60);
            assertTrue("Không vẽ được đường nối: " + Integer.toHexString(pixel),
                    Color.red(pixel) > 150 && Color.green(pixel) > 150 && Color.blue(pixel) > 150);
            image.recycle();
        });
    }
}
