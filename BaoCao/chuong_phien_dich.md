# Phiên dịch hai chiều và mô hình trên thiết bị

SignBridge dùng một điện thoại cho hai người đối diện. Phía ký hiệu, CameraX chuyển khung hình tới MediaPipe Hand/Pose; VslLandmarks dựng chuỗi 53 điểm gồm hai bàn tay và thân trên. VslSegmenter cắt một ký hiệu rời, lấy mẫu 64 khung rồi VslClassifier suy luận bằng LiteRT. Đây là nhận dạng ký hiệu rời nối thành câu, chưa phải nhận dạng câu ký hiệu liên tục hay biểu cảm khuôn mặt.

Mô hình hiện có 1.173 nhãn, 447 nhãn đã kiểm định. Tự nhận chỉ áp dụng theo điều kiện lớp kiểm định/custom, điểm từ 0,70 và hơn ứng viên thứ hai 0,25. Các trường hợp chưa chắc đưa tối đa ba gợi ý cho người dùng chọn. Các ngưỡng này chưa được xác nhận bằng bài thử 30 từ ở ba điều kiện ánh sáng trên điện thoại thật.

TranslateFragment giữ dải từ và nháp hội thoại. Người dùng có thể ghép câu, gõ chữ, đọc to bằng TTS hoặc dùng ghép câu offline khi AI tắt/lỗi. Micro được tắt khi phát câu để tránh thu lại giọng đọc.

Chiều ngược lại dùng SpeechRecognizer cho tiếng Việt hoặc văn bản gõ. SignMatcher ưu tiên cụm dài, bỏ những thành phần theo bộ luật hiện có và trả ký hiệu khớp. SignAnimationView dựng hình động từ quỹ đạo khung xương trong vsl_refs.bin. Phụ đề tô đậm phần có ký hiệu; phần chưa có ký hiệu vẫn cần được đọc bằng chữ. Không mô tả đây là dịch đầy đủ mọi từ tiếng Việt.

Người dùng có thể dạy một ký hiệu bằng năm mẫu embedding nhất quán. Mẫu không nhất quán bị từ chối; dữ liệu custom lưu trên máy, không cần huấn luyện lại mô hình. Phiên dịch, câu nhanh và thẻ khẩn cấp không yêu cầu đăng nhập.

Số liệu mô hình được kế thừa từ báo cáo huấn luyện nguồn: 447 từ top-1 58,2%, top-3 72,8%; 195 từ cốt lõi top-1 62,2%, top-3 76,4% trên người ký lạ VieSign. Lần tích hợp mã không huấn luyện lại hoặc tạo số đo độ chính xác mới.
