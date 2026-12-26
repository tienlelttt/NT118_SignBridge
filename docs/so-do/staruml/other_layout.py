# Bố cục đặt tay cho các sơ đồ: kiến trúc, triển khai, lớp, trạng thái, ERD (mô hình quan hệ).
# Nội dung khớp mã nguồn app; ERD Chen vẫn nằm ở docs/so-do/05_du_lieu.puml.

def box(i, kind, name, x, y, w, h):
    return {"id": i, "kind": kind, "name": name, "x": x, "y": y, "w": w, "h": h}

def ln(kind, a, b, label="", m1="", m2="", style=1):
    return {"kind": kind, "from": a, "to": b, "label": label, "m1": m1, "m2": m2, "style": style}

# ---------------------------------------------------------------- kiến trúc, triển khai
def architecture():
    n = [
        box("pk_phone", "package", "Điện thoại Android", 30, 150, 680, 270),
        box("pk_srv", "package", "Máy chủ (tùy chọn)", 760, 150, 300, 270),
        box("deaf", "actor", "Người dùng", 350, 20, 40, 70),
        box("ui", "component", "Giao diện (4 tab)", 280, 200, 180, 60),
        box("ml", "component", "Nhận dạng ký hiệu", 60, 330, 180, 60),
        box("sp", "component", "Giọng nói (nghe, đọc to)", 280, 330, 180, 60),
        box("db", "component", "Dữ liệu trên máy", 500, 330, 180, 60),
        box("fb", "component", "Tài khoản và lịch sử (Firebase)", 790, 200, 240, 60),
        box("ai", "component", "AI ghép câu, tóm tắt (Gemini)", 790, 330, 240, 60),
    ]
    l = [ln("assoc", "deaf", "ui"),
         ln("dep", "ui", "ml"), ln("dep", "ui", "sp"), ln("dep", "ui", "db"),
         ln("dep", "ui", "fb"), ln("dep", "ui", "ai")]
    return {"kind": "structure", "diagramType": "UMLComponentDiagram", "name": "01_kien_truc", "nodes": n, "links": l}

def deployment():
    n = [
        box("phone", "node", "Điện thoại Android 7.0+", 30, 40, 400, 260),
        box("cloud", "node", "Google Cloud (asia-southeast1)", 540, 40, 420, 260),
        box("apk", "artifact", "SignBridge.apk", 70, 100, 130, 60),
        box("model", "artifact", "vsl_model.tflite", 270, 100, 130, 60),
        box("sqlite", "artifact", "signbridge.db", 70, 210, 130, 60),
        box("fs", "node", "Firestore", 570, 100, 160, 55),
        box("auth", "node", "Authentication", 770, 100, 170, 55),
        box("fn", "node", "Cloud Functions (aiTask)", 620, 210, 230, 55),
        box("gem", "node", "Gemini API", 1060, 210, 150, 55),
    ]
    l = [ln("dep", "apk", "sqlite", style=0), ln("dep", "apk", "model", style=0),
         ln("assoc", "phone", "cloud", "HTTPS"), ln("assoc", "fn", "gem", "HTTPS")]
    return {"kind": "structure", "diagramType": "UMLDeploymentDiagram", "name": "01_trien_khai", "nodes": n, "links": l}

# ---------------------------------------------------------------- lớp
def C(i, name, x, y, stereo=None, attrs=(), ops=(), w=None):
    return {"id": i, "kind": "class", "name": name, "x": x, "y": y, "stereo": stereo,
            "attrs": [list(a) for a in attrs], "ops": [o.replace("()", "") for o in ops], "w": w or 180}

def ACT(i, name, x, y):
    return {"id": i, "kind": "actor", "name": name, "x": x, "y": y}

