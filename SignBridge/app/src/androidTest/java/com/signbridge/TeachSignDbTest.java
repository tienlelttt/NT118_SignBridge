package com.signbridge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.signbridge.data.DbHelper;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/** Dạy lại một ký hiệu phải thay mẫu cũ, không trộn hai lần dạy. */
@RunWith(AndroidJUnit4.class)
public class TeachSignDbTest {
    @Test
    public void teachingAgainReplacesOldSamples() {
        DbHelper db = DbHelper.get(InstrumentationRegistry.getInstrumentation().getTargetContext());
        try {
            db.replaceCustomSign("Đồng ý thử", List.of(new float[]{1}, new float[]{2}));
            db.replaceCustomSign("đồng ý thử", List.of(new float[]{3}));
            assertFalse(db.getCustomSamples().containsKey("Đồng ý thử"));
            assertEquals(1, db.getCustomSamples().get("đồng ý thử").size());
            assertEquals(3f, db.getCustomSamples().get("đồng ý thử").get(0)[0], 0f);
        } finally {
            db.deleteCustomSign("đồng ý thử");
        }
    }
}
