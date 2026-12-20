"""Google ASL Signs (Kaggle "asl-signs", CC BY 4.0, 94k chuỗi MediaPipe Holistic, 250 ký hiệu) -> định dạng 53 điểm
của SignBridge, dùng để PRETRAIN bộ mã hoá tay (pretrain_asl.py) rồi tinh chỉnh trên VieSign (train.py --init).

Mỗi chuỗi -> <out>/asl_<sequence_id>.npy (T × 53 × 3 float16, NaN = không thấy) + <out>/asl.csv
(ID_video, Meaning=asl_<sign>, Signer=a_<participant>). Giống extract_landmarks.py: 15 fps (bỏ 1/2 khung), gán tay
trái/phải theo cổ tay Pose gần nhất, x (và z tay) nhân tỉ lệ khung W/H. Tỉ lệ khung của video ASL không công bố nên
được ƯỚC LƯỢNG sao cho tỉ lệ (bề rộng vai / chiều cao vai–mũi) khớp VieSign (VIE_RATIO đo trên 767 chuỗi VieSign).

python -I -X utf8 asl_convert.py <thư_mục_asl-signs (có train.csv)> <out_dir> [--workers N] [--limit N]
python -I -X utf8 asl_convert.py --selftest
"""
import argparse
import csv
import os
import sys
from multiprocessing import Pool

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from extract_landmarks import POSE_IDX, assign_hands  # noqa: E402

VIE_RATIO = 1.7259  # trung vị (bề rộng vai) / (y giữa vai - y mũi) trên VieSign, cùng định nghĩa toạ độ của app
STRIDE = 2


def to53(df, aspect=1.0):
    """DataFrame 1 chuỗi (frame, type, landmark_index, x, y, z) -> mảng (T', 53, 3) theo định dạng app."""
    frames = sorted(df["frame"].unique())[::STRIDE]
    out = np.full((len(frames), 53, 3), np.nan, np.float32)
    g = {k: v for k, v in df.groupby(["frame", "type"])}
    for t, fr in enumerate(frames):
        pose = g.get((fr, "pose"))
        pose_xy = None
        if pose is not None:
            p = pose.sort_values("landmark_index")[["x", "y"]].to_numpy(np.float32)
            if len(p) == 33 and not np.isnan(p[POSE_IDX]).any():
                pose_xy = np.concatenate([p[POSE_IDX], np.zeros((len(POSE_IDX), 1), np.float32)], 1)
                out[t, 42:] = pose_xy
        hands = []
        for typ in ("left_hand", "right_hand"):
            h = g.get((fr, typ))
            if h is not None:
                a = h.sort_values("landmark_index")[["x", "y", "z"]].to_numpy(np.float32)
                if len(a) == 21 and not np.isnan(a).any():
                    hands.append(a)
        left, right = assign_hands(hands, pose_xy)
        if left is not None:
            out[t, 0:21] = left
        if right is not None:
            out[t, 21:42] = right
    out[..., 0] *= aspect
    out[:, :42, 2] *= aspect
    return out


def body_ratio(seq):
    sw = np.abs(seq[:, 47, 0] - seq[:, 48, 0])
    h = (seq[:, 47, 1] + seq[:, 48, 1]) / 2 - seq[:, 42, 1]
    m = ~np.isnan(sw) & ~np.isnan(h) & (h > 0)
    return float(np.median(sw[m] / h[m])) if m.any() else np.nan