def class_diagrams():
    out = []
    out.append({"kind": "class", "name": "06_lop_phien_dich", "nodes": [
        ACT("u", "Người dùng", 40, 150),
        C("tf", "TranslateFragment", 200, 60, "boundary", ops=["onSign()", "onFrame()", "toggleMic()", "finalizeSentence()",
          "deliverSentence()", "onHearingText()", "highlightSigns()", "saveConversation()", "newConversation()"], w=200),
        C("ss", "SignSession", 520, 20, "control", ops=["classifier()", "loadCustom()", "reloadCustom()", "switchCamera()", "close()"]),
        C("sm", "SignMatcher", 520, 230, "control", ops=["match()", "coverage()", "fold()"]),
        C("gc", "GeminiClient", 520, 400, "control", ops=["isReady()", "composeSentence()", "extractSigns()"]),
        C("si", "SpeechInput", 520, 570, "control", ops=["start()", "stop()", "setContinuous()"]),
        C("vc", "VslClassifier", 810, 20, "control", ops=["classify()", "cosine()", "prototype()", "setCustom()"]),
        C("cs", "CUSTOM_SIGNS", 810, 250, "entity", attrs=[("id", "INTEGER"), ("phrase", "TEXT"), ("embedding", "BLOB"), ("created_at", "INTEGER")],
          ops=["getCustomSamples()"]),
        C("wu", "WORD_USAGE", 40, 430, "entity", attrs=[("code", "TEXT"), ("count", "INTEGER"), ("last_used", "INTEGER")],
          ops=["recordWordUse()", "topWords()"]),
        C("dm", "DRAFT_MESSAGES", 270, 610, "entity", attrs=[("id", "INTEGER"), ("from_deaf", "INTEGER"), ("text", "TEXT"), ("time", "INTEGER")],
          ops=["addDraft()", "getDraft()", "clearDraft()"], w=200),
    ], "links": [ln("assoc", "u", "tf"), ln("dep", "tf", "ss"), ln("dep", "tf", "sm"), ln("dep", "tf", "gc"), ln("dep", "tf", "si"),
                 ln("comp", "vc", "ss", m1="1", m2="1"), ln("dep", "tf", "wu"), ln("dep", "tf", "dm"), ln("dep", "ss", "cs")]})
    out.append({"kind": "class", "name": "06_lop_cau_nhanh", "nodes": [
        ACT("u", "Người dùng", 20, 100),
        C("qc", "QuickCardsFragment", 130, 30, "boundary", ops=["reload()", "showCardDialog()"], w=200),
        C("bt", "BigTextDialog", 400, 30, "boundary", ops=["show()"]),
        C("em", "EmergencyActivity", 650, 30, "boundary", ops=["summary()", "validateField()", "showEdit()", "showView()", "sync()", "dial()"], w=190),
        C("db", "DbHelper", 130, 270, "control", ops=["getCards()", "addCard()", "updateCard()", "deleteCard()", "restoreDefaultCards()"], w=200),
        C("sp", "Speaker", 470, 270, "control", ops=["speak()", "stop()"]),
        C("qcd", "QUICK_CARDS", 130, 500, "entity", attrs=[("id", "INTEGER"), ("text", "TEXT"), ("category", "TEXT"), ("emoji", "TEXT"), ("is_default", "INTEGER")], w=200),
        C("ec", "EMERGENCY_CARD", 650, 470, "entity", attrs=[("em_name", "String"), ("em_birth", "String"), ("em_blood", "String"),
          ("em_allergy", "String"), ("em_condition", "String"), ("em_contact_name", "String"), ("em_contact_phone", "String"), ("em_note", "String")], w=210),
        C("ur", "UserRepository", 940, 270, "control", ops=["saveCard()", "loadCard()"]),
    ], "links": [ln("assoc", "u", "qc"), ln("dep", "qc", "db"), ln("dep", "qc", "bt"), ln("dep", "bt", "sp"),
                 ln("dep", "em", "sp"), ln("dep", "db", "qcd"), ln("dep", "em", "ec"), ln("dep", "em", "ur"), ln("dep", "ur", "ec")]})
    out.append({"kind": "class", "name": "06_lop_hoc", "nodes": [
        ACT("u", "Người dùng", 20, 250),
        C("lf", "LearnFragment", 120, 200, "boundary", ops=["filter()", "startReview()", "startPractice()", "renderStats()"]),
        C("sd", "SignDetailActivity", 370, 30, "boundary", ops=["updateFavIcon()"]),
        C("pa", "PracticeActivity", 600, 30, "boundary", ops=["onSign()", "showScore()", "finishPractice()"]),
        C("qa", "QuizActivity", 830, 30, "boundary", ops=["start()", "show()", "answer()", "finishQuiz()"]),
        C("ta", "TeachSignActivity", 370, 330, "boundary", ops=["toggle()", "onSign()", "renderCustom()"]),
        C("pr", "ProgressActivity", 830, 220, "boundary", ops=["render()"]),
        C("lt", "LearnTracker", 600, 380, "control", ops=["refresh()", "award()", "seen()", "review()", "quizFinished()", "setGoal()"]),
        C("le", "Learning", 1100, 380, "control", ops=["streak()", "review()", "mastered()", "badges()"]),
        C("rm", "Reminders", 860, 500, "control", ops=["schedule()", "createChannel()"]),
        C("sg", "SIGNS", 120, 640, "entity", attrs=[("id", "INTEGER"), ("code", "TEXT"), ("phrase", "TEXT"), ("topic", "TEXT"), ("verified", "INTEGER"), ("favorite", "INTEGER")]),
        C("sp", "SIGN_PROGRESS", 600, 640, "entity", attrs=[("code", "string"), ("box", "int"), ("due", "string"), ("seen", "int"), ("best", "int")]),
        C("dl", "DAILY", 860, 640, "entity", attrs=[("day", "string"), ("points", "int"), ("goal", "int")]),
        C("cs", "CUSTOM_SIGNS", 370, 640, "entity", attrs=[("phrase", "TEXT"), ("embedding", "BLOB")]),
    ], "links": [ln("assoc", "u", "lf"), ln("dep", "lf", "sd"), ln("dep", "lf", "pa"), ln("dep", "lf", "qa"), ln("dep", "lf", "ta"),
                 ln("dep", "lf", "pr"), ln("dep", "pa", "lt"), ln("dep", "qa", "lt"), ln("dep", "pr", "lt"), ln("dep", "lt", "le"),
                 ln("dep", "rm", "lt"), ln("dep", "lt", "sp"), ln("dep", "lt", "dl"), ln("dep", "lf", "sg"), ln("dep", "ta", "cs")]})
    out.append({"kind": "class", "name": "06_lop_tai_khoan", "nodes": [
        ACT("u", "Người dùng", 20, 100),
        C("la", "LoginActivity", 120, 30, "boundary", ops=["submit()", "forgot()", "setMode()"]),
        C("hf", "HistoryFragment", 350, 30, "boundary", ops=["load()", "renderAccount()", "accountMenu()", "confirmDelete()"]),
        C("ca", "ConversationActivity", 590, 30, "boundary", ops=["share()", "summarize()", "confirmDelete()"], w=200),
        C("st", "SettingsActivity", 850, 30, "boundary", ops=["onCreatePreferences()", "setupContribution()"], w=200),
        C("ag", "AuthGate", 120, 300, "control", ops=["require()"]),
        C("ac", "Account", 350, 270, "control", ops=["signIn()", "signUp()", "resetPassword()", "signOut()", "deleteAccount()", "validateEmail()", "errorText()"]),
        C("ur", "UserRepository", 590, 270, "control", ops=["saveConversation()", "listConversations()", "getConversation()",
          "updateSummary()", "deleteConversation()", "loadProgress()", "saveCard()", "loadCard()"], w=200),
        C("gc", "GeminiClient", 850, 300, "control", ops=["summarize()", "setConsent()"]),
        C("au", "AUTH_USER", 330, 560, "entity", attrs=[("uid", "string"), ("email", "string"), ("displayName", "string")]),
        C("us", "USERS", 640, 560, "entity", attrs=[("uid", "string"), ("goal", "int"), ("quizBest", "int")]),
        C("cv", "CONVERSATIONS", 900, 560, "entity", attrs=[("cid", "string"), ("title", "string"), ("createdAt", "int"), ("messages", "list"), ("summary", "string")]),
    ], "links": [ln("assoc", "u", "la"), ln("dep", "hf", "ca"), ln("dep", "hf", "ac"), ln("dep", "la", "ac"), ln("dep", "ag", "la"),
                 ln("dep", "ca", "ur"), ln("dep", "ca", "gc"), ln("dep", "hf", "ur"), ln("dep", "st", "gc"), ln("dep", "ac", "au"),
                 ln("dep", "ur", "us"), ln("dep", "ur", "cv"), ln("assoc", "au", "us", m1="1", m2="0..1"),
                 ln("comp", "cv", "us", m1="0..*", m2="1")]})
    out.append({"kind": "class", "name": "06_lop_thuc_the", "nodes": [
        C("au", "AUTH_USER", 40, 30, attrs=[("uid", "string"), ("email", "string"), ("displayName", "string")]),
        C("us", "USERS", 40, 220, attrs=[("uid", "string"), ("goal", "int"), ("practicePasses", "int"), ("perfectQuizzes", "int"), ("quizBest", "int")], w=190),
        C("cv", "CONVERSATIONS", 330, 220, attrs=[("cid", "string"), ("title", "string"), ("createdAt", "int"), ("summary", "string")]),
        C("ms", "MESSAGE", 620, 220, attrs=[("fromDeaf", "boolean"), ("text", "string"), ("time", "int")]),
        C("dl", "DAILY", 40, 460, attrs=[("day", "string"), ("points", "int"), ("goal", "int")]),
        C("sp", "SIGN_PROGRESS", 330, 460, attrs=[("code", "string"), ("box", "int"), ("due", "string"), ("seen", "int"), ("best", "int")]),
        C("sg", "SIGNS", 620, 460, attrs=[("id", "INTEGER"), ("code", "TEXT"), ("phrase", "TEXT"), ("topic", "TEXT"), ("keywords", "TEXT"), ("verified", "INTEGER"), ("favorite", "INTEGER")]),
        C("wu", "WORD_USAGE", 900, 460, attrs=[("code", "TEXT"), ("count", "INTEGER"), ("last_used", "INTEGER")]),
        C("ec", "EMERGENCY_CARD", 330, 20, attrs=[("em_name", "string"), ("em_birth", "string"), ("em_blood", "string"), ("em_allergy", "string"),
          ("em_condition", "string"), ("em_contact_name", "string"), ("em_contact_phone", "string"), ("em_note", "string")], w=210),
        C("cs", "CUSTOM_SIGNS", 330, 640, attrs=[("id", "INTEGER"), ("phrase", "TEXT"), ("embedding", "BLOB"), ("created_at", "INTEGER")]),
        C("qc", "QUICK_CARDS", 620, 30, attrs=[("id", "INTEGER"), ("text", "TEXT"), ("category", "TEXT"), ("emoji", "TEXT"), ("is_default", "INTEGER")]),
        C("dm", "DRAFT_MESSAGES", 900, 30, attrs=[("id", "INTEGER"), ("from_deaf", "INTEGER"), ("text", "TEXT"), ("time", "INTEGER")]),
        C("ct", "CONTRIB_SAMPLES", 900, 220, attrs=[("id", "INTEGER"), ("label", "TEXT"), ("source", "TEXT"), ("frames", "INTEGER"), ("data", "BLOB"), ("created_at", "INTEGER")]),
    ], "links": [ln("assoc", "au", "us", m1="1", m2="0..1"), ln("comp", "cv", "us", m1="0..*", m2="1"),
                 ln("comp", "ms", "cv", m1="1..300", m2="1"), ln("comp", "dl", "us", m1="0..*", m2="1"),
                 ln("comp", "sp", "us", m1="0..*", m2="1"), ln("comp", "ec", "us", m1="0..1", m2="1"), ln("assoc", "sp", "sg", m1="0..*", m2="1"),
                 ln("assoc", "sg", "wu", m1="1", m2="0..1"), ln("assoc", "sg", "ct", m1="1", m2="0..*")]})
    return out

