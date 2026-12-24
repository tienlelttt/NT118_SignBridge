package com.signbridge.ml;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Nhận dạng chữ cái VSL: mạng Conv1D nhỏ + so khớp thời gian DTW với mẫu chuẩn và mẫu của người dùng (tools/fingerspelling/train.py). */
public final class FingerspellingClassifier {
    public static final String ALPHABET = "aăâbcdđeêghiklmnoôơpqrstuưvxy";
    public static final String ASSET = "fingerspelling_model.bin";
    public static final class Candidate {
        public final String letter;
        public final float distance;
        Candidate(String letter, float distance) { this.letter = letter; this.distance = distance; }
    }
    public static final class Result {
        public final List<Candidate> top;
        public final boolean automatic;
        /** Đặc trưng của đoạn vừa ra dấu; dùng làm mẫu cá nhân khi người dùng xác nhận chữ. */
        public final float[][] features;
        Result(List<Candidate> top, boolean automatic, float[][] features) {
            this.top = top; this.automatic = automatic; this.features = features;
        }
    }
    private static final class Template {
        final String label;
        final float[][] features;
        Template(String label, float[][] features) { this.label = label; this.features = features; }
    }
    /** Số mẫu cá nhân giữ cho mỗi chữ (mới nhất); giới hạn để một lần chọn nhầm không lấn át mẫu chuẩn. */
    public static final int PERSONAL_PER_LETTER = 3;
    private static final byte[] PERSONAL_MAGIC = {'F', 'S', 'P', '1'};
    private final List<Template> templates = new ArrayList<>();
    private final List<Template> personal = new ArrayList<>();
    private final List<float[][]> nets = new ArrayList<>();
    private final float autoProbability, rejectionDistance, distanceWeight;
    /** Số nút mỗi lớp của mạng; khớp train.py. */
    private static final int HIDDEN = 96, LETTERS = 29;
    /** Mẫu người dùng đã xác nhận gần hơn khoảng này được cộng điểm, trùng khít thì +PERSONAL_WEIGHT (thang log). */
    private static final float PERSONAL_RANGE = .15f, PERSONAL_WEIGHT = 12f;

    public FingerspellingClassifier(InputStream stream) throws IOException {
        try (DataInputStream d = new DataInputStream(stream)) {
            byte[] magic = new byte[4]; d.readFully(magic);
            if (!Arrays.equals(magic, new byte[]{'F', 'S', '2', '9'}) || d.readInt() != 2)
                throw new IOException("Sai định dạng mô hình chữ cái");
            int letters = d.readInt(), count = d.readInt(), frames = d.readInt(), size = d.readInt();
            if (letters != 29 || count < 29 || count > 1000 || frames != FingerspellingFeatures.FRAMES || size != FingerspellingFeatures.SIZE)
                throw new IOException("Sai kích thước mô hình chữ cái");
            autoProbability = d.readFloat(); rejectionDistance = d.readFloat(); distanceWeight = d.readFloat();
            if (!(autoProbability > 0 && autoProbability < 1 && rejectionDistance > 0 && distanceWeight > 0))
                throw new IOException("Sai ngưỡng nhận dạng chữ cái");
            for (int i = 0; i < count; i++) {
                int length = d.readInt();
                if (length < 1 || length > 4) throw new IOException("Sai nhãn chữ cái");
                byte[] name = new byte[length]; d.readFully(name);
                String label = new String(name, StandardCharsets.UTF_8);
                if (label.length() != 1 || ALPHABET.indexOf(label) < 0) throw new IOException("Nhãn ngoài bảng chữ cái");
                float[][] f = new float[frames][size];
                for (int t = 0; t < frames; t++) for (int k = 0; k < size; k++) {
                    f[t][k] = d.readFloat();
                    if (!Float.isFinite(f[t][k])) throw new IOException("Đặc trưng không hợp lệ");
                }
                templates.add(new Template(label, f));
            }
            for (char c : ALPHABET.toCharArray()) if (templates.stream().noneMatch(t -> t.label.charAt(0) == c))
                throw new IOException("Thiếu dữ liệu chữ " + c);
            int members = d.readInt();
            if (members < 1 || members > 10) throw new IOException("Sai số mạng nhận dạng chữ cái");
            int[] sizes = {size * HIDDEN, HIDDEN, 3 * HIDDEN * HIDDEN, HIDDEN, 3 * HIDDEN * HIDDEN, HIDDEN, 2 * HIDDEN * LETTERS, LETTERS};
            for (int m = 0; m < members; m++) {
                float[][] net = new float[sizes.length][];
                for (int w = 0; w < sizes.length; w++) {
                    net[w] = new float[sizes[w]];
                    for (int k = 0; k < sizes[w]; k++) {
                        net[w][k] = d.readFloat();
                        if (!Float.isFinite(net[w][k])) throw new IOException("Trọng số không hợp lệ");
                    }
                }
                nets.add(net);
            }
        }
    }

