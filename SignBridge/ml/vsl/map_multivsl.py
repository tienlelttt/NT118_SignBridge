"""Gán tên từ VieSign cho các lớp số của Multi-VSL (bộ đó không công bố tên từ) bằng mô hình đã train.

Một lớp mvsl_k được gán từ W khi: có ≥ MIN_CLIPS clip, ≥ MIN_SHARE số clip được mô hình dự đoán là W, xác suất trung
bình của W trên các clip đó ≥ MIN_PROB, và W chưa bị lớp khác "giành" với tỉ lệ cao hơn (mỗi từ chỉ một lớp).
Lớp không đạt giữ nguyên mvsl_k (lớp phụ, bị ẩn khi xuất). Kiểm chứng: train lại rồi so test VieSign (người ký lạ):
nếu gán sai nhiều, độ chính xác sẽ GIẢM -> bỏ bước này.

python -I -X utf8 map_multivsl.py --data <viesign_lm> --meta <VieSign10K> --extra <mvsl_lm> --members final,final_s1,final_s2
  -> ghi <mvsl_lm>/contrib_mapped.csv; dùng bằng: train.py --extra <mvsl_lm> --extra-csv contrib_mapped.csv
python -I -X utf8 map_multivsl.py --selftest
"""
import argparse
import csv
import os
import sys
from collections import Counter, defaultdict

import numpy as np

MIN_CLIPS, MIN_SHARE, MIN_PROB = 5, 0.6, 0.5


def choose_mapping(preds, labels):
    """preds: {lớp_mvsl: [(nhãn_dự_đoán, xác_suất), ...]} -> {lớp_mvsl: nhãn} (mỗi nhãn tối đa một lớp)."""
    cands = []
    for k, ps in preds.items():
        if len(ps) < MIN_CLIPS:
            continue
        top, n = Counter(p for p, _ in ps).most_common(1)[0]
        share = n / len(ps)
        prob = float(np.mean([q for p, q in ps if p == top]))
        if share >= MIN_SHARE and prob >= MIN_PROB and not labels[top].startswith("mvsl_"):
            cands.append((share, prob, k, labels[top]))
    out, used = {}, set()
    for share, prob, k, w in sorted(cands, reverse=True):  # tỉ lệ cao nhất được ưu tiên giữ từ
        if w not in used:
            out[k] = w
            used.add(w)
    return out


def selftest():
    labels = ["bác_sĩ", "mẹ", "mvsl_9"]
    preds = {"mvsl_1": [(0, .9)] * 6, "mvsl_2": [(0, .8)] * 4 + [(1, .9)] * 2,     # 2 thua 1 cùng từ "bác_sĩ"
             "mvsl_3": [(1, .3)] * 6,                                              # xác suất thấp: không gán
             "mvsl_4": [(1, .9)] * 3,                                              # ít clip: không gán
             "mvsl_5": [(2, .9)] * 6}                                              # trùng lớp phụ: không gán
    m = choose_mapping(preds, labels)
    assert m == {"mvsl_1": "bác_sĩ"}, m
    print("selftest OK")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--selftest", action="store_true")
    ap.add_argument("--data")
    ap.add_argument("--meta")
    ap.add_argument("--extra")
    ap.add_argument("--members", default="final")
    ap.add_argument("--out", default=os.path.join(os.path.dirname(os.path.abspath(__file__)), "out"))
    a = ap.parse_args()
    if a.selftest:
        return selftest()
    import tensorflow as tf  # noqa: F401  (chỉ cần khi chạy thật)
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    from train import eval_arrays, load_meta, load_seq
    from vsl_common import build_deploy, build_model
    rows, group, si = load_meta(a.meta)
    # Danh sách lớp phải TRÙNG với lúc train bản phát hành (final, không có --extra): lớp chính + lớp phụ có mẫu
    train_groups = {"train", "val"}
    aux = sorted({r["Meaning"] for r in rows if group.get(r["Signer"]) in train_groups} - set(si))
    have = {r["Meaning"] for r in rows if group.get(r["Signer"]) in train_groups
            and load_seq(a.data, r["ID_video"]) is not None}
    classes = list(si) + [c for c in aux if c in have]
    fulls = []
    for t in a.members.split(","):
        m_, f_ = build_model(len(classes))
        m_.load_weights(os.path.join(a.out, f"{t.strip()}.weights.h5"))
        fulls.append(f_)
    model = build_deploy(fulls)
    with open(os.path.join(a.extra, "contrib.csv"), encoding="utf-8") as f:
        extra = list(csv.DictReader(f))
    by = defaultdict(list)
    for r in extra:
        s = load_seq(a.extra, r["ID_video"])
        if s is not None:
            by[r["Meaning"]].append(s)
    preds = {}
    for k, seqs in by.items():
        p = model.predict(eval_arrays(seqs), verbose=0)[0]
        preds[k] = [(int(i), float(p[j, i])) for j, i in enumerate(p.argmax(1))]
    mapping = choose_mapping(preds, classes)
    with open(os.path.join(a.extra, "contrib_mapped.csv"), "w", encoding="utf-8", newline="") as f:
        w = csv.DictWriter(f, fieldnames=list(extra[0].keys()))
        w.writeheader()
        for r in extra:
            w.writerow(dict(r, Meaning=mapping.get(r["Meaning"], r["Meaning"])))
    core = sum(1 for v in mapping.values() if v in set(si))
    print(f"Gán được {len(mapping)}/{len(by)} lớp Multi-VSL ({core} trùng 447 từ đã kiểm định) -> contrib_mapped.csv")
    for k, v in sorted(mapping.items(), key=lambda x: x[1])[:30]:
        print(f"  {k} -> {v}")


if __name__ == "__main__":
    main()
