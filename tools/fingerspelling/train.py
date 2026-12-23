"""Huấn luyện bộ nhận 29 chữ cái ngón tay VSL: mẫu DTW + 3 mạng Conv1D nhỏ, xuất fingerspelling_model.bin cho app.

segments.csv: đoạn khung (trong .npy của extract_landmarks.py, stride 2) mà người ký ra đúng một chữ; trống = cả clip.
python -X utf8 train.py --lm <thư mục .npy> --eval 12 --report 12.json   # giấu hẳn người ký 12 rồi đo trên họ
python -X utf8 train.py --lm <thư mục .npy> --export <repo>/SignBridge/app/src
"""
import argparse
import csv
import json
import os
import struct
from pathlib import Path

import numpy as np

ALPHABET = "aăâbcdđeêghiklmnoôơpqrstuưvxy"
T, FEATURES = 16, 69
# Hằng số khớp FingerspellingClassifier.java
AUTO, REJECT, DTW_WEIGHT = .7, .35, 20.


def primary(row):
    """Như FingerspellingFeatures.primary: bàn tay to và cao nhất trong khung."""
    best, best_rank = None, 1e-5
    for start in (0, 21):
        h = row[start:start + 21]
        if np.isnan(h).any():
            continue
        rank = np.linalg.norm(h[9, :2] - h[0, :2]) * max(.1, 1.5 - h[0, 1])
        if rank >= best_rank:
            best, best_rank = h, rank
    return best


def load(folder):
    out = []
    with open(Path(__file__).with_name('segments.csv'), encoding='utf-8') as f:
        for r in csv.DictReader(f):
            a = np.load(Path(folder) / f"{r['ID_video']}.npy").astype(np.float32)
            if r['start']:
                a = a[int(r['start']):int(r['end']) + 1]
            hands = [h for h in map(primary, a) if h is not None]
            if len(hands) < 2:
                raise ValueError(f"Quá ít khung có tay: {r}")
            out.append((r['label'], r['signer'], np.stack(hands)))
    return out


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


def mirror(x):
    x = x.copy()
    x[..., ::3] *= -1
    return x


def dtw(a, b):
    cost = np.abs(a[:, None] - b[None]).mean(-1)
    d = np.full((T + 1, T + 1), np.inf, np.float32)
    d[0, 0] = 0
    for i in range(1, T + 1):
        for j in range(max(1, i - 6), min(T, i + 6) + 1):
            d[i, j] = cost[i - 1, j - 1] + min(d[i - 1, j - 1], d[i - 1, j] + .01, d[i, j - 1] + .01)
    return float(d[-1, -1] / T)


def rotation(rng):
    a, b, c = np.deg2rad([rng.normal(0, 12), rng.normal(0, 15), rng.normal(0, 10)])
    x = np.array([[1, 0, 0], [0, np.cos(a), -np.sin(a)], [0, np.sin(a), np.cos(a)]])
    y = np.array([[np.cos(b), 0, np.sin(b)], [0, 1, 0], [-np.sin(b), 0, np.cos(b)]])
    z = np.array([[np.cos(c), -np.sin(c), 0], [np.sin(c), np.cos(c), 0], [0, 0, 1]])
    return (x @ y @ z).astype(np.float32)


