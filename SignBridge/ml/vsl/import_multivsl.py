"""Multi-VSL (WACV 2025, 1.000 từ, 30 người ký, video trên Google Drive) -> landmark + contrib.csv cho train.py --extra.

Bộ này chỉ công bố nhãn dạng SỐ (0..999), không có từ tiếng Việt, nên được dùng làm LỚP PHỤ "mvsl_<số>" để bộ mã hoá
học thêm 30 người ký / 1.000 ký hiệu (học chuyển giao). Lớp mvsl_* bị ẩn khi xuất mô hình cho app (train.py).
Giấy phép: repo không ghi giấy phép -> chỉ dùng cho nghiên cứu/đồ án; phát hành thương mại cần xin phép tác giả.

python -I -X utf8 import_multivsl.py <thư_mục_video> <out_dir> <csv split ...> [--workers N] [--limit N]
(csv split: train_1_1000_center_ord1.csv ... trong repo Multi-VSL; chỉ dùng góc trước "center", giống camera điện thoại)
Chạy lại được: video đã trích thì bỏ qua (an toàn khi phiên Colab bị ngắt).
"""
import argparse
import csv
import os
import re
import sys
from multiprocessing import Pool

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from extract_landmarks import _init, process  # noqa: E402


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("video_dir")
    ap.add_argument("out_dir")
    ap.add_argument("splits", nargs="+")
    ap.add_argument("--workers", type=int, default=max(1, (os.cpu_count() or 2)))
    ap.add_argument("--limit", type=int, default=0)
    ap.add_argument("--stride", type=int, default=2)
    a = ap.parse_args()
    os.makedirs(a.out_dir, exist_ok=True)
    rows = []
    for s in a.splits:
        with open(s, encoding="utf-8-sig") as f:
            rows += [r for r in csv.DictReader(f) if "_center_" in r["name"]]
    rows = rows[:a.limit] if a.limit else rows
    jobs, meta = [], []
    for r in rows:
        src = os.path.join(a.video_dir, r["name"])
        if not os.path.exists(src):
            continue
        vid = "mvsl_" + os.path.splitext(r["name"])[0]
        m = re.search(r"signer(\d+)", r["name"])
        jobs.append((src, os.path.join(a.out_dir, vid + ".npy"), a.stride))
        meta.append([vid, f"mvsl_{int(r['label'])}", f"m_signer{m.group(1) if m else 'x'}", "multivsl"])
    print(f"{len(rows)} video trong danh sách, {len(jobs)} có trên Drive, {a.workers} tiến trình", flush=True)
    bad = 0
    with Pool(a.workers, initializer=_init) as pool:
        for n, (out, t, status) in enumerate(pool.imap_unordered(process, jobs, chunksize=2), 1):
            bad += status not in ("ok", "skip")
            if n % 200 == 0:
                print(f"{n}/{len(jobs)} (lỗi {bad})", flush=True)
    with open(os.path.join(a.out_dir, "contrib.csv"), "w", encoding="utf-8", newline="") as f:
        w = csv.writer(f)
        w.writerow(["ID_video", "Meaning", "Signer", "source"])
        w.writerows(m for m in meta if os.path.exists(os.path.join(a.out_dir, m[0] + ".npy")))
    print(f"Xong. Lỗi: {bad}. contrib.csv -> dùng train.py --extra {a.out_dir}")


if __name__ == "__main__":
    main()
