package com.signbridge;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.content.Context;
import android.os.Build;

import androidx.preference.PreferenceManager;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Map;

/** Thông báo video mới hiện trên máy và chạm vào thì mở thẳng Học → Bài giảng. */
@RunWith(AndroidJUnit4.class)
public class NewsDeviceTest {
    @Test
    public void lectureNotificationOpensLectures() {
        Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
        if (Build.VERSION.SDK_INT >= 33) InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .grantRuntimePermission("com.signbridge", Manifest.permission.POST_NOTIFICATIONS);
        PreferenceManager.getDefaultSharedPreferences(c).edit().putBoolean("onboarded", true).commit(); // bỏ qua màn giới thiệu
        UiDevice d = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        News.show(c, Map.of("kind", "lecture", "title", "Video mới: Chào hỏi", "body", "Mở app để xem"));
        d.openNotification();
        UiObject2 n = d.wait(Until.findObject(By.text("Video mới: Chào hỏi")), 10000);
        assertNotNull("thông báo phải hiện", n);
        n.click();
        UiObject2 tab = d.wait(Until.findObject(By.res("com.signbridge", "btnModeLecture")), 20000);
        assertNotNull("phải mở tab Học", tab);
        assertTrue("phải chọn sẵn Bài giảng", tab.wait(Until.checked(true), 5000));
    }
}