def _job(args):
    path, out_path, aspect = args
    if os.path.exists(out_path):
        return "skip"
    try:
        import pandas as pd
        seq = to53(pd.read_parquet(path, columns=["frame", "type", "landmark_index", "x", "y", "z"]), aspect)
        if len(seq) < 4 or np.isnan(seq[:, [0, 21], 0]).all():
            return "empty"
        np.save(out_path, seq.astype(np.float16))
        return "ok"
    except Exception as e:  # một file hỏng không làm dừng cả lô
        return f"error {e}"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("src", nargs="?")
    ap.add_argument("out", nargs="?")
    ap.add_argument("--workers", type=int, default=os.cpu_count() or 2)
    ap.add_argument("--limit", type=int, default=0)
    ap.add_argument("--selftest", action="store_true")
    a = ap.parse_args()
    if a.selftest:
        return selftest()
    import pandas as pd
    rows = list(csv.DictReader(open(os.path.join(a.src, "train.csv"), encoding="utf-8")))
    rows = rows[:a.limit] if a.limit else rows
    # Ước lượng tỉ lệ khung từ 200 chuỗi đầu (aspect = 1 khi đo)
    probe = [body_ratio(to53(pd.read_parquet(os.path.join(a.src, r["path"])))) for r in rows[:200]]
    aspect = VIE_RATIO / float(np.nanmedian(probe))
    print(f"Ước lượng tỉ lệ khung W/H = {aspect:.3f} (từ {np.sum(~np.isnan(probe))} chuỗi)", flush=True)
    os.makedirs(a.out, exist_ok=True)
    jobs = [(os.path.join(a.src, r["path"]), os.path.join(a.out, f"asl_{r['sequence_id']}.npy"), aspect) for r in rows]
    stat = {}
    with Pool(a.workers) as pool:
        for n, s in enumerate(pool.imap_unordered(_job, jobs, chunksize=16), 1):
            k = s.split()[0]
            stat[k] = stat.get(k, 0) + 1
            if n % 5000 == 0:
                print(f"{n}/{len(jobs)} {stat}", flush=True)
    with open(os.path.join(a.out, "asl.csv"), "w", encoding="utf-8", newline="") as f:
        w = csv.writer(f)
        w.writerow(["ID_video", "Meaning", "Signer"])
        for r in rows:
            vid = f"asl_{r['sequence_id']}"
            if os.path.exists(os.path.join(a.out, vid + ".npy")):
                w.writerow([vid, "asl_" + r["sign"], "a_" + r["participant_id"]])
    print("Xong:", stat)


def selftest():
    import pandas as pd
    rng = np.random.default_rng(0)
    rows = []
    for fr in range(6):
        for typ, n in (("face", 468), ("pose", 33), ("left_hand", 21), ("right_hand", 21)):
            xy = rng.random((n, 3)).astype(np.float32)
            if typ == "pose":  # vai T (11) ở x=0.6, vai P (12) ở x=0.4, cổ tay T (15) x=0.7, P (16) x=0.3
                xy[11, :2], xy[12, :2], xy[0, :2] = (0.6, 0.5), (0.4, 0.5), (0.5, 0.3)
                xy[15, :2], xy[16, :2] = (0.7, 0.8), (0.3, 0.8)
            if typ == "right_hand":
                if fr == 3:
                    xy[:] = np.nan  # mất tay ở khung 3
                else:
                    xy[0, :2] = (0.31, 0.79)  # gần cổ tay phải người ký
            if typ == "left_hand":
                xy[0, :2] = (0.69, 0.81)
            for i in range(n):
                rows.append((fr, typ, i, *xy[i]))
    df = pd.DataFrame(rows, columns=["frame", "type", "landmark_index", "x", "y", "z"])
    s = to53(df, aspect=2.0)
    assert s.shape == (3, 53, 3), s.shape                       # 6 khung, lấy 1/2
    assert abs(s[0, 21, 0] - 0.62) < 1e-5 and abs(s[0, 0, 0] - 1.38) < 1e-5   # gán theo cổ tay Pose, x nhân 2
    assert abs(s[0, 47, 0] - 1.2) < 1e-5 and s[0, 47, 2] == 0  # vai trái (pose 11) ở slot 47
    assert abs(body_ratio(to53(df)) - 1.0) < 1e-5              # 0.2 / (0.5 - 0.3)
    print("selftest OK")


if __name__ == "__main__":
    main()
