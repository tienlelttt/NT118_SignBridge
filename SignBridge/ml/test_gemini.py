"""Kiểm tra Gemini API bằng key thật, gửi ĐÚNG các yêu cầu mà app SignBridge gửi (GeminiClient.java).

Chạy:  python ml/test_gemini.py            (nhập key ở ô ẩn, key không hiện ra màn hình)
hoặc:  set GEMINI_API_KEY=...  rồi chạy lệnh trên
Tùy chọn: GEMINI_MODEL=<tên mô hình> để bỏ qua bước đo tốc độ
"""
import getpass
import json
import os
import re
import sys
import time
import urllib.error
import urllib.request

ROOT = os.path.dirname(os.path.abspath(__file__))
ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent"
TIMEOUT = 60
APP_SRC = os.path.join(ROOT, "..", "app", "src", "main", "java", "com", "signbridge")
JAVA_STRING = r'"(?:\\.|[^"\\])*"'


def java_terms(src, start):
    """Đọc biểu thức Java nối chuỗi ngay sau `start`, tới dấu ; nằm ngoài chuỗi và ngoặc.
    Trả về danh sách: chuỗi hằng (đã giải mã) hoặc None cho phần là biến/biểu thức."""
    i, depth, cur, terms = src.index(start) + len(start), 0, "", []
    while True:
        m = re.match(JAVA_STRING, src[i:])
        if m:
            cur += m.group(0)
            i += m.end()
            continue
        c = src[i]
        depth += (c in "({") - (c in ")}")
        if depth == 0 and c in "+;":
            t = cur.strip()
            terms.append(json.loads(t) if re.fullmatch(JAVA_STRING, t) else None)
            if c == ";":
                return terms
            cur = ""
        else:
            cur += c
        i += 1


def fill(terms, *values):
    """Ghép câu lệnh như app, thay lần lượt từng phần biến bằng giá trị thử."""
    values = iter(values)
    return "".join(t if t is not None else next(values) for t in terms)


# Câu lệnh và mô hình đọc thẳng từ GeminiClient.java để script luôn test đúng thứ app gửi
_GC = open(os.path.join(APP_SRC, "ai", "GeminiClient.java"), encoding="utf-8").read()
SYSTEM = fill(java_terms(_GC, "String SYSTEM ="))
COMPOSE, EXTRACT, SUMMARIZE = (java_terms(_GC[m.start():], "String prompt =")
                               for m in re.finditer("String prompt =", _GC))
PING = json.loads(re.search(r"void ping\(.*?generate\((" + JAVA_STRING + ")", _GC, re.S).group(1))
_DEFAULT = re.search(r'DEFAULT_MODEL = "([^"]+)"', _GC).group(1)
# Thứ tự dự phòng giống app; mô hình đầu tiên trả lời < 10 giây sẽ được dùng cho 4 bài test
CANDIDATES = [_DEFAULT if n == "DEFAULT_MODEL" else n.strip('"')
              for n in re.search(r"FALLBACK_MODELS = \{([^}]*)\}", _GC).group(1).replace(" ", "").split(",")]


def vocabulary():
    """Lấy danh sách cụm từ trong từ điển của app (SeedData.java) — giống vocab app gửi lên."""
    src = open(os.path.join(APP_SRC, "data", "SeedData.java"), encoding="utf-8").read()
    src = src[src.index("SIGNS = {"):src.index("CARDS = {")]  # chỉ mảng ký hiệu, bỏ thẻ câu nhanh
    return re.findall(r'\{"([^"]+)", Topics\.', src)