def augment(q, rng, pool):
    """Góc máy, tỉ lệ, tốc độ, nhiễu, tay trái/phải và động tác giơ/hạ tay của người dùng thật."""
    n = len(q)
    q = q[rng.integers(0, n // 6 + 1):n - rng.integers(0, n // 6 + 1)]
    m = int(rng.integers(6, 45))
    t = np.linspace(0, 1, m) ** np.exp(rng.normal(0, .25)) * (len(q) - 1)
    a = t.astype(int)
    b, f = np.minimum(a + 1, len(q) - 1), (t - a)[:, None, None]
    q = q[a] * (1 - f) + q[b] * f
    palm = np.linalg.norm(q[:, 9] - q[:, 0], axis=1).mean() + 1e-6
    w = q[:, :1].copy()
    local, wrist = (q - w) / palm, (w - w.mean(0)) / palm
    stretch = np.array([rng.uniform(.88, 1.12), 1, rng.uniform(.5, 1.4)], np.float32)
    local = (local * stretch) @ rotation(rng).T
    local = local + rng.normal(0, .025, (1, 21, 3)) + rng.normal(0, .012, local.shape)
    wrist = wrist * rng.uniform(.6, 1.3)
    if rng.random() < .6:
        for first in (True, False):
            if rng.random() < .25:
                continue
            k = int(rng.integers(1, max(2, m // 4) + 1))
            o = pool[rng.integers(len(pool))]
            o = o[rng.integers(len(o))]
            o = (o - o[:1]) / (np.linalg.norm(o[9] - o[0]) + 1e-6)
            g = np.linspace(0, 1, k + 1)[:-1, None, None]
            end = 0 if first else -1
            hand = o * (1 - g) + local[end] * g
            move = wrist[end] + np.array([rng.normal(0, .5), rng.uniform(.2, 2.5), 0]) * (1 - g)
            if first:
                local, wrist = np.concatenate([hand, local]), np.concatenate([move, wrist])
            else:
                local, wrist = np.concatenate([local, hand[::-1]]), np.concatenate([wrist, move[::-1]])
    out = (local + wrist).astype(np.float32) * .15
    if rng.random() < .5:
        out[..., 0] *= -1
    return describe(out)


def train(samples, seed, per_letter=480, epochs=24):
    import tensorflow as tf
    layers = tf.keras.layers
    rng = np.random.default_rng(seed)
    tf.keras.utils.set_random_seed(seed)
    pool = [q for *_, q in samples]
    xs, ys = [], []
    for i, letter in enumerate(ALPHABET):
        clips = [q for label, _, q in samples if label == letter]
        for k in range(per_letter):
            xs.append(augment(clips[k % len(clips)], rng, pool))
            ys.append(i)
    x, y = np.stack(xs), np.eye(29, dtype=np.float32)[ys]
    h = inp = layers.Input((T, FEATURES))
    h = layers.GaussianNoise(.02)(h)
    h = layers.Dropout(.25)(layers.Dense(96, activation='relu')(h))
    h = layers.Dropout(.25)(layers.Conv1D(96, 3, padding='same', activation='relu')(h))
    h = layers.Conv1D(96, 3, padding='same', activation='relu')(h)
    h = layers.Concatenate()([layers.GlobalAveragePooling1D()(h), layers.GlobalMaxPooling1D()(h)])
    model = tf.keras.Model(inp, layers.Dense(29)(layers.Dropout(.4)(h)))
    rate = tf.keras.optimizers.schedules.CosineDecay(2e-3, epochs * len(x) // 64)
    model.compile(tf.keras.optimizers.Adam(rate),
                  tf.keras.losses.CategoricalCrossentropy(from_logits=True, label_smoothing=.1))
    model.fit(x, y, batch_size=64, epochs=epochs, verbose=0)
    return model


def probabilities(models, x):
    def soft(z):
        z = np.exp(z - z.max(-1, keepdims=True))
        return z / z.sum(-1, keepdims=True)
    return np.mean([soft(m(v).numpy()) for m in models for v in (x, mirror(x))], axis=0)


def fuse(p, templates, x):
    """Xác suất cuối (chưa có mẫu cá nhân), như FingerspellingClassifier.classify."""
    out = []
    for prob, f in zip(p, x):
        d = np.full(29, np.inf)
        for label, t in templates:
            k = ALPHABET.index(label)
            d[k] = min(d[k], dtw(f, t), dtw(mirror(f), t))
        s = np.log(prob + 1e-4) - DTW_WEIGHT * d
        s = np.exp(s - s.max())
        out.append(s / s.sum())
    return np.stack(out)


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--lm', required=True)
    p.add_argument('--eval', help='người ký bị giấu khỏi huấn luyện')
    p.add_argument('--report', type=Path)
    p.add_argument('--export', type=Path, help='thư mục app/src')
    args = p.parse_args()
    samples = load(args.lm)
    kept = [s for s in samples if s[1] != args.eval]
    if {s[0] for s in kept} != set(ALPHABET):
        raise ValueError('Dữ liệu train phải đủ 29 chữ')
    models = [train(kept, seed) for seed in range(3)]
    templates = [(label, describe(q)) for label, _, q in kept]
    if args.eval:
        test = [s for s in samples if s[1] == args.eval]
        x = np.stack([describe(q) for *_, q in test])
        q = fuse(probabilities(models, x), templates, x)
        rows = [{'label': s[0], 'top3': [ALPHABET[k] for k in (-r).argsort()[:3]], 'p': round(float(r.max()), 3)}
                for s, r in zip(test, q)]
        args.report.write_text(json.dumps({'signer': args.eval, 'rows': rows}, ensure_ascii=False), encoding='utf-8')
        print(args.eval, len(rows), sum(r['label'] == r['top3'][0] for r in rows), sum(r['label'] in r['top3'] for r in rows))
        return
    blob = bytearray(b'FS29') + struct.pack('>iiiii', 2, 29, len(templates), T, FEATURES)
    blob += struct.pack('>fff', AUTO, REJECT, DTW_WEIGHT)
    for label, f in templates:
        name = label.encode('utf-8')
        blob += struct.pack('>i', len(name)) + name + f.astype('>f4').tobytes()
    blob += struct.pack('>i', len(models))
    for m in models:
        for w in m.get_weights():  # dense, conv, conv, dense: ma trận rồi bias, theo thứ tự C của Keras
            blob += w.astype('>f4').tobytes()
    (args.export / 'main/assets/fingerspelling_model.bin').write_bytes(blob)
    cases = [s for s in samples if s[1] == '12'][::9]
    x = np.stack([describe(q.round(6)) for *_, q in cases])
    fixture = [{'label': s[0], 'raw': s[2].round(6).tolist(), 'net': r.round(6).tolist()}
               for s, r in zip(cases, probabilities(models, x))]
    (args.export / 'test/resources/fingerspelling_net_fixture.json').write_text(
        json.dumps(fixture, ensure_ascii=False), encoding='utf-8')
    print('Đã xuất', len(blob), 'byte,', len(cases), 'ca kiểm thử')


if __name__ == '__main__':
    os.environ.setdefault('TF_CPP_MIN_LOG_LEVEL', '3')
    main()
