package com.signbridge.data;

/** Một mục từ điển VSL: một từ/cụm từ mà mô hình nhận dạng được và có quỹ đạo ký hiệu mẫu để xem. */
public class SignEntry {
    public long id;
    /** Mã ổn định = nhãn của mô hình (vsl_labels.txt); dùng để lưu yêu thích, tiến độ, quỹ đạo mẫu. */
    public String code;
    public String phrase;
    public String topic;
    /** Từ khóa/đồng nghĩa (phân tách bằng dấu phẩy) để khớp lời nói → ký hiệu. */
    public String keywords;
    /** true = đã đánh giá trên người ký lạ (giao thức signer-independent). */
    public boolean verified;
    public boolean favorite;
    /** true = ký hiệu do người dùng tự dạy (few-shot), không có quỹ đạo mẫu. */
    public boolean custom;
}
