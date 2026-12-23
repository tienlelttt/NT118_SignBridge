package com.signbridge.speech;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import com.signbridge.ai.GeminiClient;

import java.util.ArrayList;

/** Nhận dạng giọng nói tiếng Việt (Android SpeechRecognizer): dùng mạng khi có, chỉ offline khi mất mạng. */
public class SpeechInput {
    public interface Listener {
        void onListening(boolean listening);

        void onPartial(String text);

        void onFinal(String text);

        void onError(String message);

        void onLevel(float rmsDb);
    }

    private final SpeechRecognizer recognizer;
    private final Listener listener;
    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable restartTask = () -> {
        if (this.continuous && !this.userStopped && !this.listening) start();
    };
    private boolean listening, continuous, userStopped;
    private int failures;
    /** Lời đã hiện tạm cho người khiếm thính: bộ nhận dạng đôi khi trả "không khớp" ở cuối, khi đó vẫn giữ câu này. */
    private String lastPartial;

    public SpeechInput(Context c, Listener listener) {
        this.listener = listener;
        this.context = c.getApplicationContext();
        recognizer = SpeechRecognizer.isRecognitionAvailable(c) ? SpeechRecognizer.createSpeechRecognizer(c) : null;
        if (recognizer != null) recognizer.setRecognitionListener(new RecognitionListener() {
            // start() đã bật trạng thái nghe. Tín hiệu này có thể tới SAU onError (mất mạng, thiếu gói offline): tin nó là treo ở "Đang nghe"
            @Override public void onReadyForSpeech(Bundle params) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) { listener.onLevel(rmsdB); }
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {}

            @Override
            public void onError(int error) {
                setListening(false);
                boolean heard = flushPartial();
                if (userStopped) return; // lỗi 5/7 sau khi chính người dùng bấm dừng: không phải lỗi
                // Phụ đề liên tục: im lặng, nhiễu, bộ nhận dạng bận/khởi động lại thì nghe tiếp; lỗi thật mới dừng
                boolean silence = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT;
                // giới hạn số lần thử lại liền nhau để máy hỏng bộ nhận dạng không kêu bíp mãi
                if (continuous && recoverable(error) && (silence || ++failures <= 3)) {
                    restart(error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ? 800 : 250);
                    return;
                }
                failures = 0;
                if (heard && silence) return; // câu tạm đã được giữ làm câu cuối
                listener.onError(errorText(error));
            }

            @Override
            public void onResults(Bundle results) {
                setListening(false);
                String t = first(results);
                if (t != null) {
                    lastPartial = null;
                    failures = 0;
                    listener.onFinal(t);
                } else if (!flushPartial() && !continuous) listener.onError("Không nghe rõ, hãy thử lại");
                if (continuous && !userStopped) restart(250);
            }

            @Override
            public void onPartialResults(Bundle partial) {
                String t = first(partial);
                if (t == null) return;
                lastPartial = t;
                failures = 0;
                listener.onPartial(t);
            }

            @Override public void onEvent(int eventType, Bundle params) {}
        });
    }

    public boolean isAvailable() {
        return recognizer != null;
    }

    public boolean isListening() {
        return listening;
    }

    /** Phụ đề liên tục: tự nghe tiếp sau mỗi câu cho tới khi người dùng bấm dừng (bác sĩ giải thích dài). */
    public void setContinuous(boolean c) {
        continuous = c;
    }

    private void restart(long delayMs) {
        main.removeCallbacks(restartTask);
        main.postDelayed(restartTask, delayMs);
    }

    private boolean flushPartial() {
        String t = lastPartial;
        lastPartial = null;
        if (t == null) return false;
        listener.onFinal(t);
        return true;
    }

    /** Lỗi tạm thời: im lặng, không khớp, phiên cũ chưa đóng (5, 8) hoặc dịch vụ vừa khởi động lại (11). */
    static boolean recoverable(int error) {
        return error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                || error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                || error == 11; // ERROR_SERVER_DISCONNECTED (API 31)
    }

    public void start() {
        userStopped = false;
        lastPartial = null;
        main.removeCallbacks(restartTask);
        if (recognizer == null) {
            listener.onError("Thiết bị không hỗ trợ nhận dạng giọng nói");
            return;
        }
        recognizer.cancel(); // phiên trước chưa đóng hẳn sẽ làm phiên mới lỗi "bận" (8)
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        // Cờ này nghĩa là CHỈ dùng bộ offline: bật lúc có mạng sẽ hỏng trên máy chưa tải gói tiếng Việt
        i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, !GeminiClient.get(context).isOnline());
        recognizer.startListening(i);
        setListening(true);
    }

    /** Dừng nghe; câu đang nói dở vẫn được trả về qua onFinal. */
    public void stop() {
        userStopped = true;
        main.removeCallbacks(restartTask);
        if (recognizer != null && listening) recognizer.stopListening();
    }

    public void destroy() {
        userStopped = true;
        main.removeCallbacks(restartTask);
        if (recognizer != null) recognizer.destroy();
    }

    private void setListening(boolean l) {
        if (listening == l) return;
        listening = l;
        listener.onListening(l);
    }

    private static String first(Bundle b) {
        ArrayList<String> list = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return list != null && !list.isEmpty() && !list.get(0).trim().isEmpty() ? list.get(0) : null;
    }

    private static String errorText(int code) {
        switch (code) {
            case SpeechRecognizer.ERROR_NO_MATCH:
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: return "Không nghe rõ, hãy thử nói lại";
            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: return "Cần tải gói nhận dạng tiếng Việt offline hoặc bật mạng";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: return "Chưa cấp quyền micro";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY: return "Bộ nhận dạng đang bận, thử lại sau";
            case SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED: // 12 (Android 12+)
            case SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE:   // 13 (Android 12+)
                return "Chưa tải gói nhận dạng tiếng Việt offline – hãy bật mạng hoặc tải gói trong Cài đặt";
            default: return "Lỗi nhận dạng giọng nói (" + code + ")";
        }
    }
}
