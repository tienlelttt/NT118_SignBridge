package com.signbridge.data;

import com.signbridge.R;

/** Chủ đề từ điển / nhóm câu nhanh và màu sắc tương ứng. */
public final class Topics {
    public static final String COMMUNICATION = "Giao tiếp";
    public static final String FAMILY = "Gia đình";
    public static final String MEDICAL = "Y tế";
    public static final String EMERGENCY = "Khẩn cấp";
    public static final String SCHOOL = "Trường học";
    public static final String FOOD = "Ăn uống";
    public static final String HOME = "Nhà cửa";
    public static final String TRAVEL = "Đi lại";
    public static final String NATURE = "Thiên nhiên";
    public static final String OTHER = "Khác";
    // Nhóm câu nhanh
    public static final String DAILY = "Đời sống";
    public static final String SHOPPING = "Mua sắm";

    public static final String[] DICTIONARY = {COMMUNICATION, EMERGENCY, MEDICAL, FAMILY, SCHOOL, FOOD, HOME, TRAVEL,
            NATURE, OTHER};
    public static final String[] CARDS = {EMERGENCY, MEDICAL, DAILY, SHOPPING, SCHOOL};

    // Từ khóa xếp chủ đề theo thứ tự ưu tiên (khớp theo từ trong nhãn, nhãn dùng khoảng trắng)
    private static final String[][] RULES = {
            {EMERGENCY, "cấp cứu", "công an", "nguy hiểm", "cháy", "tai nạn", "cứu", "chảy máu", "tự vệ", "chết",
                    "xe cứu thương", "bộ đội"},
            {MEDICAL, "bác sĩ", "bệnh", "thuốc", "sốt", "đau", "khám", "tiêm", "ho", "mổ", "sưng", "y tế", "sức khỏe",
                    "châm cứu", "cảm cúm", "chữa", "ốm", "y tá", "răng", "mệt", "khỏe", "di truyền"},
            {COMMUNICATION, "chào", "cảm ơn", "xin", "giúp đỡ", "hiểu", "không hiểu", "hỏi", "trả lời", "nói", "nghe",
                    "đúng", "sai", "tốt", "kém", "yêu", "thương", "vui", "buồn", "muốn", "không", "có", "biết",
                    "liên lạc", "điện thoại", "tên", "tuổi", "đợi", "chú ý", "hạnh phúc", "tình cảm", "lễ phép",
                    "thật thà", "tự tin", "người quen", "là gì", "thế nào", "vì sao", "lúc nào", "nhà vệ sinh"},
            {FAMILY, "bố", "mẹ", "ông", "bà", "anh", "chị", "em", "cháu", "chồng", "vợ", "con nuôi", "họ hàng",
                    "gia đình", "chú rể", "người yêu", "cô dâu"},
            {SCHOOL, "học", "trường", "lớp", "bút", "vở", "sách", "thước", "môn", "giáo", "bảng", "phấn", "bài",
                    "điểm", "kiểm tra", "đọc", "viết", "vẽ", "hiệu trưởng", "dấu", "com pa", "ê ke", "cục tẩy",
                    "giấy", "que tính", "kể chuyện", "phát biểu", "ôn tập", "đội viên", "đoàn viên", "giấy khen"},
            {FOOD, "ăn", "uống", "cơm", "bánh", "phở", "xôi", "quả", "rau", "nước", "sữa", "trà", "cà phê", "kem",
                    "kẹo", "muối", "mắm", "canh", "trứng", "cá kho", "mỳ", "sinh tố", "khoai", "bí", "cà", "dưa",
                    "bắp cải", "dầu ăn", "bát", "đũa", "thìa", "nồi", "chảo", "no", "đói", "khát", "nấu"},
            {HOME, "nhà", "phòng", "tủ", "ghế", "cửa", "quạt", "đèn điện", "điều hòa", "giường", "chăn", "gối",
                    "màn", "tường", "sàn", "bếp", "giặt", "lau", "quét", "rửa", "tắm", "xà phòng", "chổi", "khăn",
                    "ti-vi", "tivi", "công tắc", "chìa khóa", "đồng hồ", "ấm", "áo", "quần", "váy", "dép", "mũ",
                    "nón", "mặc", "cởi", "gội", "chải", "đệm"},
            {TRAVEL, "xe", "tàu", "đường", "đèn đỏ", "đèn xanh", "đèn vàng", "taxi", "ô tô", "ngã tư", "bến",
                    "nhà ga", "trạm", "vé", "hành khách", "lái", "phi công", "sang đường", "vỉa hè", "giao thông",
                    "đi", "về", "tham quan"},
            {NATURE, "con ", "cá", "chim", "cây", "hoa", "rừng", "sông", "suối", "biển", "núi", "trời", "nắng",
                    "mưa", "gió", "mặt trời", "mặt trăng", "sao", "đất", "cát", "đá", "bùn", "cầu vồng", "cầu vòng",
                    "thác", "sóng", "đồng cỏ", "bình minh"},
    };

    private Topics() {}

    /** Xếp một nhãn từ vựng VSL vào chủ đề theo từ khóa (khớp nguyên từ). */
    public static String of(String label) {
        String l = " " + label.toLowerCase(new java.util.Locale("vi")) + " ";
        for (String[] rule : RULES)
            for (int i = 1; i < rule.length; i++)
                if (l.contains(" " + rule[i].trim() + " ") || (rule[i].endsWith(" ") && l.contains(" " + rule[i])))
                    return rule[0];
        return OTHER;
    }

    /** @return {màu nền, màu chữ} (resource id) */
    public static int[] colors(String topic) {
        switch (topic) {
            case EMERGENCY: return new int[]{R.color.cat_emergency, R.color.cat_emergency_on};
            case MEDICAL: return new int[]{R.color.cat_medical, R.color.cat_medical_on};
            case SHOPPING:
            case FOOD: return new int[]{R.color.cat_shopping, R.color.cat_shopping_on};
            case SCHOOL: return new int[]{R.color.cat_school, R.color.cat_school_on};
            case FAMILY:
            case NATURE: return new int[]{R.color.cat_medical, R.color.cat_medical_on};
            default: return new int[]{R.color.cat_daily, R.color.cat_daily_on};
        }
    }
}
