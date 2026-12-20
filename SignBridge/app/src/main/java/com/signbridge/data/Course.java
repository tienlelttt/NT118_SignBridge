package com.signbridge.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Lộ trình học NNKH Việt Nam theo cấp độ (giống khung A0–A2 khi học ngoại ngữ): mỗi cấp gồm các bài theo tình huống
 * giao tiếp, mỗi bài có từ vựng (mã = nhãn trong vsl_labels.txt), câu ghép mẫu và bài kiểm tra; cuối cấp có bài
 * kiểm tra tổng hợp, đạt thì coi như xong cả cấp (học viên đã biết có thể "nhảy cóc").
 * Câu ghép là chuỗi ký hiệu theo thứ tự ra dấu; nét mặt (hỏi, phủ định) không có trong hình động nên ghi ở mẹo.
 */
public final class Course {
    /** Tỉ lệ đúng tối thiểu để qua bài / qua cấp. */
    public static final int PASS_PERCENT = 80;
    public static final int LEVEL_TEST_SIGNS = 15;

    public static final class Sentence {
        public final String meaning;
        public final List<String> codes;

        Sentence(String meaning, String... codes) {
            this.meaning = meaning;
            this.codes = Arrays.asList(codes);
        }
    }

    public static final class Lesson {
        public final String id, title, goal, tip;
        public final List<String> codes;
        public final List<Sentence> sentences;
        /** Bài bảng chữ cái ngón tay: mở màn luyện chữ cái, không có quiz. */
        public final boolean alphabet;
        public Level level;

        Lesson(String id, String title, String goal, String tip, String[] codes, Sentence... sentences) {
            this.id = id;
            this.title = title;
            this.goal = goal;
            this.tip = tip;
            this.codes = Arrays.asList(codes);
            this.sentences = Arrays.asList(sentences);
            this.alphabet = codes.length == 0;
        }
    }

    public static final class Level {
        public final int number;
        public final String name, band, goal;
        public final List<Lesson> lessons;

        Level(int number, String name, String band, String goal, Lesson... lessons) {
            this.number = number;
            this.name = name;
            this.band = band;
            this.goal = goal;
            this.lessons = Arrays.asList(lessons);
            for (Lesson l : lessons) l.level = this;
        }

        public String testId() {
            return number + "-test";
        }

        /** Mọi ký hiệu của cấp (theo thứ tự bài). */
        public List<String> codes() {
            List<String> out = new ArrayList<>();
            for (Lesson l : lessons) out.addAll(l.codes);
            return out;
        }

        public List<Sentence> sentences() {
            List<Sentence> out = new ArrayList<>();
            for (Lesson l : lessons) out.addAll(l.sentences);
            return out;
        }
    }

    private static String[] w(String... codes) {
        return codes;
    }

    private static Sentence s(String meaning, String... codes) {
        return new Sentence(meaning, codes);
    }

    private static final String FACE_Q = "Câu hỏi có/không: nhướn mày, hơi đưa đầu về trước ở cuối câu.";

