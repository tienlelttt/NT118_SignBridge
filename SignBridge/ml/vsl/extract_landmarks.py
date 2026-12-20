"""Trích landmark từ video ký hiệu bằng ĐÚNG các mô hình MediaPipe mà app Android dùng.

Mỗi video -> 1 file .npy float16 shape (T, 53, 3):
  0..20  tay trái của người ký (x, y, z)     21..41 tay phải (x, y, z)
  42..52 thân trên từ Pose: mũi, mắt T/P, miệng T/P, vai T/P, khuỷu T/P, cổ tay T/P (x, y, z=0)
Toạ độ theo ảnh KHÔNG lật gương: y chia chiều cao, x và z chia chiều cao (= x_mediapipe * W/H) để giữ đúng
tỉ lệ khung hình (video 16:9 vs camera app 4:3); điểm không thấy = NaN.
Gán tay trái/phải theo cổ tay gần nhất của Pose (không dựa vào nhãn handedness vốn giả định ảnh selfie).

Chạy: python -I extract_landmarks.py <thư_mục_video> <thư_mục_ra> [--workers N]
"""
import argparse
import os
import sys
from multiprocessing import Pool

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
# VSL_MODELS: thư mục chứa 2 file .task khi chạy ngoài repo (Colab/Kaggle)
ASSETS = os.environ.get("VSL_MODELS") or os.path.join(HERE, "..", "..", "app", "src", "main", "assets")
HAND_MODEL = os.path.join(ASSETS, "hand_landmarker.task")
POSE_MODEL = os.path.join(ASSETS, "pose_landmarker_lite.task")
POSE_IDX = [0, 2, 5, 9, 10, 11, 12, 13, 14, 15, 16]  # khớp với VslLandmarks.POSE_IDX trong app
N_POINTS = 42 + len(POSE_IDX)
MAX_SIDE = 640  # app phân tích ảnh 640x480
VIDEO_EXT = (".mp4", ".avi", ".mov", ".mkv", ".webm")

_hand = _pose = None


def _init():
    import mediapipe as mp  # noqa: F401  (khởi tạo trong từng tiến trình con)


def _make():
    from mediapipe.tasks.python import BaseOptions
    from mediapipe.tasks.python import vision as v
    hand = v.HandLandmarker.create_from_options(v.HandLandmarkerOptions(
        base_options=BaseOptions(model_asset_path=HAND_MODEL), running_mode=v.RunningMode.VIDEO, num_hands=2,
        min_hand_detection_confidence=0.5, min_hand_presence_confidence=0.5, min_tracking_confidence=0.5))
    pose = v.PoseLandmarker.create_from_options(v.PoseLandmarkerOptions(
        base_options=BaseOptions(model_asset_path=POSE_MODEL), running_mode=v.RunningMode.VIDEO, num_poses=1))
    return hand, pose


def assign_hands(hands, pose_xy):
    """hands: list[(21,3)]; pose_xy: (11,3) hoặc None. Trả về (left, right) mỗi cái (21,3) hoặc None.
    Quy tắc giống hệt VslLandmarks.assignHands (Java)."""
    left = right = None
    if not hands:
        return left, right
    if pose_xy is not None:
        lw, rw = pose_xy[9, :2], pose_xy[10, :2]  # cổ tay trái/phải của người ký
        if len(hands) == 1:
            h = hands[0]
            if np.linalg.norm(h[0, :2] - lw) <= np.linalg.norm(h[0, :2] - rw):
                left = h
            else:
                right = h
            return left, right
        a, b = hands[0], hands[1]
        cost_ab = np.linalg.norm(a[0, :2] - lw) + np.linalg.norm(b[0, :2] - rw)
        cost_ba = np.linalg.norm(b[0, :2] - lw) + np.linalg.norm(a[0, :2] - rw)
        return (a, b) if cost_ab <= cost_ba else (b, a)
    # Không có Pose: ảnh không lật gương -> tay phải người ký nằm bên trái ảnh (x nhỏ)
    hs = sorted(hands, key=lambda h: h[0, 0])
    if len(hs) == 1:
        return (None, hs[0]) if hs[0][0, 0] < 0.5 else (hs[0], None)
    return hs[1], hs[0]


