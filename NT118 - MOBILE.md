## **ĐỀ TÀI 2: SIGNBRIDGE – ỨNG DỤNG PHIÊN DỊCH NGÔN NGỮ KÝ HIỆU HAI CHIỀU THỜI GIAN THỰC**

### **1\. Vấn đề thực tế (Problem Statement)**

* **Rào cản giao tiếp một chiều:** Người khiếm thính gặp rất nhiều khó khăn khi giao tiếp hàng ngày tại những nơi thiết yếu như bệnh viện, ngân hàng, trường học hay quán ăn vì phần lớn cộng đồng không biết ngôn ngữ ký hiệu.  
* **Hạn chế của giải pháp gõ chữ truyền thống:** Việc phải gõ văn bản qua lại trên ứng dụng ghi chú rất chậm, thiếu cảm xúc tự nhiên, bất tiện trong tình huống khẩn cấp và không phải người khiếm thính nào cũng thành thạo việc đọc/viết văn bản dài.

### **2\. Mục tiêu của ứng dụng (Objectives)**

* **Mục tiêu trực tiếp:** Tạo cầu nối giao tiếp tức thì, hai chiều giữa người khiếm thính và người nghe bình thường chỉ trên một chiếc điện thoại thông minh, hoạt động ổn định ngay cả khi không có Internet.  
* **Mục tiêu cộng đồng:** Cung cấp công cụ tự học ngôn ngữ ký hiệu cơ bản trực quan cho người thân, bạn bè và nhân viên dịch vụ.

### **3\. Đối tượng hướng tới (Target Audience)**

* **Nhóm 1:** Người khiếm thính, người gặp khó khăn về phát âm cần công cụ giao tiếp độc lập ngoài xã hội.  
* **Nhóm 2:** Người thân, giáo viên, nhân viên y tế, nhân viên giao dịch muốn giao tiếp với người khiếm thính.  
* **Nhóm 3:** Sinh viên, tình nguyện viên muốn học ngôn ngữ ký hiệu qua tương tác thực tế.

### **4\. Luồng nghiệp vụ cốt lõi (Business Logic & Workflow)**

1. **Chiều 1 – Người khiếm thính sang Người nghe (Sign $\rightarrow$ Text/Speech):** Người khiếm thính thực hiện động tác tay trước camera $\rightarrow$ Hệ thống trích xuất tọa độ khung xương bàn tay liên tục $\rightarrow$ Mô hình phân loại cử chỉ nhận diện từ/cụm từ $\rightarrow$ Ghép thành câu hoàn chỉnh hiển thị chữ lớn và tự động phát ra loa ngoài bằng giọng nói tiếng Việt.  
2. **Chiều 2 – Người nghe sang Người khiếm thính (Speech $\rightarrow$ Text/Animation):** Người nghe bấm nút Micro và nói tiếng Việt $\rightarrow$ Hệ thống chuyển giọng nói thành văn bản $\rightarrow$ Trích xuất các từ khóa chính và phát chuỗi hình ảnh động minh họa động tác ký hiệu tương ứng lên màn hình cho người khiếm thính theo dõi.  
3. **Nghiệp vụ luyện tập & chấm điểm:** Người học chọn một mẫu câu ký hiệu $\rightarrow$ Xem động tác mẫu và bật camera làm theo $\rightarrow$ Hệ thống so sánh góc khớp ngón tay thực tế với dữ liệu chuẩn để chấm điểm độ chính xác.

### **5\. Danh sách màn hình & Tính năng chi tiết**

* **Màn hình 1 – Hội Thoại Chia Đôi Màn Hình (Split-Screen Conversation):** Chia đôi giao diện đối xứng ngược chiều 180 độ để 2 người ngồi đối diện cùng nhìn vào 1 điện thoại đặt trên bàn; nửa dưới hiển thị camera nhận diện tay và hình động ký hiệu, nửa trên hiển thị chữ dịch to rõ và nút bấm nói.  
* **Màn hình 2 – Từ Điển Ngôn Ngữ Ký Hiệu (Sign Dictionary):** Kho mẫu câu giao tiếp thực tế phân loại theo chủ đề (*Chào hỏi, Y tế, Mua sắm, Khẩn cấp, Trường học*), hỗ trợ tìm kiếm nhanh và lưu mục yêu thích.  
* **Màn hình 3 – Luyện Tập Tương Tác (Interactive Practice):** Hiển thị hình ảnh động hướng dẫn từng bước kết hợp khung camera kiểm tra tư thế tay và thanh điểm số trực tiếp.  
* **Màn hình 4 – Lịch Sử Hội Thoại & Câu Thoại Nhanh:** Lưu lại các đoạn hội thoại quan trọng (ví dụ: lời dặn của bác sĩ) và bộ nút bấm nhanh các câu khẩn cấp thường dùng.

### **6\. Tính mới & Trọng tâm kỹ thuật**

* **Tính mới:** Thiết kế giao diện hội thoại đối xứng 180 độ trên cùng một thiết bị và khả năng phiên dịch hai chiều hoàn toàn **offline** (không phụ thuộc đường truyền mạng hay máy chủ đám mây).  
* **Trọng tâm kỹ thuật:**  
  * Xử lý **On-Device AI** toàn diện: Kết hợp **CameraX** \+ **MediaPipe Hand Landmarker** trích xuất 21 điểm khớp bàn tay và **TensorFlow Lite (TFLite)** phân loại cử chỉ theo thời gian thực.  
  * Tối ưu đa luồng bằng cơ chế cờ kiểm soát khung hình (isProcessing) trên Background Thread để duy trì tốc độ khung hình mượt mà.  
  * Khai thác **Android Text-to-Speech (TTS)**, **SpeechRecognizer** và **SQLite** lưu trữ bộ từ điển ký hiệu.

### **Tổ chức Điều hướng (Bottom Navigation 4 Tab) & Lộ trình 4 Tuần**

* **Tab 1 – Phiên dịch (Translate):** Màn hình hội thoại 2 chiều (Split-screen / Handheld) \+ Thanh gợi ý từ \+ TTS/STT.  
* **Tab 2 – Câu nhanh (Quick Cards):** Bảng thẻ giao tiếp khẩn cấp & đời sống (phát loa \+ phóng to chữ 1 chạm).  
* **Tab 3 – Từ điển & Học (Learn):** Kho từ điển ký hiệu (có quay chậm 0.5x) \+ Chế độ Camera luyện tập chấm điểm \+ Quiz.  
* **Tab 4 – Nhật ký & Hồ sơ (History):** Lịch sử các cuộc hội thoại đã lưu \+ Thẻ thông tin khẩn cấp \+ Cài đặt giọng đọc/giao diện.