    public static final List<Level> LEVELS = Collections.unmodifiableList(Arrays.asList(
            new Level(1, "Nhập môn", "A0", "Chào hỏi, giới thiệu gia đình, đánh vần tên",
                    new Lesson("1-1", "Chào hỏi", "Chào, hỏi thăm sức khỏe và tạm biệt",
                            "\"Tôi\" và \"bạn\" (người đối diện) thường chỉ bằng ngón trỏ: chỉ vào ngực mình, chỉ về phía người kia. " + FACE_Q,
                            w("chào", "bạn", "khỏe", "tốt", "mời", "chia tay", "hẹn", "người quen"),
                            s("Chào bạn!", "chào", "bạn"),
                            s("Bạn có khỏe không?", "bạn", "khỏe"),
                            s("Tạm biệt, hẹn gặp lại!", "chia tay", "hẹn")),
                    new Lesson("1-2", "Hiểu và hỏi lại", "Báo mình chưa hiểu, nhờ nhắc lại, trả lời đúng/sai",
                            "Khi chưa hiểu, đừng gật đầu cho qua: ra dấu \"không hiểu\" rồi nhờ người kia nói chậm hoặc viết ra.",
                            w("hiểu", "không hiểu", "hỏi", "trả lời", "nói", "nghe", "đúng", "sai", "đợi", "chú ý"),
                            s("Bạn nói đúng.", "bạn", "nói", "đúng"),
                            s("Bạn có hiểu không?", "bạn", "hiểu"),
                            s("Chú ý nghe nhé!", "chú ý", "nghe")),
                    new Lesson("1-3", "Bảng chữ cái ngón tay", "Đánh vần tên riêng và những từ chưa có ký hiệu",
                            "Giới thiệu tên: chỉ vào mình rồi đánh vần từng chữ. Giữ tay trước ngực, ngừng một nhịp giữa các chữ.",
                            w()),
                    new Lesson("1-4", "Gia đình", "Kể về các thành viên trong gia đình",
                            "Ra dấu người thân rồi chỉ về một vị trí trong không gian: lần sau chỉ vào vị trí đó là nhắc lại người ấy.",
                            w("gia đình", "bố", "mẹ", "ông", "bà", "anh", "chị", "em", "vợ", "chồng"),
                            s("Bố mẹ khỏe.", "bố", "mẹ", "khỏe"),
                            s("Chào ông bà!", "chào", "ông", "bà"))),
            new Level(2, "Sơ cấp", "A1", "Hỏi đáp về thời gian, ăn uống, sinh hoạt và cảm xúc",
                    new Lesson("2-1", "Từ để hỏi", "Đặt câu hỏi ai, gì, thế nào, vì sao, khi nào",
                            "Trong NNKH Việt Nam, từ để hỏi thường đứng cuối câu, kèm nhíu mày.",
                            w("là gì", "ai", "thế nào", "vì sao", "lúc nào", "bao giờ", "muốn", "không muốn"),
                            s("Bạn muốn gì?", "bạn", "muốn", "là gì"),
                            s("Vì sao bạn không muốn?", "bạn", "không muốn", "vì sao")),
                    new Lesson("2-2", "Con số", "Nói số lượng, số giờ, giá tiền đơn giản",
                            "Số nhỏ ra dấu bằng ngón tay ở trước ngực, lòng bàn tay hướng ra ngoài.",
                            w("1", "2", "3", "4", "5", "6", "8", "12", "100", "1000")),
                    new Lesson("2-3", "Thời gian", "Hẹn giờ, nói ngày trong tuần, buổi trong ngày",
                            "Thời gian thường được ra dấu đầu câu để đặt bối cảnh: \"Hôm qua – mẹ – mệt\".",
                            w("giờ", "phút", "ngày", "tuần", "tháng", "hôm qua", "buổi sáng", "buổi tối", "chủ nhật", "mỗi ngày"),
                            s("Tám giờ sáng.", "buổi sáng", "8", "giờ"),
                            s("Hẹn bạn chủ nhật.", "chủ nhật", "hẹn", "bạn"),
                            s("Bạn đi lúc nào?", "bạn", "đi", "lúc nào")),
                    new Lesson("2-4", "Ăn uống", "Gọi món, hỏi người khác muốn ăn uống gì",
                            "Gọi món: chỉ vào món trên thực đơn rồi ra dấu số lượng bằng ngón tay.",
                            w("cơm", "nước", "uống", "bánh mì", "phở", "sữa", "trà", "cà phê", "no", "nấu ăn"),
                            s("Bạn uống gì?", "bạn", "uống", "là gì"),
                            s("Mẹ nấu ăn.", "mẹ", "nấu ăn"),
                            s("Tôi muốn uống cà phê.", "muốn", "uống", "cà phê")),
                    new Lesson("2-5", "Ở nhà", "Nói về các phòng, việc nhà, đồ dùng quen thuộc",
                            "Hỏi \"ở đâu\": ra dấu nơi cần tìm rồi nhướn mày, nhìn quanh.",
                            w("nhà", "phòng ngủ", "phòng bếp", "nhà vệ sinh", "tắm", "ngủ", "giặt quần áo", "rửa bát", "điện thoại", "ti-vi"),
                            s("Bố đang ngủ.", "bố", "ngủ"),
                            s("Tôi tắm buổi tối.", "buổi tối", "tắm")),
                    new Lesson("2-6", "Cảm xúc", "Nói mình đang vui, mệt, sợ hay bực",
                            "Nét mặt là một phần của ký hiệu cảm xúc: vui thì cười, sợ thì mắt mở to.",
                            w("vui mừng", "hạnh phúc", "yêu", "ghét", "sợ hãi", "mệt", "khóc", "bực mình", "thích thú", "hồi hộp"),
                            s("Hôm qua mẹ mệt.", "hôm qua", "mẹ", "mệt"),
                            s("Tôi yêu gia đình.", "yêu", "gia đình"))),
            new Level(3, "Trung cấp", "A2", "Tự đi lại, đi học, khám bệnh và xử lý tình huống khẩn cấp",
                    new Lesson("3-1", "Đi lại", "Hỏi đường, đi xe buýt, taxi, qua đường an toàn",
                            "Chỉ hướng bằng cả cánh tay, mắt nhìn theo tay để người đối diện dễ theo.",
                            w("đi", "xe buýt", "xe máy", "taxi", "tàu hỏa", "máy bay", "sang đường", "ngã tư", "đèn đỏ", "đèn xanh"),
                            s("Bạn đi xe buýt.", "bạn", "đi", "xe buýt"),
                            s("Đèn đỏ, dừng lại!", "đèn đỏ", "dừng lại")),
                    new Lesson("3-2", "Ở trường", "Nói chuyện với thầy cô, bạn học về bài vở",
                            "Muốn phát biểu trong lớp: giơ tay, đợi thầy cô nhìn mình rồi mới ra dấu.",
                            w("học", "trường học", "lớp học", "thầy giáo", "cô giáo", "học sinh", "sách", "bút", "viết", "đọc"),
                            s("Học sinh đọc sách.", "học sinh", "đọc", "sách"),
                            s("Cô giáo nói, em không hiểu.", "cô giáo", "nói", "không hiểu")),
                    new Lesson("3-3", "Sức khỏe", "Kể triệu chứng khi đi khám bệnh",
                            "Chỉ vào chỗ đau trên cơ thể rồi ra dấu \"đau\" – nhanh và rõ hơn mô tả.",
                            w("bác sĩ", "bệnh viện", "khám bệnh", "đau", "đau bụng", "sốt", "ho", "thuốc", "y tá", "mệt mỏi"),
                            s("Mẹ bị đau bụng.", "mẹ", "đau bụng"),
                            s("Bác sĩ khám bệnh.", "bác sĩ", "khám bệnh"),
                            s("Tôi bị sốt và ho.", "sốt", "ho")),
                    new Lesson("3-4", "Khẩn cấp", "Báo tai nạn, xin giúp đỡ, gọi công an, cấp cứu",
                            "Trong tình huống khẩn cấp hãy dùng thêm Thẻ khẩn cấp trong app để người nghe hiểu ngay.",
                            w("cấp cứu", "giúp đỡ", "nguy hiểm", "tai nạn", "công an", "cảnh sát", "xe cứu thương", "chảy máu", "lửa", "đứt tay"),
                            s("Có tai nạn, gọi xe cứu thương!", "tai nạn", "xe cứu thương"),
                            s("Nguy hiểm, giúp tôi với!", "nguy hiểm", "giúp đỡ")),
                    new Lesson("3-5", "Mua sắm và dịch vụ", "Mua vé, thuê phòng, hỏi người bán hàng",
                            "Giá tiền: ra dấu số rồi đến đơn vị; khi cần chính xác hãy viết ra giấy hoặc dùng Câu nhanh.",
                            w("cửa hàng", "người bán hàng", "mua vé", "vé", "thuê", "khách sạn", "đẹp", "xấu", "mới", "tiết kiệm"),
                            s("Mua vé tàu hỏa.", "mua vé", "tàu hỏa"),
                            s("Khách sạn mới, đẹp.", "khách sạn", "mới", "đẹp")))));

