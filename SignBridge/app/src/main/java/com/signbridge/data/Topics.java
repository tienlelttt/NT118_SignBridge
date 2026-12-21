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
    public static final String ANIMALS = "Con vật";
    public static final String FEELINGS = "Cảm xúc";
    public static final String TIME = "Thời gian";
    public static final String LETTERS = "Chữ & số";
    public static final String BODY = "Cơ thể";
    public static final String PLAY = "Vui chơi";
    public static final String WORK = "Nghề & xã hội";
    public static final String FESTIVAL = "Lễ, ngày kỷ niệm";
    public static final String ACTIONS = "Hoạt động";
    public static final String OTHER = "Khác";
    // Nhóm câu nhanh
    public static final String DAILY = "Đời sống";
    public static final String SHOPPING = "Mua sắm";

    /** Tăng khi đổi luật xếp chủ đề để máy đã cài xếp lại từ điển (DbHelper.syncDictionary). */
    public static final int VERSION = 2;

    public static final String[] DICTIONARY = {COMMUNICATION, FEELINGS, FAMILY, TIME, LETTERS, FOOD, HOME, BODY, MEDICAL,
            EMERGENCY, SCHOOL, TRAVEL, ANIMALS, NATURE, PLAY, WORK, FESTIVAL, ACTIONS, OTHER};
    public static final String[] CARDS = {EMERGENCY, MEDICAL, DAILY, SHOPPING, SCHOOL};

    // Từ khóa xếp chủ đề theo thứ tự ưu tiên (khớp theo từ trong nhãn, nhãn dùng khoảng trắng)
    private static final String[][] RULES = {
            // Ngoại lệ: cụm từ mà từ khóa chung bên dưới sẽ xếp nhầm
            {BODY, "bàn tay"},
            {PLAY, "bóng bàn", "vui chơi", "hoạt hình", "phim hoạt hình", "văn nghệ", "kéo co", "ghép hình"},
            {WORK, "cửa hàng", "thợ xây", "công nhân", "thuỷ điện", "thủy điện", "cung điện", "nhà nước", "nhà văn hóa",
                    "nước việt nam", "nước anh", "nước bra xin", "nước cam pu chia", "nước phi líp pin", "người mẫu"},
            {FOOD, "bít tết"},
            {NATURE, "cây thân gỗ", "cây cổ thụ", "hoàng hôn", "không khí", "bảo vệ môi trường"},
            {HOME, "sữa rửa mặt", "sữa tắm", "vòi nước", "đầu đĩa", "sơ mi", "quần bò", "giấy ăn", "đánh răng"},
            {TIME, "chủ nhật", "tuần sau", "tuần trước", "ngày xưa", "thường xuyên"},
            {SCHOOL, "chữa bài", "dấu hỏi", "tiếng anh", "giờ ra chơi", "giờ ngoại khóa"},
            {TRAVEL, "con đường", "đường hàng không"},
            {ACTIONS, "bắt đầu"},
            {FEELINGS, "anh dũng"},
            {ANIMALS, "dê mẹ"},
            {FESTIVAL, "ngày quốc tế", "ngày giải phóng", "ngày thành lập", "ngày thương bình", "ngày người khuyết tật",
                    "ngày phụ nữ", "ngày ngôn ngữ", "ngày thầy thuốc", "ngày gia đình", "ngày của", "ngày giỗ",
                    "lễ hội", "lễ nô en", "lễ halloween", "chúc tết", "tết hàn thực", "tết trung thu", "trung thu", "chúc mừng", "chúc thọ", "liên hoan",
                    "đám cưới", "rằm", "ngũ quả", "thiệp sinh nhật", "ngày sinh", "kỉ niệm", "khai giảng", "bế giảng"},
            {EMERGENCY, "cấp cứu", "công an", "cảnh sát", "nguy hiểm", "cháy", "tai nạn", "cứu hộ", "chảy máu",
                    "tự vệ", "chết", "xe cứu thương", "bộ đội", "cướp", "người xấu", "lửa", "ngập lụt", "lốc xoáy",
                    "giông bão", "an toàn", "sống sót"},
            {MEDICAL, "bác sĩ", "bệnh", "thuốc", "sốt", "đau", "khám", "tiêm", "ho", "mổ", "sưng", "y tế", "sức khỏe",
                    "châm cứu", "cảm cúm", "chữa", "ốm", "y tá", "răng", "mệt", "khỏe", "di truyền", "bó bột", "nhiệt kế",
                    "ung thư", "khẩu trang", "sổ mũi", "trầy xước", "đứt tay", "gãy", "xanh xao", "thú y", "trạm y tế"},
            {COMMUNICATION, "chào", "cảm ơn", "xin", "giúp đỡ", "hiểu", "không hiểu", "hỏi", "trả lời", "nói", "nghe",
                    "đúng", "sai", "tốt", "kém", "muốn", "không", "có", "biết", "liên lạc", "điện thoại", "tên", "tuổi",
                    "đợi", "chú ý", "người quen", "người lạ", "là gì", "thế nào", "vì sao", "lúc nào", "bao giờ", "ai",
                    "hay là", "hoặc", "nhưng", "vẫn", "mời", "hẹn", "chia tay", "giao tiếp", "phiên dịch", "đúng không",
                    "phải không", "bạn", "chúng tôi", "bảo", "kêu", "từ chối", "thông tin", "ví dụ", "vấn đề", "ý nghĩa",
                    "nhầm", "chính xác", "bình thường", "mách", "kí tên", "địa chỉ", "mật khẩu"},
            {FAMILY, "bố", "mẹ", "ông", "bà", "anh", "chị", "em", "cháu", "chồng", "vợ", "con nuôi", "con đẻ", "con dâu",
                    "họ hàng", "gia đình", "chú rể", "người yêu", "cô dâu", "chú", "bé trai", "trẻ", "trẻ em", "trẻ con",
                    "người lớn", "già", "sinh đôi", "sinh đẻ", "nữ", "bạn gái", "bạn trai", "ông bà"},
            {FEELINGS, "vui", "buồn", "yêu", "thương", "ghét", "sợ", "hãi", "khóc", "bực", "hối hận", "ân hận", "tiếc",
                    "hồi hộp", "dỗi", "ghen", "e thẹn", "thích", "hạnh phúc", "tình cảm", "lễ phép", "thật thà",
                    "tự tin", "chăm chỉ", "lười", "lười biếng", "ngoan", "hư", "hiền lành", "độc ác", "thông minh",
                    "nghiêm khắc", "nhân hậu", "lạnh lùng", "khó chịu", "thoải mái", "vô duyên", "nói dối", "nhường nhịn",
                    "đoàn kết", "cố gắng", "quyết tâm", "tôn trọng", "vâng lời", "tự lập", "dám làm", "không dám", "xinh",
                    "đẹp", "xấu", "chống đối", "phản bội", "hi vọng", "mắng", "trêu", "tham ăn", "ham chơi", "hoảng sợ",
                    "nghi ngờ", "hi sinh", "anh dũng", "chăm sóc", "tưởng tượng", "trông chờ", "ấm áp", "bình an",
                    "yếu", "phạt", "tranh giành", "không nghe lời", "không quen", "thiếu thốn", "vất vả", "rực rỡ"},
            {SCHOOL, "học", "trường", "lớp", "bút", "vở", "sách", "thước", "môn", "giáo", "bảng", "phấn", "bài",
                    "điểm", "kiểm tra", "đọc", "viết", "vẽ", "hiệu trưởng", "dấu", "com pa", "ê ke", "cục tẩy", "tẩy",
                    "giấy", "que tính", "kể chuyện", "phát biểu", "ôn tập", "đội viên", "đoàn viên", "giấy khen", "thầy cô",
                    "chính tả", "thơ", "văn", "ngữ pháp", "tập làm văn", "thi cử", "thi đua", "học kì", "năm học",
                    "thời khóa biểu", "hình", "góc", "đường thẳng", "đoạn thẳng", "song song", "chu vi", "bán kính",
                    "đường kính", "chiều dài", "chiều rộng", "cộng", "nhân", "chia", "chia ba", "chia đôi", "đại số",
                    "số thập phân", "giá trị", "héc tô", "mét vuông", "ngoặc đơn", "từ trái nghĩa", "tô màu", "màu",
                    "đồ dùng học tập", "cặp sách", "ba lô", "giá vẽ", "hồ dán", "đất nặn", "nặn", "thủ công", "mi",
                    "kha", "đội sao đỏ", "trúng tuyển", "nhập trường", "lớp trưởng", "lớp phó", "hội trường", "kết nạp",
                    "tổng kết", "thực hành", "tìm hiểu", "kết quả", "nội dung", "trung bình", "giỏi", "dán", "kéo",
                    "băng dính", "máy tính bỏ túi", "tờ giấy", "tờ báo"},
            {FOOD, "ăn", "uống", "cơm", "bánh", "phở", "xôi", "quả", "rau", "nước", "sữa", "trà", "cà phê", "kem",
                    "kẹo", "muối", "mắm", "canh", "trứng", "cá kho", "mỳ", "sinh tố", "khoai", "bí", "cà", "dưa",
                    "bắp cải", "dầu ăn", "bát", "đũa", "thìa", "nồi", "chảo", "no", "đói", "khát", "nấu", "bún", "chả cá",
                    "bít tết", "thịt", "gạo", "củ", "ngô", "táo", "cam", "chuối", "nho", "xoài", "khóm dứa", "nấm",
                    "thạch", "tương ớt", "rượu", "cay", "mặn", "ngọt", "nhạt", "thơm", "cốc", "chén", "đĩa", "ấm trà",
                    "mâm", "nhặt rau", "rửa chén", "rửa bát", "cái thìa", "gừng"},
            {ANIMALS, "con", "cá", "chim", "gà", "bò", "trâu", "lợn", "chó", "mèo", "voi", "hổ", "ngựa", "khỉ", "dê",
                    "cừu", "vịt", "ngỗng", "nghé", "chuột", "gấu", "côn trùng", "loài vật", "thú dữ", "sủa", "đàn bướm",
                    "chăn nuôi", "bể cá", "bẫy chuột", "chó sói", "chó xù", "cá heo", "cá voi", "cá sấu", "cá vàng"},
            {TRAVEL, "xe", "tàu", "đường", "đèn đỏ", "đèn xanh", "đèn vàng", "taxi", "ô tô", "ngã tư", "bến",
                    "nhà ga", "trạm", "vé", "hành khách", "lái", "phi công", "sang đường", "vỉa hè", "giao thông",
                    "đi", "về", "tham quan", "máy bay", "sân bay", "ca nô", "phà", "thuyền", "cầu vượt", "dừng lại",
                    "lên xe", "xuống xe", "ra ngoài", "đi dạo", "khách sạn", "cắm trại", "lều trại", "bản đồ", "đèo",
                    "đường làng", "toa xe", "còi", "cột điện", "bốt điện"},
            {HOME, "nhà", "phòng", "tủ", "ghế", "cửa", "quạt", "đèn điện", "điều hòa", "giường", "chăn", "gối",
                    "màn", "tường", "sàn", "bếp", "giặt", "lau", "quét", "rửa", "tắm", "xà phòng", "chổi", "khăn",
                    "ti-vi", "tivi", "công tắc", "chìa khóa", "đồng hồ", "ấm", "áo", "quần", "váy", "dép", "mũ",
                    "nón", "mặc", "cởi", "gội", "chải", "đệm", "giày", "tất", "găng tay", "sơ mi", "vải", "tấm vải",
                    "kẹp tóc", "bờm tóc", "dây buộc tóc", "mắt kính", "đồng phục", "phơi", "phơi đồ", "gấp quần áo",
                    "cất quần áo", "hót rác", "rác", "thùng rác", "vứt rác", "đầu đĩa", "đài casset", "máy", "điện",
                    "dây điện", "nạp điện", "bật lửa", "bàn", "kệ sách", "rèm", "thảm", "chiếu", "cái chiếu", "võng",
                    "bàn thờ", "lọ hoa", "vòi nước", "bồn", "cầu thang", "mái", "sân", "ban công", "hàng rào", "vườn",
                    "điều khiển", "buông màn", "súc miệng", "đánh răng", "sữa tắm", "bông tắm", "sạch", "bẩn", "sắp xếp",
                    "cặp", "vòng tay", "đồng hồ đeo tay", "sắt", "gỗ", "sơn", "xây", "khoan", "nhà sàn", "nhà rông"},
            {PLAY, "chơi", "bóng", "cầu lông", "cầu trượt", "đá cầu", "bắn bi", "nhảy dây", "kéo co", "thả diều",
                    "búp bê", "đồ chơi", "trò chơi", "ghép hình", "bập bênh", "xích đu", "đu quay", "múa", "hát",
                    "nhảy múa", "văn nghệ", "phim", "hoạt hình", "thể dục", "đội kèn", "đội trống", "đánh trống",
                    "trống", "công viên", "thắng", "thua", "luật chơi", "bắt đền", "nghệ thuật", "bức tranh",
                    "máy ảnh", "rong chơi", "nghỉ hè", "nghỉ ngơi", "người mẫu"},
            {WORK, "thợ", "công nhân", "nông dân", "ca sĩ", "diễn viên", "kiến trúc sư", "phóng viên", "chuyên gia",
                    "chủ tịch", "thủ tướng", "tổng thống", "nhà nước", "toà án", "bán hàng", "bán buôn", "dịch vụ",
                    "phục vụ", "làm việc", "công nghiệp", "cửa hàng", "nhập ngũ", "dân tộc", "xã hội", "quận", "huyện",
                    "quê", "trung quốc", "lào", "nhật", "mexico", "mã lai", "liên bang nga", "thừa thiên",
                    "thuê", "tiết kiệm", "họp", "họp nhóm", "đại diện", "ủy quyền", "quyền lợi", "hệ thống", "lĩnh vực",
                    "thiết kế", "kinh nghiệm", "thuỷ điện", "thủy điện", "cung điện", "chùa", "người xưa", "bón phân",
                    "trồng cây", "tưới cây", "thành lập", "nhà văn hóa", "máy in", "máy vi tính", "máy tính"},
            {BODY, "tay", "chân", "mắt", "mũi", "miệng", "tai", "đầu", "bụng", "lưng", "cổ", "tóc", "má", "tim",
                    "gan", "phổi", "thận", "não", "ruột", "xương", "dạ dày", "da", "ngón chân", "bàn tay", "trọc đầu",
                    "đen láy", "tóc ngắn", "da ngăm", "da trắng", "sinh sản", "sống"},
            {ACTIONS, "chạy", "đứng", "ngồi", "nằm", "ngủ", "thức", "ôm", "hôn", "ngã", "mở", "đóng", "bật", "tắt",
                    "xem", "nhìn", "liếc nhìn", "ngửi", "thổi", "chặt", "phá", "xé", "bắt đầu", "kết thúc", "tiếp tục",
                    "chuẩn bị", "chọn lựa", "quyết định", "xuất hiện", "tham dự", "thăm hỏi", "trông nom", "ưu tiên",
                    "xếp hàng", "hàng dọc", "hàng ngang", "vòng tròn", "suýt", "giảm", "bớt", "thừa", "hỏng", "mới",
                    "xưa", "đặc biệt", "liên quan", "gián tiếp", "cơ hội", "tự do", "sự", "xuyên", "trên", "dưới",
                    "trong", "ngoài", "trước", "sau", "cạnh", "bên cạnh", "vị trí", "thẳng", "tròn trịa", "trắng muốt",
                    "đỉnh", "cần không", "nên không", "muốn không", "không cho", "không nên", "không muốn"},
            {TIME, "giờ", "phút", "giây", "ngày", "tuần", "tháng", "năm", "buổi", "sáng", "tối", "trưa", "chiều",
                    "đêm", "hôm qua", "mùa", "chủ nhật", "thứ", "hàng ngày", "mỗi ngày", "một tiếng", "rưỡi", "ngày nay",
                    "ngày xưa", "quanh năm", "thường xuyên", "cuối năm", "cuối tháng", "tuần này", "tuần sau",
                    "tuần trước", "năm ngoái", "năm tới", "ngày tháng"},
            {NATURE, "cây", "hoa", "rừng", "sông", "suối", "biển", "núi", "trời", "nắng", "mưa", "gió", "mặt trời",
                    "mặt trăng", "sao", "đất", "cát", "đá", "bùn", "cầu vồng", "cầu vòng", "thác", "sóng", "đồng cỏ",
                    "bình minh", "hoàng hôn", "mây", "sấm sét", "không khí", "lá cây", "cỏ", "sỏi", "hồ", "đồi", "tre",
                    "ao", "bảo vệ môi trường", "cảnh vật", "ngọn cây", "thân cây", "vũ trụ"},
    };

    private Topics() {}

    /** Xếp một nhãn từ vựng VSL vào chủ đề theo từ khóa (khớp nguyên từ). */
    public static String of(String label) {
        String t = label.trim();
        if (t.matches("[0-9 ]+") || t.length() == 1) return LETTERS; // chữ số, chữ cái đánh vần
        String l = " " + t.toLowerCase(new java.util.Locale("vi")) + " ";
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
            case FEELINGS:
            case NATURE:
            case ANIMALS: return new int[]{R.color.cat_medical, R.color.cat_medical_on};
            case TIME:
            case LETTERS:
            case PLAY: return new int[]{R.color.cat_school, R.color.cat_school_on};
            default: return new int[]{R.color.cat_daily, R.color.cat_daily_on};
        }
    }
}
