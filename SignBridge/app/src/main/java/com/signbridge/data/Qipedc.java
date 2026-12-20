package com.signbridge.data;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Video người thật ra dấu trên Từ điển Ngôn ngữ Ký hiệu QIPEDC (Bộ GD&ĐT). Chỉ trả về đường dẫn để phát trực tuyến:
 * giấy phép chỉ cho app chứa toạ độ khung xương, không được đóng gói hay lưu video (xem ml/README.md).
 */
public final class Qipedc {
    private static final String SITE = "https://qipedc.moet.gov.vn";
    private static final OkHttpClient HTTP = new OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build();

    private Qipedc() {}

    /** Một video QIPEDC. exact = false: từ trên QIPEDC chỉ khớp sau khi bỏ chú thích, vd. "con lợn (con heo)". */
    public static final class Video {
        public final String id;
        public final String word;
        public final boolean exact;

        Video(String id, String word, boolean exact) {
            this.id = id;
            this.word = word;
            this.exact = exact;
        }
    }

    /** Gọi trên luồng nền. Rỗng nếu QIPEDC không có từ này. */
    public static List<Video> findVideos(String phrase) throws IOException, JSONException {
        // Máy chủ tìm chuỗi con trong trường _word (chữ thường không dấu): "giúp đỡ" ra rỗng, "giup do" mới có kết quả
        Request req = new Request.Builder().url(SITE + "/dictionary/getAll")
                .post(new FormBody.Builder().add("group", "80").add("text", unaccent(phrase)).build()).build();
        try (Response r = HTTP.newCall(req).execute()) {
            if (!r.isSuccessful()) throw new IOException("QIPEDC HTTP " + r.code());
            return matches(r.body().string(), phrase);
        }
    }

    public static String videoUrl(String id) {
        return SITE + "/videos/" + id + ".mp4";
    }

    /**
     * Kết quả tìm chuỗi con có cả từ khác ("bo" ra "bò", "bóng"...): giữ mục trùng đúng từ, không phân biệt hoa thường.
     * Không có thì lấy mục chỉ khác ở chú thích hoặc cách gọi khác: "con lợn (con heo)", "trẻ con/con nít", "anh hai, anh cả".
     */
    static List<Video> matches(String json, String phrase) throws JSONException {
        String want = Normalizer.normalize(phrase.trim(), Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
        List<Video> exact = new ArrayList<>();
        List<Video> near = new ArrayList<>();
        JSONArray data = new JSONObject(json).getJSONArray("data");
        for (int i = 0; i < data.length(); i++) {
            JSONObject item = data.getJSONObject(i);
            String id = item.optString("_id");
            String word = item.optString("word").trim();
            String w = word.toLowerCase(Locale.ROOT);
            if (!id.matches("[A-Za-z0-9]+")) continue; // _id đến từ máy chủ và được ghép vào URL: chỉ nhận chữ và số
            if (w.equals(want)) exact.add(new Video(id, word, true));
            else if (Arrays.asList(w.replaceAll("\\s*\\([^)]*\\)", "").trim().split("\\s*[/,]\\s*")).contains(want))
                near.add(new Video(id, word, false));
        }
        return exact.isEmpty() ? near : exact;
    }

    static String unaccent(String s) {
        return Normalizer.normalize(s.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd');
    }
}
