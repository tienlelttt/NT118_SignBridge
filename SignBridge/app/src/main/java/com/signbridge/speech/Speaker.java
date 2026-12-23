package com.signbridge.speech;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.speech.tts.TextToSpeech;
import android.widget.Toast;

import androidx.preference.PreferenceManager;

import java.util.Locale;

/**
 * Text-to-Speech tiếng Việt dùng chung toàn ứng dụng (tốc độ, cao độ lấy từ Cài đặt).
 * Máy không có giọng tiếng Việt thì KHÔNG đọc (giọng mặc định đọc tiếng Việt thành vô nghĩa, người khiếm thính
 * lại không biết là người nghe không hiểu) mà báo rõ và hướng dẫn cài.
 */
public class Speaker {
    public enum State { INITIALIZING, READY, NO_VIETNAMESE, NO_ENGINE }

    private static Speaker instance;
    private final Context app;
    private final TextToSpeech tts;
    private volatile State state = State.INITIALIZING;
    private String pending;

    public static synchronized Speaker get(Context c) {
        if (instance == null) instance = new Speaker(c.getApplicationContext());
        return instance;
    }

    private Speaker(Context app) {
        this.app = app;
        tts = new TextToSpeech(app, this::onInit);
    }

    private void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) state = State.NO_ENGINE;
        else {
            int r = tts.setLanguage(new Locale("vi", "VN"));
            state = r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED
                    ? State.NO_VIETNAMESE : State.READY;
        }
        if (pending != null) {
            String p = pending;
            pending = null;
            speak(p);
        }
    }

    public State state() {
        return state;
    }

    /** @return false nếu không đọc được (đã hiện hướng dẫn cho người dùng) */
    public boolean speak(String text) {
        if (text == null || text.trim().isEmpty()) return false;
        switch (state) {
            case INITIALIZING:
                pending = text;
                return true;
            case NO_ENGINE:
                Toast.makeText(app, "Máy chưa có bộ đọc văn bản – hãy cài \"Google Text-to-Speech\" từ CH Play",
                        Toast.LENGTH_LONG).show();
                return false;
            case NO_VIETNAMESE:
                Toast.makeText(app, "Máy chưa có giọng đọc tiếng Việt – hãy tải trong Cài đặt giọng nói",
                        Toast.LENGTH_LONG).show();
                return false;
            default:
                SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(app);
                tts.setSpeechRate(p.getInt("tts_rate", 100) / 100f);
                tts.setPitch(p.getInt("tts_pitch", 100) / 100f);
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sb");
                return true;
        }
    }

    /** Kể cả câu đang chờ bộ đọc khởi động, để micro không bật lên thu lại chính giọng đọc. */
    public boolean isSpeaking() {
        return pending != null || state == State.READY && tts.isSpeaking();
    }

    public void stop() {
        pending = null;
        if (state == State.READY) tts.stop();
    }

    /** Mở trang cài giọng đọc của hệ thống (tải dữ liệu tiếng Việt). */
    public static void openTtsSettings(Context c) {
        try {
            c.startActivity(new Intent("com.android.settings.TTS_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException e) {
            c.startActivity(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }

    public static boolean autoSpeak(Context c) {
        return PreferenceManager.getDefaultSharedPreferences(c).getBoolean("auto_speak", true);
    }
}
