"""Build a 29-letter VSL temporal template model from the QIPEDC alphabet clips.

Input: alphabet_manifest.json (LABEL, VIDEO) and the corresponding MP4 files.
Use the same hand_landmarker.task as Android. No videos are packaged in the app.
python train.py --data <directory> --assets SignBridge/app/src/main/assets --output <directory>
"""
import argparse
import json
import struct
from pathlib import Path

import cv2
import mediapipe as mp
import numpy as np
from mediapipe.tasks.python import BaseOptions, vision

ALPHABET = "aăâbcdđeêghiklmnoôơpqrstuưvxy"
T, FEATURES = 16, 69


def primary(hands, aspect):
    if not hands:
        return None
    def rank(hand):
        a = np.array([[p.x * aspect, p.y, p.z * aspect] for p in hand], np.float32)
        return np.linalg.norm(a[9, :2] - a[0, :2]) * max(.1, 1.5 - a[0, 1])
    hand = max(hands, key=rank)
    return np.array([[p.x * aspect, p.y, p.z * aspect] for p in hand], np.float32)


def extract(path, model_path):
    options = vision.HandLandmarkerOptions(base_options=BaseOptions(model_asset_path=str(model_path)),
            running_mode=vision.RunningMode.VIDEO, num_hands=2,
            min_hand_detection_confidence=.5, min_hand_presence_confidence=.5, min_tracking_confidence=.5)
    frames = []
    cap = cv2.VideoCapture(str(path))
    fps = cap.get(cv2.CAP_PROP_FPS) or 24
    with vision.HandLandmarker.create_from_options(options) as model:
        index = 0
        while True:
            ok, bgr = cap.read()
            if not ok:
                break
            if index % 2 == 0:
                h, w = bgr.shape[:2]
                if max(w, h) > 640:
                    bgr = cv2.resize(bgr, (int(w * 640 / max(w, h)), int(h * 640 / max(w, h))))
                rgb = np.ascontiguousarray(cv2.cvtColor(bgr, cv2.COLOR_BGR2RGB))
                result = model.detect_for_video(mp.Image(image_format=mp.ImageFormat.SRGB, data=rgb),
                                                int(index * 1000 / fps))
                p = primary(result.hand_landmarks, rgb.shape[1] / rgb.shape[0])
                if p is not None:
                    frames.append(p)
            index += 1
    cap.release()
    if len(frames) < 3:
        raise ValueError(f"Too few detected frames: {path} ({len(frames)})")
    return np.stack(frames)


def describe(raw):
    """Same contract as FingerspellingFeatures.describe in Java."""
    raw = np.asarray(raw, np.float32)
    lo, hi = float(raw[:, 0, 1].min()), float(raw[:, 0, 1].max())
    if hi - lo > .18:
        active = np.flatnonzero(raw[:, 0, 1] <= lo + .7 * (hi - lo))
        if len(active) >= 3:
            raw = raw[active[0]:active[-1] + 1]
    positions = np.linspace(0, len(raw) - 1, T)
    a = np.floor(positions).astype(int)
    b = np.minimum(a + 1, len(raw) - 1)
    f = (positions - a).astype(np.float32)[:, None, None]
    s = raw[a] * (1 - f) + raw[b] * f
    wrist = s[:, 0]
    palms = np.maximum(np.linalg.norm(s[:, 9] - wrist, axis=1), 1e-5)
    local = (s - wrist[:, None]) / palms[:, None, None]
    local[:, :, 2] *= .5
    scale = max(float(palms.mean()), 1e-5)
    motion = np.clip((wrist - wrist.mean(0)) / scale * .2, -2, 2)
    velocity = np.clip(np.diff(wrist, axis=0, prepend=wrist[:1]) / scale * .5, -1.5, 1.5)
    return np.concatenate([local.reshape(T, 63), motion, velocity], axis=1).astype(np.float32)


def dtw(a, b):
    cost = np.abs(a[:, None] - b[None]).mean(-1)
    d = np.full((T + 1, T + 1), np.inf, np.float32)
    d[0, 0] = 0
    for i in range(1, T + 1):
        for j in range(max(1, i - 6), min(T, i + 6) + 1):
            d[i, j] = cost[i - 1, j - 1] + min(d[i - 1, j - 1], d[i - 1, j] + .01, d[i, j - 1] + .01)
    return float(d[-1, -1] / T)


def distance(a, b):
    flip = a.copy()
    flip[:, ::3] *= -1
    return min(dtw(a, b), dtw(flip, b))


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--data', type=Path, required=True)
    p.add_argument('--assets', type=Path, required=True)
    p.add_argument('--output', type=Path, required=True)
    args = p.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    rows = json.loads((args.data / 'alphabet_manifest.json').read_text(encoding='utf-8'))
    if set(r['LABEL'] for r in rows) != set(ALPHABET):
        raise ValueError('Dataset must cover exactly 29 Vietnamese letters')
    sequences, descriptors = [], []
    for i, row in enumerate(rows):
        cache = args.data / (Path(row['VIDEO']).stem + '.npy')
        if cache.exists():
            raw = np.load(cache)
        else:
            raw = extract(args.data / 'videos' / row['VIDEO'], args.assets / 'hand_landmarker.task')
            np.save(cache, raw)
        sequences.append(raw)
        descriptors.append(describe(raw))
        print(f"{i + 1}/{len(rows)} {row['LABEL']} {row['VIDEO']}: {len(raw)} frames", flush=True)

    # Leave one VIDEO out only where another clip of the same letter remains.
    # Single-clip letters have no independent-signer evaluation here.
    validation = []
    for i, row in enumerate(rows):
        if sum(r['LABEL'] == row['LABEL'] for r in rows) < 2:
            continue
        best = {}
        for j, other in enumerate(rows):
            if i == j:
                continue
            v = distance(descriptors[i], descriptors[j])
            best[other['LABEL']] = min(best.get(other['LABEL'], float('inf')), v)
        ranked = sorted(best, key=best.get)
        validation.append({'video': row['VIDEO'], 'label': row['LABEL'], 'predicted': ranked[0],
                           'distance': best[ranked[0]], 'top3': ranked[:3]})
    report = {'clips': len(rows), 'letters': len(ALPHABET), 'frames': T, 'features': FEATURES,
              'protocol': 'leave-one-video-out for letters with >=2 clips; not a 29-letter signer-independent score',
              'validation': validation,
              'correct': sum(r['label'] == r['predicted'] for r in validation), 'tested': len(validation),
              'single_clip_letters': [c for c in ALPHABET if sum(r['LABEL'] == c for r in rows) == 1]}
    (args.output / 'evaluation.json').write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')
    blob = bytearray(b'FS29') + struct.pack('>iiiii', 1, 29, len(rows), T, FEATURES)
    # Distances are feature distances, not calibrated probabilities.
    blob += struct.pack('>fff', .13, .035, .35)
    for row, features in zip(rows, descriptors):
        name = row['LABEL'].encode('utf-8')
        blob += struct.pack('>i', len(name)) + name + features.astype('>f4').tobytes()
    (args.output / 'fingerspelling_model.bin').write_bytes(blob)
    fixtures = [{'label': rows[i]['LABEL'], 'raw': sequences[i].round(6).tolist(),
                 'expected': descriptors[i].round(6).tolist()} for i in [0, 1, 3, 8]]
    (args.output / 'preprocess_fixture.json').write_text(json.dumps(fixtures, ensure_ascii=False), encoding='utf-8')
    print(json.dumps({k: v for k, v in report.items() if k != 'validation'}, ensure_ascii=False), flush=True)


if __name__ == '__main__':
    main()