    private Course() {}

    public static Lesson lesson(String id) {
        for (Level lv : LEVELS) for (Lesson l : lv.lessons) if (l.id.equals(id)) return l;
        return null;
    }

    public static Level level(String testId) {
        for (Level lv : LEVELS) if (lv.testId().equals(testId)) return lv;
        return null;
    }

    public static boolean passed(int correct, int total) {
        return total > 0 && correct * 100 >= PASS_PERCENT * total;
    }

    public static int percent(int correct, int total) {
        return total > 0 ? correct * 100 / total : 0;
    }

    /** Xong bài khi đạt bài kiểm tra của bài hoặc đạt kiểm tra cuối cấp. Bài chữ cái không tính (luyện tùy thích). */
    public static boolean done(Lesson l, Map<String, Integer> best) {
        return isPass(best.get(l.id)) || isPass(best.get(l.level.testId()));
    }

    public static boolean levelDone(Level lv, Map<String, Integer> best) {
        if (isPass(best.get(lv.testId()))) return true;
        for (Lesson l : lv.lessons) if (!l.alphabet && !done(l, best)) return false;
        return true;
    }

    /** Số bài đã xong / tổng số bài có kiểm tra của một cấp. */
    public static int[] count(Level lv, Map<String, Integer> best) {
        int done = 0, total = 0;
        for (Lesson l : lv.lessons) {
            if (l.alphabet) continue;
            total++;
            if (done(l, best)) done++;
        }
        return new int[]{done, total};
    }

    /** Bài nên học tiếp: bài đầu tiên chưa xong theo thứ tự lộ trình (null = đã xong cả lộ trình). */
    public static Lesson next(Map<String, Integer> best) {
        for (Level lv : LEVELS)
            for (Lesson l : lv.lessons) if (!l.alphabet && !done(l, best)) return l;
        return null;
    }

    /** Bài kế tiếp theo thứ tự lộ trình (kể cả bài chữ cái), null nếu là bài cuối. */
    public static Lesson after(Lesson cur) {
        boolean found = false;
        for (Level lv : LEVELS)
            for (Lesson l : lv.lessons) {
                if (found) return l;
                if (l == cur) found = true;
            }
        return null;
    }

    private static boolean isPass(Integer pct) {
        return pct != null && pct >= PASS_PERCENT;
    }
}