def process(args):
    path, out_path, stride = args
    if os.path.exists(out_path):
        return out_path, -1, "skip"
    import cv2
    import mediapipe as mp
    try:
        hand, pose = _make()
        cap = cv2.VideoCapture(path)
        fps = cap.get(cv2.CAP_PROP_FPS) or 30.0
        frames = []
        i = 0
        while True:
            ok, bgr = cap.read()
            if not ok:
                break
            if i % stride:  # bỏ khung: 30 fps -> 15 fps, gần tốc độ phân tích thật trên điện thoại
                i += 1
                continue
            h, w = bgr.shape[:2]
            s = MAX_SIDE / max(h, w)
            if s < 1:
                bgr = cv2.resize(bgr, (int(w * s), int(h * s)), interpolation=cv2.INTER_AREA)
            rgb = cv2.cvtColor(bgr, cv2.COLOR_BGR2RGB)
            img = mp.Image(image_format=mp.ImageFormat.SRGB, data=np.ascontiguousarray(rgb))
            ts = int(i * 1000 / fps)
            hr = hand.detect_for_video(img, ts)
            pr = pose.detect_for_video(img, ts)
            row = np.full((N_POINTS, 3), np.nan, np.float32)
            pose_xy = None
            if pr.pose_landmarks:
                lm = pr.pose_landmarks[0]
                pose_xy = np.array([[lm[k].x, lm[k].y, 0.0] for k in POSE_IDX], np.float32)
                row[42:] = pose_xy
            hands = [np.array([[p.x, p.y, p.z] for p in h], np.float32) for h in hr.hand_landmarks]
            left, right = assign_hands(hands, pose_xy)
            if left is not None:
                row[0:21] = left
            if right is not None:
                row[21:42] = right
            row[:, 0] *= rgb.shape[1] / rgb.shape[0]
            row[:42, 2] *= rgb.shape[1] / rgb.shape[0]
            frames.append(row)
            i += 1
        cap.release()
        hand.close()
        pose.close()
        if not frames:
            return out_path, 0, "no frames"
        os.makedirs(os.path.dirname(out_path), exist_ok=True)
        np.save(out_path, np.stack(frames).astype(np.float16))
        return out_path, len(frames), "ok"
    except Exception as e:  # một video hỏng không được làm dừng cả lô
        return out_path, 0, f"error {e}"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("src")
    ap.add_argument("dst")
    ap.add_argument("--workers", type=int, default=max(1, os.cpu_count() - 2))
    ap.add_argument("--limit", type=int, default=0)
    ap.add_argument("--stride", type=int, default=2, help="lấy 1 trong N khung (mặc định 2: 30 fps -> 15 fps)")
    ap.add_argument("--ids", help="file CSV có cột ID_video: chỉ xử lý các video này")
    a = ap.parse_args()
    only = None
    if a.ids:
        import csv
        with open(a.ids, encoding="utf-8-sig") as f:
            only = {r["ID_video"] for r in csv.DictReader(f)}
    for m in (HAND_MODEL, POSE_MODEL):
        if not os.path.exists(m):
            sys.exit(f"Thiếu mô hình {m}")
    jobs = []
    for root, _, files in os.walk(a.src):
        for f in sorted(files):
            if f.lower().endswith(VIDEO_EXT) and (only is None or os.path.splitext(f)[0] in only):
                rel = os.path.relpath(os.path.join(root, f), a.src)
                jobs.append((os.path.join(root, f), os.path.join(a.dst, os.path.splitext(rel)[0] + ".npy"), a.stride))
    if a.limit:
        jobs = jobs[:a.limit]
    print(f"{len(jobs)} video, {a.workers} tiến trình", flush=True)
    bad = 0
    with Pool(a.workers, initializer=_init) as pool:
        for n, (out, t, status) in enumerate(pool.imap_unordered(process, jobs, chunksize=4), 1):
            if status not in ("ok", "skip"):
                bad += 1
                print("LỖI", out, status, flush=True)
            if n % 200 == 0:
                print(f"{n}/{len(jobs)}", flush=True)
    print(f"Xong. Lỗi: {bad}")


if __name__ == "__main__":
    main()
