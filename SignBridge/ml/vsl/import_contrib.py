"""Nạp dữ liệu đóng góp từ app (Cài đặt → Gửi dữ liệu đã đóng góp, file signbridge_*.json.gz) vào tập huấn luyện.

Mỗi mẫu -> <out>/<id>.npy (T × 53 × 3 float16, NaN = không thấy), thêm một dòng vào <out>/contrib.csv
(ID_video, Meaning, Signer, source). Người đóng góp = người ký mới, chỉ dùng để TRAIN (train.py --extra), tập test
người ký lạ của VieSign giữ nguyên. Nhãn được chuẩn về dạng của bộ dữ liệu (khoảng trắng -> "_").

python -I -X utf8 import_contrib.py <thư_mục_hoặc_file .json.gz> <out_dir>
"""
import csv
import glob
import gzip
import json
import os
import sys

import numpy as np

N_POINTS = 53


def load(path):
    with gzip.open(path, "rt", encoding="utf-8") as f:
        d = json.load(f)
    if d.get("format") != 1:
        raise ValueError(f"{path}: định dạng không hỗ trợ {d.get('format')}")
    who = "c_" + "".join(ch for ch in str(d["contributor"]) if ch.isalnum())[:16]
    out = []
    for s in d["samples"]:
        a = np.array([[[np.nan if v is None else v for v in p] for p in fr] for fr in s["frames"]], np.float32)
        if a.ndim != 3 or a.shape[1:] != (N_POINTS, 3) or len(a) < 4:  # dữ liệu từ ngoài vào: kiểm tra kỹ
            continue
        label = str(s["label"]).strip().lower().replace(" ", "_")
        if not label or len(label) > 60:
            continue
        out.append((who, label, str(s.get("source", "")), int(s.get("time", 0)), a))
    return out


def main(src, out_dir):
    files = sorted(glob.glob(os.path.join(src, "*.json.gz"))) if os.path.isdir(src) else [src]
    os.makedirs(out_dir, exist_ok=True)
    csv_path = os.path.join(out_dir, "contrib.csv")
    seen = set()
    if os.path.exists(csv_path):
        with open(csv_path, encoding="utf-8") as f:
            seen = {r["ID_video"] for r in csv.DictReader(f)}
    new = 0
    with open(csv_path, "a", encoding="utf-8", newline="") as f:
        w = csv.writer(f)
        if not seen:
            w.writerow(["ID_video", "Meaning", "Signer", "source"])
        for path in files:
            for who, label, source, t, a in load(path):
                vid = f"{who}_{t}_{label}"[:120]
                if vid in seen:  # nạp lại cùng file không nhân đôi mẫu
                    continue
                np.save(os.path.join(out_dir, vid + ".npy"), a.astype(np.float16))
                w.writerow([vid, label, who, source])
                seen.add(vid)
                new += 1
    print(f"Đã nạp {new} mẫu mới từ {len(files)} file -> {csv_path}")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
