package com.signbridge.ml;

import android.content.Context;
import android.content.res.AssetFileDescriptor;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Mô hình nhận dạng ký hiệu VSL theo chuỗi (ml/vsl/train.py): đầu vào 64 khung × 53 điểm × xyz,
 * đầu ra xác suất các lớp + embedding 256 chiều (dùng cho ký hiệu do người dùng tự dạy).
 */
public class VslClassifier implements Closeable {
    public static final int EMB = 256;

    public static class Candidate {
        public final String label;
        public final float score;
        /** true = lớp đã được đánh giá trên người ký lạ; false = lớp phụ hoặc ký hiệu tự dạy. */
        public final boolean verified, custom;

        Candidate(String label, float score, boolean verified, boolean custom) {
            this.label = label;
            this.score = score;
            this.verified = verified;
            this.custom = custom;
        }
    }

    public static class Result {
        public final List<Candidate> top = new ArrayList<>();
        public float[] embedding;
        public long inferenceMs;
        /** Chuỗi khung của ký hiệu vừa phân loại (đã cắt khung trống): dùng cho dữ liệu đóng góp. */
        public List<float[][]> segment;
        float[] probs;
        String[] labels;
        Map<String, float[]> customSnapshot;
        final List<float[]> embeddings = new ArrayList<>();

        /** Embedding (trong các cách đặt tay trái/phải) giống nguyên mẫu nhất. */
        public float[] closest(float[] proto) {
            float[] best = embeddings.get(0);
            for (float[] e : embeddings) if (cosine(e, proto) > cosine(best, proto)) best = e;
            return best;
        }

        /** Điểm 0..1 của một nhãn bất kỳ (lớp của mô hình hoặc ký hiệu tự dạy): dùng chấm điểm luyện tập. */
        public float scoreOf(String label) {
            for (int i = 0; i < labels.length; i++) if (labels[i].equals(label)) return probs[i];
            float[] proto = customSnapshot.get(label);
            return proto != null ? customScore(cosine(closest(proto), proto)) : 0f;
        }
    }

    private final Interpreter interpreter;
    private final String[] labels;
    private final boolean[] verified;
    private final int probsOut, embOut;
    /** Nguyên mẫu ký hiệu tự dạy: nhãn -> embedding trung bình đã chuẩn hoá. */
    private volatile Map<String, float[]> custom = new HashMap<>(); // thay nguyên khối: an toàn giữa các luồng