# ---------------------------------------------------------------- trạng thái
def S(i, name, x, y, w=170):
    return {"id": i, "kind": "state", "name": name, "x": x, "y": y, "w": w}

def P(i, kind, x, y):
    return {"id": i, "kind": kind, "x": x, "y": y}

def T(a, b, label=""):
    return {"from": a, "to": b, "label": label}

def state_diagrams():
    out = []
    # BI_LOAI quay về CHO_TAY theo làn bên phải để không cắt qua các trạng thái khác
    out.append({"kind": "state", "name": "07_tt_doan_ky_hieu", "nodes": [
        P("i", "initial", 132, 30), S("cho", "CHO_TAY", 60, 110), S("ghi", "DANG_GHI", 60, 260),
        S("yen", "TAY_DUNG_YEN", 420, 260), S("xong", "HOAN_TAT", 60, 420), S("loai", "BI_LOAI", 420, 580),
        S("pl", "DA_PHAN_LOAI", 60, 580), P("f", "final", 132, 720)],
        "links": [T("i", "cho"), T("cho", "ghi", "Tay xuất hiện"), T("ghi", "yen", "Cổ tay dịch < 0,006 mỗi khung"),
                  T("yen", "xong", "Giữ yên 18 khung"), T("ghi", "xong", "Mất tay 6 khung hoặc đủ 150 khung"),
                  T("xong", "loai", "Dưới 8 khung có tay"), T("xong", "pl", "Từ 8 khung có tay / Phân loại"),
                  dict(T("loai", "cho", "Đặt lại bộ cắt đoạn"), points=[[590, 605], [680, 605], [680, 135], [230, 135]]),
                  T("pl", "f", "Đóng camera")]})
    out.append({"kind": "state", "name": "07_tt_tu_ung_vien", "nodes": [
        P("i", "initial", 362, 20), S("pl", "DA_PHAN_LOAI", 290, 90), S("tn", "TU_DONG_NHAN", 40, 260),
        S("cc", "CHO_CHON", 290, 260), S("knr", "KHONG_NHAN_RA", 680, 260), S("dc", "DA_CHON", 250, 400),
        S("dt", "TRONG_DAI_TU", 165, 540), S("bb", "BI_BO", 430, 540), S("gc", "DA_GHEP_CAU", 165, 690), P("f", "final", 362, 840)],
        "links": [T("i", "pl"),
                  dict(T("pl", "tn", "Đã kiểm định, ≥ 0,70 và cách thứ hai ≥ 0,25"), points=[[290, 115], [125, 115], [125, 260]]),
                  T("pl", "cc", "Có ứng viên ≥ 0,08"),
                  dict(T("pl", "knr", "Không ứng viên ≥ 0,08"), points=[[460, 115], [765, 115], [765, 260]]),
                  T("cc", "dc", "Chạm ứng viên"),
                  dict(T("cc", "bb", "Chọn \"Không phải\""), points=[[460, 285], [540, 285], [540, 540]]),
                  T("tn", "dt"), T("dc", "dt"), T("dt", "bb", "Xóa chip từ"), T("dt", "gc", "Ghép câu"),
                  T("gc", "f"), T("bb", "f"), dict(T("knr", "f"), points=[[765, 310], [765, 853], [388, 853]])]})
    out.append({"kind": "state", "name": "07_tt_hoi_thoai", "nodes": [
        P("i", "initial", 290, 20), S("nhap", "NHAP", 220, 100), P("f0", "final", 40, 112),
        S("cho", "CHO_DONG_BO", 220, 260), S("tc", "LUU_THAT_BAI", 560, 260),
        S("ok", "DA_DONG_BO", 220, 420), S("tt", "DA_TOM_TAT", 560, 580), S("xoa", "DA_XOA", 220, 740), P("f2", "final", 292, 880)],
        "links": [T("i", "nhap", "Câu đầu tiên"), T("nhap", "f0", "Bắt đầu hội thoại mới"), T("nhap", "cho", "Lưu khi đã đăng nhập"),
                  T("cho", "ok", "Firestore chấp nhận"), T("cho", "tc", "Máy chủ từ chối"),
                  dict(T("tc", "cho", "Thử lại cùng mã"), points=[[632, 260], [632, 210], [292, 210], [292, 260]]),
                  T("ok", "tt", "Tóm tắt bằng AI"), T("ok", "xoa", "Xóa hội thoại"), T("tt", "xoa", "Xóa hội thoại"), T("xoa", "f2")]})
    out.append({"kind": "state", "name": "07_tt_leitner", "nodes": [
        P("i", "initial", 70, 20), S("h1", "HOP_1", 0, 100, 150), S("h2", "HOP_2", 0, 250, 150), S("h3", "HOP_3", 0, 400, 150),
        S("h4", "HOP_4", 0, 550, 150), S("h5", "HOP_5", 0, 700, 150)],
        "links": [T("i", "h1", "Xem lần đầu / ôn ngày mai"), T("h1", "h2", "Đúng / ôn sau 2 ngày"), T("h2", "h3", "Đúng / ôn sau 4 ngày"),
                  T("h3", "h4", "Đúng / ôn sau 7 ngày"), T("h4", "h5", "Đúng / ôn sau 15 ngày"),
                  # "Sai" quay về HOP_1 theo đường vòng bên phải, mỗi đường một làn để không chồng lên mũi tên "Đúng"
                  *[dict(T(f"h{k}", "h1", "Sai"), points=[[150, 100 + 150 * (k - 1) + 25], [150 + 40 * (k - 1), 100 + 150 * (k - 1) + 25],
                                                         [150 + 40 * (k - 1), 148 - 10 * k], [150, 148 - 10 * k]]) for k in range(2, 6)]]})
    out.append({"kind": "state", "name": "07_tt_tai_khoan", "nodes": [
        P("i", "initial", 382, 20), S("k", "KHACH", 310, 100), S("dn", "DA_DANG_NHAP", 310, 255),
        S("xt", "CHO_XAC_THUC_LAI", 310, 415), S("dx", "DANG_XOA", 310, 575),
        S("loi", "XOA_CHUA_HOAN_TAT", 680, 575), S("x", "DA_XOA", 310, 755)],
        "links": [T("i", "k"), T("k", "dn", "Đăng nhập thành công"),
                  dict(T("dn", "k", "Đăng xuất"), points=[[455, 280], [575, 280], [575, 125], [455, 125]]),
                  T("dn", "xt", "Xác nhận yêu cầu xóa"),
                  dict(T("xt", "dn", "Hủy hoặc xác thực lỗi"), points=[[310, 440], [100, 440], [100, 280], [310, 280]]),
                  T("xt", "dx", "Xác thực lại thành công"),
                  T("dx", "loi", "Lỗi Firestore hoặc Auth"),
                  dict(T("loi", "xt", "Xác thực để tiếp tục"), points=[[752, 575], [752, 440], [455, 440]]),
                  T("dx", "x", "Firestore và Auth đã xác nhận")]})
    out.append({"kind": "state", "name": "07_tt_ai", "nodes": [
        P("i", "initial", 132, 20), S("tat", "TAT", 60, 100), S("cho", "CHO_DONG_Y", 440, 100), S("ss", "SAN_SANG", 60, 320),
        S("kkd", "KHONG_KHA_DUNG", 440, 320)],
        "links": [T("i", "tat"),
                  dict(T("tat", "cho", "Bật lần đầu"), points=[[230, 115], [440, 115]]),
                  dict(T("cho", "tat", "Từ chối"), points=[[440, 140], [230, 140]]),
                  T("cho", "ss", "Đồng ý điều khoản"),
                  T("tat", "ss", "Bật, đã đồng ý trước đó"),
                  dict(T("ss", "tat", "Tắt"), points=[[60, 345], [20, 345], [20, 125], [60, 125]]),
                  dict(T("ss", "kkd", "Mất mạng / dùng thuật toán offline"), points=[[230, 335], [440, 335]]),
                  dict(T("kkd", "ss", "Có mạng"), points=[[440, 360], [230, 360]])]})
    return out

