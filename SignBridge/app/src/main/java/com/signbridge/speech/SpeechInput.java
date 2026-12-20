package com.signbridge.speech;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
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
    private boolean listening, continuous, userStopped;

    public SpeechInput(Context c, Listener listener) {
        this.listener = listener;
        this.context = c.getApplicationContext();
        recognizer = SpeechRecognizer.isRecognitionAvailable(c) ? SpeechRecognizer.createSpeechRecognizer(c) : null;
        if (recognizer != null) recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) { setListening(true); }
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) { listener.onLevel(rmsdB); }
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {}

            @Override
            public void onError(int error) {
                setListening(false);
                // Chế độ phụ đề liên tục: im lặng/không nghe rõ thì nghe tiếp, lỗi thật mới dừng
                if (continuous && !userStopped && (error == SpeechRecognizer.ERROR_NO_MATCH
                        || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                    restart();
                    return;
                }
                listener.onError(errorText(error));
            }

            @Override
            public void onResults(Bundle results) {
                setListening(false);
                String t = first(results);
                if (t != null) listener.onFinal(t);
                else if (!continuous) listener.onError("Không nghe rõ, hãy thử lại");
                if (continuous && !userStopped) restart();
            }

            @Override
            public void onPartialResults(Bundle partial) {
                String t = first(partial);
                if (t != null) listener.onPartial(t);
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

    private void restart() {
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (continuous && !userStopped && !listening) start();
        }, 250);
    }

    public void start() {
        userStopped = false;
        if (recognizer == null) {
            listener.onError("Thiết bị không hỗ trợ nhận dạng giọng nói");
            return;
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        // Cờ này nghĩa là CHỈ dùng bộ offline: bật lúc có mạng sẽ hỏng trên máy chưa tải gói tiếng Việt
        i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, !GeminiClient.get(context).isOnline());
        recognizer.startListening(i);
        setListening(true);
    }

    public void stop() {
        userStopped = true;
        if (recognizer != null && listening) recognizer.stopListening();
    }

    public void destroy() {
        userStopped = true;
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