    public VslClassifier(Context c) throws IOException {
        try (AssetFileDescriptor fd = c.getAssets().openFd("vsl_model.tflite");
             FileInputStream in = new FileInputStream(fd.getFileDescriptor())) {
            MappedByteBuffer m = in.getChannel().map(FileChannel.MapMode.READ_ONLY, fd.getStartOffset(),
                    fd.getDeclaredLength());
            interpreter = new Interpreter(m, new Interpreter.Options().setNumThreads(2));
        }
        List<String> l = new ArrayList<>();
        List<Boolean> v = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("vsl_labels.txt"),
                StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split("\t");
                l.add(p[0]);
                v.add(p.length > 1 && p[1].trim().equals("1"));
            }
        }
        labels = l.toArray(new String[0]);
        verified = new boolean[labels.length];
        for (int i = 0; i < verified.length; i++) verified[i] = v.get(i);
        int a = interpreter.getOutputTensor(0).shape()[1] == EMB && labels.length != EMB ? 1 : 0;
        probsOut = a;
        embOut = 1 - a;
        if (interpreter.getOutputTensor(probsOut).shape()[1] != labels.length)
            throw new IOException("vsl_labels.txt không khớp mô hình");
    }

    public String[] labels() {
        return labels;
    }

    public boolean isVerified(String label) {
        for (int i = 0; i < labels.length; i++) if (labels[i].equals(label)) return verified[i];
        return false;
    }

    public void setCustom(Map<String, float[]> prototypes) {
        custom = new HashMap<>(prototypes);
    }

    /** @param segment chuỗi khung của một ký hiệu (đã cắt khung trống) */
    public Result classify(List<float[][]> segment, int topK) {
        long t0 = System.nanoTime();
        Result r = new Result();
        List<List<float[][]>> variants = VslLandmarks.slotVariants(segment);
        for (int i = 0; i < variants.size(); i++) {
            float[][] probs = new float[1][labels.length], emb = new float[1][EMB];
            Map<Integer, Object> outs = new HashMap<>();
            outs.put(probsOut, probs);
            outs.put(embOut, emb);
            interpreter.runForMultipleInputsOutputs(new Object[]{new float[][][][]{VslLandmarks.resample(variants.get(i))}}, outs);
            r.embeddings.add(emb[0]);
            // Đoạn gốc bị đổi ô giữa chừng (i = 2) chỉ dùng để so với ký hiệu tự dạy.
            if (i == 0 || i == 1 && best(probs[0]) > best(r.probs) + SLOT_MARGIN) {
                r.probs = probs[0];
                r.embedding = emb[0];
                r.segment = variants.get(i);
            }
        }
        r.labels = labels;
        Map<String, float[]> customNow = custom;
        r.customSnapshot = customNow;
        List<Candidate> all = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) all.add(new Candidate(labels[i], r.probs[i], verified[i], false));
        for (Map.Entry<String, float[]> e : customNow.entrySet()) {
            float similarity = cosine(r.closest(e.getValue()), e.getValue());
            if (similarity >= COS_SUGGEST) {
                all.add(new Candidate(e.getKey(), customScore(similarity), false, true));
            }
        }
        all.sort((x, y) -> Float.compare(y.score, x.score));
        for (Candidate cand : all) {
            if (r.top.size() == topK) break;
            boolean dup = false;
            for (Candidate c : r.top) dup |= c.label.equalsIgnoreCase(cand.label);
            if (!dup) r.top.add(cand);
        }
        r.inferenceMs = (System.nanoTime() - t0) / 1_000_000;
        return r;
    }

    /**
     * Quy cosine (embedding ký hiệu vừa ra dấu vs nguyên mẫu tự dạy) về thang điểm như xác suất: cos 0.4 → 0,
     * cos 0.65 → 0.7 (= ngưỡng tự nhận), cos ≥ 0.76 → 1. Đo few-shot 5 mẫu trên lớp chưa từng học, người ký lạ
     * (report_fewshot.json): cos ≥ 0.6 nhận 80% mẫu, đúng 97%; cos ≥ 0.7 nhận 55%, đúng 99%.
     */
    static float customScore(float cos) {
        return Math.max(0f, Math.min(1f, (cos - COS_ZERO) / (COS_AUTO - COS_ZERO) * 0.7f));
    }

    /** Chỉ đổi sang ô tay còn lại khi chắc hơn hẳn: đo trên 178 ký hiệu một tay của người ký lạ. */
    private static final float SLOT_MARGIN = .1f;

    /** Xác suất cao nhất trong các lớp đã kiểm định. */
    private float best(float[] probs) {
        float m = 0;
        for (int i = 0; i < probs.length; i++) if (verified[i]) m = Math.max(m, probs[i]);
        return m;
    }

    static final float COS_ZERO = 0.4f, COS_SUGGEST = 0.60f, COS_AUTO = 0.65f;

    public static float cosine(float[] a, float[] b) {
        float d = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            d += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        return (float) (d / Math.sqrt(Math.max(1e-12, na * nb)));
    }

    /** Trung bình các embedding mẫu rồi chuẩn hoá: nguyên mẫu của một ký hiệu tự dạy. */
    public static float[] prototype(List<float[]> samples) {
        float[] p = new float[EMB];
        for (float[] s : samples) for (int i = 0; i < EMB; i++) p[i] += s[i];
        float n = 0;
        for (float x : p) n += x * x;
        n = (float) Math.sqrt(Math.max(1e-12, n));
        for (int i = 0; i < EMB; i++) p[i] /= n;
        return p;
    }

    @Override
    public void close() {
        interpreter.close();
    }
}
