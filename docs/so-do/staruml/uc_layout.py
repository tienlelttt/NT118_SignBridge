# Sơ đồ Use Case: toạ độ đặt tay theo kiểu sơ đồ mẫu.
# Use Case gốc ở giữa, các extend bao quanh, include nằm bên phải; actor nối bằng đường thẳng không mũi tên.

def U(i, name, cx, cy, w=200, h=50):
    return {"id": i, "kind": "usecase", "name": name, "x1": cx - w // 2, "y1": cy - h // 2, "x2": cx + w // 2, "y2": cy + h // 2}

def A(i, name, cx, cy):
    return {"id": i, "kind": "actor", "name": name, "x1": cx - 25, "y1": cy - 40, "x2": cx + 25, "y2": cy + 40}

def L(kind, a, b):
    return {"kind": kind, "from": a, "to": b, "style": 1}

def uc_diagram(name, nodes, rels, subject=None):
    d = {"kind": "usecase", "name": name, "nodes": nodes, "links": [L(*r) for r in rels]}
    if subject:
        d["subject"] = subject
    return d

def uc_overview():
    # Một tác nhân duy nhất (ai cũng dùng được app), đặt giữa hai cột Use Case để các đường nối không cắt nhau
    left = [("pd", "Phiên dịch ký hiệu sang chữ"), ("pdn", "Phiên dịch lời nói sang ký hiệu"), ("dtcn", "Dùng thẻ câu nhanh"),
            ("qltcn", "Quản lý thẻ câu nhanh"), ("qltkc", "Quản lý thẻ khẩn cấp"), ("gtg", "Gọi trợ giúp khẩn cấp"),
            ("tctd", "Tra cứu từ điển"), ("lt", "Luyện tập với camera"), ("quiz", "Làm quiz và ôn tập")]
    right = [("dk", "Đăng ký"), ("dn", "Đăng nhập"), ("dx", "Đăng xuất"), ("xtk", "Xóa tài khoản"), ("luu", "Lưu hội thoại"),
             ("qlht", "Quản lý hội thoại đã lưu"), ("ttht", "Xem thành tích học tập"), ("day", "Dạy ký hiệu riêng"),
             ("cd", "Cài đặt ứng dụng")]
    n, pos = [], {}
    ax, ay, step = 620, 60 + 4 * 66, 66
    for col, cx in ((left, ax - 460), (right, ax + 460)):
        for i, (uid, name) in enumerate(col):
            cy = 60 + i * step
            n.append(U(uid, name, cx, cy, 230, 44)); pos[uid] = (cx, cy)
    n += [A("nd", "Người dùng", ax, ay),
          U("qmk", "Quên mật khẩu", pos["dn"][0] + 300, pos["dn"][1], 190, 44),
          U("tt", "Tóm tắt hội thoại bằng AI", pos["qlht"][0] + 300, pos["qlht"][1], 230, 44),
          A("ai", "Dịch vụ AI (Gemini)", pos["qlht"][0] + 560, pos["qlht"][1])]
    r = [("assoc", "nd", u) for u, _ in left + right]
    r += [("assoc", "ai", "tt"), ("extend", "qmk", "dn"), ("extend", "tt", "qlht")]
    return uc_diagram("02_uc_tong_quat", n, r, {"name": "Hệ thống SignBridge", "x1": 20, "y1": 10, "x2": 1500, "y2": 640})

def uc_details():
    out = []
    out.append(uc_diagram("02_uc_phien_dich", [
        U("pd", "Phiên dịch ký hiệu sang chữ", 210, 180, 230),
        U("chon", "Chọn ứng viên ký hiệu", 210, 60), U("ghep", "Ghép câu bằng AI", 480, 70),
        U("go", "Gõ chữ để đọc to", 210, 300), U("nd", "Nhận dạng ký hiệu qua camera", 620, 180, 240),
        U("doc", "Đọc to câu", 560, 290), U("dv", "Đánh vần chữ cái", 565, 235),
        U("pdn", "Phiên dịch lời nói sang ký hiệu", 210, 520, 240),
        U("phude", "Phụ đề liên tục", 210, 405), U("trich", "Trích ký hiệu bằng AI", 480, 420),
        U("gonghe", "Gõ chữ trả lời", 210, 640), U("ndgn", "Nhận dạng giọng nói", 620, 520),
        U("anim", "Phát hình động ký hiệu", 560, 630),
    ], [("extend", "chon", "pd"), ("extend", "ghep", "pd"), ("extend", "go", "pd"),
        ("include", "pd", "nd"), ("extend", "doc", "pd"), ("extend", "dv", "pd"),
        ("extend", "phude", "pdn"), ("extend", "trich", "pdn"), ("extend", "gonghe", "pdn"),
        ("extend", "ndgn", "pdn"), ("extend", "anim", "pdn")]))
    out.append(uc_diagram("02_uc_cau_nhanh", [
        U("ql", "Quản lý thẻ câu nhanh", 200, 190), U("them", "Thêm thẻ", 200, 70),
        U("sua", "Sửa thẻ", 460, 110), U("xoa", "Xóa thẻ", 460, 265), U("kp", "Khôi phục thẻ mặc định", 200, 315),
        U("ds", "Xem danh sách thẻ", 720, 190), U("loc", "Lọc thẻ theo nhóm", 720, 70),
        U("dung", "Dùng thẻ câu nhanh", 720, 330), U("to", "Phóng to và phát loa", 720, 445),
        U("qlkc", "Quản lý thẻ khẩn cấp", 200, 560), U("cn", "Cập nhật thẻ khẩn cấp", 200, 445),
        U("ht", "Hiển thị thẻ toàn màn hình", 200, 680, 220),
        U("gtg", "Gọi trợ giúp khẩn cấp", 470, 600), U("g115", "Gọi 115 / 114 / 113", 730, 560),
        U("gnt", "Gọi người thân", 730, 640), U("sms", "Nhắn tin người thân", 730, 720), U("docto", "Đọc to thông tin thẻ", 470, 730),
    ], [("extend", "them", "ql"), ("extend", "sua", "ql"), ("extend", "xoa", "ql"), ("extend", "kp", "ql"),
        ("extend", "ds", "ql"), ("include", "sua", "ds"), ("include", "xoa", "ds"), ("extend", "loc", "ds"),
        ("include", "dung", "ds"), ("include", "dung", "to"),
        ("extend", "cn", "qlkc"), ("extend", "ht", "qlkc"), ("include", "gtg", "ht"),
        ("extend", "g115", "gtg"), ("extend", "gnt", "gtg"), ("extend", "sms", "gtg"), ("extend", "docto", "gtg")]))
    out.append(uc_diagram("02_uc_hoc", [
        U("tc", "Tra cứu từ điển", 190, 180), U("loc", "Lọc theo chủ đề", 190, 60), U("tim", "Tìm kiếm không dấu", 190, 300),
        U("ct", "Xem chi tiết ký hiệu", 460, 180), U("yt", "Đánh dấu yêu thích", 460, 60), U("cham", "Xem chậm 0.5x", 460, 300),
        U("lt", "Luyện tập với camera", 740, 180), U("diem", "Chấm điểm bằng mô hình", 740, 60, 210),
        U("quiz", "Làm quiz và ôn tập", 190, 470), U("on", "Ôn tập ký hiệu đến hạn", 190, 580, 210),
        U("luu", "Lưu tiến độ học", 740, 330),
        U("tt", "Xem thành tích học tập", 460, 480, 210), U("mt", "Đặt mục tiêu ngày", 460, 600),
        U("day", "Dạy ký hiệu riêng", 740, 530), U("xday", "Xóa ký hiệu đã dạy", 740, 650),
    ], [("extend", "loc", "tc"), ("extend", "tim", "tc"), ("extend", "ct", "tc"),
        ("extend", "yt", "ct"), ("extend", "cham", "ct"), ("extend", "lt", "ct"), ("include", "lt", "diem"),
        ("extend", "on", "quiz"), ("extend", "luu", "lt"), ("extend", "luu", "quiz"),
        ("extend", "mt", "tt"), ("extend", "xday", "day")]))
    out.append(uc_diagram("02_uc_tai_khoan", [
        U("qltk", "Quản lý tài khoản", 210, 200), U("dk", "Đăng ký", 210, 80), U("dn", "Đăng nhập", 480, 120),
        U("qmk", "Quên mật khẩu", 740, 120), U("dx", "Đăng xuất", 480, 280), U("xtk", "Xóa tài khoản", 210, 320),
        U("qlht", "Quản lý hội thoại đã lưu", 210, 520, 230), U("luu", "Lưu hội thoại", 210, 400),
        U("ct", "Xem chi tiết hội thoại", 480, 520, 210),
        U("cs", "Chia sẻ hội thoại", 740, 420), U("tt", "Tóm tắt hội thoại bằng AI", 740, 520, 230), U("xoa", "Xóa hội thoại", 740, 620),
    ], [("extend", "dk", "qltk"), ("extend", "dn", "qltk"), ("extend", "dx", "qltk"), ("extend", "xtk", "qltk"),
        ("extend", "qmk", "dn"),
        ("extend", "luu", "qlht"), ("extend", "ct", "qlht"),
        ("extend", "cs", "ct"), ("extend", "tt", "ct"), ("extend", "xoa", "ct")]))
    out.append(uc_diagram("02_uc_cai_dat", [
        U("cd", "Cài đặt ứng dụng", 210, 260), U("nh", "Cài đặt nhắc học", 210, 120), U("quyen", "Xin quyền thông báo", 480, 50),
        U("ai", "Bật AI trực tuyến", 480, 160), U("dy", "Đồng ý điều khoản gửi dữ liệu", 760, 160, 240),
        U("gd", "Tùy chỉnh giọng đọc, giao diện", 480, 260, 240),
        U("khoa", "Khóa Nhật ký", 480, 360), U("xt", "Xác thực sinh trắc học", 760, 360, 210),
        U("dg", "Đóng góp dữ liệu", 210, 400), U("xuat", "Xuất dữ liệu đóng góp", 210, 520, 210), U("xoadg", "Xóa dữ liệu đóng góp", 480, 470, 210),
    ], [("extend", "nh", "cd"), ("include", "nh", "quyen"), ("extend", "ai", "cd"), ("include", "ai", "dy"),
        ("extend", "gd", "cd"), ("extend", "khoa", "cd"), ("include", "khoa", "xt"),
        ("extend", "dg", "cd"), ("extend", "xuat", "dg"), ("extend", "xoadg", "dg")]))
    return out
