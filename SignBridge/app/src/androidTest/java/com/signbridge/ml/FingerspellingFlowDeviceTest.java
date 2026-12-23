package com.signbridge.ml;

import static org.junit.Assert.*;

import android.Manifest;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.EditText;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.Until;
import com.signbridge.MainActivity;
import com.signbridge.R;
import com.signbridge.ui.translate.TranslateFragment;
import com.signbridge.widget.AlphabetGuideView;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.Arrays;

/** Tests APK packaging and prediction-to-word UI, not live-camera accuracy. */
@RunWith(AndroidJUnit4.class)
public class FingerspellingFlowDeviceTest {
    @Test public void apkContains29AnimatedGuides() throws Exception {
        Instrumentation inst = InstrumentationRegistry.getInstrumentation();
        FingerspellingClassifier model = SignSession.spellingClassifier(inst.getTargetContext());
        inst.runOnMainSync(() -> {
            for (char c : FingerspellingClassifier.ALPHABET.toCharArray()) {
                float[][] guide = model.guide(String.valueOf(c));
                assertNotNull("Missing guide " + c, guide);
                AlphabetGuideView view = new AlphabetGuideView(inst.getTargetContext(), guide);
                view.layout(0, 0, 320, 320);
                Bitmap image = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888);
                image.eraseColor(Color.WHITE);
                view.draw(new Canvas(image));
                int[] pixels = new int[320 * 320]; image.getPixels(pixels, 0, 320, 0, 0, 320, 320);
                int ink = 0;
                for (int pixel : pixels) if (pixel != Color.WHITE) ink++;
                image.recycle();
                assertTrue("No hand drawn for " + c, ink > 100);
            }
        });
    }

    @Test public void predictionsAppendWithoutSpacesAndUncertainLetterCanBeCorrected() throws Exception {
        Instrumentation inst = InstrumentationRegistry.getInstrumentation();
        inst.getUiAutomation().grantRuntimePermission("com.signbridge", Manifest.permission.CAMERA);
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(inst.getTargetContext()).edit()
                .putBoolean(com.signbridge.ui.OnboardingActivity.PREF, true).commit(); // bỏ màn hướng dẫn lần đầu
        MainActivity activity = (MainActivity) inst.startActivitySync(new Intent(inst.getTargetContext(), MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
        UiDevice device = UiDevice.getInstance(inst);
        assertNotNull(device.wait(Until.findObject(By.res("com.signbridge", "btnSpellingMode")), 20000));
        try {
            inst.runOnMainSync(() -> {
                activity.findViewById(R.id.btnSpellingMode).performClick();
                TranslateFragment fragment = (TranslateFragment) activity.getSupportFragmentManager().findFragmentById(R.id.container);
                EditText draft = activity.findViewById(R.id.etSpelling);
                draft.setText("");
                for (String letter : new String[]{"t", "ô", "i"}) fragment.onSpellingResult(new FingerspellingClassifier.Result(
                        Arrays.asList(new FingerspellingClassifier.Candidate(letter, .01f)), true, null));
                assertEquals("tôi", draft.getText().toString());
                FingerspellingClassifier.Result unsure = new FingerspellingClassifier.Result(Arrays.asList(
                        new FingerspellingClassifier.Candidate("đ", .15f), new FingerspellingClassifier.Candidate("d", .16f)), false, null);
                fragment.onSpellingResult(unsure);
                assertEquals("Best guess must be filled in", "tôiđ", draft.getText().toString());
                com.google.android.material.chip.ChipGroup suggestions = activity.findViewById(R.id.chipSuggest);
                suggestions.getChildAt(0).performClick();
                assertEquals("Tapped letter must replace the guess", "tôid", draft.getText().toString());
                assertEquals("Suggestions must close after a fix", 0, suggestions.getChildCount());
                activity.findViewById(R.id.btnBackspace).performClick();
                assertEquals("tôi", draft.getText().toString());
                fragment.onSpellingResult(unsure);
                suggestions.getChildAt(suggestions.getChildCount() - 1).performClick();
                assertEquals("Skip must remove the guess", "tôi", draft.getText().toString());
                com.google.android.material.chip.ChipGroup words = activity.findViewById(R.id.chipWords);
                int before = words.getChildCount();
                activity.findViewById(R.id.btnSpellingWord).performClick();
                assertEquals("", draft.getText().toString());
                assertEquals(before + 1, words.getChildCount());
                assertEquals("tôi", ((android.widget.TextView) words.getChildAt(before)).getText().toString());
                // Remove only our unsent test word; don't touch stored conversation history.
                ((com.google.android.material.chip.Chip) words.getChildAt(before)).performCloseIconClick();
                assertEquals(before, words.getChildCount());
                assertTrue(activity.findViewById(R.id.cardCamera).getHeight() > 100);
                activity.findViewById(R.id.btnWordsMode).performClick();
                assertEquals(View.GONE, activity.findViewById(R.id.spellingPanel).getVisibility());
            });
        } finally { inst.runOnMainSync(activity::finish); }
    }
}