# ---------------------------------------------------------------- ERD (mô hình quan hệ)
def E(i, name, x, y, cols):
    return {"id": i, "name": name, "x": x, "y": y, "cols": cols}

def R(a, b, c1, c2, label=""):
    return {"from": a, "to": b, "c1": c1, "c2": c2, "label": label}

def erd():
    n = [
        E("us", "USERS", 40, 170, [["uid", "string", "", "PK"], ["goal", "int"], ["practicePasses", "int"], ["perfectQuizzes", "int"], ["quizBest", "int"]]),
        E("cv", "CONVERSATIONS", 340, 20, [["cid", "string", "", "PK"], ["uid", "string", "", "FK"], ["title", "string", "80"],
                                          ["createdAt", "int"], ["messages", "list", "300"], ["summary", "string", "2000"]]),
        E("dl", "DAILY", 340, 400, [["day", "string", "10", "PK"], ["uid", "string", "", "FK"], ["points", "int"], ["goal", "int"]]),
        E("sp", "SIGN_PROGRESS", 340, 210, [["code", "string", "80", "PK"], ["uid", "string", "", "FK"], ["box", "int"], ["due", "string", "10"],
                                          ["seen", "int"], ["best", "int"]]),
        E("ec", "EMERGENCY_CARD", 40, 450, [["uid", "string", "", "PK"], ["em_name", "string", "200"], ["em_birth", "string", "200"], ["em_blood", "string", "200"],
                                           ["em_allergy", "string", "200"], ["em_condition", "string", "200"], ["em_contact_name", "string", "200"],
                                           ["em_contact_phone", "string", "200"], ["em_note", "string", "200"]]),
        E("rl", "RATE_LIMITS", 40, 20, [["key", "string", "120", "PK"], ["start", "int"], ["count", "int"], ["expireAt", "timestamp"]]),
        E("sg", "SIGNS", 660, 210, [["id", "INTEGER", "", "PK"], ["code", "TEXT", "", "UK"], ["phrase", "TEXT"], ["topic", "TEXT"],
                                   ["keywords", "TEXT"], ["verified", "INTEGER"], ["favorite", "INTEGER"]]),
        E("wu", "WORD_USAGE", 960, 210, [["code", "TEXT", "", "PK"], ["count", "INTEGER"], ["last_used", "INTEGER"]]),
        E("cs", "CUSTOM_SIGNS", 40, 700, [["id", "INTEGER", "", "PK"], ["phrase", "TEXT"], ["embedding", "BLOB"], ["created_at", "INTEGER"]]),
        E("qc", "QUICK_CARDS", 340, 700, [["id", "INTEGER", "", "PK"], ["text", "TEXT"], ["category", "TEXT"], ["emoji", "TEXT"], ["is_default", "INTEGER"]]),
        E("dm", "DRAFT_MESSAGES", 640, 700, [["id", "INTEGER", "", "PK"], ["from_deaf", "INTEGER"], ["text", "TEXT"], ["time", "INTEGER"]]),
        E("ct", "CONTRIB_SAMPLES", 960, 420, [["id", "INTEGER", "", "PK"], ["label", "TEXT"], ["source", "TEXT"], ["frames", "INTEGER"],
                                             ["data", "BLOB"], ["created_at", "INTEGER"]]),
        E("mt", "META", 660, 20, [["key", "TEXT", "", "PK"], ["value", "TEXT"]]),
    ]
    l = [R("us", "cv", "1", "0..*"), R("us", "dl", "1", "0..*"), R("us", "sp", "1", "0..*"), R("us", "ec", "1", "0..1"),
         R("sg", "sp", "1", "0..*", "code"), R("sg", "wu", "1", "0..1", "code"),
         # rateLimits/{"u:" + uid}: mỗi tài khoản có tối đa một bộ đếm (khách dùng khóa "ip:...")
         R("us", "rl", "1", "0..1", "key"),
         # mẫu đóng góp từ màn Luyện tập lưu label = signs.code (mẫu từ "Dạy ký hiệu" thì label = custom_signs.phrase)
         R("sg", "ct", "1", "0..*", "label")]
    return {"kind": "erd", "name": "05_quan_he", "nodes": n, "links": l}

def other_diagrams():
    return [architecture(), deployment()] + class_diagrams() + state_diagrams() + [erd()]
