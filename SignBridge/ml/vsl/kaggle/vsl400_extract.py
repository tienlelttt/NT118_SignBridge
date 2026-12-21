# Notebook Kaggle A (CPU, miễn phí): trích landmark VSL400 góc trước bằng ĐÚNG 2 mô hình MediaPipe của app.
#
# Cách dùng (chi tiết: docs/HUONG_DAN_VSL400_KAGGLE.md):
#   New Notebook → Add Input: (1) dataset VSL400, (2) dataset riêng tư signbridge-vsl (make_bundle.py)
#   → Settings: Accelerator = None (CPU), Internet = On (cài mediapipe) → dán file này vào 1 ô.
#   Lần 1 để DRY_RUN = True → Run All (vài phút): đọc thống kê khớp từ. Ổn thì DRY_RUN = False → Save Version (Run All).
#   Hết 12 giờ mà chưa xong: Add Input = Output của chính notebook này rồi chạy lại, phần đã trích được giữ nguyên.
# Kết quả (/kaggle/working/v400_lm): <id>.npy + contrib.csv (mọi từ) + contrib_known.csv (chỉ từ VieSign đã có).
# Không dùng keypoint có sẵn của bộ dữ liệu (khác mô hình/cách cắt ảnh với app) và bỏ thư mục online_sourced
# (có thể trùng nguồn video với VieSign → rò rỉ tập test).
import csv
import glob
import json
import os
import re
import shutil
import subprocess
import sys
import time
import unicodedata
import zipfile
from collections import Counter

DRY_RUN = True            # True: chỉ in cấu trúc + thống kê, không trích
STRIDE = 2                # 30 fps -> 15 fps như lúc trích VieSign
BUDGET_H = 11.0           # phiên Kaggle tối đa 12 giờ: chừa thời gian ghi kết quả
ONLY_KNOWN = False        # True: chỉ trích video của từ VieSign đã có (nhanh hơn, đủ cho contrib_known.csv)
GLOSS_KEY = SIGNER_KEY = None  # None = tự dò; điền tên trường nếu thống kê cho thấy dò sai
INPUT = os.environ.get("V400_INPUT", "/kaggle/input")
WORK = os.environ.get("V400_WORK", "/kaggle/working")
OUT = os.path.join(WORK, "v400_lm")

TONES = {"\u0300", "\u0301", "\u0303", "\u0309", "\u0323"}  # huyền, sắc, ngã, hỏi, nặng


def syllable_key(s):
    """Đặt dấu thanh về cuối âm tiết: "hoà" và "hòa" (kiểu bỏ dấu cũ/mới) cho cùng một khoá."""
    d = unicodedata.normalize("NFD", s)
    tones = [c for c in d if c in TONES]
    return unicodedata.normalize("NFC", "".join(c for c in d if c not in TONES)) + "".join(tones)


def label_key(s):
    s = unicodedata.normalize("NFC", str(s)).strip().lower()
    s = re.sub(r"[\s_]+", "_", s)
    return "_".join(syllable_key(w) for w in s.split("_"))


def records_of(js):
    """JSON chú thích có thể là list bản ghi, dict {id: bản_ghi} hoặc bọc trong một khoá: trả về list dict phẳng."""
    if isinstance(js, list):
        return [r for r in js if isinstance(r, dict)]
    if isinstance(js, dict):
        vals = list(js.values())
        if vals and all(isinstance(v, dict) for v in vals):
            return [dict(v, _key=k) for k, v in js.items()]
        for v in vals:
            if isinstance(v, list) and v and isinstance(v[0], dict):
                return records_of(v)
    return []


def pick_key(records, hints, numeric_ok):
    """Chọn trường có tên chứa gợi ý, ưu tiên theo thứ tự gợi ý; với nhãn từ phải là chữ (không phải số lớp)."""
    keys = Counter(k for r in records[:500] for k in r)
    for h in hints:
        for k, _ in keys.most_common():
            if h in k.lower():
                vals = [r.get(k) for r in records[:200] if r.get(k) not in (None, "")]
                if vals and (numeric_ok or any(re.search(r"[^\W\d_]", str(v)) for v in vals)):
                    return k
    return None


def videos_near(json_path):
    """Video góc trước cạnh file chú thích (cùng thư mục hoặc thư mục con front_view), bỏ online_sourced."""
    base = os.path.dirname(json_path)
    found = {}
    for p in glob.glob(os.path.join(base, "**", "*.mp4"), recursive=True):
        low = p.replace("\\", "/").lower()
        if "online_sourced" in low or "left_view" in low or "right_view" in low:
            continue
        found.setdefault(os.path.splitext(os.path.basename(p))[0], p)
    return found