def generate(key, model, prompt, schema=None):
    gen = {"temperature": 0.3}
    if schema:
        gen["responseMimeType"] = "application/json"
        gen["responseSchema"] = schema
    body = {"systemInstruction": {"parts": [{"text": SYSTEM}]},
            "contents": [{"role": "user", "parts": [{"text": prompt}]}],
            "generationConfig": gen}
    req = urllib.request.Request(ENDPOINT % model, data=json.dumps(body).encode("utf-8"), method="POST",
                                 headers={"Content-Type": "application/json; charset=utf-8", "x-goog-api-key": key})
    t0 = time.time()
    try:
        with urllib.request.urlopen(req, timeout=TIMEOUT) as r:
            raw = json.loads(r.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        msg = e.read().decode("utf-8", "replace")
        try:
            msg = json.loads(msg)["error"]["message"]
        except Exception:
            pass
        raise RuntimeError(f"HTTP {e.code}: {msg}")
    parts = raw["candidates"][0]["content"]["parts"]
    text = "".join(p.get("text", "") for p in parts if not p.get("thought"))
    return text, time.time() - t0


def main():
    sys.stdout.reconfigure(encoding="utf-8")  # console Windows mặc định cp1252, không in được tiếng Việt
    key = os.environ.get("GEMINI_API_KEY") or getpass.getpass("Dán Gemini API key (không hiện ra màn hình): ")
    key = key.strip()
    vocab = vocabulary()
    assert len(vocab) > 30, "Không đọc được từ điển từ SeedData.java"

    # Chẩn đoán: key thấy những mô hình "flash" nào, và mô hình nào trả lời nhanh
    try:
        req = urllib.request.Request("https://generativelanguage.googleapis.com/v1beta/models?pageSize=200",
                                     headers={"x-goog-api-key": key})
        with urllib.request.urlopen(req, timeout=TIMEOUT) as r:
            names = [m["name"].split("/")[-1] for m in json.loads(r.read().decode("utf-8"))["models"]
                     if "generateContent" in m.get("supportedGenerationMethods", [])]
        print("Key hợp lệ. Mô hình flash dùng được:", ", ".join(n for n in names if "flash" in n) or "(không có)")
    except urllib.error.HTTPError as e:
        print(f"[LỖI] API key bị từ chối (HTTP {e.code}). Kiểm tra lại key tại aistudio.google.com.")
        return 1
    except Exception as e:
        print(f"[LỖI] Không gọi được máy chủ Google: {e}")
        return 1

    model = os.environ.get("GEMINI_MODEL")
    if not model:
        print("\nĐo tốc độ (câu 'Trả lời đúng một từ: OK'):")
        for m in CANDIDATES:
            try:
                t, s = generate(key, m, PING)
                print(f"  {m:24s} {s:5.1f}s  → {t.strip()!r}")
                if model is None and s < 10:
                    model = m
            except Exception as e:
                print(f"  {m:24s} lỗi: {str(e)[:90]}")
        if model is None:
            print("\nKhông mô hình nào trả lời dưới 10 giây — có thể máy chủ đang quá tải, thử lại sau ít phút.")
            return 1
    print(f"\n==> Dùng mô hình: {model} · Từ vựng app: {len(vocab)} mục\n")

    tests = []

    def run(name, fn):
        try:
            detail = fn()
            print(f"[ĐẠT] {name}\n      {detail}\n")
            tests.append(True)
        except Exception as e:
            print(f"[LỖI] {name}\n      {e}\n")
            tests.append(False)

    def ping():
        t, s = generate(key, model, PING)
        assert t.strip(), "Phản hồi rỗng"
        return f"AI trả lời: {t.strip()!r} ({s:.1f}s)"

    def compose():
        glosses = ["Tôi", "Đau", "Bác sĩ"]
        prompt = fill(COMPOSE, " | ".join(glosses))
        t, s = generate(key, model, prompt)
        assert t.strip(), "Phản hồi rỗng"
        return f"{glosses} → {t.strip()!r} ({s:.1f}s)"

    def extract():
        sentence = "Bạn bị đau ở đâu, để tôi gọi bác sĩ cho bạn nhé"
        prompt = fill(EXTRACT, sentence)
        schema = {"type": "ARRAY", "items": {"type": "STRING", "enum": vocab}}
        t, s = generate(key, model, prompt, schema)
        arr = json.loads(t)
        assert isinstance(arr, list) and arr, f"Không phải mảng JSON hợp lệ: {t!r}"
        bad = [x for x in arr if x not in vocab]
        assert not bad, f"Có mục ngoài từ vựng: {bad}"
        return f"{sentence!r} → {arr} ({s:.1f}s)"

    def summarize():
        conv = ("Người nghe: Em bị sốt mấy ngày rồi?\nNgười khiếm thính: Tôi bị sốt 3 ngày.\n"
                "Người nghe: Uống thuốc hạ sốt 2 viên mỗi ngày sau ăn, tái khám thứ Sáu.\n"
                "Người khiếm thính: Cảm ơn bác sĩ.\n")
        prompt = fill(SUMMARIZE, conv)
        t, s = generate(key, model, prompt)
        assert "•" in t, f"Không đúng định dạng gạch đầu dòng: {t!r}"
        return f"({s:.1f}s)\n      " + t.strip().replace("\n", "\n      ")

    run("1. Kiểm tra kết nối (nút 'Kiểm tra kết nối AI')", ping)
    if not tests[-1]:
        print("Dừng: mô hình không phản hồi.")
        return 1
    run("2. Ghép câu từ ký hiệu (nút 'Ghép câu & đọc to')", compose)
    run("3. Trích ký hiệu từ lời nói (JSON Schema enum)", extract)
    run("4. Tóm tắt hội thoại (tab Nhật ký)", summarize)
    print(f"KẾT QUẢ: {sum(tests)}/{len(tests)} đạt")
    return 0 if all(tests) else 1


if __name__ == "__main__":
    sys.exit(main())
