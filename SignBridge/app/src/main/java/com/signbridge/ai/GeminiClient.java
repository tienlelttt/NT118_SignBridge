package com.signbridge.ai;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

import com.google.firebase.functions.FirebaseFunctions;
import com.google.firebase.functions.FirebaseFunctionsException;
import com.signbridge.BuildConfig;
import com.signbridge.data.Cloud;
import com.signbridge.data.Models.Message;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * AI ngôn ngữ trực tuyến (Google Gemini): ghép từ ký hiệu thành câu tự nhiên, trích ký hiệu từ lời nói, tóm tắt
 * hội thoại. Bản phát hành gọi qua Cloud Function `aiTask` (key nằm ở máy chủ, có App Check, prompt dựng phía máy
 * chủ). Gọi thẳng REST bằng key cá nhân chỉ còn trong bản debug để phát triển. Chỉ chạy khi người dùng đã đồng ý
 * gửi nội dung lên máy chủ AI; mất mạng hoặc chưa đồng ý thì các màn hình tự dùng thuật toán offline.
 */
public class GeminiClient {
    public interface ResultCallback<T> {
        void onResult(T result);

        void onError(String message);
    }

    private static final String ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent";
    /** Đo thực tế 16/11/2026: flash-lite trả lời ~1 s; flash-latest hay quá tải (503); 2.5-flash đã bị gỡ (404). */
    public static final String DEFAULT_MODEL = "gemini-flash-lite-latest";
    private static final String[] FALLBACK_MODELS = {DEFAULT_MODEL, "gemini-flash-latest"};
    private static final List<Integer> RETRY_CODES = java.util.Arrays.asList(404, 429, 500, 503);
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final String SYSTEM = "Bạn là trợ lý phiên dịch giữa Ngôn ngữ Ký hiệu Việt Nam và tiếng Việt "
            + "trong ứng dụng SignBridge, hỗ trợ người khiếm thính giao tiếp. Luôn trả lời bằng tiếng Việt, ngắn gọn, "
            + "lịch sự, không thêm thông tin không có trong dữ liệu.";

    private static GeminiClient instance;
    private final OkHttpClient http = new OkHttpClient.Builder()
            .callTimeout(10, TimeUnit.SECONDS).build(); // giới hạn TỔNG thời gian một lần gọi, kể cả khi mạng chập chờn
    private final Executor main; // nơi chạy callback: luồng giao diện trong app, chạy thẳng trong unit test
    private final String endpoint;
    private final Context app;

    public static synchronized GeminiClient get(Context c) {
        if (instance == null) instance = new GeminiClient(c.getApplicationContext());
        return instance;
    }

    private GeminiClient(Context app) {
        this(app, ContextCompat.getMainExecutor(app), ENDPOINT);
    }

    GeminiClient(Context app, Executor main, String endpoint) {
        this.app = app;
        this.main = main;
        this.endpoint = endpoint;
    }

    private SharedPreferences prefs() {
        return PreferenceManager.getDefaultSharedPreferences(app);
    }

    private String apiKey() {
        return prefs().getString("gemini_key", "").trim();
    }

    /** AI được bật, người dùng đã đồng ý, có đường gọi (máy chủ hoặc key debug) và đang có Internet. */
    public boolean isReady() {
        return prefs().getBoolean("ai_enabled", false) && hasConsent() && (useCloud() || (BuildConfig.DEBUG && !apiKey().isEmpty()))
                && isOnline();
    }

    public boolean hasConsent() {
        return prefs().getBoolean("ai_consent", false);
    }

    public void setConsent(boolean c) {
        prefs().edit().putBoolean("ai_consent", c).apply();
    }

    /** Có key cá nhân (chỉ bản debug) thì gọi thẳng để thử mô hình; còn lại đi qua máy chủ. */
    private boolean useCloud() {
        return Cloud.available() && !(BuildConfig.DEBUG && !apiKey().isEmpty());
    }

