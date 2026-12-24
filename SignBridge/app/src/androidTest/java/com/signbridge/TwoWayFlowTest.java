package com.signbridge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.content.Context;
import android.content.Intent;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import com.signbridge.data.DbHelper;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Luồng nghiệp vụ hai chiều trên giao diện thật (không cần camera/micro nên chạy được trên emulator):
 * người nghe gõ → phụ đề; người khiếm thính gõ / chọn từ → chữ lớn cho người nghe;
 * lưu khi chưa đăng nhập → yêu cầu đăng nhập, phiên dịch vẫn dùng được.
 */
@RunWith(AndroidJUnit4.class)
public class TwoWayFlowTest {
    private static final long WAIT = 20000;
    private static final String PKG = "com.signbridge";
    private UiDevice d;

    @Before
    public void launch() {
        Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
        InstrumentationRegistry.getInstrumentation().getUiAutomation().grantRuntimePermission(PKG, Manifest.permission.CAMERA);
        InstrumentationRegistry.getInstrumentation().getUiAutomation().grantRuntimePermission(PKG, Manifest.permission.RECORD_AUDIO);
        DbHelper.get(c).clearDraft();
        d = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        open(c);
    }

    private void open(Context c) {
        Intent i = c.getPackageManager().getLaunchIntentForPackage(PKG);
        assertNotNull(i);
        c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
        assertTrue(d.wait(Until.hasObject(By.pkg(PKG).depth(0)), WAIT));
        UiObject2 nav = d.wait(Until.findObject(By.text("Phiên dịch")), WAIT);
        if (nav != null) nav.click();
    }

    private UiObject2 find(androidx.test.uiautomator.BySelector s) {
        UiObject2 o = d.wait(Until.findObject(s), WAIT);
        assertNotNull("không thấy " + s, o);
        return o;
    }

    private void typeInDialog(String text) {
        UiObject2 field = find(By.clazz("android.widget.EditText").pkg(PKG));
        field.setText(text);
        find(By.text("Xong")).click();
    }

    @Test
    public void hearingTypesAndDeafSeesSubtitle() {
        find(By.desc("Gõ chữ thay vì nói")).click();
        typeInDialog("Em đi bác sĩ chưa?");
        assertNotNull("phụ đề cho người khiếm thính", d.wait(Until.findObject(By.res(PKG, "tvForDeaf")
                .textContains("bác sĩ")), WAIT));
    }

    @Test
    public void deafTypesAndHearingSeesBigText() {
        find(By.desc("Gõ chữ để đọc to")).click();
        typeInDialog("Tôi cần gặp bác sĩ");
        assertNotNull(d.wait(Until.findObject(By.res(PKG, "tvForHearing").text("Tôi cần gặp bác sĩ")), WAIT));
    }

    /** Đổi tab thì câu đang nói còn nguyên; mở lại app thì không hiện câu cũ nhưng nháp vẫn còn để lưu. */
    @Test
    public void reopeningHidesOldSentenceButKeepsDraft() {
        Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
        find(By.desc("Gõ chữ để đọc to")).click();
        typeInDialog("Tôi cần gặp bác sĩ");
        find(By.res(PKG, "tvForHearing").text("Tôi cần gặp bác sĩ"));
        find(By.text("Học")).click();
        d.wait(Until.gone(By.res(PKG, "tvForHearing")), WAIT);
        find(By.text("Phiên dịch")).click();
        find(By.res(PKG, "tvForHearing").text("Tôi cần gặp bác sĩ"));

        open(c);
        find(By.res(PKG, "tvForHearing").text(c.getString(R.string.translate_hearing_hint)));
        assertEquals("Tôi cần gặp bác sĩ", DbHelper.get(c).getDraft().get(0).text);
    }

    @Test
    public void suggestionChipComposesSentence() {
        UiObject2 chip = find(By.res(PKG, "chipSuggest")).getChildren().get(0);
        String word = chip.getText();
        chip.click();
        find(By.text("Ghép câu & đọc to")).click();
        assertNotNull(d.wait(Until.findObject(By.res(PKG, "tvForHearing").textStartsWith(
                word.substring(0, 1).toUpperCase(new java.util.Locale("vi")))), WAIT));
    }

    /** Danh sách 29 chữ không được đẩy nút ra khỏi hộp thoại. */
    @Test
    public void alphabetPracticeOpensFromLongDialog() {
        find(By.text("Đánh vần")).click();
        find(By.desc("Mẫu 29 chữ cái VSL")).click();
        find(By.text("Luyện bảng chữ cái")).click();
        find(By.res(PKG, "btnCapture"));
    }

    @Test
    public void savingWithoutAccountAsksToSignIn() {
        find(By.desc("Gõ chữ để đọc to")).click();
        typeInDialog("Xin chào");
        find(By.desc("Lưu hội thoại")).click();
        UiObject2 title = d.wait(Until.findObject(By.textStartsWith("Cần đăng nhập")), WAIT);
        if (title == null) title = d.wait(Until.findObject(By.textStartsWith("Chưa thể đăng nhập")), WAIT);
        assertNotNull("chưa đăng nhập thì không được lưu lịch sử", title);
    }
}
