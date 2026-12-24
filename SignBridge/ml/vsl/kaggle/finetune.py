# Notebook Kaggle (GPU, Internet = Off): học tiếp mô hình từ với cả 12 người ký trước đây chỉ dùng để chấm.
# Input: dataset signbridge-vsl; Output của signbridge-vsl400-train (trọng số) và signbridge-vsl400-extract (v400_lm).
# Đo chéo: chia người ký test làm hai nửa, học nửa này rồi chấm nửa kia, so với bản đang phát hành trên cùng video.
# Cách nào hơn bản cũ mới được train trên tất cả người ký. Kết quả: /kaggle/working/finetune.json + ft_all_s*.weights.h5
import csv
import glob
import json
import os
import sys
import time
import zipfile
from collections import Counter

T0 = time.time()
WORK = "/kaggle/working"
EPOCHS = int(os.environ.get("FT_EPOCHS", 25))
TMP = "/tmp/ft"
os.makedirs(TMP, exist_ok=True)


def find(name):
    hits = glob.glob(f"/kaggle/input/**/{name}", recursive=True) or glob.glob(f"{TMP}/**/{name}", recursive=True)
    return hits[0] if hits else None


for z in glob.glob("/kaggle/input/**/*.zip", recursive=True):
    zipfile.ZipFile(z).extractall(os.path.join(TMP, os.path.basename(z)[:-4]))
code = os.path.dirname(find("vsl_common.py"))
sys.path.insert(0, code)
import numpy as np  # noqa: E402
import tensorflow as tf  # noqa: E402
from train import core_metrics, eval_arrays, load_core, load_meta, load_seq, topk_metrics  # noqa: E402
from vsl_common import augment, build_model, resample  # noqa: E402

root = os.path.dirname(code)
lm, extra = os.path.join(root, "lm"), os.path.dirname(find("contrib_known.csv"))
rows, group, si = load_meta(os.path.join(root, "meta"))
with open(os.path.join(extra, "contrib_known.csv"), encoding="utf-8") as f:
    added = [dict(r, split_signer_independent="contrib") for r in csv.DictReader(f)]
known = {r["Meaning"] for r in rows if group.get(r["Signer"]) in ("train", "val")}
print("GPU:", tf.config.list_physical_devices("GPU"), flush=True)

data = []  # (chuỗi, nhãn, người ký, nhóm, là video test chuẩn)
for r in rows + added:
    contrib = r["split_signer_independent"] == "contrib"
    s = load_seq(extra if contrib else lm, r["ID_video"])
    if s is not None:
        data.append((s, r["Meaning"], r["Signer"], "train" if contrib else group.get(r["Signer"]),
                     r["split_signer_independent"] == "test"))
have = {d[1] for d in data if d[3] in ("train", "val")}
classes = si + sorted(c for c in known - set(si) if c in have)  # đúng thứ tự lớp của train.py --mode final
index = {c: i for i, c in enumerate(classes)}
data = [d for d in data if d[1] in index]
core = load_core(classes)
model, full = build_model(len(classes))
members = [find(f"final_v400_s{k}.weights.h5") for k in range(3)]
model.load_weights(members[0])  # báo lỗi ngay nếu số lớp lệch với bản phát hành
print(len(data), "mẫu,", len(classes), "lớp", flush=True)

count = Counter(d[2] for d in data if d[4])
halves, size = [set(), set()], [0, 0]
for s in sorted(count, key=lambda s: (-count[s], s)):
    k = int(size[1] < size[0])
    halves[k].add(s)
    size[k] += count[s]


def batches(items, rng, balanced, bs=64):
    y = np.array([index[d[1]] for d in items])
    n = np.bincount(y, minlength=len(classes))
    w = np.where(np.isin(y, core), 2., 1.) / np.sqrt(n[y]) if balanced else np.ones(len(y))
    w /= w.sum()
    while True:
        pick = rng.choice(len(items), bs, p=w)
        yield (np.stack([resample(augment(items[i][0], rng)) for i in pick]),
               np.eye(len(classes), dtype=np.float32)[y[pick]])


def tune(items, member, kind, out=None):
    """plain/balanced: học tiếp cả mạng. head: chỉ lớp phân loại, embedding (ký hiệu tự dạy, SOS) giữ nguyên."""
    model, _ = build_model(len(classes))
    model.load_weights(members[member])
    if kind == "head":
        for layer in model.layers:
            layer.trainable = layer.name == "probs"
    steps = len(items) // 64
    rate = tf.keras.optimizers.schedules.CosineDecay(1e-5, steps * EPOCHS, warmup_target=5e-4, warmup_steps=steps)
    model.compile(tf.keras.optimizers.AdamW(rate, weight_decay=.05),
                  tf.keras.losses.CategoricalCrossentropy(label_smoothing=.1))
    h = model.fit(batches(items, np.random.default_rng(100 + member), kind != "plain"),
                  steps_per_epoch=steps, epochs=EPOCHS, verbose=0)
    print(kind, member, "loss", round(h.history["loss"][-1], 3), f"{time.time() - T0:.0f}s", flush=True)
    if out:
        model.save_weights(out)
    return model


test = [[d for d in data if d[4] and d[2] in halves[1 - k]] for k in (0, 1)]
x = [eval_arrays([d[0] for d in t]) for t in test]
y = [index[d[1]] for t in test for d in t]


def score(name, p):
    a, c = topk_metrics(p, y, len(si)), core_metrics(p, y, core)
    out = {"447_top1": a["top1"], "447_top3": a["top3"], "core_top1": c["top1"], "core_top3": c["top3"],
           "auto": c["auto_accept"]["0.7"]}
    word = {}
    for q, label in zip(p, y):
        n = word.setdefault(classes[label], [0, 0, 0])
        order = (-q[:len(si)]).argsort()[:3]
        n[0] += 1
        n[1] += int(order[0] == label)
        n[2] += int(label in order)
    out["words"] = word
    print(name, {k: round(v, 3) if isinstance(v, float) else v for k, v in out.items() if k != "words"}, flush=True)
    return out


report = {"halves": [sorted(h) for h in halves], "epochs": EPOCHS}
base = []
for path in members:
    model.load_weights(path)
    base.append(np.concatenate([model.predict(v, verbose=0) for v in x]))
report["base"] = score("đang dùng", np.mean(base[:2], 0))
assert report["base"]["447_top1"] > .5, "Thứ tự lớp hoặc trọng số không khớp bản phát hành"
report["base_3"] = score("đang dùng (3 mô hình)", np.mean(base, 0))
for kind in ("head", "plain", "balanced"):
    p = []
    for k in (0, 1):
        items = [d for d in data if d[3] in ("train", "val") or d[2] in halves[k]]
        p.append(np.mean([tune(items, m, kind).predict(x[k], verbose=0) for m in (0, 1)], 0))
    report[kind] = score(kind, np.concatenate(p))
    json.dump(report, open(f"{WORK}/finetune.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)


def value(r):
    return r["447_top1"] + r["core_top1"] + r["core_top3"]


best = max(("head", "plain", "balanced"), key=lambda k: value(report[k]))
report["best"] = best if value(report[best]) > value(report["base"]) + .02 else None
if report["best"]:
    for m in range(3):
        tune(data, m, best, f"{WORK}/ft_all_s{m}.weights.h5")
json.dump(report, open(f"{WORK}/finetune.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("Xong:", report["best"], f"{(time.time() - T0) / 60:.0f} phút", flush=True)