    private <T> void callCloud(String task, Map<String, Object> data, Parser<T> parser, ResultCallback<T> cb) {
        data.put("task", task);
        FirebaseFunctions.getInstance(Cloud.REGION).getHttpsCallable("aiTask")
                .withTimeout(20, TimeUnit.SECONDS).call(data) // mặc định 70 giây: quá lâu khi hai người đang nói chuyện
                .addOnSuccessListener(r -> {
                    try {
                        cb.onResult(parser.parse(new JSONObject((Map<?, ?>) r.getData()).toString()));
                    } catch (Exception e) {
                        cb.onError("Phản hồi AI không hợp lệ");
                    }
                })
                .addOnFailureListener(e -> cb.onError(cloudError(e instanceof FirebaseFunctionsException
                        ? ((FirebaseFunctionsException) e).getCode().name() : null, e.getMessage())));
    }

    /** Hàm chưa triển khai hoặc quá giờ thì SDK chỉ trả tên mã lỗi ("NOT_FOUND"...): đổi thành câu người dùng hiểu được. */
    static String cloudError(@Nullable String code, @Nullable String message) {
        if (code == null || message == null || message.equalsIgnoreCase(code)) return "Chưa kết nối được máy chủ AI";
        return message;
    }

    public boolean isOnline() {
        ConnectivityManager cm = (ConnectivityManager) app.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    // ---------------- Các tác vụ ----------------

    /** Chuỗi từ ký hiệu (gloss) → một câu tiếng Việt tự nhiên. */
    public void composeSentence(List<String> glosses, ResultCallback<String> cb) {
        if (useCloud()) {
            Map<String, Object> d = new HashMap<>();
            d.put("glosses", glosses);
            callCloud("compose", d, t -> new JSONObject(t).optString("text"), cb);
            return;
        }
        String prompt = "Người khiếm thính vừa ra dấu lần lượt các ký hiệu (gloss): \"" + String.join(" | ", glosses)
                + "\". Ngôn ngữ ký hiệu thường lược bỏ hư từ và đảo trật tự. Hãy viết lại thành MỘT câu tiếng Việt "
                + "tự nhiên, đúng ngữ pháp, ở ngôi thứ nhất, giữ nguyên ý. Chỉ trả về đúng câu đó.";
        generate(prompt, null, text -> text.trim().replaceAll("^\"|\"$", ""), cb);
    }

    /** Câu nói → danh sách ký hiệu (chỉ chọn trong từ vựng có sẵn, giữ thứ tự ý). */
    public void extractSigns(String sentence, List<String> vocabulary, ResultCallback<List<String>> cb) {
        if (useCloud()) {
            Map<String, Object> d = new HashMap<>();
            d.put("sentence", sentence);
            d.put("vocabulary", vocabulary);
            callCloud("extract", d, t -> {
                JSONArray arr = new JSONObject(t).optJSONArray("signs");
                List<String> out = new ArrayList<>();
                if (arr != null) for (int i = 0; i < arr.length(); i++) out.add(arr.getString(i));
                return out;
            }, cb);
            return;
        }
        JSONObject schema = new JSONObject();
        try {
            schema.put("type", "ARRAY");
            schema.put("items", new JSONObject().put("type", "STRING").put("enum", new JSONArray(vocabulary)));
        } catch (JSONException e) {
            cb.onError(e.getMessage());
            return;
        }
        String prompt = "Câu người nghe vừa nói: \"" + sentence + "\".\nHãy chọn tối đa 6 mục trong danh sách từ vựng "
                + "ký hiệu được phép để diễn đạt ý chính của câu cho người khiếm thính, theo đúng thứ tự ý. Ưu tiên "
                + "mẫu câu ghép nếu khớp nghĩa, bỏ qua hư từ. Trả về mảng JSON.";
        generate(prompt, schema, text -> {
            JSONArray arr = new JSONArray(text);
            List<String> out = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) out.add(arr.getString(i));
            return out;
        }, cb);
    }

    /** Tóm tắt hội thoại đã lưu (ví dụ: lời dặn của bác sĩ). */
    public void summarize(List<Message> messages, ResultCallback<String> cb) {
        if (useCloud()) {
            List<Map<String, Object>> list = new ArrayList<>();
            for (Message m : messages) {
                Map<String, Object> mm = new HashMap<>();
                mm.put("fromDeaf", m.fromDeaf);
                mm.put("text", m.text);
                list.add(mm);
            }
            Map<String, Object> d = new HashMap<>();
            d.put("messages", list);
            callCloud("summarize", d, t -> new JSONObject(t).optString("text"), cb);
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Message m : messages)
            sb.append(m.fromDeaf ? "Người khiếm thính: " : "Người nghe: ").append(m.text).append('\n');
        String prompt = "Tóm tắt cuộc hội thoại sau thành 3-5 gạch đầu dòng ngắn (bắt đầu bằng \"• \"). Nếu có lời dặn, "
                + "lịch hẹn, liều thuốc, số tiền hoặc việc cần làm thì nêu rõ.\n\n" + sb;
        generate(prompt, null, String::trim, cb);
    }

