package com.signbridge.ui.history;

import static org.junit.Assert.assertEquals;

import android.content.SharedPreferences;

import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class EmergencyCardMoveTest {
    @Test
    public void sharedCardMovesToTheAccountAndOtherSettingsStay() {
        Map<String, String> shared = new HashMap<>(), own = new HashMap<>();
        shared.put("em_name", "An");
        shared.put("theme", "dark");

        EmergencyActivity.moveSharedCard(prefs(shared), prefs(own));

        assertEquals(Collections.singletonMap("em_name", "An"), own);
        assertEquals(Collections.singletonMap("theme", "dark"), shared);
    }

    @Test
    public void serverCardReplacesTheLocalOne() {
        Map<String, String> own = new HashMap<>();
        own.put("em_name", "An");
        own.put("em_note", "cũ");
        SharedPreferences p = prefs(own);

        EmergencyActivity.applyRemote(p, EmergencyActivity.fields(p), Collections.singletonMap("em_name", "Bình"));

        assertEquals("Bình", own.get("em_name"));
        assertEquals("", own.get("em_note"));
    }

    @Test
    public void serverCardNeverOverwritesUnsentOrNewerEdits() {
        Map<String, String> own = new HashMap<>();
        own.put("em_name", "An");
        SharedPreferences p = prefs(own);
        Map<String, Object> before = EmergencyActivity.fields(p);
        Map<String, Object> remote = Collections.singletonMap("em_name", "Bình");

        EmergencyActivity.applyRemote(p, before, null); // tài khoản chưa có thẻ trên máy chủ
        assertEquals("An", own.get("em_name"));

        own.put(EmergencyActivity.PENDING, "");
        EmergencyActivity.applyRemote(p, before, remote);
        assertEquals("An", own.get("em_name"));

        own.remove(EmergencyActivity.PENDING);
        own.put("em_name", "An Nguyễn"); // đã lưu và đồng bộ xong trong lúc bản cũ còn đang tải
        EmergencyActivity.applyRemote(p, before, remote);
        assertEquals("An Nguyễn", own.get("em_name"));
    }

    /** SharedPreferences giả trên một Map, đủ cho các hàm được kiểm thử gọi. */
    private static SharedPreferences prefs(Map<String, String> m) {
        SharedPreferences.Editor editor = (SharedPreferences.Editor) Proxy.newProxyInstance(
                SharedPreferences.class.getClassLoader(), new Class<?>[]{SharedPreferences.Editor.class},
                (self, method, a) -> {
                    if (method.getName().equals("putString")) m.put((String) a[0], (String) a[1]);
                    if (method.getName().equals("remove")) m.remove((String) a[0]);
                    return method.getReturnType() == SharedPreferences.Editor.class ? self : null;
                });
        return (SharedPreferences) Proxy.newProxyInstance(
                SharedPreferences.class.getClassLoader(), new Class<?>[]{SharedPreferences.class},
                (self, method, a) -> {
                    switch (method.getName()) {
                        case "edit": return editor;
                        case "contains": return m.containsKey((String) a[0]);
                        case "getString": return m.getOrDefault((String) a[0], (String) a[1]);
                        default: throw new UnsupportedOperationException(method.getName());
                    }
                });
    }
}