    public synchronized Result classify(List<float[][]> raw) {
        float[][] features = FingerspellingFeatures.describe(raw);
        Map<String, Float> distances = new HashMap<>(), own = new HashMap<>();
        for (Template t : templates) distances.merge(t.label, distance(features, t), Math::min);
        for (Template t : personal) own.merge(t.label, distance(features, t), Math::min);
        float[] net = probabilities(features), score = new float[LETTERS];
        float nearest = Float.POSITIVE_INFINITY, max = Float.NEGATIVE_INFINITY, sum = 0;
        for (int i = 0; i < LETTERS; i++) {
            String letter = String.valueOf(ALPHABET.charAt(i));
            float mine = own.getOrDefault(letter, Float.POSITIVE_INFINITY);
            score[i] = (float) Math.log(net[i] + 1e-4f) - distanceWeight * distances.get(letter)
                    + PERSONAL_WEIGHT * Math.max(0f, 1f - mine / PERSONAL_RANGE);
            distances.merge(letter, mine, Math::min);
            nearest = Math.min(nearest, distances.get(letter));
            max = Math.max(max, score[i]);
        }
        if (nearest > rejectionDistance) return new Result(new ArrayList<>(), false, features);
        for (float v : score) sum += (float) Math.exp(v - max);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < LETTERS; i++) order.add(i);
        order.sort((x, y) -> Float.compare(score[y], score[x]));
        List<Candidate> top = new ArrayList<>();
        for (int i : order.subList(0, 3)) {
            String letter = String.valueOf(ALPHABET.charAt(i));
            top.add(new Candidate(letter, distances.get(letter)));
        }
        return new Result(top, 1f / sum >= autoProbability, features);
    }

    private static float distance(float[][] features, Template t) {
        return Math.min(dtw(features, t.features, false), dtw(features, t.features, true));
    }

    /** Trung bình xác suất của các mạng trên tay gốc và tay lật gương (người thuận tay trái). */
    float[] probabilities(float[][] features) {
        float[] out = new float[LETTERS];
        for (float[][] net : nets) for (boolean mirror : new boolean[]{false, true}) {
            float[][] h = new float[features.length][];
            for (int t = 0; t < h.length; t++) {
                h[t] = features[t].clone();
                if (mirror) for (int k = 0; k < h[t].length; k += 3) h[t][k] = -h[t][k];
            }
            h = relu(conv(relu(conv(relu(conv(h, net[0], net[1], 1)), net[2], net[3], 3)), net[4], net[5], 3));
            float[] pooled = new float[2 * HIDDEN];
            for (int k = 0; k < HIDDEN; k++) for (float[] row : h) {
                pooled[k] += row[k] / h.length;
                pooled[HIDDEN + k] = Math.max(pooled[HIDDEN + k], row[k]); // relu nên luôn >= 0
            }
            float[] z = conv(new float[][]{pooled}, net[6], net[7], 1)[0];
            float max = Float.NEGATIVE_INFINITY, sum = 0;
            for (float v : z) max = Math.max(max, v);
            for (float v : z) sum += (float) Math.exp(v - max);
            for (int i = 0; i < LETTERS; i++) out[i] += (float) Math.exp(z[i] - max) / sum / (2 * nets.size());
        }
        return out;
    }

    /** Conv1D "same" kiểu Keras (kernel = 1 là lớp Dense); trọng số xếp [kernel][vào][ra]. */
    private static float[][] conv(float[][] in, float[] w, float[] bias, int kernel) {
        int inputs = in[0].length, outputs = bias.length;
        float[][] out = new float[in.length][];
        for (int t = 0; t < in.length; t++) {
            out[t] = bias.clone();
            for (int j = 0; j < kernel; j++) {
                int s = t + j - kernel / 2;
                if (s < 0 || s >= in.length) continue;
                for (int i = 0; i < inputs; i++) {
                    float v = in[s][i];
                    if (v == 0) continue;
                    int at = (j * inputs + i) * outputs;
                    for (int o = 0; o < outputs; o++) out[t][o] += v * w[at + o];
                }
            }
        }
        return out;
    }

    private static float[][] relu(float[][] h) {
        for (float[] row : h) for (int k = 0; k < row.length; k++) row[k] = Math.max(0f, row[k]);
        return h;
    }

    /** Thêm mẫu của chính người dùng cho một chữ họ đã xác nhận; chỉ giữ PERSONAL_PER_LETTER mẫu mới nhất. */
    public synchronized void addPersonal(String label, float[][] features) {
        if (label == null || label.length() != 1 || ALPHABET.indexOf(label) < 0) throw new IllegalArgumentException("Nhãn ngoài bảng chữ cái");
        if (features == null || features.length != FingerspellingFeatures.FRAMES) throw new IllegalArgumentException("Sai số khung");
        float[][] copy = new float[features.length][];
        for (int t = 0; t < copy.length; t++) {
            if (features[t].length != FingerspellingFeatures.SIZE) throw new IllegalArgumentException("Sai số đặc trưng");
            for (float v : features[t]) if (!Float.isFinite(v)) throw new IllegalArgumentException("Đặc trưng không hợp lệ");
            copy[t] = features[t].clone();
        }
        personal.add(new Template(label, copy));
        int kept = 0;
        for (int i = personal.size() - 1; i >= 0; i--)
            if (personal.get(i).label.equals(label) && ++kept > PERSONAL_PER_LETTER) personal.remove(i);
    }

    /** Bỏ mẫu cá nhân đã thêm từ đúng đoạn này (khi người dùng xóa chữ vừa xác nhận nhầm). */
    public synchronized boolean removePersonal(String label, float[][] features) {
        for (int i = personal.size() - 1; i >= 0; i--) {
            Template t = personal.get(i);
            if (t.label.equals(label) && Arrays.deepEquals(t.features, features)) { personal.remove(i); return true; }
        }
        return false;
    }

    public synchronized int personalCount() { return personal.size(); }
    public synchronized int personalCount(String label) {
        int n = 0;
        for (Template t : personal) if (t.label.equals(label)) n++;
        return n;
    }
    public synchronized void clearPersonal() { personal.clear(); }

    public synchronized void writePersonal(OutputStream stream) throws IOException {
        DataOutputStream d = new DataOutputStream(stream);
        d.write(PERSONAL_MAGIC);
        d.writeInt(personal.size());
        for (Template t : personal) {
            byte[] name = t.label.getBytes(StandardCharsets.UTF_8);
            d.writeInt(name.length); d.write(name);
            for (float[] frame : t.features) for (float v : frame) d.writeFloat(v);
        }
        d.flush();
    }

    /** Nạp mẫu cá nhân đã lưu; file hỏng thì báo lỗi và không thêm mẫu nào. */
    public synchronized void readPersonal(InputStream stream) throws IOException {
        List<Template> loaded = new ArrayList<>();
        try (DataInputStream d = new DataInputStream(stream)) {
            byte[] magic = new byte[4]; d.readFully(magic);
            int count = d.readInt();
            if (!Arrays.equals(magic, PERSONAL_MAGIC) || count < 0 || count > ALPHABET.length() * PERSONAL_PER_LETTER)
                throw new IOException("Sai định dạng mẫu cá nhân");
            for (int i = 0; i < count; i++) {
                int length = d.readInt();
                if (length < 1 || length > 4) throw new IOException("Sai nhãn mẫu cá nhân");
                byte[] name = new byte[length]; d.readFully(name);
                float[][] f = new float[FingerspellingFeatures.FRAMES][FingerspellingFeatures.SIZE];
                for (float[] frame : f) for (int k = 0; k < frame.length; k++) frame[k] = d.readFloat();
                loaded.add(new Template(new String(name, StandardCharsets.UTF_8), f));
            }
        }
        List<Template> before = new ArrayList<>(personal);
        try {
            for (Template t : loaded) addPersonal(t.label, t.features);
        } catch (IllegalArgumentException e) {
            personal.clear(); personal.addAll(before);
            throw new IOException("Mẫu cá nhân không hợp lệ", e);
        }
    }

    /** Bản sao quỹ đạo chuẩn hóa để vẽ hướng dẫn; không chứa ảnh/video người ký. */
    public float[][] guide(String letter) {
        for (Template template : templates) if (template.label.equals(letter)) {
            float[][] copy = new float[template.features.length][];
            for (int t = 0; t < copy.length; t++) copy[t] = template.features[t].clone();
            return copy;
        }
        return null;
    }

    static float dtw(float[][] a, float[][] b, boolean mirror) {
        int n = a.length, m = b.length;
        float[][] d = new float[n + 1][m + 1];
        for (float[] row : d) Arrays.fill(row, Float.POSITIVE_INFINITY);
        d[0][0] = 0;
        for (int i = 1; i <= n; i++) for (int j = Math.max(1, i - 6); j <= Math.min(m, i + 6); j++) {
            float cost = 0;
            for (int k = 0; k < a[i - 1].length; k++) {
                float value = mirror && k % 3 == 0 ? -a[i - 1][k] : a[i - 1][k];
                cost += Math.abs(value - b[j - 1][k]);
            }
            cost /= a[i - 1].length;
            d[i][j] = cost + Math.min(d[i - 1][j - 1], Math.min(d[i - 1][j] + .01f, d[i][j - 1] + .01f));
        }
        return d[n][m] / n;
    }
}