    /** Kiểm tra kết nối và API key (dùng ở màn Cài đặt). */
    public void ping(ResultCallback<String> cb) {
        if (useCloud()) {
            composeSentence(java.util.Collections.singletonList("xin chào"), cb);
            return;
        }
        generate("Trả lời đúng một từ: OK", null, String::trim, cb);
    }

    // ---------------- HTTP ----------------

    interface Parser<T> {
        T parse(String text) throws JSONException;
    }

    private <T> void generate(String prompt, JSONObject responseSchema, Parser<T> parser, ResultCallback<T> cb) {
        String key = apiKey();
        if (key.isEmpty()) {
            cb.onError("AI trực tuyến chưa sẵn sàng");
            return;
        }
        String body;
        try {
            JSONObject gen = new JSONObject().put("temperature", 0.3);
            if (responseSchema != null) {
                gen.put("responseMimeType", "application/json");
                gen.put("responseSchema", responseSchema);
            }
            body = new JSONObject()
                    .put("systemInstruction", new JSONObject().put("parts",
                            new JSONArray().put(new JSONObject().put("text", SYSTEM))))
                    .put("contents", new JSONArray().put(new JSONObject().put("role", "user")
                            .put("parts", new JSONArray().put(new JSONObject().put("text", prompt)))))
                    .put("generationConfig", gen)
                    .toString();
        } catch (JSONException e) {
            cb.onError(e.getMessage());
            return;
        }
        List<String> models = new ArrayList<>();
        String chosen = prefs().getString("gemini_model", DEFAULT_MODEL).trim();
        if (!chosen.isEmpty()) models.add(chosen);
        for (String m : FALLBACK_MODELS) if (!models.contains(m)) models.add(m);
        send(key, body, models, 0, parser, cb);
    }

    /** Gửi tới models[i]; nếu mô hình quá tải / bị gỡ (HTTP 404, 429, 500, 503) thì thử mô hình dự phòng kế tiếp. */
    <T> void send(String key, String body, List<String> models, int i, Parser<T> parser, ResultCallback<T> cb) {
        Request req = new Request.Builder()
                .url(String.format(endpoint, models.get(i)))
                .header("x-goog-api-key", key)
                .post(RequestBody.create(body, JSON))
                .build();
        boolean hasNext = i + 1 < models.size();
        http.newCall(req).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                // Lỗi mạng không phụ thuộc mô hình: thử mô hình khác chỉ làm người dùng chờ thêm
                main.execute(() -> cb.onError("Không kết nối được máy chủ AI"));
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (Response r = response) {
                    String raw = r.body() != null ? r.body().string() : "";
                    if (hasNext && RETRY_CODES.contains(r.code())) {
                        send(key, body, models, i + 1, parser, cb);
                        return;
                    }
                    if (!r.isSuccessful()) {
                        String msg = "Lỗi AI (HTTP " + r.code() + ")";
                        try {
                            msg += ": " + new JSONObject(raw).getJSONObject("error").getString("message");
                        } catch (JSONException ignored) {
                        }
                        String finalMsg = msg;
                        main.execute(() -> cb.onError(finalMsg));
                        return;
                    }
                    T result = parser.parse(extractText(raw));
                    main.execute(() -> cb.onResult(result));
                } catch (Exception e) {
                    main.execute(() -> cb.onError("Phản hồi AI không hợp lệ"));
                }
            }
        });
    }

    private static String extractText(String raw) throws JSONException {
        JSONArray parts = new JSONObject(raw).getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
            JSONObject p = parts.getJSONObject(i);
            if (!p.optBoolean("thought", false)) sb.append(p.optString("text"));
        }
        return sb.toString();
    }
}
