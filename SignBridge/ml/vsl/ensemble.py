"""Đo hiệu quả ghép nhiều mô hình (cùng chế độ, cùng danh sách lớp) từ out/probs_<tag>.npz.

python -I -X utf8 ensemble.py bench bench_s1 bench_s2
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from train import calibrate, core_metrics, topk_metrics  # noqa: E402

OUT = os.environ.get("VSL_OUT") or os.path.join(os.path.dirname(os.path.abspath(__file__)), "out")


def main(tags):
    runs = [np.load(os.path.join(OUT, f"probs_{t}.npz")) for t in tags]
    for r in runs[1:]:  # cùng tập dữ liệu, cùng thứ tự lớp: nếu không thì trung bình là vô nghĩa
        assert np.array_equal(r["te_y"], runs[0]["te_y"]) and r["te"].shape == runs[0]["te"].shape
    y, core_idx, n = runs[0]["te_y"], runs[0]["core_idx"], 447
    for k in range(1, len(runs) + 1):
        p = np.mean([r["te"] for r in runs[:k]], axis=0)
        m, c = topk_metrics(p, list(y), n), core_metrics(p, list(y), core_idx)
        print(f"{k} mô hình: 447 từ top1 {m['top1']:.3f} top3 {m['top3']:.3f} | cốt lõi top1 {c['top1']:.3f} "
              f"top3 {c['top3']:.3f}")
    if "va" in runs[0].files:
        pv = np.mean([r["va"] for r in runs], axis=0)
        print("Ngưỡng tự nhận trên val (ghép tất cả):", calibrate(pv, list(runs[0]["va_y"]), n))
        print("Kiểm tra trên test:", calibrate(np.mean([r["te"] for r in runs], axis=0), list(y), n))


if __name__ == "__main__":
    main(sys.argv[1:])