def match_video(rec, videos):
    for v in rec.values():
        if isinstance(v, (str, int)) and not isinstance(v, bool):
            stem = os.path.splitext(os.path.basename(str(v)))[0]
            if stem in videos:
                return stem
            if str(v).isdigit() and str(v).zfill(6) in videos:  # id 6 chữ số dùng chung giữa 3 góc quay
                return str(v).zfill(6)
    return None


def load_vocab(bundle):
    with open(os.path.join(bundle, "meta", "ISLR_447_all_rows.csv"), encoding="utf-8-sig") as f:
        rows = list(csv.DictReader(f))
    allw = {r["Meaning"] for r in rows}
    si = {r["Meaning"] for r in rows if r["split_signer_independent"] != "excluded"}
    core = set()
    with open(os.path.join(bundle, "code", "core_vocab.txt"), encoding="utf-8") as f:
        for line in f:
            if line.strip() and not line.startswith("#"):
                core.add(line.strip().lower().replace(" ", "_"))
    return {label_key(w): w for w in allw}, si, core


def find_bundle():
    for d in glob.glob(os.path.join(INPUT, "**", "code", "extract_landmarks.py"), recursive=True):
        return os.path.dirname(os.path.dirname(d))
    zips = [z for z in glob.glob(os.path.join(INPUT, "**", "*.zip"), recursive=True)
            if "signbridge" in os.path.basename(z).lower()]
    assert zips, "Chưa Add Input dataset signbridge-vsl (tạo bằng make_bundle.py)"
    dst = os.path.join(WORK, "sb")
    zipfile.ZipFile(zips[0]).extractall(dst)
    return dst


def collect(gloss_key, signer_key, vocab, bundle_dirs):
    items, schema = {}, None
    jsons = [p for p in glob.glob(os.path.join(INPUT, "**", "*.json"), recursive=True)
             if "online_sourced" not in p.lower() and not any(p.startswith(b) for b in bundle_dirs)]
    front = [p for p in jsons if "front_view" in os.path.basename(p).lower()]
    jsons = front or jsons  # không có file tên front_view*.json thì thử mọi JSON (video vẫn chỉ lấy góc trước)
    for jp in sorted(jsons):
        with open(jp, encoding="utf-8") as f:
            recs = records_of(json.load(f))
        if not recs:
            print("Bỏ qua (không đọc được bản ghi):", jp)
            continue
        gk = gloss_key or pick_key(recs, ["gloss", "meaning", "word", "label", "text", "class"], False)
        sk = signer_key or pick_key(recs, ["signer", "person", "actor", "subject", "participant"], True)
        if schema is None:
            schema = (jp, recs[0], gk, sk)
        videos = videos_near(jp)
        for r in recs:
            stem = match_video(r, videos)
            if stem is None or gk is None or r.get(gk) in (None, ""):
                continue
            raw = str(r[gk])
            items[stem] = {"path": videos[stem], "raw": raw, "label": vocab.get(label_key(raw), label_key(raw)),
                           "known": label_key(raw) in vocab, "signer": str(r.get(sk, "unknown")) if sk else "unknown"}
    return items, schema, len(jsons)


def report(items, schema, n_json, si, core):
    if schema:
        jp, first, gk, sk = schema
        print(f"File chú thích: {n_json} (vd. {jp})\nBản ghi mẫu: {json.dumps(first, ensure_ascii=False)[:400]}")
        print(f"Trường nhãn từ = {gk!r}, trường người ký = {sk!r}  (sai thì điền GLOSS_KEY / SIGNER_KEY ở đầu ô)")
    words = Counter(i["label"] for i in items.values())
    known = {w for w in words if any(i["known"] and i["label"] == w for i in items.values())}
    print(f"Video khớp chú thích: {len(items)} | từ: {len(words)} | người ký: "
          f"{len({i['signer'] for i in items.values()})}")
    print(f"Trùng từ VieSign: {len(known)} từ, {sum(words[w] for w in known)} video | trong 447 từ kiểm định: "
          f"{len(known & si)} | trong {len(core)} từ cốt lõi: {len(known & core)}")
    print("Ví dụ từ không trùng (thành lớp phụ nếu dùng contrib.csv):",
          [w for w, _ in words.most_common() if w not in known][:30])


