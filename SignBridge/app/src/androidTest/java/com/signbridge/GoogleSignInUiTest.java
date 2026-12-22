package com.signbridge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.Until;

import com.signbridge.data.Account;
import com.signbridge.data.Cloud;
import com.signbridge.ui.account.LoginActivity;

import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Giao diện đăng nhập Google: nút, hộp xác nhận quyền riêng tư, hủy không để màn hình kẹt. Cần google-services.json thật. */
@RunWith(AndroidJUnit4.class)
public class GoogleSignInUiTest {
    private static final long WAIT_MS = 5000;
    private UiDevice device;

    @Before
    public void setUp() {
        Assume.assumeTrue("cần bản có google-services.json (Firebase thật)", Cloud.available() && !Cloud.isEmulator());
        Assume.assumeFalse("đã đăng nhập sẵn trên máy này", Account.isSignedIn());
        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
    }

    @Test
    public void googleButtonOnlyInSignInMode() {
        try (ActivityScenario<LoginActivity> s = ActivityScenario.launch(LoginActivity.intent(
                InstrumentationRegistry.getInstrumentation().getTargetContext()))) {
            int[] visibility = new int[2];
            s.onActivity(a -> {
                View google = a.findViewById(R.id.btnGoogle);
                assertNotNull(google);
                visibility[0] = google.getVisibility();
                a.findViewById(R.id.btnModeSignUp).performClick();
                visibility[1] = google.getVisibility();
            });
            assertEquals(View.VISIBLE, visibility[0]);
            assertEquals(View.GONE, visibility[1]);
        }
    }

    @Test
    public void cancellingConsentLeavesScreenUsable() {
        try (ActivityScenario<LoginActivity> s = ActivityScenario.launch(LoginActivity.intent(
                InstrumentationRegistry.getInstrumentation().getTargetContext()))) {
            s.onActivity(a -> a.findViewById(R.id.btnGoogle).performClick());
            assertTrue("hộp xác nhận phải hiện", device.wait(Until.hasObject(By.text("Đồng ý và tiếp tục")), WAIT_MS));
            device.findObject(By.text("Hủy")).click();
            device.wait(Until.gone(By.text("Đồng ý và tiếp tục")), WAIT_MS);
            boolean[] usable = new boolean[1];
            s.onActivity(a -> usable[0] = a.findViewById(R.id.btnGoogle).isEnabled()
                    && a.findViewById(R.id.btnSubmit).isEnabled());
            assertTrue("nút Google phải bật lại, không còn vòng chờ", usable[0]);
        }
    }

    @Test
    public void consentHandsOffToGoogle() {
        try (ActivityScenario<LoginActivity> s = ActivityScenario.launch(LoginActivity.intent(
                InstrumentationRegistry.getInstrumentation().getTargetContext()))) {
            s.onActivity(a -> a.findViewById(R.id.btnGoogle).performClick());
            assertTrue(device.wait(Until.hasObject(By.text("Đồng ý và tiếp tục")), WAIT_MS));
            device.findObject(By.text("Đồng ý và tiếp tục")).click();
            // Máy chưa có tài khoản Google: app báo trước (kèm lối dùng email) rồi mới mở màn của Google.
            if (device.wait(Until.hasObject(By.text("Dùng email")), WAIT_MS))
                device.findObject(By.text("Thêm tài khoản Google")).click();
            // Màn chọn tài khoản/đăng nhập là của Google Play Services, nằm ngoài app: app phải nhường màn hình.
            assertTrue("Phải chuyển sang giao diện Google", device.wait(Until.gone(By.pkg("com.signbridge")), 20000));
        }
    }
}