def write_csv(items, path, only_known):
    n = 0
    with open(path, "w", encoding="utf-8", newline="") as f:
        w = csv.writer(f)
        w.writerow(["ID_video", "Meaning", "Signer", "source"])
        for stem, i in sorted(items.items()):
            if (not only_known or i["known"]) and os.path.exists(os.path.join(OUT, f"v400_{stem}.npy")):
                w.writerow([f"v400_{stem}", i["label"], f"v400_{i['signer']}", "vsl400"])
                n += 1
    return n


def main():
    t0 = time.time()
    bundle = find_bundle()
    sys.path.insert(0, os.path.join(bundle, "code"))
    os.environ["VSL_MODELS"] = os.path.join(bundle, "models")
    vocab, si, core = load_vocab(bundle)
    items, schema, n_json = collect(GLOSS_KEY, SIGNER_KEY, vocab, [bundle])
    assert n_json, "Không thấy file chú thích JSON trong /kaggle/input: đã Add Input dataset VSL400 chưa?"
    report(items, schema, n_json, si, core)  # in trước để thấy bản ghi mẫu khi ghép thất bại
    assert items, "Không ghép được video nào với chú thích: xem bản ghi mẫu ở trên rồi điền GLOSS_KEY / SIGNER_KEY"
    if DRY_RUN:
        print("\nDRY_RUN: chưa trích. Kiểm tra số liệu trên rồi đặt DRY_RUN = False và Save Version.")
        return
    try:
        import mediapipe  # noqa: F401
    except ImportError:  # cùng phiên bản đã trích VieSign trên máy
        # Tài khoản Kaggle chưa xác minh SĐT không có Internet: cài từ các .whl đính kèm làm Input (nếu có)
        whl = glob.glob(os.path.join(INPUT, "**", "*.whl"), recursive=True)
        subprocess.run([sys.executable, "-m", "pip", "-q", "install"] +
                       (["--no-deps"] + whl if whl else ["mediapipe==1.2.3", "opencv-python-headless"]), check=True)
    os.makedirs(OUT, exist_ok=True)
    for old in glob.glob(os.path.join(INPUT, "**", "v400_lm", "v400_*.npy"), recursive=True):  # chạy nối
        dst = os.path.join(OUT, os.path.basename(old))
        if not os.path.exists(dst):
            shutil.copy(old, dst)
    from multiprocessing import Pool
    from extract_landmarks import process
    todo = [(i["path"], os.path.join(OUT, f"v400_{s}.npy"), STRIDE)
            for s, i in sorted(items.items(), key=lambda x: not x[1]["known"])  # từ đã có trong VieSign trước
            if (i["known"] or not ONLY_KNOWN) and not os.path.exists(os.path.join(OUT, f"v400_{s}.npy"))]
    print(f"Cần trích {len(todo)} video ({os.cpu_count()} CPU)", flush=True)
    done = errors = 0
    with Pool(os.cpu_count()) as pool:
        for _, n, status in pool.imap_unordered(process, todo, chunksize=4):
            done += 1
            errors += status != "ok"
            if done % 500 == 0:
                print(f"{done}/{len(todo)} · lỗi {errors} · {(time.time() - t0) / 3600:.1f} giờ", flush=True)
            if (time.time() - t0) / 3600 > BUDGET_H:
                print("Sắp hết giờ phiên: dừng, chạy lại notebook (Add Input = output này) để làm tiếp", flush=True)
                pool.terminate()
                break
    a = write_csv(items, os.path.join(OUT, "contrib.csv"), False)
    k = write_csv(items, os.path.join(OUT, "contrib_known.csv"), True)
    print(f"Xong lượt này: {done} video, lỗi/không có khung {errors}. contrib.csv {a} dòng, contrib_known.csv {k} dòng")


if __name__ == "__main__":
    if "--selftest" in sys.argv:
        assert label_key("Hoà  Bình") == label_key("hòa_bình") != label_key("hoa_binh")
        assert label_key("Bác sĩ") == label_key("bác_sĩ")
        assert records_of({"data": [{"a": 1}]}) == [{"a": 1}]
        assert records_of({"000001": {"gloss": "x"}}) == [{"gloss": "x", "_key": "000001"}]
        assert pick_key([{"id": 3, "gloss_id": 7, "gloss": "mẹ"}], ["gloss"], False) == "gloss"
        assert match_video({"video_id": 1}, {"000001": "p"}) == "000001"
        print("selftest OK")
    else:
        main()
